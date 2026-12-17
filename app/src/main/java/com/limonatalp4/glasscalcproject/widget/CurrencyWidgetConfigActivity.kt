package com.limonatalp4.glasscalcproject.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.theme.GlassCalcTheme
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Konfigurations-Activity für das Währungsrechner-Widget ([CurrencyWidget]).
 * Wird beim Hinzufügen oder Rekonfigurieren des Widgets geöffnet und erlaubt die Auswahl
 * von Basis- und Zielwährung ohne Dropdown-Menüs im RemoteViews-Kontext.
 */
class CurrencyWidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Bei Abbruch (z. B. Zurück-Taste) Widget-Platzierung sauber abbrechen
        setResult(
            Activity.RESULT_CANCELED,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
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
                runCatching {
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

            LaunchedEffect(appWidgetId) {
                if (!initialLoaded) {
                    val savedPair = loadExistingWidgetCurrencies(appContext, appWidgetId)
                    if (savedPair != null) {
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
                    onSelectSource = { chosen ->
                        if (chosen == targetCurrency) {
                            targetCurrency = sourceCurrency
                        }
                        sourceCurrency = chosen
                    },
                    onSelectTarget = { chosen ->
                        if (chosen == sourceCurrency) {
                            sourceCurrency = targetCurrency
                        }
                        targetCurrency = chosen
                    },
                    onSwap = {
                        val prevSource = sourceCurrency
                        sourceCurrency = targetCurrency
                        targetCurrency = prevSource
                    },
                    onCancel = { finish() },
                    onConfirm = {
                        coroutineScope.launch {
                            applyConfigurationAndFinish(
                                context = appContext,
                                appWidgetId = appWidgetId,
                                sourceCurrency = sourceCurrency,
                                targetCurrency = targetCurrency,
                                cachedRates = rates
                            )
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
        cachedRates: Map<String, Double>
    ) {
        val localizedContext = createLocalizedWidgetContext(
            context = context,
            languageTag = GlassCalcPreferences(context).widgetAppSettingsFlow.first().languageTag
        )
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            val effectiveRates = cachedRates.ifEmpty {
                GlassCalcPreferences(context).cachedCurrencyRatesFlow.first()?.rates.orEmpty()
            }

            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val activeField = prefs[CurrencyWidget.KEY_ACTIVE_FIELD] ?: CurrencyWidget.FIELD_SOURCE
                val sourceAmount = prefs[CurrencyWidget.KEY_SOURCE_AMOUNT] ?: CurrencyWidget.DEFAULT_SOURCE_AMOUNT
                val targetAmount = prefs[CurrencyWidget.KEY_TARGET_AMOUNT] ?: "—"

                prefs.toMutablePreferences().apply {
                    this[CurrencyWidget.KEY_SOURCE_CURRENCY] = sourceCurrency
                    this[CurrencyWidget.KEY_TARGET_CURRENCY] = targetCurrency
                    if (effectiveRates.isNotEmpty()) {
                        if (activeField == CurrencyWidget.FIELD_SOURCE) {
                            this[CurrencyWidget.KEY_TARGET_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = sourceAmount,
                                fromCurrency = sourceCurrency,
                                toCurrency = targetCurrency,
                                rates = effectiveRates
                            ) ?: "—"
                        } else {
                            this[CurrencyWidget.KEY_SOURCE_AMOUNT] = CurrencyWidgetHelper.computeCurrencyConversion(
                                amountText = targetAmount,
                                fromCurrency = targetCurrency,
                                toCurrency = sourceCurrency,
                                rates = effectiveRates
                            ) ?: "—"
                        }
                        val unitRate = CurrencyRepository.formatExchangeRate(
                            fromCurrency = sourceCurrency,
                            toCurrency = targetCurrency,
                            rates = effectiveRates
                        )
                        if (unitRate != null) {
                            this[CurrencyWidget.KEY_RATE_INFO] =
                                "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(unitRate)} $targetCurrency"
                            this[CurrencyWidget.KEY_IS_ERROR] = false
                        }
                    } else {
                        this[CurrencyWidget.KEY_RATE_INFO] =
                            resolveWidgetString(localizedContext, R.string.widget_currency_name)
                    }
                }
            }
            CurrencyWidget().update(context, glanceId)
        }

        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )
        finish()
    }

    private suspend fun loadExistingWidgetCurrencies(
        context: Context,
        appWidgetId: Int
    ): Pair<String, String>? {
        return runCatching {
            val manager = GlanceAppWidgetManager(context)
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val src = prefs[CurrencyWidget.KEY_SOURCE_CURRENCY] ?: CurrencyWidget.DEFAULT_SOURCE_CURRENCY
            val dst = prefs[CurrencyWidget.KEY_TARGET_CURRENCY] ?: CurrencyWidget.DEFAULT_TARGET_CURRENCY
            src to dst
        }.getOrNull()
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
    onConfirm: () -> Unit
) {
    val glassProps = LocalGlassProperties.current
    val pillShape = GlassDialogDefaults.UnifiedPillShape
    val borderStroke = GlassDialogDefaults.dialogShellGlassBorder(glassProps)

    val previewRate = remember(sourceCurrency, targetCurrency, rates) {
        if (rates.isNotEmpty()) {
            CurrencyRepository.formatExchangeRate(sourceCurrency, targetCurrency, rates)
        } else {
            null
        }
    }
    val previewConverted = remember(sourceCurrency, targetCurrency, rates) {
        if (rates.isNotEmpty()) {
            CurrencyWidgetHelper.computeCurrencyConversion("100", sourceCurrency, targetCurrency, rates)
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glassProps.backgroundBrush)
            .statusBarsPadding()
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
                // Live pair preview card
                Surface(
                    shape = pillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = borderStroke,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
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
                                    text = "1 $sourceCurrency = ${CurrencyWidgetHelper.formatRate(previewRate)} $targetCurrency",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        IconButton(
                            onClick = onSwap,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                                .testTag("currency_config_swap_button")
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

                // Base currency section
                CurrencySelectionSection(
                    title = stringResource(R.string.widget_currency_config_base),
                    selectedCode = sourceCurrency,
                    currencyCodes = CurrencyWidgetHelper.SUPPORTED_CURRENCIES,
                    pillShape = pillShape,
                    borderStroke = borderStroke,
                    tagPrefix = "currency_config_source",
                    onSelect = onSelectSource
                )

                // Target currency section
                CurrencySelectionSection(
                    title = stringResource(R.string.widget_currency_config_target),
                    selectedCode = targetCurrency,
                    currencyCodes = CurrencyWidgetHelper.SUPPORTED_CURRENCIES,
                    pillShape = pillShape,
                    borderStroke = borderStroke,
                    tagPrefix = "currency_config_target",
                    onSelect = onSelectTarget
                )

                // Hint card
                Surface(
                    shape = pillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = borderStroke,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.widget_currency_config_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Bottom action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = pillShape,
                    border = borderStroke,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("currency_config_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.widget_currency_config_cancel),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onConfirm,
                    shape = pillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("currency_config_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.widget_currency_config_save),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
    pillShape: androidx.compose.ui.graphics.Shape,
    borderStroke: BorderStroke,
    tagPrefix: String,
    onSelect: (String) -> Unit
) {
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
                val name = stringResource(currencyLabelResId(code))
                val isSelected = code == selectedCode
                val bgColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
                val contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    shape = pillShape,
                    color = bgColor,
                    border = if (isSelected) null else borderStroke,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(pillShape)
                        .clickable { onSelect(code) }
                        .testTag("${tagPrefix}_$code")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = code,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = contentColor,
                            maxLines = 1
                        )
                        Text(
                            text = name,
                            fontSize = 12.sp,
                            color = contentColor.copy(alpha = if (isSelected) 0.9f else 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

internal fun currencyLabelResId(code: String): Int = when (code.uppercase()) {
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
    else -> R.string.unit_name_eur
}
