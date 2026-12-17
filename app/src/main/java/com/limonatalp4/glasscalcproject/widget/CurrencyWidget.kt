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
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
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
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.performance.PerformanceProfileState
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

class CurrencyWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_TARGET_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext ?: context
        val preferences = GlassCalcPreferences(appContext)
        val initialSettings = runCatching {
            withTimeoutOrNull(1500L) {
                preferences.widgetAppSettingsFlow.first()
            }
        }.getOrNull() ?: WidgetAppSettings()
        val initialCachedRates = runCatching {
            withTimeoutOrNull(1500L) {
                preferences.cachedCurrencyRatesFlow.first()
            }
        }.getOrNull()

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
            val sourceAmount = widgetPrefs[KEY_SOURCE_AMOUNT] ?: DEFAULT_SOURCE_AMOUNT
            val activeField = widgetPrefs[KEY_ACTIVE_FIELD] ?: FIELD_SOURCE
            val isOffline = widgetPrefs[KEY_IS_OFFLINE] ?: false
            val isError = widgetPrefs[KEY_IS_ERROR] ?: false

            val localizedContext = remember(appContext, appSettings.languageTag) {
                createLocalizedWidgetContext(appContext, appSettings.languageTag)
            }
            val themeStyle = remember(appContext, appSettings) {
                resolveWidgetThemeStyle(appContext, appSettings)
            }
            val performanceProfile = remember(appContext, appSettings) {
                CurrencyWidgetPerformancePolicy.resolveProfile(appContext, appSettings)
            }

            val cachedRateMap = cachedRates?.rates.orEmpty()
            val storedTargetAmount = widgetPrefs[KEY_TARGET_AMOUNT]
            val targetAmount = storedTargetAmount ?: run {
                if (cachedRateMap.isNotEmpty()) {
                    CurrencyWidgetHelper.computeCurrencyConversion(
                        amountText = sourceAmount,
                        fromCurrency = sourceCurrency,
                        toCurrency = targetCurrency,
                        rates = cachedRateMap
                    ) ?: "—"
                } else {
                    "—"
                }
            }

            val rateInfo = widgetPrefs[KEY_RATE_INFO] ?: run {
                val unitRate = if (cachedRateMap.isNotEmpty()) {
                    CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, cachedRateMap)
                } else {
                    null
                }
                if (unitRate != null) {
                    "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(unitRate)} $targetCurrency"
                } else {
                    resolveWidgetString(localizedContext, R.string.widget_currency_name)
                }
            }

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
        val appWidgetManager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
        val providerInfo = runCatching { appWidgetManager?.getAppWidgetInfo(appWidgetId) }.getOrNull()
            ?: return
        if (providerInfo.provider == null) return
        val fallbackViews = RemoteViews(context.packageName, R.layout.widget_currency_initial_layout)
        runCatching {
            appWidgetManager?.updateAppWidget(appWidgetId, fallbackViews)
        }
    }

    companion object {
        val SIZE_180X250 = DpSize(180.dp, 250.dp)
        val SIZE_212X330 = DpSize(212.dp, 330.dp)
        val SIZE_250X370 = DpSize(250.dp, 370.dp)
        val SIZE_280X420 = DpSize(280.dp, 420.dp)
        val SIZE_320X480 = DpSize(320.dp, 480.dp)

        val RESPONSIVE_TARGET_SIZES = setOf(
            SIZE_180X250,
            SIZE_212X330,
            SIZE_250X370,
            SIZE_280X420,
            SIZE_320X480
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

        val PARAM_FIELD = ActionParameters.Key<Int>("currency_field")
        val PARAM_KEY = ActionParameters.Key<String>("currency_key")

        private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
            runCatching {
                val settings = resolveWidgetActionSettings(appContext)
                val profile = CurrencyWidgetPerformancePolicy.resolveProfile(appContext, settings)
                if (CurrencyWidgetPerformancePolicy.shouldSkipPassiveUpdate(profile, force = force)) {
                    return@runCatching
                }
                val validIds = getValidGlanceIds(appContext)
                if (validIds.isEmpty()) return@runCatching
                val widget = CurrencyWidget()
                validIds.forEach { glanceId ->
                    runCatching {
                        widget.update(appContext, glanceId)
                    }
                }
            }
        }

        fun requestUpdateAll(context: Context, force: Boolean = true) {
            val appContext = context.applicationContext ?: context
            widgetUpdateScope.launch {
                updateAllWidgets(appContext, force = force)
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

internal object CurrencyWidgetHelper {
    const val MAX_INPUT_LENGTH = 12

    val SUPPORTED_CURRENCIES: List<String> = listOf(
        "EUR", "USD", "GBP", "CHF", "JPY", "CAD", "AUD", "CNY", "PLN", "SEK", "NOK", "INR"
    )

    fun cycleCurrencyCode(current: String, other: String): String {
        val normalizedCurrent = current.uppercase(Locale.US)
        val normalizedOther = other.uppercase(Locale.US)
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
        val sanitized = currentValue.trim()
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

    fun formatAmount(value: Double, currencyCode: String): String {
        if (!value.isFinite()) return "—"
        if (value == 0.0) return "0"
        val symbols = DecimalFormatSymbols(Locale.GERMAN)
        val pattern = when {
            abs(value) < 1.0 -> "0.####"
            currencyCode.equals("JPY", ignoreCase = true) -> "0.##"
            else -> "0.##"
        }
        return DecimalFormat(pattern, symbols).format(value)
    }

    fun formatRate(rate: Double): String {
        if (!rate.isFinite()) return "—"
        val symbols = DecimalFormatSymbols(Locale.GERMAN)
        val pattern = if (abs(rate) < 0.01) "0.######" else "0.####"
        return DecimalFormat(pattern, symbols).format(rate)
    }

    fun computeCurrencyConversion(
        amountText: String,
        fromCurrency: String,
        toCurrency: String,
        rates: Map<String, Double>
    ): String? {
        val amount = parseAmount(amountText) ?: return null
        val converted = CurrencyRepository.convertCurrency(amount, fromCurrency, toCurrency, rates)
            ?: return null
        return formatAmount(converted, toCurrency)
    }
}

internal enum class CurrencyKeyKind {
    DIGIT,
    ACTION,
    CONVERT_ACTION
}

internal data class ScaledCurrencyWidgetSpec(
    val containerWidth: Dp,
    val containerHeight: Dp,
    val containerCornerRadius: Dp,
    val paddingHorizontal: Dp,
    val paddingVertical: Dp,
    val contentWidth: Dp,
    val headerHeight: Dp,
    val headerGap: Dp,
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
    val buttonCornerRadius: Dp,
    val buttonGap: Dp,
    val buttonFontSize: TextUnit,
    val convertIconSize: Dp
)

internal object CurrencyWidgetBaseGeometry {
    const val BASE_WIDTH = 212f
    const val BASE_HEIGHT = 330f
    const val PADDING_H = 11f
    const val PADDING_V = 10f
    const val BUTTON_GAP = 7f
}

internal fun resolveScaledCurrencyWidgetSpec(size: DpSize): ScaledCurrencyWidgetSpec {
    val safeW = if (size.width.value.isFinite() && size.width > 0.dp) size.width.value else CurrencyWidgetBaseGeometry.BASE_WIDTH
    val safeH = if (size.height.value.isFinite() && size.height > 0.dp) size.height.value else CurrencyWidgetBaseGeometry.BASE_HEIGHT

    val scale = minOf(
        safeW / CurrencyWidgetBaseGeometry.BASE_WIDTH,
        safeH / CurrencyWidgetBaseGeometry.BASE_HEIGHT
    ).coerceAtLeast(0.55f)

    val containerWidthVal = CurrencyWidgetBaseGeometry.BASE_WIDTH * scale
    val containerHeightVal = CurrencyWidgetBaseGeometry.BASE_HEIGHT * scale
    val paddingHVal = CurrencyWidgetBaseGeometry.PADDING_H * scale
    val paddingVVal = CurrencyWidgetBaseGeometry.PADDING_V * scale
    val contentWidthVal = containerWidthVal - (paddingHVal * 2f)
    val buttonGapVal = CurrencyWidgetBaseGeometry.BUTTON_GAP * scale
    val buttonSizeVal = (contentWidthVal - (buttonGapVal * 3f)) / 4f

    val openIconSizeVal = (12f * scale).coerceAtLeast(8f)
    val openIconGapVal = 5f * scale
    val statusTextWidthVal = (contentWidthVal - openIconSizeVal - openIconGapVal).coerceAtLeast(32f)

    val cardPaddingHVal = 8f * scale
    val badgeWidthVal = 56f * scale
    val badgeGapVal = 6f * scale
    val amountTextWidthVal = (contentWidthVal - (cardPaddingHVal * 2f) - badgeWidthVal - badgeGapVal)
        .coerceAtLeast(24f)

    return ScaledCurrencyWidgetSpec(
        containerWidth = containerWidthVal.dp,
        containerHeight = containerHeightVal.dp,
        containerCornerRadius = (24f * scale).dp,
        paddingHorizontal = paddingHVal.dp,
        paddingVertical = paddingVVal.dp,
        contentWidth = contentWidthVal.dp,
        headerHeight = (16f * scale).dp,
        headerGap = (5f * scale).dp,
        openIconSize = openIconSizeVal.dp,
        openIconGap = openIconGapVal.dp,
        statusTextWidth = statusTextWidthVal.dp,
        statusFontSize = (10f * scale).coerceAtLeast(7.5f).sp,
        cardHeight = (42f * scale).dp,
        cardCornerRadius = (16f * scale).dp,
        cardPaddingHorizontal = cardPaddingHVal.dp,
        cardGap = (5f * scale).dp,
        badgeWidth = badgeWidthVal.dp,
        badgeHeight = (26f * scale).dp,
        badgeCornerRadius = (13f * scale).dp,
        badgeGap = badgeGapVal.dp,
        amountTextWidth = amountTextWidthVal.dp,
        badgeFontSize = (11.5f * scale).coerceAtLeast(8.5f).sp,
        amountFontSize = (17f * scale).coerceAtLeast(11f).sp,
        sectionGap = (8f * scale).dp,
        buttonSize = buttonSizeVal.dp,
        buttonCornerRadius = (buttonSizeVal / 2f).dp,
        buttonGap = buttonGapVal.dp,
        buttonFontSize = (15.5f * scale).coerceAtLeast(9.5f).sp,
        convertIconSize = (buttonSizeVal * 0.48f).coerceAtLeast(12f).dp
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
    val colors = GlanceTheme.colors
    val openAppAction = actionStartActivity(CurrencyWidget.createOpenAppIntent(context))
    val containerBgResId = resolveCurrencyContainerBackgroundResId(themeStyle, performanceProfile)
    val statusColor = when {
        isError -> colors.error
        isOffline -> colors.secondary
        else -> colors.onSurfaceVariant
    }

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier
                .width(spec.containerWidth)
                .height(spec.containerHeight)
                .appWidgetBackground()
                .cornerRadius(spec.containerCornerRadius)
                .background(ImageProvider(containerBgResId))
                .padding(horizontal = spec.paddingHorizontal, vertical = spec.paddingVertical),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = GlanceModifier
                    .width(spec.contentWidth)
                    .height(spec.headerHeight)
                    .clickable(openAppAction),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_open_app),
                    contentDescription = resolveWidgetString(context, R.string.widget_open_app_desc),
                    colorFilter = ColorFilter.tint(colors.primary),
                    modifier = GlanceModifier.size(spec.openIconSize)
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
                    modifier = GlanceModifier.width(spec.statusTextWidth),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(spec.headerGap))

            CurrencyFieldRow(
                context = context,
                fieldIndex = CurrencyWidget.FIELD_SOURCE,
                currencyCode = sourceCurrency,
                amount = sourceAmount,
                isActive = activeField == CurrencyWidget.FIELD_SOURCE,
                spec = spec,
                themeStyle = themeStyle
            )

            Spacer(modifier = GlanceModifier.height(spec.cardGap))

            CurrencyFieldRow(
                context = context,
                fieldIndex = CurrencyWidget.FIELD_TARGET,
                currencyCode = targetCurrency,
                amount = targetAmount,
                isActive = activeField == CurrencyWidget.FIELD_TARGET,
                spec = spec,
                themeStyle = themeStyle
            )

            Spacer(modifier = GlanceModifier.height(spec.sectionGap))

            CurrencyKeypadGrid(
                context = context,
                spec = spec,
                themeStyle = themeStyle
            )
        }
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
    themeStyle: WidgetThemeStyle
) {
    val colors = GlanceTheme.colors
    val badgeBg = if (isActive) {
        themeStyle.accentKeyTintColor ?: colors.primary
    } else {
        themeStyle.numberKeyTintColor ?: colors.surfaceVariant
    }
    val badgeTextColor = if (isActive) colors.onPrimary else colors.primary
    val amountTextColor = if (isActive) colors.primary else colors.onSurface
    val currencyFullName = resolveWidgetString(context, currencyLabelResId(currencyCode))
    val cycleDescription = resolveWidgetString(
        context,
        R.string.widget_currency_cycle_currency,
        "$currencyCode ($currencyFullName)"
    )
    val tapSelectDescription = resolveWidgetString(context, R.string.widget_currency_tap_select)

    Row(
        modifier = GlanceModifier
            .width(spec.contentWidth)
            .height(spec.cardHeight)
            .cornerRadius(spec.cardCornerRadius)
            .background(ImageProvider(themeStyle.displayBackgroundResId))
            .padding(horizontal = spec.cardPaddingHorizontal),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .width(spec.badgeWidth)
                .height(spec.badgeHeight)
                .cornerRadius(spec.badgeCornerRadius)
                .background(
                    imageProvider = ImageProvider(R.drawable.widget_currency_badge_bg),
                    colorFilter = ColorFilter.tint(badgeBg)
                )
                .semantics { contentDescription = cycleDescription }
                .clickable(
                    actionRunCallback<CycleCurrencyAction>(
                        actionParametersOf(CurrencyWidget.PARAM_FIELD to fieldIndex)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$currencyCode ↻",
                style = TextStyle(
                    color = badgeTextColor,
                    fontSize = spec.badgeFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(spec.badgeGap))

        Box(
            modifier = GlanceModifier
                .width(spec.amountTextWidth)
                .height(spec.cardHeight)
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
    themeStyle: WidgetThemeStyle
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

    val keypadHeight = (spec.buttonSize * 4) + (spec.buttonGap * 3)
    Column(
        modifier = GlanceModifier
            .width(spec.contentWidth)
            .height(keypadHeight),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) {
                Spacer(modifier = GlanceModifier.height(spec.buttonGap))
            }
            Row(
                modifier = GlanceModifier
                    .width(spec.contentWidth)
                    .height(spec.buttonSize),
                verticalAlignment = Alignment.CenterVertically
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
                        themeStyle = themeStyle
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
    themeStyle: WidgetThemeStyle
) {
    val colors = GlanceTheme.colors
    val isAccent = kind != CurrencyKeyKind.DIGIT
    val bgColor = if (isAccent) {
        themeStyle.accentKeyTintColor ?: colors.primary
    } else {
        themeStyle.numberKeyTintColor ?: colors.surfaceVariant
    }
    val textColor = if (isAccent) colors.onPrimary else colors.primary
    val fontSize = when {
        label.length >= 3 -> (spec.buttonFontSize.value * 0.62f).coerceAtLeast(7.5f).sp
        label.length == 2 -> (spec.buttonFontSize.value * 0.74f).coerceAtLeast(8f).sp
        else -> spec.buttonFontSize
    }

    val action = when (token) {
        "SWAP" -> actionRunCallback<SwapCurrencyAction>()
        "CONVERT" -> actionRunCallback<ConvertCurrencyAction>()
        else -> actionRunCallback<CurrencyKeyAction>(
            actionParametersOf(CurrencyWidget.PARAM_KEY to token)
        )
    }

    val baseModifier = GlanceModifier
        .size(spec.buttonSize)
        .cornerRadius(spec.buttonCornerRadius)
        .background(
            imageProvider = ImageProvider(R.drawable.widget_button_bg),
            colorFilter = ColorFilter.tint(bgColor)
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
        modifier = baseModifier,
        contentAlignment = Alignment.Center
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
                    fontWeight = if (isAccent) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }
    }
}

private suspend fun loadCachedRatesMap(context: Context): CachedCurrencyRates? {
    val appContext = context.applicationContext ?: context
    return runCatching {
        GlassCalcPreferences(appContext).cachedCurrencyRatesFlow.first()
    }.getOrNull()
}

class SelectCurrencyFieldAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val selectedField = parameters[CurrencyWidget.PARAM_FIELD] ?: return
        val normalizedField = if (selectedField == CurrencyWidget.FIELD_TARGET) {
            CurrencyWidget.FIELD_TARGET
        } else {
            CurrencyWidget.FIELD_SOURCE
        }
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[CurrencyWidget.KEY_ACTIVE_FIELD] = normalizedField
            }
        }
        CurrencyWidget().update(context, glanceId)
    }
}

class CycleCurrencyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val field = parameters[CurrencyWidget.PARAM_FIELD] ?: return
        val cached = loadCachedRatesMap(context)
        val rates = cached?.rates.orEmpty()

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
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

            prefs.toMutablePreferences().apply {
                this[CurrencyWidget.KEY_SOURCE_CURRENCY] = nextSource
                this[CurrencyWidget.KEY_TARGET_CURRENCY] = nextTarget
                if (rates.isNotEmpty()) {
                    if (activeField == CurrencyWidget.FIELD_SOURCE) {
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = sourceAmount,
                            fromCurrency = nextSource,
                            toCurrency = nextTarget,
                            rates = rates
                        ) ?: "—"
                    } else {
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = targetAmount,
                            fromCurrency = nextTarget,
                            toCurrency = nextSource,
                            rates = rates
                        ) ?: "—"
                    }
                    val rate = CurrencyRepository.formatExchangeRate(nextSource, nextTarget, rates)
                    if (rate != null) {
                        this[CurrencyWidget.KEY_RATE_INFO] =
                            "1 $nextSource = ${CurrencyWidgetHelper.formatRate(rate)} $nextTarget"
                        this[CurrencyWidget.KEY_IS_ERROR] = false
                    }
                }
            }
        }
        CurrencyWidget().update(context, glanceId)
    }
}

class SwapCurrencyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val cached = loadCachedRatesMap(context)
        val rates = cached?.rates.orEmpty()

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val oldSource = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
            val oldTarget = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
            val newSource = oldTarget
            val newTarget = oldSource
            val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
            val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
            val targetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "—"

            prefs.toMutablePreferences().apply {
                this[CurrencyWidget.KEY_SOURCE_CURRENCY] = newSource
                this[CurrencyWidget.KEY_TARGET_CURRENCY] = newTarget
                if (rates.isNotEmpty()) {
                    if (activeField == CurrencyWidget.FIELD_SOURCE) {
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = sourceAmount,
                            fromCurrency = newSource,
                            toCurrency = newTarget,
                            rates = rates
                        ) ?: "—"
                    } else {
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = targetAmount,
                            fromCurrency = newTarget,
                            toCurrency = newSource,
                            rates = rates
                        ) ?: "—"
                    }
                    val rate = CurrencyRepository.formatExchangeRate(newSource, newTarget, rates)
                    if (rate != null) {
                        this[CurrencyWidget.KEY_RATE_INFO] =
                            "1 $newSource = ${CurrencyWidgetHelper.formatRate(rate)} $newTarget"
                        this[CurrencyWidget.KEY_IS_ERROR] = false
                    }
                } else {
                    this[CurrencyWidget.KEY_SOURCE_AMOUNT] = targetAmount.takeIf { it != "—" } ?: sourceAmount
                    this[CurrencyWidget.KEY_TARGET_AMOUNT] = if (targetAmount == "—") "—" else sourceAmount
                }
            }
        }
        CurrencyWidget().update(context, glanceId)
    }
}

class CurrencyKeyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val key = parameters[CurrencyWidget.PARAM_KEY] ?: return
        val cached = loadCachedRatesMap(context)
        val rates = cached?.rates.orEmpty()

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val sourceCurrency = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
            val targetCurrency = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
            val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
            val currentSource = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
            val currentTarget = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "0"

            prefs.toMutablePreferences().apply {
                if (key == "C") {
                    this[CurrencyWidget.KEY_SOURCE_AMOUNT] = "0"
                    this[CurrencyWidget.KEY_TARGET_AMOUNT] = "0"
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
                            rates = rates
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
                            rates = rates
                        ) ?: "—"
                    } else {
                        "—"
                    }
                }
            }
        }
        CurrencyWidget().update(context, glanceId)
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
        val cacheAgeMs = cachedRates?.let { System.currentTimeMillis() - it.fetchedAtMillis } ?: Long.MAX_VALUE
        val cacheFreshWindowMs = CurrencyWidgetPerformancePolicy.cacheFreshnessWindowMs(profile)

        var forceRefresh = false
        var hadError = false
        updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            hadError = prefs[CurrencyWidget.KEY_IS_ERROR] ?: false
            forceRefresh = hadError
            prefs.toMutablePreferences().apply {
                if (hadError || cachedRates == null || cacheAgeMs >= cacheFreshWindowMs) {
                    this[CurrencyWidget.KEY_RATE_INFO] =
                        resolveWidgetString(localizedContext, R.string.widget_currency_loading)
                }
                this[CurrencyWidget.KEY_IS_ERROR] = false
            }
        }

        val canUseFreshCacheWithoutFetch = !hadError &&
            cachedRates != null &&
            cachedRates.rates.isNotEmpty() &&
            cacheAgeMs in 0L until cacheFreshWindowMs

        val resolvedRates: Map<String, Double>
        val isOfflineFallback: Boolean
        val rateDate: String
        val hasRates: Boolean

        if (canUseFreshCacheWithoutFetch) {
            resolvedRates = cachedRates!!.rates
            isOfflineFallback = false
            rateDate = cachedRates.date
            hasRates = true
        } else {
            CurrencyWidget().update(appContext, glanceId)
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
            repository.loadRatesIfNeeded(forceRefresh = forceRefresh)
            val state = repository.ratesState.value
            resolvedRates = state.rates
            isOfflineFallback = state.isOfflineFallback
            rateDate = state.date
            hasRates = state.hasRates
        }

        updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val sourceCurrency = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
            val targetCurrency = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
            val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
            val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
            val targetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "0"

            prefs.toMutablePreferences().apply {
                if (hasRates) {
                    if (activeField == CurrencyWidget.FIELD_SOURCE) {
                        this[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = sourceAmount,
                            fromCurrency = sourceCurrency,
                            toCurrency = targetCurrency,
                            rates = resolvedRates
                        ) ?: "—"
                    } else {
                        this[CurrencyWidget.KEY_SOURCE_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                            amountText = targetAmount,
                            fromCurrency = targetCurrency,
                            toCurrency = sourceCurrency,
                            rates = resolvedRates
                        ) ?: "—"
                    }
                    val rate = CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, resolvedRates)
                    this[CurrencyWidget.KEY_IS_OFFLINE] = isOfflineFallback
                    this[CurrencyWidget.KEY_IS_ERROR] = false
                    this[CurrencyWidget.KEY_RATE_INFO] = when {
                        isOfflineFallback -> resolveWidgetString(
                            localizedContext,
                            R.string.widget_currency_offline,
                            rateDate.ifBlank { "—" }
                        )
                        rate != null -> "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(rate)} $targetCurrency"
                        else -> resolveWidgetString(localizedContext, R.string.widget_currency_name)
                    }
                } else {
                    this[CurrencyWidget.KEY_IS_OFFLINE] = false
                    this[CurrencyWidget.KEY_IS_ERROR] = true
                    this[CurrencyWidget.KEY_RATE_INFO] =
                        resolveWidgetString(localizedContext, R.string.widget_currency_error)
                }
            }
        }
        CurrencyWidget().update(appContext, glanceId)
    }
}
