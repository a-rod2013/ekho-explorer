package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import java.util.Locale

data class CardFilter(
    val categories: Set<JournalCategory> = emptySet(),
    val verifiedOnly: Boolean = false,
    val pinnedOnly: Boolean = false,
    val unknownOnly: Boolean = false,
)

object CardListRules {

    fun ordered(cards: List<JournalCard>): List<JournalCard> =
        cards.sortedWith(
            compareByDescending<JournalCard> { it.pinned }
                .thenByDescending { it.lastObservedAt }
                .thenBy { it.id },
        )

    fun filtered(cards: List<JournalCard>, filter: CardFilter): List<JournalCard> = cards.filter { c ->
        (filter.categories.isEmpty() || c.category in filter.categories) &&
            (!filter.verifiedOnly || c.verified) &&
            (!filter.pinnedOnly || c.pinned) &&
            (!filter.unknownOnly || c.isUnknown)
    }

    fun matches(card: JournalCard, query: String): Boolean {
        val keywords = keywords(query)
        if (keywords.isEmpty()) return true
        val names = names(card)
        val words = names.flatMap { words(it) }
        return keywords.all { keyword ->
            names.any { it.contains(keyword, ignoreCase = true) } ||
                (keyword.length >= 4 && words.any { isWithinOneEdit(keyword, it) })
        }
    }

    fun suggestions(cards: List<JournalCard>, query: String): List<String> {
        val prefix = query.trim()
        if (prefix.length < 2) return emptyList()
        return cards
            .flatMap { c -> names(c).flatMap { listOf(it.trim()) + words(it) } }
            .filter { suggestion ->
                val different = !suggestion.equals(prefix, ignoreCase = true)
                val startsWith = suggestion.startsWith(prefix, ignoreCase = true)
                val typo = prefix.length >= 4 && isWithinOneEdit(prefix, suggestion)
                suggestion.isNotBlank() && different && (startsWith || typo)
            }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedWith(
                compareBy<String> { if (it.startsWith(prefix, ignoreCase = true)) 0 else 1 }
                    .thenBy { it.lowercase(Locale.ROOT) },
            )
            .take(5)
    }

    fun visible(cards: List<JournalCard>, query: String, filter: CardFilter): List<JournalCard> =
        ordered(filtered(cards, filter)).filter { matches(it, query) }

    private fun names(card: JournalCard) = listOf(card.commonName, card.scientificName).filter { it.isNotBlank() }

    private fun keywords(query: String) = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

    private fun words(text: String) = text.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 }

    internal fun isWithinOneEdit(first: String, second: String): Boolean {
        val a = first.lowercase(Locale.ROOT)
        val b = second.lowercase(Locale.ROOT)
        if (a == b) return true
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        if (a.length == b.length) {
            val mismatches = a.indices.filter { a[it] != b[it] }
            if (mismatches.size == 1) return true
            if (mismatches.size != 2) return false
            val left = mismatches[0]
            val right = mismatches[1]
            return right == left + 1 && a[left] == b[right] && a[right] == b[left]
        }
        val shorter = if (a.length < b.length) a else b
        val longer = if (a.length < b.length) b else a
        var shortIndex = 0
        var longIndex = 0
        var skipped = false
        while (shortIndex < shorter.length && longIndex < longer.length) {
            if (shorter[shortIndex] == longer[longIndex]) {
                shortIndex++
                longIndex++
            } else {
                if (skipped) return false
                skipped = true
                longIndex++
            }
        }
        return true
    }
}
