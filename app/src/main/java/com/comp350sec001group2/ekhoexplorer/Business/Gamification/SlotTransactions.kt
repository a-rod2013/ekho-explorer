package com.comp350sec001group2.ekhoexplorer.Business.Gamification

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

internal open class SlotRejectedSpinException(message: String) : IllegalStateException(message)

/** Called by GamificationRepository.playSlots using its existing wallet reference. */
internal suspend fun settleSlotSpin(
    wallet: DocumentReference,
    spinId: String,
    candidate: SlotSpinResult,
): SlotSpinResult {
    require(spinId.matches(Regex("[A-Za-z0-9-]{1,100}")))
    candidate.validate(candidate.bet)
    val receipt = wallet.collection("slotSpins").document(spinId)
    return wallet.firestore.runTransaction { tx ->
        val previous = tx.get(receipt)
        if (previous.exists()) {
            return@runTransaction previous.toSlotResult().also { it.validate(candidate.bet) }
        }
        val snapshot = tx.get(wallet)
        val balance = snapshot.getLong("balance") ?: 0L
        if (!snapshot.exists() || balance < candidate.bet) {
            throw SlotRejectedSpinException("Not enough tokens for this bet.")
        }
        val remaining = balance - candidate.bet
        if (remaining > Long.MAX_VALUE - candidate.payout) {
            throw SlotRejectedSpinException("The token balance is too large. Choose a smaller bet.")
        }
        tx.set(receipt, mapOf(
            "bet" to candidate.bet,
            "payout" to candidate.payout,
            "board" to candidate.board.flatten(),
            "createdAt" to FieldValue.serverTimestamp(),
        ))
        tx.update(wallet, mapOf(
            "balance" to remaining + candidate.payout,
            "lastSpinId" to spinId,
            "updatedAt" to FieldValue.serverTimestamp(),
        ))
        tx.set(wallet.firestore.collection("tokenLeaderboard").document(wallet.id),
            mapOf("balance" to remaining + candidate.payout))
        candidate
    }.await()
}

private fun DocumentSnapshot.toSlotResult(): SlotSpinResult {
    val ids = (get("board") as? List<*>)?.map {
        val value = (it as? Long) ?: error("Invalid spin receipt.")
        check(value in 0L..7L)
        value.toInt()
    } ?: error("Missing spin board.")
    check(ids.size == 12)
    return SlotSpinResult(
        bet = getLong("bet") ?: error("Missing spin bet."),
        board = ids.chunked(3),
        payout = getLong("payout") ?: error("Missing spin payout."),
    )
}
