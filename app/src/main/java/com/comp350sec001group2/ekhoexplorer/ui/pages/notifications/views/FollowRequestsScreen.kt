package com.comp350sec001group2.ekhoexplorer.ui.pages.notifications.views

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
    viewModel: FollowRequestsViewModel = viewModel(
        factory = followRequestsViewModelFactory
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FollowRequestsScreenContent(
        uiState = uiState,
        onAccept = viewModel::approveRequest,
        onDecline = viewModel::rejectRequest
    )
}

@Composable
fun FollowRequestsScreenContent(
    uiState: FollowRequestsUiState,
    onAccept: (String, String) -> Unit,
    onDecline: (String, String) -> Unit,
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
                        isProcessing =
                            uiState.processingRequesterId != null,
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
    onDecline: () -> Unit
) {
    val colors = AppStyle.colors
    val dimensions = AppStyle.dimens

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimensions.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensions.md)
    ) {

        // Placeholder avatar for the requesting account.
        Icon(
            imageVector = Icons.Filled.AccountCircle,
            contentDescription = null,
            tint = colors.textSecondary
        )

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
