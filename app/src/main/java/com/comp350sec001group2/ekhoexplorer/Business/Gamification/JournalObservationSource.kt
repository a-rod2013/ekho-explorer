package com.comp350sec001group2.ekhoexplorer.Business.Gamification

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.observationRef
import com.google.firebase.firestore.CollectionReference

internal class JournalObservationSource(
    private val userId: String,
) : FirestoreTransaction<CollectionReference>() {
    override fun run(tx: TransactionScope): CollectionReference =
        tx.observationRef(userId, "_gamification_path").parent
}
