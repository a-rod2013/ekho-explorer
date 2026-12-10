package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.comp350sec001group2.ekhoexplorer.Business.Gamification.SlotRules

@Composable
internal fun SpinControls(
    isSpinning: Boolean,
    bet: Long,
    balance: Long,
    enabled: Boolean,
    retryPending: Boolean = false,
    onIncreaseBet: (Long) -> Unit,
    onBetAll: () -> Unit,
    onSpin: () -> Unit,
    onResetBet: () -> Unit,
) {
    val canEdit = enabled && !isSpinning && !retryPending
    val canIncrease = canEdit && bet < minOf(balance, SlotRules.MaxBet)
    val minimumBet = if (balance > 0L) 1L else 0L
    val canReset = canEdit && bet != minimumBet

    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val useTallReset =
                maxWidth / 2 >= 8.dp + 6.dp + 4.dp + 144.dp * fontScale

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                Button(
                    onClick = onSpin,
                    enabled = enabled &&
                        !isSpinning &&
                        (retryPending || (bet > 0L && bet <= balance)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 104.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(
                        horizontal = 8.dp,
                        vertical = 12.dp,
                    ),
                ) {
                    Text(
                        text = when {
                            isSpinning -> "Spinning…"
                            retryPending -> "Retry spin"
                            else -> "Spin · $bet"
                        },
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }

                if (useTallReset) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BetGrid(
                            enabled = canIncrease,
                            onIncreaseBet = onIncreaseBet,
                            onBetAll = onBetAll,
                            modifier = Modifier.weight(1f),
                        )

                        ResetBetButton(
                            enabled = canReset,
                            onClick = onResetBet,
                            modifier = Modifier
                                .width(48.dp * fontScale)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BetGrid(
                            enabled = canIncrease,
                            onIncreaseBet = onIncreaseBet,
                            onBetAll = onBetAll,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        ResetBetButton(
                            enabled = canReset,
                            onClick = onResetBet,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        Text(
            text = "Horizontal 2× · Diagonal 3×",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BetGrid(
    enabled: Boolean,
    onIncreaseBet: (Long) -> Unit,
    onBetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BetButton(
                label = "+1",
                enabled = enabled,
                onClick = { onIncreaseBet(1L) },
                modifier = Modifier.weight(1f),
            )

            BetButton(
                label = "+5",
                enabled = enabled,
                onClick = { onIncreaseBet(5L) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BetButton(
                label = "+10",
                enabled = enabled,
                onClick = { onIncreaseBet(10L) },
                modifier = Modifier.weight(1f),
            )

            BetButton(
                label = "All",
                enabled = enabled,
                onClick = onBetAll,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ResetBetButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = "Reset bet to the minimum"
            },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(
            horizontal = 2.dp,
            vertical = 8.dp,
        ),
    ) {
        Text(
            text = "Reset",
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BetButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(
            horizontal = 2.dp,
            vertical = 8.dp,
        ),
    ) {
        Text(
            text = label,
            maxLines = 1,
        )
    }
}
