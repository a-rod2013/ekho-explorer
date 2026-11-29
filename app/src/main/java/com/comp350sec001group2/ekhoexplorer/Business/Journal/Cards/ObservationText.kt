package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

object ObservationText {
    fun line(date: String, time: String, place: String?): String =
        if (place.isNullOrBlank()) "Observed $date at $time" else "Observed $date at $place, $time"

    fun coordinates(latitude: Double, longitude: Double): String =
        String.format(
            Locale.US, "%.3f%s %.3f%s",
            abs(latitude), if (latitude >= 0) "N" else "S",
            abs(longitude), if (longitude >= 0) "E" else "W",
        )
}

fun interface PlaceNames {
    suspend fun nameFor(latitude: Double, longitude: Double): String?
}

class AndroidPlaceNames(private val context: Context) : PlaceNames {
    private val known = ConcurrentHashMap<String, String>()

    @Suppress("DEPRECATION")
    override suspend fun nameFor(latitude: Double, longitude: Double): String? {
        val key = "%.3f,%.3f".format(Locale.US, latitude, longitude)
        known[key]?.let { return it }
        if (!Geocoder.isPresent()) return null
        val found = try {
            withTimeoutOrNull(4_000) {
                withContext(Dispatchers.IO) {
                    Geocoder(context, Locale.getDefault()).getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return null
        val name = listOf(found.subLocality, found.locality, found.subAdminArea, found.adminArea)
            .firstOrNull { !it.isNullOrBlank() } ?: return null
        known[key] = name
        return name
    }
}
