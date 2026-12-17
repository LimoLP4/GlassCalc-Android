@file:Suppress("DEPRECATION")

package com.limonatalp4.glasscalcproject.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.domain.converter.UnitCategory
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.window.core.layout.WindowWidthSizeClass
import androidx.window.core.layout.WindowHeightSizeClass
import com.limonatalp4.glasscalcproject.ui.layout.ComputedDisplayLayout
import com.limonatalp4.glasscalcproject.ui.layout.DisplayLayoutProfileManager
import com.limonatalp4.glasscalcproject.ui.layout.LayoutOrientation
import com.limonatalp4.glasscalcproject.ui.components.ButtonType
import com.limonatalp4.glasscalcproject.ui.components.DrawerFormulaSearch
import com.limonatalp4.glasscalcproject.ui.components.GlassAppBackgroundLayer
import com.limonatalp4.glasscalcproject.ui.components.GlassCalculatorButton
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassDisplay
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberAdaptiveGlassState
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.calculateContrastContentColor
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalDeviceTiltProvider
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import com.limonatalp4.glasscalcproject.ui.util.ShortcutDestination
import com.limonatalp4.glasscalcproject.ui.util.rememberGyroscopeTiltProvider
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorDisplayState
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel

@Immutable
private data class CalculatorKeypadActions(
    val onCharacterInput: (String) -> Unit,
    val onScientificFunction: (String) -> Unit,
    val onConstant: (String) -> Unit,
    val onPower: (String) -> Unit,
    val onFractionSlash: () -> Unit,
    val onNthRoot: () -> Unit,
    val onToggleSign: () -> Unit,
    val onDelete: () -> Unit,
    val onClearAll: () -> Unit,
    val onEquals: () -> Unit,
    val onToggleAngleMode: () -> Unit,
    val onToggleScientificPanel: () -> Unit,
    val onOpenConstants: () -> Unit,
    val onCursorPositionChanged: (Int) -> Unit,
    val onExpressionChange: (String, Int) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val glassProps = LocalGlassProperties.current
    val colorScheme = MaterialTheme.colorScheme
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    @Suppress("DEPRECATION")
    val widthSizeClass = adaptiveInfo.windowSizeClass.windowWidthSizeClass
    val isTabletOrMedium = widthSizeClass == WindowWidthSizeClass.EXPANDED ||
        widthSizeClass == WindowWidthSizeClass.MEDIUM

    val context = LocalContext.current
    val rootView = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentAppIcon by viewModel.currentAppIcon.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var isDrawerOpen by rememberSaveable { mutableStateOf(false) }
    val appIconBitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = context,
        key2 = currentAppIcon,
        key3 = isDrawerOpen
    ) {
        if (isDrawerOpen && value == null) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                runCatching {
                    val drawable = ContextCompat.getDrawable(context, currentAppIcon.iconResId)
                        ?: context.packageManager.getApplicationIcon(context.packageName)
                    drawable.toBitmap(128, 128).asImageBitmap()
                }.getOrNull()
            }
        }
    }
    var lastActiveScreenTag by rememberSaveable { mutableStateOf("nav_item_calculator") }
    var openedFromDrawer by rememberSaveable { mutableStateOf(false) }
    val menuVisibleState = remember { androidx.compose.animation.core.MutableTransitionState(isDrawerOpen) }

    val isScientificExpanded by viewModel.isScientificExpanded.collectAsState()
    val angleMode by viewModel.angleMode.collectAsState()
    val hapticFeedbackEnabled by viewModel.hapticFeedbackEnabled.collectAsState()
    val hapticIntensity by viewModel.hapticIntensity.collectAsState()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsState()
    val customBackgroundUri by viewModel.customBackgroundUri.collectAsState()
    val useSystemLiveWallpaper by viewModel.useSystemLiveWallpaper.collectAsState()
    val suggestedBackgroundAccentColor by viewModel.suggestedBackgroundAccentColor.collectAsState()
    val pendingShortcutDestination by viewModel.pendingShortcutDestination.collectAsState()
    val simulatedApiEnabled by viewModel.simulatedApiEnabled.collectAsState()
    val simulatedApiLevel by viewModel.simulatedApiLevel.collectAsState()
    val backgroundScrimAlpha by viewModel.backgroundScrimAlpha.collectAsState()
    val effectiveApiLevel = if (simulatedApiEnabled) simulatedApiLevel else android.os.Build.VERSION.SDK_INT
    val isLiveWallpaperActive = useSystemLiveWallpaper && effectiveApiLevel >= android.os.Build.VERSION_CODES.S
    val displayFont by viewModel.displayFont.collectAsState()
    val customFontPath by viewModel.customFontPath.collectAsState()
    val customFontName by viewModel.customFontName.collectAsState()
    val customFontFamily by viewModel.customFontFamily.collectAsState()
    val copyOnEqualsEnabled by viewModel.copyOnEqualsEnabled.collectAsState()
    val performanceProfile by viewModel.performanceProfile.collectAsState()
    val isIntegrityCompromised by viewModel.isIntegrityCompromised.collectAsState()
    val isLowPerformanceMode = performanceProfile.effectiveTier == PerformanceTier.LOW_END
    val currentHapticEnabledState by rememberUpdatedState(hapticFeedbackEnabled)
    val currentHapticIntensityState by rememberUpdatedState(hapticIntensity)
    val copiedToastTemplate = stringResource(R.string.toast_copied, "__GLASSCALC_VAL__")

    LaunchedEffect(viewModel, context, rootView, copiedToastTemplate) {
        viewModel.copyOnEqualsEvents.collect { value ->
            if (value.isNotEmpty()) {
                runCatching {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("GlassCalc", value))
                        HapticUtil.performAppHaptic(
                            context = context,
                            view = rootView,
                            enabled = currentHapticEnabledState,
                            intensityLevel = currentHapticIntensityState
                        )
                        Toast.makeText(
                            context,
                            copiedToastTemplate.replace("__GLASSCALC_VAL__", value),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(hapticIntensity) {
        HapticUtil.currentIntensityLevel = hapticIntensity
    }

    var isHistoryOpen by rememberSaveable { mutableStateOf(false) }
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }
    var isUnitConverterOpen by rememberSaveable { mutableStateOf(false) }
    var unitConverterInitialCategory by rememberSaveable { mutableStateOf<UnitCategory?>(null) }
    var showConstantsDialog by rememberSaveable { mutableStateOf(false) }
    var isGraphOpen by rememberSaveable { mutableStateOf(false) }
    var formulaSearchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(isHistoryOpen, isUnitConverterOpen, isGraphOpen, isSettingsOpen) {
        when {
            isHistoryOpen -> lastActiveScreenTag = "nav_item_history"
            isUnitConverterOpen -> lastActiveScreenTag = "nav_item_converter"
            isGraphOpen -> lastActiveScreenTag = "nav_item_graph"
            isSettingsOpen -> lastActiveScreenTag = "nav_item_settings"
        }
    }

    LaunchedEffect(pendingShortcutDestination) {
        val destination = pendingShortcutDestination ?: return@LaunchedEffect
        focusManager.clearFocus()
        keyboardController?.hide()
        isDrawerOpen = false
        isHistoryOpen = false
        isSettingsOpen = false
        showConstantsDialog = false
        when (destination) {
            ShortcutDestination.UNIT_CONVERTER -> {
                isGraphOpen = false
                unitConverterInitialCategory = UnitCategory.LENGTH
                isUnitConverterOpen = true
            }
            ShortcutDestination.GRAPH -> {
                isUnitConverterOpen = false
                unitConverterInitialCategory = null
                isGraphOpen = true
            }
            ShortcutDestination.CURRENCY_CONVERTER -> {
                isGraphOpen = false
                unitConverterInitialCategory = UnitCategory.CURRENCY
                isUnitConverterOpen = true
            }
        }
        viewModel.consumeShortcutDestination()
    }

    val keypadActions = remember(viewModel) {
        CalculatorKeypadActions(
            onCharacterInput = viewModel::onCharacterInput,
            onScientificFunction = viewModel::onScientificFunction,
            onConstant = viewModel::onConstant,
            onPower = viewModel::onPower,
            onFractionSlash = viewModel::onFractionSlash,
            onNthRoot = viewModel::onNthRoot,
            onToggleSign = viewModel::onToggleSign,
            onDelete = viewModel::onDelete,
            onClearAll = viewModel::onClearAll,
            onEquals = viewModel::onEquals,
            onToggleAngleMode = viewModel::toggleAngleMode,
            onToggleScientificPanel = viewModel::toggleScientificPanel,
            onOpenConstants = { showConstantsDialog = true },
            onCursorPositionChanged = viewModel::setCursorPosition,
            onExpressionChange = viewModel::onDirectExpressionChange
        )
    }

    androidx.compose.runtime.LaunchedEffect(isDrawerOpen) {
        menuVisibleState.targetState = isDrawerOpen
        focusManager.clearFocus()
        keyboardController?.hide()
        if (!isDrawerOpen) {
            formulaSearchQuery = ""
        }
    }

    val glassState = key(!glassProps.supportsBlur) {
        rememberAdaptiveGlassState(forceFallback = !glassProps.supportsBlur)
    }

    val rootDensity = LocalDensity.current
    val isRootImeVisible = WindowInsets.ime.getBottom(rootDensity) > 0
    val currentRootImeVisible by rememberUpdatedState(isRootImeVisible)
    val tiltProvider = rememberGyroscopeTiltProvider(
        enabled = performanceProfile.allowParallax || performanceProfile.allowSpecularHighlights,
        highPrecision = performanceProfile.allowSpecularHighlights
    )

    CompositionLocalProvider(
        LocalHapticFeedbackEnabled provides hapticFeedbackEnabled,
        LocalHapticIntensity provides hapticIntensity,
        LocalDeviceTiltProvider provides tiltProvider
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (currentRootImeVisible) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        }
                    )
                }
        ) {
            GlassAppBackgroundLayer(
                customBackgroundUri = customBackgroundUri,
                useSystemLiveWallpaper = isLiveWallpaperActive,
                scrimAlpha = backgroundScrimAlpha,
                isPowerSaveMode = isPowerSaveMode,
                glassState = glassState,
                modifier = Modifier.matchParentSize(),
                isLowPerformanceMode = isLowPerformanceMode
            )
            // Main Content
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    val topBarVerticalPadding = 12.dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.navigationBars)
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            )
                            .padding(horizontal = 16.dp, vertical = topBarVerticalPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Floating Pill (Menu + App Name)
                        val menuBtnInteraction = remember { MutableInteractionSource() }
                        val view = LocalView.current
                        val toggleDrawer: () -> Unit = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
                            val nextOpen = !isDrawerOpen
                            isDrawerOpen = nextOpen
                            if (!nextOpen) {
                                openedFromDrawer = false
                                lastActiveScreenTag = "nav_item_calculator"
                            }
                        }
                        GlassSurface(
                            modifier = Modifier
                                .pressScale(menuBtnInteraction)
                                .testTag("header_pill"),
                            shape = GlassDialogDefaults.UnifiedPillShape,
                            customBgColor = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            borderStroke = glassProps.containerBorderStroke,
                            shadowElevation = 10.dp,
                            glassState = glassState,
                            onClick = toggleDrawer,
                            role = Role.Button,
                            interactionSource = menuBtnInteraction
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = menuBtnInteraction,
                                            indication = null,
                                            onClick = toggleDrawer
                                        )
                                        .testTag("btn_hamburger_menu")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = stringResource(R.string.nav_open_menu),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.app_name),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(start = 6.dp, end = 14.dp)
                                )
                            }
                        }

                        // History Pill (Right)
                        val historyBtnInteraction = remember { MutableInteractionSource() }
                        GlassSurface(
                            modifier = Modifier
                                .pressScale(historyBtnInteraction)
                                .testTag("history_pill"),
                            shape = GlassDialogDefaults.UnifiedPillShape,
                            customBgColor = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            borderStroke = glassProps.containerBorderStroke,
                            shadowElevation = 10.dp,
                            glassState = glassState
                        ) {
                            val view = LocalView.current
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
                                    openedFromDrawer = false
                                    isHistoryOpen = true
                                },
                                interactionSource = historyBtnInteraction,
                                modifier = Modifier
                                    .size(36.dp)
                                    .padding(4.dp)
                                    .testTag("btn_top_history")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = stringResource(R.string.nav_history_show),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                val baseContentInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                val contentInsets = if (isLandscape) {
                    baseContentInsets
                } else {
                    baseContentInsets.union(WindowInsets.ime)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(
                            contentInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    CalculatorVerticalLayout(
                        displayStateFlow = viewModel.displayState,
                        actions = keypadActions,
                        angleMode = angleMode,
                        isScientificExpanded = isScientificExpanded,
                        isLandscape = isLandscape,
                        isTabletOrMedium = isTabletOrMedium,
                        widthSizeClass = widthSizeClass,
                        heightSizeClass = adaptiveInfo.windowSizeClass.windowHeightSizeClass,
                        isPowerSaveMode = isPowerSaveMode,
                        isLowPerformanceMode = isLowPerformanceMode,
                        displayFontFamily = displayFont.toFontFamily(customFontFamily),
                        glassState = glassState
                    )
                }
            }
            
            // In-window Floating Navigation Menu (avoids Android PopupWindow BLASTBufferQueue dtor leaks)
            if (isDrawerOpen || menuVisibleState.targetState || menuVisibleState.currentState) {
                BackHandler(enabled = isDrawerOpen) {
                    HapticUtil.performAppHaptic(context, rootView, hapticFeedbackEnabled, hapticIntensity)
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    isDrawerOpen = false
                    openedFromDrawer = false
                    lastActiveScreenTag = "nav_item_calculator"
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f)
                ) {
                    // Transparent outside-tap scrim to dismiss drawer
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                HapticUtil.performAppHaptic(context, rootView, hapticFeedbackEnabled, hapticIntensity)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                isDrawerOpen = false
                                openedFromDrawer = false
                                lastActiveScreenTag = "nav_item_calculator"
                            }
                    )

                    val density = LocalDensity.current
                    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
                    val drawerTopPadding = if (isLandscape && isImeVisible) 8.dp else 66.dp
                    val drawerBottomPadding = if (isLandscape && isImeVisible) 8.dp else 16.dp
                    val drawerScrollState = rememberScrollState()

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.ime)
                                    .union(WindowInsets.navigationBars)
                                    .union(WindowInsets.displayCutout)
                            )
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = drawerTopPadding,
                                bottom = drawerBottomPadding
                            )
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visibleState = menuVisibleState,
                            enter = androidx.compose.animation.slideInHorizontally(
                                initialOffsetX = { -it },
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) + androidx.compose.animation.fadeIn(
                                animationSpec = tween(durationMillis = 200)
                            ),
                        exit = androidx.compose.animation.slideOutHorizontally(
                            targetOffsetX = { -it },
                            animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
                        ) + androidx.compose.animation.fadeOut(
                            animationSpec = tween(durationMillis = 200)
                        )
                    ) {
                        val isPureBlack = glassProps.isTiefschwarz
                        val drawerColorScheme = MaterialTheme.colorScheme
                        val drawerBgColor = drawerColorScheme.surfaceContainerHigh
                        val onSurfaceColor = drawerColorScheme.onSurface
                        val view = LocalView.current
                        
                        val drawerShape = GlassDialogDefaults.DialogShellShape

                        GlassSurface(
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .fillMaxWidth()
                                .testTag("floating_nav_menu"),
                            shape = drawerShape,
                            borderStroke = GlassDialogDefaults.dialogShellGlassBorder(glassProps),
                            customBgColor = if (isPureBlack) Color.Black.copy(alpha = 0.92f) else drawerBgColor.copy(alpha = 0.88f),
                            shadowElevation = 18.dp,
                            glassState = glassState
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .verticalScroll(drawerScrollState)
                        ) {
                            // Header
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                ) {
                                    appIconBitmap?.let { bitmap ->
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = stringResource(R.string.app_name),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.app_version_tag, BuildConfig.VERSION_NAME),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                            HorizontalDivider(color = onSurfaceColor.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(10.dp))

                            val menuItems = remember {
                                listOf(
                                    Triple(Icons.Default.Calculate, R.string.nav_calculator, "nav_item_calculator"),
                                    Triple(Icons.Default.History, R.string.nav_history, "nav_item_history"),
                                    Triple(Icons.Default.Straighten, R.string.nav_converter, "nav_item_converter"),
                                    Triple(Icons.AutoMirrored.Filled.ShowChart, R.string.nav_graph, "nav_item_graph"),
                                    Triple(Icons.Default.Settings, R.string.nav_settings, "nav_item_settings")
                                )
                            }

                            // Outer Segmented Control Container (große schwebende Pille inkl. Suchleiste)
                            var selectedNavTag by remember { mutableStateOf(lastActiveScreenTag) }
                            LaunchedEffect(
                                isDrawerOpen,
                                lastActiveScreenTag,
                                isHistoryOpen,
                                isUnitConverterOpen,
                                isGraphOpen,
                                isSettingsOpen
                            ) {
                                selectedNavTag = when {
                                    isHistoryOpen -> "nav_item_history"
                                    isUnitConverterOpen -> "nav_item_converter"
                                    isGraphOpen -> "nav_item_graph"
                                    isSettingsOpen -> "nav_item_settings"
                                    isDrawerOpen -> lastActiveScreenTag
                                    else -> "nav_item_calculator"
                                }
                            }

                            val selectedIndex = remember(selectedNavTag, menuItems) {
                                menuItems.indexOfFirst { it.third == selectedNavTag }.coerceAtLeast(0)
                            }
                            val itemHeights = remember { mutableStateMapOf<Int, Dp>() }
                            val itemSpacing = 6.dp
                            val defaultItemHeight = 48.dp
                            val targetOffsetY = remember(selectedIndex, itemHeights.toMap()) {
                                var pos = 0.dp
                                for (i in 0 until selectedIndex) {
                                    pos += (itemHeights[i] ?: defaultItemHeight) + itemSpacing
                                }
                                pos
                            }
                            val targetHeight = itemHeights[selectedIndex] ?: defaultItemHeight

                            val indicatorOffsetY by animateDpAsState(
                                targetValue = targetOffsetY,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "drawer_pill_offset_y"
                            )
                            val indicatorHeight by animateDpAsState(
                                targetValue = targetHeight,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "drawer_pill_height"
                            )
                            val activeAccent = glassProps.customAccentColor ?: colorScheme.primary
                            val activePillBgColor by animateColorAsState(
                                targetValue = activeAccent.copy(alpha = 0.85f),
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "drawer_active_pill_bg"
                            )

                            val outerPillShape = GlassDialogDefaults.UnifiedPillShape
                            val innerPillShape = GlassDialogDefaults.UnifiedPillShape
                            val outerPillBg = colorScheme.surfaceVariant.copy(
                                alpha = if (isPureBlack) 0.45f else 0.30f
                            )
                            val outerPillBorder = glassProps.containerBorderStroke

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(outerPillShape)
                                    .background(outerPillBg)
                                    .border(
                                        border = outerPillBorder,
                                        shape = outerPillShape
                                    )
                                    .padding(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    DrawerFormulaSearch(
                                        query = formulaSearchQuery,
                                        onQueryChange = { newValue ->
                                            formulaSearchQuery = newValue
                                        },
                                        onClearClick = {
                                            HapticUtil.performAppHaptic(
                                                context = context,
                                                view = view,
                                                enabled = hapticFeedbackEnabled,
                                                intensityLevel = hapticIntensity
                                            )
                                            formulaSearchQuery = ""
                                        },
                                        onFormulaSelected = { formula ->
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            viewModel.insertFormula(formula.insertExpression)
                                            formulaSearchQuery = ""
                                            isDrawerOpen = false
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(itemSpacing * 2))

                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        // Gleitende aktive Pille (konzentrisch zum 32.dp-Container mit feinem Glas-Rand)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .offset { IntOffset(0, indicatorOffsetY.roundToPx()) }
                                                .height(indicatorHeight)
                                                .clip(innerPillShape)
                                                .background(activePillBgColor)
                                                .border(
                                                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
                                                    shape = innerPillShape
                                                )
                                        )

                                        val effectivePillBgColor = remember(
                                            activePillBgColor,
                                            isPureBlack,
                                            drawerBgColor
                                        ) {
                                            activePillBgColor.compositeOver(
                                                if (isPureBlack) Color.Black else drawerBgColor
                                            )
                                        }
                                        val selectedPillContentColor = remember(
                                            effectivePillBgColor,
                                            drawerColorScheme.onPrimary
                                        ) {
                                            val lum = effectivePillBgColor.luminance()
                                            if (lum > 0.5f) {
                                                if (drawerColorScheme.onPrimary.luminance() < 0.35f) {
                                                    drawerColorScheme.onPrimary
                                                } else {
                                                    Color.Black
                                                }
                                            } else {
                                                calculateContrastContentColor(
                                                    backgroundColor = effectivePillBgColor,
                                                    lightColor = Color.White,
                                                    darkColor = Color.Black
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(itemSpacing)
                                        ) {
                                            menuItems.forEachIndexed { index, (icon, labelRes, tag) ->
                                                val isSelected = selectedNavTag == tag
                                                val menuItemInteraction = remember { MutableInteractionSource() }
                                                val iconTint by animateColorAsState(
                                                    targetValue = if (isSelected) {
                                                        selectedPillContentColor
                                                    } else {
                                                        onSurfaceColor.copy(alpha = 0.85f)
                                                    },
                                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                                    label = "nav_icon_tint_$tag"
                                                )
                                                val labelColor by animateColorAsState(
                                                    targetValue = if (isSelected) {
                                                        selectedPillContentColor
                                                    } else {
                                                        onSurfaceColor
                                                    },
                                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                                    label = "nav_label_color_$tag"
                                                )

                                                Surface(
                                                    selected = isSelected,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        keyboardController?.hide()
                                                        HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
                                                        selectedNavTag = tag
                                                        lastActiveScreenTag = tag
                                                        openedFromDrawer = tag != "nav_item_calculator"
                                                        isDrawerOpen = false
                                                        menuVisibleState.targetState = false
                                                        coroutineScope.launch {
                                                            snapshotFlow { menuVisibleState.isIdle && !menuVisibleState.currentState }
                                                                .first { it }
                                                            isHistoryOpen = (tag == "nav_item_history")
                                                            isUnitConverterOpen = (tag == "nav_item_converter")
                                                            isGraphOpen = (tag == "nav_item_graph")
                                                            isSettingsOpen = (tag == "nav_item_settings")
                                                        }
                                                    },
                                                    shape = innerPillShape,
                                                    color = Color.Transparent,
                                                    contentColor = labelColor,
                                                    interactionSource = menuItemInteraction,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = defaultItemHeight)
                                                        .onSizeChanged { size ->
                                                            itemHeights[index] = with(density) { size.height.toDp() }
                                                        }
                                                        .pressScale(menuItemInteraction)
                                                        .testTag(tag)
                                                ) {
                                                    Box(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        contentAlignment = Alignment.CenterStart
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 18.dp, vertical = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = icon,
                                                                contentDescription = null,
                                                                tint = iconTint,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Text(
                                                                text = stringResource(labelRes),
                                                                fontSize = 15.sp,
                                                                lineHeight = 19.sp,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = labelColor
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
                }
                }
            }
        }


        // Dialogs & Sheets (collect modal-only flows only when open)
        if (isHistoryOpen) {
            val history by viewModel.history.collectAsState()
            val currentTheme by viewModel.currentTheme.collectAsState()
            HistorySheet(
                history = history,
                currentTheme = currentTheme,
                glassState = glassState,
                onSelect = { item -> viewModel.restoreHistoryItem(item) },
                onClear = { viewModel.clearHistory() },
                onDismiss = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    isHistoryOpen = false
                    openedFromDrawer = false
                    lastActiveScreenTag = "nav_item_calculator"
                },
                onBackPressed = if (openedFromDrawer) {
                    {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        isHistoryOpen = false
                        lastActiveScreenTag = "nav_item_history"
                        isDrawerOpen = true
                    }
                } else null
            )
        }

        if (isSettingsOpen) {
            val currentTheme by viewModel.currentTheme.collectAsState()
            val currentAccentColor by viewModel.customAccentColor.collectAsState()
            val recentAccentColors by viewModel.recentAccentColors.collectAsState()
            val accentHexInput by viewModel.accentHexInput.collectAsState()
            val isAccentHexInvalid by viewModel.isAccentHexInvalid.collectAsState()
            val autoResultEnabled by viewModel.isAutoResultEnabled.collectAsState()
            val currencySyncEnabled by viewModel.currencySyncEnabled.collectAsState()
            val currencySyncIntervalHours by viewModel.currencySyncIntervalHours.collectAsState()
            val lifecycleStatus by viewModel.lifecycleStatus.collectAsState()
            val currentLanguage by viewModel.language.collectAsState()
            SettingsDialog(
                currentTheme = currentTheme,
                currentAccentColor = currentAccentColor,
                recentAccentColors = recentAccentColors,
                accentHexInput = accentHexInput,
                isAccentHexInvalid = isAccentHexInvalid,
                currentAppIcon = currentAppIcon,
                customBackgroundUri = customBackgroundUri,
                useSystemLiveWallpaper = useSystemLiveWallpaper,
                suggestedBackgroundAccentColor = suggestedBackgroundAccentColor,
                backgroundScrimAlpha = backgroundScrimAlpha,
                currentDisplayFont = displayFont,
                customFontPath = customFontPath,
                customFontName = customFontName,
                customFontFamily = customFontFamily,
                currentLanguage = currentLanguage,
                effectiveApiLevel = effectiveApiLevel,
                currentAngleMode = angleMode,
                onSelectLanguage = { tag -> viewModel.setLanguage(tag) },
                windowSizeClass = adaptiveInfo.windowSizeClass,
                simulatedApiEnabled = simulatedApiEnabled,
                simulatedApiLevel = simulatedApiLevel,
                hapticFeedbackEnabled = hapticFeedbackEnabled,
                hapticIntensity = hapticIntensity,
                lifecycleStatus = lifecycleStatus,
                onSelectTheme = { theme -> viewModel.setTheme(theme) },
                onSelectAccentColor = { colorArgb, defaultDisplayHexArgb ->
                    viewModel.setCustomAccentColor(colorArgb, defaultDisplayHexArgb)
                },
                onAccentHexChanged = { rawHex -> viewModel.onAccentHexInput(rawHex) },
                onSelectAppIcon = { icon -> viewModel.setAppIcon(icon) },
                onSelectDisplayFont = viewModel::setDisplayFont,
                onImportCustomFont = viewModel::importCustomFont,
                onDeleteCustomFont = viewModel::deleteCustomFont,
                onPickBackgroundImage = viewModel::setCustomBackgroundImage,
                onToggleSystemLiveWallpaper = viewModel::setUseSystemLiveWallpaper,
                onApplySuggestedAccentColor = viewModel::applySuggestedBackgroundAccentColor,
                onDismissSuggestedAccentColor = viewModel::dismissSuggestedBackgroundAccentColor,
                onClearBackgroundImage = viewModel::clearCustomBackgroundImage,
                onBackgroundScrimAlphaChange = viewModel::setBackgroundScrimAlpha,
                onSelectAngleMode = { mode ->
                    if (mode != angleMode) viewModel.toggleAngleMode()
                },
                onSetSimulatedApi = { enabled, level -> viewModel.setSimulatedApi(enabled, level) },
                onToggleHapticFeedback = { enabled -> viewModel.setHapticFeedbackEnabled(enabled) },
                onSetHapticIntensity = { intensity -> viewModel.setHapticIntensity(intensity) },
                onToggleAutoResult = { enabled -> viewModel.setAutoResultEnabled(enabled) },
                onToggleCopyOnEquals = viewModel::setCopyOnEqualsEnabled,
                currencySyncEnabled = currencySyncEnabled,
                currencySyncIntervalHours = currencySyncIntervalHours,
                onToggleCurrencySync = viewModel::setCurrencySyncEnabled,
                onSetCurrencySyncIntervalHours = viewModel::setCurrencySyncIntervalHours,
                onSimulateBackground = { viewModel.simulateBackgroundSave() },
                onTestCrashProtection = { viewModel.testCrashProtection() },
                onResetApp = { viewModel.resetApp() },
                onDismiss = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    isSettingsOpen = false
                    openedFromDrawer = false
                    lastActiveScreenTag = "nav_item_calculator"
                },
                onBackPressed = if (openedFromDrawer) {
                    {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        isSettingsOpen = false
                        lastActiveScreenTag = "nav_item_settings"
                        isDrawerOpen = true
                    }
                } else null,
                autoResultEnabled = autoResultEnabled,
                copyOnEqualsEnabled = copyOnEqualsEnabled,
                performanceProfile = performanceProfile,
                hardwareTotalRamMb = viewModel.hardwareSpecs.totalRamMb,
                hardwareCpuCores = viewModel.hardwareSpecs.cpuCores,
                onSetPerformanceProfile = viewModel::setPerformanceProfile
            )
        }

        if (isUnitConverterOpen) {
            val currencyRatesState by viewModel.currencyRatesState.collectAsState()
            UnitConverterDialog(
                currencyRatesState = currencyRatesState,
                onEnsureCurrencyRates = { force -> viewModel.ensureCurrencyRatesLoaded(force) },
                initialCategory = unitConverterInitialCategory,
                onImportToCalculator = { value ->
                    viewModel.importConvertedValue(value)
                },
                onDismiss = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    unitConverterInitialCategory = null
                    isUnitConverterOpen = false
                    openedFromDrawer = false
                    lastActiveScreenTag = "nav_item_calculator"
                },
                onBackPressed = if (openedFromDrawer) {
                    {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        unitConverterInitialCategory = null
                        isUnitConverterOpen = false
                        lastActiveScreenTag = "nav_item_converter"
                        isDrawerOpen = true
                    }
                } else null
            )
        }

        if (showConstantsDialog) {
            ConstantsDialog(
                onSelectConstant = { constantValue ->
                    viewModel.onConstant(constantValue)
                },
                onDismiss = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    showConstantsDialog = false
                }
            )
        }

        if (isGraphOpen) {
            GraphDialog(
                viewModel = viewModel,
                angleMode = angleMode,
                onDismiss = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    isGraphOpen = false
                    openedFromDrawer = false
                    lastActiveScreenTag = "nav_item_calculator"
                },
                onBackPressed = if (openedFromDrawer) {
                    {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        isGraphOpen = false
                        lastActiveScreenTag = "nav_item_graph"
                        isDrawerOpen = true
                    }
                } else null
            )
        }
        if (isIntegrityCompromised) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissIntegrityWarning() },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = colorScheme.error
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.security_integrity_title),
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.security_integrity_message),
                        color = colorScheme.primary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            (context as? Activity)?.finishAffinity()
                        },
                        modifier = Modifier.testTag("btn_integrity_exit")
                    ) {
                        Text(
                            text = stringResource(R.string.security_integrity_exit),
                            color = colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissIntegrityWarning() },
                        modifier = Modifier.testTag("btn_integrity_continue")
                    ) {
                        Text(
                            text = stringResource(R.string.security_integrity_continue_restricted),
                            color = colorScheme.primary
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_integrity_warning")
            )
        }
    }
}

@Composable
private fun CalculatorVerticalLayout(
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    actions: CalculatorKeypadActions,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    isLandscape: Boolean,
    isTabletOrMedium: Boolean,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.COMPACT,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.MEDIUM,
    isPowerSaveMode: Boolean = false,
    isLowPerformanceMode: Boolean = false,
    displayFontFamily: FontFamily = FontFamily.Default,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState? = null
) {
    val configuration = LocalConfiguration.current
    val effectiveLandscape = isLandscape || configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val windowInfo = LocalWindowInfo.current
    val windowHeightDp = with(density) { windowInfo.containerSize.height.toDp() }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val totalAvailableWidth = maxWidth
        val totalAvailableHeight = maxHeight

        val profileType = remember(
            widthSizeClass,
            heightSizeClass,
            totalAvailableWidth,
            totalAvailableHeight,
            effectiveLandscape
        ) {
            DisplayLayoutProfileManager.resolveProfile(
                widthSizeClass = widthSizeClass,
                heightSizeClass = heightSizeClass,
                availableWidth = totalAvailableWidth,
                availableHeight = totalAvailableHeight,
                isLandscape = effectiveLandscape
            )
        }

        // Im Landscape bleibt das Display starr und unabhängig vom IME-Status; im Portrait skaliert es bei aktiver Systemtastatur auf Kompakt
        val isCompactPortraitDisplay = !effectiveLandscape && isImeVisible && windowHeightDp < 640.dp

        val layoutParams = remember(
            profileType,
            totalAvailableWidth,
            totalAvailableHeight,
            isScientificExpanded,
            isCompactPortraitDisplay,
            isLowPerformanceMode
        ) {
            DisplayLayoutProfileManager.computeLayout(
                profileType = profileType,
                availableWidth = totalAvailableWidth,
                availableHeight = totalAvailableHeight,
                isScientificExpanded = isScientificExpanded,
                isCompactDisplay = isCompactPortraitDisplay,
                isLowPerformanceMode = isLowPerformanceMode
            )
        }

        if (layoutParams.orientation == LayoutOrientation.LANDSCAPE) {
            LandscapeCalculatorLayout(
                layoutParams = layoutParams,
                displayStateFlow = displayStateFlow,
                actions = actions,
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                isPowerSaveMode = isPowerSaveMode,
                isLowPerformanceMode = isLowPerformanceMode,
                displayFontFamily = displayFontFamily,
                glassState = glassState
            )
        } else {
            PortraitCalculatorLayout(
                layoutParams = layoutParams,
                displayStateFlow = displayStateFlow,
                actions = actions,
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                isCompactDisplay = isCompactPortraitDisplay,
                isTabletOrMedium = isTabletOrMedium,
                isPowerSaveMode = isPowerSaveMode,
                isLowPerformanceMode = isLowPerformanceMode,
                displayFontFamily = displayFontFamily,
                glassState = glassState
            )
        }
    }
}

@Composable
private fun PortraitCalculatorLayout(
    layoutParams: ComputedDisplayLayout,
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    actions: CalculatorKeypadActions,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    isCompactDisplay: Boolean,
    isTabletOrMedium: Boolean,
    isPowerSaveMode: Boolean,
    isLowPerformanceMode: Boolean,
    displayFontFamily: FontFamily,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState?
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val scrollbarColor = colorScheme.primary.copy(alpha = 0.45f)

    Column(
        modifier = Modifier
            .widthIn(max = layoutParams.containerMaxWidth)
            .fillMaxSize()
            .padding(
                horizontal = layoutParams.horizontalPadding,
                vertical = layoutParams.outerVerticalPadding
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Oberer Bereich: Festes Display (120..140dp) + kompakter Abstand (8..12dp) + Mode-Leiste
        Column(
            modifier = Modifier
                .widthIn(max = layoutParams.displayMaxWidth)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(layoutParams.displaySectionSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassDisplay(
                displayStateFlow = displayStateFlow,
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                onCursorPositionChanged = actions.onCursorPositionChanged,
                onExpressionChange = actions.onExpressionChange,
                onEvaluate = actions.onEquals,
                isCompact = isCompactDisplay,
                isPowerSaveMode = isPowerSaveMode,
                isLowPerformanceMode = isLowPerformanceMode,
                displayFontFamily = displayFontFamily,
                glassState = glassState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(layoutParams.displayHeight)
            )

            CalculatorModeBar(
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                onToggleAngleMode = actions.onToggleAngleMode,
                onToggleScientificPanel = actions.onToggleScientificPanel
            )
        }

        Spacer(modifier = Modifier.height(layoutParams.displayToKeypadSpacing))

        // Unterer Bereich: Quadratisches Tasten-Grid füllt den restlichen Platz ohne Abschneiden
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            val gridAvailWidth = minOf(maxWidth, layoutParams.displayMaxWidth)
            val keypadAvailHeight = maxHeight

            val mainSpacing = layoutParams.mainSpacing
            val maxMainFromW = (gridAvailWidth - mainSpacing * 4) / 4f
            val maxMainFromH = (keypadAvailHeight - mainSpacing * 5) / 5f
            val minMainBtn = (48.dp - mainSpacing).coerceAtLeast(42.dp)
            val maxMainCap = if (isTabletOrMedium) 92.dp else 84.dp
            val mainButtonSize = minOf(layoutParams.mainButtonSize, maxMainFromW, maxMainFromH)
                .coerceIn(minMainBtn, maxMainCap)

            val sciSpacing = layoutParams.sciSpacing
            val maxSciFromW = (gridAvailWidth - sciSpacing * 5) / 5f
            val minSciBtn = (48.dp - sciSpacing).coerceAtLeast(40.dp)
            val maxSciCap = if (isTabletOrMedium) 70.dp else 60.dp
            val sciButtonSize = minOf(layoutParams.sciButtonSize, maxSciFromW)
                .coerceIn(minSciBtn, maxSciCap)

            val totalMainHeight = (mainButtonSize + mainSpacing) * 5
            val totalSciHeight = if (isScientificExpanded) {
                (sciButtonSize + sciSpacing) * 6 + layoutParams.interGridSpacing
            } else {
                0.dp
            }
            val needsScroll = (totalMainHeight + totalSciHeight) > keypadAvailHeight + 2.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (needsScroll) {
                            Modifier
                                .drawWithContent {
                                    drawContent()
                                    if (scrollState.maxValue > 0) {
                                        val totalHeight = size.height
                                        val scrollFraction = scrollState.value.toFloat() / scrollState.maxValue.toFloat()
                                        val indicatorHeight = (totalHeight * 0.22f).coerceAtLeast(32.dp.toPx())
                                        val indicatorY = scrollFraction * (totalHeight - indicatorHeight)
                                        drawRoundRect(
                                            color = scrollbarColor,
                                            topLeft = Offset(size.width - 2.dp.toPx(), indicatorY),
                                            size = Size(3.dp.toPx(), indicatorHeight),
                                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                                        )
                                    }
                                }
                                .verticalScroll(scrollState, enabled = true)
                        } else {
                            Modifier
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CalculatorKeypadContent(
                    actions = actions,
                    isScientificExpanded = isScientificExpanded,
                    useHorizontalScientific = false,
                    mainButtonSize = mainButtonSize,
                    mainSpacing = mainSpacing,
                    sciButtonSize = sciButtonSize,
                    sciSpacing = sciSpacing,
                    interGridSpacing = layoutParams.interGridSpacing,
                    glassState = glassState
                )

                if (needsScroll) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun LandscapeCalculatorLayout(
    layoutParams: ComputedDisplayLayout,
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    actions: CalculatorKeypadActions,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    isPowerSaveMode: Boolean,
    isLowPerformanceMode: Boolean,
    displayFontFamily: FontFamily,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState?
) {
    Box(
        modifier = Modifier
            .widthIn(max = layoutParams.containerMaxWidth)
            .fillMaxSize()
            .padding(
                horizontal = layoutParams.horizontalPadding,
                vertical = layoutParams.outerVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        if (layoutParams.useTwoColumnLandscape) {
            // Zweispaltiges Landscape-Layout: Links Display + ModeBar, Rechts Ziffernblock (+ Scientific)
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(
                    layoutParams.displayToKeypadSpacing,
                    Alignment.CenterHorizontally
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(layoutParams.leftPaneWidth)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(layoutParams.displaySectionSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GlassDisplay(
                            displayStateFlow = displayStateFlow,
                            angleMode = angleMode,
                            isScientificExpanded = isScientificExpanded,
                            onCursorPositionChanged = actions.onCursorPositionChanged,
                            onExpressionChange = actions.onExpressionChange,
                            onEvaluate = actions.onEquals,
                            isCompact = layoutParams.displayHeight < 130.dp,
                            isPowerSaveMode = isPowerSaveMode,
                            isLowPerformanceMode = isLowPerformanceMode,
                            displayFontFamily = displayFontFamily,
                            glassState = glassState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(layoutParams.displayHeight)
                        )

                        CalculatorModeBar(
                            angleMode = angleMode,
                            isScientificExpanded = isScientificExpanded,
                            onToggleAngleMode = actions.onToggleAngleMode,
                            onToggleScientificPanel = actions.onToggleScientificPanel,
                            isCompact = layoutParams.isCompactModeBar
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    val availW = maxWidth
                    val availH = maxHeight

                    val effectiveMainSpacing: Dp
                    val effectiveSciSpacing: Dp
                    val effectiveMainBtn: Dp
                    val effectiveSciBtn: Dp

                    if (isScientificExpanded) {
                        effectiveSciSpacing = layoutParams.sciSpacing
                        effectiveMainSpacing = layoutParams.sciSpacing
                        val maxCellFromH = availH / 6f
                        val maxCellFromW = (availW - layoutParams.interGridSpacing) / 9f
                        val fittedBtn = minOf(maxCellFromH, maxCellFromW) - effectiveSciSpacing
                        val minTouchBtn = (48.dp - effectiveSciSpacing).coerceAtLeast(42.dp)
                        val boundedBtn = minOf(layoutParams.sciButtonSize, fittedBtn)
                            .coerceIn(minTouchBtn, 70.dp)
                        effectiveSciBtn = boundedBtn
                        effectiveMainBtn = boundedBtn
                    } else {
                        effectiveMainSpacing = layoutParams.mainSpacing
                        effectiveSciSpacing = layoutParams.sciSpacing
                        val maxCellFromH = availH / 5f
                        val maxCellFromW = availW / 4f
                        val fittedBtn = minOf(maxCellFromH, maxCellFromW) - effectiveMainSpacing
                        val minTouchBtn = (48.dp - effectiveMainSpacing).coerceAtLeast(42.dp)
                        effectiveMainBtn = minOf(layoutParams.mainButtonSize, fittedBtn)
                            .coerceIn(minTouchBtn, 90.dp)
                        effectiveSciBtn = layoutParams.sciButtonSize
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = availH),
                        contentAlignment = Alignment.Center
                    ) {
                        CalculatorKeypadContent(
                            actions = actions,
                            isScientificExpanded = isScientificExpanded,
                            useHorizontalScientific = true,
                            mainButtonSize = effectiveMainBtn,
                            mainSpacing = effectiveMainSpacing,
                            sciButtonSize = effectiveSciBtn,
                            sciSpacing = effectiveSciSpacing,
                            interGridSpacing = layoutParams.interGridSpacing,
                            glassState = glassState
                        )
                    }
                }
            }
        } else {
            // Kompakter Multi-Window-Landscape-Fallback bei sehr geringer Breite: ohne Scrollen höhenbegrenzt
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(layoutParams.displayToKeypadSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = layoutParams.displayMaxWidth)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(layoutParams.displaySectionSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassDisplay(
                        displayStateFlow = displayStateFlow,
                        angleMode = angleMode,
                        isScientificExpanded = isScientificExpanded,
                        onCursorPositionChanged = actions.onCursorPositionChanged,
                        onExpressionChange = actions.onExpressionChange,
                        onEvaluate = actions.onEquals,
                        isCompact = true,
                        isPowerSaveMode = isPowerSaveMode,
                        isLowPerformanceMode = isLowPerformanceMode,
                        displayFontFamily = displayFontFamily,
                        glassState = glassState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(layoutParams.displayHeight)
                    )

                    CalculatorModeBar(
                        angleMode = angleMode,
                        isScientificExpanded = isScientificExpanded,
                        onToggleAngleMode = actions.onToggleAngleMode,
                        onToggleScientificPanel = actions.onToggleScientificPanel,
                        isCompact = layoutParams.isCompactModeBar
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val rows = if (isScientificExpanded) 6f else 5f
                    val colsW = if (isScientificExpanded) {
                        (maxWidth - layoutParams.interGridSpacing) / 9f
                    } else {
                        maxWidth / 4f
                    }
                    val spacing = layoutParams.mainSpacing
                    val fittedBtn = minOf(maxHeight / rows, colsW) - spacing
                    val minTouchBtn = (48.dp - spacing).coerceAtLeast(42.dp)
                    val btnSize = minOf(layoutParams.mainButtonSize, fittedBtn).coerceIn(minTouchBtn, 62.dp)

                    CalculatorKeypadContent(
                        actions = actions,
                        isScientificExpanded = isScientificExpanded,
                        useHorizontalScientific = true,
                        mainButtonSize = btnSize,
                        mainSpacing = spacing,
                        sciButtonSize = btnSize,
                        sciSpacing = spacing,
                        interGridSpacing = layoutParams.interGridSpacing,
                        glassState = glassState
                    )
                }
            }
        }
    }
}

@Composable
private fun CalculatorKeypadContent(
    actions: CalculatorKeypadActions,
    isScientificExpanded: Boolean,
    useHorizontalScientific: Boolean,
    mainButtonSize: Dp,
    mainSpacing: Dp,
    sciButtonSize: Dp,
    sciSpacing: Dp,
    interGridSpacing: Dp,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState? = null
) {
    if (useHorizontalScientific) {
        val sciRowModifier = remember(sciButtonSize, sciSpacing) {
            Modifier.width((sciButtonSize + sciSpacing) * 5)
        }
        val mainRowModifier = remember(mainButtonSize, mainSpacing) {
            Modifier.width((mainButtonSize + mainSpacing) * 4)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isScientificExpanded,
                enter = expandHorizontally(
                    expandFrom = Alignment.End,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)),
                exit = shrinkHorizontally(
                    shrinkTowards = Alignment.End,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScientificKeyboardGrid(
                        actions = actions,
                        glassState = glassState,
                        buttonSize = sciButtonSize,
                        spacing = sciSpacing,
                        modifier = sciRowModifier
                    )

                    Spacer(modifier = Modifier.width(interGridSpacing))
                }
            }

            MainKeyboardGrid(
                actions = actions,
                glassState = glassState,
                buttonSize = mainButtonSize,
                spacing = mainSpacing,
                modifier = mainRowModifier
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = isScientificExpanded,
                enter = expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Bottom,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ScientificKeyboardGrid(
                        actions = actions,
                        glassState = glassState,
                        buttonSize = sciButtonSize,
                        spacing = sciSpacing,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(interGridSpacing))
                }
            }

            MainKeyboardGrid(
                actions = actions,
                glassState = glassState,
                buttonSize = mainButtonSize,
                spacing = mainSpacing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CalculatorModeBar(
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    onToggleAngleMode: () -> Unit,
    onToggleScientificPanel: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val glassProps = LocalGlassProperties.current
    val colorScheme = MaterialTheme.colorScheme
    val localContext = LocalContext.current
    val localView = LocalView.current
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current

    val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
    val currentHapticIntensity by rememberUpdatedState(hapticIntensity)
    val currentOnToggleAngle by rememberUpdatedState(onToggleAngleMode)
    val currentOnToggleSci by rememberUpdatedState(onToggleScientificPanel)

    val angleButtonBorder = glassProps.containerBorderStroke
    val scientificButtonBorder = remember(isScientificExpanded, glassProps.containerBorderStroke, colorScheme.primary) {
        if (isScientificExpanded) {
            BorderStroke(width = 1.dp, color = colorScheme.primary)
        } else {
            glassProps.containerBorderStroke
        }
    }
    val angleTextStyle = remember(colorScheme.primary) {
        TextStyle(
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary
        )
    }
    val modeTextStyle = remember(colorScheme.primary) {
        TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.primary
        )
    }

    val onAngleClick = remember(localContext, localView) {
        {
            HapticUtil.performAppHaptic(localContext, localView, currentHapticEnabled, currentHapticIntensity)
            currentOnToggleAngle()
        }
    }
    val onSciClick = remember(localContext, localView) {
        {
            HapticUtil.performAppHaptic(localContext, localView, currentHapticEnabled, currentHapticIntensity)
            currentOnToggleSci()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isCompact) 0.dp else 4.dp),
        horizontalArrangement = if (isCompact) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // DEG/RAD Toggle
        val angleBtnInteraction = remember { MutableInteractionSource() }
        val angleToggleCd = stringResource(R.string.cd_toggle_angle_mode, angleMode.name)
        GlassSurface(
            modifier = Modifier
                .size(width = if (isCompact) 62.dp else 76.dp, height = 36.dp)
                .pressScale(angleBtnInteraction)
                .semantics { contentDescription = angleToggleCd }
                .testTag("btn_toggle_angle_mode"),
            shape = CircleShape,
            borderStroke = angleButtonBorder,
            shadowElevation = 6.dp,
            onClick = onAngleClick,
            role = Role.Button,
            interactionSource = angleBtnInteraction
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = angleMode,
                    transitionSpec = {
                        (fadeIn(tween(durationMillis = 130, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(durationMillis = 130, easing = FastOutSlowInEasing)) { it / 3 })
                            .togetherWith(
                                fadeOut(tween(durationMillis = 90, easing = FastOutLinearInEasing)) +
                                    slideOutVertically(tween(durationMillis = 90, easing = FastOutLinearInEasing)) { -it / 3 }
                            )
                            .using(SizeTransform(clip = false) { _, _ -> snap() })
                    },
                    label = "pill_angle_mode_anim"
                ) { mode ->
                    Text(
                        text = if (mode == AngleMode.DEG) "DEG" else "RAD",
                        style = angleTextStyle
                    )
                }
            }
        }

        // Scientific Expand / Collapse Button
        val sciBtnInteraction = remember { MutableInteractionSource() }
        val sciToggleCd = stringResource(R.string.cd_toggle_scientific)
        GlassSurface(
            modifier = Modifier
                .then(if (isCompact) Modifier.weight(1f, fill = false) else Modifier.wrapContentWidth())
                .widthIn(min = if (isCompact) 96.dp else 116.dp)
                .height(36.dp)
                .pressScale(sciBtnInteraction)
                .semantics { contentDescription = sciToggleCd }
                .testTag("btn_toggle_scientific"),
            shape = CircleShape,
            borderStroke = scientificButtonBorder,
            shadowElevation = 6.dp,
            onClick = onSciClick,
            role = Role.Button,
            interactionSource = sciBtnInteraction
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = if (isCompact) 10.dp else 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    AnimatedContent(
                        targetState = isScientificExpanded,
                        transitionSpec = {
                            fadeIn(tween(durationMillis = 130, easing = FastOutSlowInEasing))
                                .togetherWith(fadeOut(tween(durationMillis = 90, easing = FastOutLinearInEasing)))
                                .using(SizeTransform(clip = false) { _, _ -> snap() })
                        },
                        label = "pill_sci_mode_anim"
                    ) { expanded ->
                        Text(
                            text = if (expanded) stringResource(R.string.mode_standard) else stringResource(R.string.mode_scientific),
                            style = modeTextStyle,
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

/**
 * 6-row x 5-column Scientific Grid:
 * Row 1: sin, cos, tan, π, e
 * Row 2: ln, log, x², x³, xʸ
 * Row 3: √, ³√, ⁿ√, n!, /
 * Row 4: asin, acos, atan, (, )
 * Row 5: sinh, cosh, tanh, |x|, mod
 * Row 6: d/dx, ∫, x, ;, Konst.
 */
@Composable
private fun ScientificKeyboardGrid(
    actions: CalculatorKeypadActions,
    modifier: Modifier = Modifier,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState? = null,
    buttonSize: Dp? = null,
    spacing: Dp = 6.dp
) {
    val touchPadding = if (buttonSize != null) spacing / 2 else 0.dp
    val cellSize = if (buttonSize != null) buttonSize + spacing else null
    val gridSpacing = if (buttonSize != null) 0.dp else spacing
    val sizedButtonModifier = remember(cellSize) {
        if (cellSize != null) Modifier.size(cellSize) else null
    }
    fun RowScope.buttonModifier(): Modifier = sizedButtonModifier ?: Modifier.weight(1f)
    val rowModifier = if (cellSize != null) Modifier else Modifier.fillMaxWidth()

    // Stabilized button callbacks
    val onSin = remember(actions) { { actions.onScientificFunction("sin") } }
    val onCos = remember(actions) { { actions.onScientificFunction("cos") } }
    val onTan = remember(actions) { { actions.onScientificFunction("tan") } }
    val onPi = remember(actions) { { actions.onConstant("π") } }
    val onEuler = remember(actions) { { actions.onConstant("e") } }

    val onLn = remember(actions) { { actions.onScientificFunction("ln") } }
    val onLog = remember(actions) { { actions.onScientificFunction("log") } }
    val onPow2 = remember(actions) { { actions.onPower("2") } }
    val onPow3 = remember(actions) { { actions.onPower("3") } }
    val onPowY = remember(actions) { { actions.onPower("y") } }

    val onSqrt = remember(actions) { { actions.onScientificFunction("√") } }
    val onCbrt = remember(actions) { { actions.onScientificFunction("³√") } }
    val onNthRoot = actions.onNthRoot
    val onFact = remember(actions) { { actions.onCharacterInput("!") } }
    val onFrac = actions.onFractionSlash

    val onAsin = remember(actions) { { actions.onScientificFunction("arcsin") } }
    val onAcos = remember(actions) { { actions.onScientificFunction("arccos") } }
    val onAtan = remember(actions) { { actions.onScientificFunction("arctan") } }
    val onOpenParen = remember(actions) { { actions.onCharacterInput("(") } }
    val onCloseParen = remember(actions) { { actions.onCharacterInput(")") } }

    val onSinh = remember(actions) { { actions.onScientificFunction("sinh") } }
    val onCosh = remember(actions) { { actions.onScientificFunction("cosh") } }
    val onTanh = remember(actions) { { actions.onScientificFunction("tanh") } }
    val onAbs = remember(actions) { { actions.onScientificFunction("abs") } }
    val onMod = remember(actions) { { actions.onCharacterInput(" mod ") } }

    val onDeriv = remember(actions) { { actions.onScientificFunction("d/dx") } }
    val onIntegral = remember(actions) { { actions.onScientificFunction("∫") } }
    val onVarX = remember(actions) { { actions.onCharacterInput("x") } }
    val onSemicolon = remember(actions) { { actions.onCharacterInput("; ") } }
    val onOpenConstants = actions.onOpenConstants

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gridSpacing),
        horizontalAlignment = if (cellSize != null) Alignment.CenterHorizontally else Alignment.Start
    ) {
        // Row 1: sin, cos, tan, π, e
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "sin", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_sin), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onSin)
            GlassCalculatorButton(text = "cos", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_cos), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onCos)
            GlassCalculatorButton(text = "tan", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_tan), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onTan)
            GlassCalculatorButton(text = "π", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_pi), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onPi)
            GlassCalculatorButton(
                text = "e",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_euler",
                contentDesc = stringResource(R.string.btn_euler_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onEuler
            )
        }

        // Row 2: ln, log, x², x³, xʸ
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "ln", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_ln), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onLn)
            GlassCalculatorButton(text = "log", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_log), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onLog)
            GlassCalculatorButton(text = "x²", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_pow2), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onPow2)
            GlassCalculatorButton(
                text = "x³",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_power_cube",
                contentDesc = stringResource(R.string.cd_btn_pow3),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onPow3
            )
            GlassCalculatorButton(
                text = "xʸ",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_power_xy",
                contentDesc = stringResource(R.string.btn_power_xy_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onPowY
            )
        }

        // Row 3: √, ³√, ⁿ√, n!, /
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "√", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_sqrt), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onSqrt)
            GlassCalculatorButton(text = "³√", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_cbrt), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onCbrt)
            GlassCalculatorButton(
                text = "ⁿ√",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_nth_root",
                contentDesc = stringResource(R.string.btn_nth_root_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onNthRoot
            )
            GlassCalculatorButton(text = "n!", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_fact), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onFact)
            GlassCalculatorButton(
                text = "/",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_fraction_slash",
                contentDesc = stringResource(R.string.btn_fraction_slash_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onFrac
            )
        }

        // Row 4: asin, acos, atan, (, )
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "asin", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_asin), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAsin)
            GlassCalculatorButton(text = "acos", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_acos), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAcos)
            GlassCalculatorButton(text = "atan", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_atan), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAtan)
            GlassCalculatorButton(text = "(", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_paren_open), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onOpenParen)
            GlassCalculatorButton(text = ")", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_paren_close), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onCloseParen)
        }

        // Row 5: sinh, cosh, tanh, |x|, mod
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "sinh", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_sinh), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onSinh)
            GlassCalculatorButton(text = "cosh", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_cosh), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onCosh)
            GlassCalculatorButton(text = "tanh", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_tanh), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onTanh)
            GlassCalculatorButton(text = "|x|", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_abs), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAbs)
            GlassCalculatorButton(text = "mod", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_mod), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onMod)
        }

        // Row 6: d/dx, ∫, x, ;, Konst.
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "d/dx", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_deriv), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onDeriv)
            GlassCalculatorButton(
                text = "∫",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_integral",
                contentDesc = stringResource(R.string.btn_integral_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onIntegral
            )
            GlassCalculatorButton(
                text = "x",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_var_x",
                contentDesc = stringResource(R.string.btn_var_x_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onVarX
            )
            GlassCalculatorButton(
                text = ";",
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_semicolon",
                contentDesc = stringResource(R.string.btn_semicolon_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onSemicolon
            )
            GlassCalculatorButton(
                text = stringResource(R.string.btn_constants),
                type = ButtonType.FUNCTION,
                glassState = glassState,
                testTag = "btn_constants",
                contentDesc = stringResource(R.string.btn_constants_desc),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onOpenConstants
            )
        }
    }
}

/**
 * Rigid 4-column x 5-row Keypad.
 */
@Composable
private fun MainKeyboardGrid(
    actions: CalculatorKeypadActions,
    modifier: Modifier = Modifier,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState? = null,
    buttonSize: Dp? = null,
    spacing: Dp = 10.dp
) {
    val touchPadding = if (buttonSize != null) spacing / 2 else 0.dp
    val cellSize = if (buttonSize != null) buttonSize + spacing else null
    val gridSpacing = if (buttonSize != null) 0.dp else spacing
    val sizedButtonModifier = remember(cellSize) {
        if (cellSize != null) Modifier.size(cellSize) else null
    }
    fun RowScope.buttonModifier(): Modifier = sizedButtonModifier ?: Modifier.weight(1f)
    val rowModifier = if (cellSize != null) Modifier else Modifier.fillMaxWidth()

    // Stabilized button callbacks
    val onClearAll = actions.onClearAll
    val onDelete = actions.onDelete
    val onPercent = remember(actions) { { actions.onCharacterInput("%") } }
    val onDiv = remember(actions) { { actions.onCharacterInput("÷") } }
    val on7 = remember(actions) { { actions.onCharacterInput("7") } }
    val on8 = remember(actions) { { actions.onCharacterInput("8") } }
    val on9 = remember(actions) { { actions.onCharacterInput("9") } }
    val onMul = remember(actions) { { actions.onCharacterInput("×") } }
    val on4 = remember(actions) { { actions.onCharacterInput("4") } }
    val on5 = remember(actions) { { actions.onCharacterInput("5") } }
    val on6 = remember(actions) { { actions.onCharacterInput("6") } }
    val onSub = remember(actions) { { actions.onCharacterInput("−") } }
    val on1 = remember(actions) { { actions.onCharacterInput("1") } }
    val on2 = remember(actions) { { actions.onCharacterInput("2") } }
    val on3 = remember(actions) { { actions.onCharacterInput("3") } }
    val onAdd = remember(actions) { { actions.onCharacterInput("+") } }
    val onSign = actions.onToggleSign
    val on0 = remember(actions) { { actions.onCharacterInput("0") } }
    val onComma = remember(actions) { { actions.onCharacterInput(",") } }
    val onEquals = actions.onEquals

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gridSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Row 1: AC, DEL (with Long-Press), %, ÷
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(
                text = "AC",
                type = ButtonType.ACTION_CLEAR,
                glassState = glassState,
                testTag = "btn_clear",
                contentDesc = stringResource(R.string.cd_btn_ac),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onClearAll
            )
            GlassCalculatorButton(
                text = "DEL",
                type = ButtonType.ACTION_CLEAR,
                glassState = glassState,
                testTag = "btn_delete",
                contentDesc = stringResource(R.string.btn_del_desc),
                isRepeatable = true,
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onDelete
            )
            GlassCalculatorButton(
                text = "%",
                type = ButtonType.OPERATOR,
                glassState = glassState,
                testTag = "btn_percent",
                contentDesc = stringResource(R.string.cd_btn_percent),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onPercent
            )
            GlassCalculatorButton(
                text = "÷",
                type = ButtonType.OPERATOR,
                glassState = glassState,
                testTag = "btn_div",
                contentDesc = stringResource(R.string.cd_btn_divide),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onDiv
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "7", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "7"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on7)
            GlassCalculatorButton(text = "8", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "8"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on8)
            GlassCalculatorButton(text = "9", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "9"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on9)
            GlassCalculatorButton(
                text = "×",
                type = ButtonType.OPERATOR,
                glassState = glassState,
                testTag = "btn_mul",
                contentDesc = stringResource(R.string.cd_btn_multiply),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onMul
            )
        }

        // Row 3: 4, 5, 6, −
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "4", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "4"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on4)
            GlassCalculatorButton(text = "5", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "5"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on5)
            GlassCalculatorButton(text = "6", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "6"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on6)
            GlassCalculatorButton(
                text = "−",
                type = ButtonType.OPERATOR,
                glassState = glassState,
                testTag = "btn_sub",
                contentDesc = stringResource(R.string.cd_btn_subtract),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onSub
            )
        }

        // Row 4: 1, 2, 3, +
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(text = "1", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "1"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on1)
            GlassCalculatorButton(text = "2", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "2"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on2)
            GlassCalculatorButton(text = "3", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "3"), visualPadding = touchPadding, modifier = buttonModifier(), onClick = on3)
            GlassCalculatorButton(
                text = "+",
                type = ButtonType.OPERATOR,
                glassState = glassState,
                testTag = "btn_add",
                contentDesc = stringResource(R.string.cd_btn_add),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onAdd
            )
        }

        // Row 5: ±, 0, ,, = (All perfectly equal size!)
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
            GlassCalculatorButton(
                text = "±",
                type = ButtonType.OPERATOR,
                glassState = glassState,
                testTag = "btn_sign",
                contentDesc = stringResource(R.string.cd_btn_toggle_sign),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onSign
            )
            GlassCalculatorButton(
                text = "0",
                glassState = glassState,
                testTag = "btn_zero",
                contentDesc = stringResource(R.string.cd_digit_format, "0"),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = on0
            )
            GlassCalculatorButton(
                text = ",",
                glassState = glassState,
                testTag = "btn_comma",
                contentDesc = stringResource(R.string.cd_btn_comma),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onComma
            )
            GlassCalculatorButton(
                text = "=",
                type = ButtonType.EQUALS,
                glassState = glassState,
                testTag = "btn_equals",
                contentDesc = stringResource(R.string.cd_btn_equals),
                visualPadding = touchPadding,
                modifier = buttonModifier(),
                onClick = onEquals
            )
        }
    }
}
