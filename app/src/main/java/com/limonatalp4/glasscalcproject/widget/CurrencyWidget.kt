package com.limonatalp4.glasscalcproject.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.MainActivity
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.performance.PerformanceProfileState
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

class CurrencyWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_TARGET_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext ?: context
        val preferences = GlassCalcPreferences(appContext)
        val initialSettings = try {
            withTimeoutOrNull(1500L) {
                preferences.widgetAppSettingsFlow.first()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        } ?: WidgetAppSettings()
        val initialCachedRates = try {
            withTimeoutOrNull(1500L) {
                preferences.cachedCurrencyRatesFlow.first()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }

        provideContent {
            val appSettings by remember(appContext) {
                preferences.widgetAppSettingsFlow
            }.collectAsState(initial = initialSettings)

            val cachedRates by remember(appContext) {
                preferences.cachedCurrencyRatesFlow
            }.collectAsState(initial = initialCachedRates)

            val widgetPrefs = currentState<Preferences>()
            val sourceCurrency = widgetPrefs[KEY_SOURCE_CURRENCY] ?: DEFAULT_SOURCE_CURRENCY
            val targetCurrency = widgetPrefs[KEY_TARGET_CURRENCY] ?: DEFAULT_TARGET_CURRENCY
            val activeField = widgetPrefs[KEY_ACTIVE_FIELD] ?: FIELD_SOURCE

            val localizedContext = remember(appContext, appSettings.languageTag) {
                createLocalizedWidgetContext(appContext, appSettings.languageTag)
            }
            val themeStyle = remember(appContext, appSettings) {
                resolveWidgetThemeStyle(appContext, appSettings)
            }
            val performanceProfile = remember(appContext, appSettings) {
                CurrencyWidgetPerformancePolicy.resolveProfile(appContext, appSettings)
            }

            val resolvedState = resolveCurrencyDisplayState(
                localizedContext = localizedContext,
                widgetPrefs = widgetPrefs,
                cachedRates = cachedRates
            )
            val sourceAmount = resolvedState.sourceAmount
            val targetAmount = resolvedState.targetAmount
            val rateInfo = resolvedState.rateInfo
            val isOffline = resolvedState.isOffline
            val isError = resolvedState.isError

            CompositionLocalProvider(LocalContext provides localizedContext) {
                if (themeStyle.colorProviders != null) {
                    GlanceTheme(colors = themeStyle.colorProviders) {
                        CurrencyWidgetRoot(
                            context = localizedContext,
                            sourceCurrency = sourceCurrency,
                            targetCurrency = targetCurrency,
                            sourceAmount = sourceAmount,
                            targetAmount = targetAmount,
                            activeField = activeField,
                            rateInfo = rateInfo,
                            isOffline = isOffline,
                            isError = isError,
                            themeStyle = themeStyle,
                            performanceProfile = performanceProfile
                        )
                    }
                } else {
                    GlanceTheme {
                        CurrencyWidgetRoot(
                            context = localizedContext,
                            sourceCurrency = sourceCurrency,
                            targetCurrency = targetCurrency,
                            sourceAmount = sourceAmount,
                            targetAmount = targetAmount,
                            activeField = activeField,
                            rateInfo = rateInfo,
                            isOffline = isOffline,
                            isError = isError,
                            themeStyle = themeStyle,
                            performanceProfile = performanceProfile
                        )
                    }
                }
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val appWidgetManager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
        val expectedProvider = ComponentName(context, CurrencyWidgetReceiver::class.java)
        val providerInfo = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
        if (providerInfo == null || (providerInfo.provider != null && providerInfo.provider != expectedProvider)) {
            return
        }
        val fallbackViews = RemoteViews(context.packageName, R.layout.widget_currency_initial_layout)
        try {
            appWidgetManager.updateAppWidget(appWidgetId, fallbackViews)
        } catch (_: Throwable) {
        }
    }

    companion object {
        // Android 12+ RemoteViews(Map<SizeF, RemoteViews>) enforces MAX_INIT_VIEW_COUNT = 16.
        const val MAX_RESPONSIVE_SIZES = 16

        val SIZE_140X250 = DpSize(140.dp, 250.dp)
        val SIZE_140X330 = DpSize(140.dp, 330.dp)
        val SIZE_160X210 = DpSize(160.dp, 210.dp)
        val SIZE_160X280 = DpSize(160.dp, 280.dp)
        val SIZE_180X340 = DpSize(180.dp, 340.dp)
        val SIZE_212X305 = DpSize(212.dp, 305.dp)
        val SIZE_212X330 = DpSize(212.dp, 330.dp)
        val SIZE_250X370 = DpSize(250.dp, 370.dp)
        val SIZE_270X270 = DpSize(270.dp, 270.dp)
        val SIZE_280X420 = DpSize(280.dp, 420.dp)
        val SIZE_320X480 = DpSize(320.dp, 480.dp)
        val SIZE_295X165 = DpSize(295.dp, 165.dp)
        val SIZE_360X230 = DpSize(360.dp, 230.dp)
        val SIZE_440X290 = DpSize(440.dp, 290.dp)
        val SIZE_420X480 = DpSize(420.dp, 480.dp)

        val RESPONSIVE_TARGET_SIZES = setOf(
            SIZE_140X250,
            SIZE_140X330,
            SIZE_160X210,
            SIZE_160X280,
            SIZE_180X340,
            SIZE_212X305,
            SIZE_212X330,
            SIZE_250X370,
            SIZE_270X270,
            SIZE_280X420,
            SIZE_320X480,
            SIZE_295X165,
            SIZE_360X230,
            SIZE_440X290,
            SIZE_420X480
        )

        const val DEFAULT_SOURCE_CURRENCY = "EUR"
        const val DEFAULT_TARGET_CURRENCY = "USD"
        const val DEFAULT_SOURCE_AMOUNT = "100"
        const val FIELD_SOURCE = 0
        const val FIELD_TARGET = 1

        val KEY_SOURCE_CURRENCY = stringPreferencesKey("currency_widget_source_code")
        val KEY_TARGET_CURRENCY = stringPreferencesKey("currency_widget_target_code")
        val KEY_SOURCE_AMOUNT = stringPreferencesKey("currency_widget_source_amount")
        val KEY_TARGET_AMOUNT = stringPreferencesKey("currency_widget_target_amount")
        val KEY_ACTIVE_FIELD = intPreferencesKey("currency_widget_active_field")
        val KEY_RATE_INFO = stringPreferencesKey("currency_widget_rate_info")
        val KEY_IS_OFFLINE = booleanPreferencesKey("currency_widget_is_offline")
        val KEY_IS_ERROR = booleanPreferencesKey("currency_widget_is_error")
        val KEY_IS_LOADING = booleanPreferencesKey("currency_widget_is_loading")
        val KEY_RATES_FETCHED_AT = longPreferencesKey("currency_widget_rates_fetched_at")

        val PARAM_FIELD = ActionParameters.Key<Int>("currency_field")
        val PARAM_KEY = ActionParameters.Key<String>("currency_key")

        private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val widgetActionMutex = Mutex()
        private val DEFAULT_CONVERT_TOKEN_KEY = Any()
        private val convertRequestTokens = ConcurrentHashMap<Any, AtomicLong>()

        internal suspend fun <T> withSerializedWidgetAction(block: suspend () -> T): T =
            widgetActionMutex.withLock { block() }

        internal fun nextConvertRequestToken(widgetKey: Any = DEFAULT_CONVERT_TOKEN_KEY): Long =
            convertRequestTokens.computeIfAbsent(widgetKey) { AtomicLong(0L) }.incrementAndGet()

        internal fun isLatestConvertRequestToken(token: Long): Boolean =
            isLatestConvertRequestToken(DEFAULT_CONVERT_TOKEN_KEY, token)

        internal fun isLatestConvertRequestToken(widgetKey: Any, token: Long): Boolean =
            convertRequestTokens[widgetKey]?.get() == token

        internal fun resetConvertRequestTokenForTest() {
            convertRequestTokens.clear()
        }

        internal fun createOpenAppIntent(context: Context): Intent {
            val appContext = context.applicationContext ?: context
            return Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }

        internal suspend fun getValidGlanceIds(context: Context): List<GlanceId> {
            val appContext = context.applicationContext ?: context
            val appWidgetManager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull()
                ?: return emptyList()
            val expectedProvider = ComponentName(appContext, CurrencyWidgetReceiver::class.java)
            val boundIds = runCatching {
                appWidgetManager.getAppWidgetIds(expectedProvider).toSet()
            }.getOrDefault(emptySet())
            if (boundIds.isEmpty()) return emptyList()

            val glanceManager = GlanceAppWidgetManager(appContext)
            val glanceIds = runCatching {
                glanceManager.getGlanceIds(CurrencyWidget::class.java)
            }.getOrDefault(emptyList())

            return glanceIds.filter { glanceId ->
                val appWidgetId = runCatching { glanceManager.getAppWidgetId(glanceId) }.getOrNull()
                if (appWidgetId == null ||
                    appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID ||
                    appWidgetId !in boundIds
                ) {
                    return@filter false
                }
                val info = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
                info != null && (info.provider == null || info.provider == expectedProvider)
            }
        }

        suspend fun updateAllWidgets(context: Context, force: Boolean = true) {
            val appContext = context.applicationContext ?: context
            try {
                val settings = resolveWidgetActionSettings(appContext)
                val profile = CurrencyWidgetPerformancePolicy.resolveProfile(appContext, settings)
                if (CurrencyWidgetPerformancePolicy.shouldSkipPassiveUpdate(profile, force = force)) {
                    return
                }
                val validIds = getValidGlanceIds(appContext)
                if (validIds.isEmpty()) return
                val widget = CurrencyWidget()
                validIds.forEach { glanceId ->
                    try {
                        widget.update(appContext, glanceId)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }

        fun requestUpdateAll(context: Context, force: Boolean = true) {
            val appContext = context.applicationContext ?: context
            widgetUpdateScope.launch {
                updateAllWidgets(appContext, force = force)
            }
        }

        suspend fun resetAllWidgets(context: Context) {
            val appContext = context.applicationContext ?: context
            try {
                val validIds = getValidGlanceIds(appContext)
                if (validIds.isEmpty()) return
                val widget = CurrencyWidget()
                validIds.forEach { glanceId ->
                    try {
                        updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                            prefs.toMutablePreferences().apply {
                                clear()
                            }
                        }
                        widget.update(appContext, glanceId)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }
}

internal object CurrencyWidgetPerformancePolicy {
    const val LOW_END_PASSIVE_UPDATE_COOLDOWN_MS = 60_000L
    const val MID_RANGE_PASSIVE_UPDATE_COOLDOWN_MS = 15_000L
    const val HIGH_END_PASSIVE_UPDATE_COOLDOWN_MS = 0L

    const val LOW_END_CACHE_FRESH_MS = 6L * 60L * 60L * 1000L
    const val MID_RANGE_CACHE_FRESH_MS = 2L * 60L * 60L * 1000L
    const val HIGH_END_CACHE_FRESH_MS = 30L * 60L * 1000L

    private val lastPassiveUpdateMillis = AtomicLong(0L)
    private val lastQuickCalcPassiveUpdateMillis = AtomicLong(0L)

    fun resolveProfile(context: Context, settings: WidgetAppSettings): PerformanceProfileState {
        val hardwareTier = PerformanceManager.detectHardwareTier(context)
        val effectiveApi = if (settings.simulatedApiEnabled) {
            settings.simulatedApiLevel
        } else {
            Build.VERSION.SDK_INT
        }
        return PerformanceManager.resolveProfile(
            hardwareTier = hardwareTier,
            isManualOverride = settings.performanceOverrideEnabled,
            manualTier = settings.performanceManualTier ?: hardwareTier,
            effectiveApiLevel = effectiveApi
        )
    }

    fun minPassiveUpdateCooldownMs(profile: PerformanceProfileState): Long = when {
        profile.effectiveTier == PerformanceTier.LOW_END || profile.isForcedLowEndByApi ->
            LOW_END_PASSIVE_UPDATE_COOLDOWN_MS
        profile.effectiveTier == PerformanceTier.MID_RANGE ->
            MID_RANGE_PASSIVE_UPDATE_COOLDOWN_MS
        else -> HIGH_END_PASSIVE_UPDATE_COOLDOWN_MS
    }

    fun minBackgroundSyncHours(profile: PerformanceProfileState, requestedHours: Int): Int {
        val clamped = requestedHours.coerceIn(1, 24)
        return when {
            profile.effectiveTier == PerformanceTier.LOW_END || profile.isForcedLowEndByApi ->
                clamped.coerceAtLeast(12)
            profile.effectiveTier == PerformanceTier.MID_RANGE ->
                clamped.coerceAtLeast(4)
            else -> clamped
        }
    }

    fun cacheFreshnessWindowMs(profile: PerformanceProfileState): Long = when {
        profile.effectiveTier == PerformanceTier.LOW_END || profile.isForcedLowEndByApi ->
            LOW_END_CACHE_FRESH_MS
        profile.effectiveTier == PerformanceTier.MID_RANGE ->
            MID_RANGE_CACHE_FRESH_MS
        else -> HIGH_END_CACHE_FRESH_MS
    }

    fun shouldSimplifyGlass(profile: PerformanceProfileState): Boolean =
        profile.effectiveTier == PerformanceTier.LOW_END || profile.isForcedLowEndByApi

    fun shouldSkipPassiveUpdate(
        profile: PerformanceProfileState,
        nowMs: Long = System.currentTimeMillis(),
        force: Boolean = false
    ): Boolean = shouldSkipWithCounter(lastPassiveUpdateMillis, profile, nowMs, force)

    fun shouldSkipQuickCalcPassiveUpdate(
        profile: PerformanceProfileState,
        nowMs: Long = System.currentTimeMillis(),
        force: Boolean = false
    ): Boolean = shouldSkipWithCounter(lastQuickCalcPassiveUpdateMillis, profile, nowMs, force)

    private fun shouldSkipWithCounter(
        counter: AtomicLong,
        profile: PerformanceProfileState,
        nowMs: Long,
        force: Boolean
    ): Boolean {
        if (force) {
            counter.set(nowMs)
            return false
        }
        val cooldownMs = minPassiveUpdateCooldownMs(profile)
        if (cooldownMs <= 0L) {
            counter.set(nowMs)
            return false
        }
        val previous = counter.get()
        if (previous > 0L && (nowMs - previous) in 0L until cooldownMs) {
            return true
        }
        counter.set(nowMs)
        return false
    }

    internal fun resetCooldownForTest() {
        lastPassiveUpdateMillis.set(0L)
        lastQuickCalcPassiveUpdateMillis.set(0L)
    }
}

internal data class ResolvedCurrencyDisplayState(
    val sourceAmount: String,
    val targetAmount: String,
    val rateInfo: String,
    val isOffline: Boolean,
    val isError: Boolean
)

internal fun resolveCurrencyDisplayState(
    localizedContext: Context,
    widgetPrefs: Preferences,
    cachedRates: CachedCurrencyRates?
): ResolvedCurrencyDisplayState {
    val sourceCurrency = widgetPrefs[CurrencyWidget.KEY_SOURCE_CURRENCY]
        ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
    val targetCurrency = widgetPrefs[CurrencyWidget.KEY_TARGET_CURRENCY]
        ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
    val rawSourceAmount = widgetPrefs[CurrencyWidget.KEY_SOURCE_AMOUNT]
        ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
    val rawTargetAmount = widgetPrefs[CurrencyWidget.KEY_TARGET_AMOUNT]
    val activeField = widgetPrefs[CurrencyWidget.KEY_ACTIVE_FIELD]
        ?: CurrencyWidget.FIELD_SOURCE
    val storedIsOffline = widgetPrefs[CurrencyWidget.KEY_IS_OFFLINE] ?: false
    val storedIsError = widgetPrefs[CurrencyWidget.KEY_IS_ERROR] ?: false
    val isLoading = widgetPrefs[CurrencyWidget.KEY_IS_LOADING] ?: false
    val storedRatesFetchedAt = widgetPrefs[CurrencyWidget.KEY_RATES_FETCHED_AT] ?: 0L

    val cachedRateMap = cachedRates?.rates.orEmpty()
    val cachedRatesFetchedAt = cachedRates?.fetchedAtMillis ?: 0L
    val hasNewerCachedRates = cachedRateMap.isNotEmpty() && cachedRatesFetchedAt > storedRatesFetchedAt
    val cacheWasCleared = cachedRateMap.isEmpty() && storedRatesFetchedAt > 0L
    val isOffline = if (hasNewerCachedRates || cacheWasCleared || isLoading) false else storedIsOffline
    val isError = if (hasNewerCachedRates || cacheWasCleared || isLoading) false else storedIsError

    val displayLocale = resolveContextLocale(localizedContext)
    val sourceAmount: String
    val targetAmount: String
    if (cachedRateMap.isNotEmpty() && !isError) {
        if (activeField == CurrencyWidget.FIELD_SOURCE) {
            sourceAmount = rawSourceAmount
            targetAmount = CurrencyWidgetHelper.computeCurrencyConversion(
                amountText = rawSourceAmount,
                fromCurrency = sourceCurrency,
                toCurrency = targetCurrency,
                rates = cachedRateMap,
                locale = displayLocale
            ) ?: rawTargetAmount ?: "—"
        } else {
            val effectiveTarget = rawTargetAmount ?: "—"
            targetAmount = effectiveTarget
            sourceAmount = CurrencyWidgetHelper.computeCurrencyConversion(
                amountText = effectiveTarget,
                fromCurrency = targetCurrency,
                toCurrency = sourceCurrency,
                rates = cachedRateMap,
                locale = displayLocale
            ) ?: rawSourceAmount
        }
    } else if (activeField == CurrencyWidget.FIELD_SOURCE) {
        sourceAmount = rawSourceAmount
        targetAmount = if (cacheWasCleared) "—" else rawTargetAmount ?: "—"
    } else {
        sourceAmount = if (cacheWasCleared) "—" else rawSourceAmount
        targetAmount = rawTargetAmount ?: "—"
    }

    val rateInfo = when {
        isLoading -> resolveWidgetString(localizedContext, R.string.widget_currency_loading)
        isError -> widgetPrefs[CurrencyWidget.KEY_RATE_INFO]
            ?.takeIf { it.isNotBlank() }
            ?: resolveWidgetString(localizedContext, R.string.widget_currency_error)
        isOffline -> resolveWidgetString(
            localizedContext,
            R.string.widget_currency_offline,
            cachedRates?.date?.ifBlank { "—" } ?: "—"
        )
        cachedRateMap.isNotEmpty() -> {
            val unitRate = CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, cachedRateMap)
            if (unitRate != null) {
                "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(unitRate, displayLocale)} $targetCurrency"
            } else {
                resolveWidgetString(localizedContext, R.string.widget_currency_name)
            }
        }
        cacheWasCleared -> resolveWidgetString(localizedContext, R.string.widget_currency_name)
        else -> widgetPrefs[CurrencyWidget.KEY_RATE_INFO]
            ?.takeIf { it.isNotBlank() }
            ?: resolveWidgetString(localizedContext, R.string.widget_currency_name)
    }

    return ResolvedCurrencyDisplayState(
        sourceAmount = sourceAmount,
        targetAmount = targetAmount,
        rateInfo = rateInfo,
        isOffline = isOffline,
        isError = isError
    )
}

internal data class ConvertCacheDecision(
    val forceRefresh: Boolean,
    val freshCachedRates: CachedCurrencyRates?
)

internal fun resolveConvertCacheDecision(
    cachedRates: CachedCurrencyRates?,
    hadError: Boolean,
    nowMs: Long,
    cacheFreshWindowMs: Long
): ConvertCacheDecision {
    val cacheAgeMs = cachedRates?.let { nowMs - it.fetchedAtMillis } ?: Long.MAX_VALUE
    val cacheMissingOrStale = cachedRates == null ||
        cachedRates.rates.isEmpty() ||
        cacheAgeMs !in 0L until cacheFreshWindowMs
    val forceRefresh = hadError || cacheMissingOrStale
    val freshCachedRates = cachedRates?.takeIf { !forceRefresh }
    return ConvertCacheDecision(
        forceRefresh = forceRefresh,
        freshCachedRates = freshCachedRates
    )
}

internal fun applyCurrencyConversionToWidgetPrefs(
    prefs: MutablePreferences,
    activeField: Int,
    sourceAmount: String,
    rawTargetAmount: String?,
    sourceCurrency: String,
    targetCurrency: String,
    rates: Map<String, Double>,
    locale: Locale = Locale.getDefault()
) {
    val validTarget = rawTargetAmount?.takeIf { it.isNotBlank() && it != "—" }
    if (activeField == CurrencyWidget.FIELD_SOURCE || validTarget == null) {
        prefs[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
            amountText = sourceAmount,
            fromCurrency = sourceCurrency,
            toCurrency = targetCurrency,
            rates = rates,
            locale = locale
        ) ?: "—"
    } else {
        prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
            amountText = validTarget,
            fromCurrency = targetCurrency,
            toCurrency = sourceCurrency,
            rates = rates,
            locale = locale
        ) ?: "—"
    }
}

internal fun applyResolvedCurrencyRateStatus(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    localizedContext: Context,
    sourceCurrency: String,
    targetCurrency: String,
    rates: Map<String, Double>,
    isOffline: Boolean,
    rateDate: String,
    fetchedAtMillis: Long
) {
    val rate = CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, rates)
    if (rate != null) {
        prefs[CurrencyWidget.KEY_IS_OFFLINE] = isOffline
        prefs[CurrencyWidget.KEY_RATES_FETCHED_AT] = fetchedAtMillis
        prefs[CurrencyWidget.KEY_RATE_INFO] = if (isOffline) {
            resolveWidgetString(
                localizedContext,
                R.string.widget_currency_offline,
                rateDate.ifBlank { "—" }
            )
        } else {
            "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(rate, resolveContextLocale(localizedContext))} $targetCurrency"
        }
    } else {
        prefs[CurrencyWidget.KEY_IS_OFFLINE] = false
        prefs[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
        prefs[CurrencyWidget.KEY_RATE_INFO] =
            resolveWidgetString(localizedContext, R.string.widget_currency_name)
    }
}

internal fun applyCancelledConversionFallback(
    prefs: Preferences,
    localizedContext: Context,
    cachedRates: CachedCurrencyRates?
): Preferences {
    val sourceCurrency = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY]
        ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
    val targetCurrency = prefs[CurrencyWidget.KEY_TARGET_CURRENCY]
        ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
    val rates = cachedRates?.rates.orEmpty()
    val wasOffline = prefs[CurrencyWidget.KEY_IS_OFFLINE] ?: false
    val storedFetchedAt = prefs[CurrencyWidget.KEY_RATES_FETCHED_AT] ?: 0L
    val isOffline = resolveEffectiveWidgetOfflineState(wasOffline, storedFetchedAt, cachedRates)

    return prefs.toMutablePreferences().apply {
        this[CurrencyWidget.KEY_IS_LOADING] = false
        this[CurrencyWidget.KEY_IS_ERROR] = false
        if (rates.isNotEmpty()) {
            applyResolvedCurrencyRateStatus(
                prefs = this,
                localizedContext = localizedContext,
                sourceCurrency = sourceCurrency,
                targetCurrency = targetCurrency,
                rates = rates,
                isOffline = isOffline,
                rateDate = cachedRates?.date.orEmpty(),
                fetchedAtMillis = cachedRates?.fetchedAtMillis ?: 0L
            )
        } else {
            this[CurrencyWidget.KEY_IS_OFFLINE] = false
            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
            this[CurrencyWidget.KEY_RATE_INFO] = ""
        }
    }
}

internal object CurrencyWidgetHelper {
    const val MAX_INPUT_LENGTH = 12

    val SUPPORTED_CURRENCIES: List<String> = listOf(
        "EUR", "USD", "GBP", "CHF", "JPY", "CAD", "AUD", "CNY", "PLN", "SEK", "NOK", "INR"
    )

    fun cycleCurrencyCode(current: String, other: String): String {
        val normalizedCurrent = current.uppercase(Locale.ROOT)
        val normalizedOther = other.uppercase(Locale.ROOT)
        val currentIndex = SUPPORTED_CURRENCIES.indexOf(normalizedCurrent)
        val startIndex = if (currentIndex >= 0) currentIndex else 0
        for (offset in 1..SUPPORTED_CURRENCIES.size) {
            val candidate = SUPPORTED_CURRENCIES[(startIndex + offset) % SUPPORTED_CURRENCIES.size]
            if (candidate != normalizedOther || SUPPORTED_CURRENCIES.size < 2) {
                return candidate
            }
        }
        return normalizedCurrent
    }

    fun applyKeypadToken(currentValue: String, token: String): String {
        val raw = currentValue.trim()
        val sanitized = if (raw.contains('E') || raw.contains('e')) "—" else raw
        return when (token) {
            "C" -> "0"
            "DEL" -> {
                if (sanitized.isEmpty() || sanitized == "—" || sanitized.length <= 1) {
                    "0"
                } else {
                    sanitized.dropLast(1)
                }
            }
            "," -> {
                val base = if (sanitized.isEmpty() || sanitized == "—") "0" else sanitized
                if (base.contains(',') || base.contains('.')) {
                    base
                } else if (base.length >= MAX_INPUT_LENGTH) {
                    base
                } else {
                    "$base,"
                }
            }
            "00" -> {
                when {
                    sanitized.isEmpty() || sanitized == "0" || sanitized == "—" -> "0"
                    sanitized.length >= MAX_INPUT_LENGTH -> sanitized
                    else -> (sanitized + "00").take(MAX_INPUT_LENGTH)
                }
            }
            else -> {
                if (token.length != 1 || !token[0].isDigit()) return sanitized
                if (sanitized.isEmpty() || sanitized == "0" || sanitized == "—") {
                    token
                } else if (sanitized.length >= MAX_INPUT_LENGTH) {
                    sanitized
                } else {
                    sanitized + token
                }
            }
        }
    }

    fun parseAmount(raw: String): Double? {
        val cleaned = raw.trim().replace(",", ".")
        if (cleaned.isEmpty() || cleaned == "." || cleaned == "—") return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return parsed.takeIf { it.isFinite() && it >= 0.0 }
    }

    fun formatAmount(value: Double, currencyCode: String, locale: Locale = Locale.GERMANY): String {
        if (!value.isFinite() || value < 0.0) return "—"
        if (value == 0.0) return "0"
        val symbols = DecimalFormatSymbols(locale)
        val absValue = abs(value)
        if (absValue < 0.000001) {
            return DecimalFormat("0.####E0", symbols).format(value)
        }
        val pattern = when {
            absValue < 0.0001 -> "0.######"
            absValue < 1.0 -> "0.####"
            else -> "0.##"
        }
        return DecimalFormat(pattern, symbols).format(value)
    }

    fun formatRate(rate: Double, locale: Locale = Locale.GERMANY): String {
        if (!rate.isFinite() || rate <= 0.0) return "—"
        val symbols = DecimalFormatSymbols(locale)
        val pattern = if (abs(rate) < 0.01) "0.######" else "0.####"
        return DecimalFormat(pattern, symbols).format(rate)
    }

    fun computeCurrencyConversion(
        amountText: String,
        fromCurrency: String,
        toCurrency: String,
        rates: Map<String, Double>,
        locale: Locale = Locale.GERMANY
    ): String? {
        val amount = parseAmount(amountText) ?: return null
        val converted = CurrencyRepository.convertCurrency(amount, fromCurrency, toCurrency, rates)
            ?: return null
        return formatAmount(converted, toCurrency, locale)
    }
}

internal fun resolveContextLocale(context: Context): Locale {
    val locales = context.resources.configuration.locales
    return if (!locales.isEmpty) locales[0] ?: Locale.getDefault() else Locale.getDefault()
}

internal data class ScaledCurrencyWidgetSpec(
    val isHorizontalSplit: Boolean,
    val containerWidth: Dp,
    val containerHeight: Dp,
    val containerCornerRadius: Dp,
    val paddingHorizontal: Dp,
    val paddingVertical: Dp,
    val contentWidth: Dp,
    val keypadWidth: Dp,
    val headerHeight: Dp,
    val headerGap: Dp,
    val openBadgeSize: Dp,
    val openIconSize: Dp,
    val openIconGap: Dp,
    val statusTextWidth: Dp,
    val statusFontSize: TextUnit,
    val cardHeight: Dp,
    val cardCornerRadius: Dp,
    val cardPaddingHorizontal: Dp,
    val cardGap: Dp,
    val badgeWidth: Dp,
    val badgeHeight: Dp,
    val badgeCornerRadius: Dp,
    val badgeGap: Dp,
    val amountTextWidth: Dp,
    val badgeFontSize: TextUnit,
    val amountFontSize: TextUnit,
    val sectionGap: Dp,
    val buttonSize: Dp,
    val buttonWidth: Dp,
    val buttonHeight: Dp,
    val buttonCornerRadius: Dp,
    val buttonGap: Dp,
    val buttonFontSize: TextUnit,
    val convertIconSize: Dp
)

internal object CurrencyWidgetBaseGeometry {
    const val BASE_WIDTH = 212f
    const val BASE_HEIGHT = 330f
}

internal fun resolveScaledCurrencyWidgetSpec(size: DpSize): ScaledCurrencyWidgetSpec {
    val safeW = if (size.width.value.isFinite() && size.width > 0.dp) size.width.value else CurrencyWidgetBaseGeometry.BASE_WIDTH
    val safeH = if (size.height.value.isFinite() && size.height > 0.dp) size.height.value else CurrencyWidgetBaseGeometry.BASE_HEIGHT

    val containerCornerVal = (minOf(safeW, safeH) * 0.115f).coerceIn(18f, 32f)
    val isHorizontalSplit = safeW >= 290f && (safeW / safeH) >= 1.38f

    if (isHorizontalSplit) {
        val paddingHVal = (safeW * 0.030f).coerceIn(9f, 18f)
        val paddingVVal = (safeH * 0.052f).coerceIn(8f, 16f)
        val sectionGapVal = (safeW * 0.028f).coerceIn(8f, 16f)
        val innerW = (safeW - (paddingHVal * 2f)).coerceAtLeast(140f)
        val innerH = (safeH - (paddingVVal * 2f)).coerceAtLeast(100f)

        val leftPaneW = ((innerW - sectionGapVal) * 0.43f).coerceAtLeast(118f)
        val rightPaneW = (innerW - sectionGapVal - leftPaneW).coerceAtLeast(106f)

        val openBadgeSizeVal = (minOf(safeW, safeH) * 0.088f).coerceIn(18f, 26f)
        val openIconSizeVal = (openBadgeSizeVal * 0.56f).coerceIn(10f, 15f)
        val openIconGapVal = 6f
        val headerHeightVal = maxOf(openBadgeSizeVal, (innerH * 0.14f).coerceIn(20f, 26f))
        val headerGapVal = (innerH * 0.03f).coerceIn(4f, 8f)
        val cardGapVal = (innerH * 0.035f).coerceIn(4f, 10f)
        val cardHeightVal = ((innerH - headerHeightVal - headerGapVal - cardGapVal) / 2f)
            .coerceIn(34f, 84f)

        val buttonGapVal = (minOf(rightPaneW, innerH) * 0.034f).coerceIn(3f, 8f)
        val buttonWVal = ((rightPaneW - (buttonGapVal * 3f)) / 4f).coerceAtLeast(20f)
        val maxButtonHVal = ((innerH - (buttonGapVal * 3f)) / 4f).coerceAtLeast(20f)
        val circleSizeVal = minOf(buttonWVal, maxButtonHVal)

        val statusTextWidthVal = (leftPaneW - openBadgeSizeVal - openIconGapVal).coerceAtLeast(40f)

        val cardPaddingHVal = (leftPaneW * 0.044f).coerceIn(6f, 12f)
        val badgeWidthVal = (leftPaneW * 0.41f).coerceIn(50f, 78f)
        val badgeHeightVal = (cardHeightVal * 0.62f).coerceIn(22f, 34f)
        val badgeGapVal = (leftPaneW * 0.03f).coerceIn(4f, 8f)
        val amountTextWidthVal = (leftPaneW - (cardPaddingHVal * 2f) - badgeWidthVal - badgeGapVal)
            .coerceAtLeast(28f)

        return ScaledCurrencyWidgetSpec(
            isHorizontalSplit = true,
            containerWidth = safeW.dp,
            containerHeight = safeH.dp,
            containerCornerRadius = containerCornerVal.dp,
            paddingHorizontal = paddingHVal.dp,
            paddingVertical = paddingVVal.dp,
            contentWidth = leftPaneW.dp,
            keypadWidth = rightPaneW.dp,
            headerHeight = headerHeightVal.dp,
            headerGap = headerGapVal.dp,
            openBadgeSize = openBadgeSizeVal.dp,
            openIconSize = openIconSizeVal.dp,
            openIconGap = openIconGapVal.dp,
            statusTextWidth = statusTextWidthVal.dp,
            statusFontSize = minOf(headerHeightVal * 0.48f, leftPaneW * 0.072f).coerceIn(9f, 13f).sp,
            cardHeight = cardHeightVal.dp,
            cardCornerRadius = (minOf(leftPaneW, cardHeightVal) * 0.34f).coerceIn(14f, 22f).dp,
            cardPaddingHorizontal = cardPaddingHVal.dp,
            cardGap = cardGapVal.dp,
            badgeWidth = badgeWidthVal.dp,
            badgeHeight = badgeHeightVal.dp,
            badgeCornerRadius = (badgeHeightVal / 2f).dp,
            badgeGap = badgeGapVal.dp,
            amountTextWidth = amountTextWidthVal.dp,
            badgeFontSize = (badgeHeightVal * 0.42f).coerceIn(9.5f, 13.5f).sp,
            amountFontSize = minOf(cardHeightVal * 0.36f, amountTextWidthVal * 0.24f).coerceIn(12f, 24f).sp,
            sectionGap = sectionGapVal.dp,
            buttonSize = circleSizeVal.dp,
            buttonWidth = circleSizeVal.dp,
            buttonHeight = circleSizeVal.dp,
            buttonCornerRadius = (circleSizeVal / 2f).dp,
            buttonGap = buttonGapVal.dp,
            buttonFontSize = (circleSizeVal * 0.42f).coerceIn(10f, 22f).sp,
            convertIconSize = (circleSizeVal * 0.46f).coerceIn(13f, 24f).dp
        )
    }

    val paddingHVal = (safeW * 0.048f).coerceIn(8f, 18f)
    val paddingVVal = (safeH * 0.036f).coerceIn(8f, 18f)
    val contentWidthVal = (safeW - (paddingHVal * 2f)).coerceAtLeast(90f)
    val innerH = (safeH - (paddingVVal * 2f)).coerceAtLeast(110f)

    val openBadgeSizeVal = (minOf(safeW, safeH) * 0.088f).coerceIn(19f, 26f)
    val openIconSizeVal = (openBadgeSizeVal * 0.56f).coerceIn(10.5f, 15f)
    val openIconGapVal = (contentWidthVal * 0.028f).coerceIn(4f, 8f)
    val headerHeightVal = maxOf(openBadgeSizeVal, (innerH * 0.072f).coerceIn(20f, 26f))
    val headerGapVal = (innerH * 0.018f).coerceIn(4f, 8f)
    val cardGapVal = (innerH * 0.020f).coerceIn(4f, 9f)
    val sectionGapVal = (innerH * 0.026f).coerceIn(6f, 12f)
    val buttonGapVal = (contentWidthVal * 0.036f).coerceIn(4f, 9f)
    val buttonWVal = ((contentWidthVal - (buttonGapVal * 3f)) / 4f).coerceAtLeast(20f)

    val minCardH = (innerH * 0.145f).coerceIn(32f, 70f)
    val availKeypadH = (innerH - headerHeightVal - headerGapVal - (minCardH * 2f) - cardGapVal - sectionGapVal)
        .coerceAtLeast(88f)
    val maxButtonHVal = ((availKeypadH - (buttonGapVal * 3f)) / 4f).coerceAtLeast(20f)
    // Strict 1:1 circular keypad buttons (never stretched capsules)
    val circleSizeVal = minOf(buttonWVal, maxButtonHVal)
    val keypadH = (circleSizeVal * 4f) + (buttonGapVal * 3f)
    val cardHeightVal = ((innerH - headerHeightVal - headerGapVal - cardGapVal - sectionGapVal - keypadH) / 2f)
        .coerceIn(32f, 84f)

    val statusTextWidthVal = (contentWidthVal - openBadgeSizeVal - openIconGapVal).coerceAtLeast(36f)

    val cardPaddingHVal = (contentWidthVal * 0.038f).coerceIn(6f, 14f)
    val badgeWidthVal = (contentWidthVal * 0.36f).coerceIn(54f, 86f)
    val badgeHeightVal = (cardHeightVal * 0.64f).coerceIn(22f, 36f)
    val badgeGapVal = (contentWidthVal * 0.028f).coerceIn(5f, 10f)
    val amountTextWidthVal = (contentWidthVal - (cardPaddingHVal * 2f) - badgeWidthVal - badgeGapVal)
        .coerceAtLeast(24f)

    return ScaledCurrencyWidgetSpec(
        isHorizontalSplit = false,
        containerWidth = safeW.dp,
        containerHeight = safeH.dp,
        containerCornerRadius = containerCornerVal.dp,
        paddingHorizontal = paddingHVal.dp,
        paddingVertical = paddingVVal.dp,
        contentWidth = contentWidthVal.dp,
        keypadWidth = contentWidthVal.dp,
        headerHeight = headerHeightVal.dp,
        headerGap = headerGapVal.dp,
        openBadgeSize = openBadgeSizeVal.dp,
        openIconSize = openIconSizeVal.dp,
        openIconGap = openIconGapVal.dp,
        statusTextWidth = statusTextWidthVal.dp,
        statusFontSize = minOf(headerHeightVal * 0.48f, contentWidthVal * 0.056f).coerceIn(9f, 13.5f).sp,
        cardHeight = cardHeightVal.dp,
        cardCornerRadius = (minOf(contentWidthVal, cardHeightVal) * 0.34f).coerceIn(14f, 22f).dp,
        cardPaddingHorizontal = cardPaddingHVal.dp,
        cardGap = cardGapVal.dp,
        badgeWidth = badgeWidthVal.dp,
        badgeHeight = badgeHeightVal.dp,
        badgeCornerRadius = (badgeHeightVal / 2f).dp,
        badgeGap = badgeGapVal.dp,
        amountTextWidth = amountTextWidthVal.dp,
        badgeFontSize = (badgeHeightVal * 0.42f).coerceIn(9.5f, 14f).sp,
        amountFontSize = minOf(cardHeightVal * 0.38f, contentWidthVal * 0.105f).coerceIn(13f, 24f).sp,
        sectionGap = sectionGapVal.dp,
        buttonSize = circleSizeVal.dp,
        buttonWidth = circleSizeVal.dp,
        buttonHeight = circleSizeVal.dp,
        buttonCornerRadius = (circleSizeVal / 2f).dp,
        buttonGap = buttonGapVal.dp,
        buttonFontSize = (circleSizeVal * 0.42f).coerceIn(10f, 24f).sp,
        convertIconSize = (circleSizeVal * 0.46f).coerceIn(13f, 26f).dp
    )
}

@Composable
internal fun CurrencyWidgetRoot(
    context: Context,
    sourceCurrency: String,
    targetCurrency: String,
    sourceAmount: String,
    targetAmount: String,
    activeField: Int,
    rateInfo: String,
    isOffline: Boolean,
    isError: Boolean,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState = PerformanceManager.resolveProfile(
        hardwareTier = PerformanceTier.HIGH_END,
        isManualOverride = false,
        manualTier = PerformanceTier.HIGH_END,
        effectiveApiLevel = Build.VERSION.SDK_INT
    )
) {
    val spec = resolveScaledCurrencyWidgetSpec(LocalSize.current)
    val openAppAction = actionStartActivity(CurrencyWidget.createOpenAppIntent(context))
    val statusColor = when {
        isError -> themeStyle.errorTextColor
        isOffline -> themeStyle.offlineTextColor
        else -> themeStyle.headerTextColor
    }

    WidgetGlassContainer(
        cornerRadius = spec.containerCornerRadius,
        paddingHorizontal = spec.paddingHorizontal,
        paddingVertical = spec.paddingVertical,
        themeStyle = themeStyle,
        performanceProfile = performanceProfile
    ) {
        if (spec.isHorizontalSplit) {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.width(spec.contentWidth).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CurrencyHeaderRow(
                        context = context,
                        rateInfo = rateInfo,
                        statusColor = statusColor,
                        spec = spec,
                        themeStyle = themeStyle,
                        openAppAction = openAppAction,
                        modifier = GlanceModifier.fillMaxWidth().height(spec.headerHeight)
                    )
                    Spacer(modifier = GlanceModifier.height(spec.headerGap))
                    CurrencyFieldRow(
                        context = context,
                        fieldIndex = CurrencyWidget.FIELD_SOURCE,
                        currencyCode = sourceCurrency,
                        amount = sourceAmount,
                        isActive = activeField == CurrencyWidget.FIELD_SOURCE,
                        spec = spec,
                        themeStyle = themeStyle,
                        performanceProfile = performanceProfile,
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.height(spec.cardGap))
                    CurrencyFieldRow(
                        context = context,
                        fieldIndex = CurrencyWidget.FIELD_TARGET,
                        currencyCode = targetCurrency,
                        amount = targetAmount,
                        isActive = activeField == CurrencyWidget.FIELD_TARGET,
                        spec = spec,
                        themeStyle = themeStyle,
                        performanceProfile = performanceProfile,
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                    )
                }

                Spacer(modifier = GlanceModifier.width(spec.sectionGap))

                CurrencyKeypadGrid(
                    context = context,
                    spec = spec,
                    themeStyle = themeStyle,
                    performanceProfile = performanceProfile,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
            }
        } else {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CurrencyHeaderRow(
                    context = context,
                    rateInfo = rateInfo,
                    statusColor = statusColor,
                    spec = spec,
                    themeStyle = themeStyle,
                    openAppAction = openAppAction,
                    modifier = GlanceModifier.fillMaxWidth().height(spec.headerHeight)
                )

                Spacer(modifier = GlanceModifier.height(spec.headerGap))

                CurrencyFieldRow(
                    context = context,
                    fieldIndex = CurrencyWidget.FIELD_SOURCE,
                    currencyCode = sourceCurrency,
                    amount = sourceAmount,
                    isActive = activeField == CurrencyWidget.FIELD_SOURCE,
                    spec = spec,
                    themeStyle = themeStyle,
                    performanceProfile = performanceProfile,
                    modifier = GlanceModifier.fillMaxWidth().height(spec.cardHeight)
                )

                Spacer(modifier = GlanceModifier.height(spec.cardGap))

                CurrencyFieldRow(
                    context = context,
                    fieldIndex = CurrencyWidget.FIELD_TARGET,
                    currencyCode = targetCurrency,
                    amount = targetAmount,
                    isActive = activeField == CurrencyWidget.FIELD_TARGET,
                    spec = spec,
                    themeStyle = themeStyle,
                    performanceProfile = performanceProfile,
                    modifier = GlanceModifier.fillMaxWidth().height(spec.cardHeight)
                )

                Spacer(modifier = GlanceModifier.height(spec.sectionGap))

                CurrencyKeypadGrid(
                    context = context,
                    spec = spec,
                    themeStyle = themeStyle,
                    performanceProfile = performanceProfile,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                )
            }
        }
    }
}

@Composable
private fun CurrencyHeaderRow(
    context: Context,
    rateInfo: String,
    statusColor: androidx.glance.unit.ColorProvider,
    spec: ScaledCurrencyWidgetSpec,
    themeStyle: WidgetThemeStyle,
    openAppAction: androidx.glance.action.Action,
    modifier: GlanceModifier
) {
    Row(
        modifier = modifier.clickable(openAppAction),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetOpenAppPill(
            context = context,
            badgeSize = spec.openBadgeSize,
            iconSize = spec.openIconSize,
            themeStyle = themeStyle
        )
        Spacer(modifier = GlanceModifier.width(spec.openIconGap))
        Text(
            text = rateInfo,
            style = TextStyle(
                color = statusColor,
                fontSize = spec.statusFontSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End
            ),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1
        )
    }
}

@Composable
private fun CurrencyFieldRow(
    context: Context,
    fieldIndex: Int,
    currencyCode: String,
    amount: String,
    isActive: Boolean,
    spec: ScaledCurrencyWidgetSpec,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    modifier: GlanceModifier
) {
    val amountTextColor = if (isActive) themeStyle.primaryTextColor else themeStyle.inactiveAmountTextColor
    val currencyFullName = currencyLabelResId(currencyCode)?.let { resolveWidgetString(context, it) }
        ?: currencyCode.uppercase(Locale.ROOT)
    val cycleDescription = resolveWidgetString(
        context,
        R.string.widget_currency_cycle_currency,
        "$currencyCode ($currencyFullName)"
    )
    val tapSelectDescription = resolveWidgetString(context, R.string.widget_currency_tap_select)

    WidgetGlassSurfaceCard(
        modifier = modifier,
        cornerRadius = spec.cardCornerRadius,
        themeStyle = themeStyle,
        performanceProfile = performanceProfile,
        isActive = isActive,
        paddingHorizontal = spec.cardPaddingHorizontal
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetStatusBadgePill(
                text = "$currencyCode ↻",
                width = spec.badgeWidth,
                height = spec.badgeHeight,
                cornerRadius = spec.badgeCornerRadius,
                fontSize = spec.badgeFontSize,
                isActive = isActive,
                themeStyle = themeStyle,
                action = actionRunCallback<CycleCurrencyAction>(
                    actionParametersOf(CurrencyWidget.PARAM_FIELD to fieldIndex)
                ),
                contentDescriptionText = cycleDescription
            )

            Spacer(modifier = GlanceModifier.width(spec.badgeGap))

            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .semantics { contentDescription = tapSelectDescription }
                    .clickable(
                        actionRunCallback<SelectCurrencyFieldAction>(
                            actionParametersOf(CurrencyWidget.PARAM_FIELD to fieldIndex)
                        )
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = if (isActive) "• $amount" else amount,
                    style = TextStyle(
                        color = amountTextColor,
                        fontSize = spec.amountFontSize,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

private data class CurrencyKeypadKeySpec(
    val label: String,
    val token: String,
    val kind: CurrencyKeyKind,
    val contentDescription: String? = null
)

@Composable
private fun CurrencyKeypadGrid(
    context: Context,
    spec: ScaledCurrencyWidgetSpec,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    modifier: GlanceModifier
) {
    val convertLabel = resolveWidgetString(context, R.string.widget_currency_convert)
    val delDescription = resolveWidgetString(context, R.string.widget_currency_del)
    val clearDescription = resolveWidgetString(context, R.string.widget_currency_clear)
    val swapDescription = resolveWidgetString(context, R.string.widget_currency_swap)

    val rows: List<List<CurrencyKeypadKeySpec>> = listOf(
        listOf(
            CurrencyKeypadKeySpec("7", "7", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("8", "8", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("9", "9", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("DEL", "DEL", CurrencyKeyKind.ACTION, delDescription)
        ),
        listOf(
            CurrencyKeypadKeySpec("4", "4", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("5", "5", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("6", "6", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("C", "C", CurrencyKeyKind.ACTION, clearDescription)
        ),
        listOf(
            CurrencyKeypadKeySpec("1", "1", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("2", "2", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("3", "3", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("⇄", "SWAP", CurrencyKeyKind.ACTION, swapDescription)
        ),
        listOf(
            CurrencyKeypadKeySpec("0", "0", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec(",", ",", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec("00", "00", CurrencyKeyKind.DIGIT),
            CurrencyKeypadKeySpec(convertLabel, "CONVERT", CurrencyKeyKind.CONVERT_ACTION, convertLabel)
        )
    )

    Column(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) {
                Spacer(modifier = GlanceModifier.height(spec.buttonGap))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rowItems.forEachIndexed { colIndex, keySpec ->
                    if (colIndex > 0) {
                        Spacer(modifier = GlanceModifier.width(spec.buttonGap))
                    }
                    CurrencyKeypadButton(
                        label = keySpec.label,
                        token = keySpec.token,
                        kind = keySpec.kind,
                        contentDescriptionText = keySpec.contentDescription,
                        spec = spec,
                        themeStyle = themeStyle,
                        performanceProfile = performanceProfile,
                        modifier = GlanceModifier.size(spec.buttonSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrencyKeypadButton(
    label: String,
    token: String,
    kind: CurrencyKeyKind,
    contentDescriptionText: String?,
    spec: ScaledCurrencyWidgetSpec,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    modifier: GlanceModifier
) {
    val surfaceType = when (kind) {
        CurrencyKeyKind.CONVERT_ACTION -> WidgetPillSurfaceType.PRIMARY_CTA
        CurrencyKeyKind.ACTION -> WidgetPillSurfaceType.ACCENT
        CurrencyKeyKind.DIGIT -> WidgetPillSurfaceType.NUMBER
    }
    val fillTintColor = when (kind) {
        CurrencyKeyKind.CONVERT_ACTION -> themeStyle.equalsKeyTintOpaqueColor
        CurrencyKeyKind.ACTION -> themeStyle.accentKeyTintOpaqueColor
        CurrencyKeyKind.DIGIT -> themeStyle.numberKeyTintOpaqueColor
    }
    val borderTintColor = when (kind) {
        CurrencyKeyKind.CONVERT_ACTION -> themeStyle.equalsKeyBorderTintOpaqueColor
        CurrencyKeyKind.ACTION -> themeStyle.accentKeyBorderTintOpaqueColor
        CurrencyKeyKind.DIGIT -> themeStyle.numberKeyBorderTintOpaqueColor
    }
    val textColor = when (kind) {
        CurrencyKeyKind.CONVERT_ACTION -> themeStyle.equalsKeyTextColor
        CurrencyKeyKind.ACTION -> themeStyle.accentKeyTextColor
        CurrencyKeyKind.DIGIT -> themeStyle.numberKeyTextColor
    }
    val fontSize = when {
        label.length >= 3 -> (spec.buttonFontSize.value * 0.72f).coerceIn(9.5f, 15.5f).sp
        label.length == 2 -> (spec.buttonFontSize.value * 0.82f).coerceIn(10f, 17.5f).sp
        else -> spec.buttonFontSize
    }

    val action = when (token) {
        "SWAP" -> actionRunCallback<SwapCurrencyAction>()
        "CONVERT" -> actionRunCallback<ConvertCurrencyAction>()
        else -> actionRunCallback<CurrencyKeyAction>(
            actionParametersOf(CurrencyWidget.PARAM_KEY to token)
        )
    }

    WidgetGlassKeyButton(
        modifier = modifier,
        cornerRadius = spec.buttonCornerRadius,
        surfaceType = surfaceType,
        fillTintOpaqueColor = fillTintColor,
        borderTintOpaqueColor = borderTintColor,
        themeStyle = themeStyle,
        performanceProfile = performanceProfile,
        action = action,
        contentDescriptionText = contentDescriptionText
    ) {
        if (kind == CurrencyKeyKind.CONVERT_ACTION) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_currency_convert),
                contentDescription = contentDescriptionText ?: label,
                colorFilter = ColorFilter.tint(textColor),
                modifier = GlanceModifier.size(spec.convertIconSize)
            )
        } else {
            Text(
                text = label,
                style = TextStyle(
                    color = textColor,
                    fontSize = fontSize,
                    fontWeight = if (kind != CurrencyKeyKind.DIGIT) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }
    }
}

private suspend fun loadCachedRatesMap(context: Context): CachedCurrencyRates? {
    val appContext = context.applicationContext ?: context
    return try {
        withTimeoutOrNull(1500L) {
            GlassCalcPreferences(appContext).cachedCurrencyRatesFlow.first()
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }
}

internal fun applySelectCurrencyFieldState(
    mutablePrefs: MutablePreferences,
    selectedField: Int,
    cachedRates: CachedCurrencyRates?,
    locale: Locale = Locale.GERMANY
) {
    val previousField = mutablePrefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
    val normalizedField = if (selectedField == CurrencyWidget.FIELD_TARGET) {
        CurrencyWidget.FIELD_TARGET
    } else {
        CurrencyWidget.FIELD_SOURCE
    }
    val sourceCurrency = mutablePrefs[CurrencyWidget.KEY_SOURCE_CURRENCY]
        ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
    val targetCurrency = mutablePrefs[CurrencyWidget.KEY_TARGET_CURRENCY]
        ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
    val rawSource = mutablePrefs[CurrencyWidget.KEY_SOURCE_AMOUNT]
        ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
    val rawTarget = mutablePrefs[CurrencyWidget.KEY_TARGET_AMOUNT]
    val storedIsError = mutablePrefs[CurrencyWidget.KEY_IS_ERROR] ?: false
    val isLoading = mutablePrefs[CurrencyWidget.KEY_IS_LOADING] ?: false
    val storedRatesFetchedAt = mutablePrefs[CurrencyWidget.KEY_RATES_FETCHED_AT] ?: 0L
    val rates = cachedRates?.rates.orEmpty()
    val hasNewerCachedRates = rates.isNotEmpty() && (cachedRates?.fetchedAtMillis ?: 0L) > storedRatesFetchedAt
    val isError = if (hasNewerCachedRates || isLoading) false else storedIsError

    mutablePrefs[CurrencyWidget.KEY_ACTIVE_FIELD] = normalizedField
    val shouldRecompute = hasNewerCachedRates ||
        (normalizedField == CurrencyWidget.FIELD_TARGET && (rawTarget.isNullOrBlank() || rawTarget == "—")) ||
        (normalizedField == CurrencyWidget.FIELD_SOURCE && (rawSource.isBlank() || rawSource == "—"))

    if (rates.isNotEmpty() && !isError && previousField != normalizedField && shouldRecompute) {
        if (normalizedField == CurrencyWidget.FIELD_TARGET) {
            val displayedTarget = CurrencyWidgetHelper.computeCurrencyConversion(
                amountText = rawSource,
                fromCurrency = sourceCurrency,
                toCurrency = targetCurrency,
                rates = rates,
                locale = locale
            )
            if (displayedTarget != null) {
                mutablePrefs[CurrencyWidget.KEY_TARGET_AMOUNT] = displayedTarget
            }
        } else {
            val effectiveTarget = rawTarget ?: "—"
            val displayedSource = CurrencyWidgetHelper.computeCurrencyConversion(
                amountText = effectiveTarget,
                fromCurrency = targetCurrency,
                toCurrency = sourceCurrency,
                rates = rates,
                locale = locale
            )
            if (displayedSource != null) {
                mutablePrefs[CurrencyWidget.KEY_SOURCE_AMOUNT] = displayedSource
            }
        }
    }
}

class SelectCurrencyFieldAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val selectedField = parameters[CurrencyWidget.PARAM_FIELD] ?: return
        val appContext = context.applicationContext ?: context
        CurrencyWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(appContext)
            val localizedContext = createLocalizedWidgetContext(appContext, settings.languageTag)
            val displayLocale = resolveContextLocale(localizedContext)
            val cached = loadCachedRatesMap(appContext)
            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    applySelectCurrencyFieldState(
                        mutablePrefs = this,
                        selectedField = selectedField,
                        cachedRates = cached,
                        locale = displayLocale
                    )
                }
            }
            CurrencyWidget().update(appContext, glanceId)
        }
    }
}

internal fun resolveEffectiveWidgetOfflineState(
    wasOffline: Boolean,
    storedRatesFetchedAt: Long,
    cachedRates: CachedCurrencyRates?
): Boolean {
    if (!wasOffline || cachedRates == null || cachedRates.rates.isEmpty()) return false
    return cachedRates.fetchedAtMillis <= storedRatesFetchedAt
}

class CycleCurrencyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val field = parameters[CurrencyWidget.PARAM_FIELD] ?: return
        val appContext = context.applicationContext ?: context
        CurrencyWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(appContext)
            val localizedContext = createLocalizedWidgetContext(appContext, settings.languageTag)
            val cached = loadCachedRatesMap(appContext)
            val rates = cached?.rates.orEmpty()

            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val currentSource = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
                val currentTarget = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
                val nextSource = if (field == CurrencyWidget.FIELD_SOURCE) {
                    CurrencyWidgetHelper.cycleCurrencyCode(currentSource, currentTarget)
                } else {
                    currentSource
                }
                val nextTarget = if (field == CurrencyWidget.FIELD_TARGET) {
                    CurrencyWidgetHelper.cycleCurrencyCode(currentTarget, nextSource)
                } else {
                    currentTarget
                }
                val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
                val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
                val targetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "—"
                val wasOffline = prefs[CurrencyWidget.KEY_IS_OFFLINE] ?: false
                val storedFetchedAt = prefs[CurrencyWidget.KEY_RATES_FETCHED_AT] ?: 0L
                val isOffline = resolveEffectiveWidgetOfflineState(wasOffline, storedFetchedAt, cached)

                prefs.toMutablePreferences().apply {
                    this[CurrencyWidget.KEY_SOURCE_CURRENCY] = nextSource
                    this[CurrencyWidget.KEY_TARGET_CURRENCY] = nextTarget
                    this[CurrencyWidget.KEY_IS_LOADING] = false
                    if (rates.isNotEmpty()) {
                        applyCurrencyConversionToWidgetPrefs(
                            prefs = this,
                            activeField = activeField,
                            sourceAmount = sourceAmount,
                            rawTargetAmount = targetAmount,
                            sourceCurrency = nextSource,
                            targetCurrency = nextTarget,
                            rates = rates,
                            locale = resolveContextLocale(localizedContext)
                        )
                        val rate = CurrencyRepository.formatExchangeRate(nextSource, nextTarget, rates)
                        if (rate != null) {
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                            this[CurrencyWidget.KEY_IS_OFFLINE] = isOffline
                            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = cached?.fetchedAtMillis ?: 0L
                            this[CurrencyWidget.KEY_RATE_INFO] = if (isOffline) {
                                resolveWidgetString(
                                    localizedContext,
                                    R.string.widget_currency_offline,
                                    cached?.date?.ifBlank { "—" } ?: "—"
                                )
                            } else {
                                "1 $nextSource = ${CurrencyWidgetHelper.formatRate(rate, resolveContextLocale(localizedContext))} $nextTarget"
                            }
                        } else {
                            this[CurrencyWidget.KEY_RATE_INFO] = ""
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                            this[CurrencyWidget.KEY_IS_OFFLINE] = false
                            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                        }
                    } else {
                        if (activeField == CurrencyWidget.FIELD_SOURCE) {
                            this[CurrencyWidget.KEY_TARGET_AMOUNT] = "—"
                        } else {
                            this[CurrencyWidget.KEY_SOURCE_AMOUNT] = "—"
                        }
                        this[CurrencyWidget.KEY_RATE_INFO] = ""
                        this[CurrencyWidget.KEY_IS_ERROR] = false
                        this[CurrencyWidget.KEY_IS_OFFLINE] = false
                        this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                    }
                }
            }
            CurrencyWidget().update(appContext, glanceId)
        }
    }
}

class SwapCurrencyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext ?: context
        CurrencyWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(appContext)
            val localizedContext = createLocalizedWidgetContext(appContext, settings.languageTag)
            val cached = loadCachedRatesMap(appContext)
            val rates = cached?.rates.orEmpty()

            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val oldSource = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
                val oldTarget = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
                val newSource = oldTarget
                val newTarget = oldSource
                val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
                val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
                val targetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "—"
                val wasOffline = prefs[CurrencyWidget.KEY_IS_OFFLINE] ?: false
                val storedFetchedAt = prefs[CurrencyWidget.KEY_RATES_FETCHED_AT] ?: 0L
                val isOffline = resolveEffectiveWidgetOfflineState(wasOffline, storedFetchedAt, cached)

                prefs.toMutablePreferences().apply {
                    this[CurrencyWidget.KEY_SOURCE_CURRENCY] = newSource
                    this[CurrencyWidget.KEY_TARGET_CURRENCY] = newTarget
                    this[CurrencyWidget.KEY_IS_LOADING] = false
                    if (rates.isNotEmpty()) {
                        applyCurrencyConversionToWidgetPrefs(
                            prefs = this,
                            activeField = activeField,
                            sourceAmount = sourceAmount,
                            rawTargetAmount = targetAmount,
                            sourceCurrency = newSource,
                            targetCurrency = newTarget,
                            rates = rates,
                            locale = resolveContextLocale(localizedContext)
                        )
                        val rate = CurrencyRepository.formatExchangeRate(newSource, newTarget, rates)
                        if (rate != null) {
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                            this[CurrencyWidget.KEY_IS_OFFLINE] = isOffline
                            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = cached?.fetchedAtMillis ?: 0L
                            this[CurrencyWidget.KEY_RATE_INFO] = if (isOffline) {
                                resolveWidgetString(
                                    localizedContext,
                                    R.string.widget_currency_offline,
                                    cached?.date?.ifBlank { "—" } ?: "—"
                                )
                            } else {
                                "1 $newSource = ${CurrencyWidgetHelper.formatRate(rate, resolveContextLocale(localizedContext))} $newTarget"
                            }
                        } else {
                            this[CurrencyWidget.KEY_RATE_INFO] = ""
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                            this[CurrencyWidget.KEY_IS_OFFLINE] = false
                            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                        }
                    } else {
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = targetAmount.takeIf { it != "—" } ?: sourceAmount
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = if (targetAmount == "—") "—" else sourceAmount
                        this[CurrencyWidget.KEY_RATE_INFO] = ""
                        this[CurrencyWidget.KEY_IS_ERROR] = false
                        this[CurrencyWidget.KEY_IS_OFFLINE] = false
                        this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                    }
                }
            }
            CurrencyWidget().update(appContext, glanceId)
        }
    }
}

class CurrencyKeyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val key = parameters[CurrencyWidget.PARAM_KEY] ?: return
        val appContext = context.applicationContext ?: context
        CurrencyWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(appContext)
            val localizedContext = createLocalizedWidgetContext(appContext, settings.languageTag)
            val displayLocale = resolveContextLocale(localizedContext)
            val cached = loadCachedRatesMap(appContext)
            val rates = cached?.rates.orEmpty()

            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val sourceCurrency = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
                val targetCurrency = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
                val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
                val currentSource = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
                val currentTarget = prefs[CurrencyWidget.KEY_TARGET_AMOUNT]
                    ?.takeIf { it.isNotBlank() && it != "—" }
                    ?: if (rates.isNotEmpty()) {
                        CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = currentSource,
                            fromCurrency = sourceCurrency,
                            toCurrency = targetCurrency,
                            rates = rates,
                            locale = displayLocale
                        ) ?: "0"
                    } else {
                        "0"
                    }
                val wasOffline = prefs[CurrencyWidget.KEY_IS_OFFLINE] ?: false
                val storedFetchedAt = prefs[CurrencyWidget.KEY_RATES_FETCHED_AT] ?: 0L
                val isOffline = resolveEffectiveWidgetOfflineState(wasOffline, storedFetchedAt, cached)

                val hasPairRate = rates.isNotEmpty() &&
                    CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, rates) != null
                val wasError = prefs[CurrencyWidget.KEY_IS_ERROR] ?: false
                prefs.toMutablePreferences().apply {
                    this[CurrencyWidget.KEY_IS_LOADING] = false
                    this[CurrencyWidget.KEY_IS_ERROR] = false
                    if (hasPairRate) {
                        this[CurrencyWidget.KEY_IS_OFFLINE] = isOffline
                        this[CurrencyWidget.KEY_RATES_FETCHED_AT] = cached?.fetchedAtMillis ?: 0L
                    } else {
                        this[CurrencyWidget.KEY_IS_OFFLINE] = false
                        this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                    }
                    if (wasError || !hasPairRate) {
                        this[CurrencyWidget.KEY_RATE_INFO] = ""
                    }
                    if (key == "C") {
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = "0"
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = if (hasPairRate) "0" else "—"
                        return@apply
                    }
                    if (activeField == CurrencyWidget.FIELD_SOURCE) {
                        val nextSource = CurrencyWidgetHelper.applyKeypadToken(currentSource, key)
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = nextSource
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = if (rates.isNotEmpty()) {
                            CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = nextSource,
                                fromCurrency = sourceCurrency,
                                toCurrency = targetCurrency,
                                rates = rates,
                                locale = displayLocale
                            ) ?: "—"
                        } else {
                            "—"
                        }
                    } else {
                        val nextTarget = CurrencyWidgetHelper.applyKeypadToken(currentTarget, key)
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = nextTarget
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = if (rates.isNotEmpty()) {
                            CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = nextTarget,
                                fromCurrency = targetCurrency,
                                toCurrency = sourceCurrency,
                                rates = rates,
                                locale = displayLocale
                            ) ?: "—"
                        } else {
                            "—"
                        }
                    }
                }
            }
            CurrencyWidget().update(appContext, glanceId)
        }
    }
}

class ConvertCurrencyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext ?: context
        val settings = resolveWidgetActionSettings(appContext)
        val profile = CurrencyWidgetPerformancePolicy.resolveProfile(appContext, settings)
        val localizedContext = createLocalizedWidgetContext(appContext, settings.languageTag)
        val preferences = GlassCalcPreferences(appContext)
        val cachedRates = loadCachedRatesMap(appContext)
        val cacheFreshWindowMs = CurrencyWidgetPerformancePolicy.cacheFreshnessWindowMs(profile)
        val nowMs = System.currentTimeMillis()

        val requestToken = CurrencyWidget.nextConvertRequestToken(glanceId)
        var decision = ConvertCacheDecision(forceRefresh = true, freshCachedRates = null)
        var loadingCommitted = false
        try {
            CurrencyWidget.withSerializedWidgetAction {
                if (!CurrencyWidget.isLatestConvertRequestToken(glanceId, requestToken)) return@withSerializedWidgetAction
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    val hadError = prefs[CurrencyWidget.KEY_IS_ERROR] ?: false
                    decision = resolveConvertCacheDecision(
                        cachedRates = cachedRates,
                        hadError = hadError,
                        nowMs = nowMs,
                        cacheFreshWindowMs = cacheFreshWindowMs
                    )
                    prefs.toMutablePreferences().apply {
                        if (decision.forceRefresh) {
                            loadingCommitted = true
                            this[CurrencyWidget.KEY_IS_LOADING] = true
                            this[CurrencyWidget.KEY_RATE_INFO] =
                                resolveWidgetString(localizedContext, R.string.widget_currency_loading)
                        } else {
                            this[CurrencyWidget.KEY_IS_LOADING] = false
                        }
                        this[CurrencyWidget.KEY_IS_ERROR] = false
                    }
                }
                if (decision.forceRefresh) {
                    CurrencyWidget().update(appContext, glanceId)
                }
            }
            if (!CurrencyWidget.isLatestConvertRequestToken(glanceId, requestToken)) return

            val forceRefresh = decision.forceRefresh
            val freshCachedRates = decision.freshCachedRates

            val resolvedRates: Map<String, Double>
            val isOfflineFallback: Boolean
            val rateDate: String
            val resolvedFetchedAtMillis: Long
            val hasRates: Boolean

            if (freshCachedRates != null) {
                resolvedRates = freshCachedRates.rates
                isOfflineFallback = false
                rateDate = freshCachedRates.date
                resolvedFetchedAtMillis = freshCachedRates.fetchedAtMillis
                hasRates = true
            } else {
                val isIntegrityAllowed = if (!BuildConfig.DEBUG) {
                    !ApkIntegrityChecker.verifyAppSignature(appContext).isTampered
                } else {
                    true
                }
                val repository = CurrencyRepository(
                    context = appContext,
                    preferences = preferences,
                    isIntegrityAllowed = { isIntegrityAllowed }
                )
                val fetchedState = try {
                    withTimeoutOrNull(6_000L) {
                        repository.loadRatesIfNeeded(forceRefresh = forceRefresh)
                        repository.ratesState.value
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                if (fetchedState != null && fetchedState.hasRates) {
                    resolvedRates = fetchedState.rates
                    isOfflineFallback = fetchedState.isOfflineFallback
                    rateDate = fetchedState.date
                    resolvedFetchedAtMillis = fetchedState.fetchedAtMillis
                    hasRates = true
                } else if (cachedRates != null && cachedRates.rates.isNotEmpty()) {
                    resolvedRates = cachedRates.rates
                    isOfflineFallback = true
                    rateDate = cachedRates.date
                    resolvedFetchedAtMillis = cachedRates.fetchedAtMillis
                    hasRates = true
                } else {
                    resolvedRates = emptyMap()
                    isOfflineFallback = false
                    rateDate = ""
                    resolvedFetchedAtMillis = 0L
                    hasRates = false
                }
            }

            CurrencyWidget.withSerializedWidgetAction {
                if (!CurrencyWidget.isLatestConvertRequestToken(glanceId, requestToken)) return@withSerializedWidgetAction
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    val sourceCurrency = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
                    val targetCurrency = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
                    val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
                    val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
                    val rawTargetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT]

                    prefs.toMutablePreferences().apply {
                        this[CurrencyWidget.KEY_IS_LOADING] = false
                        if (hasRates) {
                            applyCurrencyConversionToWidgetPrefs(
                                prefs = this,
                                activeField = activeField,
                                sourceAmount = sourceAmount,
                                rawTargetAmount = rawTargetAmount,
                                sourceCurrency = sourceCurrency,
                                targetCurrency = targetCurrency,
                                rates = resolvedRates,
                                locale = resolveContextLocale(localizedContext)
                            )
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                            applyResolvedCurrencyRateStatus(
                                prefs = this,
                                localizedContext = localizedContext,
                                sourceCurrency = sourceCurrency,
                                targetCurrency = targetCurrency,
                                rates = resolvedRates,
                                isOffline = isOfflineFallback,
                                rateDate = rateDate,
                                fetchedAtMillis = resolvedFetchedAtMillis
                            )
                        } else {
                            this[CurrencyWidget.KEY_IS_OFFLINE] = false
                            this[CurrencyWidget.KEY_IS_ERROR] = true
                            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                            this[CurrencyWidget.KEY_RATE_INFO] =
                                resolveWidgetString(localizedContext, R.string.widget_currency_error)
                        }
                    }
                }
                CurrencyWidget().update(appContext, glanceId)
            }
        } catch (ce: CancellationException) {
            if (loadingCommitted) {
                withContext(NonCancellable) {
                    try {
                        CurrencyWidget.withSerializedWidgetAction {
                            if (!CurrencyWidget.isLatestConvertRequestToken(glanceId, requestToken)) {
                                return@withSerializedWidgetAction
                            }
                            val latestCachedRates = loadCachedRatesMap(appContext)
                            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                                applyCancelledConversionFallback(prefs, localizedContext, latestCachedRates)
                            }
                            CurrencyWidget().update(appContext, glanceId)
                        }
                    } catch (_: Throwable) {
                    }
                }
            }
            throw ce
        }
    }
}
