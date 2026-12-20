package com.limonatalp4.glasscalcproject.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier

@Immutable
data class HardwareDeviceSpecs(
    val isLowRamDevice: Boolean,
    val totalRamMb: Long,
    val cpuCores: Int,
    val sdkInt: Int
)

@Immutable
data class PerformanceProfileState(
    val hardwareTier: PerformanceTier,
    val effectiveTier: PerformanceTier,
    val isManualOverride: Boolean,
    val manualTier: PerformanceTier,
    val effectiveApiLevel: Int,
    val isForcedLowEndByApi: Boolean,
    val isManualAboveHardware: Boolean,
    val supportsBlur: Boolean,
    val allowIdleAnimations: Boolean,
    val allowParallax: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val allowColoredShadows: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val allowSpecularHighlights: Boolean = effectiveTier == PerformanceTier.HIGH_END && !isForcedLowEndByApi,
    val allowAccentRippleGlow: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val allowButtonBounce: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val allowOdometerResult: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val allowBorderGlow: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val allowAnimatedBorderGlow: Boolean = effectiveTier != PerformanceTier.LOW_END && !isForcedLowEndByApi,
    val borderGlowQualityScale: Float = when {
        isForcedLowEndByApi || effectiveTier == PerformanceTier.LOW_END -> 0f
        effectiveTier == PerformanceTier.MID_RANGE -> 0.72f
        else -> 1.0f
    }
)

/**
 * Analyzes device hardware characteristics (RAM, CPU core count, OS API level) and resolves the
 * active [PerformanceProfileState], strictly coupled to the real or simulated API level.
 *
 * Devices on Android 11 (API 30) and above retain their hardware/manual [PerformanceTier] so
 * high-end Android 11 devices benefit from full animations, parallax, colored shadows, specular
 * highlights, glow ripples, button bounce, odometer rolling, and border glow — while hardware
 * RenderEffect / AGSL RuntimeShader blur remains strictly gated to API 33..35.
 *
 * Whenever [effectiveApiLevel] < 30 (Android 10 and older), the profile is forcibly clamped to
 * [PerformanceTier.LOW_END] regardless of any manual Developer Options override.
 */
object PerformanceManager {

    const val MIN_HIGH_PERFORMANCE_API_LEVEL = 30
    const val MIN_BLUR_API_LEVEL = 31
    const val MIN_RUNTIME_SHADER_BLUR_API_LEVEL = 33
    const val MAX_SAFE_BLUR_API_LEVEL = 35

    fun supportsHardwareBlurForApi(apiLevel: Int): Boolean =
        apiLevel in MIN_RUNTIME_SHADER_BLUR_API_LEVEL..MAX_SAFE_BLUR_API_LEVEL

    fun readHardwareSpecs(context: Context): HardwareDeviceSpecs {
        val appContext = context.applicationContext ?: context
        val activityManager = runCatching {
            appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()

        val isLowRam = runCatching { activityManager?.isLowRamDevice == true }.getOrDefault(false)
        val totalRamMb = runCatching {
            val memInfo = ActivityManager.MemoryInfo()
            activityManager?.getMemoryInfo(memInfo)
            memInfo.totalMem / (1024L * 1024L)
        }.getOrDefault(0L)
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        return HardwareDeviceSpecs(
            isLowRamDevice = isLowRam,
            totalRamMb = totalRamMb,
            cpuCores = cpuCores,
            sdkInt = Build.VERSION.SDK_INT
        )
    }

    fun detectHardwareTier(context: Context): PerformanceTier =
        detectHardwareTierFromSpecs(readHardwareSpecs(context))

    fun detectHardwareTierFromSpecs(specs: HardwareDeviceSpecs): PerformanceTier {
        if (specs.isLowRamDevice || specs.sdkInt < Build.VERSION_CODES.Q) {
            return PerformanceTier.LOW_END
        }
        if (specs.totalRamMb in 1L..3584L || specs.cpuCores <= 4) {
            return PerformanceTier.LOW_END
        }
        if (specs.sdkInt >= Build.VERSION_CODES.R &&
            specs.totalRamMb >= 7168L &&
            specs.cpuCores >= 8
        ) {
            return PerformanceTier.HIGH_END
        }
        return PerformanceTier.MID_RANGE
    }

    fun resolveProfile(
        hardwareTier: PerformanceTier,
        isManualOverride: Boolean,
        manualTier: PerformanceTier,
        effectiveApiLevel: Int
    ): PerformanceProfileState {
        val isForcedLowEndByApi = effectiveApiLevel < MIN_HIGH_PERFORMANCE_API_LEVEL
        val requestedTier = if (isManualOverride) manualTier else hardwareTier
        val effectiveTier = if (isForcedLowEndByApi) {
            PerformanceTier.LOW_END
        } else {
            requestedTier
        }
        val isManualAboveHardware = isManualOverride && (
            manualTier.level > hardwareTier.level ||
                (isForcedLowEndByApi && manualTier != PerformanceTier.LOW_END)
            )
        val isMidOrHigh = !isForcedLowEndByApi && effectiveTier != PerformanceTier.LOW_END
        val isHighEnd = !isForcedLowEndByApi && effectiveTier == PerformanceTier.HIGH_END

        return PerformanceProfileState(
            hardwareTier = hardwareTier,
            effectiveTier = effectiveTier,
            isManualOverride = isManualOverride,
            manualTier = manualTier,
            effectiveApiLevel = effectiveApiLevel,
            isForcedLowEndByApi = isForcedLowEndByApi,
            isManualAboveHardware = isManualAboveHardware,
            supportsBlur = isMidOrHigh && supportsHardwareBlurForApi(effectiveApiLevel),
            allowIdleAnimations = isMidOrHigh,
            allowParallax = isMidOrHigh,
            allowColoredShadows = isMidOrHigh,
            allowSpecularHighlights = isHighEnd,
            allowAccentRippleGlow = isMidOrHigh,
            allowButtonBounce = isMidOrHigh,
            allowOdometerResult = isMidOrHigh,
            allowBorderGlow = isMidOrHigh,
            allowAnimatedBorderGlow = isMidOrHigh,
            borderGlowQualityScale = when {
                !isMidOrHigh -> 0f
                isHighEnd -> 1.0f
                else -> 0.72f
            }
        )
    }
}
