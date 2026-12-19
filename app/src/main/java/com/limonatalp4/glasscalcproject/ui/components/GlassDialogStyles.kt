package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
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
        selected: Boolean,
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

    val cardBg by animateColorAsState(
        targetValue = GlassDialogDefaults.pillOptionBackgroundColor(selected),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "${animationLabel}_bg"
    )

    val cardBorder by animateColorAsState(
        targetValue = GlassDialogDefaults.pillOptionBorderColor(selected, glassProps),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "${animationLabel}_border"
    )

    val textColor by animateColorAsState(
        targetValue = GlassDialogDefaults.pillOptionTextColor(selected, enabled),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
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
    val icon: ImageVector,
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

    val tabScrollState = rememberScrollState()
    val density = LocalDensity.current
    val tabWidths = remember { mutableStateMapOf<Int, Dp>() }
    val tabHeights = remember { mutableStateMapOf<Int, Dp>() }
    var viewportWidthPx by remember { mutableIntStateOf(0) }

    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val resolvedTabHeight = (tabHeights.values.maxOrNull() ?: minTabHeight).coerceAtLeast(minTabHeight)

    val targetPosition = remember(safeSelectedIndex, tabWidths.toMap(), tabSpacing) {
        var pos = 0.dp
        for (i in 0 until safeSelectedIndex) {
            pos += (tabWidths[i] ?: 0.dp) + tabSpacing
        }
        pos
    }
    val targetWidth = tabWidths[safeSelectedIndex] ?: 0.dp

    val indicatorOffset by animateDpAsState(
        targetValue = targetPosition,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "${animationLabelPrefix}_indicator_offset"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "${animationLabelPrefix}_indicator_width"
    )
    val activePillBgColor by animateColorAsState(
        targetValue = activeIndicatorColor,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "${animationLabelPrefix}_active_pill_bg"
    )

    LaunchedEffect(items.size) {
        tabWidths.keys.filter { it >= items.size }.forEach { tabWidths.remove(it) }
        tabHeights.keys.filter { it >= items.size }.forEach { tabHeights.remove(it) }
    }

    LaunchedEffect(
        safeSelectedIndex,
        targetPosition,
        targetWidth,
        viewportWidthPx,
        tabScrollState.maxValue
    ) {
        val maxScrollPx = tabScrollState.maxValue
        val effectiveViewportPx = if (viewportWidthPx > 0) viewportWidthPx else tabScrollState.viewportSize
        if (targetWidth <= 0.dp || effectiveViewportPx <= 0 || maxScrollPx == Int.MAX_VALUE) {
            return@LaunchedEffect
        }
        val tabCenterPx = with(density) { targetPosition.toPx() + targetWidth.toPx() / 2f }
        val centeredScrollPx = (tabCenterPx - effectiveViewportPx / 2f)
            .roundToInt()
            .coerceIn(0, maxScrollPx)
        if (tabScrollState.value != centeredScrollPx) {
            tabScrollState.animateScrollTo(centeredScrollPx)
        }
    }

    val widthModifier = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth()
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)

    val pillBarBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
    val activeIndicatorBorder = GlassDialogDefaults.activeGlassBorderStroke(glassProps)

    Box(
        modifier = modifier
            .then(widthModifier)
            .clip(GlassDialogDefaults.PillShape)
            .background(GlassDialogDefaults.pillBarBackgroundColor(isTiefschwarz))
            .border(
                border = pillBarBorder,
                shape = GlassDialogDefaults.PillShape
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = widthModifier
                .onSizeChanged { size ->
                    viewportWidthPx = size.width
                }
                .horizontalScroll(tabScrollState)
        ) {
            if (targetWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(indicatorWidth)
                        .height(resolvedTabHeight)
                        .clip(GlassDialogDefaults.PillShape)
                        .background(activePillBgColor)
                        .border(
                            border = activeIndicatorBorder,
                            shape = GlassDialogDefaults.PillShape
                        )
                )
            }

            Row(
                modifier = Modifier.wrapContentWidth(),
                horizontalArrangement = Arrangement.spacedBy(tabSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = safeSelectedIndex == index
                    val tabInteractionSource = remember(index, item.testTag) { MutableInteractionSource() }
                    val tabTint by animateColorAsState(
                        targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "${animationLabelPrefix}_${index}_tint"
                    )

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = resolvedTabHeight)
                            .onSizeChanged { size ->
                                tabWidths[index] = with(density) { size.width.toDp() }
                            }
                            .pressScale(tabInteractionSource)
                            .clip(GlassDialogDefaults.PillShape)
                            .clickable(
                                interactionSource = tabInteractionSource,
                                indication = rememberGlassRippleIndication(),
                                role = Role.Tab,
                                onClick = { currentOnSelectIndex(index) }
                            )
                            .padding(tabPadding)
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.onSizeChanged { contentSize ->
                                val contentHeight = with(density) { contentSize.height.toDp() }
                                val verticalPad = tabPadding.calculateTopPadding() + tabPadding.calculateBottomPadding()
                                tabHeights[index] = (contentHeight + verticalPad).coerceAtLeast(minTabHeight)
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = tabTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.label,
                                fontSize = labelFontSize,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
    val trackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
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
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "glass_switch_thumb"
    )

    val borderTopColor by animateColorAsState(
        targetValue = when {
            !enabled -> borderAccent.copy(alpha = 0.14f)
            checked -> lerp(Color.White, borderAccent, 0.35f).copy(alpha = 0.44f)
            glassProps.isDark -> lerp(Color.White, borderAccent, 0.45f).copy(alpha = 0.30f)
            else -> borderAccent.copy(alpha = 0.28f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "glass_switch_border_top"
    )
    val borderBottomColor by animateColorAsState(
        targetValue = when {
            !enabled -> borderAccent.copy(alpha = 0.08f)
            checked -> borderAccent.copy(alpha = 0.24f)
            else -> borderAccent.copy(alpha = 0.15f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "glass_switch_border_bottom"
    )

    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glass_switch_thumb_size"
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) 24.dp else 7.dp,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glass_switch_thumb_offset"
    )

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
                indication = null,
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
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX.roundToPx(), 0) }
                    .size(thumbSize)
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
