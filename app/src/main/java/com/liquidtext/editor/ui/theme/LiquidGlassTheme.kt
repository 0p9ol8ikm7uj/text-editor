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
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassHighlightTop: Color,
    val glassHighlightBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textHint: Color,
    val accent: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

val DarkLiquidPalette = LiquidGlassPalette(
    isDark = true,
    canvasBase = Color(0xFF060913),
    orbPrimary = Color(0xFF0EA5E9),
    orbSecondary = Color(0xFF6366F1),
    orbTertiary = Color(0xFF14B8A6),
    glassSurface = Color(0x8A10172A),
    glassSurfaceElevated = Color(0xB8141E36),
    glassHighlightTop = Color(0x28FFFFFF),
    glassHighlightBottom = Color(0x06FFFFFF),
    glassBorderTop = Color(0x52FFFFFF),
    glassBorderBottom = Color(0x1838BDF8),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textHint = Color(0xFF64748B),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x2E38BDF8),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171)
)

val LightLiquidPalette = LiquidGlassPalette(
    isDark = false,
    canvasBase = Color(0xFFEAF2FB),
    orbPrimary = Color(0xFF60A5FA),
    orbSecondary = Color(0xFFA78BFA),
    orbTertiary = Color(0xFF2DD4BF),
    glassSurface = Color(0x9EFFFFFF),
    glassSurfaceElevated = Color(0xCCFFFFFF),
    glassHighlightTop = Color(0x99FFFFFF),
    glassHighlightBottom = Color(0x1AFFFFFF),
    glassBorderTop = Color(0xEBFFFFFF),
    glassBorderBottom = Color(0x4560A5FA),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textHint = Color(0xFF94A3B8),
    accent = Color(0xFF0284C7),
    accentSoft = Color(0x240284C7),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626)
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
            onPrimary = Color(0xFF04101A),
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.canvasBase,
            surface = palette.glassSurfaceElevated,
            onPrimary = Color.White,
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
