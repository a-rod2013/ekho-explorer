package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.*
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source

class GetBanAppealsQuery : FirestoreQuery<List<BanAppealRequest>>() {
    override suspend fun run(db: FirestoreContext): List<BanAppealRequest> =
        db.getDocuments(
            db.collection(SupportRequestFields.COLLECTION)
                .whereEqualTo(SupportRequestFields.TYPE, "banAppeal"),
            1000,
            BanAppealRequestMapper,
            Source.SERVER
        ).sortedByDescending { it.createdAt }
}

class GetModerationHistoryQuery : FirestoreQuery<List<ModerationAction>>() {
    override suspend fun run(db: FirestoreContext): List<ModerationAction> =
        db.getDocuments(
            db.collection(ModerationActionFields.COLLECTION)
                .orderBy(ModerationActionFields.CREATED_AT, Query.Direction.DESCENDING),
            1000,
            ModerationActionMapper,
            Source.SERVER
        )
}