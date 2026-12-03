
package com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Information displayed for an incoming follow request.
data class IncomingFollowRequestItem(
    val requesterId: String,
    val username: String,
    val eventId: String
)

// State for the incoming follow requests interface.
data class FollowRequestsUiState(
    val requests: List<IncomingFollowRequestItem> = emptyList(),
    val isLoading: Boolean = false,
    val processingRequesterId: String? = null,
    val errorMessage: String? = null
)

class FollowRequestsViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _uiState = MutableStateFlow(FollowRequestsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadRequests()
    }

    // Retrieves requests received by the currently signed-in user.
    fun loadRequests() {
        val user = EhkoCache.activeUser

        if (!user.isSignedIn) {
            _uiState.value = FollowRequestsUiState()
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val requests =
                    container.followRepository.getIncomingFollowRequests()

                // Resolve each requester ID to its username.
                val items = requests.map { request ->
                    val profile = container.getUserProfile(request.followerId)

                    IncomingFollowRequestItem(
                        requesterId = request.followerId,
                        username = profile?.username ?: "Unknown user",
                        eventId = request.eventId
                    )
                }

                if (EhkoCache.activeUser.userId == user.userId) {
                    _uiState.value = _uiState.value.copy(
                        requests = items,
                        isLoading = false
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FollowRequestsViewModel", "Could not load requests", e)

                if (EhkoCache.activeUser.userId == user.userId) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Could not load follow requests."
                    )
                }
            }
        }
    }

    // Approves a specific pending request.
    fun approveRequest(requesterId: String, eventId: String) {
        processRequest(requesterId, eventId, approve = true)
    }

    // Rejects a specific pending request.
    fun rejectRequest(requesterId: String, eventId: String) {
        processRequest(requesterId, eventId, approve = false)
    }

    // Processes only the selected request and its original event ID.
    private fun processRequest(
        requesterId: String,
        eventId: String,
        approve: Boolean
    ) {
        val user = EhkoCache.activeUser

        if (!user.isSignedIn ||
            eventId.isBlank() ||
            _uiState.value.processingRequesterId != null ||
            _uiState.value.isLoading ||
            _uiState.value.requests.none {
                it.requesterId == requesterId && it.eventId == eventId
            }
        ) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                processingRequesterId = requesterId,
                errorMessage = null
            )

            try {
                if (approve) {
                    container.followRepository.approveFollowRequest(
                        requesterId = requesterId,
                        eventId = eventId
                    )
                } else {
                    container.followRepository.rejectFollowRequest(
                        requesterId = requesterId,
                        eventId = eventId
                    )
                }

                if (EhkoCache.activeUser.userId == user.userId) {
                    _uiState.value = _uiState.value.copy(
                        requests = _uiState.value.requests.filterNot {
                            it.requesterId == requesterId &&
                                it.eventId == eventId
                        }
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FollowRequestsViewModel", "Could not process request", e)

                if (EhkoCache.activeUser.userId == user.userId) {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "Could not process follow request."
                    )
                }
            } finally {
                if (EhkoCache.activeUser.userId == user.userId) {
                    _uiState.value = _uiState.value.copy(
                        processingRequesterId = null
                    )
                }
            }
        }
    }
}

// Creates the ViewModel using the existing application container.
val followRequestsViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        FollowRequestsViewModel(app.container)
    }
}
