package com.liquidtext.editor.data

import android.content.Context

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

data class EditorSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val fontSizeSp: Float = 16f,
    val useMonospace: Boolean = false
)

class PreferencesHelper(context: Context) {
    private val prefs = context.getSharedPreferences("liquid_text_prefs", Context.MODE_PRIVATE)

    fun load(): EditorSettings {
        val themeName = prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
        val fontSize = prefs.getFloat("font_size", 16f).coerceIn(12f, 28f)
        val mono = prefs.getBoolean("use_monospace", false)
        return EditorSettings(themeMode = theme, fontSizeSp = fontSize, useMonospace = mono)
    }

    fun save(settings: EditorSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putFloat("font_size", settings.fontSizeSp)
            .putBoolean("use_monospace", settings.useMonospace)
            .apply()
    }
}
