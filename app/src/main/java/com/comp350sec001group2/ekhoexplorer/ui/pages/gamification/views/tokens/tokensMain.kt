package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.tokens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp350sec001group2.ekhoexplorer.R
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.TokenUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.TokenViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.tokenViewModelFactory

@Composable
internal fun TokenDetails(
    modifier: Modifier = Modifier,
    viewModel: TokenViewModel = tokenViewModel(),
    pauseUpdates: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Keep the pre-spin display while Firebase receives the settled balance.
    val displayedState = remember { mutableStateOf(uiState) }
    if (!pauseUpdates) displayedState.value = uiState

    TokenDetailsContent(
        uiState = displayedState.value,
        actionsEnabled = !pauseUpdates,
        onClaim = viewModel::claimTokens,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
private fun tokenViewModel(): TokenViewModel {
    val app = LocalContext.current.applicationContext as EkhoApp
    val factory = remember(app) {
        tokenViewModelFactory(app.container.gamificationRepository)
    }
    return viewModel(factory = factory)
}

@Composable
private fun TokenDetailsContent(
    uiState: TokenUiState,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    actionsEnabled: Boolean = true,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PulsingTokenIcon()

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "YOUR TOKENS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = if (uiState.isLoading) "…" else uiState.balance.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = colors.primaryContainer.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Available to claim (make observations to earn tokens)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = if (uiState.isLoading) {
                            "Loading…"
                        } else if (uiState.claimable == 1L) {
                            "1 token"
                        } else {
                            "${uiState.claimable} tokens"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                }

                Button(
                    onClick = onClaim,
                    enabled = actionsEnabled && uiState.canClaim,
                    modifier = Modifier
                        .widthIn(min = 96.dp)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor = Color.Gray.copy(alpha = 0.18f),
                        disabledContentColor = Color.Gray,
                    ),
                ) {
                    Text(text = if (uiState.isClaiming) "Claiming…" else "Claim")
                }
            }

            uiState.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                TextButton(onClick = onRetry, enabled = actionsEnabled && !uiState.isClaiming) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun PulsingTokenIcon() {
    val colors = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "Token pulse")
    val scale = transition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "Token scale",
    )

    Box(
        modifier = Modifier
            .size(56.dp)
            .background(colors.primaryContainer.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.poker_chip),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
        )
    }
}

@Preview(name = "Tokens - claim available", showBackground = true, widthDp = 360)
@Composable
private fun TokenDetailsAvailablePreview() {
    MaterialTheme {
        TokenDetailsContent(
            uiState = TokenUiState(balance = 120L, claimable = 24L),
            onClaim = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Tokens - nothing to claim", showBackground = true, widthDp = 360)
@Composable
private fun TokenDetailsEmptyPreview() {
    MaterialTheme {
        TokenDetailsContent(
            uiState = TokenUiState(balance = 144L, claimable = 0L),
            onClaim = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Tokens - dark", showBackground = true, widthDp = 360)
@Composable
private fun TokenDetailsDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        TokenDetailsContent(
            uiState = TokenUiState(balance = 120L, claimable = 24L),
            onClaim = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
