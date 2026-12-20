package com.limonatalp4.glasscalcproject.ui.layout

import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier

/**
 * Deterministische Layout-Szenarien für Portrait und Landscape auf Smartphones und Tablets.
 */
enum class LayoutScenario {
    PORTRAIT_COMPACT,
    PORTRAIT_TALL,
    PORTRAIT_EXPANDED,
    LANDSCAPE_COMPACT,
    LANDSCAPE_EXPANDED;

    val isLandscape: Boolean
        get() = this == LANDSCAPE_COMPACT || this == LANDSCAPE_EXPANDED
}

/**
 * Vollständig aufgelöste Layout-Parameter für den Hauptrechner.
 * Enthält sowohl die gewichtete Raumverteilung als auch weich geclampte Abmessungen.
 */
@Immutable
data class ResolvedCalculatorLayout(
    val scenario: LayoutScenario,
    val isLandscape: Boolean,
    val displayWeight: Float,
    val keypadWeight: Float,
    val minDisplayHeight: Dp,
    val maxDisplayHeight: Dp,
    val displayHeight: Dp,
    val containerMaxWidth: Dp,
    val displayMaxWidth: Dp,
    val leftPaneWidth: Dp,
    val horizontalPadding: Dp,
    val outerVerticalPadding: Dp,
    val displaySectionSpacing: Dp,
    val displayToKeypadSpacing: Dp,
    val mainButtonSize: Dp,
    val mainSpacing: Dp,
    val sciButtonSize: Dp,
    val sciSpacing: Dp,
    val interGridSpacing: Dp,
    val isCompactModeBar: Boolean,
    val enableReducedAnimations: Boolean,
    val scaleFactor: Float
)

/**
 * Reine, testbare Resolver-Klasse zur deterministischen Bestimmung von Layout-Szenario
 * und weich geclampten Größenwerten aus WindowSizeClass, BoxWithConstraints und PerformanceTier.
 */
object CalculatorLayoutResolver {

    const val PORTRAIT_DISPLAY_WEIGHT = 0.28f
    const val PORTRAIT_KEYPAD_WEIGHT = 0.72f

    private val minDisplayClamp = 100.dp
    private val maxDisplayClamp = 160.dp
    private val minButtonClamp = 40.dp
    private val maxPhoneButtonClamp = 84.dp
    private val maxTabletButtonClamp = 92.dp

    @Suppress("DEPRECATION")
    fun resolveScenario(
        widthSizeClass: WindowWidthSizeClass,
        heightSizeClass: WindowHeightSizeClass,
        availableWidth: Dp,
        availableHeight: Dp,
        isLandscape: Boolean
    ): LayoutScenario {
        val minDimension = minOf(availableWidth, availableHeight)
        val isTabletDevice = minDimension >= 600.dp ||
            (widthSizeClass == WindowWidthSizeClass.EXPANDED && heightSizeClass != WindowHeightSizeClass.COMPACT)

        if (isLandscape) {
            return if (isTabletDevice || (availableWidth >= 880.dp && availableHeight >= 520.dp)) {
                LayoutScenario.LANDSCAPE_EXPANDED
            } else {
                LayoutScenario.LANDSCAPE_COMPACT
            }
        }

        if (isTabletDevice || widthSizeClass == WindowWidthSizeClass.EXPANDED || availableWidth >= 600.dp) {
            return LayoutScenario.PORTRAIT_EXPANDED
        }

        val aspectRatio = if (availableWidth > 0.dp) availableHeight / availableWidth else 1.0f
        return if ((aspectRatio >= 1.92f && widthSizeClass == WindowWidthSizeClass.COMPACT) ||
            heightSizeClass == WindowHeightSizeClass.EXPANDED
        ) {
            LayoutScenario.PORTRAIT_TALL
        } else {
            LayoutScenario.PORTRAIT_COMPACT
        }
    }

    @Suppress("DEPRECATION")
    fun resolve(
        widthSizeClass: WindowWidthSizeClass,
        heightSizeClass: WindowHeightSizeClass,
        availableWidth: Dp,
        availableHeight: Dp,
        isLandscape: Boolean,
        isScientificExpanded: Boolean = false,
        isCompactDisplay: Boolean = false,
        performanceTier: PerformanceTier = PerformanceTier.HIGH_END,
        effectiveApiLevel: Int = Build.VERSION.SDK_INT
    ): ResolvedCalculatorLayout {
        val scenario = resolveScenario(
            widthSizeClass = widthSizeClass,
            heightSizeClass = heightSizeClass,
            availableWidth = availableWidth,
            availableHeight = availableHeight,
            isLandscape = isLandscape
        )
        val useSimplePerformancePath = performanceTier == PerformanceTier.LOW_END ||
            (effectiveApiLevel in 1 until Build.VERSION_CODES.R)

        return if (scenario.isLandscape) {
            resolveLandscapeLayout(
                scenario = scenario,
                availableWidth = availableWidth,
                availableHeight = availableHeight,
                isScientificExpanded = isScientificExpanded,
                useSimplePerformancePath = useSimplePerformancePath
            )
        } else {
            resolvePortraitLayout(
                scenario = scenario,
                availableWidth = availableWidth,
                availableHeight = availableHeight,
                isCompactDisplay = isCompactDisplay,
                useSimplePerformancePath = useSimplePerformancePath
            )
        }
    }

    private fun resolvePortraitLayout(
        scenario: LayoutScenario,
        availableWidth: Dp,
        availableHeight: Dp,
        isCompactDisplay: Boolean,
        useSimplePerformancePath: Boolean
    ): ResolvedCalculatorLayout {
        val containerMaxWidth = when (scenario) {
            LayoutScenario.PORTRAIT_EXPANDED -> (availableWidth * 0.86f).coerceIn(580.dp, 720.dp)
            LayoutScenario.PORTRAIT_TALL -> availableWidth.coerceIn(320.dp, 480.dp)
            else -> availableWidth.coerceIn(320.dp, 460.dp)
        }
        val displayMaxWidth = when (scenario) {
            LayoutScenario.PORTRAIT_EXPANDED -> (containerMaxWidth * 0.94f).coerceIn(520.dp, 660.dp)
            else -> containerMaxWidth
        }

        val horizontalPadding = when {
            useSimplePerformancePath && scenario == LayoutScenario.PORTRAIT_EXPANDED -> 18.dp
            useSimplePerformancePath -> 16.dp
            scenario == LayoutScenario.PORTRAIT_EXPANDED -> (availableWidth * 0.03f).coerceIn(14.dp, 22.dp)
            else -> 16.dp
        }
        val outerVerticalPadding = when {
            isCompactDisplay -> 4.dp
            useSimplePerformancePath -> 6.dp
            scenario == LayoutScenario.PORTRAIT_EXPANDED -> 10.dp
            else -> 6.dp
        }

        // Kompakter Abstand zwischen Display und DEG/Scientific-Zeile (8.dp - 12.dp), ohne zusätzlichen Spacer
        val displaySectionSpacing = when (scenario) {
            LayoutScenario.PORTRAIT_COMPACT -> 8.dp
            LayoutScenario.PORTRAIT_TALL -> 10.dp
            else -> 12.dp
        }

        val modeBarHeight = 36.dp
        val weightedTopBudget = availableHeight * PORTRAIT_DISPLAY_WEIGHT
        val rawDisplayHeight = weightedTopBudget - modeBarHeight - displaySectionSpacing - outerVerticalPadding

        val displayHeight = when {
            isCompactDisplay -> rawDisplayHeight.coerceIn(minDisplayClamp, 118.dp)
            useSimplePerformancePath -> when (scenario) {
                LayoutScenario.PORTRAIT_COMPACT -> 120.dp
                LayoutScenario.PORTRAIT_TALL -> 136.dp
                else -> 152.dp
            }
            else -> rawDisplayHeight.coerceIn(114.dp, maxDisplayClamp)
        }

        val mainSpacing = when {
            useSimplePerformancePath -> 8.dp
            scenario == LayoutScenario.PORTRAIT_EXPANDED -> 12.dp
            else -> (availableWidth * 0.022f).coerceIn(6.dp, 10.dp)
        }
        val sciSpacing = (mainSpacing * 0.78f).coerceIn(5.dp, 10.dp)
        val interGridSpacing = (mainSpacing * 1.15f).coerceIn(6.dp, 12.dp)
        val displayToKeypadSpacing = (mainSpacing * 0.85f).coerceIn(6.dp, 10.dp)

        val gridAvailWidth = (minOf(availableWidth, containerMaxWidth) - horizontalPadding * 2)
            .coerceAtLeast(220.dp)
        val weightedKeypadHeight = (availableHeight * PORTRAIT_KEYPAD_WEIGHT - outerVerticalPadding - displayToKeypadSpacing)
            .coerceAtLeast(180.dp)

        val maxMainFromW = (gridAvailWidth - mainSpacing * 3) / 4f
        val maxMainFromH = (weightedKeypadHeight - mainSpacing * 4) / 5f
        val maxMainBtnCap = if (scenario == LayoutScenario.PORTRAIT_EXPANDED) 160.dp else 112.dp
        val mainButtonSize = minOf(maxMainFromW, maxMainFromH).coerceIn(minButtonClamp, maxMainBtnCap)

        val maxSciFromW = (gridAvailWidth - sciSpacing * 4) / 5f
        val sciButtonSize = maxSciFromW.coerceIn(minButtonClamp, if (scenario == LayoutScenario.PORTRAIT_EXPANDED) 120.dp else 84.dp)

        val scaleFactor = if (useSimplePerformancePath) {
            1.0f
        } else {
            (availableWidth / 390.dp).coerceIn(0.80f, 1.35f)
        }

        return ResolvedCalculatorLayout(
            scenario = scenario,
            isLandscape = false,
            displayWeight = PORTRAIT_DISPLAY_WEIGHT,
            keypadWeight = PORTRAIT_KEYPAD_WEIGHT,
            minDisplayHeight = minDisplayClamp,
            maxDisplayHeight = maxDisplayClamp,
            displayHeight = displayHeight,
            containerMaxWidth = containerMaxWidth,
            displayMaxWidth = displayMaxWidth,
            leftPaneWidth = displayMaxWidth,
            horizontalPadding = horizontalPadding,
            outerVerticalPadding = outerVerticalPadding,
            displaySectionSpacing = displaySectionSpacing,
            displayToKeypadSpacing = displayToKeypadSpacing,
            mainButtonSize = mainButtonSize,
            mainSpacing = mainSpacing,
            sciButtonSize = sciButtonSize,
            sciSpacing = sciSpacing,
            interGridSpacing = interGridSpacing,
            isCompactModeBar = false,
            enableReducedAnimations = useSimplePerformancePath,
            scaleFactor = scaleFactor
        )
    }

    private fun resolveLandscapeLayout(
        scenario: LayoutScenario,
        availableWidth: Dp,
        availableHeight: Dp,
        isScientificExpanded: Boolean,
        useSimplePerformancePath: Boolean
    ): ResolvedCalculatorLayout {
        val isExpandedTablet = scenario == LayoutScenario.LANDSCAPE_EXPANDED
        val containerMaxWidth = if (isExpandedTablet) {
            availableWidth.coerceAtMost(1200.dp)
        } else {
            availableWidth.coerceAtMost(960.dp)
        }
        val horizontalPadding = if (isExpandedTablet) 20.dp else 12.dp
        val outerVerticalPadding = if (isExpandedTablet) 10.dp else 2.dp

        val usableWidth = (minOf(availableWidth, containerMaxWidth) - horizontalPadding * 2)
            .coerceAtLeast(320.dp)
        val usableHeight = (availableHeight - outerVerticalPadding * 2)
            .coerceAtLeast(240.dp)

        // Linke Spalte (Display + ModeBar + Ziffernblock) bleibt unabhängig von Scientific/IME stabil
        val leftPaneWidth = if (isExpandedTablet) {
            (usableWidth * 0.44f).coerceIn(360.dp, 460.dp)
        } else {
            (usableWidth * 0.44f).coerceIn(260.dp, 360.dp)
        }
        val interPaneSpacing = if (isExpandedTablet) 20.dp else 12.dp
        val rightPaneWidth = (usableWidth - leftPaneWidth - interPaneSpacing).coerceAtLeast(220.dp)

        val displaySectionSpacing = if (isExpandedTablet) 10.dp else 4.dp
        val displayToKeypadSpacing = if (isExpandedTablet) 10.dp else 4.dp
        val modeBarHeight = if (isExpandedTablet) 36.dp else 32.dp

        // Display-Höhe weich geclampt (100.dp - 160.dp)
        val displayHeight = if (useSimplePerformancePath) {
            if (isExpandedTablet) 144.dp else minDisplayClamp
        } else {
            val rawDisplay = usableHeight * (if (isExpandedTablet) 0.22f else 0.27f)
            rawDisplay.coerceIn(minDisplayClamp, if (isExpandedTablet) maxDisplayClamp else 124.dp)
        }

        // Verbleibende Höhe für den 5-reihigen Ziffernblock in der linken Spalte
        val remainingLeftKeypadHeight = (usableHeight - displayHeight - displaySectionSpacing -
            modeBarHeight - displayToKeypadSpacing).coerceAtLeast(160.dp)

        val mainSpacing = if (isExpandedTablet) 8.dp else 2.dp
        val maxMainFromH = (remainingLeftKeypadHeight - mainSpacing * 5) / 5f
        val maxMainFromW = (leftPaneWidth - mainSpacing * 4) / 4f
        val maxMainBtn = if (isExpandedTablet) maxTabletButtonClamp else maxPhoneButtonClamp
        val mainButtonSize = minOf(maxMainFromH, maxMainFromW).coerceIn(38.dp, maxMainBtn)

        // Rechts (nur bei aktivem SCI): 6-reihiges Wissenschafts-Raster an gesamte usableHeight gekoppelt
        val sciSpacing = if (isExpandedTablet) 8.dp else 4.dp
        val maxSciFromH = (usableHeight - sciSpacing * 6) / 6f
        val maxSciFromW = (rightPaneWidth - sciSpacing * 5) / 5f
        val sciButtonSize = if (isScientificExpanded) {
            minOf(maxSciFromH, maxSciFromW).coerceIn(minButtonClamp, if (isExpandedTablet) maxPhoneButtonClamp else 56.dp)
        } else {
            minOf(maxSciFromH, maxSciFromW).coerceIn(minButtonClamp, 56.dp)
        }

        val scaleFactor = if (useSimplePerformancePath) {
            1.0f
        } else {
            (availableWidth / if (isExpandedTablet) 1080.dp else 800.dp).coerceIn(0.75f, 1.25f)
        }

        return ResolvedCalculatorLayout(
            scenario = scenario,
            isLandscape = true,
            displayWeight = 1f,
            keypadWeight = 1f,
            minDisplayHeight = minDisplayClamp,
            maxDisplayHeight = maxDisplayClamp,
            displayHeight = displayHeight,
            containerMaxWidth = containerMaxWidth,
            displayMaxWidth = leftPaneWidth,
            leftPaneWidth = leftPaneWidth,
            horizontalPadding = horizontalPadding,
            outerVerticalPadding = outerVerticalPadding,
            displaySectionSpacing = displaySectionSpacing,
            displayToKeypadSpacing = displayToKeypadSpacing,
            mainButtonSize = mainButtonSize,
            mainSpacing = mainSpacing,
            sciButtonSize = sciButtonSize,
            sciSpacing = sciSpacing,
            interGridSpacing = interPaneSpacing,
            isCompactModeBar = leftPaneWidth < 280.dp,
            enableReducedAnimations = useSimplePerformancePath,
            scaleFactor = scaleFactor
        )
    }
}
