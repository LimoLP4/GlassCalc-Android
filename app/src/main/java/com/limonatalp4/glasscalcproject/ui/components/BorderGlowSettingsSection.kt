package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.BorderGlowPauseReason
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalPerformanceProfile
import kotlin.math.roundToInt

/**
 * Interactive body content for the Border Glow design settings accordion card.
 * Includes a live-animated mini preview pill, 2x2 mode grid, intensity slider, and speed slider.
 */
@Composable
fun BorderGlowSettingsContent(
    currentMode: BorderGlowMode,
    currentIntensity: Float,
    currentSpeed: Float,
    colorScheme: ColorScheme,
    glassProps: GlassThemeProperties,
    onSelectMode: (BorderGlowMode) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    triggerHaptic: () -> Unit
) {
    val activeGlowSettings = LocalBorderGlowSettings.current
    val perfProfile = LocalPerformanceProfile.current
    val isGlowAllowed = activeGlowSettings.isAllowedByPerformance
    val isMidRangeOptimized = isGlowAllowed && perfProfile.effectiveTier == PerformanceTier.MID_RANGE
    val previewStageBg = GlassDialogDefaults.cardBackgroundColor()
    val previewStageBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)

    val safeCurrentIntensity = if (currentIntensity.isFinite()) {
        currentIntensity.coerceIn(0f, 1f)
    } else {
        GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY
    }
    var sliderIntensity by remember { mutableFloatStateOf(safeCurrentIntensity) }
    var lastEmittedIntensity by remember { mutableFloatStateOf(safeCurrentIntensity) }
    var lastIntensityBucket by remember { mutableIntStateOf((safeCurrentIntensity * 20f).roundToInt()) }
    var isDraggingIntensity by remember { mutableStateOf(false) }

    LaunchedEffect(safeCurrentIntensity, isDraggingIntensity) {
        if (!isDraggingIntensity) {
            sliderIntensity = safeCurrentIntensity
            lastEmittedIntensity = safeCurrentIntensity
            lastIntensityBucket = (safeCurrentIntensity * 20f).roundToInt()
        }
    }

    val safeCurrentSpeed = if (currentSpeed.isFinite()) {
        currentSpeed.coerceIn(
            GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
            GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
        )
    } else {
        GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED
    }
    var sliderSpeed by remember { mutableFloatStateOf(safeCurrentSpeed) }
    var lastEmittedSpeed by remember { mutableFloatStateOf(safeCurrentSpeed) }
    var lastSpeedBucket by remember { mutableIntStateOf((safeCurrentSpeed * 10f).roundToInt()) }
    var isDraggingSpeed by remember { mutableStateOf(false) }

    LaunchedEffect(safeCurrentSpeed, isDraggingSpeed) {
        if (!isDraggingSpeed) {
            sliderSpeed = safeCurrentSpeed
            lastEmittedSpeed = safeCurrentSpeed
            lastSpeedBucket = (safeCurrentSpeed * 10f).roundToInt()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.border_glow_desc),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = if (isGlowAllowed) colorScheme.primary else colorScheme.primary.copy(alpha = 0.55f)
        )

        AnimatedVisibility(
            visible = activeGlowSettings.pauseReason == BorderGlowPauseReason.FORCED_LOW_END_API ||
                activeGlowSettings.pauseReason == BorderGlowPauseReason.LOW_END_TIER
        ) {
            val warningText = when (activeGlowSettings.pauseReason) {
                BorderGlowPauseReason.FORCED_LOW_END_API ->
                    stringResource(R.string.border_glow_disabled_api_hint, perfProfile.effectiveApiLevel)
                BorderGlowPauseReason.LOW_END_TIER ->
                    stringResource(R.string.border_glow_disabled_low_perf_hint)
                else -> ""
            }
            if (warningText.isNotEmpty()) {
                Text(
                    text = warningText,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = colorScheme.error,
                    modifier = Modifier.testTag("text_border_glow_disabled_reason")
                )
            }
        }

        AnimatedVisibility(visible = isMidRangeOptimized && currentMode != BorderGlowMode.OFF) {
            Text(
                text = stringResource(R.string.border_glow_mid_range_hint),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = colorScheme.primary.copy(alpha = 0.72f),
                modifier = Modifier.testTag("text_border_glow_mid_range_hint")
            )
        }

        // Live preview stage showcasing the exact animated glow border in real time
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = previewStageBg,
                    shape = GlassDialogDefaults.NestedPanelShape
                )
                .border(
                    border = previewStageBorder,
                    shape = GlassDialogDefaults.NestedPanelShape
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.border_glow_preview_label),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.primary.copy(alpha = 0.72f)
                )
                GlassSurface(
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("border_glow_live_preview"),
                    shape = CircleShape,
                    customBgColor = GlassDialogDefaults.pillOptionBackgroundColor(
                        selected = currentMode != BorderGlowMode.OFF
                    ),
                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                    glowScale = 1.0f
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = iconForGlowMode(currentMode),
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.border_glow_preview_chip),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Responsive 2x2 selector grid for the four glow modes
        val modePairs = remember {
            listOf(
                BorderGlowMode.OFF to BorderGlowMode.STATIC,
                BorderGlowMode.PULSE to BorderGlowMode.AURORA
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            modePairs.forEach { (leftMode, rightMode) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BorderGlowModeChip(
                        mode = leftMode,
                        selected = currentMode == leftMode,
                        enabled = isGlowAllowed,
                        colorScheme = colorScheme,
                        glassProps = glassProps,
                        onClick = {
                            triggerHaptic()
                            onSelectMode(leftMode)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BorderGlowModeChip(
                        mode = rightMode,
                        selected = currentMode == rightMode,
                        enabled = isGlowAllowed,
                        colorScheme = colorScheme,
                        glassProps = glassProps,
                        onClick = {
                            triggerHaptic()
                            onSelectMode(rightMode)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Intensity slider pill container (revealed when glow is not OFF)
        AnimatedVisibility(
            visible = currentMode != BorderGlowMode.OFF,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val intensityLabelColor = if (isGlowAllowed) {
                colorScheme.primary
            } else {
                colorScheme.primary.copy(alpha = 0.42f)
            }
            GlassCardContainer(
                glassProps = glassProps,
                shape = GlassDialogDefaults.UnifiedPillShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                glowScale = if (isGlowAllowed) 0.45f else 0f,
                modifier = Modifier.testTag("card_border_glow_intensity")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.border_glow_intensity_label),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = intensityLabelColor
                        )
                        Text(
                            text = stringResource(
                                R.string.border_glow_intensity_percent,
                                (sliderIntensity * 100f).roundToInt()
                            ),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = intensityLabelColor,
                            modifier = Modifier.testTag("text_border_glow_intensity_percent")
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val intensityCd = stringResource(
                        R.string.cd_slider_border_glow_intensity,
                        (sliderIntensity * 100f).roundToInt()
                    )
                    Slider(
                        value = sliderIntensity,
                        onValueChange = { value ->
                            isDraggingIntensity = true
                            val safeVal = if (value.isFinite()) value.coerceIn(0f, 1f) else sliderIntensity
                            val snapped = ((safeVal * 20f).roundToInt() / 20f).coerceIn(0f, 1f)
                            val changed = snapped != lastEmittedIntensity
                            sliderIntensity = snapped
                            if (changed) {
                                lastEmittedIntensity = snapped
                                onIntensityChange(snapped)
                            }
                            val bucket = (snapped * 20f).roundToInt()
                            if (bucket != lastIntensityBucket) {
                                lastIntensityBucket = bucket
                                triggerHaptic()
                            }
                        },
                        onValueChangeFinished = {
                            isDraggingIntensity = false
                            val finalIntensity = if (sliderIntensity.isFinite()) sliderIntensity.coerceIn(0f, 1f) else safeCurrentIntensity
                            if (finalIntensity != lastEmittedIntensity) {
                                lastEmittedIntensity = finalIntensity
                                onIntensityChange(finalIntensity)
                            }
                        },
                        valueRange = 0f..1f,
                        steps = 19,
                        enabled = isGlowAllowed,
                        colors = SliderDefaults.colors(
                            thumbColor = colorScheme.primary,
                            activeTrackColor = colorScheme.primary,
                            inactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.14f),
                            activeTickColor = colorScheme.onPrimary.copy(alpha = 0.55f),
                            inactiveTickColor = colorScheme.onSurface.copy(alpha = 0.30f),
                            disabledThumbColor = colorScheme.onSurface.copy(alpha = 0.38f),
                            disabledActiveTrackColor = colorScheme.onSurface.copy(alpha = 0.25f),
                            disabledInactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.08f),
                            disabledActiveTickColor = colorScheme.onSurface.copy(alpha = 0.22f),
                            disabledInactiveTickColor = colorScheme.onSurface.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = intensityCd }
                            .testTag("slider_border_glow_intensity")
                    )
                }
            }
        }

        // Speed slider pill container (revealed for animated modes only)
        AnimatedVisibility(
            visible = currentMode.isAnimated,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val isSpeedSliderEnabled = isGlowAllowed && !activeGlowSettings.isAnimationPaused
            val speedLabelColor = if (isSpeedSliderEnabled) {
                colorScheme.primary
            } else {
                colorScheme.primary.copy(alpha = 0.42f)
            }
            GlassCardContainer(
                glassProps = glassProps,
                shape = GlassDialogDefaults.UnifiedPillShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                glowScale = if (isSpeedSliderEnabled) 0.45f else 0f,
                modifier = Modifier.testTag("card_border_glow_speed")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.border_glow_speed_label),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = speedLabelColor
                        )
                        Text(
                            text = stringResource(
                                R.string.border_glow_speed_value,
                                sliderSpeed
                            ),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = speedLabelColor,
                            modifier = Modifier.testTag("text_border_glow_speed_value")
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val speedCd = stringResource(
                        R.string.cd_slider_border_glow_speed,
                        sliderSpeed
                    )
                    Slider(
                        value = sliderSpeed,
                        onValueChange = { value ->
                            isDraggingSpeed = true
                            val safeVal = if (value.isFinite()) {
                                value.coerceIn(
                                    GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                                    GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
                                )
                            } else {
                                sliderSpeed
                            }
                            val snapped = ((safeVal * 10f).roundToInt() / 10f).coerceIn(
                                GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                                GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
                            )
                            val changed = snapped != lastEmittedSpeed
                            sliderSpeed = snapped
                            if (changed) {
                                lastEmittedSpeed = snapped
                                onSpeedChange(snapped)
                            }
                            val bucket = (snapped * 10f).roundToInt()
                            if (bucket != lastSpeedBucket) {
                                lastSpeedBucket = bucket
                                triggerHaptic()
                            }
                        },
                        onValueChangeFinished = {
                            isDraggingSpeed = false
                            val finalSpeed = if (sliderSpeed.isFinite()) {
                                sliderSpeed.coerceIn(
                                    GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                                    GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
                                )
                            } else {
                                safeCurrentSpeed
                            }
                            if (finalSpeed != lastEmittedSpeed) {
                                lastEmittedSpeed = finalSpeed
                                onSpeedChange(finalSpeed)
                            }
                        },
                        valueRange = GlassCalcPreferences.MIN_BORDER_GLOW_SPEED..GlassCalcPreferences.MAX_BORDER_GLOW_SPEED,
                        steps = 15,
                        enabled = isSpeedSliderEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = colorScheme.primary,
                            activeTrackColor = colorScheme.primary,
                            inactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.14f),
                            activeTickColor = colorScheme.onPrimary.copy(alpha = 0.55f),
                            inactiveTickColor = colorScheme.onSurface.copy(alpha = 0.30f),
                            disabledThumbColor = colorScheme.onSurface.copy(alpha = 0.38f),
                            disabledActiveTrackColor = colorScheme.onSurface.copy(alpha = 0.25f),
                            disabledInactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.08f),
                            disabledActiveTickColor = colorScheme.onSurface.copy(alpha = 0.22f),
                            disabledInactiveTickColor = colorScheme.onSurface.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = speedCd }
                            .testTag("slider_border_glow_speed")
                    )

                    AnimatedVisibility(
                        visible = activeGlowSettings.pauseReason == BorderGlowPauseReason.POWER_SAVE_MODE
                    ) {
                        Text(
                            text = stringResource(R.string.border_glow_paused_hint),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = colorScheme.primary.copy(alpha = 0.72f),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .testTag("text_border_glow_power_save_hint")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BorderGlowModeChip(
    mode: BorderGlowMode,
    selected: Boolean,
    enabled: Boolean,
    colorScheme: ColorScheme,
    glassProps: GlassThemeProperties,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeChipBg = GlassDialogDefaults.pillOptionBackgroundColor(selected = selected)
    val disabledChipBg = GlassDialogDefaults.cardBackgroundColor().copy(alpha = 0.45f)
    val activeChipBorder = GlassDialogDefaults.pillOptionBorderColor(selected = selected, glassProps = glassProps)
    val disabledChipBorder = GlassDialogDefaults.borderAccentColor(glassProps).copy(alpha = 0.12f)
    val bgColor by animateColorAsState(
        targetValue = if (!enabled) disabledChipBg else activeChipBg,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "glow_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (!enabled) disabledChipBorder else activeChipBorder,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "glow_chip_border"
    )
    val contentAlpha = if (enabled) 1f else 0.40f

    GlassSurface(
        modifier = modifier
            .heightIn(min = 62.dp)
            .pressScale(interactionSource, enabled = enabled)
            .testTag("radio_border_glow_${mode.name}"),
        shape = GlassDialogDefaults.PillShape,
        customBgColor = bgColor,
        borderStroke = BorderStroke(if (selected && enabled) 1.dp else 0.75.dp, borderColor),
        onClick = onClick,
        selected = selected,
        enabled = enabled,
        role = Role.RadioButton,
        interactionSource = interactionSource,
        glowScale = if (selected && enabled) 0.55f else 0f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = iconForGlowMode(mode),
                contentDescription = null,
                tint = colorScheme.primary.copy(alpha = contentAlpha),
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(mode.labelResId),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(mode.descResId),
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    color = colorScheme.primary.copy(alpha = 0.72f * contentAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun iconForGlowMode(mode: BorderGlowMode): ImageVector = when (mode) {
    BorderGlowMode.OFF -> Icons.Default.VisibilityOff
    BorderGlowMode.STATIC -> Icons.Default.BrightnessLow
    BorderGlowMode.PULSE -> Icons.Default.BlurOn
    BorderGlowMode.AURORA -> Icons.Default.AutoAwesome
}
