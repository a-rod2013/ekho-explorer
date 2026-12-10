package com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.CardIds

data class PinSpecies(val cardId: String, val name: String, val count: Int)

object PinSpeciesRules {
    fun speciesIn(pins: List<MapPin>, limit: Int = 20): List<PinSpecies> =
        pins.filter { !CardIds.isUnknown(it.cardId) }
            .groupBy { it.cardId }
            .map { (id, group) -> PinSpecies(id, group.first().commonName.ifBlank { id }, group.size) }
            .sortedWith(compareByDescending<PinSpecies> { it.count }.thenBy { it.name.lowercase() })
            .take(limit)

    fun <T> filter(items: List<T>, cardId: String?, idOf: (T) -> String): List<T> =
        if (cardId == null) items else items.filter { idOf(it) == cardId }
}
