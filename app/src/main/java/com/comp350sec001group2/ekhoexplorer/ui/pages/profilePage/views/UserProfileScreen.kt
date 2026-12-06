package com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.views

import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListType
import androidx.compose.ui.platform.testTag
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.Post
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.components.CommentsSheet
import com.comp350sec001group2.ekhoexplorer.ui.components.LocalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.components.PostCard
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.ProfileUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.UserProfileViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.UserProfileViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import java.nio.ByteBuffer
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton

@Composable
fun UserProfileScreen(
    userId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSpeciesCards: () -> Unit = {},
    onOpenFollowList: (String, FollowListType) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val app = context.applicationContext as EkhoApp

    val viewModel: UserProfileViewModel = viewModel(
        factory = UserProfileViewModelFactory(userId, app.container)
    )

    val uiState = viewModel.uiState
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    var selectedPost by remember { mutableStateOf<Post?>(null) }
    var commentsPostId by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalPhotoLoader provides viewModel.photos) {
        UserProfileScreenContent(
            uiState = uiState,
            onBack = onBack,
            onPostClick = { post -> selectedPost = post },
            onOpenSpeciesCards = onOpenSpeciesCards,
            modifier = modifier,
            canFollow = viewModel.canFollow,
            onToggleFollow = viewModel::toggleFollow,
            canInteract = activeUser.canInteract,
            onOpenFollowList = { listType ->
                onOpenFollowList(uiState.username, listType)
            },
            canBlock = activeUser.isSignedIn &&
                activeUser.canInteract &&
                userId.isNotBlank() &&
                activeUser.userId != userId &&
                userId !in activeUser.blockedUserIds,

            isBlocking = viewModel.isBlocking,

            onBlockUser = {
                viewModel.blockUser(onSuccess = onBack)
            },
            canUnhide = activeUser.canInteract &&
                userId.isNotBlank() &&
                activeUser.userId != userId &&
                userId in activeUser.hiddenUserIds &&
                userId !in activeUser.blockedUserIds,

            isUnhiding = viewModel.isUnhiding,
            onUnhideUser = viewModel::unhideUserPosts,
            onPostNotificationsChange = viewModel::setPostNotificationsEnabled,
        )

        viewModel.blockErrorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = viewModel::clearBlockError,
                title = {
                    Text("Unable to block account")
                },
                text = {
                    Text(message)
                },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::clearBlockError
                    ) {
                        Text("OK")
                    }
                }
            )
        }

        // Displays an error if unhiding the account fails.
        viewModel.unhideErrorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = viewModel::clearUnhideError,
                title = {
                    Text("Unable to unhide account")
                },
                text = {
                    Text(message)
                },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::clearUnhideError
                    ) {
                        Text("OK")
                    }
                }
            )
        }

        selectedPost?.let { selected ->
            val post = uiState.posts.firstOrNull {
                it.id == selected.id
            } ?: selected

            Dialog(onDismissRequest = { selectedPost = null }) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(AppStyle.dimens.radiusMd),
                    color = AppStyle.colors.background
                ) {
                    PostCard(
                        post = post,
                        onVote = { vote ->
                            viewModel.onPostVote(post.id, vote)
                        },
                        isOwner = false,
                        onOpenComments = {
                            selectedPost = null
                            commentsPostId = post.id
                        },
                        onDelete = {},
                        onHideUser = {},
                        onBlockUser = {}
                    )
                }
            }
        }

        commentsPostId?.let { postId ->
            CommentsSheet(
                postId = postId,
                onDismiss = { commentsPostId = null },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreenContent(
    uiState: ProfileUiState,
    onBack: () -> Unit,
    onPostClick: (Post) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSpeciesCards: () -> Unit = {},
    canFollow: Boolean = false,
    onToggleFollow: () -> Unit = {},
    canInteract: Boolean = true,
    onOpenFollowList: (FollowListType) -> Unit = {},
    canBlock: Boolean = false,
    isBlocking: Boolean = false,
    onBlockUser: () -> Unit = {},
    canUnhide: Boolean = false,
    isUnhiding: Boolean = false,
    onUnhideUser: () -> Unit = {},
    onPostNotificationsChange: (Boolean) -> Unit = {},
) {

    var showBlockConfirmation by remember {
        mutableStateOf(false)
    }

    // Follow lists are only visible to approved followers of private accounts.
    val canViewFollowLists =
        canInteract &&
            !uiState.isLoading &&
            uiState.username.isNotBlank() &&
            (!uiState.targetAccountPrivate || uiState.isFollowing == true)

    // Confirms that the viewer intends to block this account.
    if (showBlockConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showBlockConfirmation = false
            },
            title = {
                Text("Block ${uiState.username}?")
            },
            text = {
                Text(
                    "Their posts and comments will be hidden. " +
                        "If you follow this account, you will also " +
                        "automatically unfollow them. " +
                        "You can unblock this account at any time " +
                        "from Settings."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockConfirmation = false
                        onBlockUser()
                    },
                    enabled = canBlock && !isBlocking
                ) {
                    Text(
                        text = "Block",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBlockConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppStyle.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.username.isNotBlank()) uiState.username else "Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppStyle.colors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppStyle.colors.textPrimary
                        )
                    }
                },

                actions = {

                    // Only displays the unhide button for hidden accounts.
                    if (
                        (canUnhide || isUnhiding) &&
                        !uiState.isLoading &&
                        uiState.username.isNotBlank()
                    ) {
                        IconButton(
                            onClick = onUnhideUser,
                            enabled = canUnhide &&
                                !isUnhiding &&
                                !isBlocking
                        ) {
                            if (isUnhiding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = AppStyle.colors.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = "Unhide posts",
                                    tint = AppStyle.colors.textPrimary
                                )
                            }
                        }
                    }

                    // Block button
                    if (
                        (canBlock || isBlocking) &&
                        !uiState.isLoading &&
                        uiState.username.isNotBlank()
                    ) {
                        IconButton(
                            onClick = {
                                showBlockConfirmation = true
                            },
                            enabled = canBlock &&
                                !isBlocking &&
                                !isUnhiding
                        ) {
                            if (isBlocking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = AppStyle.colors.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = "Block account",
                                    tint = AppStyle.colors.textPrimary
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppStyle.colors.background
                )
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = AppStyle.dimens.lg)
        ) {
            // Profile header (Read-only, no editing or avatar picker)
            item(span = { GridItemSpan(3) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppStyle.dimens.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatarBitmap = uiState.avatarBitmap
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = "Profile picture",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Default profile picture",
                                modifier = Modifier.fillMaxSize(),
                                tint = AppStyle.colors.textSecondary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = AppStyle.dimens.md),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = AppStyle.colors.textPrimary
                        )

                        Text(
                            text = "@${uiState.username}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppStyle.colors.textSecondary
                        )

                        if (uiState.joinDate.isNotBlank()) {
                            Text(
                                text = "Explorer since ${uiState.joinDate}",
                                modifier = Modifier.padding(top = AppStyle.dimens.sm),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppStyle.colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Profile statistics
            item(span = { GridItemSpan(3) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppStyle.dimens.lg),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStat(
                        count = uiState.followerCount,
                        label = "Followers",
                        modifier = Modifier.clickable(
                            enabled = canViewFollowLists,
                            onClick = {
                                onOpenFollowList(FollowListType.FOLLOWERS)
                            }
                        )
                    )

                    ProfileStat(
                        count = uiState.followingCount,
                        label = "Following",
                        modifier = Modifier.clickable(
                            enabled = canViewFollowLists,
                            onClick = {
                                onOpenFollowList(FollowListType.FOLLOWING)
                            }
                        )
                    )

                    if (!uiState.journalPrivate) {
                        uiState.verifiedSpecies?.let { verified ->
                            ProfileStat(
                                count = verified,
                                label = "Verified species",
                                modifier = Modifier.testTag("profile-verified-species")
                            )
                        }
                    }
                }
            }

            // Species cards access
            item(span = { GridItemSpan(3) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppStyle.dimens.sm),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        uiState.journalPrivate -> Text(
                            text = "This journal is private",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppStyle.colors.textSecondary,
                            modifier = Modifier.testTag("profile-journal-private")
                        )

                        uiState.verifiedSpecies != null -> OutlinedButton(
                            onClick = onOpenSpeciesCards,
                            modifier = Modifier.testTag("species-cards-button")
                        ) {
                            Text("Species cards")
                        }
                    }
                }
            }

            if (canFollow && !uiState.isLoading && uiState.errorMessage == null) {
                item(span = { GridItemSpan(3) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppStyle.dimens.lg)
                            .padding(top = AppStyle.dimens.md)
                    ) {

                        // Check whether the follow relationship has finished loading.
                        val relationshipLoaded =
                            uiState.isFollowing != null &&
                                uiState.isFollowRequestPending != null

                        // Display Following for approved followers.
                        if (uiState.isFollowing == true) {
                            OutlinedButton(
                                onClick = onToggleFollow,
                                enabled = relationshipLoaded &&
                                    !uiState.isUpdatingFollow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Following")
                            }

                            // Display Requested while waiting for approval.
                        } else if (uiState.isFollowRequestPending == true) {
                            OutlinedButton(
                                onClick = onToggleFollow,
                                enabled = relationshipLoaded &&
                                    !uiState.isUpdatingFollow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Requested")
                            }

                            // Display Follow if no relationship exists.
                        } else {
                            Button(
                                onClick = onToggleFollow,
                                enabled = canInteract &&
                                    relationshipLoaded &&
                                    !uiState.isUpdatingFollow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Follow")
                            }
                        }

                        if (uiState.isFollowing == true) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = AppStyle.dimens.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Notify me about new posts",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AppStyle.colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )

                                Switch(
                                    checked = uiState.postNotificationsEnabled == true,
                                    onCheckedChange = onPostNotificationsChange,
                                    enabled =
                                        uiState.postNotificationsEnabled != null &&
                                            !uiState.isSavingPostNotifications &&
                                            !uiState.isUpdatingFollow,
                                )
                            }

                            uiState.postNotificationsErrorMessage?.let { message ->
                                Text(
                                    text = message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        // Display errors from follow-related operations.
                        uiState.followErrorMessage?.let { message ->
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }


            // Read-only Bio
            item(span = { GridItemSpan(3) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppStyle.dimens.lg)
                        .padding(vertical = AppStyle.dimens.xl)
                ) {
                    Text(
                        text = when {
                            uiState.isLoading -> "Loading profile..."
                            uiState.errorMessage != null -> uiState.errorMessage
                            uiState.bio.isBlank() -> "No bio provided."
                            else -> uiState.bio
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppStyle.colors.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }


            // Separate the profile information from the posts.
            item(span = { GridItemSpan(3) }) {
                HorizontalDivider(color = AppStyle.colors.divider)
            }

            // Determine whether the viewer can see the user's posts.
            val canViewPosts =
                !uiState.targetAccountPrivate ||
                    uiState.isFollowing == true

            if (!canViewPosts) {

                // Display a private-account message instead of post thumbnails.
                item(span = { GridItemSpan(3) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppStyle.dimens.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "This Account is Private",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppStyle.colors.textPrimary
                        )

                        Text(
                            text = "Follow this account to see their posts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppStyle.colors.textSecondary,
                            modifier = Modifier.padding(
                                top = AppStyle.dimens.sm
                            )
                        )
                    }
                }

            } else {

                // Display posts for public accounts and approved followers.
                items(
                    items = uiState.posts,
                    key = { post -> post.id }
                ) { post ->
                    UserProfilePostThumbnail(
                        post = post,
                        onClick = { onPostClick(post) }
                    )
                }
            }


            if (uiState.isLoadingPosts) {
                item(span = { GridItemSpan(3) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppStyle.dimens.lg),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = AppStyle.colors.accent
                        )
                    }
                }
            }
        }
    }
}

private sealed interface UserProfileThumbnailState {
    data object Loading : UserProfileThumbnailState
    data class Loaded(val bytes: ByteArray) : UserProfileThumbnailState
    data object Unavailable : UserProfileThumbnailState
}

@Composable
private fun UserProfilePostThumbnail(
    post: Post,
    onClick: () -> Unit
) {
    val photoLoader = LocalPhotoLoader.current
    val context = LocalContext.current

    val photoState by produceState<UserProfileThumbnailState>(
        initialValue = UserProfileThumbnailState.Loading,
        post.id,
        post.photoCount,
        photoLoader
    ) {
        value = UserProfileThumbnailState.Loading

        value = if (post.photoCount > 0) {
            try {
                val bytes = photoLoader.load(post.id, 0, post.photoCount)
                if (bytes != null) UserProfileThumbnailState.Loaded(bytes) else UserProfileThumbnailState.Unavailable
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("UserProfileThumbnail", "Could not load thumbnail for post", e)
                UserProfileThumbnailState.Unavailable
            }
        } else {
            UserProfileThumbnailState.Unavailable
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(AppStyle.colors.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            post.photoCount > 0 && photoState is UserProfileThumbnailState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = AppStyle.colors.accent,
                    strokeWidth = 2.dp
                )
            }
            photoState is UserProfileThumbnailState.Loaded -> {
                val bytes = (photoState as UserProfileThumbnailState.Loaded).bytes
                val request = remember(context, bytes, post.id, post.photoCount) {
                    ImageRequest.Builder(context)
                        .data(ByteBuffer.wrap(bytes))
                        .memoryCacheKey("photo:${post.id}:0:${post.photoCount}:${bytes.contentHashCode()}")
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = post.caption,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            post.photoCount == 0 && post.imageUrls.isNotEmpty() -> {
                AsyncImage(
                    model = post.imageUrls.first(),
                    contentDescription = post.caption,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                Text(
                    text = if (post.photoCount > 0) "Photo unavailable" else "No image",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppStyle.colors.textSecondary
                )
            }
        }
    }
}
