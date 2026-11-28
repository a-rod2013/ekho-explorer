package com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards

import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CardPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalNote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservation
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import kotlinx.coroutines.flow.Flow
import java.io.InputStream

data class NewObservation(
    val card: CardIdentity,
    val observedAt: Long,
    val isPublic: Boolean,
    val location: GeoPoint?,
    val photoSources: List<() -> InputStream>,
)

interface JournalPhotoLoader {
    /** The up to five pictures a visitor sees on a card (the owner's too). */
    suspend fun cardPhotos(ownerId: String, cardId: String): List<CardPhoto>

    /** One picture of one of the signed-in user's observations. */
    suspend fun observationPhoto(observationId: String, index: Int): ByteArray?
}

interface JournalCardRepository : JournalPhotoLoader {
    fun observeCards(): Flow<StreamUpdate<List<JournalCard>>>
    fun observeCard(cardId: String): Flow<StreamUpdate<JournalCard?>>
    fun observeObservations(cardId: String): Flow<StreamUpdate<List<JournalObservation>>>
    fun observeNotes(cardId: String): Flow<StreamUpdate<List<JournalNote>>>

    /** Another person's cards; fails with PERMISSION_DENIED when their journal is private. */
    suspend fun visitorCards(ownerId: String): List<JournalCard>

    /** How many of another person's cards are verified (one count read); fails with PERMISSION_DENIED when their journal is private. */
    suspend fun visitorVerifiedCount(ownerId: String): Int

    /** One of another person's cards, or null; fails with PERMISSION_DENIED when their journal is private. */
    suspend fun visitorCard(ownerId: String, cardId: String): JournalCard?

    /** Returns the card id (the card is created if it is new). */
    suspend fun record(newObservation: NewObservation): String

    /** Returns true when the card was deleted too (it was the last observation). */
    suspend fun deleteObservation(observationId: String): Boolean

    /** Moves an unidentified observation to a species card. */
    suspend fun identify(observationId: String, target: CardIdentity)

    suspend fun saveNote(cardId: String, noteId: String?, text: String): String
    suspend fun deleteNote(cardId: String, noteId: String)
    suspend fun setPinned(cardId: String, pinned: Boolean)
    suspend fun setJournalPrivate(isPrivate: Boolean)

    /** Whether the signed-in user's journal is private (the default is public). */
    suspend fun isJournalPrivate(): Boolean

    /** Deletes the signed-in user's public pins; returns how many. */
    suspend fun clearGlobalPins(): Int

    /** Forget anything held in memory, after sign-out. */
    suspend fun clear()
}
