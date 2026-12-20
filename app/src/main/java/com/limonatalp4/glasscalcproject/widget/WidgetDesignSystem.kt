package com.limonatalp4.glasscalcproject.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.performance.PerformanceProfileState
import com.limonatalp4.glasscalcproject.ui.components.ButtonType
import com.limonatalp4.glasscalcproject.ui.components.resolveButtonVisualColors
import com.limonatalp4.glasscalcproject.ui.components.resolveDisplayVisualColors
import com.limonatalp4.glasscalcproject.ui.theme.calculateContrastContentColor
import com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme
import com.limonatalp4.glasscalcproject.ui.theme.resolveGlassColorScheme
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import kotlinx.coroutines.flow.first
import java.util.Locale

internal enum class WidgetButtonKind {
    NUMBER,
    OPERATOR,
    ACTION_CLEAR,
    EQUALS
}

internal enum class CurrencyKeyKind {
    DIGIT,
    ACTION,
    CONVERT_ACTION
}

internal enum class WidgetPillSurfaceType {
    NUMBER,
    ACCENT,
    PRIMARY_CTA
}

internal data class WidgetThemeStyle(
    val resolvedTheme: AppTheme,
    val colorProviders: ColorProviders?,
    val glassBackgroundResId: Int,
    val displayBackgroundResId: Int,
    val numberKeyGlassResId: Int,
    val numberKeyTintColor: ColorProvider?,
    val accentKeyTintColor: ColorProvider?,
    val keyBorderTintColor: ColorProvider?,
    val mutedExpressionColor: ColorProvider?,
    val isDark: Boolean,
    val isTiefschwarz: Boolean,
    val isMaterialYou: Boolean,
    val containerFillColor: ColorProvider,
    val containerTintOpaqueColor: ColorProvider,
    val containerBorderColor: ColorProvider,
    val containerBorderTintOpaqueColor: ColorProvider,
    val displayFillColor: ColorProvider,
    val displayTintOpaqueColor: ColorProvider,
    val displayBorderColor: ColorProvider,
    val displayBorderTintOpaqueColor: ColorProvider,
    val activeCardFillColor: ColorProvider,
    val activeCardTintOpaqueColor: ColorProvider,
    val activeCardBorderColor: ColorProvider,
    val activeCardBorderTintOpaqueColor: ColorProvider,
    val numberKeyFillColor: ColorProvider,
    val numberKeyTintOpaqueColor: ColorProvider,
    val numberKeyBorderColor: ColorProvider,
    val numberKeyBorderTintOpaqueColor: ColorProvider,
    val numberKeyTextColor: ColorProvider,
    val accentKeyFillColor: ColorProvider,
    val accentKeyTintOpaqueColor: ColorProvider,
    val accentKeyBorderColor: ColorProvider,
    val accentKeyBorderTintOpaqueColor: ColorProvider,
    val accentKeyTextColor: ColorProvider,
    val equalsKeyTintColor: ColorProvider,
    val equalsKeyTintOpaqueColor: ColorProvider,
    val equalsKeyBorderColor: ColorProvider,
    val equalsKeyBorderTintOpaqueColor: ColorProvider,
    val equalsKeyTextColor: ColorProvider,
    val activeBadgeColor: ColorProvider,
    val activeBadgeTintOpaqueColor: ColorProvider,
    val activeBadgeTextColor: ColorProvider,
    val inactiveBadgeColor: ColorProvider,
    val inactiveBadgeTintOpaqueColor: ColorProvider,
    val inactiveBadgeBorderTintOpaqueColor: ColorProvider,
    val inactiveBadgeTextColor: ColorProvider,
    val openAppPillFillColor: ColorProvider,
    val openAppPillTintOpaqueColor: ColorProvider,
    val openAppPillBorderColor: ColorProvider,
    val openAppPillBorderTintOpaqueColor: ColorProvider,
    val openAppIconColor: ColorProvider,
    val headerTextColor: ColorProvider,
    val inactiveAmountTextColor: ColorProvider,
    val primaryTextColor: ColorProvider,
    val errorTextColor: ColorProvider,
    val offlineTextColor: ColorProvider
)

private data class ResolvedSchemeColors(
    val containerFill: Color,
    val containerTintOpaque: Color,
    val containerBorder: Color,
    val containerBorderTintOpaque: Color,
    val displayFill: Color,
    val displayTintOpaque: Color,
    val displayBorder: Color,
    val displayBorderTintOpaque: Color,
    val activeCardFill: Color,
    val activeCardTintOpaque: Color,
    val activeCardBorder: Color,
    val activeCardBorderTintOpaque: Color,
    val numberFill: Color,
    val numberTintOpaque: Color,
    val numberBorder: Color,
    val numberBorderTintOpaque: Color,
    val numberText: Color,
    val accentFill: Color,
    val accentTintOpaque: Color,
    val accentBorder: Color,
    val accentBorderTintOpaque: Color,
    val accentText: Color,
    val equalsFill: Color,
    val equalsTintOpaque: Color,
    val equalsBorder: Color,
    val equalsBorderTintOpaque: Color,
    val equalsText: Color,
    val activeBadgeFill: Color,
    val activeBadgeTintOpaque: Color,
    val activeBadgeText: Color,
    val inactiveBadgeFill: Color,
    val inactiveBadgeTintOpaque: Color,
    val inactiveBadgeBorderTintOpaque: Color,
    val inactiveBadgeText: Color,
    val openAppPillFill: Color,
    val openAppPillTintOpaque: Color,
    val openAppPillBorder: Color,
    val openAppPillBorderTintOpaque: Color,
    val openAppIconColor: Color,
    val mutedText: Color,
    val headerText: Color,
    val inactiveAmountText: Color,
    val primaryText: Color,
    val errorText: Color,
    val offlineText: Color
)

private fun resolveWidgetBorderAccent(
    accentBase: Color,
    primaryColor: Color,
    isDark: Boolean
): Color = when {
    !isDark && accentBase.luminance() > 0.65f -> lerp(accentBase, Color.Black, 0.25f)
    isDark && accentBase.luminance() < 0.05f -> primaryColor
    else -> accentBase
}

private fun ensureMultiBgContrast(
    preferred: Color,
    backgrounds: List<Color>,
    lightFallback: Color,
    darkFallback: Color
): Color {
    val prefArgb = preferred.toArgb()
    if (backgrounds.all { ColorUtils.calculateContrast(prefArgb, it.toArgb()) >= 4.5 }) {
        return preferred
    }
    val lightArgb = lightFallback.toArgb()
    val darkArgb = darkFallback.toArgb()
    val lightMin = backgrounds.minOf { ColorUtils.calculateContrast(lightArgb, it.toArgb()) }
    val darkMin = backgrounds.minOf { ColorUtils.calculateContrast(darkArgb, it.toArgb()) }
    return if (darkMin > lightMin) darkFallback else lightFallback
}

private fun buildSchemeColors(
    scheme: ColorScheme,
    customAccentArgb: Int?,
    isDark: Boolean,
    isTiefschwarz: Boolean,
    isMaterialYou: Boolean
): ResolvedSchemeColors {
    val customAccentColor = if (!isMaterialYou && customAccentArgb != null) Color(customAccentArgb) else null
    val effectiveAccent = customAccentColor ?: scheme.primary
    val borderAccent = resolveWidgetBorderAccent(effectiveAccent, scheme.primary, isDark)
    val buttonAlpha = when {
        isMaterialYou -> if (isDark) 0.26f else 0.62f
        isTiefschwarz -> 0.14f
        isDark -> 0.14f
        else -> 0.62f
    }

    // Shell background aligns with GlassDialogDefaults.dialogShellBackgroundColor
    val containerBase = when {
        isTiefschwarz -> Color.Black
        isMaterialYou && isDark -> lerp(scheme.surface, scheme.surfaceVariant, 0.42f)
        isMaterialYou -> lerp(scheme.surface, scheme.primaryContainer, 0.18f)
        isDark -> lerp(Color(0xFF0A0E16), effectiveAccent, 0.07f)
        else -> lerp(Color(0xFFF6F8FC), effectiveAccent, 0.05f)
    }
    val containerFill = if (isTiefschwarz) Color.Black else containerBase.copy(alpha = 0.90f)
    val containerTintOpaque = containerBase.copy(alpha = 1f)
    val containerOpaqueRef = containerBase.copy(alpha = 1f)

    // Container border aligns with GlassDialogDefaults.dialogShellGlassBorder
    val containerBorderBase = if (isDark && !isTiefschwarz) {
        lerp(Color.White, borderAccent, 0.50f)
    } else {
        borderAccent
    }
    val containerBorder = containerBorderBase.copy(alpha = 0.24f)
    val containerBorderTintOpaque = containerBorderBase.copy(alpha = 1f)

    // Display surface aligns directly with GlassDisplay.resolveDisplayVisualColors
    val displayVisuals = resolveDisplayVisualColors(
        effectiveAccentColor = effectiveAccent,
        primaryColor = scheme.primary,
        surfaceVariantColor = scheme.surfaceVariant,
        screenBackgroundColor = containerOpaqueRef,
        buttonBackgroundAlpha = buttonAlpha,
        isDark = isDark,
        isTiefschwarz = isTiefschwarz,
        isMaterialYou = isMaterialYou
    )
    val displayMidColor = lerp(displayVisuals.topColor, displayVisuals.bottomColor, 0.5f)
    val displayFill = if (isTiefschwarz) Color.Black else displayMidColor
    val displayTintOpaque = when {
        isTiefschwarz -> Color.Black
        isDark -> lerp(scheme.surfaceVariant, effectiveAccent, 0.08f).copy(alpha = 1f)
        isMaterialYou -> lerp(lerp(scheme.surfaceVariant, Color.White, 0.38f), scheme.primary, 0.05f).copy(alpha = 1f)
        else -> lerp(Color.White, effectiveAccent, 0.05f).copy(alpha = 1f)
    }
    val displayEffectiveBg = if (isTiefschwarz) {
        Color.Black
    } else {
        displayVisuals.effectiveBackground
    }
    val displayBorderBase = if (isDark && !isTiefschwarz) {
        lerp(Color.White, borderAccent, 0.45f)
    } else {
        borderAccent
    }
    val displayBorder = displayBorderBase.copy(alpha = 0.24f)
    val displayBorderTintOpaque = displayBorderBase.copy(alpha = 1f)

    // Active currency card aligns with GlassDialogDefaults.pillOptionBackgroundColor(selected = true)
    val activeCardBase = when {
        isTiefschwarz -> lerp(Color(0xFF141821), effectiveAccent, 0.24f)
        isDark -> lerp(scheme.surfaceVariant, effectiveAccent, 0.24f)
        else -> lerp(Color.White, effectiveAccent, 0.14f)
    }
    val activeCardAlpha = if (isDark) 0.32f else 0.72f
    val activeCardFill = activeCardBase.copy(alpha = activeCardAlpha)
    val activeCardTintOpaque = activeCardBase.copy(alpha = 1f)
    val activeCardBorder = borderAccent.copy(alpha = 0.44f)
    val activeCardBorderTintOpaque = borderAccent.copy(alpha = 1f)

    // Number keys align directly with GlassCalculatorButton.resolveButtonVisualColors(NUMBER)
    val amoledOrDarkSurface = if (scheme.surfaceVariant.luminance() < 0.03f) {
        Color(0xFF3E424A)
    } else {
        scheme.surfaceVariant
    }
    val numberVisuals = resolveButtonVisualColors(
        type = ButtonType.NUMBER,
        customAccentColor = customAccentColor,
        primaryColor = scheme.primary,
        onPrimaryColor = scheme.onPrimary,
        primaryContainerColor = scheme.primaryContainer,
        onPrimaryContainerColor = scheme.onPrimaryContainer,
        tertiaryContainerColor = scheme.tertiaryContainer,
        onTertiaryContainerColor = scheme.onTertiaryContainer,
        surfaceVariantColor = amoledOrDarkSurface,
        screenBackgroundColor = containerOpaqueRef,
        buttonBackgroundAlpha = buttonAlpha,
        isTiefschwarz = isTiefschwarz,
        isDark = isDark
    )
    val numberBase = when {
        isDark -> lerp(amoledOrDarkSurface, effectiveAccent, 0.08f)
        else -> lerp(Color.White, effectiveAccent, 0.05f)
    }
    val numberFill = lerp(numberVisuals.topColor, numberVisuals.bottomColor, 0.5f)
    val numberTintOpaque = numberBase.copy(alpha = 1f)
    val numberEffectiveBg = numberFill.compositeOver(containerOpaqueRef)

    val numberBorderBase = if (isDark) {
        lerp(Color.White, borderAccent, 0.45f)
    } else {
        borderAccent
    }
    val numberBorder = numberBorderBase.copy(alpha = 0.22f)
    val numberBorderTintOpaque = numberBorderBase.copy(alpha = 1f)
    val numberText = calculateContrastContentColor(
        backgroundColor = numberEffectiveBg,
        lightColor = Color.White,
        darkColor = Color(0xFF0F172A),
        preferredOnColor = numberVisuals.contentColor
    )

    // Operator & Clear keys align with GlassCalculatorButton.resolveButtonVisualColors(OPERATOR)
    val operatorVisuals = resolveButtonVisualColors(
        type = ButtonType.OPERATOR,
        customAccentColor = customAccentColor,
        primaryColor = scheme.primary,
        onPrimaryColor = scheme.onPrimary,
        primaryContainerColor = scheme.primaryContainer,
        onPrimaryContainerColor = scheme.onPrimaryContainer,
        tertiaryContainerColor = scheme.tertiaryContainer,
        onTertiaryContainerColor = scheme.onTertiaryContainer,
        surfaceVariantColor = scheme.surfaceVariant,
        screenBackgroundColor = containerOpaqueRef,
        buttonBackgroundAlpha = buttonAlpha,
        isTiefschwarz = isTiefschwarz,
        isDark = isDark
    )
    val accentBase = if (isTiefschwarz) scheme.primaryContainer else scheme.primary
    val accentFill = lerp(operatorVisuals.topColor, operatorVisuals.bottomColor, 0.5f)
    val accentTintOpaque = accentBase.copy(alpha = 1f)
    val accentEffectiveBg = accentFill.compositeOver(containerOpaqueRef)
    val accentText = calculateContrastContentColor(
        backgroundColor = accentEffectiveBg,
        lightColor = if (isTiefschwarz) scheme.onPrimaryContainer else Color.White,
        darkColor = if (isTiefschwarz) scheme.onPrimary else Color(0xFF0A1220),
        preferredOnColor = operatorVisuals.contentColor
    )
    val accentBorderBase = if (isDark && !isTiefschwarz) {
        lerp(Color.White, borderAccent, 0.38f)
    } else {
        borderAccent
    }
    val accentBorder = accentBorderBase.copy(alpha = 0.28f)
    val accentBorderTintOpaque = accentBorderBase.copy(alpha = 1f)

    // Equals / Convert primary CTA pill aligns with GlassPrimaryActionPillButton
    val equalsBase = if (isTiefschwarz) {
        lerp(scheme.primaryContainer, effectiveAccent, 0.42f)
    } else {
        scheme.primary
    }
    val equalsAlpha = if (isTiefschwarz) 0.87f else 0.90f
    val equalsFill = equalsBase.copy(alpha = equalsAlpha)
    val equalsTintOpaque = equalsBase.copy(alpha = 1f)
    val equalsEffectiveBg = equalsFill.compositeOver(containerOpaqueRef)
    val equalsText = calculateContrastContentColor(
        backgroundColor = equalsEffectiveBg,
        lightColor = Color.White,
        darkColor = Color.Black,
        preferredOnColor = if (isTiefschwarz) scheme.onPrimaryContainer else scheme.onPrimary
    )
    val equalsBorderBase = if (isDark && !isTiefschwarz) {
        lerp(Color.White, borderAccent, 0.25f)
    } else {
        borderAccent
    }
    val equalsBorder = equalsBorderBase.copy(alpha = 0.42f)
    val equalsBorderTintOpaque = equalsBorderBase.copy(alpha = 1f)

    // Active currency badge shares CTA styling
    val activeBadgeFill = equalsFill
    val activeBadgeTintOpaque = equalsTintOpaque
    val activeBadgeText = equalsText

    // Inactive currency badge matches GlassDisplay.displayVisuals.pillBgColor so it stays crisp across all themes
    val inactiveBadgeBase = if (isDark) {
        lerp(amoledOrDarkSurface, effectiveAccent, 0.22f)
    } else {
        lerp(Color.White, effectiveAccent, 0.14f)
    }
    val inactiveBadgeAlpha = when {
        isTiefschwarz -> 0.22f
        isDark -> 0.32f
        else -> 0.62f
    }
    val inactiveBadgeFill = inactiveBadgeBase.copy(alpha = inactiveBadgeAlpha)
    val inactiveBadgeTintOpaque = inactiveBadgeBase.copy(alpha = 1f)
    val inactiveBadgeEffectiveBg = inactiveBadgeFill.compositeOver(displayEffectiveBg)
    val inactiveBadgeBorderTintOpaque = displayBorderBase.copy(alpha = 1f)
    val inactiveBadgeText = ensureMultiBgContrast(
        preferred = scheme.primary,
        backgrounds = listOf(inactiveBadgeEffectiveBg, numberEffectiveBg),
        lightFallback = Color.White,
        darkFallback = Color(0xFF0F172A)
    )

    // Open-App pill aligns with GlassDisplay status pill
    val openAppPillBase = inactiveBadgeBase
    val openAppPillFill = openAppPillBase.copy(alpha = if (isDark) 0.28f else 0.62f)
    val openAppPillTintOpaque = openAppPillBase.copy(alpha = 1f)
    val openAppPillBorder = displayBorderBase.copy(alpha = 0.32f)
    val openAppPillBorderTintOpaque = displayBorderBase.copy(alpha = 1f)
    val openAppEffectiveBg = openAppPillFill.compositeOver(displayEffectiveBg)
    val openAppIconColor = calculateContrastContentColor(
        backgroundColor = openAppEffectiveBg,
        lightColor = Color.White,
        darkColor = Color(0xFF0F172A),
        preferredOnColor = scheme.primary
    ).copy(alpha = 1f)

    // Display & header text hierarchy matches GlassDisplay (primary for result & expr, muted primary when empty)
    val primaryText = calculateContrastContentColor(
        backgroundColor = displayEffectiveBg,
        lightColor = Color.White,
        darkColor = Color(0xFF0F172A),
        preferredOnColor = scheme.primary
    )
    val headerText = calculateContrastContentColor(
        backgroundColor = containerOpaqueRef,
        lightColor = Color(0xFFE2E8F0),
        darkColor = Color(0xFF334155),
        preferredOnColor = scheme.onSurfaceVariant
    )
    val inactiveAmountText = calculateContrastContentColor(
        backgroundColor = displayEffectiveBg,
        lightColor = Color(0xFFE2E8F0),
        darkColor = Color(0xFF334155),
        preferredOnColor = scheme.onSurface.copy(alpha = 0.88f)
    )
    val mutedText = primaryText.copy(alpha = 0.48f)

    return ResolvedSchemeColors(
        containerFill = containerFill,
        containerTintOpaque = containerTintOpaque,
        containerBorder = containerBorder,
        containerBorderTintOpaque = containerBorderTintOpaque,
        displayFill = displayFill,
        displayTintOpaque = displayTintOpaque,
        displayBorder = displayBorder,
        displayBorderTintOpaque = displayBorderTintOpaque,
        activeCardFill = activeCardFill,
        activeCardTintOpaque = activeCardTintOpaque,
        activeCardBorder = activeCardBorder,
        activeCardBorderTintOpaque = activeCardBorderTintOpaque,
        numberFill = numberFill,
        numberTintOpaque = numberTintOpaque,
        numberBorder = numberBorder,
        numberBorderTintOpaque = numberBorderTintOpaque,
        numberText = numberText,
        accentFill = accentFill,
        accentTintOpaque = accentTintOpaque,
        accentBorder = accentBorder,
        accentBorderTintOpaque = accentBorderTintOpaque,
        accentText = accentText,
        equalsFill = equalsFill,
        equalsTintOpaque = equalsTintOpaque,
        equalsBorder = equalsBorder,
        equalsBorderTintOpaque = equalsBorderTintOpaque,
        equalsText = equalsText,
        activeBadgeFill = activeBadgeFill,
        activeBadgeTintOpaque = activeBadgeTintOpaque,
        activeBadgeText = activeBadgeText,
        inactiveBadgeFill = inactiveBadgeFill,
        inactiveBadgeTintOpaque = inactiveBadgeTintOpaque,
        inactiveBadgeBorderTintOpaque = inactiveBadgeBorderTintOpaque,
        inactiveBadgeText = inactiveBadgeText,
        openAppPillFill = openAppPillFill,
        openAppPillTintOpaque = openAppPillTintOpaque,
        openAppPillBorder = openAppPillBorder,
        openAppPillBorderTintOpaque = openAppPillBorderTintOpaque,
        openAppIconColor = openAppIconColor,
        mutedText = mutedText,
        headerText = headerText,
        inactiveAmountText = inactiveAmountText,
        primaryText = primaryText,
        errorText = scheme.error,
        offlineText = scheme.secondary
    )
}

private fun pairProvider(
    day: ResolvedSchemeColors,
    night: ResolvedSchemeColors,
    selector: (ResolvedSchemeColors) -> Color
): ColorProvider = ColorProvider(day = selector(day), night = selector(night))

private fun buildWidgetThemeStyle(
    resolvedTheme: AppTheme,
    colorProviders: ColorProviders?,
    glassBackgroundResId: Int,
    displayBackgroundResId: Int,
    numberKeyGlassResId: Int,
    day: ResolvedSchemeColors,
    night: ResolvedSchemeColors,
    dayScheme: ColorScheme,
    nightScheme: ColorScheme,
    isDark: Boolean,
    isTiefschwarz: Boolean,
    isMaterialYou: Boolean
): WidgetThemeStyle = WidgetThemeStyle(
    resolvedTheme = resolvedTheme,
    colorProviders = colorProviders,
    glassBackgroundResId = glassBackgroundResId,
    displayBackgroundResId = displayBackgroundResId,
    numberKeyGlassResId = numberKeyGlassResId,
    numberKeyTintColor = ColorProvider(
        day = dayScheme.surfaceVariant.copy(alpha = 1f),
        night = nightScheme.surfaceVariant.copy(alpha = 1f)
    ),
    accentKeyTintColor = ColorProvider(
        day = dayScheme.primary.copy(alpha = 1f),
        night = nightScheme.primary.copy(alpha = 1f)
    ),
    keyBorderTintColor = ColorProvider(
        day = dayScheme.primary.copy(alpha = 1f),
        night = nightScheme.primary.copy(alpha = 1f)
    ),
    mutedExpressionColor = pairProvider(day, night) { it.mutedText },
    isDark = isDark,
    isTiefschwarz = isTiefschwarz,
    isMaterialYou = isMaterialYou,
    containerFillColor = pairProvider(day, night) { it.containerFill },
    containerTintOpaqueColor = pairProvider(day, night) { it.containerTintOpaque },
    containerBorderColor = pairProvider(day, night) { it.containerBorder },
    containerBorderTintOpaqueColor = pairProvider(day, night) { it.containerBorderTintOpaque },
    displayFillColor = pairProvider(day, night) { it.displayFill },
    displayTintOpaqueColor = pairProvider(day, night) { it.displayTintOpaque },
    displayBorderColor = pairProvider(day, night) { it.displayBorder },
    displayBorderTintOpaqueColor = pairProvider(day, night) { it.displayBorderTintOpaque },
    activeCardFillColor = pairProvider(day, night) { it.activeCardFill },
    activeCardTintOpaqueColor = pairProvider(day, night) { it.activeCardTintOpaque },
    activeCardBorderColor = pairProvider(day, night) { it.activeCardBorder },
    activeCardBorderTintOpaqueColor = pairProvider(day, night) { it.activeCardBorderTintOpaque },
    numberKeyFillColor = pairProvider(day, night) { it.numberFill },
    numberKeyTintOpaqueColor = pairProvider(day, night) { it.numberTintOpaque },
    numberKeyBorderColor = pairProvider(day, night) { it.numberBorder },
    numberKeyBorderTintOpaqueColor = pairProvider(day, night) { it.numberBorderTintOpaque },
    numberKeyTextColor = pairProvider(day, night) { it.numberText },
    accentKeyFillColor = pairProvider(day, night) { it.accentFill },
    accentKeyTintOpaqueColor = pairProvider(day, night) { it.accentTintOpaque },
    accentKeyBorderColor = pairProvider(day, night) { it.accentBorder },
    accentKeyBorderTintOpaqueColor = pairProvider(day, night) { it.accentBorderTintOpaque },
    accentKeyTextColor = pairProvider(day, night) { it.accentText },
    equalsKeyTintColor = pairProvider(day, night) { it.equalsFill },
    equalsKeyTintOpaqueColor = pairProvider(day, night) { it.equalsTintOpaque },
    equalsKeyBorderColor = pairProvider(day, night) { it.equalsBorder },
    equalsKeyBorderTintOpaqueColor = pairProvider(day, night) { it.equalsBorderTintOpaque },
    equalsKeyTextColor = pairProvider(day, night) { it.equalsText },
    activeBadgeColor = pairProvider(day, night) { it.activeBadgeFill },
    activeBadgeTintOpaqueColor = pairProvider(day, night) { it.activeBadgeTintOpaque },
    activeBadgeTextColor = pairProvider(day, night) { it.activeBadgeText },
    inactiveBadgeColor = pairProvider(day, night) { it.inactiveBadgeFill },
    inactiveBadgeTintOpaqueColor = pairProvider(day, night) { it.inactiveBadgeTintOpaque },
    inactiveBadgeBorderTintOpaqueColor = pairProvider(day, night) { it.inactiveBadgeBorderTintOpaque },
    inactiveBadgeTextColor = pairProvider(day, night) { it.inactiveBadgeText },
    openAppPillFillColor = pairProvider(day, night) { it.openAppPillFill },
    openAppPillTintOpaqueColor = pairProvider(day, night) { it.openAppPillTintOpaque },
    openAppPillBorderColor = pairProvider(day, night) { it.openAppPillBorder },
    openAppPillBorderTintOpaqueColor = pairProvider(day, night) { it.openAppPillBorderTintOpaque },
    openAppIconColor = pairProvider(day, night) { it.openAppIconColor },
    headerTextColor = pairProvider(day, night) { it.headerText },
    inactiveAmountTextColor = pairProvider(day, night) { it.inactiveAmountText },
    primaryTextColor = pairProvider(day, night) { it.primaryText },
    errorTextColor = pairProvider(day, night) { it.errorText },
    offlineTextColor = pairProvider(day, night) { it.offlineText }
)

internal fun resolveGlassContainerBackgroundResId(
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState
): Int {
    if (CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)) {
        return when (themeStyle.resolvedTheme) {
            AppTheme.WHITE_MODE -> R.drawable.widget_currency_glass_bg_low_end_light
            AppTheme.DARK_MODE -> R.drawable.widget_glass_bg_amoled
            else -> R.drawable.widget_currency_glass_bg_low_end_dark
        }
    }
    return themeStyle.glassBackgroundResId
}

internal fun resolveCurrencyContainerBackgroundResId(
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState
): Int {
    if (CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)) {
        return when (themeStyle.resolvedTheme) {
            AppTheme.WHITE_MODE -> R.drawable.widget_currency_glass_bg_low_end_light
            AppTheme.DARK_MODE -> R.drawable.widget_glass_bg_amoled
            else -> R.drawable.widget_currency_glass_bg_low_end_dark
        }
    }
    return when (themeStyle.resolvedTheme) {
        AppTheme.STANDARD_DARK -> R.drawable.widget_currency_glass_bg_dark
        AppTheme.AUTOMATIC -> R.drawable.widget_currency_glass_bg
        AppTheme.MATERIAL_YOU,
        AppTheme.WHITE_MODE,
        AppTheme.DARK_MODE -> themeStyle.glassBackgroundResId
    }
}

internal fun resolveWidgetThemeStyle(
    context: Context,
    settings: WidgetAppSettings,
    powerSaveOverride: Boolean? = null,
    systemDarkOverride: Boolean? = null
): WidgetThemeStyle {
    val systemDark = systemDarkOverride ?: (
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        )
    val effectiveApi = if (settings.simulatedApiEnabled) {
        settings.simulatedApiLevel
    } else {
        Build.VERSION.SDK_INT
    }
    val selectedTheme = settings.savedTheme ?: if (effectiveApi >= 31) {
        AppTheme.MATERIAL_YOU
    } else {
        AppTheme.AUTOMATIC
    }
    val isPowerSave = powerSaveOverride ?: readPowerSaveMode(context)
    val resolvedTheme = resolveEffectiveTheme(
        selectedTheme = selectedTheme,
        systemDark = systemDark,
        isPowerSaveMode = isPowerSave,
        effectiveApiLevel = effectiveApi
    )

    if (resolvedTheme == AppTheme.MATERIAL_YOU && Build.VERSION.SDK_INT >= 31) {
        val lightScheme = resolveGlassColorScheme(
            context = context,
            resolvedTheme = AppTheme.MATERIAL_YOU,
            systemDark = false,
            customAccentColorArgb = null
        )
        val darkScheme = resolveGlassColorScheme(
            context = context,
            resolvedTheme = AppTheme.MATERIAL_YOU,
            systemDark = true,
            customAccentColorArgb = null
        )
        val dayResolved = buildSchemeColors(
            scheme = lightScheme,
            customAccentArgb = null,
            isDark = false,
            isTiefschwarz = false,
            isMaterialYou = true
        )
        val nightResolved = buildSchemeColors(
            scheme = darkScheme,
            customAccentArgb = null,
            isDark = true,
            isTiefschwarz = false,
            isMaterialYou = true
        )
        return WidgetThemeStyle(
            resolvedTheme = resolvedTheme,
            colorProviders = null,
            glassBackgroundResId = R.drawable.widget_glass_bg_material_you,
            displayBackgroundResId = R.drawable.widget_display_bg_material_you,
            numberKeyGlassResId = R.drawable.widget_key_pill_glass,
            numberKeyTintColor = null,
            accentKeyTintColor = null,
            keyBorderTintColor = null,
            mutedExpressionColor = pairProvider(dayResolved, nightResolved) { it.mutedText },
            isDark = systemDark,
            isTiefschwarz = false,
            isMaterialYou = true,
            containerFillColor = pairProvider(dayResolved, nightResolved) { it.containerFill },
            containerTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.containerTintOpaque },
            containerBorderColor = pairProvider(dayResolved, nightResolved) { it.containerBorder },
            containerBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.containerBorderTintOpaque },
            displayFillColor = pairProvider(dayResolved, nightResolved) { it.displayFill },
            displayTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.displayTintOpaque },
            displayBorderColor = pairProvider(dayResolved, nightResolved) { it.displayBorder },
            displayBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.displayBorderTintOpaque },
            activeCardFillColor = pairProvider(dayResolved, nightResolved) { it.activeCardFill },
            activeCardTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.activeCardTintOpaque },
            activeCardBorderColor = pairProvider(dayResolved, nightResolved) { it.activeCardBorder },
            activeCardBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.activeCardBorderTintOpaque },
            numberKeyFillColor = pairProvider(dayResolved, nightResolved) { it.numberFill },
            numberKeyTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.numberTintOpaque },
            numberKeyBorderColor = pairProvider(dayResolved, nightResolved) { it.numberBorder },
            numberKeyBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.numberBorderTintOpaque },
            numberKeyTextColor = pairProvider(dayResolved, nightResolved) { it.numberText },
            accentKeyFillColor = pairProvider(dayResolved, nightResolved) { it.accentFill },
            accentKeyTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.accentTintOpaque },
            accentKeyBorderColor = pairProvider(dayResolved, nightResolved) { it.accentBorder },
            accentKeyBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.accentBorderTintOpaque },
            accentKeyTextColor = pairProvider(dayResolved, nightResolved) { it.accentText },
            equalsKeyTintColor = pairProvider(dayResolved, nightResolved) { it.equalsFill },
            equalsKeyTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.equalsTintOpaque },
            equalsKeyBorderColor = pairProvider(dayResolved, nightResolved) { it.equalsBorder },
            equalsKeyBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.equalsBorderTintOpaque },
            equalsKeyTextColor = pairProvider(dayResolved, nightResolved) { it.equalsText },
            activeBadgeColor = pairProvider(dayResolved, nightResolved) { it.activeBadgeFill },
            activeBadgeTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.activeBadgeTintOpaque },
            activeBadgeTextColor = pairProvider(dayResolved, nightResolved) { it.activeBadgeText },
            inactiveBadgeColor = pairProvider(dayResolved, nightResolved) { it.inactiveBadgeFill },
            inactiveBadgeTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.inactiveBadgeTintOpaque },
            inactiveBadgeBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.inactiveBadgeBorderTintOpaque },
            inactiveBadgeTextColor = pairProvider(dayResolved, nightResolved) { it.inactiveBadgeText },
            openAppPillFillColor = pairProvider(dayResolved, nightResolved) { it.openAppPillFill },
            openAppPillTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.openAppPillTintOpaque },
            openAppPillBorderColor = pairProvider(dayResolved, nightResolved) { it.openAppPillBorder },
            openAppPillBorderTintOpaqueColor = pairProvider(dayResolved, nightResolved) { it.openAppPillBorderTintOpaque },
            openAppIconColor = pairProvider(dayResolved, nightResolved) { it.openAppIconColor },
            headerTextColor = pairProvider(dayResolved, nightResolved) { it.headerText },
            inactiveAmountTextColor = pairProvider(dayResolved, nightResolved) { it.inactiveAmountText },
            primaryTextColor = pairProvider(dayResolved, nightResolved) { it.primaryText },
            errorTextColor = pairProvider(dayResolved, nightResolved) { it.errorText },
            offlineTextColor = pairProvider(dayResolved, nightResolved) { it.offlineText }
        )
    }

    return when (resolvedTheme) {
        AppTheme.AUTOMATIC -> {
            val lightScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.WHITE_MODE,
                systemDark = false,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val darkScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.STANDARD_DARK,
                systemDark = true,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val dayResolved = buildSchemeColors(
                scheme = lightScheme,
                customAccentArgb = settings.customAccentColorArgb,
                isDark = false,
                isTiefschwarz = false,
                isMaterialYou = false
            )
            val nightResolved = buildSchemeColors(
                scheme = darkScheme,
                customAccentArgb = settings.customAccentColorArgb,
                isDark = true,
                isTiefschwarz = false,
                isMaterialYou = false
            )
            buildWidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = lightScheme, dark = darkScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg,
                displayBackgroundResId = R.drawable.widget_display_bg,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass,
                day = dayResolved,
                night = nightResolved,
                dayScheme = lightScheme,
                nightScheme = darkScheme,
                isDark = systemDark,
                isTiefschwarz = false,
                isMaterialYou = false
            )
        }
        AppTheme.WHITE_MODE -> {
            val lightScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.WHITE_MODE,
                systemDark = false,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val resolved = buildSchemeColors(
                scheme = lightScheme,
                customAccentArgb = settings.customAccentColorArgb,
                isDark = false,
                isTiefschwarz = false,
                isMaterialYou = false
            )
            buildWidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = lightScheme, dark = lightScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg_light,
                displayBackgroundResId = R.drawable.widget_display_bg_light,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass_light,
                day = resolved,
                night = resolved,
                dayScheme = lightScheme,
                nightScheme = lightScheme,
                isDark = false,
                isTiefschwarz = false,
                isMaterialYou = false
            )
        }
        AppTheme.STANDARD_DARK -> {
            val darkScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.STANDARD_DARK,
                systemDark = true,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val resolved = buildSchemeColors(
                scheme = darkScheme,
                customAccentArgb = settings.customAccentColorArgb,
                isDark = true,
                isTiefschwarz = false,
                isMaterialYou = false
            )
            buildWidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = darkScheme, dark = darkScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg_dark,
                displayBackgroundResId = R.drawable.widget_display_bg_dark,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass_dark,
                day = resolved,
                night = resolved,
                dayScheme = darkScheme,
                nightScheme = darkScheme,
                isDark = true,
                isTiefschwarz = false,
                isMaterialYou = false
            )
        }
        AppTheme.DARK_MODE -> {
            val amoledScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.DARK_MODE,
                systemDark = true,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val resolved = buildSchemeColors(
                scheme = amoledScheme,
                customAccentArgb = settings.customAccentColorArgb,
                isDark = true,
                isTiefschwarz = true,
                isMaterialYou = false
            )
            buildWidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = amoledScheme, dark = amoledScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg_amoled,
                displayBackgroundResId = R.drawable.widget_display_bg_amoled,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass_dark,
                day = resolved,
                night = resolved,
                dayScheme = amoledScheme,
                nightScheme = amoledScheme,
                isDark = true,
                isTiefschwarz = true,
                isMaterialYou = false
            )
        }
        AppTheme.MATERIAL_YOU -> {
            val fallbackScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.MATERIAL_YOU,
                systemDark = systemDark,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val resolved = buildSchemeColors(
                scheme = fallbackScheme,
                customAccentArgb = settings.customAccentColorArgb,
                isDark = systemDark,
                isTiefschwarz = false,
                isMaterialYou = false
            )
            buildWidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = fallbackScheme, dark = fallbackScheme),
                glassBackgroundResId = if (systemDark) R.drawable.widget_glass_bg_dark else R.drawable.widget_glass_bg_light,
                displayBackgroundResId = if (systemDark) R.drawable.widget_display_bg_dark else R.drawable.widget_display_bg_light,
                numberKeyGlassResId = if (systemDark) R.drawable.widget_key_pill_glass_dark else R.drawable.widget_key_pill_glass_light,
                day = resolved,
                night = resolved,
                dayScheme = fallbackScheme,
                nightScheme = fallbackScheme,
                isDark = systemDark,
                isTiefschwarz = false,
                isMaterialYou = false
            )
        }
    }
}

@Composable
internal fun WidgetGlassContainer(
    cornerRadius: Dp,
    paddingHorizontal: Dp,
    paddingVertical: Dp,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    content: @Composable () -> Unit
) {
    val simplifyGlass = CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)
    val fillResId = if (themeStyle.isTiefschwarz) {
        R.drawable.widget_glass_container_fill_solid
    } else {
        R.drawable.widget_glass_container_fill
    }
    val sheenResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_container_sheen_dark
    } else {
        R.drawable.widget_glass_container_sheen_light
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(cornerRadius)
            .background(
                imageProvider = ImageProvider(fillResId),
                colorFilter = ColorFilter.tint(themeStyle.containerTintOpaqueColor)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!themeStyle.isTiefschwarz && !simplifyGlass) {
            Image(
                provider = ImageProvider(sheenResId),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize()
            )
        }
        Image(
            provider = ImageProvider(R.drawable.widget_glass_container_border),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(themeStyle.containerBorderTintOpaqueColor),
            modifier = GlanceModifier.fillMaxSize()
        )
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = paddingHorizontal, vertical = paddingVertical),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
internal fun WidgetGlassSurfaceCard(
    modifier: GlanceModifier,
    cornerRadius: Dp,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    isActive: Boolean = false,
    paddingHorizontal: Dp = 0.dp,
    paddingVertical: Dp = 0.dp,
    action: Action? = null,
    contentDescriptionText: String? = null,
    content: @Composable () -> Unit
) {
    val simplifyGlass = CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)
    val fillResId = when {
        isActive && themeStyle.isDark -> R.drawable.widget_glass_card_fill_active
        isActive -> R.drawable.widget_glass_card_fill_light
        themeStyle.isTiefschwarz -> R.drawable.widget_glass_card_fill_solid
        themeStyle.isDark -> R.drawable.widget_glass_card_fill
        else -> R.drawable.widget_glass_card_fill_light
    }
    val fillTint = if (isActive) {
        themeStyle.activeCardTintOpaqueColor
    } else {
        themeStyle.displayTintOpaqueColor
    }
    val borderResId = if (isActive) {
        R.drawable.widget_glass_card_border_active
    } else {
        R.drawable.widget_glass_card_border
    }
    val borderTint = if (isActive) {
        themeStyle.activeCardBorderTintOpaqueColor
    } else {
        themeStyle.displayBorderTintOpaqueColor
    }
    val sheenResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_card_sheen_dark
    } else {
        R.drawable.widget_glass_card_sheen_light
    }

    val boxModifier = modifier
        .cornerRadius(cornerRadius)
        .background(
            imageProvider = ImageProvider(fillResId),
            colorFilter = ColorFilter.tint(fillTint)
        )
        .let { mod ->
            if (!contentDescriptionText.isNullOrBlank()) {
                mod.semantics { contentDescription = contentDescriptionText }
            } else {
                mod
            }
        }
        .let { mod ->
            if (action != null) mod.clickable(action) else mod
        }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        if (!themeStyle.isTiefschwarz && !simplifyGlass) {
            Image(
                provider = ImageProvider(sheenResId),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize()
            )
        }
        Image(
            provider = ImageProvider(borderResId),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(borderTint),
            modifier = GlanceModifier.fillMaxSize()
        )
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = paddingHorizontal, vertical = paddingVertical),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
internal fun WidgetOpenAppPill(
    context: Context,
    badgeSize: Dp,
    iconSize: Dp,
    themeStyle: WidgetThemeStyle,
    action: Action? = null
) {
    val pillFillResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_pill_fill
    } else {
        R.drawable.widget_glass_pill_fill_light
    }
    val baseModifier = GlanceModifier
        .size(badgeSize)
        .cornerRadius(badgeSize / 2)
        .background(
            imageProvider = ImageProvider(pillFillResId),
            colorFilter = ColorFilter.tint(themeStyle.openAppPillTintOpaqueColor)
        )
    val effectiveModifier = if (action != null) baseModifier.clickable(action) else baseModifier

    Box(
        modifier = effectiveModifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_glass_pill_border),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(themeStyle.openAppPillBorderTintOpaqueColor),
            modifier = GlanceModifier.fillMaxSize()
        )
        Image(
            provider = ImageProvider(R.drawable.ic_widget_open_app),
            contentDescription = resolveWidgetString(context, R.string.widget_open_app_desc),
            colorFilter = ColorFilter.tint(themeStyle.openAppIconColor),
            modifier = GlanceModifier.size(iconSize)
        )
    }
}

@Composable
internal fun WidgetStatusBadgePill(
    text: String,
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    fontSize: TextUnit,
    isActive: Boolean,
    themeStyle: WidgetThemeStyle,
    action: Action? = null,
    contentDescriptionText: String? = null
) {
    val fillResId = when {
        isActive && themeStyle.isTiefschwarz -> R.drawable.widget_glass_pill_fill_accent
        isActive -> R.drawable.widget_glass_pill_fill_solid
        themeStyle.isDark -> R.drawable.widget_glass_pill_fill
        else -> R.drawable.widget_glass_pill_fill_light
    }
    val borderResId = if (isActive) {
        R.drawable.widget_glass_pill_border_active
    } else {
        R.drawable.widget_glass_pill_border
    }
    val fillTint = if (isActive) {
        themeStyle.activeBadgeTintOpaqueColor
    } else {
        themeStyle.inactiveBadgeTintOpaqueColor
    }
    val borderTint = if (isActive) {
        themeStyle.equalsKeyBorderTintOpaqueColor
    } else {
        themeStyle.inactiveBadgeBorderTintOpaqueColor
    }
    val textColor = if (isActive) themeStyle.activeBadgeTextColor else themeStyle.inactiveBadgeTextColor

    val baseModifier = GlanceModifier
        .width(width)
        .height(height)
        .cornerRadius(cornerRadius)
        .background(
            imageProvider = ImageProvider(fillResId),
            colorFilter = ColorFilter.tint(fillTint)
        )
        .let { mod ->
            if (!contentDescriptionText.isNullOrBlank()) {
                mod.semantics { contentDescription = contentDescriptionText }
            } else {
                mod
            }
        }
        .let { mod ->
            if (action != null) mod.clickable(action) else mod
        }

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(borderResId),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(borderTint),
            modifier = GlanceModifier.fillMaxSize()
        )
        Text(
            text = text,
            style = TextStyle(
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

@Composable
internal fun WidgetGlassKeyButton(
    modifier: GlanceModifier,
    cornerRadius: Dp,
    surfaceType: WidgetPillSurfaceType,
    fillTintOpaqueColor: ColorProvider,
    borderTintOpaqueColor: ColorProvider,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    action: Action,
    contentDescriptionText: String? = null,
    content: @Composable () -> Unit
) {
    val simplifyGlass = CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)
    val fillResId = when (surfaceType) {
        WidgetPillSurfaceType.PRIMARY_CTA -> if (themeStyle.isTiefschwarz) {
            R.drawable.widget_glass_pill_fill_accent
        } else {
            R.drawable.widget_glass_pill_fill_solid
        }
        WidgetPillSurfaceType.ACCENT -> if (themeStyle.isTiefschwarz) {
            R.drawable.widget_glass_pill_fill_amoled_accent
        } else {
            R.drawable.widget_glass_pill_fill_accent
        }
        WidgetPillSurfaceType.NUMBER -> if (themeStyle.isDark) {
            R.drawable.widget_glass_pill_fill
        } else {
            R.drawable.widget_glass_pill_fill_light
        }
    }
    val borderResId = if (surfaceType == WidgetPillSurfaceType.PRIMARY_CTA) {
        R.drawable.widget_glass_pill_border_active
    } else {
        R.drawable.widget_glass_pill_border
    }
    val sheenResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_pill_sheen_dark
    } else {
        R.drawable.widget_glass_pill_sheen_light
    }

    val boxModifier = modifier
        .cornerRadius(cornerRadius)
        .background(
            imageProvider = ImageProvider(fillResId),
            colorFilter = ColorFilter.tint(fillTintOpaqueColor)
        )
        .let { mod ->
            if (!contentDescriptionText.isNullOrBlank()) {
                mod.semantics { contentDescription = contentDescriptionText }
            } else {
                mod
            }
        }
        .clickable(action)

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        if (!themeStyle.isTiefschwarz && !simplifyGlass) {
            Image(
                provider = ImageProvider(sheenResId),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize()
            )
        }
        Image(
            provider = ImageProvider(borderResId),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(borderTintOpaqueColor),
            modifier = GlanceModifier.fillMaxSize()
        )
        content()
    }
}

internal fun createLocalizedWidgetContext(context: Context, languageTag: String): Context {
    val effectiveTag = CalculatorViewModel.resolveEffectiveLanguageTag(languageTag)
    val locale = Locale.forLanguageTag(effectiveTag)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return runCatching { context.createConfigurationContext(config) }.getOrDefault(context)
}

internal fun resolveWidgetString(
    context: Context,
    @StringRes resId: Int,
    vararg formatArgs: Any
): String {
    val resolved = runCatching {
        if (formatArgs.isEmpty()) context.getString(resId) else context.getString(resId, *formatArgs)
    }.getOrNull()
    if (!resolved.isNullOrBlank()) {
        return resolved
    }
    val appContext = context.applicationContext ?: context
    val englishContext = createLocalizedWidgetContext(appContext, CalculatorViewModel.FALLBACK_LANGUAGE_TAG)
    return runCatching {
        if (formatArgs.isEmpty()) englishContext.getString(resId) else englishContext.getString(resId, *formatArgs)
    }.getOrDefault("")
}

internal fun readPowerSaveMode(context: Context): Boolean {
    val powerManager = runCatching {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }.getOrNull()
    if (powerManager != null) {
        return runCatching { powerManager.isPowerSaveMode }.getOrDefault(false)
    }
    return runCatching {
        Settings.Global.getInt(context.contentResolver, "low_power", 0) == 1
    }.getOrDefault(false)
}

internal suspend fun resolveWidgetActionSettings(context: Context): WidgetAppSettings {
    val appContext = context.applicationContext ?: context
    return runCatching {
        GlassCalcPreferences(appContext).widgetAppSettingsFlow.first()
    }.getOrDefault(WidgetAppSettings())
}
