package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservation
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCardRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollPhotoPick
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MAX_POLL_OPTIONS = 12

data class VerifyUiState(
    val card: JournalCard? = null,
    val options: List<PollPhotoPick> = emptyList(),
    val selected: List<PollPhotoPick> = emptyList(),
    val check: PollRules.StartCheck = PollRules.StartCheck.Allowed,
    val busy: Boolean = false,
    val message: String? = null,
    val startedPollId: String? = null,
) {
    val canStart: Boolean get() = card != null && selected.isNotEmpty() && check == PollRules.StartCheck.Allowed && !busy && startedPollId == null
}

class VerifyViewModel(
    private val cards: JournalCardRepository,
    private val polls: PollRepository,
    private val cardId: String,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private data class Local(val selected: List<PollPhotoPick> = emptyList(), val busy: Boolean = false, val message: String? = null, val started: String? = null)

    private val local = MutableStateFlow(Local())
    private val _state = MutableStateFlow(VerifyUiState())
    val state: StateFlow<VerifyUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                cards.observeCard(cardId).catch { },
                cards.observeObservations(cardId).catch { },
                local,
            ) { card, observations, l ->
                val options = observations.value.flatMap { it.pictures() }.take(MAX_POLL_OPTIONS)
                VerifyUiState(
                    card = card.value,
                    options = options,
                    selected = l.selected.filter { it in options },
                    check = card.value?.let { PollRules.canStart(it, clock()) } ?: PollRules.StartCheck.Allowed,
                    busy = l.busy,
                    message = l.message,
                    startedPollId = l.started,
                )
            }.collect { _state.value = it }
        }
    }

    private fun JournalObservation.pictures(): List<PollPhotoPick> = (0 until photoCount).map { PollPhotoPick(id, it) }

    fun onToggle(pick: PollPhotoPick) {
        local.update { l ->
            when {
                pick in l.selected -> l.copy(selected = l.selected - pick, message = null)
                l.selected.size >= PollRules.MAX_PHOTOS -> l.copy(message = "Choose at most ${PollRules.MAX_PHOTOS} pictures.")
                else -> l.copy(selected = l.selected + pick, message = null)
            }
        }
    }

    fun onStart() {
        val s = _state.value
        if (!s.canStart) return
        local.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                val id = polls.startPoll(cardId, s.selected)
                local.update { it.copy(busy = false, started = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                val text = if (e.kind == FirestoreErrorKind.PRECONDITION_FAILED && !e.message.isNullOrBlank()) e.message!! else e.kind.journalMessage()
                local.update { it.copy(busy = false, message = text) }
            }
        }
    }

    fun onMessageShown() = local.update { it.copy(message = null) }
}

fun verifyViewModelFactory(cardId: String) = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        VerifyViewModel(app.container.journalCardRepository, app.container.pollRepository, cardId)
    }
}
