package com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins

import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.Geohash

data class MapBounds(val south: Double, val west: Double, val north: Double, val east: Double)

object PinViewport {
    const val MAX_CELLS = 30

    fun cellsFor(bounds: MapBounds): Set<String>? {
        val south = bounds.south.coerceIn(-90.0, 90.0)
        val north = bounds.north.coerceIn(-90.0, 90.0)
        if (south > north) return emptySet()
        val parts = if (bounds.west <= bounds.east) listOf(bounds.west to bounds.east)
        else listOf(bounds.west to 180.0, -180.0 to bounds.east)
        val all = linkedSetOf<String>()
        for ((west, east) in parts) {
            val cells = Geohash.cellsCovering(south, west, north, east, MAX_CELLS) ?: return null
            all += cells
            if (all.size > MAX_CELLS) return null
        }
        return all
    }

    fun needsReload(loaded: Set<String>?, wanted: Set<String>): Boolean =
        loaded == null || !loaded.containsAll(wanted)
}
