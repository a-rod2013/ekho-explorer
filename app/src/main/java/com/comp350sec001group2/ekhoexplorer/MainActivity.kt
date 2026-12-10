package com.comp350sec001group2.ekhoexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.comp350sec001group2.ekhoexplorer.ui.navigation.views.AppNavigation
import com.comp350sec001group2.ekhoexplorer.ui.theme.EkhoExplorerTheme
import com.comp350sec001group2.ekhoexplorer.ui.theme.ThemeMode
import com.comp350sec001group2.ekhoexplorer.ui.theme.isDark
import androidx.compose.runtime.remember
import com.comp350sec001group2.ekhoexplorer.Business.Settings.ThemePreferenceStore

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Accesses the persistent theme preferences.
            val themePreferenceStore = remember {
                ThemePreferenceStore(applicationContext)
            }

            // Initializes the theme using the saved preference.
            var themeMode by rememberSaveable {
                mutableStateOf(themePreferenceStore.getThemeMode())
            }

            // Applies the selected theme throughout the application.
            EkhoExplorerTheme(
                darkTheme = themeMode.isDark()
            ) {
                AppNavigation(
                    themeMode = themeMode,
                    onThemeModeChange = { newMode ->
                        themeMode = newMode
                        themePreferenceStore.setThemeMode(newMode)
                    }
                )
            }
        }
    }
}
