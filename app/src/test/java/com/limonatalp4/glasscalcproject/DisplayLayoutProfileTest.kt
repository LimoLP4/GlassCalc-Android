package com.limonatalp4.glasscalcproject

import android.os.Build
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.ui.components.buildMathExpressionVisualTransformation
import com.limonatalp4.glasscalcproject.ui.components.computeMathLineBreaks
import com.limonatalp4.glasscalcproject.ui.layout.CalculatorLayoutResolver
import com.limonatalp4.glasscalcproject.ui.layout.LayoutScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@Suppress("DEPRECATION")
class DisplayLayoutProfileTest {

    @Test
    fun testResolveScenarioForGalaxyS25PortraitReturnsPortraitTall() {
        // Galaxy S25 Portrait (~393 x 851 dp, hohes Seitenverhältnis)
        val scenario = CalculatorLayoutResolver.resolveScenario(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 393.dp,
            availableHeight = 851.dp,
            isLandscape = false
        )
        assertEquals(LayoutScenario.PORTRAIT_TALL, scenario)
    }

    @Test
    fun testResolveScenarioForStandardPhoneReturnsPortraitCompact() {
        // Standard 16:9 Smartphone Portrait (~360 x 640 dp)
        val scenario = CalculatorLayoutResolver.resolveScenario(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.MEDIUM,
            availableWidth = 360.dp,
            availableHeight = 640.dp,
            isLandscape = false
        )
        assertEquals(LayoutScenario.PORTRAIT_COMPACT, scenario)
    }

    @Test
    fun testResolveScenarioForGalaxyS25LandscapeReturnsLandscapeCompact() {
        // Galaxy S25 Landscape (~851 x 393 dp)
        val scenario = CalculatorLayoutResolver.resolveScenario(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.COMPACT,
            availableWidth = 851.dp,
            availableHeight = 393.dp,
            isLandscape = true
        )
        assertEquals(LayoutScenario.LANDSCAPE_COMPACT, scenario)
    }

    @Test
    fun testResolveScenarioForXiaomiPad6PortraitAndLandscape() {
        // Xiaomi Pad 6 Portrait (800 x 1280 dp)
        val padPortrait = CalculatorLayoutResolver.resolveScenario(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 800.dp,
            availableHeight = 1280.dp,
            isLandscape = false
        )
        assertEquals(LayoutScenario.PORTRAIT_EXPANDED, padPortrait)

        // Xiaomi Pad 6 Landscape (1280 x 800 dp)
        val padLandscape = CalculatorLayoutResolver.resolveScenario(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 1280.dp,
            availableHeight = 800.dp,
            isLandscape = true
        )
        assertEquals(LayoutScenario.LANDSCAPE_EXPANDED, padLandscape)
    }

    @Test
    fun testPortraitWeightedAllocationAndSoftClamping() {
        // Galaxy S25 Portrait (im Scaffold ca. 393 x 760 dp)
        val s25 = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 393.dp,
            availableHeight = 760.dp,
            isLandscape = false
        )
        assertEquals(0.28f, s25.displayWeight, 0.001f)
        assertEquals(0.72f, s25.keypadWeight, 0.001f)
        assertTrue("Display height must clamp to 100..160dp, was ${s25.displayHeight}", s25.displayHeight in 100.dp..160.dp)
        assertTrue("Section spacing must be 8..12dp, was ${s25.displaySectionSpacing}", s25.displaySectionSpacing in 8.dp..12.dp)
        assertTrue("Main button must fill width nicely on S25 (80..92dp), was ${s25.mainButtonSize}", s25.mainButtonSize in 80.dp..92.dp)
        val s25KeypadAvail = 760.dp * 0.72f - s25.outerVerticalPadding - s25.displayToKeypadSpacing
        val s25BaseMainH = s25.mainButtonSize * 5 + s25.mainSpacing * 4
        assertTrue("5 rows with uniform spacing must fit keypad without clipping", s25BaseMainH <= s25KeypadAvail + 1.dp)

        // Xiaomi Pad 6 Portrait (800 x 1200 dp) -> Display darf nicht unbegrenzt wachsen (Clamping <= 160dp)
        val pad = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 800.dp,
            availableHeight = 1200.dp,
            isLandscape = false
        )
        assertEquals(160.dp, pad.displayHeight)
        assertTrue("Tablet button must scale smoothly without clipping, was ${pad.mainButtonSize}", pad.mainButtonSize in 90.dp..160.dp)
    }

    @Test
    fun testLandscapeTwoColumnLayoutFitsAllRowsWithoutClipping() {
        // Galaxy S25 Landscape (851 x 347 dp nach TopBar) mit aktivem Scientific
        val s25Land = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.COMPACT,
            availableWidth = 851.dp,
            availableHeight = 347.dp,
            isLandscape = true,
            isScientificExpanded = true
        )
        assertTrue(s25Land.isLandscape)
        assertTrue("Landscape display must stay >= 100dp, was ${s25Land.displayHeight}", s25Land.displayHeight >= 100.dp)

        val usableH = 347.dp - s25Land.outerVerticalPadding * 2
        val leftUsedH = s25Land.displayHeight + s25Land.displaySectionSpacing + 32.dp +
            s25Land.displayToKeypadSpacing + s25Land.mainButtonSize * 5 + s25Land.mainSpacing * 4
        assertTrue("Left column (Display + ModeBar + 5 main rows = $leftUsedH) must fit $usableH", leftUsedH <= usableH + 1.dp)

        val sciUsedH = (s25Land.sciButtonSize + s25Land.sciSpacing) * 6
        assertTrue("Right scientific column (6 rows = $sciUsedH) must fit $usableH", sciUsedH <= usableH + 1.dp)

        // Xiaomi Pad 6 Landscape (1280 x 720 dp)
        val padLand = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 1280.dp,
            availableHeight = 720.dp,
            isLandscape = true,
            isScientificExpanded = true
        )
        assertEquals(LayoutScenario.LANDSCAPE_EXPANDED, padLand.scenario)
        assertTrue("Pad display height must stay <= 160dp, was ${padLand.displayHeight}", padLand.displayHeight <= 160.dp)
        assertTrue("Pad main button must be >= 48dp, was ${padLand.mainButtonSize}", padLand.mainButtonSize >= 48.dp)
        assertTrue("Pad sci button must be >= 48dp, was ${padLand.sciButtonSize}", padLand.sciButtonSize >= 48.dp)
    }

    @Test
    fun testPerformanceTierLowEndAndSimulatedApiBelow31UseReducedPath() {
        val lowEnd = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 412.dp,
            availableHeight = 890.dp,
            isLandscape = false,
            performanceTier = PerformanceTier.LOW_END,
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        )
        assertTrue(lowEnd.enableReducedAnimations)
        assertEquals(1.0f, lowEnd.scaleFactor, 0.001f)

        val simApi29 = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 412.dp,
            availableHeight = 890.dp,
            isLandscape = false,
            performanceTier = PerformanceTier.HIGH_END,
            effectiveApiLevel = Build.VERSION_CODES.Q
        )
        assertTrue(simApi29.enableReducedAnimations)
        assertEquals(1.0f, simApi29.scaleFactor, 0.001f)

        val highEnd = CalculatorLayoutResolver.resolve(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 412.dp,
            availableHeight = 890.dp,
            isLandscape = false,
            performanceTier = PerformanceTier.HIGH_END,
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        )
        assertFalse(highEnd.enableReducedAnimations)
    }

    @Test
    fun testMathematicalExpressionWrappingPreservesNumbersFunctionsAndUnarySigns() {
        val measureMonospace: (String) -> Float = { it.length * 10f }

        // 1. Breaks before binary operator without splitting numbers or function names
        val formula = "123456+78910×sin(45)-cos(30)"
        val breaks = computeMathLineBreaks(formula, maxLineWidthPx = 180f, measureWidthPx = measureMonospace)
        assertTrue("Expected wrap breaks for long formula", breaks.isNotEmpty())
        val wrapped = buildMathExpressionVisualTransformation(formula, breaks)
            .filter(AnnotatedString(formula)).text.text
        val lines = wrapped.split('\n')
        assertEquals(2, lines.size)
        assertTrue("Line 1 should fit within 18 chars: ${lines[0]}", lines[0].length <= 18)
        assertTrue("Line 2 should start with operator for mathematical clarity: ${lines[1]}", lines[1].first() in setOf('+', '−', '-', '×', '÷'))
        assertFalse("Must never split sin( across lines: $wrapped", wrapped.contains("si\nn") || wrapped.contains("sin\n("))

        // 2. Unary minus stays glued to its operand
        val unaryFormula = "(-123456)+(-789012)"
        val unaryBreaks = computeMathLineBreaks(unaryFormula, maxLineWidthPx = 120f, measureWidthPx = measureMonospace)
        val unaryWrapped = buildMathExpressionVisualTransformation(unaryFormula, unaryBreaks)
            .filter(AnnotatedString(unaryFormula)).text.text
        assertEquals("(-123456)\n+(-789012)", unaryWrapped)

        // 3. Derivative/integral prefixes & semicolon boundaries stay intact
        val derivFormula = "d/dx(x^3+2x; x; 0)"
        val derivBreaks = computeMathLineBreaks(derivFormula, maxLineWidthPx = 140f, measureWidthPx = measureMonospace)
        val derivWrapped = buildMathExpressionVisualTransformation(derivFormula, derivBreaks)
            .filter(AnnotatedString(derivFormula)).text.text
        assertFalse("Must never split d/dx( across lines: $derivWrapped", derivWrapped.contains("d/\ndx"))
        assertTrue("Expected break cleanly at argument boundary after ';': $derivWrapped", derivWrapped.contains(";\n"))

        // 4. Giant pure digit string wraps cleanly without hanging
        val digits = "1234567890123456789012345678"
        val digitBreaks = computeMathLineBreaks(digits, maxLineWidthPx = 150f, measureWidthPx = measureMonospace)
        assertEquals(listOf(15), digitBreaks)
    }

    @Test
    fun testMathExpressionVisualTransformationOffsetMappingIsMonotonicAndValid() {
        val expressions = listOf(
            "123456+78910×sin(45)-cos(30)+999",
            "∫(x^2; x; 0; 10)+³√(27)-12345 mod 7",
            "12345678901234567890123456789012345"
        )
        val measureMonospace: (String) -> Float = { it.length * 10f }

        for (expr in expressions) {
            val breaks = computeMathLineBreaks(expr, maxLineWidthPx = 140f, measureWidthPx = measureMonospace)
            val transformed = buildMathExpressionVisualTransformation(expr, breaks)
                .filter(AnnotatedString(expr))
            val transformedText = transformed.text.text
            val mapping = transformed.offsetMapping

            var prevTransformed = -1
            for (orig in 0..expr.length) {
                val mapped = mapping.originalToTransformed(orig)
                assertTrue("Mapped offset $mapped out of bounds 0..${transformedText.length}", mapped in 0..transformedText.length)
                assertTrue("originalToTransformed must be monotonic", mapped >= prevTransformed)
                prevTransformed = mapped
            }

            var prevOriginal = -1
            for (t in 0..transformedText.length) {
                val mappedBack = mapping.transformedToOriginal(t)
                assertTrue("Mapped-back offset $mappedBack out of bounds 0..${expr.length}", mappedBack in 0..expr.length)
                assertTrue("transformedToOriginal must be monotonic", mappedBack >= prevOriginal)
                prevOriginal = mappedBack
            }
        }
    }

    @Test
    fun testLandscapePaneMetricsNeverOverflowOnNarrowAndSplitScreenWidths() {
        val widths = listOf(360.dp, 420.dp, 500.dp, 640.dp, 851.dp, 1280.dp)
        for (width in widths) {
            for (expandedSci in listOf(false, true)) {
                val metrics = com.limonatalp4.glasscalcproject.ui.screens.resolveLandscapePaneMetrics(
                    totalAvailWidth = width,
                    totalAvailHeight = 320.dp,
                    isExpandedTablet = width >= 840.dp,
                    isScientificExpanded = expandedSci,
                    layoutDisplayHeight = 110.dp
                )
                val gapCount = if (metrics.hasSciSlot) 2 else 1
                val totalUsedWidth = metrics.displayWidth +
                    metrics.mainGridWidth +
                    (if (metrics.hasSciSlot) metrics.sciGridWidth else 0.dp) +
                    metrics.paneSpacing * gapCount
                assertTrue(
                    "Landscape width $width (sci=$expandedSci) overflowed: used=$totalUsedWidth",
                    totalUsedWidth <= width + 0.5.dp
                )
            }
        }
    }
}
