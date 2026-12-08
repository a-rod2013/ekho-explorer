package com.comp350sec001group2.ekhoexplorer.Business.Dev

import android.os.SystemClock
import android.text.Html
import com.comp350sec001group2.ekhoexplorer.Business.Species.SpeciesApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class SeedSpecies(val result: SpeciesApiResult, val photoUrls: List<String>)

fun interface SeedSpeciesSource {
    suspend fun load(taxonId: Int): SeedSpecies?
}

fun interface SeedPhotoFetcher {
    suspend fun fetch(url: String): ByteArray
}

class INaturalistSeedSource : SeedSpeciesSource {

    override suspend fun load(taxonId: Int): SeedSpecies? = withContext(Dispatchers.IO) {
        val taxon = JSONObject(get(URL("https://api.inaturalist.org/v1/taxa/$taxonId")))
            .optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
        val name = taxon.optString("name").ifBlank { return@withContext null }
        val defaultUrl = taxon.optJSONObject("default_photo")?.optString("medium_url")?.ifBlank { null }

        val urls = mutableListOf<String>()
        val photos = taxon.optJSONArray("taxon_photos")
        for (i in 0 until (photos?.length() ?: 0)) {
            photos?.optJSONObject(i)?.optJSONObject("photo")?.optString("medium_url")?.ifBlank { null }?.let { urls += it }
        }
        if (urls.isEmpty() && defaultUrl != null) urls += defaultUrl
        if (urls.isEmpty()) return@withContext null

        val description = taxon.optString("wikipedia_summary").ifBlank { null }?.let {
            Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim().take(MAX_DESCRIPTION).ifBlank { null }
        }
        SeedSpecies(
            SpeciesApiResult(
                id = taxon.optInt("id", taxonId),
                scientificName = name,
                commonName = taxon.optString("preferred_common_name").ifBlank { null },
                category = taxon.optString("iconic_taxon_name").ifBlank { null },
                imageUrl = defaultUrl ?: urls.first(),
                description = description,
            ),
            urls,
        )
    }

    private suspend fun get(url: URL): String = lock.withLock {
        val wait = INTERVAL_MS - (SystemClock.elapsedRealtime() - last)
        if (last != 0L && wait > 0) delay(wait)
        last = SystemClock.elapsedRealtime()
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("iNaturalist answered ${connection.responseCode}. Wait a moment and try again.")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        val lock = Mutex()
        var last = 0L
        const val INTERVAL_MS = 1100L
        const val MAX_DESCRIPTION = 3000
    }
}

class HttpSeedPhotoFetcher : SeedPhotoFetcher {
    override suspend fun fetch(url: String): ByteArray = withContext(Dispatchers.IO) {
        require(url.startsWith("https://")) { "Only https pictures are used" }
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 20_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Picture answered ${connection.responseCode}")
            }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}
