package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

class RemoveReportedPhotoCommand(
    private val reportId: String,
    private val adminId: String,
    private val photoIndex: Int,
    private val expectedCount: Int,
    private val expectedBytes: ByteArray,
    private val resolution: String
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        require(reportId.isNotBlank())
        require(adminId.isNotBlank())
        require(resolution.trim().length in 1..300)
        require(expectedCount in 1..5)
        require(photoIndex in 0 until expectedCount)

        val reportRef = db.document(
            ContentReportFields.COLLECTION, reportId
        )

        db.firestore.runTransaction { transaction ->
            val report = transaction.get(reportRef)

            check(report.exists())
            check(report.getString("status") == "pending")

            val postId = requireNotNull(report.getString("postId"))
            val postRef = db.document(PostFields.COLLECTION, postId)
            val post = transaction.get(postRef)

            check(post.exists())
            check(post.getString(PostFields.TYPE) != PostFields.TYPE_VERIFICATION)

            val count = post.getLong(PostFields.PHOTO_COUNT)?.toInt() ?: 0

            check(count == expectedCount) {
                "Post photographs have changed."
            }

            val refs = (0 until count).map { index ->
                db.document(
                    PostFields.COLLECTION,
                    postId,
                    PhotoFields.COLLECTION,
                    index.toString()
                )
            }

            val snapshots = refs.map { transaction.get(it) }

            check(snapshots.all { it.exists() })

            val selectedBytes = snapshots[photoIndex]
                .getBlob(PhotoFields.DATA)?.toBytes()

            check(selectedBytes != null &&
                selectedBytes.contentEquals(expectedBytes)) {
                "Selected photograph has changed."
            }

            // Shift remaining photographs into consecutive positions.
            for (index in photoIndex until count - 1) {
                transaction.set(
                    refs[index],
                    requireNotNull(snapshots[index + 1].data)
                )
            }

            val recipientId = requireNotNull(post.getString(PostFields.USER_ID))
            val notificationRef = db.collection(
                NotificationFields.USERS,
                recipientId,
                NotificationFields.COLLECTION
            ).document()

            transaction.set(
                notificationRef,
                mapOf(
                    NotificationFields.TYPE to NotificationType.PHOTO_REMOVED.name,
                    NotificationFields.ACTOR_ID to adminId,
                    NotificationFields.ACTOR_NAME to "Administrator",
                    NotificationFields.POST_ID to postId,
                    NotificationFields.PREVIEW to resolution.trim(),
                    NotificationFields.READ to false,
                    NotificationFields.CREATED_AT to FieldValue.serverTimestamp()
                )
            )

            transaction.delete(refs.last())

            transaction.update(
                postRef,
                PostFields.PHOTO_COUNT,
                (count - 1).toLong()
            )

            transaction.update(
                reportRef,
                mapOf(
                    "status" to "photo_removed",
                    "resolvedBy" to adminId,
                    "resolution" to resolution.trim(),
                    "removedPhotoIndex" to photoIndex.toLong(),
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }
}