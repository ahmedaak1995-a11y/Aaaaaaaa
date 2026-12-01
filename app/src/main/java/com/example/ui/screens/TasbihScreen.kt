package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BeadMaterialStyle
import com.example.data.model.BeadSoundProfile
import com.example.data.model.DhikrEntry
import com.example.data.model.PresetDhikrCatalog
import com.example.ui.components.SpiritualScenesCatalog
import com.example.ui.components.TasbihBeadRing
import com.example.ui.effects.RealisticHaptics
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EmeraldSacred
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassCircleButton
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.viewmodel.SabhahDashboardState

@Composable
fun TasbihScreen(
    state: SabhahDashboardState,
    cycleBannerText: String?,
    onTapBead: (DhikrEntry, BeadSoundProfile, BeadMaterialStyle, Boolean) -> Unit,
    onSpeakDhikr: (DhikrEntry) -> Unit,
    onSelectDhikr: (String) -> Unit,
    onResetCycle: (String) -> Unit,
    onToggleSoundProfile: (BeadSoundProfile) -> Unit,
    onToggleAmbient: (Boolean) -> Unit,
    onCycleBackground: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val realisticHaptics = androidx.compose.runtime.remember(context) { RealisticHaptics(context) }
    val activeDhikr = state.activeDhikr ?: state.dhikrItems.firstOrNull()
    val soundProfile = BeadSoundProfile.fromKey(state.profile.preferredSound)
    val scene = SpiritualScenesCatalog.scenes.getOrElse(state.visualPrefs.selectedBackgroundIndex) {
        SpiritualScenesCatalog.scenes.first()
    }
    val todayTotal = state.todayLog?.totalCount ?: 0L

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Utility Bar: Dynamic Background Switcher & Audio Controls
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassPill(
                onClick = onCycleBackground,
                accentColor = ShrineGold,
                modifier = Modifier.testTag("cycle_background_pill")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Wallpaper,
                        contentDescription = "تبديل المشهد الروحاني",
                        tint = ShrineGoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = scene.arabicTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Sanctuary Ambient Audio Toggle
                LiquidGlassCircleButton(
                    onClick = { onToggleAmbient(!state.profile.ambientEnabled) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_ambient_button"),
                    accentColor = if (state.profile.ambientEnabled) FerozaPrimary else TextMutedLight
                ) {
                    Icon(
                        imageVector = if (state.profile.ambientEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = "الصوت الروحاني الهادئ",
                        tint = if (state.profile.ambientEnabled) FerozaBright else TextSecondaryLight,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Bead Tap Sound Cycle Button
                val nextSound = when (soundProfile) {
                    BeadSoundProfile.FEROZA -> BeadSoundProfile.WOOD
                    BeadSoundProfile.WOOD -> BeadSoundProfile.SILENT
                    BeadSoundProfile.SILENT -> BeadSoundProfile.FEROZA
                }
                LiquidGlassCircleButton(
                    onClick = { onToggleSoundProfile(nextSound) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_bead_sound_button"),
                    accentColor = if (soundProfile != BeadSoundProfile.SILENT) ShrineGold else TextMutedLight
                ) {
                    Icon(
                        imageVector = if (soundProfile == BeadSoundProfile.SILENT)
                            Icons.AutoMirrored.Filled.VolumeOff
                        else
                            Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "تبديل صوت الحبة",
                        tint = if (soundProfile != BeadSoundProfile.SILENT) ShrineGoldBright else TextSecondaryLight,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Reset Cycle Button
                if (activeDhikr != null) {
                    LiquidGlassCircleButton(
                        onClick = { onResetCycle(activeDhikr.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reset_cycle_button"),
                        accentColor = ShrineGold
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تصفير الدورة الحالية",
                            tint = TextPrimaryLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick horizontal Dhikr Switcher Strip
        if (state.dhikrItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.dhikrItems.forEach { item ->
                    val isSelected = item.id == activeDhikr?.id
                    LiquidGlassPill(
                        selected = isSelected,
                        accentColor = if (item.isZahraSpecial) ShrineGold else FerozaPrimary,
                        onClick = { onSelectDhikr(item.id) },
                        modifier = Modifier.testTag("dhikr_chip_${item.id}")
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) TextPrimaryLight else TextSecondaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active Dhikr Liquid Glass Card
        if (activeDhikr != null) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                accentGlowColor = if (activeDhikr.isZahraSpecial) ShrineGold else FerozaPrimary,
                goldAccent = activeDhikr.isZahraSpecial,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            selected = true,
                            accentColor = ShrineGold,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${activeDhikr.categoryEnum.arabicLabel} • ${soundProfile.arabicLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ShrineGoldBright
                            )
                        }

                        LiquidGlassPill(
                            onClick = { onSpeakDhikr(activeDhikr) },
                            accentColor = FerozaPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("speak_dhikr_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = "نطق الذكر",
                                    tint = FerozaBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "استمع",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FerozaBright
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (activeDhikr.isZahraSpecial) {
                        val (phrase, phasePos, phaseTarget) = PresetDhikrCatalog.zahraPhaseInfo(activeDhikr.currentCount)
                        Text(
                            text = phrase,
                            style = MaterialTheme.typography.displayMedium,
                            color = ShrineGoldBright,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "المرحلة الحالية: $phasePos من $phaseTarget • تسبيحة السيدة الزهراء (عليها السلام)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryLight,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = activeDhikr.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimaryLight,
                            textAlign = TextAlign.Center
                        )
                        if (activeDhikr.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeDhikr.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryLight,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = cycleBannerText != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LiquidGlassPill(
                selected = true,
                accentColor = EmeraldSacred,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = ShrineGoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = cycleBannerText ?: "",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Main Interactive Liquid Glass 33-Bead Ring
        if (activeDhikr != null) {
            TasbihBeadRing(
                currentCount = activeDhikr.currentCount,
                targetCount = activeDhikr.targetCount,
                beadMaterial = state.visualPrefs.beadMaterial,
                onTap = {
                    val nextRaw = activeDhikr.currentCount + 1L
                    val willCompleteCycle = nextRaw >= activeDhikr.targetCount
                    val isDivider = nextRaw % 11L == 0L
                    if (willCompleteCycle) {
                        realisticHaptics.performCycleComplete()
                    } else {
                        realisticHaptics.performBeadClick(isDividerBead = isDivider)
                    }
                    onTapBead(
                        activeDhikr,
                        soundProfile,
                        state.visualPrefs.beadMaterial,
                        state.visualPrefs.spokenCompletionEnabled
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Liquid Glass Metrics Strip
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetricMiniColumn(
                    label = "الدورات",
                    value = (activeDhikr?.cyclesCompleted ?: 0L).toString(),
                    accent = ShrineGoldBright
                )
                MetricMiniColumn(
                    label = "إجمالي الذكر",
                    value = (activeDhikr?.totalCompletedCount ?: 0L).toString(),
                    accent = FerozaBright
                )
                MetricMiniColumn(
                    label = "ورد اليوم",
                    value = "$todayTotal / ${state.profile.dailyGoal}",
                    accent = TextPrimaryLight
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun MetricMiniColumn(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = CairoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryLight
        )
    }
}
