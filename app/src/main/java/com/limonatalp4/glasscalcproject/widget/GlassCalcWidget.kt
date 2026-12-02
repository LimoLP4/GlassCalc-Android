package com.limonatalp4.glasscalcproject.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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

    companion object {
        val SMALL_WIDGET_SIZE = DpSize(150.dp, 160.dp)
        val MEDIUM_WIDGET_SIZE = DpSize(150.dp, 240.dp)
        val WIDE_SHORT_WIDGET_SIZE = DpSize(270.dp, 150.dp)
        val LARGE_4X4_WIDGET_SIZE = DpSize(240.dp, 260.dp)
        val LARGE_4X5_WIDGET_SIZE = DpSize(220.dp, 340.dp)
        val XLARGE_4X6_WIDGET_SIZE = DpSize(270.dp, 420.dp)

        val RESPONSIVE_SIZES = setOf(
            SMALL_WIDGET_SIZE,
            MEDIUM_WIDGET_SIZE,
            WIDE_SHORT_WIDGET_SIZE,
            LARGE_4X4_WIDGET_SIZE,
            LARGE_4X5_WIDGET_SIZE,
            XLARGE_4X6_WIDGET_SIZE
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

        suspend fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext ?: context
            runCatching {
                val widget = GlassCalcWidget()
                val manager = GlanceAppWidgetManager(appContext)
                val ids = manager.getGlanceIds(GlassCalcWidget::class.java)
                if (ids.isNotEmpty()) {
                    ids.forEach { glanceId ->
                        widget.update(appContext, glanceId)
                    }
                } else {
                    widget.updateAll(appContext)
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
    SMALL,
    MEDIUM,
    WIDE_SHORT,
    LARGE_4X4,
    LARGE_4X5,
    XLARGE_4X6
}

internal data class WidgetResponsiveStyle(
    val layoutMode: WidgetLayoutMode,
    val columns: Int,
    val rows: Int,
    val isWideSplit: Boolean,
    val showHeader: Boolean,
    val outerPadding: Dp,
    val sectionSpacing: Dp,
    val keySize: Dp,
    val keySpacing: Dp,
    val keyCornerRadius: Dp,
    val displayHeight: Dp,
    val displayCornerRadius: Dp,
    val displayHorizontalPadding: Dp,
    val displayVerticalPadding: Dp,
    val headerHeight: Dp,
    val headerSpacing: Dp,
    val expressionFontSize: TextUnit,
    val resultFontSize: TextUnit,
    val keyFontSize: TextUnit
)

internal fun resolveWidgetLayoutMode(size: DpSize): WidgetLayoutMode {
    val safeWidth = if (size.width.value.isFinite() && size.width > 0.dp) size.width else 200.dp
    val safeHeight = if (size.height.value.isFinite() && size.height > 0.dp) size.height else 250.dp
    val isWideShort = safeWidth >= 240.dp &&
        safeHeight < 220.dp &&
        (safeWidth.value / safeHeight.value) >= 1.35f
    return when {
        isWideShort -> WidgetLayoutMode.WIDE_SHORT
        safeHeight < 220.dp -> WidgetLayoutMode.SMALL
        safeWidth >= 260.dp && safeHeight >= 400.dp -> WidgetLayoutMode.XLARGE_4X6
        safeHeight >= 320.dp -> WidgetLayoutMode.LARGE_4X5
        safeWidth >= 230.dp && safeHeight >= 250.dp -> WidgetLayoutMode.LARGE_4X4
        else -> WidgetLayoutMode.MEDIUM
    }
}

/**
 * Dynamically calculates widget padding, column/row count, fixed display height,
 * and exact 1:1 square key dimensions from the available widget bounds so keys are
 * never squished and the entire grid always fits cleanly inside launcher cells.
 */
internal fun resolveWidgetResponsiveStyle(size: DpSize): WidgetResponsiveStyle {
    val safeWidth = if (size.width.value.isFinite() && size.width > 0.dp) size.width else 200.dp
    val safeHeight = if (size.height.value.isFinite() && size.height > 0.dp) size.height else 250.dp
    val layoutMode = resolveWidgetLayoutMode(DpSize(safeWidth, safeHeight))

    val minDimension = minOf(safeWidth.value, safeHeight.value)
    val outerPaddingDp = (minDimension * 0.042f).toInt().coerceIn(4, 12).dp
    val keySpacingDp = (minDimension * 0.022f).toInt().coerceIn(3, 7).dp

    val innerWidth = (safeWidth - outerPaddingDp * 2).coerceAtLeast(100.dp)
    val innerHeight = (safeHeight - outerPaddingDp * 2).coerceAtLeast(100.dp)
    val isWideSplit = layoutMode == WidgetLayoutMode.WIDE_SHORT

    val showHeader = isWideSplit || (innerHeight >= 280.dp && innerWidth >= 190.dp)
    val headerHeightDp = if (showHeader) {
        (innerHeight.value * 0.07f).toInt().coerceIn(20, 26).dp
    } else {
        0.dp
    }
    val headerSpacingDp = if (showHeader) {
        if (innerHeight >= 360.dp) 6.dp else 4.dp
    } else {
        0.dp
    }
    val sectionSpacingDp = if (isWideSplit) {
        8.dp
    } else {
        (innerHeight.value * 0.024f).toInt().coerceIn(3, 10).dp
    }

    val displayHeightDp = if (isWideSplit) {
        (innerHeight - headerHeightDp - headerSpacingDp).coerceAtLeast(56.dp)
    } else {
        (innerHeight.value * 0.22f).toInt().coerceIn(40, 92).dp
    }

    val availKeypadWidth = if (isWideSplit) {
        ((innerWidth - sectionSpacingDp) / 2f).coerceAtLeast(80.dp)
    } else {
        innerWidth
    }
    val availKeypadHeight = if (isWideSplit) {
        innerHeight
    } else {
        (innerHeight - headerHeightDp - headerSpacingDp - displayHeightDp - sectionSpacingDp)
            .coerceAtLeast(80.dp)
    }

    fun maxSquareForGrid(cols: Int, rows: Int): Float {
        val cellW = (availKeypadWidth.value - (cols - 1) * keySpacingDp.value) / cols.toFloat()
        val cellH = (availKeypadHeight.value - (rows - 1) * keySpacingDp.value) / rows.toFloat()
        return minOf(cellW, cellH)
    }

    val square4x5 = maxSquareForGrid(cols = 4, rows = 5)
    val square5x4 = maxSquareForGrid(cols = 5, rows = 4)
    val useFiveColumnGrid = isWideSplit && square4x5 < 20f && square5x4 > square4x5

    val columns = if (useFiveColumnGrid) 5 else 4
    val rows = if (useFiveColumnGrid) 4 else 5
    val rawKeySize = if (useFiveColumnGrid) square5x4 else square4x5
    val keySizeDp = kotlin.math.floor(rawKeySize.toDouble()).toInt().coerceAtLeast(16).dp

    // Slightly rounded 1:1 square keys (~30% corner radius)
    val keyCornerRadiusDp = (keySizeDp.value * 0.30f).toInt().coerceIn(6, 18).dp
    val displayCornerRadiusDp = (displayHeightDp.value * 0.24f).toInt().coerceIn(12, 22).dp
    val displayHorizontalPaddingDp = (availKeypadWidth.value * 0.055f).toInt().coerceIn(8, 15).dp
    val displayVerticalPaddingDp = (displayHeightDp.value * 0.08f).toInt().coerceIn(2, 8).dp

    val expressionFontSizeSp = (displayHeightDp.value * 0.19f).coerceIn(9.5f, 15f).sp
    val resultFontSizeSp = (displayHeightDp.value * 0.32f).coerceIn(14f, 27f).sp
    val keyFontSizeSp = (keySizeDp.value * 0.42f).coerceIn(10.5f, 19f).sp

    return WidgetResponsiveStyle(
        layoutMode = layoutMode,
        columns = columns,
        rows = rows,
        isWideSplit = isWideSplit,
        showHeader = showHeader,
        outerPadding = outerPaddingDp,
        sectionSpacing = sectionSpacingDp,
        keySize = keySizeDp,
        keySpacing = keySpacingDp,
        keyCornerRadius = keyCornerRadiusDp,
        displayHeight = displayHeightDp,
        displayCornerRadius = displayCornerRadiusDp,
        displayHorizontalPadding = displayHorizontalPaddingDp,
        displayVerticalPadding = displayVerticalPaddingDp,
        headerHeight = headerHeightDp,
        headerSpacing = headerSpacingDp,
        expressionFontSize = expressionFontSizeSp,
        resultFontSize = resultFontSizeSp,
        keyFontSize = keyFontSizeSp
    )
}

private val ALL_WIDGET_KEYS: List<Pair<String, WidgetButtonKind>> = listOf(
    "AC" to WidgetButtonKind.ACTION_CLEAR,
    "DEL" to WidgetButtonKind.ACTION_CLEAR,
    "%" to WidgetButtonKind.OPERATOR,
    "÷" to WidgetButtonKind.OPERATOR,
    "7" to WidgetButtonKind.NUMBER,
    "8" to WidgetButtonKind.NUMBER,
    "9" to WidgetButtonKind.NUMBER,
    "×" to WidgetButtonKind.OPERATOR,
    "4" to WidgetButtonKind.NUMBER,
    "5" to WidgetButtonKind.NUMBER,
    "6" to WidgetButtonKind.NUMBER,
    "−" to WidgetButtonKind.OPERATOR,
    "1" to WidgetButtonKind.NUMBER,
    "2" to WidgetButtonKind.NUMBER,
    "3" to WidgetButtonKind.NUMBER,
    "+" to WidgetButtonKind.OPERATOR,
    "±" to WidgetButtonKind.OPERATOR,
    "0" to WidgetButtonKind.NUMBER,
    "," to WidgetButtonKind.NUMBER,
    "=" to WidgetButtonKind.EQUALS
)

internal fun buildDynamicKeypadRows(columns: Int): List<List<Pair<String, WidgetButtonKind>>> {
    val safeCols = columns.coerceAtLeast(1)
    return ALL_WIDGET_KEYS.chunked(safeCols)
}

@Composable
internal fun GlassCalcQuickWidgetContent(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean = false,
    themeStyle: WidgetThemeStyle
) {
    val size = LocalSize.current
    val style = resolveWidgetResponsiveStyle(size)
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

    // No opaque outer box container: only outer padding so Display & square keys sit cleanly in the launcher grid
    val rootModifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .padding(style.outerPadding)

    val expressionColor = if (expression.isEmpty()) {
        themeStyle.mutedExpressionColor ?: colors.onSurfaceVariant
    } else {
        colors.onSurfaceVariant
    }
    val pillGlassTint = themeStyle.numberKeyTintColor ?: colors.surfaceVariant

    Box(
        modifier = rootModifier,
        contentAlignment = Alignment.Center
    ) {
        if (style.isWideSplit) {
            WidgetWideLayout(
                context = context,
                expression = expression,
                result = result,
                hasError = hasError,
                style = style,
                themeStyle = themeStyle,
                expressionColor = expressionColor,
                pillGlassTint = pillGlassTint,
                openAppAction = openAppAction
            )
        } else {
            WidgetVerticalLayout(
                context = context,
                expression = expression,
                result = result,
                hasError = hasError,
                style = style,
                themeStyle = themeStyle,
                expressionColor = expressionColor,
                pillGlassTint = pillGlassTint,
                openAppAction = openAppAction
            )
        }
    }
}

/**
 * Vertical dynamic layout (2x2, 2x3, 3x4, 4x4, 4x5, 4x6):
 * optional header + fixed-height Display + mathematically sized 1:1 square keypad grid.
 */
@Composable
private fun WidgetVerticalLayout(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean,
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle,
    expressionColor: ColorProvider,
    pillGlassTint: ColorProvider,
    openAppAction: androidx.glance.action.Action
) {
    Column(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (style.showHeader) {
            WidgetHeaderRow(
                context = context,
                headerHeight = style.headerHeight,
                pillGlassTint = pillGlassTint,
                openAppAction = openAppAction
            )
            Spacer(modifier = GlanceModifier.height(style.headerSpacing))
        }

        WidgetDisplayCard(
            context = context,
            expression = expression,
            result = result,
            hasError = hasError,
            style = style,
            themeStyle = themeStyle,
            expressionColor = expressionColor,
            openAppAction = openAppAction,
            showInlineOpenIcon = !style.showHeader,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(style.displayHeight)
        )

        Spacer(modifier = GlanceModifier.height(style.sectionSpacing))

        DynamicSquareKeypadGrid(
            style = style,
            themeStyle = themeStyle,
            modifier = GlanceModifier.fillMaxWidth()
        )
    }
}

/**
 * Wide-Short layout (4x2): two equal-width panes with fixed header/display heights and 1:1 square keypad.
 */
@Composable
private fun WidgetWideLayout(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean,
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle,
    expressionColor: ColorProvider,
    pillGlassTint: ColorProvider,
    openAppAction: androidx.glance.action.Action
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = Alignment.Start
        ) {
            WidgetHeaderRow(
                context = context,
                headerHeight = style.headerHeight,
                pillGlassTint = pillGlassTint,
                openAppAction = openAppAction
            )
            Spacer(modifier = GlanceModifier.height(style.headerSpacing))
            WidgetDisplayCard(
                context = context,
                expression = expression,
                result = result,
                hasError = hasError,
                style = style,
                themeStyle = themeStyle,
                expressionColor = expressionColor,
                openAppAction = openAppAction,
                showInlineOpenIcon = false,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(style.displayHeight)
            )
        }

        Spacer(modifier = GlanceModifier.width(style.sectionSpacing))

        DynamicSquareKeypadGrid(
            style = style,
            themeStyle = themeStyle,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

/**
 * Dynamic Grid keypad: rows and columns adapt to available space with consistent spacing
 * and exact 1:1 square keys (no vertical stretching or squishing).
 */
@Composable
private fun DynamicSquareKeypadGrid(
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle,
    modifier: GlanceModifier = GlanceModifier
) {
    val keypadRows = remember(style.columns) {
        buildDynamicKeypadRows(style.columns)
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        keypadRows.forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) {
                Spacer(modifier = GlanceModifier.height(style.keySpacing))
            }
            DynamicSquareKeypadRow(
                rowItems = rowItems,
                style = style,
                themeStyle = themeStyle
            )
        }
    }
}

@Composable
private fun DynamicSquareKeypadRow(
    rowItems: List<Pair<String, WidgetButtonKind>>,
    style: WidgetResponsiveStyle,
    themeStyle: WidgetThemeStyle
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(style.keySize),
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowItems.forEachIndexed { colIndex, (label, kind) ->
            if (colIndex > 0) {
                Spacer(modifier = GlanceModifier.width(style.keySpacing))
            }
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(style.keySize),
                contentAlignment = Alignment.Center
            ) {
                WidgetCalcKey(
                    label = label,
                    kind = kind,
                    style = style,
                    themeStyle = themeStyle
                )
            }
        }
    }
}

@Composable
private fun WidgetHeaderRow(
    context: Context,
    headerHeight: Dp,
    pillGlassTint: ColorProvider,
    openAppAction: androidx.glance.action.Action
) {
    val colors = GlanceTheme.colors
    val headerPillSize = (headerHeight - 2.dp).coerceIn(18.dp, 24.dp)
    val headerLogoSize = (headerPillSize * 0.62f).coerceIn(12.dp, 15.dp)
    val headerOpenIconSize = (headerPillSize * 0.54f).coerceIn(10.dp, 13.dp)
    val headerTextSize = (headerHeight.value * 0.46f).coerceIn(10f, 12.5f).sp

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(headerHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .cornerRadius(999.dp)
                .clickable(openAppAction)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_qs_tile_gc),
                contentDescription = context.getString(R.string.app_name),
                colorFilter = ColorFilter.tint(colors.primary),
                modifier = GlanceModifier.size(headerLogoSize)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = context.getString(R.string.app_name),
                style = TextStyle(
                    color = colors.primary,
                    fontSize = headerTextSize,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        Box(
            modifier = GlanceModifier
                .size(headerPillSize)
                .background(pillGlassTint)
                .cornerRadius(headerPillSize / 2)
                .clickable(openAppAction),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_open_app),
                contentDescription = context.getString(R.string.widget_open_app_desc),
                colorFilter = ColorFilter.tint(colors.primary),
                modifier = GlanceModifier.size(headerOpenIconSize)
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
    showInlineOpenIcon: Boolean,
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
        if (showInlineOpenIcon) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_open_app),
                    contentDescription = context.getString(R.string.widget_open_app_desc),
                    colorFilter = ColorFilter.tint(colors.primary),
                    modifier = GlanceModifier.size(12.dp)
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
        } else {
            Text(
                text = if (expression.isEmpty()) "0" else expression,
                style = TextStyle(
                    color = expressionColor,
                    fontSize = style.expressionFontSize,
                    textAlign = TextAlign.End
                ),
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
    themeStyle: WidgetThemeStyle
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
        (style.keyFontSize.value * 0.72f).coerceAtLeast(8.5f).sp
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

    // Strict 1:1 square key (width == height == style.keySize) centered in its equal-weight column
    Box(
        modifier = GlanceModifier
            .size(style.keySize)
            .background(backgroundColor)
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
