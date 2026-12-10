package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import android.annotation.SuppressLint
import android.content.Context
import com.comp350sec001group2.ekhoexplorer.ui.components.hasAnyLocationPermission
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

sealed interface LocationResult {
    data class Found(val point: GeoPoint) : LocationResult

    data object NoPermission : LocationResult

    data object NoFix : LocationResult
}

fun interface ObservationLocationSource {
    suspend fun current(): LocationResult
}

object LocationWarning {
    const val NO_PERMISSION =
        "Location is off for Ekho Explorer, so this observation will not appear on the map. You can still save it to your journal."
    const val NO_FIX =
        "Your position could not be found, so this observation will not appear on the map. You can still save it to your journal."

    fun text(result: LocationResult?): String? = when (result) {
        null, is LocationResult.Found -> null
        LocationResult.NoPermission -> NO_PERMISSION
        LocationResult.NoFix -> NO_FIX
    }
}

class AndroidObservationLocationSource(private val context: Context) : ObservationLocationSource {

    @SuppressLint("MissingPermission") // checked just before
    override suspend fun current(): LocationResult {
        if (!context.hasAnyLocationPermission()) return LocationResult.NoPermission
        val token = CancellationTokenSource()
        return try {
            val location = withTimeoutOrNull(TIMEOUT_MS) {
                LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                    .await()
            }
            if (location == null) LocationResult.NoFix else LocationResult.Found(GeoPoint(location.latitude, location.longitude))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LocationResult.NoFix
        } finally {
            token.cancel()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 20_000L
    }
}
