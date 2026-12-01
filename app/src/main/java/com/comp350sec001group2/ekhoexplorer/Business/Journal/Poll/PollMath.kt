package com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus

object PollRules {
    const val MIN_VOTES = 5
    const val HOUR_MILLIS = 3_600_000L
    const val DURATION_MILLIS = 24 * HOUR_MILLIS
    const val COOLDOWN_MILLIS = 7 * 24 * HOUR_MILLIS
    const val MAX_PHOTOS = 3

    fun outcome(yes: Int, no: Int): PollStatus {
        val total = yes + no
        return when {
            total < MIN_VOTES -> PollStatus.INCONCLUSIVE
            yes * 3 >= total * 2 -> PollStatus.PASSED
            else -> PollStatus.FAILED
        }
    }

    fun isClosable(poll: Poll, nowMillis: Long): Boolean = poll.status == PollStatus.OPEN && nowMillis >= poll.endsAtMillis

    fun isVotingOpen(poll: Poll, nowMillis: Long): Boolean = poll.status == PollStatus.OPEN && nowMillis < poll.endsAtMillis

    sealed interface StartCheck {
        data object Allowed : StartCheck
        data object Unidentified : StartCheck
        data object AlreadyVerified : StartCheck
        data object PollRunning : StartCheck
        data class Wait(val days: Int) : StartCheck
    }

    fun canStart(card: JournalCard, nowMillis: Long): StartCheck = when {
        card.isUnknown -> StartCheck.Unidentified
        card.verified || card.verificationStatus == "verified" -> StartCheck.AlreadyVerified
        card.verificationStatus == "polling" -> StartCheck.PollRunning
        (card.verificationStatus == "failed" || card.verificationStatus == "inconclusive") &&
            card.verificationClosedAt > 0 && nowMillis < card.verificationClosedAt + COOLDOWN_MILLIS -> {
            val left = card.verificationClosedAt + COOLDOWN_MILLIS - nowMillis
            StartCheck.Wait(((left + 24 * HOUR_MILLIS - 1) / (24 * HOUR_MILLIS)).toInt().coerceAtLeast(1))
        }
        else -> StartCheck.Allowed
    }

    fun reasonText(check: StartCheck): String = when (check) {
        StartCheck.Allowed -> ""
        StartCheck.Unidentified -> "Identify this species first to verify it."
        StartCheck.AlreadyVerified -> "Verified"
        StartCheck.PollRunning -> "A verification poll is running."
        is StartCheck.Wait -> if (check.days == 1) "You can try again in 1 day." else "You can try again in ${check.days} days."
    }

    fun timeLeftText(endsAtMillis: Long, nowMillis: Long): String {
        val left = endsAtMillis - nowMillis
        if (left <= 0) return "Poll ended"
        val minutes = (left / 60_000L).toInt()
        return when {
            minutes < 1 -> "Ends in under a minute"
            minutes < 60 -> "Ends in $minutes min"
            else -> "Ends in ${minutes / 60} h ${minutes % 60} min"
        }
    }

    fun resultLabel(status: PollStatus): String = when (status) {
        PollStatus.OPEN -> "Poll open"
        PollStatus.PASSED -> "Verified"
        PollStatus.FAILED -> "Not verified"
        PollStatus.INCONCLUSIVE -> "Not enough votes"
        PollStatus.CANCELLED -> "Poll cancelled"
    }

    fun cardStatusFor(status: PollStatus): String = when (status) {
        PollStatus.PASSED -> "verified"
        PollStatus.FAILED -> "failed"
        PollStatus.INCONCLUSIVE -> "inconclusive"
        PollStatus.CANCELLED -> "none"
        PollStatus.OPEN -> "polling"
    }
}

