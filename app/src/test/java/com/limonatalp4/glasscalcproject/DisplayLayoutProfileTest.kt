package com.limonatalp4.glasscalcproject

import android.os.Build
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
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
            s25Land.displayToKeypadSpacing + (s25Land.mainButtonSize + s25Land.mainSpacing) * 5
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
}
