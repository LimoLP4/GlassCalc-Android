package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AccentColorOption
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.model.Language
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties

enum class SettingsHelpCard {
    ARITHMETIC,
    TRIG,
    LOG,
    CALCULUS,
    CONSTANTS,
    GRAPH,
    CONVERTER,
    HISTORY,
    INPUT,
    WIDGETS,
    DESIGN,
    TIPS
}

enum class SettingsDevCard { SCREEN, API, PERFORMANCE, HAPTIC, CURRENCY_UPDATES, AUTO_RESULT, COPY_ON_EQUALS, LIFECYCLE, CLEAR_CACHE, RESET_STORAGE }

enum class SettingsInfoCard { VERSION, GITHUB, FRANKFURTER_API, OSS, APACHE, SQLCIPHER }

@Immutable
data class SettingsSearchVisibility(
    val matchingThemes: List<AppTheme>,
    val showAccentColorCard: Boolean = true,
    val showBorderGlowCard: Boolean = true,
    val matchingAppIcons: List<AppIconOption> = AppIconOption.entries,
    val showFontCard: Boolean = true,
    val showBackgroundImageCard: Boolean = true,
    val showQsTileCard: Boolean = true,
    val showHelpArithmeticCard: Boolean,
    val showHelpTrigCard: Boolean,
    val showHelpLogCard: Boolean,
    val showHelpCalculusCard: Boolean,
    val showHelpConstantsCard: Boolean,
    val showHelpGraphCard: Boolean,
    val showHelpConverterCard: Boolean,
    val showHelpHistoryCard: Boolean = true,
    val showHelpInputCard: Boolean = true,
    val showHelpWidgetsCard: Boolean = true,
    val showHelpDesignCard: Boolean = true,
    val showHelpTipsCard: Boolean = true,
    val showDevScreenCard: Boolean,
    val showDevApiCard: Boolean,
    val showDevPerformanceCard: Boolean = true,
    val showDevHapticCard: Boolean,
    val showDevCurrencyUpdatesCard: Boolean = true,
    val showDevAutoResultCard: Boolean,
    val showDevCopyOnEqualsCard: Boolean = true,
    val showDevLifecycleCard: Boolean,
    val showDevClearCacheCard: Boolean,
    val showDevResetStorageCard: Boolean,
    val showInfoVersionCard: Boolean,
    val showInfoGitHubCard: Boolean,
    val showInfoFrankfurterCard: Boolean = true,
    val showInfoOssCard: Boolean,
    val showInfoApacheCard: Boolean,
    val showInfoSqlCipherCard: Boolean = true,
    val matchingLanguages: List<Language>,
    val orderedHelpCards: List<SettingsHelpCard> = SettingsHelpCard.entries,
    val orderedDevCards: List<SettingsDevCard> = SettingsDevCard.entries,
    val orderedInfoCards: List<SettingsInfoCard> = SettingsInfoCard.entries,
    val bestTabIndex: Int? = null
) {
    val hasAnyAppearanceMatch: Boolean
        get() = matchingThemes.isNotEmpty() ||
            showAccentColorCard ||
            showBorderGlowCard ||
            matchingAppIcons.isNotEmpty() ||
            showFontCard ||
            showBackgroundImageCard ||
            showQsTileCard

    val hasAnyHelpMatch: Boolean
        get() = showHelpArithmeticCard ||
            showHelpTrigCard ||
            showHelpLogCard ||
            showHelpCalculusCard ||
            showHelpConstantsCard ||
            showHelpGraphCard ||
            showHelpConverterCard ||
            showHelpHistoryCard ||
            showHelpInputCard ||
            showHelpWidgetsCard ||
            showHelpDesignCard ||
            showHelpTipsCard

    val hasAnyDeveloperMatch: Boolean
        get() = showDevScreenCard ||
            showDevApiCard ||
            showDevPerformanceCard ||
            showDevHapticCard ||
            showDevCurrencyUpdatesCard ||
            showDevAutoResultCard ||
            showDevCopyOnEqualsCard ||
            showDevLifecycleCard ||
            showDevClearCacheCard ||
            showDevResetStorageCard

    val hasAnyInfoMatch: Boolean
        get() = showInfoVersionCard ||
            showInfoGitHubCard ||
            showInfoFrankfurterCard ||
            showInfoOssCard ||
            showInfoApacheCard ||
            showInfoSqlCipherCard

    val hasAnyLanguageMatch: Boolean
        get() = matchingLanguages.isNotEmpty()

    val hasAnyMatch: Boolean
        get() = hasAnyAppearanceMatch ||
            hasAnyHelpMatch ||
            hasAnyDeveloperMatch ||
            hasAnyInfoMatch ||
            hasAnyLanguageMatch
}

fun matchesSettingsSearch(
    query: String,
    vararg searchableTexts: String
): Boolean {
    val tokens = tokenizeSearchQuery(query)
    if (tokens.isEmpty()) return true
    val expanded = searchableTexts.flatMap { splitSearchKeywords(it) }
    if (expanded.isEmpty()) return false

    return computeMatchScore(
        tokens = tokens,
        primaryNames = listOf(expanded.first()),
        secondaryNames = expanded.drop(1)
    ) != null
}

private fun scoreSettingsEntry(
    tokens: List<String>,
    primaryNames: List<String>,
    secondaryTexts: List<String> = emptyList(),
    keywordStrings: List<String> = emptyList()
): Int? {
    val keywords = keywordStrings.flatMap(::splitSearchKeywords)
    return computeMatchScore(
        tokens = tokens,
        primaryNames = primaryNames,
        secondaryNames = secondaryTexts,
        keywords = keywords
    )
}

@Composable
fun rememberSettingsSearchVisibility(
    query: String,
    effectiveApiLevel: Int,
    isMaterialYouActive: Boolean = false
): SettingsSearchVisibility {
    val tokens = tokenizeSearchQuery(query)
    if (tokens.isEmpty()) {
        return SettingsSearchVisibility(
            matchingThemes = AppTheme.entries,
            showAccentColorCard = !isMaterialYouActive,
            matchingAppIcons = AppIconOption.entries,
            showFontCard = true,
            showBackgroundImageCard = true,
            showQsTileCard = true,
            showHelpArithmeticCard = true,
            showHelpTrigCard = true,
            showHelpLogCard = true,
            showHelpCalculusCard = true,
            showHelpConstantsCard = true,
            showHelpGraphCard = true,
            showHelpConverterCard = true,
            showHelpHistoryCard = true,
            showHelpInputCard = true,
            showHelpWidgetsCard = true,
            showHelpDesignCard = true,
            showHelpTipsCard = true,
            showDevScreenCard = true,
            showDevApiCard = true,
            showDevPerformanceCard = true,
            showDevHapticCard = true,
            showDevCurrencyUpdatesCard = true,
            showDevAutoResultCard = true,
            showDevCopyOnEqualsCard = true,
            showDevLifecycleCard = true,
            showDevClearCacheCard = true,
            showDevResetStorageCard = true,
            showInfoVersionCard = true,
            showInfoGitHubCard = true,
            showInfoFrankfurterCard = true,
            showInfoOssCard = true,
            showInfoApacheCard = true,
            showInfoSqlCipherCard = true,
            matchingLanguages = Language.entries,
            orderedHelpCards = SettingsHelpCard.entries,
            orderedDevCards = SettingsDevCard.entries,
            orderedInfoCards = SettingsInfoCard.entries,
            bestTabIndex = null
        )
    }

    val appearanceTabTitle = stringResource(R.string.title_appearance)
    val themeAccordionTitle = stringResource(R.string.theme_accordion_title)
    val appearanceKeywords = stringResource(R.string.settings_keywords_appearance)
    val materialYouUnsupported = stringResource(R.string.theme_material_you_unsupported, effectiveApiLevel)
    val amoledDesc = stringResource(R.string.theme_amoled_desc)

    val themeKwMaterialYou = stringResource(R.string.settings_keywords_theme_material_you)
    val themeKwAutomatic = stringResource(R.string.settings_keywords_theme_automatic)
    val themeKwWhite = stringResource(R.string.settings_keywords_theme_white)
    val themeKwStandardDark = stringResource(R.string.settings_keywords_theme_standard_dark)
    val themeKwDark = stringResource(R.string.settings_keywords_theme_dark)

    val scoredThemes = AppTheme.entries.mapIndexedNotNull { index, theme ->
        val label = stringResource(theme.stringResId)
        val extra = when (theme) {
            AppTheme.MATERIAL_YOU -> listOf(materialYouUnsupported)
            AppTheme.DARK_MODE -> listOf(amoledDesc)
            else -> emptyList()
        }
        val themeKw = when (theme) {
            AppTheme.MATERIAL_YOU -> themeKwMaterialYou
            AppTheme.AUTOMATIC -> themeKwAutomatic
            AppTheme.WHITE_MODE -> themeKwWhite
            AppTheme.STANDARD_DARK -> themeKwStandardDark
            AppTheme.DARK_MODE -> themeKwDark
        }
        val score = scoreSettingsEntry(
            tokens = tokens,
            primaryNames = listOf(label),
            secondaryTexts = extra + listOf(themeAccordionTitle, appearanceTabTitle),
            keywordStrings = listOf(themeKw, appearanceKeywords)
        ) ?: return@mapIndexedNotNull null
        Triple(theme, score, index)
    }.sortedWith(compareBy<Triple<AppTheme, Int, Int>> { it.second }.thenBy { it.third })
    val matchingThemes = scoredThemes.map { it.first }
    val bestThemeScore = scoredThemes.minOfOrNull { it.second }

    val appIconAccordionTitle = stringResource(R.string.app_icon_accordion_title)
    val appIconHeading = stringResource(R.string.app_icon_select_heading)
    val appIconMaterialYouUnsupported = stringResource(
        R.string.app_icon_material_you_unsupported,
        minOf(android.os.Build.VERSION.SDK_INT, effectiveApiLevel)
    )
    val appIconKeywords = stringResource(R.string.settings_keywords_app_icon)
    val appIconKwClassic = stringResource(R.string.settings_keywords_app_icon_classic)
    val appIconKwMaterialYou = stringResource(R.string.settings_keywords_app_icon_material_you)
    val appIconKwBlue = stringResource(R.string.settings_keywords_app_icon_blue)
    val appIconKwPurple = stringResource(R.string.settings_keywords_app_icon_purple)
    val appIconKwGreen = stringResource(R.string.settings_keywords_app_icon_green)
    val appIconKwRed = stringResource(R.string.settings_keywords_app_icon_red)
    val appIconKwOrange = stringResource(R.string.settings_keywords_app_icon_orange)
    val appIconKwCyan = stringResource(R.string.settings_keywords_app_icon_cyan)
    val appIconKwGold = stringResource(R.string.settings_keywords_app_icon_gold)
    val appIconKwPink = stringResource(R.string.settings_keywords_app_icon_pink)
    val appIconKwIndigo = stringResource(R.string.settings_keywords_app_icon_indigo)
    val appIconKwTeal = stringResource(R.string.settings_keywords_app_icon_teal)
    val appIconKwLime = stringResource(R.string.settings_keywords_app_icon_lime)
    val appIconKwCoral = stringResource(R.string.settings_keywords_app_icon_coral)
    val appIconKwMagenta = stringResource(R.string.settings_keywords_app_icon_magenta)
    val appIconKwLavender = stringResource(R.string.settings_keywords_app_icon_lavender)
    val appIconKwBronze = stringResource(R.string.settings_keywords_app_icon_bronze)
    val appIconKwSlate = stringResource(R.string.settings_keywords_app_icon_slate)

    val scoredAppIcons = AppIconOption.entries.mapIndexedNotNull { index, iconOption ->
        val label = stringResource(iconOption.labelResId)
        val extraDesc = buildList {
            iconOption.descriptionResId?.let { add(stringResource(it)) }
            if (iconOption.requiresMinApi > 0) {
                add(appIconMaterialYouUnsupported)
            }
        }
        val iconKw = when (iconOption) {
            AppIconOption.CLASSIC -> appIconKwClassic
            AppIconOption.MATERIAL_YOU -> appIconKwMaterialYou
            AppIconOption.BLUE -> appIconKwBlue
            AppIconOption.PURPLE -> appIconKwPurple
            AppIconOption.GREEN -> appIconKwGreen
            AppIconOption.RED -> appIconKwRed
            AppIconOption.ORANGE -> appIconKwOrange
            AppIconOption.CYAN -> appIconKwCyan
            AppIconOption.GOLD -> appIconKwGold
            AppIconOption.PINK -> appIconKwPink
            AppIconOption.INDIGO -> appIconKwIndigo
            AppIconOption.TEAL -> appIconKwTeal
            AppIconOption.LIME -> appIconKwLime
            AppIconOption.CORAL -> appIconKwCoral
            AppIconOption.MAGENTA -> appIconKwMagenta
            AppIconOption.LAVENDER -> appIconKwLavender
            AppIconOption.BRONZE -> appIconKwBronze
            AppIconOption.SLATE -> appIconKwSlate
        }
        val score = scoreSettingsEntry(
            tokens = tokens,
            primaryNames = listOf(label),
            secondaryTexts = extraDesc + listOf(appIconAccordionTitle, appIconHeading, appearanceTabTitle),
            keywordStrings = listOf(iconKw, appIconKeywords, appearanceKeywords)
        ) ?: return@mapIndexedNotNull null
        Triple(iconOption, score, index)
    }.sortedWith(compareBy<Triple<AppIconOption, Int, Int>> { it.second }.thenBy { it.third })
    val matchingAppIcons = scoredAppIcons.map { it.first }
    val bestAppIconScore = scoredAppIcons.minOfOrNull { it.second }

    val accentColorAccordionTitle = stringResource(R.string.accent_color_accordion_title)
    val accentColorDesc = stringResource(R.string.accent_color_desc)
    val accentColorHexLabel = stringResource(R.string.accent_color_hex_label)
    val accentColorRecentLabel = stringResource(R.string.accent_color_recent_label)
    val accentColorKeywords = stringResource(R.string.settings_keywords_accent_color)
    val accentColorNames = AccentColorOption.entries.map { stringResource(it.labelResId) }
    val accentColorScore = if (!isMaterialYouActive) {
        scoreSettingsEntry(
            tokens = tokens,
            primaryNames = listOf(accentColorAccordionTitle),
            secondaryTexts = accentColorNames + listOf(accentColorDesc, accentColorHexLabel, accentColorRecentLabel, appearanceTabTitle),
            keywordStrings = listOf(accentColorKeywords, appearanceKeywords)
        )
    } else {
        null
    }

    val fontNames = DisplayFont.entries.map { stringResource(it.labelResId) }
    val fontScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.font_accordion_title)) + fontNames,
        secondaryTexts = listOf(stringResource(R.string.font_desc), appearanceTabTitle),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_font), appearanceKeywords)
    )

    val bgImageScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(
            stringResource(R.string.bg_image_accordion_title),
            stringResource(R.string.bg_image_btn_select),
            stringResource(R.string.bg_live_wallpaper_title),
            stringResource(R.string.bg_auto_accent_title),
            stringResource(R.string.bg_image_btn_default)
        ),
        secondaryTexts = listOf(
            stringResource(R.string.bg_image_desc),
            stringResource(R.string.bg_live_wallpaper_desc),
            stringResource(R.string.bg_auto_accent_desc),
            stringResource(R.string.bg_palette_suggestion_title),
            stringResource(R.string.bg_image_scrim_label),
            appearanceTabTitle
        ),
        keywordStrings = listOf(
            stringResource(R.string.settings_keywords_bg_image),
            appearanceKeywords
        )
    )

    val qsTileScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(
            stringResource(R.string.info_qs_tile_title),
            stringResource(R.string.info_qs_tile_btn)
        ),
        secondaryTexts = listOf(
            stringResource(R.string.info_qs_tile_desc),
            appearanceTabTitle
        ),
        keywordStrings = listOf(
            stringResource(R.string.settings_keywords_info_qs_tile),
            appearanceKeywords
        )
    )

    val borderGlowModeNames = BorderGlowMode.entries.map { stringResource(it.labelResId) }
    val borderGlowScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.border_glow_accordion_title)) + borderGlowModeNames,
        secondaryTexts = listOf(
            stringResource(R.string.border_glow_desc),
            stringResource(R.string.border_glow_intensity_label),
            stringResource(R.string.border_glow_speed_label),
            appearanceTabTitle
        ),
        keywordStrings = listOf(
            stringResource(R.string.settings_keywords_border_glow),
            appearanceKeywords
        )
    )

    val bestAppearanceScore = listOfNotNull(
        bestThemeScore,
        accentColorScore,
        borderGlowScore,
        bestAppIconScore,
        fontScore,
        bgImageScore,
        qsTileScore
    ).minOfOrNull { it }

    val helpTabTitle = stringResource(R.string.title_help)
    val mathExamplesLabel = stringResource(R.string.help_math_examples_label)
    val appTipsLabel = stringResource(R.string.help_app_tips_label)

    val arithmeticScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_arithmetic_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_arithmetic_desc),
            stringResource(R.string.help_accordion_arithmetic_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_arithmetic))
    )
    val trigScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_trig_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_trig_desc),
            stringResource(R.string.help_accordion_trig_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_trig))
    )
    val logScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_log_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_log_desc),
            stringResource(R.string.help_accordion_log_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_log))
    )
    val calculusScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_calculus_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_calculus_desc),
            stringResource(R.string.help_accordion_calculus_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_calculus))
    )
    val constantsScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_constants_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_constants_desc),
            stringResource(R.string.help_accordion_constants_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_constants))
    )
    val graphScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_graph_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_graph_desc),
            stringResource(R.string.help_accordion_graph_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_graph))
    )
    val converterScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_converter_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_converter_desc),
            stringResource(R.string.help_accordion_converter_examples),
            mathExamplesLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_converter))
    )
    val historyScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_history_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_history_desc),
            stringResource(R.string.help_accordion_history_examples),
            appTipsLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_history))
    )
    val inputScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_input_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_input_desc),
            stringResource(R.string.help_accordion_input_examples),
            appTipsLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_input))
    )
    val widgetsScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_widgets_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_widgets_desc),
            stringResource(R.string.help_accordion_widgets_examples),
            appTipsLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_widgets))
    )
    val designScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_design_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_design_desc),
            stringResource(R.string.help_accordion_design_examples),
            appTipsLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_design))
    )
    val tipsScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.help_accordion_tips_title)),
        secondaryTexts = listOf(
            stringResource(R.string.help_accordion_tips_desc),
            stringResource(R.string.help_accordion_tips_examples),
            appTipsLabel,
            helpTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_help_tips))
    )

    val scoredHelpCards = listOfNotNull(
        arithmeticScore?.let { Triple(SettingsHelpCard.ARITHMETIC, it, 0) },
        trigScore?.let { Triple(SettingsHelpCard.TRIG, it, 1) },
        logScore?.let { Triple(SettingsHelpCard.LOG, it, 2) },
        calculusScore?.let { Triple(SettingsHelpCard.CALCULUS, it, 3) },
        constantsScore?.let { Triple(SettingsHelpCard.CONSTANTS, it, 4) },
        graphScore?.let { Triple(SettingsHelpCard.GRAPH, it, 5) },
        converterScore?.let { Triple(SettingsHelpCard.CONVERTER, it, 6) },
        historyScore?.let { Triple(SettingsHelpCard.HISTORY, it, 7) },
        inputScore?.let { Triple(SettingsHelpCard.INPUT, it, 8) },
        widgetsScore?.let { Triple(SettingsHelpCard.WIDGETS, it, 9) },
        designScore?.let { Triple(SettingsHelpCard.DESIGN, it, 10) },
        tipsScore?.let { Triple(SettingsHelpCard.TIPS, it, 11) }
    ).sortedWith(compareBy<Triple<SettingsHelpCard, Int, Int>> { it.second }.thenBy { it.third })
    val orderedHelpCards = scoredHelpCards.map { it.first }
    val bestHelpScore = scoredHelpCards.minOfOrNull { it.second }

    val devTabTitle = stringResource(R.string.title_dev_options)
    val devAccordionSystemApi = stringResource(R.string.dev_accordion_system_api)
    val devAccordionHapticFeedback = stringResource(R.string.dev_accordion_haptic_feedback)
    val devAccordionAppBehavior = stringResource(R.string.dev_accordion_app_behavior)
    val devAccordionStorageCache = stringResource(R.string.dev_accordion_storage_cache)
    val devScreenScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_screen_scaling)),
        secondaryTexts = listOf("WindowSizeClass", devAccordionSystemApi, devTabTitle),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_screen))
    )
    val devApiScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_simulated_api_title)),
        secondaryTexts = listOf(
            stringResource(R.string.dev_simulate_api_switch),
            stringResource(R.string.dev_feature_vibration_effect),
            stringResource(R.string.dev_feature_edge_to_edge),
            stringResource(R.string.dev_feature_material_you),
            stringResource(R.string.dev_feature_blur_effect),
            stringResource(R.string.dev_feature_swipe_gestures),
            devAccordionSystemApi,
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_api))
    )
    val devPerformanceScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_perf_title)),
        secondaryTexts = listOf(
            stringResource(R.string.dev_perf_desc),
            stringResource(R.string.dev_perf_tier_low),
            stringResource(R.string.dev_perf_tier_mid),
            stringResource(R.string.dev_perf_tier_high),
            devAccordionSystemApi,
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_performance))
    )
    val devHapticScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_haptic_title)),
        secondaryTexts = listOf(
            stringResource(R.string.dev_haptic_desc),
            stringResource(R.string.dev_haptic_detected_motor),
            stringResource(R.string.dev_haptic_intensity_label),
            devAccordionHapticFeedback,
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_haptic))
    )
    val devAccordionCurrencyUpdates = stringResource(R.string.dev_accordion_currency_updates)
    val devCurrencyUpdatesScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(
            devAccordionCurrencyUpdates,
            stringResource(R.string.dev_currency_sync_title)
        ),
        secondaryTexts = listOf(
            stringResource(R.string.dev_currency_sync_desc),
            stringResource(R.string.dev_currency_sync_interval_label),
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_currency_sync))
    )
    val devAutoResultScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_auto_result_title)),
        secondaryTexts = listOf(stringResource(R.string.dev_auto_result_desc), devAccordionAppBehavior, devTabTitle),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_auto_result))
    )
    val devCopyOnEqualsScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_copy_on_equals_title)),
        secondaryTexts = listOf(stringResource(R.string.dev_copy_on_equals_desc), devAccordionAppBehavior, devTabTitle),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_copy_on_equals))
    )
    val crashTestLabel = if (BuildConfig.DEBUG) stringResource(R.string.dev_btn_crash_test) else null
    val devLifecycleScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_lifecycle_title)),
        secondaryTexts = listOfNotNull(
            stringResource(R.string.dev_btn_background),
            crashTestLabel,
            devAccordionAppBehavior,
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_lifecycle))
    )
    val devClearCacheScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_clear_cache_title)),
        secondaryTexts = listOf(
            stringResource(R.string.dev_clear_cache_desc),
            stringResource(R.string.dev_btn_clear_cache),
            devAccordionStorageCache,
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_cache))
    )
    val devResetStorageScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.dev_reset_storage_title)),
        secondaryTexts = listOf(
            stringResource(R.string.dev_reset_storage_desc),
            stringResource(R.string.dev_btn_reset_storage),
            devAccordionStorageCache,
            devTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_dev_reset))
    )
    val scoredDevCards = listOfNotNull(
        devScreenScore?.let { Triple(SettingsDevCard.SCREEN, it, 0) },
        devApiScore?.let { Triple(SettingsDevCard.API, it, 1) },
        devPerformanceScore?.let { Triple(SettingsDevCard.PERFORMANCE, it, 2) },
        devHapticScore?.let { Triple(SettingsDevCard.HAPTIC, it, 3) },
        devCurrencyUpdatesScore?.let { Triple(SettingsDevCard.CURRENCY_UPDATES, it, 4) },
        devAutoResultScore?.let { Triple(SettingsDevCard.AUTO_RESULT, it, 5) },
        devCopyOnEqualsScore?.let { Triple(SettingsDevCard.COPY_ON_EQUALS, it, 6) },
        devLifecycleScore?.let { Triple(SettingsDevCard.LIFECYCLE, it, 7) },
        devClearCacheScore?.let { Triple(SettingsDevCard.CLEAR_CACHE, it, 8) },
        devResetStorageScore?.let { Triple(SettingsDevCard.RESET_STORAGE, it, 9) }
    ).sortedWith(compareBy<Triple<SettingsDevCard, Int, Int>> { it.second }.thenBy { it.third })
    val orderedDevCards = scoredDevCards.map { it.first }
    val bestDevScore = scoredDevCards.minOfOrNull { it.second }

    val infoTabTitle = stringResource(R.string.title_info)
    val legalAccordionTitle = stringResource(R.string.info_accordion_legal_notices)
    val legalKeywords = stringResource(R.string.settings_keywords_info_legal)
    val infoVersionScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf("GlassCalc v${BuildConfig.VERSION_NAME}"),
        secondaryTexts = listOf(
            stringResource(R.string.app_version_subtitle),
            stringResource(R.string.copyright_notice),
            infoTabTitle
        ),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_info_version))
    )
    val infoGitHubScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.info_github_repo), "GitHub"),
        secondaryTexts = listOf("LimoLP4/GlassCalc-Android", infoTabTitle),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_info_github))
    )
    val infoFrankfurterScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.info_oss_frankfurter_title)),
        secondaryTexts = listOf(
            stringResource(R.string.info_frankfurter_desc),
            stringResource(R.string.info_oss_frankfurter_license),
            "https://frankfurter.dev/",
            legalAccordionTitle,
            infoTabTitle
        ),
        keywordStrings = listOf(
            stringResource(R.string.settings_keywords_info_license),
            legalKeywords,
            stringResource(R.string.settings_keywords_info_frankfurter)
        )
    )
    val infoOssScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf(stringResource(R.string.info_oss_licenses)),
        secondaryTexts = listOf(
            stringResource(R.string.info_oss_licenses_desc),
            stringResource(R.string.info_btn_oss_licenses),
            legalAccordionTitle,
            infoTabTitle
        ),
        keywordStrings = listOf(
            stringResource(R.string.settings_keywords_info_oss),
            stringResource(R.string.settings_keywords_info_license),
            legalKeywords
        )
    )
    val infoApacheScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf("Apache License 2.0"),
        secondaryTexts = listOf(legalAccordionTitle, infoTabTitle),
        keywordStrings = listOf(stringResource(R.string.settings_keywords_info_license), legalKeywords)
    )
    val infoSqlCipherScore = scoreSettingsEntry(
        tokens = tokens,
        primaryNames = listOf("SQLCipher / OpenSSL / SQLite"),
        secondaryTexts = listOf(legalAccordionTitle, infoTabTitle),
        keywordStrings = listOf(
            stringResource(R.string.settings_keywords_info_license),
            legalKeywords,
            "sqlcipher,zetetic,openssl,sqlite,bsd,ssleay,encryption,verschlüsselung"
        )
    )
    val scoredInfoCards = listOfNotNull(
        infoVersionScore?.let { Triple(SettingsInfoCard.VERSION, it, 0) },
        infoGitHubScore?.let { Triple(SettingsInfoCard.GITHUB, it, 1) },
        infoFrankfurterScore?.let { Triple(SettingsInfoCard.FRANKFURTER_API, it, 2) },
        infoOssScore?.let { Triple(SettingsInfoCard.OSS, it, 3) },
        infoApacheScore?.let { Triple(SettingsInfoCard.APACHE, it, 4) },
        infoSqlCipherScore?.let { Triple(SettingsInfoCard.SQLCIPHER, it, 5) }
    ).sortedWith(compareBy<Triple<SettingsInfoCard, Int, Int>> { it.second }.thenBy { it.third })
    val orderedInfoCards = scoredInfoCards.map { it.first }
    val bestInfoScore = scoredInfoCards.minOfOrNull { it.second }

    val languageTabTitle = stringResource(R.string.tab_language)
    val languageAccordionTitle = stringResource(R.string.language_accordion_title)
    val languageKeywords = stringResource(R.string.settings_keywords_language)
    val scoredLanguages = Language.entries.mapIndexedNotNull { index, lang ->
        val label = stringResource(lang.stringResId)
        val nativeTokens = when (lang) {
            Language.SYSTEM -> "system,default"
            Language.GERMAN -> "deutsch,de"
            Language.ENGLISH -> "english,en"
            Language.SPANISH -> "español,es"
            Language.FRENCH -> "français,fr"
            Language.JAPANESE -> "日本語,ja"
            Language.CHINESE -> "中文,zh"
            Language.KLINGON -> "tlhIngan Hol,klingon,tlh"
            Language.RUSSIAN -> "русский,ru"
            Language.PORTUGUESE -> "português,pt"
            Language.HINDI -> "हिन्दी,hi"
            Language.KURDISH -> "kurdî,kurmancî,kurdisch,kurdish,ku"
        }
        val score = scoreSettingsEntry(
            tokens = tokens,
            primaryNames = listOf(label),
            secondaryTexts = listOf(languageAccordionTitle, languageTabTitle),
            keywordStrings = listOf(nativeTokens, languageKeywords)
        ) ?: return@mapIndexedNotNull null
        Triple(lang, score, index)
    }.sortedWith(compareBy<Triple<Language, Int, Int>> { it.second }.thenBy { it.third })
    val matchingLanguages = scoredLanguages.map { it.first }
    val bestLanguageScore = scoredLanguages.minOfOrNull { it.second }

    val bestTabIndex = listOfNotNull(
        bestAppearanceScore?.let { 0 to it },
        bestHelpScore?.let { 1 to it },
        bestLanguageScore?.let { 2 to it },
        bestInfoScore?.let { 3 to it },
        bestDevScore?.let { 4 to it }
    ).minByOrNull { it.second }?.first

    return SettingsSearchVisibility(
        matchingThemes = matchingThemes,
        showAccentColorCard = accentColorScore != null,
        showBorderGlowCard = borderGlowScore != null,
        matchingAppIcons = matchingAppIcons,
        showFontCard = fontScore != null,
        showBackgroundImageCard = bgImageScore != null,
        showQsTileCard = qsTileScore != null,
        showHelpArithmeticCard = arithmeticScore != null,
        showHelpTrigCard = trigScore != null,
        showHelpLogCard = logScore != null,
        showHelpCalculusCard = calculusScore != null,
        showHelpConstantsCard = constantsScore != null,
        showHelpGraphCard = graphScore != null,
        showHelpConverterCard = converterScore != null,
        showHelpHistoryCard = historyScore != null,
        showHelpInputCard = inputScore != null,
        showHelpWidgetsCard = widgetsScore != null,
        showHelpDesignCard = designScore != null,
        showHelpTipsCard = tipsScore != null,
        showDevScreenCard = devScreenScore != null,
        showDevApiCard = devApiScore != null,
        showDevPerformanceCard = devPerformanceScore != null,
        showDevHapticCard = devHapticScore != null,
        showDevCurrencyUpdatesCard = devCurrencyUpdatesScore != null,
        showDevAutoResultCard = devAutoResultScore != null,
        showDevCopyOnEqualsCard = devCopyOnEqualsScore != null,
        showDevLifecycleCard = devLifecycleScore != null,
        showDevClearCacheCard = devClearCacheScore != null,
        showDevResetStorageCard = devResetStorageScore != null,
        showInfoVersionCard = infoVersionScore != null,
        showInfoGitHubCard = infoGitHubScore != null,
        showInfoFrankfurterCard = infoFrankfurterScore != null,
        showInfoOssCard = infoOssScore != null,
        showInfoApacheCard = infoApacheScore != null,
        showInfoSqlCipherCard = infoSqlCipherScore != null,
        matchingLanguages = matchingLanguages,
        orderedHelpCards = orderedHelpCards,
        orderedDevCards = orderedDevCards,
        orderedInfoCards = orderedInfoCards,
        bestTabIndex = bestTabIndex
    )
}

@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = GlassDialogDefaults.PillShape
    val glassProps = LocalGlassProperties.current
    val searchBarBgColor = GlassDialogDefaults.searchBarBackgroundColor(isTiefschwarz)
    val iconPillBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps)
    val textColor = MaterialTheme.colorScheme.primary
    val hintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current
    val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
    val currentHapticIntensity by rememberUpdatedState(hapticIntensity)

    val focusRequester = remember { FocusRequester() }
    val pillInteractionSource = remember { MutableInteractionSource() }
    val textFieldInteractionSource = remember { MutableInteractionSource() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isSearchFocused by remember { mutableStateOf(false) }
    val searchBarBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps, focused = isSearchFocused)
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isSearchFocused, imeBottomPx) {
        if (isSearchFocused) {
            delay(80)
            bringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(textFieldInteractionSource) {
        textFieldInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                HapticUtil.performAppHaptic(
                    context = context,
                    view = view,
                    enabled = currentHapticEnabled,
                    intensityLevel = currentHapticIntensity
                )
            }
        }
    }

    val iconPillShape = GlassDialogDefaults.UnifiedPillShape
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassDialogDefaults.SearchBarHeight)
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(shape)
            .background(searchBarBgColor)
            .border(searchBarBorder, shape = shape)
            .clickable(
                interactionSource = pillInteractionSource,
                indication = null
            ) {
                HapticUtil.performAppHaptic(
                    context = context,
                    view = view,
                    enabled = currentHapticEnabled,
                    intensityLevel = currentHapticIntensity
                )
                focusRequester.requestFocus()
            }
            .padding(
                start = 6.dp,
                end = if (query.isNotEmpty()) 0.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(iconPillShape)
                .background(iconPillBgColor)
                .border(
                    border = searchBarBorder,
                    shape = iconPillShape
                )
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            val searchInputDesc = stringResource(R.string.settings_search_placeholder)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                interactionSource = textFieldInteractionSource,
                textStyle = TextStyle(
                    color = textColor,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        isSearchFocused = focusState.isFocused
                    }
                    .semantics { contentDescription = searchInputDesc }
                    .testTag("settings_search_input"),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_search_placeholder),
                                color = hintColor,
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
        if (query.isNotEmpty()) {
            val clearInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onClearClick,
                interactionSource = clearInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .pressScale(clearInteraction)
                    .testTag("btn_clear_settings_search")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconPillShape)
                        .background(iconPillBgColor)
                        .border(
                            border = searchBarBorder,
                            shape = iconPillShape
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.settings_search_clear),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSearchEmptyState(
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val glassProps = LocalGlassProperties.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_search_empty"),
        shape = GlassDialogDefaults.SearchEmptyStateShape,
        customBgColor = GlassDialogDefaults.cardBackgroundColor(),
        borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
        glowScale = 0.4f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_search_empty),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}
