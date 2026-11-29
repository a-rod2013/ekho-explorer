package com.comp350sec001group2.ekhoexplorer.Business.Database.Streams

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreContext
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreStream
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollChoice
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollVoteMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import kotlinx.coroutines.flow.Flow

class ObservePollStream(private val pollId: String) : FirestoreStream<StreamUpdate<Poll?>>() {
    override fun observe(db: FirestoreContext): Flow<StreamUpdate<Poll?>> = db.observeDocument(
        ref = db.document(PollFields.COLLECTION, pollId),
        reader = PollMapper,
        includeMetadataChanges = true,
    )
}

class ObserveMyVoteStream(private val pollId: String, private val voterId: String) : FirestoreStream<StreamUpdate<PollChoice?>>() {
    override fun observe(db: FirestoreContext): Flow<StreamUpdate<PollChoice?>> = db.observeDocument(
        ref = db.document(PollFields.COLLECTION, pollId, PollFields.VOTES, voterId),
        reader = PollVoteMapper,
        includeMetadataChanges = true,
    )
}
