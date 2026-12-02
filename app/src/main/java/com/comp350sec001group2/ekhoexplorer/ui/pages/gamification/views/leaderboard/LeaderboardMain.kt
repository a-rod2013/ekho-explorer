package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.leaderboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.TokenLeader
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.LeaderboardUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.LeaderboardViewModel

@Composable
internal fun LeaderboardDetails(
    modifier: Modifier = Modifier,
    pauseUpdates: Boolean = false,
) {
    val app = LocalContext.current.applicationContext as EkhoApp
    val factory = remember(app) {
        viewModelFactory {
            initializer { LeaderboardViewModel(app.container.gamificationRepository) }
        }
    }
    val leaderboard: LeaderboardViewModel = viewModel(factory = factory)
    val state by leaderboard.uiState.collectAsStateWithLifecycle()
    // Keep ranks and balances in place until the reel animation finishes.
    val displayedState = remember { mutableStateOf(state) }
    if (!pauseUpdates) displayedState.value = state

    LeaderboardContent(
        state = displayedState.value,
        onRetry = { if (!pauseUpdates) leaderboard.retry() },
        modifier = modifier,
    )
}

@Composable
internal fun LeaderboardContent(
    state: LeaderboardUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.widthIn(max = 420.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Token leaderboard",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Top 10 explorers by current token balance",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                state.currentUserId == null -> Text("Sign in to see the leaderboard.")
                state.error != null -> {
                    Text(state.error, color = colors.error)
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
                state.entries.isEmpty() -> Text("No token balances yet. Claim tokens to get started!")
                else -> state.entries.forEachIndexed { index, entry ->
                    val isYou = entry.userId == state.currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${index + 1}.",
                            modifier = Modifier.widthIn(min = 28.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = "@${entry.username}" + if (isYou) " (you)" else "",
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (isYou) FontWeight.Bold else FontWeight.Normal,
                            color = if (isYou) colors.primary else colors.onSurface,
                        )
                        Text(
                            text = "${entry.balance} tokens",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun LeaderboardPreview() {
    MaterialTheme {
        LeaderboardContent(
            state = LeaderboardUiState(
                currentUserId = "me",
                entries = listOf(
                    TokenLeader("first", "ForestExplorer", 240L),
                    TokenLeader("me", "NatureFan", 120L),
                    TokenLeader("third", "TrailWalker", 84L),
                ),
            ),
            onRetry = {},
        )
    }
}
