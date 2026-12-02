package com.limonatalp4.glasscalcproject.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.material3.ColorProviders
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.limonatalp4.glasscalcproject.MainActivity
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.domain.evaluator.EvaluationResult
import com.limonatalp4.glasscalcproject.domain.evaluator.ExpressionEvaluator
import com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme
import com.limonatalp4.glasscalcproject.ui.theme.resolveGlassColorScheme
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

class GlassCalcWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext ?: context
        val preferences = GlassCalcPreferences(appContext)
        val initialSettings = runCatching {
            withTimeoutOrNull(1500L) {
                preferences.widgetAppSettingsFlow.first()
            }
        }.getOrNull() ?: WidgetAppSettings()
        val initialCalculation = runCatching {
            withTimeoutOrNull(1500L) {
                preferences.savedStateFlow.first()
            }
        }.getOrNull()

        provideContent {
            val appSettings by remember(appContext) {
                preferences.widgetAppSettingsFlow
            }.collectAsState(initial = initialSettings)

            val widgetPrefs = currentState<Preferences>()
            val rawExpr = widgetPrefs[KEY_EXPRESSION]
            val rawResult = widgetPrefs[KEY_RESULT]
            val hasError = widgetPrefs[KEY_HAS_ERROR] ?: false

            val expression = when {
                rawExpr != null -> rawExpr
                initialCalculation != null && WidgetSyncHelper.isWidgetCompatible(initialCalculation.first) -> initialCalculation.first
                else -> ""
            }
            val result = when {
                rawExpr != null -> rawResult ?: "0"
                initialCalculation != null && WidgetSyncHelper.isWidgetCompatible(initialCalculation.first) -> initialCalculation.second
                else -> "0"
            }

            val localizedContext = remember(appContext, appSettings.languageTag) {
                createLocalizedWidgetContext(appContext, appSettings.languageTag)
            }
            val themeStyle = remember(appContext, appSettings) {
                resolveWidgetThemeStyle(appContext, appSettings)
            }

            if (themeStyle.colorProviders != null) {
                GlanceTheme(colors = themeStyle.colorProviders) {
                    GlassCalcQuickWidgetContent(
                        context = localizedContext,
                        expression = expression,
                        result = result,
                        hasError = hasError,
                        themeStyle = themeStyle
                    )
                }
            } else {
                GlanceTheme {
                    GlassCalcQuickWidgetContent(
                        context = localizedContext,
                        expression = expression,
                        result = result,
                        hasError = hasError,
                        themeStyle = themeStyle
                    )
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
        if (providerInfo == null) {
            // Stale/deleted widget ID (no AppWidgetProviderInfo) — ignore safely instead of crashing
            return
        }
        val fallbackViews = RemoteViews(context.packageName, R.layout.widget_glass_initial_layout)
        runCatching {
            appWidgetManager?.updateAppWidget(appWidgetId, fallbackViews)
        }
    }

    companion object {
        val SMALL_COMPACT_SIZE = DpSize(160.dp, 220.dp)
        val COMPACT_3X4_SIZE = DpSize(180.dp, 280.dp)
        val FULL_4X5_SIZE = DpSize(240.dp, 380.dp)

        val RESPONSIVE_SIZES = setOf(
            SMALL_COMPACT_SIZE,
            COMPACT_3X4_SIZE,
            FULL_4X5_SIZE
        )

        const val EXTRA_WIDGET_EXPRESSION = "extra_widget_expression"
        const val EXTRA_WIDGET_RESULT = "extra_widget_result"

        val KEY_EXPRESSION = stringPreferencesKey("widget_expression")
        val KEY_RESULT = stringPreferencesKey("widget_result")
        val KEY_JUST_CALCULATED = booleanPreferencesKey("widget_just_calculated")
        val KEY_HAS_ERROR = booleanPreferencesKey("widget_has_error")
        val PARAM_KEY = ActionParameters.Key<String>("key_value")
        val PARAM_WIDGET_EXPRESSION = ActionParameters.Key<String>(EXTRA_WIDGET_EXPRESSION)
        val PARAM_WIDGET_RESULT = ActionParameters.Key<String>(EXTRA_WIDGET_RESULT)

        private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        internal fun createOpenAppIntent(
            context: Context,
            expression: String,
            result: String?,
            hasError: Boolean = false
        ): Intent {
            val appContext = context.applicationContext ?: context
            return Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (expression.isNotBlank()) {
                    putExtra(EXTRA_WIDGET_EXPRESSION, expression)
                    if (!hasError && !result.isNullOrBlank()) {
                        putExtra(EXTRA_WIDGET_RESULT, result)
                    }
                }
            }
        }

        internal fun createOpenAppActionParameters(
            expression: String,
            result: String?,
            hasError: Boolean = false
        ): ActionParameters {
            if (expression.isBlank()) return actionParametersOf()
            return if (!hasError && !result.isNullOrBlank()) {
                actionParametersOf(
                    PARAM_WIDGET_EXPRESSION to expression,
                    PARAM_WIDGET_RESULT to result
                )
            } else {
                actionParametersOf(
                    PARAM_WIDGET_EXPRESSION to expression
                )
            }
        }

        internal suspend fun getValidGlanceIds(context: Context): List<GlanceId> {
            val appContext = context.applicationContext ?: context
            val appWidgetManager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull()
                ?: return emptyList()
            val expectedProvider = ComponentName(appContext, GlassCalcWidgetReceiver::class.java)
            val boundIds = runCatching {
                appWidgetManager.getAppWidgetIds(expectedProvider).toSet()
            }.getOrDefault(emptySet())
            if (boundIds.isEmpty()) return emptyList()

            val glanceManager = GlanceAppWidgetManager(appContext)
            val glanceIds = runCatching {
                glanceManager.getGlanceIds(GlassCalcWidget::class.java)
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

        suspend fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext ?: context
            runCatching {
                val validIds = getValidGlanceIds(appContext)
                if (validIds.isEmpty()) return@runCatching
                val widget = GlassCalcWidget()
                validIds.forEach { glanceId ->
                    runCatching {
                        widget.update(appContext, glanceId)
                    }
                }
            }
        }

        fun requestUpdateAll(context: Context) {
            val appContext = context.applicationContext ?: context
            widgetUpdateScope.launch {
                updateAllWidgets(appContext)
            }
        }
    }
}

internal enum class WidgetButtonKind {
    NUMBER,
    OPERATOR,
    ACTION_CLEAR,
    EQUALS
}

internal data class WidgetThemeStyle(
    val resolvedTheme: AppTheme,
    val colorProviders: ColorProviders?,
    val glassBackgroundResId: Int,
    val displayBackgroundResId: Int,
    val numberKeyGlassResId: Int,
    val numberKeyTintColor: ColorProvider?,
    val accentKeyTintColor: ColorProvider?,
    val keyBorderTintColor: ColorProvider?,
    val mutedExpressionColor: ColorProvider?
)

internal fun resolveWidgetThemeStyle(
    context: Context,
    settings: WidgetAppSettings,
    powerSaveOverride: Boolean? = null,
    systemDarkOverride: Boolean? = null
): WidgetThemeStyle {
    val systemDark = systemDarkOverride ?: (
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        )
    val effectiveApi = if (settings.simulatedApiEnabled) {
        settings.simulatedApiLevel
    } else {
        Build.VERSION.SDK_INT
    }
    val selectedTheme = settings.savedTheme ?: if (effectiveApi >= 31) {
        AppTheme.MATERIAL_YOU
    } else {
        AppTheme.AUTOMATIC
    }
    val isPowerSave = powerSaveOverride ?: readPowerSaveMode(context)
    val resolvedTheme = resolveEffectiveTheme(
        selectedTheme = selectedTheme,
        systemDark = systemDark,
        isPowerSaveMode = isPowerSave,
        effectiveApiLevel = effectiveApi
    )

    if (resolvedTheme == AppTheme.MATERIAL_YOU && Build.VERSION.SDK_INT >= 31) {
        val lightScheme = resolveGlassColorScheme(
            context = context,
            resolvedTheme = AppTheme.MATERIAL_YOU,
            systemDark = false,
            customAccentColorArgb = null
        )
        val darkScheme = resolveGlassColorScheme(
            context = context,
            resolvedTheme = AppTheme.MATERIAL_YOU,
            systemDark = true,
            customAccentColorArgb = null
        )
        return WidgetThemeStyle(
            resolvedTheme = resolvedTheme,
            colorProviders = null,
            glassBackgroundResId = R.drawable.widget_glass_bg_material_you,
            displayBackgroundResId = R.drawable.widget_display_bg_material_you,
            numberKeyGlassResId = R.drawable.widget_key_pill_glass,
            numberKeyTintColor = null,
            accentKeyTintColor = null,
            keyBorderTintColor = null,
            mutedExpressionColor = ColorProvider(
                day = lightScheme.onSurfaceVariant.copy(alpha = 0.45f),
                night = darkScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        )
    }

    return when (resolvedTheme) {
        AppTheme.AUTOMATIC -> {
            val lightScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.WHITE_MODE,
                systemDark = false,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            val darkScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.STANDARD_DARK,
                systemDark = true,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            WidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = lightScheme, dark = darkScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg,
                displayBackgroundResId = R.drawable.widget_display_bg,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass,
                numberKeyTintColor = ColorProvider(
                    day = lightScheme.surfaceVariant.copy(alpha = 1f),
                    night = darkScheme.surfaceVariant.copy(alpha = 1f)
                ),
                accentKeyTintColor = ColorProvider(
                    day = lightScheme.primary.copy(alpha = 1f),
                    night = darkScheme.primary.copy(alpha = 1f)
                ),
                keyBorderTintColor = ColorProvider(
                    day = lightScheme.primary.copy(alpha = 1f),
                    night = darkScheme.primary.copy(alpha = 1f)
                ),
                mutedExpressionColor = ColorProvider(
                    day = lightScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    night = darkScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            )
        }
        AppTheme.WHITE_MODE -> {
            val lightScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.WHITE_MODE,
                systemDark = false,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            WidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = lightScheme, dark = lightScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg_light,
                displayBackgroundResId = R.drawable.widget_display_bg_light,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass_light,
                numberKeyTintColor = ColorProvider(
                    day = lightScheme.surfaceVariant.copy(alpha = 1f),
                    night = lightScheme.surfaceVariant.copy(alpha = 1f)
                ),
                accentKeyTintColor = ColorProvider(
                    day = lightScheme.primary.copy(alpha = 1f),
                    night = lightScheme.primary.copy(alpha = 1f)
                ),
                keyBorderTintColor = ColorProvider(
                    day = lightScheme.primary.copy(alpha = 1f),
                    night = lightScheme.primary.copy(alpha = 1f)
                ),
                mutedExpressionColor = ColorProvider(
                    day = lightScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    night = lightScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            )
        }
        AppTheme.STANDARD_DARK -> {
            val darkScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.STANDARD_DARK,
                systemDark = true,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            WidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = darkScheme, dark = darkScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg_dark,
                displayBackgroundResId = R.drawable.widget_display_bg_dark,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass_dark,
                numberKeyTintColor = ColorProvider(
                    day = darkScheme.surfaceVariant.copy(alpha = 1f),
                    night = darkScheme.surfaceVariant.copy(alpha = 1f)
                ),
                accentKeyTintColor = ColorProvider(
                    day = darkScheme.primary.copy(alpha = 1f),
                    night = darkScheme.primary.copy(alpha = 1f)
                ),
                keyBorderTintColor = ColorProvider(
                    day = darkScheme.primary.copy(alpha = 1f),
                    night = darkScheme.primary.copy(alpha = 1f)
                ),
                mutedExpressionColor = ColorProvider(
                    day = darkScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    night = darkScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            )
        }
        AppTheme.DARK_MODE -> {
            val amoledScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.DARK_MODE,
                systemDark = true,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            WidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = amoledScheme, dark = amoledScheme),
                glassBackgroundResId = R.drawable.widget_glass_bg_amoled,
                displayBackgroundResId = R.drawable.widget_display_bg_amoled,
                numberKeyGlassResId = R.drawable.widget_key_pill_glass_dark,
                numberKeyTintColor = ColorProvider(
                    day = amoledScheme.surfaceVariant.copy(alpha = 1f),
                    night = amoledScheme.surfaceVariant.copy(alpha = 1f)
                ),
                accentKeyTintColor = ColorProvider(
                    day = amoledScheme.primary.copy(alpha = 1f),
                    night = amoledScheme.primary.copy(alpha = 1f)
                ),
                keyBorderTintColor = ColorProvider(
                    day = amoledScheme.primary.copy(alpha = 1f),
                    night = amoledScheme.primary.copy(alpha = 1f)
                ),
                mutedExpressionColor = ColorProvider(
                    day = amoledScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    night = amoledScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            )
        }
        AppTheme.MATERIAL_YOU -> {
            // API < 31 fallback resolved by resolveGlassColorScheme
            val fallbackScheme = resolveGlassColorScheme(
                context = context,
                resolvedTheme = AppTheme.MATERIAL_YOU,
                systemDark = systemDark,
                customAccentColorArgb = settings.customAccentColorArgb
            )
            WidgetThemeStyle(
                resolvedTheme = resolvedTheme,
                colorProviders = ColorProviders(light = fallbackScheme, dark = fallbackScheme),
                glassBackgroundResId = if (systemDark) R.drawable.widget_glass_bg_dark else R.drawable.widget_glass_bg_light,
                displayBackgroundResId = if (systemDark) R.drawable.widget_display_bg_dark else R.drawable.widget_display_bg_light,
                numberKeyGlassResId = if (systemDark) R.drawable.widget_key_pill_glass_dark else R.drawable.widget_key_pill_glass_light,
                numberKeyTintColor = ColorProvider(
                    day = fallbackScheme.surfaceVariant.copy(alpha = 1f),
                    night = fallbackScheme.surfaceVariant.copy(alpha = 1f)
                ),
                accentKeyTintColor = ColorProvider(
                    day = fallbackScheme.primary.copy(alpha = 1f),
                    night = fallbackScheme.primary.copy(alpha = 1f)
                ),
                keyBorderTintColor = ColorProvider(
                    day = fallbackScheme.primary.copy(alpha = 1f),
                    night = fallbackScheme.primary.copy(alpha = 1f)
                ),
                mutedExpressionColor = ColorProvider(
                    day = fallbackScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    night = fallbackScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            )
        }
    }
}

private fun createLocalizedWidgetContext(context: Context, languageTag: String): Context {
    val effectiveTag = CalculatorViewModel.resolveEffectiveLanguageTag(languageTag)
    val locale = Locale.forLanguageTag(effectiveTag)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return runCatching { context.createConfigurationContext(config) }.getOrDefault(context)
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

internal enum class WidgetLayoutMode {
    SMALL_COMPACT,
    COMPACT_3X4,
    FULL_4X5
}

internal data class WidgetResponsiveStyle(
    val layoutMode: WidgetLayoutMode,
    val keypadRows: List<List<Pair<String, WidgetButtonKind>>>,
    val outerPadding: Dp,
    val sectionSpacing: Dp,
    val keyHeight: Dp,
    val keySpacing: Dp,
    val keyCornerRadius: Dp,
    val displayHeight: Dp,
    val displayCornerRadius: Dp,
    val displayHorizontalPadding: Dp,
    val displayVerticalPadding: Dp,
    val expressionFontSize: TextUnit,
    val resultFontSize: TextUnit,
    val keyFontSize: TextUnit
)

private val COMPACT_4X4_KEYPAD_ROWS: List<List<Pair<String, WidgetButtonKind>>> = listOf(
    listOf("7" to WidgetButtonKind.NUMBER, "8" to WidgetButtonKind.NUMBER, "9" to WidgetButtonKind.NUMBER, "÷" to WidgetButtonKind.OPERATOR),
    listOf("4" to WidgetButtonKind.NUMBER, "5" to WidgetButtonKind.NUMBER, "6" to WidgetButtonKind.NUMBER, "×" to WidgetButtonKind.OPERATOR),
    listOf("1" to WidgetButtonKind.NUMBER, "2" to WidgetButtonKind.NUMBER, "3" to WidgetButtonKind.NUMBER, "−" to WidgetButtonKind.OPERATOR),
    listOf("AC" to WidgetButtonKind.ACTION_CLEAR, "0" to WidgetButtonKind.NUMBER, "=" to WidgetButtonKind.EQUALS, "+" to WidgetButtonKind.OPERATOR)
)

private val FULL_4X5_KEYPAD_ROWS: List<List<Pair<String, WidgetButtonKind>>> = listOf(
    listOf("AC" to WidgetButtonKind.ACTION_CLEAR, "DEL" to WidgetButtonKind.ACTION_CLEAR, "%" to WidgetButtonKind.OPERATOR, "÷" to WidgetButtonKind.OPERATOR),
    listOf("7" to WidgetButtonKind.NUMBER, "8" to WidgetButtonKind.NUMBER, "9" to WidgetButtonKind.NUMBER, "×" to WidgetButtonKind.OPERATOR),
    listOf("4" to WidgetButtonKind.NUMBER, "5" to WidgetButtonKind.NUMBER, "6" to WidgetButtonKind.NUMBER, "−" to WidgetButtonKind.OPERATOR),
    listOf("1" to WidgetButtonKind.NUMBER, "2" to WidgetButtonKind.NUMBER, "3" to WidgetButtonKind.NUMBER, "+" to WidgetButtonKind.OPERATOR),
    listOf("±" to WidgetButtonKind.OPERATOR, "0" to WidgetButtonKind.NUMBER, "," to WidgetButtonKind.NUMBER, "=" to WidgetButtonKind.EQUALS)
)

internal fun resolveWidgetLayoutMode(size: DpSize): WidgetLayoutMode {
    val safeWidth = if (size.width.value.isFinite() && size.width > 0.dp) size.width else 240.dp
    val safeHeight = if (size.height.value.isFinite() && size.height > 0.dp) size.height else 380.dp
    return when {
        safeWidth >= 240.dp && safeHeight >= 380.dp -> WidgetLayoutMode.FULL_4X5
        safeWidth >= 180.dp && safeHeight >= 280.dp -> WidgetLayoutMode.COMPACT_3X4
        else -> WidgetLayoutMode.SMALL_COMPACT
    }
}

/**
 * Returns rigid, fixed-height style tokens per responsive bucket.
 * Anything larger than 4x5 keeps the exact same FULL_4X5 dimensions and never stretches vertically.
 */
internal fun resolveWidgetResponsiveStyle(size: DpSize): WidgetResponsiveStyle {
    val layoutMode = resolveWidgetLayoutMode(size)
    return when (layoutMode) {
        // Total rigid height: 6 + 52 + 6 + 4*34 + 3*4 + 6 = 218dp (fits 160x220; col width = 34dp)
        WidgetLayoutMode.SMALL_COMPACT -> WidgetResponsiveStyle(
            layoutMode = layoutMode,
            keypadRows = COMPACT_4X4_KEYPAD_ROWS,
            outerPadding = 6.dp,
            sectionSpacing = 6.dp,
            keyHeight = 34.dp,
            keySpacing = 4.dp,
            keyCornerRadius = 17.dp,
            displayHeight = 52.dp,
            displayCornerRadius = 14.dp,
            displayHorizontalPadding = 10.dp,
            displayVerticalPadding = 4.dp,
            expressionFontSize = 11.5.sp,
            resultFontSize = 18.sp,
            keyFontSize = 14.sp
        )
        // 3x4 compact 4x4 grid. Total rigid height: 6 + 64 + 8 + 4*38 + 3*6 + 6 = 248dp (fits 180x280; col width = 39dp)
        WidgetLayoutMode.COMPACT_3X4 -> WidgetResponsiveStyle(
            layoutMode = layoutMode,
            keypadRows = COMPACT_4X4_KEYPAD_ROWS,
            outerPadding = 6.dp,
            sectionSpacing = 8.dp,
            keyHeight = 38.dp,
            keySpacing = 4.dp,
            keyCornerRadius = 19.dp,
            displayHeight = 64.dp,
            displayCornerRadius = 16.dp,
            displayHorizontalPadding = 12.dp,
            displayVerticalPadding = 6.dp,
            expressionFontSize = 13.sp,
            resultFontSize = 22.sp,
            keyFontSize = 15.5.sp
        )
        // 4x5 & all larger sizes. Total rigid height: 8 + 80 + 8 + 5*48 + 4*6 + 8 = 376dp (fits 240x380+; col width = 51.5dp)
        WidgetLayoutMode.FULL_4X5 -> WidgetResponsiveStyle(
            layoutMode = layoutMode,
            keypadRows = FULL_4X5_KEYPAD_ROWS,
            outerPadding = 8.dp,
            sectionSpacing = 8.dp,
            keyHeight = 48.dp,
            keySpacing = 6.dp,
            keyCornerRadius = 24.dp,
            displayHeight = 80.dp,
            displayCornerRadius = 18.dp,
            displayHorizontalPadding = 14.dp,
            displayVerticalPadding = 8.dp,
            expressionFontSize = 14.sp,
            resultFontSize = 25.sp,
            keyFontSize = 18.sp
        )
    }
}

@Composable
internal fun GlassCalcQuickWidgetContent(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean = false,
    themeStyle: WidgetThemeStyle
) {
    val style = resolveWidgetResponsiveStyle(LocalSize.current)
    val colors = GlanceTheme.colors
    val openAppIntent = GlassCalcWidget.createOpenAppIntent(
        context = context,
        expression = expression,
        result = result,
        hasError = hasError
    )
    val openAppParameters = GlassCalcWidget.createOpenAppActionParameters(
        expression = expression,
        result = result,
        hasError = hasError
    )
    val openAppAction = actionStartActivity(openAppIntent, openAppParameters)

    val expressionColor = if (expression.isEmpty()) {
        themeStyle.mutedExpressionColor ?: colors.onSurfaceVariant
    } else {
        colors.onSurfaceVariant
    }

    // Outer Box provides centered placement without stretching the wrap-content calculator vertically
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .padding(style.outerPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .wrapContentHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WidgetDisplayCard(
                context = context,
                expression = expression,
                result = result,
                hasError = hasError,
                style = style,
                themeStyle = themeStyle,
                expressionColor = expressionColor,
                openAppAction = openAppAction,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(style.displayHeight)
            )

            Spacer(modifier = GlanceModifier.height(style.sectionSpacing))

            RigidKeypadColumn(
                style = style,
                themeStyle = themeStyle
            )
        }
    }
}

@Composable
private fun RigidKeypadColumn(
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle
) {
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        style.keypadRows.forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) {
                Spacer(modifier = GlanceModifier.height(style.keySpacing))
            }
            RigidKeypadRow(
                rowItems = rowItems,
                style = style,
                themeStyle = themeStyle
            )
        }
    }
}

@Composable
private fun RigidKeypadRow(
    rowItems: List<Pair<String, WidgetButtonKind>>,
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(style.keyHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowItems.forEachIndexed { colIndex, (label, kind) ->
            if (colIndex > 0) {
                Spacer(modifier = GlanceModifier.width(style.keySpacing))
            }
            WidgetCalcKey(
                label = label,
                kind = kind,
                style = style,
                themeStyle = themeStyle,
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(style.keyHeight)
            )
        }
    }
}

@Composable
private fun WidgetDisplayCard(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean,
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle,
    expressionColor: ColorProvider,
    openAppAction: androidx.glance.action.Action,
    modifier: GlanceModifier = GlanceModifier
) {
    val colors = GlanceTheme.colors
    Column(
        modifier = modifier
            .cornerRadius(style.displayCornerRadius)
            .background(ImageProvider(themeStyle.displayBackgroundResId))
            .clickable(openAppAction)
            .padding(
                horizontal = style.displayHorizontalPadding,
                vertical = style.displayVerticalPadding
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.End
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_open_app),
                contentDescription = context.getString(R.string.widget_open_app_desc),
                colorFilter = ColorFilter.tint(colors.primary),
                modifier = GlanceModifier.size(13.dp)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = if (expression.isEmpty()) "0" else expression,
                style = TextStyle(
                    color = expressionColor,
                    fontSize = style.expressionFontSize,
                    textAlign = TextAlign.End
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
        }
        Text(
            text = result,
            style = TextStyle(
                color = if (hasError) colors.error else colors.primary,
                fontSize = style.resultFontSize,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetCalcKey(
    label: String,
    kind: WidgetButtonKind,
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle,
    modifier: GlanceModifier = GlanceModifier
) {
    val colors = GlanceTheme.colors
    val isInvertedAccentKey = kind != WidgetButtonKind.NUMBER
    val backgroundColor = if (isInvertedAccentKey) {
        themeStyle.accentKeyTintColor ?: colors.primary
    } else {
        themeStyle.numberKeyTintColor ?: colors.surfaceVariant
    }
    val textColor = if (isInvertedAccentKey) {
        colors.onPrimary
    } else {
        colors.primary
    }
    val effectiveFontSize = if (label.length >= 2) {
        (style.keyFontSize.value * 0.72f).coerceAtLeast(9.5f).sp
    } else {
        style.keyFontSize
    }

    val action = when (label) {
        "AC", "C" -> actionRunCallback<WidgetClearAction>()
        "DEL", "⌫" -> actionRunCallback<WidgetBackspaceAction>()
        "=" -> actionRunCallback<WidgetEqualsAction>()
        "±" -> actionRunCallback<WidgetToggleSignAction>()
        else -> actionRunCallback<WidgetAppendKeyAction>(
            actionParametersOf(GlassCalcWidget.PARAM_KEY to label)
        )
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .size(style.keyHeight)
                .background(
                    imageProvider = ImageProvider(R.drawable.widget_button_bg),
                    colorFilter = ColorFilter.tint(backgroundColor)
                )
                .cornerRadius(style.keyCornerRadius)
                .clickable(action),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = textColor,
                    fontSize = effectiveFontSize,
                    fontWeight = if (isInvertedAccentKey) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }
    }
}

internal object WidgetExpressionHelper {
    private val evaluator = ExpressionEvaluator()
    private val binaryOperators = setOf("+", "−", "-", "×", "*", "÷", "/")
    private val allOperators = binaryOperators + "%"

    fun isOperator(token: String): Boolean = token in allOperators
    fun isBinaryOperator(token: String): Boolean = token in binaryOperators

    fun appendToken(
        currentExpr: String,
        currentResult: String,
        justCalculated: Boolean,
        hasError: Boolean,
        key: String
    ): String {
        val baseExpr = when {
            hasError -> ""
            justCalculated -> {
                if (isOperator(key) && currentResult.isNotEmpty()) {
                    currentResult.replace("-", "−")
                } else {
                    ""
                }
            }
            else -> currentExpr
        }

        if (key == ",") {
            val lastNumberSegment = baseExpr.takeLastWhile { it.isDigit() || it == ',' || it == '.' }
            if (lastNumberSegment.contains(',') || lastNumberSegment.contains('.')) {
                return baseExpr
            }
            val lastChar = baseExpr.lastOrNull()?.toString()
            return if (baseExpr.isEmpty() || (lastChar != null && isBinaryOperator(lastChar))) {
                "${baseExpr}0,"
            } else {
                "$baseExpr,"
            }
        }

        if (isBinaryOperator(key)) {
            if (baseExpr.isEmpty()) {
                return if (key == "−" || key == "-") "−" else ""
            }
            if (baseExpr == "−" || baseExpr == "-") {
                return baseExpr
            }
            val lastChar = baseExpr.last().toString()
            if (isBinaryOperator(lastChar)) {
                return baseExpr.dropLast(1) + key
            }
            return baseExpr + key
        }

        if (key == "%") {
            if (baseExpr.isEmpty()) return ""
            val lastChar = baseExpr.last().toString()
            if (isOperator(lastChar)) return baseExpr
            return baseExpr + key
        }

        return baseExpr + key
    }

    fun toggleSign(
        currentExpr: String,
        currentResult: String,
        justCalculated: Boolean,
        hasError: Boolean
    ): String {
        if (hasError) return "−"
        val source = if (justCalculated && currentResult.isNotEmpty()) {
            currentResult.replace("-", "−")
        } else {
            currentExpr
        }
        return when {
            source.isEmpty() -> "−"
            source.startsWith("−") || source.startsWith("-") -> source.drop(1)
            else -> "−$source"
        }
    }

    fun evaluatePreviewOrNull(expr: String, angleMode: AngleMode = AngleMode.DEG): String? {
        if (expr.isBlank()) return "0"
        val lastChar = expr.trimEnd().lastOrNull()?.toString()
        if (lastChar != null && isBinaryOperator(lastChar)) return null
        return when (val res = evaluator.evaluate(expr, angleMode)) {
            is EvaluationResult.Success -> res.formatted
            is EvaluationResult.Error -> null
        }
    }

    fun evaluateFinal(
        context: Context,
        expr: String,
        angleMode: AngleMode = AngleMode.DEG
    ): Pair<String, Boolean> {
        if (expr.isBlank()) return "0" to false
        return when (val res = evaluator.evaluate(expr, angleMode)) {
            is EvaluationResult.Success -> res.formatted to true
            is EvaluationResult.Error -> context.getString(res.messageResId) to false
        }
    }
}

private suspend fun resolveWidgetActionSettings(context: Context): WidgetAppSettings {
    val appContext = context.applicationContext ?: context
    return runCatching {
        GlassCalcPreferences(appContext).widgetAppSettingsFlow.first()
    }.getOrDefault(WidgetAppSettings())
}

class WidgetAppendKeyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val key = parameters[GlassCalcWidget.PARAM_KEY] ?: return
        val settings = resolveWidgetActionSettings(context)

        var nextExpr = ""
        var nextResult = "0"
        var isError = false
        var isCalculated = false

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentExpr = prefs[GlassCalcWidget.KEY_EXPRESSION] ?: ""
            val currentResult = prefs[GlassCalcWidget.KEY_RESULT] ?: "0"
            val justCalculated = prefs[GlassCalcWidget.KEY_JUST_CALCULATED] ?: false
            val hasError = prefs[GlassCalcWidget.KEY_HAS_ERROR] ?: false

            nextExpr = WidgetExpressionHelper.appendToken(
                currentExpr = currentExpr,
                currentResult = currentResult,
                justCalculated = justCalculated,
                hasError = hasError,
                key = key
            )
            val preview = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr, settings.angleMode)
            }

            nextResult = when {
                nextExpr.isEmpty() -> "0"
                preview != null -> preview
                hasError -> "0"
                else -> currentResult
            }
            isError = false
            isCalculated = false

            prefs.toMutablePreferences().apply {
                this[GlassCalcWidget.KEY_EXPRESSION] = nextExpr
                this[GlassCalcWidget.KEY_RESULT] = nextResult
                this[GlassCalcWidget.KEY_JUST_CALCULATED] = isCalculated
                this[GlassCalcWidget.KEY_HAS_ERROR] = isError
            }
        }

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = nextExpr,
            result = nextResult,
            hasError = isError,
            justCalculated = isCalculated
        )
    }
}

class WidgetBackspaceAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val settings = resolveWidgetActionSettings(context)

        var nextExpr = ""
        var nextResult = "0"
        var isError = false
        var isCalculated = false

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentExpr = prefs[GlassCalcWidget.KEY_EXPRESSION] ?: ""
            nextExpr = if (currentExpr.isNotEmpty()) currentExpr.dropLast(1) else ""
            val preview = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr, settings.angleMode)
            }

            nextResult = when {
                nextExpr.isEmpty() -> "0"
                preview != null -> preview
                else -> "0"
            }
            isError = false
            isCalculated = false

            prefs.toMutablePreferences().apply {
                this[GlassCalcWidget.KEY_EXPRESSION] = nextExpr
                this[GlassCalcWidget.KEY_RESULT] = nextResult
                this[GlassCalcWidget.KEY_JUST_CALCULATED] = isCalculated
                this[GlassCalcWidget.KEY_HAS_ERROR] = isError
            }
        }

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = nextExpr,
            result = nextResult,
            hasError = isError,
            justCalculated = isCalculated
        )
    }
}

class WidgetClearAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[GlassCalcWidget.KEY_EXPRESSION] = ""
                this[GlassCalcWidget.KEY_RESULT] = "0"
                this[GlassCalcWidget.KEY_JUST_CALCULATED] = false
                this[GlassCalcWidget.KEY_HAS_ERROR] = false
            }
        }

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "",
            result = "0",
            hasError = false,
            justCalculated = false
        )
    }
}

class WidgetToggleSignAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val settings = resolveWidgetActionSettings(context)

        var nextExpr = ""
        var nextResult = "0"
        var isError = false
        var isCalculated = false

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentExpr = prefs[GlassCalcWidget.KEY_EXPRESSION] ?: ""
            val currentResult = prefs[GlassCalcWidget.KEY_RESULT] ?: "0"
            val justCalculated = prefs[GlassCalcWidget.KEY_JUST_CALCULATED] ?: false
            val hasError = prefs[GlassCalcWidget.KEY_HAS_ERROR] ?: false

            nextExpr = WidgetExpressionHelper.toggleSign(
                currentExpr = currentExpr,
                currentResult = currentResult,
                justCalculated = justCalculated,
                hasError = hasError
            )
            val preview = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr, settings.angleMode)
            }

            nextResult = when {
                preview != null -> preview
                else -> currentResult
            }
            isError = false
            isCalculated = false

            prefs.toMutablePreferences().apply {
                this[GlassCalcWidget.KEY_EXPRESSION] = nextExpr
                this[GlassCalcWidget.KEY_RESULT] = nextResult
                this[GlassCalcWidget.KEY_JUST_CALCULATED] = isCalculated
                this[GlassCalcWidget.KEY_HAS_ERROR] = isError
            }
        }

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = nextExpr,
            result = nextResult,
            hasError = isError,
            justCalculated = isCalculated
        )
    }
}

class WidgetEqualsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val settings = resolveWidgetActionSettings(context)
        val localizedContext = createLocalizedWidgetContext(context, settings.languageTag)

        var targetExpr = ""
        var evaluatedResult = "0"
        var isSuccess = false

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentExpr = prefs[GlassCalcWidget.KEY_EXPRESSION] ?: ""
            targetExpr = currentExpr
            if (currentExpr.isBlank()) {
                evaluatedResult = "0"
                isSuccess = false
                return@updateAppWidgetState prefs.toMutablePreferences().apply {
                    this[GlassCalcWidget.KEY_RESULT] = "0"
                    this[GlassCalcWidget.KEY_JUST_CALCULATED] = false
                    this[GlassCalcWidget.KEY_HAS_ERROR] = false
                }
            }

            val (evaluated, success) = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluateFinal(
                    context = localizedContext,
                    expr = currentExpr,
                    angleMode = settings.angleMode
                )
            }
            evaluatedResult = evaluated
            isSuccess = success

            prefs.toMutablePreferences().apply {
                this[GlassCalcWidget.KEY_RESULT] = evaluated
                this[GlassCalcWidget.KEY_JUST_CALCULATED] = success
                this[GlassCalcWidget.KEY_HAS_ERROR] = !success
            }
        }

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = targetExpr,
            result = evaluatedResult,
            hasError = !isSuccess && targetExpr.isNotBlank(),
            justCalculated = isSuccess
        )
    }
}
