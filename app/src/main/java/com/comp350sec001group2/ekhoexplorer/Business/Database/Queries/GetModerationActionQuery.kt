package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationAction
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationActionFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ModerationActionMapper
import com.google.firebase.firestore.Source

class GetModerationActionQuery(
    private val actionId: String
) : FirestoreQuery<ModerationAction?>() {

    override suspend fun run(db: FirestoreContext): ModerationAction? =
        db.getDocument(
            db.document(ModerationActionFields.COLLECTION, actionId),
            ModerationActionMapper,
            Source.SERVER
        )
}
