package com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.components.SettingsThemeSelector
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import com.comp350sec001group2.ekhoexplorer.ui.theme.ThemeMode

@Composable
fun ThemeSettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(AppStyle.dimens.lg),
        verticalArrangement = Arrangement.spacedBy(AppStyle.dimens.md)
    ) {
        // Description of row item for theme
        Text(
            text = "Choose how Ekho Explorer looks on your device:",
            style = MaterialTheme.typography.bodyMedium,
            color = AppStyle.colors.textSecondary
        )

        SettingsThemeSelector(
            selectedMode = themeMode,
            onModeSelected = onThemeModeChange
        )
    }
}
