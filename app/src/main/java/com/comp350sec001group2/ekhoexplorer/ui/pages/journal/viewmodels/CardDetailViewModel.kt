package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalNote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservation
import com.comp350sec001group2.ekhoexplorer.Business.Database.StreamUpdate
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesChoice
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.identity
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.noteProblem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CardDetailUiState(
    val card: JournalCard? = null,
    val observations: List<JournalObservation> = emptyList(),
    val notes: List<JournalNote> = emptyList(),
    val ownerId: String = "",
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val isOffline: Boolean = false,
    val hasPendingWrites: Boolean = false,
    val message: String? = null,
    val messageDetail: String? = null,
    val cardDeleted: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class CardDetailViewModel(
    private val repository: JournalCardRepository,
    private val cardId: String,
    private val closeEndedPolls: (suspend () -> Unit)? = null,
) : ViewModel() {

    private data class Local(val message: String? = null, val detail: String? = null, val cardDeleted: Boolean = false)

    private val local = MutableStateFlow(Local())

    init {
        closeEndedPolls?.let { close ->
            viewModelScope.launch {
                try {
                    close()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: FirestoreException) {
                    // Tried again the next time.
                }
            }
        }
    }

    private fun <T> safe(flow: () -> Flow<StreamUpdate<T>>, fallback: T): Flow<StreamUpdate<T>> =
        flow().catch { e ->
            local.update {
                it.copy(
                    message = (e as? FirestoreException)?.kind?.journalMessage() ?: "Something went wrong. Please try again.",
                    detail = e.message ?: e.javaClass.simpleName,
                )
            }
            emit(StreamUpdate(fallback, fromCache = true, hasPendingWrites = false))
        }

    private val signedIn: Flow<Boolean> = EhkoCache.activeUserFlow.map { it.isSignedIn }

    val state: StateFlow<CardDetailUiState> =
        signedIn.flatMapLatest { isSignedIn ->
            if (!isSignedIn) {
                flowOf(CardDetailUiState(isLoading = false, notFound = true))
            } else {
                combine(
                    safe({ repository.observeCard(cardId) }, null as JournalCard?),
                    safe({ repository.observeObservations(cardId) }, emptyList()),
                    safe({ repository.observeNotes(cardId) }, emptyList()),
                    local,
                    EhkoCache.activeUserFlow,
                ) { card, observations, notes, l, user ->
                    CardDetailUiState(
                        card = card.value,
                        observations = observations.value,
                        notes = notes.value,
                        ownerId = user.userId,
                        isLoading = false,
                        notFound = card.value == null && !l.cardDeleted,
                        isOffline = card.fromCache,
                        hasPendingWrites = card.hasPendingWrites || observations.hasPendingWrites || notes.hasPendingWrites,
                        message = l.message,
                        messageDetail = l.detail,
                        cardDeleted = l.cardDeleted,
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CardDetailUiState())

    fun onTogglePinned() {
        val card = state.value.card ?: return
        run { repository.setPinned(cardId, !card.pinned) }
    }

    fun onSaveNote(noteId: String?, text: String) {
        noteProblem(text)?.let { problem ->
            local.update { it.copy(message = problem, detail = null) }
            return
        }
        run { repository.saveNote(cardId, noteId, text) }
    }

    fun onDeleteNote(noteId: String) = run { repository.deleteNote(cardId, noteId) }

    fun onDeleteObservation(observationId: String) = run {
        if (repository.deleteObservation(observationId)) local.update { it.copy(cardDeleted = true) }
    }

    fun onIdentify(observationId: String, choice: SpeciesChoice, category: JournalCategory?) {
        val identity = choice.identity(category)
        if (identity == null) {
            local.update { it.copy(message = "Pick a category for this species first.", detail = null) }
            return
        }
        run { repository.identify(observationId, identity) }
    }

    fun onMessageShown() = local.update { it.copy(message = null, detail = null) }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                local.update { it.copy(message = e.kind.journalMessage(), detail = e.message) }
            }
        }
    }
}

fun cardDetailViewModelFactory(cardId: String) = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        CardDetailViewModel(app.container.journalCardRepository, cardId, closeEndedPolls = { app.container.pollRepository.closeEndedPolls() })
    }
}
