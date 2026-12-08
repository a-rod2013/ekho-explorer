package com.comp350sec001group2.ekhoexplorer.Business.Dev

import com.comp350sec001group2.ekhoexplorer.Business.Database.BatchScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Commands.DeleteFeedPostCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreIds
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCardFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservationFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PhotoFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PinFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Photos.EncodedPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoPreparer
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayInputStream
import java.util.Date
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserProfileQuery

class ClearReport(val posts: Int, val pins: Int, val cards: Int, val observations: Int) {
    val summary: String
        get() = "Removed $cards cards, $observations observations, $pins pins and $posts posts."
}

class ClearUserDataCommand(private val userId: String) : FirestoreCommand<ClearReport>() {

    override suspend fun run(db: FirestoreContext): ClearReport {
        if (userId.isBlank()) throw FirestoreException(FirestoreErrorKind.PERMISSION_DENIED, "Sign in first")

        var posts = 0
        while (true) {
            val ids = db.collection(PostFields.COLLECTION).whereEqualTo(PostFields.USER_ID, userId)
                .limit(POST_CHUNK).get().await().documents.map { it.id }
            if (ids.isEmpty()) break
            ids.forEach { DeleteFeedPostCommand(it, userId).run(db) }
            posts += ids.size
        }

        var pins = 0
        while (true) {
            val docs = db.collection(PinFields.COLLECTION).whereEqualTo(PinFields.OWNER_ID, userId)
                .limit(PIN_CHUNK).get().await().documents
            if (docs.isEmpty()) break
            val batch = db.firestore.batch()
            docs.forEach { pin ->
                batch.delete(pin.reference.collection(PinFields.PHOTO).document("0"))
                batch.delete(pin.reference)
            }
            batch.commit().await()
            pins += docs.size
        }

        val cards = deleteAll(
            db, db.collection(JournalCardFields.USERS, userId, JournalCardFields.COLLECTION),
            listOf(JournalCardFields.CARD_PHOTOS, JournalCardFields.NOTES),
        )
        val observations = deleteAll(
            db, db.collection(JournalCardFields.USERS, userId, JournalObservationFields.COLLECTION),
            listOf(PhotoFields.COLLECTION),
        )
        return ClearReport(posts, pins, cards, observations)
    }

    private suspend fun deleteAll(db: FirestoreContext, query: Query, children: List<String> = emptyList()): Int {
        var count = 0
        while (true) {
            val docs = query.limit(CHUNK).get().await().documents
            if (docs.isEmpty()) return count
            for (doc in docs) {
                for (child in children) deleteAll(db, doc.reference.collection(child))
            }
            val batch = db.firestore.batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
            count += docs.size
        }
    }

    private companion object {
        const val CHUNK = 200L
        const val POST_CHUNK = 20L
        const val PIN_CHUNK = 5L
    }
}

class SeedUserPostBatch(
    private val postId: String,
    private val userId: String,
    private val username: String,
    private val avatarUrl: String?,
    private val post: SeedPost,
    private val photos: List<EncodedPhoto>,
    private val isPublic: Boolean,
) : FirestoreBatch() {

    override fun stage(batch: BatchScope) {
        val fields = mutableMapOf<String, Any?>(
            PostFields.USER_ID to userId,
            PostFields.USERNAME to username,
            PostFields.IMAGE_URLS to emptyList<String>(),
            PostFields.CAPTION to post.caption,
            PostFields.UP_COUNT to post.upCount.toLong(),
            PostFields.DOWN_COUNT to post.downCount.toLong(),
            PostFields.PHOTO_COUNT to photos.size.toLong(),
            PostFields.IS_PUBLIC to isPublic,
            PostFields.CREATED_AT to Timestamp(Date(post.createdAt)),
        )
        avatarUrl?.let { fields[PostFields.AVATAR_URL] = it }
        batch.set(batch.db.document(PostFields.COLLECTION, postId), fields)
        photos.forEachIndexed { position, photo ->
            batch.set(
                batch.db.document(PostFields.COLLECTION, postId, PhotoFields.COLLECTION, position.toString()),
                mapOf(
                    PhotoFields.DATA to Blob.fromBytes(photo.bytes),
                    PhotoFields.WIDTH to photo.width.toLong(),
                    PhotoFields.HEIGHT to photo.height.toLong(),
                ),
            )
        }
    }
}

class FirestoreSeedPostWriter(
    private val service: FirestoreService,
    private val preparer: PhotoPreparer,
    private val user: () -> Triple<String, String, String?>,
) : SeedPostWriter {
    override suspend fun add(post: SeedPost) {
        val (userId, username, avatarUrl) = user()
        if (userId.isBlank()) throw FirestoreException(FirestoreErrorKind.PERMISSION_DENIED, "Sign in first")
        val encoded = preparer.prepare(post.photos.map { bytes -> { ByteArrayInputStream(bytes) } })
        val profile = service.execute(
            GetUserProfileQuery(userId),
        ) ?: throw FirestoreException(
            FirestoreErrorKind.INVALID_ARGUMENT,
            "User profile not found",
        )

        service.execute(
            SeedUserPostBatch(
                FirestoreIds.newId(),
                userId,
                username,
                avatarUrl,
                post,
                encoded,
                !profile.isPrivate,
            )
        )
    }
}

class DevDataTools(
    private val clearData: suspend () -> ClearReport,
    private val seeder: DevSeeder,
    private val afterChange: suspend () -> Unit,
) {
    suspend fun clear(): ClearReport = try {
        clearData()
    } finally {
        afterChange()
    }

    suspend fun reset(onProgress: (String) -> Unit = {}): SeedReport {
        return try {
            onProgress("Clearing your data")
            clearData().also { onProgress(it.summary) }
            seeder.seed(onProgress)
        } finally {
            afterChange()
        }
    }
}
