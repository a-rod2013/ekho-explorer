package com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.viewmodels.BlockedUserItem
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.viewmodels.BlockedUsersUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.viewmodels.BlockedUsersViewModel
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BlockedUsersScreen(
    viewModel: BlockedUsersViewModel
) {
    val uiState by viewModel.uiState
        .collectAsStateWithLifecycle()

    BlockedUsersScreenContent(
        uiState = uiState,
        onUnblock = viewModel::unblock,
        onRetry = viewModel::loadBlockedUsers
    )
}

@Composable
fun BlockedUsersScreenContent(
    uiState: BlockedUsersUiState,
    onUnblock: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    var selectedUser by remember {
        mutableStateOf<BlockedUserItem?>(null)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = dimensions.lg)
    ) {

        // Screen description.
        Text(
            text = "Accounts you have blocked.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(
                vertical = dimensions.md
            )
        )

        // Displays errors without removing the blocked accounts.
        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(
                    vertical = dimensions.sm
                )
            )

            TextButton(
                onClick = onRetry,
                enabled = !uiState.isLoading &&
                    uiState.unblockingUserIds.isEmpty()
            ) {
                Text("Retry")
            }
        }

        when {
            // Loading state.
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(dimensions.xl)
                )
            }

            // Empty state.
            uiState.users.isEmpty() &&
                uiState.errorMessage == null -> {

                Text(
                    text = "No blocked accounts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(dimensions.xl)
                )
            }

            // Displays blocked accounts.
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(
                        items = uiState.users,
                        key = { it.userId }
                    ) { user ->

                        BlockedUserRow(
                            user = user,
                            isUnblocking = user.userId in
                                uiState.unblockingUserIds,
                            onUnblock = {
                                selectedUser = user
                            }
                        )
                    }
                }
            }
        }
    }

    // Confirmation dialog before unblocking an account.
    selectedUser?.let { user ->
        AlertDialog(
            onDismissRequest = {
                selectedUser = null
            },
            title = {
                Text("Unblock account?")
            },
            text = {
                Text(
                    "Are you sure you want to unblock " +
                        "${user.username}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedUser = null
                        onUnblock(user.userId)
                    }
                ) {
                    Text("Unblock")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedUser = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Displays a blocked account and its Unblock button.
@Composable
private fun BlockedUserRow(
    user: BlockedUserItem,
    isUnblocking: Boolean,
    onUnblock: () -> Unit
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    val context = LocalContext.current

    val app = context.applicationContext as? EkhoApp

    // Retrieves the account's profile picture.
    val avatarBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = user.userId
    ) {
        value = null

        if (app != null && user.userId.isNotBlank()) {
            value = try {

                val avatar =
                    app.container.getUserAvatar(user.userId)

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
                    "BlockedUserRow",
                    "Could not load account avatar",
                    e
                )

                null
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimensions.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            dimensions.md
        )
    ) {

        // Account avatar.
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
                    contentDescription =
                        "Default profile picture",
                    modifier = Modifier.fillMaxSize(),
                    tint = colors.textSecondary
                )
            }
        }

        // Account username.
        Text(
            text = user.username,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Right-aligned unblock button.
        OutlinedButton(
            onClick = onUnblock,
            enabled = !isUnblocking
        ) {
            if (isUnblocking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(
                        dimensions.icon
                    ),
                    strokeWidth =
                        androidx.compose.ui.unit.Dp(2f)
                )
            } else {
                Text("Unblock")
            }
        }
    }

    HorizontalDivider(
        color = colors.divider
    )
}
