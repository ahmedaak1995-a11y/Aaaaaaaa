package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.view.WindowCompat

private val SabhahColorScheme = darkColorScheme(
    primary = FerozaPrimary,
    onPrimary = SanctuaryDeep,
    primaryContainer = FerozaDeep,
    onPrimaryContainer = TextPrimaryLight,
    secondary = ShrineGold,
    onSecondary = SanctuaryDeep,
    secondaryContainer = SanctuaryElevated,
    onSecondaryContainer = ShrineGoldBright,
    tertiary = LanternAmber,
    onTertiary = SanctuaryDeep,
    background = SanctuaryDeep,
    onBackground = TextPrimaryLight,
    surface = SanctuarySurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = SanctuaryElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = GlassBorderSubtle,
    error = DangerRose,
    onError = SanctuaryDeep
)

private val SabhahShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun AlSabhahTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = SabhahColorScheme,
        typography = AppTypography,
        shapes = SabhahShapes,
        content = content
    )
}
