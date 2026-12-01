package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.auth.GoogleAuthHelper
import com.example.data.model.AmbientSoundscape
import com.example.data.model.BeadMaterialStyle
import com.example.data.model.BeadSoundProfile
import com.example.data.model.SessionMode
import com.example.notifications.IstighfarReminderScheduler
import com.example.ui.components.SpiritualScenesCatalog
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.DangerRose
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.SanctuaryDeep
import com.example.ui.theme.SanctuarySurface
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.viewmodel.SabhahDashboardState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRemindersScreen(
    state: SabhahDashboardState,
    sessionMode: SessionMode,
    onUpdateSoundProfile: (BeadSoundProfile) -> Unit,
    onToggleAmbient: (Boolean) -> Unit,
    onSelectAmbientSoundscape: (AmbientSoundscape) -> Unit,
    onChangeAmbientVolume: (Float) -> Unit,
    onToggleSpokenCompletion: (Boolean) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onToggleAutoRotateBg: (Boolean) -> Unit,
    onSelectBgIndex: (Int) -> Unit,
    onSelectBeadMaterial: (BeadMaterialStyle) -> Unit,
    onGoogleLinkedFromGuest: () -> Unit,
    onSignedOut: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showTimePicker by remember { mutableStateOf(false) }
    var isLinkingGoogle by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            onFeedbackMessage("يرجى السماح بالإشعارات لتفعيل تذكير الاستغفار اليومي")
        }
        pendingNotificationAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingNotificationAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val currentSound = BeadSoundProfile.fromKey(state.profile.preferredSound)
    val formattedTime = remember(state.profile.reminderHour, state.profile.reminderMinute) {
        String.format(Locale.US, "%02d:%02d", state.profile.reminderHour, state.profile.reminderMinute)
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
                text = "التذكير والإعدادات",
                style = MaterialTheme.typography.headlineLarge,
                color = ShrineGoldBright
            )
            Text(
                text = "إشعارات الاستغفار، الأصوات الروحانية، والخلفيات المتجددة",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryLight
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Account / Guest Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                goldAccent = true,
                accentGlowColor = ShrineGold
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = ShrineGoldBright,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            when (sessionMode) {
                                is SessionMode.Authenticated -> {
                                    Text(
                                        text = sessionMode.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryLight
                                    )
                                    Text(
                                        text = sessionMode.email ?: "متصل بحساب Google • مزامنة سحابية نشطة",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FerozaBright
                                    )
                                }
                                SessionMode.Guest -> {
                                    Text(
                                        text = "وضع الضيف",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryLight
                                    )
                                    Text(
                                        text = "يتم حفظ تسبيحك محلياً على الجهاز",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondaryLight
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (sessionMode) {
                        is SessionMode.Authenticated -> {
                            Button(
                                onClick = {
                                    GoogleAuthHelper.signOut(credentialManager, scope) {
                                        onSignedOut()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DangerRose.copy(alpha = 0.20f),
                                    contentColor = DangerRose
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تسجيل الخروج", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                        SessionMode.Guest -> {
                            Button(
                                onClick = {
                                    isLinkingGoogle = true
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLinkingGoogle = false
                                            onGoogleLinkedFromGuest()
                                        },
                                        onAuthError = { msg ->
                                            isLinkingGoogle = false
                                            onFeedbackMessage(msg)
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isLinkingGoogle = false }
                                    )
                                },
                                enabled = !isLinkingGoogle,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FerozaPrimary,
                                    contentColor = SanctuaryDeep
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("link_google_button")
                            ) {
                                if (isLinkingGoogle) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = SanctuaryDeep,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تسجيل الدخول بحساب Google للمزامنة",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Daily Istighfar Reminder Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlowColor = FerozaPrimary
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تذكير الاستغفار اليومي",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "إشعار يومي بصوت روحاني في الساعة $formattedTime",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryLight
                            )
                        }
                        Switch(
                            checked = state.profile.reminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    runWithNotificationPermission {
                                        val h = state.profile.reminderHour.toInt()
                                        val m = state.profile.reminderMinute.toInt()
                                        IstighfarReminderScheduler.scheduleDailyReminder(context, h, m)
                                        onUpdateReminder(true, h, m)
                                        onFeedbackMessage("تم تفعيل تذكير الاستغفار اليومي")
                                    }
                                } else {
                                    IstighfarReminderScheduler.cancelDailyReminder(context)
                                    onUpdateReminder(
                                        false,
                                        state.profile.reminderHour.toInt(),
                                        state.profile.reminderMinute.toInt()
                                    )
                                    onFeedbackMessage("تم إيقاف التذكير اليومي")
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SanctuaryDeep,
                                checkedTrackColor = FerozaPrimary
                            ),
                            modifier = Modifier.testTag("reminder_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassPill(
                            onClick = { showTimePicker = true },
                            accentColor = ShrineGold,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_reminder_time_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = ShrineGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "الوقت: $formattedTime",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ShrineGoldBright
                                )
                            }
                        }

                        LiquidGlassPill(
                            onClick = {
                                runWithNotificationPermission {
                                    IstighfarReminderScheduler.sendImmediateTestReminder(context)
                                    onFeedbackMessage("تم إرسال إشعار تجريبي للاستغفار")
                                }
                            },
                            accentColor = FerozaPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_reminder_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = FerozaBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تجربة الإشعار",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FerozaBright
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Real Spiritual Sounds Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlowColor = ShrineGold
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "الأصوات الروحانية الحقيقية",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BeadSoundProfile.entries.forEach { profile ->
                            val isSelected = currentSound == profile
                            LiquidGlassPill(
                                selected = isSelected,
                                accentColor = ShrineGold,
                                onClick = { onUpdateSoundProfile(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sound_profile_${profile.key}")
                            ) {
                                Text(
                                    text = profile.arabicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) ShrineGoldBright else TextSecondaryLight
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "أجواء الحرم الروحانية",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "صوت خاشع هادئ بمقام الحجاز أثناء التسبيح",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryLight
                            )
                        }
                        Switch(
                            checked = state.profile.ambientEnabled,
                            onCheckedChange = onToggleAmbient,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SanctuaryDeep,
                                checkedTrackColor = ShrineGold
                            ),
                            modifier = Modifier.testTag("ambient_sound_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "المشهد الصوتي الروحاني",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondaryLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AmbientSoundscape.entries.forEach { scape ->
                            val isSelected = state.visualPrefs.ambientSoundscape == scape
                            LiquidGlassPill(
                                selected = isSelected,
                                accentColor = FerozaPrimary,
                                onClick = { onSelectAmbientSoundscape(scape) },
                                modifier = Modifier.testTag("soundscape_${scape.key}")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = scape.arabicLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) FerozaBright else TextPrimaryLight
                                    )
                                    Text(
                                        text = scape.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryLight
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مستوى صوت الأجواء",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryLight
                        )
                        Text(
                            text = "${(state.visualPrefs.ambientVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ShrineGoldBright
                        )
                    }
                    Slider(
                        value = state.visualPrefs.ambientVolume,
                        onValueChange = onChangeAmbientVolume,
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = ShrineGoldBright,
                            activeTrackColor = FerozaPrimary,
                            inactiveTrackColor = TextMutedLight.copy(alpha = 0.25f)
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "عبارة القبول عند إتمام الدورة",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "نطق «تقبل الله أعمالكم» مع نغمة القانون العراقي",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryLight
                            )
                        }
                        Switch(
                            checked = state.visualPrefs.spokenCompletionEnabled,
                            onCheckedChange = onToggleSpokenCompletion,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SanctuaryDeep,
                                checkedTrackColor = FerozaPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Dynamic Spiritual Backgrounds & Bead Style Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlowColor = FerozaPrimary
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الصور الروحانية المتغيرة",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "تغيير تلقائي ديناميكي لمشاهد العتبات والمسبحة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryLight
                            )
                        }
                        Switch(
                            checked = state.visualPrefs.autoRotateBackgrounds,
                            onCheckedChange = onToggleAutoRotateBg,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SanctuaryDeep,
                                checkedTrackColor = FerozaPrimary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpiritualScenesCatalog.scenes.forEach { scene ->
                            val isSelected = state.visualPrefs.selectedBackgroundIndex == scene.index
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(96.dp)
                                    .clickable { onSelectBgIndex(scene.index) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 92.dp, height = 128.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) ShrineGoldBright else TextMutedLight.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Image(
                                        painter = painterResource(id = scene.drawableRes),
                                        contentDescription = scene.arabicTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = scene.arabicTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) ShrineGoldBright else TextSecondaryLight
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "خامة حبات المسبحة",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BeadMaterialStyle.entries.forEach { style ->
                            val selected = state.visualPrefs.beadMaterial == style
                            LiquidGlassPill(
                                selected = selected,
                                accentColor = FerozaPrimary,
                                onClick = { onSelectBeadMaterial(style) }
                            ) {
                                Text(
                                    text = style.arabicLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) FerozaBright else TextSecondaryLight
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = state.profile.reminderHour.toInt(),
            initialMinute = state.profile.reminderMinute.toInt(),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = SanctuarySurface,
            titleContentColor = ShrineGoldBright,
            title = { Text("وقت التذكير اليومي بالاستغفار") },
            text = {
                TimePicker(state = timeState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTimePicker = false
                        runWithNotificationPermission {
                            IstighfarReminderScheduler.scheduleDailyReminder(
                                context,
                                timeState.hour,
                                timeState.minute
                            )
                            onUpdateReminder(true, timeState.hour, timeState.minute)
                            onFeedbackMessage("تم ضبط التذكير اليومي على ${String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)}")
                        }
                    }
                ) {
                    Text("حفظ", color = FerozaBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("إلغاء", color = TextSecondaryLight)
                }
            }
        )
    }
}
