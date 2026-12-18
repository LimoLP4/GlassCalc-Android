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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties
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
    val previewBgColor = remember(glassProps.isDark, glassProps.isTiefschwarz, colorScheme.surfaceVariant) {
        when {
            glassProps.isTiefschwarz -> Color.Black
            glassProps.isDark -> Color(0xFF0E1420)
            else -> colorScheme.surfaceVariant.copy(alpha = 0.35f)
        }
    }

    var sliderIntensity by remember(currentIntensity) {
        mutableFloatStateOf(currentIntensity.coerceIn(0f, 1f))
    }
    var lastIntensityBucket by remember(currentIntensity) {
        mutableIntStateOf((currentIntensity * 20f).roundToInt())
    }

    var sliderSpeed by remember(currentSpeed) {
        mutableFloatStateOf(
            currentSpeed.coerceIn(
                GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
            )
        )
    }
    var lastSpeedBucket by remember(currentSpeed) {
        mutableIntStateOf((currentSpeed * 10f).roundToInt())
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.border_glow_desc),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = colorScheme.primary
        )

        // Live preview stage showcasing the exact animated glow border in real time
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            previewBgColor.copy(alpha = 0.72f),
                            previewBgColor.copy(alpha = 0.92f)
                        )
                    ),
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
                    customBgColor = if (glassProps.isTiefschwarz) Color.Black else glassProps.cardBackground,
                    borderStroke = glassProps.containerBorderStroke,
                    glowScale = 1.0f
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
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

        // Intensity slider (revealed when glow is not OFF)
        AnimatedVisibility(
            visible = currentMode != BorderGlowMode.OFF,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.border_glow_intensity_label),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            R.string.border_glow_intensity_percent,
                            (sliderIntensity * 100f).roundToInt()
                        ),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        modifier = Modifier.testTag("text_border_glow_intensity_percent")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                val intensityCd = stringResource(
                    R.string.cd_slider_border_glow_intensity,
                    (sliderIntensity * 100f).roundToInt()
                )
                Slider(
                    value = sliderIntensity,
                    onValueChange = { value ->
                        val clamped = value.coerceIn(0f, 1f)
                        sliderIntensity = clamped
                        onIntensityChange(clamped)
                        val bucket = (clamped * 20f).roundToInt()
                        if (bucket != lastIntensityBucket) {
                            lastIntensityBucket = bucket
                            triggerHaptic()
                        }
                    },
                    onValueChangeFinished = {
                        onIntensityChange(sliderIntensity.coerceIn(0f, 1f))
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colorScheme.primary,
                        activeTrackColor = colorScheme.primary,
                        inactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = intensityCd }
                        .testTag("slider_border_glow_intensity")
                )
            }
        }

        // Speed slider (revealed for animated modes only)
        AnimatedVisibility(
            visible = currentMode.isAnimated,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.border_glow_speed_label),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            R.string.border_glow_speed_value,
                            sliderSpeed
                        ),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        modifier = Modifier.testTag("text_border_glow_speed_value")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                val speedCd = stringResource(
                    R.string.cd_slider_border_glow_speed,
                    sliderSpeed
                )
                Slider(
                    value = sliderSpeed,
                    onValueChange = { value ->
                        val clamped = value.coerceIn(
                            GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                            GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
                        )
                        sliderSpeed = clamped
                        onSpeedChange(clamped)
                        val bucket = (clamped * 10f).roundToInt()
                        if (bucket != lastSpeedBucket) {
                            lastSpeedBucket = bucket
                            triggerHaptic()
                        }
                    },
                    onValueChangeFinished = {
                        onSpeedChange(
                            sliderSpeed.coerceIn(
                                GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                                GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
                            )
                        )
                    },
                    valueRange = GlassCalcPreferences.MIN_BORDER_GLOW_SPEED..GlassCalcPreferences.MAX_BORDER_GLOW_SPEED,
                    colors = SliderDefaults.colors(
                        thumbColor = colorScheme.primary,
                        activeTrackColor = colorScheme.primary,
                        inactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = speedCd }
                        .testTag("slider_border_glow_speed")
                )

                AnimatedVisibility(visible = activeGlowSettings.isAnimationPaused) {
                    Text(
                        text = stringResource(R.string.border_glow_paused_hint),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = colorScheme.primary.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BorderGlowModeChip(
    mode: BorderGlowMode,
    selected: Boolean,
    colorScheme: ColorScheme,
    glassProps: GlassThemeProperties,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "glow_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            colorScheme.primary
        } else {
            glassProps.buttonBorderColor
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "glow_chip_border"
    )

    GlassSurface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .pressScale(interactionSource)
            .testTag("radio_border_glow_${mode.name}"),
        shape = RoundedCornerShape(20.dp),
        customBgColor = bgColor,
        borderStroke = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        onClick = onClick,
        selected = selected,
        role = Role.RadioButton,
        interactionSource = interactionSource,
        glowScale = if (selected) 0.55f else 0f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = iconForGlowMode(mode),
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(mode.labelResId),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(mode.descResId),
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    color = colorScheme.primary.copy(alpha = 0.72f),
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
