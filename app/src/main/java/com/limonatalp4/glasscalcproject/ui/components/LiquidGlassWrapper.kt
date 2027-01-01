package com.limonatalp4.glasscalcproject.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import io.github.nadeemiqbal.liquidglass.LiquidGlassQuality
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import io.github.nadeemiqbal.liquidglass.liquidGlass
import io.github.nadeemiqbal.liquidglass.rememberLiquidGlassState

/**
 * Checks whether the host device supports hardware RenderEffect blur safely without
 * causing native SIGSEGV crashes in RenderThread (especially on emulators and Android 17 / Samsung S25).
 */
fun isBlurHardwareSupported(): Boolean {
    return try {
        // 1. Must be at least Android 13 (API 33) for AGSL RuntimeShader support
        if (Build.VERSION.SDK_INT < PerformanceManager.MIN_RUNTIME_SHADER_BLUR_API_LEVEL) return false

        // 2. Detect Android emulators / virtualized GPU environments.
        // In emulators (emu64a, goldfish, ranchu), Skia RenderThread segfaults (SEGV_ACCERR)
        // when using GraphicsLayer + AGSL RuntimeShader + RenderEffect.
        val isEmulator = Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for") ||
                Build.MODEL.contains("sdk_gphone") ||
                Build.HARDWARE.contains("goldfish") ||
                Build.HARDWARE.contains("ranchu") ||
                Build.PRODUCT.contains("sdk_gphone")

        if (isEmulator) {
            return false
        }

        // 3. Android 16/17 (API 36+) specific guard (as requested for Samsung S25 / Android 17)
        if (Build.VERSION.SDK_INT > PerformanceManager.MAX_SAFE_BLUR_API_LEVEL) {
            return false
        }

        RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
        true
    } catch (_: Throwable) {
        false
    }
}

/**
 * Safely initializes LiquidGlassState with hardware tier checking and graceful fallback.
 */
@Composable
fun rememberAdaptiveGlassState(forceFallback: Boolean = false): LiquidGlassState {
    val isHardwareSupported = remember { isBlurHardwareSupported() }
    val quality = if (forceFallback || !isHardwareSupported) {
        LiquidGlassQuality.Fallback
    } else {
        LiquidGlassQuality.Full
    }
    return rememberLiquidGlassState(quality = quality)
}

/**
 * Safely applies the liquidGlass modifier only if hardware blur is supported and tier is not Fallback.
 */
fun Modifier.safeLiquidGlass(
    state: LiquidGlassState?,
    shape: Shape,
    supportsBlur: Boolean
): Modifier {
    if (!supportsBlur || state == null || state.quality == LiquidGlassQuality.Fallback) {
        return this
    }
    return try {
        this.liquidGlass(state = state, shape = shape)
    } catch (t: Throwable) {
        this
    }
}

/**
 * A reusable frosted glass card container with automatic fallback,
 * light reflection highlight, soft borders, and shape-clipped Material 3 touch ripple.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    glassState: LiquidGlassState? = null,
    shape: Shape = GlassDialogDefaults.UnifiedPillShape,
    borderWidth: Dp = 1.dp,
    customBorderColor: Color? = null,
    borderStroke: BorderStroke? = null,
    customBgColor: Color? = null,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    selected: Boolean? = null,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    enableBorderGlow: Boolean = true,
    glowScale: Float = 1f,
    enableSpecularOverlay: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val glassProps = LocalGlassProperties.current
    val effectiveBorder = borderStroke ?: if (customBorderColor == null && borderWidth == 1.dp) {
        glassProps.containerBorderStroke
    } else {
        BorderStroke(
            width = borderWidth,
            color = customBorderColor ?: glassProps.buttonBorderColor
        )
    }
    val effectiveBgColor = customBgColor ?: glassProps.cardBackground

    val fallbackState = rememberAdaptiveGlassState(forceFallback = true)
    val state = glassState ?: fallbackState
    val isBlurActive = glassState != null && glassProps.supportsBlur && state.quality != LiquidGlassQuality.Fallback

    val isPureBlackSurface = glassProps.isTiefschwarz && effectiveBgColor == Color.Black
    val applyBlur = isBlurActive && !isPureBlackSurface

    val elevationModifier = if (shadowElevation > 0.dp) {
        Modifier.glassAccentShadow(
            shape = shape,
            elevation = shadowElevation,
            accentColor = glassProps.effectiveAccentColor,
            isDark = glassProps.isDark
        )
    } else {
        Modifier
    }

    if (onClick != null) {
        val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
        val surfaceModifier = modifier
            .then(
                if (role != null) {
                    Modifier.semantics { this.role = role }
                } else {
                    Modifier
                }
            )
            .then(elevationModifier)
            .clip(shape)
            .then(
                if (applyBlur) {
                    Modifier.safeLiquidGlass(
                        state = state,
                        shape = shape,
                        supportsBlur = true
                    )
                } else {
                    Modifier
                }
            )

        val surfaceContent: @Composable () -> Unit = {
            Box(propagateMinConstraints = true) {
                if (!isPureBlackSurface && enableSpecularOverlay) {
                    GlassSpecularOverlay(isDark = glassProps.isDark)
                }
                content()
                if (enableBorderGlow) {
                    BorderGlowOverlay(
                        shape = shape,
                        glowScale = glowScale,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
        }

        if (selected != null) {
            Surface(
                selected = selected,
                onClick = onClick,
                modifier = surfaceModifier,
                enabled = enabled,
                shape = shape,
                color = effectiveBgColor,
                contentColor = LocalContentColor.current,
                border = effectiveBorder,
                interactionSource = resolvedInteractionSource,
                content = surfaceContent
            )
        } else {
            Surface(
                onClick = onClick,
                modifier = surfaceModifier,
                enabled = enabled,
                shape = shape,
                color = effectiveBgColor,
                contentColor = LocalContentColor.current,
                border = effectiveBorder,
                interactionSource = resolvedInteractionSource,
                content = surfaceContent
            )
        }
    } else {
        Box(
            modifier = modifier
                .then(elevationModifier)
                .clip(shape)
                .safeLiquidGlass(
                    state = state,
                    shape = shape,
                    supportsBlur = applyBlur
                )
                .background(effectiveBgColor, shape)
                .border(effectiveBorder, shape)
        ) {
            if (!isPureBlackSurface && enableSpecularOverlay) {
                GlassSpecularOverlay(isDark = glassProps.isDark)
            }
            content()
            if (enableBorderGlow) {
                BorderGlowOverlay(
                    shape = shape,
                    glowScale = glowScale,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.GlassSpecularOverlay(isDark: Boolean) {
    // Specular light reflection on the top-left edge (omitted on pure-black AMOLED surfaces to prevent gray tint)
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.25f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.02f else 0.08f)
                    )
                )
            )
    )
}
