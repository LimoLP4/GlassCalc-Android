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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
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
import androidx.compose.ui.text.style.TextAlign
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
import com.limonatalp4.glasscalcproject.ui.layout.CalculatorLayoutResolver
import com.limonatalp4.glasscalcproject.ui.layout.LayoutScenario
import com.limonatalp4.glasscalcproject.ui.layout.ResolvedCalculatorLayout
import com.limonatalp4.glasscalcproject.ui.components.ButtonType
import com.limonatalp4.glasscalcproject.ui.components.DrawerFormulaSearch
import com.limonatalp4.glasscalcproject.ui.components.GlassAppBackgroundLayer
import com.limonatalp4.glasscalcproject.ui.components.GlassCalculatorButton
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassDisplay
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.LandscapeImeInputPopup
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberAdaptiveGlassState
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.calculateContrastContentColor
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalDeviceTiltProvider
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import com.limonatalp4.glasscalcproject.ui.util.ShortcutDestination
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperHelper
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
    var isDrawerOpen by rememberSaveable { mutableStateOf(false) }
    var loadedIconOption by remember { mutableStateOf<com.limonatalp4.glasscalcproject.data.model.AppIconOption?>(null) }
    val appIconBitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = context,
        key2 = currentAppIcon,
        key3 = isDrawerOpen
    ) {
        if (isDrawerOpen && (value == null || loadedIconOption != currentAppIcon)) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                runCatching {
                    val drawable = ContextCompat.getDrawable(context, currentAppIcon.iconResId)
                        ?: context.packageManager.getApplicationIcon(context.packageName)
                    drawable.toBitmap(128, 128).asImageBitmap()
                }.getOrNull()
            }
            loadedIconOption = currentAppIcon
        }
    }
    var lastActiveScreenTag by rememberSaveable { mutableStateOf("nav_item_calculator") }
    var openedFromDrawer by rememberSaveable { mutableStateOf(false) }
    var pendingDrawerNavTag by remember { mutableStateOf<String?>(null) }
    val menuVisibleState = remember { androidx.compose.animation.core.MutableTransitionState(isDrawerOpen) }

    val isScientificExpanded by viewModel.isScientificExpanded.collectAsState()
    val angleMode by viewModel.angleMode.collectAsState()
    val hapticFeedbackEnabled by viewModel.hapticFeedbackEnabled.collectAsState()
    val hapticIntensity by viewModel.hapticIntensity.collectAsState()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsState()
    val customBackgroundUri by viewModel.customBackgroundUri.collectAsState()
    val useSystemLiveWallpaper by viewModel.useSystemLiveWallpaper.collectAsState()
    val liveWallpaperStatus by viewModel.liveWallpaperStatus.collectAsState()
    val suggestedBackgroundAccentColor by viewModel.suggestedBackgroundAccentColor.collectAsState()
    val backgroundDominantColor by viewModel.backgroundDominantColor.collectAsState()
    val autoWallpaperAccentEnabled by viewModel.autoWallpaperAccentEnabled.collectAsState()
    val isBackgroundImageLoading by viewModel.isBackgroundImageLoading.collectAsState()
    val pendingShortcutDestination by viewModel.pendingShortcutDestination.collectAsState()
    val simulatedApiEnabled by viewModel.simulatedApiEnabled.collectAsState()
    val simulatedApiLevel by viewModel.simulatedApiLevel.collectAsState()
    val backgroundScrimAlpha by viewModel.backgroundScrimAlpha.collectAsState()
    val effectiveApiLevel = if (simulatedApiEnabled) simulatedApiLevel else android.os.Build.VERSION.SDK_INT
    val isLiveWallpaperActive = SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
        useSystemLiveWallpaper = useSystemLiveWallpaper,
        status = liveWallpaperStatus,
        effectiveApiLevel = effectiveApiLevel
    )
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
        pendingDrawerNavTag = null
        openedFromDrawer = false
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

    LaunchedEffect(menuVisibleState.isIdle, menuVisibleState.currentState, pendingDrawerNavTag) {
        val targetTag = pendingDrawerNavTag ?: return@LaunchedEffect
        if (menuVisibleState.isIdle && !menuVisibleState.currentState) {
            pendingDrawerNavTag = null
            isHistoryOpen = (targetTag == "nav_item_history")
            isUnitConverterOpen = (targetTag == "nav_item_converter")
            isGraphOpen = (targetTag == "nav_item_graph")
            isSettingsOpen = (targetTag == "nav_item_settings")
        }
    }

    val forceGlassFallback = !glassProps.supportsBlur || isLiveWallpaperActive
    val glassState = key(forceGlassFallback) {
        rememberAdaptiveGlassState(forceFallback = forceGlassFallback)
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
                isLowPerformanceMode = isLowPerformanceMode,
                dominantImageColorArgb = backgroundDominantColor
            )
            // Main Content
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    val topBarVerticalPadding = 12.dp
                    val topBarPillHeight = 43.2.dp
                    val historyTouchOverflow = 2.4.dp // (48.dp - 43.2.dp) / 2
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.navigationBars)
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            )
                            .padding(
                                start = 16.dp,
                                end = 16.dp - historyTouchOverflow,
                                top = topBarVerticalPadding,
                                bottom = topBarVerticalPadding
                            ),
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
                            pendingDrawerNavTag = null
                            val nextOpen = !isDrawerOpen
                            isDrawerOpen = nextOpen
                            if (!nextOpen) {
                                openedFromDrawer = false
                                lastActiveScreenTag = "nav_item_calculator"
                            }
                        }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(
                                    interactionSource = menuBtnInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = toggleDrawer
                                )
                                .testTag("btn_hamburger_menu"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            GlassSurface(
                                modifier = Modifier
                                    .height(topBarPillHeight)
                                    .pressScale(menuBtnInteraction)
                                    .testTag("header_pill"),
                                shape = GlassDialogDefaults.UnifiedPillShape,
                                customBgColor = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                borderStroke = glassProps.containerBorderStroke,
                                shadowElevation = 9.dp,
                                glassState = glassState
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 5.4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.4.dp)
                                            .clip(CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = stringResource(R.string.nav_open_menu),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.app_name),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.4.sp,
                                        modifier = Modifier.padding(start = 5.4.dp, end = 12.6.dp)
                                    )
                                }
                            }
                        }

                        // Scientific Toggle + History Pill (Right)
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(start = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(
                                8.dp - historyTouchOverflow,
                                Alignment.End
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val sciBtnInteraction = remember { MutableInteractionSource() }
                            val sciToggleCd = stringResource(R.string.cd_toggle_scientific)
                            val scientificButtonBorder = remember(isScientificExpanded, glassProps.containerBorderStroke, colorScheme.primary) {
                                if (isScientificExpanded) {
                                    BorderStroke(width = 1.dp, color = colorScheme.primary)
                                } else {
                                    glassProps.containerBorderStroke
                                }
                            }
                            val modeTextStyle = remember(colorScheme.primary) {
                                TextStyle(
                                    fontSize = 14.4.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.primary
                                )
                            }
                            val sciView = LocalView.current
                            val onSciClick = remember(context, sciView, viewModel) {
                                {
                                    HapticUtil.performAppHaptic(
                                        context,
                                        sciView,
                                        currentHapticEnabledState,
                                        currentHapticIntensityState
                                    )
                                    viewModel.toggleScientificPanel()
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .height(48.dp)
                                    .clickable(
                                        interactionSource = sciBtnInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onSciClick
                                    )
                                    .semantics { contentDescription = sciToggleCd }
                                    .testTag("btn_toggle_scientific"),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassSurface(
                                    modifier = Modifier
                                        .height(topBarPillHeight)
                                        .pressScale(sciBtnInteraction),
                                    shape = GlassDialogDefaults.UnifiedPillShape,
                                    customBgColor = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    borderStroke = scientificButtonBorder,
                                    shadowElevation = 9.dp,
                                    glassState = glassState
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(horizontal = 12.6.dp, vertical = 5.4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Science,
                                                contentDescription = null,
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(14.4.dp)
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

                            val historyBtnInteraction = remember { MutableInteractionSource() }
                            val historyCd = stringResource(R.string.nav_history_show)
                            val historyView = LocalView.current
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(
                                        interactionSource = historyBtnInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            HapticUtil.performAppHaptic(context, historyView, hapticFeedbackEnabled, hapticIntensity)
                                            openedFromDrawer = false
                                            isHistoryOpen = true
                                        }
                                    )
                                    .semantics { contentDescription = historyCd }
                                    .testTag("btn_top_history"),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassSurface(
                                    modifier = Modifier
                                        .size(topBarPillHeight)
                                        .pressScale(historyBtnInteraction)
                                        .testTag("history_pill"),
                                    shape = GlassDialogDefaults.UnifiedPillShape,
                                    customBgColor = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    borderStroke = glassProps.containerBorderStroke,
                                    shadowElevation = 9.dp,
                                    glassState = glassState
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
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
                        performanceTier = performanceProfile.effectiveTier,
                        effectiveApiLevel = effectiveApiLevel,
                        displayFontFamily = displayFont.toFontFamily(customFontFamily),
                        glassState = glassState,
                        isCalculatingFlow = viewModel.isCalculating
                    )
                }
            }

            // Schwebendes Eingabe-Popup über der Tastatur (nur im Landscape auf flachen/schmalen Displays)
            val imeBottomPx = WindowInsets.ime.getBottom(rootDensity)
            val imeBottomDp = with(rootDensity) { imeBottomPx.toDp() }
            val rootWindowInfo = LocalWindowInfo.current
            val rootWindowHeightDp = with(rootDensity) { rootWindowInfo.containerSize.height.toDp() }
            val showLandscapeImePopup = isLandscape &&
                imeBottomPx > 0 &&
                (rootWindowHeightDp < 600.dp || (rootWindowHeightDp - imeBottomDp) < 280.dp) &&
                !isDrawerOpen &&
                !isHistoryOpen &&
                !isSettingsOpen &&
                !isUnitConverterOpen &&
                !showConstantsDialog &&
                !isGraphOpen

            LandscapeImeInputPopup(
                visible = showLandscapeImePopup,
                displayStateFlow = viewModel.displayState,
                angleMode = angleMode,
                displayFontFamily = displayFont.toFontFamily(customFontFamily),
                glassState = glassState,
                onConfirm = {
                    HapticUtil.performAppHaptic(
                        context = context,
                        view = rootView,
                        enabled = currentHapticEnabledState,
                        intensityLevel = currentHapticIntensityState
                    )
                    viewModel.onEquals()
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
                onDismiss = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
                onToggleAngleMode = {
                    HapticUtil.performAppHaptic(
                        context = context,
                        view = rootView,
                        enabled = currentHapticEnabledState,
                        intensityLevel = currentHapticIntensityState
                    )
                    viewModel.toggleAngleMode()
                }
            )
            
            // In-window Floating Navigation Menu (avoids Android PopupWindow BLASTBufferQueue dtor leaks)
            if (isDrawerOpen || menuVisibleState.targetState || menuVisibleState.currentState) {
                BackHandler(enabled = isDrawerOpen) {
                    HapticUtil.performAppHaptic(context, rootView, hapticFeedbackEnabled, hapticIntensity)
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    pendingDrawerNavTag = null
                    isDrawerOpen = false
                    openedFromDrawer = false
                    lastActiveScreenTag = "nav_item_calculator"
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f)
                ) {
                    // Animated dimmed outside-tap scrim to gracefully isolate drawer and suppress background button clash
                    val drawerScrimAlpha by animateFloatAsState(
                        targetValue = if (isDrawerOpen) (if (glassProps.isDark) 0.56f else 0.36f) else 0f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "drawer_scrim_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = drawerScrimAlpha))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                HapticUtil.performAppHaptic(context, rootView, hapticFeedbackEnabled, hapticIntensity)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                pendingDrawerNavTag = null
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
                        val view = LocalView.current
                        val activeAccent = glassProps.effectiveAccentColor
                        val drawerBorderAccent = remember(activeAccent, glassProps.isDark) {
                            if (!glassProps.isDark && activeAccent.luminance() > 0.65f) {
                                lerp(activeAccent, Color.Black, 0.25f)
                            } else {
                                activeAccent
                            }
                        }

                        val drawerShape = GlassDialogDefaults.DialogShellShape
                        val drawerBorder = remember(glassProps.isDark, isPureBlack, drawerBorderAccent) {
                            BorderStroke(
                                width = 0.75.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lerp(
                                            if (glassProps.isDark) Color.White else drawerBorderAccent,
                                            drawerBorderAccent,
                                            0.50f
                                        ).copy(alpha = if (glassProps.isDark) 0.26f else 0.24f),
                                        drawerBorderAccent.copy(alpha = if (glassProps.isDark) 0.16f else 0.18f),
                                        drawerBorderAccent.copy(alpha = if (glassProps.isDark) 0.10f else 0.12f)
                                    )
                                )
                            )
                        }
                        val resolvedDrawerBg = remember(isPureBlack, glassProps.isDark, activeAccent) {
                            when {
                                isPureBlack -> lerp(Color.Black, activeAccent, 0.04f).copy(alpha = 0.91f)
                                glassProps.isDark -> lerp(Color(0xFF0A0E16), activeAccent, 0.07f).copy(alpha = 0.88f)
                                else -> lerp(Color(0xFFF6F8FC), activeAccent, 0.05f).copy(alpha = 0.90f)
                            }
                        }

                        GlassSurface(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth()
                                .testTag("floating_nav_menu"),
                            shape = drawerShape,
                            borderStroke = drawerBorder,
                            customBgColor = resolvedDrawerBg,
                            shadowElevation = 24.dp,
                            glassState = glassState,
                            glowScale = 0.60f
                        ) {
                            // Soft, even Liquid Glass sheen matching the unified accent tone
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                if (glassProps.isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.16f),
                                                Color.Transparent,
                                                activeAccent.copy(alpha = if (glassProps.isDark) 0.04f else 0.03f)
                                            )
                                        )
                                    )
                            )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)
                        ) {
                            // Premium Frosted Header: badge, centered snug title pill, standalone X button, and left-aligned version pill
                            val closeDrawerCd = stringResource(R.string.nav_close)
                            val closeBtnInteraction = remember { MutableInteractionSource() }
                            val closeDrawer: () -> Unit = {
                                HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                pendingDrawerNavTag = null
                                isDrawerOpen = false
                                openedFromDrawer = false
                                lastActiveScreenTag = "nav_item_calculator"
                            }

                            Layout(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                                content = {
                                    // Unified soft glass tint & hairline border for all header pills
                                    val headerPillBg = activeAccent.copy(
                                        alpha = if (glassProps.isDark) 0.10f else 0.08f
                                    )
                                    val headerPillBorder = BorderStroke(
                                        0.75.dp,
                                        drawerBorderAccent.copy(alpha = if (glassProps.isDark) 0.20f else 0.22f)
                                    )

                                    // 0: App icon badge sized and centered to match the stacked title + version pills
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = headerPillBg,
                                        border = headerPillBorder,
                                        shadowElevation = 0.dp,
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            appIconBitmap?.let { bitmap ->
                                                Image(
                                                    bitmap = bitmap,
                                                    contentDescription = stringResource(R.string.app_name),
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                )
                                            }
                                        }
                                    }

                                    // 1: Snug GlassCalc pill in unified accent glass style
                                    Surface(
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        color = headerPillBg,
                                        border = headerPillBorder,
                                        modifier = Modifier
                                            .wrapContentWidth()
                                            .defaultMinSize(minHeight = 36.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = drawerColorScheme.primary,
                                                letterSpacing = 0.2.sp,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // 2: Standalone floating close X button (36.dp visual, 48.dp touch target)
                                    IconButton(
                                        onClick = closeDrawer,
                                        interactionSource = closeBtnInteraction,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .semantics { contentDescription = closeDrawerCd }
                                            .testTag("btn_close_drawer")
                                    ) {
                                        GlassSurface(
                                            shape = GlassDialogDefaults.UnifiedPillShape,
                                            customBgColor = headerPillBg,
                                            borderStroke = headerPillBorder,
                                            enableBorderGlow = false,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .pressScale(closeBtnInteraction)
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = null,
                                                    tint = activeAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // 3: Compact version pill aligned left & right to the exact GlassCalc pill width
                                    val versionTagText = stringResource(R.string.app_version_tag, BuildConfig.VERSION_NAME)
                                    var versionFontSize by remember(versionTagText) { mutableStateOf(9.37125.sp) }
                                    Surface(
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        color = headerPillBg,
                                        border = headerPillBorder,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = versionTagText,
                                                fontSize = versionFontSize,
                                                fontWeight = FontWeight.SemiBold,
                                                color = activeAccent,
                                                letterSpacing = (-0.1).sp,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                onTextLayout = { layoutResult ->
                                                    if (layoutResult.hasVisualOverflow && versionFontSize.value > 6.5f) {
                                                        versionFontSize = (versionFontSize.value - 0.5f).sp
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            ) { measurables, constraints ->
                                val width = constraints.maxWidth
                                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                                val closeVisualPx = 36.dp.roundToPx()
                                val closeEndOffsetPx = 6.dp.roundToPx()
                                val minTitleGapPx = 10.dp.roundToPx()
                                val versionTopGapPx = 6.dp.roundToPx()

                                val badgePlaceable = measurables[0].measure(loose)
                                val closePlaceable = measurables[2].measure(loose)

                                val availableForTitle = (width - badgePlaceable.width - closeVisualPx - minTitleGapPx * 2).coerceAtLeast(0)
                                val titlePlaceable = measurables[1].measure(loose.copy(maxWidth = availableForTitle))

                                val titleX = badgePlaceable.width + minTitleGapPx

                                val versionPlaceable = measurables[3].measure(
                                    loose.copy(
                                        minWidth = titlePlaceable.width,
                                        maxWidth = titlePlaceable.width
                                    )
                                )

                                val rowHeight = maxOf(titlePlaceable.height, closePlaceable.height)
                                val titleY = (rowHeight - titlePlaceable.height) / 2
                                val closeY = (rowHeight - closePlaceable.height) / 2
                                val versionY = titleY + titlePlaceable.height + versionTopGapPx
                                val visualTop = titleY
                                val visualBottom = versionY + versionPlaceable.height
                                val badgeY = ((visualTop + visualBottom - badgePlaceable.height) / 2).coerceAtLeast(0)
                                val totalHeight = maxOf(rowHeight, visualBottom, badgeY + badgePlaceable.height)

                                layout(width, totalHeight) {
                                    badgePlaceable.placeRelative(0, badgeY)
                                    titlePlaceable.placeRelative(titleX, titleY)
                                    closePlaceable.placeRelative(
                                        width - closePlaceable.width + closeEndOffsetPx,
                                        closeY
                                    )
                                    versionPlaceable.placeRelative(titleX, versionY)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.75.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                drawerBorderAccent.copy(alpha = if (glassProps.isDark) 0.16f else 0.14f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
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
                            val outerPillShape = GlassDialogDefaults.NestedPanelShape
                            val innerPillShape = GlassDialogDefaults.UnifiedPillShape
                            val outerPillBg = remember(glassProps.isDark, activeAccent) {
                                activeAccent.copy(alpha = if (glassProps.isDark) 0.05f else 0.04f)
                            }
                            val outerPillBorder = remember(glassProps.isDark, drawerBorderAccent) {
                                BorderStroke(
                                    width = 0.75.dp,
                                    color = drawerBorderAccent.copy(alpha = if (glassProps.isDark) 0.18f else 0.22f)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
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
                                            pendingDrawerNavTag = null
                                            openedFromDrawer = false
                                            lastActiveScreenTag = "nav_item_calculator"
                                            isDrawerOpen = false
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(itemSpacing * 2))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .clip(RoundedCornerShape(18.dp))
                                            .verticalScroll(drawerScrollState)
                                    ) {
                                        val activePillGradient = remember(activeAccent, glassProps.isDark) {
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    activeAccent.copy(alpha = if (glassProps.isDark) 0.18f else 0.16f),
                                                    activeAccent.copy(alpha = if (glassProps.isDark) 0.12f else 0.10f)
                                                )
                                            )
                                        }
                                        val activePillBorder = remember(drawerBorderAccent, glassProps.isDark) {
                                            BorderStroke(
                                                width = 0.75.dp,
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        lerp(
                                                            if (glassProps.isDark) Color.White else drawerBorderAccent,
                                                            drawerBorderAccent,
                                                            0.45f
                                                        ).copy(alpha = if (glassProps.isDark) 0.28f else 0.26f),
                                                        drawerBorderAccent.copy(alpha = if (glassProps.isDark) 0.22f else 0.20f)
                                                    )
                                                )
                                            )
                                        }

                                        // Gleitende aktive Pille (sanftes Akzent-Glas mit dezentem Glanz)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .offset { IntOffset(0, indicatorOffsetY.roundToPx()) }
                                                .height(indicatorHeight)
                                                .clip(innerPillShape)
                                                .background(activePillGradient)
                                                .border(
                                                    border = activePillBorder,
                                                    shape = innerPillShape
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                Color.Transparent,
                                                                Color.White.copy(alpha = if (glassProps.isDark) 0.20f else 0.36f),
                                                                Color.Transparent
                                                            )
                                                        )
                                                    )
                                            )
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
                                                        drawerColorScheme.primary
                                                    } else {
                                                        drawerColorScheme.primary.copy(alpha = 0.88f)
                                                    },
                                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                                    label = "nav_icon_tint_$tag"
                                                )
                                                val labelColor by animateColorAsState(
                                                    targetValue = if (isSelected) {
                                                        drawerColorScheme.primary
                                                    } else {
                                                        drawerColorScheme.primary.copy(alpha = 0.86f)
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
                                                        pendingDrawerNavTag = tag
                                                        isDrawerOpen = false
                                                        menuVisibleState.targetState = false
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
                                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(34.dp)
                                                                    .clip(CircleShape)
                                                                    .background(
                                                                        activeAccent.copy(
                                                                            alpha = if (isSelected) {
                                                                                if (glassProps.isDark) 0.18f else 0.14f
                                                                            } else {
                                                                                if (glassProps.isDark) 0.08f else 0.07f
                                                                            }
                                                                        )
                                                                    )
                                                                    .then(
                                                                        if (isSelected) {
                                                                            Modifier.border(
                                                                                width = 0.5.dp,
                                                                                color = drawerBorderAccent.copy(
                                                                                    alpha = if (glassProps.isDark) 0.24f else 0.22f
                                                                                ),
                                                                                shape = CircleShape
                                                                            )
                                                                        } else {
                                                                            Modifier
                                                                        }
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = icon,
                                                                    contentDescription = null,
                                                                    tint = iconTint,
                                                                    modifier = Modifier.size(19.dp)
                                                                )
                                                            }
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
            val borderGlowMode by viewModel.borderGlowMode.collectAsState()
            val borderGlowIntensity by viewModel.borderGlowIntensity.collectAsState()
            val borderGlowSpeed by viewModel.borderGlowSpeed.collectAsState()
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
                liveWallpaperStatus = liveWallpaperStatus,
                suggestedBackgroundAccentColor = suggestedBackgroundAccentColor,
                backgroundDominantColor = backgroundDominantColor,
                autoWallpaperAccentEnabled = autoWallpaperAccentEnabled,
                isBackgroundImageLoading = isBackgroundImageLoading,
                backgroundScrimAlpha = backgroundScrimAlpha,
                borderGlowMode = borderGlowMode,
                borderGlowIntensity = borderGlowIntensity,
                borderGlowSpeed = borderGlowSpeed,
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
                onToggleAutoWallpaperAccent = viewModel::setAutoWallpaperAccentEnabled,
                onSelectBorderGlowMode = viewModel::setBorderGlowMode,
                onBorderGlowIntensityChange = viewModel::setBorderGlowIntensity,
                onBorderGlowSpeedChange = viewModel::setBorderGlowSpeed,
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
                    openedFromDrawer = false
                },
                onBackPressed = if (openedFromDrawer) {
                    {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        showConstantsDialog = false
                        isDrawerOpen = true
                    }
                } else null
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
    performanceTier: PerformanceTier = PerformanceTier.HIGH_END,
    effectiveApiLevel: Int = android.os.Build.VERSION.SDK_INT,
    displayFontFamily: FontFamily = FontFamily.Default,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState? = null,
    isCalculatingFlow: StateFlow<Boolean>? = null
) {
    val configuration = LocalConfiguration.current
    val effectiveLandscape = isLandscape || configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val windowInfo = LocalWindowInfo.current
    val windowHeightDp = with(density) { windowInfo.containerSize.height.toDp() }
    val effectiveTier = if (isLowPerformanceMode) PerformanceTier.LOW_END else performanceTier

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val totalAvailableWidth = maxWidth
        val totalAvailableHeight = maxHeight
        // Im Landscape bleibt das Display starr und unabhängig vom IME-Status
        val isCompactPortraitDisplay = !effectiveLandscape && isImeVisible && windowHeightDp < 640.dp

        val resolvedLayout = remember(
            widthSizeClass,
            heightSizeClass,
            totalAvailableWidth,
            totalAvailableHeight,
            effectiveLandscape,
            isScientificExpanded,
            isCompactPortraitDisplay,
            effectiveTier,
            effectiveApiLevel
        ) {
            CalculatorLayoutResolver.resolve(
                widthSizeClass = widthSizeClass,
                heightSizeClass = heightSizeClass,
                availableWidth = totalAvailableWidth,
                availableHeight = totalAvailableHeight,
                isLandscape = effectiveLandscape,
                isScientificExpanded = isScientificExpanded,
                isCompactDisplay = isCompactPortraitDisplay,
                performanceTier = effectiveTier,
                effectiveApiLevel = effectiveApiLevel
            )
        }

        if (resolvedLayout.isLandscape) {
            LandscapeCalculatorLayout(
                layout = resolvedLayout,
                displayStateFlow = displayStateFlow,
                actions = actions,
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                isPowerSaveMode = isPowerSaveMode,
                isLowPerformanceMode = isLowPerformanceMode || resolvedLayout.enableReducedAnimations,
                displayFontFamily = displayFontFamily,
                glassState = glassState,
                isCalculatingFlow = isCalculatingFlow
            )
        } else {
            PortraitCalculatorLayout(
                layout = resolvedLayout,
                displayStateFlow = displayStateFlow,
                actions = actions,
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                isCompactDisplay = isCompactPortraitDisplay,
                isTabletOrMedium = isTabletOrMedium,
                isPowerSaveMode = isPowerSaveMode,
                isLowPerformanceMode = isLowPerformanceMode || resolvedLayout.enableReducedAnimations,
                displayFontFamily = displayFontFamily,
                glassState = glassState,
                isCalculatingFlow = isCalculatingFlow
            )
        }
    }
}

@Composable
private fun PortraitCalculatorLayout(
    layout: ResolvedCalculatorLayout,
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    actions: CalculatorKeypadActions,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    isCompactDisplay: Boolean,
    isTabletOrMedium: Boolean,
    isPowerSaveMode: Boolean,
    isLowPerformanceMode: Boolean,
    displayFontFamily: FontFamily,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState?,
    isCalculatingFlow: StateFlow<Boolean>? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val scrollbarColor = colorScheme.primary.copy(alpha = 0.45f)
    val density = LocalDensity.current

    // Nur im Hochkant-Modus: oberer Abstand aus topBarVerticalPadding (12.dp) wird unten am Display gespiegelt,
    // sodass das Display stets exakt mittig zwischen den oberen Buttons und dem Ziffernblock sitzt.
    val mirrorTopBarGap = 12.dp

    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = layout.containerMaxWidth)
            .fillMaxSize()
            .padding(bottom = layout.outerVerticalPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        val totalPortraitHeight = maxHeight
        val spacing = 8.dp
        val sciSpacing = 6.dp
        val topPadding = 0.dp

        val displayContainerWidth = minOf(maxWidth, layout.displayMaxWidth)
        val innerWidth = (displayContainerWidth - layout.horizontalPadding * 2).coerceAtLeast(160.dp)

        // Rechendisplay im Hochkant-Modus etwas vertikal in die Länge ziehen (2-zeilige Formeleingabe), übrige UI bleibt unberührt
        val portraitDisplayMultiplier = if (isCompactDisplay) 1.12f else 1.28f
        val portraitDisplayHeight = (layout.displayHeight * portraitDisplayMultiplier)
            .coerceAtMost((totalPortraitHeight * 0.42f).coerceAtLeast(layout.minDisplayHeight))

        val maxKeypadHeight = (totalPortraitHeight - portraitDisplayHeight - mirrorTopBarGap)
            .coerceAtLeast(1.dp)
        val keypadBudgetHeight = minOf(totalPortraitHeight * layout.keypadWeight, maxKeypadHeight)
            .coerceAtLeast(1.dp)

        val buttonFromWidth = ((innerWidth - spacing * 3) / 4f).coerceAtLeast(1.dp)
        val buttonFromHeight = ((keypadBudgetHeight - spacing * 4) / 5f).coerceAtLeast(1.dp)
        val spacingPx = with(density) { spacing.roundToPx() }
        val hPadPx = with(density) { layout.horizontalPadding.roundToPx() }
        val containerWidthPx = with(density) { displayContainerWidth.roundToPx() }
        val keypadBudgetPx = with(density) { keypadBudgetHeight.roundToPx() }
        val maxFromWPx = (containerWidthPx - hPadPx * 2 - spacingPx * 3) / 4
        val maxFromHPx = (keypadBudgetPx - spacingPx * 4) / 5

        val maxPortraitButtonSize = if (isTabletOrMedium) 82.5.dp else 74.25.dp

        val targetMainSize = (minOf(buttonFromWidth, buttonFromHeight) * 0.825f)
            .coerceIn(48.dp, maxPortraitButtonSize)
        val targetMainPx = with(density) { targetMainSize.toPx().toInt() }
        val safeMainPx = minOf(targetMainPx, maxFromWPx, maxFromHPx).coerceAtLeast(1)
        val deterministicMainBtnSize = with(density) { safeMainPx.toDp() }

        val targetSciMainSize = (buttonFromWidth * 0.825f)
            .coerceIn(48.dp, maxPortraitButtonSize)
        val targetSciMainPx = with(density) { targetSciMainSize.toPx().toInt() }
        val safeSciMainPx = minOf(targetSciMainPx, maxFromWPx).coerceAtLeast(1)
        val deterministicSciMainBtnSize = with(density) { safeSciMainPx.toDp() }

        val effectiveMainBtnSize = if (isScientificExpanded) {
            deterministicSciMainBtnSize
        } else {
            deterministicMainBtnSize
        }

        val fullWidthSciBtnSize = ((innerWidth - sciSpacing * 5) / 5f).coerceIn(
            if (innerWidth >= 234.dp) 42.dp else 36.dp,
            64.dp
        )

        val totalMainHeight = effectiveMainBtnSize * 5 + spacing * 4
        val totalSciHeight = if (isScientificExpanded) {
            (fullWidthSciBtnSize + sciSpacing) * 6 + layout.interGridSpacing
        } else {
            0.dp
        }
        val totalKeypadContentHeight = totalMainHeight + totalSciHeight
        val needsScroll = totalKeypadContentHeight > maxKeypadHeight + 2.dp

        val prevEachGap = ((mirrorTopBarGap + totalPortraitHeight - totalKeypadContentHeight - portraitDisplayHeight) / 2f)
            .coerceAtLeast(mirrorTopBarGap)
        val targetEachGap = (prevEachGap * 0.5f).coerceAtLeast(mirrorTopBarGap)
        val extraTopGap = if (needsScroll) 0.dp else (targetEachGap - mirrorTopBarGap).coerceAtLeast(0.dp)
        val bottomDisplayGap = if (needsScroll) mirrorTopBarGap else mirrorTopBarGap + extraTopGap

        Column(
            modifier = Modifier
                .widthIn(max = layout.displayMaxWidth)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (extraTopGap > 0.dp) {
                Spacer(modifier = Modifier.height(extraTopGap))
            }

            // Mittig zentriertes Rechendisplay mit um 50 % reduziertem oberen und unteren Abstand
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding)
                    .height(portraitDisplayHeight),
                contentAlignment = Alignment.Center
            ) {
                GlassDisplay(
                    displayStateFlow = displayStateFlow,
                    angleMode = angleMode,
                    isScientificExpanded = isScientificExpanded,
                    onCursorPositionChanged = actions.onCursorPositionChanged,
                    onExpressionChange = actions.onExpressionChange,
                    onEvaluate = actions.onEquals,
                    onToggleAngleMode = actions.onToggleAngleMode,
                    isCompact = isCompactDisplay,
                    isPowerSaveMode = isPowerSaveMode,
                    isLowPerformanceMode = isLowPerformanceMode,
                    displayFontFamily = displayFontFamily,
                    glassState = glassState,
                    isCalculatingFlow = isCalculatingFlow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(portraitDisplayHeight)
                )
            }

            Spacer(modifier = Modifier.height(bottomDisplayGap))

            // Ziffernblock (und optionales Scientific-Raster)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (needsScroll) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.height(totalKeypadContentHeight)
                        }
                    )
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
                    .verticalScroll(scrollState, enabled = true),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CalculatorKeypadContent(
                    actions = actions,
                    isScientificExpanded = isScientificExpanded,
                    useHorizontalScientific = false,
                    mainButtonSize = effectiveMainBtnSize,
                    mainSpacing = spacing,
                    mainHorizontalPadding = layout.horizontalPadding,
                    mainTopPadding = topPadding,
                    sciButtonSize = fullWidthSciBtnSize,
                    sciSpacing = sciSpacing,
                    interGridSpacing = layout.interGridSpacing,
                    portraitKeypadHeight = null,
                    enableReducedAnimations = layout.enableReducedAnimations,
                    glassState = glassState
                )

                if (needsScroll) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (!needsScroll) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

internal data class LandscapePaneMetrics(
    val effectiveHeight: Dp,
    val verticalCushion: Dp,
    val paneSpacing: Dp,
    val mainSpacing: Dp,
    val sciSpacing: Dp,
    val fittedMainBtn: Dp,
    val mainGridWidth: Dp,
    val fittedSciBtn: Dp,
    val sciGridWidth: Dp,
    val hasSciSlot: Boolean,
    val displayWidth: Dp,
    val displayHeight: Dp
)

internal fun resolveLandscapePaneMetrics(
    totalAvailWidth: Dp,
    totalAvailHeight: Dp,
    isExpandedTablet: Boolean,
    isScientificExpanded: Boolean,
    layoutDisplayHeight: Dp
): LandscapePaneMetrics {
    val verticalCushion = if (isExpandedTablet) 8.dp else 6.dp
    val effectiveHeight = (totalAvailHeight - verticalCushion * 2).coerceAtLeast(180.dp)
    val basePaneSpacing = if (isExpandedTablet) 16.dp else 12.dp
    val baseMainSpacing = if (isExpandedTablet) 8.dp else 6.dp
    val baseSciSpacing = if (isExpandedTablet) 6.dp else 4.dp

    val minThreePaneWidth = if (isExpandedTablet) 630.dp else 560.dp
    val hasSciSlot = isScientificExpanded || totalAvailWidth >= minThreePaneWidth
    val gapCount = if (hasSciSlot) 2 else 1

    val paneSpacing = when {
        totalAvailWidth < 400.dp -> 4.dp
        totalAvailWidth < 500.dp -> 8.dp
        else -> basePaneSpacing
    }
    val mainSpacing = if (totalAvailWidth < 440.dp) 4.dp else baseMainSpacing
    val sciSpacing = if (totalAvailWidth < 480.dp) 3.dp else baseSciSpacing

    val actualUsableW = (totalAvailWidth - paneSpacing * gapCount).coerceAtLeast(120.dp)

    val maxMainBtnCap = if (isExpandedTablet) 84.dp else 62.dp
    val maxSciBtnCap = if (isExpandedTablet) 68.dp else 50.dp
    val mainFromH = ((effectiveHeight - mainSpacing * 4) / 5f).coerceIn(36.dp, maxMainBtnCap)
    val sciFromH = ((effectiveHeight - sciSpacing * 6) / 6f).coerceIn(34.dp, maxSciBtnCap)

    val rawMainW = mainFromH * 4 + mainSpacing * 3
    val rawSciW = (sciFromH + sciSpacing) * 5

    val idealMinDisplayW = if (isExpandedTablet) 260.dp else 184.dp
    val maxDisplayW = if (isExpandedTablet) 420.dp else 320.dp
    val minDisplayFraction = if (hasSciSlot) 0.30f else 0.36f
    val effectiveMinDisplayW = minOf(idealMinDisplayW, actualUsableW * minDisplayFraction)
    val desiredDisplayW = (actualUsableW * (if (hasSciSlot) 0.34f else 0.42f))
        .coerceIn(effectiveMinDisplayW, maxDisplayW)

    val availForGrids = (actualUsableW - desiredDisplayW).coerceAtLeast(actualUsableW * 0.56f)
    val totalRawGridsW = if (hasSciSlot) rawMainW + rawSciW else rawMainW

    val gridScale = if (totalRawGridsW > availForGrids && totalRawGridsW > 0.dp) {
        (availForGrids / totalRawGridsW).coerceIn(0f, 1.0f)
    } else {
        1.0f
    }

    var fittedMainBtn = minOf(
        mainFromH,
        ((rawMainW * gridScale - mainSpacing * 3) / 4f).coerceAtLeast(20.dp)
    )
    var mainGridWidth = fittedMainBtn * 4 + mainSpacing * 3

    var fittedSciBtn = minOf(
        sciFromH,
        ((rawSciW * gridScale) / 5f - sciSpacing).coerceAtLeast(18.dp)
    )
    var sciGridWidth = (fittedSciBtn + sciSpacing) * 5

    val occupiedByGrids = mainGridWidth + (if (hasSciSlot) sciGridWidth else 0.dp)
    if (occupiedByGrids > actualUsableW - effectiveMinDisplayW) {
        val targetGridsW = (actualUsableW - effectiveMinDisplayW).coerceAtLeast(60.dp)
        val extraScale = (targetGridsW / occupiedByGrids).coerceIn(0f, 1.0f)
        fittedMainBtn = ((mainGridWidth * extraScale - mainSpacing * 3) / 4f).coerceAtLeast(16.dp)
        mainGridWidth = fittedMainBtn * 4 + mainSpacing * 3
        if (hasSciSlot) {
            fittedSciBtn = ((sciGridWidth * extraScale) / 5f - sciSpacing).coerceAtLeast(14.dp)
            sciGridWidth = (fittedSciBtn + sciSpacing) * 5
        }
    }

    val finalOccupiedByGrids = mainGridWidth + (if (hasSciSlot) sciGridWidth else 0.dp)
    val remainingDisplayW = (actualUsableW - finalOccupiedByGrids).coerceAtLeast(60.dp)
    val displayWidth = remainingDisplayW.coerceAtMost(maxDisplayW)

    val displayHeight = if (isExpandedTablet) {
        (effectiveHeight * 0.48f).coerceIn(layoutDisplayHeight, 240.dp)
    } else {
        (effectiveHeight * 0.62f).coerceIn(layoutDisplayHeight, 210.dp)
    }

    return LandscapePaneMetrics(
        effectiveHeight = effectiveHeight,
        verticalCushion = verticalCushion,
        paneSpacing = paneSpacing,
        mainSpacing = mainSpacing,
        sciSpacing = sciSpacing,
        fittedMainBtn = fittedMainBtn,
        mainGridWidth = mainGridWidth,
        fittedSciBtn = fittedSciBtn,
        sciGridWidth = sciGridWidth,
        hasSciSlot = hasSciSlot,
        displayWidth = displayWidth,
        displayHeight = displayHeight
    )
}

@Composable
private fun LandscapeCalculatorLayout(
    layout: ResolvedCalculatorLayout,
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    actions: CalculatorKeypadActions,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    isPowerSaveMode: Boolean,
    isLowPerformanceMode: Boolean,
    displayFontFamily: FontFamily,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState?,
    isCalculatingFlow: StateFlow<Boolean>? = null
) {
    val isExpandedTablet = layout.scenario == LayoutScenario.LANDSCAPE_EXPANDED

    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = layout.containerMaxWidth)
            .fillMaxSize()
            .padding(
                horizontal = layout.horizontalPadding,
                vertical = layout.outerVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        val metrics = resolveLandscapePaneMetrics(
            totalAvailWidth = maxWidth,
            totalAvailHeight = maxHeight,
            isExpandedTablet = isExpandedTablet,
            isScientificExpanded = isScientificExpanded,
            layoutDisplayHeight = layout.displayHeight
        )
        val totalAvailHeight = maxHeight

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = totalAvailHeight)
                .padding(vertical = metrics.verticalCushion),
            horizontalArrangement = Arrangement.spacedBy(metrics.paneSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Links: Rechenfeld (feste Breite & Höhe)
            GlassDisplay(
                displayStateFlow = displayStateFlow,
                angleMode = angleMode,
                isScientificExpanded = isScientificExpanded,
                onCursorPositionChanged = actions.onCursorPositionChanged,
                onExpressionChange = actions.onExpressionChange,
                onEvaluate = actions.onEquals,
                onToggleAngleMode = actions.onToggleAngleMode,
                isCompact = metrics.displayHeight < 130.dp || metrics.displayWidth < 260.dp,
                isPowerSaveMode = isPowerSaveMode,
                isLowPerformanceMode = isLowPerformanceMode,
                displayFontFamily = displayFontFamily,
                glassState = glassState,
                isCalculatingFlow = isCalculatingFlow,
                modifier = Modifier
                    .width(metrics.displayWidth)
                    .height(metrics.displayHeight)
            )

            // Mitte / Rechts: Zahlentastenfeld mit voller nutzbarer Höhe
            MainKeyboardGrid(
                actions = actions,
                glassState = glassState,
                buttonSize = metrics.fittedMainBtn,
                spacing = metrics.mainSpacing,
                topPadding = 0.dp,
                modifier = Modifier.width(metrics.mainGridWidth)
            )

            // Rechts: Reservierter Bereich für das aufklappbare wissenschaftliche Tastenfeld
            if (metrics.hasSciSlot) {
                Box(
                    modifier = Modifier
                        .width(metrics.sciGridWidth)
                        .heightIn(max = metrics.effectiveHeight),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isScientificExpanded,
                        enter = if (layout.enableReducedAnimations) {
                            androidx.compose.animation.EnterTransition.None
                        } else {
                            expandHorizontally(
                                expandFrom = Alignment.Start,
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
                        },
                        exit = if (layout.enableReducedAnimations) {
                            androidx.compose.animation.ExitTransition.None
                        } else {
                            shrinkHorizontally(
                                shrinkTowards = Alignment.Start,
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing))
                        }
                    ) {
                        ScientificKeyboardGrid(
                            actions = actions,
                            glassState = glassState,
                            buttonSize = metrics.fittedSciBtn,
                            spacing = metrics.sciSpacing,
                            modifier = Modifier.width(metrics.sciGridWidth)
                        )
                    }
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
    mainButtonSize: Dp?,
    mainSpacing: Dp,
    sciButtonSize: Dp?,
    sciSpacing: Dp,
    interGridSpacing: Dp,
    mainHorizontalPadding: Dp = 0.dp,
    mainTopPadding: Dp = 0.dp,
    portraitKeypadHeight: Dp? = null,
    enableReducedAnimations: Boolean = false,
    glassState: io.github.nadeemiqbal.liquidglass.LiquidGlassState? = null
) {
    if (useHorizontalScientific) {
        val sciRowModifier = remember(sciButtonSize, sciSpacing) {
            if (sciButtonSize != null) Modifier.width((sciButtonSize + sciSpacing) * 5) else Modifier.fillMaxWidth()
        }
        val mainRowModifier = remember(mainButtonSize, mainSpacing) {
            if (mainButtonSize != null) Modifier.width(mainButtonSize * 4 + mainSpacing * 3) else Modifier.fillMaxWidth()
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isScientificExpanded,
                enter = if (enableReducedAnimations) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    expandHorizontally(
                        expandFrom = Alignment.End,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
                },
                exit = if (enableReducedAnimations) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing))
                }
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
                horizontalPadding = 0.dp,
                topPadding = 0.dp,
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
                enter = if (enableReducedAnimations) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    expandVertically(
                        expandFrom = Alignment.Bottom,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
                },
                exit = if (enableReducedAnimations) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    shrinkVertically(
                        shrinkTowards = Alignment.Bottom,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing))
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = mainHorizontalPadding),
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
                horizontalPadding = mainHorizontalPadding,
                topPadding = mainTopPadding,
                modifier = if (portraitKeypadHeight != null) {
                    Modifier
                        .fillMaxWidth()
                        .height(portraitKeypadHeight)
                } else {
                    Modifier
                }
            )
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
    fun RowScope.buttonModifier(): Modifier = sizedButtonModifier ?: Modifier
        .minimumInteractiveComponentSize()
        .weight(1f, fill = false)
        .sizeIn(maxWidth = 56.dp, maxHeight = 56.dp)
        .aspectRatio(1f)
    val rowModifier = if (cellSize != null) Modifier else Modifier.fillMaxWidth()
    val rowHorizontalArrangement = if (cellSize != null) {
        Arrangement.spacedBy(gridSpacing)
    } else {
        Arrangement.spacedBy(gridSpacing, Alignment.CenterHorizontally)
    }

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
        Row(modifier = rowModifier, horizontalArrangement = rowHorizontalArrangement) {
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
        Row(modifier = rowModifier, horizontalArrangement = rowHorizontalArrangement) {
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
        Row(modifier = rowModifier, horizontalArrangement = rowHorizontalArrangement) {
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
        Row(modifier = rowModifier, horizontalArrangement = rowHorizontalArrangement) {
            GlassCalculatorButton(text = "asin", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_asin), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAsin)
            GlassCalculatorButton(text = "acos", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_acos), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAcos)
            GlassCalculatorButton(text = "atan", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_atan), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAtan)
            GlassCalculatorButton(text = "(", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_paren_open), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onOpenParen)
            GlassCalculatorButton(text = ")", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_paren_close), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onCloseParen)
        }

        // Row 5: sinh, cosh, tanh, |x|, mod
        Row(modifier = rowModifier, horizontalArrangement = rowHorizontalArrangement) {
            GlassCalculatorButton(text = "sinh", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_sinh), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onSinh)
            GlassCalculatorButton(text = "cosh", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_cosh), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onCosh)
            GlassCalculatorButton(text = "tanh", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_tanh), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onTanh)
            GlassCalculatorButton(text = "|x|", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_abs), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onAbs)
            GlassCalculatorButton(text = "mod", type = ButtonType.FUNCTION, glassState = glassState, contentDesc = stringResource(R.string.cd_btn_mod), visualPadding = touchPadding, modifier = buttonModifier(), onClick = onMod)
        }

        // Row 6: d/dx, ∫, x, ;, Konst.
        Row(modifier = rowModifier, horizontalArrangement = rowHorizontalArrangement) {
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
    spacing: Dp = 8.dp,
    horizontalPadding: Dp = 0.dp,
    topPadding: Dp = 0.dp
) {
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

    BoxWithConstraints(
        modifier = modifier.padding(
            start = horizontalPadding,
            end = horizontalPadding,
            top = topPadding
        ),
        contentAlignment = Alignment.TopCenter
    ) {
        val density = LocalDensity.current
        val calculatedButtonSize = buttonSize ?: run {
            val fromWidth = (maxWidth - spacing * 3) / 4f
            val fromHeight = if (maxHeight != Dp.Infinity) {
                (maxHeight - spacing * 4) / 5f
            } else {
                fromWidth
            }
            val rawButtonSize = minOf(fromWidth, fromHeight).coerceAtLeast(1.dp)
            val spacingPx = with(density) { spacing.roundToPx() }
            val maxFromWPx = (constraints.maxWidth - spacingPx * 3) / 4
            val maxFromHPx = if (constraints.hasBoundedHeight) {
                (constraints.maxHeight - spacingPx * 4) / 5
            } else {
                maxFromWPx
            }
            val rawPx = with(density) { rawButtonSize.toPx().toInt() }
            val safePx = minOf(rawPx, maxFromWPx, maxFromHPx).coerceAtLeast(1)
            with(density) { safePx.toDp() }
        }

        val sizedButtonModifier = remember(calculatedButtonSize) {
            Modifier.size(calculatedButtonSize)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Row 1: AC, DEL (with Long-Press), %, ÷
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCalculatorButton(
                    text = "AC",
                    type = ButtonType.ACTION_CLEAR,
                    glassState = glassState,
                    testTag = "btn_clear",
                    contentDesc = stringResource(R.string.cd_btn_ac),
                    modifier = sizedButtonModifier,
                    onClick = onClearAll
                )
                GlassCalculatorButton(
                    text = "DEL",
                    type = ButtonType.ACTION_CLEAR,
                    glassState = glassState,
                    testTag = "btn_delete",
                    contentDesc = stringResource(R.string.btn_del_desc),
                    isRepeatable = true,
                    modifier = sizedButtonModifier,
                    onClick = onDelete
                )
                GlassCalculatorButton(
                    text = "%",
                    type = ButtonType.OPERATOR,
                    glassState = glassState,
                    testTag = "btn_percent",
                    contentDesc = stringResource(R.string.cd_btn_percent),
                    modifier = sizedButtonModifier,
                    onClick = onPercent
                )
                GlassCalculatorButton(
                    text = "÷",
                    type = ButtonType.OPERATOR,
                    glassState = glassState,
                    testTag = "btn_div",
                    contentDesc = stringResource(R.string.cd_btn_divide),
                    modifier = sizedButtonModifier,
                    onClick = onDiv
                )
            }

            // Row 2: 7, 8, 9, ×
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCalculatorButton(text = "7", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "7"), modifier = sizedButtonModifier, onClick = on7)
                GlassCalculatorButton(text = "8", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "8"), modifier = sizedButtonModifier, onClick = on8)
                GlassCalculatorButton(text = "9", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "9"), modifier = sizedButtonModifier, onClick = on9)
                GlassCalculatorButton(
                    text = "×",
                    type = ButtonType.OPERATOR,
                    glassState = glassState,
                    testTag = "btn_mul",
                    contentDesc = stringResource(R.string.cd_btn_multiply),
                    modifier = sizedButtonModifier,
                    onClick = onMul
                )
            }

            // Row 3: 4, 5, 6, −
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCalculatorButton(text = "4", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "4"), modifier = sizedButtonModifier, onClick = on4)
                GlassCalculatorButton(text = "5", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "5"), modifier = sizedButtonModifier, onClick = on5)
                GlassCalculatorButton(text = "6", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "6"), modifier = sizedButtonModifier, onClick = on6)
                GlassCalculatorButton(
                    text = "−",
                    type = ButtonType.OPERATOR,
                    glassState = glassState,
                    testTag = "btn_sub",
                    contentDesc = stringResource(R.string.cd_btn_subtract),
                    modifier = sizedButtonModifier,
                    onClick = onSub
                )
            }

            // Row 4: 1, 2, 3, +
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCalculatorButton(text = "1", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "1"), modifier = sizedButtonModifier, onClick = on1)
                GlassCalculatorButton(text = "2", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "2"), modifier = sizedButtonModifier, onClick = on2)
                GlassCalculatorButton(text = "3", glassState = glassState, contentDesc = stringResource(R.string.cd_digit_format, "3"), modifier = sizedButtonModifier, onClick = on3)
                GlassCalculatorButton(
                    text = "+",
                    type = ButtonType.OPERATOR,
                    glassState = glassState,
                    testTag = "btn_add",
                    contentDesc = stringResource(R.string.cd_btn_add),
                    modifier = sizedButtonModifier,
                    onClick = onAdd
                )
            }

            // Row 5: ±, 0, ,, = (All perfectly equal size!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCalculatorButton(
                    text = "±",
                    type = ButtonType.OPERATOR,
                    glassState = glassState,
                    testTag = "btn_sign",
                    contentDesc = stringResource(R.string.cd_btn_toggle_sign),
                    modifier = sizedButtonModifier,
                    onClick = onSign
                )
                GlassCalculatorButton(
                    text = "0",
                    glassState = glassState,
                    testTag = "btn_zero",
                    contentDesc = stringResource(R.string.cd_digit_format, "0"),
                    modifier = sizedButtonModifier,
                    onClick = on0
                )
                GlassCalculatorButton(
                    text = ",",
                    glassState = glassState,
                    testTag = "btn_comma",
                    contentDesc = stringResource(R.string.cd_btn_comma),
                    modifier = sizedButtonModifier,
                    onClick = onComma
                )
                GlassCalculatorButton(
                    text = "=",
                    type = ButtonType.EQUALS,
                    glassState = glassState,
                    testTag = "btn_equals",
                    contentDesc = stringResource(R.string.cd_btn_equals),
                    modifier = sizedButtonModifier,
                    onClick = onEquals
                )
            }
        }
    }
}
