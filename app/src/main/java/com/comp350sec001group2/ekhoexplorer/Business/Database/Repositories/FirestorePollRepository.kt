package com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories

import android.util.Log
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.Batches.PollPhotoData
import com.comp350sec001group2.ekhoexplorer.Business.Database.Batches.StartVerificationBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.Batches.VoteOnPollBatch
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreIds
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollChoice
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetCardQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetJournalPhotoQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetOpenPollsQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetPollPhotoQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.Queries.GetUserProfileQuery
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import com.comp350sec001group2.ekhoexplorer.Business.Database.Streams.ObserveMyVoteStream
import com.comp350sec001group2.ekhoexplorer.Business.Database.Streams.ObservePollStream
import com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions.ClosePollTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollPhotoPick
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.comp350sec001group2.ekhoexplorer.Business.Notifications.NotificationService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

class FirestorePollRepository(
    private val service: FirestoreService,
    private val ownerIdProvider: () -> String = { EhkoCache.activeUser.userId },
    private val clock: () -> Long = System::currentTimeMillis,
    private val notifications: NotificationService = NotificationService(service),
) : PollRepository {

    private fun me(): String = ownerIdProvider().takeIf { it.isNotBlank() }
        ?: throw FirestoreException(FirestoreErrorKind.PERMISSION_DENIED, "Sign in to use verification polls")

    override fun observePoll(pollId: String): Flow<StreamUpdate<Poll?>> = service.stream(ObservePollStream(pollId))

    override fun observeMyVote(pollId: String): Flow<StreamUpdate<PollChoice?>> = service.stream(ObserveMyVoteStream(pollId, me()))

    override suspend fun pollPhoto(pollId: String, index: Int): ByteArray? = service.execute(GetPollPhotoQuery(pollId, index))?.bytes

    override suspend fun startPoll(cardId: String, picks: List<PollPhotoPick>): String {
        val ownerId = me()
        if (picks.isEmpty() || picks.size > PollRules.MAX_PHOTOS) {
            throw FirestoreException(FirestoreErrorKind.INVALID_ARGUMENT, "A poll needs 1 to ${PollRules.MAX_PHOTOS} pictures")
        }
        val card = service.execute(GetCardQuery(ownerId, cardId))
            ?: throw FirestoreException(FirestoreErrorKind.NOT_FOUND, "Card $cardId does not exist")
        val now = clock()
        val check = PollRules.canStart(card, now)
        if (check != PollRules.StartCheck.Allowed) {
            throw FirestoreException(FirestoreErrorKind.PRECONDITION_FAILED, PollRules.reasonText(check))
        }
        val photos = picks.map { pick ->
            val photo = service.execute(GetJournalPhotoQuery(ownerId, pick.observationId, pick.index))
                ?: throw FirestoreException(FirestoreErrorKind.NOT_FOUND, "Picture ${pick.index} of ${pick.observationId} does not exist")
            if (photo.bytes.size > MAX_POLL_PHOTO_BYTES) {
                throw FirestoreException(FirestoreErrorKind.INVALID_ARGUMENT, "A picture is too large for a poll")
            }
            PollPhotoData(photo.bytes, photo.width, photo.height)
        }
        val user = EhkoCache.activeUser

        val profile = service.execute(
            GetUserProfileQuery(ownerId),
        ) ?: throw FirestoreException(
            FirestoreErrorKind.NOT_FOUND,
            "User profile not found",
        )

        val pollId = FirestoreIds.newId()

        service.execute(
            StartVerificationBatch(
                pollId = pollId,
                ownerId = ownerId,
                username = user.userName,
                avatarUrl = user.avatarUrl,
                card = card,
                photos = photos,
                clock(),
                isPublic = !profile.isPrivate,
            ),
        )

        notifications.notifyFollowersOfPost(
            postId = pollId,
            authorId = ownerId,
        )

        return pollId
    }

    override suspend fun vote(pollId: String, choice: PollChoice) {
        service.execute(VoteOnPollBatch(pollId, me(), choice))
    }

    override suspend fun close(pollId: String): PollStatus = service.execute(ClosePollTransaction(pollId, clock()))

    override suspend fun closeEndedPolls(): Int {
        val now = clock()
        var closed = 0
        for (poll in service.execute(GetOpenPollsQuery(me()))) {
            if (!PollRules.isClosable(poll, now)) continue
            try {
                service.execute(ClosePollTransaction(poll.id, now))
                closed++
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                // One poll that cannot close now is tried again next time; the others still close.
                Log.w("PollRepository", "Could not close poll ${poll.id}: ${e.message}")
            }
        }
        return closed
    }

    private companion object {
        const val MAX_POLL_PHOTO_BYTES = 100_000
    }
}
