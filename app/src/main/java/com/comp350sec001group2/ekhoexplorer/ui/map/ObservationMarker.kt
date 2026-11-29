package com.comp350sec001group2.ekhoexplorer.ui.map

import org.maplibre.android.geometry.LatLng

// Types of observations users can add to the map
enum class ObservationCategory {
    PLANT,
    ANIMAL,
    INSECT,
    FUNGI
}

// Stores information about an observation
data class ObservationMarker(
    val id: String,                       // Unique ID
    val commonName: String,               // Common name, if known
    val scientificName: String,           // Scientific name, if known
    val category: ObservationCategory,    // Plant, animal, insect, or fungi
    val description: String,              // Observation details
    val photoUri: String,                 // Location of the photo
    val location: LatLng,                 // GPS coordinates
    val isPrivate: Boolean = false,       // A private pin: only its owner sees it
    val isOwn: Boolean = true,            // Whether the signed-in user made it
    val cardId: String = "",              // The species card id (the taxon id), for the species filter
    val createdAtMillis: Long = 0L,       // When the pin was made (0 = unknown, never fades)
    val expiresAtMillis: Long = 0L,       // When it expires
) {
    // Name displayed on the map marker
    val displayName: String
        get() = when {
            commonName.isNotBlank() -> commonName
            scientificName.isNotBlank() -> scientificName
            category == ObservationCategory.PLANT -> "Unidentified Plant"
            else -> "Unidentified Animal"
        }
}
