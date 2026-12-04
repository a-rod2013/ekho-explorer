package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

class RemoveReportedPostCommand(
    private val reportId: String,
    private val adminId: String,
    private val resolution: String
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        require(reportId.isNotBlank())
        require(adminId.isNotBlank())
        require(resolution.trim().length in 1..300)

        val reportRef = db.document(
            ContentReportFields.COLLECTION, reportId
        )

        val report = reportRef.get(Source.SERVER).await()

        check(report.exists())
        check(report.getString("status") == "pending")

        val postId = requireNotNull(report.getString("postId"))
        val postRef = db.document(PostFields.COLLECTION, postId)
        val post = postRef.get(Source.SERVER).await()

        check(post.exists())
        check(post.getString(PostFields.TYPE) != PostFields.TYPE_VERIFICATION)

        val queries = listOf(
            db.collection(PostFields.COLLECTION, postId, PhotoFields.COLLECTION),
            db.collection(PostFields.COLLECTION, postId, CommentFields.COLLECTION),
            db.collection(CommentVoteFields.COLLECTION)
                .whereEqualTo(CommentVoteFields.POST_ID, postId),
            db.collection("votes")
                .whereEqualTo("postId", postId)
        )

        val documents = queries.flatMap { query ->
            query.limit(499L).get(Source.SERVER).await().documents
        }

        check(documents.size <= 497) {
            "Post exceeds the supported removal size."
        }

        db.firestore.runTransaction { transaction ->
            val currentReport = transaction.get(reportRef)
            val currentPost = transaction.get(postRef)

            check(currentReport.exists())
            check(currentReport.getString("status") == "pending")
            check(currentReport.getString("postId") == postId)
            check(currentPost.exists())
            check(currentPost.data == post.data)

            documents.forEach {
                transaction.delete(it.reference)
            }

            val recipientId = requireNotNull(currentPost.getString(PostFields.USER_ID))
            val notificationRef = db.collection(
                NotificationFields.USERS,
                recipientId,
                NotificationFields.COLLECTION
            ).document()

            transaction.set(
                notificationRef,
                mapOf(
                    NotificationFields.TYPE to NotificationType.POST_REMOVED.name,
                    NotificationFields.ACTOR_ID to adminId,
                    NotificationFields.ACTOR_NAME to "Administrator",
                    NotificationFields.POST_ID to postId,
                    NotificationFields.PREVIEW to resolution.trim(),
                    NotificationFields.READ to false,
                    NotificationFields.CREATED_AT to FieldValue.serverTimestamp()
                )
            )

            transaction.delete(postRef)

            transaction.update(
                reportRef,
                mapOf(
                    "status" to "post_removed",
                    "resolvedBy" to adminId,
                    "resolution" to resolution.trim(),
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }
}