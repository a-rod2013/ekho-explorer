package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

data class CardActions(
    val pinned: Boolean,
    val onTogglePin: () -> Unit,
    val verified: Boolean = false,
    val verifyEnabled: Boolean = true,
    val onShare: (() -> Unit)? = null,
    val onVerify: (() -> Unit)? = null,
    val onShowOnMap: (() -> Unit)? = null,
    val shareEnabled: Boolean = true
)

@Composable
fun CardActionBar(actions: CardActions, modifier: Modifier = Modifier) {
    val c = AppStyle.colors
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = c.divider)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = AppStyle.dimens.xs),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            actions.onShare?.let {
                ActionItem(
                    Icons.Filled.Share,
                    "Share",
                    "share-card",
                    enabled = actions.shareEnabled,
                    highlighted = false,
                    onClick = it
                )
            }
            actions.onVerify?.let {
                ActionItem(
                    icon = if (actions.verified) Icons.Filled.Verified else Icons.Outlined.Verified,
                    label = if (actions.verified) "Verified" else "Verify",
                    tag = "verify-card",
                    enabled = actions.verifyEnabled,
                    highlighted = actions.verified,
                    onClick = it,
                )
            }
            ActionItem(
                icon = if (actions.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                label = if (actions.pinned) "Pinned" else "Pin",
                tag = "card-pin-toggle",
                enabled = true,
                highlighted = actions.pinned,
                onClick = actions.onTogglePin,
            )
            actions.onShowOnMap?.let { ActionItem(Icons.Filled.Map, "Map", "show-on-map", enabled = true, highlighted = false, onClick = it) }
        }
        HorizontalDivider(color = c.divider)
    }
}

@Composable
private fun ActionItem(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val c = AppStyle.colors
    val tint: Color = when {
        !enabled -> c.textSecondary.copy(alpha = 0.4f)
        highlighted -> c.accent
        else -> c.textPrimary
    }
    Column(
        modifier = Modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (!enabled) disabled() }
            .padding(horizontal = AppStyle.dimens.lg, vertical = AppStyle.dimens.sm)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(label, style = AppStyle.type.count, color = tint)
    }
}
