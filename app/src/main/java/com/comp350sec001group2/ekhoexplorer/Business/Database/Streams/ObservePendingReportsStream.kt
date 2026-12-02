package com.comp350sec001group2.ekhoexplorer.Business.Database.Streams

import com.comp350sec001group2.ekhoexplorer.Business.Database.*
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObservePendingReportsStream(
    private val appeals: Boolean
) : FirestoreStream<Int>() {

    override fun observe(db: FirestoreContext): Flow<Int> {
        val query = if (appeals) {
            db.collection(SupportRequestFields.COLLECTION)
                .whereEqualTo(
                    SupportRequestFields.TYPE,
                    SupportRequestFields.TYPE_BAN_APPEAL
                )
                .whereEqualTo(SupportRequestFields.STATUS, "pending")
        } else {
            db.collection(ContentReportFields.COLLECTION)
                .whereEqualTo("status", "pending")
        }

        return db.observeQuery(
            query = query,
            limit = 1000,
            reader = DocumentReader { Unit }
        ).map { it.value.size }
    }
}
