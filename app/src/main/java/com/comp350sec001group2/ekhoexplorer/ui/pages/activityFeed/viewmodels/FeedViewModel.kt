package com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreErrorKind
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.FeedRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.NotificationRepository
import com.comp350sec001group2.ekhoexplorer.Business.Database.Repositories.UserRelationsRepository
import com.comp350sec001group2.ekhoexplorer.Business.Photos.NoPhotoLoader
import com.comp350sec001group2.ekhoexplorer.Business.Photos.PhotoLoader
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class FeedPagingState(
    val initialLoading: Boolean,
    val refreshing: Boolean,
    val loadingMore: Boolean,
    val hasMore: Boolean,
)

class FeedViewModel(
    private val repository: FeedRepository,
    private val relations: UserRelationsRepository,
    notifications: NotificationRepository,
    /** Where the feed's photo carousels get stored photos from. */
    val photos: PhotoLoader = NoPhotoLoader,
) : ViewModel() {

    /** Unread regular notifications plus pending follow requests, for the bell badge. */
    val unreadNotifications: StateFlow<Int> =
        notifications.badgeCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val query = MutableStateFlow("")
    private val error = MutableStateFlow<FirestoreErrorKind?>(null)
    private val refreshing = MutableStateFlow(false)
    private val loading = MutableStateFlow(true)
    private val loadingMore = MutableStateFlow(false)

    private var pageJob: Job? = null

    private val pagingState = combine(
        loading,
        refreshing,
        loadingMore,
        repository.hasMore,
    ) { initial, refresh, more, remaining ->
        FeedPagingState(
            initialLoading = initial,
            refreshing = refresh,
            loadingMore = more,
            hasMore = remaining,
        )
    }


    val uiState: StateFlow<FeedUIState> =
        combine(
            repository.posts,
            query,
            error,
            pagingState,
            EhkoCache.activeUserFlow,
        ) { posts, q, failure, paging, user ->
            FeedUIState(
                posts = posts,
                query = q,
                error = failure,
                isRefreshing = paging.refreshing,
                currentUserId = user.userId,
                currentUserName = user.userName,
                isLoading = paging.initialLoading,
                hasHiddenUsers = user.blockedUserIds.isNotEmpty() ||
                    user.hiddenUserIds.isNotEmpty(),
                isLoadingMore = paging.loadingMore,
                hasMore = paging.hasMore,

                )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedUIState())

    init { loadMore() }

    fun onQueryChange(newQuery: String) { query.value = newQuery }
    /** Allows only one page request at a time. */
    fun loadMore() {
        if (pageJob?.isActive == true || refreshing.value) return

        pageJob = viewModelScope.launch {
            loadingMore.value = true
            error.value = null

            try {
                repository.loadMore()
            } catch (e: FirestoreException) {
                Log.e("FeedPaging", "Feed request failed: ${e.kind}", e)
                error.value = e.kind
            } finally {
                loading.value = false
                loadingMore.value = false
            }
        }
    }
    fun onVote(postId: String, tapped: Vote) = launchGuarded { if (EhkoCache.activeUser.canInteract) repository.vote(postId, tapped) }
    fun onAddPost(caption: String, imageUrls: List<String>) = launchGuarded { if (EhkoCache.activeUser.canInteract) repository.addPost(caption, imageUrls) }
    fun onDeletePost(postId: String) = launchGuarded { repository.deletePost(postId) }
    fun onHideUser(userId: String) = launchGuarded { relations.hidePostsFrom(userId) }
    fun onBlockUser(userId: String) = launchGuarded { relations.block(userId) }

    /** Cancels an unfinished page request before rebuilding the feed. */
    fun onRefresh() {
        if (refreshing.value) return
        refreshing.value = true

        viewModelScope.launch {
            try {
                pageJob?.cancelAndJoin()
                repository.refresh()
                error.value = null
            } catch (e: FirestoreException) {
                Log.e("FeedPaging", "Feed request failed: ${e.kind}", e)
                error.value = e.kind
            } finally {
                loading.value = false
                refreshing.value = false
            }
        }
    }

    private fun launchGuarded(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                error.value = null
            } catch (e: FirestoreException) {
                Log.e("FeedDebug", "Feed operation failed: ${e.kind}", e)
                error.value = e.kind
            }
        }
    }
}

val feedViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        FeedViewModel(
            app.container.feedRepository,
            app.container.userRelationsRepository,
            app.container.notificationRepository,
            app.container.photoRepository,
        )
    }
}
