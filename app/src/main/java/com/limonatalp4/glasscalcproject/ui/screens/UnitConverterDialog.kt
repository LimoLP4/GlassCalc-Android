package com.limonatalp4.glasscalcproject.ui.screens

import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRatesUiState
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.domain.converter.ConversionPair
import com.limonatalp4.glasscalcproject.domain.converter.UnitCategory
import com.limonatalp4.glasscalcproject.domain.converter.UnitConverter
import com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS
import com.limonatalp4.glasscalcproject.ui.components.DialogAnimatedContent
import com.limonatalp4.glasscalcproject.ui.components.GlassAutoCenterPillTabBar
import com.limonatalp4.glasscalcproject.ui.components.GlassCardContainer
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassHeaderIconButton
import com.limonatalp4.glasscalcproject.ui.components.GlassHeaderTitlePill
import com.limonatalp4.glasscalcproject.ui.components.GlassPillOptionContainer
import com.limonatalp4.glasscalcproject.ui.components.GlassPillTabItem
import com.limonatalp4.glasscalcproject.ui.components.GlassPrimaryActionPillButton
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.LiquidGlassMotion
import com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion
import com.limonatalp4.glasscalcproject.ui.components.UnitConverterSearchBar
import com.limonatalp4.glasscalcproject.ui.components.UnitSuggestionsDropdown
import com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberDialogTransitionController
import com.limonatalp4.glasscalcproject.ui.components.rememberEffectivePerformanceProfile
import com.limonatalp4.glasscalcproject.ui.components.splitSearchKeywords
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import kotlinx.coroutines.delay
import java.util.Locale

private val UNIT_CONVERTER_NUMBER_REGEX = Regex("""^[+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?$""")

private fun normalizeLocalizedNumber(raw: String): String {
    val compact = raw
        .trim()
        .replace('\u00A0', ' ')
        .replace(" ", "")
        .replace("−", "-")
    if (compact.isEmpty() || compact == "—") return compact
    val hasComma = compact.contains(',')
    val hasDot = compact.contains('.')
    return when {
        hasComma && hasDot -> {
            if (compact.lastIndexOf(',') > compact.lastIndexOf('.')) {
                compact.replace(".", "").replace(',', '.')
            } else {
                compact.replace(",", "")
            }
        }
        hasComma -> {
            if (compact.count { it == ',' } > 1) {
                compact.replace(",", "")
            } else {
                compact.replace(',', '.')
            }
        }
        compact.count { it == '.' } > 1 -> compact.replace(".", "")
        else -> compact
    }
}

internal fun parseUnitConverterInput(raw: String): Double? {
    val normalized = normalizeLocalizedNumber(raw)
    if (normalized.isEmpty() || normalized == "—") return null
    if (!UNIT_CONVERTER_NUMBER_REGEX.matches(normalized)) return null
    return normalized.toDoubleOrNull()
}

internal fun toggleUnitConverterInputSign(current: String): String {
    val trimmed = current.trim()
    return when {
        trimmed.startsWith("-") || trimmed.startsWith("−") -> trimmed.drop(1)
        trimmed.startsWith("+") -> "-${trimmed.drop(1)}"
        trimmed.isEmpty() -> "-"
        else -> "-$trimmed"
    }
}

internal fun formatConvertedValueForCalculator(convertedResult: String): String {
    return normalizeLocalizedNumber(convertedResult)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterDialog(
    onImportToCalculator: (String) -> Unit,
    onDismiss: () -> Unit,
    currencyRatesState: CurrencyRatesUiState = CurrencyRatesUiState(),
    onEnsureCurrencyRates: (Boolean) -> Unit = {},
    initialCategory: UnitCategory? = null,
    onBackPressed: (() -> Unit)? = null
) {
    val glassProps = LocalGlassProperties.current
    val colorScheme = MaterialTheme.colorScheme
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current

    fun triggerHaptic() {
        HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryIndex by rememberSaveable {
        mutableIntStateOf(
            initialCategory?.let { UnitCategory.entries.indexOf(it).takeIf { idx -> idx >= 0 } } ?: 0
        )
    }
    val categories = UnitCategory.entries
    val safeCategoryIndex = selectedCategoryIndex.coerceIn(0, categories.lastIndex)

    val currentCategory = categories[safeCategoryIndex]
    val conversionsInCategory = remember(currentCategory) {
        UnitConverter.CONVERSIONS.filter { it.category == currentCategory }
    }

    val configuration = LocalConfiguration.current
    val resources = LocalResources.current
    val localizedUnitSuggestions = remember(configuration, resources) {
        ALL_UNIT_ITEMS.map { item ->
            LocalizedUnitSuggestion(
                item = item,
                localizedName = resources.getString(item.nameResId),
                symbol = item.symbol,
                localizedKeywords = splitSearchKeywords(resources.getString(item.keywordsResId))
            )
        }
    }

    val filteredUnitSuggestions = remember(searchQuery, localizedUnitSuggestions) {
        if (searchQuery.trim().isEmpty()) {
            emptyList()
        } else {
            filterUnitSuggestions(searchQuery, localizedUnitSuggestions)
        }
    }

    var selectedPairKey by rememberSaveable {
        mutableStateOf(
            (initialCategory?.let { cat -> UnitConverter.CONVERSIONS.firstOrNull { it.category == cat } }
                ?: UnitConverter.CONVERSIONS.first()).let { "${it.category.name}:${it.unitFrom}:${it.unitTo}" }
        )
    }
    val selectedPair = UnitConverter.CONVERSIONS.firstOrNull {
        "${it.category.name}:${it.unitFrom}:${it.unitTo}" == selectedPairKey
    } ?: UnitConverter.CONVERSIONS.first()
    fun updateSelectedPair(pair: ConversionPair) {
        selectedPairKey = "${pair.category.name}:${pair.unitFrom}:${pair.unitTo}"
    }
    val currentPair = if (selectedPair in conversionsInCategory) {
        selectedPair
    } else {
        conversionsInCategory.firstOrNull() ?: selectedPair
    }

    var isForward by rememberSaveable { mutableStateOf(true) }
    var inputValue by rememberSaveable { mutableStateOf("1") }
    var showSystemsInfo by rememberSaveable { mutableStateOf(false) }
    var pairsAccordionOpen by rememberSaveable { mutableStateOf(false) }

    var appliedInitialCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(initialCategory) {
        if (initialCategory != null && appliedInitialCategoryName != initialCategory.name) {
            appliedInitialCategoryName = initialCategory.name
            val targetIdx = categories.indexOf(initialCategory)
            if (targetIdx >= 0) {
                selectedCategoryIndex = targetIdx
            }
            UnitConverter.CONVERSIONS.firstOrNull { it.category == initialCategory }?.let { firstPair ->
                updateSelectedPair(firstPair)
            }
            isForward = true
        } else if (initialCategory == null) {
            appliedInitialCategoryName = null
        }
    }

    fun selectUnitSuggestion(suggestion: LocalizedUnitSuggestion) {
        triggerHaptic()
        val targetCatIndex = categories.indexOf(suggestion.item.category)
        if (targetCatIndex >= 0) {
            selectedCategoryIndex = targetCatIndex
        }
        updateSelectedPair(suggestion.item.defaultPair)
        isForward = suggestion.item.symbol == suggestion.item.defaultPair.unitFrom
        searchQuery = ""
    }

    fun selectConversionPair(pair: ConversionPair) {
        triggerHaptic()
        updateSelectedPair(pair)
        val targetCatIndex = categories.indexOf(pair.category)
        if (targetCatIndex >= 0) {
            selectedCategoryIndex = targetCatIndex
        }
        searchQuery = ""
    }

    val fromUnit = if (isForward) currentPair.unitFrom else currentPair.unitTo
    val toUnit = if (isForward) currentPair.unitTo else currentPair.unitFrom

    LaunchedEffect(currentCategory) {
        if (currentCategory == UnitCategory.CURRENCY) {
            onEnsureCurrencyRates(false)
        }
    }

    val activeLocale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val convertedResult = remember(inputValue, currentPair, isForward, currencyRatesState.rates, activeLocale) {
        val num = parseUnitConverterInput(inputValue)
        if (num != null) {
            if (currentPair.category == UnitCategory.CURRENCY) {
                UnitConverter.convertCurrency(num, currentPair, isForward, currencyRatesState.rates, activeLocale)
            } else {
                UnitConverter.convert(num, currentPair, isForward, activeLocale)
            }
        } else {
            "—"
        }
    }

    val dialogBgColor = colorScheme.surfaceContainerHigh
    val onSurfaceColor = colorScheme.onSurface
    val primaryColor = colorScheme.primary
    val isTiefschwarz = glassProps.isTiefschwarz
    val isPureBlack = isTiefschwarz

    val dialogTransition = rememberDialogTransitionController(onDismiss)

    @Suppress("DEPRECATION")
    BasicAlertDialog(
        onDismissRequest = {
            if (onBackPressed != null) {
                dialogTransition.dismissWith(onBackPressed)
            } else {
                dialogTransition.dismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        modifier = Modifier.testTag("dialog_unit_converter")
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { dialogWindow ->
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }

        val imeDensity = LocalDensity.current
        val isImeVisible = WindowInsets.ime.getBottom(imeDensity) > 0
        val dialogTopPadding = if (isImeVisible) 8.dp else 16.dp
        val dialogBottomPadding = if (isImeVisible) 8.dp else 16.dp
        val dialogScrollState = rememberScrollState()

        Box(modifier = Modifier.fillMaxSize()) {
            // Transparent outside-tap scrim to dismiss dialog
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        dialogTransition.dismiss()
                    }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .union(WindowInsets.navigationBars)
                    )
                    .imePadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = dialogTopPadding,
                        bottom = dialogBottomPadding
                    ),
                contentAlignment = Alignment.Center
            ) {
                val maxDialogHeight = maxHeight * 0.9f
                DialogAnimatedContent(visibleState = dialogTransition.visibleState) {
                    GlassSurface(
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                            .heightIn(max = maxDialogHeight)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent()
                                    }
                                }
                            },
                        shape = GlassDialogDefaults.DialogShellShape,
                        customBgColor = GlassDialogDefaults.dialogShellBackgroundColor(glassProps),
                        borderStroke = GlassDialogDefaults.dialogShellGlassBorder(glassProps),
                        shadowElevation = 20.dp,
                        glowScale = 0.60f
                    ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(GlassDialogDefaults.dialogShellSheenBrush(glassProps))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isImeVisible) 14.dp else 20.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassHeaderTitlePill(
                                text = stringResource(R.string.title_converter),
                                glassProps = glassProps,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(end = 8.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val infoBtnBg by animateColorAsState(
                                    targetValue = if (showSystemsInfo) {
                                        GlassDialogDefaults.pillOptionBackgroundColor(selected = true)
                                    } else {
                                        GlassDialogDefaults.subtlePillBackgroundColor(glassProps)
                                    },
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    label = "converter_info_btn_bg"
                                )
                                val infoBtnTint by animateColorAsState(
                                    targetValue = MaterialTheme.colorScheme.primary,
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    label = "converter_info_btn_tint"
                                )
                                GlassHeaderIconButton(
                                    onClick = {
                                        triggerHaptic()
                                        if (!showSystemsInfo) {
                                            focusManager.clearFocus()
                                        }
                                        showSystemsInfo = !showSystemsInfo
                                    },
                                    icon = Icons.Default.Info,
                                    contentDescription = stringResource(R.string.converter_info_button_desc),
                                    glassProps = glassProps,
                                    shape = GlassDialogDefaults.PillShape,
                                    containerColor = infoBtnBg,
                                    borderStroke = if (showSystemsInfo) {
                                        GlassDialogDefaults.activeGlassBorderStroke(glassProps)
                                    } else {
                                        GlassDialogDefaults.hairlineBorderStroke(glassProps)
                                    },
                                    iconTint = infoBtnTint,
                                    modifier = Modifier.testTag("btn_converter_info")
                                )

                                GlassHeaderIconButton(
                                    onClick = {
                                        triggerHaptic()
                                        dialogTransition.dismiss()
                                    },
                                    icon = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.nav_close),
                                    glassProps = glassProps,
                                    shape = GlassDialogDefaults.PillShape,
                                    modifier = Modifier.testTag("btn_close_converter")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isImeVisible) 8.dp else 12.dp))

                        AnimatedContent(
                            targetState = showSystemsInfo,
                            transitionSpec = {
                                (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                    expandVertically(tween(220, easing = FastOutSlowInEasing))).togetherWith(
                                    fadeOut(tween(150, easing = FastOutLinearInEasing)) +
                                        shrinkVertically(tween(180, easing = FastOutLinearInEasing))
                                ).using(SizeTransform(clip = false))
                            },
                            label = "converter_info_toggle",
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        ) { isInfoVisible ->
                            if (isInfoVisible) {
                                SupportedSystemsInfoCard(
                                    isPureBlack = isPureBlack,
                                    onSurfaceColor = onSurfaceColor,
                                    primaryColor = primaryColor,
                                    glassProps = glassProps
                                )
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Liquid-Glass Einheiten-Suchleiste (direkt unter Titel und über Kategorie-Pill-Leiste)
                                    UnitConverterSearchBar(
                                        query = searchQuery,
                                        onQueryChange = { newValue ->
                                            searchQuery = newValue
                                        },
                                        onClearClick = {
                                            HapticUtil.performAppHaptic(
                                                context = context,
                                                view = view,
                                                enabled = hapticFeedbackEnabled,
                                                intensityLevel = hapticIntensity
                                            )
                                            searchQuery = ""
                                        },
                                        onSearchSubmit = {
                                            val firstMatch = filteredUnitSuggestions.firstOrNull()
                                            if (firstMatch != null) {
                                                selectUnitSuggestion(firstMatch)
                                            } else {
                                                triggerHaptic()
                                                searchQuery = ""
                                            }
                                        },
                                        isTiefschwarz = isTiefschwarz
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .clip(GlassDialogDefaults.ScrollViewportShape)
                                            .verticalScroll(dialogScrollState)
                                    ) {
                            // Dropdown-Vorschläge dezent direkt unter der Suchleiste
                            if (searchQuery.trim().isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                UnitSuggestionsDropdown(
                                    suggestions = filteredUnitSuggestions,
                                    onSelectSuggestion = { suggestion ->
                                        selectUnitSuggestion(suggestion)
                                    },
                                    isTiefschwarz = isTiefschwarz
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                // Horizontally Scrollable Pill-Design Segmented Control for Categories (mit Auto-Centering)
                val categoryTabs = remember {
                    listOf(
                        Triple(UnitCategory.LENGTH, Icons.Default.Straighten, R.string.cat_length),
                        Triple(UnitCategory.MASS, Icons.Default.FitnessCenter, R.string.cat_mass),
                        Triple(UnitCategory.TEMPERATURE, Icons.Default.Thermostat, R.string.cat_temp),
                        Triple(UnitCategory.VOLUME, Icons.Default.Opacity, R.string.cat_volume),
                        Triple(UnitCategory.DATA, Icons.Default.Storage, R.string.cat_data),
                        Triple(UnitCategory.TIME, Icons.Default.Schedule, R.string.cat_time),
                        Triple(UnitCategory.VOLTAGE, Icons.Default.Bolt, R.string.cat_voltage),
                        Triple(UnitCategory.CURRENT, Icons.Default.ElectricalServices, R.string.cat_current),
                        Triple(UnitCategory.POWER, Icons.Default.Power, R.string.cat_power),
                        Triple(UnitCategory.CHARGE, Icons.Default.BatteryChargingFull, R.string.cat_charge),
                        Triple(UnitCategory.ANGLE, Icons.Default.RotateRight, R.string.cat_angle),
                        Triple(UnitCategory.SPEED, Icons.Default.Speed, R.string.cat_speed),
                        Triple(UnitCategory.RESISTANCE, Icons.Default.SettingsInputComponent, R.string.cat_resistance),
                        Triple(UnitCategory.FREQUENCY, Icons.Default.GraphicEq, R.string.cat_frequency),
                        Triple(UnitCategory.DATA_RATE, Icons.Default.NetworkCheck, R.string.cat_data_rate),
                        Triple(UnitCategory.ENERGY, Icons.Default.LocalFireDepartment, R.string.cat_energy),
                        Triple(UnitCategory.PRESSURE, Icons.Default.Compress, R.string.cat_pressure),
                        Triple(UnitCategory.CURRENCY, Icons.Default.CurrencyExchange, R.string.cat_currency)
                    )
                }
                val categoryLabels = categoryTabs.map { (_, _, shortLabelRes) -> stringResource(shortLabelRes) }
                val categoryPillItems = remember(categoryLabels) {
                    categoryTabs.mapIndexed { index, (cat, icon, _) ->
                        GlassPillTabItem(
                            icon = icon,
                            label = categoryLabels[index],
                            testTag = "tab_cat_${cat.name}"
                        )
                    }
                }

                GlassAutoCenterPillTabBar(
                    items = categoryPillItems,
                    selectedIndex = safeCategoryIndex,
                    onSelectIndex = { index ->
                        val cat = categoryTabs[index].first
                        triggerHaptic()
                        searchQuery = ""
                        selectedCategoryIndex = index
                        updateSelectedPair(UnitConverter.CONVERSIONS.first { it.category == cat })
                        isForward = true
                    },
                    isTiefschwarz = isPureBlack,
                    glassProps = glassProps,
                    fillMaxWidth = true,
                    minTabHeight = 40.dp,
                    tabPadding = PaddingValues(vertical = 9.dp, horizontal = 12.dp),
                    labelFontSize = 11.5.sp,
                    activeIndicatorColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = true),
                    activeContentColor = MaterialTheme.colorScheme.primary,
                    inactiveContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
                    animationLabelPrefix = "cat"
                )

                Spacer(modifier = Modifier.height(14.dp))

                val tabPerfProfile = rememberEffectivePerformanceProfile()
                AnimatedContent(
                        targetState = safeCategoryIndex,
                        transitionSpec = {
                            LiquidGlassMotion.tabContentTransition(
                                forward = targetState > initialState,
                                perfProfile = tabPerfProfile
                            )
                        },
                        label = "cat_transition"
                    ) { targetIndex ->
                        val catToDisplay = categories[targetIndex]
                        val pairs = remember(catToDisplay) {
                            UnitConverter.CONVERSIONS.filter { it.category == catToDisplay }
                        }

                        UnitPairsAccordionCard(
                            title = stringResource(catToDisplay.stringResId),
                            expanded = pairsAccordionOpen,
                            onToggle = { pairsAccordionOpen = !pairsAccordionOpen },
                            isPureBlack = isPureBlack,
                            glassProps = glassProps,
                            triggerHaptic = ::triggerHaptic
                        ) {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                            ) {
                                items(pairs, key = { "${it.unitFrom}_${it.unitTo}" }) { pair ->
                                    val isSelected = pair == currentPair && targetIndex == safeCategoryIndex

                                    GlassPillOptionContainer(
                                        selected = isSelected,
                                        onClick = {
                                            triggerHaptic()
                                            updateSelectedPair(pair)
                                        },
                                        glassProps = glassProps,
                                        minHeight = GlassDialogDefaults.PillOptionMinHeight,
                                        contentPadding = GlassDialogDefaults.PillOptionPadding,
                                        animationLabel = "pair_${pair.unitFrom}_${pair.unitTo}",
                                        modifier = Modifier.testTag("pair_${pair.unitFrom}_${pair.unitTo}")
                                    ) { pairTextCol ->
                                        Text(
                                            text = stringResource(pair.labelResId),
                                            fontSize = 14.sp,
                                            lineHeight = 17.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = pairTextCol,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Conversion Box im Settings-Stil (großer harmonischer Radius + feiner BorderStroke)
                GlassCardContainer(
                    glassProps = glassProps,
                    shape = GlassDialogDefaults.LargeCardShape,
                    contentPadding = GlassDialogDefaults.CardContentPadding
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.converter_input_label, fromUnit),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            )

                            val swapInteraction = remember { MutableInteractionSource() }
                            GlassSurface(
                                shape = GlassDialogDefaults.PillShape,
                                customBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
                                borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                enableBorderGlow = false,
                                modifier = Modifier.pressScale(swapInteraction)
                            ) {
                                IconButton(
                                    onClick = {
                                        triggerHaptic()
                                        isForward = !isForward
                                    },
                                    interactionSource = swapInteraction,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_swap_units")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = stringResource(R.string.converter_swap_direction),
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Eingabefeld im vollen Pill-Shape (CircleShape) passend zu den Einstellungen
                        val inputFocusRequester = remember { FocusRequester() }
                        val inputPillInteraction = remember { MutableInteractionSource() }
                        val inputFieldInteraction = remember { MutableInteractionSource() }
                        val inputBringIntoView = remember { BringIntoViewRequester() }
                        var isInputFocused by remember { mutableStateOf(false) }
                        val inputImeBottomPx = WindowInsets.ime.getBottom(imeDensity)
                        val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
                        val currentHapticIntensity by rememberUpdatedState(hapticIntensity)

                        LaunchedEffect(isInputFocused, inputImeBottomPx) {
                            if (isInputFocused) {
                                delay(80)
                                inputBringIntoView.bringIntoView()
                            }
                        }

                        LaunchedEffect(inputFieldInteraction) {
                            inputFieldInteraction.interactions.collect { interaction ->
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

                        val inputBorderAccent = GlassDialogDefaults.borderAccentColor(glassProps)
                        val inputBorderColor by animateColorAsState(
                            targetValue = if (isInputFocused) {
                                inputBorderAccent.copy(alpha = 0.44f)
                            } else {
                                inputBorderAccent.copy(alpha = if (glassProps.isDark) 0.20f else 0.22f)
                            },
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            label = "converter_input_border"
                        )
                        val inputBgColor = GlassDialogDefaults.searchBarBackgroundColor(isPureBlack)
                        val inputTextColor = primaryColor

                        val isNegativeInput = inputValue.trimStart().let {
                            it.startsWith("-") || it.startsWith("−")
                        }
                        val showSignToggle = currentCategory != UnitCategory.CURRENCY || isNegativeInput

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .bringIntoViewRequester(inputBringIntoView)
                                .clip(GlassDialogDefaults.PillShape)
                                .background(inputBgColor)
                                .border(
                                    border = BorderStroke(
                                        width = if (isInputFocused) 1.dp else 0.75.dp,
                                        color = inputBorderColor
                                    ),
                                    shape = GlassDialogDefaults.PillShape
                                )
                                .clickable(
                                    interactionSource = inputPillInteraction,
                                    indication = null
                                ) {
                                    triggerHaptic()
                                    inputFocusRequester.requestFocus()
                                }
                                .padding(
                                    start = GlassDialogDefaults.PillHorizontalPadding,
                                    end = if (showSignToggle) 6.dp else GlassDialogDefaults.PillHorizontalPadding,
                                    top = if (showSignToggle) 2.dp else 12.dp,
                                    bottom = if (showSignToggle) 2.dp else 12.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(
                                            vertical = if (showSignToggle) 10.dp else 0.dp
                                        ),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    val inputValueCd = stringResource(R.string.cd_converter_input_value, fromUnit)
                                    BasicTextField(
                                        value = inputValue,
                                        onValueChange = { inputValue = it },
                                        singleLine = true,
                                        interactionSource = inputFieldInteraction,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        textStyle = TextStyle(
                                            color = inputTextColor,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        cursorBrush = SolidColor(primaryColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(inputFocusRequester)
                                            .onFocusChanged { focusState ->
                                                isInputFocused = focusState.isFocused
                                            }
                                            .semantics { contentDescription = inputValueCd }
                                            .testTag("input_converter_value")
                                    )
                                }
                            }
                            if (showSignToggle) {
                                Spacer(modifier = Modifier.width(4.dp))
                                val signToggleInteraction = remember { MutableInteractionSource() }
                                val signToggleCd = stringResource(R.string.cd_btn_toggle_sign)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = signToggleInteraction,
                                            indication = ripple(bounded = true),
                                            role = Role.Button
                                        ) {
                                            triggerHaptic()
                                            inputValue = toggleUnitConverterInputSign(inputValue)
                                        }
                                        .semantics { contentDescription = signToggleCd }
                                        .testTag("btn_converter_toggle_sign"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GlassSurface(
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 30.dp)
                                            .pressScale(signToggleInteraction),
                                        shape = GlassDialogDefaults.PillShape,
                                        customBgColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = isNegativeInput),
                                        borderStroke = if (isNegativeInput) {
                                            GlassDialogDefaults.activeGlassBorderStroke(glassProps)
                                        } else {
                                            GlassDialogDefaults.hairlineBorderStroke(glassProps)
                                        },
                                        enableBorderGlow = false
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "±",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = fromUnit,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = if (showSignToggle) {
                                    Modifier.padding(end = 10.dp)
                                } else {
                                    Modifier
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.converter_result_label, toUnit),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val resultDisplayText = "$convertedResult $toUnit"
                        val textMeasurer = rememberTextMeasurer()
                        val resultScrollState = rememberScrollState()

                        LaunchedEffect(resultDisplayText) {
                            resultScrollState.scrollTo(0)
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            val maxWidthPx = constraints.maxWidth
                            val currentTextStyle = LocalTextStyle.current
                            val baseResultStyle = currentTextStyle.copy(
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                textDirection = TextDirection.Ltr
                            )
                            val candidateFontSizes = listOf(28.sp, 24.sp, 20.sp, 17.sp, 15.sp)
                            val fontScale = LocalDensity.current.fontScale
                            val fittedFontSize = remember(resultDisplayText, maxWidthPx, textMeasurer, fontScale, baseResultStyle.fontFamily) {
                                candidateFontSizes.firstOrNull { candidateSize ->
                                    textMeasurer.measure(
                                        text = resultDisplayText,
                                        style = baseResultStyle.copy(fontSize = candidateSize),
                                        maxLines = 1,
                                        softWrap = false
                                    ).size.width <= maxWidthPx
                                } ?: 15.sp
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(resultScrollState)
                                ) {
                                    Text(
                                        text = resultDisplayText,
                                        fontSize = fittedFontSize,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor,
                                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                        textAlign = TextAlign.Start,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.testTag("text_converted_result")
                                    )
                                }
                            }
                        }

                        if (currentPair.category == UnitCategory.CURRENCY) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CurrencyRateStatusPill(
                                fromUnit = fromUnit,
                                toUnit = toUnit,
                                currentPair = currentPair,
                                isForward = isForward,
                                ratesState = currencyRatesState,
                                isPureBlack = isPureBlack,
                                glassProps = glassProps,
                                onRefresh = {
                                    triggerHaptic()
                                    onEnsureCurrencyRates(true)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Button to import converted value into calculator (voller Pill-Shape wie in den Einstellungen)
                // Unified primary action pill button (inverted accent scheme)
                val canImport = convertedResult != "—"
                GlassPrimaryActionPillButton(
                    text = stringResource(R.string.converter_import),
                    icon = Icons.Default.ContentCopy,
                    enabled = canImport,
                    onClick = {
                        triggerHaptic()
                        val cleaned = formatConvertedValueForCalculator(convertedResult)
                        if (cleaned.isNotEmpty() && cleaned != "—") {
                            onImportToCalculator(cleaned)
                            dialogTransition.dismiss()
                        }
                    },
                    testTag = "btn_import_converter"
                )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun UnitPairsAccordionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    isPureBlack: Boolean,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    triggerHaptic: () -> Unit,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val perfProfile = rememberEffectivePerformanceProfile()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = LiquidGlassMotion.chevronRotationSpec(perfProfile),
        label = "converter_pairs_chevron_rotation"
    )
    val cardInteraction = remember { MutableInteractionSource() }
    val pillInteraction = remember { MutableInteractionSource() }

    GlassCardContainer(
        glassProps = glassProps,
        shape = GlassDialogDefaults.SettingsCardShape,
        contentPadding = PaddingValues(start = 24.dp, end = 18.dp, top = 10.dp, bottom = 10.dp),
        onClick = {
            triggerHaptic()
            onToggle()
        },
        role = Role.Button,
        interactionSource = cardInteraction,
        modifier = Modifier.testTag("card_converter_pairs_accordion")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                IconButton(
                    onClick = {
                        triggerHaptic()
                        onToggle()
                    },
                    interactionSource = pillInteraction,
                    modifier = Modifier.testTag("btn_toggle_converter_pairs_accordion")
                ) {
                    GlassSurface(
                        shape = CircleShape,
                        customBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
                        borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                        enableBorderGlow = false,
                        modifier = Modifier
                            .size(36.dp)
                            .pressScale(pillInteraction)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = LiquidGlassMotion.accordionEnter(perfProfile),
                exit = LiquidGlassMotion.accordionExit(perfProfile)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, end = 6.dp, bottom = 6.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SupportedSystemsInfoCard(
    isPureBlack: Boolean,
    onSurfaceColor: Color,
    primaryColor: Color,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties
) {
    val contentScrollState = rememberScrollState()

    GlassCardContainer(
        glassProps = glassProps,
        shape = GlassDialogDefaults.SettingsCardShape,
        contentPadding = GlassDialogDefaults.SettingsCardContentPadding,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_converter_systems_info")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.converter_info_dialog_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GlassDialogDefaults.ScrollViewportShape)
                    .verticalScroll(contentScrollState)
            ) {
                Text(
                    text = stringResource(R.string.units_systems_detail),
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = primaryColor,
                    modifier = Modifier.testTag("text_converter_systems_detail")
                )
            }
        }
    }
}

@Composable
private fun CurrencyRateStatusPill(
    fromUnit: String,
    toUnit: String,
    currentPair: ConversionPair,
    isForward: Boolean,
    ratesState: CurrencyRatesUiState,
    isPureBlack: Boolean,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    onRefresh: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val refreshInteraction = remember { MutableInteractionSource() }
    val statusBg = GlassDialogDefaults.searchBarBackgroundColor(isPureBlack)
    val statusTextColor = colorScheme.primary

    GlassSurface(
        shape = GlassDialogDefaults.NestedPanelShape,
        customBgColor = statusBg,
        borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
        glowScale = 0.35f,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("currency_rate_status_pill")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ratesState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("currency_loading_indicator"),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.currency_loading),
                            fontSize = 12.sp,
                            color = statusTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (ratesState.hasRates) {
                        val activeLocale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
                        val unitRate = UnitConverter.convertCurrency(1.0, currentPair, isForward, ratesState.rates, activeLocale)
                        if (unitRate != "—") {
                            val dateLabel = ratesState.date.ifBlank { "—" }
                            val statusMessage = if (ratesState.isOfflineFallback) {
                                stringResource(R.string.currency_cached_offline, fromUnit, unitRate, toUnit, dateLabel)
                            } else {
                                stringResource(R.string.currency_rate_info, fromUnit, unitRate, toUnit, dateLabel)
                            }
                            Text(
                                text = statusMessage,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = statusTextColor,
                                modifier = Modifier.testTag("text_currency_rate_info")
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.currency_error),
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = colorScheme.error,
                                modifier = Modifier.testTag("text_currency_rate_error")
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.currency_error),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("text_currency_rate_error")
                        )
                    }
                }

                GlassSurface(
                    shape = CircleShape,
                    customBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                    enableBorderGlow = false,
                    modifier = Modifier.pressScale(refreshInteraction)
                ) {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !ratesState.isLoading,
                        interactionSource = refreshInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_refresh_currency_rates")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.currency_refresh_desc),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.currency_api_disclaimer),
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = statusTextColor.copy(alpha = 0.85f),
                    modifier = Modifier.testTag("text_currency_api_disclaimer")
                )
            }
        }
    }
}
