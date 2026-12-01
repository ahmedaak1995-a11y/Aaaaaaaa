package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.effects.LocalDeviceTilt

/**
 * Apple iOS & HarmonyOS-inspired Liquid Glass Surface with real-time hardware tilt refraction:
 * - Translucent deep frosted sanctuary gradient
 * - Tilt-reactive specular rim highlight that tracks room light as the user moves the phone
 * - Inner glass caustic light sweep & tactile spring press compression
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    accentGlowColor: Color = FerozaPrimary,
    goldAccent: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tilt = LocalDeviceTilt.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.974f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "glassScale"
    )

    // Specular rim light shifts naturally with physical device tilt
    val rimStartX = (tilt.x * 260f).coerceIn(-300f, 300f)
    val rimStartY = (tilt.y * 220f).coerceIn(-250f, 250f)

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            if (goldAccent) ShrineGoldBright.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.58f),
            accentGlowColor.copy(alpha = 0.28f),
            Color.White.copy(alpha = 0.08f),
            if (goldAccent) ShrineGold.copy(alpha = 0.38f) else accentGlowColor.copy(alpha = 0.32f)
        ),
        start = Offset(rimStartX, rimStartY),
        end = Offset(920f - rimStartX, 920f - rimStartY)
    )

    val fillBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xA8112A38),
                Color(0xC207141B)
            )
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = accentGlowColor.copy(alpha = 0.35f)),
            role = Role.Button,
            onClick = onClick
        )
    } else {
        Modifier
    }

    val scaleModifier = if (onClick != null) {
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(scaleModifier)
            .clip(shape)
            .background(fillBrush)
            .drawBehind {
                // Specular diagonal glass sheen reactive to device tilt
                val sheenCenter = Offset(
                    x = size.width * (0.28f + tilt.x * 0.22f),
                    y = size.height * (0.18f + tilt.y * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.13f),
                            accentGlowColor.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = sheenCenter,
                        radius = size.maxDimension * 0.72f
                    ),
                    radius = size.maxDimension * 0.72f,
                    center = sheenCenter
                )
                // Top inner glass bevel highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.34f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, 1.5.dp.toPx()),
                    end = Offset(size.width * 0.92f, 1.5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .then(clickableModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color = FerozaPrimary,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(50)
    val bgColor = if (selected) accentColor.copy(alpha = 0.26f) else Color(0x8E0D222D)
    val borderColor = if (selected) accentColor.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.24f)

    Surface(
        modifier = modifier.clip(shape).then(
            if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
        ),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    accentColor: Color = Color.White,
    containerColor: Color = Color(0x940C202B),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.62f),
                    accentColor.copy(alpha = 0.16f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier.padding(0.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}
