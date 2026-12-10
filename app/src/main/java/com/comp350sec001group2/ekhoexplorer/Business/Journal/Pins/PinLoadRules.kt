package com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin

object PinLoadRules {
    const val MAX_PUBLIC_PINS = 200

    fun merge(
        own: List<MapPin>,
        public: List<MapPin>,
        nowMillis: Long,
        maxPublic: Int = MAX_PUBLIC_PINS,
    ): List<MapPin> {
        val ownLive = own.filter { it.expiresAtMillis > nowMillis }
        val ownIds = ownLive.map { it.id }.toSet()
        val others = public
            .filter { it.expiresAtMillis > nowMillis && it.isPublic && it.id !in ownIds }
            .distinctBy { it.id }
            .sortedByDescending { it.createdAtMillis }
            .take(maxPublic)
        return ownLive.distinctBy { it.id } + others
    }
}

