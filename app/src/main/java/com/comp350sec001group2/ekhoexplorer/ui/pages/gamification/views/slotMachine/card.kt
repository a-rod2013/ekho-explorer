package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SlotMachineCard(
    chosenMessage: String,
    isSpinning: Boolean,
    reelPositions: List<Animatable<Float, AnimationVector1D>>,
    reelStrips: List<List<Int>>,
    winningLine: List<Int>? = null,
) {
    val colors = MaterialTheme.colorScheme
    val frameColor by animateColorAsState(
        targetValue = if (isSpinning) colors.primary else colors.outlineVariant,
        animationSpec = tween(250), label = "Reel frame",
    )
    Surface(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp), color = colors.surface,
        border = BorderStroke(1.dp, frameColor),
    ) {
        Column(
            modifier = Modifier.background(Brush.verticalGradient(
                listOf(colors.primaryContainer.copy(alpha = 0.3f), colors.surface),
            )).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(chosenMessage, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, color = colors.primary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(SlotReelCount) { index ->
                    NatureReel(
                        position = reelPositions[index], symbols = reelStrips[index],
                        reelNumber = index + 1, isSpinning = isSpinning,
                        winningRow = winningLine?.get(index), modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
