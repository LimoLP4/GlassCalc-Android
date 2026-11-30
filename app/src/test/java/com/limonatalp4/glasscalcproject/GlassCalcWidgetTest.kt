package com.limonatalp4.glasscalcproject

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.glance.action.actionParametersOf
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidget
import com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetReceiver
import com.limonatalp4.glasscalcproject.widget.WidgetAppendKeyAction
import com.limonatalp4.glasscalcproject.widget.WidgetBackspaceAction
import com.limonatalp4.glasscalcproject.widget.WidgetClearAction
import com.limonatalp4.glasscalcproject.widget.WidgetEqualsAction
import com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper
import com.limonatalp4.glasscalcproject.widget.WidgetToggleSignAction
import com.limonatalp4.glasscalcproject.widget.resolveWidgetThemeStyle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GlassCalcWidgetTest {

    @Test
    fun versionCodeAndVersionNameMatchUpdate139() {
        assertEquals(22, BuildConfig.VERSION_CODE)
        assertEquals("1.3.9", BuildConfig.VERSION_NAME)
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
        context.resources.getXml(providerResId).use { parser ->
            var eventType = parser.eventType
            while (eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                    initialLayoutResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "initialLayout",
                        0
                    )
                    break
                }
                eventType = parser.next()
            }
        }
        assertEquals(R.layout.widget_glass_initial_layout, initialLayoutResId)
    }

    @Test
    fun widgetReceiverProvidesGlanceWidgetAndHandlesBroadcastsSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = GlassCalcWidgetReceiver()
        assertTrue(receiver.glanceAppWidget is GlassCalcWidget)

        receiver.onReceive(context, Intent(Intent.ACTION_LOCALE_CHANGED))
        receiver.onReceive(context, Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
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
    fun buttonMetricsKeepCircularOneToOneAspectRatioAcrossWidgetSizes() {
        val narrowTall = com.limonatalp4.glasscalcproject.widget.resolveWidgetMetrics(
            androidx.compose.ui.unit.DpSize(
                androidx.compose.ui.unit.Dp(130f),
                androidx.compose.ui.unit.Dp(340f)
            )
        )
        val narrowMaxCellWidth = ((130f - narrowTall.outerPadding.value * 2f) / 4f) - narrowTall.keySpacing.value * 2f
        assertEquals(narrowMaxCellWidth, narrowTall.buttonSize.value, 0.01f)
        assertTrue(narrowTall.buttonSize.value * 4f < 130f)

        val wideShort = com.limonatalp4.glasscalcproject.widget.resolveWidgetMetrics(
            androidx.compose.ui.unit.DpSize(
                androidx.compose.ui.unit.Dp(320f),
                androidx.compose.ui.unit.Dp(190f)
            )
        )
        val wideAvailHeight = 190f - wideShort.outerPadding.value * 2f - wideShort.displayHeight.value - wideShort.displaySpacing.value
        val wideMaxCellHeight = (wideAvailHeight / 5f) - wideShort.keySpacing.value * 2f
        assertEquals(wideMaxCellHeight, wideShort.buttonSize.value, 0.01f)
        assertTrue(wideShort.buttonSize.value * 5f < 190f)
    }
}
