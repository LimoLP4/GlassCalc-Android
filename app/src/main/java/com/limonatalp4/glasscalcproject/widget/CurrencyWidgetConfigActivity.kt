package com.limonatalp4.glasscalcproject.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import com.limonatalp4.glasscalcproject.ui.components.GlassCardContainer
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassPrimaryActionPillButton
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberAdaptiveGlassState
import com.limonatalp4.glasscalcproject.ui.theme.GlassCalcTheme
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * Konfigurations-Activity für das Währungsrechner-Widget ([CurrencyWidget]).
 * Wird beim Hinzufügen oder Rekonfigurieren des Widgets geöffnet und erlaubt die Auswahl
 * von Basis- und Zielwährung im einheitlichen GlassCalc Liquid-Glass-Design.
 */
class CurrencyWidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetId = runCatching {
            intent?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }.getOrNull() ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Bei Abbruch (z. B. Zurück-Taste) Widget-Platzierung sauber abbrechen
        setResult(
            Activity.RESULT_CANCELED,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val appWidgetInfo = runCatching {
            AppWidgetManager.getInstance(this)?.getAppWidgetInfo(appWidgetId)
        }.getOrNull()
        if (appWidgetInfo != null) {
            val provider = appWidgetInfo.provider
            if (provider == null ||
                provider.packageName != packageName ||
                provider.className != CurrencyWidgetReceiver::class.java.name
            ) {
                finish()
                return
            }
        }

        val appContext = applicationContext ?: this
        val preferences = GlassCalcPreferences(appContext)
        val repository = CurrencyRepository(
            context = appContext,
            preferences = preferences,
            isIntegrityAllowed = {
                if (!BuildConfig.DEBUG) {
                    !ApkIntegrityChecker.verifyAppSignature(appContext).isTampered
                } else {
                    true
                }
            }
        )

        setContent {
            val loadedAppSettings by preferences.widgetAppSettingsFlow.collectAsState(
                initial = null
            )
            val appSettings = loadedAppSettings ?: WidgetAppSettings()

            LaunchedEffect(loadedAppSettings?.languageTag) {
                val loaded = loadedAppSettings ?: return@LaunchedEffect
                val selected = loaded.languageTag
                val isSystemSelected = selected.isBlank() || selected.equals("SYSTEM", ignoreCase = true)
                val effectiveTag = CalculatorViewModel.resolveEffectiveLanguageTag(selected)
                try {
                    val currentLocales = AppCompatDelegate.getApplicationLocales()
                    if (isSystemSelected && CalculatorViewModel.isSystemLocaleSupported()) {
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
                        if (currentPrimaryTag != effectiveTag) {
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(effectiveTag))
                        }
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }

            val cachedRates by preferences.cachedCurrencyRatesFlow.collectAsState(
                initial = null
            )
            val repoRatesState by repository.ratesState.collectAsState()
            val performanceProfile = remember(appContext, appSettings) {
                CurrencyWidgetPerformancePolicy.resolveProfile(appContext, appSettings)
            }
            val effectiveApi = if (appSettings.simulatedApiEnabled) {
                appSettings.simulatedApiLevel
            } else {
                Build.VERSION.SDK_INT
            }
            val selectedTheme = appSettings.savedTheme ?: if (effectiveApi >= 31) {
                AppTheme.MATERIAL_YOU
            } else {
                AppTheme.AUTOMATIC
            }

            var sourceCurrency by rememberSaveable {
                mutableStateOf(CurrencyWidget.DEFAULT_SOURCE_CURRENCY)
            }
            var targetCurrency by rememberSaveable {
                mutableStateOf(CurrencyWidget.DEFAULT_TARGET_CURRENCY)
            }
            var initialLoaded by rememberSaveable { mutableStateOf(false) }
            var userModifiedCurrencies by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(appWidgetId) {
                if (!initialLoaded) {
                    val savedPair = loadExistingWidgetCurrencies(appContext, appWidgetId)
                    if (savedPair != null && !userModifiedCurrencies) {
                        sourceCurrency = savedPair.first
                        targetCurrency = savedPair.second
                    }
                    initialLoaded = true
                }
                withTimeoutOrNull(5000L) {
                    repository.loadRatesIfNeeded(forceRefresh = false)
                }
            }

            val rates = remember(repoRatesState.rates, cachedRates?.rates) {
                repoRatesState.rates.ifEmpty { cachedRates?.rates.orEmpty() }
            }
            val coroutineScope = rememberCoroutineScope()
            var isSaving by remember { mutableStateOf(false) }
            val displayLocale = remember(appContext, appSettings.languageTag) {
                resolveContextLocale(
                    createLocalizedWidgetContext(appContext, appSettings.languageTag)
                )
            }

            GlassCalcTheme(
                selectedTheme = selectedTheme,
                simulatedApiLevel = effectiveApi,
                customAccentColorArgb = appSettings.customAccentColorArgb,
                performanceProfile = performanceProfile
            ) {
                CurrencyWidgetConfigScreen(
                    sourceCurrency = sourceCurrency,
                    targetCurrency = targetCurrency,
                    rates = rates,
                    isSaving = isSaving,
                    displayLocale = displayLocale,
                    onSelectSource = { chosen ->
                        userModifiedCurrencies = true
                        if (chosen == targetCurrency) {
                            targetCurrency = sourceCurrency
                        }
                        sourceCurrency = chosen
                    },
                    onSelectTarget = { chosen ->
                        userModifiedCurrencies = true
                        if (chosen == sourceCurrency) {
                            sourceCurrency = targetCurrency
                        }
                        targetCurrency = chosen
                    },
                    onSwap = {
                        userModifiedCurrencies = true
                        val prevSource = sourceCurrency
                        sourceCurrency = targetCurrency
                        targetCurrency = prevSource
                    },
                    onCancel = { finish() },
                    onConfirm = {
                        if (isSaving) return@CurrencyWidgetConfigScreen
                        isSaving = true
                        coroutineScope.launch {
                            val usingRepoRates = repoRatesState.hasRates
                            val freshWindowMs = CurrencyWidgetPerformancePolicy.cacheFreshnessWindowMs(performanceProfile)
                            val cachedRecord = cachedRates
                            val isCachedFresh = cachedRecord != null &&
                                cachedRecord.rates.isNotEmpty() &&
                                (System.currentTimeMillis() - cachedRecord.fetchedAtMillis) in 0L until freshWindowMs
                            val saved = try {
                                applyConfigurationAndFinish(
                                    context = appContext,
                                    appWidgetId = appWidgetId,
                                    sourceCurrency = sourceCurrency,
                                    targetCurrency = targetCurrency,
                                    cachedRates = rates,
                                    ratesFetchedAtMillis = if (usingRepoRates) {
                                        repoRatesState.fetchedAtMillis
                                    } else {
                                        cachedRecord?.fetchedAtMillis ?: 0L
                                    },
                                    isOfflineRates = if (usingRepoRates) {
                                        repoRatesState.isOfflineFallback
                                    } else {
                                        cachedRecord?.rates?.isNotEmpty() == true && !isCachedFresh
                                    },
                                    rateDate = if (usingRepoRates) {
                                        repoRatesState.date
                                    } else {
                                        cachedRecord?.date.orEmpty()
                                    },
                                    cacheFreshWindowMs = freshWindowMs
                                )
                            } finally {
                                if (!isFinishing) {
                                    isSaving = false
                                }
                            }
                            if (!saved && !isFinishing) {
                                isSaving = false
                            }
                        }
                    }
                )
            }
        }
    }

    private suspend fun applyConfigurationAndFinish(
        context: Context,
        appWidgetId: Int,
        sourceCurrency: String,
        targetCurrency: String,
        cachedRates: Map<String, Double>,
        ratesFetchedAtMillis: Long,
        isOfflineRates: Boolean = false,
        rateDate: String = "",
        cacheFreshWindowMs: Long = CurrencyRepository.CACHE_TTL_MS
    ): Boolean {
        val appContext = context.applicationContext ?: context
        val languageTag = try {
            withTimeoutOrNull(1500L) {
                GlassCalcPreferences(appContext).widgetAppSettingsFlow.first().languageTag
            } ?: "SYSTEM"
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            "SYSTEM"
        }
        val localizedContext = createLocalizedWidgetContext(
            context = appContext,
            languageTag = languageTag
        )
        val displayLocale = resolveContextLocale(localizedContext)
        val updated = try {
            val manager = GlanceAppWidgetManager(appContext)
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            val cachedRecord = if (cachedRates.isEmpty() || ratesFetchedAtMillis <= 0L) {
                withTimeoutOrNull(1500L) {
                    GlassCalcPreferences(appContext).cachedCurrencyRatesFlow.first()
                }
            } else {
                null
            }
            val effectiveRates = cachedRates.ifEmpty { cachedRecord?.rates.orEmpty() }
            val effectiveFetchedAtMillis = if (ratesFetchedAtMillis > 0L) {
                ratesFetchedAtMillis
            } else {
                cachedRecord?.fetchedAtMillis ?: 0L
            }
            val isCachedRecordFresh = cachedRecord != null &&
                cachedRecord.rates.isNotEmpty() &&
                (System.currentTimeMillis() - cachedRecord.fetchedAtMillis) in 0L until cacheFreshWindowMs
            val effectiveOffline = when {
                effectiveRates.isEmpty() -> false
                cachedRates.isNotEmpty() -> isOfflineRates
                else -> cachedRecord?.rates?.isNotEmpty() == true && !isCachedRecordFresh
            }
            val effectiveDate = rateDate.ifBlank { cachedRecord?.date.orEmpty() }

            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
                val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
                val targetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "—"

                prefs.toMutablePreferences().apply {
                    this[CurrencyWidget.KEY_SOURCE_CURRENCY] = sourceCurrency
                    this[CurrencyWidget.KEY_TARGET_CURRENCY] = targetCurrency
                    this[CurrencyWidget.KEY_IS_LOADING] = false
                    this[CurrencyWidget.KEY_IS_OFFLINE] = effectiveOffline
                    if (effectiveRates.isNotEmpty()) {
                        if (activeField == CurrencyWidget.FIELD_SOURCE) {
                            this[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = sourceAmount,
                                fromCurrency = sourceCurrency,
                                toCurrency = targetCurrency,
                                rates = effectiveRates,
                                locale = displayLocale
                            ) ?: "—"
                        } else if (targetAmount.isNotBlank() && targetAmount != "—") {
                            this[CurrencyWidget.KEY_SOURCE_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = targetAmount,
                                fromCurrency = targetCurrency,
                                toCurrency = sourceCurrency,
                                rates = effectiveRates,
                                locale = displayLocale
                            ) ?: "—"
                        } else {
                            this[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = sourceAmount,
                                fromCurrency = sourceCurrency,
                                toCurrency = targetCurrency,
                                rates = effectiveRates,
                                locale = displayLocale
                            ) ?: "—"
                        }
                        val unitRate = CurrencyRepository.formatExchangeRate(
                            fromCurrency = sourceCurrency,
                            toCurrency = targetCurrency,
                            rates = effectiveRates
                        )
                        if (unitRate != null) {
                            this[CurrencyWidget.KEY_RATE_INFO] = if (effectiveOffline) {
                                resolveWidgetString(
                                    localizedContext,
                                    R.string.widget_currency_offline,
                                    effectiveDate.ifBlank { "—" }
                                )
                            } else {
                                "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(unitRate, displayLocale)} $targetCurrency"
                            }
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                            this[CurrencyWidget.KEY_RATES_FETCHED_AT] = effectiveFetchedAtMillis
                        } else {
                            this[CurrencyWidget.KEY_RATE_INFO] =
                                resolveWidgetString(localizedContext, R.string.widget_currency_name)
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
                        this[CurrencyWidget.KEY_RATE_INFO] =
                            resolveWidgetString(localizedContext, R.string.widget_currency_name)
                        this[CurrencyWidget.KEY_IS_ERROR] = false
                        this[CurrencyWidget.KEY_IS_OFFLINE] = false
                        this[CurrencyWidget.KEY_RATES_FETCHED_AT] = 0L
                    }
                }
            }
            CurrencyWidget().update(appContext, glanceId)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e("CurrencyWidgetConfig", "Failed to save currency widget configuration", t)
            false
        }

        if (!updated) {
            return false
        }

        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )
        finish()
        return true
    }

    private suspend fun loadExistingWidgetCurrencies(
        context: Context,
        appWidgetId: Int
    ): Pair<String, String>? {
        return try {
            val manager = GlanceAppWidgetManager(context)
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val src = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
            val dst = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
            src to dst
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CurrencyWidgetConfigScreen(
    sourceCurrency: String,
    targetCurrency: String,
    rates: Map<String, Double>,
    onSelectSource: (String) -> Unit,
    onSelectTarget: (String) -> Unit,
    onSwap: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    isSaving: Boolean = false,
    displayLocale: Locale = Locale.GERMANY
) {
    val glassProps = LocalGlassProperties.current
    val glassState = rememberAdaptiveGlassState()
    val hairlineBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
    val activeBorder = GlassDialogDefaults.activeGlassBorderStroke(glassProps)

    val previewRate = remember(sourceCurrency, targetCurrency, rates) {
        if (rates.isNotEmpty()) {
            CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, rates)
        } else {
            null
        }
    }
    val previewConverted = remember(sourceCurrency, targetCurrency, rates, displayLocale) {
        if (rates.isNotEmpty()) {
            CurrencyWidgetHelper.computeCurrencyConversion(
                amountText = "100",
                fromCurrency = sourceCurrency,
                toCurrency = targetCurrency,
                rates = rates,
                locale = displayLocale
            )
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glassProps.backgroundBrush)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.widget_currency_config_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.widget_currency_config_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("currency_config_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.widget_currency_config_cancel),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live pair preview card in Liquid-Glass style
                GlassCardContainer(
                    glassProps = glassProps,
                    borderStroke = activeBorder,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    glowScale = 0.65f
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.widget_currency_config_preview),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "100 $sourceCurrency = ${previewConverted ?: "—"} $targetCurrency",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (previewRate != null) {
                                Text(
                                    text = "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(previewRate, displayLocale)} $targetCurrency",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        val swapInteraction = remember { MutableInteractionSource() }
                        GlassSurface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .pressScale(swapInteraction)
                                .testTag("currency_config_swap_button"),
                            glassState = glassState,
                            shape = CircleShape,
                            customBgColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = true),
                            borderStroke = hairlineBorder,
                            onClick = onSwap,
                            role = Role.Button,
                            interactionSource = swapInteraction,
                            glowScale = 0.45f
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = stringResource(R.string.widget_currency_swap),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Base currency section
                CurrencySelectionSection(
                    title = stringResource(R.string.widget_currency_config_base),
                    selectedCode = sourceCurrency,
                    currencyCodes = CurrencyWidgetHelper.SUPPORTED_CURRENCIES,
                    tagPrefix = "currency_config_source",
                    onSelect = onSelectSource
                )

                // Target currency section
                CurrencySelectionSection(
                    title = stringResource(R.string.widget_currency_config_target),
                    selectedCode = targetCurrency,
                    currencyCodes = CurrencyWidgetHelper.SUPPORTED_CURRENCIES,
                    tagPrefix = "currency_config_target",
                    onSelect = onSelectTarget
                )

                // Hint card
                GlassCardContainer(
                    glassProps = glassProps,
                    borderStroke = hairlineBorder,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    glowScale = 0.35f
                ) {
                    Text(
                        text = stringResource(R.string.widget_currency_config_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Bottom action bar matching GlassDialogStyles
            val cancelInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                        .pressScale(cancelInteraction)
                        .testTag("currency_config_cancel_button"),
                    glassState = glassState,
                    shape = GlassDialogDefaults.PrimaryActionButtonShape,
                    customBgColor = GlassDialogDefaults.cardBackgroundColor(),
                    borderStroke = hairlineBorder,
                    onClick = onCancel,
                    role = Role.Button,
                    interactionSource = cancelInteraction,
                    glowScale = 0.3f
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.widget_currency_config_cancel),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                GlassPrimaryActionPillButton(
                    text = stringResource(R.string.widget_currency_config_save),
                    icon = Icons.Rounded.Check,
                    onClick = onConfirm,
                    enabled = !isSaving,
                    glassState = glassState,
                    modifier = Modifier.weight(1.4f),
                    testTag = "currency_config_save_button"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrencySelectionSection(
    title: String,
    selectedCode: String,
    currencyCodes: List<String>,
    tagPrefix: String,
    onSelect: (String) -> Unit
) {
    val glassProps = LocalGlassProperties.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            currencyCodes.forEach { code ->
                val name = currencyLabelResId(code)?.let { stringResource(it) } ?: code.uppercase(Locale.ROOT)
                val isSelected = code == selectedCode
                val interactionSource = remember(code) { MutableInteractionSource() }
                val bgColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = isSelected)
                val borderColor = GlassDialogDefaults.pillOptionBorderColor(
                    selected = isSelected,
                    glassProps = glassProps
                )
                val codeColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                GlassSurface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource)
                        .testTag("${tagPrefix}_$code"),
                    shape = GlassDialogDefaults.PillShape,
                    borderStroke = BorderStroke(
                        width = if (isSelected) 1.dp else 0.75.dp,
                        color = borderColor
                    ),
                    customBgColor = bgColor,
                    onClick = { onSelect(code) },
                    selected = isSelected,
                    role = Role.RadioButton,
                    interactionSource = interactionSource,
                    glowScale = if (isSelected) 0.45f else 0.0f
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = code,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = codeColor,
                            maxLines = 1
                        )
                        Text(
                            text = name,
                            fontSize = 12.sp,
                            color = codeColor.copy(alpha = if (isSelected) 0.92f else 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

internal fun currencyLabelResId(code: String): Int? = when (code.uppercase(Locale.ROOT)) {
    "EUR" -> R.string.unit_name_eur
    "USD" -> R.string.unit_name_usd
    "GBP" -> R.string.unit_name_gbp
    "CHF" -> R.string.unit_name_chf
    "JPY" -> R.string.unit_name_jpy
    "CAD" -> R.string.unit_name_cad
    "AUD" -> R.string.unit_name_aud
    "CNY" -> R.string.unit_name_cny
    "PLN" -> R.string.unit_name_pln
    "SEK" -> R.string.unit_name_sek
    "NOK" -> R.string.unit_name_nok
    "INR" -> R.string.unit_name_inr
    else -> null
}
