package com.comp350sec001group2.ekhoexplorer.Business.Settings

import android.content.Context
import com.comp350sec001group2.ekhoexplorer.ui.theme.ThemeMode

class ThemePreferenceStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("ekho_theme", Context.MODE_PRIVATE)

    // Grabs current theme
    fun getThemeMode(): ThemeMode {
        val savedMode = preferences.getString(
            "theme_mode",
            ThemeMode.SYSTEM.name
        )

        return ThemeMode.entries.firstOrNull {
            it.name == savedMode
        } ?: ThemeMode.SYSTEM
    }

    // Sets the new theme
    fun setThemeMode(mode: ThemeMode) {
        preferences.edit()
            .putString("theme_mode", mode.name)
            .apply()
    }
}
