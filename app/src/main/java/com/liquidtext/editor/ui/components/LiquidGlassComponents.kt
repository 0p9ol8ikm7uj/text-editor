package com.liquidtext.editor.ui.components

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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

@Composable
fun MinimalCanvasBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalLiquidPalette.current

    Canvas(modifier = modifier.background(palette.canvasBase)) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to palette.canvasTopTint,
                    0.38f to palette.canvasBase,
                    1.0f to palette.canvasBase
                )
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.ambientWarmGlow, Color.Transparent),
                center = Offset(w * 0.85f, h * 0.06f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.85f, h * 0.06f)
        )
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    elevation: Dp = 14.dp,
    borderWidth: Dp = 0.85.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    val fill = if (strong) palette.glassFillStrong else palette.glassFill

    val topSheenBrush = remember(palette) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to palette.glassSpecularTop,
                0.42f to Color.Transparent,
                1.0f to palette.glassSpecularBottom
            )
        )
    }

    val refractiveBorder = remember(palette) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to palette.glassBorderTop,
                0.45f to palette.glassBorderMid,
                1.0f to palette.glassBorderBottom
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.65f else 0.12f)
            )
            .clip(shape)
            .background(fill)
            .drawWithContent {
                drawRect(brush = topSheenBrush)
                drawContent()
            }
            .border(width = borderWidth, brush = refractiveBorder, shape = shape),
        content = content
    )
}

@Composable
fun MinimalIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp
) {
    val palette = LocalLiquidPalette.current
    val tint = when {
        !enabled -> palette.textMuted.copy(alpha = 0.45f)
        active -> palette.accent
        else -> palette.textPrimary
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) palette.accentSoft else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.textPrimary),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PrimaryGlassActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    val shape = CircleShape

    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.primaryPillBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryPillContent),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            color = palette.primaryPillContent,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.sp
        )
    }
}
