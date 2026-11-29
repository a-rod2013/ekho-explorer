package com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollChoice
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import kotlinx.coroutines.flow.Flow

data class PollPhotoPick(val observationId: String, val index: Int)

/** Verification polls. Failed calls throw FirestoreException. */
interface PollRepository {
    fun observePoll(pollId: String): Flow<StreamUpdate<Poll?>>

    /** The signed-in user's own vote, or null when they have not voted. */
    fun observeMyVote(pollId: String): Flow<StreamUpdate<PollChoice?>>

    /** One of a running poll's pictures, or null when there is none (the poll ended and the copies were deleted). */
    suspend fun pollPhoto(pollId: String, index: Int): ByteArray?

    /** Starts a 24 hour poll for a card with 1 to 3 of its owner's pictures. Returns the poll id (also the feed post's id). */
    suspend fun startPoll(cardId: String, picks: List<PollPhotoPick>): String

    /** Casts the signed-in user's vote. Fails when the poll ended or the user already voted. */
    suspend fun vote(pollId: String, choice: PollChoice)

    /** Closes an ended poll and returns its result (also applies it to the card). */
    suspend fun close(pollId: String): PollStatus

    /** Closes every ended poll of the signed-in user; returns how many were closed. */
    suspend fun closeEndedPolls(): Int
}
