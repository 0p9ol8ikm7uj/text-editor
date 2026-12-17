package com.liquidtext.editor.data

import android.content.Context

enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

enum class EditorFontStyle {
    SANS, MONO, SERIF
}

data class EditorSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val fontSizeSp: Float = 16f,
    val fontStyle: EditorFontStyle = EditorFontStyle.SANS,
    val showLineNumbers: Boolean = false
)

class PreferencesHelper(context: Context) {
    private val prefs = context.getSharedPreferences("liquid_text_prefs", Context.MODE_PRIVATE)

    fun load(): EditorSettings {
        val themeName = prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
        val fontSize = prefs.getFloat("font_size", 16f).coerceIn(12f, 28f)
        val fontStyleName = prefs.getString("font_style", null)
        val fontStyle = if (fontStyleName != null) {
            runCatching { EditorFontStyle.valueOf(fontStyleName) }.getOrDefault(EditorFontStyle.SANS)
        } else {
            if (prefs.getBoolean("use_monospace", false)) EditorFontStyle.MONO else EditorFontStyle.SANS
        }
        val lineNumbers = prefs.getBoolean("show_line_numbers", false)
        return EditorSettings(
            themeMode = theme,
            fontSizeSp = fontSize,
            fontStyle = fontStyle,
            showLineNumbers = lineNumbers
        )
    }

    fun save(settings: EditorSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putFloat("font_size", settings.fontSizeSp)
            .putString("font_style", settings.fontStyle.name)
            .putBoolean("show_line_numbers", settings.showLineNumbers)
            .apply()
    }
}
