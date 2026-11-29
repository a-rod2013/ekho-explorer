package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiResult
import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

fun interface SpeciesDetails {
    suspend fun details(taxonId: Int): SpeciesApiResult?
}

class SpeciesApiDetails(private val service: SpeciesApiService) : SpeciesDetails {
    override suspend fun details(taxonId: Int): SpeciesApiResult? = service.getSpeciesDetails(taxonId)
}

const val SPECIES_DESCRIPTION_SOURCE = "Wikipedia, via iNaturalist"
private const val MAX_DESCRIPTION = 3000
private const val DETAILS_WAIT_MS = 6_000L

fun cardDescription(text: String?): String = text.orEmpty().trim().take(MAX_DESCRIPTION)

suspend fun CardIdentity.withSpeciesDetails(source: SpeciesDetails): CardIdentity {
    val id = taxonId ?: return this
    if (description.isNotBlank() && referencePhotoUrl != null) return this
    val found = try {
        withTimeoutOrNull(DETAILS_WAIT_MS) { source.details(id) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    } ?: return this
    val text = cardDescription(found.description)
    return copy(
        description = description.ifBlank { text },
        descriptionSource = if (description.isNotBlank()) descriptionSource else if (text.isBlank()) "" else SPECIES_DESCRIPTION_SOURCE,
        referencePhotoUrl = referencePhotoUrl ?: found.imageUrl,
    )
}
