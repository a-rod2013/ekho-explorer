package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.UserProfileFields
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

class UpdateAccountPrivacyCommand(
    private val userId: String,
    private val isPrivate: Boolean
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        val currentUser = EhkoCache.activeUser

        if (!currentUser.isSignedIn || currentUser.userId != userId) {
            throw FirestoreException(
                FirestoreErrorKind.INVALID_ARGUMENT,
                "Cannot modify another user's account privacy"
            )
        }

        // New posts use the new visibility as soon as the profile write commits.
        val profile = db.document(UserProfileFields.COLLECTION, userId)
        profile.update(
            UserProfileFields.IS_PRIVATE, isPrivate,
            UserProfileFields.PRIVACY_SYNC_PENDING, true,
        ).await()

        val posts = db.collection(PostFields.COLLECTION)
            .whereEqualTo(PostFields.USER_ID, userId)
            .orderBy(FieldPath.documentId())
            .limit(100)
        var cursor: DocumentSnapshot? = null
        while (true) {
            val query = cursor?.let { posts.startAfter(it) } ?: posts
            val page = query.get(Source.SERVER).await().documents
            if (page.isEmpty()) break

            val changes = page.filter { it.getBoolean(PostFields.IS_PUBLIC) != !isPrivate }
            if (changes.isNotEmpty()) {
                val batch = db.firestore.batch()
                changes.forEach { batch.update(it.reference, PostFields.IS_PUBLIC, !isPrivate) }
                batch.commit().await()
            }
            cursor = page.last()
        }

        db.firestore.runTransaction { transaction ->
            val current = transaction.get(profile)
            if (current.getBoolean(UserProfileFields.IS_PRIVATE) != isPrivate) {
                throw FirestoreException(FirestoreErrorKind.INVALID_ARGUMENT, "Privacy changed on another device")
            }
            transaction.update(profile, UserProfileFields.PRIVACY_SYNC_PENDING, false)
        }.await()
    }
}
