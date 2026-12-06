package com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.views

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListItem
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListType
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.profilePage.viewmodels.FollowListViewModel
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun FollowListScreen(
    viewModel: FollowListViewModel,
    username: String,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FollowListScreenContent(
        uiState = uiState,
        username = username,
        onBack = onBack,
        onSelectTab = viewModel::selectTab,
        onRetry = viewModel::refresh,
        onOpenUserProfile = onOpenUserProfile
    )
}

@Composable
fun FollowListScreenContent(
    uiState: FollowListUiState,
    username: String,
    onBack: () -> Unit,
    onSelectTab: (FollowListType) -> Unit,
    onRetry: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Displays the account username and back button.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimensions.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary
                )
            }

            Text(
                text = username,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        }

        // Allows switching between followers and following.
        PrimaryTabRow(
            selectedTabIndex =
                if (uiState.selectedTab == FollowListType.FOLLOWERS) 0 else 1,
            containerColor = colors.background,
            contentColor = colors.accent
        ) {
            Tab(
                selected = uiState.selectedTab == FollowListType.FOLLOWERS,
                onClick = {
                    onSelectTab(FollowListType.FOLLOWERS)
                },
                text = {
                    Text("Followers")
                }
            )

            Tab(
                selected = uiState.selectedTab == FollowListType.FOLLOWING,
                onClick = {
                    onSelectTab(FollowListType.FOLLOWING)
                },
                text = {
                    Text("Following")
                }
            )
        }

        when {
            // Displays a loading indicator.
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(dimensions.xl)
                )
            }

            // Displays an error and allows retrying.
            uiState.errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(dimensions.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = uiState.errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )

                    TextButton(onClick = onRetry) {
                        Text("Retry")
                    }
                }
            }

            // Displays a message if the selected list is empty.
            uiState.users.isEmpty() -> {
                Text(
                    text = if (
                        uiState.selectedTab == FollowListType.FOLLOWERS
                    ) {
                        "No followers yet."
                    } else {
                        "Not following anyone yet."
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(dimensions.xl),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            // Displays all users belonging to the selected list.
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.users,
                        key = { it.userId }
                    ) { user ->
                        FollowListRow(
                            user = user,
                            onClick = {
                                onOpenUserProfile(user.userId)
                            }
                        )
                    }
                }
            }
        }
    }
}

// Displays an individual account in the follow list.
@Composable
private fun FollowListRow(
    user: FollowListItem,
    onClick: () -> Unit
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    val context = LocalContext.current
    val app = context.applicationContext as? EkhoApp

    // Retrieves and decodes the user's profile picture.
    val avatarBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = user.userId
    ) {
        value = null

        if (app != null && user.userId.isNotBlank()) {
            value = try {
                val avatar = app.container.getUserAvatar(user.userId)

                avatar?.let {
                    withContext(Dispatchers.Default) {
                        BitmapFactory.decodeByteArray(
                            it.bytes,
                            0,
                            it.bytes.size
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "FollowListRow",
                    "Could not load user avatar",
                    e
                )
                null
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = dimensions.lg,
                vertical = dimensions.md
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensions.md)
    ) {
        Box(
            modifier = Modifier
                .size(dimensions.avatar)
                .clip(CircleShape)
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = avatarBitmap

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription =
                        "Profile picture of ${user.username}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = "Default profile picture",
                    modifier = Modifier.fillMaxSize(),
                    tint = colors.textSecondary
                )
            }
        }

        Text(
            text = "@${user.username}",
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
