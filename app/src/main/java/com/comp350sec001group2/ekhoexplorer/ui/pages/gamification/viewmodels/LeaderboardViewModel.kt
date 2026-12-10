package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.GamificationRepository
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.TokenLeader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class LeaderboardUiState(
    val entries: List<TokenLeader> = emptyList(),
    val currentUserId: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LeaderboardViewModel(
    private val repository: GamificationRepository,
) : ViewModel() {
    private val refresh = MutableStateFlow(0L)
    private val users = EhkoCache.activeUserFlow.map { user ->
        user.userId.takeIf { user.isSignedIn && it.isNotBlank() }
    }.distinctUntilChanged()

    val uiState = combine(users, refresh) { userId, _ -> userId }
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(LeaderboardUiState())
            } else {
                repository.observeLeaderboard(userId)
                    .map { entries ->
                        LeaderboardUiState(entries = entries, currentUserId = userId)
                    }
                    .onStart {
                        emit(LeaderboardUiState(currentUserId = userId, isLoading = true))
                    }
                    .catch { error ->
                        Log.e("LeaderboardViewModel", "Could not load leaderboard", error)
                        emit(LeaderboardUiState(
                            currentUserId = userId,
                            error = "Unable to load the leaderboard. Please try again.",
                        ))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
                replayExpirationMillis = 0,
            ),
            initialValue = LeaderboardUiState(isLoading = true),
        )

    fun retry() {
        refresh.update { it + 1L }
    }
}
