package com.limonatalp4.glasscalcproject

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
    fun versionCodeAndVersionNameMatchUpdate144() {
        assertEquals(27, BuildConfig.VERSION_CODE)
        assertEquals("1.4.4", BuildConfig.VERSION_NAME)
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
        assertFalse("Receiver must not be exported", receiverInfo.exported)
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
        var previewImageResId = 0
        var previewLayoutResId = 0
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
                    previewImageResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "previewImage",
                        0
                    )
                    previewLayoutResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "previewLayout",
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
        assertEquals(R.drawable.widget_glass_preview, previewImageResId)
        assertEquals(R.layout.widget_glass_preview_layout, previewLayoutResId)
        assertEquals("160.0dip", minWidth)
        assertEquals("220.0dip", minHeight)
        assertEquals(3, targetCellWidth)
        assertEquals(4, targetCellHeight)
        assertEquals(
            android.appwidget.AppWidgetProviderInfo.RESIZE_BOTH,
            resizeMode
        )

        val previewView = android.view.LayoutInflater.from(context)
            .inflate(R.layout.widget_glass_preview_layout, null)
        assertNotNull(previewView)
        val collectedTexts = mutableListOf<String>()
        fun collectPreviewTexts(v: android.view.View) {
            if (v is android.widget.TextView) {
                collectedTexts.add(v.text.toString())
            } else if (v is android.view.ViewGroup) {
                for (i in 0 until v.childCount) {
                    collectPreviewTexts(v.getChildAt(i))
                }
            }
        }
        collectPreviewTexts(previewView)
        assertTrue(collectedTexts.contains("96"))
        assertTrue(collectedTexts.contains("AC"))
        assertTrue(collectedTexts.contains("DEL"))
        assertTrue(collectedTexts.contains("="))
        assertTrue(collectedTexts.contains("0"))
    }

    @Test
    fun widgetUsesSizeModeResponsiveWithFluidAndLandscapeSplitScaling() {
        val widget = GlassCalcWidget()
        assertTrue(widget.sizeMode is androidx.glance.appwidget.SizeMode.Responsive)
        val responsive = widget.sizeMode as androidx.glance.appwidget.SizeMode.Responsive
        assertEquals(GlassCalcWidget.RESPONSIVE_TARGET_SIZES, responsive.sizes)
        assertTrue(
            "GlassCalcWidget responsive sizes (${responsive.sizes.size}) must stay within 10..16 (Android RemoteViews MAX_INIT_VIEW_COUNT = 16)",
            responsive.sizes.size in 10..GlassCalcWidget.MAX_RESPONSIVE_SIZES
        )

        val testSizes = GlassCalcWidget.RESPONSIVE_TARGET_SIZES + listOf(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(360f), androidx.compose.ui.unit.Dp(260f)),
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(220f), androidx.compose.ui.unit.Dp(520f))
        )

        testSizes.forEach { dpSize ->
            val spec = com.limonatalp4.glasscalcproject.widget.resolveScaledWidgetSpec(dpSize)
            assertEquals(5, spec.rows.size)
            assertEquals(dpSize.width.value, spec.containerWidth.value, 0.01f)
            assertEquals(dpSize.height.value, spec.containerHeight.value, 0.01f)
            assertTrue(
                "Buttons must never stretch into tall vertical sausages for $dpSize",
                spec.buttonHeight.value <= spec.buttonWidth.value * 1.15f + 0.01f
            )
            assertTrue(
                "Corner radius must stay rounded/capsule for $dpSize",
                spec.buttonCornerRadius.value <= minOf(spec.buttonWidth.value, spec.buttonHeight.value) / 2f + 0.01f
            )
            assertTrue("Scaled container width must fit inside $dpSize", spec.containerWidth.value <= dpSize.width.value + 0.01f)
            assertTrue("Scaled container height must fit inside $dpSize", spec.containerHeight.value <= dpSize.height.value + 0.01f)
        }

        val wideSpec = com.limonatalp4.glasscalcproject.widget.resolveScaledWidgetSpec(GlassCalcWidget.SIZE_420X280)
        assertTrue("Wide 420x280 bucket must switch to horizontal split layout", wideSpec.isHorizontalSplit)

        val portraitSpec = com.limonatalp4.glasscalcproject.widget.resolveScaledWidgetSpec(GlassCalcWidget.SIZE_250X300)
        assertFalse("Portrait 250x300 bucket must use vertical layout", portraitSpec.isHorizontalSplit)
    }

    @OptIn(androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun remoteViewsScalesAdaptiveLiquidGlassBlockAcrossPortraitSquareAndWideSizes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val themeStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK),
            powerSaveOverride = false,
            systemDarkOverride = true
        )

        val testSizes = listOf(
            GlassCalcWidget.SIZE_140X165,
            GlassCalcWidget.SIZE_140X330,
            GlassCalcWidget.SIZE_150X200,
            GlassCalcWidget.SIZE_150X350,
            GlassCalcWidget.SIZE_200X250,
            GlassCalcWidget.SIZE_210X305,
            GlassCalcWidget.SIZE_260X260,
            GlassCalcWidget.SIZE_320X480,
            GlassCalcWidget.SIZE_295X160,
            GlassCalcWidget.SIZE_340X220,
            GlassCalcWidget.SIZE_480X320
        )

        testSizes.forEach { dpSize ->
            val spec = com.limonatalp4.glasscalcproject.widget.resolveScaledWidgetSpec(dpSize)
            val remoteViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
                context = context,
                size = dpSize
            ) {
                androidx.glance.GlanceTheme(colors = themeStyle.colorProviders!!) {
                    com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetRoot(
                        context = context,
                        expression = "12+8",
                        result = "20",
                        hasError = false,
                        themeStyle = themeStyle
                    )
                }
            }.remoteViews

            val density = context.resources.displayMetrics.density
            val widthPx = (dpSize.width.value * density).toInt()
            val heightPx = (dpSize.height.value * density).toInt()
            val expectedButtonW = kotlin.math.round(spec.buttonWidth.value * density).toInt()
            val expectedButtonH = kotlin.math.round(spec.buttonHeight.value * density).toInt()
            val expectedGapPx = kotlin.math.round(spec.buttonGap.value * density).toInt()
            val expectedDisplayHeightPx = kotlin.math.round(spec.displayHeight.value * density).toInt()
            val expectedPaddingHPx = kotlin.math.round(spec.paddingHorizontal.value * density).toInt()
            val expectedPaddingVPx = kotlin.math.round(spec.paddingVertical.value * density).toInt()
            val expectedDisplayWidthPx = kotlin.math.round(spec.contentWidth.value * density).toInt()

            val host = android.widget.FrameLayout(context)
            val view = remoteViews.apply(context, host)
            view.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(heightPx, android.view.View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, widthPx, heightPx)

            // Collect all 5 keypad rows (each row has 4 keys + 3 spacers = 7 children)
            val keypadRows = mutableListOf<Pair<android.widget.LinearLayout, List<android.view.View>>>()
            fun collectRows(v: android.view.View) {
                if (v is android.widget.LinearLayout &&
                    v.orientation == android.widget.LinearLayout.HORIZONTAL
                ) {
                    val keyViews = (0 until v.childCount)
                        .map { v.getChildAt(it) }
                        .filter { findFirstTextView(it) != null }
                    if (keyViews.size == 4 && v.childCount == 7) {
                        keypadRows.add(v to keyViews)
                    }
                }
                if (v is android.view.ViewGroup) {
                    for (i in 0 until v.childCount) {
                        collectRows(v.getChildAt(i))
                    }
                }
            }
            collectRows(view)

            assertEquals("Expected all 5 rows for $dpSize", 5, keypadRows.size)
            val bottomRowLabels = keypadRows.last().second.map { findFirstTextView(it)?.text?.toString() }
            assertEquals(listOf("±", "0", ",", "="), bottomRowLabels)

            if (spec.isHorizontalSplit) {
                val firstRowLeft = relativeLeft(keypadRows.first().first, view)
                assertTrue(
                    "Split keypad left ($firstRowLeft) must sit right of display (${expectedPaddingHPx + expectedDisplayWidthPx}) for $dpSize",
                    firstRowLeft >= expectedPaddingHPx + expectedDisplayWidthPx - 2
                )
            } else {
                val firstRowTop = relativeTop(keypadRows.first().first, view)
                assertTrue(
                    "Keypad top ($firstRowTop) must not collide with display (${expectedPaddingVPx + expectedDisplayHeightPx}) for $dpSize",
                    firstRowTop >= expectedPaddingVPx + expectedDisplayHeightPx - 2
                )
            }

            val firstRowKeys = keypadRows.first().second
            val expectedColumnLefts = firstRowKeys.map { it.left }

            keypadRows.forEachIndexed { rowIndex, (rowLayout, rowKeys) ->
                if (rowIndex > 0) {
                    val prevRow = keypadRows[rowIndex - 1].first
                    val actualRowGap = rowLayout.top - prevRow.bottom
                    assertTrue(
                        "Row $rowIndex vertical gap ($actualRowGap) must match proportional gap ($expectedGapPx) for $dpSize",
                        kotlin.math.abs(actualRowGap - expectedGapPx) <= 2
                    )
                }

                for (col in 0 until 4) {
                    val keyView = rowKeys[col]
                    val tv = findFirstTextView(keyView)
                    val label = tv?.text?.toString()

                    assertTrue(
                        "Row $rowIndex col $col ($label) width (${keyView.width}) must match scaled $expectedButtonW for $dpSize",
                        kotlin.math.abs(keyView.width - expectedButtonW) <= 2
                    )
                    assertTrue(
                        "Row $rowIndex col $col ($label) height (${keyView.height}) must match scaled $expectedButtonH for $dpSize",
                        kotlin.math.abs(keyView.height - expectedButtonH) <= 2
                    )
                    assertTrue(
                        "Row $rowIndex col $col ($label) must stay 1:1 circular (${keyView.width}x${keyView.height}) for $dpSize",
                        kotlin.math.abs(keyView.width - keyView.height) <= 2
                    )

                    assertTrue(
                        "Row $rowIndex col $col ($label) left=${keyView.left} must match row 0 col $col left=${expectedColumnLefts[col]} for $dpSize",
                        kotlin.math.abs(keyView.left - expectedColumnLefts[col]) <= 2
                    )

                    if (col > 0) {
                        val prevKey = rowKeys[col - 1]
                        val actualColGap = keyView.left - prevKey.right
                        assertTrue(
                            "Row $rowIndex col $col ($label) gap ($actualColGap) must match proportional gap ($expectedGapPx) for $dpSize",
                            kotlin.math.abs(actualColGap - expectedGapPx) <= 2
                        )
                    }

                    val bgImageView = (keyView as? android.view.ViewGroup)?.let { group ->
                        (0 until group.childCount)
                            .map { group.getChildAt(it) }
                            .filterIsInstance<android.widget.ImageView>()
                            .firstOrNull()
                    }
                    val hasTintedGlassPill = (keyView.background != null && keyView.background.colorFilter != null) ||
                        (bgImageView?.drawable != null && bgImageView.colorFilter != null)
                    assertTrue("Button $label must apply tinted glass pill drawable for $dpSize", hasTintedGlassPill)

                    if (tv != null) {
                        val row0Tv = findFirstTextView(firstRowKeys[col])!!
                        val tvCenter = relativeLeft(tv, view) + tv.width / 2f
                        val row0TvCenter = relativeLeft(row0Tv, view) + row0Tv.width / 2f
                        assertTrue(
                            "Row $rowIndex col $col ($label) text center ($tvCenter) must match row 0 ($row0TvCenter) within 2px",
                            kotlin.math.abs(tvCenter - row0TvCenter) <= 2f
                        )
                    }
                }
            }

            // Verify zero clipping inside the display surface for open-app icon, expression, and bold result
            fun findTextViewByText(v: android.view.View, target: String): android.widget.TextView? {
                if (v is android.widget.TextView && v.text?.toString() == target) return v
                if (v is android.view.ViewGroup) {
                    for (i in 0 until v.childCount) {
                        findTextViewByText(v.getChildAt(i), target)?.let { return it }
                    }
                }
                return null
            }

            val openAppDesc = context.getString(R.string.widget_open_app_desc)
            fun findByContentDesc(v: android.view.View, desc: String): android.view.View? {
                if (v.contentDescription?.toString() == desc) return v
                if (v is android.view.ViewGroup) {
                    for (i in 0 until v.childCount) {
                        findByContentDesc(v.getChildAt(i), desc)?.let { return it }
                    }
                }
                return null
            }

            val exprTv = findTextViewByText(view, "12+8")
            val resTv = findTextViewByText(view, "20")
            val openIconView = findByContentDesc(view, openAppDesc)
            assertNotNull("Expression TextView must exist for $dpSize", exprTv)
            assertNotNull("Result TextView must exist for $dpSize", resTv)
            assertNotNull("Open-app icon must exist for $dpSize", openIconView)

            val resTop = relativeTop(resTv!!, view)
            val resBottom = resTop + resTv.height
            val exprTop = relativeTop(exprTv!!, view)
            val openTop = relativeTop(openIconView!!, view)
            val displayMaxBottom = expectedPaddingVPx + expectedDisplayHeightPx + 2
            assertTrue("Open icon must not clip at top for $dpSize", openTop >= expectedPaddingVPx - 1)
            assertTrue("Expression must not clip at top for $dpSize", exprTop >= expectedPaddingVPx - 1)
            assertTrue("Result height (${resTv.height}) must be positive for $dpSize", resTv.height > 0)
            assertTrue("Result bottom ($resBottom) must fit inside display ($displayMaxBottom) for $dpSize", resBottom <= displayMaxBottom)
            assertTrue("Result must sit below or clear of open icon for $dpSize", resTop >= openTop)
        }
    }

    private fun relativeLeft(view: android.view.View, root: android.view.View): Int {
        var left = 0
        var current: android.view.View? = view
        while (current != null && current !== root) {
            left += current.left
            current = current.parent as? android.view.View
        }
        return left
    }

    private fun relativeTop(view: android.view.View, root: android.view.View): Int {
        var top = 0
        var current: android.view.View? = view
        while (current != null && current !== root) {
            top += current.top
            current = current.parent as? android.view.View
        }
        return top
    }

    private fun findFirstTextView(view: android.view.View): android.widget.TextView? {
        if (view is android.widget.TextView) return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstTextView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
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
    fun staleAppWidgetIdWithoutProviderInfoIsSafelyFilteredAndIgnored() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val receiver = GlassCalcWidgetReceiver()
        val widget = GlassCalcWidget()

        // Ensure appWidgetId = 2 has no AppWidgetProviderInfo
        assertNull(appWidgetManager.getAppWidgetInfo(2))

        // Receiver callbacks must safely ignore unbound/stale widget IDs (including id=2)
        receiver.onUpdate(
            context,
            appWidgetManager,
            intArrayOf(2, AppWidgetManager.INVALID_APPWIDGET_ID)
        )
        receiver.onAppWidgetOptionsChanged(
            context,
            appWidgetManager,
            2,
            android.os.Bundle()
        )

        // getValidGlanceIds must never return unbound/stale IDs
        assertTrue(GlassCalcWidget.getValidGlanceIds(context).isEmpty())

        // onCompositionError must not rethrow when AppWidgetProviderInfo is missing for stale ID
        val staleGlanceId = object : androidx.glance.GlanceId {}
        widget.onCompositionError(
            context = context,
            glanceId = staleGlanceId,
            appWidgetId = 2,
            throwable = IllegalArgumentException("No app widget info for 2")
        )

        // updateAllWidgets must complete cleanly with no bound widgets
        GlassCalcWidget.updateAllWidgets(context)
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
    fun customAccentColorFromDataStoreAppliesDistinctAccentTintToWidgetTheme() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        val pinkAccentArgb = Color(0xFFE91E63).toArgb()

        prefs.setTheme(AppTheme.STANDARD_DARK)
        prefs.setCustomAccentColor(pinkAccentArgb)
        val loadedSettings = prefs.widgetAppSettingsFlow.first()
        assertEquals(pinkAccentArgb, loadedSettings.customAccentColorArgb)

        val defaultStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK, customAccentColorArgb = null),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        val customStyle = resolveWidgetThemeStyle(
            context = context,
            settings = loadedSettings,
            powerSaveOverride = false,
            systemDarkOverride = true
        )

        assertNotNull(customStyle.accentKeyTintColor)
        assertTrue(
            "Custom DataStore accent color must override default widget button accent tint",
            defaultStyle.accentKeyTintColor!!.getColor(context) != customStyle.accentKeyTintColor!!.getColor(context)
        )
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
        val historyRepo = com.limonatalp4.glasscalcproject.data.repository.HistoryRepository(context, prefs)
        historyRepo.clearHistory()

        // 1. Simulate main app holding a complex formula in DataStore
        prefs.saveCalculationState("sin(30) + √16", "4.5")
        val initialHistory = historyRepo.getRecentSnapshot()
        assertTrue(initialHistory.isEmpty())

        // 2. User starts typing on the homescreen widget: first key "7"
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "7",
            result = "7",
            hasError = false,
            justCalculated = false
        )

        // The complex formula must now be archived into Room history!
        val historyAfterFirstKey = historyRepo.getRecentSnapshot()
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
        val historyAfterContinuousTyping = historyRepo.getRecentSnapshot()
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
        val historyAfterSimpleOverwrite = historyRepo.getRecentSnapshot()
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
        val historyAfterComplexClear = historyRepo.getRecentSnapshot()
        assertEquals(2, historyAfterComplexClear.size)
        assertEquals("ln(20) × π", historyAfterComplexClear[0].expression)
        assertEquals("9.411", historyAfterComplexClear[0].result)
        assertEquals("sin(30) + √16", historyAfterComplexClear[1].expression)
    }

    @Test
    fun widgetEqualsPersistsCompletedCalculationToEncryptedSqlCipherHistoryAndSkipsErrors() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        val historyRepo = com.limonatalp4.glasscalcproject.data.repository.HistoryRepository(context, prefs)
        historyRepo.clearHistory()

        // 1. Completed widget equals syncs straight into SQLCipher encrypted Room history
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "12×8",
            result = "96",
            hasError = false,
            justCalculated = true,
            recordToHistory = true
        )
        val afterEquals = historyRepo.getRecentSnapshot()
        assertEquals(1, afterEquals.size)
        assertEquals("12×8", afterEquals[0].expression)
        assertEquals("96", afterEquals[0].result)

        // 2. Repeated equals on identical state deduplicates cleanly
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "12×8",
            result = "96",
            hasError = false,
            justCalculated = true,
            recordToHistory = true
        )
        assertEquals(1, historyRepo.getRecentSnapshot().size)

        // 3. Error state never pollutes encrypted history even if recordToHistory is requested
        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "5÷0",
            result = "Fehler",
            hasError = true,
            justCalculated = false,
            recordToHistory = true
        )
        assertEquals(1, historyRepo.getRecentSnapshot().size)

        // 4. Direct helper records another valid calculation and updates encrypted DB
        val recorded = WidgetSyncHelper.recordWidgetCalculationToEncryptedHistory(
            context = context,
            expression = "25+17",
            result = "42",
            historyRepository = historyRepo
        )
        assertTrue(recorded)
        val finalHistory = historyRepo.getRecentSnapshot()
        assertEquals(2, finalHistory.size)
        assertEquals("25+17", finalHistory[0].expression)
        assertEquals("42", finalHistory[0].result)
    }

    @Test
    fun manifestDisablesBackupAndExportsOnlyLauncherAliases() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val appInfo = context.applicationInfo
        assertEquals(
            "allowBackup must be disabled in AndroidManifest",
            0,
            appInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
        )

        val mainActivityInfo = pm.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            0
        )
        assertFalse("MainActivity must not be exported", mainActivityInfo.exported)

        val classicAliasInfo = pm.getActivityInfo(
            ComponentName(context, "${context.packageName}.MainActivityClassic"),
            0
        )
        assertTrue("Launcher activity-alias must remain exported", classicAliasInfo.exported)
    }

    @Test
    fun mainActivityRejectsOversizedOrInvalidWidgetIntentExtras() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val oversizedExprIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION, "1+".repeat(40))
            putExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT, "99")
        }
        val oversizedController = Robolectric.buildActivity(MainActivity::class.java, oversizedExprIntent)
        val oversizedActivity = oversizedController.setup().get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val oversizedVm = ViewModelProvider(oversizedActivity)[CalculatorViewModel::class.java]
        assertEquals("", oversizedVm.displayState.value.expression)
        assertFalse(oversizedActivity.intent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))

        val maliciousExprIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION, "sum(i,1,1e12,i)")
            putExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT, "42")
        }
        val maliciousController = Robolectric.buildActivity(MainActivity::class.java, maliciousExprIntent)
        val maliciousActivity = maliciousController.setup().get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val maliciousVm = ViewModelProvider(maliciousActivity)[CalculatorViewModel::class.java]
        assertEquals("", maliciousVm.displayState.value.expression)

        val badResultIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION, "12+8")
            putExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT, "not_a_number_".repeat(4))
        }
        val badResultController = Robolectric.buildActivity(MainActivity::class.java, badResultIntent)
        val badResultActivity = badResultController.setup().get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val badResultVm = ViewModelProvider(badResultActivity)[CalculatorViewModel::class.java]
        assertEquals("12+8", badResultVm.displayState.value.expression)
        assertEquals("20", badResultVm.displayState.value.result)

        val assistantSpoofIntent = Intent(context, MainActivity::class.java).apply {
            component = android.content.ComponentName(context.packageName, "${context.packageName}.MainActivityAssistant")
            putExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION, "99+1")
            putExtra(GlassCalcWidget.EXTRA_WIDGET_RESULT, "100")
        }
        val spoofController = Robolectric.buildActivity(MainActivity::class.java, assistantSpoofIntent)
        val spoofActivity = spoofController.setup().get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val spoofVm = ViewModelProvider(spoofActivity)[CalculatorViewModel::class.java]
        assertEquals("12+8", spoofVm.displayState.value.expression)
        assertFalse(spoofActivity.intent.hasExtra(GlassCalcWidget.EXTRA_WIDGET_EXPRESSION))
    }

    @Test
    fun frankfurterApiServiceUsesUpdatedBaseUrl() {
        assertEquals(
            "https://api.frankfurter.dev/",
            com.limonatalp4.glasscalcproject.data.remote.FrankfurterApiService.BASE_URL
        )
    }

    @Test
    fun currencyWidgetProviderInfoConfiguresPreviewLayoutAndPreviewImage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val component = ComponentName(context, com.limonatalp4.glasscalcproject.widget.CurrencyWidgetReceiver::class.java)
        val receiverInfo = pm.getReceiverInfo(
            component,
            android.content.pm.PackageManager.GET_META_DATA
        )
        val providerResId = receiverInfo.metaData?.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER) ?: 0
        assertEquals(R.xml.currency_widget_info, providerResId)

        var initialLayoutResId = 0
        var previewImageResId = 0
        var previewLayoutResId = 0
        context.resources.getXml(providerResId).use { parser ->
            var eventType = parser.eventType
            while (eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                    initialLayoutResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "initialLayout",
                        0
                    )
                    previewImageResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "previewImage",
                        0
                    )
                    previewLayoutResId = parser.getAttributeResourceValue(
                        "http://schemas.android.com/apk/res/android",
                        "previewLayout",
                        0
                    )
                    break
                }
                eventType = parser.next()
            }
        }
        assertEquals(R.layout.widget_currency_initial_layout, initialLayoutResId)
        assertEquals(R.drawable.widget_currency_preview, previewImageResId)
        assertEquals(R.layout.widget_currency_preview_layout, previewLayoutResId)

        val previewView = android.view.LayoutInflater.from(context)
            .inflate(R.layout.widget_currency_preview_layout, null)
        assertNotNull(previewView)
        val collectedTexts = mutableListOf<String>()
        fun collectTexts(v: android.view.View) {
            if (v is android.widget.TextView) {
                collectedTexts.add(v.text.toString())
            } else if (v is android.view.ViewGroup) {
                for (i in 0 until v.childCount) {
                    collectTexts(v.getChildAt(i))
                }
            }
        }
        collectTexts(previewView)
        assertTrue(collectedTexts.any { it.contains("EUR") })
        assertTrue(collectedTexts.any { it.contains("USD") })
        assertTrue(collectedTexts.contains("DEL"))
        assertTrue(collectedTexts.contains("C"))
        assertTrue(collectedTexts.contains("00"))
    }

    @OptIn(androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun currencyWidgetScales4x4FluidButtonsWithLiquidGlassContainerAcrossAllSizes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val themeStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        val highEndProfile = com.limonatalp4.glasscalcproject.performance.PerformanceManager.resolveProfile(
            hardwareTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.HIGH_END,
            isManualOverride = true,
            manualTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.HIGH_END,
            effectiveApiLevel = 35
        )

        val currencyWidget = com.limonatalp4.glasscalcproject.widget.CurrencyWidget()
        assertTrue(currencyWidget.sizeMode is androidx.glance.appwidget.SizeMode.Responsive)
        val currencyResponsive = currencyWidget.sizeMode as androidx.glance.appwidget.SizeMode.Responsive
        assertTrue(
            "CurrencyWidget responsive sizes (${currencyResponsive.sizes.size}) must stay within 10..16 (Android RemoteViews MAX_INIT_VIEW_COUNT = 16)",
            currencyResponsive.sizes.size in 10..com.limonatalp4.glasscalcproject.widget.CurrencyWidget.MAX_RESPONSIVE_SIZES
        )

        com.limonatalp4.glasscalcproject.widget.CurrencyWidget.RESPONSIVE_TARGET_SIZES.forEach { dpSize ->
            val spec = com.limonatalp4.glasscalcproject.widget.resolveScaledCurrencyWidgetSpec(dpSize)
            assertEquals(dpSize.width.value, spec.containerWidth.value, 0.01f)
            assertEquals(dpSize.height.value, spec.containerHeight.value, 0.01f)
            assertTrue(
                "Currency keypad buttons must not stretch tall for $dpSize",
                spec.buttonHeight.value <= spec.buttonWidth.value * 1.15f + 0.01f
            )

            val remoteViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
                context = context,
                size = dpSize
            ) {
                androidx.glance.GlanceTheme(colors = themeStyle.colorProviders!!) {
                    com.limonatalp4.glasscalcproject.widget.CurrencyWidgetRoot(
                        context = context,
                        sourceCurrency = "EUR",
                        targetCurrency = "USD",
                        sourceAmount = "100",
                        targetAmount = "107,59",
                        activeField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE,
                        rateInfo = "1 EUR = 1,0759 USD",
                        isOffline = false,
                        isError = false,
                        themeStyle = themeStyle,
                        performanceProfile = highEndProfile
                    )
                }
            }.remoteViews

            val density = context.resources.displayMetrics.density
            val widthPx = (dpSize.width.value * density).toInt()
            val heightPx = (dpSize.height.value * density).toInt()
            val expectedButtonW = kotlin.math.round(spec.buttonWidth.value * density).toInt()
            val expectedButtonH = kotlin.math.round(spec.buttonHeight.value * density).toInt()

            val host = android.widget.FrameLayout(context)
            val view = remoteViews.apply(context, host)
            view.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(heightPx, android.view.View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, widthPx, heightPx)

            // Collect 4 keypad rows (each row has 4 keys + 3 spacers = 7 children)
            val keypadRows = mutableListOf<List<android.view.View>>()
            fun collectKeypadRows(v: android.view.View) {
                if (v is android.widget.LinearLayout &&
                    v.orientation == android.widget.LinearLayout.HORIZONTAL &&
                    v.childCount == 7
                ) {
                    val keyViews = (0 until v.childCount)
                        .map { v.getChildAt(it) }
                        .filterIndexed { index, _ -> index % 2 == 0 }
                    keypadRows.add(keyViews)
                }
                if (v is android.view.ViewGroup) {
                    for (i in 0 until v.childCount) {
                        collectKeypadRows(v.getChildAt(i))
                    }
                }
            }
            collectKeypadRows(view)

            assertEquals("Expected 4x4 grid (4 rows) for $dpSize", 4, keypadRows.size)
            keypadRows.forEachIndexed { rowIndex, rowKeys ->
                assertEquals(4, rowKeys.size)
                rowKeys.forEachIndexed { colIndex, keyView ->
                    assertTrue(
                        "Row $rowIndex col $colIndex width (${keyView.width}) must match $expectedButtonW for $dpSize",
                        kotlin.math.abs(keyView.width - expectedButtonW) <= 2
                    )
                    assertTrue(
                        "Row $rowIndex col $colIndex height (${keyView.height}) must match $expectedButtonH for $dpSize",
                        kotlin.math.abs(keyView.height - expectedButtonH) <= 2
                    )
                    assertTrue(
                        "Row $rowIndex col $colIndex currency key must stay 1:1 circular (${keyView.width}x${keyView.height}) for $dpSize",
                        kotlin.math.abs(keyView.width - keyView.height) <= 2
                    )
                }
            }

            val bottomLabels = keypadRows.last().take(3).map { findFirstTextView(it)?.text?.toString() }
            assertEquals(listOf("0", ",", "00"), bottomLabels)
        }

        // Verify Pixel 4x2 wide split activates at 295x165 and 3x4 portrait stays proportional at 212x305
        val pixel4x2Spec = com.limonatalp4.glasscalcproject.widget.resolveScaledCurrencyWidgetSpec(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.SIZE_295X165
        )
        assertTrue("295x165 (4x2) must use horizontal split layout", pixel4x2Spec.isHorizontalSplit)

        val pixel3x4Spec = com.limonatalp4.glasscalcproject.widget.resolveScaledCurrencyWidgetSpec(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.SIZE_212X305
        )
        assertFalse("212x305 (3x4) must use vertical portrait layout", pixel3x4Spec.isHorizontalSplit)
        assertTrue(
            "3x4 portrait keypad buttons must remain balanced (height >= 0.75 * width)",
            pixel3x4Spec.buttonHeight.value >= pixel3x4Spec.buttonWidth.value * 0.75f
        )

        // Verify flex container fills full Pixel launcher cell bounds (240x320) without floating margin
        val flexSize = androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(240f), androidx.compose.ui.unit.Dp(320f))
        val flexViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
            context = context,
            size = flexSize
        ) {
            androidx.glance.GlanceTheme(colors = themeStyle.colorProviders!!) {
                com.limonatalp4.glasscalcproject.widget.CurrencyWidgetRoot(
                    context = context,
                    sourceCurrency = "EUR",
                    targetCurrency = "USD",
                    sourceAmount = "100",
                    targetAmount = "107,59",
                    activeField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE,
                    rateInfo = "1 EUR = 1,0759 USD",
                    isOffline = false,
                    isError = false,
                    themeStyle = themeStyle,
                    performanceProfile = highEndProfile
                )
            }
        }.remoteViews
        val density = context.resources.displayMetrics.density
        val cellW = (240f * density).toInt()
        val cellH = (320f * density).toInt()
        val flexView = flexViews.apply(context, android.widget.FrameLayout(context))
        flexView.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(cellW, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(cellH, android.view.View.MeasureSpec.EXACTLY)
        )
        flexView.layout(0, 0, cellW, cellH)
        assertEquals("Currency widget root must fill full launcher cell width", cellW, flexView.width)
        assertEquals("Currency widget root must fill full launcher cell height", cellH, flexView.height)
    }

    @OptIn(androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun widgetsSyncWithAppThemesWcagContrastTiefschwarzAndLowEndSimplification() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. DARK_MODE (Tiefschwarz) uses pure OLED black surfaces and omits white sheen
        val amoledStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.DARK_MODE),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        assertTrue(amoledStyle.isTiefschwarz)
        assertEquals(Color.Black, amoledStyle.containerFillColor.getColor(context))
        assertEquals(Color.Black, amoledStyle.displayFillColor.getColor(context))
        assertTrue(amoledStyle.accentKeyFillColor.getColor(context).alpha < 0.75f)

        // 2. Bright yellow & dark indigo custom accents maintain WCAG-readable text contrast
        val brightYellow = Color(0xFFFFEB3B).toArgb()
        val yellowLightStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = brightYellow),
            powerSaveOverride = false,
            systemDarkOverride = false
        )
        val eqContainer = yellowLightStyle.containerFillColor.getColor(context).copy(alpha = 1f)
        val eqBg = yellowLightStyle.equalsKeyTintColor.getColor(context).compositeOver(eqContainer).toArgb()
        val eqText = yellowLightStyle.equalsKeyTextColor.getColor(context).toArgb()
        assertTrue(
            "Equals button text must keep >= 4.5:1 WCAG contrast on custom accent",
            androidx.core.graphics.ColorUtils.calculateContrast(eqText, eqBg) >= 4.5
        )

        // 3. Simulated API < 31 with MATERIAL_YOU falls back cleanly like the app
        val api29Fallback = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(
                savedTheme = AppTheme.MATERIAL_YOU,
                simulatedApiEnabled = true,
                simulatedApiLevel = 29
            ),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        assertEquals(AppTheme.STANDARD_DARK, api29Fallback.resolvedTheme)
        assertFalse(api29Fallback.isMaterialYou)

        // 4. LOW_END profile simplifies glass (skips sheen ImageViews compared to HIGH_END)
        val darkStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        val lowEndProfile = com.limonatalp4.glasscalcproject.performance.PerformanceManager.resolveProfile(
            hardwareTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.LOW_END,
            isManualOverride = true,
            manualTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.LOW_END,
            effectiveApiLevel = 35
        )
        val highEndProfile = com.limonatalp4.glasscalcproject.performance.PerformanceManager.resolveProfile(
            hardwareTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.HIGH_END,
            isManualOverride = true,
            manualTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.HIGH_END,
            effectiveApiLevel = 35
        )

        fun countImageViews(v: android.view.View): Int {
            var count = if (v is android.widget.ImageView) 1 else 0
            if (v is android.view.ViewGroup) {
                for (i in 0 until v.childCount) count += countImageViews(v.getChildAt(i))
            }
            return count
        }

        val lowEndViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
            context = context,
            size = GlassCalcWidget.SIZE_250X300
        ) {
            androidx.glance.GlanceTheme(colors = darkStyle.colorProviders!!) {
                com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetRoot(
                    context = context,
                    expression = "12+8",
                    result = "20",
                    themeStyle = darkStyle,
                    performanceProfile = lowEndProfile
                )
            }
        }.remoteViews.apply(context, android.widget.FrameLayout(context))

        val highEndViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
            context = context,
            size = GlassCalcWidget.SIZE_250X300
        ) {
            androidx.glance.GlanceTheme(colors = darkStyle.colorProviders!!) {
                com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetRoot(
                    context = context,
                    expression = "12+8",
                    result = "20",
                    themeStyle = darkStyle,
                    performanceProfile = highEndProfile
                )
            }
        }.remoteViews.apply(context, android.widget.FrameLayout(context))

        assertTrue(
            "LOW_END widget must render fewer glass sheen layers than HIGH_END",
            countImageViews(lowEndViews) < countImageViews(highEndViews)
        )

        // 5. All ColorFilter.tint providers must be opaque (alpha == 1f) to prevent PorterDuff.SRC_ATOP white-wash,
        // and all foreground text/icon colors must meet >= 4.5:1 WCAG contrast on composited glass backgrounds.
        val auditedThemes = listOf(
            resolveWidgetThemeStyle(context, WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK), powerSaveOverride = false, systemDarkOverride = true),
            resolveWidgetThemeStyle(context, WidgetAppSettings(savedTheme = AppTheme.WHITE_MODE), powerSaveOverride = false, systemDarkOverride = false),
            resolveWidgetThemeStyle(context, WidgetAppSettings(savedTheme = AppTheme.DARK_MODE), powerSaveOverride = false, systemDarkOverride = true),
            resolveWidgetThemeStyle(context, WidgetAppSettings(savedTheme = AppTheme.MATERIAL_YOU), powerSaveOverride = false, systemDarkOverride = true),
            resolveWidgetThemeStyle(context, WidgetAppSettings(savedTheme = AppTheme.MATERIAL_YOU), powerSaveOverride = false, systemDarkOverride = false)
        )
        auditedThemes.forEach { style ->
            val opaqueTintProviders = listOf(
                style.containerTintOpaqueColor,
                style.containerBorderTintOpaqueColor,
                style.displayTintOpaqueColor,
                style.displayBorderTintOpaqueColor,
                style.activeCardTintOpaqueColor,
                style.activeCardBorderTintOpaqueColor,
                style.numberKeyTintOpaqueColor,
                style.numberKeyBorderTintOpaqueColor,
                style.accentKeyTintOpaqueColor,
                style.accentKeyBorderTintOpaqueColor,
                style.equalsKeyTintOpaqueColor,
                style.equalsKeyBorderTintOpaqueColor,
                style.activeBadgeTintOpaqueColor,
                style.inactiveBadgeTintOpaqueColor,
                style.inactiveBadgeBorderTintOpaqueColor,
                style.openAppPillTintOpaqueColor,
                style.openAppPillBorderTintOpaqueColor,
                style.openAppIconColor
            )
            opaqueTintProviders.forEach { provider ->
                assertEquals(
                    "Opaque tint color for ${style.resolvedTheme} must have alpha == 1f to avoid SRC_ATOP white-wash",
                    1f,
                    provider.getColor(context).alpha,
                    0.001f
                )
            }

            val containerOpaque = style.containerFillColor.getColor(context).copy(alpha = 1f)
            val displayBg = style.displayFillColor.getColor(context).compositeOver(containerOpaque)
            val numberBg = style.numberKeyFillColor.getColor(context).compositeOver(containerOpaque)
            val accentBg = style.accentKeyFillColor.getColor(context).compositeOver(containerOpaque)
            val equalsBg = style.equalsKeyTintColor.getColor(context).compositeOver(containerOpaque)
            val inactiveBadgeBg = style.inactiveBadgeColor.getColor(context).compositeOver(displayBg)
            val openPillBg = style.openAppPillFillColor.getColor(context).compositeOver(displayBg)

            assertTrue(
                "Number key contrast < 4.5 for ${style.resolvedTheme}",
                androidx.core.graphics.ColorUtils.calculateContrast(style.numberKeyTextColor.getColor(context).toArgb(), numberBg.toArgb()) >= 4.5
            )
            assertTrue(
                "Accent key contrast < 4.5 for ${style.resolvedTheme}",
                androidx.core.graphics.ColorUtils.calculateContrast(style.accentKeyTextColor.getColor(context).toArgb(), accentBg.toArgb()) >= 4.5
            )
            assertTrue(
                "Equals key contrast < 4.5 for ${style.resolvedTheme}",
                androidx.core.graphics.ColorUtils.calculateContrast(style.equalsKeyTextColor.getColor(context).toArgb(), equalsBg.toArgb()) >= 4.5
            )
            assertTrue(
                "Inactive badge contrast on pill bg < 4.5 for ${style.resolvedTheme}",
                androidx.core.graphics.ColorUtils.calculateContrast(style.inactiveBadgeTextColor.getColor(context).toArgb(), inactiveBadgeBg.toArgb()) >= 4.5
            )
            assertTrue(
                "Inactive badge contrast < 4.5 for ${style.resolvedTheme}",
                androidx.core.graphics.ColorUtils.calculateContrast(style.inactiveBadgeTextColor.getColor(context).toArgb(), numberBg.toArgb()) >= 4.5
            )
            assertTrue(
                "Open-App icon contrast < 4.5 for ${style.resolvedTheme}",
                androidx.core.graphics.ColorUtils.calculateContrast(style.openAppIconColor.getColor(context).toArgb(), openPillBg.toArgb()) >= 4.5
            )
        }
    }

    @Test
    fun currencyWidgetRespectsPerformanceProfilesForThrottlingAndSurfaceComplexity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val darkTheme = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK),
            powerSaveOverride = false,
            systemDarkOverride = true
        )
        val lowEndProfile = com.limonatalp4.glasscalcproject.performance.PerformanceManager.resolveProfile(
            hardwareTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.LOW_END,
            isManualOverride = true,
            manualTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.LOW_END,
            effectiveApiLevel = 35
        )
        val highEndProfile = com.limonatalp4.glasscalcproject.performance.PerformanceManager.resolveProfile(
            hardwareTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.HIGH_END,
            isManualOverride = true,
            manualTier = com.limonatalp4.glasscalcproject.data.model.PerformanceTier.HIGH_END,
            effectiveApiLevel = 35
        )

        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(lowEndProfile))
        assertFalse(com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.shouldSimplifyGlass(highEndProfile))
        assertEquals(
            R.drawable.widget_currency_glass_bg_low_end_dark,
            com.limonatalp4.glasscalcproject.widget.resolveCurrencyContainerBackgroundResId(darkTheme, lowEndProfile)
        )
        assertEquals(
            R.drawable.widget_currency_glass_bg_dark,
            com.limonatalp4.glasscalcproject.widget.resolveCurrencyContainerBackgroundResId(darkTheme, highEndProfile)
        )

        assertEquals(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.LOW_END_PASSIVE_UPDATE_COOLDOWN_MS,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.minPassiveUpdateCooldownMs(lowEndProfile)
        )
        assertEquals(
            12,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.minBackgroundSyncHours(lowEndProfile, 1)
        )
        assertEquals(
            1,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.minBackgroundSyncHours(highEndProfile, 1)
        )

        com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.resetCooldownForTest()
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipPassiveUpdate(lowEndProfile, nowMs = 1_000_000L, force = false)
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipPassiveUpdate(lowEndProfile, nowMs = 1_010_000L, force = false)
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipPassiveUpdate(lowEndProfile, nowMs = 1_010_000L, force = true)
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipPassiveUpdate(lowEndProfile, nowMs = 1_080_000L, force = false)
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipPassiveUpdate(highEndProfile, nowMs = 1_080_005L, force = false)
        )

        assertEquals("0", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.applyKeypadToken("0", "00"))
        assertEquals("100", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.applyKeypadToken("1", "00"))

        assertEquals(
            R.drawable.widget_currency_glass_bg_low_end_dark,
            com.limonatalp4.glasscalcproject.widget.resolveGlassContainerBackgroundResId(darkTheme, lowEndProfile)
        )
        assertEquals(
            R.drawable.widget_glass_bg_dark,
            com.limonatalp4.glasscalcproject.widget.resolveGlassContainerBackgroundResId(darkTheme, highEndProfile)
        )
        com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.resetCooldownForTest()
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipQuickCalcPassiveUpdate(lowEndProfile, nowMs = 2_000_000L, force = false)
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipQuickCalcPassiveUpdate(lowEndProfile, nowMs = 2_010_000L, force = false)
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
                .shouldSkipQuickCalcPassiveUpdate(lowEndProfile, nowMs = 2_010_000L, force = true)
        )
    }

    @Test
    fun currencyWidgetConfigActivityIsRegisteredAndConfiguredInProviderInfo() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val configComponent = ComponentName(
            context,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetConfigActivity::class.java
        )
        val activityInfo = pm.getActivityInfo(configComponent, 0)
        assertTrue("CurrencyWidgetConfigActivity must be exported for launcher configuration", activityInfo.exported)

        val resolved = pm.queryIntentActivities(
            Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setPackage(context.packageName),
            0
        )
        assertTrue(
            "CurrencyWidgetConfigActivity must handle ACTION_APPWIDGET_CONFIGURE",
            resolved.any {
                it.activityInfo.name == com.limonatalp4.glasscalcproject.widget.CurrencyWidgetConfigActivity::class.java.name
            }
        )

        var configureClass = ""
        context.resources.getXml(R.xml.currency_widget_info).use { parser ->
            var eventType = parser.eventType
            while (eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                    configureClass = parser.getAttributeValue(
                        "http://schemas.android.com/apk/res/android",
                        "configure"
                    ).orEmpty()
                    break
                }
                eventType = parser.next()
            }
        }
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetConfigActivity::class.java.name,
            configureClass
        )

        // Missing appWidgetId must finish safely with RESULT_CANCELED
        val invalidController = Robolectric.buildActivity(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetConfigActivity::class.java,
            Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
        )
        val invalidActivity = invalidController.setup().get()
        assertTrue(invalidActivity.isFinishing)
        assertEquals(android.app.Activity.RESULT_CANCELED, Shadows.shadowOf(invalidActivity).resultCode)

        // Valid appWidgetId stays open with initial RESULT_CANCELED until confirmed
        val validIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 42)
        }
        val validController = Robolectric.buildActivity(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetConfigActivity::class.java,
            validIntent
        )
        val validActivity = validController.setup().get()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(validActivity.isFinishing)
        assertEquals(android.app.Activity.RESULT_CANCELED, Shadows.shadowOf(validActivity).resultCode)
    }

    @OptIn(androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun currencyWidgetAndConfigActivitySupportAllTenLocalesWithEnglishFallback() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val supportedLocales = listOf("de", "en", "es", "fr", "hi", "ja", "ku", "pt", "ru", "tlh", "zh")
        assertEquals(CalculatorViewModel.SUPPORTED_LANGUAGE_TAGS, supportedLocales.toSet())

        val deContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, "de")
        val enContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, "en")
        val deConfigTitle = deContext.getString(R.string.widget_currency_config_title)
        val deConvert = deContext.getString(R.string.widget_currency_convert)
        val enConfigTitle = enContext.getString(R.string.widget_currency_config_title)
        val enConvert = enContext.getString(R.string.widget_currency_convert)

        val requiredPlainStrings = listOf(
            R.string.widget_open_app_desc,
            R.string.widget_currency_name,
            R.string.widget_currency_desc,
            R.string.widget_currency_convert,
            R.string.widget_currency_swap,
            R.string.widget_currency_tap_select,
            R.string.widget_currency_error,
            R.string.widget_currency_loading,
            R.string.widget_currency_del,
            R.string.widget_currency_clear,
            R.string.widget_currency_config_title,
            R.string.widget_currency_config_subtitle,
            R.string.widget_currency_config_base,
            R.string.widget_currency_config_target,
            R.string.widget_currency_config_preview,
            R.string.widget_currency_config_save,
            R.string.widget_currency_config_cancel,
            R.string.widget_currency_config_hint
        )

        val themeStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK),
            powerSaveOverride = false,
            systemDarkOverride = true
        )

        supportedLocales.forEach { tag ->
            val localizedContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, tag)
            requiredPlainStrings.forEach { resId ->
                val value = com.limonatalp4.glasscalcproject.widget.resolveWidgetString(localizedContext, resId)
                assertTrue("String $resId must be non-blank for locale $tag", value.isNotBlank())
            }

            val cycleText = com.limonatalp4.glasscalcproject.widget.resolveWidgetString(
                localizedContext,
                R.string.widget_currency_cycle_currency,
                "EUR"
            )
            assertTrue("Cycle text must include EUR for locale $tag", cycleText.contains("EUR"))

            val offlineText = com.limonatalp4.glasscalcproject.widget.resolveWidgetString(
                localizedContext,
                R.string.widget_currency_offline,
                "2026-12-16"
            )
            assertTrue("Offline text must include date for locale $tag", offlineText.contains("2026-12-16"))

            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.SUPPORTED_CURRENCIES.forEach { code ->
                val labelRes = requireNotNull(com.limonatalp4.glasscalcproject.widget.currencyLabelResId(code)) {
                    "Missing label resource for currency $code"
                }
                val currencyName = com.limonatalp4.glasscalcproject.widget.resolveWidgetString(localizedContext, labelRes)
                assertTrue("Currency $code name must be non-blank for locale $tag", currencyName.isNotBlank())
            }

            if (tag != "de") {
                assertFalse(
                    "Locale $tag must not fall back to German config title",
                    localizedContext.getString(R.string.widget_currency_config_title) == deConfigTitle
                )
                assertFalse(
                    "Locale $tag must not fall back to German convert label",
                    localizedContext.getString(R.string.widget_currency_convert) == deConvert
                )
            }

            // Verify Glance composition succeeds for every single locale
            val remoteViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
                context = localizedContext,
                size = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.SIZE_212X330
            ) {
                androidx.glance.GlanceTheme(colors = themeStyle.colorProviders!!) {
                    com.limonatalp4.glasscalcproject.widget.CurrencyWidgetRoot(
                        context = localizedContext,
                        sourceCurrency = "EUR",
                        targetCurrency = "USD",
                        sourceAmount = "100",
                        targetAmount = "107,59",
                        activeField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE,
                        rateInfo = "1 EUR = 1,0759 USD",
                        isOffline = false,
                        isError = false,
                        themeStyle = themeStyle
                    )
                }
            }.remoteViews
            assertNotNull("RemoteViews must compose cleanly for locale $tag", remoteViews.apply(localizedContext, android.widget.FrameLayout(localizedContext)))
        }

        // Unsupported locale falls back to English (never German)
        val unsupportedContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, "it")
        assertEquals(enConfigTitle, unsupportedContext.getString(R.string.widget_currency_config_title))
        assertEquals(enConvert, unsupportedContext.getString(R.string.widget_currency_convert))
    }

    @Test
    fun widgetToggleSignRecoversCleanlyFromErrorWithoutLeakingErrorText() {
        val nextExpr = WidgetExpressionHelper.toggleSign(
            currentExpr = "5÷0",
            currentResult = "Division durch Null",
            justCalculated = false,
            hasError = true
        )
        assertEquals("−", nextExpr)

        val resolvedFromError = WidgetToggleSignAction.resolveNextResultAfterToggleSign(
            nextExpr = nextExpr,
            preview = WidgetExpressionHelper.evaluatePreviewOrNull(nextExpr),
            hasError = true,
            currentResult = "Division durch Null"
        )
        assertEquals("0", resolvedFromError)

        val resolvedEmpty = WidgetToggleSignAction.resolveNextResultAfterToggleSign(
            nextExpr = "",
            preview = null,
            hasError = true,
            currentResult = "Division durch Null"
        )
        assertEquals("0", resolvedEmpty)

        val resolvedNormal = WidgetToggleSignAction.resolveNextResultAfterToggleSign(
            nextExpr = "−8",
            preview = "−8",
            hasError = false,
            currentResult = "8"
        )
        assertEquals("−8", resolvedNormal)

        val resolvedIncomplete = WidgetToggleSignAction.resolveNextResultAfterToggleSign(
            nextExpr = "10+",
            preview = null,
            hasError = false,
            currentResult = "15"
        )
        assertEquals("0", resolvedIncomplete)
    }

    @Test
    fun currencyWidgetClearsStaleOfflineErrorFlagsAndRefreshesStaleHighEndCache() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localizedContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, "de")

        val stalePrefs = androidx.datastore.preferences.core.preferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT to "105",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_ACTIVE_FIELD to
                com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_ERROR to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT to 1_000L
        )
        val newerRates = com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates(
            base = "EUR",
            date = "2026-12-23",
            rates = mapOf("EUR" to 1.0, "USD" to 1.15),
            fetchedAtMillis = 2_000L
        )

        val resolvedSourceActive = com.limonatalp4.glasscalcproject.widget.resolveCurrencyDisplayState(
            localizedContext = localizedContext,
            widgetPrefs = stalePrefs,
            cachedRates = newerRates
        )
        assertFalse(resolvedSourceActive.isOffline)
        assertFalse(resolvedSourceActive.isError)
        assertEquals("100", resolvedSourceActive.sourceAmount)
        assertEquals("115", resolvedSourceActive.targetAmount)
        assertEquals("1 EUR = 1,15 USD", resolvedSourceActive.rateInfo)

        val targetActivePrefs = androidx.datastore.preferences.core.preferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "50",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT to "115",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_ACTIVE_FIELD to
                com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT to 1_000L
        )
        val resolvedTargetActive = com.limonatalp4.glasscalcproject.widget.resolveCurrencyDisplayState(
            localizedContext = localizedContext,
            widgetPrefs = targetActivePrefs,
            cachedRates = newerRates
        )
        assertEquals("100", resolvedTargetActive.sourceAmount)
        assertEquals("115", resolvedTargetActive.targetAmount)

        // HIGH_END freshness window is 30 min (< CurrencyRepository CACHE_TTL_MS = 60 min):
        // 45-minute-old rates must trigger forceRefresh = true instead of reusing stale cache.
        val nowMs = 100_000_000L
        val fortyFiveMinOld = newerRates.copy(fetchedAtMillis = nowMs - (45L * 60L * 1000L))
        val tenMinOld = newerRates.copy(fetchedAtMillis = nowMs - (10L * 60L * 1000L))
        val highEndWindowMs = com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy.HIGH_END_CACHE_FRESH_MS

        val staleDecision = com.limonatalp4.glasscalcproject.widget.resolveConvertCacheDecision(
            cachedRates = fortyFiveMinOld,
            hadError = false,
            nowMs = nowMs,
            cacheFreshWindowMs = highEndWindowMs
        )
        assertTrue(staleDecision.forceRefresh)
        assertNull(staleDecision.freshCachedRates)

        val freshDecision = com.limonatalp4.glasscalcproject.widget.resolveConvertCacheDecision(
            cachedRates = tenMinOld,
            hadError = false,
            nowMs = nowMs,
            cacheFreshWindowMs = highEndWindowMs
        )
        assertFalse(freshDecision.forceRefresh)
        assertNotNull(freshDecision.freshCachedRates)
    }

    @Test
    fun currencyWidgetPreservesOfflineStateUntilNewerRatesAndSerializesActions() = runBlocking {
        val sameTimestampRates = com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates(
            base = "EUR",
            date = "2026-12-23",
            rates = mapOf("EUR" to 1.0, "USD" to 1.15),
            fetchedAtMillis = 1_000L
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.widget.resolveEffectiveWidgetOfflineState(
                wasOffline = true,
                storedRatesFetchedAt = 1_000L,
                cachedRates = sameTimestampRates
            )
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.resolveEffectiveWidgetOfflineState(
                wasOffline = true,
                storedRatesFetchedAt = 1_000L,
                cachedRates = sameTimestampRates.copy(fetchedAtMillis = 2_000L)
            )
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.widget.resolveEffectiveWidgetOfflineState(
                wasOffline = false,
                storedRatesFetchedAt = 1_000L,
                cachedRates = sameTimestampRates
            )
        )

        val trace = mutableListOf<String>()
        coroutineScope {
            val jobs = (1..4).map { index ->
                launch(kotlinx.coroutines.Dispatchers.Default) {
                    GlassCalcWidget.withSerializedWidgetAction {
                        trace.add("start-$index")
                        kotlinx.coroutines.delay(5L)
                        trace.add("end-$index")
                    }
                }
            }
            jobs.forEach { it.join() }
        }
        assertEquals(8, trace.size)
        for (i in trace.indices step 2) {
            val startId = trace[i].removePrefix("start-")
            val endId = trace[i + 1].removePrefix("end-")
            assertEquals("Serialized widget actions must never interleave", startId, endId)
        }
    }

    @Test
    fun widgetActionStatePreservesInitialSavedStateAndSelectFieldTransfersConvertedAmount() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = GlassCalcPreferences(context)
        preferences.saveCalculationState("12+8", "20")

        val uninitializedPrefs = androidx.datastore.preferences.core.emptyPreferences()
        val resolved = com.limonatalp4.glasscalcproject.widget.resolveWidgetActionState(
            context = context,
            snapshot = uninitializedPrefs
        )
        assertEquals("12+8", resolved.expression)
        assertEquals("20", resolved.result)

        val rates = com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates(
            base = "EUR",
            date = "2026-12-24",
            rates = mapOf("EUR" to 1.0, "USD" to 1.25),
            fetchedAtMillis = 5_000L
        )
        val currencyPrefs = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_ACTIVE_FIELD to
                com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE
        )
        com.limonatalp4.glasscalcproject.widget.applySelectCurrencyFieldState(
            mutablePrefs = currencyPrefs,
            selectedField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            cachedRates = rates
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            currencyPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_ACTIVE_FIELD]
        )
        assertEquals(
            "125",
            currencyPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT]
        )

        // Multiple toggles without edits do not drift values
        com.limonatalp4.glasscalcproject.widget.applySelectCurrencyFieldState(
            mutablePrefs = currencyPrefs,
            selectedField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE,
            cachedRates = rates
        )
        assertEquals("100", currencyPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT])
        assertEquals("125", currencyPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT])

        // Keypad token with scientific notation resets properly
        assertEquals("5", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.applyKeypadToken("5E-7", "5"))
        assertEquals("0", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.applyKeypadToken("5E-7", "DEL"))
        assertEquals("0,", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.applyKeypadToken("5E-7", ","))

        val blankRatePrefs = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO to "   ",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_ERROR to false
        )
        val blankRateDisplay = com.limonatalp4.glasscalcproject.widget.resolveCurrencyDisplayState(
            localizedContext = context,
            widgetPrefs = blankRatePrefs,
            cachedRates = null
        )
        assertFalse(blankRateDisplay.isError)
        assertEquals(
            context.getString(R.string.widget_currency_name),
            blankRateDisplay.rateInfo
        )
    }

    @Test
    fun widgetToggleSignWrapsAndUnwrapsCompoundExpressions() {
        val wrapped = WidgetExpressionHelper.toggleSign(
            currentExpr = "5+3",
            currentResult = "8",
            justCalculated = false,
            hasError = false
        )
        assertEquals("−(5+3)", wrapped)

        val unwrapped = WidgetExpressionHelper.toggleSign(
            currentExpr = wrapped,
            currentResult = "-8",
            justCalculated = false,
            hasError = false
        )
        assertEquals("5+3", unwrapped)

        val singleNeg = WidgetExpressionHelper.toggleSign(
            currentExpr = "42",
            currentResult = "42",
            justCalculated = false,
            hasError = false
        )
        assertEquals("−42", singleNeg)

        val singlePos = WidgetExpressionHelper.toggleSign(
            currentExpr = singleNeg,
            currentResult = "-42",
            justCalculated = false,
            hasError = false
        )
        assertEquals("42", singlePos)

        // Wrapped groups created by widget ± must remain widget-compatible
        assertTrue(WidgetSyncHelper.isWidgetCompatible(wrapped))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("−(5+3)+1"))
        assertTrue(WidgetSyncHelper.isWidgetCompatible("−(−(5+3)+1)"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("−(sin(30))"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("−(2+3)4"))
        assertFalse(WidgetSyncHelper.isWidgetCompatible("(2+3)*4"))
        val deeplyNested = "−(".repeat(40) + "1+1" + ")".repeat(40)
        assertFalse(WidgetSyncHelper.isWidgetCompatible(deeplyNested))

        // Non-operator input stays inside the wrapper; binary operators apply outside it
        assertEquals(
            "−(5+32)",
            WidgetExpressionHelper.appendToken(wrapped, "-8", justCalculated = false, hasError = false, key = "2")
        )
        assertEquals(
            "−(5+3)+",
            WidgetExpressionHelper.appendToken(wrapped, "-8", justCalculated = false, hasError = false, key = "+")
        )

        // Backspace keeps parentheses balanced at every step
        assertEquals("−(5+)", WidgetExpressionHelper.backspace("−(5+3)"))
        assertEquals("−5", WidgetExpressionHelper.backspace("−(5+)"))
        assertEquals("−", WidgetExpressionHelper.backspace("−5"))
        assertEquals("", WidgetExpressionHelper.backspace("−"))
        assertEquals("−(5+3)", WidgetExpressionHelper.backspace("−(5+3)+"))
    }

    @Test
    fun widgetLaunchExpressionValidationMatchesWidgetSyncHelper() {
        assertEquals("−(5+3)", MainActivity.validateWidgetLaunchExpression("−(5+3)"))
        assertEquals("−(5+3)+1", MainActivity.validateWidgetLaunchExpression("  −(5+3)+1  "))
        assertEquals("−(−(5+3)+1)", MainActivity.validateWidgetLaunchExpression("−(−(5+3)+1)"))
        assertEquals("1,23E-8", MainActivity.validateWidgetLaunchExpression("1,23E-8"))
        assertEquals("12+3×4", MainActivity.validateWidgetLaunchExpression("12+3×4"))

        assertNull(MainActivity.validateWidgetLaunchExpression(null))
        assertNull(MainActivity.validateWidgetLaunchExpression(""))
        assertNull(MainActivity.validateWidgetLaunchExpression("   "))
        assertNull(MainActivity.validateWidgetLaunchExpression("sin(30)"))
        assertNull(MainActivity.validateWidgetLaunchExpression("(2+3)*4"))
        assertNull(MainActivity.validateWidgetLaunchExpression("−(2+3)4"))
        assertNull(MainActivity.validateWidgetLaunchExpression("1".repeat(65)))
        assertNull(MainActivity.validateWidgetLaunchExpression("1\n2"))
    }

    @Test
    fun applyCurrencyConversionPreservesSourceWhenTargetUnset() {
        val rates = mapOf("EUR" to 1.0, "USD" to 1.25)

        val unsetTargetPrefs = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100"
        )
        com.limonatalp4.glasscalcproject.widget.applyCurrencyConversionToWidgetPrefs(
            prefs = unsetTargetPrefs,
            activeField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            sourceAmount = "100",
            rawTargetAmount = null,
            sourceCurrency = "EUR",
            targetCurrency = "USD",
            rates = rates
        )
        assertEquals(
            "100",
            unsetTargetPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT]
        )
        assertEquals(
            "125",
            unsetTargetPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT]
        )

        val dashTargetPrefs = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT to "—"
        )
        com.limonatalp4.glasscalcproject.widget.applyCurrencyConversionToWidgetPrefs(
            prefs = dashTargetPrefs,
            activeField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            sourceAmount = "100",
            rawTargetAmount = "—",
            sourceCurrency = "EUR",
            targetCurrency = "USD",
            rates = rates
        )
        assertEquals(
            "100",
            dashTargetPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT]
        )
        assertEquals(
            "125",
            dashTargetPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT]
        )

        val explicitTargetPrefs = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT to "250"
        )
        com.limonatalp4.glasscalcproject.widget.applyCurrencyConversionToWidgetPrefs(
            prefs = explicitTargetPrefs,
            activeField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            sourceAmount = "100",
            rawTargetAmount = "250",
            sourceCurrency = "EUR",
            targetCurrency = "USD",
            rates = rates
        )
        assertEquals(
            "200",
            explicitTargetPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT]
        )
    }

    @Test
    fun applyCancelledConversionFallbackClearsLoadingAndRestoresRateInfo() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val loadingPrefsWithoutCache = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_LOADING to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO to "Wird geladen…"
        )
        val clearedWithoutCache = com.limonatalp4.glasscalcproject.widget.applyCancelledConversionFallback(
            prefs = loadingPrefsWithoutCache,
            localizedContext = context,
            cachedRates = null
        )
        assertFalse(clearedWithoutCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_LOADING] ?: true)
        assertFalse(clearedWithoutCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_ERROR] ?: true)
        assertEquals("", clearedWithoutCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO])

        val cachedRates = com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates(
            base = "EUR",
            date = "2026-12-24",
            rates = mapOf("EUR" to 1.0, "USD" to 1.25),
            fetchedAtMillis = 10_000L
        )
        val loadingPrefsWithCache = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_LOADING to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT to 10_000L,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO to "Wird geladen…"
        )
        val restoredWithCache = com.limonatalp4.glasscalcproject.widget.applyCancelledConversionFallback(
            prefs = loadingPrefsWithCache,
            localizedContext = context,
            cachedRates = cachedRates
        )
        assertFalse(restoredWithCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_LOADING] ?: true)
        assertTrue(restoredWithCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE] ?: false)
        assertEquals(
            10_000L,
            restoredWithCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT]
        )
        assertTrue(
            (restoredWithCache[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO] ?: "")
                .contains("2026-12-24")
        )

        val loadingPrefsMissingPair = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "JPY",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_LOADING to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT to 10_000L,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO to "Wird geladen…"
        )
        val restoredMissingPair = com.limonatalp4.glasscalcproject.widget.applyCancelledConversionFallback(
            prefs = loadingPrefsMissingPair,
            localizedContext = context,
            cachedRates = cachedRates
        )
        assertFalse(restoredMissingPair[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_LOADING] ?: true)
        assertFalse(restoredMissingPair[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE] ?: true)
        assertEquals(
            0L,
            restoredMissingPair[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT]
        )
        assertEquals(
            context.getString(R.string.widget_currency_name),
            restoredMissingPair[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO]
        )
    }

    @Test
    fun syncWidgetActionTrimsExpressionAndResetsWhitespaceOnlyState() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        prefs.saveCalculationState("12+3", "15")

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = "   ",
            result = "99",
            hasError = false,
            justCalculated = false,
            recordToHistory = false
        )
        assertEquals("" to "0", prefs.savedStateFlow.first())

        WidgetSyncHelper.syncWidgetAction(
            context = context,
            expression = " 2+3 ",
            result = " 5 ",
            hasError = false,
            justCalculated = true,
            recordToHistory = false
        )
        assertEquals("2+3" to "5", prefs.savedStateFlow.first())
    }

    @Test
    fun scientificNotationRejectsTrailingDecimalCommaButAllowsCommaAfterNewOperator() {
        assertEquals(
            "1,5E10",
            WidgetExpressionHelper.appendToken("1,5E10", "1,5E10", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1E10",
            WidgetExpressionHelper.appendToken("1E10", "1E10", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E-8",
            WidgetExpressionHelper.appendToken("1,5E-8", "1,5E-8", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E−8",
            WidgetExpressionHelper.appendToken("1,5E−8", "1,5E−8", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E+8",
            WidgetExpressionHelper.appendToken("1,5E+8", "1,5E+8", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E",
            WidgetExpressionHelper.appendToken("1,5E", "0", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E−",
            WidgetExpressionHelper.appendToken("1,5E−", "0", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E10+2,",
            WidgetExpressionHelper.appendToken("1,5E10+2", "0", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E-8+2,",
            WidgetExpressionHelper.appendToken("1,5E-8+2", "0", justCalculated = false, hasError = false, key = ",")
        )
        assertEquals(
            "1,5E10+0,",
            WidgetExpressionHelper.appendToken("1,5E10+", "0", justCalculated = false, hasError = false, key = ",")
        )
    }

    @Test
    fun currencyWidgetClearsStaleOfflineErrorAndTargetAmountWhenCachedRatesCleared() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localizedContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, "de")

        val stalePrefsAfterAppReset = androidx.datastore.preferences.core.preferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT to "115",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_ERROR to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO to "1 EUR = 1,15 USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT to 5_000L
        )
        val resolved = com.limonatalp4.glasscalcproject.widget.resolveCurrencyDisplayState(
            localizedContext = localizedContext,
            widgetPrefs = stalePrefsAfterAppReset,
            cachedRates = null
        )
        assertFalse(resolved.isOffline)
        assertFalse(resolved.isError)
        assertEquals("100", resolved.sourceAmount)
        assertEquals("—", resolved.targetAmount)
        assertEquals(localizedContext.getString(R.string.widget_currency_name), resolved.rateInfo)

        com.limonatalp4.glasscalcproject.widget.CurrencyWidget.resetAllWidgets(context)
    }

    @Test
    fun currencyWidgetPreservesActiveTargetAmountWhenCachedRatesCleared() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localizedContext = com.limonatalp4.glasscalcproject.widget.createLocalizedWidgetContext(context, "de")

        val stalePrefsWithActiveTarget = androidx.datastore.preferences.core.preferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "100",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT to "115",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_ACTIVE_FIELD to
                com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_OFFLINE to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_IS_ERROR to true,
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATE_INFO to "1 EUR = 1,15 USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_RATES_FETCHED_AT to 5_000L
        )
        val resolved = com.limonatalp4.glasscalcproject.widget.resolveCurrencyDisplayState(
            localizedContext = localizedContext,
            widgetPrefs = stalePrefsWithActiveTarget,
            cachedRates = null
        )
        assertFalse(resolved.isOffline)
        assertFalse(resolved.isError)
        assertEquals("—", resolved.sourceAmount)
        assertEquals("115", resolved.targetAmount)
        assertEquals(localizedContext.getString(R.string.widget_currency_name), resolved.rateInfo)
    }

    @Test
    fun widgetSyncHelperSerializesConcurrentAppAndWidgetSyncs() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        prefs.saveCalculationState("", "0")

        coroutineScope {
            val jobs = (1..10).map { i ->
                launch(com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers.io) {
                    if (i % 2 == 0) {
                        WidgetSyncHelper.syncAppToWidget(
                            context = context,
                            expression = "$i+1",
                            result = "${i + 1}",
                            hasError = false,
                            justCalculated = true
                        )
                    } else {
                        WidgetSyncHelper.syncWidgetAction(
                            context = context,
                            expression = "$i+2",
                            result = "${i + 2}",
                            hasError = false,
                            justCalculated = false,
                            recordToHistory = false
                        )
                    }
                }
            }
            jobs.forEach { it.join() }
        }

        val (expr, res) = prefs.savedStateFlow.first()
        assertTrue("Expected consistent saved expression, got '$expr' -> '$res'", expr.isNotBlank() && res.isNotBlank())
    }

    @Test
    fun widgetScientificNotationExponentPreservedOnChainAndToggleSign() {
        val positive = "1,5E-10"
        val negative = "-1,5E-10"

        assertEquals(
            "1,5E-10+",
            com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper.appendToken(
                currentExpr = "",
                currentResult = positive,
                justCalculated = true,
                hasError = false,
                key = "+"
            )
        )
        assertEquals(
            "−1,5E-10+",
            com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper.appendToken(
                currentExpr = "",
                currentResult = negative,
                justCalculated = true,
                hasError = false,
                key = "+"
            )
        )
        assertEquals(
            "−1,5E-10",
            com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper.toggleSign(
                currentExpr = "",
                currentResult = positive,
                justCalculated = true,
                hasError = false
            )
        )
        assertEquals(
            "1,5E-10",
            com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper.toggleSign(
                currentExpr = "",
                currentResult = negative,
                justCalculated = true,
                hasError = false
            )
        )
    }

    @Test
    fun widgetWrappedNegativeInnerPreservesParenthesesOnAppendAndBackspace() {
        assertEquals(
            "−(−53)",
            WidgetExpressionHelper.appendToken(
                currentExpr = "−(−5)",
                currentResult = "5",
                justCalculated = false,
                hasError = false,
                key = "3"
            )
        )
        assertEquals(
            "−(−5%)",
            WidgetExpressionHelper.appendToken(
                currentExpr = "−(−5)",
                currentResult = "5",
                justCalculated = false,
                hasError = false,
                key = "%"
            )
        )
        assertEquals(
            "−(−)",
            WidgetExpressionHelper.backspace("−(−5)")
        )
        assertEquals(
            "−",
            WidgetExpressionHelper.backspace("−(−)")
        )
        assertEquals(
            "−(-53)",
            WidgetExpressionHelper.appendToken(
                currentExpr = "−(-5)",
                currentResult = "5",
                justCalculated = false,
                hasError = false,
                key = "3"
            )
        )
        assertEquals(
            "−(-)",
            WidgetExpressionHelper.backspace("−(-5)")
        )
    }

    @Test
    fun currencyWidgetFormatAmountPreservesTinyPositiveValues() {
        assertEquals(
            "0",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(0.0, "EUR")
        )
        assertEquals(
            "0,00001",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(0.00001, "EUR")
        )
        assertEquals(
            "0,0005",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(0.0005, "EUR")
        )
        assertEquals(
            "5E-7",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(0.0000005, "EUR")
        )
        assertEquals(
            "1,25",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(1.25, "USD")
        )
        assertEquals(
            "—",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(-1.0, "USD")
        )
        assertEquals(
            "—",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(Double.NaN, "USD")
        )
    }

    @Test
    fun resolveOpaqueFallbackBackgroundReplacesNullAndTranslucentDrawables() {
        val nullDark = resolveOpaqueFallbackBackground(null, isNightMode = true)
            as android.graphics.drawable.ColorDrawable
        assertEquals(android.graphics.Color.BLACK, nullDark.color)

        val nullLight = resolveOpaqueFallbackBackground(null, isNightMode = false)
            as android.graphics.drawable.ColorDrawable
        assertEquals(android.graphics.Color.WHITE, nullLight.color)

        val transparentDark = resolveOpaqueFallbackBackground(
            android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT),
            isNightMode = true
        ) as android.graphics.drawable.ColorDrawable
        assertEquals(android.graphics.Color.BLACK, transparentDark.color)

        val translucentLight = resolveOpaqueFallbackBackground(
            android.graphics.drawable.ColorDrawable(android.graphics.Color.argb(128, 10, 20, 30)),
            isNightMode = false
        ) as android.graphics.drawable.ColorDrawable
        assertEquals(android.graphics.Color.WHITE, translucentLight.color)

        val opaqueCustom = android.graphics.drawable.ColorDrawable(android.graphics.Color.rgb(18, 24, 32))
        assertEquals(opaqueCustom, resolveOpaqueFallbackBackground(opaqueCustom, isNightMode = true))
    }

    @Test
    fun currencyWidgetSerializesActionsAndInvalidatesStaleConvertTokens() = runBlocking {
        com.limonatalp4.glasscalcproject.widget.CurrencyWidget.resetConvertRequestTokenForTest()
        val firstToken = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.nextConvertRequestToken()
        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(firstToken))

        val secondToken = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.nextConvertRequestToken()
        assertFalse(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(firstToken))
        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(secondToken))

        val activeCount = java.util.concurrent.atomic.AtomicInteger(0)
        val maxConcurrent = java.util.concurrent.atomic.AtomicInteger(0)
        val completedCount = java.util.concurrent.atomic.AtomicInteger(0)
        coroutineScope {
            repeat(8) {
                launch(kotlinx.coroutines.Dispatchers.Default) {
                    com.limonatalp4.glasscalcproject.widget.CurrencyWidget.withSerializedWidgetAction {
                        val current = activeCount.incrementAndGet()
                        maxConcurrent.updateAndGet { prev -> maxOf(prev, current) }
                        kotlinx.coroutines.delay(5L)
                        activeCount.decrementAndGet()
                        completedCount.incrementAndGet()
                    }
                }
            }
        }
        assertEquals(1, maxConcurrent.get())
        assertEquals(8, completedCount.get())
    }

    @Test
    fun currencyWidgetIsolatesConvertTokensPerWidget() {
        com.limonatalp4.glasscalcproject.widget.CurrencyWidget.resetConvertRequestTokenForTest()
        val widgetA = "widget_a"
        val widgetB = "widget_b"

        val tokenA1 = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.nextConvertRequestToken(widgetA)
        val tokenB1 = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.nextConvertRequestToken(widgetB)

        // Starting a request on Widget B must NOT invalidate Widget A's active request token.
        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(widgetA, tokenA1))
        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(widgetB, tokenB1))

        // Starting a newer request on Widget A invalidates only Widget A's previous token.
        val tokenA2 = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.nextConvertRequestToken(widgetA)
        assertFalse(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(widgetA, tokenA1))
        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(widgetA, tokenA2))
        assertTrue(com.limonatalp4.glasscalcproject.widget.CurrencyWidget.isLatestConvertRequestToken(widgetB, tokenB1))
    }

    @Test
    fun widgetPercentAppliesOutsideWrappedCompoundNegativeGroup() {
        val withPercent = WidgetExpressionHelper.appendToken(
            currentExpr = "−(5+3)",
            currentResult = "-8",
            justCalculated = false,
            hasError = false,
            key = "%"
        )
        assertEquals("−(5+3)%", withPercent)
        assertTrue(WidgetSyncHelper.isWidgetCompatible(withPercent))
        assertEquals("-0,08", WidgetExpressionHelper.evaluatePreviewOrNull(withPercent))
    }

    @Test
    fun widgetToggleSignOnNegatedGroupWithTailStaysWidgetCompatible() {
        val doubled = WidgetExpressionHelper.toggleSign(
            currentExpr = "−(5+3)×2",
            currentResult = "-16",
            justCalculated = false,
            hasError = false
        )
        assertEquals("−(−(5+3)×2)", doubled)
        assertTrue(WidgetSyncHelper.isWidgetCompatible(doubled))
        assertEquals("16", WidgetExpressionHelper.evaluatePreviewOrNull(doubled))

        val unwrapped = WidgetExpressionHelper.toggleSign(
            currentExpr = doubled,
            currentResult = "16",
            justCalculated = false,
            hasError = false
        )
        assertEquals("−(5+3)×2", unwrapped)
        assertTrue(WidgetSyncHelper.isWidgetCompatible(unwrapped))
        assertEquals("-16", WidgetExpressionHelper.evaluatePreviewOrNull(unwrapped))
    }

    @Test
    fun currencySelectFieldHonorsDisplayLocaleAndIncompleteWidgetExprClearsStaleResult() {
        val rates = com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates(
            base = "EUR",
            date = "2026-12-24",
            rates = mapOf("EUR" to 1.0, "USD" to 1.25),
            fetchedAtMillis = 5_000L
        )
        val currencyPrefs = androidx.datastore.preferences.core.mutablePreferencesOf(
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_CURRENCY to "EUR",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_CURRENCY to "USD",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_SOURCE_AMOUNT to "10",
            com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_ACTIVE_FIELD to
                com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_SOURCE
        )
        com.limonatalp4.glasscalcproject.widget.applySelectCurrencyFieldState(
            mutablePrefs = currencyPrefs,
            selectedField = com.limonatalp4.glasscalcproject.widget.CurrencyWidget.FIELD_TARGET,
            cachedRates = rates,
            locale = java.util.Locale.US
        )
        assertEquals(
            "12.5",
            currencyPrefs[com.limonatalp4.glasscalcproject.widget.CurrencyWidget.KEY_TARGET_AMOUNT]
        )

        assertEquals("0", WidgetExpressionHelper.resolveNextPreviewResult("10+", null))
        assertEquals("0", WidgetExpressionHelper.resolveNextPreviewResult("", null))
        assertEquals("15", WidgetExpressionHelper.resolveNextPreviewResult("10+5", "15"))
    }
}


