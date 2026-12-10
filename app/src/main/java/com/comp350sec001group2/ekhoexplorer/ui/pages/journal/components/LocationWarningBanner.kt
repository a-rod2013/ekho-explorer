package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

@Composable
fun LocationWarningBanner(
    text: String,
    canAllow: Boolean,
    onAllowLocation: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("location-warning"),
        shape = RoundedCornerShape(AppStyle.dimens.md),
        color = AppStyle.colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, AppStyle.colors.divider),
    ) {
        Column(modifier = Modifier.padding(AppStyle.dimens.md), verticalArrangement = Arrangement.spacedBy(AppStyle.dimens.xs)) {
            Text(text = text, style = AppStyle.type.caption, color = AppStyle.colors.textPrimary)
            if (canAllow) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppStyle.dimens.sm)) {
                    TextButton(onClick = onAllowLocation, modifier = Modifier.testTag("location-allow")) { Text("Allow location") }
                    TextButton(onClick = onOpenSettings, modifier = Modifier.testTag("location-settings")) { Text("Open settings") }
                }
            }
        }
    }
}
