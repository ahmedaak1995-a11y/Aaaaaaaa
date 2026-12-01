package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SpiritualAudioManager
import com.example.data.local.UserPreferencesStore
import com.example.data.local.VisualPreferences
import com.example.data.model.AmbientSoundscape
import com.example.data.model.BeadMaterialStyle
import com.example.data.model.BeadSoundProfile
import com.example.data.model.DailyDhikrLog
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrEntry
import com.example.data.model.PresetDhikrCatalog
import com.example.data.model.UserStatsProfile
import com.example.data.remote.SabhahRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SabhahDashboardState(
    val profile: UserStatsProfile,
    val dhikrItems: List<DhikrEntry>,
    val activeDhikr: DhikrEntry?,
    val dailyLogs: List<DailyDhikrLog>,
    val todayLog: DailyDhikrLog?,
    val visualPrefs: VisualPreferences
)

sealed interface SabhahEvent {
    data class CycleCompleted(val dhikrTitle: String) : SabhahEvent
    data class Message(val text: String) : SabhahEvent
}

class SabhahViewModel(
    private val repository: SabhahRepository,
    private val prefsStore: UserPreferencesStore,
    private val audioManager: SpiritualAudioManager,
    private val sessionDisplayName: String
) : ViewModel() {

    private val _events = MutableSharedFlow<SabhahEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SabhahEvent> = _events.asSharedFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    init {
        viewModelScope.launch {
            repository.ensureInitialized(sessionDisplayName)
        }
    }

    val uiState: StateFlow<UiState<SabhahDashboardState>> = combine(
        repository.observeProfile(),
        repository.observeDhikrItems(),
        repository.observeDailyLogs(),
        prefsStore.preferencesFlow
    ) { profile, items, logs, visualPrefs ->
        val safeProfile = profile ?: UserStatsProfile(displayName = sessionDisplayName)
        audioManager.setAmbientConfig(
            enabled = safeProfile.ambientEnabled,
            soundscape = visualPrefs.ambientSoundscape,
            volume = visualPrefs.ambientVolume
        )

        val active = items.firstOrNull { it.id == visualPrefs.activeDhikrId } ?: items.firstOrNull()
        val todayKey = todayDateKey()
        val todayLog = logs.firstOrNull { it.dateKey == todayKey }

        UiState.Success(
            SabhahDashboardState(
                profile = safeProfile,
                dhikrItems = items,
                activeDhikr = active,
                dailyLogs = logs,
                todayLog = todayLog,
                visualPrefs = visualPrefs
            )
        ) as UiState<SabhahDashboardState>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing Sabhah state", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل بيانات السبحة"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun selectActiveDhikr(dhikrId: String) {
        viewModelScope.launch {
            prefsStore.setActiveDhikrId(dhikrId)
        }
    }

    fun onBeadTapped(
        dhikr: DhikrEntry,
        soundProfile: BeadSoundProfile,
        beadMaterial: BeadMaterialStyle = BeadMaterialStyle.FEROZA_TURQUOISE,
        spokenCompletionEnabled: Boolean = true
    ) {
        val nextRaw = dhikr.currentCount + 1L
        val isDivider = nextRaw % 11L == 0L
        audioManager.playBeadTap(
            profile = soundProfile,
            beadMaterial = beadMaterial,
            isDividerBead = isDivider
        )
        viewModelScope.launch {
            val result = repository.recordTap(dhikr, todayDateKey())
            result.onSuccess { completedCycle ->
                if (completedCycle) {
                    audioManager.playCycleCompleted(soundProfile)
                    if (spokenCompletionEnabled && soundProfile != BeadSoundProfile.SILENT) {
                        audioManager.speakArabicDhikr("تقبل الله أعمالكم")
                    }
                    _events.emit(SabhahEvent.CycleCompleted(dhikr.title))
                }
            }.onFailure { err ->
                _events.emit(SabhahEvent.Message(err.localizedMessage ?: "تعذر حفظ التسبيحة"))
            }
        }
    }

    fun speakActiveDhikr(dhikr: DhikrEntry) {
        val phrase = if (dhikr.isZahraSpecial) {
            PresetDhikrCatalog.zahraPhaseInfo(dhikr.currentCount).first
        } else {
            dhikr.title
        }
        audioManager.speakArabicDhikr(phrase)
    }

    fun resetCurrentCycle(dhikrId: String) {
        viewModelScope.launch {
            repository.resetDhikrCycle(dhikrId)
                .onSuccess { _events.emit(SabhahEvent.Message("تم تصفير الدورة الحالية")) }
                .onFailure { _events.emit(SabhahEvent.Message("تعذر تصفير العداد")) }
        }
    }

    fun addCustomDhikr(
        title: String,
        subtitle: String,
        category: DhikrCategory,
        targetCount: Long,
        currentItemsCount: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addCustomDhikr(
                title = title,
                subtitle = subtitle,
                category = category,
                targetCount = targetCount,
                nextSortOrder = (currentItemsCount + 1).toLong()
            )
            _isMutating.value = false
            result.onSuccess { newId ->
                prefsStore.setActiveDhikrId(newId)
                _events.emit(SabhahEvent.Message("تمت إضافة الذكر إلى قائمتك"))
            }.onFailure { err ->
                _events.emit(SabhahEvent.Message(err.localizedMessage ?: "تعذر إضافة الذكر"))
            }
        }
    }

    fun deleteCustomDhikr(dhikrId: String) {
        viewModelScope.launch {
            repository.deleteCustomDhikr(dhikrId)
                .onSuccess { _events.emit(SabhahEvent.Message("تم حذف الذكر")) }
                .onFailure { _events.emit(SabhahEvent.Message("تعذر حذف الذكر")) }
        }
    }

    fun updateSoundProfile(profile: BeadSoundProfile) {
        audioManager.playBeadTap(profile)
        viewModelScope.launch {
            repository.updateAudioAndReminderPreferences(preferredSound = profile.key)
        }
    }

    fun toggleAmbientAudio(enabled: Boolean) {
        val currentState = (uiState.value as? UiState.Success)?.data
        val scape = currentState?.visualPrefs?.ambientSoundscape ?: AmbientSoundscape.SHRINE_HIJAZ
        val vol = currentState?.visualPrefs?.ambientVolume ?: 0.45f
        audioManager.setAmbientConfig(enabled, scape, vol)
        viewModelScope.launch {
            repository.updateAudioAndReminderPreferences(ambientEnabled = enabled)
        }
    }

    fun setAmbientSoundscape(soundscape: AmbientSoundscape) {
        viewModelScope.launch {
            prefsStore.setAmbientSoundscape(soundscape)
            val currentState = (uiState.value as? UiState.Success)?.data
            val vol = currentState?.visualPrefs?.ambientVolume ?: 0.45f
            if (currentState?.profile?.ambientEnabled != true) {
                repository.updateAudioAndReminderPreferences(ambientEnabled = true)
                audioManager.setAmbientConfig(true, soundscape, vol)
            } else {
                audioManager.setAmbientConfig(true, soundscape, vol)
            }
        }
    }

    fun setAmbientVolume(volume: Float) {
        viewModelScope.launch {
            prefsStore.setAmbientVolume(volume)
        }
    }

    fun setSpokenCompletionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setSpokenCompletionEnabled(enabled)
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateAudioAndReminderPreferences(
                reminderEnabled = enabled,
                reminderHour = hour.toLong(),
                reminderMinute = minute.toLong()
            )
        }
    }

    fun updateDailyGoal(goal: Long) {
        viewModelScope.launch {
            repository.updateAudioAndReminderPreferences(dailyGoal = goal)
                .onSuccess { _events.emit(SabhahEvent.Message("تم تحديث الهدف اليومي")) }
        }
    }

    fun setAutoRotateBackgrounds(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoRotateBackgrounds(enabled)
        }
    }

    fun setSelectedBackgroundIndex(index: Int) {
        viewModelScope.launch {
            prefsStore.setSelectedBackgroundIndex(index)
        }
    }

    fun cycleNextBackground(currentIndex: Int) {
        viewModelScope.launch {
            prefsStore.setSelectedBackgroundIndex((currentIndex + 1) % 4)
        }
    }

    fun setBeadMaterial(style: BeadMaterialStyle) {
        viewModelScope.launch {
            prefsStore.setBeadMaterial(style)
        }
    }

    private companion object {
        const val TAG = "SabhahVM"
    }
}
