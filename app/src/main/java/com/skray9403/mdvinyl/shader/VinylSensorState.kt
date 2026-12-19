package com.skray9403.mdvinyl.shader

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sqrt

@Immutable
data class DeviceMotion(
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val shakeEnergy: Float = 0f
)

@Composable
fun rememberDeviceMotion(): State<DeviceMotion> {
    val context = LocalContext.current
    val motionState = remember { mutableStateOf(DeviceMotion()) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || accel == null) {
            onDispose { }
        } else {
            var smoothX = 0f
            var smoothY = 0f
            var shake = 0f
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val gx = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                    val gy = (event.values[1] / 9.81f).coerceIn(-1f, 1f)
                    val gz = (event.values[2] / 9.81f).coerceIn(-1f, 1f)
                    smoothX += (gx - smoothX) * 0.14f
                    smoothY += (gy - smoothY) * 0.14f
                    val mag = sqrt(gx * gx + gy * gy + gz * gz)
                    val impulse = (kotlin.math.abs(mag - 1f) * 2.2f).coerceIn(0f, 1f)
                    shake = (shake * 0.90f + impulse * 0.25f).coerceIn(0f, 1f)
                    motionState.value = DeviceMotion(smoothX, smoothY, shake)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sm.unregisterListener(listener) }
        }
    }
    return motionState
}
