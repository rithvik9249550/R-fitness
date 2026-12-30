package com.example.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Provides smooth, low-pass filtered tilt parallax offsets (-1f..1f) from device motion sensors
 * when enabled and supported, gracefully falling back to (0f, 0f).
 */
@Composable
fun rememberTiltParallax(enabled: Boolean): Pair<Float, Float> {
    val context = LocalContext.current
    var tilt by remember { mutableStateOf(Pair(0f, 0f)) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            tilt = Pair(0f, 0f)
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            tilt = Pair(0f, 0f)
            return@DisposableEffect onDispose {}
        }

        var smoothX = 0f
        var smoothY = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX: Float
                val rawY: Float
                when (event.sensor.type) {
                    Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                        rawX = (event.values.getOrNull(1) ?: 0f) * 2.2f
                        rawY = (event.values.getOrNull(0) ?: 0f) * 2.2f
                    }
                    else -> {
                        rawX = -(event.values.getOrNull(0) ?: 0f) / 6.0f
                        rawY = ((event.values.getOrNull(1) ?: 0f) - 4.5f) / 6.0f
                    }
                }
                val clampedX = rawX.coerceIn(-1f, 1f)
                val clampedY = rawY.coerceIn(-1f, 1f)
                smoothX += (clampedX - smoothX) * 0.14f
                smoothY += (clampedY - smoothY) * 0.14f
                tilt = Pair(smoothX, smoothY)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
    return tilt
}
