package com.limonatalp4.glasscalcproject

import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.limonatalp4.glasscalcproject.ui.layout.DisplayLayoutProfileManager
import com.limonatalp4.glasscalcproject.ui.layout.DisplayLayoutProfileType
import com.limonatalp4.glasscalcproject.ui.layout.DisplaySizeTier
import com.limonatalp4.glasscalcproject.ui.layout.LayoutOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Suppress("DEPRECATION")
class DisplayLayoutProfileTest {

    @Test
    fun testResolvePortraitProfilesAcrossSizes() {
        val compactPhone = DisplayLayoutProfileManager.resolveProfile(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 393.dp,
            availableHeight = 851.dp,
            isLandscape = false
        )
        assertEquals(DisplayLayoutProfileType.PORTRAIT_COMPACT, compactPhone)
        assertEquals(LayoutOrientation.PORTRAIT, compactPhone.orientation)
        assertEquals(DisplaySizeTier.COMPACT, compactPhone.sizeTier)

        val mediumFoldable = DisplayLayoutProfileManager.resolveProfile(
            widthSizeClass = WindowWidthSizeClass.MEDIUM,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 480.dp,
            availableHeight = 900.dp,
            isLandscape = false
        )
        assertEquals(DisplayLayoutProfileType.PORTRAIT_MEDIUM, mediumFoldable)

        val expandedTablet = DisplayLayoutProfileManager.resolveProfile(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 800.dp,
            availableHeight = 1280.dp,
            isLandscape = false
        )
        assertEquals(DisplayLayoutProfileType.PORTRAIT_EXPANDED, expandedTablet)
    }

    @Test
    fun testResolveLandscapeProfilesAcrossSizes() {
        val compactPhoneLandscape = DisplayLayoutProfileManager.resolveProfile(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.COMPACT,
            availableWidth = 851.dp,
            availableHeight = 393.dp,
            isLandscape = true
        )
        assertEquals(DisplayLayoutProfileType.LANDSCAPE_COMPACT, compactPhoneLandscape)
        assertEquals(LayoutOrientation.LANDSCAPE, compactPhoneLandscape.orientation)

        val mediumLandscape = DisplayLayoutProfileManager.resolveProfile(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.MEDIUM,
            availableWidth = 920.dp,
            availableHeight = 480.dp,
            isLandscape = true
        )
        assertEquals(DisplayLayoutProfileType.LANDSCAPE_MEDIUM, mediumLandscape)

        val expandedTabletLandscape = DisplayLayoutProfileManager.resolveProfile(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 1280.dp,
            availableHeight = 800.dp,
            isLandscape = true
        )
        assertEquals(DisplayLayoutProfileType.LANDSCAPE_EXPANDED, expandedTabletLandscape)
    }

    @Test
    fun testPortraitProfileKeepsFixedDisplayRangeAndCompactSpacing() {
        val profiles = listOf(
            DisplayLayoutProfileType.PORTRAIT_COMPACT to (393.dp to 800.dp),
            DisplayLayoutProfileType.PORTRAIT_MEDIUM to (480.dp to 900.dp),
            DisplayLayoutProfileType.PORTRAIT_EXPANDED to (800.dp to 1200.dp)
        )
        profiles.forEach { (profile, dims) ->
            val layout = DisplayLayoutProfileManager.computeLayout(
                profileType = profile,
                availableWidth = dims.first,
                availableHeight = dims.second,
                isScientificExpanded = false,
                isCompactDisplay = false,
                isLowPerformanceMode = false
            )
            assertTrue(
                "Portrait display height for $profile must be in 120..140dp, was ${layout.displayHeight}",
                layout.displayHeight in 120.dp..140.dp
            )
            assertTrue(
                "Portrait spacing between display and mode bar must be in 8..12dp, was ${layout.displaySectionSpacing}",
                layout.displaySectionSpacing in 8.dp..12.dp
            )
            val touchCell = layout.mainButtonSize + layout.mainSpacing
            assertTrue(
                "Portrait touch cell must satisfy >= 48dp, was $touchCell",
                touchCell >= 48.dp
            )
            val keypadTotalHeight = touchCell * 5
            assertTrue(
                "Portrait main keypad ($keypadTotalHeight) must fit without clipping",
                keypadTotalHeight + layout.displayHeight + layout.displaySectionSpacing + 36.dp <= dims.second
            )
        }
    }

    @Test
    fun testLandscapeProfileUsesTwoColumnsAndFitsAllButtonsWithoutScrolling() {
        // Smartphone Landscape (800 x 354 dp im Content-Bereich) mit Scientific zugeklappt und aufgeklappt
        val collapsed = DisplayLayoutProfileManager.computeLayout(
            profileType = DisplayLayoutProfileType.LANDSCAPE_COMPACT,
            availableWidth = 800.dp,
            availableHeight = 354.dp,
            isScientificExpanded = false,
            isLowPerformanceMode = false
        )
        assertTrue("Expected two-column landscape layout", collapsed.useTwoColumnLandscape)
        val mainCell = collapsed.mainButtonSize + collapsed.mainSpacing
        assertTrue("Main touch target must be >= 48dp, was $mainCell", mainCell >= 48.dp)
        assertTrue(
            "Collapsed 5 main rows ($mainCell * 5 = ${mainCell * 5}) must fit 354dp height without scrolling",
            mainCell * 5 <= 354.dp - collapsed.outerVerticalPadding * 2 + 0.5.dp
        )

        val expanded = DisplayLayoutProfileManager.computeLayout(
            profileType = DisplayLayoutProfileType.LANDSCAPE_COMPACT,
            availableWidth = 800.dp,
            availableHeight = 354.dp,
            isScientificExpanded = true,
            isLowPerformanceMode = false
        )
        assertTrue("Expected two-column landscape layout when expanded", expanded.useTwoColumnLandscape)
        val sciCell = expanded.sciButtonSize + expanded.sciSpacing
        assertTrue("Sci touch target must be >= 48dp, was $sciCell", sciCell >= 48.dp)
        assertTrue(
            "Expanded 6 sci rows (${sciCell * 6}) must fit 354dp height without scrolling or clipping",
            sciCell * 6 <= 354.dp - expanded.outerVerticalPadding * 2 + 0.5.dp
        )
        val totalRightGridWidth = (expanded.sciButtonSize + expanded.sciSpacing) * 5 +
            expanded.interGridSpacing +
            (expanded.mainButtonSize + expanded.mainSpacing) * 4
        assertTrue(
            "Left pane + right grids must fit within 800dp width",
            expanded.leftPaneWidth + expanded.displayToKeypadSpacing + totalRightGridWidth <= 800.dp
        )
    }

    @Test
    fun testLowPerformanceModeUsesDeterministicBaseValues() {
        val portraitLowEnd = DisplayLayoutProfileManager.computeLayout(
            profileType = DisplayLayoutProfileType.PORTRAIT_COMPACT,
            availableWidth = 412.dp,
            availableHeight = 890.dp,
            isLowPerformanceMode = true
        )
        assertEquals(1.0f, portraitLowEnd.scaleFactor, 0.001f)
        val base = DisplayLayoutProfileManager.getBaseValues(DisplayLayoutProfileType.PORTRAIT_COMPACT)
        assertEquals(base.baseDisplayHeight, portraitLowEnd.displayHeight)
        assertEquals(base.baseMainSpacing, portraitLowEnd.mainSpacing)
        assertEquals(base.baseMainButtonSize, portraitLowEnd.mainButtonSize)

        val landscapeLowEnd = DisplayLayoutProfileManager.computeLayout(
            profileType = DisplayLayoutProfileType.LANDSCAPE_EXPANDED,
            availableWidth = 1280.dp,
            availableHeight = 720.dp,
            isScientificExpanded = true,
            isLowPerformanceMode = true
        )
        assertEquals(1.0f, landscapeLowEnd.scaleFactor, 0.001f)
        assertTrue(landscapeLowEnd.useTwoColumnLandscape)
    }
}
