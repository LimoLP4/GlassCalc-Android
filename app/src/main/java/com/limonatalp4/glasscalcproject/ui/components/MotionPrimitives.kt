package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalPerformanceProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * GPU-effizienter Press- und Spring-Bounce-Effekt (0.95f -> 1.0f über spring) über graphicsLayer,
 * ohne Layout-Passes auszulösen. Auf LOW_END / API < 31 deaktiviert.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f,
    enabled: Boolean = true,
    allowBounce: Boolean = LocalPerformanceProfile.current.allowButtonBounce
): Modifier {
    if (!allowBounce) {
        return this
    }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1.0f,
        animationSpec = if (enabled && isPressed) {
            tween(durationMillis = 65, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = 0.45f,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "press_scale"
    )
    return this.graphicsLayer {
        val currentScale = scaleState.value
        scaleX = currentScale
        scaleY = currentScale
    }
}

/**
 * Weicher, farbiger Elevation-Schatten, der sich dynamisch an die aktive Akzentfarbe anpasst.
 * Auf LOW_END / API < 31 für maximale Performance vollständig deaktiviert.
 */
@Composable
fun Modifier.glassAccentShadow(
    shape: Shape,
    elevation: Dp,
    accentColor: Color = LocalGlassProperties.current.effectiveAccentColor,
    isDark: Boolean = LocalGlassProperties.current.isDark,
    enabled: Boolean = LocalPerformanceProfile.current.allowColoredShadows
): Modifier {
    val perfProfile = LocalPerformanceProfile.current
    if (!enabled || !perfProfile.allowColoredShadows || elevation <= 0.dp) {
        return this
    }
    val tierMultiplier = when (perfProfile.effectiveTier) {
        PerformanceTier.HIGH_END -> 1.0f
        PerformanceTier.MID_RANGE -> 0.72f
        PerformanceTier.LOW_END -> 0f
    }
    if (tierMultiplier <= 0f) return this

    val effectiveElevation = elevation * tierMultiplier
    val shadowBaseColor = remember(accentColor, isDark) {
        lerp(Color.Black, accentColor, if (isDark) 0.22f else 0.14f)
    }
    val peakAlpha = if (isDark) 0.36f else 0.22f

    // Draw layered drop-shadow strokes strictly outside the shape using ClipOp.Difference
    // so zero shadow or Skia cutout artifact can bleed through translucent GlassSurface fills.
    return this.drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawBehind { }
        }
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipOutPath = Path().apply { addOutline(outline) }
        val maxSpreadPx = effectiveElevation.toPx() * 0.85f
        val layerCount = if (effectiveElevation > 14.dp) 10 else 6
        val perLayerFactor = peakAlpha / layerCount
        val layers = Array(layerCount) { index ->
            val progress = (layerCount - index).toFloat() / layerCount.toFloat()
            val strokeWidth = maxSpreadPx * 2f * progress
            val weight = (1f - progress) * 0.8f + 0.2f
            val alpha = (perLayerFactor * weight * 1.9f).coerceIn(0f, 1f)
            Stroke(width = strokeWidth) to shadowBaseColor.copy(alpha = alpha)
        }

        onDrawBehind {
            clipPath(path = clipOutPath, clipOp = ClipOp.Difference) {
                for (i in layers.indices) {
                    val (stroke, color) = layers[i]
                    drawOutline(
                        outline = outline,
                        color = color,
                        style = stroke
                    )
                }
            }
        }
    }
}

/**
 * Farbiger Glow-Ripple mit radialem Verlauf in der Akzentfarbe für HIGH_END und MID_RANGE.
 */
private data class AccentGlowRippleIndication(
    private val accentColor: Color,
    private val isFilledAccent: Boolean
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        AccentGlowRippleNode(interactionSource, accentColor, isFilledAccent)

    private class AccentGlowRippleNode(
        private val interactionSource: InteractionSource,
        private var accentColor: Color,
        private var isFilledAccent: Boolean
    ) : Modifier.Node(), DrawModifierNode {

        private var pressPosition: Offset? = null
        private val glowAlpha = Animatable(0f)
        private val glowRadiusProgress = Animatable(0f)
        private var activeAnimJob: Job? = null

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> {
                            pressPosition = interaction.pressPosition
                            activeAnimJob?.cancel()
                            activeAnimJob = launch {
                                glowRadiusProgress.snapTo(0.15f)
                                launch {
                                    glowRadiusProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                    )
                                }
                                glowAlpha.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                        is PressInteraction.Release -> {
                            activeAnimJob?.cancel()
                            activeAnimJob = launch {
                                if (glowAlpha.value < 0.75f) {
                                    glowAlpha.animateTo(
                                        targetValue = 0.85f,
                                        animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing)
                                    )
                                }
                                launch {
                                    glowRadiusProgress.animateTo(
                                        targetValue = 1.15f,
                                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                    )
                                }
                                glowAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
                                )
                            }
                        }
                        is PressInteraction.Cancel -> {
                            activeAnimJob?.cancel()
                            activeAnimJob = launch {
                                glowAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
                                )
                            }
                        }
                    }
                }
            }
        }

        override fun onDetach() {
            activeAnimJob?.cancel()
            activeAnimJob = null
            pressPosition = null
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val alpha = glowAlpha.value
            if (alpha <= 0.005f) return

            val center = pressPosition ?: Offset(size.width / 2f, size.height / 2f)
            val maxDim = max(size.width, size.height).coerceAtLeast(1f)
            val radius = (maxDim * (0.45f + 0.65f * glowRadiusProgress.value)).coerceAtLeast(1f)

            val coreColor = lerp(
                accentColor,
                Color.White,
                if (isFilledAccent) 0.55f else 0.24f
            ).copy(alpha = (alpha * if (isFilledAccent) 0.48f else 0.44f).coerceIn(0f, 1f))
            val midColor = accentColor.copy(
                alpha = (alpha * if (isFilledAccent) 0.30f else 0.32f).coerceIn(0f, 1f)
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor,
                        midColor,
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                )
            )
        }
    }
}

/**
 * Liefert auf MID_RANGE/HIGH_END einen kurzen akzentfarbenen Gradient-Glow-Ripple und
 * reduziert ihn auf LOW_END / API < 31 auf einen minimalen Standard-Ripple.
 */
@Composable
fun rememberGlassRippleIndication(
    accentColor: Color = LocalGlassProperties.current.effectiveAccentColor,
    isFilledAccent: Boolean = false,
    allowAccentGlow: Boolean = LocalPerformanceProfile.current.allowAccentRippleGlow
): Indication {
    return if (allowAccentGlow) {
        remember(accentColor, isFilledAccent) {
            AccentGlowRippleIndication(
                accentColor = accentColor,
                isFilledAccent = isFilledAccent
            )
        }
    } else {
        ripple(
            bounded = true,
            color = accentColor.copy(alpha = 0.16f)
        )
    }
}

@Stable
class DialogTransitionController(
    val visibleState: MutableTransitionState<Boolean>,
    val dismiss: () -> Unit,
    val dismissWith: ((() -> Unit) -> Unit) = { callback ->
        dismiss()
        callback()
    }
)

@Composable
fun rememberDialogTransitionController(
    onDismiss: () -> Unit
): DialogTransitionController {
    val visibleState = remember { MutableTransitionState(false) }
    var isDismissing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(Unit) {
        visibleState.targetState = true
    }

    val dismissWith: (() -> Unit) -> Unit = remember {
        { afterDismiss ->
            if (!isDismissing) {
                isDismissing = true
                visibleState.targetState = false
                coroutineScope.launch {
                    snapshotFlow { visibleState.isIdle && !visibleState.currentState }
                        .first { it }
                    afterDismiss()
                }
            }
        }
    }

    val dismiss: () -> Unit = remember {
        {
            dismissWith { currentOnDismiss() }
        }
    }

    return remember(visibleState, dismiss, dismissWith) {
        DialogTransitionController(
            visibleState = visibleState,
            dismiss = dismiss,
            dismissWith = dismissWith
        )
    }
}

@Composable
fun DialogAnimatedContent(
    visibleState: MutableTransitionState<Boolean>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.92f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ),
        exit = fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)) +
            scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
            )
    ) {
        content()
    }
}
