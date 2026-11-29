package com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin

interface PinRepository {

    suspend fun ownPins(): List<MapPin>

    suspend fun publicPinsIn(cells: Set<String>): List<MapPin>

    suspend fun pinPhoto(pinId: String): ByteArray?
}

