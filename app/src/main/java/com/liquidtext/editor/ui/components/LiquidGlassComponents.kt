package com.liquidtext.editor.ui.components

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

@Composable
fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalLiquidPalette.current
    val transition = rememberInfiniteTransition(label = "liquid_mesh")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_phase"
    )

    Canvas(
        modifier = modifier.background(palette.canvasBase)
    ) {
        val w = size.width
        val h = size.height
        val orbAlpha = if (palette.isDark) 0.34f else 0.42f

        val center1 = Offset(
            x = w * (0.22f + 0.12f * cos(phase)),
            y = h * (0.18f + 0.08f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.orbPrimary.copy(alpha = orbAlpha), Color.Transparent),
                center = center1,
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = center1
        )

        val center2 = Offset(
            x = w * (0.82f + 0.10f * sin(phase * 1.1f)),
            y = h * (0.48f + 0.12f * cos(phase * 0.9f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.orbSecondary.copy(alpha = orbAlpha * 0.9f), Color.Transparent),
                center = center2,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = center2
        )

        val center3 = Offset(
            x = w * (0.30f + 0.14f * sin(phase * 0.8f)),
            y = h * (0.84f + 0.07f * cos(phase * 1.2f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.orbTertiary.copy(alpha = orbAlpha * 0.85f), Color.Transparent),
                center = center3,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = center3
        )
    }
}

@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = false,
    borderWidth: Dp = 1.2.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    val baseFill = if (elevated) palette.glassSurfaceElevated else palette.glassSurface

    val sheenBrush = remember(palette) {
        Brush.linearGradient(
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
                palette.glassBorderTop.copy(alpha = 0.15f),
                palette.glassBorderBottom
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (elevated) 18.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.18f)
            )
            .clip(shape)
            .background(baseFill)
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
    tint: Color? = null,
    active: Boolean = false
) {
    val palette = LocalLiquidPalette.current
    val resolvedTint = when {
        !enabled -> palette.textHint.copy(alpha = 0.45f)
        tint != null -> tint
        active -> palette.accent
        else -> palette.textPrimary
    }

    Box(
        modifier = modifier
            .size(40.dp)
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
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun GlassPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(50)

    val bgColor = if (emphasized) palette.accent else palette.glassSurfaceElevated
    val contentColor = if (emphasized) {
        if (palette.isDark) Color(0xFF04101A) else Color.White
    } else {
        palette.textPrimary
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (emphasized) Color.White.copy(alpha = 0.35f) else palette.glassBorderTop,
                shape = shape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
