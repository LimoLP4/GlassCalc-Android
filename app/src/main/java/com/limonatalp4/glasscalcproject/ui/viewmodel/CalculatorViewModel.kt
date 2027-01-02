package com.limonatalp4.glasscalcproject.ui.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Resources
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import java.io.File
import java.util.UUID
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRatesUiState
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.data.repository.HistoryRepository
import com.limonatalp4.glasscalcproject.performance.HardwareDeviceSpecs
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.performance.PerformanceProfileState
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import com.limonatalp4.glasscalcproject.security.IntegrityCheckResult
import com.limonatalp4.glasscalcproject.security.ValidatedAssistantAction
import com.limonatalp4.glasscalcproject.ui.util.AppIconManager
import com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.ShortcutDestination
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperHelper
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperStatus
import com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers
import com.limonatalp4.glasscalcproject.domain.evaluator.EvaluationResult
import com.limonatalp4.glasscalcproject.domain.evaluator.ExpressionEvaluator
import com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog
import com.limonatalp4.glasscalcproject.domain.formulas.MathFormula
import com.limonatalp4.glasscalcproject.lifecycle.AppLifecycleObserver
import com.limonatalp4.glasscalcproject.widget.CurrencyWidget
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidget
import com.limonatalp4.glasscalcproject.widget.WidgetSyncHelper
import com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext
import com.limonatalp4.glasscalcproject.worker.CurrencySyncScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.round

@Immutable
data class CalculatorDisplayState(
    val expression: String = "",
    val cursorPosition: Int = 0,
    val result: String = "0",
    val errorMessage: String? = null,
    val justCalculated: Boolean = false
)

class CalculatorViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext ?: application
    private val preferences = GlassCalcPreferences(application)

    private val _integrityCheckResult = MutableStateFlow(
        IntegrityCheckResult(
            isValid = true,
            isTampered = false,
            actualSha256 = null,
            isDebugBuild = BuildConfig.DEBUG
        )
    )
    val integrityCheckResult: StateFlow<IntegrityCheckResult> = _integrityCheckResult.asStateFlow()

    private val _isIntegrityCompromised = MutableStateFlow(false)
    val isIntegrityCompromised: StateFlow<Boolean> = _isIntegrityCompromised.asStateFlow()

    fun dismissIntegrityWarning() {
        _isIntegrityCompromised.value = false
    }

    private val historyRepository = HistoryRepository(appContext, preferences)
    private val currencyRepository = CurrencyRepository(
        context = appContext,
        preferences = preferences,
        isIntegrityAllowed = { !_integrityCheckResult.value.isTampered }
    )
    private val evaluator = ExpressionEvaluator()

    private val _isPowerSaveMode = MutableStateFlow(readPowerSaveMode(appContext))
    val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    private var powerSaveReceiver: BroadcastReceiver? = null
    private var powerSaveObserver: ContentObserver? = null

    private val displayStateLock = Any()
    private val calcSyncMutex = Mutex()
    private val inputRevision = AtomicLong(0L)
    private val tempHistoryIdGenerator = AtomicLong(0L)
    private val equalsTokenGenerator = AtomicLong(0L)
    @Volatile
    private var activeEqualsToken = 0L
    private val backgroundImageTokenGenerator = AtomicLong(0L)
    @Volatile
    private var activeBackgroundImageToken = 0L
    private val fontImportTokenGenerator = AtomicLong(0L)
    @Volatile
    private var activeFontImportToken = 0L
    private val resetEpoch = AtomicLong(0L)
    private val settingsMutationChannel = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    @Volatile
    private var latestSimulatedApiEnabled: Boolean? = null
    @Volatile
    private var latestSimulatedApiLevel: Int? = null
    @Volatile
    private var pendingLanguageTag: String? = null

    private fun enqueueSettingsMutation(
        skipIfResetOccurred: Boolean = true,
        capturedResetEpoch: Long = resetEpoch.get(),
        block: suspend () -> Unit
    ) {
        settingsMutationChannel.trySend {
            if (skipIfResetOccurred && resetEpoch.get() != capturedResetEpoch) {
                return@trySend
            }
            block()
        }
    }

    private fun scheduleCurrencySyncWithCurrentState(
        fallbackSimEnabled: Boolean = simulatedApiEnabled.value,
        fallbackSimLevel: Int = simulatedApiLevel.value
    ) {
        CurrencySyncScheduler.schedule(
            context = appContext,
            enabled = _currencySyncEnabled.value,
            intervalHours = _currencySyncIntervalHours.value,
            isManualOverride = _performanceOverrideEnabled.value,
            manualTier = _performanceManualTier.value,
            simulatedApiEnabled = latestSimulatedApiEnabled ?: fallbackSimEnabled,
            simulatedApiLevel = latestSimulatedApiLevel ?: fallbackSimLevel
        )
    }

    private val _isCalculating = MutableStateFlow(false)
    val isCalculating: StateFlow<Boolean> = _isCalculating.asStateFlow()

    private val initialExpression: String = savedStateHandle.get<String>(STATE_KEY_EXPRESSION).orEmpty()
    private val initialResult: String = savedStateHandle.get<String>(STATE_KEY_RESULT) ?: "0"
    private val initialCursor: Int = (savedStateHandle.get<Int>(STATE_KEY_CURSOR) ?: initialExpression.length)
        .coerceIn(0, initialExpression.length)
    private val hasRestoredWarmStartState: Boolean =
        savedStateHandle.contains(STATE_KEY_EXPRESSION) || savedStateHandle.contains(STATE_KEY_RESULT)

    private val _displayState = MutableStateFlow(
        CalculatorDisplayState(
            expression = initialExpression,
            cursorPosition = initialCursor,
            result = initialResult,
            errorMessage = null
        )
    )
    val displayState: StateFlow<CalculatorDisplayState> = _displayState.asStateFlow()

    private val _expression = MutableStateFlow(initialExpression)
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _cursorPosition = MutableStateFlow(initialCursor)
    val cursorPosition: StateFlow<Int> = _cursorPosition.asStateFlow()

    private val _result = MutableStateFlow(initialResult)
    val result: StateFlow<String> = _result.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private fun updateDisplayState(
        bumpRevision: Boolean = true,
        transform: (CalculatorDisplayState) -> CalculatorDisplayState
    ): Pair<CalculatorDisplayState, Long> {
        return synchronized(displayStateLock) {
            val next = transform(_displayState.value)
            val rev = if (bumpRevision) inputRevision.incrementAndGet() else inputRevision.get()
            publishDisplayStateLocked(next)
            next to rev
        }
    }

    private fun publishDisplayStateLocked(next: CalculatorDisplayState) {
        val calculated = justCalculated
        val effectiveNext = if (next.justCalculated == calculated) next else next.copy(justCalculated = calculated)
        _displayState.value = effectiveNext
        if (_expression.value != effectiveNext.expression) {
            _expression.value = effectiveNext.expression
        }
        if (_cursorPosition.value != effectiveNext.cursorPosition) {
            _cursorPosition.value = effectiveNext.cursorPosition
        }
        if (_result.value != effectiveNext.result) {
            _result.value = effectiveNext.result
        }
        if (_errorMessage.value != effectiveNext.errorMessage) {
            _errorMessage.value = effectiveNext.errorMessage
        }
        val expr = effectiveNext.expression
        val cursor = effectiveNext.cursorPosition
        val res = effectiveNext.result
        val saveBlock = {
            savedStateHandle[STATE_KEY_EXPRESSION] = expr
            savedStateHandle[STATE_KEY_CURSOR] = cursor
            savedStateHandle[STATE_KEY_RESULT] = res
            savedStateHandle[STATE_KEY_JUST_CALCULATED] = calculated
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            saveBlock()
        } else {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                saveBlock()
            }
        }
    }

    fun setCursorPosition(position: Int) {
        updateDisplayState(bumpRevision = false) { current ->
            val clamped = if (current.expression.isEmpty()) 0 else position.coerceIn(0, current.expression.length)
            current.copy(cursorPosition = clamped)
        }
    }

    fun onDirectExpressionChange(newExpression: String, newCursorPosition: Int) {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            justCalculated = false
            val clampedCursor = if (newExpression.isEmpty()) 0 else newCursorPosition.coerceIn(0, newExpression.length)
            current.copy(
                expression = newExpression,
                cursorPosition = clampedCursor,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    private val _isScientificExpanded = MutableStateFlow(
        savedStateHandle.get<Boolean>(STATE_KEY_SCIENTIFIC_EXPANDED) ?: false
    )
    val isScientificExpanded: StateFlow<Boolean> = _isScientificExpanded.asStateFlow()

    private val _isGraphLocked = MutableStateFlow(
        savedStateHandle.get<Boolean>(STATE_KEY_GRAPH_LOCKED) ?: false
    )
    val isGraphLocked: StateFlow<Boolean> = _isGraphLocked.asStateFlow()

    fun setGraphLocked(locked: Boolean) {
        _isGraphLocked.value = locked
        savedStateHandle[STATE_KEY_GRAPH_LOCKED] = locked
    }

    fun importConvertedValue(value: String) {
        val cleaned = value.trim()
        if (cleaned.isEmpty()) return
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            justCalculated = false
            current.copy(
                expression = cleaned,
                cursorPosition = cleaned.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun importFromWidget(widgetExpression: String?, widgetResult: String? = null) {
        val cleanedExpr = widgetExpression?.trim().orEmpty()
        if (cleanedExpr.isEmpty()) return

        val cleanedResult = widgetResult?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("Error", ignoreCase = true) }
            ?: "0"

        previewJob?.cancel()
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState {
            justCalculated = false
            CalculatorDisplayState(
                expression = cleanedExpr,
                cursorPosition = cleanedExpr.length,
                result = cleanedResult,
                errorMessage = null
            )
        }
        val epochAtImport = resetEpoch.get()
        tryLivePreview(expr = snapshot.expression, targetRevision = rev, preserveNonOpResult = true)
        viewModelScope.launch(GlassCalcDispatchers.io) {
            calcSyncMutex.withLock {
                if (inputRevision.get() == rev && resetEpoch.get() == epochAtImport) {
                    preferences.saveCalculationState(snapshot.expression, snapshot.result)
                }
            }
        }
    }

    fun applyGraphPointToCalculator(x: Double, y: Double) {
        if (!x.isFinite() || !y.isFinite()) return
        val yFormatted = formatGraphCoordinate(y)
        val newExpr = yFormatted
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            justCalculated = false
            current.copy(
                expression = newExpr,
                cursorPosition = newExpr.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    private fun resolveActiveLocale(): Locale {
        val selectedTag = language.value.trim()
        if (selectedTag.isEmpty() || selectedTag.equals("SYSTEM", ignoreCase = true)) {
            val systemLocale = resolveDeviceSystemLocale()
            val systemLang = systemLocale.language.lowercase(Locale.ROOT)
                .substringBefore('-')
                .substringBefore('_')
            return if (systemLang in SUPPORTED_LANGUAGE_TAGS) systemLocale else Locale.ENGLISH
        }
        val effectiveTag = effectiveLanguage.value
        return if (effectiveTag == "de") Locale.GERMANY else Locale.forLanguageTag(effectiveTag)
    }

    private fun formatGraphCoordinate(value: Double): String {
        if (abs(value) < 1e-9) return "0"
        if (abs(value - round(value)) < 1e-7 && abs(value) < 1e12) {
            return round(value).toLong().toString().replace("-", "−")
        }
        val activeLocale = resolveActiveLocale()
        val formatter = if (activeLocale == Locale.GERMANY) {
            GRAPH_COORD_FORMAT.get()
                ?: DecimalFormat("#,##0.####", DecimalFormatSymbols(Locale.GERMANY)).apply {
                    isGroupingUsed = false
                }
        } else {
            DecimalFormat("#,##0.####", DecimalFormatSymbols(activeLocale)).apply {
                isGroupingUsed = false
            }
        }
        return formatter.format(value).replace("-", "−")
    }

    fun insertFormula(formulaExpression: String) {
        if (formulaExpression.isBlank()) return
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            val curr = current.expression
            val pos = current.cursorPosition.coerceIn(0, curr.length)
            val shouldInsertAtCursor = !justCalculated &&
                curr.isNotEmpty() &&
                pos > 0 &&
                curr[pos - 1] in "+-−*/×÷(;"

            val (updated, nextCursor) = if (shouldInsertAtCursor) {
                val inserted = curr.substring(0, pos) + formulaExpression + curr.substring(pos)
                inserted to (pos + formulaExpression.length)
            } else {
                formulaExpression to formulaExpression.length
            }

            justCalculated = false
            current.copy(
                expression = updated,
                cursorPosition = nextCursor,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    val formulas: List<MathFormula> = FormulaCatalog.FORMULAS

    @Volatile
    private var hasLocalAngleModeChange = false
    private val _angleMode = MutableStateFlow(AngleMode.DEG)
    val angleMode: StateFlow<AngleMode> = _angleMode.asStateFlow()

    val simulatedApiEnabled: StateFlow<Boolean> = preferences.simulatedApiEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val simulatedApiLevel: StateFlow<Int> = preferences.simulatedApiLevelFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 30)

    val hardwareSpecs: HardwareDeviceSpecs = PerformanceManager.readHardwareSpecs(appContext)
    val detectedHardwareTier: PerformanceTier = PerformanceManager.detectHardwareTierFromSpecs(hardwareSpecs)

    @Volatile
    private var hasLocalPerformanceChange = false
    private val _performanceOverrideEnabled = MutableStateFlow(false)
    private val _performanceManualTier = MutableStateFlow(detectedHardwareTier)

    val performanceProfile: StateFlow<PerformanceProfileState> = combine(
        _performanceOverrideEnabled,
        _performanceManualTier,
        simulatedApiEnabled,
        simulatedApiLevel
    ) { overrideEnabled, manualTier, simEnabled, simLevel ->
        val effectiveApi = if (simEnabled) simLevel else Build.VERSION.SDK_INT
        PerformanceManager.resolveProfile(
            hardwareTier = detectedHardwareTier,
            isManualOverride = overrideEnabled,
            manualTier = manualTier,
            effectiveApiLevel = effectiveApi
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        PerformanceManager.resolveProfile(
            hardwareTier = detectedHardwareTier,
            isManualOverride = false,
            manualTier = detectedHardwareTier,
            effectiveApiLevel = Build.VERSION.SDK_INT
        )
    )

    fun setPerformanceProfile(overrideEnabled: Boolean, manualTier: PerformanceTier) {
        hasLocalPerformanceChange = true
        _performanceOverrideEnabled.value = overrideEnabled
        _performanceManualTier.value = manualTier
        enqueueSettingsMutation {
            preferences.setPerformanceProfile(overrideEnabled, manualTier)
            scheduleCurrencySyncWithCurrentState()
            CurrencyWidget.requestUpdateAll(appContext, force = true)
        }
    }

    private val _systemLocaleRefreshTrigger = MutableStateFlow(0)
    private val _isLanguageLoaded = MutableStateFlow(false)
    val isLanguageLoaded: StateFlow<Boolean> = _isLanguageLoaded.asStateFlow()

    private val _isAppIconLoaded = MutableStateFlow(false)
    val isAppIconLoaded: StateFlow<Boolean> = _isAppIconLoaded.asStateFlow()

    private val _language = MutableStateFlow("SYSTEM")
    val language: StateFlow<String> = _language.asStateFlow()

    val effectiveLanguage: StateFlow<String> = combine(
        language,
        _systemLocaleRefreshTrigger
    ) { selectedLanguageTag, _ ->
        resolveEffectiveLanguageTag(selectedLanguageTag)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        resolveEffectiveLanguageTag("SYSTEM")
    )

    private fun localizedStringContext(): Context =
        createLocalizedWidgetContext(appContext, effectiveLanguage.value)

    fun setLanguage(languageTag: String) {
        val isSystem = languageTag.isBlank() || languageTag.equals("SYSTEM", ignoreCase = true)
        val normalizedTag = if (isSystem) "SYSTEM" else languageTag.trim().lowercase(Locale.ROOT)
        val resolvedTag = resolveEffectiveLanguageTag(normalizedTag)
        val capturedResetEpoch = resetEpoch.get()

        pendingLanguageTag = normalizedTag
        _language.value = normalizedTag
        _systemLocaleRefreshTrigger.value += 1

        enqueueSettingsMutation {
            try {
                preferences.setLanguage(normalizedTag)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
            }

            if (resetEpoch.get() != capturedResetEpoch) return@enqueueSettingsMutation

            withContext(Dispatchers.Main) {
                if (resetEpoch.get() != capturedResetEpoch) return@withContext
                try {
                    if (isSystem && isSystemLocaleSupported()) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                    } else {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(resolvedTag))
                    }
                } catch (e: Throwable) {
                    Log.e("GlassCalc", "Fehler beim Setzen von setApplicationLocales", e)
                }
            }
            if (resetEpoch.get() != capturedResetEpoch) return@enqueueSettingsMutation
            AppShortcutManager.updateDynamicShortcuts(
                context = appContext,
                activeIcon = currentAppIcon.value,
                languageTag = resolvedTag
            )
            GlassCalcWidget.requestUpdateAll(appContext)
            CurrencyWidget.requestUpdateAll(appContext)
        }
    }

    val currentTheme: StateFlow<AppTheme> = combine(
        preferences.themeFlow,
        simulatedApiEnabled,
        simulatedApiLevel
    ) { savedTheme, simEnabled, simLevel ->
        val effective = if (simEnabled) simLevel else Build.VERSION.SDK_INT
        
        // 1. Initial Preference (Saved or Intelligent Default)
        val pref = savedTheme ?: if (effective >= 31) AppTheme.MATERIAL_YOU else AppTheme.AUTOMATIC
        
        // 2. Real-time Fallback for UI sync
        if (pref == AppTheme.MATERIAL_YOU && effective < 31) {
            AppTheme.AUTOMATIC
        } else {
            pref
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppTheme.AUTOMATIC)

    private val _selectedAppIconOverride = MutableStateFlow<AppIconOption?>(null)
    @Volatile
    private var pendingAppIconToApply: AppIconOption? = null
    @Volatile
    private var lastAppliedAppIcon: AppIconOption? = null
    @Volatile
    private var hasLocalAccentChange = false
    @Volatile
    private var hasLocalRecentAccentChange = false
    @Volatile
    private var hasLocalBackgroundUriChange = false
    @Volatile
    private var hasLocalBackgroundScrimChange = false
    @Volatile
    private var hasLocalBorderGlowModeChange = false
    @Volatile
    private var hasLocalBorderGlowIntensityChange = false
    @Volatile
    private var hasLocalBorderGlowSpeedChange = false
    @Volatile
    private var hasLocalLiveWallpaperChange = false
    @Volatile
    private var hasLocalAutoWallpaperAccentChange = false
    @Volatile
    private var hasLocalDisplayFontChange = false
    @Volatile
    private var hasLocalCustomFontChange = false
    @Volatile
    private var hasLocalCopyOnEqualsChange = false
    @Volatile
    private var hasLocalCurrencySyncEnabledChange = false
    @Volatile
    private var hasLocalCurrencySyncIntervalChange = false

    private val _customAccentColor = MutableStateFlow<Int?>(null)
    val customAccentColor: StateFlow<Int?> = _customAccentColor.asStateFlow()

    private val _customBackgroundUri = MutableStateFlow<String?>(null)
    val customBackgroundUri: StateFlow<String?> = _customBackgroundUri.asStateFlow()

    internal var liveWallpaperStatusProvider: (Context, Int) -> SystemLiveWallpaperStatus =
        SystemLiveWallpaperHelper::detectStatus

    private val _liveWallpaperStatus = MutableStateFlow<SystemLiveWallpaperStatus>(
        SystemLiveWallpaperStatus.VerificationUnavailable
    )
    val liveWallpaperStatus: StateFlow<SystemLiveWallpaperStatus> = _liveWallpaperStatus.asStateFlow()

    private val _useSystemLiveWallpaper = MutableStateFlow(false)
    val useSystemLiveWallpaper: StateFlow<Boolean> = _useSystemLiveWallpaper.asStateFlow()

    private val _isLiveWallpaperLoaded = MutableStateFlow(false)
    val isLiveWallpaperLoaded: StateFlow<Boolean> = _isLiveWallpaperLoaded.asStateFlow()

    private val _suggestedBackgroundAccentColor = MutableStateFlow<Int?>(null)
    val suggestedBackgroundAccentColor: StateFlow<Int?> = _suggestedBackgroundAccentColor.asStateFlow()

    private val _backgroundDominantColor = MutableStateFlow<Int?>(null)
    val backgroundDominantColor: StateFlow<Int?> = _backgroundDominantColor.asStateFlow()

    private val _autoWallpaperAccentEnabled = MutableStateFlow(false)
    val autoWallpaperAccentEnabled: StateFlow<Boolean> = _autoWallpaperAccentEnabled.asStateFlow()

    private val _isBackgroundImageLoading = MutableStateFlow(false)
    val isBackgroundImageLoading: StateFlow<Boolean> = _isBackgroundImageLoading.asStateFlow()

    private val _pendingShortcutDestination = MutableStateFlow<ShortcutDestination?>(null)
    val pendingShortcutDestination: StateFlow<ShortcutDestination?> = _pendingShortcutDestination.asStateFlow()

    private val _backgroundScrimAlpha = MutableStateFlow(GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA)
    val backgroundScrimAlpha: StateFlow<Float> = _backgroundScrimAlpha.asStateFlow()

    private val _borderGlowMode = MutableStateFlow(BorderGlowMode.AURORA)
    val borderGlowMode: StateFlow<BorderGlowMode> = _borderGlowMode.asStateFlow()

    private val _borderGlowIntensity = MutableStateFlow(GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY)
    val borderGlowIntensity: StateFlow<Float> = _borderGlowIntensity.asStateFlow()

    private val _borderGlowSpeed = MutableStateFlow(GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED)
    val borderGlowSpeed: StateFlow<Float> = _borderGlowSpeed.asStateFlow()

    private val _recentAccentColors = MutableStateFlow<List<Int>>(emptyList())
    val recentAccentColors: StateFlow<List<Int>> = _recentAccentColors.asStateFlow()

    val currencyRatesState: StateFlow<CurrencyRatesUiState> = currencyRepository.ratesState

    private val _accentHexInput = MutableStateFlow("")
    val accentHexInput: StateFlow<String> = _accentHexInput.asStateFlow()

    private val _isAccentHexInvalid = MutableStateFlow(false)
    val isAccentHexInvalid: StateFlow<Boolean> = _isAccentHexInvalid.asStateFlow()

    val currentAppIcon: StateFlow<AppIconOption> = combine(
        preferences.appIconFlow,
        _selectedAppIconOverride,
        simulatedApiEnabled,
        simulatedApiLevel
    ) { savedIcon, overrideIcon, simEnabled, simLevel ->
        val activeSelection = overrideIcon ?: savedIcon
        val effective = minOf(Build.VERSION.SDK_INT, if (simEnabled) simLevel else Build.VERSION.SDK_INT)
        if (activeSelection.requiresMinApi > 0 && effective < activeSelection.requiresMinApi) {
            AppIconOption.CLASSIC
        } else {
            activeSelection
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppIconOption.CLASSIC)

    private val _history = MutableStateFlow<List<CalculationHistoryItem>>(emptyList())
    val history: StateFlow<List<CalculationHistoryItem>> = _history.asStateFlow()

    val hapticFeedbackEnabled: StateFlow<Boolean> = preferences.hapticFeedbackEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val hapticIntensity: StateFlow<Int> = preferences.hapticIntensityFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 5)

    val lifecycleStatus: StateFlow<String> = AppLifecycleObserver.lastLifecycleEvent

    private val _displayFont = MutableStateFlow(DisplayFont.SYSTEM_DEFAULT)
    val displayFont: StateFlow<DisplayFont> = _displayFont.asStateFlow()

    private val _customFontPath = MutableStateFlow<String?>(null)
    val customFontPath: StateFlow<String?> = _customFontPath.asStateFlow()

    private val _customFontName = MutableStateFlow<String?>(null)
    val customFontName: StateFlow<String?> = _customFontName.asStateFlow()

    private val _customFontFamily = MutableStateFlow<FontFamily?>(null)
    val customFontFamily: StateFlow<FontFamily?> = _customFontFamily.asStateFlow()

    private val _copyOnEqualsEnabled = MutableStateFlow(false)
    val copyOnEqualsEnabled: StateFlow<Boolean> = _copyOnEqualsEnabled.asStateFlow()

    private val _currencySyncEnabled = MutableStateFlow(true)
    val currencySyncEnabled: StateFlow<Boolean> = _currencySyncEnabled.asStateFlow()

    private val _currencySyncIntervalHours = MutableStateFlow(CurrencySyncScheduler.DEFAULT_INTERVAL_HOURS)
    val currencySyncIntervalHours: StateFlow<Int> = _currencySyncIntervalHours.asStateFlow()

    private val _copyOnEqualsEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val copyOnEqualsEvents: SharedFlow<String> = _copyOnEqualsEvents.asSharedFlow()

    private val _isAutoResultEnabled = preferences.autoResultEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val isAutoResultEnabled: StateFlow<Boolean> = _isAutoResultEnabled

    fun setDisplayFont(font: DisplayFont) {
        hasLocalDisplayFontChange = true
        if (font != DisplayFont.CUSTOM) {
            activeFontImportToken = fontImportTokenGenerator.incrementAndGet()
            fontImportJob?.cancel()
        }
        _displayFont.value = font
        enqueueSettingsMutation {
            preferences.setDisplayFont(font)
        }
    }

    fun setCopyOnEqualsEnabled(enabled: Boolean) {
        hasLocalCopyOnEqualsChange = true
        _copyOnEqualsEnabled.value = enabled
        enqueueSettingsMutation {
            preferences.setCopyOnEqualsEnabled(enabled)
        }
    }

    fun setCurrencySyncEnabled(enabled: Boolean) {
        hasLocalCurrencySyncEnabledChange = true
        _currencySyncEnabled.value = enabled
        enqueueSettingsMutation {
            preferences.setCurrencySyncEnabled(enabled)
            scheduleCurrencySyncWithCurrentState()
        }
    }

    fun setCurrencySyncIntervalHours(hours: Int) {
        val clamped = hours.coerceIn(
            CurrencySyncScheduler.MIN_INTERVAL_HOURS,
            CurrencySyncScheduler.MAX_INTERVAL_HOURS
        )
        if (clamped == _currencySyncIntervalHours.value) return
        hasLocalCurrencySyncIntervalChange = true
        _currencySyncIntervalHours.value = clamped
        enqueueSettingsMutation {
            preferences.setCurrencySyncIntervalHours(clamped)
            scheduleCurrencySyncWithCurrentState()
        }
    }

    fun setAutoResultEnabled(enabled: Boolean) {
        enqueueSettingsMutation {
            preferences.setAutoResultEnabled(enabled)
        }
        if (enabled) {
            val rev = inputRevision.get()
            val expr = _displayState.value.expression
            tryLivePreview(expr = expr, targetRevision = rev, forceReevaluate = true)
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        enqueueSettingsMutation {
            preferences.setHapticFeedbackEnabled(enabled)
        }
    }

    fun setHapticIntensity(intensity: Int) {
        val clamped = intensity.coerceIn(1, 10)
        HapticUtil.currentIntensityLevel = clamped
        enqueueSettingsMutation {
            preferences.setHapticIntensity(clamped)
        }
    }

    @Volatile
    private var justCalculated = savedStateHandle.get<Boolean>(STATE_KEY_JUST_CALCULATED) ?: false
    @Volatile
    private var isHistoryCleared = false
    private val historyClearEpoch = AtomicLong(0L)
    @Volatile
    private var historyClearJob: Job? = null
    private var previewJob: Job? = null
    private var equalsJob: Job? = null
    @Volatile
    private var hasStoppedOnce = false
    @Volatile
    private var stopInputRevision = 0L
    private var appStopSaveJob: Job? = null
    private var backgroundImageJob: Job? = null
    private var scrimPersistJob: Job? = null
    private var borderGlowIntensityPersistJob: Job? = null
    private var borderGlowSpeedPersistJob: Job? = null
    private var accentPersistJob: Job? = null
    private var angleModePersistJob: Job? = null

    private fun cancelPendingEquals() {
        activeEqualsToken = equalsTokenGenerator.incrementAndGet()
        equalsJob?.cancel()
        _isCalculating.value = false
    }

    init {
        // Process settings mutations strictly sequentially to prevent DataStore / WorkManager / resetApp races
        viewModelScope.launch(GlassCalcDispatchers.io) {
            for (mutation in settingsMutationChannel) {
                try {
                    mutation()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.e("GlassCalc", "Fehler beim Persistieren einer Einstellung", t)
                }
            }
        }

        // Verify APK signing certificate integrity off the main thread in release builds only
        if (!BuildConfig.DEBUG) {
            viewModelScope.launch(GlassCalcDispatchers.io) {
                val integrity = ApkIntegrityChecker.verifyAppSignature(appContext)
                _integrityCheckResult.value = integrity
                if (integrity.isTampered) {
                    _isIntegrityCompromised.value = true
                }
            }
        }

        // Load and observe saved language from DataStore
        viewModelScope.launch(GlassCalcDispatchers.io) {
            var previousEffectiveLang: String? = null
            preferences.languageFlow.collect { savedLang ->
                val normalized = if (savedLang.isBlank() || savedLang.equals("SYSTEM", ignoreCase = true)) {
                    "SYSTEM"
                } else {
                    savedLang
                }
                val resolved = resolveEffectiveLanguageTag(normalized)
                val pending = pendingLanguageTag
                if (pending == null || normalized == pending) {
                    pendingLanguageTag = null
                    _language.value = normalized
                    _isLanguageLoaded.value = true
                    if (previousEffectiveLang != null && previousEffectiveLang != resolved) {
                        AppShortcutManager.updateDynamicShortcuts(
                            context = appContext,
                            activeIcon = currentAppIcon.value,
                            languageTag = resolved
                        )
                    }
                    previousEffectiveLang = resolved
                } else {
                    _isLanguageLoaded.value = true
                }
            }
        }

        viewModelScope.launch(GlassCalcDispatchers.io) {
            var previousAutoResult: Boolean? = null
            preferences.autoResultEnabledFlow.collect { autoResult ->
                if (previousAutoResult == false && autoResult) {
                    val rev = inputRevision.get()
                    val expr = _displayState.value.expression
                    tryLivePreview(expr = expr, targetRevision = rev, forceReevaluate = true)
                }
                previousAutoResult = autoResult
            }
        }

        // Track when initial saved app icon preference has loaded
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                preferences.appIconFlow.first()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
            _isAppIconLoaded.value = true
        }

        val initialSavedStateRestored = CompletableDeferred<Unit>()

        // Load saved state once from DataStore crash-safe (skip if warm-start SavedStateHandle already restored it)
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                if (!hasRestoredWarmStartState) {
                    val (savedExpr, savedRes) = preferences.savedStateFlow.first()
                    if (savedExpr.isNotEmpty()) {
                        synchronized(displayStateLock) {
                            if (_displayState.value.expression.isEmpty() && inputRevision.get() == 0L) {
                                inputRevision.incrementAndGet()
                                publishDisplayStateLocked(
                                    CalculatorDisplayState(
                                        expression = savedExpr,
                                        cursorPosition = savedExpr.length,
                                        result = savedRes,
                                        errorMessage = null
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                initialSavedStateRestored.complete(Unit)
            }
        }

        // Synchronize widget-compatible expressions and AC/clear to Glance widget off the Main thread
        viewModelScope.launch(GlassCalcDispatchers.io) {
            initialSavedStateRestored.await()
            var lastSyncedExpr: String? = null
            var lastSyncedResult: String? = null
            var lastSyncedError: Boolean? = null
            var lastSyncedJustCalculated: Boolean? = null

            displayState.collect { state ->
                val syncSnapshot = synchronized(displayStateLock) {
                    if (_displayState.value != state) {
                        null
                    } else {
                        Triple(justCalculated, inputRevision.get(), resetEpoch.get())
                    }
                } ?: return@collect

                val (currentJustCalc, capturedRev, capturedEpoch) = syncSnapshot
                val expr = state.expression.trim()
                val res = state.result.trim()
                val hasError = state.errorMessage != null

                calcSyncMutex.withLock {
                    if (inputRevision.get() != capturedRev || resetEpoch.get() != capturedEpoch) {
                        return@withLock
                    }
                    if (expr.isEmpty()) {
                        // AC / Clear: reset widget cleanly to empty expression and "0"
                        if (lastSyncedExpr != "" || lastSyncedResult != "0" || lastSyncedError != false || lastSyncedJustCalculated != false) {
                            if (WidgetSyncHelper.syncAppToWidget(
                                    context = appContext,
                                    expression = "",
                                    result = "0",
                                    hasError = false,
                                    justCalculated = false
                                )
                            ) {
                                lastSyncedExpr = ""
                                lastSyncedResult = "0"
                                lastSyncedError = false
                                lastSyncedJustCalculated = false
                            }
                        }
                    } else if (WidgetSyncHelper.isWidgetCompatible(expr)) {
                        // Widget-compatible expression: sync to widget if changed
                        if (lastSyncedExpr != expr ||
                            lastSyncedResult != res ||
                            lastSyncedError != hasError ||
                            lastSyncedJustCalculated != currentJustCalc
                        ) {
                            if (WidgetSyncHelper.syncAppToWidget(
                                    context = appContext,
                                    expression = expr,
                                    result = res,
                                    hasError = hasError,
                                    justCalculated = currentJustCalc
                                )
                            ) {
                                lastSyncedExpr = expr
                                lastSyncedResult = res
                                lastSyncedError = hasError
                                lastSyncedJustCalculated = currentJustCalc
                            }
                        }
                    } else {
                        // Complex formula: do NOT overwrite the widget!
                        // Widget retains its existing expression/result.
                    }
                }
            }
        }

        // Migrate legacy DataStore history once into Room, then observe Room as single source of truth
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                historyRepository.migrateLegacyHistoryIfNeeded()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
            historyRepository.historyFlow
                .catch { t ->
                    Log.e("GlassCalc", "Fehler beim Beobachten des Verlaufs", t)
                }
                .collect { stored ->
                    if (!isHistoryCleared || stored.isNotEmpty()) {
                        if (stored.isNotEmpty()) {
                            isHistoryCleared = false
                        }
                        val merged = synchronized(displayStateLock) {
                            val pendingOptimistic = _history.value.filter { opt ->
                                opt.id < 0 && stored.none {
                                    it.expression.trim() == opt.expression.trim() && it.result.trim() == opt.result.trim()
                                }
                            }
                            if (pendingOptimistic.isEmpty()) stored else (pendingOptimistic + stored).take(20)
                        }
                        _history.value = merged
                    }
                }
        }

        // Register with ProcessLifecycleObserver
        AppLifecycleObserver.initialize(
            owner = this,
            onStop = { onAppStop() },
            onStart = { onAppStart() }
        )

        // Register reactive Power Save Mode listeners (BroadcastReceiver + low_power ContentObserver)
        refreshPowerSaveMode()
        registerPowerSaveListeners()

        // Keep HapticUtil intensity synced with persisted preference
        viewModelScope.launch(GlassCalcDispatchers.io) {
            preferences.hapticIntensityFlow.collect { intensity ->
                HapticUtil.currentIntensityLevel = intensity
            }
        }

        // Load saved custom accent color from DataStore without overwriting immediate user selections
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedColor = preferences.customAccentColorFlow.first()
                if (!hasLocalAccentChange) {
                    if (savedColor != null) {
                        _accentHexInput.value = formatAccentHex(savedColor)
                    }
                    _isAccentHexInvalid.value = false
                    _customAccentColor.value = savedColor
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }

        // Load saved angle mode from DataStore without overwriting immediate toggles or reset
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedAngleMode = preferences.angleModeFlow.first()
                if (!hasLocalAngleModeChange) {
                    _angleMode.value = savedAngleMode
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }

        // Load saved recent accent colors from DataStore without overwriting immediate updates
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedRecent = preferences.recentAccentColorsFlow.first()
                if (!hasLocalRecentAccentChange && _recentAccentColors.value.isEmpty() && savedRecent.isNotEmpty()) {
                    _recentAccentColors.value = savedRecent
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }

        // Load saved custom background image URI, dominant color, auto-accent flag, and scrim opacity from DataStore
        viewModelScope.launch(GlassCalcDispatchers.io) {
            val initResetEpoch = resetEpoch.get()
            try {
                val savedBgUri = preferences.customBackgroundUriFlow.first()
                if (!hasLocalBackgroundUriChange) {
                    if (!savedBgUri.isNullOrBlank()) {
                        val parsedUri = Uri.parse(savedBgUri)
                        val isMissingLocalFile = parsedUri.scheme == "file" &&
                            parsedUri.path?.let { !File(it).exists() } == true
                        if (isMissingLocalFile) {
                            _customBackgroundUri.value = null
                            _backgroundDominantColor.value = null
                            enqueueSettingsMutation(capturedResetEpoch = initResetEpoch) {
                                if (!hasLocalBackgroundUriChange) {
                                    preferences.setCustomBackgroundUri(null)
                                }
                            }
                        } else {
                            _customBackgroundUri.value = savedBgUri
                            val extracted = extractDominantColorFromUri(parsedUri)
                            if (!hasLocalBackgroundUriChange && _customBackgroundUri.value == savedBgUri) {
                                _backgroundDominantColor.value = extracted
                            }
                        }
                    } else {
                        _customBackgroundUri.value = null
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedAutoAccent = preferences.autoWallpaperAccentEnabledFlow.first()
                if (!hasLocalAutoWallpaperAccentChange) {
                    _autoWallpaperAccentEnabled.value = savedAutoAccent
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedScrim = preferences.backgroundScrimAlphaFlow.first()
                if (!hasLocalBackgroundScrimChange) {
                    _backgroundScrimAlpha.value = savedScrim
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedGlowMode = preferences.borderGlowModeFlow.first()
                if (!hasLocalBorderGlowModeChange) {
                    _borderGlowMode.value = savedGlowMode
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedGlowIntensity = preferences.borderGlowIntensityFlow.first()
                if (!hasLocalBorderGlowIntensityChange) {
                    _borderGlowIntensity.value = savedGlowIntensity
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedGlowSpeed = preferences.borderGlowSpeedFlow.first()
                if (!hasLocalBorderGlowSpeedChange) {
                    _borderGlowSpeed.value = savedGlowSpeed
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val initialApi = try {
                    val simEnabled = preferences.simulatedApiEnabledFlow.first()
                    val simLevel = preferences.simulatedApiLevelFlow.first()
                    if (simEnabled) simLevel else Build.VERSION.SDK_INT
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    Build.VERSION.SDK_INT
                }
                _liveWallpaperStatus.value = runCatching {
                    liveWallpaperStatusProvider(appContext, initialApi)
                }.getOrDefault(SystemLiveWallpaperStatus.VerificationUnavailable)
                try {
                    val savedLiveWallpaper = preferences.useSystemLiveWallpaperFlow.first()
                    if (!hasLocalLiveWallpaperChange) {
                        _useSystemLiveWallpaper.value = savedLiveWallpaper
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            } finally {
                _isLiveWallpaperLoaded.value = true
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            val initResetEpoch = resetEpoch.get()
            try {
                var effectiveDisplayFont = preferences.displayFontFlow.first()
                val savedCustomPath = preferences.customFontPathFlow.first()
                val savedCustomName = preferences.customFontNameFlow.first()
                if (!hasLocalCustomFontChange && !savedCustomPath.isNullOrBlank()) {
                    val fontFile = File(savedCustomPath)
                    val loaded = loadFontFamilyFromFile(fontFile)
                    if (!hasLocalCustomFontChange) {
                        if (loaded != null) {
                            _customFontPath.value = savedCustomPath
                            _customFontName.value = savedCustomName ?: fontFile.nameWithoutExtension
                            _customFontFamily.value = loaded
                        } else {
                            enqueueSettingsMutation(capturedResetEpoch = initResetEpoch) {
                                if (!hasLocalCustomFontChange) {
                                    preferences.setCustomFont(null, null)
                                }
                            }
                            if (effectiveDisplayFont == DisplayFont.CUSTOM) {
                                effectiveDisplayFont = DisplayFont.SYSTEM_DEFAULT
                                enqueueSettingsMutation(capturedResetEpoch = initResetEpoch) {
                                    if (!hasLocalCustomFontChange && !hasLocalDisplayFontChange) {
                                        preferences.setDisplayFont(DisplayFont.SYSTEM_DEFAULT)
                                    }
                                }
                            }
                        }
                    }
                } else if (!hasLocalCustomFontChange && effectiveDisplayFont == DisplayFont.CUSTOM) {
                    effectiveDisplayFont = DisplayFont.SYSTEM_DEFAULT
                    enqueueSettingsMutation(capturedResetEpoch = initResetEpoch) {
                        if (!hasLocalCustomFontChange && !hasLocalDisplayFontChange) {
                            preferences.setDisplayFont(DisplayFont.SYSTEM_DEFAULT)
                        }
                    }
                }
                if (!hasLocalDisplayFontChange) {
                    _displayFont.value = effectiveDisplayFont
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedCopyOnEquals = preferences.copyOnEqualsEnabledFlow.first()
                if (!hasLocalCopyOnEqualsChange) {
                    _copyOnEqualsEnabled.value = savedCopyOnEquals
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val savedOverride = preferences.performanceOverrideEnabledFlow.first()
                val savedTier = preferences.performanceManualTierFlow.first()
                if (!hasLocalPerformanceChange) {
                    _performanceOverrideEnabled.value = savedOverride
                    _performanceManualTier.value = savedTier ?: detectedHardwareTier
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
            try {
                val savedSyncEnabled = preferences.currencySyncEnabledFlow.first()
                val savedSyncInterval = preferences.currencySyncIntervalHoursFlow.first()
                val simEnabled = try {
                    preferences.simulatedApiEnabledFlow.first()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    false
                }
                val simLevel = try {
                    preferences.simulatedApiLevelFlow.first()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    Build.VERSION.SDK_INT
                }
                if (!hasLocalCurrencySyncEnabledChange) {
                    _currencySyncEnabled.value = savedSyncEnabled
                }
                if (!hasLocalCurrencySyncIntervalChange) {
                    _currencySyncIntervalHours.value = savedSyncInterval
                }
                enqueueSettingsMutation {
                    scheduleCurrencySyncWithCurrentState(
                        fallbackSimEnabled = simEnabled,
                        fallbackSimLevel = simLevel
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }

        // Automatically queue launcher alias fallback when Material You icon becomes unsupported (API < 33)
        viewModelScope.launch {
            var lastSyncedAppIcon: AppIconOption? = null
            combine(
                preferences.appIconFlow,
                _selectedAppIconOverride,
                simulatedApiEnabled,
                simulatedApiLevel
            ) { savedIcon, overrideIcon, simEnabled, simLevel ->
                val activeSelection = overrideIcon ?: savedIcon
                val effective = minOf(Build.VERSION.SDK_INT, if (simEnabled) simLevel else Build.VERSION.SDK_INT)
                val unsupported = activeSelection.requiresMinApi > 0 && effective < activeSelection.requiresMinApi
                val resolved = if (unsupported) AppIconOption.CLASSIC else activeSelection
                resolved to unsupported
            }.collect { (resolved, unsupportedFallback) ->
                if (unsupportedFallback || (lastSyncedAppIcon != null && lastSyncedAppIcon != resolved)) {
                    pendingAppIconToApply = resolved
                }
                lastSyncedAppIcon = resolved
            }
        }
    }

    fun refreshPowerSaveMode() {
        val latest = readPowerSaveMode(appContext)
        if (_isPowerSaveMode.value != latest) {
            _isPowerSaveMode.value = latest
            GlassCalcWidget.requestUpdateAll(appContext)
            CurrencyWidget.requestUpdateAll(appContext)
        }
    }

    fun refreshSystemLiveWallpaperStatus(effectiveApiOverride: Int? = null): SystemLiveWallpaperStatus {
        val effectiveApi = effectiveApiOverride ?: getEffectiveApiLevel()
        val latest = runCatching {
            liveWallpaperStatusProvider(appContext, effectiveApi)
        }.getOrDefault(SystemLiveWallpaperStatus.VerificationUnavailable)
        _liveWallpaperStatus.value = latest
        return latest
    }

    private fun registerPowerSaveListeners() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    refreshPowerSaveMode()
                }
            }
        }
        val receiverRegistered = runCatching {
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.isSuccess
        if (receiverRegistered) {
            powerSaveReceiver = receiver
        }

        val lowPowerUri = runCatching { Settings.Global.getUriFor("low_power") }.getOrNull()
        if (lowPowerUri != null) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    refreshPowerSaveMode()
                }
            }
            val observerRegistered = runCatching {
                appContext.contentResolver.registerContentObserver(lowPowerUri, false, observer)
            }.isSuccess
            if (observerRegistered) {
                powerSaveObserver = observer
            }
        }
    }

    private fun readPowerSaveMode(context: Context): Boolean {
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

    override fun onCleared() {
        AppLifecycleObserver.clearCallbacks(this)
        flushPendingAppIconChange()
        accentPersistJob?.cancel()
        powerSaveReceiver?.let { receiver ->
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: Throwable) {
            }
            powerSaveReceiver = null
        }
        powerSaveObserver?.let { observer ->
            try {
                appContext.contentResolver.unregisterContentObserver(observer)
            } catch (_: Throwable) {
            }
            powerSaveObserver = null
        }
        super.onCleared()
    }

    fun onAppStop() {
        // Save current calculation state crash-safely on ON_STOP
        val (snapshot, revAtStop, epochAtStop) = synchronized(displayStateLock) {
            Triple(_displayState.value, inputRevision.get(), resetEpoch.get())
        }
        stopInputRevision = revAtStop
        hasStoppedOnce = true
        appStopSaveJob?.cancel()
        appStopSaveJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            calcSyncMutex.withLock {
                if (inputRevision.get() == revAtStop && resetEpoch.get() == epochAtStop) {
                    preferences.saveCalculationState(snapshot.expression, snapshot.result)
                }
            }
        }
        // Launcher-<activity-alias> erst im Hintergrund umschalten, damit die laufende Activity nicht zerstört wird
        flushPendingAppIconChange()
    }

    private fun flushPendingAppIconChange() {
        val currentResolved = currentAppIcon.value
        val iconToApply = pendingAppIconToApply
            ?: currentResolved.takeIf { lastAppliedAppIcon != null && lastAppliedAppIcon != it }
            ?: return
        pendingAppIconToApply = null
        lastAppliedAppIcon = iconToApply
        AppIconManager.applyAppIconAsync(
            context = appContext,
            selectedIcon = iconToApply,
            languageTag = effectiveLanguage.value
        )
    }

    fun onAppStart() {
        // Re-check device locale and power save mode in case system settings changed while in background
        _systemLocaleRefreshTrigger.value += 1
        refreshPowerSaveMode()
        if (!hasStoppedOnce) {
            return
        }
        val expectedRevision = stopInputRevision
        if (inputRevision.get() != expectedRevision) {
            return
        }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                appStopSaveJob?.join()
                val (rawSavedExpr, savedRes) = calcSyncMutex.withLock {
                    preferences.savedStateFlow.first()
                }
                val savedExpr = rawSavedExpr.trim()
                if (!WidgetSyncHelper.isWidgetCompatible(savedExpr)) return@launch

                var shouldSyncClearedToWidget = false
                var restoredFromWidget = false
                var restoredExpr = ""
                var restoredResult = "0"
                var restoredRev = 0L
                var clearedRev = 0L
                var clearedEpoch = 0L

                synchronized(displayStateLock) {
                    if (inputRevision.get() != expectedRevision) return@launch
                    val currentExpr = _displayState.value.expression.trim()
                    val canOverwriteCurrent = currentExpr.isEmpty() || WidgetSyncHelper.isWidgetCompatible(currentExpr)
                    if (!canOverwriteCurrent || savedExpr == currentExpr) return@launch

                    if (savedExpr.isEmpty() && currentExpr.isNotEmpty()) {
                        previewJob?.cancel()
                        cancelPendingEquals()
                        justCalculated = false
                        clearedRev = inputRevision.incrementAndGet()
                        clearedEpoch = resetEpoch.get()
                        publishDisplayStateLocked(
                            CalculatorDisplayState(
                                expression = "",
                                cursorPosition = 0,
                                result = "0",
                                errorMessage = null
                            )
                        )
                        shouldSyncClearedToWidget = true
                    } else if (savedExpr.isNotEmpty()) {
                        val cleanedResult = savedRes.trim()
                            .takeIf { it.isNotEmpty() && !it.equals("Error", ignoreCase = true) }
                            ?: "0"
                        previewJob?.cancel()
                        cancelPendingEquals()
                        justCalculated = false
                        restoredRev = inputRevision.incrementAndGet()
                        restoredExpr = savedExpr
                        restoredResult = cleanedResult
                        publishDisplayStateLocked(
                            CalculatorDisplayState(
                                expression = savedExpr,
                                cursorPosition = savedExpr.length,
                                result = cleanedResult,
                                errorMessage = null
                            )
                        )
                        restoredFromWidget = true
                    }
                }

                if (shouldSyncClearedToWidget) {
                    calcSyncMutex.withLock {
                        if (inputRevision.get() == clearedRev && resetEpoch.get() == clearedEpoch) {
                            WidgetSyncHelper.syncAppToWidget(
                                context = appContext,
                                expression = "",
                                result = "0",
                                hasError = false,
                                justCalculated = false
                            )
                        }
                    }
                } else if (restoredFromWidget) {
                    tryLivePreview(
                        expr = restoredExpr,
                        targetRevision = restoredRev,
                        preserveNonOpResult = true
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    fun simulateBackgroundSave() {
        AppLifecycleObserver.simulateBackground()
        onAppStop()
    }

    fun simulateResume() {
        AppLifecycleObserver.simulateForeground()
    }

    fun testCrashProtection() {
        if (!BuildConfig.DEBUG) return
        // Save state immediately first so the test succeeds on restart
        val snapshot = synchronized(displayStateLock) { _displayState.value }
        viewModelScope.launch(GlassCalcDispatchers.io) {
            preferences.saveCalculationState(snapshot.expression, snapshot.result)
            throw RuntimeException("Künstlicher Test-Absturz zur Überprüfung des Zustandserhalts!")
        }
    }

    private fun getValidChainingResultLocked(current: CalculatorDisplayState): String? {
        val res = current.result
        if (res.isNotEmpty() && current.errorMessage == null && res != "Error") {
            return res
        }
        return null
    }

    fun onCharacterInput(char: String) {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            var curr = current.expression
            var pos = current.cursorPosition.coerceIn(0, curr.length)

            if (justCalculated) {
                val chainingRes = getValidChainingResultLocked(current)
                if (chainingRes != null && (isOperator(char) || char == "²" || char == "³" || char == "^" || char == "!" || char == "%")) {
                    curr = chainingRes
                    pos = curr.length
                } else {
                    curr = ""
                    pos = 0
                }
            }
            justCalculated = false

            val updated = curr.substring(0, pos) + char + curr.substring(pos)
            current.copy(
                expression = updated,
                cursorPosition = pos + char.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onScientificFunction(fnName: String) {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            var curr = current.expression
            var pos = current.cursorPosition.coerceIn(0, curr.length)

            if (justCalculated) {
                val chainingRes = getValidChainingResultLocked(current)
                if (chainingRes != null) {
                    val expr = "$fnName($chainingRes)"
                    justCalculated = false
                    return@updateDisplayState current.copy(
                        expression = expr,
                        cursorPosition = expr.length,
                        errorMessage = null
                    )
                } else {
                    curr = ""
                    pos = 0
                }
            }
            justCalculated = false

            val insertStr = "$fnName("
            val updated = curr.substring(0, pos) + insertStr + curr.substring(pos)
            current.copy(
                expression = updated,
                cursorPosition = pos + insertStr.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onConstant(constant: String) {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            var curr = current.expression
            var pos = current.cursorPosition.coerceIn(0, curr.length)

            if (justCalculated) {
                curr = ""
                pos = 0
            }
            justCalculated = false

            val prevChar = if (pos > 0) curr[pos - 1] else null
            val nextChar = if (pos < curr.length) curr[pos] else null
            val isNumericConstant = constant.firstOrNull()?.isDigit() == true
            val prefix = when {
                prevChar == ',' || prevChar == '.' -> "0×"
                isNumericConstant && prevChar != null && (
                    prevChar.isDigit() ||
                        prevChar == ')' ||
                        prevChar == '%' ||
                        prevChar == '!' ||
                        prevChar == '²' ||
                        prevChar == '³' ||
                        prevChar == 'π' ||
                        prevChar == 'x' ||
                        (prevChar == 'e' && (pos < 2 || !curr[pos - 2].isDigit()))
                    ) -> "×"
                else -> ""
            }
            val suffix = if (
                isNumericConstant &&
                nextChar != null &&
                (nextChar.isDigit() || nextChar == ',' || nextChar == '.')
            ) {
                "×"
            } else {
                ""
            }
            val inserted = "$prefix$constant$suffix"
            val updated = curr.substring(0, pos) + inserted + curr.substring(pos)
            current.copy(
                expression = updated,
                cursorPosition = pos + inserted.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onPower(exponent: String) {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            var curr = current.expression
            var pos = current.cursorPosition.coerceIn(0, curr.length)

            if (justCalculated) {
                val chainingRes = getValidChainingResultLocked(current)
                if (chainingRes != null) {
                    curr = chainingRes
                    pos = curr.length
                } else {
                    curr = ""
                    pos = 0
                }
            }
            justCalculated = false

            val insertStr = when (exponent) {
                "2" -> "^2"
                "3" -> "^3"
                else -> "^"
            }
            val updated = curr.substring(0, pos) + insertStr + curr.substring(pos)
            current.copy(
                expression = updated,
                cursorPosition = pos + insertStr.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onFractionSlash() {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            var curr = current.expression
            var pos = current.cursorPosition.coerceIn(0, curr.length)

            if (justCalculated) {
                val chainingRes = getValidChainingResultLocked(current)
                if (chainingRes != null) {
                    curr = chainingRes
                    pos = curr.length
                } else {
                    curr = ""
                    pos = 0
                }
            }
            justCalculated = false

            val updated = curr.substring(0, pos) + "/" + curr.substring(pos)
            current.copy(
                expression = updated,
                cursorPosition = pos + 1,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onNthRoot() {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            var curr = current.expression
            var pos = current.cursorPosition.coerceIn(0, curr.length)

            if (justCalculated) {
                val chainingRes = getValidChainingResultLocked(current)
                if (chainingRes != null) {
                    curr = chainingRes
                    pos = curr.length
                } else {
                    curr = ""
                    pos = 0
                }
            }
            justCalculated = false

            val insertStr = "ⁿ√("
            val updated = curr.substring(0, pos) + insertStr + curr.substring(pos)
            current.copy(
                expression = updated,
                cursorPosition = pos + insertStr.length,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    private fun hasTopLevelAddSub(expr: String): Boolean {
        var depth = 0
        for (i in expr.indices) {
            when (val ch = expr[i]) {
                '(' -> depth++
                ')' -> if (depth > 0) depth--
                '+', '-', '−' -> if (depth == 0 && i > 0) {
                    val prev = expr[i - 1]
                    if (prev !in setOf('(', '+', '-', '−', '×', '÷', '*', '/', '⁄', '^', ';', 'e', 'E')) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun isWrappedNegativeGroup(expr: String): Boolean {
        if ((!expr.startsWith("−(") && !expr.startsWith("-(")) || !expr.endsWith(")")) return false
        var depth = 0
        for (i in 1 until expr.length) {
            when (expr[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return i == expr.length - 1
                }
            }
        }
        return false
    }

    fun onToggleSign() {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            val wasJustCalculated = justCalculated
            justCalculated = false

            val chainingRes = if (wasJustCalculated) getValidChainingResultLocked(current) else null
            if (chainingRes != null) {
                val normalized = if (chainingRes.startsWith("-")) "−" + chainingRes.drop(1) else chainingRes
                val nextExpr = when {
                    normalized == "0" -> "−"
                    normalized.startsWith("−") -> normalized.drop(1)
                    else -> "−$normalized"
                }
                return@updateDisplayState current.copy(
                    expression = nextExpr,
                    cursorPosition = nextExpr.length,
                    errorMessage = null
                )
            }

            val curr = if (wasJustCalculated) "" else current.expression
            val pos = if (wasJustCalculated) 0 else current.cursorPosition.coerceIn(0, curr.length)

            val (nextExpr, nextPos) = when {
                curr.isEmpty() -> "−" to 1
                isWrappedNegativeGroup(curr) -> {
                    val unwrapped = curr.substring(2, curr.length - 1)
                    val targetPos = if (pos == curr.length) unwrapped.length else (pos - 2).coerceIn(0, unwrapped.length)
                    unwrapped to targetPos
                }
                hasTopLevelAddSub(curr) -> {
                    val wrapped = "−($curr)"
                    val targetPos = if (pos == curr.length) wrapped.length else (pos + 2).coerceIn(0, wrapped.length)
                    wrapped to targetPos
                }
                curr.startsWith("−") || curr.startsWith("-") -> {
                    curr.substring(1) to (pos - 1).coerceAtLeast(0)
                }
                else -> {
                    "−$curr" to (pos + 1)
                }
            }
            current.copy(
                expression = nextExpr,
                cursorPosition = nextPos,
                errorMessage = null
            )
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onDelete() {
        cancelPendingEquals()
        val (snapshot, rev) = updateDisplayState { current ->
            justCalculated = false
            val curr = current.expression
            val pos = current.cursorPosition.coerceIn(0, curr.length)

            if (curr.isNotEmpty() && pos > 0) {
                val textBeforeCursor = curr.substring(0, pos)
                val textAfterCursor = curr.substring(pos)

                val funcs = listOf(
                    "arcsin(", "arccos(", "arctan(",
                    "asinh(", "acosh(", "atanh(",
                    "asin(", "acos(", "atan(",
                    "sinh(", "cosh(", "tanh(",
                    "log10(", "log2(", "cbrt(", "floor(", "ceil(", "round(", "exp(",
                    "d/dx(", "der(", "int(", "∫(", "abs(", " mod ", "mod(", "sqrt(", "log(", "ln(",
                    "sin(", "cos(", "tan(", "³√(", "ⁿ√(", "√("
                )
                var deletedLen = 1
                for (f in funcs) {
                    if (textBeforeCursor.endsWith(f)) {
                        deletedLen = f.length
                        break
                    }
                }

                val newTextBefore = textBeforeCursor.dropLast(deletedLen)
                current.copy(
                    expression = newTextBefore + textAfterCursor,
                    cursorPosition = pos - deletedLen,
                    errorMessage = null
                )
            } else {
                current.copy(errorMessage = null)
            }
        }
        tryLivePreview(expr = snapshot.expression, targetRevision = rev)
    }

    fun onClearAll() {
        previewJob?.cancel()
        cancelPendingEquals()
        val (_, revAtClear) = updateDisplayState {
            justCalculated = false
            CalculatorDisplayState(
                expression = "",
                cursorPosition = 0,
                result = "0",
                errorMessage = null
            )
        }
        val epochAtClear = resetEpoch.get()
        viewModelScope.launch(GlassCalcDispatchers.io) {
            calcSyncMutex.withLock {
                if (inputRevision.get() == revAtClear && resetEpoch.get() == epochAtClear) {
                    preferences.saveCalculationState("", "0")
                    WidgetSyncHelper.syncAppToWidget(
                        context = appContext,
                        expression = "",
                        result = "0",
                        hasError = false,
                        justCalculated = false
                    )
                }
            }
        }
    }

    fun onEquals() {
        val (expr, targetRev) = synchronized(displayStateLock) {
            _displayState.value.expression.trim() to inputRevision.get()
        }
        if (expr.isEmpty()) return
        val mode = angleMode.value

        previewJob?.cancel()
        cancelPendingEquals()
        val myToken = equalsTokenGenerator.incrementAndGet()
        activeEqualsToken = myToken
        equalsJob = viewModelScope.launch(GlassCalcDispatchers.mathCompute) {
            val indicatorJob = launch(Dispatchers.Main.immediate) {
                delay(120L)
                if (activeEqualsToken == myToken && isActive) {
                    _isCalculating.value = true
                }
            }
            try {
                val eval = evaluator.evaluateCancellable(expr, mode)
                if (!isActive || activeEqualsToken != myToken) return@launch

                when (eval) {
                    is EvaluationResult.Success -> {
                        val formatted = eval.formatted
                        var committed = false
                        var unchangedDisplayState = false
                        var clearEpochAtCommit = 0L
                        var globalClearEpochAtCommit = 0L
                        var resetEpochAtCommit = 0L
                        synchronized(displayStateLock) {
                            if (inputRevision.get() == targetRev && _displayState.value.expression.trim() == expr) {
                                justCalculated = true
                                val currentList = _history.value
                                val isDuplicateLatest = currentList.firstOrNull()?.let {
                                    it.expression.trim() == expr && it.result.trim() == formatted
                                } ?: false
                                if (!isDuplicateLatest) {
                                    val historyItem = CalculationHistoryItem(
                                        id = -tempHistoryIdGenerator.incrementAndGet(),
                                        expression = expr,
                                        result = formatted
                                    )
                                    isHistoryCleared = false
                                    _history.value = (listOf(historyItem) + currentList).take(20)
                                }
                                val prevState = _displayState.value
                                val nextState = prevState.copy(
                                    result = formatted,
                                    errorMessage = null,
                                    cursorPosition = prevState.expression.length
                                )
                                unchangedDisplayState = (prevState == nextState)
                                publishDisplayStateLocked(nextState)
                                committed = true
                            }
                            clearEpochAtCommit = historyClearEpoch.get()
                            globalClearEpochAtCommit = HistoryRepository.currentClearEpoch()
                            resetEpochAtCommit = resetEpoch.get()
                        }
                        if (!committed) return@launch

                        if (_copyOnEqualsEnabled.value) {
                            _copyOnEqualsEvents.tryEmit(formatted)
                        }

                        withContext(NonCancellable + GlassCalcDispatchers.io) {
                            historyClearJob?.join()
                            if (historyClearEpoch.get() == clearEpochAtCommit && resetEpoch.get() == resetEpochAtCommit) {
                                try {
                                    historyRepository.addEntry(
                                        expression = expr,
                                        result = formatted,
                                        timestamp = System.currentTimeMillis(),
                                        expectedClearEpoch = globalClearEpochAtCommit
                                    )
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (t: Throwable) {
                                    Log.e("GlassCalc", "Fehler beim Speichern des Verlaufseintrags", t)
                                }
                            }
                            calcSyncMutex.withLock {
                                if (inputRevision.get() == targetRev && resetEpoch.get() == resetEpochAtCommit) {
                                    preferences.saveCalculationState(expr, formatted)
                                    if (unchangedDisplayState && WidgetSyncHelper.isWidgetCompatible(expr)) {
                                        WidgetSyncHelper.syncAppToWidget(
                                            context = appContext,
                                            expression = expr,
                                            result = formatted,
                                            hasError = false,
                                            justCalculated = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is EvaluationResult.Error -> {
                        val msg = localizedStringContext().getString(eval.messageResId)
                        synchronized(displayStateLock) {
                            if (inputRevision.get() == targetRev && _displayState.value.expression.trim() == expr) {
                                publishDisplayStateLocked(
                                    _displayState.value.copy(
                                        result = "Error",
                                        errorMessage = msg
                                    )
                                )
                            }
                        }
                    }
                }
            } finally {
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    indicatorJob.cancel()
                    if (activeEqualsToken == myToken) {
                        _isCalculating.value = false
                    }
                }
            }
        }
    }

    private fun tryLivePreview(
        expr: String = _displayState.value.expression,
        targetRevision: Long = inputRevision.get(),
        overrideAngleMode: AngleMode = angleMode.value,
        forceReevaluate: Boolean = false,
        preserveNonOpResult: Boolean = false
    ) {
        previewJob?.cancel()
        val trimmedExpr = expr.trim()
        if (trimmedExpr.isEmpty()) {
            synchronized(displayStateLock) {
                if (inputRevision.get() == targetRevision) {
                    publishDisplayStateLocked(_displayState.value.copy(result = "0", errorMessage = null))
                }
            }
            return
        }
        // Live preview only if expression has operators/functions/constants/parentheses (evaluated asynchronously on Math worker pool)
        val hasOp = trimmedExpr.any { it in "+-−*÷×/⁄^%!scl∫√ⁿeπdat;²³()|" } || trimmedExpr.contains("pi")
        if (!hasOp) {
            if (!preserveNonOpResult) {
                synchronized(displayStateLock) {
                    if (inputRevision.get() == targetRevision && _displayState.value.expression.trim() == trimmedExpr) {
                        if (!justCalculated || _displayState.value.errorMessage != null) {
                            justCalculated = false
                            publishDisplayStateLocked(
                                _displayState.value.copy(result = "0", errorMessage = null)
                            )
                        }
                    }
                }
            }
            return
        }
        if (_isAutoResultEnabled.value || forceReevaluate) {
            previewJob = viewModelScope.launch(GlassCalcDispatchers.mathCompute) {
                val eval = evaluator.evaluateCancellable(trimmedExpr, overrideAngleMode)
                if (!isActive) return@launch
                synchronized(displayStateLock) {
                    if (inputRevision.get() == targetRevision && _displayState.value.expression.trim() == trimmedExpr) {
                        when (eval) {
                            is EvaluationResult.Success -> {
                                publishDisplayStateLocked(
                                    _displayState.value.copy(
                                        result = eval.formatted,
                                        errorMessage = null
                                    )
                                )
                            }
                            is EvaluationResult.Error -> {
                                justCalculated = false
                                publishDisplayStateLocked(
                                    _displayState.value.copy(
                                        result = "0",
                                        errorMessage = null
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // When auto-result is disabled, any edit clears any stale previous result to "0"
            synchronized(displayStateLock) {
                if (inputRevision.get() == targetRevision && _displayState.value.expression.trim() == trimmedExpr) {
                    if (!justCalculated && _displayState.value.result != "0") {
                        publishDisplayStateLocked(
                            _displayState.value.copy(result = "0", errorMessage = null)
                        )
                    }
                }
            }
        }
    }

    private fun isOperator(s: String): Boolean {
        return s in listOf("+", "-", "−", "*", "/", "⁄", "×", "÷", "%", "^")
    }

    fun toggleScientificPanel() {
        val next = !_isScientificExpanded.value
        _isScientificExpanded.value = next
        savedStateHandle[STATE_KEY_SCIENTIFIC_EXPANDED] = next
    }

    fun toggleAngleMode() {
        val toggled = synchronized(displayStateLock) {
            if (_angleMode.value == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        }
        setAngleMode(toggled)
    }

    fun setAngleMode(targetMode: AngleMode) {
        cancelPendingEquals()
        val next = synchronized(displayStateLock) {
            if (_angleMode.value == targetMode) return
            hasLocalAngleModeChange = true
            _angleMode.value = targetMode
            targetMode
        }
        val capturedResetEpoch = resetEpoch.get()
        angleModePersistJob?.cancel()
        angleModePersistJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                preferences.setAngleMode(next)
                GlassCalcWidget.requestUpdateAll(appContext)
            }
        }
        val (snapshot, rev, hasDisplayedResultOrError) = synchronized(displayStateLock) {
            val cur = _displayState.value
            val displayed = justCalculated ||
                cur.errorMessage != null ||
                (cur.result.isNotBlank() && cur.result != "0")
            Triple(cur, inputRevision.get(), displayed)
        }
        tryLivePreview(
            expr = snapshot.expression,
            targetRevision = rev,
            overrideAngleMode = next,
            forceReevaluate = hasDisplayedResultOrError
        )
    }

    fun setTheme(theme: AppTheme) {
        enqueueSettingsMutation {
            preferences.setTheme(theme)
            GlassCalcWidget.requestUpdateAll(appContext)
            CurrencyWidget.requestUpdateAll(appContext)
        }
    }

    fun setCustomAccentColor(colorArgb: Int?, defaultDisplayHexArgb: Int? = null) {
        hasLocalAccentChange = true
        val disableAutoWallpaperAccent = _autoWallpaperAccentEnabled.value
        if (disableAutoWallpaperAccent) {
            hasLocalAutoWallpaperAccentChange = true
            _autoWallpaperAccentEnabled.value = false
        }
        _customAccentColor.value = colorArgb
        _isAccentHexInvalid.value = false
        _accentHexInput.value = when {
            colorArgb != null -> formatAccentHex(colorArgb)
            defaultDisplayHexArgb != null -> formatAccentHex(defaultDisplayHexArgb)
            else -> ""
        }
        if (colorArgb != null) {
            recordRecentAccentColorLocal(colorArgb)
        }
        val currentRecent = _recentAccentColors.value
        val capturedResetEpoch = resetEpoch.get()
        accentPersistJob?.cancel()
        accentPersistJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                preferences.setCustomAccentColor(colorArgb)
                if (disableAutoWallpaperAccent) {
                    preferences.setAutoWallpaperAccentEnabled(false)
                }
                if (colorArgb != null) {
                    preferences.saveRecentAccentColors(currentRecent)
                }
                GlassCalcWidget.requestUpdateAll(appContext)
                CurrencyWidget.requestUpdateAll(appContext)
            }
        }
    }

    fun onAccentHexInput(rawInput: String) {
        val sanitized = sanitizeAccentHexInput(rawInput)
        _accentHexInput.value = sanitized
        val parsedArgb = parseValidAccentHexOrNull(sanitized)
        _isAccentHexInvalid.value = sanitized.isNotEmpty() && parsedArgb == null
        if (parsedArgb != null) {
            hasLocalAccentChange = true
            val disableAutoWallpaperAccent = _autoWallpaperAccentEnabled.value
            if (disableAutoWallpaperAccent) {
                hasLocalAutoWallpaperAccentChange = true
                _autoWallpaperAccentEnabled.value = false
            }
            _customAccentColor.value = parsedArgb
            recordRecentAccentColorLocal(parsedArgb)
            val currentRecent = _recentAccentColors.value
            val capturedResetEpoch = resetEpoch.get()
            accentPersistJob?.cancel()
            accentPersistJob = viewModelScope.launch(GlassCalcDispatchers.io) {
                if (resetEpoch.get() != capturedResetEpoch) return@launch
                enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                    preferences.setCustomAccentColor(parsedArgb)
                    if (disableAutoWallpaperAccent) {
                        preferences.setAutoWallpaperAccentEnabled(false)
                    }
                    preferences.saveRecentAccentColors(currentRecent)
                    GlassCalcWidget.requestUpdateAll(appContext)
                    CurrencyWidget.requestUpdateAll(appContext)
                }
            }
        }
    }

    private fun recordRecentAccentColorLocal(colorArgb: Int) {
        hasLocalRecentAccentChange = true
        _recentAccentColors.value = (listOf(colorArgb) + _recentAccentColors.value.filter { it != colorArgb }).take(5)
    }

    fun handleShortcutIntent(intent: Intent?) {
        val destination = AppShortcutManager.parseShortcutDestination(intent) ?: return
        AppShortcutManager.clearShortcutExtras(intent)
        _pendingShortcutDestination.value = destination
    }

    fun handleAssistantAction(action: ValidatedAssistantAction) {
        when (action) {
            is ValidatedAssistantAction.Calculate -> {
                previewJob?.cancel()
                cancelPendingEquals()
                updateDisplayState {
                    justCalculated = false
                    CalculatorDisplayState(
                        expression = action.expression,
                        cursorPosition = action.expression.length,
                        result = "0",
                        errorMessage = null
                    )
                }
                onEquals()
            }
            ValidatedAssistantAction.OpenExchangeRate -> {
                _pendingShortcutDestination.value = ShortcutDestination.CURRENCY_CONVERTER
            }
        }
    }

    fun consumeShortcutDestination() {
        _pendingShortcutDestination.value = null
    }

    private sealed class BackgroundCopyResult {
        data class Success(val uriString: String, val fileName: String) : BackgroundCopyResult()
        data object TooLarge : BackgroundCopyResult()
        data object InvalidImage : BackgroundCopyResult()
        data object ReadError : BackgroundCopyResult()
    }

    fun setCustomBackgroundImage(uri: Uri) {
        val rawUriString = uri.toString()
        if (rawUriString.isBlank()) return
        val myToken = backgroundImageTokenGenerator.incrementAndGet()
        activeBackgroundImageToken = myToken
        _isBackgroundImageLoading.value = true

        backgroundImageJob?.cancel()
        backgroundImageJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            try {
                val copyResult = copyBackgroundImageToInternalStorage(uri)
                if (!isActive || activeBackgroundImageToken != myToken) {
                    if (copyResult is BackgroundCopyResult.Success) {
                        safeDeleteFile(File(appContext.filesDir, copyResult.fileName))
                    }
                    return@launch
                }
                when (copyResult) {
                    is BackgroundCopyResult.Success -> {
                        val extractedColor = extractDominantColorFromUri(Uri.parse(copyResult.uriString))
                        if (!isActive || activeBackgroundImageToken != myToken) {
                            safeDeleteFile(File(appContext.filesDir, copyResult.fileName))
                            return@launch
                        }
                        val capturedResetEpoch = resetEpoch.get()
                        val destFile = File(appContext.filesDir, copyResult.fileName)
                        if (!isActive || activeBackgroundImageToken != myToken || resetEpoch.get() != capturedResetEpoch) {
                            safeDeleteFile(destFile)
                            return@launch
                        }
                        val persisted = CompletableDeferred<Boolean>()
                        val persistedFlag = AtomicBoolean(false)
                        enqueueSettingsMutation(skipIfResetOccurred = false) {
                            try {
                                if (activeBackgroundImageToken == myToken && resetEpoch.get() == capturedResetEpoch) {
                                    val previousUri = _customBackgroundUri.value
                                        ?: try {
                                            preferences.customBackgroundUriFlow.first()
                                        } catch (ce: CancellationException) {
                                            throw ce
                                        } catch (_: Throwable) {
                                            null
                                        }
                                    preferences.setUseSystemLiveWallpaper(false)
                                    preferences.setCustomBackgroundUri(copyResult.uriString)
                                    persistedFlag.set(true)
                                    deletePreviousCustomBackgroundFile(
                                        previousUriString = previousUri,
                                        keepFileName = copyResult.fileName
                                    )
                                    persisted.complete(true)
                                } else {
                                    persisted.complete(false)
                                }
                            } catch (ce: CancellationException) {
                                persisted.complete(false)
                                throw ce
                            } catch (t: Throwable) {
                                persisted.complete(false)
                                Log.e("GlassCalc", "Fehler beim Speichern des Hintergrundbildes", t)
                            } finally {
                                if (!persisted.isCompleted) {
                                    persisted.complete(false)
                                }
                            }
                        }
                        val didPersist = try {
                            persisted.await()
                        } catch (ce: CancellationException) {
                            if (!persistedFlag.get()) {
                                safeDeleteFile(destFile)
                            }
                            throw ce
                        }
                        if (!didPersist) {
                            safeDeleteFile(destFile)
                            return@launch
                        }
                        if (!isActive || activeBackgroundImageToken != myToken || resetEpoch.get() != capturedResetEpoch) {
                            return@launch
                        }
                        hasLocalBackgroundUriChange = true
                        hasLocalLiveWallpaperChange = true
                        _useSystemLiveWallpaper.value = false
                        _customBackgroundUri.value = copyResult.uriString
                        _backgroundDominantColor.value = extractedColor
                        _suggestedBackgroundAccentColor.value =
                            if (_autoWallpaperAccentEnabled.value) null else extractedColor
                    }
                    BackgroundCopyResult.TooLarge -> {
                        val msg = localizedStringContext().getString(R.string.bg_image_error_too_large)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                appContext,
                                msg,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    BackgroundCopyResult.InvalidImage -> {
                        val msg = localizedStringContext().getString(R.string.bg_image_error_invalid)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                appContext,
                                msg,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    BackgroundCopyResult.ReadError -> {
                        val msg = localizedStringContext().getString(R.string.bg_image_error_read)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                appContext,
                                msg,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } finally {
                if (activeBackgroundImageToken == myToken) {
                    _isBackgroundImageLoading.value = false
                }
            }
        }
    }

    fun setUseSystemLiveWallpaper(enabled: Boolean) {
        if (enabled) {
            val effectiveApi = getEffectiveApiLevel()
            if (effectiveApi < Build.VERSION_CODES.S) {
                _liveWallpaperStatus.value = SystemLiveWallpaperStatus.ApiUnsupported(effectiveApi)
                return
            }
            val currentStatus = refreshSystemLiveWallpaperStatus(effectiveApi)
            if (!currentStatus.canActivate) {
                return
            }
        }
        hasLocalLiveWallpaperChange = true
        hasLocalBackgroundUriChange = true
        activeBackgroundImageToken = backgroundImageTokenGenerator.incrementAndGet()
        _isBackgroundImageLoading.value = false
        _useSystemLiveWallpaper.value = enabled
        if (enabled) {
            _customBackgroundUri.value = null
            _suggestedBackgroundAccentColor.value = null
            _backgroundDominantColor.value = null
        }

        val capturedResetEpoch = resetEpoch.get()
        backgroundImageJob?.cancel()
        backgroundImageJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                if (enabled) {
                    deleteCustomBackgroundFiles()
                    preferences.setCustomBackgroundUri(null)
                }
                preferences.setUseSystemLiveWallpaper(enabled)
            }
        }
    }

    fun clearCustomBackgroundImage() {
        hasLocalBackgroundUriChange = true
        hasLocalLiveWallpaperChange = true
        activeBackgroundImageToken = backgroundImageTokenGenerator.incrementAndGet()
        _isBackgroundImageLoading.value = false
        _customBackgroundUri.value = null
        _useSystemLiveWallpaper.value = false
        _suggestedBackgroundAccentColor.value = null
        _backgroundDominantColor.value = null
        val capturedResetEpoch = resetEpoch.get()
        backgroundImageJob?.cancel()
        backgroundImageJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                deleteCustomBackgroundFiles()
                preferences.setCustomBackgroundUri(null)
                preferences.setUseSystemLiveWallpaper(false)
            }
        }
    }

    fun setAutoWallpaperAccentEnabled(enabled: Boolean) {
        hasLocalAutoWallpaperAccentChange = true
        _autoWallpaperAccentEnabled.value = enabled
        if (enabled) {
            if (currentTheme.value == AppTheme.MATERIAL_YOU) {
                setTheme(AppTheme.AUTOMATIC)
            }
            _suggestedBackgroundAccentColor.value = null
        }
        enqueueSettingsMutation {
            preferences.setAutoWallpaperAccentEnabled(enabled)
        }
    }

    fun applySuggestedBackgroundAccentColor() {
        val suggestedColor = _suggestedBackgroundAccentColor.value ?: return
        if (currentTheme.value == AppTheme.MATERIAL_YOU) {
            setTheme(AppTheme.AUTOMATIC)
        }
        setCustomAccentColor(suggestedColor)
        _suggestedBackgroundAccentColor.value = null
    }

    fun dismissSuggestedBackgroundAccentColor() {
        _suggestedBackgroundAccentColor.value = null
    }

    private var fontImportJob: Job? = null

    private fun deleteCustomFontFiles() {
        val fontsDir = File(appContext.filesDir, "fonts")
        if (fontsDir.exists()) {
            fontsDir.listFiles()?.forEach { file ->
                safeDeleteFile(file)
            }
        }
    }

    private fun isValidFontHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 12L || file.length() > MAX_FONT_BYTES) return false
        val header = ByteArray(4)
        val read = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(-1)
        if (read < 4) return false
        val isTtf = (header[0] == 0x00.toByte() && header[1] == 0x01.toByte() && header[2] == 0x00.toByte() && header[3] == 0x00.toByte()) ||
            (header[0] == 0x74.toByte() && header[1] == 0x72.toByte() && header[2] == 0x75.toByte() && header[3] == 0x65.toByte())
        val isOtf = (header[0] == 0x4F.toByte() && header[1] == 0x54.toByte() && header[2] == 0x54.toByte() && header[3] == 0x4F.toByte())
        val isTtc = (header[0] == 0x74.toByte() && header[1] == 0x74.toByte() && header[2] == 0x63.toByte() && header[3] == 0x66.toByte())
        return isTtf || isOtf || isTtc
    }

    fun loadFontFamilyFromFile(file: File): FontFamily? {
        if (!file.exists() || !file.isFile || file.length() == 0L) return null
        return runCatching {
            val typeface = android.graphics.Typeface.createFromFile(file) ?: return null
            FontFamily(typeface)
        }.getOrNull()
    }

    internal fun isAllowedImportUri(uri: Uri, allowFileScheme: Boolean = BuildConfig.DEBUG): Boolean {
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme == "content") return true
        if (scheme != "file" || !allowFileScheme) return false
        val rawPath = uri.path ?: return false
        val targetCanonical = runCatching { File(rawPath).canonicalPath }.getOrNull() ?: return false
        val forbiddenDirs = listOfNotNull(
            runCatching { appContext.filesDir?.parentFile?.resolve("shared_prefs")?.canonicalPath }.getOrNull(),
            runCatching { appContext.filesDir?.parentFile?.resolve("databases")?.canonicalPath }.getOrNull(),
            runCatching { appContext.noBackupFilesDir?.canonicalPath }.getOrNull()
        )
        return forbiddenDirs.none { dir ->
            targetCanonical == dir || targetCanonical.startsWith(dir + File.separator)
        }
    }

    fun importCustomFont(uri: Uri) {
        if (!isAllowedImportUri(uri)) {
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(
                    appContext,
                    localizedStringContext().getString(R.string.font_import_error_invalid),
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }
        val myToken = fontImportTokenGenerator.incrementAndGet()
        activeFontImportToken = myToken
        fontImportJob?.cancel()
        fontImportJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            var rawDisplayName: String? = null
            try {
                appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            rawDisplayName = cursor.getString(nameIndex)
                        }
                    }
                }
            } catch (_: Throwable) {
            }
            ensureActive()

            val mimeType = runCatching {
                appContext.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            }.getOrDefault("")
            val isFontMime = mimeType.startsWith("font/") || mimeType in SUPPORTED_FONT_MIME_TYPES

            val originalName = rawDisplayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: uri.lastPathSegment?.substringAfterLast('/')?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (mimeType.contains("otf") || mimeType.contains("opentype")) "custom_font.otf" else "custom_font.ttf"
            val extensionInName = originalName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val hasSupportedExtension = extensionInName in setOf("ttf", "otf", "ttc")
            val hasExplicitUnsupportedExtension = originalName.contains('.') && !hasSupportedExtension

            if (hasExplicitUnsupportedExtension && !isFontMime) {
                val msg = localizedStringContext().getString(R.string.font_import_error_invalid)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        msg,
                        Toast.LENGTH_LONG
                    ).show()
                }
                return@launch
            }

            val fontsDir = File(appContext.filesDir, "fonts")
            if (!fontsDir.exists()) {
                fontsDir.mkdirs()
            }

            val extension = when {
                extensionInName == "otf" || mimeType.contains("otf") || mimeType.contains("opentype") -> "otf"
                extensionInName == "ttc" -> "ttc"
                else -> "ttf"
            }
            val destFile = File(
                fontsDir,
                "custom_font_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.${extension}"
            )

            var exceededLimit = false
            var copiedBytes = 0L
            val copySuccess = try {
                val inputStream = appContext.contentResolver.openInputStream(uri)
                if (inputStream == null) {
                    false
                } else {
                    inputStream.use { input ->
                        destFile.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read <= 0) break
                                copiedBytes += read
                                if (copiedBytes > MAX_FONT_BYTES) {
                                    exceededLimit = true
                                    return@use false
                                }
                                output.write(buffer, 0, read)
                            }
                            true
                        }
                    }
                }
            } catch (ce: CancellationException) {
                safeDeleteFile(destFile)
                throw ce
            } catch (_: Throwable) {
                false
            }

            if (exceededLimit) {
                safeDeleteFile(destFile)
                val msg = localizedStringContext().getString(R.string.font_import_error_invalid)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        msg,
                        Toast.LENGTH_LONG
                    ).show()
                }
                return@launch
            }

            if (!copySuccess || !destFile.exists() || copiedBytes <= 0L || destFile.length() == 0L) {
                safeDeleteFile(destFile)
                val msg = localizedStringContext().getString(R.string.font_import_error_read)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        msg,
                        Toast.LENGTH_SHORT
                    ).show()
                }
                return@launch
            }

            ensureActive()
            val isValidHeader = isValidFontHeader(destFile)
            val loadedFamily = if (isValidHeader) loadFontFamilyFromFile(destFile) else null

            if (!isValidHeader || loadedFamily == null) {
                safeDeleteFile(destFile)
                val msg = localizedStringContext().getString(R.string.font_import_error_invalid)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        msg,
                        Toast.LENGTH_LONG
                    ).show()
                }
                return@launch
            }

            if (!isActive || activeFontImportToken != myToken) {
                safeDeleteFile(destFile)
                return@launch
            }

            val rawFontTitle = if (originalName.contains('.')) {
                originalName.substringBeforeLast('.')
            } else {
                originalName
            }
            val fontTitle = rawFontTitle
                .replace(CONTROL_CHARS_REGEX, "")
                .trim()
                .take(MAX_FONT_NAME_LENGTH)
                .ifBlank {
                    localizedStringContext().getString(R.string.font_custom)
                }

            val capturedResetEpoch = resetEpoch.get()
            if (!isActive || activeFontImportToken != myToken || resetEpoch.get() != capturedResetEpoch) {
                safeDeleteFile(destFile)
                return@launch
            }

            val persisted = CompletableDeferred<Boolean>()
            val persistedFlag = AtomicBoolean(false)
            enqueueSettingsMutation(skipIfResetOccurred = false) {
                try {
                    if (activeFontImportToken == myToken && resetEpoch.get() == capturedResetEpoch) {
                        val previousFontPath = _customFontPath.value
                            ?: try {
                                preferences.customFontPathFlow.first()
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (_: Throwable) {
                                null
                            }
                        preferences.setCustomFont(destFile.absolutePath, fontTitle)
                        preferences.setDisplayFont(DisplayFont.CUSTOM)
                        persistedFlag.set(true)
                        if (!previousFontPath.isNullOrBlank() && previousFontPath != destFile.absolutePath) {
                            try {
                                val fontsRoot = fontsDir.canonicalFile
                                val oldFile = File(previousFontPath).canonicalFile
                                if (oldFile.path.startsWith(fontsRoot.path + File.separator)) {
                                    oldFile.delete()
                                }
                            } catch (_: Throwable) {
                            }
                        }
                        persisted.complete(true)
                    } else {
                        persisted.complete(false)
                    }
                } catch (ce: CancellationException) {
                    persisted.complete(false)
                    throw ce
                } catch (t: Throwable) {
                    persisted.complete(false)
                    Log.e("GlassCalc", "Fehler beim Speichern der importierten Schriftart", t)
                } finally {
                    if (!persisted.isCompleted) {
                        persisted.complete(false)
                    }
                }
            }

            val didPersist = try {
                persisted.await()
            } catch (ce: CancellationException) {
                if (!persistedFlag.get()) {
                    safeDeleteFile(destFile)
                }
                throw ce
            }
            if (!didPersist) {
                safeDeleteFile(destFile)
                return@launch
            }
            if (!isActive || activeFontImportToken != myToken || resetEpoch.get() != capturedResetEpoch) {
                return@launch
            }

            hasLocalDisplayFontChange = true
            hasLocalCustomFontChange = true
            _customFontPath.value = destFile.absolutePath
            _customFontName.value = fontTitle
            _customFontFamily.value = loadedFamily
            _displayFont.value = DisplayFont.CUSTOM

            val successMsg = localizedStringContext().getString(R.string.font_import_success, fontTitle)
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    appContext,
                    successMsg,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun deleteCustomFont() {
        hasLocalCustomFontChange = true
        hasLocalDisplayFontChange = true
        activeFontImportToken = fontImportTokenGenerator.incrementAndGet()
        fontImportJob?.cancel()
        _customFontPath.value = null
        _customFontName.value = null
        _customFontFamily.value = null
        _displayFont.value = DisplayFont.SYSTEM_DEFAULT
        val capturedResetEpoch = resetEpoch.get()
        fontImportJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                preferences.setDisplayFont(DisplayFont.SYSTEM_DEFAULT)
                preferences.setCustomFont(null, null)
                deleteCustomFontFiles()
            }
        }
    }

    fun setBackgroundScrimAlpha(alpha: Float) {
        if (!alpha.isFinite()) return
        val clamped = alpha.coerceIn(0f, GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA)
        hasLocalBackgroundScrimChange = true
        _backgroundScrimAlpha.value = clamped
        val capturedResetEpoch = resetEpoch.get()
        scrimPersistJob?.cancel()
        scrimPersistJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            delay(40L)
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                preferences.setBackgroundScrimAlpha(clamped)
            }
        }
    }

    fun setBorderGlowMode(mode: BorderGlowMode) {
        hasLocalBorderGlowModeChange = true
        _borderGlowMode.value = mode
        enqueueSettingsMutation {
            preferences.setBorderGlowMode(mode)
        }
    }

    fun setBorderGlowIntensity(intensity: Float) {
        if (!intensity.isFinite()) return
        val clamped = intensity.coerceIn(0f, 1f)
        hasLocalBorderGlowIntensityChange = true
        _borderGlowIntensity.value = clamped
        val capturedResetEpoch = resetEpoch.get()
        borderGlowIntensityPersistJob?.cancel()
        borderGlowIntensityPersistJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                preferences.setBorderGlowIntensity(clamped)
            }
        }
    }

    fun setBorderGlowSpeed(speed: Float) {
        if (!speed.isFinite()) return
        val clamped = speed.coerceIn(
            GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
            GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
        )
        hasLocalBorderGlowSpeedChange = true
        _borderGlowSpeed.value = clamped
        val capturedResetEpoch = resetEpoch.get()
        borderGlowSpeedPersistJob?.cancel()
        borderGlowSpeedPersistJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            if (resetEpoch.get() != capturedResetEpoch) return@launch
            enqueueSettingsMutation(capturedResetEpoch = capturedResetEpoch) {
                preferences.setBorderGlowSpeed(clamped)
            }
        }
    }

    private fun selectBestPaletteColor(palette: Palette): Int? {
        val orderedCandidates = listOfNotNull(
            palette.vibrantSwatch,
            palette.lightVibrantSwatch,
            palette.darkVibrantSwatch,
            palette.dominantSwatch,
            palette.mutedSwatch,
            palette.lightMutedSwatch,
            palette.darkMutedSwatch
        )
        if (orderedCandidates.isEmpty()) return null

        val hsl = FloatArray(3)
        // Prefer a chromatic swatch with visible saturation and non-extreme lightness so dark or
        // near-monochrome wallpapers don't turn the app accent pitch black or blinding white.
        val chromaticSwatch = orderedCandidates.firstOrNull { swatch ->
            ColorUtils.colorToHSL(swatch.rgb, hsl)
            val saturation = hsl[1]
            val lightness = hsl[2]
            saturation >= 0.14f && lightness in 0.14f..0.88f
        }
        val chosen = chromaticSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: orderedCandidates.first().rgb
        return (0xFF shl 24) or (chosen and 0x00FFFFFF)
    }

    private fun extractDominantColorFromUri(sourceUri: Uri): Int? {
        var bitmap: Bitmap? = null
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0 ||
                srcWidth > MAX_IMAGE_DIMENSION || srcHeight > MAX_IMAGE_DIMENSION
            ) {
                return null
            }

            var sampleSize = 1
            val maxDim = 256
            while ((srcWidth / sampleSize > maxDim || srcHeight / sampleSize > maxDim) &&
                sampleSize < MAX_IMAGE_SAMPLE_SIZE
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            bitmap = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            }
            val decoded = bitmap ?: return null
            val palette = Palette.from(decoded).generate()
            selectBestPaletteColor(palette)
        } catch (_: Throwable) {
            null
        } finally {
            bitmap?.recycle()
        }
    }

    private fun detectImageExtensionFromHeader(file: File): String? {
        if (!file.exists() || file.length() < 12L) return null
        val header = ByteArray(12)
        val read = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
        if (read < 4) return null

        val isJpeg = header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()
        if (isJpeg) return "jpg"

        val isPng = read >= 8 &&
            header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() && header[3] == 0x47.toByte() &&
            header[4] == 0x0D.toByte() && header[5] == 0x0A.toByte() &&
            header[6] == 0x1A.toByte() && header[7] == 0x0A.toByte()
        if (isPng) return "png"

        val isGif = read >= 6 &&
            header[0] == 0x47.toByte() && header[1] == 0x49.toByte() &&
            header[2] == 0x46.toByte() && header[3] == 0x38.toByte() &&
            (header[4] == 0x37.toByte() || header[4] == 0x39.toByte()) &&
            header[5] == 0x61.toByte()
        if (isGif) return "gif"

        val isWebp = read >= 12 &&
            header[0] == 0x52.toByte() && header[1] == 0x49.toByte() &&
            header[2] == 0x46.toByte() && header[3] == 0x46.toByte() &&
            header[8] == 0x57.toByte() && header[9] == 0x45.toByte() &&
            header[10] == 0x42.toByte() && header[11] == 0x50.toByte()
        if (isWebp) return "webp"

        val isBmp = header[0] == 0x42.toByte() && header[1] == 0x4D.toByte()
        if (isBmp) return "bmp"

        val isIsoBmff = read >= 12 &&
            header[4] == 0x66.toByte() && header[5] == 0x74.toByte() &&
            header[6] == 0x79.toByte() && header[7] == 0x70.toByte()
        if (isIsoBmff) {
            val brand = String(header, 8, 4, Charsets.US_ASCII).lowercase(Locale.ROOT)
            return when (brand) {
                "heic", "heix", "hevc", "hevx", "heim", "heis", "hevm", "hevs" -> "heic"
                "mif1", "msf1" -> "heif"
                "avif", "avis" -> "avif"
                else -> null
            }
        }
        return null
    }

    private suspend fun copyBackgroundImageToInternalStorage(sourceUri: Uri): BackgroundCopyResult {
        if (!isAllowedImportUri(sourceUri)) {
            return BackgroundCopyResult.InvalidImage
        }
        val baseName = "${CUSTOM_BG_FILE_PREFIX}${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        var activeFile = File(appContext.filesDir, "$baseName.tmp")
        val maxBytes = 25L * 1024L * 1024L
        var exceededLimit = false
        var copiedBytes = 0L

        return try {
            val coroutineContext = currentCoroutineContext()
            val opened = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                activeFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        copiedBytes += read
                        if (copiedBytes > maxBytes) {
                            exceededLimit = true
                            return@use false
                        }
                        output.write(buffer, 0, read)
                    }
                    true
                }
            } ?: false

            if (exceededLimit) {
                safeDeleteFile(activeFile)
                return BackgroundCopyResult.TooLarge
            }
            if (!opened || copiedBytes <= 0L) {
                safeDeleteFile(activeFile)
                return BackgroundCopyResult.ReadError
            }

            // Verify magic-byte signature and derive trusted file extension from actual content
            val detectedExt = detectImageExtensionFromHeader(activeFile)
            if (detectedExt == null) {
                safeDeleteFile(activeFile)
                return BackgroundCopyResult.InvalidImage
            }
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            activeFile.inputStream().use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0 ||
                boundsOptions.outWidth > MAX_IMAGE_DIMENSION || boundsOptions.outHeight > MAX_IMAGE_DIMENSION
            ) {
                safeDeleteFile(activeFile)
                return BackgroundCopyResult.InvalidImage
            }

            val finalFileName = "$baseName.$detectedExt"
            val finalFile = File(appContext.filesDir, finalFileName)
            if (!activeFile.renameTo(finalFile)) {
                activeFile.copyTo(finalFile, overwrite = true)
                safeDeleteFile(activeFile)
            }
            activeFile = finalFile

            BackgroundCopyResult.Success(
                uriString = Uri.fromFile(finalFile).toString(),
                fileName = finalFileName
            )
        } catch (ce: CancellationException) {
            safeDeleteFile(activeFile)
            throw ce
        } catch (_: Throwable) {
            safeDeleteFile(activeFile)
            if (exceededLimit) BackgroundCopyResult.TooLarge else BackgroundCopyResult.ReadError
        }
    }

    private fun safeDeleteFile(file: File) {
        try {
            file.delete()
        } catch (_: Throwable) {
        }
    }

    private fun deletePreviousCustomBackgroundFile(previousUriString: String?, keepFileName: String) {
        if (previousUriString.isNullOrBlank()) return
        try {
            val previousUri = Uri.parse(previousUriString)
            if (previousUri.scheme != "file") return
            val oldPath = previousUri.path ?: return
            val filesRoot = appContext.filesDir.canonicalFile
            val oldFile = File(oldPath).canonicalFile
            if (oldFile.parentFile == filesRoot &&
                oldFile.name.startsWith(CUSTOM_BG_FILE_PREFIX) &&
                oldFile.name != keepFileName
            ) {
                oldFile.delete()
            }
        } catch (_: Throwable) {
        }
    }

    private fun deleteCustomBackgroundFiles(exceptFileName: String? = null) {
        try {
            appContext.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(CUSTOM_BG_FILE_PREFIX) && file.name != exceptFileName) {
                    safeDeleteFile(file)
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun ensureCurrencyRatesLoaded(forceRefresh: Boolean = false) {
        viewModelScope.launch(GlassCalcDispatchers.io) {
            currencyRepository.loadRatesIfNeeded(forceRefresh = forceRefresh)
        }
    }

    fun setAppIcon(icon: AppIconOption) {
        val effective = minOf(Build.VERSION.SDK_INT, getEffectiveApiLevel())
        val safeIcon = if (icon.requiresMinApi > 0 && effective < icon.requiresMinApi) {
            AppIconOption.CLASSIC
        } else {
            icon
        }
        // UI-Vorschau & DataStore sofort aktualisieren; System-Icon wird beim Wechsel in den Hintergrund umgeschaltet
        _selectedAppIconOverride.value = safeIcon
        pendingAppIconToApply = safeIcon
        enqueueSettingsMutation {
            preferences.setAppIcon(safeIcon)
        }
    }

    fun restoreHistoryItem(item: CalculationHistoryItem) {
        previewJob?.cancel()
        cancelPendingEquals()
        updateDisplayState {
            justCalculated = false
            CalculatorDisplayState(
                expression = item.expression,
                cursorPosition = item.expression.length,
                result = item.result,
                errorMessage = null
            )
        }
    }

    fun clearHistory() {
        historyClearEpoch.incrementAndGet()
        HistoryRepository.advanceClearEpoch()
        isHistoryCleared = true
        _history.value = emptyList()
        val prevClearJob = historyClearJob
        historyClearJob = viewModelScope.launch(GlassCalcDispatchers.io) {
            prevClearJob?.join()
            try {
                historyRepository.clearHistory(advanceEpoch = false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e("GlassCalc", "Fehler beim Löschen des Verlaufs", t)
            }
        }
    }

    fun setSimulatedApi(enabled: Boolean, level: Int) {
        val safeLevel = level.coerceIn(21, 40)
        latestSimulatedApiEnabled = enabled
        latestSimulatedApiLevel = safeLevel
        val nextEffectiveApi = if (enabled) safeLevel else Build.VERSION.SDK_INT
        refreshSystemLiveWallpaperStatus(nextEffectiveApi)
        enqueueSettingsMutation {
            preferences.setSimulatedApi(enabled, safeLevel)
            scheduleCurrencySyncWithCurrentState(
                fallbackSimEnabled = enabled,
                fallbackSimLevel = safeLevel
            )
            GlassCalcWidget.requestUpdateAll(appContext)
            CurrencyWidget.requestUpdateAll(appContext)
        }
    }

    fun resetApp() {
        previewJob?.cancel()
        appStopSaveJob?.cancel()
        cancelPendingEquals()
        val targetResetEpoch = resetEpoch.incrementAndGet()
        latestSimulatedApiEnabled = false
        latestSimulatedApiLevel = 30
        pendingLanguageTag = "SYSTEM"
        activeFontImportToken = fontImportTokenGenerator.incrementAndGet()
        fontImportJob?.cancel()
        activeBackgroundImageToken = backgroundImageTokenGenerator.incrementAndGet()
        backgroundImageJob?.cancel()
        scrimPersistJob?.cancel()
        borderGlowIntensityPersistJob?.cancel()
        borderGlowSpeedPersistJob?.cancel()
        accentPersistJob?.cancel()
        angleModePersistJob?.cancel()
        historyClearEpoch.incrementAndGet()
        HistoryRepository.advanceClearEpoch()
        isHistoryCleared = true
        _history.value = emptyList()
        _isGraphLocked.value = false
        HapticUtil.currentIntensityLevel = 5
        hasLocalAngleModeChange = true
        hasLocalAccentChange = true
        hasLocalRecentAccentChange = true
        hasLocalBackgroundUriChange = true
        hasLocalBackgroundScrimChange = true
        hasLocalBorderGlowModeChange = true
        hasLocalBorderGlowIntensityChange = true
        hasLocalBorderGlowSpeedChange = true
        hasLocalLiveWallpaperChange = true
        hasLocalAutoWallpaperAccentChange = true
        hasLocalDisplayFontChange = true
        hasLocalCustomFontChange = true
        hasLocalCopyOnEqualsChange = true
        hasLocalPerformanceChange = true
        hasLocalCurrencySyncEnabledChange = true
        hasLocalCurrencySyncIntervalChange = true
        _angleMode.value = AngleMode.DEG
        _customAccentColor.value = null
        _customBackgroundUri.value = null
        _useSystemLiveWallpaper.value = false
        refreshSystemLiveWallpaperStatus(Build.VERSION.SDK_INT)
        _isBackgroundImageLoading.value = false
        _suggestedBackgroundAccentColor.value = null
        _backgroundDominantColor.value = null
        _autoWallpaperAccentEnabled.value = false
        _backgroundScrimAlpha.value = GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA
        _borderGlowMode.value = BorderGlowMode.AURORA
        _borderGlowIntensity.value = GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY
        _borderGlowSpeed.value = GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED
        _displayFont.value = DisplayFont.SYSTEM_DEFAULT
        _customFontPath.value = null
        _customFontName.value = null
        _customFontFamily.value = null
        _copyOnEqualsEnabled.value = false
        _performanceOverrideEnabled.value = false
        _performanceManualTier.value = detectedHardwareTier
        _currencySyncEnabled.value = true
        _currencySyncIntervalHours.value = CurrencySyncScheduler.DEFAULT_INTERVAL_HOURS
        _recentAccentColors.value = emptyList()
        _accentHexInput.value = ""
        _isAccentHexInvalid.value = false
        currencyRepository.clearInMemoryState()
        _selectedAppIconOverride.value = AppIconOption.CLASSIC
        pendingAppIconToApply = AppIconOption.CLASSIC
        _language.value = "SYSTEM"
        _systemLocaleRefreshTrigger.value += 1
        val resetEffectiveLang = resolveEffectiveLanguageTag("SYSTEM")
        updateDisplayState {
            justCalculated = false
            CalculatorDisplayState(
                expression = "",
                cursorPosition = 0,
                result = "0",
                errorMessage = null
            )
        }
        _isScientificExpanded.value = false
        _isGraphLocked.value = false
        savedStateHandle[STATE_KEY_SCIENTIFIC_EXPANDED] = false
        savedStateHandle[STATE_KEY_GRAPH_LOCKED] = false
        enqueueSettingsMutation(skipIfResetOccurred = false) {
            deleteCustomFontFiles()
            deleteCustomBackgroundFiles()
            historyClearJob?.join()
            try {
                historyRepository.clearHistory(advanceEpoch = false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e("GlassCalc", "Fehler beim Löschen des Verlaufs während Reset", t)
            }
            calcSyncMutex.withLock {
                preferences.resetAll()
                if (resetEpoch.get() == targetResetEpoch) {
                    WidgetSyncHelper.syncAppToWidget(
                        context = appContext,
                        expression = "",
                        result = "0",
                        hasError = false,
                        justCalculated = false
                    )
                    CurrencyWidget.resetAllWidgets(appContext)
                }
            }
            if (resetEpoch.get() != targetResetEpoch) {
                return@enqueueSettingsMutation
            }
            withContext(Dispatchers.Main) {
                if (resetEpoch.get() != targetResetEpoch) return@withContext
                try {
                    if (isSystemLocaleSupported()) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                    } else {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(resetEffectiveLang))
                    }
                } catch (e: Throwable) {
                    Log.e("GlassCalc", "Fehler beim Zurücksetzen von setApplicationLocales", e)
                }
            }
            if (resetEpoch.get() != targetResetEpoch) {
                return@enqueueSettingsMutation
            }
            CurrencySyncScheduler.schedule(
                context = appContext,
                enabled = true,
                intervalHours = CurrencySyncScheduler.DEFAULT_INTERVAL_HOURS,
                isManualOverride = false,
                manualTier = detectedHardwareTier,
                simulatedApiEnabled = false,
                simulatedApiLevel = 30
            )
            AppShortcutManager.updateDynamicShortcuts(
                context = appContext,
                activeIcon = AppIconOption.CLASSIC,
                languageTag = resetEffectiveLang
            )
        }
    }

    fun getEffectiveApiLevel(): Int {
        return if (simulatedApiEnabled.value) simulatedApiLevel.value else Build.VERSION.SDK_INT
    }

    companion object {
        private const val MAX_FONT_BYTES = 30L * 1024L * 1024L
        private const val MAX_FONT_NAME_LENGTH = 80
        private const val MAX_IMAGE_DIMENSION = 16384
        private const val MAX_IMAGE_SAMPLE_SIZE = 1 shl 20
        private val CONTROL_CHARS_REGEX = Regex("""[\u0000-\u001F\u007F]""")
        private val SUPPORTED_FONT_MIME_TYPES = setOf(
            "font/ttf",
            "font/otf",
            "font/sfnt",
            "application/x-font-ttf",
            "application/x-font-otf",
            "application/x-font-opentype",
            "application/x-font-truetype",
            "application/vnd.ms-opentype",
            "application/font-sfnt"
        )
        private const val STATE_KEY_EXPRESSION = "calc_expression"
        private const val STATE_KEY_CURSOR = "calc_cursor"
        private const val STATE_KEY_RESULT = "calc_result"
        private const val STATE_KEY_JUST_CALCULATED = "calc_just_calculated"
        private const val STATE_KEY_SCIENTIFIC_EXPANDED = "calc_scientific_expanded"
        private const val STATE_KEY_GRAPH_LOCKED = "calc_graph_locked"
        private const val CUSTOM_BG_FILE_PREFIX = "custom_background_"
        private val GRAPH_COORD_FORMAT = ThreadLocal.withInitial {
            DecimalFormat("#,##0.####", DecimalFormatSymbols(Locale.GERMANY)).apply {
                isGroupingUsed = false
            }
        }
        val SUPPORTED_LANGUAGE_TAGS: Set<String> = setOf("de", "en", "es", "fr", "ja", "zh", "tlh", "ru", "pt", "hi", "ku")
        const val FALLBACK_LANGUAGE_TAG: String = "en"

        fun isSystemLocaleSupported(systemLocale: Locale = resolveDeviceSystemLocale()): Boolean {
            val systemTag = systemLocale.language.lowercase(Locale.ROOT)
                .substringBefore('-')
                .substringBefore('_')
            return systemTag in SUPPORTED_LANGUAGE_TAGS
        }

        fun resolveEffectiveLanguageTag(
            selectedLanguageTag: String,
            systemLocale: Locale = resolveDeviceSystemLocale()
        ): String {
            val trimmed = selectedLanguageTag.trim()
            if (trimmed.isNotEmpty() && !trimmed.equals("SYSTEM", ignoreCase = true)) {
                val explicitTag = trimmed.lowercase(Locale.ROOT)
                    .substringBefore('-')
                    .substringBefore('_')
                return if (explicitTag in SUPPORTED_LANGUAGE_TAGS) {
                    explicitTag
                } else {
                    FALLBACK_LANGUAGE_TAG
                }
            }

            val systemTag = systemLocale.language.lowercase(Locale.ROOT)
                .substringBefore('-')
                .substringBefore('_')
            return if (systemTag in SUPPORTED_LANGUAGE_TAGS) {
                systemTag
            } else {
                FALLBACK_LANGUAGE_TAG
            }
        }

        fun resolveDeviceSystemLocale(): Locale {
            return try {
                val sysLocales = ConfigurationCompat.getLocales(Resources.getSystem().configuration)
                sysLocales[0] ?: Locale.getDefault()
            } catch (_: Throwable) {
                Locale.getDefault()
            }
        }

        fun sanitizeAccentHexInput(rawInput: String): String {
            if (rawInput.isEmpty()) return ""
            val hexDigits = buildString {
                for (ch in rawInput) {
                    when (ch) {
                        in '0'..'9', in 'A'..'F' -> append(ch)
                        in 'a'..'f' -> append(ch.uppercaseChar())
                    }
                    if (length == 6) break
                }
            }
            return when {
                hexDigits.isNotEmpty() -> "#$hexDigits"
                rawInput.contains('#') -> "#"
                else -> ""
            }
        }

        fun parseValidAccentHexOrNull(hexText: String): Int? {
            val normalized = hexText.trim()
            if (normalized.length != 7 || normalized[0] != '#') return null
            for (i in 1 until 7) {
                val c = normalized[i]
                val isHex = (c in '0'..'9') || (c in 'A'..'F') || (c in 'a'..'f')
                if (!isHex) return null
            }
            val rgb = normalized.substring(1).toIntOrNull(16) ?: return null
            return (0xFF000000.toInt() or rgb)
        }

        fun formatAccentHex(colorArgb: Int): String {
            return String.format(Locale.ROOT, "#%06X", colorArgb and 0xFFFFFF)
        }
    }
}
