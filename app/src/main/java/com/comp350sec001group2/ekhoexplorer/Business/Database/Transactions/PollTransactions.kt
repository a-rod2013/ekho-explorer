package com.comp350sec001group2.ekhoexplorer.Business.Database.Transactions

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreTransaction
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCardFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollFields
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollMapper
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Database.TransactionScope
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.google.firebase.firestore.FieldValue

internal fun TransactionScope.pollRef(pollId: String) = db.document(PollFields.COLLECTION, pollId)

internal fun TransactionScope.pollPhotoRef(pollId: String, index: Int) =
    db.document(PollFields.COLLECTION, pollId, PollFields.PHOTOS, index.toString())

class ClosePollTransaction(
    private val pollId: String,
    private val nowMillis: Long,
) : FirestoreTransaction<PollStatus>() {

    override fun run(tx: TransactionScope): PollStatus {
        val poll = tx.read(tx.pollRef(pollId), PollMapper)                                  // reads first
            ?: throw FirestoreException(FirestoreErrorKind.NOT_FOUND, "Poll $pollId does not exist")
        if (!PollRules.isClosable(poll, nowMillis)) {
            throw FirestoreException(FirestoreErrorKind.PRECONDITION_FAILED, "Poll $pollId cannot be closed now")
        }
        val card = tx.readCard(poll.ownerId, poll.cardId)

        val result = PollRules.outcome(poll.yesCount, poll.noCount)
        tx.update(
            tx.pollRef(pollId),
            mapOf(PollFields.STATUS to result.stored, PollFields.CLOSED_AT to FieldValue.serverTimestamp()),
        )
        for (index in 0 until poll.photoCount) tx.delete(tx.pollPhotoRef(pollId, index))

        if (card != null && card.verificationPollId == pollId && card.verificationStatus == "polling") {
            val fields = mutableMapOf<String, Any?>(
                JournalCardFields.VERIFICATION_STATUS to PollRules.cardStatusFor(result),
                JournalCardFields.VERIFICATION_CLOSED_AT to FieldValue.serverTimestamp(),
                JournalCardFields.UPDATED_AT to FieldValue.serverTimestamp(),
            )
            if (result == PollStatus.PASSED) fields[JournalCardFields.VERIFIED] = true
            tx.update(tx.cardRef(poll.ownerId, poll.cardId), fields)
        }
        return result
    }
}

internal fun TransactionScope.readPollToCancel(ownerId: String, card: com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard): Poll? =
    if (card.verificationStatus == "polling" && card.verificationPollId.isNotBlank()) {
        read(pollRef(card.verificationPollId), PollMapper)?.takeIf { it.ownerId == ownerId && it.status == PollStatus.OPEN }
    } else null

internal fun TransactionScope.cancelPoll(poll: Poll) {
    update(pollRef(poll.id), mapOf(PollFields.STATUS to PollStatus.CANCELLED.stored, PollFields.CLOSED_AT to FieldValue.serverTimestamp()))
    for (index in 0 until poll.photoCount) delete(pollPhotoRef(poll.id, index))
}
