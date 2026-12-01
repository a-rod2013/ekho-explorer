package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.GamificationRepository
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.SlotRules
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.SlotSpinResult
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SlotUiState(
    val balance: Long = 0L,
    val bet: Long = 1L,
    val ready: Boolean = false,
    val busy: Boolean = false,
    val retryPending: Boolean = false,
    val board: List<List<Int>> = List(4) { row ->
        List(3) { column -> (row + column * 3) % 8 }
    },
    val result: SlotSpinResult? = null,
    val animationId: String? = null,
    val error: String? = null,
)

internal class SlotViewModel(
    private val repository: GamificationRepository,
    private val saved: SavedStateHandle,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : ViewModel() {

    private val mutable = MutableStateFlow(SlotUiState())
    val uiState = mutable.asStateFlow()

    private var userId: String? = null
    private var balanceJob: Job? = null
    private var spinJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebase ->
        val next = firebase.currentUser?.uid

        if (next != userId) {
            balanceJob?.cancel()
            spinJob?.cancel()
            userId = next

            if (saved.get<String>("slotOwner") != next) {
                clearPending()
            }

            mutable.value = SlotUiState(
                bet = saved.get<Long>("spinBet") ?: 1L,
                retryPending = saved.get<String>("spinId") != null,
            )

            if (next != null) {
                observeBalance(next)
            }
        }
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    private fun observeBalance(owner: String) {
        balanceJob = viewModelScope.launch {
            try {
                repository.observeTokens(owner).collect { tokens ->
                    mutable.update { state ->
                        state.copy(
                            balance = tokens.balance,
                            ready = true,
                            bet = if (state.busy || state.retryPending) {
                                state.bet
                            } else {
                                state.bet
                                    .coerceAtLeast(1L)
                                    .coerceAtMost(
                                        minOf(tokens.balance, SlotRules.MaxBet),
                                    )
                            },
                            error = if (state.ready) state.error else null,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update {
                    it.copy(
                        ready = false,
                        error = failure.message ?: "Could not load tokens.",
                    )
                }
            }
        }
    }

    fun retryBalance() {
        val owner = userId ?: return
        balanceJob?.cancel()
        observeBalance(owner)
    }

    fun increaseBet(amount: Long) {
        mutable.update { state ->
            if (state.busy || state.retryPending) {
                state
            } else {
                state.copy(
                    bet = SlotRules.increaseBet(
                        state.bet,
                        amount,
                        state.balance,
                    ),
                )
            }
        }
    }

    fun betAll() {
        mutable.update { state ->
            if (state.busy || state.retryPending) {
                state
            } else {
                state.copy(
                    bet = state.balance.coerceIn(0L, SlotRules.MaxBet),
                )
            }
        }
    }

    fun resetBet() {
        mutable.update { state ->
            if (!state.ready || state.busy || state.retryPending) {
                state
            } else {
                state.copy(
                    bet = if (state.balance > 0L) 1L else 0L,
                )
            }
        }
    }

    fun spin() {
        val owner = userId ?: return
        val state = mutable.value

        if (!state.ready || state.busy) return

        var id = saved.get<String>("spinId")
        val candidate: SlotSpinResult

        if (id == null) {
            if (state.bet !in 1..minOf(state.balance, SlotRules.MaxBet)) {
                return
            }

            candidate = SlotRules.createSpin(state.bet)
            id = UUID.randomUUID().toString()

            saved["slotOwner"] = owner
            saved["spinId"] = id
            saved["spinBet"] = candidate.bet
            saved["spinPayout"] = candidate.payout
            saved["spinBoard"] = ArrayList(candidate.board.flatten())
        } else {
            candidate = SlotSpinResult(
                bet = saved.get<Long>("spinBet") ?: return,
                board = saved.get<ArrayList<Int>>("spinBoard")
                    ?.chunked(3) ?: return,
                payout = saved.get<Long>("spinPayout") ?: return,
            )
        }

        val requestId = requireNotNull(id)

        mutable.update {
            it.copy(
                busy = true,
                retryPending = false,
                bet = candidate.bet,
                result = null,
                error = null,
            )
        }

        spinJob = viewModelScope.launch {
            try {
                val result = repository.playSlots(
                    owner,
                    requestId,
                    candidate,
                )

                if (userId != owner) return@launch

                clearPending()

                // The wallet is settled before the reel animation starts.
                mutable.update {
                    it.copy(
                        result = result,
                        animationId = requestId,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: IllegalStateException) {
                if (userId == owner) {
                    clearPending()

                    mutable.update {
                        it.copy(
                            busy = false,
                            retryPending = false,
                            bet = minOf(
                                it.bet,
                                it.balance,
                                SlotRules.MaxBet,
                            ),
                            error = failure.message,
                        )
                    }
                }
            } catch (failure: Exception) {
                if (userId == owner) {
                    mutable.update {
                        it.copy(
                            busy = false,
                            retryPending = true,
                            error = failure.message
                                ?: "Spin could not be confirmed. Retry the same spin.",
                        )
                    }
                }
            }
        }
    }

    fun finishAnimation(id: String) {
        mutable.update { state ->
            if (state.animationId != id) {
                state
            } else {
                state.copy(
                    board = state.result?.board ?: state.board,
                    busy = false,
                    animationId = null,
                    bet = state.bet
                        .coerceAtLeast(1L)
                        .coerceAtMost(
                            minOf(state.balance, SlotRules.MaxBet),
                        ),
                )
            }
        }
    }

    private fun clearPending() {
        listOf(
            "slotOwner",
            "spinId",
            "spinBet",
            "spinPayout",
            "spinBoard",
        ).forEach { key ->
            saved.remove<Any>(key)
        }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
    }
}
