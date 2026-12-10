package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiResult

sealed interface SpeciesChoice {
    data class Species(val result: SpeciesApiResult) : SpeciesChoice
    data class Unknown(val category: JournalCategory) : SpeciesChoice
}

fun SpeciesApiResult.journalCategory(): JournalCategory? = JournalCategory.fromIconicTaxon(category)

fun SpeciesChoice.identity(chosenCategory: JournalCategory?): CardIdentity? = when (this) {
    is SpeciesChoice.Unknown -> CardIdentity.unknown(category)
    is SpeciesChoice.Species -> (result.journalCategory() ?: chosenCategory)?.let { category ->
        CardIdentity.species(
            taxonId = result.id,
            commonName = result.commonName?.takeIf { it.isNotBlank() } ?: result.scientificName,
            scientificName = result.scientificName,
            category = category,
            description = result.description.orEmpty(),
            descriptionSource = if (result.description.isNullOrBlank()) "" else "Wikipedia, via iNaturalist",
            referencePhotoUrl = result.imageUrl,
        )
    }
}
