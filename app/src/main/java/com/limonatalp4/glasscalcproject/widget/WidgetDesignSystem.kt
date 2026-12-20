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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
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
    val containerBorderColor: ColorProvider,
    val displayFillColor: ColorProvider,
    val displayBorderColor: ColorProvider,
    val activeCardFillColor: ColorProvider,
    val activeCardBorderColor: ColorProvider,
    val numberKeyFillColor: ColorProvider,
    val numberKeyBorderColor: ColorProvider,
    val numberKeyTextColor: ColorProvider,
    val accentKeyFillColor: ColorProvider,
    val accentKeyBorderColor: ColorProvider,
    val accentKeyTextColor: ColorProvider,
    val equalsKeyTintColor: ColorProvider,
    val equalsKeyBorderColor: ColorProvider,
    val equalsKeyTextColor: ColorProvider,
    val activeBadgeColor: ColorProvider,
    val activeBadgeTextColor: ColorProvider,
    val inactiveBadgeColor: ColorProvider,
    val inactiveBadgeTextColor: ColorProvider,
    val openAppPillFillColor: ColorProvider,
    val openAppPillBorderColor: ColorProvider,
    val headerTextColor: ColorProvider,
    val primaryTextColor: ColorProvider,
    val errorTextColor: ColorProvider,
    val offlineTextColor: ColorProvider
)

private data class ResolvedSchemeColors(
    val containerFill: Color,
    val containerBorder: Color,
    val displayFill: Color,
    val displayBorder: Color,
    val activeCardFill: Color,
    val activeCardBorder: Color,
    val numberFill: Color,
    val numberBorder: Color,
    val numberText: Color,
    val accentFill: Color,
    val accentBorder: Color,
    val accentText: Color,
    val equalsFill: Color,
    val equalsBorder: Color,
    val equalsText: Color,
    val activeBadgeFill: Color,
    val activeBadgeText: Color,
    val inactiveBadgeFill: Color,
    val inactiveBadgeText: Color,
    val openAppPillFill: Color,
    val openAppPillBorder: Color,
    val mutedText: Color,
    val headerText: Color,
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
        isMaterialYou -> if (isDark) 0.35f else 0.65f
        isTiefschwarz -> 0.13f
        isDark -> 0.12f
        else -> 0.65f
    }

    val containerFill = when {
        isTiefschwarz -> Color.Black
        isMaterialYou && isDark -> lerp(scheme.surface, scheme.surfaceVariant, 0.42f).copy(alpha = 0.91f)
        isMaterialYou -> lerp(scheme.surface, scheme.primaryContainer, 0.20f).copy(alpha = 0.92f)
        isDark -> lerp(Color(0xFF141820), effectiveAccent, 0.07f).copy(alpha = 0.90f)
        else -> lerp(Color(0xFFF4F7FD), effectiveAccent, 0.05f).copy(alpha = 0.92f)
    }
    val containerBorder = if (isTiefschwarz) {
        borderAccent.copy(alpha = 0.28f)
    } else if (isDark) {
        lerp(Color.White, borderAccent, 0.45f).copy(alpha = 0.26f)
    } else {
        borderAccent.copy(alpha = 0.24f)
    }

    val displayVisuals = resolveDisplayVisualColors(
        effectiveAccentColor = effectiveAccent,
        primaryColor = scheme.primary,
        surfaceVariantColor = scheme.surfaceVariant,
        screenBackgroundColor = scheme.background,
        buttonBackgroundAlpha = buttonAlpha,
        isDark = isDark,
        isTiefschwarz = isTiefschwarz,
        isMaterialYou = isMaterialYou
    )
    val displayFill = when {
        isTiefschwarz -> Color.Black
        isDark -> lerp(displayVisuals.topColor, displayVisuals.bottomColor, 0.5f).copy(alpha = 0.44f)
        else -> lerp(displayVisuals.topColor, displayVisuals.bottomColor, 0.5f).copy(alpha = 0.72f)
    }
    val displayBorder = displayVisuals.borderTopColor

    val activeCardFill = when {
        isTiefschwarz -> lerp(Color.Black, effectiveAccent, 0.12f)
        isDark -> lerp(scheme.surfaceVariant, effectiveAccent, 0.18f).copy(alpha = 0.54f)
        else -> lerp(Color.White, effectiveAccent, 0.14f).copy(alpha = 0.82f)
    }
    val activeCardBorder = borderAccent.copy(alpha = if (isTiefschwarz) 0.52f else 0.48f)

    val numberVisuals = resolveButtonVisualColors(
        type = ButtonType.NUMBER,
        customAccentColor = customAccentColor,
        primaryColor = scheme.primary,
        onPrimaryColor = scheme.onPrimary,
        primaryContainerColor = scheme.primaryContainer,
        onPrimaryContainerColor = scheme.onPrimaryContainer,
        tertiaryContainerColor = scheme.tertiaryContainer,
        onTertiaryContainerColor = scheme.onTertiaryContainer,
        surfaceVariantColor = scheme.surfaceVariant,
        screenBackgroundColor = containerFill.copy(alpha = 1f),
        buttonBackgroundAlpha = buttonAlpha,
        isTiefschwarz = isTiefschwarz,
        isDark = isDark
    )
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
        screenBackgroundColor = containerFill.copy(alpha = 1f),
        buttonBackgroundAlpha = buttonAlpha,
        isTiefschwarz = isTiefschwarz,
        isDark = isDark
    )

    val numberFill = when {
        isTiefschwarz -> {
            val amoledBase = if (scheme.surfaceVariant.luminance() < 0.02f) {
                Color(0xFF3E424A)
            } else {
                scheme.surfaceVariant
            }
            lerp(amoledBase, effectiveAccent, 0.08f).copy(alpha = 0.28f)
        }
        isDark -> lerp(numberVisuals.topColor, numberVisuals.bottomColor, 0.5f).copy(alpha = 0.34f)
        else -> lerp(numberVisuals.topColor, numberVisuals.bottomColor, 0.5f).copy(alpha = 0.72f)
    }
    val numberBorder = if (isTiefschwarz) {
        borderAccent.copy(alpha = 0.24f)
    } else if (isDark) {
        lerp(Color.White, borderAccent, 0.45f).copy(alpha = 0.24f)
    } else {
        borderAccent.copy(alpha = 0.24f)
    }

    val accentFill = when {
        isTiefschwarz -> scheme.primaryContainer.copy(alpha = 0.62f)
        isDark -> scheme.primary.copy(alpha = 0.84f)
        else -> scheme.primary.copy(alpha = 0.88f)
    }
    val accentEffectiveBg = accentFill.compositeOver(containerFill.copy(alpha = 1f))
    val accentText = if (isTiefschwarz) {
        calculateContrastContentColor(
            backgroundColor = accentEffectiveBg,
            lightColor = scheme.onPrimaryContainer,
            darkColor = scheme.onPrimary,
            preferredOnColor = scheme.onPrimaryContainer
        )
    } else {
        operatorVisuals.contentColor
    }
    val accentBorder = if (isTiefschwarz) {
        borderAccent.copy(alpha = 0.38f)
    } else if (isDark) {
        lerp(Color.White, borderAccent, 0.38f).copy(alpha = 0.38f)
    } else {
        borderAccent.copy(alpha = 0.34f)
    }

    val equalsFill = when {
        isTiefschwarz -> lerp(scheme.primaryContainer, effectiveAccent, 0.32f).copy(alpha = 0.80f)
        else -> scheme.primary.copy(alpha = 0.96f)
    }
    val equalsEffectiveBg = equalsFill.compositeOver(containerFill.copy(alpha = 1f))
    val equalsText = if (isTiefschwarz) {
        calculateContrastContentColor(
            backgroundColor = equalsEffectiveBg,
            lightColor = Color.White,
            darkColor = Color.Black,
            preferredOnColor = scheme.onPrimaryContainer
        )
    } else {
        calculateContrastContentColor(
            backgroundColor = equalsEffectiveBg,
            lightColor = Color.White,
            darkColor = Color.Black,
            preferredOnColor = scheme.onPrimary
        )
    }
    val equalsBorder = if (isTiefschwarz) {
        borderAccent.copy(alpha = 0.52f)
    } else if (isDark) {
        lerp(Color.White, borderAccent, 0.28f).copy(alpha = 0.48f)
    } else {
        borderAccent.copy(alpha = 0.46f)
    }

    val activeBadgeFill = if (isTiefschwarz) equalsFill else scheme.primary
    val activeBadgeText = if (isTiefschwarz) equalsText else scheme.onPrimary
    val inactiveBadgeFill = numberFill
    val inactiveBadgeText = scheme.primary

    return ResolvedSchemeColors(
        containerFill = containerFill,
        containerBorder = containerBorder,
        displayFill = displayFill,
        displayBorder = displayBorder,
        activeCardFill = activeCardFill,
        activeCardBorder = activeCardBorder,
        numberFill = numberFill,
        numberBorder = numberBorder,
        numberText = scheme.primary,
        accentFill = accentFill,
        accentBorder = accentBorder,
        accentText = accentText,
        equalsFill = equalsFill,
        equalsBorder = equalsBorder,
        equalsText = equalsText,
        activeBadgeFill = activeBadgeFill,
        activeBadgeText = activeBadgeText,
        inactiveBadgeFill = inactiveBadgeFill,
        inactiveBadgeText = inactiveBadgeText,
        openAppPillFill = displayVisuals.pillBgColor,
        openAppPillBorder = displayVisuals.pillBorderColor,
        mutedText = scheme.onSurfaceVariant.copy(alpha = 0.55f),
        headerText = scheme.onSurfaceVariant,
        primaryText = scheme.primary,
        errorText = scheme.error,
        offlineText = scheme.secondary
    )
}

private fun pairProvider(
    day: ResolvedSchemeColors,
    night: ResolvedSchemeColors,
    selector: (ResolvedSchemeColors) -> Color
): ColorProvider = ColorProvider(day = selector(day), night = selector(night))

private fun singleProvider(color: Color): ColorProvider = ColorProvider(day = color, night = color)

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
    mutedExpressionColor = ColorProvider(
        day = dayScheme.onSurfaceVariant.copy(alpha = 0.45f),
        night = nightScheme.onSurfaceVariant.copy(alpha = 0.45f)
    ),
    isDark = isDark,
    isTiefschwarz = isTiefschwarz,
    isMaterialYou = isMaterialYou,
    containerFillColor = pairProvider(day, night) { it.containerFill },
    containerBorderColor = pairProvider(day, night) { it.containerBorder },
    displayFillColor = pairProvider(day, night) { it.displayFill },
    displayBorderColor = pairProvider(day, night) { it.displayBorder },
    activeCardFillColor = pairProvider(day, night) { it.activeCardFill },
    activeCardBorderColor = pairProvider(day, night) { it.activeCardBorder },
    numberKeyFillColor = pairProvider(day, night) { it.numberFill },
    numberKeyBorderColor = pairProvider(day, night) { it.numberBorder },
    numberKeyTextColor = pairProvider(day, night) { it.numberText },
    accentKeyFillColor = pairProvider(day, night) { it.accentFill },
    accentKeyBorderColor = pairProvider(day, night) { it.accentBorder },
    accentKeyTextColor = pairProvider(day, night) { it.accentText },
    equalsKeyTintColor = pairProvider(day, night) { it.equalsFill },
    equalsKeyBorderColor = pairProvider(day, night) { it.equalsBorder },
    equalsKeyTextColor = pairProvider(day, night) { it.equalsText },
    activeBadgeColor = pairProvider(day, night) { it.activeBadgeFill },
    activeBadgeTextColor = pairProvider(day, night) { it.activeBadgeText },
    inactiveBadgeColor = pairProvider(day, night) { it.inactiveBadgeFill },
    inactiveBadgeTextColor = pairProvider(day, night) { it.inactiveBadgeText },
    openAppPillFillColor = pairProvider(day, night) { it.openAppPillFill },
    openAppPillBorderColor = pairProvider(day, night) { it.openAppPillBorder },
    headerTextColor = pairProvider(day, night) { it.headerText },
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
            mutedExpressionColor = ColorProvider(
                day = lightScheme.onSurfaceVariant.copy(alpha = 0.45f),
                night = darkScheme.onSurfaceVariant.copy(alpha = 0.45f)
            ),
            isDark = systemDark,
            isTiefschwarz = false,
            isMaterialYou = true,
            containerFillColor = pairProvider(dayResolved, nightResolved) { it.containerFill },
            containerBorderColor = pairProvider(dayResolved, nightResolved) { it.containerBorder },
            displayFillColor = pairProvider(dayResolved, nightResolved) { it.displayFill },
            displayBorderColor = pairProvider(dayResolved, nightResolved) { it.displayBorder },
            activeCardFillColor = pairProvider(dayResolved, nightResolved) { it.activeCardFill },
            activeCardBorderColor = pairProvider(dayResolved, nightResolved) { it.activeCardBorder },
            numberKeyFillColor = pairProvider(dayResolved, nightResolved) { it.numberFill },
            numberKeyBorderColor = pairProvider(dayResolved, nightResolved) { it.numberBorder },
            numberKeyTextColor = pairProvider(dayResolved, nightResolved) { it.numberText },
            accentKeyFillColor = pairProvider(dayResolved, nightResolved) { it.accentFill },
            accentKeyBorderColor = pairProvider(dayResolved, nightResolved) { it.accentBorder },
            accentKeyTextColor = pairProvider(dayResolved, nightResolved) { it.accentText },
            equalsKeyTintColor = pairProvider(dayResolved, nightResolved) { it.equalsFill },
            equalsKeyBorderColor = pairProvider(dayResolved, nightResolved) { it.equalsBorder },
            equalsKeyTextColor = pairProvider(dayResolved, nightResolved) { it.equalsText },
            activeBadgeColor = pairProvider(dayResolved, nightResolved) { it.activeBadgeFill },
            activeBadgeTextColor = pairProvider(dayResolved, nightResolved) { it.activeBadgeText },
            inactiveBadgeColor = pairProvider(dayResolved, nightResolved) { it.inactiveBadgeFill },
            inactiveBadgeTextColor = pairProvider(dayResolved, nightResolved) { it.inactiveBadgeText },
            openAppPillFillColor = pairProvider(dayResolved, nightResolved) { it.openAppPillFill },
            openAppPillBorderColor = pairProvider(dayResolved, nightResolved) { it.openAppPillBorder },
            headerTextColor = pairProvider(dayResolved, nightResolved) { it.headerText },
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
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    paddingHorizontal: Dp,
    paddingVertical: Dp,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    content: @Composable () -> Unit
) {
    val simplifyGlass = CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)
    val sheenResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_container_sheen_dark
    } else {
        R.drawable.widget_glass_container_sheen_light
    }

    Box(
        modifier = GlanceModifier
            .width(width)
            .height(height)
            .appWidgetBackground()
            .cornerRadius(cornerRadius)
            .background(
                imageProvider = ImageProvider(R.drawable.widget_glass_container_fill),
                colorFilter = ColorFilter.tint(themeStyle.containerFillColor)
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
            colorFilter = ColorFilter.tint(themeStyle.containerBorderColor),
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
    width: Dp,
    height: Dp,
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
    val fillColor = if (isActive) themeStyle.activeCardFillColor else themeStyle.displayFillColor
    val borderColor = if (isActive) themeStyle.activeCardBorderColor else themeStyle.displayBorderColor
    val sheenResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_card_sheen_dark
    } else {
        R.drawable.widget_glass_card_sheen_light
    }

    val modifier = GlanceModifier
        .width(width)
        .height(height)
        .cornerRadius(cornerRadius)
        .background(
            imageProvider = ImageProvider(R.drawable.widget_glass_card_fill),
            colorFilter = ColorFilter.tint(fillColor)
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
        modifier = modifier,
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
            provider = ImageProvider(R.drawable.widget_glass_card_border),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(borderColor),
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
internal fun WidgetGlassKeyButton(
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    fillColor: ColorProvider,
    borderColor: ColorProvider,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    action: Action,
    contentDescriptionText: String? = null,
    content: @Composable () -> Unit
) {
    val simplifyGlass = CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(performanceProfile)
    val sheenResId = if (themeStyle.isDark) {
        R.drawable.widget_glass_pill_sheen_dark
    } else {
        R.drawable.widget_glass_pill_sheen_light
    }

    val modifier = GlanceModifier
        .width(width)
        .height(height)
        .cornerRadius(cornerRadius)
        .background(
            imageProvider = ImageProvider(R.drawable.widget_glass_pill_fill),
            colorFilter = ColorFilter.tint(fillColor)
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
        modifier = modifier,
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
            provider = ImageProvider(R.drawable.widget_glass_pill_border),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(borderColor),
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
