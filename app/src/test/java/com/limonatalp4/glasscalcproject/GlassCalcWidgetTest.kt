package com.limonatalp4.glasscalcproject

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.glance.action.actionParametersOf
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidget
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetReceiver
import com.limonatalp4.glasscalcproject.widget.WidgetAppendKeyAction
import com.limonatalp4.glasscalcproject.widget.WidgetBackspaceAction
import com.limonatalp4.glasscalcproject.widget.WidgetClearAction
import com.limonatalp4.glasscalcproject.widget.WidgetEqualsAction
import com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper
import com.limonatalp4.glasscalcproject.widget.WidgetSyncHelper
import com.limonatalp4.glasscalcproject.widget.WidgetToggleSignAction
import com.limonatalp4.glasscalcproject.widget.resolveWidgetThemeStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GlassCalcWidgetTest {

    @Test
    fun versionCodeAndVersionNameMatchUpdate140() {
        assertEquals(23, BuildConfig.VERSION_CODE)
        assertEquals("1.4.0", BuildConfig.VERSION_NAME)
    }

    @Test
    fun manifestRegistersGlassCalcWidgetReceiverWithAppWidgetProviderInfo() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val component = ComponentName(context, GlassCalcWidgetReceiver::class.java)

        val receiverInfo = pm.getReceiverInfo(
            component,
            android.content.pm.PackageManager.GET_META_DATA
        )
        assertTrue("Receiver must be exported for launcher AppWidget updates", receiverInfo.exported)
        val providerResId = receiverInfo.metaData?.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER) ?: 0
        assertEquals(R.xml.glass_calc_widget_info, providerResId)

        val resolved = pm.queryBroadcastReceivers(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName),
            0
        )
        assertTrue(
            "GlassCalcWidgetReceiver must match ACTION_APPWIDGET_UPDATE",
            resolved.any { it.activityInfo.name == GlassCalcWidgetReceiver::class.java.name }
        )

        var initialLayoutResId = 0
        var minWidth = ""
        var minHeight = ""
        var targetCellWidth = 0
        var targetCellHeight = 0
        var resizeMode = 0
        context.resources.getXml(providerResId).use { parser ->
            var eventType = parser.eventType
            while (eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                    initialLayoutResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "initialLayout",
                        0
                    )
                    minWidth = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "minWidth").orEmpty()
                    minHeight = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "minHeight").orEmpty()
                    targetCellWidth = parser.getAttributeIntValue("http://schemas.android.com/apk/res/android", "targetCellWidth", 0)
                    targetCellHeight = parser.getAttributeIntValue("http://schemas.android.com/apk/res/android", "targetCellHeight", 0)
                    resizeMode = parser.getAttributeIntValue("http://schemas.android.com/apk/res/android", "resizeMode", 0)
                    break
                }
                eventType = parser.next()
            }
        }
        assertEquals(R.layout.widget_glass_initial_layout, initialLayoutResId)
        assertEquals("150.0dip", minWidth)
        assertEquals("160.0dip", minHeight)
        assertEquals(2, targetCellWidth)
        assertEquals(2, targetCellHeight)
        assertEquals(
            android.appwidget.AppWidgetProviderInfo.RESIZE_BOTH,
            resizeMode
        )
    }

    @Test
    fun widgetUsesSizeModeResponsiveAcrossAllPredefinedBreakpoints() {
        val widget = GlassCalcWidget()
        assertTrue(widget.sizeMode is androidx.glance.appwidget.SizeMode.Responsive)
        val responsive = widget.sizeMode as androidx.glance.appwidget.SizeMode.Responsive
        assertEquals(GlassCalcWidget.RESPONSIVE_SIZES, responsive.sizes)
        assertTrue(responsive.sizes.contains(GlassCalcWidget.SMALL_WIDGET_SIZE))
        assertTrue(responsive.sizes.contains(GlassCalcWidget.MEDIUM_NARROW_WIDGET_SIZE))
        assertTrue(responsive.sizes.contains(GlassCalcWidget.MEDIUM_WIDGET_SIZE))
        assertTrue(responsive.sizes.contains(GlassCalcWidget.WIDE_SHORT_WIDGET_SIZE))
        assertTrue(responsive.sizes.contains(GlassCalcWidget.LARGE_WIDGET_SIZE))

        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.SMALL,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.SMALL_WIDGET_SIZE)
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.MEDIUM,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.MEDIUM_NARROW_WIDGET_SIZE)
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.MEDIUM,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.MEDIUM_WIDGET_SIZE)
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.WIDE_SHORT,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.WIDE_SHORT_WIDGET_SIZE)
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.LARGE,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.LARGE_WIDGET_SIZE)
        )
    }

    @Test
    fun widgetReceiverProvidesGlanceWidgetAndHandlesBroadcastsSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = GlassCalcWidgetReceiver()
        assertTrue(receiver.glanceAppWidget is GlassCalcWidget)

        receiver.onReceive(context, Intent(Intent.ACTION_LOCALE_CHANGED))
        receiver.onReceive(context, Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        receiver.onAppWidgetOptionsChanged(
            context,
            AppWidgetManager.getInstance(context),
            9999,
            android.os.Bundle()
        )
        runBlocking {
            GlassCalcWidget.updateAllWidgets(context)
        }
    }

    @Test
    fun allActionCallbacksHavePublicZeroArgConstructors() {
        val callbackClasses = listOf(
            WidgetAppendKeyAction::class.java,
            WidgetBackspaceAction::class.java,
            WidgetClearAction::class.java,
            WidgetToggleSignAction::class.java,
            WidgetEqualsAction::class.java
        )
        callbackClasses.forEach { clazz ->
            val instance = clazz.getDeclaredConstructor().newInstance()
            assertNotNull(instance)
        }
        val params = actionParametersOf(GlassCalcWidget.PARAM_KEY to "7")
        assertEquals("7", params[GlassCalcWidget.PARAM_KEY])
    }

    @Test
    fun expressionHelperValidatesInputChainingSignAndErrors() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Leading comma becomes "0,", duplicate comma in same number is ignored
        val commaStart = WidgetExpressionHelper.appendToken("", "0", false, false, ",")
        assertEquals("0,", commaStart)
        val duplicateComma = WidgetExpressionHelper.appendToken(commaStart, "0", false, false, ",")
        assertEquals("0,", duplicateComma)

        // Leading binary operators (+/×/÷) are ignored, while unary minus is allowed
        assertEquals("", WidgetExpressionHelper.appendToken("", "0", false, false, "÷"))
        assertEquals("−", WidgetExpressionHelper.appendToken("", "0", false, false, "−"))

        // Consecutive binary operators replace the previous operator cleanly
        val afterPlus = WidgetExpressionHelper.appendToken("12", "12", false, false, "+")
        assertEquals("12+", afterPlus)
        val replacedOp = WidgetExpressionHelper.appendToken(afterPlus, "12", false, false, "×")
        assertEquals("12×", replacedOp)

        // Incomplete expression preview returns null safely without error
        assertNull(WidgetExpressionHelper.evaluatePreviewOrNull("12+"))
        assertEquals("15", WidgetExpressionHelper.evaluatePreviewOrNull("12+3"))

        // Evaluate 5 + 3 = 8, then chain + 2 = 10, then toggle sign -> −10
        val (eqResult, eqSuccess) = WidgetExpressionHelper.evaluateFinal(context, "5+3")
        assertTrue(eqSuccess)
        assertEquals("8", eqResult)

        val chainedExpr = WidgetExpressionHelper.appendToken("5+3", eqResult, justCalculated = true, hasError = false, key = "+")
        assertEquals("8+", chainedExpr)

        val toggledAfterEquals = WidgetExpressionHelper.toggleSign("5+3", eqResult, justCalculated = true, hasError = false)
        assertEquals("−8", toggledAfterEquals)

        // Division by zero produces localized error and recovers cleanly on next digit
        val (errMsg, errSuccess) = WidgetExpressionHelper.evaluateFinal(context, "5÷0")
        assertFalse(errSuccess)
        assertTrue(errMsg.isNotBlank())
        val recoveredExpr = WidgetExpressionHelper.appendToken("5÷0", errMsg, justCalculated = false, hasError = true, key = "9")
        assertEquals("9", recoveredExpr)
    }

    @Test
    fun resolveWidgetThemeStyleHonorsAllThemesPowerSaveAndCustomAccent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val customAccent = Color(0xFFE91E63).toArgb()

        val lightStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = customAccent),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        assertEquals(AppTheme.WHITE_MODE, lightStyle.resolvedTheme)
        assertEquals(R.drawable.widget_glass_bg_light, lightStyle.glassBackgroundResId)
        assertEquals(R.drawable.widget_display_bg_light, lightStyle.displayBackgroundResId)
        assertEquals(R.drawable.widget_key_pill_glass_light, lightStyle.numberKeyGlassResId)
        assertNotNull(lightStyle.colorProviders)

        val darkStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK, customAccentColorArgb = customAccent),
            powerSaveOverride = false,
            systemDarkOverride = false
        )
        assertEquals(AppTheme.STANDARD_DARK, darkStyle.resolvedTheme)
        assertEquals(R.drawable.widget_glass_bg_dark, darkStyle.glassBackgroundResId)
        assertEquals(R.drawable.widget_display_bg_dark, darkStyle.displayBackgroundResId)
        assertEquals(R.drawable.widget_key_pill_glass_dark, darkStyle.numberKeyGlassResId)
        assertNotNull(darkStyle.colorProviders)

        val autoLightStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.AUTOMATIC, customAccentColorArgb = customAccent),
            powerSaveOverride = false,
            systemDarkOverride = false
        )
        assertEquals(AppTheme.WHITE_MODE, autoLightStyle.resolvedTheme)
        assertEquals(R.drawable.widget_glass_bg_light, autoLightStyle.glassBackgroundResId)
        assertEquals(R.drawable.widget_key_pill_glass_light, autoLightStyle.numberKeyGlassResId)

        val autoPowerSaveStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.AUTOMATIC, customAccentColorArgb = customAccent),
            powerSaveOverride = true,
            systemDarkOverride = false
        )
        assertEquals(AppTheme.DARK_MODE, autoPowerSaveStyle.resolvedTheme)
        assertEquals(R.drawable.widget_glass_bg_amoled, autoPowerSaveStyle.glassBackgroundResId)
        assertEquals(R.drawable.widget_display_bg_amoled, autoPowerSaveStyle.displayBackgroundResId)
        assertEquals(R.drawable.widget_key_pill_glass_dark, autoPowerSaveStyle.numberKeyGlassResId)
        assertNotNull(autoPowerSaveStyle.colorProviders)

        val materialYouStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.MATERIAL_YOU),
            powerSaveOverride = false,
            systemDarkOverride = false
        )
        assertEquals(AppTheme.MATERIAL_YOU, materialYouStyle.resolvedTheme)
        assertNull(materialYouStyle.colorProviders)
        assertEquals(R.drawable.widget_glass_bg_material_you, materialYouStyle.glassBackgroundResId)
        assertEquals(R.drawable.widget_display_bg_material_you, materialYouStyle.displayBackgroundResId)
        assertEquals(R.drawable.widget_key_pill_glass, materialYouStyle.numberKeyGlassResId)
    }

    @Test
    fun responsiveStylesAdaptCleanlyAcrossSmallMediumWideAndLargeSizes() {
        val smallStyle = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(150f), androidx.compose.ui.unit.Dp(200f))
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.SMALL, smallStyle.layoutMode)
        assertTrue(smallStyle.resultFontSize.value >= 16f)

        val mediumNarrowStyle = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(150f), androidx.compose.ui.unit.Dp(300f))
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.MEDIUM, mediumNarrowStyle.layoutMode)
        assertTrue(mediumNarrowStyle.keyFontSize.value >= smallStyle.keyFontSize.value)

        val wideShortStyle = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(320f), androidx.compose.ui.unit.Dp(180f))
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.WIDE_SHORT, wideShortStyle.layoutMode)
        assertTrue(wideShortStyle.headerHeight.value >= 20f)

        val largeStyle = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(280f), androidx.compose.ui.unit.Dp(420f))
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.LARGE, largeStyle.layoutMode)
        assertTrue(largeStyle.resultFontSize.value > smallStyle.resultFontSize.value)
        assertTrue(largeStyle.keyFontSize.value > mediumNarrowStyle.keyFontSize.value)
    }

    @Test
    fun openAppIntentAndParametersContainFlagsAndWidgetExtras() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = GlassCalcWidget.createOpenAppIntent(
            context = context,
            expression = "12+8",
            result = "20",
            hasError = false
        )
        val expectedFlags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        assertEquals(expectedFlags, intent.flags and expectedFlags)
        assertEquals("12+8", intent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))
        assertEquals("20", intent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT))

        val params = GlassCalcWidget.createOpenAppActionParameters(
            expression = "12+8",
            result = "20",
            hasError = false
        )
        assertEquals("12+8", params[GlassCalcWidget.PARAM_WIDGET_EXPRESSION])
        assertEquals("20", params[GlassCalcWidget.PARAM_WIDGET_RESULT])

        val errorIntent = GlassCalcWidget.createOpenAppIntent(
            context = context,
            expression = "5÷0",
            result = "Fehler",
            hasError = true
        )
        assertEquals("5÷0", errorIntent.getStringExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))
        assertFalse(errorIntent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT))

        val emptyIntent = GlassCalcWidget.createOpenAppIntent(
            context = context,
            expression = "",
            result = "0",
            hasError = false
        )
        assertFalse(emptyIntent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))
    }

    @Test
    fun mainActivityImportsWidgetExpressionOnColdStartWarmStartAndConsumesExtraOnce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val coldIntent = GlassCalcWidget.createOpenAppIntent(
            context = context,
            expression = "12+8",
            result = "20",
            hasError = false
        )

        val controller = Robolectric.buildActivity(MainActivity::class.java, coldIntent)
        val activity = controller.setup().get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val vm = ViewModelProvider(activity)[CalculatorViewModel::class.java]
        assertEquals("12+8", vm.displayState.value.expression)
        assertEquals(4, vm.displayState.value.cursorPosition)
        assertEquals("20", vm.displayState.value.result)
        assertFalse(activity.intent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))
        assertFalse(activity.intent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT))

        // Simulate user editing after import; recreating must NOT re-apply old widget extra
        vm.onCharacterInput("1")
        assertEquals("12+81", vm.displayState.value.expression)
        controller.recreate()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("12+81", vm.displayState.value.expression)

        // Warm start via onNewIntent updates expression and clears extra
        val warmIntent = GlassCalcWidget.createOpenAppIntent(
            context = context,
            expression = "9×7",
            result = "63",
            hasError = false
        )
        controller.newIntent(warmIntent)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("9×7", vm.displayState.value.expression)
        assertEquals(3, vm.displayState.value.cursorPosition)
        assertEquals("63", vm.displayState.value.result)
        assertFalse(activity.intent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))
        assertFalse(activity.intent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT))
    }

    @Test
    fun widgetSyncHelperFiltersComplexFormulasAndPermitsKeypadCharacters() {
        // Compatible expressions: digits, decimals, basic operators, %, ± (minus sign)
        assertTrue(WidgetSyncHelper.isWidgetCompatible(""))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("   "))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("0"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("1234567890"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("12+8"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("5-3"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("5−3"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("6×7"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("6*7"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("15÷3"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("15/3"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("50%"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("0,5 + 2.5"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("−8+2"))

        // Incompatible expressions: scientific functions, constants, powers, roots, variables, parentheses
        assertFalse(WidgetSyncHelper.isWidgetCompatible("sin(30)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("cos(0)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("tan(45)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("arcsin(0.5)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("sinh(1)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("ln(10)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("log(10)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("√16"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("³√8"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("ⁿ√(3; 8)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("5^2"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("5²"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("5³"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("π * 2"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("e + 1"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("int(x, 0, 1)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("d/dx(x^2)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("abs(-5)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("(2+3)*4"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("5!"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("x + y"))
    }

    @Test
    fun widgetSyncHelperSyncAppToWidgetRejectsComplexAndAppliesCompatibleOrClear() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)

        // Seed initial compatible expression
        val synced1 = WidgetSyncHelper.syncAppToWidget(context, "12+8", "20")
        assertTrue("Compatible expression must be synced", synced1)
        val (savedExpr1, savedRes1) = prefs.savedStateFlow.first()
        assertEquals("12+8", savedExpr1)
        assertEquals("20", savedRes1)

        // Complex expression must be rejected and not overwrite the stored state
        val syncedComplex = WidgetSyncHelper.syncAppToWidget(context, "sin(45) + √16", "4.7071")
        assertFalse("Complex formula must NOT be synced to widget", syncedComplex)
        val (savedExpr2, savedRes2) = prefs.savedStateFlow.first()
        assertEquals("12+8", savedExpr2)
        assertEquals("20", savedRes2)

        // AC / Clear ("") must cleanly reset the widget and stored state
        val syncedClear = WidgetSyncHelper.syncAppToWidget(context, "", "0")
        assertTrue("Clear / AC must be synced to reset the widget", syncedClear)
        val (savedExpr3, savedRes3) = prefs.savedStateFlow.first()
        assertEquals("", savedExpr3)
        assertEquals("0", savedRes3)
    }

    @Test
    fun widgetActionSyncsToSharedDataStoreAndCleansOnClearAction() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)

        // Simulate widget calculation
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "7×6",
            result = "42",
            hasError = false,
            justCalculated = true
        )
        val (expr, res) = prefs.savedStateFlow.first()
        assertEquals("7×6", expr)
        assertEquals("42", res)

        // Simulate widget AC / clear
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "",
            result = "0",
            hasError = false,
            justCalculated = false
        )
        val (clearExpr, clearRes) = prefs.savedStateFlow.first()
        assertEquals("", clearExpr)
        assertEquals("0", clearRes)
    }

    @Test
    fun archiveComplexFormulaBeforeWidgetOverwriteAndDeduplicate() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        prefs.clearHistory()

        // 1. Simulate main app holding a complex formula in DataStore
        prefs.saveCalculationState("sin(30) + √16", "4.5")
        val initialHistory = prefs.historyFlow.first()
        assertTrue(initialHistory.isEmpty())

        // 2. User starts typing on the homescreen widget: first key "7"
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "7",
            result = "7",
            hasError = false,
            justCalculated = false
        )

        // The complex formula must now be archived into history!
        val historyAfterFirstKey = prefs.historyFlow.first()
        assertEquals(1, historyAfterFirstKey.size)
        assertEquals("sin(30) + √16", historyAfterFirstKey[0].expression)
        assertEquals("4.5", historyAfterFirstKey[0].result)

        // 3. User continues typing on the widget: "+" then "3"
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "7+",
            result = "7",
            hasError = false,
            justCalculated = false
        )
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "7+3",
            result = "10",
            hasError = false,
            justCalculated = false
        )

        // History must NOT contain duplicates: still exactly 1 entry!
        val historyAfterContinuousTyping = prefs.historyFlow.first()
        assertEquals(1, historyAfterContinuousTyping.size)
        assertEquals("sin(30) + √16", historyAfterContinuousTyping[0].expression)

        // DataStore must now reflect the widget's current calculation
        val (currentExpr, currentRes) = prefs.savedStateFlow.first()
        assertEquals("7+3", currentExpr)
        assertEquals("10", currentRes)

        // 4. Overwriting a simple widget formula with another simple input must NOT add simple un-evaluated formulas to history
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "9",
            result = "9",
            hasError = false,
            justCalculated = false
        )
        val historyAfterSimpleOverwrite = prefs.historyFlow.first()
        assertEquals(1, historyAfterSimpleOverwrite.size)

        // 5. If main app again holds a new complex formula and user taps AC in widget, it is also archived
        prefs.saveCalculationState("ln(20) × π", "9.411")
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "",
            result = "0",
            hasError = false,
            justCalculated = false
        )
        val historyAfterComplexClear = prefs.historyFlow.first()
        assertEquals(2, historyAfterComplexClear.size)
        assertEquals("ln(20) × π", historyAfterComplexClear[0].expression)
        assertEquals("9.411", historyAfterComplexClear[0].result)
        assertEquals("sin(30) + √16", historyAfterComplexClear[1].expression)
    }
}
