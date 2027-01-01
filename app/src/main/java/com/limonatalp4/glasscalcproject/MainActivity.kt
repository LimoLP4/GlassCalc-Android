package com.limonatalp4.glasscalcproject

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.limonatalp4.glasscalcproject.security.AssistantQueryValidator
import com.limonatalp4.glasscalcproject.ui.screens.CalculatorScreen
import com.limonatalp4.glasscalcproject.ui.theme.GlassCalcTheme
import com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperHelper
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidget
import com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper
import com.limonatalp4.glasscalcproject.widget.WidgetSyncHelper

class MainActivity : AppCompatActivity() {

    private val calculatorViewModel: CalculatorViewModel by viewModels()
    private var appliedWallpaperTheme: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val storedWallpaperMode = com.limonatalp4.glasscalcproject.data.preferences.StorageSanitizer
            .readSafeLiveWallpaperFlag(this)
        val initialLiveWallpaperStatus = if (storedWallpaperMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SystemLiveWallpaperHelper.detectStatus(this, Build.VERSION.SDK_INT)
        } else {
            null
        }
        appliedWallpaperTheme = storedWallpaperMode &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (initialLiveWallpaperStatus?.canActivate == true)
        if (appliedWallpaperTheme) {
            setTheme(R.style.Theme_MyApplication_Wallpaper)
        }

        super.onCreate(savedInstanceState)

        // Edge-to-edge support
        enableEdgeToEdge()
        applyWallpaperWindowState(
            activity = this,
            showSystemWallpaper = appliedWallpaperTheme,
            fallbackBackground = null
        )
        consumeWidgetIntent(intent)
        consumeAssistantIntent(intent)
        if (!isAssistantAliasIntent(intent)) {
            calculatorViewModel.handleShortcutIntent(intent)
        }

        // Set UI first so MainActivity is not blocked during launch
        setContent {
            GlassCalcAppRoot(
                viewModel = calculatorViewModel,
                appliedWallpaperTheme = appliedWallpaperTheme,
                onLiveWallpaperModeChanged = { enabled ->
                    try {
                        getSharedPreferences(WALLPAPER_WINDOW_PREFS, Context.MODE_PRIVATE)
                            .edit()
                            .putBoolean(KEY_LIVE_WALLPAPER_ENABLED, enabled)
                            .commit()
                    } catch (_: Throwable) {
                    }
                    if (!isFinishing && !isDestroyed) {
                        recreate()
                    }
                }
            )
        }

        // Update dynamic launcher shortcuts off the Main Thread once saved language and app icon have loaded
        lifecycleScope.launch(Dispatchers.IO) {
            combine(
                calculatorViewModel.isLanguageLoaded,
                calculatorViewModel.isAppIconLoaded
            ) { langLoaded, iconLoaded -> langLoaded && iconLoaded }
                .first { it }
            AppShortcutManager.updateDynamicShortcuts(
                context = applicationContext,
                activeIcon = calculatorViewModel.currentAppIcon.value,
                languageTag = calculatorViewModel.effectiveLanguage.value
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
        consumeAssistantIntent(intent)
        if (!isAssistantAliasIntent(intent)) {
            calculatorViewModel.handleShortcutIntent(intent)
        }
    }

    private fun isAssistantAliasIntent(incomingIntent: Intent?): Boolean =
        incomingIntent?.component?.className?.endsWith("MainActivityAssistant") == true

    private fun consumeAssistantIntent(incomingIntent: Intent?) {
        if (incomingIntent == null) return
        val action = AssistantQueryValidator.parseAndValidateIntent(incomingIntent) ?: return
        AssistantQueryValidator.clearAssistantIntentPayload(incomingIntent)
        setIntent(incomingIntent)
        calculatorViewModel.handleAssistantAction(action)
    }

    private fun consumeWidgetIntent(incomingIntent: Intent?) {
        if (incomingIntent == null) return
        val hasExpr = runCatching { incomingIntent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION) }.getOrDefault(false)
        val hasResult = runCatching { incomingIntent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT) }.getOrDefault(false)
        if (!hasExpr && !hasResult) return

        val rawWidgetExpression = runCatching {
            incomingIntent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION)
        }.getOrNull()
        val rawWidgetResult = runCatching {
            incomingIntent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT)
        }.getOrNull()

        try {
            incomingIntent.removeExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION)
        } catch (_: Throwable) {
        }
        try {
            incomingIntent.removeExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT)
        } catch (_: Throwable) {
        }
        setIntent(incomingIntent)

        val isAssistantAlias = isAssistantAliasIntent(incomingIntent)
        val isAllowedWidgetAction = incomingIntent.action == null || incomingIntent.action == Intent.ACTION_MAIN
        if (isAssistantAlias || !isAllowedWidgetAction) {
            return
        }

        val validatedExpression = validateWidgetLaunchExpression(rawWidgetExpression)
            ?: return

        val candidateResult = rawWidgetResult
            ?.trim()
            ?.takeIf {
                it.isNotEmpty() &&
                    it.length <= MAX_WIDGET_RESULT_LENGTH &&
                    !it.equals("Error", ignoreCase = true) &&
                    WIDGET_RESULT_REGEX.matches(it)
            }
        val expectedResult = WidgetExpressionHelper.evaluatePreviewOrNull(
            validatedExpression,
            calculatorViewModel.angleMode.value
        )
        val validatedResult = if (
            candidateResult != null &&
            expectedResult != null &&
            candidateResult.replace(',', '.').replace('−', '-') ==
                expectedResult.replace(',', '.').replace('−', '-')
        ) {
            candidateResult
        } else {
            expectedResult
        }

        calculatorViewModel.importFromWidget(
            widgetExpression = validatedExpression,
            widgetResult = validatedResult
        )
    }

    companion object {
        private const val WALLPAPER_WINDOW_PREFS = "wallpaper_window_prefs"
        private const val KEY_LIVE_WALLPAPER_ENABLED = "live_wallpaper_enabled"
        private const val MAX_WIDGET_EXPRESSION_LENGTH = 64
        private const val MAX_WIDGET_RESULT_LENGTH = 40
        private val WIDGET_RESULT_REGEX = Regex(
            """^[+\-−]?\d+(?:[.,]\d+)?(?:[eE][+\-−]?\d+)?$"""
        )

        internal fun validateWidgetLaunchExpression(rawWidgetExpression: String?): String? {
            return rawWidgetExpression
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty() &&
                        it.length <= MAX_WIDGET_EXPRESSION_LENGTH &&
                        WidgetSyncHelper.isWidgetCompatible(it)
                }
        }
    }
}

@Composable
fun GlassCalcAppRoot(
    viewModel: CalculatorViewModel = viewModel(),
    appliedWallpaperTheme: Boolean = false,
    onLiveWallpaperModeChanged: (Boolean) -> Unit = {}
) {
    val currentTheme by viewModel.currentTheme.collectAsState()
    val customAccentColor by viewModel.customAccentColor.collectAsState()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsState()
    val simulatedApiEnabled by viewModel.simulatedApiEnabled.collectAsState()
    val simulatedApiLevel by viewModel.simulatedApiLevel.collectAsState()
    val selectedLanguage by viewModel.language.collectAsState()
    val effectiveLanguage by viewModel.effectiveLanguage.collectAsState()
    val isLanguageLoaded by viewModel.isLanguageLoaded.collectAsState()
    val useSystemLiveWallpaper by viewModel.useSystemLiveWallpaper.collectAsState()
    val liveWallpaperStatus by viewModel.liveWallpaperStatus.collectAsState()
    val isLiveWallpaperLoaded by viewModel.isLiveWallpaperLoaded.collectAsState()
    val customBackgroundUri by viewModel.customBackgroundUri.collectAsState()
    val backgroundDominantColor by viewModel.backgroundDominantColor.collectAsState()
    val autoWallpaperAccentEnabled by viewModel.autoWallpaperAccentEnabled.collectAsState()
    val performanceProfile by viewModel.performanceProfile.collectAsState()
    val borderGlowMode by viewModel.borderGlowMode.collectAsState()
    val borderGlowIntensity by viewModel.borderGlowIntensity.collectAsState()
    val borderGlowSpeed by viewModel.borderGlowSpeed.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val initialWindowBackground = remember(activity) { activity?.window?.decorView?.background }

    val effectiveApi = if (simulatedApiEnabled) simulatedApiLevel else Build.VERSION.SDK_INT
    val isLiveWallpaperActive = SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
        useSystemLiveWallpaper = useSystemLiveWallpaper,
        status = liveWallpaperStatus,
        effectiveApiLevel = effectiveApi
    )
    val desiredWallpaperTheme = isLiveWallpaperActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val currentUseSystemLiveWallpaper by rememberUpdatedState(useSystemLiveWallpaper)
    val currentEffectiveApi by rememberUpdatedState(effectiveApi)

    // Sync Power Save Mode and refresh live wallpaper verification whenever the app starts or resumes
    DisposableEffect(lifecycleOwner, viewModel, activity, appliedWallpaperTheme, initialWindowBackground) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPowerSaveMode()
                val latestStatus = viewModel.refreshSystemLiveWallpaperStatus()
                if (activity != null && appliedWallpaperTheme) {
                    val shouldShowWallpaper = SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
                        useSystemLiveWallpaper = currentUseSystemLiveWallpaper,
                        status = latestStatus,
                        effectiveApiLevel = currentEffectiveApi
                    ) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    applyWallpaperWindowState(
                        activity = activity,
                        showSystemWallpaper = shouldShowWallpaper,
                        fallbackBackground = initialWindowBackground,
                        forceOpaqueFallback = true
                    )
                    activity.window?.decorView?.invalidate()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Sichere Sprach-Initialisierung ohne unnötige Cold-Start-Activity-Recreation
    LaunchedEffect(selectedLanguage, effectiveLanguage, isLanguageLoaded) {
        if (!isLanguageLoaded) return@LaunchedEffect
        try {
            val currentLocales = AppCompatDelegate.getApplicationLocales()
            val isSystemSelected = selectedLanguage.isBlank() || selectedLanguage.equals("SYSTEM", ignoreCase = true)

            if (isSystemSelected && CalculatorViewModel.isSystemLocaleSupported()) {
                // Unterstützte Systemsprache ist aktiv: manuelle Locales restlos auf System leeren
                if (!currentLocales.isEmpty) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                }
            } else {
                val currentPrimaryTag = if (currentLocales.isEmpty) "" else currentLocales.toLanguageTags()
                    .split(',')
                    .firstOrNull()
                    ?.trim()
                    ?.lowercase(java.util.Locale.ROOT)
                    ?.substringBefore('-')
                    .orEmpty()

                if (currentPrimaryTag != effectiveLanguage) {
                    val localeList = LocaleListCompat.forLanguageTags(effectiveLanguage)
                    AppCompatDelegate.setApplicationLocales(localeList)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Throwable) {
            Log.e("GlassCalc", "Fehler bei Sprach-Initialisierung", e)
        }
    }

    LaunchedEffect(isLiveWallpaperLoaded, desiredWallpaperTheme, appliedWallpaperTheme) {
        if (!isLiveWallpaperLoaded) return@LaunchedEffect
        if (desiredWallpaperTheme != appliedWallpaperTheme) {
            onLiveWallpaperModeChanged(desiredWallpaperTheme)
        }
    }

    val effectiveCustomAccentColor = if (
        autoWallpaperAccentEnabled &&
        !isLiveWallpaperActive &&
        !customBackgroundUri.isNullOrBlank() &&
        backgroundDominantColor != null
    ) {
        backgroundDominantColor
    } else {
        customAccentColor
    }

    GlassCalcTheme(
        selectedTheme = currentTheme,
        simulatedApiLevel = effectiveApi,
        powerSaveModeOverride = isPowerSaveMode,
        customAccentColorArgb = effectiveCustomAccentColor,
        allowBlurOverride = performanceProfile.supportsBlur,
        performanceProfile = performanceProfile,
        borderGlowMode = borderGlowMode,
        borderGlowIntensity = borderGlowIntensity,
        borderGlowSpeed = borderGlowSpeed
    ) {
        CalculatorScreen(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize()
        )
    }
}

internal fun resolveOpaqueFallbackColor(isNightMode: Boolean): Int {
    return if (isNightMode) android.graphics.Color.BLACK else android.graphics.Color.WHITE
}

internal fun resolveOpaqueFallbackBackground(
    fallbackBackground: Drawable?,
    isNightMode: Boolean
): Drawable {
    val isTranslucentColor = fallbackBackground is ColorDrawable &&
        android.graphics.Color.alpha(fallbackBackground.color) < 255
    return if (fallbackBackground != null && !isTranslucentColor) {
        fallbackBackground
    } else {
        ColorDrawable(resolveOpaqueFallbackColor(isNightMode))
    }
}

private fun applyWallpaperWindowState(
    activity: Activity,
    showSystemWallpaper: Boolean,
    fallbackBackground: Drawable?,
    forceOpaqueFallback: Boolean = false
) {
    val targetWindow = activity.window ?: return
    if (showSystemWallpaper) {
        // Pair with Theme.MyApplication.Wallpaper (windowShowWallpaper=true, default opaque
        // activity occlusion) so WindowManager binds the system wallpaper directly behind this
        // window instead of exposing the previous app or conflicting with setTranslucent().
        targetWindow.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        targetWindow.setFormat(PixelFormat.TRANSLUCENT)
        targetWindow.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
    } else {
        targetWindow.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        targetWindow.setFormat(PixelFormat.OPAQUE)
        val isNightMode = (activity.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (fallbackBackground != null || forceOpaqueFallback) {
            targetWindow.setBackgroundDrawable(
                resolveOpaqueFallbackBackground(fallbackBackground, isNightMode)
            )
        } else {
            val currentBg = targetWindow.peekDecorView()?.background
            if (currentBg is ColorDrawable && android.graphics.Color.alpha(currentBg.color) < 255) {
                targetWindow.setBackgroundDrawable(
                    ColorDrawable(resolveOpaqueFallbackColor(isNightMode))
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
