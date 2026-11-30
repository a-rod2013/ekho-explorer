package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.GamificationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TokenUiState(
    val balance: Long = 0L,
    val claimable: Long = 0L,
    val isLoading: Boolean = false,
    val isClaiming: Boolean = false,
    val error: String? = null,
) {
    val canClaim: Boolean
        get() = claimable > 0L && !isLoading && !isClaiming && error == null
}

class TokenViewModel(
    private val repository: GamificationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TokenUiState(isLoading = true))
    val uiState: StateFlow<TokenUiState> = _uiState.asStateFlow()

    private val refresh = MutableStateFlow(0L)
    private var activeUserId: String? = null
    private var claimJob: Job? = null

    init {
        viewModelScope.launch {
            val users = EhkoCache.activeUserFlow.map { user ->
                user.userId.takeIf { user.isSignedIn && it.isNotBlank() }
            }.distinctUntilChanged()

            combine(users, refresh) { userId, _ -> userId }.collectLatest { userId ->
                claimJob?.cancelAndJoin()
                activeUserId = userId
                _uiState.value = TokenUiState(isLoading = userId != null)

                if (userId != null) {
                    repository.observeTokens(userId)
                        .catch { error ->
                            Log.e("TokenViewModel", "Could not load tokens", error)
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = "Unable to load tokens. Please try again.",
                                )
                            }
                        }
                        .collect { tokens ->
                            _uiState.update {
                                it.copy(
                                    balance = tokens.balance,
                                    claimable = tokens.claimable,
                                    isLoading = false,
                                )
                            }
                        }
                }
            }
        }
    }

    fun claimTokens() {
        val userId = activeUserId ?: return
        if (!_uiState.value.canClaim) return
        _uiState.update { it.copy(isClaiming = true, error = null) }

        claimJob = viewModelScope.launch {
            try {
                repository.claimTokens(userId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("TokenViewModel", "Could not finish claiming tokens", error)
                _uiState.update {
                    it.copy(error = "Unable to finish claiming. Try again to collect remaining tokens.")
                }
            } finally {
                _uiState.update { it.copy(isClaiming = false) }
            }
        }
    }

    fun retry() {
        refresh.update { it + 1L }
    }
}
