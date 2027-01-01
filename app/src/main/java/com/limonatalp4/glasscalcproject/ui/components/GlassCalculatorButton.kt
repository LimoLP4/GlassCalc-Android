package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalPerformanceProfile
import com.limonatalp4.glasscalcproject.ui.theme.calculateContrastContentColor
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalDeviceTiltProvider
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ButtonType {
    NUMBER,
    OPERATOR,
    FUNCTION,
    ACTION_CLEAR,
    EQUALS
}

@Immutable
internal data class ButtonVisualColors(
    val topColor: Color,
    val bottomColor: Color,
    val effectiveBackground: Color,
    val contentColor: Color
)

internal fun resolveButtonVisualColors(
    type: ButtonType,
    customAccentColor: Color?,
    primaryColor: Color,
    onPrimaryColor: Color = Color.White,
    primaryContainerColor: Color,
    onPrimaryContainerColor: Color,
    tertiaryContainerColor: Color,
    onTertiaryContainerColor: Color,
    surfaceVariantColor: Color,
    screenBackgroundColor: Color,
    buttonBackgroundAlpha: Float,
    isTiefschwarz: Boolean = false,
    isDark: Boolean = screenBackgroundColor.luminance() < 0.45f
): ButtonVisualColors {
    val accentBase = customAccentColor ?: primaryColor

    val (bgTopColor, bgBottomColor) = when {
        isTiefschwarz -> when (type) {
            ButtonType.EQUALS,
            ButtonType.ACTION_CLEAR,
            ButtonType.OPERATOR -> {
                primaryContainerColor.copy(alpha = 0.58f) to primaryContainerColor.copy(alpha = 0.38f)
            }
            ButtonType.FUNCTION -> {
                tertiaryContainerColor.copy(alpha = 0.32f) to tertiaryContainerColor.copy(alpha = 0.18f)
            }
            ButtonType.NUMBER -> {
                val amoledSurface = if (surfaceVariantColor.luminance() < 0.02f) {
                    Color(0xFF3E424A)
                } else {
                    surfaceVariantColor
                }
                val amoledGlassBase = lerp(amoledSurface, accentBase, 0.08f)
                amoledGlassBase.copy(alpha = 0.24f) to amoledGlassBase.copy(alpha = 0.15f)
            }
        }
        isDark -> when (type) {
            ButtonType.EQUALS,
            ButtonType.ACTION_CLEAR,
            ButtonType.OPERATOR -> {
                primaryColor.copy(alpha = 0.84f) to primaryColor.copy(alpha = 0.72f)
            }
            ButtonType.FUNCTION -> {
                tertiaryContainerColor.copy(alpha = 0.44f) to tertiaryContainerColor.copy(alpha = 0.28f)
            }
            ButtonType.NUMBER -> {
                val darkGlassBase = lerp(surfaceVariantColor, accentBase, 0.07f)
                val topAlpha = (buttonBackgroundAlpha + 0.08f).coerceIn(0.18f, 0.30f)
                val bottomAlpha = (buttonBackgroundAlpha * 0.85f).coerceIn(0.09f, 0.20f)
                darkGlassBase.copy(alpha = topAlpha) to darkGlassBase.copy(alpha = bottomAlpha)
            }
        }
        else -> when (type) {
            ButtonType.EQUALS,
            ButtonType.ACTION_CLEAR,
            ButtonType.OPERATOR -> {
                primaryColor.copy(alpha = 0.88f) to primaryColor.copy(alpha = 0.78f)
            }
            ButtonType.FUNCTION -> {
                tertiaryContainerColor.copy(alpha = 0.46f) to tertiaryContainerColor.copy(alpha = 0.28f)
            }
            ButtonType.NUMBER -> {
                val lightGlassBase = lerp(Color.White, accentBase, 0.05f)
                val topAlpha = (buttonBackgroundAlpha * 0.82f + 0.06f).coerceIn(0.45f, 0.64f)
                val bottomAlpha = (buttonBackgroundAlpha * 0.56f + 0.04f).coerceIn(0.28f, 0.44f)
                lightGlassBase.copy(alpha = topAlpha) to lightGlassBase.copy(alpha = bottomAlpha)
            }
        }
    }

    val effectiveBackgroundColor = lerp(bgTopColor, bgBottomColor, 0.5f)
        .compositeOver(screenBackgroundColor)

    val contentColor = when (type) {
        ButtonType.EQUALS,
        ButtonType.ACTION_CLEAR,
        ButtonType.OPERATOR -> {
            if (isTiefschwarz) {
                calculateContrastContentColor(
                    backgroundColor = effectiveBackgroundColor,
                    lightColor = onPrimaryContainerColor,
                    darkColor = onPrimaryColor,
                    preferredOnColor = onPrimaryContainerColor
                )
            } else if (isDark) {
                calculateContrastContentColor(
                    backgroundColor = effectiveBackgroundColor,
                    lightColor = onPrimaryContainerColor,
                    darkColor = lerp(onPrimaryColor, Color.Black, 0.25f),
                    preferredOnColor = onPrimaryColor
                )
            } else {
                calculateContrastContentColor(
                    backgroundColor = effectiveBackgroundColor,
                    lightColor = Color.White,
                    darkColor = Color.Black,
                    preferredOnColor = onPrimaryColor
                )
            }
        }
        ButtonType.FUNCTION -> {
            calculateContrastContentColor(
                backgroundColor = effectiveBackgroundColor,
                lightColor = if (isDark || isTiefschwarz) onTertiaryContainerColor else Color.White,
                darkColor = if (isDark || isTiefschwarz) Color.Black else onTertiaryContainerColor,
                preferredOnColor = onTertiaryContainerColor
            )
        }
        ButtonType.NUMBER -> {
            calculateContrastContentColor(
                backgroundColor = effectiveBackgroundColor,
                lightColor = Color.White,
                darkColor = Color.Black,
                preferredOnColor = primaryColor
            )
        }
    }

    return ButtonVisualColors(
        topColor = bgTopColor,
        bottomColor = bgBottomColor,
        effectiveBackground = effectiveBackgroundColor,
        contentColor = contentColor
    )
}

@Composable
fun GlassCalculatorButton(
    text: String,
    modifier: Modifier = Modifier,
    type: ButtonType = ButtonType.NUMBER,
    glassState: LiquidGlassState? = null,
    testTag: String = "btn_$text",
    contentDesc: String = text,
    hapticFeedbackEnabled: Boolean = LocalHapticFeedbackEnabled.current,
    isRepeatable: Boolean = false,
    visualPadding: Dp = 0.dp,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val glassProps = LocalGlassProperties.current
    val perfProfile = LocalPerformanceProfile.current
    val tiltProvider = LocalDeviceTiltProvider.current
    val view = LocalView.current
    val density = LocalDensity.current
    val minTouchPx = remember(density) { with(density) { 48.dp.toPx() } }
    var isLongPressTriggered by remember { mutableStateOf(false) }

    val localHapticEnabled = LocalHapticFeedbackEnabled.current
    val localHapticIntensity = LocalHapticIntensity.current
    val isHapticActive = hapticFeedbackEnabled && localHapticEnabled

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedStateActive = isPressed || isLongPressTriggered

    // Button-Bounce: Spring rebound (0.95f -> 1.0f) on MID_RANGE / HIGH_END; disabled on LOW_END
    val scaleState = if (perfProfile.allowButtonBounce) {
        animateFloatAsState(
            targetValue = if (pressedStateActive) 0.95f else 1.0f,
            animationSpec = if (pressedStateActive) {
                tween(durationMillis = 65, easing = FastOutSlowInEasing)
            } else {
                spring(
                    dampingRatio = 0.45f,
                    stiffness = Spring.StiffnessMedium
                )
            },
            label = "button_scale_bounce"
        )
    } else {
        null
    }

    // Specular Highlight press sweep (strictly HIGH_END only).
    // Driven by PressInteraction.Press so quick finger-ups never cancel the sweep mid-button
    // and leave a frozen bright sheen behind.
    val specularPressSweep = remember { Animatable(0f) }
    LaunchedEffect(perfProfile.allowSpecularHighlights, interactionSource) {
        if (!perfProfile.allowSpecularHighlights) {
            specularPressSweep.snapTo(0f)
            return@LaunchedEffect
        }
        var sweepJob: Job? = null
        var sweepToken = 0L
        try {
            interactionSource.interactions.collect { interaction ->
                if (interaction is PressInteraction.Press) {
                    val token = ++sweepToken
                    sweepJob?.cancel()
                    sweepJob = launch {
                        try {
                            specularPressSweep.snapTo(0f)
                            specularPressSweep.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
                            )
                        } finally {
                            if (sweepToken == token) {
                                withContext(NonCancellable) {
                                    specularPressSweep.snapTo(0f)
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            sweepToken++
            sweepJob?.cancel()
            withContext(NonCancellable) {
                specularPressSweep.snapTo(0f)
            }
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val customAccentColor = glassProps.customAccentColor
    val activeAccentColor = glassProps.effectiveAccentColor
    val onErrorColor = colorScheme.onError

    val visualColors = remember(
        type,
        customAccentColor,
        colorScheme.primary,
        colorScheme.onPrimary,
        colorScheme.primaryContainer,
        colorScheme.onPrimaryContainer,
        colorScheme.tertiaryContainer,
        colorScheme.onTertiaryContainer,
        colorScheme.surfaceVariant,
        colorScheme.background,
        glassProps.buttonBackgroundAlpha,
        glassProps.isTiefschwarz,
        glassProps.isDark
    ) {
        resolveButtonVisualColors(
            type = type,
            customAccentColor = customAccentColor,
            primaryColor = colorScheme.primary,
            onPrimaryColor = colorScheme.onPrimary,
            primaryContainerColor = colorScheme.primaryContainer,
            onPrimaryContainerColor = colorScheme.onPrimaryContainer,
            tertiaryContainerColor = colorScheme.tertiaryContainer,
            onTertiaryContainerColor = colorScheme.onTertiaryContainer,
            surfaceVariantColor = colorScheme.surfaceVariant,
            screenBackgroundColor = colorScheme.background,
            buttonBackgroundAlpha = glassProps.buttonBackgroundAlpha,
            isTiefschwarz = glassProps.isTiefschwarz,
            isDark = glassProps.isDark
        )
    }
    val effectiveTextColor = if (isLongPressTriggered) onErrorColor else visualColors.contentColor
    val isAccentFilledButton = type == ButtonType.EQUALS ||
        type == ButtonType.OPERATOR ||
        type == ButtonType.ACTION_CLEAR

    val flashColor by animateColorAsState(
        targetValue = if (isLongPressTriggered) colorScheme.error.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = tween(durationMillis = 150),
        label = "flash_color"
    )

    val buttonBorderStroke = remember(
        isLongPressTriggered,
        colorScheme.error,
        colorScheme.primary,
        glassProps.isDark,
        glassProps.isTiefschwarz,
        customAccentColor,
        isAccentFilledButton
    ) {
        if (isLongPressTriggered) {
            BorderStroke(width = 1.dp, color = colorScheme.error)
        } else {
            val rawAccent = customAccentColor ?: colorScheme.primary
            val borderAccent = if (!glassProps.isDark && rawAccent.luminance() > 0.65f) {
                lerp(rawAccent, Color.Black, 0.25f)
            } else {
                rawAccent
            }
            val topEdgeBase = if (glassProps.isDark) Color.White else borderAccent
            val topAlpha = if (isAccentFilledButton) {
                when {
                    glassProps.isTiefschwarz -> 0.36f
                    glassProps.isDark -> 0.40f
                    else -> 0.36f
                }
            } else {
                when {
                    glassProps.isTiefschwarz -> 0.24f
                    glassProps.isDark -> 0.26f
                    else -> 0.26f
                }
            }
            val midAlpha = if (isAccentFilledButton) {
                if (glassProps.isDark) 0.24f else 0.24f
            } else {
                if (glassProps.isDark) 0.15f else 0.18f
            }
            val bottomAlpha = if (isAccentFilledButton) {
                if (glassProps.isDark) 0.14f else 0.16f
            } else {
                if (glassProps.isDark) 0.08f else 0.12f
            }
            BorderStroke(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(topEdgeBase, borderAccent, if (isAccentFilledButton) 0.38f else 0.45f)
                            .copy(alpha = topAlpha),
                        borderAccent.copy(alpha = midAlpha),
                        borderAccent.copy(alpha = bottomAlpha)
                    )
                )
            )
        }
    }

    val bgBrush = remember(visualColors.topColor, visualColors.bottomColor) {
        Brush.verticalGradient(listOf(visualColors.topColor, visualColors.bottomColor))
    }
    val highlightBrush = remember(
        glassProps.isDark,
        glassProps.isTiefschwarz,
        isAccentFilledButton,
        activeAccentColor
    ) {
        val topAlpha = when {
            glassProps.isTiefschwarz -> if (isAccentFilledButton) 0.05f else 0.035f
            glassProps.isDark -> if (isAccentFilledButton) 0.09f else 0.06f
            else -> if (isAccentFilledButton) 0.20f else 0.16f
        }
        val bottomAlpha = when {
            glassProps.isTiefschwarz -> 0.015f
            glassProps.isDark -> 0.025f
            else -> 0.06f
        }
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                Color.Transparent,
                lerp(Color.White, activeAccentColor, 0.35f).copy(alpha = bottomAlpha)
            )
        )
    }
    val buttonRippleIndication = rememberGlassRippleIndication(
        accentColor = activeAccentColor,
        isFilledAccent = isAccentFilledButton,
        allowAccentGlow = perfProfile.allowAccentRippleGlow
    )
    val specularGleamTint = remember(activeAccentColor) {
        lerp(Color.White, activeAccentColor, 0.16f)
    }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentIsRepeatable by rememberUpdatedState(isRepeatable)
    val currentHapticActive by rememberUpdatedState(isHapticActive)
    val currentHapticIntensity by rememberUpdatedState(localHapticIntensity)

    val touchModifier = Modifier
        .semantics {
            contentDescription = contentDesc
            role = Role.Button
            semanticsOnClick(label = contentDesc) {
                currentOnClick()
                if (currentHapticActive) {
                    HapticUtil.performAppHaptic(context, view, true, currentHapticIntensity)
                }
                true
            }
        }
        .pointerInput(Unit) {
            coroutineScope {
                val pointerScope = this
                var longPressResetJob: Job? = null
                awaitPointerEventScope {
                    while (isActive) {
                        var downChange: PointerInputChange? = null
                        while (downChange == null && isActive) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            downChange = event.changes.firstOrNull { change ->
                                !change.isConsumed && change.changedToDownIgnoreConsumed()
                            }
                        }
                        val activeDown = downChange ?: break
                        val trackedId = activeDown.id
                        val downPos = activeDown.position
                        val press = PressInteraction.Press(downPos)
                        interactionSource.tryEmit(press)

                        if (currentIsRepeatable) {
                            // Sofortige Ausführung vor asynchronem Haptik-Dispatch
                            currentOnClick()
                            if (currentHapticActive) {
                                HapticUtil.performAppHaptic(context, view, true, currentHapticIntensity)
                            }
                        }

                        var longPressTriggeredLocal = false
                        var repeatJob: Job? = null
                        var longPressJob: Job? = null

                        if (currentIsRepeatable) {
                            repeatJob = launch {
                                delay(450L)
                                while (isActive) {
                                    currentOnClick()
                                    if (currentHapticActive) {
                                        HapticUtil.performAppHaptic(context, view, true, currentHapticIntensity)
                                    }
                                    delay(90L)
                                }
                            }
                        } else if (currentOnLongClick != null) {
                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                            longPressJob = launch {
                                delay(longPressTimeout)
                                longPressTriggeredLocal = true
                                isLongPressTriggered = true
                                if (currentHapticActive) {
                                    HapticUtil.performAppLongPressHaptic(context, view, true, currentHapticIntensity)
                                }
                                longPressResetJob?.cancel()
                                longPressResetJob = pointerScope.launch {
                                    delay(250L)
                                    isLongPressTriggered = false
                                }
                                currentOnLongClick?.invoke()
                            }
                        }

                        var isReleased = false
                        var isCancelled = false
                        val touchSlop = viewConfiguration.touchSlop
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()

                        try {
                            while (!isReleased && !isCancelled && isActive) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == trackedId }
                                if (change == null || change.isConsumed) {
                                    isCancelled = true
                                    break
                                }
                                if (change.changedToUpIgnoreConsumed()) {
                                    change.consume()
                                    isReleased = true
                                    break
                                }
                                if (!change.pressed) {
                                    isCancelled = true
                                    break
                                }
                                val delta = change.position - downPos
                                val extraX = maxOf(touchSlop, ((minTouchPx - width) / 2f).coerceAtLeast(0f))
                                val extraY = maxOf(touchSlop, ((minTouchPx - height) / 2f).coerceAtLeast(0f))
                                val outOfBounds = change.position.x < -extraX ||
                                    change.position.x > width + extraX ||
                                    change.position.y < -extraY ||
                                    change.position.y > height + extraY
                                if (outOfBounds || delta.getDistance() > maxOf(touchSlop * 2.5f, minTouchPx * 0.65f)) {
                                    isCancelled = true
                                    break
                                }
                            }
                        } catch (ce: CancellationException) {
                            repeatJob?.cancel()
                            longPressJob?.cancel()
                            interactionSource.tryEmit(PressInteraction.Cancel(press))
                            throw ce
                        }

                        repeatJob?.cancel()
                        longPressJob?.cancel()

                        if (isReleased) {
                            interactionSource.tryEmit(PressInteraction.Release(press))
                            if (!currentIsRepeatable && !longPressTriggeredLocal) {
                                // State sofort aktualisieren, Haptik non-blocking im Hintergrund
                                currentOnClick()
                                if (currentHapticActive) {
                                    HapticUtil.performAppHaptic(context, view, true, currentHapticIntensity)
                                }
                            }
                        } else {
                            interactionSource.tryEmit(PressInteraction.Cancel(press))
                        }
                    }
                }
            }
        }

    // Äußerer rechteckiger Touch-Container: umfasst die gesamte Tasten-Zelle inklusive Ecken und Rand
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .aspectRatio(1f)
            .then(touchModifier)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        val bounceScaleModifier = if (scaleState != null) {
            Modifier.graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
        } else {
            Modifier
        }

        val specularModifier = if (perfProfile.allowSpecularHighlights) {
            val isDark = glassProps.isDark
            val isTiefschwarz = glassProps.isTiefschwarz
            Modifier.drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind

                // 1) Tilt-driven specular sheen (subtle white/accent reflection moving with phone tilt)
                val tilt = tiltProvider()
                val tiltCenter = Offset(
                    x = w * (0.35f + tilt.x * 0.38f),
                    y = h * (0.28f + tilt.y * 0.38f)
                )
                val tiltStrength = when {
                    isTiefschwarz -> 0.05f
                    isDark -> 0.09f
                    else -> 0.16f
                }
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = tiltStrength),
                            specularGleamTint.copy(alpha = tiltStrength * 0.45f),
                            Color.Transparent
                        ),
                        center = tiltCenter,
                        radius = w * 0.85f
                    )
                )

                // 2) Press-triggered diagonal specular glide across the button
                val sweep = specularPressSweep.value
                if (sweep in 0.01f..0.99f) {
                    val bandWidth = w * 0.55f
                    val startX = (w + bandWidth * 2f) * sweep - bandWidth * 1.5f
                    val peakAlpha = (1f - kotlin.math.abs(sweep * 2f - 1f)) * when {
                        isTiefschwarz -> 0.16f
                        isDark -> 0.28f
                        else -> 0.38f
                    }
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                specularGleamTint.copy(alpha = peakAlpha * 0.5f),
                                Color.White.copy(alpha = peakAlpha),
                                specularGleamTint.copy(alpha = peakAlpha * 0.5f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + bandWidth, h)
                        )
                    )
                }
            }
        } else {
            Modifier
        }

        // Sichtbarer runder Liquid-Glass-Button mit geclipptem Akzent-Glow-Ripple & Specular-Highlight
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(visualPadding)
                .then(bounceScaleModifier)
                .clip(CircleShape)
                .safeLiquidGlass(
                    state = glassState,
                    shape = CircleShape,
                    supportsBlur = glassProps.supportsBlur
                )
                .background(bgBrush, CircleShape)
                .then(
                    if (flashColor.alpha > 0.001f) {
                        Modifier.background(flashColor, CircleShape)
                    } else {
                        Modifier
                    }
                )
                .then(specularModifier)
                .border(border = buttonBorderStroke, shape = CircleShape)
                .indication(interactionSource, buttonRippleIndication),
            contentAlignment = Alignment.Center
        ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(highlightBrush)
        )

        val hasCjk = remember(text) {
            text.any { ch ->
                when (Character.UnicodeScript.of(ch.code)) {
                    Character.UnicodeScript.HAN,
                    Character.UnicodeScript.HIRAGANA,
                    Character.UnicodeScript.KATAKANA,
                    Character.UnicodeScript.HANGUL -> true
                    else -> false
                }
            }
        }
        val baseFontSize = (maxHeight.value * 0.36f).coerceIn(14f, 32f)
        val cjkScale = if (hasCjk && text.length >= 2) 0.78f else 1f
        val calculatedFontSize = when {
            text.length > 4 -> (baseFontSize * 0.65f * cjkScale).coerceAtLeast(9.5f).sp
            text.length > 3 -> (baseFontSize * 0.78f * cjkScale).coerceAtLeast(10f).sp
            text.length > 2 -> (baseFontSize * 0.88f * cjkScale).coerceAtLeast(11f).sp
            hasCjk && text.length == 2 -> (baseFontSize * 0.82f).coerceAtLeast(11f).sp
            else -> baseFontSize.sp
        }
        val allowWrap = hasCjk && text.length > 2

        CompositionLocalProvider(LocalContentColor provides effectiveTextColor) {
            Text(
                text = text,
                fontSize = calculatedFontSize,
                lineHeight = (calculatedFontSize.value * 1.15f).sp,
                fontWeight = if (type == ButtonType.EQUALS || type == ButtonType.OPERATOR || type == ButtonType.ACTION_CLEAR) FontWeight.Bold else FontWeight.Medium,
                color = effectiveTextColor,
                textAlign = TextAlign.Center,
                maxLines = if (allowWrap) 2 else 1,
                softWrap = allowWrap,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        }
    }
}
