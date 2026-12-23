package com.limonatalp4.glasscalcproject.ui.components

import android.graphics.Matrix
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.BorderGlowSettings
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import kotlin.math.PI
import kotlin.math.cos

val LocalBorderGlowSettings = staticCompositionLocalOf {
    BorderGlowSettings(mode = BorderGlowMode.OFF)
}

/**
 * Holds a single shared animation phase State<Float> (0f..1f) read strictly inside the
 * draw phase so border glow animations trigger zero recompositions across the app tree.
 */
val LocalBorderGlowPhase = staticCompositionLocalOf<State<Float>> {
    mutableFloatStateOf(0f)
}

private const val AURORA_BASE_CYCLE_SECONDS = 6.4f
private const val PULSE_BASE_CYCLE_SECONDS = 3.8f

@Composable
fun rememberBorderGlowPhaseState(
    mode: BorderGlowMode,
    speed: Float,
    isAnimationActive: Boolean
): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0f) }
    val clampedSpeed = if (speed.isFinite()) speed.coerceIn(0.4f, 2.0f) else 1.0f

    LaunchedEffect(mode, clampedSpeed, isAnimationActive) {
        if (!mode.isAnimated || !isAnimationActive) {
            return@LaunchedEffect
        }
        val baseCycleSeconds = when (mode) {
            BorderGlowMode.AURORA -> AURORA_BASE_CYCLE_SECONDS
            BorderGlowMode.PULSE -> PULSE_BASE_CYCLE_SECONDS
            else -> AURORA_BASE_CYCLE_SECONDS
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f)
                        .coerceIn(0f, 0.1f)
                    val deltaPhase = (deltaSec * clampedSpeed) / baseCycleSeconds
                    var next = phaseState.floatValue + deltaPhase
                    if (next >= 1f) next -= next.toInt()
                    phaseState.floatValue = next
                }
                lastNanos = frameNanos
            }
        }
    }

    return phaseState
}

/**
 * Draws a crisp, GPU-accelerated liquid-glass border glow around the exact geometry of [shape].
 * The animation phase is read exclusively during draw so scrolling and inputs remain 120Hz smooth.
 */
@Composable
fun BorderGlowOverlay(
    shape: Shape,
    modifier: Modifier = Modifier,
    glowScale: Float = 1f,
    overrideSettings: BorderGlowSettings? = null,
    overridePhaseState: State<Float>? = null
) {
    val settings = overrideSettings ?: LocalBorderGlowSettings.current
    val rawIntensity = settings.intensity * glowScale * settings.qualityMultiplier
    val intensity = if (rawIntensity.isFinite()) rawIntensity.coerceIn(0f, 1f) else 0f
    if (!settings.isAllowedByPerformance || settings.mode == BorderGlowMode.OFF || intensity <= 0.01f) {
        return
    }

    val phaseState = overridePhaseState ?: LocalBorderGlowPhase.current
    val colorScheme = MaterialTheme.colorScheme
    val glassProps = LocalGlassProperties.current
    val accentColor = glassProps.effectiveAccentColor
    val secondaryColor = colorScheme.tertiary
    val isDark = glassProps.isDark

    val effectiveMode = if (settings.isAnimationPaused && settings.mode.isAnimated) {
        BorderGlowMode.STATIC
    } else {
        settings.mode
    }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) {
                return@drawWithCache onDrawBehind { }
            }

            val outline = shape.createOutline(size, layoutDirection, this)
            val rimStrokeWidth = (1.15f + 0.55f * intensity).dp.toPx()
            val haloStrokeWidth = (3.4f + 2.4f * intensity).dp.toPx()
            val rimStroke = Stroke(width = rimStrokeWidth)
            val haloStroke = Stroke(width = haloStrokeWidth)
            val contrastStroke = Stroke(width = rimStrokeWidth + 0.9.dp.toPx())
            val contrastAlpha = if (isDark) {
                (0.24f * intensity).coerceIn(0f, 0.40f)
            } else {
                (0.16f * intensity).coerceIn(0f, 0.28f)
            }
            val contrastColor = Color.Black.copy(alpha = contrastAlpha)
            val cx = w / 2f
            val cy = h / 2f

            val baseRimAlpha = if (isDark) 0.16f else 0.12f
            val peakRimAlpha = if (isDark) 0.92f else 0.78f
            val haloFactor = if (isDark) 0.30f else 0.17f

            val brightAccent = lerp(
                accentColor,
                Color.White,
                when {
                    !settings.allowSpecularCore -> if (isDark) 0.12f else 0.04f
                    isDark -> 0.24f
                    else -> 0.08f
                }
            )
            val whiteCore = lerp(
                accentColor,
                Color.White,
                when {
                    !settings.allowSpecularCore -> if (isDark) 0.28f else 0.14f
                    isDark -> 0.78f
                    else -> 0.35f
                }
            )
            val auroraColors = intArrayOf(
                accentColor.copy(alpha = baseRimAlpha * intensity).toArgb(),
                accentColor.copy(alpha = (0.38f + 0.20f * intensity) * intensity).toArgb(),
                brightAccent.copy(alpha = peakRimAlpha * intensity).toArgb(),
                whiteCore.copy(alpha = (0.95f * intensity).coerceIn(0f, 1f)).toArgb(),
                secondaryColor.copy(alpha = (0.78f * intensity).coerceIn(0f, 1f)).toArgb(),
                accentColor.copy(alpha = (0.42f * intensity).coerceIn(0f, 1f)).toArgb(),
                accentColor.copy(alpha = baseRimAlpha * intensity).toArgb()
            )
            val auroraStops = floatArrayOf(0.0f, 0.16f, 0.30f, 0.38f, 0.54f, 0.72f, 1.0f)

            val haloAuroraColors = intArrayOf(
                Color.Transparent.toArgb(),
                accentColor.copy(alpha = haloFactor * 0.45f * intensity).toArgb(),
                brightAccent.copy(alpha = haloFactor * intensity).toArgb(),
                secondaryColor.copy(alpha = haloFactor * 0.85f * intensity).toArgb(),
                Color.Transparent.toArgb()
            )
            val haloAuroraStops = floatArrayOf(0.0f, 0.20f, 0.38f, 0.58f, 1.0f)

            val auroraRimShader = SweepGradient(cx, cy, auroraColors, auroraStops)
            val auroraHaloShader = SweepGradient(cx, cy, haloAuroraColors, haloAuroraStops)
            val rotationMatrix = Matrix()

            val auroraRimBrush = object : ShaderBrush() {
                override fun createShader(size: Size): Shader = auroraRimShader
            }
            val auroraHaloBrush = object : ShaderBrush() {
                override fun createShader(size: Size): Shader = auroraHaloShader
            }

            val staticBrush = Brush.linearGradient(
                colors = listOf(
                    whiteCore.copy(alpha = (0.72f * intensity).coerceIn(0f, 1f)),
                    accentColor.copy(alpha = (0.58f * intensity).coerceIn(0f, 1f)),
                    secondaryColor.copy(alpha = (0.42f * intensity).coerceIn(0f, 1f)),
                    accentColor.copy(alpha = (0.28f * intensity).coerceIn(0f, 1f))
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            val staticHaloBrush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = haloFactor * intensity),
                    secondaryColor.copy(alpha = haloFactor * 0.65f * intensity),
                    accentColor.copy(alpha = haloFactor * 0.45f * intensity)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )

            onDrawBehind {
                when (effectiveMode) {
                    BorderGlowMode.OFF -> Unit

                    BorderGlowMode.STATIC -> {
                        drawOutline(outline = outline, color = contrastColor, style = contrastStroke)
                        drawOutline(outline = outline, brush = staticHaloBrush, style = haloStroke)
                        drawOutline(outline = outline, brush = staticBrush, style = rimStroke)
                    }

                    BorderGlowMode.PULSE -> {
                        val phase = phaseState.value
                        val wave = 0.5f - 0.5f * cos(phase * 2.0 * PI).toFloat()
                        val breathAlpha = 0.36f + 0.64f * wave
                        val pulseContrastColor = contrastColor.copy(
                            alpha = contrastAlpha * (0.45f + 0.55f * wave)
                        )
                        drawOutline(outline = outline, color = pulseContrastColor, style = contrastStroke)
                        drawOutline(
                            outline = outline,
                            brush = staticHaloBrush,
                            alpha = breathAlpha,
                            style = haloStroke
                        )
                        drawOutline(
                            outline = outline,
                            brush = staticBrush,
                            alpha = (0.42f + 0.58f * wave),
                            style = rimStroke
                        )
                    }

                    BorderGlowMode.AURORA -> {
                        val angleDeg = phaseState.value * 360f
                        rotationMatrix.setRotate(angleDeg, cx, cy)
                        auroraRimShader.setLocalMatrix(rotationMatrix)
                        auroraHaloShader.setLocalMatrix(rotationMatrix)

                        drawOutline(outline = outline, color = contrastColor, style = contrastStroke)
                        drawOutline(
                            outline = outline,
                            brush = auroraHaloBrush,
                            style = haloStroke
                        )
                        drawOutline(
                            outline = outline,
                            brush = auroraRimBrush,
                            style = rimStroke
                        )
                    }
                }
            }
        }
    )
}
