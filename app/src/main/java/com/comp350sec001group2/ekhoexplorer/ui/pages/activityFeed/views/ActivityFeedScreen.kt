package com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.views

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.SamplePosts
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Vote
import com.comp350sec001group2.ekhoexplorer.ui.components.CommentsSheet
import com.comp350sec001group2.ekhoexplorer.ui.components.EmptyState
import com.comp350sec001group2.ekhoexplorer.ui.components.LocalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.components.PostCard
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.FeedUIState
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.FeedViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.activityFeed.viewmodels.feedViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import com.comp350sec001group2.ekhoexplorer.ui.theme.EkhoExplorerTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

@Composable
fun FeedScreen(
    viewModel: FeedViewModel = viewModel(factory = feedViewModelFactory),
    onAccountClick: () -> Unit = {},
    onSearch: (String) -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onSignOut: (() -> Unit)? = null,
    onUserClick: (userId: String) -> Unit = {},
    onNewPost: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    val unreadNotifications by viewModel.unreadNotifications.collectAsStateWithLifecycle()
    var commentsPostId by rememberSaveable { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalPhotoLoader provides viewModel.photos) {
        FeedScreenContent(
            uiState = uiState,
            onQueryChange = viewModel::onQueryChange,
            onSearch = onSearch,
            onVote = viewModel::onVote,
            onAccountClick = onAccountClick,
            onRefresh = viewModel::onRefresh,
            onLoadMore = viewModel::loadMore,
            onOpenComments = { postId -> commentsPostId = postId },
            onDeletePost = viewModel::onDeletePost,
            onHideUser = viewModel::onHideUser,
            onBlockUser = viewModel::onBlockUser,
            unreadNotifications = unreadNotifications,
            onOpenNotifications = onOpenNotifications,
            onSignOut = onSignOut,
            onUserClick = onUserClick,
            actionButton = {
                if (activeUser.canInteract) {
                    FloatingActionButton(
                        onClick = onNewPost,
                        containerColor = AppStyle.colors.accent,
                        contentColor = AppStyle.colors.onAccent,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "New post")
                    }
                }
            },
        )
    }

    commentsPostId?.let { postId ->
        CommentsSheet(
            postId = postId,
            onDismiss = { commentsPostId = null },
            onUserClick = { userId ->
                if (userId.isNotBlank()) {
                    commentsPostId = null
                    onUserClick(userId)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreenContent(
    uiState: FeedUIState,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onVote: (postId: String, vote: Vote) -> Unit,
    onAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {},
    onOpenComments: (postId: String) -> Unit = {},
    onDeletePost: (postId: String) -> Unit = {},
    onHideUser: (userId: String) -> Unit = {},
    onBlockUser: (userId: String) -> Unit = {},
    unreadNotifications: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onSignOut: (() -> Unit)? = null,
    onNewPost: (() -> Unit)? = null,
    onUserClick: (userId: String) -> Unit = {},
    onLoadMore: () -> Unit = {},
    actionButton: @Composable () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.error) {
        if (uiState.error != null) snackbarHostState.showSnackbar("Something went wrong. Please try again.")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppStyle.colors.background,
        // The header and bottom bar apply their own system-bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = actionButton,


        // COMMENTING OUT SEARCH BAR FOR SPRINT ONE DEMO PURPOSES, DO NOT DELETE
        // topBar = { FeedHeader(query = uiState.query, onQueryChange = onQueryChange, onSearch = onSearch) },

    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                // Nothing to show
                if (uiState.posts.isEmpty() && !uiState.isLoading && !uiState.isRefreshing) {
                    item {
                        val (title, message) = when {
                            uiState.error != null ->
                                "Couldn't load posts" to "Check your connection, then pull down to try again."
                            uiState.hasHiddenUsers ->
                                "No posts available" to
                                    "Posts from accounts you hid or blocked are not shown. Pull down to refresh."
                            else ->
                                "No posts available" to "Check back soon. Pull down to refresh."
                        }
                        EmptyState(title = title, message = message, modifier = Modifier.fillParentMaxSize())
                    }
                }
                items(items = uiState.posts, key = { it.id }) { post ->
                    if (post.isVerification) {
                        com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.VerificationPostCard(
                            post = post,
                            header = {
                                com.comp350sec001group2.ekhoexplorer.ui.components.PostHeaderRow(
                                    avatarUrl = post.avatarUrl,
                                    username = post.username,
                                    userId = post.userId,
                                    onUserClick = onUserClick,
                                ) {
                                    com.comp350sec001group2.ekhoexplorer.ui.components.PostMenu(
                                        username = post.username,
                                        postId = post.id,
                                        isOwner = post.userId.isNotEmpty() && post.userId == uiState.currentUserId,
                                        onDelete = { onDeletePost(post.id) },
                                        onHideUser = { onHideUser(post.userId) },
                                        onBlockUser = { onBlockUser(post.userId) },
                                    )
                                }
                            },
                        )
                        return@items
                    }
                    PostCard(
                        post = post,
                        onVote = { vote -> onVote(post.id, vote) },
                        isOwner = post.userId.isNotEmpty() && post.userId == uiState.currentUserId,
                        onOpenComments = { onOpenComments(post.id) },
                        onDelete = { onDeletePost(post.id) },
                        onHideUser = { onHideUser(post.userId) },
                        onBlockUser = { onBlockUser(post.userId) },
                        onUserClick = onUserClick,
                    )
                }
                if (uiState.posts.isNotEmpty()) {
                    item(key = "feed_pagination") {
                        // This footer is composed as the user approaches the bottom.
                        LaunchedEffect(
                            uiState.posts.size,
                            uiState.posts.lastOrNull()?.id,
                            uiState.isLoading,
                            uiState.isRefreshing,
                            uiState.isLoadingMore,
                            uiState.hasMore,
                            uiState.error,
                        ) {
                            if (uiState.hasMore &&
                                !uiState.isLoading &&
                                !uiState.isRefreshing &&
                                !uiState.isLoadingMore &&
                                uiState.error == null
                            ) {
                                onLoadMore()
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppStyle.dimens.lg),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                uiState.isLoadingMore -> {
                                    CircularProgressIndicator(
                                        color = AppStyle.colors.accent,
                                    )
                                }

                                uiState.isRefreshing -> {
                                    Text(
                                        text = "Refreshing posts…",
                                        style = AppStyle.type.caption,
                                        color = AppStyle.colors.textSecondary,
                                    )
                                }

                                !uiState.hasMore -> {
                                    Text(
                                        text = "You're all caught up.",
                                        style = AppStyle.type.caption,
                                        color = AppStyle.colors.textSecondary,
                                    )
                                }

                                else -> {
                                    TextButton(onClick = onLoadMore) {
                                        Text(
                                            text = if (uiState.error != null) {
                                                "Retry loading posts"
                                            } else {
                                                "Load more posts"
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FeedScreenPreview() {
    EkhoExplorerTheme {
        FeedScreenContent(
            uiState = FeedUIState(posts = SamplePosts.all),
            onQueryChange = {},
            onSearch = {},
            onVote = { _, _ -> },
            onAccountClick = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FeedScreenEmptyPreview() {
    EkhoExplorerTheme {
        FeedScreenContent(
            uiState = FeedUIState(isLoading = false, hasHiddenUsers = true),
            onQueryChange = {},
            onSearch = {},
            onVote = { _, _ -> },
            onAccountClick = {}
        )
    }
}
