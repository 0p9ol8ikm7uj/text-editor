package com.liquidtext.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val canvasBase: Color,
    val ambientTop: Color,
    val ambientEmber: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassHighlightTop: Color,
    val glassHighlightBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textHint: Color,
    val gutterText: Color,
    val accent: Color,
    val accentOnColor: Color,
    val accentSoft: Color,
    val matchHighlight: Color,
    val matchActiveHighlight: Color,
    val matchActiveText: Color,
    val success: Color,
    val danger: Color,
    val divider: Color
)

/**
 * Modern Matte Obsidian + Smoked Liquid Glass + Warm Amber filament accent.
 */
val DarkLiquidPalette = LiquidGlassPalette(
    isDark = true,
    canvasBase = Color(0xFF090A0C),
    ambientTop = Color(0xFF22252C),
    ambientEmber = Color(0xFFFF9F2E),
    glassSurface = Color(0xB814161A),
    glassSurfaceElevated = Color(0xDB181A20),
    glassHighlightTop = Color(0x1CFFFFFF),
    glassHighlightBottom = Color(0x04FFFFFF),
    glassBorderTop = Color(0x36FFFFFF),
    glassBorderBottom = Color(0x14FFAE42),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFF8E929B),
    textHint = Color(0xFF4E525C),
    gutterText = Color(0xFF474B54),
    accent = Color(0xFFFFAE42),
    accentOnColor = Color(0xFF140D04),
    accentSoft = Color(0x24FFAE42),
    matchHighlight = Color(0x36FFAE42),
    matchActiveHighlight = Color(0xE0FFAE42),
    matchActiveText = Color(0xFF120C04),
    success = Color(0xFF34D399),
    danger = Color(0xFFF87171),
    divider = Color(0x18FFFFFF)
)

/**
 * Crisp Frosted Alabaster + Paper Mist + Deep Amber accent.
 */
val LightLiquidPalette = LiquidGlassPalette(
    isDark = false,
    canvasBase = Color(0xFFF3F4F6),
    ambientTop = Color(0xFFFFFFFF),
    ambientEmber = Color(0xFFF59E0B),
    glassSurface = Color(0xCCFFFFFF),
    glassSurfaceElevated = Color(0xEBFFFFFF),
    glassHighlightTop = Color(0xD9FFFFFF),
    glassHighlightBottom = Color(0x18FFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x20000000),
    textPrimary = Color(0xFF111317),
    textSecondary = Color(0xFF5E6470),
    textHint = Color(0xFF9CA3AF),
    gutterText = Color(0xFFA0A6B2),
    accent = Color(0xFFD97706),
    accentOnColor = Color(0xFFFFFFFF),
    accentSoft = Color(0x1CD97706),
    matchHighlight = Color(0x36F59E0B),
    matchActiveHighlight = Color(0xD9F59E0B),
    matchActiveText = Color(0xFF140D04),
    success = Color(0xFF059669),
    danger = Color(0xFFDC2626),
    divider = Color(0x14000000)
)

val LocalLiquidPalette = staticCompositionLocalOf { DarkLiquidPalette }

@Composable
fun LiquidTextTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkLiquidPalette else LightLiquidPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.canvasBase,
            surface = palette.glassSurfaceElevated,
            onPrimary = palette.accentOnColor,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.canvasBase,
            surface = palette.glassSurfaceElevated,
            onPrimary = palette.accentOnColor,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalLiquidPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
