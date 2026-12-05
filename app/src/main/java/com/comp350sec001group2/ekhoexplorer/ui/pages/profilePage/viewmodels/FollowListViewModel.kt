package com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels

import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Determines which follow list is currently displayed.
enum class FollowListType {
    FOLLOWERS,
    FOLLOWING
}

// Represents an individual user in a follow list.
data class FollowListItem(
    val userId: String,
    val username: String
)

// State for the followers/following screen.
data class FollowListUiState(
    val selectedTab: FollowListType = FollowListType.FOLLOWERS,
    val users: List<FollowListItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class FollowListViewModel(
    private val container: AppContainer,
    private val userId: String,
    initialTab: FollowListType
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FollowListUiState(selectedTab = initialTab)
    )

    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadUsers(initialTab)
    }

    // Changes the currently displayed list.
    fun selectTab(tab: FollowListType) {
        if (_uiState.value.selectedTab == tab) return

        loadUsers(tab)
    }

    // Reloads the currently selected list.
    fun refresh() {
        loadUsers(_uiState.value.selectedTab)
    }

    // Determines whether the signed-in user can view this account's follow lists.
    private suspend fun canViewFollowLists(): Boolean {
        val me = EhkoCache.activeUser

        if (!me.isSignedIn) return false

        // Users can always view their own lists.
        if (me.userId == userId) return true

        // Retrieve the target account's privacy settings.
        val profile = container.getUserProfile(userId)
            ?: return false

        // Public accounts allow access to their follow lists.
        if (!profile.isPrivate) return true

        // Private accounts require an approved follow relationship.
        return container.followRepository.isFollowing(userId)
    }

    // Retrieves users belonging to the selected follow list.
    private fun loadUsers(tab: FollowListType) {
        loadJob?.cancel()

        _uiState.value = FollowListUiState(
            selectedTab = tab,
            isLoading = true
        )

        loadJob = viewModelScope.launch {
            try {
                // Verify permission before retrieving either follow list.
                if (!canViewFollowLists()) {
                    _uiState.value = FollowListUiState(
                        selectedTab = tab,
                        isLoading = false,
                        errorMessage = "This account is private."
                    )

                    return@launch
                }

                val userIds = when (tab) {
                    FollowListType.FOLLOWERS ->
                        container.followRepository.getFollowerIds(userId)

                    FollowListType.FOLLOWING ->
                        container.followRepository.getFollowingIds(userId)
                }

                val users = userIds.distinct().mapNotNull { id ->
                    val profile = container.getUserProfile(id)

                    profile?.let {
                        FollowListItem(
                            userId = id,
                            username = it.username
                        )
                    }
                }.sortedBy { it.username.lowercase() }

                _uiState.value = FollowListUiState(
                    selectedTab = tab,
                    users = users,
                    isLoading = false
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.w(
                    "FollowListViewModel",
                    "Could not load follow list",
                    e
                )

                _uiState.value = FollowListUiState(
                    selectedTab = tab,
                    isLoading = false,
                    errorMessage = "Could not load users."
                )
            }
        }
    }
}
