package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalPerformanceProfile
import com.limonatalp4.glasscalcproject.ui.util.LocalDeviceTiltProvider
import io.github.nadeemiqbal.liquidglass.LiquidGlassQuality
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import io.github.nadeemiqbal.liquidglass.liquidGlassSource
import kotlin.math.max

/**
 * Renders the main root background layer inside the [liquidGlassSource] container:
 * - When [useSystemLiveWallpaper] is active, keeps the root canvas transparent so the system
 *   live wallpaper shines through behind Liquid Glass with an adaptive readability scrim.
 * - When a custom background image URI is configured and loads cleanly, renders it cropped full-bleed
 *   with an automatic theme-adaptive readability scrim.
 * - Otherwise renders a smooth, slowly flowing accent gradient via [rememberInfiniteTransition],
 *   pausing only when device Power Save Mode or LOW_END performance profile is active.
 * - On HIGH_END and MID_RANGE (with API >= 31), applies a subtle gyroscope tilt parallax shift
 *   to the background visual layer without clipping edges.
 */
@Composable
fun GlassAppBackgroundLayer(
    customBackgroundUri: String?,
    useSystemLiveWallpaper: Boolean = false,
    scrimAlpha: Float,
    isPowerSaveMode: Boolean,
    glassState: LiquidGlassState,
    modifier: Modifier = Modifier,
    isLowPerformanceMode: Boolean = false
) {
    val glassProps = LocalGlassProperties.current
    val perfProfile = LocalPerformanceProfile.current
    val tiltProvider = LocalDeviceTiltProvider.current
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    var imageLoadFailed by remember(customBackgroundUri) { mutableStateOf(false) }
    val showLiveWallpaper = useSystemLiveWallpaper
    val showCustomImage = !showLiveWallpaper && !customBackgroundUri.isNullOrBlank() && !imageLoadFailed

    val isParallaxEnabled = perfProfile.allowParallax && !isLowPerformanceMode && !showLiveWallpaper
    val maxParallaxPx = remember(perfProfile.effectiveTier, density, isParallaxEnabled) {
        if (!isParallaxEnabled) {
            0f
        } else {
            val shiftDp = when (perfProfile.effectiveTier) {
                PerformanceTier.HIGH_END -> 12.dp
                PerformanceTier.MID_RANGE -> 7.dp
                PerformanceTier.LOW_END -> 0.dp
            }
            with(density) { shiftDp.toPx() }
        }
    }

    val parallaxModifier = if (isParallaxEnabled && maxParallaxPx > 0f) {
        Modifier.graphicsLayer {
            val tilt = tiltProvider()
            scaleX = 1.05f
            scaleY = 1.05f
            translationX = tilt.x * maxParallaxPx
            translationY = tilt.y * maxParallaxPx
        }
    } else {
        Modifier
    }

    val sourceModifier = if (glassState.quality != LiquidGlassQuality.Fallback) {
        Modifier.liquidGlassSource(glassState)
    } else {
        Modifier
    }

    val rootBackgroundModifier = if (showLiveWallpaper) {
        modifier.background(Color.Transparent)
    } else {
        modifier
            .clipToBounds()
            .background(glassProps.backgroundBrush)
    }

    Box(
        modifier = rootBackgroundModifier.then(sourceModifier)
    ) {
        if (showCustomImage) {
            val imageRequest = remember(context, customBackgroundUri) {
                ImageRequest.Builder(context)
                    .data(customBackgroundUri)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true },
                onSuccess = { imageLoadFailed = false },
                modifier = Modifier
                    .fillMaxSize()
                    .then(parallaxModifier)
            )
        }

        if (showLiveWallpaper || showCustomImage) {
            val targetScrimColor by animateColorAsState(
                targetValue = if (glassProps.isDark) {
                    Color.Black.copy(alpha = scrimAlpha.coerceIn(0f, 0.85f))
                } else {
                    colorScheme.surface.copy(alpha = scrimAlpha.coerceIn(0f, 0.85f))
                },
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "background_scrim_color"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(targetScrimColor)
            )
        } else if (!isPowerSaveMode && !isLowPerformanceMode && perfProfile.allowIdleAnimations) {
            AnimatedAccentGradientLayer(
                primaryColor = colorScheme.primary,
                tertiaryColor = colorScheme.tertiary,
                containerColor = colorScheme.primaryContainer,
                isDark = glassProps.isDark,
                isTiefschwarz = glassProps.isTiefschwarz,
                modifier = Modifier
                    .fillMaxSize()
                    .then(parallaxModifier)
            )
        } else if (isParallaxEnabled && maxParallaxPx > 0f) {
            // Even in static-gradient Power Save fallback, preserve subtle tilt depth if profile allows parallax
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(parallaxModifier)
                    .background(glassProps.backgroundBrush)
            )
        }
    }
}

@Composable
private fun AnimatedAccentGradientLayer(
    primaryColor: Color,
    tertiaryColor: Color,
    containerColor: Color,
    isDark: Boolean,
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_accent_gradient_transition")
    val driftPrimary by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_gradient_drift_primary"
    )
    val driftSecondary by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_gradient_drift_secondary"
    )

    val primaryGlowAlpha = when {
        isTiefschwarz -> 0.11f
        isDark -> 0.22f
        else -> 0.20f
    }
    val secondaryGlowAlpha = when {
        isTiefschwarz -> 0.07f
        isDark -> 0.16f
        else -> 0.15f
    }
    val softWashAlpha = when {
        isTiefschwarz -> 0.04f
        isDark -> 0.10f
        else -> 0.10f
    }

    Box(
        modifier = modifier.drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind
            val maxDim = max(w, h)

            val orb1Center = Offset(
                x = w * (0.15f + 0.70f * driftPrimary),
                y = h * (0.14f + 0.28f * driftSecondary)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = primaryGlowAlpha),
                        containerColor.copy(alpha = softWashAlpha),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = maxDim * 0.85f
                )
            )

            val orb2Center = Offset(
                x = w * (0.85f - 0.68f * driftSecondary),
                y = h * (0.84f - 0.30f * driftPrimary)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiaryColor.copy(alpha = secondaryGlowAlpha),
                        primaryColor.copy(alpha = softWashAlpha * 0.8f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = maxDim * 0.90f
                )
            )
        }
    )
}
