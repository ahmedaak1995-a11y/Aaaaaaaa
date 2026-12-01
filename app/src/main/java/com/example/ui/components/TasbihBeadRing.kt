package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BeadMaterialStyle
import com.example.ui.effects.LocalDeviceTilt
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaDeep
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Photorealistic & Physics-driven 33-Bead Iraqi Najafi Tasbih Ring:
 * - Woven golden silk cord + Najafi Shaheed & swaying tassel (reacts to phone tilt & tap impulse)
 * - Real bead sliding spring animation across the orbital cord
 * - 3D spherical gemstone shading with drop shadows, caustic rim glow, and tilt-reactive specular glints
 * - Supports both Tap AND tactile Bead-Pull Drag gesture
 */
@Composable
fun TasbihBeadRing(
    currentCount: Long,
    targetCount: Long,
    beadMaterial: BeadMaterialStyle,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tilt = LocalDeviceTilt.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "tasbihPressScale"
    )

    val rippleProgress = remember { Animatable(0f) }
    val slideOffset = remember { Animatable(0f) }
    val tasselImpulse = remember { Animatable(0f) }

    LaunchedEffect(currentCount) {
        if (currentCount > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(440))
        }
    }

    LaunchedEffect(currentCount) {
        if (currentCount > 0) {
            slideOffset.snapTo(1f)
            slideOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    LaunchedEffect(currentCount) {
        if (currentCount > 0) {
            tasselImpulse.snapTo(0.32f)
            tasselImpulse.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.32f, stiffness = 120f)
            )
        }
    }

    val safeTarget = targetCount.coerceAtLeast(1L)
    val progressFraction = (currentCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "tasbihProgress"
    )

    val (activeColor, highlightColor, deepColor) = remember(beadMaterial) {
        when (beadMaterial) {
            BeadMaterialStyle.FEROZA_TURQUOISE -> Triple(FerozaPrimary, FerozaBright, FerozaDeep)
            BeadMaterialStyle.AMBER_KAHRAMAN -> Triple(LanternAmber, ShrineGoldBright, Color(0xFF7D480A))
            BeadMaterialStyle.ONYX_GOLD -> Triple(ShrineGold, ShrineGoldBright, Color(0xFF1A242B))
            BeadMaterialStyle.PEARL_GLASS -> Triple(Color(0xFFD9F3F0), Color.White, Color(0xFF3E6F78))
        }
    }

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .widthIn(max = 356.dp)
            .fillMaxWidth(0.89f)
            .aspectRatio(1f)
            .sizeIn(minWidth = 230.dp, minHeight = 230.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .pointerInput(currentCount) {
                detectDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDragEnd = { accumulatedDrag = 0f },
                    onDragCancel = { accumulatedDrag = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag += abs(dragAmount.y) + abs(dragAmount.x) * 0.6f
                        if (accumulatedDrag >= 68f) {
                            accumulatedDrag = 0f
                            onTap()
                        }
                    }
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = activeColor.copy(alpha = 0.4f)),
                role = Role.Button,
                onClick = onTap
            )
            .semantics {
                contentDescription = "حبة السبحة، العد الحالي $currentCount من $targetCount"
            }
            .testTag("tasbih_tap_ring"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.44f
            val beadOrbitRadius = size.minDimension * 0.405f
            val innerGlassRadius = size.minDimension * 0.285f

            // Subtle ambient glow behind the ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius * 1.15f
                ),
                radius = outerRadius * 1.15f,
                center = center
            )

            // Woven golden silk tasbih cord running through all beads
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = beadOrbitRadius,
                center = Offset(center.x + 2.dp.toPx(), center.y + 3.dp.toPx()),
                style = Stroke(width = 3.2.dp.toPx())
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        ShrineGold.copy(alpha = 0.72f),
                        ShrineGoldBright.copy(alpha = 0.88f),
                        Color(0xFF9A722A),
                        ShrineGold.copy(alpha = 0.72f)
                    ),
                    center = center
                ),
                radius = beadOrbitRadius,
                center = center,
                style = Stroke(width = 2.4.dp.toPx())
            )

            // Expanding tactile ripple ring on tap
            if (rippleProgress.value in 0.01f..0.99f) {
                val waveRadius = innerGlassRadius + (outerRadius - innerGlassRadius) * rippleProgress.value * 1.18f
                drawCircle(
                    color = activeColor.copy(alpha = (1f - rippleProgress.value) * 0.42f),
                    radius = waveRadius,
                    center = center,
                    style = Stroke(width = 3.5.dp.toPx())
                )
            }

            // Inner Liquid Glass dome with tilt-reactive specular reflection
            val glassLightCenter = Offset(
                center.x - innerGlassRadius * (0.25f - tilt.x * 0.35f),
                center.y - innerGlassRadius * (0.28f - tilt.y * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xB8163748),
                        Color(0xDD081720),
                        Color(0xEE040D12)
                    ),
                    center = glassLightCenter,
                    radius = innerGlassRadius * 1.45f
                ),
                radius = innerGlassRadius,
                center = center
            )

            // Specular inner rim bevel
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.62f),
                        activeColor.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.10f)
                    ),
                    start = Offset(center.x - innerGlassRadius + tilt.x * 60f, center.y - innerGlassRadius),
                    end = Offset(center.x + innerGlassRadius, center.y + innerGlassRadius)
                ),
                radius = innerGlassRadius,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Progress arc inside glass orb
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(activeColor, ShrineGoldBright, activeColor),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(center.x - innerGlassRadius * 0.87f, center.y - innerGlassRadius * 0.87f),
                size = Size(innerGlassRadius * 1.74f, innerGlassRadius * 1.74f),
                style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Authentic Najafi Shaheed (bottom centerpiece bead) + swaying silk tassel (الكركوشة)
            val shaheedAnchor = Offset(center.x, center.y + beadOrbitRadius)
            val tasselAngle = (tilt.x * 0.35f + tasselImpulse.value).coerceIn(-0.55f, 0.55f)
            val tasselLen = size.minDimension * 0.085f
            val tasselTip = Offset(
                shaheedAnchor.x + sin(tasselAngle) * tasselLen,
                shaheedAnchor.y + cos(tasselAngle) * tasselLen
            )

            // Tassel silk threads fanning naturally
            for (strand in -3..3) {
                val spread = strand * 2.1.dp.toPx()
                val strandPath = Path().apply {
                    moveTo(shaheedAnchor.x, shaheedAnchor.y + 5.dp.toPx())
                    quadraticTo(
                        (shaheedAnchor.x + tasselTip.x) / 2f + spread * 0.4f,
                        (shaheedAnchor.y + tasselTip.y) / 2f,
                        tasselTip.x + spread,
                        tasselTip.y
                    )
                }
                drawPath(
                    path = strandPath,
                    color = if (strand % 2 == 0) ShrineGoldBright.copy(alpha = 0.88f) else ShrineGold.copy(alpha = 0.72f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Ornate Shaheed cap bead
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ShrineGoldBright, ShrineGold, Color(0xFF6B4C12)),
                    center = Offset(shaheedAnchor.x - 2.dp.toPx(), shaheedAnchor.y - 2.dp.toPx()),
                    radius = 9.dp.toPx()
                ),
                radius = 6.5.dp.toPx(),
                center = shaheedAnchor
            )

            // 33 Physical Beads with shadows, sliding spring offset, and tilt-reactive specular glints
            val beadCount = 33
            val filledBeads = ((currentCount % 33L).toInt()).let { rem ->
                if (currentCount > 0L && rem == 0) 33 else rem
            }
            val beadRadiusBase = size.minDimension * 0.025f
            val angleStepDeg = 360.0 / beadCount

            for (i in 0 until beadCount) {
                // Leave small physical gap around the Shaheed at bottom (90 deg)
                val baseDeg = -90.0 + (i * angleStepDeg)
                val isHeadBead = i == filledBeads - 1
                val slidingDeg = if (isHeadBead) baseDeg - slideOffset.value * angleStepDeg else baseDeg
                val angleRad = slidingDeg * (PI / 180.0)

                val bx = center.x + (beadOrbitRadius * cos(angleRad)).toFloat()
                val by = center.y + (beadOrbitRadius * sin(angleRad)).toFloat()
                val beadCenter = Offset(bx, by)

                val isCompletedBead = i < filledBeads
                val isDivider = i > 0 && i % 11 == 0
                val r = when {
                    isHeadBead -> beadRadiusBase * 1.44f
                    isDivider -> beadRadiusBase * 1.24f
                    else -> beadRadiusBase
                }

                // Ambient occlusion drop shadow cast beneath each physical bead
                drawCircle(
                    color = Color.Black.copy(alpha = 0.52f),
                    radius = r * 1.05f,
                    center = Offset(bx + 2.2.dp.toPx(), by + 3.0.dp.toPx())
                )

                if (isHeadBead) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeColor.copy(alpha = 0.45f), Color.Transparent),
                            center = beadCenter,
                            radius = r * 2.1f
                        ),
                        radius = r * 2.1f,
                        center = beadCenter
                    )
                }

                // Tilt-driven specular highlight center on the 3D sphere
                val specOffset = Offset(
                    bx - r * (0.34f - tilt.x * 0.25f),
                    by - r * (0.36f - tilt.y * 0.25f)
                )

                val beadBrush = when {
                    isDivider && isCompletedBead -> Brush.radialGradient(
                        colors = listOf(Color.White, ShrineGoldBright, ShrineGold, Color(0xFF6B4C12)),
                        center = specOffset,
                        radius = r * 1.4f
                    )
                    isCompletedBead -> Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            highlightColor,
                            activeColor,
                            deepColor
                        ),
                        center = specOffset,
                        radius = r * 1.4f
                    )
                    else -> Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color(0xFF2B4959),
                            Color(0xFF102029)
                        ),
                        center = specOffset,
                        radius = r * 1.35f
                    )
                }

                drawCircle(
                    brush = beadBrush,
                    radius = r,
                    center = beadCenter
                )

                // Caustic rim arc on lower-right edge of active translucent beads
                if (isCompletedBead) {
                    drawCircle(
                        color = highlightColor.copy(alpha = 0.35f),
                        radius = r * 0.88f,
                        center = beadCenter,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = currentCount.toString(),
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 52.sp,
                color = TextPrimaryLight
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "من $targetCount",
                style = MaterialTheme.typography.titleMedium,
                color = ShrineGoldBright
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "اضغط أو اسحب الحبة",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryLight.copy(alpha = 0.88f)
            )
        }
    }
}
