package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.GamificationLogic
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.SlotUiState
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.viewmodels.SlotViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine.SlotMachineCard
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine.SlotReelCount
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine.SpinControls
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.tokens.TokenDetails
import com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.leaderboard.LeaderboardDetails
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.style.TextAlign

@Composable
fun GamificationMain(
    modifier: Modifier = Modifier,
    onSpin: () -> Unit = {},
) {
    val isOnline = rememberIsOnline()

    if (!isOnline) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "A network connection is required to play games.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    val app = LocalContext.current.applicationContext as EkhoApp

    val factory = remember(app) {
        viewModelFactory {
            initializer {
                SlotViewModel(
                    repository = app.container.gamificationRepository,
                    saved = createSavedStateHandle(),
                )
            }
        }
    }

    val slots: SlotViewModel = viewModel(factory = factory)
    val logic: GamificationLogic = viewModel()
    val chosenMessage = remember(logic) { logic.chooseMessage() }
    val state by slots.uiState.collectAsStateWithLifecycle()
    val latestOnSpin by rememberUpdatedState(onSpin)
    // Freeze immediately on the tap, before wallet listeners can show the result.
    var pauseWalletUpdates by remember { mutableStateOf(state.busy) }
    LaunchedEffect(state.busy) {
        pauseWalletUpdates = state.busy
    }

    val id = state.animationId
    val positions = remember(id) {
        List(SlotReelCount) { Animatable(0f) }
    }

    val strips = remember(id, state.board) {
        List(SlotReelCount) { column ->
            val old = state.board.map { it[column] }

            if (id == null) {
                old
            } else {
                old +
                    List(8) { (it + column * 3) % 8 } +
                    requireNotNull(state.result).board.map { it[column] }
            }
        }
    }

    LaunchedEffect(id) {
        if (id != null) {
            coroutineScope {
                positions.forEachIndexed { index, position ->
                    launch {
                        position.animateTo(
                            targetValue = strips[index].size * 3f + 12f,
                            animationSpec = tween(
                                durationMillis = 1_500 + index * 350,
                                easing = FastOutSlowInEasing,
                            ),
                        )
                    }
                }
            }

            slots.finishAnimation(id)
            latestOnSpin()
        }
    }

    GamificationContent(
        chosenMessage = chosenMessage,
        state = state,
        reelPositions = positions,
        reelStrips = strips,
        onSpin = {
            slots.spin()
            pauseWalletUpdates = slots.uiState.value.busy
        },
        onIncreaseBet = slots::increaseBet,
        onBetAll = slots::betAll,
        onResetBet = slots::resetBet,
        onRetry = slots::retryBalance,
        modifier = modifier,
        pauseWalletUpdates = pauseWalletUpdates || state.busy,
    )
}

@Composable
private fun GamificationContent(
    chosenMessage: String,
    state: SlotUiState,
    reelPositions: List<Animatable<Float, AnimationVector1D>>,
    reelStrips: List<List<Int>>,
    onSpin: () -> Unit,
    onIncreaseBet: (Long) -> Unit,
    onBetAll: () -> Unit,
    onRetry: () -> Unit,
    onResetBet: () -> Unit,
    modifier: Modifier = Modifier,
    pauseWalletUpdates: Boolean = state.busy,
    tokenContent: @Composable (Boolean) -> Unit = { paused -> TokenDetails(pauseUpdates = paused) },
    leaderboardContent: @Composable (Boolean) -> Unit = { paused -> LeaderboardDetails(pauseUpdates = paused) },
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            tokenContent(pauseWalletUpdates)
            leaderboardContent(pauseWalletUpdates)

            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Nature slots",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    text = "Take a little break in the wild.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }

            SlotMachineCard(
                chosenMessage = chosenMessage,
                isSpinning = state.busy,
                reelPositions = reelPositions,
                reelStrips = reelStrips,
                winningLine = if (state.busy) {
                    null
                } else {
                    state.result?.winningLine
                },
            )

            SpinControls(
                isSpinning = state.busy,
                bet = state.bet,
                balance = state.balance,
                enabled = state.ready,
                retryPending = state.retryPending,
                onSpin = onSpin,
                onIncreaseBet = onIncreaseBet,
                onBetAll = onBetAll,
                onResetBet = onResetBet,
            )

            val result = state.result

            if (!state.busy && result != null) {
                val message = if (result.payout == 0L) {
                    "No match. ${result.bet} tokens spent."
                } else {
                    val kind = if (
                        result.winningLine?.distinct()?.size == 1
                    ) {
                        "Horizontal"
                    } else {
                        "Diagonal"
                    }

                    "$kind match! ${result.payout} tokens returned (+${result.net} net)."
                }

                Text(
                    text = message,
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                )
            }

            state.error?.let { message ->
                Text(
                    text = message,
                    color = colors.error,
                )
            }

            if (state.retryPending) {
                Text(
                    text = "Retry confirms the same spin and cannot charge it twice.",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else if (!state.ready) {
                TextButton(onClick = onRetry) {
                    Text("Reload tokens / sign in to play")
                }
            }
        }
    }
}

@Preview(
    name = "Nature slots - light",
    showBackground = true,
    widthDp = 360,
    heightDp = 850,
)
@Composable
private fun GamificationMainLightPreview() {
    MaterialTheme {
        GamificationPreviewContent()
    }
}

@Preview(
    name = "Nature slots - dark",
    showBackground = true,
    widthDp = 360,
    heightDp = 850,
)
@Composable
private fun GamificationMainDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        GamificationPreviewContent()
    }
}

@Composable
private fun GamificationPreviewContent() {
    val state = SlotUiState(
        balance = 120L,
        bet = 5L,
        ready = true,
    )

    val positions = remember {
        List(SlotReelCount) { Animatable(0f) }
    }

    GamificationContent(
        chosenMessage = "A LITTLE WILD LUCK?",
        state = state,
        reelPositions = positions,
        reelStrips = List(3) { column ->
            state.board.map { it[column] }
        },
        onSpin = {},
        onIncreaseBet = {},
        onBetAll = {},
        onRetry = {},
        onResetBet = {},
        tokenContent = { _ ->
            Text(
                text = "YOUR TOKENS · 120",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        leaderboardContent = { _ -> Text("Token leaderboard · Top 10 explorers") },
    )
}

@Composable
private fun rememberIsOnline(): Boolean {
    val context = LocalContext.current.applicationContext
    val manager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    val online by produceState(initialValue = false, manager) {
        fun hasInternet(capabilities: NetworkCapabilities?): Boolean =
            capabilities?.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET
            ) == true && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED
            )

        value = hasInternet(
            manager.getNetworkCapabilities(manager.activeNetwork)
        )

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities,
            ) {
                value = hasInternet(capabilities)
            }

            override fun onLost(network: Network) {
                value = false
            }
        }

        manager.registerDefaultNetworkCallback(callback)

        awaitDispose {
            manager.unregisterNetworkCallback(callback)
        }
    }

    return online
}
