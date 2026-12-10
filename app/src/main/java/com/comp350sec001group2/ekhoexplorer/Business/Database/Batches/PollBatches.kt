package com.comp350sec001group2.ekhoexplorer.Business.Database.Batches

import com.comp350sec001group2.ekhoexplorer.Business.Database.BatchScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCardFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PhotoFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollChoice
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import java.util.Date

class PollPhotoData(val bytes: ByteArray, val width: Int, val height: Int)

class StartVerificationBatch(
    private val pollId: String,
    private val ownerId: String,
    private val username: String,
    private val avatarUrl: String?,
    private val card: JournalCard,
    private val photos: List<PollPhotoData>,
    private val nowMillis: Long,
    private val isPublic: Boolean,
) : FirestoreBatch() {

    override fun stage(batch: BatchScope) {
        if (photos.isEmpty() || photos.size > PollRules.MAX_PHOTOS) {
            throw FirestoreException(FirestoreErrorKind.INVALID_ARGUMENT, "A poll needs 1 to ${PollRules.MAX_PHOTOS} pictures")
        }
        val name = card.commonName.ifBlank { card.scientificName }
        val scientific = if (card.scientificName.isNotBlank() && card.scientificName != name) " (${card.scientificName})" else ""

        batch.set(
            batch.db.document(PollFields.COLLECTION, pollId),
            mapOf(
                PollFields.OWNER_ID to ownerId,
                PollFields.CARD_ID to card.id,
                PollFields.TAXON_ID to card.taxonId?.toLong(),
                PollFields.COMMON_NAME to card.commonName,
                PollFields.SCIENTIFIC_NAME to card.scientificName,
                PollFields.CATEGORY to card.category.name,
                PollFields.PHOTO_COUNT to photos.size.toLong(),
                PollFields.STARTS_AT to FieldValue.serverTimestamp(),
                PollFields.ENDS_AT to Timestamp(Date(nowMillis + PollRules.DURATION_MILLIS)),
                PollFields.YES_COUNT to 0L,
                PollFields.NO_COUNT to 0L,
                PollFields.STATUS to PollStatus.OPEN.stored,
            ),
        )
        photos.forEachIndexed { index, photo ->
            batch.set(
                batch.db.document(PollFields.COLLECTION, pollId, PollFields.PHOTOS, index.toString()),
                mapOf(
                    PhotoFields.DATA to Blob.fromBytes(photo.bytes),
                    PhotoFields.WIDTH to photo.width.toLong(),
                    PhotoFields.HEIGHT to photo.height.toLong(),
                ),
            )
        }

        // The feed post. Its caption makes sense on its own, so a client that does not know poll posts still shows a text post.
        val post = mutableMapOf<String, Any?>(
            PostFields.USER_ID to ownerId,
            PostFields.IS_PUBLIC to isPublic,
            PostFields.USERNAME to username,
            PostFields.IMAGE_URLS to emptyList<String>(),
            PostFields.CAPTION to "I think this is a $name$scientific. Does it match the photos?",
            PostFields.UP_COUNT to 0L,
            PostFields.DOWN_COUNT to 0L,
            PostFields.PHOTO_COUNT to 0L,
            PostFields.CREATED_AT to FieldValue.serverTimestamp(),
            PostFields.TYPE to PostFields.TYPE_VERIFICATION,
            PostFields.POLL_ID to pollId,
        )
        avatarUrl?.let { post[PostFields.AVATAR_URL] = it }
        batch.set(batch.db.document(PostFields.COLLECTION, pollId), post)

        batch.update(
            batch.db.document(JournalCardFields.USERS, ownerId, JournalCardFields.COLLECTION, card.id),
            mapOf(
                JournalCardFields.VERIFICATION_STATUS to "polling",
                JournalCardFields.VERIFICATION_POLL_ID to pollId,
                JournalCardFields.UPDATED_AT to FieldValue.serverTimestamp(),
            ),
        )
    }
}

class VoteOnPollBatch(
    private val pollId: String,
    private val voterId: String,
    private val choice: PollChoice,
) : FirestoreBatch() {

    override fun stage(batch: BatchScope) {
        batch.set(
            batch.db.document(PollFields.COLLECTION, pollId, PollFields.VOTES, voterId),
            mapOf(
                PollFields.VOTE to choice.name,
                PollFields.VOTED_AT to FieldValue.serverTimestamp(),
            ),
        )
        val counter = if (choice == PollChoice.YES) PollFields.YES_COUNT else PollFields.NO_COUNT
        batch.update(batch.db.document(PollFields.COLLECTION, pollId), mapOf(counter to FieldValue.increment(1)))
    }
}
