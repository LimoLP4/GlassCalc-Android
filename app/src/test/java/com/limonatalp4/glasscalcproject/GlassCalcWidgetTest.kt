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
        assertEquals("160.0dip", minWidth)
        assertEquals("220.0dip", minHeight)
        assertEquals(3, targetCellWidth)
        assertEquals(4, targetCellHeight)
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
        assertEquals(3, responsive.sizes.size)
        assertTrue(responsive.sizes.contains(GlassCalcWidget.SMALL_COMPACT_SIZE))
        assertTrue(responsive.sizes.contains(GlassCalcWidget.COMPACT_3X4_SIZE))
        assertTrue(responsive.sizes.contains(GlassCalcWidget.FULL_4X5_SIZE))

        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.SMALL_COMPACT,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.SMALL_COMPACT_SIZE)
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.COMPACT_3X4,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.COMPACT_3X4_SIZE)
        )
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.FULL_4X5,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(GlassCalcWidget.FULL_4X5_SIZE)
        )
        // Larger sizes keep FULL_4X5 without further vertical stretching
        assertEquals(
            com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.FULL_4X5,
            com.limonatalp4.glasscalcproject.widget.resolveWidgetLayoutMode(
                androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(320f), androidx.compose.ui.unit.Dp(540f))
            )
        )
    }

    @OptIn(androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun remoteViewsDistributesAllKeypadRowsAndBottomRowZeroKeyEvenly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val themeStyle = resolveWidgetThemeStyle(
            context = context,
            settings = WidgetAppSettings(savedTheme = AppTheme.STANDARD_DARK),
            powerSaveOverride = false,
            systemDarkOverride = true
        )

        val extraTallSize = androidx.compose.ui.unit.DpSize(
            androidx.compose.ui.unit.Dp(300f),
            androidx.compose.ui.unit.Dp(540f)
        )
        val testSizes = listOf(
            GlassCalcWidget.SMALL_COMPACT_SIZE,
            GlassCalcWidget.COMPACT_3X4_SIZE,
            GlassCalcWidget.FULL_4X5_SIZE,
            extraTallSize
        )

        var full4x5KeyHeightPx = -1

        testSizes.forEach { dpSize ->
            val style = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(dpSize)
            val expectedRowCount = style.keypadRows.size
            val remoteViews = androidx.glance.appwidget.GlanceRemoteViews().compose(
                context = context,
                size = dpSize
            ) {
                androidx.glance.GlanceTheme(colors = themeStyle.colorProviders!!) {
                    com.limonatalp4.glasscalcproject.widget.GlassCalcQuickWidgetContent(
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
            val expectedKeyHeightPx = (style.keyHeight.value * density).toInt()
            val host = android.widget.FrameLayout(context)
            val view = remoteViews.apply(context, host)
            view.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(heightPx, android.view.View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, widthPx, heightPx)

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

            assertEquals("Expected $expectedRowCount 4-column rows for $dpSize", expectedRowCount, keypadRows.size)
            val bottomRowKeys = keypadRows.last().second
            val bottomRowLabels = bottomRowKeys.map { findFirstTextView(it)?.text?.toString() }
            if (expectedRowCount == 4) {
                assertEquals(listOf("AC", "0", "=", "+"), bottomRowLabels)
            } else {
                assertEquals(listOf("±", "0", ",", "="), bottomRowLabels)
            }

            if (dpSize == GlassCalcWidget.FULL_4X5_SIZE) {
                full4x5KeyHeightPx = keypadRows.first().first.height
            } else if (dpSize == extraTallSize) {
                assertEquals(
                    "Taller widget must NOT stretch keypad row height beyond FULL_4X5",
                    full4x5KeyHeightPx,
                    keypadRows.first().first.height
                )
            }

            val firstRowKeys = keypadRows.first().second
            val expectedColumnWidths = firstRowKeys.map { it.width }
            val expectedColumnLefts = firstRowKeys.map { it.left }
            val expectedKeyHeight = firstRowKeys.first().height
            assertEquals("Row height must equal fixed keyHeight for $dpSize", expectedKeyHeightPx, expectedKeyHeight)
            val expectedRowGap = keypadRows[1].first.top - keypadRows[0].first.bottom
            val expectedKeyGap = firstRowKeys[1].left - firstRowKeys[0].right
            assertTrue("Row gap must be > 0 for $dpSize", expectedRowGap > 0)
            assertTrue("Key gap must be > 0 for $dpSize", expectedKeyGap > 0)

            keypadRows.forEachIndexed { rowIndex, (rowLayout, rowKeys) ->
                assertEquals(
                    "Row $rowIndex height must remain uniform for $dpSize",
                    expectedKeyHeight,
                    rowLayout.height
                )
                if (rowIndex > 0) {
                    val prevRow = keypadRows[rowIndex - 1].first
                    assertTrue(
                        "Row $rowIndex must not overlap previous row for $dpSize (prevBottom=${prevRow.bottom}, curTop=${rowLayout.top})",
                        prevRow.bottom <= rowLayout.top
                    )
                    val actualRowGap = rowLayout.top - prevRow.bottom
                    assertTrue(
                        "Row $rowIndex vertical gap ($actualRowGap) must match row 1 gap ($expectedRowGap) for $dpSize",
                        kotlin.math.abs(actualRowGap - expectedRowGap) <= 1
                    )
                }
                for (col in 0 until 4) {
                    val cell = rowKeys[col]
                    val lp = cell.layoutParams as android.widget.LinearLayout.LayoutParams
                    val tv = findFirstTextView(cell)
                    val label = tv?.text?.toString()
                    assertEquals(
                        "Row $rowIndex col $col ($label) must use 0px width with weight=1f for $dpSize",
                        0,
                        lp.width
                    )
                    assertEquals(
                        "Row $rowIndex col $col ($label) must use equal weight=1f for $dpSize",
                        1f,
                        lp.weight,
                        0.01f
                    )
                    assertEquals(
                        "Row $rowIndex col $col ($label) height must stay fixed at keyHeight for $dpSize",
                        expectedKeyHeight,
                        cell.height
                    )
                    val circleButton = (cell as? android.view.ViewGroup)?.getChildAt(0)
                    assertNotNull("Row $rowIndex col $col ($label) must wrap circular button for $dpSize", circleButton)
                    assertEquals(
                        "Row $rowIndex col $col ($label) circular button width must equal height ($expectedKeyHeight) for $dpSize",
                        expectedKeyHeight,
                        circleButton!!.width
                    )
                    assertEquals(
                        "Row $rowIndex col $col ($label) circular button height must equal $expectedKeyHeight for $dpSize",
                        expectedKeyHeight,
                        circleButton.height
                    )
                    val bgImageView = (circleButton as? android.view.ViewGroup)?.let { group ->
                        (0 until group.childCount)
                            .map { group.getChildAt(it) }
                            .filterIsInstance<android.widget.ImageView>()
                            .firstOrNull()
                    }
                    val hasTintedOval = (circleButton.background != null && circleButton.background.colorFilter != null) ||
                        (bgImageView?.drawable != null && bgImageView.colorFilter != null)
                    assertTrue(
                        "Row $rowIndex col $col ($label) must apply tinted oval drawable (bg=${circleButton.background}, img=${bgImageView?.drawable}, cf=${bgImageView?.colorFilter})",
                        hasTintedOval
                    )
                    assertTrue(
                        "Row $rowIndex col $col ($label) width=${cell.width} should match col 0 width=${expectedColumnWidths[0]} for $dpSize",
                        kotlin.math.abs(cell.width - expectedColumnWidths[0]) <= 2
                    )
                    assertTrue(
                        "Row $rowIndex col $col ($label) left=${cell.left} should align with row 0 col $col left=${expectedColumnLefts[col]} for $dpSize",
                        kotlin.math.abs(cell.left - expectedColumnLefts[col]) <= 2
                    )
                    if (col > 0) {
                        val prevCell = rowKeys[col - 1]
                        assertTrue(
                            "Row $rowIndex col $col ($label) must not overlap previous key for $dpSize",
                            prevCell.right < cell.left
                        )
                        val actualKeyGap = cell.left - prevCell.right
                        assertTrue(
                            "Row $rowIndex col $col ($label) gap ($actualKeyGap) must match col 0-1 gap ($expectedKeyGap) for $dpSize",
                            kotlin.math.abs(actualKeyGap - expectedKeyGap) <= 1
                        )
                    }
                    if (tv != null) {
                        val row0Tv = findFirstTextView(firstRowKeys[col])!!
                        val tvCenter = relativeLeft(tv, view) + tv.width / 2f
                        val row0TvCenter = relativeLeft(row0Tv, view) + row0Tv.width / 2f
                        assertTrue(
                            "Row $rowIndex col $col ($label) text center ($tvCenter) must match row 0 col $col ($row0TvCenter) within 2px",
                            kotlin.math.abs(tvCenter - row0TvCenter) <= 2f
                        )
                    }
                }
            }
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
    fun responsiveStylesAdaptCleanlyAcrossSmallMediumWideAndLargeSizes() {
        val smallCompactStyle = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            GlassCalcWidget.SMALL_COMPACT_SIZE
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.SMALL_COMPACT, smallCompactStyle.layoutMode)
        assertEquals(4, smallCompactStyle.keypadRows.size)
        assertEquals(52f, smallCompactStyle.displayHeight.value, 0.01f)
        assertEquals(34f, smallCompactStyle.keyHeight.value, 0.01f)
        assertEquals(17f, smallCompactStyle.keyCornerRadius.value, 0.01f)

        val compact3x4Style = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            GlassCalcWidget.COMPACT_3X4_SIZE
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.COMPACT_3X4, compact3x4Style.layoutMode)
        assertEquals(4, compact3x4Style.keypadRows.size)
        assertEquals(64f, compact3x4Style.displayHeight.value, 0.01f)
        assertEquals(38f, compact3x4Style.keyHeight.value, 0.01f)
        assertEquals(19f, compact3x4Style.keyCornerRadius.value, 0.01f)

        val full4x5Style = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            GlassCalcWidget.FULL_4X5_SIZE
        )
        assertEquals(com.limonatalp4.glasscalcproject.widget.WidgetLayoutMode.FULL_4X5, full4x5Style.layoutMode)
        assertEquals(5, full4x5Style.keypadRows.size)
        assertEquals(80f, full4x5Style.displayHeight.value, 0.01f)
        assertEquals(48f, full4x5Style.keyHeight.value, 0.01f)
        assertEquals(24f, full4x5Style.keyCornerRadius.value, 0.01f)

        // Larger sizes keep identical rigid FULL_4X5 heights (zero vertical stretching)
        val stretched4x7Style = com.limonatalp4.glasscalcproject.widget.resolveWidgetResponsiveStyle(
            androidx.compose.ui.unit.DpSize(androidx.compose.ui.unit.Dp(320f), androidx.compose.ui.unit.Dp(540f))
        )
        assertEquals(full4x5Style, stretched4x7Style)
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
