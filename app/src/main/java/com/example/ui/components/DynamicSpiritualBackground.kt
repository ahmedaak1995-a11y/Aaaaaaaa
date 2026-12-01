package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.effects.LocalDeviceTilt
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.SanctuaryDeep
import com.example.ui.theme.ShrineGoldBright
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

data class SpiritualScene(
    val index: Int,
    @DrawableRes val drawableRes: Int,
    val arabicTitle: String
)

object SpiritualScenesCatalog {
    val scenes = listOf(
        SpiritualScene(0, R.drawable.img_shrine_najaf_night, "النجف الأشرف ليلاً"),
        SpiritualScene(1, R.drawable.img_shrine_karbala_lanterns, "قناديل الحرم الحسيني"),
        SpiritualScene(2, R.drawable.img_turquoise_tasbih_art, "مسبحة الفيروز النجفي"),
        SpiritualScene(3, R.drawable.img_crescent_mihrab_glow, "إشراقة الفجر في المحراب")
    )
}

/**
 * Dynamically transitioning Iraqi Shia spiritual artwork backdrop featuring:
 * - Real 3D gyroscope/accelerometer parallax depth
 * - Smooth Ken Burns cinematic drift
 * - Volumetric sanctuary light beams & warm breathing lantern bokeh halos
 * - Rising golden incense/Noor embers
 */
@Composable
fun DynamicSpiritualBackground(
    selectedIndex: Int,
    autoRotate: Boolean,
    onAutoAdvance: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tilt = LocalDeviceTilt.current

    LaunchedEffect(autoRotate, selectedIndex) {
        if (autoRotate) {
            delay(16_000L)
            onAutoAdvance((selectedIndex + 1) % SpiritualScenesCatalog.scenes.size)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sanctuaryMotion")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kenBurnsScale"
    )
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particlePhase"
    )
    val lanternPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lanternPulse"
    )

    val particles = remember {
        List(26) { idx ->
            Triple(
                (idx * 0.137f % 1.0f),
                (idx * 0.293f % 1.0f),
                when {
                    idx % 5 == 0 -> 4.6f
                    idx % 2 == 0 -> 3.1f
                    else -> 2.0f
                }
            )
        }
    }

    val scene = SpiritualScenesCatalog.scenes.getOrElse(selectedIndex) {
        SpiritualScenesCatalog.scenes.first()
    }

    Box(modifier = modifier.fillMaxSize().background(SanctuaryDeep)) {
        Crossfade(
            targetState = scene.drawableRes,
            animationSpec = tween(durationMillis = 1400),
            label = "sceneCrossfade"
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = scene.arabicTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = kenBurnsScale
                        scaleY = kenBurnsScale
                        translationX = tilt.x * 26f
                        translationY = tilt.y * 22f
                    }
            )
        }

        // Rich atmospheric vignette & depth scrim so Liquid Glass cards gleam cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xA6061015),
                            Color(0x7A061015),
                            Color(0xC2061015),
                            Color(0xEA050D12)
                        )
                    )
                )
        )

        // Volumetric sanctuary light beams + warm lantern bokeh + rising Noor embers with parallax
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rayOrigin = Offset(size.width * (0.5f + tilt.x * 0.12f), -size.height * 0.08f)

            // Volumetric Mihrab / Lantern light shafts
            val rayPath1 = Path().apply {
                moveTo(rayOrigin.x - size.width * 0.08f, rayOrigin.y)
                lineTo(rayOrigin.x + size.width * 0.08f, rayOrigin.y)
                lineTo(size.width * (0.78f + tilt.x * 0.16f), size.height * 0.85f)
                lineTo(size.width * (0.22f + tilt.x * 0.16f), size.height * 0.85f)
                close()
            }
            drawPath(
                path = rayPath1,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ShrineGoldBright.copy(alpha = 0.08f * lanternPulse),
                        LanternAmber.copy(alpha = 0.03f * lanternPulse),
                        Color.Transparent
                    )
                )
            )

            // Warm sanctuary lantern bokeh glows in foreground depth layer
            val leftBokeh = Offset(
                size.width * 0.16f + tilt.x * 38f,
                size.height * 0.24f + tilt.y * 28f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LanternAmber.copy(alpha = 0.16f * lanternPulse),
                        Color.Transparent
                    ),
                    center = leftBokeh,
                    radius = size.minDimension * 0.34f
                ),
                radius = size.minDimension * 0.34f,
                center = leftBokeh
            )

            val rightBokeh = Offset(
                size.width * 0.84f + tilt.x * 42f,
                size.height * 0.56f + tilt.y * 32f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FerozaPrimary.copy(alpha = 0.14f * lanternPulse),
                        Color.Transparent
                    ),
                    center = rightBokeh,
                    radius = size.minDimension * 0.38f
                ),
                radius = size.minDimension * 0.38f,
                center = rightBokeh
            )

            // Drifting golden incense & Noor dust motes with 3D parallax
            particles.forEachIndexed { idx, (rx, ry, radius) ->
                val depthFactor = 0.6f + (idx % 3) * 0.45f
                val x = size.width * rx + sin(particlePhase + idx) * 20f + tilt.x * 28f * depthFactor
                val y = ((size.height * ry - (particlePhase / (2f * Math.PI.toFloat())) * 130f) % size.height + size.height) % size.height + tilt.y * 20f * depthFactor
                val alpha = (0.14f + 0.18f * cos(particlePhase + idx * 0.8f)).coerceIn(0.05f, 0.36f)
                val color = if (idx % 4 == 0) FerozaPrimary else ShrineGoldBright

                // Soft bloom halo around larger motes
                if (radius > 3f) {
                    drawCircle(
                        color = color.copy(alpha = alpha * 0.35f),
                        radius = radius * 2.6f,
                        center = Offset(x, y)
                    )
                }
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }
    }
}
