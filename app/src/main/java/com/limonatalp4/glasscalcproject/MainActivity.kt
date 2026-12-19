package com.limonatalp4.glasscalcproject

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.limonatalp4.glasscalcproject.security.AssistantQueryValidator
import com.limonatalp4.glasscalcproject.ui.screens.CalculatorScreen
import com.limonatalp4.glasscalcproject.ui.theme.GlassCalcTheme
import com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidget

class MainActivity : AppCompatActivity() {

    private val calculatorViewModel: CalculatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Edge-to-edge support
        enableEdgeToEdge()
        consumeWidgetIntent(intent)
        consumeAssistantIntent(intent)
        calculatorViewModel.handleShortcutIntent(intent)

        // Set UI first so MainActivity is not blocked during launch
        setContent {
            GlassCalcAppRoot(viewModel = calculatorViewModel)
        }

        // Update dynamic launcher shortcuts off the Main Thread after initial UI setup
        lifecycleScope.launch(Dispatchers.IO) {
            AppShortcutManager.updateDynamicShortcuts(
                this@MainActivity,
                calculatorViewModel.currentAppIcon.value
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
        consumeAssistantIntent(intent)
        calculatorViewModel.handleShortcutIntent(intent)
    }

    private fun consumeAssistantIntent(incomingIntent: Intent?) {
        if (incomingIntent == null) return
        val action = AssistantQueryValidator.parseAndValidateIntent(incomingIntent) ?: return
        AssistantQueryValidator.clearAssistantIntentPayload(incomingIntent)
        setIntent(incomingIntent)
        calculatorViewModel.handleAssistantAction(action)
    }

    private fun consumeWidgetIntent(incomingIntent: Intent?) {
        if (incomingIntent == null) return
        val hasExpr = incomingIntent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION)
        val hasResult = incomingIntent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT)
        if (!hasExpr && !hasResult) return

        val rawWidgetExpression = incomingIntent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION)
        val rawWidgetResult = incomingIntent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT)

        incomingIntent.removeExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION)
        incomingIntent.removeExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT)
        setIntent(incomingIntent)

        val validatedExpression = rawWidgetExpression
            ?.trim()
            ?.takeIf {
                it.isNotEmpty() &&
                    it.length <= MAX_WIDGET_EXPRESSION_LENGTH &&
                    WIDGET_EXPRESSION_REGEX.matches(it)
            }
            ?: return

        val validatedResult = rawWidgetResult
            ?.trim()
            ?.takeIf {
                it.isNotEmpty() &&
                    it.length <= MAX_WIDGET_RESULT_LENGTH &&
                    !it.equals("Error", ignoreCase = true) &&
                    WIDGET_RESULT_REGEX.matches(it)
            }

        calculatorViewModel.importFromWidget(
            widgetExpression = validatedExpression,
            widgetResult = validatedResult
        )
    }

    companion object {
        private const val MAX_WIDGET_EXPRESSION_LENGTH = 64
        private const val MAX_WIDGET_RESULT_LENGTH = 40
        private val WIDGET_EXPRESSION_REGEX = Regex(
            """^(?:[0-9.,+\-−×*÷/%\s]|(?<=\d)[eE](?=[+\-−]?\d))+$"""
        )
        private val WIDGET_RESULT_REGEX = Regex(
            """^[+\-−]?\d+(?:[.,]\d+)?(?:[eE][+\-−]?\d+)?$"""
        )
    }
}

@Composable
fun GlassCalcAppRoot(
    viewModel: CalculatorViewModel = viewModel()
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
    val isLiveWallpaperActive = useSystemLiveWallpaper && effectiveApi >= Build.VERSION_CODES.S
    var wasLiveWallpaperApplied by remember { mutableStateOf(false) }

    // Sync Power Save Mode and wallpaper window flags whenever the app starts or resumes
    DisposableEffect(lifecycleOwner, viewModel, activity, isLiveWallpaperActive, initialWindowBackground) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPowerSaveMode()
                if (activity != null && (isLiveWallpaperActive || wasLiveWallpaperApplied)) {
                    applyWallpaperWindowState(
                        activity = activity,
                        showSystemWallpaper = isLiveWallpaperActive,
                        fallbackBackground = initialWindowBackground
                    )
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

            if (isSystemSelected) {
                // Systemsprache ist aktiv: manuelle Locales restlos auf System leeren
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
        } catch (e: Throwable) {
            Log.e("GlassCalc", "Fehler bei Sprach-Initialisierung", e)
        }
    }

    LaunchedEffect(activity, isLiveWallpaperActive, initialWindowBackground) {
        val targetActivity = activity ?: return@LaunchedEffect
        if (isLiveWallpaperActive) {
            wasLiveWallpaperApplied = true
            applyWallpaperWindowState(
                activity = targetActivity,
                showSystemWallpaper = true,
                fallbackBackground = initialWindowBackground
            )
        } else if (wasLiveWallpaperApplied) {
            wasLiveWallpaperApplied = false
            applyWallpaperWindowState(
                activity = targetActivity,
                showSystemWallpaper = false,
                fallbackBackground = initialWindowBackground
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { targetActivity.setTranslucent(false) }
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

private fun applyWallpaperWindowState(
    activity: Activity,
    showSystemWallpaper: Boolean,
    fallbackBackground: Drawable?
) {
    val targetWindow = activity.window ?: return
    // Never call Activity.setTranslucent(true): that keeps the previous app (e.g. TikTok)
    // visible behind this Activity instead of isolating the system wallpaper.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { activity.setTranslucent(false) }
    }
    if (showSystemWallpaper) {
        targetWindow.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        targetWindow.setFormat(PixelFormat.TRANSLUCENT)
        targetWindow.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
    } else {
        targetWindow.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        targetWindow.setFormat(PixelFormat.OPAQUE)
        targetWindow.setBackgroundDrawable(
            fallbackBackground ?: ColorDrawable(android.graphics.Color.BLACK)
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
