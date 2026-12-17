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
    val canvasTopTint: Color,
    val ambientWarmGlow: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassSpecularTop: Color,
    val glassSpecularBottom: Color,
    val glassBorderTop: Color,
    val glassBorderMid: Color,
    val glassBorderBottom: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val primaryPillBg: Color,
    val primaryPillContent: Color,
    val segmentedTrack: Color,
    val segmentedActive: Color,
    val searchMatchBg: Color,
    val searchActiveBg: Color,
    val searchActiveText: Color,
    val success: Color,
    val danger: Color
)

val DarkLiquidPalette = LiquidGlassPalette(
    isDark = true,
    canvasBase = Color(0xFF09090B),
    canvasTopTint = Color(0xFF131317),
    ambientWarmGlow = Color(0x10FF9F43),
    glassFill = Color(0xCC16161B),
    glassFillStrong = Color(0xEB18181E),
    glassSpecularTop = Color(0x1EFFFFFF),
    glassSpecularBottom = Color(0x03FFFFFF),
    glassBorderTop = Color(0x36FFFFFF),
    glassBorderMid = Color(0x12FFFFFF),
    glassBorderBottom = Color(0x1CFFFFFF),
    divider = Color(0x18FFFFFF),
    textPrimary = Color(0xFFEEEEF1),
    textSecondary = Color(0xFF8C8C96),
    textMuted = Color(0xFF56565F),
    accent = Color(0xFFFFA53B),
    accentSoft = Color(0x24FFA53B),
    primaryPillBg = Color(0xFFF2F2F5),
    primaryPillContent = Color(0xFF09090B),
    segmentedTrack = Color(0xFF101014),
    segmentedActive = Color(0xFF282830),
    searchMatchBg = Color(0x38FFA53B),
    searchActiveBg = Color(0xD9FFA53B),
    searchActiveText = Color(0xFF09090B),
    success = Color(0xFF4ADE80),
    danger = Color(0xFFF87171)
)

val LightLiquidPalette = LiquidGlassPalette(
    isDark = false,
    canvasBase = Color(0xFFF5F5F7),
    canvasTopTint = Color(0xFFFFFFFF),
    ambientWarmGlow = Color(0x12F59E0B),
    glassFill = Color(0xD9FFFFFF),
    glassFillStrong = Color(0xF2FFFFFF),
    glassSpecularTop = Color(0xCCFFFFFF),
    glassSpecularBottom = Color(0x14000000),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderMid = Color(0x14000000),
    glassBorderBottom = Color(0x1F000000),
    divider = Color(0x14000000),
    textPrimary = Color(0xFF111114),
    textSecondary = Color(0xFF63636D),
    textMuted = Color(0xFF9B9BA6),
    accent = Color(0xFFD97706),
    accentSoft = Color(0x1FD97706),
    primaryPillBg = Color(0xFF141417),
    primaryPillContent = Color(0xFFFFFFFF),
    segmentedTrack = Color(0xFFEBEBEF),
    segmentedActive = Color(0xFFFFFFFF),
    searchMatchBg = Color(0x38F59E0B),
    searchActiveBg = Color(0xCCF59E0B),
    searchActiveText = Color(0xFFFFFFFF),
    success = Color(0xFF16A34A),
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
            surface = palette.glassFillStrong,
            onPrimary = Color(0xFF09090B),
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.canvasBase,
            surface = palette.glassFillStrong,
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
