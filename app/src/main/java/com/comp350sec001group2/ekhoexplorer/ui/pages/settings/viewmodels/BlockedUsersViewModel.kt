package com.comp350sec001group2.ekhoexplorer.ui.pages.settings.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Represents an account in the blocked users list.
data class BlockedUserItem(
    val userId: String,
    val username: String
)

// State for the blocked accounts screen.
data class BlockedUsersUiState(
    val users: List<BlockedUserItem> = emptyList(),
    val isLoading: Boolean = false,
    val unblockingUserIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

class BlockedUsersViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val ownerId = EhkoCache.activeUser.userId

    private val _uiState = MutableStateFlow(
        BlockedUsersUiState()
    )

    val uiState = _uiState.asStateFlow()

    init {
        loadBlockedUsers()
    }

    // Retrieves all blocked accounts and their usernames.
    fun loadBlockedUsers() {
        if (_uiState.value.isLoading ||
            _uiState.value.unblockingUserIds.isNotEmpty()
        ) return

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                check(
                    ownerId.isNotBlank() &&
                        EhkoCache.activeUser.userId == ownerId
                )

                val blockedIds =
                    container.userRelationsRepository
                        .getBlockedUserIds()

                val users = blockedIds.map { userId ->

                    val username = try {
                        container.getUserProfile(userId)
                            ?.username
                            ?.takeIf { it.isNotBlank() }
                            ?: "Unavailable account"

                    } catch (e: CancellationException) {
                        throw e

                    } catch (e: Exception) {
                        Log.w(
                            "BlockedUsersViewModel",
                            "Could not load blocked account profile",
                            e
                        )

                        "Unavailable account"
                    }

                    BlockedUserItem(
                        userId = userId,
                        username = username
                    )

                }.sortedBy { it.username.lowercase() }

                if (EhkoCache.activeUser.userId != ownerId) {
                    _uiState.value = BlockedUsersUiState()
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        users = users,
                        isLoading = false,
                        errorMessage = null
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.w(
                    "BlockedUsersViewModel",
                    "Could not load blocked accounts",
                    e
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage =
                            "Could not load blocked accounts."
                    )
                }
            }
        }
    }

    // Removes an existing block relationship.
    fun unblock(userId: String) {
        if (ownerId.isBlank() ||
            EhkoCache.activeUser.userId != ownerId ||
            _uiState.value.isLoading ||
            userId in _uiState.value.unblockingUserIds ||
            _uiState.value.users.none { it.userId == userId }
        ) return

        _uiState.update {
            it.copy(
                unblockingUserIds =
                    it.unblockingUserIds + userId,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                check(EhkoCache.activeUser.userId == ownerId)

                container.userRelationsRepository.unblock(userId)

                if (EhkoCache.activeUser.userId != ownerId) {
                    _uiState.value = BlockedUsersUiState()
                    return@launch
                }

                // Remove the account only after a successful unblock.
                _uiState.update { state ->
                    state.copy(
                        users = state.users.filterNot {
                            it.userId == userId
                        },
                        unblockingUserIds =
                            state.unblockingUserIds - userId
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.w(
                    "BlockedUsersViewModel",
                    "Could not unblock account",
                    e
                )

                _uiState.update {
                    it.copy(
                        unblockingUserIds =
                            it.unblockingUserIds - userId,
                        errorMessage =
                            "Could not unblock this account."
                    )
                }
            }
        }
    }
}
