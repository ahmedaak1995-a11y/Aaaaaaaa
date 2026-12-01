package com.example.ui.effects

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext

/**
 * Normalized device tilt (-1f..1f on X and Y) from hardware gravity/accelerometer sensor
 * for realistic parallax depth, glass specular refraction, and bead tassel sway.
 */
val LocalDeviceTilt = compositionLocalOf { Offset.Zero }

@Composable
fun ProvideDeviceTilt(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var smoothedTilt by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            onDispose { }
        } else {
            var filteredX = 0f
            var filteredY = 0f
            val alpha = 0.14f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val normX = (-event.values[0] / 6.5f).coerceIn(-1f, 1f)
                    val normY = ((event.values[1] - 4.5f) / 6.5f).coerceIn(-1f, 1f)
                    filteredX += alpha * (normX - filteredX)
                    filteredY += alpha * (normY - filteredY)
                    smoothedTilt = Offset(filteredX, filteredY)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    CompositionLocalProvider(LocalDeviceTilt provides smoothedTilt) {
        content()
    }
}
