package com.comp350sec001group2.ekhoexplorer.Business.Dev

import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.GeoPoint
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.LocationResult
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.NewObservation
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.ObservationLocationSource
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesChoice
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.identity
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayInputStream
import java.util.Calendar
import kotlin.random.Random

class SeedPost(
    val caption: String,
    val photos: List<ByteArray>,
    val upCount: Int,
    val downCount: Int,
    val createdAt: Long,
)

fun interface SeedPostWriter {
    suspend fun add(post: SeedPost)
}

class SeedReport(
    val species: Int,
    val observations: Int,
    val notes: Int,
    val posts: Int,
    val skippedSpecies: Int,
) {
    val summary: String
        get() = "Added $species species cards, $observations observations, $notes notes and $posts posts." +
            if (skippedSpecies > 0) " $skippedSpecies species were skipped." else ""
}

class DevSeeder(
    private val repository: JournalCardRepository,
    private val species: SeedSpeciesSource,
    private val photos: SeedPhotoFetcher,
    private val posts: SeedPostWriter,
    private val location: ObservationLocationSource,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val catalog: List<SeedSpeciesEntry> = SeedCatalog.species,
    private val speciesPerRun: Int = 12,
    private val postCount: Int = 8,
) {
    private class Loaded(val entry: SeedSpeciesEntry, val species: SeedSpecies, val pictures: List<ByteArray>)

    suspend fun seed(onProgress: (String) -> Unit = {}): SeedReport {
        var skipped = 0
        val loaded = mutableListOf<Loaded>()
        val chosen = catalog.shuffled(random).take(speciesPerRun)
        chosen.forEachIndexed { index, entry ->
            onProgress("Loading species ${index + 1} of ${chosen.size}")
            val item = load(entry)
            if (item == null) skipped++ else loaded += item
        }
        if (loaded.isEmpty()) throw IllegalStateException("No species could be loaded. Check the internet connection.")

        val base = (location.current() as? LocationResult.Found)?.point
        val plan = loaded.associateWith { observationCount() }
        val totalObservations = plan.values.sum()

        var done = 0
        var noteCount = 0
        val cardIds = mutableListOf<String>()
        for ((item, count) in plan) {
            val identity = SpeciesChoice.Species(item.species.result).identity(null) ?: continue
            val order = item.pictures.indices.shuffled(random)
            var cursor = 0
            repeat(count) {
                val picks = (0 until random.nextInt(1, minOf(MAX_OBSERVATION_PICTURES, order.size) + 1))
                    .map { order[(cursor + it) % order.size] }
                cursor += picks.size
                onProgress("Adding observation ${++done} of $totalObservations")
                repository.record(
                    NewObservation(
                        card = identity,
                        observedAt = randomPastTime(),
                        isPublic = random.nextInt(100) < PUBLIC_PERCENT,
                        location = if (random.nextInt(100) < LOCATED_PERCENT) base?.let(::nearby) else null,
                        photoSources = picks.map { i -> { ByteArrayInputStream(item.pictures[i]) } },
                    ),
                )
            }
            cardIds += identity.cardId
            onProgress("Adding notes")
            if (random.nextInt(100) < NOTE_PERCENT) {
                val lines = item.entry.notes.shuffled(random).take(if (random.nextInt(100) < 30) 2 else 1)
                lines.forEach { repository.saveNote(identity.cardId, null, it); noteCount++ }
            }
        }
        cardIds.shuffled(random).take(PINNED_CARDS).forEach { repository.setPinned(it, true) }

        var postsAdded = 0
        val postPool = loaded.shuffled(random)
        repeat(postCount) { i ->
            onProgress("Adding post ${i + 1} of $postCount")
            val item = postPool[i % postPool.size]
            val pictures = item.pictures.shuffled(random).take(random.nextInt(1, minOf(2, item.pictures.size) + 1))
            posts.add(
                SeedPost(
                    caption = item.entry.captions.random(random),
                    photos = pictures,
                    upCount = (random.nextDouble().let { it * it } * MAX_UP).toInt(),
                    downCount = (random.nextDouble().let { it * it * it } * MAX_DOWN).toInt(),
                    createdAt = randomPastTime(),
                ),
            )
            postsAdded++
        }
        return SeedReport(loaded.size, totalObservations, noteCount, postsAdded, skipped)
    }

    private suspend fun load(entry: SeedSpeciesEntry): Loaded? {
        val found = try {
            species.load(entry.taxonId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return null
        val pictures = found.photoUrls.take(MAX_PICTURES).mapNotNull { url ->
            try {
                photos.fetch(url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
        if (pictures.isEmpty()) return null
        return Loaded(entry, found, pictures)
    }

    private fun observationCount(): Int = when (random.nextInt(100)) {
        in 0..34 -> 1
        in 35..64 -> 2
        in 65..84 -> 3
        else -> 4
    }

    private fun randomPastTime(): Long {
        val now = clock()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -random.nextInt(0, SeedCatalog.MAX_AGE_DAYS))
            set(Calendar.HOUR_OF_DAY, random.nextInt(7, 19))
            set(Calendar.MINUTE, random.nextInt(60))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return minOf(cal.timeInMillis, now - MINUTE_MS)
    }

    private fun nearby(base: GeoPoint) = GeoPoint(
        (base.latitude + random.nextDouble(-SPREAD, SPREAD)).coerceIn(-90.0, 90.0),
        (base.longitude + random.nextDouble(-SPREAD, SPREAD)).coerceIn(-180.0, 180.0),
    )

    private companion object {
        const val MAX_OBSERVATION_PICTURES = 3
        const val MAX_PICTURES = 8
        const val PUBLIC_PERCENT = 60
        const val LOCATED_PERCENT = 90
        const val NOTE_PERCENT = 55
        const val PINNED_CARDS = 2
        const val MAX_UP = 45
        const val MAX_DOWN = 6
        const val SPREAD = 0.02
        const val MINUTE_MS = 60_000L
    }
}
