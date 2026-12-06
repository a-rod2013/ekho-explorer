package com.comp350sec001group2.ekhoexplorer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.AppContainer
import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreException
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.CommentsViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.commentsViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.launch

/** Opens the original post and its comments from a notification. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationPostSheet(
    postId: String,
    onDismiss: () -> Unit,
    onUserClick: (String) -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as EkhoApp

    val details: NotificationPostViewModel = viewModel(
        key = "notification_post_$postId",
        factory = viewModelFactory {
            initializer {
                NotificationPostViewModel(postId, app.container)
            }
        },
    )

    val comments: CommentsViewModel = viewModel(
        key = "comments_$postId",
        factory = commentsViewModelFactory(postId),
    )

    val commentsState by comments.uiState.collectAsStateWithLifecycle()

    // Refresh when the sheet opens, including when reopening an older notification.
    LaunchedEffect(postId) {
        details.reload()
    }

    // Refresh the post's comment count after a successful send.
    var wasSending by androidx.compose.runtime.remember(postId) {
        mutableStateOf(false)
    }

    LaunchedEffect(commentsState.isSending) {
        if (wasSending &&
            !commentsState.isSending &&
            commentsState.error == null
        ) {
            details.refresh()
        }
        wasSending = commentsState.isSending
    }

    CompositionLocalProvider(
        LocalPhotoLoader provides app.container.photoRepository,
    ) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            ),
            containerColor = AppStyle.colors.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.95f),
            ) {
                val post = details.post

                when {
                    details.isLoading -> {
                        InfoMessage("Loading post…")
                    }

                    post == null -> {
                        InfoMessage(
                            if (details.error != null) {
                                "Could not load this post."
                            } else {
                                "This post is no longer available."
                            },
                        )

                        if (details.error != null) {
                            TextButton(onClick = details::reload) {
                                Text("Retry")
                            }
                        }
                    }

                    else -> {
                        CommentsContent(
                            uiState = commentsState,
                            onVote = comments::onVote,
                            onSend = comments::onSend,
                            onLoadMore = comments::loadMore,
                            onReply = comments::onReply,
                            onCancelReply = comments::onCancelReply,
                            onDraftChanged = comments::onDraftChanged,
                            onUserClick = onUserClick,
                            modifier = Modifier.fillMaxSize(),
                            headerContent = {
                                PostCard(
                                    post = post,
                                    onVote = details::onVote,
                                    onUserClick = onUserClick,
                                    showMenu = false,
                                    onOpenComments = {
                                        // Comments are directly below this post.
                                    },
                                )

                                details.error?.let { message ->
                                    Text(
                                        text = message,
                                        style = AppStyle.type.caption,
                                        color = AppStyle.colors.textSecondary,
                                        modifier = Modifier.padding(
                                            AppStyle.dimens.lg,
                                        ),
                                    )
                                    TextButton(
                                        onClick = details::refresh,
                                    ) {
                                        Text("Refresh post")
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Loads a post independently of feed paging and handles voting. */
private class NotificationPostViewModel(
    private val postId: String,
    private val container: AppContainer,
) : ViewModel() {

    var post by mutableStateOf<Post?>(null)
        private set

    var isLoading by mutableStateOf(true)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    private var isBusy = false

    fun reload() = load(showLoading = true)

    fun refresh() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        if (isBusy) return
        isBusy = true

        if (showLoading) isLoading = true
        error = null

        viewModelScope.launch {
            try {
                post = container.getPost(postId)
            } catch (e: FirestoreException) {
                error = "Could not refresh the post. Please try again."
            } finally {
                isLoading = false
                isBusy = false
            }
        }
    }

    fun onVote(vote: Vote) {
        if (isBusy || post == null || vote == Vote.NONE) return
        isBusy = true
        error = null

        viewModelScope.launch {
            try {
                container.feedRepository.vote(postId, vote)
            } catch (e: FirestoreException) {
                error = "Could not save your vote. Please try again."
                isBusy = false
                return@launch
            }

            try {
                post = container.getPost(postId)
            } catch (e: FirestoreException) {
                error = "Vote saved. Refresh to update the post."
            } finally {
                isBusy = false
            }
        }
    }
}
