package com.comp350sec001group2.ekhoexplorer.Business.Database.Commands

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreCommand
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReportFields
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

class ResolveContentReportCommand(
    private val reportId: String,
    private val adminId: String,
    private val resolution: String
) : FirestoreCommand<Unit>() {

    override suspend fun run(db: FirestoreContext) {
        require(reportId.isNotBlank())
        require(adminId.isNotBlank())
        require(resolution.trim().length in 1..300)

        val reportRef = db.document(
            ContentReportFields.COLLECTION,
            reportId
        )

        db.firestore.runTransaction { transaction ->
            val report = transaction.get(reportRef)

            check(report.exists()) {
                "Report not found."
            }

            check(report.getString("status") == "pending") {
                "Report has already been resolved."
            }

            transaction.update(
                reportRef,
                mapOf(
                    "status" to "dismissed",
                    "resolvedBy" to adminId,
                    "resolution" to resolution.trim(),
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }
}