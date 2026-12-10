package com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.views

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels.FollowRequestsUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels.FollowRequestsViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels.IncomingFollowRequestItem
import com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.viewmodels.followRequestsViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

@Composable
fun FollowRequestsScreen(
    onOpenUserProfile: (String) -> Unit,
    viewModel: FollowRequestsViewModel = viewModel(
        factory = followRequestsViewModelFactory
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FollowRequestsScreenContent(
        uiState = uiState,
        onAccept = viewModel::approveRequest,
        onDecline = viewModel::rejectRequest,
        onOpenUserProfile = onOpenUserProfile
    )
}

@Composable
fun FollowRequestsScreenContent(
    uiState: FollowRequestsUiState,
    onAccept: (String, String) -> Unit,
    onDecline: (String, String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = dimensions.lg)
    ) {

        // Displays an error if loading or processing requests fails.
        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = dimensions.md)
            )
        }

        // Displays a loading indicator while retrieving requests.
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(dimensions.lg)
            )

            // Displays a message when no requests are pending.
        } else if (uiState.requests.isEmpty()) {
            Text(
                text = "You have no pending follow requests.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = dimensions.lg)
            )

            // Displays all pending follow requests.
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.requests,
                    key = { it.requesterId }
                ) { request ->

                    FollowRequestRow(
                        request = request,
                        isProcessing = uiState.processingRequesterId != null,
                        onAccept = {
                            onAccept(
                                request.requesterId,
                                request.eventId
                            )
                        },
                        onDecline = {
                            onDecline(
                                request.requesterId,
                                request.eventId
                            )
                        },
                        onClick = {
                            onOpenUserProfile(request.requesterId)
                        }
                    )

                    HorizontalDivider(
                        color = colors.divider
                    )
                }
            }
        }
    }
}

// Displays one incoming follow request and its available actions.
@Composable
private fun FollowRequestRow(
    request: IncomingFollowRequestItem,
    isProcessing: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onClick: () -> Unit
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    val context = LocalContext.current
    val app = context.applicationContext as? EkhoApp

    val avatarBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = request.requesterId
    ) {
        value = null

        if (app != null && request.requesterId.isNotBlank()) {
            value = try {
                val avatar = app.container.getUserAvatar(
                    request.requesterId
                )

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
                    "FollowRequestRow",
                    "Could not load requester avatar",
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
            .padding(vertical = dimensions.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensions.md)
    ) {


        // Displays the requesting account's profile picture.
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
                    contentDescription = "Profile picture of ${request.username}",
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

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "@${request.username}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )

            Text(
                text = "Requested to follow you",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Button(
            onClick = onAccept,
            enabled = !isProcessing
        ) {
            Text("Accept")
        }

        OutlinedButton(
            onClick = onDecline,
            enabled = !isProcessing
        ) {
            Text("Decline")
        }
    }
}
