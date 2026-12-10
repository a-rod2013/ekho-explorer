package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalPrivacyUiState(
    val journalPrivate: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
)

class JournalPrivacyViewModel(private val repository: JournalCardRepository) : ViewModel() {

    private val _state = MutableStateFlow(JournalPrivacyUiState())
    val state: StateFlow<JournalPrivacyUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            EhkoCache.activeUserFlow.collect { user ->
                if (user.isSignedIn) refresh() else _state.value = JournalPrivacyUiState()
            }
        }
    }

    private suspend fun refresh() {
        try {
            val isPrivate = repository.isJournalPrivate()
            _state.update { it.copy(journalPrivate = isPrivate) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirestoreException) {
            // The switch keeps its last value; the user is told only when they change something.
        }
    }

    fun onSetPrivate(isPrivate: Boolean) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                repository.setJournalPrivate(isPrivate)
                _state.update {
                    it.copy(
                        busy = false,
                        journalPrivate = isPrivate,
                        message = if (isPrivate) "Your journal is now private." else "Your journal is now public.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                _state.update { it.copy(busy = false, message = e.kind.journalMessage()) }
            }
        }
    }

    fun onClearPins() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                val removed = repository.clearGlobalPins()
                _state.update {
                    it.copy(
                        busy = false,
                        message = when (removed) {
                            0 -> "You have no public pins on the map."
                            1 -> "Removed 1 public pin."
                            else -> "Removed $removed public pins."
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                _state.update { it.copy(busy = false, message = e.kind.journalMessage()) }
            }
        }
    }

    fun onMessageShown() = _state.update { it.copy(message = null) }
}

val journalPrivacyViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        JournalPrivacyViewModel(app.container.journalCardRepository)
    }
}
