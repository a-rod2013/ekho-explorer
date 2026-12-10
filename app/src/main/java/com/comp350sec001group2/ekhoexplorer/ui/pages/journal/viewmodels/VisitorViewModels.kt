package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.VisitorRules
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VisitorJournalUiState(
    val cards: List<JournalCard> = emptyList(),
    val isLoading: Boolean = true,
    val isPrivate: Boolean = false,
    val error: String? = null,
)

class VisitorJournalViewModel(
    private val repository: JournalCardRepository,
    private val ownerId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(VisitorJournalUiState())
    val state: StateFlow<VisitorJournalUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onRefresh() = load()

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val cards = VisitorRules.visibleTo(repository.visitorCards(ownerId))
                _state.value = VisitorJournalUiState(cards = cards, isLoading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                _state.value = if (e.kind == FirestoreErrorKind.PERMISSION_DENIED) {
                    VisitorJournalUiState(isLoading = false, isPrivate = true)
                } else {
                    VisitorJournalUiState(isLoading = false, error = e.kind.journalMessage())
                }
            }
        }
    }
}

fun visitorJournalViewModelFactory(ownerId: String) = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        VisitorJournalViewModel(app.container.journalCardRepository, ownerId)
    }
}

data class VisitorCardUiState(
    val card: JournalCard? = null,
    val isLoading: Boolean = true,
    val isPrivate: Boolean = false,
    val notFound: Boolean = false,
    val error: String? = null,
)

class VisitorCardViewModel(
    private val repository: JournalCardRepository,
    private val ownerId: String,
    private val cardId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(VisitorCardUiState())
    val state: StateFlow<VisitorCardUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onRefresh() = load()

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val card = repository.visitorCard(ownerId, cardId)
                _state.value = if (card == null || card.isUnknown) VisitorCardUiState(isLoading = false, notFound = true)
                else VisitorCardUiState(card = card, isLoading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                _state.value = if (e.kind == FirestoreErrorKind.PERMISSION_DENIED) {
                    VisitorCardUiState(isLoading = false, isPrivate = true)
                } else {
                    VisitorCardUiState(isLoading = false, error = e.kind.journalMessage())
                }
            }
        }
    }
}

fun visitorCardViewModelFactory(ownerId: String, cardId: String) = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        VisitorCardViewModel(app.container.journalCardRepository, ownerId, cardId)
    }
}
