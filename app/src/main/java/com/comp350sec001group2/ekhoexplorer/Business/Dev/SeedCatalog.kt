package com.comp350sec001group2.ekhoexplorer.Business.Dev

class SeedSpeciesEntry(
    val taxonId: Int,
    val notes: List<String>,
    val captions: List<String>,
)

object SeedCatalog {
    const val MAX_AGE_DAYS = 90

    val species: List<SeedSpeciesEntry> = listOf(
        SeedSpeciesEntry(42069, listOf("Crossed the path right at dusk", "Bushy tail, so orange", "Stopped and stared at me"), listOf("Fox on the trail this morning", "Got a good look at this guy")),
        SeedSpeciesEntry(46017, listOf("Stuffing its face with acorns", "Totally unbothered by me"), listOf("Squirrel was not scared at all", "Acorn thief caught on camera")),
        SeedSpeciesEntry(6930, listOf("Hanging out by the pond", "Whole family of ducklings nearby"), listOf("Ducks at the pond again", "Pond was busy today")),
        SeedSpeciesEntry(48662, listOf("Landed on the milkweed", "Wings were a bit torn up"), listOf("Monarch just sat there for a minute", "Orange everywhere")),
        SeedSpeciesEntry(9083, listOf("Heard it before I saw it", "Sitting on the fence post"), listOf("Cardinal on the feeder", "Red bird, can't miss it")),
        SeedSpeciesEntry(12727, listOf("Pulling worms after the rain", "Fluffed up, kinda cold out"), listOf("Robin hunting worms", "First robin in a while")),
        SeedSpeciesEntry(8229, listOf("Super loud, yelling at me", "Grabbed a peanut and left"), listOf("Blue jay attitude", "This jay wanted my snack")),
        SeedSpeciesEntry(42223, listOf("Three of them in the clearing", "Froze when I stepped on a stick"), listOf("Deer at the edge of the field", "Quiet morning, deer showed up")),
        SeedSpeciesEntry(41663, listOf("Digging around near the bins", "Little bandit face"), listOf("Raccoon caught mid snack", "Night visitor")),
        SeedSpeciesEntry(48715, listOf("Red cap with white spots, classic", "Found a bunch under the pines"), listOf("Mushroom spotted on the hike", "Looks like a video game")),
        SeedSpeciesEntry(47602, listOf("Whole lawn was yellow", "Some already gone to seed"), listOf("Dandelions everywhere", "Made a wish")),
        SeedSpeciesEntry(5212, listOf("Circling over the field", "Perched on a light pole"), listOf("Hawk keeping watch", "Big hawk overhead")),
        SeedSpeciesEntry(46217, listOf("Cheeks totally stuffed", "Zipped into the rocks"), listOf("Chipmunk speed run", "Tiny and fast")),
        SeedSpeciesEntry(51702, listOf("Crawling up a grass blade", "Tiny, only a few mm"), listOf("Ladybug on the leaf", "Found a ladybug")),
        SeedSpeciesEntry(62741, listOf("Patch by the trailhead", "Bees all over them"), listOf("Black-eyed Susans in bloom", "Flowers lining the path")),
        SeedSpeciesEntry(48502, listOf("Pink blooms along the ridge", "Heart shaped leaves"), listOf("Redbud in bloom", "Pink trees everywhere")),
        SeedSpeciesEntry(42051, listOf("Trotting along the road edge", "Thin and alert"), listOf("Coyote at the edge of the woods", "Quick look before it vanished")),
        SeedSpeciesEntry(47219, listOf("Busy on the clover", "Pollen baskets full"), listOf("Bee hard at work", "Honeybee on the flowers")),
    )
}
// ===== JOURNAL H1: end =====
