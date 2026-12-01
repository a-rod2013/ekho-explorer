package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import kotlinx.coroutines.CancellationException

sealed interface VerifiedCount {
    data class Count(val value: Int) : VerifiedCount

    data object Private : VerifiedCount

    data object Unavailable : VerifiedCount
}

object VisitorRules {
    fun visibleTo(cards: List<JournalCard>): List<JournalCard> =
        cards.filter { !it.isUnknown }
            .sortedWith(compareByDescending<JournalCard> { it.pinned }.thenByDescending { it.lastObservedAt }.thenBy { it.id })

    fun statValue(count: VerifiedCount): String? = when (count) {
        is VerifiedCount.Count -> count.value.toString()
        VerifiedCount.Private, VerifiedCount.Unavailable -> null
    }

    suspend fun loadVerifiedCount(repository: JournalCardRepository, ownerId: String): VerifiedCount =
        try {
            VerifiedCount.Count(repository.visitorVerifiedCount(ownerId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirestoreException) {
            if (e.kind == FirestoreErrorKind.PERMISSION_DENIED) VerifiedCount.Private else VerifiedCount.Unavailable
        }
}
