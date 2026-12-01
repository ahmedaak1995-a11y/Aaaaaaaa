package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.R
import com.example.data.model.AmbientSoundscape
import com.example.data.model.BeadMaterialStyle
import com.example.data.model.BeadSoundProfile
import java.util.Locale
import kotlin.random.Random

class SpiritualAudioManager(context: Context) {
    private val appContext = context.applicationContext

    private val soundPool: SoundPool
    private var ferozaSoundId: Int = 0
    private var woodSoundId: Int = 0
    private var kahramanSoundId: Int = 0
    private var dividerSoundId: Int = 0
    private var cycleChimeSoundId: Int = 0

    private var ambientPlayer: MediaPlayer? = null
    private var isAmbientDesired = false
    private var currentSoundscape = AmbientSoundscape.SHRINE_HIJAZ
    private var currentVolume = 0.45f

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        ferozaSoundId = runCatching { soundPool.load(appContext, R.raw.sound_bead_feroza, 1) }.getOrDefault(0)
        woodSoundId = runCatching { soundPool.load(appContext, R.raw.sound_bead_wood, 1) }.getOrDefault(0)
        kahramanSoundId = runCatching { soundPool.load(appContext, R.raw.sound_bead_kahraman, 1) }.getOrDefault(0)
        dividerSoundId = runCatching { soundPool.load(appContext, R.raw.sound_divider_bead, 1) }.getOrDefault(0)
        cycleChimeSoundId = runCatching { soundPool.load(appContext, R.raw.sound_cycle_chime, 1) }.getOrDefault(0)

        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val iqLocale = Locale("ar", "IQ")
                    val res = tts?.setLanguage(iqLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.setLanguage(Locale("ar"))
                    }
                    tts?.setSpeechRate(0.86f)
                    tts?.setPitch(0.95f)
                    isTtsReady = true
                }
            }
        }
    }

    fun playBeadTap(
        profile: BeadSoundProfile,
        beadMaterial: BeadMaterialStyle = BeadMaterialStyle.FEROZA_TURQUOISE,
        isDividerBead: Boolean = false
    ) {
        if (profile == BeadSoundProfile.SILENT) return
        val soundId = when {
            isDividerBead && dividerSoundId != 0 -> dividerSoundId
            profile == BeadSoundProfile.WOOD -> woodSoundId
            beadMaterial == BeadMaterialStyle.AMBER_KAHRAMAN || beadMaterial == BeadMaterialStyle.PEARL_GLASS -> kahramanSoundId
            else -> ferozaSoundId
        }
        if (soundId != 0) {
            val rate = 0.96f + Random.nextFloat() * 0.08f
            val vol = (0.80f + Random.nextFloat() * 0.14f).coerceIn(0.6f, 1.0f)
            soundPool.play(soundId, vol, vol, 1, 0, rate)
        }
    }

    fun playCycleCompleted(profile: BeadSoundProfile) {
        if (profile != BeadSoundProfile.SILENT && cycleChimeSoundId != 0) {
            soundPool.play(cycleChimeSoundId, 0.94f, 0.94f, 2, 0, 1.0f)
        }
    }

    fun speakArabicDhikr(text: String) {
        if (!isTtsReady || text.isBlank()) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dhikr_${System.currentTimeMillis()}")
        }
    }

    fun setAmbientConfig(enabled: Boolean, soundscape: AmbientSoundscape, volume: Float) {
        val scapeChanged = soundscape != currentSoundscape
        currentSoundscape = soundscape
        currentVolume = volume.coerceIn(0.1f, 1.0f)
        isAmbientDesired = enabled

        if (scapeChanged) {
            releaseAmbientPlayer()
        }

        if (enabled) {
            startAmbientIfNeeded()
            runCatching { ambientPlayer?.setVolume(currentVolume, currentVolume) }
        } else {
            pauseAmbient()
        }
    }

    fun onAppForeground() {
        if (isAmbientDesired) {
            startAmbientIfNeeded()
        }
    }

    fun onAppBackground() {
        pauseAmbient()
    }

    private fun rawResForSoundscape(soundscape: AmbientSoundscape): Int = when (soundscape) {
        AmbientSoundscape.SHRINE_HIJAZ -> R.raw.sound_ambient_shrine_hijaz
        AmbientSoundscape.KARBALA_SABA -> R.raw.sound_ambient_karbala_saba
        AmbientSoundscape.FAJR_DAWN -> R.raw.sound_ambient_fajr_dawn
        AmbientSoundscape.SANCTUARY_RAIN -> R.raw.sound_ambient_rain_sanctuary
    }

    private fun startAmbientIfNeeded() {
        try {
            if (ambientPlayer == null) {
                val resId = rawResForSoundscape(currentSoundscape)
                ambientPlayer = MediaPlayer.create(appContext, resId)?.apply {
                    isLooping = true
                    setVolume(currentVolume, currentVolume)
                }
            }
            ambientPlayer?.let { player ->
                if (!player.isPlaying) {
                    player.start()
                }
            }
        } catch (e: Exception) {
            Log.w("SpiritualAudio", "Unable to start ambient player: ${e.message}")
        }
    }

    private fun pauseAmbient() {
        try {
            ambientPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                }
            }
        } catch (e: Exception) {
            Log.w("SpiritualAudio", "Unable to pause ambient player: ${e.message}")
        }
    }

    private fun releaseAmbientPlayer() {
        runCatching {
            ambientPlayer?.stop()
            ambientPlayer?.release()
            ambientPlayer = null
        }
    }

    fun release() {
        runCatching { soundPool.release() }
        releaseAmbientPlayer()
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }
}
