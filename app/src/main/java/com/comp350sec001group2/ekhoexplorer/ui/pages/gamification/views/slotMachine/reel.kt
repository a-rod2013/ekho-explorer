package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun NatureReel(
    position: Animatable<Float, AnimationVector1D>,
    symbols: List<Int>,
    reelNumber: Int,
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
    winningRow: Int? = null,
    cellHeight: Dp = 72.dp,
) {
    val colors = MaterialTheme.colorScheme
    val cellHeightPx = with(LocalDensity.current) { cellHeight.roundToPx() }
    val darkSurface = colors.surface.luminance() < 0.5f
    val visibleNames = if (isSpinning) "" else {
        val top = position.value.roundToInt().mod(symbols.size)
        (0 until SlotVisibleRows).joinToString { row ->
            slotSymbols[symbols[(top + row) % symbols.size]].name
        }
    }
    Box(
        modifier = modifier.height(cellHeight * SlotVisibleRows)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.35f))
            .clearAndSetSemantics {
                contentDescription = if (isSpinning) "Reel $reelNumber" else
                    "Reel $reelNumber, top to bottom: $visibleNames"
                stateDescription = if (isSpinning) "Spinning" else "Stopped"
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .offset { IntOffset(0, -((position.value % symbols.size) * cellHeightPx).roundToInt()) }
                .wrapContentHeight(align = Alignment.Top, unbounded = true),
        ) {
            repeat(symbols.size + SlotVisibleRows) { row ->
                val symbol = slotSymbols[symbols[row % symbols.size]]
                val tint = if (darkSurface) lerp(symbol.color, Color.White, 0.45f) else symbol.color
                Box(
                    modifier = Modifier.fillMaxWidth().height(cellHeight).padding(5.dp)
                        .clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.09f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(symbol.icon, contentDescription = null, modifier = Modifier.size(38.dp), tint = tint)
                }
            }
        }
        if (!isSpinning && winningRow != null) {
            Box(Modifier.fillMaxWidth().offset(y = cellHeight * winningRow)
                .height(cellHeight).padding(5.dp)
                .border(BorderStroke(2.dp, colors.primary), RoundedCornerShape(13.dp)))
        }
    }
}
