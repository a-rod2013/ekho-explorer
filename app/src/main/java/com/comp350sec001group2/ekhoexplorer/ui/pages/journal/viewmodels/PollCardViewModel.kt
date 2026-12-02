package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Poll
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollChoice
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.PollStatus
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRepository
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Poll.PollRules
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.journalMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PollCardUiState(
    val poll: Poll? = null,
    val myVote: PollChoice? = null,
    val nowMillis: Long = 0L,
    val isOwner: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
) {
    val isOpen: Boolean get() = poll?.status == PollStatus.OPEN
    val votingOpen: Boolean get() = poll != null && PollRules.isVotingOpen(poll, nowMillis)
    val canVote: Boolean get() = votingOpen && !isOwner && myVote == null && !busy

    val showCounts: Boolean get() = poll != null && poll.status != PollStatus.OPEN && poll.status != PollStatus.CANCELLED
    val timeLeft: String get() = poll?.let { PollRules.timeLeftText(it.endsAtMillis, nowMillis) } ?: ""

    val needsClose: Boolean get() = isOwner && poll != null && PollRules.isClosable(poll, nowMillis)

    val resultLabel: String? get() = poll?.takeIf { it.status != PollStatus.OPEN }?.let { PollRules.resultLabel(it.status) }

    val ended: Boolean get() = poll != null && poll.status == PollStatus.OPEN && nowMillis >= poll.endsAtMillis
}

class PollCardViewModel(
    private val polls: PollRepository,
    private val pollId: String,
    private val clock: () -> Long = System::currentTimeMillis,
    ticker: Flow<Long> = flow { while (true) { emit(System.currentTimeMillis()); delay(30_000) } },
    private val ownerIdProvider: () -> String = { EhkoCache.activeUser.userId },
) : ViewModel() {

    private data class Local(val busy: Boolean = false, val message: String? = null)

    private val local = MutableStateFlow(Local())
    private val _state = MutableStateFlow(PollCardUiState(nowMillis = clock()))
    val state: StateFlow<PollCardUiState> = _state.asStateFlow()
    private var closeRequested = false

    init {
        viewModelScope.launch {
            combine(
                polls.observePoll(pollId).catch { local.update { l -> l.copy(message = "Something went wrong. Please try again.") } },
                polls.observeMyVote(pollId).catch { },
                ticker,
                local,
            ) { poll, vote, _, l ->
                PollCardUiState(
                    poll = poll.value,
                    myVote = vote.value,
                    nowMillis = clock(),
                    isOwner = poll.value != null && poll.value?.ownerId == ownerIdProvider(),
                    busy = l.busy,
                    message = l.message,
                )
            }.collect { ui ->
                _state.value = ui
                if (ui.needsClose && !closeRequested) {
                    closeRequested = true
                    closeNow()
                }
            }
        }
    }

    private fun closeNow() {
        viewModelScope.launch {
            try {
                polls.close(pollId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                // Not shown: it is tried again the next time the journal or this card opens.
            }
        }
    }

    fun onVote(choice: PollChoice) {
        val s = _state.value
        if (!s.canVote || !EhkoCache.activeUser.canInteract) return
        local.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                polls.vote(pollId, choice)
                local.update { it.copy(busy = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirestoreException) {
                val text = when {
                    e.kind == FirestoreErrorKind.PERMISSION_DENIED && !PollRules.isVotingOpen(_state.value.poll ?: return@launch, clock()) -> "This poll has ended."
                    e.kind == FirestoreErrorKind.PERMISSION_DENIED -> "You cannot vote on this poll."
                    else -> e.kind.journalMessage()
                }
                local.update { it.copy(busy = false, message = text) }
            }
        }
    }

    fun onMessageShown() = local.update { it.copy(message = null) }
}

fun pollCardViewModelFactory(pollId: String) = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        PollCardViewModel(app.container.pollRepository, pollId)
    }
}
