package com.comp350sec001group2.ekhoexplorer.Business.Database.Queries

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCardFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCardMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PostPhotoMapper

class GetOpenPollsQuery(private val ownerId: String) : FirestoreQuery<List<Poll>>() {
    override suspend fun run(db: FirestoreContext): List<Poll> =
        db.getDocuments(
            db.collection(PollFields.COLLECTION)
                .whereEqualTo(PollFields.OWNER_ID, ownerId)
                .whereEqualTo(PollFields.STATUS, PollStatus.OPEN.stored),
            20,
            PollMapper,
        )
}

class GetPollQuery(private val pollId: String) : FirestoreQuery<Poll?>() {
    override suspend fun run(db: FirestoreContext): Poll? =
        db.getDocument(db.document(PollFields.COLLECTION, pollId), PollMapper)
}

class GetPollPhotoQuery(private val pollId: String, private val index: Int) : FirestoreQuery<PostPhoto?>() {
    override suspend fun run(db: FirestoreContext): PostPhoto? =
        db.getDocument(db.document(PollFields.COLLECTION, pollId, PollFields.PHOTOS, index.toString()), PostPhotoMapper)
}

class GetCardQuery(private val ownerId: String, private val cardId: String) : FirestoreQuery<JournalCard?>() {
    override suspend fun run(db: FirestoreContext): JournalCard? =
        db.getDocument(db.document(JournalCardFields.USERS, ownerId, JournalCardFields.COLLECTION, cardId), JournalCardMapper)
}

