package com.limonatalp4.glasscalcproject.ui.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.exp

@Immutable
data class TiltOffset(
    val x: Float = 0f,
    val y: Float = 0f
)

/**
 * Provides the smoothed normalized device tilt in [-1f, 1f] on X and Y axes without forcing
 * parent recompositions when read inside draw/graphicsLayer phases.
 */
val LocalDeviceTiltProvider = staticCompositionLocalOf<() -> TiltOffset> {
    { TiltOffset(0f, 0f) }
}

/**
 * Tracks device tilt via [SensorManager] and [Sensor.TYPE_GYROSCOPE].
 * Battery-conscious lifecycle handling:
 * - Registers the gyroscope listener only when [enabled] is true and the lifecycle reaches ON_START.
 * - Immediately unregisters in ON_STOP and resets tilt to (0f, 0f) when disabled.
 */
@Composable
fun rememberGyroscopeTiltProvider(
    enabled: Boolean,
    highPrecision: Boolean
): () -> TiltOffset {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appContext = remember(context) { context.applicationContext ?: context }

    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }

    val sensorManager = remember(appContext) {
        runCatching {
            appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
    }
    val gyroscope = remember(sensorManager) {
        runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        }.getOrNull()
    }

    DisposableEffect(lifecycleOwner, sensorManager, gyroscope, enabled, highPrecision) {
        if (!enabled || sensorManager == null || gyroscope == null) {
            targetTiltX = 0f
            targetTiltY = 0f
            onDispose { }
        } else {
            var isRegistered = false
            var lastTimestampNs = 0L
            var integratedX = 0f
            var integratedY = 0f

            val samplingPeriod = if (highPrecision) {
                SensorManager.SENSOR_DELAY_GAME
            } else {
                SensorManager.SENSOR_DELAY_UI
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    if (event == null || event.values.size < 2) return
                    val nowNs = event.timestamp
                    if (lastTimestampNs == 0L) {
                        lastTimestampNs = nowNs
                        return
                    }
                    val dt = ((nowNs - lastTimestampNs) * 1e-9f).coerceIn(0f, 0.08f)
                    lastTimestampNs = nowNs
                    if (dt <= 0f) return

                    // Gyroscope values: [0]=wx (pitch around X), [1]=wy (roll around Y)
                    val wx = if (abs(event.values[0]) > 0.015f) event.values[0] else 0f
                    val wy = if (abs(event.values[1]) > 0.015f) event.values[1] else 0f

                    val decay = exp(-dt * 2.4f)
                    val sensitivity = 1.15f
                    integratedX = (integratedX * decay + wy * dt * sensitivity).coerceIn(-1f, 1f)
                    integratedY = (integratedY * decay + wx * dt * sensitivity).coerceIn(-1f, 1f)

                    targetTiltX = integratedX
                    targetTiltY = integratedY
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun registerSensor() {
                if (!isRegistered) {
                    lastTimestampNs = 0L
                    isRegistered = runCatching {
                        sensorManager.registerListener(listener, gyroscope, samplingPeriod)
                    }.getOrDefault(false)
                }
            }

            fun unregisterSensor() {
                if (isRegistered) {
                    runCatching { sensorManager.unregisterListener(listener) }
                    isRegistered = false
                    lastTimestampNs = 0L
                }
            }

            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                registerSensor()
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> registerSensor()
                    Lifecycle.Event.ON_STOP -> unregisterSensor()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                unregisterSensor()
            }
        }
    }

    val smoothXState = animateFloatAsState(
        targetValue = if (enabled) targetTiltX else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gyro_parallax_x"
    )
    val smoothYState = animateFloatAsState(
        targetValue = if (enabled) targetTiltY else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gyro_parallax_y"
    )

    return remember(enabled, smoothXState, smoothYState) {
        {
            if (enabled) {
                TiltOffset(x = smoothXState.value, y = smoothYState.value)
            } else {
                TiltOffset(0f, 0f)
            }
        }
    }
}
