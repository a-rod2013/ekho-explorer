package com.comp350sec001group2.ekhoexplorer.ui.map

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import org.maplibre.android.geometry.LatLng

fun JournalCategory.toMapCategory(): ObservationCategory = when (this) {
    JournalCategory.PLANT -> ObservationCategory.PLANT
    JournalCategory.ANIMAL -> ObservationCategory.ANIMAL
    JournalCategory.INSECT -> ObservationCategory.INSECT
    JournalCategory.FUNGI -> ObservationCategory.FUNGI
}

fun MapPin.toObservationMarker(ownerId: String): ObservationMarker = ObservationMarker(
    id = id,
    commonName = commonName,
    scientificName = "",
    category = category.toMapCategory(),
    description = "",
    photoUri = "",
    location = LatLng(latitude, longitude),
    isPrivate = !isPublic,
    isOwn = this.ownerId == ownerId,
    cardId = cardId,
    createdAtMillis = createdAtMillis,
    expiresAtMillis = expiresAtMillis,
)
