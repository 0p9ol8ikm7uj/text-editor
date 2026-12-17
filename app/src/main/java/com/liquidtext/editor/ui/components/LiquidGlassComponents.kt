package com.liquidtext.editor.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidtext.editor.ui.theme.LocalLiquidPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Architectural, whisper-subtle obsidian/alabaster ambient canvas.
 * Gives frosted glass surfaces genuine tonal depth without loud neon blobs.
 */
@Composable
fun LiquidAmbientBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalLiquidPalette.current
    val transition = rememberInfiniteTransition(label = "ambient_refraction")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    Canvas(modifier = modifier.background(palette.canvasBase)) {
        val w = size.width
        val h = size.height

        // Subtle overhead studio diffused sheen
        val topCenter = Offset(
            x = w * (0.28f + 0.08f * cos(phase)),
            y = h * (0.06f + 0.03f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.ambientTop.copy(alpha = if (palette.isDark) 0.42f else 0.90f),
                    Color.Transparent
                ),
                center = topCenter,
                radius = w * 0.95f
            ),
            radius = w * 0.95f,
            center = topCenter
        )

        // Whisper-faint warm amber glow anchored low-right (echoes the app icon's glowing stem)
        val emberCenter = Offset(
            x = w * (0.86f + 0.06f * sin(phase * 0.8f)),
            y = h * (0.90f + 0.04f * cos(phase * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.ambientEmber.copy(alpha = if (palette.isDark) 0.075f else 0.065f),
                    Color.Transparent
                ),
                center = emberCenter,
                radius = w * 0.82f
            ),
            radius = w * 0.82f,
            center = emberCenter
        )
    }
}

/**
 * Sleek Liquid Glass container: smoked frosted fill, directional specular sheen,
 * and razor-thin refractive edge highlight.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = true,
    borderWidth: Dp = 0.85.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    val fill = if (elevated) palette.glassSurfaceElevated else palette.glassSurface

    val sheenBrush = remember(palette) {
        Brush.verticalGradient(
            colors = listOf(
                palette.glassHighlightTop,
                Color.Transparent,
                palette.glassHighlightBottom
            )
        )
    }

    val borderBrush = remember(palette) {
        Brush.linearGradient(
            colors = listOf(
                palette.glassBorderTop,
                palette.glassBorderTop.copy(alpha = 0.22f),
                palette.glassBorderBottom
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (elevated) 20.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.65f else 0.16f)
            )
            .clip(shape)
            .background(fill)
            .drawBehind {
                drawRect(brush = sheenBrush)
            }
            .border(width = borderWidth, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color? = null,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp
) {
    val palette = LocalLiquidPalette.current
    val resolvedTint = when {
        !enabled -> palette.textHint.copy(alpha = 0.45f)
        tint != null -> tint
        active -> palette.accent
        else -> palette.textPrimary.copy(alpha = 0.88f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) palette.accentSoft else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.accent),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassSavePill(
    hasUnsavedChanges: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(50)

    val bgColor by animateColorAsState(
        targetValue = if (hasUnsavedChanges) palette.accent else palette.textPrimary.copy(alpha = 0.10f),
        animationSpec = tween(220),
        label = "save_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (hasUnsavedChanges) palette.accentOnColor else palette.textPrimary,
        animationSpec = tween(220),
        label = "save_pill_fg"
    )
    val borderColor = if (hasUnsavedChanges) {
        Color.White.copy(alpha = 0.30f)
    } else {
        palette.glassBorderTop.copy(alpha = 0.55f)
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(width = 0.85.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 15.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Save",
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Save",
            color = contentColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.sp
        )
    }
}

@Composable
fun <T> GlassSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    val trackShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.06f else 0.05f))
            .border(0.75.dp, palette.divider, trackShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val pillShape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(pillShape)
                    .background(
                        if (isSelected) palette.accentSoft else Color.Transparent
                    )
                    .then(
                        if (isSelected) {
                            Modifier.border(0.75.dp, palette.accent.copy(alpha = 0.45f), pillShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) palette.accent else palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
