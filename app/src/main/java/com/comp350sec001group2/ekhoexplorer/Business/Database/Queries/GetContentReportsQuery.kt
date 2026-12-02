package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReport
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReportFields
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

class GetContentReportsQuery : FirestoreQuery<List<ContentReport>>() {

    override suspend fun run(db: FirestoreContext): List<ContentReport> {
        return db.collection(ContentReportFields.COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1000)
            .get(Source.SERVER)
            .await()
            .documents
            .map { doc ->
                ContentReport(
                    id = doc.id,
                    postId = doc.getString("postId").orEmpty(),
                    reporterId = doc.getString("reporterId").orEmpty(),
                    authorId = doc.getString("authorId").orEmpty(),
                    reason = doc.getString("reason").orEmpty(),
                    details = doc.getString("details").orEmpty(),
                    status = doc.getString("status").orEmpty(),
                    createdAt = doc.getTimestamp("createdAt")
                        ?.toDate()?.toInstant(),
                    resolvedBy = doc.getString("resolvedBy"),
                    resolution = doc.getString("resolution")
                )
            }
    }
}