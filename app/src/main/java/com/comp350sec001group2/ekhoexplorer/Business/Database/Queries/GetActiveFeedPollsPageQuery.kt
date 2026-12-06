package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.DocumentReader
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestorePagedQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.PageCursor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Query
import java.util.Date

/** Finds open polls whose voting period has not expired. */
class GetActiveFeedPollsPageQuery(
    private val nowMillis: Long,
    pageSize: Int = 100,
    after: PageCursor? = null,
) : FirestorePagedQuery<Poll>(pageSize, after) {

    override val reader: DocumentReader<Poll> get() = PollMapper

    override fun baseQuery(db: FirestoreContext): Query =
        db.collection(PollFields.COLLECTION)
            .whereEqualTo(PollFields.STATUS, PollStatus.OPEN.stored)
            .whereGreaterThan(
                PollFields.ENDS_AT,
                Timestamp(Date(nowMillis)),
            )
            .orderBy(PollFields.ENDS_AT)
            .orderBy(FieldPath.documentId())
}
