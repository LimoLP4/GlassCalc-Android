package com.limonatalp4.glasscalcproject.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import android.view.WindowManager
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.core.view.WindowCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.ColorUtils
import androidx.window.core.layout.WindowSizeClass
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.limonatalp4.glasscalcproject.data.model.AccentColorOption
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.model.Language
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.performance.PerformanceProfileState
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.ui.components.BorderGlowSettingsContent
import com.limonatalp4.glasscalcproject.ui.components.DialogAnimatedContent
import com.limonatalp4.glasscalcproject.ui.components.GlassAutoCenterPillTabBar
import com.limonatalp4.glasscalcproject.ui.components.GlassCardContainer
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassHeaderIconButton
import com.limonatalp4.glasscalcproject.ui.components.GlassHeaderTitlePill
import com.limonatalp4.glasscalcproject.ui.components.GlassPillOptionContainer
import com.limonatalp4.glasscalcproject.ui.components.GlassPillTabItem
import com.limonatalp4.glasscalcproject.ui.components.GlassPrimaryActionPillButton
import com.limonatalp4.glasscalcproject.ui.components.GlassSettingsSwitch
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.LiquidGlassMotion
import com.limonatalp4.glasscalcproject.ui.components.SettingsDevCard
import com.limonatalp4.glasscalcproject.ui.components.SettingsHelpCard
import com.limonatalp4.glasscalcproject.ui.components.SettingsInfoCard
import com.limonatalp4.glasscalcproject.ui.components.SettingsSearchBar
import com.limonatalp4.glasscalcproject.ui.components.SettingsSearchEmptyState
import com.limonatalp4.glasscalcproject.ui.components.SettingsSearchVisibility
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberDialogTransitionController
import com.limonatalp4.glasscalcproject.ui.components.rememberEffectivePerformanceProfile
import com.limonatalp4.glasscalcproject.ui.components.rememberSettingsSearchVisibility
import com.limonatalp4.glasscalcproject.ui.components.resolveDynamicBackgroundScrimColor
import com.limonatalp4.glasscalcproject.service.GlassCalcTileService
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.resolveAccentSwatchColor
import com.limonatalp4.glasscalcproject.ui.util.HapticMotorType
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperHelper
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperStatus
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    currentTheme: AppTheme,
    currentAccentColor: Int? = null,
    recentAccentColors: List<Int> = emptyList(),
    accentHexInput: String = "",
    isAccentHexInvalid: Boolean = false,
    currentAppIcon: AppIconOption = AppIconOption.CLASSIC,
    customBackgroundUri: String? = null,
    useSystemLiveWallpaper: Boolean = false,
    liveWallpaperStatus: SystemLiveWallpaperStatus? = null,
    suggestedBackgroundAccentColor: Int? = null,
    backgroundDominantColor: Int? = null,
    autoWallpaperAccentEnabled: Boolean = false,
    isBackgroundImageLoading: Boolean = false,
    backgroundScrimAlpha: Float = GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA,
    borderGlowMode: BorderGlowMode = BorderGlowMode.AURORA,
    borderGlowIntensity: Float = GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY,
    borderGlowSpeed: Float = GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED,
    currentDisplayFont: DisplayFont = DisplayFont.SYSTEM_DEFAULT,
    customFontPath: String? = null,
    customFontName: String? = null,
    customFontFamily: FontFamily? = null,
    currentLanguage: String,
    effectiveApiLevel: Int,
    currentAngleMode: AngleMode,
    onSelectLanguage: (String) -> Unit,
    windowSizeClass: WindowSizeClass?,
    simulatedApiEnabled: Boolean,
    simulatedApiLevel: Int,
    hapticFeedbackEnabled: Boolean,
    hapticIntensity: Int = 5,
    autoResultEnabled: Boolean,
    copyOnEqualsEnabled: Boolean = false,
    currencySyncEnabled: Boolean = true,
    currencySyncIntervalHours: Int = 24,
    performanceProfile: PerformanceProfileState = PerformanceManager.resolveProfile(
        hardwareTier = PerformanceTier.MID_RANGE,
        isManualOverride = false,
        manualTier = PerformanceTier.MID_RANGE,
        effectiveApiLevel = effectiveApiLevel
    ),
    hardwareTotalRamMb: Long = 0L,
    hardwareCpuCores: Int = 4,
    lifecycleStatus: String,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectAccentColor: (Int?, Int?) -> Unit = { _, _ -> },
    onAccentHexChanged: (String) -> Unit = {},
    onSelectAppIcon: (AppIconOption) -> Unit = {},
    onSelectDisplayFont: (DisplayFont) -> Unit = {},
    onImportCustomFont: (Uri) -> Unit = {},
    onDeleteCustomFont: () -> Unit = {},
    onPickBackgroundImage: (Uri) -> Unit = {},
    onToggleSystemLiveWallpaper: (Boolean) -> Unit = {},
    onApplySuggestedAccentColor: () -> Unit = {},
    onDismissSuggestedAccentColor: () -> Unit = {},
    onClearBackgroundImage: () -> Unit = {},
    onBackgroundScrimAlphaChange: (Float) -> Unit = {},
    onToggleAutoWallpaperAccent: (Boolean) -> Unit = {},
    onSelectBorderGlowMode: (BorderGlowMode) -> Unit = {},
    onBorderGlowIntensityChange: (Float) -> Unit = {},
    onBorderGlowSpeedChange: (Float) -> Unit = {},
    onSelectAngleMode: (AngleMode) -> Unit,
    onSetSimulatedApi: (Boolean, Int) -> Unit,
    onSetPerformanceProfile: (Boolean, PerformanceTier) -> Unit = { _, _ -> },
    onToggleHapticFeedback: (Boolean) -> Unit,
    onSetHapticIntensity: (Int) -> Unit = {},
    onToggleAutoResult: (Boolean) -> Unit,
    onToggleCopyOnEquals: (Boolean) -> Unit = {},
    onToggleCurrencySync: (Boolean) -> Unit = {},
    onSetCurrencySyncIntervalHours: (Int) -> Unit = {},
    onSimulateBackground: () -> Unit,
    onTestCrashProtection: () -> Unit,
    onResetApp: () -> Unit,
    onDismiss: () -> Unit,
    onBackPressed: (() -> Unit)? = null
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val glassProps = LocalGlassProperties.current
    val colorScheme = MaterialTheme.colorScheme
    val config = LocalConfiguration.current
    val context = LocalContext.current
    val view = LocalView.current

    fun triggerHaptic() {
        HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
    }

    var showResetConfirmDialog by rememberSaveable { mutableStateOf(false) }
    val realDeviceApi = Build.VERSION.SDK_INT
    val sliderMin = 26f
    val sliderMax = realDeviceApi.toFloat().coerceAtLeast(sliderMin)
    val sliderSteps = if (sliderMax > sliderMin) (sliderMax - sliderMin).toInt() - 1 else 0

    var isDraggingApi by remember { mutableStateOf(false) }
    var currentSliderApi by remember {
        mutableFloatStateOf(simulatedApiLevel.toFloat().coerceIn(sliderMin, sliderMax))
    }
    LaunchedEffect(simulatedApiLevel, sliderMax, isDraggingApi) {
        if (!isDraggingApi) {
            currentSliderApi = simulatedApiLevel.toFloat().coerceIn(sliderMin, sliderMax)
        }
    }

    // Accordion expansion states for Design, Units & Language tabs
    var themeAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var accentColorAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var borderGlowAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var appIconAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var fontAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var backgroundAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var qsTileAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var angleModeAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var languageAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var helpArithmeticOpen by rememberSaveable { mutableStateOf(false) }
    var helpTrigOpen by rememberSaveable { mutableStateOf(false) }
    var helpLogOpen by rememberSaveable { mutableStateOf(false) }
    var helpCalculusOpen by rememberSaveable { mutableStateOf(false) }
    var helpConstantsOpen by rememberSaveable { mutableStateOf(false) }
    var helpGraphOpen by rememberSaveable { mutableStateOf(false) }
    var helpConverterOpen by rememberSaveable { mutableStateOf(false) }
    var helpHistoryOpen by rememberSaveable { mutableStateOf(false) }
    var helpInputOpen by rememberSaveable { mutableStateOf(false) }
    var helpWidgetsOpen by rememberSaveable { mutableStateOf(false) }
    var helpDesignOpen by rememberSaveable { mutableStateOf(false) }
    var helpTipsOpen by rememberSaveable { mutableStateOf(false) }
    var selectedAppIconPreview by rememberSaveable(currentAppIcon) { mutableStateOf(currentAppIcon) }

    // Accordion expansion states for Info tab
    var legalNoticesAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var apacheAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var sqlCipherAccordionOpen by rememberSaveable { mutableStateOf(false) }

    // Accordion expansion states for Developer tab
    var devSystemApiAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var devHapticAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var devCurrencyUpdatesAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var devBehaviorAccordionOpen by rememberSaveable { mutableStateOf(false) }
    var devStorageAccordionOpen by rememberSaveable { mutableStateOf(false) }

    val effectiveApi = if (simulatedApiEnabled) simulatedApiLevel else Build.VERSION.SDK_INT
    val isTiefschwarz = glassProps.isTiefschwarz
    val searchVisibility = rememberSettingsSearchVisibility(
        query = searchQuery,
        effectiveApiLevel = effectiveApi,
        isMaterialYouActive = glassProps.isMaterialYou
    )
    val isSearchActive = searchQuery.trim().isNotEmpty()
    var preSearchTab by rememberSaveable { mutableIntStateOf(0) }
    var wasSearchActive by rememberSaveable { mutableStateOf(false) }
    var clearedByTabTap by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(searchQuery, searchVisibility.bestTabIndex) {
        if (isSearchActive) {
            if (!wasSearchActive) {
                clearedByTabTap = false
                preSearchTab = selectedTab
                wasSearchActive = true
            }
            searchVisibility.bestTabIndex?.let { selectedTab = it }
        } else if (wasSearchActive) {
            wasSearchActive = false
            if (!clearedByTabTap) {
                selectedTab = preSearchTab
            }
            clearedByTabTap = false
        }
    }

    val dialogTransition = rememberDialogTransitionController(onDismiss)
    val coroutineScope = rememberCoroutineScope()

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
        modifier = Modifier.testTag("dialog_settings")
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
        val isLandscape = config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val pinTabBar = !(isLandscape && isImeVisible)
        val dialogTopPadding = if (isImeVisible) 8.dp else 16.dp
        val dialogBottomPadding = if (isImeVisible) 8.dp else 16.dp
        val dialogScrollState = rememberScrollState()

        LaunchedEffect(selectedTab) {
            dialogScrollState.scrollTo(0)
        }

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
                                text = stringResource(R.string.title_settings),
                                glassProps = glassProps,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(end = 8.dp)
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
                                modifier = Modifier.testTag("btn_close_settings")
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isImeVisible) 8.dp else 12.dp))

                        // Liquid-Glass Settings Search Bar (direkt unter Titel "Einstellungen" und über Pill-Leiste)
                        SettingsSearchBar(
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
                            isTiefschwarz = isTiefschwarz
                        )

                        Spacer(modifier = Modifier.height(if (isImeVisible) 8.dp else 12.dp))

                        val currentIsSearchActive by rememberUpdatedState(isSearchActive)
                        val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
                        val currentHapticIntensity by rememberUpdatedState(hapticIntensity)
                        val handleTabSelect = remember(context, view) {
                            { index: Int ->
                                HapticUtil.performAppHaptic(
                                    context,
                                    view,
                                    currentHapticEnabled,
                                    currentHapticIntensity
                                )
                                if (currentIsSearchActive) {
                                    clearedByTabTap = true
                                }
                                selectedTab = index
                                searchQuery = ""
                            }
                        }

                        if (pinTabBar) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                SettingsTabBar(
                                    selectedTab = selectedTab,
                                    isTiefschwarz = isTiefschwarz,
                                    colorScheme = colorScheme,
                                    onSelectTab = handleTabSelect
                                )
                            }
                            Spacer(modifier = Modifier.height(if (isImeVisible) 10.dp else 16.dp))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(GlassDialogDefaults.ScrollViewportShape)
                                .verticalScroll(dialogScrollState)
                        ) {
                            if (!pinTabBar) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SettingsTabBar(
                                        selectedTab = selectedTab,
                                        isTiefschwarz = isTiefschwarz,
                                        colorScheme = colorScheme,
                                        onSelectTab = handleTabSelect
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                if (isSearchActive && !searchVisibility.hasAnyMatch) {
                    SettingsSearchEmptyState(
                        isTiefschwarz = isTiefschwarz
                    )
                } else {
                    val tabPerfProfile = rememberEffectivePerformanceProfile()
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            LiquidGlassMotion.tabContentTransition(
                                forward = targetState > initialState,
                                perfProfile = tabPerfProfile
                            )
                        },
                        label = "tab_transition",
                        modifier = Modifier.fillMaxWidth()
                    ) { targetTab ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            when (targetTab) {
                                0 -> AppearanceSection(
                                    currentTheme = currentTheme,
                                    currentAccentColor = currentAccentColor,
                                    recentAccentColors = recentAccentColors,
                                    accentHexInput = accentHexInput,
                                    isAccentHexInvalid = isAccentHexInvalid,
                                    currentAppIcon = selectedAppIconPreview,
                                    currentDisplayFont = currentDisplayFont,
                                    customFontPath = customFontPath,
                                    customFontName = customFontName,
                                    customFontFamily = customFontFamily,
                                    customBackgroundUri = customBackgroundUri,
                                    useSystemLiveWallpaper = useSystemLiveWallpaper,
                                    liveWallpaperStatus = liveWallpaperStatus,
                                    suggestedBackgroundAccentColor = suggestedBackgroundAccentColor,
                                    backgroundDominantColor = backgroundDominantColor,
                                    autoWallpaperAccentEnabled = autoWallpaperAccentEnabled,
                                    isBackgroundImageLoading = isBackgroundImageLoading,
                                    backgroundScrimAlpha = backgroundScrimAlpha,
                                    borderGlowMode = borderGlowMode,
                                    borderGlowIntensity = borderGlowIntensity,
                                    borderGlowSpeed = borderGlowSpeed,
                                    effectiveApiLevel = effectiveApiLevel,
                                    isTiefschwarz = isTiefschwarz,
                                    colorScheme = colorScheme,
                                    glassProps = glassProps,
                                    themeAccordionOpen = isSearchActive || themeAccordionOpen,
                                    accentColorAccordionOpen = isSearchActive || accentColorAccordionOpen,
                                    borderGlowAccordionOpen = isSearchActive || borderGlowAccordionOpen,
                                    appIconAccordionOpen = isSearchActive || appIconAccordionOpen,
                                    fontAccordionOpen = isSearchActive || fontAccordionOpen,
                                    backgroundAccordionOpen = isSearchActive || backgroundAccordionOpen,
                                    qsTileAccordionOpen = isSearchActive || qsTileAccordionOpen,
                                    onToggleThemeAccordion = { themeAccordionOpen = !themeAccordionOpen },
                                    onToggleAccentColorAccordion = { accentColorAccordionOpen = !accentColorAccordionOpen },
                                    onToggleBorderGlowAccordion = { borderGlowAccordionOpen = !borderGlowAccordionOpen },
                                    onToggleAppIconAccordion = { appIconAccordionOpen = !appIconAccordionOpen },
                                    onToggleFontAccordion = { fontAccordionOpen = !fontAccordionOpen },
                                    onToggleBackgroundAccordion = { backgroundAccordionOpen = !backgroundAccordionOpen },
                                    onToggleQsTileAccordion = { qsTileAccordionOpen = !qsTileAccordionOpen },
                                    onSelectTheme = onSelectTheme,
                                    onSelectAccentColor = onSelectAccentColor,
                                    onAccentHexChanged = onAccentHexChanged,
                                    onSelectBorderGlowMode = onSelectBorderGlowMode,
                                    onBorderGlowIntensityChange = onBorderGlowIntensityChange,
                                    onBorderGlowSpeedChange = onBorderGlowSpeedChange,
                                    onSelectAppIcon = { icon ->
                                        selectedAppIconPreview = icon
                                        onSelectAppIcon(icon)
                                    },
                                    onSelectDisplayFont = onSelectDisplayFont,
                                    onImportCustomFont = onImportCustomFont,
                                    onDeleteCustomFont = onDeleteCustomFont,
                                    onPickBackgroundImage = onPickBackgroundImage,
                                    onToggleSystemLiveWallpaper = onToggleSystemLiveWallpaper,
                                    onApplySuggestedAccentColor = onApplySuggestedAccentColor,
                                    onDismissSuggestedAccentColor = onDismissSuggestedAccentColor,
                                    onClearBackgroundImage = onClearBackgroundImage,
                                    onBackgroundScrimAlphaChange = onBackgroundScrimAlphaChange,
                                    onToggleAutoWallpaperAccent = onToggleAutoWallpaperAccent,
                                    triggerHaptic = ::triggerHaptic,
                                    visibleThemes = searchVisibility.matchingThemes,
                                    showAccentColorCard = searchVisibility.showAccentColorCard && !glassProps.isMaterialYou,
                                    showBorderGlowCard = searchVisibility.showBorderGlowCard,
                                    isMaterialYouActive = glassProps.isMaterialYou,
                                    visibleAppIcons = searchVisibility.matchingAppIcons,
                                    showFontCard = searchVisibility.showFontCard,
                                    showBackgroundImageCard = searchVisibility.showBackgroundImageCard,
                                    showQsTileCard = searchVisibility.showQsTileCard
                                )
                                1 -> HelpSection(
                                    isTiefschwarz = isTiefschwarz,
                                    colorScheme = colorScheme,
                                    glassProps = glassProps,
                                    orderedHelpCards = searchVisibility.orderedHelpCards,
                                    arithmeticOpen = isSearchActive || helpArithmeticOpen,
                                    trigOpen = isSearchActive || helpTrigOpen,
                                    logOpen = isSearchActive || helpLogOpen,
                                    calculusOpen = isSearchActive || helpCalculusOpen,
                                    constantsOpen = isSearchActive || helpConstantsOpen,
                                    graphOpen = isSearchActive || helpGraphOpen,
                                    converterOpen = isSearchActive || helpConverterOpen,
                                    historyOpen = isSearchActive || helpHistoryOpen,
                                    inputOpen = isSearchActive || helpInputOpen,
                                    widgetsOpen = isSearchActive || helpWidgetsOpen,
                                    designOpen = isSearchActive || helpDesignOpen,
                                    tipsOpen = isSearchActive || helpTipsOpen,
                                    onToggleArithmetic = { helpArithmeticOpen = !helpArithmeticOpen },
                                    onToggleTrig = { helpTrigOpen = !helpTrigOpen },
                                    onToggleLog = { helpLogOpen = !helpLogOpen },
                                    onToggleCalculus = { helpCalculusOpen = !helpCalculusOpen },
                                    onToggleConstants = { helpConstantsOpen = !helpConstantsOpen },
                                    onToggleGraph = { helpGraphOpen = !helpGraphOpen },
                                    onToggleConverter = { helpConverterOpen = !helpConverterOpen },
                                    onToggleHistory = { helpHistoryOpen = !helpHistoryOpen },
                                    onToggleInput = { helpInputOpen = !helpInputOpen },
                                    onToggleWidgets = { helpWidgetsOpen = !helpWidgetsOpen },
                                    onToggleDesign = { helpDesignOpen = !helpDesignOpen },
                                    onToggleTips = { helpTipsOpen = !helpTipsOpen },
                                    triggerHaptic = ::triggerHaptic
                                )
                                2 -> LanguageSection(
                                    currentLanguage = currentLanguage,
                                    isTiefschwarz = isTiefschwarz,
                                    colorScheme = colorScheme,
                                    glassProps = glassProps,
                                    languageAccordionOpen = isSearchActive || languageAccordionOpen,
                                    onToggleLanguageAccordion = { languageAccordionOpen = !languageAccordionOpen },
                                    onSelectLanguage = onSelectLanguage,
                                    onDismiss = dialogTransition.dismiss,
                                    triggerHaptic = ::triggerHaptic,
                                    coroutineScope = coroutineScope,
                                    onSetDismissing = { if (it) dialogTransition.dismiss() },
                                    visibleLanguages = searchVisibility.matchingLanguages
                                )
                                3 -> InformationSection(
                                    isTiefschwarz = isTiefschwarz,
                                    colorScheme = colorScheme,
                                    glassProps = glassProps,
                                    legalNoticesAccordionOpen = isSearchActive || legalNoticesAccordionOpen,
                                    apacheAccordionOpen = apacheAccordionOpen,
                                    sqlCipherAccordionOpen = sqlCipherAccordionOpen,
                                    onToggleLegalNotices = { legalNoticesAccordionOpen = !legalNoticesAccordionOpen },
                                    onToggleApache = { apacheAccordionOpen = !apacheAccordionOpen },
                                    onToggleSqlCipher = { sqlCipherAccordionOpen = !sqlCipherAccordionOpen },
                                    triggerHaptic = ::triggerHaptic,
                                    context = context,
                                    searchVisibility = searchVisibility,
                                    isSearchActive = isSearchActive
                                )
                                4 -> DeveloperOptionsSection(
                                    windowSizeClass = windowSizeClass,
                                    simulatedApiEnabled = simulatedApiEnabled,
                                    effectiveApi = effectiveApi,
                                    realDeviceApi = realDeviceApi,
                                    currentSliderApi = currentSliderApi,
                                    sliderMin = sliderMin,
                                    sliderMax = sliderMax,
                                    sliderSteps = sliderSteps,
                                    hapticFeedbackEnabled = hapticFeedbackEnabled,
                                    hapticIntensity = hapticIntensity,
                                    currencySyncEnabled = currencySyncEnabled,
                                    currencySyncIntervalHours = currencySyncIntervalHours,
                                    autoResultEnabled = autoResultEnabled,
                                    copyOnEqualsEnabled = copyOnEqualsEnabled,
                                    performanceProfile = performanceProfile,
                                    hardwareTotalRamMb = hardwareTotalRamMb,
                                    hardwareCpuCores = hardwareCpuCores,
                                    lifecycleStatus = lifecycleStatus,
                                    isTiefschwarz = isTiefschwarz,
                                    colorScheme = colorScheme,
                                    systemApiAccordionOpen = isSearchActive || devSystemApiAccordionOpen,
                                    hapticAccordionOpen = isSearchActive || devHapticAccordionOpen,
                                    currencyUpdatesAccordionOpen = isSearchActive || devCurrencyUpdatesAccordionOpen,
                                    behaviorAccordionOpen = isSearchActive || devBehaviorAccordionOpen,
                                    storageAccordionOpen = isSearchActive || devStorageAccordionOpen,
                                    onToggleSystemApiAccordion = { devSystemApiAccordionOpen = !devSystemApiAccordionOpen },
                                    onToggleHapticAccordion = { devHapticAccordionOpen = !devHapticAccordionOpen },
                                    onToggleCurrencyUpdatesAccordion = { devCurrencyUpdatesAccordionOpen = !devCurrencyUpdatesAccordionOpen },
                                    onToggleBehaviorAccordion = { devBehaviorAccordionOpen = !devBehaviorAccordionOpen },
                                    onToggleStorageAccordion = { devStorageAccordionOpen = !devStorageAccordionOpen },
                                    onSetSimulatedApi = onSetSimulatedApi,
                                    onSetPerformanceProfile = onSetPerformanceProfile,
                                    onToggleHapticFeedback = onToggleHapticFeedback,
                                    onSetHapticIntensity = onSetHapticIntensity,
                                    onToggleCurrencySync = onToggleCurrencySync,
                                    onSetCurrencySyncIntervalHours = onSetCurrencySyncIntervalHours,
                                    onToggleAutoResult = onToggleAutoResult,
                                    onToggleCopyOnEquals = onToggleCopyOnEquals,
                                    onSimulateBackground = onSimulateBackground,
                                    onTestCrashProtection = onTestCrashProtection,
                                    onResetAppRequest = { showResetConfirmDialog = true },
                                    triggerHaptic = ::triggerHaptic,
                                    context = context,
                                    onSliderValueChange = { currentSliderApi = it },
                                    onSliderDraggingChange = { isDraggingApi = it },
                                    searchVisibility = searchVisibility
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

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            icon = { Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = colorScheme.error) },
            title = { Text(stringResource(R.string.dialog_reset_title), color = colorScheme.primary) },
            text = { Text(stringResource(R.string.dialog_reset_text), color = colorScheme.primary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        triggerHaptic()
                        showResetConfirmDialog = false
                        onResetApp()
                        dialogTransition.dismiss()
                    },
                    modifier = Modifier.testTag("btn_confirm_reset")
                ) {
                    Text(stringResource(R.string.dialog_reset_confirm), color = colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    triggerHaptic()
                    showResetConfirmDialog = false
                }) {
                    Text(stringResource(R.string.dialog_reset_cancel), color = colorScheme.primary)
                }
            }
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection(
    currentTheme: AppTheme,
    currentAccentColor: Int?,
    recentAccentColors: List<Int> = emptyList(),
    accentHexInput: String,
    isAccentHexInvalid: Boolean,
    currentAppIcon: AppIconOption,
    currentDisplayFont: DisplayFont = DisplayFont.SYSTEM_DEFAULT,
    customFontPath: String? = null,
    customFontName: String? = null,
    customFontFamily: FontFamily? = null,
    customBackgroundUri: String?,
    useSystemLiveWallpaper: Boolean = false,
    liveWallpaperStatus: SystemLiveWallpaperStatus? = null,
    suggestedBackgroundAccentColor: Int? = null,
    backgroundDominantColor: Int? = null,
    autoWallpaperAccentEnabled: Boolean = false,
    isBackgroundImageLoading: Boolean = false,
    backgroundScrimAlpha: Float,
    borderGlowMode: BorderGlowMode = BorderGlowMode.AURORA,
    borderGlowIntensity: Float = GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY,
    borderGlowSpeed: Float = GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED,
    effectiveApiLevel: Int,
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    themeAccordionOpen: Boolean,
    accentColorAccordionOpen: Boolean,
    borderGlowAccordionOpen: Boolean = false,
    appIconAccordionOpen: Boolean,
    fontAccordionOpen: Boolean = false,
    backgroundAccordionOpen: Boolean,
    qsTileAccordionOpen: Boolean,
    onToggleThemeAccordion: () -> Unit,
    onToggleAccentColorAccordion: () -> Unit,
    onToggleBorderGlowAccordion: () -> Unit = {},
    onToggleAppIconAccordion: () -> Unit,
    onToggleFontAccordion: () -> Unit = {},
    onToggleBackgroundAccordion: () -> Unit,
    onToggleQsTileAccordion: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectAccentColor: (Int?, Int?) -> Unit,
    onAccentHexChanged: (String) -> Unit,
    onSelectBorderGlowMode: (BorderGlowMode) -> Unit = {},
    onBorderGlowIntensityChange: (Float) -> Unit = {},
    onBorderGlowSpeedChange: (Float) -> Unit = {},
    onSelectAppIcon: (AppIconOption) -> Unit,
    onSelectDisplayFont: (DisplayFont) -> Unit = {},
    onImportCustomFont: (Uri) -> Unit = {},
    onDeleteCustomFont: () -> Unit = {},
    onPickBackgroundImage: (Uri) -> Unit,
    onToggleSystemLiveWallpaper: (Boolean) -> Unit = {},
    onApplySuggestedAccentColor: () -> Unit = {},
    onDismissSuggestedAccentColor: () -> Unit = {},
    onClearBackgroundImage: () -> Unit,
    onBackgroundScrimAlphaChange: (Float) -> Unit,
    onToggleAutoWallpaperAccent: (Boolean) -> Unit = {},
    triggerHaptic: () -> Unit,
    visibleThemes: List<AppTheme> = AppTheme.entries,
    showAccentColorCard: Boolean = true,
    showBorderGlowCard: Boolean = true,
    isMaterialYouActive: Boolean = false,
    visibleAppIcons: List<AppIconOption> = AppIconOption.entries,
    showFontCard: Boolean = true,
    showBackgroundImageCard: Boolean = true,
    showQsTileCard: Boolean = true
) {
    val context = LocalContext.current
    val matchedPreset = AccentColorOption.findPresetOrNull(currentAccentColor)
    val defaultSwatchColorArgb = remember(glassProps.isDark) {
        resolveAccentSwatchColor(colorArgb = null, isDark = glassProps.isDark).toArgb()
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportCustomFont(uri)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (visibleThemes.isNotEmpty()) {
            SettingsAccordionCard(
                title = stringResource(id = R.string.theme_accordion_title),
                expanded = themeAccordionOpen,
                onToggle = onToggleThemeAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_theme_accordion",
                toggleButtonTestTag = "btn_toggle_theme_accordion",
                chevronLabel = "theme_chevron_rotation"
            ) {
                visibleThemes.forEach { themeOption ->
                    val isMaterialYou = themeOption == AppTheme.MATERIAL_YOU
                    val isSupported = !isMaterialYou || effectiveApiLevel >= 31
                    val isSelected = currentTheme == themeOption && isSupported

                    val themeLabel = when (themeOption) {
                        AppTheme.MATERIAL_YOU -> stringResource(id = R.string.theme_material_you)
                        AppTheme.AUTOMATIC -> stringResource(id = R.string.theme_automatic)
                        AppTheme.WHITE_MODE -> stringResource(id = R.string.theme_white_mode)
                        AppTheme.STANDARD_DARK -> stringResource(id = R.string.theme_standard_dark)
                        AppTheme.DARK_MODE -> stringResource(id = R.string.theme_dark_mode)
                    }
                    val amoledDesc = if (themeOption == AppTheme.DARK_MODE) {
                        stringResource(id = R.string.theme_amoled_desc)
                    } else null
                    val unsupportedError = if (!isSupported) {
                        stringResource(id = R.string.theme_material_you_unsupported, effectiveApiLevel)
                    } else null

                    SettingsPillOption(
                        selected = isSelected,
                        onClick = {
                            triggerHaptic()
                            onSelectTheme(themeOption)
                        },
                        title = themeLabel,
                        description = amoledDesc,
                        errorText = unsupportedError,
                        enabled = isSupported,
                        glassProps = glassProps,
                        testTag = "radio_theme_${themeOption.name}",
                        descriptionTestTag = if (amoledDesc != null) "text_theme_amoled_desc" else null,
                        errorTestTag = if (unsupportedError != null) "text_material_you_unsupported" else null
                    )
                }
            }
        }

        if (showFontCard) {
            SettingsAccordionCard(
                title = stringResource(id = R.string.font_accordion_title),
                expanded = fontAccordionOpen,
                onToggle = onToggleFontAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_font_accordion",
                toggleButtonTestTag = "btn_toggle_font_accordion",
                chevronLabel = "font_chevron_rotation"
            ) {
                Text(
                    text = stringResource(id = R.string.font_desc),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colorScheme.primary
                )

                SettingsGlassCard(
                    glassProps = glassProps,
                    shape = GlassDialogDefaults.NestedPanelShape
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = stringResource(id = R.string.font_preview_sample),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = currentDisplayFont.toFontFamily(customFontFamily),
                            color = colorScheme.primary,
                            modifier = Modifier.testTag("text_font_preview")
                        )
                    }
                }

                // Standard-Systemschriftarten
                listOf(
                    DisplayFont.SYSTEM_DEFAULT,
                    DisplayFont.MONOSPACE,
                    DisplayFont.SERIF
                ).forEach { fontOption ->
                    SettingsPillOption(
                        selected = currentDisplayFont == fontOption,
                        onClick = {
                            triggerHaptic()
                            onSelectDisplayFont(fontOption)
                        },
                        title = stringResource(id = fontOption.labelResId),
                        fontFamily = fontOption.toFontFamily(),
                        glassProps = glassProps,
                        testTag = "radio_font_${fontOption.name}"
                    )
                }

                // Eigene Schriftart (falls importiert)
                if (!customFontPath.isNullOrBlank()) {
                    SettingsPillOption(
                        selected = currentDisplayFont == DisplayFont.CUSTOM,
                        onClick = {
                            triggerHaptic()
                            onSelectDisplayFont(DisplayFont.CUSTOM)
                        },
                        title = customFontName ?: stringResource(id = R.string.font_custom),
                        description = stringResource(id = R.string.font_custom_active_desc),
                        fontFamily = customFontFamily,
                        glassProps = glassProps,
                        testTag = "radio_font_CUSTOM",
                        trailing = {
                            IconButton(
                                onClick = {
                                    triggerHaptic()
                                    onDeleteCustomFont()
                                },
                                modifier = Modifier
                                    .testTag("btn_delete_custom_font")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(id = R.string.font_btn_delete_custom),
                                    tint = colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                GlassPrimaryActionPillButton(
                    text = stringResource(id = R.string.font_btn_import),
                    icon = Icons.Default.Add,
                    onClick = {
                        triggerHaptic()
                        fontPickerLauncher.launch(arrayOf("*/*"))
                    },
                    testTag = "btn_import_custom_font"
                )
            }
        }

        AnimatedVisibility(
            visible = !isMaterialYouActive && showAccentColorCard,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            SettingsAccordionCard(
                title = stringResource(id = R.string.accent_color_accordion_title),
                expanded = accentColorAccordionOpen,
                onToggle = onToggleAccentColorAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_accent_color_accordion",
                toggleButtonTestTag = "btn_toggle_accent_color_accordion",
                chevronLabel = "accent_color_chevron_rotation"
            ) {
                Text(
                    text = stringResource(id = R.string.accent_color_desc),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colorScheme.primary
                )

                val isDynamicWallpaperAccentActive = autoWallpaperAccentEnabled &&
                    !useSystemLiveWallpaper &&
                    !customBackgroundUri.isNullOrBlank() &&
                    backgroundDominantColor != null
                val safeAccentColor = if (isDynamicWallpaperAccentActive) backgroundDominantColor else currentAccentColor
                val activeAccentLabel = when {
                    isDynamicWallpaperAccentActive ->
                        CalculatorViewModel.formatAccentHex(backgroundDominantColor)
                    matchedPreset != null -> stringResource(id = matchedPreset.labelResId)
                    safeAccentColor != null -> CalculatorViewModel.formatAccentHex(safeAccentColor)
                    else -> ""
                }
                Text(
                    text = stringResource(id = R.string.accent_color_selected, activeAccentLabel),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary,
                    modifier = Modifier.testTag("text_active_accent_color")
                )

                SettingsGlassCard(
                    glassProps = glassProps,
                    shape = GlassDialogDefaults.NestedPanelShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 12.dp,
                        vertical = 12.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentColorOption.entries.forEach { option ->
                                val isSelected = matchedPreset == option
                                val label = stringResource(id = option.labelResId)
                                val swatchColor = resolveAccentSwatchColor(
                                    colorArgb = option.colorArgb,
                                    isDark = glassProps.isDark
                                )

                                AccentColorPillButton(
                                    option = option,
                                    swatchColor = swatchColor,
                                    label = label,
                                    isSelected = isSelected,
                                    isTiefschwarz = isTiefschwarz,
                                    glassProps = glassProps,
                                    onClick = {
                                        triggerHaptic()
                                        onSelectAccentColor(
                                            option.colorArgb,
                                            if (option.colorArgb == null) defaultSwatchColorArgb else null
                                        )
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = recentAccentColors.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.accent_color_recent_label),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .testTag("label_recent_accent_colors")
                                )
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    recentAccentColors.take(5).forEachIndexed { index, argb ->
                                        RecentAccentColorMiniButton(
                                            color = Color(argb),
                                            hexLabel = CalculatorViewModel.formatAccentHex(argb),
                                            isSelected = currentAccentColor == argb,
                                            isTiefschwarz = isTiefschwarz,
                                            glassProps = glassProps,
                                            testTag = "recent_accent_color_$index",
                                            onClick = {
                                                triggerHaptic()
                                                onSelectAccentColor(argb, null)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        AccentColorHexInput(
                            hexInput = accentHexInput,
                            isInvalid = isAccentHexInvalid,
                            currentAccentColor = currentAccentColor,
                            defaultHexPlaceholder = CalculatorViewModel.formatAccentHex(defaultSwatchColorArgb),
                            isTiefschwarz = isTiefschwarz,
                            glassProps = glassProps,
                            triggerHaptic = triggerHaptic,
                            onHexInputChanged = onAccentHexChanged
                        )
                    }
                }
            }
        }

        if (showBorderGlowCard) {
            SettingsAccordionCard(
                title = stringResource(id = R.string.border_glow_accordion_title),
                expanded = borderGlowAccordionOpen,
                onToggle = onToggleBorderGlowAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_border_glow_accordion",
                toggleButtonTestTag = "btn_toggle_border_glow_accordion",
                chevronLabel = "border_glow_chevron_rotation"
            ) {
                BorderGlowSettingsContent(
                    currentMode = borderGlowMode,
                    currentIntensity = borderGlowIntensity,
                    currentSpeed = borderGlowSpeed,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    onSelectMode = onSelectBorderGlowMode,
                    onIntensityChange = onBorderGlowIntensityChange,
                    onSpeedChange = onBorderGlowSpeedChange,
                    triggerHaptic = triggerHaptic
                )
            }
        }

        if (visibleAppIcons.isNotEmpty()) {
            SettingsAccordionCard(
                title = stringResource(id = R.string.app_icon_accordion_title),
                expanded = appIconAccordionOpen,
                onToggle = onToggleAppIconAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_app_icon_accordion",
                toggleButtonTestTag = "btn_toggle_app_icon_accordion",
                chevronLabel = "app_icon_chevron_rotation"
            ) {
                visibleAppIcons.forEach { iconOption ->
                    val minApi = iconOption.requiresMinApi
                    val activeApi = minOf(Build.VERSION.SDK_INT, effectiveApiLevel)
                    val isSupported = minApi == 0 || (Build.VERSION.SDK_INT >= minApi && effectiveApiLevel >= minApi)
                    val isSelected = currentAppIcon == iconOption && isSupported
                    val unsupportedError = if (!isSupported) {
                        stringResource(id = R.string.app_icon_material_you_unsupported, activeApi)
                    } else null

                    AppIconPillOption(
                        iconOption = iconOption,
                        selected = isSelected,
                        enabled = isSupported,
                        errorText = unsupportedError,
                        errorTestTag = if (unsupportedError != null) "text_app_icon_material_you_unsupported" else null,
                        onClick = {
                            triggerHaptic()
                            onSelectAppIcon(iconOption)
                        },
                        glassProps = glassProps
                    )
                }
            }
        }

        if (showBackgroundImageCard) {
            val photoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    onPickBackgroundImage(uri)
                }
            }
            val resolvedLiveWallpaperStatus = remember(context, effectiveApiLevel, liveWallpaperStatus) {
                liveWallpaperStatus ?: SystemLiveWallpaperHelper.detectStatus(context, effectiveApiLevel)
            }
            val liveWallpaperChooserIntent = remember(context) {
                SystemLiveWallpaperHelper.createLiveWallpaperChooserIntent(context)
            }
            val liveWallpaperLabel = resolvedLiveWallpaperStatus.label
            val supportsLiveWallpaperApi = effectiveApiLevel >= Build.VERSION_CODES.S &&
                resolvedLiveWallpaperStatus !is SystemLiveWallpaperStatus.ApiUnsupported
            val isRealLiveWallpaperDetected = resolvedLiveWallpaperStatus.isLiveWallpaperDetected
            val canUseLiveWallpaper = supportsLiveWallpaperApi && isRealLiveWallpaperDetected
            val isLiveWallpaperActive = SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
                useSystemLiveWallpaper = useSystemLiveWallpaper,
                status = resolvedLiveWallpaperStatus,
                effectiveApiLevel = effectiveApiLevel
            )
            val hasCustomBg = !isLiveWallpaperActive && !customBackgroundUri.isNullOrBlank()
            val hasActiveCustomLayer = hasCustomBg || isLiveWallpaperActive

            var previewLoadFailed by remember(customBackgroundUri) { mutableStateOf(false) }
            var isPreviewLoading by remember(customBackgroundUri) { mutableStateOf(false) }
            var isDraggingScrim by remember { mutableStateOf(false) }
            val safeBackgroundScrimAlpha = if (backgroundScrimAlpha.isFinite()) {
                backgroundScrimAlpha.coerceIn(0f, GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA)
            } else {
                GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA
            }
            var sliderScrim by remember {
                mutableFloatStateOf(safeBackgroundScrimAlpha)
            }
            var lastHapticBucket by remember {
                mutableIntStateOf((safeBackgroundScrimAlpha * 20f).roundToInt())
            }
            LaunchedEffect(safeBackgroundScrimAlpha, isDraggingScrim) {
                if (!isDraggingScrim) {
                    sliderScrim = safeBackgroundScrimAlpha
                    lastHapticBucket = (safeBackgroundScrimAlpha * 20f).roundToInt()
                }
            }

            SettingsAccordionCard(
                title = stringResource(id = R.string.bg_image_accordion_title),
                expanded = backgroundAccordionOpen,
                onToggle = onToggleBackgroundAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_background_image_accordion",
                toggleButtonTestTag = "btn_toggle_background_image_accordion",
                chevronLabel = "bg_image_chevron_rotation"
            ) {
                Text(
                    text = stringResource(R.string.bg_image_desc),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colorScheme.primary
                )

                val previewShape = GlassDialogDefaults.NestedPanelShape
                val previewScrimColor = resolveDynamicBackgroundScrimColor(
                    baseSurfaceColor = colorScheme.surface,
                    accentColor = glassProps.effectiveAccentColor,
                    dominantImageColorArgb = if (hasCustomBg) backgroundDominantColor else null,
                    isDark = glassProps.isDark,
                    isTiefschwarz = isTiefschwarz,
                    scrimAlpha = sliderScrim
                )
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .testTag("preview_background_card"),
                    shape = previewShape,
                    customBgColor = GlassDialogDefaults.cardBackgroundColor(),
                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                    enableBorderGlow = false,
                    glowScale = 0f
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        colorScheme.primary.copy(alpha = 0.24f),
                                        colorScheme.tertiary.copy(alpha = 0.18f),
                                        colorScheme.surface.copy(alpha = if (glassProps.isDark) 0.90f else 0.94f)
                                    )
                                )
                            )
                    ) {
                        if (hasCustomBg && !previewLoadFailed) {
                            val previewRequest = remember(context, customBackgroundUri) {
                                ImageRequest.Builder(context)
                                    .data(customBackgroundUri)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = previewRequest,
                                contentDescription = stringResource(R.string.bg_image_preview_desc),
                                contentScale = ContentScale.Crop,
                                onLoading = { isPreviewLoading = true },
                                onSuccess = {
                                    isPreviewLoading = false
                                    previewLoadFailed = false
                                },
                                onError = {
                                    isPreviewLoading = false
                                    previewLoadFailed = true
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (previewScrimColor.alpha > 0.004f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(previewScrimColor)
                                )
                            }
                        } else if (isLiveWallpaperActive && previewScrimColor.alpha > 0.004f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(previewScrimColor)
                            )
                        } else if (previewLoadFailed) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BrokenImage,
                                    contentDescription = stringResource(R.string.bg_image_status_load_error),
                                    tint = colorScheme.error.copy(alpha = 0.85f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        // Frosted calculator sample readout pill centered cleanly without icon overlap
                        if (!previewLoadFailed && !isBackgroundImageLoading && !isPreviewLoading) {
                            GlassSurface(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(bottom = 18.dp),
                                shape = GlassDialogDefaults.UnifiedPillShape,
                                customBgColor = GlassDialogDefaults.dialogShellBackgroundColor(glassProps).copy(alpha = 0.72f),
                                borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                enableBorderGlow = true,
                                glowScale = 1.0f
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!hasCustomBg) {
                                        Icon(
                                            imageVector = if (isLiveWallpaperActive) Icons.Default.Wallpaper else Icons.Default.Image,
                                            contentDescription = stringResource(R.string.bg_image_preview_desc),
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.bg_image_preview_sample_value),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (glassProps.isDark) Color.White else colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (isBackgroundImageLoading || isPreviewLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = colorScheme.primary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        // Soft bottom status bar inset safely clear of the 32.dp curved corners
                        val statusText = when {
                            previewLoadFailed && hasCustomBg ->
                                stringResource(R.string.bg_image_status_load_error)
                            isLiveWallpaperActive && liveWallpaperLabel != null ->
                                stringResource(R.string.bg_live_wallpaper_active_named, liveWallpaperLabel)
                            isLiveWallpaperActive ->
                                stringResource(R.string.bg_live_wallpaper_active)
                            hasCustomBg ->
                                stringResource(R.string.bg_image_status_custom)
                            else ->
                                stringResource(R.string.bg_image_status_default)
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.44f))
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (hasCustomBg && !previewLoadFailed && backgroundDominantColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(backgroundDominantColor))
                                            .border(0.75.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    )
                                }
                                Text(
                                    text = statusText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (previewLoadFailed && hasCustomBg) {
                                        colorScheme.errorContainer
                                    } else {
                                        Color.White
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("text_background_image_status")
                                )
                            }
                            if (hasActiveCustomLayer && !previewLoadFailed) {
                                Text(
                                    text = stringResource(
                                        R.string.bg_image_scrim_percent,
                                        (sliderScrim * 100f).roundToInt()
                                    ),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }

                SettingsGlassCard(
                    glassProps = glassProps,
                    shape = GlassDialogDefaults.NestedPanelShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 14.dp,
                        vertical = 10.dp
                    ),
                    modifier = Modifier.testTag("card_system_live_wallpaper")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.bg_live_wallpaper_title),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canUseLiveWallpaper) {
                                        colorScheme.primary
                                    } else {
                                        colorScheme.primary.copy(alpha = 0.45f)
                                    }
                                )
                                Text(
                                    text = stringResource(R.string.bg_live_wallpaper_desc),
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    color = if (canUseLiveWallpaper) {
                                        colorScheme.primary.copy(alpha = 0.85f)
                                    } else {
                                        colorScheme.primary.copy(alpha = 0.40f)
                                    }
                                )
                            }
                            GlassSettingsSwitch(
                                checked = isLiveWallpaperActive,
                                onCheckedChange = if (canUseLiveWallpaper) {
                                    { checked ->
                                        triggerHaptic()
                                        onToggleSystemLiveWallpaper(checked)
                                    }
                                } else {
                                    null
                                },
                                enabled = canUseLiveWallpaper,
                                glassProps = glassProps,
                                modifier = Modifier.testTag("switch_system_live_wallpaper")
                            )
                        }
                        when (resolvedLiveWallpaperStatus) {
                            is SystemLiveWallpaperStatus.ApiUnsupported -> {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.bg_live_wallpaper_unsupported, effectiveApiLevel),
                                    fontSize = 11.5.sp,
                                    color = colorScheme.error,
                                    modifier = Modifier.testTag("text_live_wallpaper_unsupported")
                                )
                            }
                            SystemLiveWallpaperStatus.DeviceUnsupported -> {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.bg_live_wallpaper_device_unsupported),
                                    fontSize = 11.5.sp,
                                    color = colorScheme.error,
                                    modifier = Modifier.testTag("text_live_wallpaper_unsupported")
                                )
                            }
                            is SystemLiveWallpaperStatus.StaticWallpaperOnly -> {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.bg_live_wallpaper_static_only),
                                    fontSize = 11.5.sp,
                                    color = colorScheme.error,
                                    modifier = Modifier.testTag("text_live_wallpaper_static_only")
                                )
                                if (liveWallpaperChooserIntent != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    GlassPrimaryActionPillButton(
                                        text = stringResource(R.string.bg_live_wallpaper_choose_button),
                                        icon = Icons.Default.Wallpaper,
                                        onClick = {
                                            triggerHaptic()
                                            try {
                                                context.startActivity(liveWallpaperChooserIntent)
                                            } catch (_: Throwable) {
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "btn_choose_live_wallpaper"
                                    )
                                }
                            }
                            SystemLiveWallpaperStatus.VerificationUnavailable -> {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.bg_live_wallpaper_verification_unavailable),
                                    fontSize = 11.5.sp,
                                    color = colorScheme.error,
                                    modifier = Modifier.testTag("text_live_wallpaper_verification_unavailable")
                                )
                            }
                            is SystemLiveWallpaperStatus.Active -> {
                                if (!liveWallpaperLabel.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.bg_live_wallpaper_active_named, liveWallpaperLabel),
                                        fontSize = 11.5.sp,
                                        color = colorScheme.primary.copy(alpha = 0.85f),
                                        modifier = Modifier.testTag("text_live_wallpaper_detected_name")
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = hasCustomBg && !previewLoadFailed,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SettingsGlassCard(
                        glassProps = glassProps,
                        shape = GlassDialogDefaults.NestedPanelShape,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                            vertical = 10.dp
                        ),
                        modifier = Modifier.testTag("card_auto_wallpaper_accent")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (backgroundDominantColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(backgroundDominantColor))
                                            .border(1.dp, glassProps.buttonBorderColor, CircleShape)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.bg_auto_accent_title),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.primary
                                    )
                                    Text(
                                        text = if (autoWallpaperAccentEnabled && backgroundDominantColor != null) {
                                            stringResource(
                                                R.string.bg_auto_accent_active_hex,
                                                CalculatorViewModel.formatAccentHex(backgroundDominantColor)
                                            )
                                        } else {
                                            stringResource(R.string.bg_auto_accent_desc)
                                        },
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        color = colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            GlassSettingsSwitch(
                                checked = autoWallpaperAccentEnabled,
                                onCheckedChange = { checked ->
                                    triggerHaptic()
                                    onToggleAutoWallpaperAccent(checked)
                                },
                                glassProps = glassProps,
                                modifier = Modifier.testTag("switch_auto_wallpaper_accent")
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = suggestedBackgroundAccentColor != null && !isLiveWallpaperActive && !autoWallpaperAccentEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val suggestedColor = suggestedBackgroundAccentColor ?: return@AnimatedVisibility
                    val hexLabel = CalculatorViewModel.formatAccentHex(suggestedColor)
                    SettingsGlassCard(
                        glassProps = glassProps,
                        shape = GlassDialogDefaults.NestedPanelShape,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                            vertical = 12.dp
                        ),
                        modifier = Modifier.testTag("card_palette_accent_suggestion")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(suggestedColor))
                                        .border(1.5.dp, glassProps.buttonBorderColor, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.bg_palette_suggestion_title),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.bg_palette_suggestion_desc, hexLabel),
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        color = colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        triggerHaptic()
                                        onDismissSuggestedAccentColor()
                                    },
                                    shape = GlassDialogDefaults.UnifiedPillShape,
                                    border = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_dismiss_palette_accent")
                                ) {
                                    Text(
                                        text = stringResource(R.string.bg_palette_btn_dismiss),
                                        fontSize = 12.5.sp,
                                        color = colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        triggerHaptic()
                                        onApplySuggestedAccentColor()
                                    },
                                    shape = GlassDialogDefaults.UnifiedPillShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colorScheme.primary,
                                        contentColor = colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_apply_palette_accent")
                                ) {
                                    Text(
                                        text = stringResource(R.string.bg_palette_btn_apply),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = hasActiveCustomLayer && !previewLoadFailed,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SettingsGlassCard(
                        glassProps = glassProps,
                        shape = GlassDialogDefaults.NestedPanelShape,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (hasCustomBg && backgroundDominantColor != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(backgroundDominantColor))
                                                .border(0.75.dp, glassProps.buttonBorderColor, CircleShape)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.bg_image_scrim_label),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.primary
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        R.string.bg_image_scrim_percent,
                                        (sliderScrim * 100f).roundToInt()
                                    ),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    modifier = Modifier.testTag("text_background_scrim_percent")
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            val scrimSliderCd = stringResource(
                                R.string.cd_slider_background_scrim,
                                (sliderScrim * 100f).roundToInt()
                            )
                            Slider(
                                value = sliderScrim,
                                onValueChange = { newValue ->
                                    isDraggingScrim = true
                                    val clamped = if (newValue.isFinite()) {
                                        newValue.coerceIn(0f, GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA)
                                    } else {
                                        sliderScrim
                                    }
                                    val changed = clamped != sliderScrim
                                    sliderScrim = clamped
                                    if (changed) {
                                        onBackgroundScrimAlphaChange(clamped)
                                    }
                                    val bucket = (clamped * 20f).roundToInt()
                                    if (bucket != lastHapticBucket) {
                                        lastHapticBucket = bucket
                                        triggerHaptic()
                                    }
                                },
                                onValueChangeFinished = {
                                    isDraggingScrim = false
                                    val finalScrim = if (sliderScrim.isFinite()) {
                                        sliderScrim.coerceIn(0f, GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA)
                                    } else {
                                        safeBackgroundScrimAlpha
                                    }
                                    if (finalScrim != safeBackgroundScrimAlpha) {
                                        onBackgroundScrimAlphaChange(finalScrim)
                                    }
                                },
                                valueRange = 0f..GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = scrimSliderCd }
                                    .testTag("slider_background_scrim")
                            )
                            if (hasCustomBg && backgroundDominantColor != null) {
                                Text(
                                    text = stringResource(R.string.bg_dynamic_scrim_hint),
                                    fontSize = 11.sp,
                                    color = colorScheme.primary.copy(alpha = 0.78f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val presets = remember { listOf(0f, 0.25f, 0.45f, 0.65f) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { preset ->
                                    val percent = (preset * 100f).roundToInt()
                                    val isPresetActive = kotlin.math.abs(sliderScrim - preset) < 0.025f
                                    val presetCd = stringResource(R.string.bg_scrim_presets_cd, percent)
                                    val presetInteraction = remember { MutableInteractionSource() }
                                    GlassSurface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .pressScale(presetInteraction)
                                            .semantics { contentDescription = presetCd }
                                            .testTag("btn_scrim_preset_$percent"),
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        customBgColor = GlassDialogDefaults.pillOptionBackgroundColor(isPresetActive),
                                        customBorderColor = GlassDialogDefaults.pillOptionBorderColor(isPresetActive, glassProps),
                                        borderWidth = if (isPresetActive) 1.dp else 0.75.dp,
                                        onClick = {
                                            triggerHaptic()
                                            sliderScrim = preset
                                            lastHapticBucket = (preset * 20f).roundToInt()
                                            onBackgroundScrimAlphaChange(preset)
                                        },
                                        selected = isPresetActive,
                                        role = Role.RadioButton,
                                        interactionSource = presetInteraction,
                                        glowScale = if (isPresetActive) 0.45f else 0f
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(R.string.bg_image_scrim_percent, percent),
                                                fontSize = 11.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                                                color = colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val pickerUnavailableMsg = stringResource(R.string.bg_image_error_picker_unavailable)
                GlassPrimaryActionPillButton(
                    text = stringResource(
                        if (hasCustomBg) R.string.bg_image_btn_replace else R.string.bg_image_btn_select
                    ),
                    icon = Icons.Default.Image,
                    onClick = {
                        if (isBackgroundImageLoading) return@GlassPrimaryActionPillButton
                        triggerHaptic()
                        runCatching {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            Toast.makeText(
                                context,
                                pickerUnavailableMsg,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    testTag = "btn_pick_background_image"
                )

                val resetInteraction = remember { MutableInteractionSource() }
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                        .pressScale(resetInteraction, enabled = hasActiveCustomLayer)
                        .testTag("btn_reset_background_image"),
                    shape = GlassDialogDefaults.PrimaryActionButtonShape,
                    customBgColor = if (hasActiveCustomLayer) {
                        GlassDialogDefaults.subtlePillBackgroundColor(glassProps)
                    } else {
                        GlassDialogDefaults.cardBackgroundColor().copy(alpha = 0.45f)
                    },
                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                    onClick = {
                        triggerHaptic()
                        onClearBackgroundImage()
                    },
                    enabled = hasActiveCustomLayer,
                    role = Role.Button,
                    interactionSource = resetInteraction
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val resetTint = if (hasActiveCustomLayer) {
                            colorScheme.primary
                        } else {
                            colorScheme.primary.copy(alpha = 0.42f)
                        }
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            tint = resetTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.bg_image_btn_default),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = resetTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (showQsTileCard) {
            SettingsAccordionCard(
                title = stringResource(id = R.string.info_qs_tile_title),
                expanded = qsTileAccordionOpen,
                onToggle = onToggleQsTileAccordion,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_qs_tile",
                toggleButtonTestTag = "btn_toggle_qs_tile_accordion",
                chevronLabel = "qs_tile_chevron_rotation"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.info_qs_tile_desc),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    GlassSurface(
                        shape = CircleShape,
                        customBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
                        borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                        enableBorderGlow = false
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_qs_tile_gc),
                                contentDescription = stringResource(R.string.info_qs_tile_title),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                val qsAppName = stringResource(R.string.app_name)
                val qsTileAddedMsg = stringResource(R.string.qs_tile_added)
                val qsTileAlreadyAddedMsg = stringResource(R.string.qs_tile_already_added)
                val qsTileNotAddedMsg = stringResource(R.string.qs_tile_not_added)
                val qsTileRequiresAndroid13Msg = stringResource(R.string.qs_tile_requires_android_13)

                GlassPrimaryActionPillButton(
                    text = stringResource(R.string.info_qs_tile_btn),
                    icon = Icons.Default.DashboardCustomize,
                    onClick = {
                        triggerHaptic()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
                            if (statusBarManager != null) {
                                val appContext = context.applicationContext ?: context
                                runCatching {
                                    statusBarManager.requestAddTileService(
                                        ComponentName(context, GlassCalcTileService::class.java),
                                        qsAppName,
                                        Icon.createWithResource(context, R.drawable.ic_qs_tile_gc),
                                        context.mainExecutor
                                    ) { resultCode ->
                                        val msg = when (resultCode) {
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> qsTileAddedMsg
                                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> qsTileAlreadyAddedMsg
                                            else -> qsTileNotAddedMsg
                                        }
                                        Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }.onFailure {
                                    Toast.makeText(
                                        appContext,
                                        qsTileNotAddedMsg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    qsTileNotAddedMsg,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Toast.makeText(
                                context,
                                qsTileRequiresAndroid13Msg,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    testTag = "btn_add_qs_tile"
                )
            }
        }
    }
}

@Composable
private fun AccentColorPillButton(
    option: AccentColorOption,
    swatchColor: Color,
    label: String,
    isSelected: Boolean,
    isTiefschwarz: Boolean,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val ringColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            glassProps.buttonBorderColor
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "accent_ring_${option.name}"
    )
    val ringWidth by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "accent_ring_width_${option.name}"
    )
    val checkTint = remember(swatchColor) {
        if (ColorUtils.calculateContrast(android.graphics.Color.WHITE, swatchColor.toArgb()) >= 3.0) {
            Color.White
        } else {
            Color(0xFF0A0A0A)
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .pressScale(interactionSource)
            .clip(CircleShape)
            .semantics {
                selected = isSelected
                contentDescription = label
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag("accent_color_${option.name}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(
                    width = ringWidth,
                    color = ringColor,
                    shape = CircleShape
                )
                .padding(if (isSelected) 3.dp else 0.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RecentAccentColorMiniButton(
    color: Color,
    hexLabel: String,
    isSelected: Boolean,
    isTiefschwarz: Boolean,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val ringColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            glassProps.buttonBorderColor
        },
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "recent_accent_ring_$hexLabel"
    )
    val checkTint = remember(color) {
        if (ColorUtils.calculateContrast(android.graphics.Color.WHITE, color.toArgb()) >= 3.0) {
            Color.White
        } else {
            Color(0xFF0A0A0A)
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .pressScale(interactionSource)
            .clip(CircleShape)
            .semantics {
                selected = isSelected
                contentDescription = hexLabel
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = ringColor,
                    shape = CircleShape
                )
                .padding(if (isSelected) 2.dp else 0.dp)
                .clip(CircleShape)
                .background(color)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun AccentColorHexInput(
    hexInput: String,
    isInvalid: Boolean,
    currentAccentColor: Int?,
    defaultHexPlaceholder: String,
    isTiefschwarz: Boolean,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    triggerHaptic: () -> Unit,
    onHexInputChanged: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val shape = GlassDialogDefaults.PillShape
    val bgColor = GlassDialogDefaults.searchBarBackgroundColor(isTiefschwarz)
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val pillInteractionSource = remember { MutableInteractionSource() }
    val textFieldInteractionSource = remember { MutableInteractionSource() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    var hexFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = hexInput,
                selection = TextRange(hexInput.length)
            )
        )
    }

    LaunchedEffect(hexInput) {
        if (hexFieldValue.text != hexInput) {
            hexFieldValue = TextFieldValue(
                text = hexInput,
                selection = TextRange(hexInput.length)
            )
        }
    }

    LaunchedEffect(isFocused, imeBottomPx) {
        if (isFocused) {
            delay(80)
            bringIntoViewRequester.bringIntoView()
        }
    }

    val currentTriggerHaptic by rememberUpdatedState(triggerHaptic)
    LaunchedEffect(textFieldInteractionSource) {
        textFieldInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                currentTriggerHaptic()
            }
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (isInvalid) colorScheme.error else glassProps.buttonBorderColor,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "accent_hex_border_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isInvalid) 1.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "accent_hex_border_width"
    )

    val parsedValidArgb = CalculatorViewModel.parseValidAccentHexOrNull(hexFieldValue.text)
    val previewColor = parsedValidArgb?.let { Color(it) }
        ?: resolveAccentSwatchColor(colorArgb = currentAccentColor, isDark = glassProps.isDark)

    val textColor = colorScheme.primary
    val hintColor = colorScheme.primary.copy(alpha = 0.5f)
    val hexLabel = stringResource(id = R.string.accent_color_hex_label)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = hexLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isInvalid) colorScheme.error else colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .bringIntoViewRequester(bringIntoViewRequester)
                .clip(shape)
                .background(bgColor)
                .border(width = borderWidth, color = borderColor, shape = shape)
                .clickable(
                    interactionSource = pillInteractionSource,
                    indication = null
                ) {
                    triggerHaptic()
                    focusRequester.requestFocus()
                }
                .padding(
                    start = 12.dp,
                    end = if (hexFieldValue.text.isNotEmpty()) 4.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(previewColor)
                    .border(
                        width = 1.dp,
                        color = glassProps.buttonBorderColor,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = hexFieldValue,
                    onValueChange = { nextValue ->
                        val sanitized = CalculatorViewModel.sanitizeAccentHexInput(nextValue.text)
                        val cursorEnd = nextValue.selection.end.coerceIn(0, nextValue.text.length)
                        val hexCountBeforeCursor = nextValue.text.substring(0, cursorEnd).count {
                            it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F'
                        }
                        val nextSelectionPos = if (sanitized.isEmpty()) {
                            0
                        } else {
                            val prefixLen = if (sanitized.startsWith("#")) 1 else 0
                            (prefixLen + hexCountBeforeCursor).coerceIn(
                                prefixLen,
                                sanitized.length
                            )
                        }
                        hexFieldValue = TextFieldValue(
                            text = sanitized,
                            selection = TextRange(nextSelectionPos)
                        )
                        onHexInputChanged(sanitized)
                    },
                    singleLine = true,
                    interactionSource = textFieldInteractionSource,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    ),
                    cursorBrush = SolidColor(colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { state -> isFocused = state.isFocused }
                        .semantics { contentDescription = hexLabel }
                        .testTag("input_accent_hex"),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (hexFieldValue.text.isEmpty()) {
                                Text(
                                    text = defaultHexPlaceholder,
                                    color = hintColor,
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            if (hexFieldValue.text.isNotEmpty()) {
                val clearInteraction = remember { MutableInteractionSource() }
                val clearPillShape = GlassDialogDefaults.UnifiedPillShape
                val clearPillBorder = if (isInvalid) {
                    BorderStroke(width = 0.75.dp, color = colorScheme.error.copy(alpha = 0.45f))
                } else {
                    GlassDialogDefaults.hairlineBorderStroke(glassProps)
                }
                IconButton(
                    onClick = {
                        triggerHaptic()
                        hexFieldValue = TextFieldValue(text = "", selection = TextRange(0))
                        onHexInputChanged("")
                    },
                    interactionSource = clearInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .pressScale(clearInteraction)
                        .testTag("btn_clear_accent_hex")
                ) {
                    Box(
                        modifier = Modifier
                            .clip(clearPillShape)
                            .background(GlassDialogDefaults.subtlePillBackgroundColor(glassProps))
                            .border(border = clearPillBorder, shape = clearPillShape)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(id = R.string.accent_color_hex_clear),
                            tint = if (isInvalid) {
                                colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (isInvalid) {
            Text(
                text = stringResource(id = R.string.accent_color_hex_invalid),
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = colorScheme.error,
                modifier = Modifier
                    .padding(start = 8.dp, top = 5.dp)
                    .testTag("text_accent_hex_error")
            )
        }
    }
}

@Composable
private fun SettingsAccordionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    triggerHaptic: () -> Unit,
    cardTestTag: String,
    toggleButtonTestTag: String,
    chevronLabel: String,
    content: @Composable () -> Unit
) {
    val perfProfile = rememberEffectivePerformanceProfile()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = LiquidGlassMotion.chevronRotationSpec(perfProfile),
        label = chevronLabel
    )
    val cardInteraction = remember { MutableInteractionSource() }
    val pillInteraction = remember { MutableInteractionSource() }

    SettingsGlassCard(
        glassProps = glassProps,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 24.dp, end = 18.dp, top = 10.dp, bottom = 10.dp),
        onClick = {
            triggerHaptic()
            onToggle()
        },
        role = Role.Button,
        interactionSource = cardInteraction,
        modifier = Modifier.testTag(cardTestTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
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
                    modifier = Modifier.testTag(toggleButtonTestTag)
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
private fun AppIconPillOption(
    iconOption: AppIconOption,
    selected: Boolean,
    onClick: () -> Unit,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    enabled: Boolean = true,
    errorText: String? = null,
    errorTestTag: String? = null
) {
    val label = stringResource(id = iconOption.labelResId)
    val description = iconOption.descriptionResId?.let { stringResource(id = it) }
    val hasSecondaryText = description != null || errorText != null

    GlassPillOptionContainer(
        selected = selected,
        onClick = onClick,
        glassProps = glassProps,
        modifier = Modifier.testTag("radio_app_icon_${iconOption.name}"),
        enabled = enabled,
        minHeight = GlassDialogDefaults.PillOptionExpandedMinHeight,
        contentPadding = GlassDialogDefaults.PillOptionPadding,
        animationLabel = "pill_app_icon_${iconOption.name}"
    ) { textColor ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    },
                    disabledSelectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    disabledUnselectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                ),
                enabled = enabled
            )

            Spacer(modifier = Modifier.width(10.dp))

            AppIconPreviewBadge(
                iconOption = iconOption,
                selected = selected,
                glassProps = glassProps
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 4.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = if (hasSecondaryText) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (description != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = errorText,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (errorTestTag != null) Modifier.testTag(errorTestTag) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun AppIconPreviewBadge(
    iconOption: AppIconOption,
    selected: Boolean,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties
) {
    val previewShape = RoundedCornerShape(12.dp)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        glassProps.buttonBorderColor
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(previewShape)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = previewShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = iconOption.backgroundResId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = iconOption.foregroundResId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.32f
                    scaleY = 1.32f
                }
        )
    }
}

@Composable
private fun HelpAccordionItem(
    titleRes: Int,
    descRes: Int,
    examplesRes: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    triggerHaptic: () -> Unit,
    testTagKey: String,
    labelRes: Int = R.string.help_math_examples_label
) {
    SettingsAccordionCard(
        title = stringResource(id = titleRes),
        expanded = expanded,
        onToggle = onToggle,
        isTiefschwarz = isTiefschwarz,
        colorScheme = colorScheme,
        glassProps = glassProps,
        triggerHaptic = triggerHaptic,
        cardTestTag = "card_help_$testTagKey",
        toggleButtonTestTag = "btn_toggle_help_$testTagKey",
        chevronLabel = "help_${testTagKey}_chevron"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(id = descRes),
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(id = labelRes),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(id = examplesRes),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun HelpSection(
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    orderedHelpCards: List<SettingsHelpCard>,
    arithmeticOpen: Boolean,
    trigOpen: Boolean,
    logOpen: Boolean,
    calculusOpen: Boolean,
    constantsOpen: Boolean,
    graphOpen: Boolean,
    converterOpen: Boolean,
    historyOpen: Boolean,
    inputOpen: Boolean,
    widgetsOpen: Boolean,
    designOpen: Boolean,
    tipsOpen: Boolean,
    onToggleArithmetic: () -> Unit,
    onToggleTrig: () -> Unit,
    onToggleLog: () -> Unit,
    onToggleCalculus: () -> Unit,
    onToggleConstants: () -> Unit,
    onToggleGraph: () -> Unit,
    onToggleConverter: () -> Unit,
    onToggleHistory: () -> Unit,
    onToggleInput: () -> Unit,
    onToggleWidgets: () -> Unit,
    onToggleDesign: () -> Unit,
    onToggleTips: () -> Unit,
    triggerHaptic: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Note about angle mode in display
        Text(
            text = stringResource(id = R.string.help_math_note_deg_rad),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )

        orderedHelpCards.forEach { card ->
            when (card) {
                SettingsHelpCard.ARITHMETIC -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_arithmetic_title,
                    descRes = R.string.help_accordion_arithmetic_desc,
                    examplesRes = R.string.help_accordion_arithmetic_examples,
                    expanded = arithmeticOpen,
                    onToggle = onToggleArithmetic,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "arithmetic"
                )
                SettingsHelpCard.TRIG -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_trig_title,
                    descRes = R.string.help_accordion_trig_desc,
                    examplesRes = R.string.help_accordion_trig_examples,
                    expanded = trigOpen,
                    onToggle = onToggleTrig,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "trig"
                )
                SettingsHelpCard.LOG -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_log_title,
                    descRes = R.string.help_accordion_log_desc,
                    examplesRes = R.string.help_accordion_log_examples,
                    expanded = logOpen,
                    onToggle = onToggleLog,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "log"
                )
                SettingsHelpCard.CALCULUS -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_calculus_title,
                    descRes = R.string.help_accordion_calculus_desc,
                    examplesRes = R.string.help_accordion_calculus_examples,
                    expanded = calculusOpen,
                    onToggle = onToggleCalculus,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "calculus"
                )
                SettingsHelpCard.CONSTANTS -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_constants_title,
                    descRes = R.string.help_accordion_constants_desc,
                    examplesRes = R.string.help_accordion_constants_examples,
                    expanded = constantsOpen,
                    onToggle = onToggleConstants,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "constants"
                )
                SettingsHelpCard.GRAPH -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_graph_title,
                    descRes = R.string.help_accordion_graph_desc,
                    examplesRes = R.string.help_accordion_graph_examples,
                    expanded = graphOpen,
                    onToggle = onToggleGraph,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "graph"
                )
                SettingsHelpCard.CONVERTER -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_converter_title,
                    descRes = R.string.help_accordion_converter_desc,
                    examplesRes = R.string.help_accordion_converter_examples,
                    expanded = converterOpen,
                    onToggle = onToggleConverter,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "converter"
                )
                SettingsHelpCard.HISTORY -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_history_title,
                    descRes = R.string.help_accordion_history_desc,
                    examplesRes = R.string.help_accordion_history_examples,
                    expanded = historyOpen,
                    onToggle = onToggleHistory,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "history",
                    labelRes = R.string.help_app_tips_label
                )
                SettingsHelpCard.INPUT -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_input_title,
                    descRes = R.string.help_accordion_input_desc,
                    examplesRes = R.string.help_accordion_input_examples,
                    expanded = inputOpen,
                    onToggle = onToggleInput,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "input",
                    labelRes = R.string.help_app_tips_label
                )
                SettingsHelpCard.WIDGETS -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_widgets_title,
                    descRes = R.string.help_accordion_widgets_desc,
                    examplesRes = R.string.help_accordion_widgets_examples,
                    expanded = widgetsOpen,
                    onToggle = onToggleWidgets,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "widgets",
                    labelRes = R.string.help_app_tips_label
                )
                SettingsHelpCard.DESIGN -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_design_title,
                    descRes = R.string.help_accordion_design_desc,
                    examplesRes = R.string.help_accordion_design_examples,
                    expanded = designOpen,
                    onToggle = onToggleDesign,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "design",
                    labelRes = R.string.help_app_tips_label
                )
                SettingsHelpCard.TIPS -> HelpAccordionItem(
                    titleRes = R.string.help_accordion_tips_title,
                    descRes = R.string.help_accordion_tips_desc,
                    examplesRes = R.string.help_accordion_tips_examples,
                    expanded = tipsOpen,
                    onToggle = onToggleTips,
                    isTiefschwarz = isTiefschwarz,
                    colorScheme = colorScheme,
                    glassProps = glassProps,
                    triggerHaptic = triggerHaptic,
                    testTagKey = "tips",
                    labelRes = R.string.help_app_tips_label
                )
            }
        }
    }
}

private enum class SettingsDevGroup {
    SYSTEM_API,
    HAPTIC_FEEDBACK,
    CURRENCY_UPDATES,
    APP_BEHAVIOR,
    STORAGE_CACHE
}

private fun SettingsDevCard.group(): SettingsDevGroup = when (this) {
    SettingsDevCard.SCREEN, SettingsDevCard.API, SettingsDevCard.PERFORMANCE -> SettingsDevGroup.SYSTEM_API
    SettingsDevCard.HAPTIC -> SettingsDevGroup.HAPTIC_FEEDBACK
    SettingsDevCard.CURRENCY_UPDATES -> SettingsDevGroup.CURRENCY_UPDATES
    SettingsDevCard.AUTO_RESULT, SettingsDevCard.COPY_ON_EQUALS, SettingsDevCard.LIFECYCLE -> SettingsDevGroup.APP_BEHAVIOR
    SettingsDevCard.CLEAR_CACHE, SettingsDevCard.RESET_STORAGE -> SettingsDevGroup.STORAGE_CACHE
}

@Composable
private fun DeveloperOptionsSection(
    windowSizeClass: WindowSizeClass?,
    simulatedApiEnabled: Boolean,
    effectiveApi: Int,
    realDeviceApi: Int,
    currentSliderApi: Float,
    sliderMin: Float,
    sliderMax: Float,
    sliderSteps: Int,
    hapticFeedbackEnabled: Boolean,
    hapticIntensity: Int,
    currencySyncEnabled: Boolean,
    currencySyncIntervalHours: Int,
    autoResultEnabled: Boolean,
    copyOnEqualsEnabled: Boolean = false,
    performanceProfile: PerformanceProfileState,
    hardwareTotalRamMb: Long,
    hardwareCpuCores: Int,
    lifecycleStatus: String,
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    systemApiAccordionOpen: Boolean,
    hapticAccordionOpen: Boolean,
    currencyUpdatesAccordionOpen: Boolean,
    behaviorAccordionOpen: Boolean,
    storageAccordionOpen: Boolean,
    onToggleSystemApiAccordion: () -> Unit,
    onToggleHapticAccordion: () -> Unit,
    onToggleCurrencyUpdatesAccordion: () -> Unit,
    onToggleBehaviorAccordion: () -> Unit,
    onToggleStorageAccordion: () -> Unit,
    onSetSimulatedApi: (Boolean, Int) -> Unit,
    onSetPerformanceProfile: (Boolean, PerformanceTier) -> Unit,
    onToggleHapticFeedback: (Boolean) -> Unit,
    onSetHapticIntensity: (Int) -> Unit,
    onToggleCurrencySync: (Boolean) -> Unit,
    onSetCurrencySyncIntervalHours: (Int) -> Unit,
    onToggleAutoResult: (Boolean) -> Unit,
    onToggleCopyOnEquals: (Boolean) -> Unit = {},
    onSimulateBackground: () -> Unit,
    onTestCrashProtection: () -> Unit,
    onResetAppRequest: () -> Unit,
    triggerHaptic: () -> Unit,
    context: android.content.Context,
    onSliderValueChange: (Float) -> Unit,
    onSliderDraggingChange: (Boolean) -> Unit = {},
    searchVisibility: SettingsSearchVisibility? = null
) {
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val screenWidthDp = with(density) { containerSize.width.toDp().value.roundToInt() }
    val screenHeightDp = with(density) { containerSize.height.toDp().value.roundToInt() }
    val glassProps = LocalGlassProperties.current

    val hasVibratorMotor = remember(context) { HapticUtil.hasVibrator(context) }
    val hapticMotorType = remember(context) { HapticUtil.getHapticMotorType(context) }
    val isSupportedBySimulatedApi = effectiveApi >= 26
    val isHapticUsable = hasVibratorMotor && isSupportedBySimulatedApi
    val isIntensitySliderEnabled = hapticMotorType != HapticMotorType.NONE && isSupportedBySimulatedApi && hapticFeedbackEnabled
    var isDraggingHapticIntensity by remember { mutableStateOf(false) }
    var sliderIntensity by remember {
        mutableFloatStateOf(hapticIntensity.toFloat().coerceIn(1f, 10f))
    }
    LaunchedEffect(hapticIntensity, isDraggingHapticIntensity) {
        if (!isDraggingHapticIntensity) {
            sliderIntensity = hapticIntensity.toFloat().coerceIn(1f, 10f)
        }
    }
    var isDraggingCurrencySyncHours by remember { mutableStateOf(false) }
    var sliderCurrencySyncHours by remember {
        mutableFloatStateOf(currencySyncIntervalHours.toFloat().coerceIn(1f, 24f))
    }
    LaunchedEffect(currencySyncIntervalHours, isDraggingCurrencySyncHours) {
        if (!isDraggingCurrencySyncHours) {
            sliderCurrencySyncHours = currencySyncIntervalHours.toFloat().coerceIn(1f, 24f)
        }
    }

    val orderedDevCards = searchVisibility?.orderedDevCards ?: SettingsDevCard.entries
    if (orderedDevCards.isEmpty()) return

    val groupedCards = orderedDevCards.groupBy { it.group() }
    val orderedGroups = orderedDevCards.map { it.group() }.distinct()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        orderedGroups.forEach { group ->
            val cardsInGroup = groupedCards[group].orEmpty()
            val title = when (group) {
                SettingsDevGroup.SYSTEM_API -> stringResource(R.string.dev_accordion_system_api)
                SettingsDevGroup.HAPTIC_FEEDBACK -> stringResource(R.string.dev_accordion_haptic_feedback)
                SettingsDevGroup.CURRENCY_UPDATES -> stringResource(R.string.dev_accordion_currency_updates)
                SettingsDevGroup.APP_BEHAVIOR -> stringResource(R.string.dev_accordion_app_behavior)
                SettingsDevGroup.STORAGE_CACHE -> stringResource(R.string.dev_accordion_storage_cache)
            }
            val expanded = when (group) {
                SettingsDevGroup.SYSTEM_API -> systemApiAccordionOpen
                SettingsDevGroup.HAPTIC_FEEDBACK -> hapticAccordionOpen
                SettingsDevGroup.CURRENCY_UPDATES -> currencyUpdatesAccordionOpen
                SettingsDevGroup.APP_BEHAVIOR -> behaviorAccordionOpen
                SettingsDevGroup.STORAGE_CACHE -> storageAccordionOpen
            }
            val onToggle = when (group) {
                SettingsDevGroup.SYSTEM_API -> onToggleSystemApiAccordion
                SettingsDevGroup.HAPTIC_FEEDBACK -> onToggleHapticAccordion
                SettingsDevGroup.CURRENCY_UPDATES -> onToggleCurrencyUpdatesAccordion
                SettingsDevGroup.APP_BEHAVIOR -> onToggleBehaviorAccordion
                SettingsDevGroup.STORAGE_CACHE -> onToggleStorageAccordion
            }
            val cardTestTag = when (group) {
                SettingsDevGroup.SYSTEM_API -> "card_dev_system_api_accordion"
                SettingsDevGroup.HAPTIC_FEEDBACK -> "card_dev_haptic_accordion"
                SettingsDevGroup.CURRENCY_UPDATES -> "card_dev_currency_updates_accordion"
                SettingsDevGroup.APP_BEHAVIOR -> "card_dev_behavior_accordion"
                SettingsDevGroup.STORAGE_CACHE -> "card_dev_storage_accordion"
            }
            val toggleButtonTestTag = when (group) {
                SettingsDevGroup.SYSTEM_API -> "btn_toggle_dev_system_api_accordion"
                SettingsDevGroup.HAPTIC_FEEDBACK -> "btn_toggle_dev_haptic_accordion"
                SettingsDevGroup.CURRENCY_UPDATES -> "btn_toggle_dev_currency_updates_accordion"
                SettingsDevGroup.APP_BEHAVIOR -> "btn_toggle_dev_behavior_accordion"
                SettingsDevGroup.STORAGE_CACHE -> "btn_toggle_dev_storage_accordion"
            }
            val chevronLabel = when (group) {
                SettingsDevGroup.SYSTEM_API -> "dev_system_api_chevron_rotation"
                SettingsDevGroup.HAPTIC_FEEDBACK -> "dev_haptic_chevron_rotation"
                SettingsDevGroup.CURRENCY_UPDATES -> "dev_currency_updates_chevron_rotation"
                SettingsDevGroup.APP_BEHAVIOR -> "dev_behavior_chevron_rotation"
                SettingsDevGroup.STORAGE_CACHE -> "dev_storage_chevron_rotation"
            }

            SettingsAccordionCard(
                title = title,
                expanded = expanded,
                onToggle = onToggle,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = cardTestTag,
                toggleButtonTestTag = toggleButtonTestTag,
                chevronLabel = chevronLabel
            ) {
                cardsInGroup.forEach { devCard ->
                    when (devCard) {
                        SettingsDevCard.SCREEN -> {
                            // Card 1: Screen & WindowSizeClass
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.dev_screen_scaling),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    @Suppress("DEPRECATION")
                                    val widthClassName = windowSizeClass?.windowWidthSizeClass ?: "Compact"
                                    Text(
                                        text = "WindowSizeClass: $widthClassName",
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.dev_resolution, screenWidthDp, screenHeightDp),
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = colorScheme.primary
                                    )
                                }
                            }
                        }
                        SettingsDevCard.API -> {
                            // Card 3: Simulated API Level
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.dev_simulated_api_title),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.dev_effective_ui_api, effectiveApi),
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (effectiveApi < PerformanceManager.MIN_HIGH_PERFORMANCE_API_LEVEL) colorScheme.error else colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dev_simulate_api_switch),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        GlassSettingsSwitch(
                                            checked = simulatedApiEnabled,
                                            onCheckedChange = { checked ->
                                                triggerHaptic()
                                                onSetSimulatedApi(checked, currentSliderApi.roundToInt())
                                            },
                                            glassProps = glassProps,
                                            modifier = Modifier.testTag("switch_simulate_api")
                                        )
                                    }

                                    if (simulatedApiEnabled) {
                                        val apiSliderPillShape = GlassDialogDefaults.NestedPanelShape
                                        val apiSliderPillBg = GlassDialogDefaults.cardBackgroundColor()
                                        val apiSliderPillBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp)
                                                .clip(apiSliderPillShape)
                                                .background(apiSliderPillBg)
                                                .border(apiSliderPillBorder, shape = apiSliderPillShape)
                                                .padding(horizontal = 20.dp, vertical = 16.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.dev_api_level_slider, currentSliderApi.roundToInt()),
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val apiSliderCd = stringResource(R.string.dev_api_level_slider, currentSliderApi.roundToInt())
                                            val isApiSliderEnabled = sliderMax > sliderMin
                                            val safeSliderMax = sliderMax.coerceAtLeast(sliderMin + 1f)
                                            Slider(
                                                value = if (isApiSliderEnabled) currentSliderApi.coerceIn(sliderMin, sliderMax) else sliderMin,
                                                enabled = isApiSliderEnabled,
                                                onValueChange = { newValue ->
                                                    if (!newValue.isFinite() || !isApiSliderEnabled) return@Slider
                                                    onSliderDraggingChange(true)
                                                    val minApi = sliderMin.roundToInt()
                                                    val maxApi = sliderMax.roundToInt().coerceAtLeast(minApi)
                                                    val newApi = newValue.roundToInt().coerceIn(minApi, maxApi)
                                                    val previousApi = currentSliderApi.roundToInt().coerceIn(minApi, maxApi)
                                                    onSliderValueChange(newApi.toFloat())
                                                    if (newApi != previousApi && hapticFeedbackEnabled) {
                                                        HapticUtil.performAppHaptic(
                                                            context = context,
                                                            view = view,
                                                            enabled = hapticFeedbackEnabled,
                                                            intensityLevel = hapticIntensity
                                                        )
                                                    }
                                                },
                                                onValueChangeFinished = {
                                                    onSliderDraggingChange(false)
                                                    if (!isApiSliderEnabled) return@Slider
                                                    val finishedApi = currentSliderApi.roundToInt()
                                                    if (!simulatedApiEnabled || finishedApi != effectiveApi) {
                                                        onSetSimulatedApi(true, finishedApi)
                                                    }
                                                },
                                                valueRange = sliderMin..safeSliderMax,
                                                steps = if (isApiSliderEnabled) sliderSteps else 0,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = MaterialTheme.colorScheme.primary,
                                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                                    activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f),
                                                    inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .semantics { contentDescription = apiSliderCd }
                                                    .testTag("slider_simulated_api")
                                            )
                                        }
                                    }

                                    // Dynamic API Feature Legend
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = stringResource(R.string.dev_api_feature_compatibility, realDeviceApi),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    val apiFeatures = remember {
                                        listOf(
                                            R.string.dev_feature_vibration_effect to 26,
                                            R.string.dev_feature_edge_to_edge to 29,
                                            R.string.dev_feature_material_you to 31,
                                            R.string.dev_feature_blur_effect to 31,
                                            R.string.dev_feature_border_glow to 31,
                                            R.string.dev_feature_swipe_gestures to 33
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        apiFeatures.forEach { (nameResId, minApi) ->
                                            val isAvailable = effectiveApi >= minApi
                                            val pillBg = GlassDialogDefaults.pillOptionBackgroundColor(selected = isAvailable)
                                            val pillBorder = BorderStroke(
                                                0.75.dp,
                                                GlassDialogDefaults.pillOptionBorderColor(isAvailable, glassProps)
                                            )
                                            val textColor = if (isAvailable) colorScheme.primary else colorScheme.primary.copy(alpha = 0.42f)
                                            val featureName = stringResource(nameResId)
                                            val apiSuffix = stringResource(R.string.dev_api_level_plus, minApi)

                                            Box(
                                                modifier = Modifier
                                                    .clip(GlassDialogDefaults.UnifiedPillShape)
                                                    .background(pillBg)
                                                    .border(
                                                        border = pillBorder,
                                                        shape = GlassDialogDefaults.UnifiedPillShape
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier.wrapContentWidth()
                                                ) {
                                                    Icon(
                                                        imageVector = if (isAvailable) Icons.Default.Check else Icons.Default.Close,
                                                        contentDescription = null,
                                                        tint = if (isAvailable) colorScheme.primary else colorScheme.primary.copy(alpha = 0.3f),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "$featureName ($apiSuffix)",
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isAvailable) FontWeight.Bold else FontWeight.Medium,
                                                        color = textColor,
                                                        softWrap = true,
                                                        lineHeight = 13.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        SettingsDevCard.PERFORMANCE -> {
                            @Composable
                            fun tierLabel(tier: PerformanceTier): String = when (tier) {
                                PerformanceTier.LOW_END -> stringResource(R.string.dev_perf_tier_low)
                                PerformanceTier.MID_RANGE -> stringResource(R.string.dev_perf_tier_mid)
                                PerformanceTier.HIGH_END -> stringResource(R.string.dev_perf_tier_high)
                            }
                            var isDraggingPerfLevel by remember { mutableStateOf(false) }
                            var sliderPerfLevel by remember {
                                mutableFloatStateOf(performanceProfile.manualTier.level.toFloat())
                            }
                            LaunchedEffect(performanceProfile.manualTier, isDraggingPerfLevel) {
                                if (!isDraggingPerfLevel) {
                                    sliderPerfLevel = performanceProfile.manualTier.level.toFloat()
                                }
                            }
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.dev_perf_title),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.dev_perf_desc),
                                        fontSize = 12.sp,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val ramDisplay = if (hardwareTotalRamMb > 0L) "${hardwareTotalRamMb} MB" else "N/A"
                                    Text(
                                        text = stringResource(
                                            R.string.dev_perf_detected_specs,
                                            tierLabel(performanceProfile.hardwareTier),
                                            ramDisplay,
                                            hardwareCpuCores
                                        ),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.dev_perf_effective_label,
                                            tierLabel(performanceProfile.effectiveTier)
                                        ),
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (performanceProfile.isForcedLowEndByApi) colorScheme.error else colorScheme.primary,
                                        modifier = Modifier.testTag("text_effective_performance_tier")
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dev_perf_override_switch),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colorScheme.primary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp)
                                        )
                                        GlassSettingsSwitch(
                                            checked = performanceProfile.isManualOverride,
                                            onCheckedChange = { checked ->
                                                triggerHaptic()
                                                onSetPerformanceProfile(checked, performanceProfile.manualTier)
                                            },
                                            glassProps = glassProps,
                                            modifier = Modifier.testTag("switch_performance_override")
                                        )
                                    }

                                    if (performanceProfile.isManualOverride) {
                                        val selectedTier = PerformanceTier.fromLevel(sliderPerfLevel.roundToInt())
                                        val perfSliderPillShape = GlassDialogDefaults.NestedPanelShape
                                        val perfSliderCd = stringResource(
                                            R.string.cd_slider_performance_profile,
                                            tierLabel(selectedTier)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp)
                                                .clip(perfSliderPillShape)
                                                .background(GlassDialogDefaults.cardBackgroundColor())
                                                .border(GlassDialogDefaults.hairlineBorderStroke(glassProps), shape = perfSliderPillShape)
                                                .padding(horizontal = 20.dp, vertical = 16.dp)
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.dev_perf_manual_slider_label,
                                                    tierLabel(selectedTier)
                                                ),
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Slider(
                                                value = sliderPerfLevel,
                                                onValueChange = { newValue ->
                                                    if (!newValue.isFinite()) return@Slider
                                                    isDraggingPerfLevel = true
                                                    val nextLevel = newValue.roundToInt().coerceIn(0, 2)
                                                    val prevLevel = sliderPerfLevel.roundToInt().coerceIn(0, 2)
                                                    sliderPerfLevel = nextLevel.toFloat()
                                                    if (nextLevel != prevLevel) {
                                                        triggerHaptic()
                                                        onSetPerformanceProfile(true, PerformanceTier.fromLevel(nextLevel))
                                                    }
                                                },
                                                onValueChangeFinished = {
                                                    isDraggingPerfLevel = false
                                                    val finishedTier = PerformanceTier.fromLevel(
                                                        sliderPerfLevel.roundToInt().coerceIn(0, 2)
                                                    )
                                                    if (!performanceProfile.isManualOverride || finishedTier != performanceProfile.manualTier) {
                                                        onSetPerformanceProfile(true, finishedTier)
                                                    }
                                                },
                                                valueRange = 0f..2f,
                                                steps = 1,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = colorScheme.primary,
                                                    activeTrackColor = colorScheme.primary,
                                                    inactiveTrackColor = colorScheme.onSurface.copy(alpha = 0.1f),
                                                    activeTickColor = colorScheme.onPrimary.copy(alpha = 0.4f),
                                                    inactiveTickColor = colorScheme.onSurface.copy(alpha = 0.15f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .semantics { contentDescription = perfSliderCd }
                                                    .testTag("slider_performance_profile")
                                            )
                                        }
                                    }

                                    if (performanceProfile.isForcedLowEndByApi) {
                                        Text(
                                            text = stringResource(R.string.dev_perf_warning_api_forced_low),
                                            fontSize = 12.sp,
                                            color = colorScheme.error,
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .testTag("text_perf_warning_api")
                                        )
                                    } else if (performanceProfile.isManualAboveHardware) {
                                        Text(
                                            text = stringResource(R.string.dev_perf_warning_above_hardware),
                                            fontSize = 12.sp,
                                            color = colorScheme.error,
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .testTag("text_perf_warning_hardware")
                                        )
                                    }
                                }
                            }
                        }
                        SettingsDevCard.HAPTIC -> {
                            // Card 3: Haptic Feedback with hardware motor detection
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            val hapticTextColor = if (isHapticUsable) {
                                                colorScheme.primary
                                            } else {
                                                colorScheme.primary.copy(alpha = 0.3f)
                                            }
                                            Text(
                                                text = stringResource(R.string.dev_haptic_title),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = hapticTextColor
                                            )
                                            Text(
                                                text = stringResource(R.string.dev_haptic_desc),
                                                fontSize = 12.sp,
                                                color = hapticTextColor
                                            )
                                        }
                                        GlassSettingsSwitch(
                                            checked = if (isHapticUsable) hapticFeedbackEnabled else false,
                                            onCheckedChange = if (isHapticUsable) {
                                                { enabled ->
                                                    onToggleHapticFeedback(enabled)
                                                    if (enabled) {
                                                        HapticUtil.performAppHaptic(
                                                            context,
                                                            view,
                                                            true,
                                                            sliderIntensity.roundToInt().coerceIn(1, 10)
                                                        )
                                                    }
                                                }
                                            } else null,
                                            enabled = isHapticUsable,
                                            glassProps = glassProps,
                                            modifier = Modifier.testTag("switch_haptic_feedback")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val motorLabel = when (hapticMotorType) {
                                        HapticMotorType.LRA -> "LRA (Linear Resonant Actuator)"
                                        HapticMotorType.ERM -> "ERM (Eccentric Rotating Mass)"
                                        else -> "NONE"
                                    }

                                    Text(
                                        text = "${stringResource(R.string.dev_haptic_detected_motor)}: $motorLabel",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isHapticUsable) {
                                            colorScheme.primary
                                        } else {
                                            colorScheme.primary.copy(alpha = 0.3f)
                                        }
                                    )

                                    // Haptic Intensity Slider Pill (10 levels: 1..10, default 5)
                                    val currentLevel = sliderIntensity.roundToInt().coerceIn(1, 10)
                                    val sliderPillShape = GlassDialogDefaults.UnifiedPillShape
                                    val sliderPillBg = GlassDialogDefaults.cardBackgroundColor()
                                    val sliderPillBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp)
                                            .clip(sliderPillShape)
                                            .background(sliderPillBg)
                                            .border(sliderPillBorder, shape = sliderPillShape)
                                            .padding(horizontal = 20.dp, vertical = 16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val sliderLabelColor = if (isIntensitySliderEnabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                            }
                                            Text(
                                                text = stringResource(R.string.dev_haptic_intensity_label),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sliderLabelColor
                                            )
                                            Text(
                                                text = stringResource(R.string.dev_haptic_intensity_level, currentLevel),
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = sliderLabelColor,
                                                modifier = Modifier.testTag("text_haptic_intensity_level")
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        val hapticSliderCd = stringResource(R.string.cd_slider_haptic_intensity, currentLevel)
                                        Slider(
                                            value = sliderIntensity,
                                            onValueChange = { newValue ->
                                                if (!newValue.isFinite()) return@Slider
                                                isDraggingHapticIntensity = true
                                                val newLevel = newValue.roundToInt().coerceIn(1, 10)
                                                val previousLevel = sliderIntensity.roundToInt().coerceIn(1, 10)
                                                sliderIntensity = newLevel.toFloat()
                                                if (newLevel != previousLevel) {
                                                    onSetHapticIntensity(newLevel)
                                                    HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, newLevel)
                                                }
                                            },
                                            onValueChangeFinished = {
                                                isDraggingHapticIntensity = false
                                                val finishedLevel = sliderIntensity.roundToInt().coerceIn(1, 10)
                                                if (finishedLevel != hapticIntensity.coerceIn(1, 10)) {
                                                    onSetHapticIntensity(finishedLevel)
                                                }
                                            },
                                            valueRange = 1f..10f,
                                            steps = 8,
                                            enabled = isIntensitySliderEnabled,
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f),
                                                inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                                disabledThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                disabledActiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                                disabledInactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                                disabledActiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                                disabledInactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .semantics { contentDescription = hapticSliderCd }
                                                .testTag("slider_haptic_intensity")
                                        )
                                    }

                                    if (!hasVibratorMotor) {
                                        Text(
                                            text = stringResource(R.string.dev_haptic_unsupported_device),
                                            fontSize = 12.sp,
                                            color = colorScheme.error,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    } else if (effectiveApi < 26) {
                                        Text(
                                            text = stringResource(R.string.dev_haptic_unsupported_api),
                                            fontSize = 12.sp,
                                            color = colorScheme.error,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        SettingsDevCard.CURRENCY_UPDATES -> {
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.dev_currency_sync_title),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.primary
                                            )
                                            Text(
                                                text = stringResource(R.string.dev_currency_sync_desc),
                                                fontSize = 12.sp,
                                                color = colorScheme.primary
                                            )
                                        }
                                        GlassSettingsSwitch(
                                            checked = currencySyncEnabled,
                                            onCheckedChange = { enabled ->
                                                HapticUtil.performAppHaptic(
                                                    context = context,
                                                    view = view,
                                                    enabled = hapticFeedbackEnabled,
                                                    intensityLevel = hapticIntensity
                                                )
                                                onToggleCurrencySync(enabled)
                                            },
                                            glassProps = glassProps,
                                            modifier = Modifier.testTag("switch_currency_sync")
                                        )
                                    }

                                    // Currency Sync Interval Slider Pill (1..24 hours, styled identically to Haptic Intensity)
                                    val currentSyncHours = sliderCurrencySyncHours.roundToInt().coerceIn(1, 24)
                                    val syncSliderPillShape = GlassDialogDefaults.UnifiedPillShape
                                    val syncSliderPillBg = GlassDialogDefaults.cardBackgroundColor()
                                    val syncSliderPillBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp)
                                            .clip(syncSliderPillShape)
                                            .background(syncSliderPillBg)
                                            .border(syncSliderPillBorder, shape = syncSliderPillShape)
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        val syncSliderLabelColor = if (currencySyncEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        }
                                        val intervalText = if (currentSyncHours == 1) {
                                            stringResource(R.string.dev_currency_sync_interval_hour_singular, currentSyncHours)
                                        } else {
                                            stringResource(R.string.dev_currency_sync_interval_hours, currentSyncHours)
                                        }
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            itemVerticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.dev_currency_sync_interval_label),
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = syncSliderLabelColor,
                                                modifier = Modifier.padding(end = 8.dp)
                                            )
                                            Text(
                                                text = intervalText,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = syncSliderLabelColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.testTag("text_currency_sync_interval")
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        val syncSliderCd = stringResource(
                                            R.string.cd_slider_currency_sync_interval,
                                            currentSyncHours
                                        )
                                        Slider(
                                            value = sliderCurrencySyncHours,
                                            onValueChange = { newValue ->
                                                if (!newValue.isFinite()) return@Slider
                                                isDraggingCurrencySyncHours = true
                                                val newHours = newValue.roundToInt().coerceIn(1, 24)
                                                val previousHours = sliderCurrencySyncHours.roundToInt().coerceIn(1, 24)
                                                sliderCurrencySyncHours = newHours.toFloat()
                                                if (newHours != previousHours) {
                                                    onSetCurrencySyncIntervalHours(newHours)
                                                    HapticUtil.performAppHaptic(
                                                        context = context,
                                                        view = view,
                                                        enabled = hapticFeedbackEnabled,
                                                        intensityLevel = hapticIntensity
                                                    )
                                                }
                                            },
                                            onValueChangeFinished = {
                                                isDraggingCurrencySyncHours = false
                                                val finishedHours = sliderCurrencySyncHours.roundToInt().coerceIn(1, 24)
                                                if (finishedHours != currencySyncIntervalHours) {
                                                    onSetCurrencySyncIntervalHours(finishedHours)
                                                }
                                            },
                                            valueRange = 1f..24f,
                                            steps = 22,
                                            enabled = currencySyncEnabled,
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f),
                                                inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                                disabledThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                disabledActiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                                disabledInactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                                disabledActiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                                disabledInactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .semantics { contentDescription = syncSliderCd }
                                                .testTag("slider_currency_sync_interval")
                                        )
                                    }
                                }
                            }
                        }
                        SettingsDevCard.AUTO_RESULT -> {
                            // Card 4: Auto Result Switch
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 20.dp,
                                    vertical = 16.dp
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 82.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = stringResource(R.string.dev_auto_result_title),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.dev_auto_result_desc),
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    GlassSettingsSwitch(
                                        checked = autoResultEnabled,
                                        onCheckedChange = {
                                            triggerHaptic()
                                            onToggleAutoResult(it)
                                        },
                                        glassProps = glassProps,
                                        modifier = Modifier.testTag("switch_auto_result")
                                    )
                                }
                            }
                        }
                        SettingsDevCard.COPY_ON_EQUALS -> {
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 20.dp,
                                    vertical = 16.dp
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 82.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = stringResource(R.string.dev_copy_on_equals_title),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.dev_copy_on_equals_desc),
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    GlassSettingsSwitch(
                                        checked = copyOnEqualsEnabled,
                                        onCheckedChange = {
                                            triggerHaptic()
                                            onToggleCopyOnEquals(it)
                                        },
                                        glassProps = glassProps,
                                        modifier = Modifier.testTag("switch_copy_on_equals")
                                    )
                                }
                            }
                        }
                        SettingsDevCard.LIFECYCLE -> {
                            // Card 5: Lifecycle & State
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 20.dp,
                                    vertical = 16.dp
                                )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.dev_lifecycle_title),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Status: $lifecycleStatus",
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                triggerHaptic()
                                                onSimulateBackground()
                                            },
                                            shape = GlassDialogDefaults.UnifiedPillShape,
                                            border = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                                horizontal = 10.dp,
                                                vertical = 8.dp
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_simulate_background")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.dev_btn_background),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (BuildConfig.DEBUG) {
                                            Button(
                                                onClick = {
                                                    triggerHaptic()
                                                    onTestCrashProtection()
                                                },
                                                shape = GlassDialogDefaults.UnifiedPillShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                                    horizontal = 10.dp,
                                                    vertical = 8.dp
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("btn_test_crash_protection")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.dev_btn_crash_test),
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        SettingsDevCard.CLEAR_CACHE -> {
                            // Card 6: Cache leeren (Eigene Karte)
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.dev_clear_cache_title),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.dev_clear_cache_desc),
                                        fontSize = 12.sp,
                                        color = colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val cacheClearedMsg = stringResource(R.string.toast_cache_cleared)
                                    val cacheErrorMsg = stringResource(R.string.toast_cache_error)
                                    Button(
                                        onClick = {
                                            triggerHaptic()
                                            coroutineScope.launch {
                                                val appContext = context.applicationContext ?: context
                                                val success = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        com.limonatalp4.glasscalcproject.data.preferences.StorageSanitizer
                                                            .clearDisposableCaches(appContext)
                                                    }.isSuccess
                                                }
                                                val msg = if (success) cacheClearedMsg else cacheErrorMsg
                                                Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("btn_clear_cache"),
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        border = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = true),
                                            contentColor = colorScheme.primary
                                        )
                                    ) {
                                        Text(stringResource(R.string.dev_btn_clear_cache), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        SettingsDevCard.RESET_STORAGE -> {
                            // Card 7: App-Speicher zurücksetzen
                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.dev_reset_storage_title),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.error
                                    )
                                    Text(
                                        text = stringResource(R.string.dev_reset_storage_desc),
                                        fontSize = 12.sp,
                                        color = colorScheme.primary
                                    )
                                    Button(
                                        onClick = {
                                            triggerHaptic()
                                            onResetAppRequest()
                                        },
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp)
                                            .testTag("btn_reset_storage")
                                    ) {
                                        Text(stringResource(R.string.dev_btn_reset_storage), fontWeight = FontWeight.Bold)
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
private fun InformationSection(
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    legalNoticesAccordionOpen: Boolean,
    apacheAccordionOpen: Boolean,
    sqlCipherAccordionOpen: Boolean,
    onToggleLegalNotices: () -> Unit,
    onToggleApache: () -> Unit,
    onToggleSqlCipher: () -> Unit,
    triggerHaptic: () -> Unit,
    context: android.content.Context,
    searchVisibility: SettingsSearchVisibility? = null,
    isSearchActive: Boolean = false
) {
    val orderedInfoCards = searchVisibility?.orderedInfoCards ?: SettingsInfoCard.entries
    val topLevelCards = orderedInfoCards.filter {
        it == SettingsInfoCard.VERSION || it == SettingsInfoCard.GITHUB
    }
    val defaultLegalOrder = listOf(
        SettingsInfoCard.OSS,
        SettingsInfoCard.APACHE,
        SettingsInfoCard.SQLCIPHER,
        SettingsInfoCard.FRANKFURTER_API
    )
    val legalCards = if (isSearchActive) {
        orderedInfoCards.filter { it !in topLevelCards }
    } else {
        defaultLegalOrder.filter { it in orderedInfoCards }
    }

    val innerCardBg = GlassDialogDefaults.cardBackgroundColor()
    val innerCardBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
    val infoIconPillBg = GlassDialogDefaults.subtlePillBackgroundColor(glassProps)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        topLevelCards.forEach { infoCard ->
            when (infoCard) {
                SettingsInfoCard.VERSION -> {
                    // App Version Card (Pill-Design)
                    SettingsGlassCard(
                        glassProps = glassProps,
                        shape = GlassDialogDefaults.UnifiedPillShape,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 56.dp)
                            .testTag("card_app_version")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "GlassCalc v${BuildConfig.VERSION_NAME}",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.app_version_subtitle),
                                fontSize = 12.sp,
                                color = colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.copyright_notice),
                                fontSize = 11.sp,
                                color = colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                SettingsInfoCard.GITHUB -> {
                    // GitHub Repository Card (Pill-Design)
                    val githubCardInteraction = remember { MutableInteractionSource() }
                    val githubFallbackMsg = stringResource(R.string.info_github_repo)

                    SettingsGlassCard(
                        glassProps = glassProps,
                        shape = GlassDialogDefaults.UnifiedPillShape,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        onClick = {
                            triggerHaptic()
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, "https://github.com/LimoLP4/GlassCalc-Android/releases/".toUri())
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, githubFallbackMsg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        role = Role.Button,
                        interactionSource = githubCardInteraction,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 56.dp)
                            .pressScale(githubCardInteraction)
                            .testTag("card_github_repo")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.info_github_repo),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary
                                )
                                Text(
                                    text = "LimoLP4/GlassCalc-Android",
                                    fontSize = 12.sp,
                                    color = colorScheme.primary
                                )
                            }
                            GlassSurface(
                                shape = CircleShape,
                                customBgColor = infoIconPillBg,
                                borderStroke = innerCardBorder,
                                enableBorderGlow = false,
                                modifier = Modifier.testTag("github_repo_icon_pill")
                            ) {
                                Box(
                                    modifier = Modifier.padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInBrowser,
                                        contentDescription = stringResource(R.string.info_github_repo),
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        if (legalCards.isNotEmpty()) {
            SettingsAccordionCard(
                title = stringResource(R.string.info_accordion_legal_notices),
                expanded = legalNoticesAccordionOpen,
                onToggle = onToggleLegalNotices,
                isTiefschwarz = isTiefschwarz,
                colorScheme = colorScheme,
                glassProps = glassProps,
                triggerHaptic = triggerHaptic,
                cardTestTag = "card_legal_notices_accordion",
                toggleButtonTestTag = "btn_toggle_legal_notices_accordion",
                chevronLabel = "legal_notices_chevron_rotation"
            ) {
                legalCards.forEach { legalCard ->
                    when (legalCard) {
                        SettingsInfoCard.OSS -> {
                            // a) Third-Party OSS Licenses card (clickable card opens OSS licenses)
                            val ossErrorMsg = stringResource(R.string.info_oss_licenses)
                            val openOssLicenses: () -> Unit = {
                                triggerHaptic()
                                try {
                                    @Suppress("DEPRECATION")
                                    val intent = Intent(context, com.google.android.gms.oss.licenses.OssLicensesMenuActivity::class.java)
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, ossErrorMsg, Toast.LENGTH_SHORT).show()
                                }
                            }
                            val ossCardInteraction = remember { MutableInteractionSource() }

                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                backgroundColor = innerCardBg,
                                borderStroke = innerCardBorder,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                                onClick = openOssLicenses,
                                role = Role.Button,
                                interactionSource = ossCardInteraction,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 56.dp)
                                    .pressScale(ossCardInteraction)
                                    .testTag("card_oss_licenses")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.info_oss_licenses),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.info_oss_licenses_desc),
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            color = colorScheme.primary
                                        )
                                    }
                                    GlassSurface(
                                        shape = CircleShape,
                                        customBgColor = infoIconPillBg,
                                        borderStroke = innerCardBorder,
                                        enableBorderGlow = false,
                                        modifier = Modifier.testTag("oss_licenses_icon_pill")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = stringResource(R.string.info_oss_licenses),
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        SettingsInfoCard.APACHE -> {
                            // b) Apache License 2.0 (expandable license text)
                            val effectiveApacheOpen = apacheAccordionOpen || (isSearchActive && legalCards.size == 1)
                            val apacheChevronRotation by animateFloatAsState(
                                targetValue = if (effectiveApacheOpen) 180f else 0f,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                label = "apache_chevron_rotation"
                            )
                            val apacheCardInteraction = remember { MutableInteractionSource() }
                            val apachePillInteraction = remember { MutableInteractionSource() }

                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                backgroundColor = innerCardBg,
                                borderStroke = innerCardBorder,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                                onClick = {
                                    triggerHaptic()
                                    onToggleApache()
                                },
                                role = Role.Button,
                                interactionSource = apacheCardInteraction,
                                modifier = Modifier.testTag("card_apache_license")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Apache License 2.0",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                triggerHaptic()
                                                onToggleApache()
                                            },
                                            interactionSource = apachePillInteraction,
                                            modifier = Modifier.testTag("btn_toggle_apache_license")
                                        ) {
                                            GlassSurface(
                                                shape = CircleShape,
                                                customBgColor = infoIconPillBg,
                                                borderStroke = innerCardBorder,
                                                enableBorderGlow = false,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .pressScale(apachePillInteraction)
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ExpandMore,
                                                        contentDescription = "Apache License 2.0",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .graphicsLayer { rotationZ = apacheChevronRotation }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = effectiveApacheOpen,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Text(
                                            text = "Copyright 2026 limonatalp4\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\n    http://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License.",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = colorScheme.primary,
                                            modifier = Modifier.padding(top = 4.dp, end = 6.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        SettingsInfoCard.SQLCIPHER -> {
                            // SQLCipher (BSD 3-Clause), OpenSSL 1.1.1 (OpenSSL/SSLeay), and SQLite (Public Domain)
                            val effectiveSqlCipherOpen = sqlCipherAccordionOpen || (isSearchActive && legalCards.size == 1)
                            val sqlCipherChevronRotation by animateFloatAsState(
                                targetValue = if (effectiveSqlCipherOpen) 180f else 0f,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                label = "sqlcipher_chevron_rotation"
                            )
                            val sqlCipherCardInteraction = remember { MutableInteractionSource() }
                            val sqlCipherPillInteraction = remember { MutableInteractionSource() }

                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                backgroundColor = innerCardBg,
                                borderStroke = innerCardBorder,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                                onClick = {
                                    triggerHaptic()
                                    onToggleSqlCipher()
                                },
                                role = Role.Button,
                                interactionSource = sqlCipherCardInteraction,
                                modifier = Modifier.testTag("card_sqlcipher_license")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "SQLCipher / OpenSSL / SQLite",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                triggerHaptic()
                                                onToggleSqlCipher()
                                            },
                                            interactionSource = sqlCipherPillInteraction,
                                            modifier = Modifier.testTag("btn_toggle_sqlcipher_license")
                                        ) {
                                            GlassSurface(
                                                shape = CircleShape,
                                                customBgColor = infoIconPillBg,
                                                borderStroke = innerCardBorder,
                                                enableBorderGlow = false,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .pressScale(sqlCipherPillInteraction)
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ExpandMore,
                                                        contentDescription = "SQLCipher, OpenSSL, SQLite",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .graphicsLayer { rotationZ = sqlCipherChevronRotation }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = effectiveSqlCipherOpen,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Text(
                                            text = SQLCIPHER_THIRD_PARTY_NOTICE,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = colorScheme.primary,
                                            modifier = Modifier.padding(top = 4.dp, end = 6.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        SettingsInfoCard.FRANKFURTER_API -> {
                            // c) Frankfurter API card with link
                            val frankfurterCardInteraction = remember { MutableInteractionSource() }
                            val frankfurterFallbackMsg = stringResource(R.string.info_oss_frankfurter_title)

                            SettingsGlassCard(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.NestedPanelShape,
                                backgroundColor = innerCardBg,
                                borderStroke = innerCardBorder,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                                onClick = {
                                    triggerHaptic()
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, "https://frankfurter.dev/".toUri())
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            frankfurterFallbackMsg,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                role = Role.Button,
                                interactionSource = frankfurterCardInteraction,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 56.dp)
                                    .pressScale(frankfurterCardInteraction)
                                    .testTag("card_frankfurter_api")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.info_oss_frankfurter_title),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.info_frankfurter_desc),
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            color = colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.info_oss_frankfurter_license),
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            color = colorScheme.primary
                                        )
                                    }
                                    GlassSurface(
                                        shape = CircleShape,
                                        customBgColor = infoIconPillBg,
                                        borderStroke = innerCardBorder,
                                        enableBorderGlow = false,
                                        modifier = Modifier.testTag("frankfurter_api_icon_pill")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.OpenInBrowser,
                                                contentDescription = stringResource(R.string.info_oss_frankfurter_title),
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageSection(
    currentLanguage: String,
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    languageAccordionOpen: Boolean,
    onToggleLanguageAccordion: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit,
    triggerHaptic: () -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    onSetDismissing: (Boolean) -> Unit,
    visibleLanguages: List<Language> = Language.entries
) {
    if (visibleLanguages.isEmpty()) return

    SettingsAccordionCard(
        title = stringResource(R.string.language_accordion_title),
        expanded = languageAccordionOpen,
        onToggle = onToggleLanguageAccordion,
        isTiefschwarz = isTiefschwarz,
        colorScheme = colorScheme,
        glassProps = glassProps,
        triggerHaptic = triggerHaptic,
        cardTestTag = "card_language_accordion",
        toggleButtonTestTag = "btn_toggle_language_accordion",
        chevronLabel = "language_chevron_rotation"
    ) {
        visibleLanguages.forEach { langOption ->
            val isSelected = when (langOption) {
                Language.SYSTEM -> currentLanguage.isBlank() || currentLanguage.equals("SYSTEM", ignoreCase = true)
                else -> currentLanguage.equals(langOption.localeTag, ignoreCase = true)
            }

            SettingsPillOption(
                selected = isSelected,
                onClick = {
                    triggerHaptic()
                    onSelectLanguage(langOption.localeTag)
                    onDismiss()
                },
                title = stringResource(langOption.stringResId),
                glassProps = glassProps,
                testTag = "radio_lang_${langOption.name}"
            )
        }
    }
}

@Composable
private fun SettingsPillOption(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    testTag: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    fontFamily: FontFamily? = null,
    trailing: @Composable (() -> Unit)? = null,
    minHeight: Dp = GlassDialogDefaults.PillOptionExpandedMinHeight,
    descriptionTestTag: String? = null,
    errorTestTag: String? = null
) {
    val hasSecondaryText = description != null || errorText != null

    GlassPillOptionContainer(
        selected = selected,
        onClick = onClick,
        glassProps = glassProps,
        modifier = modifier.testTag(testTag),
        enabled = enabled,
        minHeight = minHeight,
        contentPadding = GlassDialogDefaults.PillOptionPadding,
        animationLabel = "pill_$testTag"
    ) { textColor ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    },
                    disabledSelectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    disabledUnselectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                ),
                enabled = enabled
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = fontFamily,
                    color = textColor,
                    maxLines = if (hasSecondaryText) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (description != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (descriptionTestTag != null) Modifier.testTag(descriptionTestTag) else Modifier
                    )
                }

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = errorText,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (errorTestTag != null) Modifier.testTag(errorTestTag) else Modifier
                    )
                }
            }

            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
private fun SettingsGlassCard(
    glassProps: com.limonatalp4.glasscalcproject.ui.theme.GlassThemeProperties,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = GlassDialogDefaults.SettingsCardShape,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = GlassDialogDefaults.SettingsCardContentPadding,
    backgroundColor: Color = GlassDialogDefaults.cardBackgroundColor(),
    borderStroke: BorderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    GlassCardContainer(
        glassProps = glassProps,
        modifier = modifier,
        shape = shape,
        contentPadding = contentPadding,
        backgroundColor = backgroundColor,
        borderStroke = borderStroke,
        onClick = onClick,
        enabled = enabled,
        role = role,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun SettingsTabBar(
    selectedTab: Int,
    isTiefschwarz: Boolean,
    colorScheme: androidx.compose.material3.ColorScheme,
    onSelectTab: (Int) -> Unit
) {
    val appearanceLabel = stringResource(R.string.title_appearance)
    val helpLabel = stringResource(R.string.title_help)
    val languageLabel = stringResource(R.string.tab_language)
    val infoLabel = stringResource(R.string.title_info)
    val devLabel = stringResource(R.string.title_dev_options)
    val tabs = remember(appearanceLabel, helpLabel, languageLabel, infoLabel, devLabel) {
        listOf(
            GlassPillTabItem(Icons.Default.Palette, appearanceLabel, "tab_settings_0"),
            GlassPillTabItem(Icons.Default.Description, helpLabel, "tab_settings_1"),
            GlassPillTabItem(Icons.Default.Language, languageLabel, "tab_settings_2"),
            GlassPillTabItem(Icons.Default.Info, infoLabel, "tab_settings_3"),
            GlassPillTabItem(Icons.Default.DeveloperMode, devLabel, "tab_settings_4")
        )
    }

    GlassAutoCenterPillTabBar(
        items = tabs,
        selectedIndex = selectedTab,
        onSelectIndex = onSelectTab,
        isTiefschwarz = isTiefschwarz,
        glassProps = LocalGlassProperties.current,
        fillMaxWidth = false,
        minTabHeight = 36.dp,
        tabPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp, horizontal = 10.dp),
        labelFontSize = 12.sp,
        activeIndicatorColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = true),
        activeContentColor = MaterialTheme.colorScheme.primary,
        inactiveContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
        animationLabelPrefix = "settings_tab"
    )
}

private const val SQLCIPHER_THIRD_PARTY_NOTICE = """SQLCipher (net.zetetic:android-database-sqlcipher:4.5.4)
Copyright (c) 2008-2023, ZETETIC LLC
All rights reserved.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:
  * Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.
  * Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.
  * Neither the name of the ZETETIC LLC nor the names of its contributors may be used to endorse or promote products derived from this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY ZETETIC LLC ''AS IS'' AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL ZETETIC LLC BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

OpenSSL 1.1.1 (bundled with SQLCipher 4.5.4)
This product includes software developed by the OpenSSL Project for use in the OpenSSL Toolkit. (http://www.openssl.org/)

This product includes cryptographic software written by Eric Young (eay@cryptsoft.com).

This product includes software written by Tim Hudson (tjh@cryptsoft.com).

SQLite (bundled with SQLCipher)
SQLite is in the Public Domain. (https://www.sqlite.org/)"""

