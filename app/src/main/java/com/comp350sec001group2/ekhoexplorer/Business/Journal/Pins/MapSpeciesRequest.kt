package com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins

object MapSpeciesRequest {
    @Volatile
    private var cardId: String? = null

    fun set(id: String) {
        cardId = id
    }

    fun take(): String? {
        val id = cardId
        cardId = null
        return id
    }
}
