package com.limonatalp4.glasscalcproject.ui.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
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

private class TiltTargetHolder {
    @Volatile var targetX: Float = 0f
    @Volatile var targetY: Float = 0f
}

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
 * - Smooths updates strictly inside a frame loop so sensor events never trigger Compose recompositions.
 */
@Composable
fun rememberGyroscopeTiltProvider(
    enabled: Boolean,
    highPrecision: Boolean
): () -> TiltOffset {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appContext = remember(context) { context.applicationContext ?: context }

    val targetHolder = remember { TiltTargetHolder() }
    val smoothXState = remember { mutableFloatStateOf(0f) }
    val smoothYState = remember { mutableFloatStateOf(0f) }

    val sensorManager = remember(appContext) {
        runCatching {
            appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
    }
    val displayManager = remember(appContext) {
        runCatching {
            appContext.getSystemService(DisplayManager::class.java)
        }.getOrNull()
    }
    val gyroscope = remember(sensorManager) {
        runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        }.getOrNull()
    }

    DisposableEffect(lifecycleOwner, sensorManager, displayManager, gyroscope, enabled, highPrecision) {
        if (!enabled || sensorManager == null || gyroscope == null) {
            targetHolder.targetX = 0f
            targetHolder.targetY = 0f
            smoothXState.floatValue = 0f
            smoothYState.floatValue = 0f
            onDispose { }
        } else {
            var isRegistered = false
            var lastTimestampNs = 0L
            var integratedX = 0f
            var integratedY = 0f
            var currentRotation = runCatching {
                displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            }.getOrDefault(Surface.ROTATION_0)

            val displayListener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = Unit
                override fun onDisplayRemoved(displayId: Int) = Unit
                override fun onDisplayChanged(displayId: Int) {
                    if (displayId == Display.DEFAULT_DISPLAY) {
                        currentRotation = runCatching {
                            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                        }.getOrDefault(Surface.ROTATION_0)
                    }
                }
            }

            val samplingPeriod = if (highPrecision) {
                SensorManager.SENSOR_DELAY_GAME
            } else {
                SensorManager.SENSOR_DELAY_UI
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    if (event == null || event.values.size < 2) return
                    val rawX = event.values[0]
                    val rawY = event.values[1]
                    if (!rawX.isFinite() || !rawY.isFinite()) return

                    val nowNs = event.timestamp
                    if (lastTimestampNs == 0L) {
                        lastTimestampNs = nowNs
                        return
                    }
                    val rawDt = (nowNs - lastTimestampNs) * 1e-9f
                    lastTimestampNs = nowNs
                    if (!rawDt.isFinite() || rawDt <= 0f) return
                    val dt = rawDt.coerceIn(0f, 0.08f)

                    // Remap gyroscope axes [0]=pitch (X), [1]=roll (Y) to current screen orientation
                    val (mappedX, mappedY) = when (currentRotation) {
                        Surface.ROTATION_90 -> -rawY to rawX
                        Surface.ROTATION_180 -> -rawX to -rawY
                        Surface.ROTATION_270 -> rawY to -rawX
                        else -> rawX to rawY
                    }
                    val wx = if (abs(mappedX) > 0.015f) mappedX else 0f
                    val wy = if (abs(mappedY) > 0.015f) mappedY else 0f

                    val decay = exp(-dt * 2.4f)
                    val sensitivity = 1.15f
                    val nextX = integratedX * decay + wy * dt * sensitivity
                    val nextY = integratedY * decay + wx * dt * sensitivity
                    integratedX = if (nextX.isFinite()) nextX.coerceIn(-1f, 1f) else 0f
                    integratedY = if (nextY.isFinite()) nextY.coerceIn(-1f, 1f) else 0f

                    targetHolder.targetX = integratedX
                    targetHolder.targetY = integratedY
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun registerSensor() {
                if (!isRegistered) {
                    lastTimestampNs = 0L
                    currentRotation = runCatching {
                        displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                    }.getOrDefault(Surface.ROTATION_0)
                    try {
                        displayManager?.registerDisplayListener(displayListener, null)
                    } catch (_: Throwable) {
                    }
                    isRegistered = runCatching {
                        sensorManager.registerListener(listener, gyroscope, samplingPeriod)
                    }.getOrDefault(false)
                    if (!isRegistered) {
                        try {
                            displayManager?.unregisterDisplayListener(displayListener)
                        } catch (_: Throwable) {
                        }
                    }
                }
            }

            fun unregisterSensor() {
                if (isRegistered) {
                    try {
                        sensorManager.unregisterListener(listener)
                    } catch (_: Throwable) {
                    }
                    try {
                        displayManager?.unregisterDisplayListener(displayListener)
                    } catch (_: Throwable) {
                    }
                    isRegistered = false
                }
                lastTimestampNs = 0L
                integratedX = 0f
                integratedY = 0f
                targetHolder.targetX = 0f
                targetHolder.targetY = 0f
                smoothXState.floatValue = 0f
                smoothYState.floatValue = 0f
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

    LaunchedEffect(enabled, sensorManager, gyroscope, targetHolder) {
        if (!enabled || sensorManager == null || gyroscope == null) {
            smoothXState.floatValue = 0f
            smoothYState.floatValue = 0f
            return@LaunchedEffect
        }
        var lastFrameNs = 0L
        while (true) {
            val frameNs = withFrameNanos { it }
            if (lastFrameNs == 0L) {
                lastFrameNs = frameNs
                continue
            }
            val dt = ((frameNs - lastFrameNs) * 1e-9f).coerceIn(0f, 0.05f)
            lastFrameNs = frameNs
            val alpha = 1f - exp(-dt * 8.5f)
            val tx = targetHolder.targetX
            val ty = targetHolder.targetY
            val curX = smoothXState.floatValue
            val curY = smoothYState.floatValue
            val nextX = curX + (tx - curX) * alpha
            val nextY = curY + (ty - curY) * alpha
            if (abs(nextX - curX) > 0.0002f) {
                smoothXState.floatValue = if (abs(tx - nextX) < 0.0005f) tx else nextX
            }
            if (abs(nextY - curY) > 0.0002f) {
                smoothYState.floatValue = if (abs(ty - nextY) < 0.0005f) ty else nextY
            }
        }
    }

    return remember(enabled, smoothXState, smoothYState) {
        {
            if (enabled) {
                TiltOffset(x = smoothXState.floatValue, y = smoothYState.floatValue)
            } else {
                TiltOffset(0f, 0f)
            }
        }
    }
}
