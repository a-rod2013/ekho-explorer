package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val VisibleRows = 4
private const val ReelCount = 3

private data class NatureSymbol(
    val name: String,
    val icon: ImageVector,
    val color: Color,
)

private val natureSymbols = listOf(
    NatureSymbol("Leaf", Icons.Rounded.Eco, Color(0xFF347957)),
    NatureSymbol("Flower", Icons.Rounded.LocalFlorist, Color(0xFFB74B79)),
    NatureSymbol("Tree", Icons.Rounded.Park, Color(0xFF557A36)),
    NatureSymbol("Water", Icons.Rounded.WaterDrop, Color(0xFF3277AB)),
    NatureSymbol("Sun", Icons.Rounded.WbSunny, Color(0xFFA7750B)),
    NatureSymbol("Mountain", Icons.Rounded.Landscape, Color(0xFF66705B)),
    NatureSymbol("Paw", Icons.Rounded.Pets, Color(0xFF936346)),
    NatureSymbol("Moon", Icons.Rounded.NightsStay, Color(0xFF7560AB)),
)

/**
 * Four visible rows, three reels, and eight distinct Material nature icons.
 *
 * The spin is cosmetic: whole rotations return to the same placeholder symbols.
 * There is no randomness, betting, balance, payout, or win detection.
 * [onSpin] is an optional hook called once when the spin button is pressed.
 *
 * Uses your surrounding MaterialTheme. Apply any parent Scaffold's innerPadding
 * through [modifier]. Requires material-icons-extended alongside your Compose BOM.
 */
@Composable
fun GamificationMain(
    modifier: Modifier = Modifier,
    onSpin: () -> Unit = {},
) {
    var isSpinning by remember { mutableStateOf(false) }
    val reelPositions = remember { List(ReelCount) { Animatable(0f) } }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val frameColor by animateColorAsState(
        targetValue = if (isSpinning) colors.primary else colors.outlineVariant,
        animationSpec = tween(250),
        label = "Reel frame",
    )

    Surface(modifier = modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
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

            Surface(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, frameColor),
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(colors.primaryContainer.copy(alpha = 0.3f), colors.surface),
                            ),
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "A LITTLE WILD LUCK",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        color = colors.primary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(ReelCount) { index ->
                            NatureReel(
                                position = reelPositions[index],
                                startIndex = index * 3,
                                reelNumber = index + 1,
                                isSpinning = isSpinning,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(colors.primary, CircleShape),
                        )
                        Text(
                            text = if (isSpinning) "Reels in motion" else "Ready to spin",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        if (!isSpinning) {
                            isSpinning = true
                            scope.launch {
                                try {
                                    onSpin()
                                    coroutineScope {
                                        reelPositions.forEachIndexed { index, position ->
                                            launch {
                                                position.snapTo(0f)
                                                position.animateTo(
                                                    targetValue = natureSymbols.size * 3f,
                                                    animationSpec = tween(
                                                        durationMillis = 1_500 + index * 350,
                                                        easing = FastOutSlowInEasing,
                                                    ),
                                                )
                                                position.snapTo(0f)
                                            }
                                        }
                                    }
                                } finally {
                                    isSpinning = false
                                }
                            }
                        }
                    },
                    enabled = !isSpinning,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    AnimatedContent(targetState = isSpinning, label = "Spin button") { spinning ->
                        Text(
                            text = if (spinning) "Spinning\u2026" else "Spin",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = "4 rows \u00b7 3 reels \u00b7 8 nature symbols",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NatureReel(
    position: Animatable<Float, AnimationVector1D>,
    startIndex: Int,
    reelNumber: Int,
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
    cellHeight: Dp = 72.dp,
) {
    val colors = MaterialTheme.colorScheme
    val cellHeightPx = with(LocalDensity.current) { cellHeight.roundToPx() }
    val darkSurface = colors.surface.luminance() < 0.5f
    val visibleNames = (0 until VisibleRows).joinToString { row ->
        natureSymbols[(startIndex + row) % natureSymbols.size].name
    }

    Box(
        modifier = modifier
            .height(cellHeight * VisibleRows)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.35f))
            .clearAndSetSemantics {
                contentDescription = if (isSpinning) {
                    "Reel $reelNumber"
                } else {
                    "Reel $reelNumber, top to bottom: $visibleNames"
                }
                stateDescription = if (isSpinning) "Spinning" else "Stopped"
            },
    ) {
        // One complete symbol cycle plus four extra rows keeps the viewport full
        // across the wrap. Offset is read during layout instead of recomposition.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    IntOffset(
                        x = 0,
                        y = -((position.value % natureSymbols.size) * cellHeightPx).roundToInt(),
                    )
                }
                .wrapContentHeight(align = Alignment.Top, unbounded = true),
        ) {
            repeat(natureSymbols.size + VisibleRows) { row ->
                val symbol = natureSymbols[(startIndex + row) % natureSymbols.size]
                val tint = if (darkSurface) lerp(symbol.color, Color.White, 0.45f) else symbol.color

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellHeight)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(tint.copy(alpha = 0.09f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = symbol.icon,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = tint,
                    )
                }
            }
        }
    }
}

@Preview(name = "Nature slots - light", showBackground = true, widthDp = 360, heightDp = 700)
@Composable
private fun GamificationMainLightPreview() {
    MaterialTheme {
        GamificationMain()
    }
}

@Preview(name = "Nature slots - dark", showBackground = true, widthDp = 360, heightDp = 700)
@Composable
private fun GamificationMainDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        GamificationMain()
    }
}
