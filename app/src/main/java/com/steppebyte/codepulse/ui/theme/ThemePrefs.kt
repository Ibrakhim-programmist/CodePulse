package com.steppebyte.codepulse.ui.theme

import android.content.Context

enum class AppThemeMode(val label: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

object ThemePrefs {
    private const val PREFS_NAME = "codepulse_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    fun load(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return AppThemeMode.entries.find { it.name == saved } ?: AppThemeMode.SYSTEM
    }

    fun save(context: Context, mode: AppThemeMode) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }
}