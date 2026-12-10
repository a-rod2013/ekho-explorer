package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReportFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostFields
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

class SubmitContentReportCommand(
    private val postId: String,
    private val reporterId: String,
    private val reason: String,
    private val details: String
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        require(postId.isNotBlank())
        require(reporterId.isNotBlank())
        require(reason in ContentReportFields.reasons)
        require(details.length <= 300)

        val post = db.document(PostFields.COLLECTION, postId)
            .get(Source.SERVER).await()

        val authorId = post.getString(PostFields.USER_ID)
            ?: error("Post no longer exists.")

        require(authorId != reporterId)

        val reportRef = db.document(
            ContentReportFields.COLLECTION,
            ContentReportFields.reportId(postId, reporterId)
        )

        reportRef.set(
            mapOf(
                "postId" to postId,
                "reporterId" to reporterId,
                "authorId" to authorId,
                "reason" to reason,
                "details" to details.trim(),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}