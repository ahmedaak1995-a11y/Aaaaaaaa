package com.example.ui.effects

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class RealisticHaptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun performBeadClick(isDividerBead: Boolean) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isDividerBead) {
                    // Distinct double-pulse tactile bump for 11th / 22nd / 33rd divider beads
                    val timings = longArrayOf(0L, 18L, 28L, 14L)
                    val amplitudes = intArrayOf(0, 175, 0, 115)
                    v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    v.vibrate(VibrationEffect.createOneShot(11L, 95))
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(if (isDividerBead) 22L else 10L)
            }
        }
    }

    fun performCycleComplete() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 22L, 45L, 26L, 45L, 38L)
                val amplitudes = intArrayOf(0, 130, 0, 185, 0, 230)
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(45L)
            }
        }
    }
}
