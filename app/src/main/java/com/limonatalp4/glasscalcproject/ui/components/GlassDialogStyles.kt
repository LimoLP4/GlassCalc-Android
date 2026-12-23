package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Gemeinsame Liquid-Glass Design-Konstanten und Bausteine für Dialoge
 * (u. a. Einstellungen und Einheitenumrechnung), um Pill-Shapes, Ränder,
 * Kontraste und Innenabstände app-weit konsistent zu halten.
 */
object GlassDialogDefaults {
    val UnifiedCardCornerRadius: Dp = 32.dp
    val UnifiedPillShape: Shape = RoundedCornerShape(UnifiedCardCornerRadius)

    val DialogShellShape: Shape = RoundedCornerShape(44.dp)
    val ScrollViewportShape: Shape = RoundedCornerShape(24.dp)
    val LargeCardShape: Shape = UnifiedPillShape
    val SettingsCardShape: Shape = UnifiedPillShape
    val NestedPanelShape: Shape = UnifiedPillShape
    val SearchEmptyStateShape: Shape = UnifiedPillShape
    val PillShape: Shape = UnifiedPillShape
    val PrimaryActionButtonShape: Shape = UnifiedPillShape

    @Composable
    fun borderAccentColor(
        glassProps: GlassThemeProperties = LocalGlassProperties.current
    ): Color {
        val activeAccent = glassProps.effectiveAccentColor
        return remember(activeAccent, glassProps.isDark) {
            if (!glassProps.isDark && activeAccent.luminance() > 0.65f) {
                lerp(activeAccent, Color.Black, 0.25f)
            } else {
                activeAccent
            }
        }
    }

    @Composable
    fun dialogShellBackgroundColor(
        glassProps: GlassThemeProperties = LocalGlassProperties.current
    ): Color {
        val activeAccent = glassProps.effectiveAccentColor
        return remember(glassProps.isTiefschwarz, glassProps.isDark, activeAccent) {
            when {
                glassProps.isTiefschwarz -> lerp(Color.Black, activeAccent, 0.04f).copy(alpha = 0.91f)
                glassProps.isDark -> lerp(Color(0xFF0A0E16), activeAccent, 0.07f).copy(alpha = 0.88f)
                else -> lerp(Color(0xFFF6F8FC), activeAccent, 0.05f).copy(alpha = 0.90f)
            }
        }
    }

    @Composable
    fun dialogShellSheenBrush(
        glassProps: GlassThemeProperties = LocalGlassProperties.current
    ): Brush {
        val activeAccent = glassProps.effectiveAccentColor
        return remember(glassProps.isDark, activeAccent) {
            Brush.verticalGradient(
                colors = listOf(
                    if (glassProps.isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.16f),
                    Color.Transparent,
                    activeAccent.copy(alpha = if (glassProps.isDark) 0.04f else 0.03f)
                )
            )
        }
    }

    @Composable
    fun dialogShellGlassBorder(
        glassProps: GlassThemeProperties = LocalGlassProperties.current
    ): BorderStroke {
        val borderAccent = borderAccentColor(glassProps)
        return remember(glassProps.isDark, glassProps.isTiefschwarz, borderAccent) {
            BorderStroke(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(
                            if (glassProps.isDark) Color.White else borderAccent,
                            borderAccent,
                            0.50f
                        ).copy(alpha = if (glassProps.isDark) 0.26f else 0.24f),
                        borderAccent.copy(alpha = if (glassProps.isDark) 0.16f else 0.18f),
                        borderAccent.copy(alpha = if (glassProps.isDark) 0.10f else 0.12f)
                    )
                )
            )
        }
    }

    @Composable
    fun hairlineBorderStroke(
        glassProps: GlassThemeProperties = LocalGlassProperties.current,
        focused: Boolean = false
    ): BorderStroke {
        val borderAccent = borderAccentColor(glassProps)
        return remember(glassProps.isDark, borderAccent, focused) {
            BorderStroke(
                width = 0.75.dp,
                color = borderAccent.copy(
                    alpha = when {
                        focused -> 0.44f
                        glassProps.isDark -> 0.20f
                        else -> 0.22f
                    }
                )
            )
        }
    }

    @Composable
    fun activeGlassBorderStroke(
        glassProps: GlassThemeProperties = LocalGlassProperties.current
    ): BorderStroke {
        val borderAccent = borderAccentColor(glassProps)
        return remember(glassProps.isDark, borderAccent) {
            BorderStroke(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(
                            if (glassProps.isDark) Color.White else borderAccent,
                            borderAccent,
                            0.45f
                        ).copy(alpha = if (glassProps.isDark) 0.28f else 0.26f),
                        borderAccent.copy(alpha = if (glassProps.isDark) 0.22f else 0.20f)
                    )
                )
            )
        }
    }

    @Composable
    fun subtlePillBackgroundColor(
        glassProps: GlassThemeProperties = LocalGlassProperties.current
    ): Color {
        val activeAccent = glassProps.effectiveAccentColor
        return remember(glassProps.isDark, activeAccent) {
            activeAccent.copy(alpha = if (glassProps.isDark) 0.10f else 0.08f)
        }
    }

    val SearchBarHeight: Dp = 48.dp
    val PillOptionMinHeight: Dp = 56.dp
    val PillOptionExpandedMinHeight: Dp = 74.dp
    val ActionButtonMinHeight: Dp = 56.dp
    val PrimaryActionButtonHeight: Dp = 56.dp
    val PillHorizontalPadding: Dp = 18.dp
    val PillVerticalPadding: Dp = 10.dp

    val PillOptionPadding = PaddingValues(
        horizontal = PillHorizontalPadding,
        vertical = PillVerticalPadding
    )
    val CardContentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
    val SettingsCardContentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp)

    @Composable
    fun cardBackgroundColor(): Color {
        val glassProps = LocalGlassProperties.current
        val activeAccent = glassProps.effectiveAccentColor
        return remember(glassProps.isDark, activeAccent) {
            activeAccent.copy(alpha = if (glassProps.isDark) 0.06f else 0.05f)
        }
    }

    @Composable
    fun pillBarBackgroundColor(isTiefschwarz: Boolean): Color {
        val glassProps = LocalGlassProperties.current
        val activeAccent = glassProps.effectiveAccentColor
        return remember(isTiefschwarz, glassProps.isDark, activeAccent) {
            activeAccent.copy(alpha = if (glassProps.isDark) 0.05f else 0.04f)
        }
    }

    @Composable
    fun searchBarBackgroundColor(isTiefschwarz: Boolean): Color {
        val glassProps = LocalGlassProperties.current
        val activeAccent = glassProps.effectiveAccentColor
        return remember(isTiefschwarz, glassProps.isDark, activeAccent) {
            activeAccent.copy(alpha = if (glassProps.isDark) 0.07f else 0.06f)
        }
    }

    @Composable
    fun pillOptionBackgroundColor(selected: Boolean): Color {
        val glassProps = LocalGlassProperties.current
        val activeAccent = glassProps.effectiveAccentColor
        return remember(selected, glassProps.isDark, activeAccent) {
            if (selected) {
                activeAccent.copy(alpha = if (glassProps.isDark) 0.18f else 0.15f)
            } else {
                activeAccent.copy(alpha = if (glassProps.isDark) 0.07f else 0.06f)
            }
        }
    }

    @Composable
    fun pillOptionBorderColor(
        selected: Boolean,
        glassProps: GlassThemeProperties
    ): Color {
        val borderAccent = borderAccentColor(glassProps)
        return if (selected) {
            borderAccent.copy(alpha = if (glassProps.isDark) 0.36f else 0.32f)
        } else {
            borderAccent.copy(alpha = if (glassProps.isDark) 0.18f else 0.22f)
        }
    }

    @Composable
    fun pillOptionTextColor(
        @Suppress("UNUSED_PARAMETER") selected: Boolean,
        enabled: Boolean = true
    ): Color = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    }
}

@Composable
fun GlassCardContainer(
    glassProps: GlassThemeProperties,
    modifier: Modifier = Modifier,
    shape: Shape = GlassDialogDefaults.LargeCardShape,
    contentPadding: PaddingValues = GlassDialogDefaults.CardContentPadding,
    backgroundColor: Color = GlassDialogDefaults.cardBackgroundColor(),
    borderStroke: BorderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    glowScale: Float = 0.55f,
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        customBgColor = backgroundColor,
        borderStroke = borderStroke,
        onClick = onClick,
        enabled = enabled,
        role = role,
        interactionSource = interactionSource,
        glowScale = glowScale
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

@Composable
fun GlassPillOptionContainer(
    selected: Boolean,
    onClick: () -> Unit,
    glassProps: GlassThemeProperties,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = GlassDialogDefaults.PillOptionMinHeight,
    contentPadding: PaddingValues = GlassDialogDefaults.PillOptionPadding,
    animationLabel: String = "pill_option",
    content: @Composable (textColor: Color) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val perfProfile = rememberEffectivePerformanceProfile()
    val optionColorSpec = LiquidGlassMotion.colorTransitionSpec(perfProfile, highEndDurationMs = 200)

    val cardBg by animateColorAsState(
        targetValue = GlassDialogDefaults.pillOptionBackgroundColor(selected),
        animationSpec = optionColorSpec,
        label = "${animationLabel}_bg"
    )

    val cardBorder by animateColorAsState(
        targetValue = GlassDialogDefaults.pillOptionBorderColor(selected, glassProps),
        animationSpec = optionColorSpec,
        label = "${animationLabel}_border"
    )

    val textColor by animateColorAsState(
        targetValue = GlassDialogDefaults.pillOptionTextColor(selected, enabled),
        animationSpec = optionColorSpec,
        label = "${animationLabel}_text"
    )

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .pressScale(interactionSource, enabled = enabled),
        shape = GlassDialogDefaults.PillShape,
        borderWidth = if (selected) 1.dp else 0.75.dp,
        customBorderColor = cardBorder,
        customBgColor = cardBg,
        onClick = onClick,
        selected = selected,
        enabled = enabled,
        role = Role.RadioButton,
        interactionSource = interactionSource,
        glowScale = if (selected) 0.45f else 0.0f
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            contentAlignment = Alignment.CenterStart
        ) {
            content(textColor)
        }
    }
}

@Immutable
data class GlassPillTabItem(
    val icon: ImageVector? = null,
    val label: String,
    val testTag: String
)

/**
 * Gemeinsame, horizontal scrollbare Liquid-Glass Pill-Tab-Leiste mit animierter
 * aktiver Auswahl-Pille, geclipptem Ripple und automatischer Zentrierung auf den
 * real verfügbaren Scroll-Grenzen [0 .. maxValue].
 */
@Composable
fun GlassAutoCenterPillTabBar(
    items: List<GlassPillTabItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier,
    glassProps: GlassThemeProperties = LocalGlassProperties.current,
    fillMaxWidth: Boolean = false,
    minTabHeight: Dp = 36.dp,
    tabPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    labelFontSize: TextUnit = 12.sp,
    tabSpacing: Dp = 4.dp,
    activeIndicatorColor: Color = GlassDialogDefaults.pillOptionBackgroundColor(selected = true),
    activeContentColor: Color = MaterialTheme.colorScheme.primary,
    inactiveContentColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
    animationLabelPrefix: String = "pill_tab"
) {
    if (items.isEmpty()) return

    val perfProfile = rememberEffectivePerformanceProfile()
    val effectiveTier = LiquidGlassMotion.effectiveTier(perfProfile)
    val allowLiquidStretch = LiquidGlassMotion.allowsLiquidStretch(perfProfile)
    val allowPillSheen = LiquidGlassMotion.allowsPillSpecularSheen(perfProfile)
    val indicatorSlideSpec = LiquidGlassMotion.pillSlideSpec(perfProfile)
    val indicatorBgSpec = LiquidGlassMotion.colorTransitionSpec(perfProfile, highEndDurationMs = 220)
    val tabTintSpec = LiquidGlassMotion.colorTransitionSpec(perfProfile, highEndDurationMs = 200)
    val tabAlphaSpec = LiquidGlassMotion.alphaTransitionSpec(perfProfile, highEndDurationMs = 200)
    val animateScroll = LiquidGlassMotion.shouldAnimatePillScroll(perfProfile)
    val scrollAnimSpec = LiquidGlassMotion.pillScrollSpec(perfProfile)

    val tabScrollState = rememberScrollState()
    val density = LocalDensity.current
    val tabSpacingPx = remember(density, tabSpacing) { with(density) { tabSpacing.toPx() } }
    val indicatorCornerPx = remember(density) { with(density) { GlassDialogDefaults.UnifiedCardCornerRadius.toPx() } }
    val indicatorBorderWidthPx = remember(density) { with(density) { 0.75.dp.toPx() } }
    val tabWidthsPx = remember { mutableStateMapOf<Int, Float>() }
    val tabHeightsPx = remember { mutableStateMapOf<Int, Float>() }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var hasSnappedIndicator by remember { mutableStateOf(false) }

    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val minTabHeightPx = remember(density, minTabHeight) { with(density) { minTabHeight.toPx() } }
    val halfSpacing = tabSpacing / 2
    val halfSpacingPx = tabSpacingPx / 2f
    val outerHorizontalPadding = (4.dp - halfSpacing).coerceAtLeast(0.dp)
    val innerVerticalInsetDp = 4.dp
    val resolvedTabHeightDp by remember(minTabHeightPx, density) {
        derivedStateOf {
            val maxPx = tabHeightsPx.values.maxOrNull() ?: minTabHeightPx
            with(density) { maxPx.coerceAtLeast(minTabHeightPx).toDp() }
        }
    }
    val tabTouchHeightDp = (resolvedTabHeightDp + innerVerticalInsetDp * 2).coerceAtLeast(48.dp)

    val targetPositionPx by remember(safeSelectedIndex) {
        derivedStateOf {
            var pos = 0f
            for (i in 0 until safeSelectedIndex) {
                pos += (tabWidthsPx[i] ?: 0f)
            }
            pos
        }
    }
    val targetWidthPx by remember(safeSelectedIndex) {
        derivedStateOf { tabWidthsPx[safeSelectedIndex] ?: 0f }
    }

    // Drive indicator offset/width through Animatable read strictly inside drawBehind
    // so sliding triggers zero bar recompositions and zero layout passes per frame.
    val indicatorOffsetAnim = remember { Animatable(0f) }
    val indicatorWidthAnim = remember { Animatable(0f) }
    val activePillBgColorState = animateColorAsState(
        targetValue = activeIndicatorColor,
        animationSpec = indicatorBgSpec,
        label = "${animationLabelPrefix}_active_pill_bg"
    )

    val borderAccent = GlassDialogDefaults.borderAccentColor(glassProps)
    val indicatorBorderTopColor = remember(glassProps.isDark, borderAccent) {
        lerp(
            if (glassProps.isDark) Color.White else borderAccent,
            borderAccent,
            0.45f
        ).copy(alpha = if (glassProps.isDark) 0.30f else 0.28f)
    }
    val indicatorBorderBottomColor = remember(glassProps.isDark, borderAccent) {
        borderAccent.copy(alpha = if (glassProps.isDark) 0.20f else 0.18f)
    }
    val indicatorFlatBorderColor = remember(glassProps.isDark, borderAccent) {
        borderAccent.copy(alpha = if (glassProps.isDark) 0.28f else 0.24f)
    }
    val indicatorSheenTop = remember(glassProps.isDark) {
        Color.White.copy(alpha = if (glassProps.isDark) 0.11f else 0.28f)
    }

    LaunchedEffect(items.size) {
        tabWidthsPx.keys.filter { it >= items.size }.forEach { tabWidthsPx.remove(it) }
        tabHeightsPx.keys.filter { it >= items.size }.forEach { tabHeightsPx.remove(it) }
    }

    LaunchedEffect(targetPositionPx, targetWidthPx, effectiveTier) {
        if (targetWidthPx <= 0f) return@LaunchedEffect
        if (!hasSnappedIndicator || effectiveTier == PerformanceTier.LOW_END) {
            indicatorOffsetAnim.snapTo(targetPositionPx)
            indicatorWidthAnim.snapTo(targetWidthPx)
            hasSnappedIndicator = true
        } else {
            launch {
                indicatorOffsetAnim.animateTo(
                    targetValue = targetPositionPx,
                    animationSpec = indicatorSlideSpec
                )
            }
            launch {
                indicatorWidthAnim.animateTo(
                    targetValue = targetWidthPx,
                    animationSpec = indicatorSlideSpec
                )
            }
        }
    }

    LaunchedEffect(
        safeSelectedIndex,
        targetPositionPx,
        targetWidthPx,
        viewportWidthPx,
        tabScrollState.maxValue,
        animateScroll
    ) {
        val maxScrollPx = tabScrollState.maxValue
        val effectiveViewportPx = if (viewportWidthPx > 0) viewportWidthPx else tabScrollState.viewportSize
        if (
            tabWidthsPx.size < items.size ||
            targetWidthPx <= 0f ||
            effectiveViewportPx <= 0 ||
            maxScrollPx == Int.MAX_VALUE
        ) {
            return@LaunchedEffect
        }
        val tabCenterPx = targetPositionPx + targetWidthPx / 2f
        val centeredScrollPx = (tabCenterPx - effectiveViewportPx / 2f)
            .roundToInt()
            .coerceIn(0, maxScrollPx)
        if (abs(tabScrollState.value - centeredScrollPx) > 1) {
            if (animateScroll) {
                tabScrollState.animateScrollTo(
                    value = centeredScrollPx,
                    animationSpec = scrollAnimSpec
                )
            } else {
                tabScrollState.scrollTo(centeredScrollPx)
            }
        }
    }

    val widthModifier = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth()
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)

    val pillBarBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)

    Box(
        modifier = modifier
            .then(widthModifier)
            .clip(GlassDialogDefaults.PillShape)
            .background(GlassDialogDefaults.pillBarBackgroundColor(isTiefschwarz))
            .border(
                border = pillBarBorder,
                shape = GlassDialogDefaults.PillShape
            )
            .padding(horizontal = outerHorizontalPadding)
    ) {
        Box(
            modifier = widthModifier
                .onSizeChanged { size ->
                    if (viewportWidthPx != size.width) {
                        viewportWidthPx = size.width
                    }
                }
                .horizontalScroll(tabScrollState)
                .drawBehind {
                    val widthPx = indicatorWidthAnim.value
                    if (widthPx <= 0f || size.height <= 0f) return@drawBehind
                    val offsetPx = indicatorOffsetAnim.value
                    val pillH = (size.height - innerVerticalInsetDp.toPx() * 2f).coerceAtLeast(1f)

                    // Subtle liquid compression while gliding fast on HIGH_END hardware only
                    val stretchFraction = if (allowLiquidStretch) {
                        val travelRemaining = abs(targetPositionPx - offsetPx)
                        (travelRemaining / (widthPx.coerceAtLeast(1f) * 3.5f))
                            .coerceIn(0f, 1f) * 0.04f
                    } else {
                        0f
                    }
                    val drawH = pillH * (1f - stretchFraction)
                    val top = (size.height - drawH) / 2f
                    val corner = CornerRadius(
                        (drawH / 2f).coerceAtMost(indicatorCornerPx),
                        (drawH / 2f).coerceAtMost(indicatorCornerPx)
                    )
                    val drawWidth = (widthPx - tabSpacingPx).coerceAtLeast(1f)
                    val topLeft = Offset(offsetPx + halfSpacingPx, top)
                    val pillSize = Size(drawWidth, drawH)

                    drawRoundRect(
                        color = activePillBgColorState.value,
                        topLeft = topLeft,
                        size = pillSize,
                        cornerRadius = corner
                    )
                    if (allowPillSheen) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(indicatorSheenTop, Color.Transparent),
                                startY = top,
                                endY = top + drawH * 0.65f
                            ),
                            topLeft = topLeft,
                            size = pillSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(indicatorBorderTopColor, indicatorBorderBottomColor),
                                startY = top,
                                endY = top + drawH
                            ),
                            topLeft = topLeft,
                            size = pillSize,
                            cornerRadius = corner,
                            style = Stroke(width = indicatorBorderWidthPx)
                        )
                    } else {
                        drawRoundRect(
                            color = indicatorFlatBorderColor,
                            topLeft = topLeft,
                            size = pillSize,
                            cornerRadius = corner,
                            style = Stroke(width = indicatorBorderWidthPx)
                        )
                    }
                }
        ) {
            Row(
                modifier = Modifier.wrapContentWidth(),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = safeSelectedIndex == index
                    val tabInteractionSource = remember(index, item.testTag) { MutableInteractionSource() }
                    val tabTint by animateColorAsState(
                        targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                        animationSpec = tabTintSpec,
                        label = "${animationLabelPrefix}_${index}_tint"
                    )
                    val tabAlphaState = animateFloatAsState(
                        targetValue = if (isSelected) 1.0f else 0.78f,
                        animationSpec = tabAlphaSpec,
                        label = "${animationLabelPrefix}_${index}_alpha"
                    )

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = tabTouchHeightDp)
                            .onSizeChanged { size ->
                                val w = size.width.toFloat()
                                val existing = tabWidthsPx[index]
                                if (existing == null || abs(existing - w) > 0.5f) {
                                    tabWidthsPx[index] = w
                                }
                            }
                            .testTag(item.testTag)
                            .clip(GlassDialogDefaults.PillShape)
                            .clickable(
                                interactionSource = tabInteractionSource,
                                indication = rememberGlassRippleIndication(),
                                role = Role.Tab,
                                onClick = { currentOnSelectIndex(index) }
                            )
                            .padding(horizontal = halfSpacing)
                            .padding(tabPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .pressScale(tabInteractionSource)
                                .graphicsLayer {
                                    alpha = tabAlphaState.value
                                }
                                .onSizeChanged { contentSize ->
                                    val verticalPadPx = with(density) {
                                        (tabPadding.calculateTopPadding() + tabPadding.calculateBottomPadding()).toPx()
                                    }
                                    val h = (contentSize.height.toFloat() + verticalPadPx)
                                        .coerceAtLeast(minTabHeightPx)
                                    val existing = tabHeightsPx[index]
                                    if (existing == null || abs(existing - h) > 0.5f) {
                                        tabHeightsPx[index] = h
                                    }
                                }
                        ) {
                            if (item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = tabTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            // Keep FontWeight constant across states so tab widths never jump
                            // mid-animation and re-target the sliding pill spring.
                            Text(
                                text = item.label,
                                fontSize = labelFontSize,
                                fontWeight = FontWeight.SemiBold,
                                color = tabTint,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassPrimaryActionPillButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glassState: LiquidGlassState? = null,
    testTag: String? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val glassProps = LocalGlassProperties.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = GlassDialogDefaults.PrimaryActionButtonShape

    val disabledBg = GlassDialogDefaults.cardBackgroundColor()
    val disabledBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
    val backgroundColor = if (enabled) {
        colorScheme.primary.copy(alpha = 0.95f)
    } else {
        disabledBg
    }
    val borderStroke = remember(enabled, colorScheme.primary, disabledBorder) {
        if (enabled) {
            BorderStroke(width = 0.75.dp, color = colorScheme.primary.copy(alpha = 0.30f))
        } else {
            disabledBorder
        }
    }
    val contentColor = if (enabled) {
        colorScheme.onPrimary
    } else {
        colorScheme.primary.copy(alpha = 0.42f)
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        GlassSurface(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                .pressScale(interactionSource, enabled = enabled)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            glassState = glassState,
            shape = shape,
            customBgColor = backgroundColor,
            borderStroke = borderStroke,
            onClick = onClick,
            enabled = enabled,
            role = Role.Button,
            interactionSource = interactionSource
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Einheitlicher Liquid-Glass-Schalter für alle Einstellungen:
 * - Im aktivierten Zustand kräftige Akzentfarbe mit klarem Daumenkontrast
 * - Im deaktivierten/ausgeschalteten Zustand halbtransparentes, leicht akzentgetöntes Glas
 *   mit feinem 0.75.dp-Verlaufsrand und Perlen-Thumb statt klobigem Standard-Graurahmen.
 */
@Composable
fun GlassSettingsSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glassProps: GlassThemeProperties = LocalGlassProperties.current
) {
    val colorScheme = MaterialTheme.colorScheme
    val isInteractive = enabled && onCheckedChange != null
    val interactionSource = remember { MutableInteractionSource() }
    val rawAccent = glassProps.effectiveAccentColor
    val borderAccent = GlassDialogDefaults.borderAccentColor(glassProps)
    val accentTintBase = if (glassProps.isDark && rawAccent.luminance() < 0.05f) {
        colorScheme.primary
    } else {
        rawAccent
    }

    val targetTrackColor = when {
        !enabled && checked -> colorScheme.primary.copy(alpha = 0.28f)
        !enabled -> accentTintBase.copy(alpha = 0.05f)
        checked -> colorScheme.primary.copy(alpha = if (glassProps.isTiefschwarz) 0.74f else 0.88f)
        glassProps.isTiefschwarz -> accentTintBase.copy(alpha = 0.10f)
        glassProps.isDark -> lerp(colorScheme.surfaceVariant, accentTintBase, 0.24f).copy(alpha = 0.30f)
        else -> lerp(Color.White, accentTintBase, 0.10f).copy(alpha = 0.56f)
    }
    val perfProfile = rememberEffectivePerformanceProfile()
    val switchColorSpec = LiquidGlassMotion.colorTransitionSpec(perfProfile, highEndDurationMs = 200)
    val trackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = switchColorSpec,
        label = "glass_switch_track"
    )

    val targetThumbColor = when {
        !enabled && checked -> colorScheme.onPrimary.copy(alpha = 0.45f)
        !enabled -> colorScheme.primary.copy(alpha = 0.30f)
        checked -> colorScheme.onPrimary
        glassProps.isDark -> lerp(colorScheme.primary, Color.White, 0.24f).copy(alpha = 0.80f)
        else -> colorScheme.primary.copy(alpha = 0.72f)
    }
    val thumbColor by animateColorAsState(
        targetValue = targetThumbColor,
        animationSpec = switchColorSpec,
        label = "glass_switch_thumb"
    )

    val borderTopColor by animateColorAsState(
        targetValue = when {
            !enabled -> borderAccent.copy(alpha = 0.14f)
            checked -> lerp(Color.White, borderAccent, 0.35f).copy(alpha = 0.44f)
            glassProps.isDark -> lerp(Color.White, borderAccent, 0.45f).copy(alpha = 0.30f)
            else -> borderAccent.copy(alpha = 0.28f)
        },
        animationSpec = switchColorSpec,
        label = "glass_switch_border_top"
    )
    val borderBottomColor by animateColorAsState(
        targetValue = when {
            !enabled -> borderAccent.copy(alpha = 0.08f)
            checked -> borderAccent.copy(alpha = 0.24f)
            else -> borderAccent.copy(alpha = 0.15f)
        },
        animationSpec = switchColorSpec,
        label = "glass_switch_border_bottom"
    )

    val thumbProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = LiquidGlassMotion.switchThumbSpec(perfProfile),
        label = "glass_switch_thumb_progress"
    )
    val density = LocalDensity.current
    val thumbOffTranslateXPx = remember(density) { with(density) { 4.dp.toPx() } }
    val thumbOnTranslateXPx = remember(density) { with(density) { 24.dp.toPx() } }

    val trackSheenBrush = remember(glassProps.isDark, glassProps.isTiefschwarz, checked, enabled) {
        val topAlpha = when {
            !enabled || glassProps.isTiefschwarz -> 0f
            checked -> if (glassProps.isDark) 0.12f else 0.22f
            glassProps.isDark -> 0.06f
            else -> 0.24f
        }
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .toggleable(
                value = checked,
                enabled = isInteractive,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = rememberGlassRippleIndication(isFilledAccent = checked),
                onValueChange = { next -> onCheckedChange?.invoke(next) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(CircleShape)
                .background(trackColor)
                .background(trackSheenBrush)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(listOf(borderTopColor, borderBottomColor)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Fixed 24.dp layout size; position and size morph run strictly on the GPU layer.
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val p = thumbProgressState.value
                        translationX = thumbOffTranslateXPx + (thumbOnTranslateXPx - thumbOffTranslateXPx) * p
                        val scale = 0.75f + 0.25f * p
                        scaleX = scale
                        scaleY = scale
                    }
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
                    .border(
                        width = 0.5.dp,
                        color = Color.White.copy(
                            alpha = when {
                                !enabled -> 0.12f
                                checked -> 0.36f
                                glassProps.isDark -> 0.28f
                                else -> 0.42f
                            }
                        ),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * Einheitliche Liquid-Glass Pill-Umrandung für Dialog-Titel,
 * identisch zur "GlassCalc"-Überschrift im Hamburger-Menü.
 */
@Composable
fun GlassHeaderTitlePill(
    text: String,
    modifier: Modifier = Modifier,
    glassProps: GlassThemeProperties = LocalGlassProperties.current,
    textColor: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = GlassDialogDefaults.UnifiedPillShape,
        color = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
        border = GlassDialogDefaults.hairlineBorderStroke(glassProps),
        modifier = modifier
            .wrapContentWidth()
            .defaultMinSize(minHeight = 36.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                letterSpacing = 0.2.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Einheitlicher Liquid-Glass Icon-Button mit kompakter 36.dp-Optik
 * und vollem 48.dp-Touch-Target für Barrierefreiheit.
 */
@Composable
fun GlassHeaderIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    glassProps: GlassThemeProperties = LocalGlassProperties.current,
    shape: Shape = GlassDialogDefaults.UnifiedPillShape,
    containerColor: Color = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
    borderStroke: BorderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
    iconTint: Color = MaterialTheme.colorScheme.primary,
    visualSize: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = rememberGlassRippleIndication(),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            shape = shape,
            customBgColor = containerColor,
            borderStroke = borderStroke,
            enableBorderGlow = false,
            modifier = Modifier
                .size(visualSize)
                .pressScale(interactionSource)
        ) {
            Box(
                modifier = Modifier
                    .width(visualSize)
                    .height(visualSize),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

