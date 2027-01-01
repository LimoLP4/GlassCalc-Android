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
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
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
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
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
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.domain.evaluator.EvaluationResult
import com.limonatalp4.glasscalcproject.domain.evaluator.ExpressionEvaluator
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.performance.PerformanceProfileState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class GlassCalcWidget : GlanceAppWidget() {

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
        val initialCalculation = try {
            withTimeoutOrNull(1500L) {
                preferences.savedStateFlow.first()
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
            val performanceProfile = remember(appContext, appSettings) {
                CurrencyWidgetPerformancePolicy.resolveProfile(appContext, appSettings)
            }

            CompositionLocalProvider(LocalContext provides localizedContext) {
                if (themeStyle.colorProviders != null) {
                    GlanceTheme(colors = themeStyle.colorProviders) {
                        GlassCalcWidgetRoot(
                            context = localizedContext,
                            expression = expression,
                            result = result,
                            hasError = hasError,
                            themeStyle = themeStyle,
                            performanceProfile = performanceProfile,
                            angleMode = appSettings.angleMode
                        )
                    }
                } else {
                    GlanceTheme {
                        GlassCalcWidgetRoot(
                            context = localizedContext,
                            expression = expression,
                            result = result,
                            hasError = hasError,
                            themeStyle = themeStyle,
                            performanceProfile = performanceProfile,
                            angleMode = appSettings.angleMode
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
        val expectedProvider = ComponentName(context, GlassCalcWidgetReceiver::class.java)
        val providerInfo = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
        if (providerInfo == null || (providerInfo.provider != null && providerInfo.provider != expectedProvider)) {
            return
        }
        val fallbackViews = RemoteViews(context.packageName, R.layout.widget_glass_initial_layout)
        try {
            appWidgetManager.updateAppWidget(appWidgetId, fallbackViews)
        } catch (_: Throwable) {
        }
    }

    companion object {
        // Android 12+ RemoteViews(Map<SizeF, RemoteViews>) enforces MAX_INIT_VIEW_COUNT = 16.
        const val MAX_RESPONSIVE_SIZES = 16

        val SIZE_140X165 = DpSize(140.dp, 165.dp)
        val SIZE_140X330 = DpSize(140.dp, 330.dp)
        val SIZE_150X200 = DpSize(150.dp, 200.dp)
        val SIZE_150X350 = DpSize(150.dp, 350.dp)
        val SIZE_180X250 = DpSize(180.dp, 250.dp)
        val SIZE_200X250 = DpSize(200.dp, 250.dp)
        val SIZE_210X305 = DpSize(210.dp, 305.dp)
        val SIZE_250X300 = DpSize(250.dp, 300.dp)
        val SIZE_260X260 = DpSize(260.dp, 260.dp)
        val SIZE_280X400 = DpSize(280.dp, 400.dp)
        val SIZE_320X480 = DpSize(320.dp, 480.dp)
        val SIZE_295X160 = DpSize(295.dp, 160.dp)
        val SIZE_340X220 = DpSize(340.dp, 220.dp)
        val SIZE_420X280 = DpSize(420.dp, 280.dp)
        val SIZE_480X320 = DpSize(480.dp, 320.dp)

        val RESPONSIVE_TARGET_SIZES = setOf(
            SIZE_140X165,
            SIZE_140X330,
            SIZE_150X200,
            SIZE_150X350,
            SIZE_180X250,
            SIZE_200X250,
            SIZE_210X305,
            SIZE_250X300,
            SIZE_260X260,
            SIZE_280X400,
            SIZE_320X480,
            SIZE_295X160,
            SIZE_340X220,
            SIZE_420X280,
            SIZE_480X320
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
        private val widgetActionMutex = Mutex()

        internal suspend fun <T> withSerializedWidgetAction(block: suspend () -> T): T =
            widgetActionMutex.withLock { block() }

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

        suspend fun updateAllWidgets(context: Context, force: Boolean = true) {
            val appContext = context.applicationContext ?: context
            try {
                val settings = resolveWidgetActionSettings(appContext)
                val profile = CurrencyWidgetPerformancePolicy.resolveProfile(appContext, settings)
                if (CurrencyWidgetPerformancePolicy.shouldSkipQuickCalcPassiveUpdate(profile, force = force)) {
                    return
                }
                val validIds = getValidGlanceIds(appContext)
                if (validIds.isEmpty()) return
                val widget = GlassCalcWidget()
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
    }
}

internal data class ScaledWidgetSpec(
    val scale: Float,
    val isHorizontalSplit: Boolean,
    val rows: List<List<Pair<String, WidgetButtonKind>>>,
    val containerWidth: Dp,
    val containerHeight: Dp,
    val containerCornerRadius: Dp,
    val paddingHorizontal: Dp,
    val paddingVertical: Dp,
    val contentWidth: Dp,
    val keypadWidth: Dp,
    val displayHeight: Dp,
    val displayCornerRadius: Dp,
    val displayPaddingHorizontal: Dp,
    val displayPaddingVertical: Dp,
    val openBadgeSize: Dp,
    val openIconSize: Dp,
    val openIconGap: Dp,
    val expressionTextWidth: Dp,
    val sectionGap: Dp,
    val buttonSize: Dp,
    val buttonWidth: Dp,
    val buttonHeight: Dp,
    val buttonCornerRadius: Dp,
    val buttonGap: Dp,
    val expressionFontSize: TextUnit,
    val resultFontSize: TextUnit,
    val buttonFontSize: TextUnit
)

internal object WidgetBaseGeometry {
    const val BASE_WIDTH = 200f
    const val BASE_HEIGHT = 300f

    val FULL_KEYPAD_ROWS: List<List<Pair<String, WidgetButtonKind>>> = listOf(
        listOf("AC" to WidgetButtonKind.ACTION_CLEAR, "DEL" to WidgetButtonKind.ACTION_CLEAR, "%" to WidgetButtonKind.OPERATOR, "÷" to WidgetButtonKind.OPERATOR),
        listOf("7" to WidgetButtonKind.NUMBER, "8" to WidgetButtonKind.NUMBER, "9" to WidgetButtonKind.NUMBER, "×" to WidgetButtonKind.OPERATOR),
        listOf("4" to WidgetButtonKind.NUMBER, "5" to WidgetButtonKind.NUMBER, "6" to WidgetButtonKind.NUMBER, "−" to WidgetButtonKind.OPERATOR),
        listOf("1" to WidgetButtonKind.NUMBER, "2" to WidgetButtonKind.NUMBER, "3" to WidgetButtonKind.NUMBER, "+" to WidgetButtonKind.OPERATOR),
        listOf("±" to WidgetButtonKind.OPERATOR, "0" to WidgetButtonKind.NUMBER, "," to WidgetButtonKind.NUMBER, "=" to WidgetButtonKind.EQUALS)
    )
}

/**
 * Computes an adaptive fluid Liquid-Glass widget layout filling [size].
 * Supports vertical portrait, compact square, and wide horizontal split (matching landscape app mode)
 * while keeping keypad buttons balanced without vertical sausage distortion.
 */
internal fun resolveScaledWidgetSpec(size: DpSize): ScaledWidgetSpec {
    val safeW = if (size.width.value.isFinite() && size.width > 0.dp) size.width.value else WidgetBaseGeometry.BASE_WIDTH
    val safeH = if (size.height.value.isFinite() && size.height > 0.dp) size.height.value else WidgetBaseGeometry.BASE_HEIGHT

    val scale = minOf(
        safeW / WidgetBaseGeometry.BASE_WIDTH,
        safeH / WidgetBaseGeometry.BASE_HEIGHT
    ).coerceIn(0.6f, 2.2f)

    val containerCornerVal = (minOf(safeW, safeH) * 0.115f).coerceIn(18f, 32f)
    val isHorizontalSplit = safeW >= 290f && (safeW / safeH) >= 1.38f

    if (isHorizontalSplit) {
        val paddingHVal = (safeW * 0.032f).coerceIn(9f, 18f)
        val paddingVVal = (safeH * 0.050f).coerceIn(8f, 16f)
        val sectionGapVal = (safeW * 0.026f).coerceIn(8f, 16f)
        val innerW = (safeW - (paddingHVal * 2f)).coerceAtLeast(120f)
        val innerH = (safeH - (paddingVVal * 2f)).coerceAtLeast(96f)

        val displayPaneW = ((innerW - sectionGapVal) * 0.40f).coerceAtLeast(92f)
        val keypadPaneW = (innerW - sectionGapVal - displayPaneW).coerceAtLeast(96f)
        val buttonGapVal = (minOf(keypadPaneW, innerH) * 0.032f).coerceIn(3f, 8f)
        val buttonWVal = ((keypadPaneW - (buttonGapVal * 3f)) / 4f).coerceAtLeast(18f)
        val maxButtonHVal = ((innerH - (buttonGapVal * 4f)) / 5f).coerceAtLeast(18f)
        // Strict 1:1 circular buttons matching GlassCalculatorButton
        val circleSizeVal = minOf(buttonWVal, maxButtonHVal)

        val displayPaddingHVal = (displayPaneW * 0.085f).coerceIn(8f, 16f)
        val displayPaddingVVal = (innerH * 0.06f).coerceIn(6f, 14f)
        val innerDisplayH = (innerH - (displayPaddingVVal * 2f)).coerceAtLeast(48f)
        val openBadgeSizeVal = minOf(
            (minOf(safeW, safeH) * 0.092f).coerceIn(18f, 26f),
            (innerDisplayH * 0.24f).coerceAtLeast(16f)
        )
        val openIconSizeVal = (openBadgeSizeVal * 0.56f).coerceIn(10f, 15f)
        val openIconGapVal = 6f
        val exprTextWidthVal = (displayPaneW - (displayPaddingHVal * 2f)).coerceAtLeast(32f)

        val exprFontVal = minOf(innerDisplayH * 0.13f, displayPaneW * 0.095f).coerceIn(10.5f, 16f)
        val reservedForTopAndExpr = openBadgeSizeVal + (exprFontVal * 2.5f) + 10f
        val availForResultH = (innerDisplayH - reservedForTopAndExpr).coerceAtLeast(18f)
        val resultFontVal = minOf(
            availForResultH * 0.62f,
            displayPaneW * 0.20f,
            innerH * 0.22f
        ).coerceIn(14f, 34f)

        return ScaledWidgetSpec(
            scale = scale,
            isHorizontalSplit = true,
            rows = WidgetBaseGeometry.FULL_KEYPAD_ROWS,
            containerWidth = safeW.dp,
            containerHeight = safeH.dp,
            containerCornerRadius = containerCornerVal.dp,
            paddingHorizontal = paddingHVal.dp,
            paddingVertical = paddingVVal.dp,
            contentWidth = displayPaneW.dp,
            keypadWidth = keypadPaneW.dp,
            displayHeight = innerH.dp,
            displayCornerRadius = (minOf(displayPaneW, innerH) * 0.16f).coerceIn(16f, 26f).dp,
            displayPaddingHorizontal = displayPaddingHVal.dp,
            displayPaddingVertical = displayPaddingVVal.dp,
            openBadgeSize = openBadgeSizeVal.dp,
            openIconSize = openIconSizeVal.dp,
            openIconGap = openIconGapVal.dp,
            expressionTextWidth = exprTextWidthVal.dp,
            sectionGap = sectionGapVal.dp,
            buttonSize = circleSizeVal.dp,
            buttonWidth = circleSizeVal.dp,
            buttonHeight = circleSizeVal.dp,
            buttonCornerRadius = (circleSizeVal / 2f).dp,
            buttonGap = buttonGapVal.dp,
            expressionFontSize = exprFontVal.sp,
            resultFontSize = resultFontVal.sp,
            buttonFontSize = (circleSizeVal * 0.42f).coerceIn(10f, 22f).sp
        )
    }

    val paddingHVal = (safeW * 0.052f).coerceIn(8f, 18f)
    val paddingVVal = (safeH * 0.036f).coerceIn(7f, 18f)
    val contentWidthVal = (safeW - (paddingHVal * 2f)).coerceAtLeast(80f)
    val innerH = (safeH - (paddingVVal * 2f)).coerceAtLeast(100f)
    val sectionGapVal = (innerH * 0.026f).coerceIn(5f, 12f)
    val buttonGapVal = (contentWidthVal * 0.036f).coerceIn(4f, 9f)
    val buttonWVal = ((contentWidthVal - (buttonGapVal * 3f)) / 4f).coerceAtLeast(18f)

    // Reserve generous vertical space for the liquid-glass display so open-app icon, expression,
    // and bold result breathe comfortably with zero clipping across all launcher grid cell sizes.
    val minDisplayH = when {
        innerH <= 170f -> 68f
        innerH <= 220f -> 68f
        innerH <= 280f -> (innerH * 0.27f).coerceIn(70f, 85f)
        else -> (innerH * 0.25f).coerceIn(76f, 125f)
    }
    val availForKeypadH = (innerH - minDisplayH - sectionGapVal).coerceAtLeast(60f)
    val maxButtonHVal = ((availForKeypadH - (buttonGapVal * 4f)) / 5f).coerceAtLeast(11f)
    val circleSizeVal = minOf(buttonWVal, maxButtonHVal)
    val keypadTotalH = (circleSizeVal * 5f) + (buttonGapVal * 4f)
    val displayHeightVal = (innerH - sectionGapVal - keypadTotalH).coerceAtLeast(minDisplayH)

    val displayPaddingHVal = (contentWidthVal * 0.055f).coerceIn(8f, 16f)
    val displayPaddingVVal = (displayHeightVal * 0.075f).coerceIn(4f, 10f)
    val innerDisplayH = (displayHeightVal - (displayPaddingVVal * 2f)).coerceAtLeast(36f)
    val useThreeTierDisplay = displayHeightVal >= 94f

    val openBadgeSizeVal = minOf(
        (minOf(safeW, safeH) * 0.090f).coerceIn(17f, 26f),
        (innerDisplayH * (if (useThreeTierDisplay) 0.26f else 0.36f)).coerceAtLeast(14f)
    )
    val openIconSizeVal = (openBadgeSizeVal * 0.56f).coerceIn(9f, 15f)
    val openIconGapVal = (contentWidthVal * 0.03f).coerceIn(5f, 9f)
    val exprTextWidthVal = (contentWidthVal - (displayPaddingHVal * 2f) - openBadgeSizeVal - openIconGapVal)
        .coerceAtLeast(24f)

    val exprFontVal = if (useThreeTierDisplay) {
        minOf(innerDisplayH * 0.17f, contentWidthVal * 0.072f).coerceIn(11f, 16f)
    } else {
        minOf(innerDisplayH * 0.22f, openBadgeSizeVal * 0.70f, contentWidthVal * 0.070f).coerceIn(9.5f, 15f)
    }
    val topBarHeight = maxOf(openBadgeSizeVal, exprFontVal * 1.30f)
    val reservedHeight = if (useThreeTierDisplay) {
        topBarHeight + (exprFontVal * 1.35f) + 6f
    } else {
        topBarHeight + 3f
    }
    val availForResultH = (innerDisplayH - reservedHeight).coerceAtLeast(14f)
    val resultFontVal = minOf(
        availForResultH * 0.60f,
        displayHeightVal * 0.34f,
        contentWidthVal * 0.145f
    ).coerceIn(12f, 32f)

    return ScaledWidgetSpec(
        scale = scale,
        isHorizontalSplit = false,
        rows = WidgetBaseGeometry.FULL_KEYPAD_ROWS,
        containerWidth = safeW.dp,
        containerHeight = safeH.dp,
        containerCornerRadius = containerCornerVal.dp,
        paddingHorizontal = paddingHVal.dp,
        paddingVertical = paddingVVal.dp,
        contentWidth = contentWidthVal.dp,
        keypadWidth = contentWidthVal.dp,
        displayHeight = displayHeightVal.dp,
        displayCornerRadius = (minOf(contentWidthVal, displayHeightVal) * 0.24f).coerceIn(16f, 26f).dp,
        displayPaddingHorizontal = displayPaddingHVal.dp,
        displayPaddingVertical = displayPaddingVVal.dp,
        openBadgeSize = openBadgeSizeVal.dp,
        openIconSize = openIconSizeVal.dp,
        openIconGap = openIconGapVal.dp,
        expressionTextWidth = exprTextWidthVal.dp,
        sectionGap = sectionGapVal.dp,
        buttonSize = circleSizeVal.dp,
        buttonWidth = circleSizeVal.dp,
        buttonHeight = circleSizeVal.dp,
        buttonCornerRadius = (circleSizeVal / 2f).dp,
        buttonGap = buttonGapVal.dp,
        expressionFontSize = exprFontVal.sp,
        resultFontSize = resultFontVal.sp,
        buttonFontSize = (circleSizeVal * 0.42f).coerceIn(10f, 24f).sp
    )
}

@Composable
internal fun GlassCalcWidgetRoot(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean = false,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState = PerformanceManager.resolveProfile(
        hardwareTier = PerformanceTier.HIGH_END,
        isManualOverride = false,
        manualTier = PerformanceTier.HIGH_END,
        effectiveApiLevel = Build.VERSION.SDK_INT
    ),
    angleMode: AngleMode = AngleMode.DEG
) {
    val spec = resolveScaledWidgetSpec(LocalSize.current)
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
    val exprColor = if (expression.isEmpty()) {
        themeStyle.mutedExpressionColor ?: themeStyle.headerTextColor
    } else {
        themeStyle.primaryTextColor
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
                WidgetGlassDisplay(
                    context = context,
                    expression = expression,
                    result = result,
                    hasError = hasError,
                    angleMode = angleMode,
                    spec = spec,
                    themeStyle = themeStyle,
                    performanceProfile = performanceProfile,
                    expressionColor = exprColor,
                    openAppAction = openAppAction,
                    modifier = GlanceModifier.width(spec.contentWidth).fillMaxHeight()
                )

                Spacer(modifier = GlanceModifier.width(spec.sectionGap))

                WidgetKeypadGrid(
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
                WidgetGlassDisplay(
                    context = context,
                    expression = expression,
                    result = result,
                    hasError = hasError,
                    angleMode = angleMode,
                    spec = spec,
                    themeStyle = themeStyle,
                    performanceProfile = performanceProfile,
                    expressionColor = exprColor,
                    openAppAction = openAppAction,
                    modifier = GlanceModifier.fillMaxWidth().height(spec.displayHeight)
                )

                Spacer(modifier = GlanceModifier.height(spec.sectionGap))

                WidgetKeypadGrid(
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
private fun WidgetGlassDisplay(
    context: Context,
    expression: String,
    result: String,
    hasError: Boolean,
    angleMode: AngleMode,
    spec: ScaledWidgetSpec,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    expressionColor: ColorProvider,
    openAppAction: Action,
    modifier: GlanceModifier
) {
    val useThreeTierDisplay = spec.isHorizontalSplit || spec.displayHeight >= 94.dp

    WidgetGlassSurfaceCard(
        modifier = modifier,
        cornerRadius = spec.displayCornerRadius,
        themeStyle = themeStyle,
        performanceProfile = performanceProfile,
        paddingHorizontal = spec.displayPaddingHorizontal,
        paddingVertical = spec.displayPaddingVertical,
        action = openAppAction
    ) {
        if (useThreeTierDisplay) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.Top,
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(spec.openBadgeSize),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetOpenAppPill(
                        context = context,
                        badgeSize = spec.openBadgeSize,
                        iconSize = spec.openIconSize,
                        themeStyle = themeStyle
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    WidgetStatusBadgePill(
                        text = angleMode.name,
                        width = (spec.openBadgeSize.value * 1.9f).dp,
                        height = spec.openBadgeSize,
                        cornerRadius = spec.openBadgeSize / 2,
                        fontSize = (spec.openBadgeSize.value * 0.45f).coerceIn(8.5f, 11f).sp,
                        isActive = false,
                        themeStyle = themeStyle
                    )
                }
                Spacer(modifier = GlanceModifier.height(2.dp))
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = expression,
                        style = TextStyle(
                            color = expressionColor,
                            fontSize = spec.expressionFontSize,
                            textAlign = TextAlign.End
                        ),
                        modifier = GlanceModifier.fillMaxWidth(),
                        maxLines = if (spec.isHorizontalSplit) 2 else 1
                    )
                }
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Text(
                        text = result,
                        style = TextStyle(
                            color = if (hasError) themeStyle.errorTextColor else themeStyle.primaryTextColor,
                            fontSize = spec.resultFontSize,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        ),
                        modifier = GlanceModifier.fillMaxWidth(),
                        maxLines = 1
                    )
                }
            }
        } else {
            // 2-Tier Display: Top row pairs OpenAppPill + right-aligned expression; bottom anchors bold result.
            // Using proportional defaultWeight child containers guarantees zero vertical clipping across all cell sizes.
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.Top,
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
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
                        text = expression,
                        style = TextStyle(
                            color = expressionColor,
                            fontSize = spec.expressionFontSize,
                            textAlign = TextAlign.End
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Text(
                        text = result,
                        style = TextStyle(
                            color = if (hasError) themeStyle.errorTextColor else themeStyle.primaryTextColor,
                            fontSize = spec.resultFontSize,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        ),
                        modifier = GlanceModifier.fillMaxWidth(),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetKeypadGrid(
    spec: ScaledWidgetSpec,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    modifier: GlanceModifier
) {
    Column(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        spec.rows.forEachIndexed { rowIndex, rowItems ->
            if (rowIndex > 0) {
                Spacer(modifier = GlanceModifier.height(spec.buttonGap))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rowItems.forEachIndexed { colIndex, (label, kind) ->
                    if (colIndex > 0) {
                        Spacer(modifier = GlanceModifier.width(spec.buttonGap))
                    }
                    WidgetRoundButton(
                        label = label,
                        kind = kind,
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
private fun WidgetRoundButton(
    label: String,
    kind: WidgetButtonKind,
    spec: ScaledWidgetSpec,
    themeStyle: WidgetThemeStyle,
    performanceProfile: PerformanceProfileState,
    modifier: GlanceModifier
) {
    val surfaceType = when (kind) {
        WidgetButtonKind.EQUALS -> WidgetPillSurfaceType.PRIMARY_CTA
        WidgetButtonKind.OPERATOR,
        WidgetButtonKind.ACTION_CLEAR -> WidgetPillSurfaceType.ACCENT
        WidgetButtonKind.NUMBER -> WidgetPillSurfaceType.NUMBER
    }
    val fillTintColor = when (kind) {
        WidgetButtonKind.EQUALS -> themeStyle.equalsKeyTintOpaqueColor
        WidgetButtonKind.OPERATOR,
        WidgetButtonKind.ACTION_CLEAR -> themeStyle.accentKeyTintOpaqueColor
        WidgetButtonKind.NUMBER -> themeStyle.numberKeyTintOpaqueColor
    }
    val borderTintColor = when (kind) {
        WidgetButtonKind.EQUALS -> themeStyle.equalsKeyBorderTintOpaqueColor
        WidgetButtonKind.OPERATOR,
        WidgetButtonKind.ACTION_CLEAR -> themeStyle.accentKeyBorderTintOpaqueColor
        WidgetButtonKind.NUMBER -> themeStyle.numberKeyBorderTintOpaqueColor
    }
    val buttonTextColor = when (kind) {
        WidgetButtonKind.EQUALS -> themeStyle.equalsKeyTextColor
        WidgetButtonKind.OPERATOR,
        WidgetButtonKind.ACTION_CLEAR -> themeStyle.accentKeyTextColor
        WidgetButtonKind.NUMBER -> themeStyle.numberKeyTextColor
    }
    val effectiveFontSize = when {
        label.length >= 3 -> (spec.buttonFontSize.value * 0.72f).coerceIn(9.5f, 15.5f).sp
        label.length == 2 -> (spec.buttonFontSize.value * 0.80f).coerceIn(10f, 17.5f).sp
        else -> spec.buttonFontSize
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

    WidgetGlassKeyButton(
        modifier = modifier,
        cornerRadius = spec.buttonCornerRadius,
        surfaceType = surfaceType,
        fillTintOpaqueColor = fillTintColor,
        borderTintOpaqueColor = borderTintColor,
        themeStyle = themeStyle,
        performanceProfile = performanceProfile,
        action = action
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = buttonTextColor,
                fontSize = effectiveFontSize,
                fontWeight = if (kind != WidgetButtonKind.NUMBER) FontWeight.Bold else FontWeight.Medium,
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

    const val MAX_WIDGET_EXPRESSION_LENGTH = 64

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
                    if (currentResult.startsWith("-")) "−" + currentResult.drop(1) else currentResult
                } else {
                    ""
                }
            }
            else -> currentExpr
        }

        val isReplacingTrailingOp = isBinaryOperator(key) &&
            baseExpr.length > 1 &&
            isBinaryOperator(baseExpr.last().toString())
        val nextExpr = appendTokenUnbounded(baseExpr, key)
        return if (!isReplacingTrailingOp &&
            nextExpr.length > MAX_WIDGET_EXPRESSION_LENGTH &&
            nextExpr.length > baseExpr.length
        ) {
            baseExpr
        } else {
            nextExpr
        }
    }

    private fun appendTokenUnbounded(baseExpr: String, key: String): String {
        if (isWrappedNegativeGroup(baseExpr)) {
            val inner = baseExpr.substring(2, baseExpr.length - 1)
            val keepInsideGroup = !isBinaryOperator(key) && !(key == "%" && hasTopLevelAddSub(inner))
            if (keepInsideGroup) {
                val updatedInner = appendToken(
                    currentExpr = inner,
                    currentResult = "",
                    justCalculated = false,
                    hasError = false,
                    key = key
                )
                return if (hasTopLevelAddSub(updatedInner) || updatedInner.startsWith("−") || updatedInner.startsWith("-")) {
                    "−($updatedInner)"
                } else {
                    "−$updatedInner"
                }
            }
        }

        if (key == ",") {
            if (!canAppendDecimalSeparator(baseExpr)) {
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

    fun backspace(currentExpr: String): String {
        if (currentExpr.isEmpty()) return ""
        if (isWrappedNegativeGroup(currentExpr)) {
            val inner = currentExpr.substring(2, currentExpr.length - 1)
            val nextInner = inner.dropLast(1)
            return when {
                nextInner.isEmpty() -> "−"
                hasTopLevelAddSub(nextInner) || nextInner.startsWith("−") || nextInner.startsWith("-") -> "−($nextInner)"
                else -> "−$nextInner"
            }
        }
        return currentExpr.dropLast(1)
    }

    private fun canAppendDecimalSeparator(baseExpr: String): Boolean {
        if (baseExpr.isEmpty()) return true
        val lastChar = baseExpr.last()
        if (lastChar == '%' || lastChar == ')' || lastChar == 'E' || lastChar == 'e') {
            return false
        }
        var idx = baseExpr.lastIndex
        while (idx >= 0) {
            val ch = baseExpr[idx]
            when {
                ch.isDigit() -> idx--
                ch == ',' || ch == '.' || ch == 'E' || ch == 'e' -> return false
                ch == '+' || ch == '-' || ch == '−' -> {
                    val prev = if (idx > 0) baseExpr[idx - 1] else null
                    if (prev == 'E' || prev == 'e') {
                        return false
                    }
                    break
                }
                else -> break
            }
        }
        return true
    }

    private fun hasTopLevelAddSub(expr: String): Boolean {
        var depth = 0
        for (i in expr.indices) {
            when (expr[i]) {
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

    fun toggleSign(
        currentExpr: String,
        currentResult: String,
        justCalculated: Boolean,
        hasError: Boolean
    ): String {
        if (hasError) return "−"
        if (justCalculated && currentResult.isNotEmpty()) {
            val normalized = if (currentResult.startsWith("-")) "−" + currentResult.drop(1) else currentResult
            return when {
                normalized == "0" -> "−"
                normalized.startsWith("−") || normalized.startsWith("-") -> normalized.drop(1)
                else -> "−$normalized"
            }
        }
        return when {
            currentExpr.isEmpty() -> "−"
            isWrappedNegativeGroup(currentExpr) -> currentExpr.substring(2, currentExpr.length - 1)
            hasTopLevelAddSub(currentExpr) -> "−($currentExpr)"
            currentExpr.startsWith("−(") || currentExpr.startsWith("-(") -> "−($currentExpr)"
            currentExpr.startsWith("−") || currentExpr.startsWith("-") -> currentExpr.drop(1)
            else -> "−$currentExpr"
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

internal data class ResolvedWidgetActionState(
    val expression: String,
    val result: String,
    val justCalculated: Boolean,
    val hasError: Boolean
)

internal suspend fun resolveWidgetActionState(
    context: Context,
    snapshot: Preferences
): ResolvedWidgetActionState {
    val rawExpr = snapshot[GlassCalcWidget.KEY_EXPRESSION]
    if (rawExpr != null) {
        return ResolvedWidgetActionState(
            expression = rawExpr,
            result = snapshot[GlassCalcWidget.KEY_RESULT] ?: "0",
            justCalculated = snapshot[GlassCalcWidget.KEY_JUST_CALCULATED] ?: false,
            hasError = snapshot[GlassCalcWidget.KEY_HAS_ERROR] ?: false
        )
    }
    val appContext = context.applicationContext ?: context
    val initialCalculation = try {
        withTimeoutOrNull(1500L) {
            GlassCalcPreferences(appContext).savedStateFlow.first()
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }
    return if (initialCalculation != null && WidgetSyncHelper.isWidgetCompatible(initialCalculation.first)) {
        ResolvedWidgetActionState(
            expression = initialCalculation.first,
            result = initialCalculation.second,
            justCalculated = snapshot[GlassCalcWidget.KEY_JUST_CALCULATED] ?: false,
            hasError = snapshot[GlassCalcWidget.KEY_HAS_ERROR] ?: false
        )
    } else {
        ResolvedWidgetActionState(
            expression = "",
            result = "0",
            justCalculated = false,
            hasError = snapshot[GlassCalcWidget.KEY_HAS_ERROR] ?: false
        )
    }
}

class WidgetAppendKeyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val key = parameters[GlassCalcWidget.PARAM_KEY] ?: return
        GlassCalcWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(context)

            val snapshot = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val state = resolveWidgetActionState(context, snapshot)
            val currentExpr = state.expression
            val currentResult = state.result
            val justCalculated = state.justCalculated
            val hasError = state.hasError

            val nextExpr = WidgetExpressionHelper.appendToken(
                currentExpr = currentExpr,
                currentResult = currentResult,
                justCalculated = justCalculated,
                hasError = hasError,
                key = key
            )
            val preview = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr, settings.angleMode)
            }

            val nextResult = when {
                nextExpr.isEmpty() -> "0"
                preview != null -> preview
                !hasError && currentResult.isNotEmpty() -> currentResult
                else -> ""
            }
            val isError = false
            val isCalculated = false

            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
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
}

class WidgetBackspaceAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        GlassCalcWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(context)

            val snapshot = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val state = resolveWidgetActionState(context, snapshot)
            val currentExpr = state.expression
            val currentResult = state.result
            val hasError = state.hasError
            val nextExpr = WidgetExpressionHelper.backspace(currentExpr)
            val preview = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr, settings.angleMode)
            }

            val nextResult = when {
                nextExpr.isEmpty() -> "0"
                preview != null -> preview
                !hasError && currentResult.isNotEmpty() -> currentResult
                else -> ""
            }
            val isError = false
            val isCalculated = false

            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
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
}

class WidgetClearAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        GlassCalcWidget.withSerializedWidgetAction {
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
}

class WidgetToggleSignAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        GlassCalcWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(context)

            val snapshot = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val state = resolveWidgetActionState(context, snapshot)
            val currentExpr = state.expression
            val currentResult = state.result
            val justCalculated = state.justCalculated
            val hasError = state.hasError

            val nextExpr = WidgetExpressionHelper.toggleSign(
                currentExpr = currentExpr,
                currentResult = currentResult,
                justCalculated = justCalculated,
                hasError = hasError
            )
            val preview = withContext(Dispatchers.Default) {
                WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr, settings.angleMode)
            }

            val nextResult = resolveNextResultAfterToggleSign(
                nextExpr = nextExpr,
                preview = preview,
                hasError = hasError,
                currentResult = currentResult
            )
            val isError = false
            val isCalculated = false

            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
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

    companion object {
        internal fun resolveNextResultAfterToggleSign(
            nextExpr: String,
            preview: String?,
            hasError: Boolean,
            currentResult: String
        ): String = when {
            nextExpr.isEmpty() -> "0"
            preview != null -> preview
            !hasError && currentResult.isNotEmpty() -> currentResult
            else -> ""
        }
    }
}

class WidgetEqualsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        GlassCalcWidget.withSerializedWidgetAction {
            val settings = resolveWidgetActionSettings(context)
            val localizedContext = createLocalizedWidgetContext(context, settings.languageTag)

            val snapshot = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val state = resolveWidgetActionState(context, snapshot)
            val targetExpr = state.expression
            val evaluatedResult: String
            val isSuccess: Boolean

            if (targetExpr.isBlank()) {
                evaluatedResult = "0"
                isSuccess = false
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[GlassCalcWidget.KEY_EXPRESSION] = ""
                        this[GlassCalcWidget.KEY_RESULT] = "0"
                        this[GlassCalcWidget.KEY_JUST_CALCULATED] = false
                        this[GlassCalcWidget.KEY_HAS_ERROR] = false
                    }
                }
            } else {
                val (evaluated, success) = withContext(Dispatchers.Default) {
                    WidgetExpressionHelper.evaluateFinal(
                        context = localizedContext,
                        expr = targetExpr,
                        angleMode = settings.angleMode
                    )
                }
                evaluatedResult = evaluated
                isSuccess = success

                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[GlassCalcWidget.KEY_EXPRESSION] = targetExpr
                        this[GlassCalcWidget.KEY_RESULT] = evaluated
                        this[GlassCalcWidget.KEY_JUST_CALCULATED] = success
                        this[GlassCalcWidget.KEY_HAS_ERROR] = !success
                    }
                }
            }

            WidgetSyncHelper.syncWidgetAction(
                context = context,
                expression = targetExpr,
                result = evaluatedResult,
                hasError = !isSuccess && targetExpr.isNotBlank(),
                justCalculated = isSuccess,
                recordToHistory = isSuccess
            )
        }
    }
}
