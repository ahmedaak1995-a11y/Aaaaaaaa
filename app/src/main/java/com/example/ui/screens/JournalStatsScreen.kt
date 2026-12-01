package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EmeraldSacred
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LanternAmber
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.viewmodel.SabhahDashboardState

@Composable
fun JournalStatsScreen(
    state: SabhahDashboardState,
    onUpdateDailyGoal: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayTotal = state.todayLog?.totalCount ?: 0L
    val goal = state.profile.dailyGoal.coerceAtLeast(1L)
    val goalProgress = (todayTotal.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val recentLogs = remember(state.dailyLogs) {
        state.dailyLogs.take(7).reversed()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = "السجل والروحانيات",
                style = MaterialTheme.typography.headlineLarge,
                color = ShrineGoldBright
            )
            Text(
                text = "متابعة وردك اليومي من الاستغفار والصلوات",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryLight
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Daily Goal Progress Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                goldAccent = true,
                accentGlowColor = ShrineGold
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "الورد اليومي المستهدف",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "$todayTotal من $goal تسبيحة اليوم",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ShrineGoldBright
                            )
                        }
                        Text(
                            text = "${(goalProgress * 100).toInt()}%",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium,
                            color = FerozaBright
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { goalProgress },
                        color = ShrineGoldBright,
                        trackColor = TextMutedLight.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "تعديل الهدف اليومي:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(100L, 300L, 500L, 1000L).forEach { target ->
                            LiquidGlassPill(
                                selected = state.profile.dailyGoal == target,
                                accentColor = ShrineGold,
                                onClick = { onUpdateDailyGoal(target) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("goal_pill_$target")
                            ) {
                                Text(
                                    text = target.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.profile.dailyGoal == target) ShrineGoldBright else TextSecondaryLight
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Lifetime Spiritual Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatGlassTile(
                    title = "الاستغفار",
                    value = state.profile.totalIstighfar.toString(),
                    accent = FerozaPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatGlassTile(
                    title = "الصلوات",
                    value = state.profile.totalSalawat.toString(),
                    accent = ShrineGold,
                    modifier = Modifier.weight(1f)
                )
                StatGlassTile(
                    title = "المجموع",
                    value = state.profile.totalTasbih.toString(),
                    accent = EmeraldSacred,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7-Day Activity Chart Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlowColor = FerozaPrimary
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "حصاد الأيام الأخيرة",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "مجموع التسبيح والاستغفار اليومي",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryLight
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (recentLogs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ابدأ بالتسبيح اليوم ليظهر سجل أيامك هنا",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryLight
                            )
                        }
                    } else {
                        val maxVal = (recentLogs.maxOfOrNull { it.totalCount } ?: 1L).coerceAtLeast(10L)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val count = recentLogs.size.coerceAtLeast(1)
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.44f).coerceAtMost(42.dp.toPx())

                            recentLogs.forEachIndexed { idx, log ->
                                val ratio = (log.totalCount.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                                val barHeight = size.height * 0.85f * ratio
                                val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                                val y = size.height - barHeight

                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(FerozaBright, FerozaPrimary, LanternAmber.copy(alpha = 0.7f))
                                    ),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            recentLogs.forEach { log ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = log.totalCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShrineGoldBright
                                    )
                                    Text(
                                        text = log.dateKey.takeLast(5),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedLight
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Spiritual Quote / Iraqi Hadith Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                goldAccent = true,
                accentGlowColor = ShrineGold
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "من وصايا أمير المؤمنين (عليه السلام)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ShrineGoldBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "«تَعَطَّرُوا بِالِاسْتِغْفَارِ لَا تَفْضَحْكُمْ رَوَائِحُ الذُّنُوبِ»",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimaryLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StatGlassTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        accentGlowColor = accent,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondaryLight
            )
        }
    }
}
