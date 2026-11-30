package com.comp350sec001group2.ekhoexplorer.ui.pages.gamification.views.slotMachine

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

internal const val SlotVisibleRows = 4
internal const val SlotReelCount = 3

internal data class SlotSymbol(
    val name: String,
    val icon: ImageVector,
    val color: Color,
)

internal val slotSymbols = listOf(
    SlotSymbol("Leaf", Icons.Rounded.Eco, Color(0xFF2E7D32)),
    SlotSymbol("Mountain", Icons.Rounded.Landscape, Color(0xFF607D8B)),
    SlotSymbol("Flower", Icons.Rounded.LocalFlorist, Color(0xFFC2185B)),
    SlotSymbol("Moon", Icons.Rounded.NightsStay, Color(0xFF5E35B1)),
    SlotSymbol("Tree", Icons.Rounded.Park, Color(0xFF388E3C)),
    SlotSymbol("Paw", Icons.Rounded.Pets, Color(0xFF795548)),
    SlotSymbol("Water", Icons.Rounded.WaterDrop, Color(0xFF0277BD)),
    SlotSymbol("Sun", Icons.Rounded.WbSunny, Color(0xFFF9A825)),
)
