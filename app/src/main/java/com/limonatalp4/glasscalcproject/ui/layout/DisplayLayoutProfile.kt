package com.limonatalp4.glasscalcproject.ui.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass

/**
 * Hauptausrichtung des Layouts: strikte Trennung zwischen Hoch- und Querformat.
 */
enum class LayoutOrientation {
    PORTRAIT,
    LANDSCAPE
}

/**
 * Größenklasse innerhalb der jeweiligen Ausrichtung.
 */
enum class DisplaySizeTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Getrennte, kuratierte Layout-Profile für Portrait und Landscape nach Displaygröße.
 */
enum class DisplayLayoutProfileType(
    val orientation: LayoutOrientation,
    val sizeTier: DisplaySizeTier
) {
    PORTRAIT_COMPACT(LayoutOrientation.PORTRAIT, DisplaySizeTier.COMPACT),
    PORTRAIT_MEDIUM(LayoutOrientation.PORTRAIT, DisplaySizeTier.MEDIUM),
    PORTRAIT_EXPANDED(LayoutOrientation.PORTRAIT, DisplaySizeTier.EXPANDED),
    LANDSCAPE_COMPACT(LayoutOrientation.LANDSCAPE, DisplaySizeTier.COMPACT),
    LANDSCAPE_MEDIUM(LayoutOrientation.LANDSCAPE, DisplaySizeTier.MEDIUM),
    LANDSCAPE_EXPANDED(LayoutOrientation.LANDSCAPE, DisplaySizeTier.EXPANDED)
}

/**
 * Kuratierte Basiswerte eines Layout-Profils (dienen auch als deterministischer Fallback für LOW_END / API < 31).
 */
@Immutable
data class DisplayProfileBaseValues(
    val containerMaxWidth: Dp,
    val displayMaxWidth: Dp,
    val baseDisplayHeight: Dp,
    val horizontalPadding: Dp,
    val outerVerticalPadding: Dp,
    val displaySectionSpacing: Dp,
    val displayToKeypadSpacing: Dp,
    val baseMainButtonSize: Dp,
    val baseMainSpacing: Dp,
    val baseSciButtonSize: Dp,
    val baseSciSpacing: Dp,
    val interGridSpacing: Dp,
    val referenceWidth: Dp,
    val minMainButtonSize: Dp = 48.dp,
    val maxMainButtonSize: Dp = 88.dp,
    val minSciButtonSize: Dp = 42.dp,
    val maxSciButtonSize: Dp = 68.dp
)

/**
 * Vollständig berechnete Layout-Metriken für Portrait oder Landscape.
 */
@Immutable
data class ComputedDisplayLayout(
    val profileType: DisplayLayoutProfileType,
    val orientation: LayoutOrientation,
    val sizeTier: DisplaySizeTier,
    val containerMaxWidth: Dp,
    val displayMaxWidth: Dp,
    val displayHeight: Dp,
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
    val useTwoColumnLandscape: Boolean,
    val isCompactModeBar: Boolean,
    val scaleFactor: Float
)

object DisplayLayoutProfileManager {

    private val minInteractiveTouchCell = 48.dp

    /**
     * Liefert die festen kuratierten Basiswerte je Portrait-/Landscape-Profil.
     */
    fun getBaseValues(profileType: DisplayLayoutProfileType): DisplayProfileBaseValues {
        return when (profileType) {
            DisplayLayoutProfileType.PORTRAIT_COMPACT -> DisplayProfileBaseValues(
                containerMaxWidth = 440.dp,
                displayMaxWidth = 440.dp,
                baseDisplayHeight = 126.dp,
                horizontalPadding = 14.dp,
                outerVerticalPadding = 6.dp,
                displaySectionSpacing = 8.dp,
                displayToKeypadSpacing = 6.dp,
                baseMainButtonSize = 72.dp,
                baseMainSpacing = 8.dp,
                baseSciButtonSize = 52.dp,
                baseSciSpacing = 6.dp,
                interGridSpacing = 8.dp,
                referenceWidth = 390.dp,
                minMainButtonSize = 48.dp,
                maxMainButtonSize = 84.dp,
                minSciButtonSize = 42.dp,
                maxSciButtonSize = 58.dp
            )
            DisplayLayoutProfileType.PORTRAIT_MEDIUM -> DisplayProfileBaseValues(
                containerMaxWidth = 520.dp,
                displayMaxWidth = 520.dp,
                baseDisplayHeight = 132.dp,
                horizontalPadding = 18.dp,
                outerVerticalPadding = 8.dp,
                displaySectionSpacing = 10.dp,
                displayToKeypadSpacing = 6.dp,
                baseMainButtonSize = 78.dp,
                baseMainSpacing = 10.dp,
                baseSciButtonSize = 56.dp,
                baseSciSpacing = 7.dp,
                interGridSpacing = 10.dp,
                referenceWidth = 460.dp,
                minMainButtonSize = 48.dp,
                maxMainButtonSize = 88.dp,
                minSciButtonSize = 44.dp,
                maxSciButtonSize = 64.dp
            )
            DisplayLayoutProfileType.PORTRAIT_EXPANDED -> DisplayProfileBaseValues(
                containerMaxWidth = 680.dp,
                displayMaxWidth = 620.dp,
                baseDisplayHeight = 140.dp,
                horizontalPadding = 24.dp,
                outerVerticalPadding = 12.dp,
                displaySectionSpacing = 12.dp,
                displayToKeypadSpacing = 8.dp,
                baseMainButtonSize = 84.dp,
                baseMainSpacing = 12.dp,
                baseSciButtonSize = 62.dp,
                baseSciSpacing = 8.dp,
                interGridSpacing = 12.dp,
                referenceWidth = 640.dp,
                minMainButtonSize = 52.dp,
                maxMainButtonSize = 92.dp,
                minSciButtonSize = 46.dp,
                maxSciButtonSize = 70.dp
            )
            DisplayLayoutProfileType.LANDSCAPE_COMPACT -> DisplayProfileBaseValues(
                containerMaxWidth = 960.dp,
                displayMaxWidth = 340.dp,
                baseDisplayHeight = 156.dp,
                horizontalPadding = 12.dp,
                outerVerticalPadding = 4.dp,
                displaySectionSpacing = 8.dp,
                displayToKeypadSpacing = 10.dp,
                baseMainButtonSize = 54.dp,
                baseMainSpacing = 4.dp,
                baseSciButtonSize = 48.dp,
                baseSciSpacing = 4.dp,
                interGridSpacing = 8.dp,
                referenceWidth = 800.dp,
                minMainButtonSize = 44.dp,
                maxMainButtonSize = 68.dp,
                minSciButtonSize = 44.dp,
                maxSciButtonSize = 56.dp
            )
            DisplayLayoutProfileType.LANDSCAPE_MEDIUM -> DisplayProfileBaseValues(
                containerMaxWidth = 1040.dp,
                displayMaxWidth = 380.dp,
                baseDisplayHeight = 176.dp,
                horizontalPadding = 16.dp,
                outerVerticalPadding = 6.dp,
                displaySectionSpacing = 10.dp,
                displayToKeypadSpacing = 14.dp,
                baseMainButtonSize = 62.dp,
                baseMainSpacing = 6.dp,
                baseSciButtonSize = 54.dp,
                baseSciSpacing = 6.dp,
                interGridSpacing = 10.dp,
                referenceWidth = 920.dp,
                minMainButtonSize = 46.dp,
                maxMainButtonSize = 76.dp,
                minSciButtonSize = 44.dp,
                maxSciButtonSize = 62.dp
            )
            DisplayLayoutProfileType.LANDSCAPE_EXPANDED -> DisplayProfileBaseValues(
                containerMaxWidth = 1200.dp,
                displayMaxWidth = 440.dp,
                baseDisplayHeight = 200.dp,
                horizontalPadding = 20.dp,
                outerVerticalPadding = 10.dp,
                displaySectionSpacing = 12.dp,
                displayToKeypadSpacing = 18.dp,
                baseMainButtonSize = 76.dp,
                baseMainSpacing = 10.dp,
                baseSciButtonSize = 62.dp,
                baseSciSpacing = 8.dp,
                interGridSpacing = 14.dp,
                referenceWidth = 1080.dp,
                minMainButtonSize = 48.dp,
                maxMainButtonSize = 88.dp,
                minSciButtonSize = 46.dp,
                maxSciButtonSize = 70.dp
            )
        }
    }

    /**
     * Löst zuerst strikt nach Ausrichtung (PORTRAIT / LANDSCAPE) und anschließend nach
     * Displaygröße (COMPACT / MEDIUM / EXPANDED) über WindowSizeClass & BoxWithConstraints auf.
     */
    @Suppress("DEPRECATION")
    fun resolveProfile(
        widthSizeClass: WindowWidthSizeClass,
        heightSizeClass: WindowHeightSizeClass,
        availableWidth: Dp,
        availableHeight: Dp,
        isLandscape: Boolean
    ): DisplayLayoutProfileType {
        val minDimension = minOf(availableWidth, availableHeight)

        if (isLandscape) {
            return when {
                minDimension >= 600.dp ||
                    (widthSizeClass == WindowWidthSizeClass.EXPANDED &&
                        heightSizeClass != WindowHeightSizeClass.COMPACT &&
                        availableHeight >= 560.dp) -> DisplayLayoutProfileType.LANDSCAPE_EXPANDED

                availableHeight >= 460.dp ||
                    (availableWidth >= 880.dp && availableHeight >= 410.dp) ->
                    DisplayLayoutProfileType.LANDSCAPE_MEDIUM

                else -> DisplayLayoutProfileType.LANDSCAPE_COMPACT
            }
        }

        return when {
            widthSizeClass == WindowWidthSizeClass.EXPANDED ||
                minDimension >= 600.dp ||
                availableWidth >= 600.dp -> DisplayLayoutProfileType.PORTRAIT_EXPANDED

            widthSizeClass == WindowWidthSizeClass.MEDIUM ||
                availableWidth >= 420.dp -> DisplayLayoutProfileType.PORTRAIT_MEDIUM

            else -> DisplayLayoutProfileType.PORTRAIT_COMPACT
        }
    }

    /**
     * Einstiegspunkt für die Berechnung des aktiven Portrait- oder Landscape-Layouts.
     */
    fun computeLayout(
        profileType: DisplayLayoutProfileType,
        availableWidth: Dp,
        availableHeight: Dp,
        isScientificExpanded: Boolean = false,
        isCompactDisplay: Boolean = false,
        isLowPerformanceMode: Boolean = false
    ): ComputedDisplayLayout {
        return when (profileType.orientation) {
            LayoutOrientation.PORTRAIT -> computePortraitLayout(
                profileType = profileType,
                availableWidth = availableWidth,
                availableHeight = availableHeight,
                isCompactDisplay = isCompactDisplay,
                isLowPerformanceMode = isLowPerformanceMode
            )
            LayoutOrientation.LANDSCAPE -> computeLandscapeLayout(
                profileType = profileType,
                availableWidth = availableWidth,
                availableHeight = availableHeight,
                isScientificExpanded = isScientificExpanded,
                isLowPerformanceMode = isLowPerformanceMode
            )
        }
    }

    /**
     * Portrait-Profil:
     * - Display oben mit fester, sinnvoller Höhe (120.dp..140.dp, kein Dead Space)
     * - Kompakter Abstand (8.dp..12.dp) zwischen Display und DEG/Scientific-Leiste
     * - Quadratisches Tasten-Grid ohne Abschneiden für den restlichen Bereich
     */
    private fun computePortraitLayout(
        profileType: DisplayLayoutProfileType,
        availableWidth: Dp,
        availableHeight: Dp,
        isCompactDisplay: Boolean,
        isLowPerformanceMode: Boolean
    ): ComputedDisplayLayout {
        val base = getBaseValues(profileType)

        if (isLowPerformanceMode) {
            val fixedDisplayHeight = if (isCompactDisplay) {
                100.dp
            } else {
                base.baseDisplayHeight.coerceIn(120.dp, 140.dp)
            }
            val gridAvailWidth = (minOf(availableWidth, base.containerMaxWidth) - base.horizontalPadding * 2)
                .coerceAtLeast(220.dp)
            val maxMainFitW = (gridAvailWidth - base.baseMainSpacing * 4) / 4f
            val mainBtn = minOf(base.baseMainButtonSize, maxMainFitW)
                .coerceIn(minInteractiveTouchCell - base.baseMainSpacing, base.maxMainButtonSize)
            val maxSciFitW = (gridAvailWidth - base.baseSciSpacing * 5) / 5f
            val sciBtn = minOf(base.baseSciButtonSize, maxSciFitW)
                .coerceIn(minInteractiveTouchCell - base.baseSciSpacing, base.maxSciButtonSize)

            return ComputedDisplayLayout(
                profileType = profileType,
                orientation = LayoutOrientation.PORTRAIT,
                sizeTier = profileType.sizeTier,
                containerMaxWidth = base.containerMaxWidth,
                displayMaxWidth = base.displayMaxWidth,
                displayHeight = fixedDisplayHeight,
                leftPaneWidth = base.displayMaxWidth,
                horizontalPadding = base.horizontalPadding,
                outerVerticalPadding = if (isCompactDisplay) 4.dp else base.outerVerticalPadding,
                displaySectionSpacing = base.displaySectionSpacing.coerceIn(8.dp, 12.dp),
                displayToKeypadSpacing = base.displayToKeypadSpacing,
                mainButtonSize = mainBtn,
                mainSpacing = base.baseMainSpacing,
                sciButtonSize = sciBtn,
                sciSpacing = base.baseSciSpacing,
                interGridSpacing = base.interGridSpacing,
                useTwoColumnLandscape = false,
                isCompactModeBar = false,
                scaleFactor = 1.0f
            )
        }

        val containerMaxWidth = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> (availableWidth * 1.0f).coerceIn(340.dp, 460.dp)
            DisplaySizeTier.MEDIUM -> (availableWidth * 0.96f).coerceIn(420.dp, 540.dp)
            DisplaySizeTier.EXPANDED -> (availableWidth * 0.85f).coerceIn(580.dp, 720.dp)
        }
        val displayMaxWidth = when (profileType.sizeTier) {
            DisplaySizeTier.EXPANDED -> (containerMaxWidth * 0.94f).coerceIn(540.dp, 660.dp)
            else -> containerMaxWidth
        }

        val horizontalPadding = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> (availableWidth * 0.035f).coerceIn(12.dp, 18.dp)
            DisplaySizeTier.MEDIUM -> (availableWidth * 0.038f).coerceIn(16.dp, 22.dp)
            DisplaySizeTier.EXPANDED -> (availableWidth * 0.035f).coerceIn(20.dp, 28.dp)
        }
        val outerVerticalPadding = if (isCompactDisplay) {
            4.dp
        } else {
            when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> (availableHeight * 0.010f).coerceIn(6.dp, 10.dp)
                DisplaySizeTier.MEDIUM -> (availableHeight * 0.012f).coerceIn(8.dp, 12.dp)
                DisplaySizeTier.EXPANDED -> (availableHeight * 0.014f).coerceIn(10.dp, 16.dp)
            }
        }

        // Display-Höhe im Portrait fest und kompakt (120.dp..140.dp ohne IME)
        val displayHeight = if (isCompactDisplay) {
            (availableHeight * 0.22f).coerceIn(92.dp, 112.dp)
        } else {
            when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> (availableHeight * 0.16f).coerceIn(120.dp, 130.dp)
                DisplaySizeTier.MEDIUM -> (availableHeight * 0.16f).coerceIn(126.dp, 136.dp)
                DisplaySizeTier.EXPANDED -> (availableHeight * 0.14f).coerceIn(132.dp, 140.dp)
            }
        }

        // Kompakter Abstand (8.dp..12.dp) zwischen Display und DEG/Scientific-Leiste
        val displaySectionSpacing = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> (availableHeight * 0.012f).coerceIn(8.dp, 10.dp)
            DisplaySizeTier.MEDIUM -> (availableHeight * 0.013f).coerceIn(9.dp, 11.dp)
            DisplaySizeTier.EXPANDED -> (availableHeight * 0.014f).coerceIn(10.dp, 12.dp)
        }

        val mainSpacing = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> (availableWidth * 0.020f).coerceIn(6.dp, 10.dp)
            DisplaySizeTier.MEDIUM -> (availableWidth * 0.020f).coerceIn(8.dp, 12.dp)
            DisplaySizeTier.EXPANDED -> (availableWidth * 0.018f).coerceIn(10.dp, 14.dp)
        }
        val sciSpacing = (mainSpacing * 0.78f).coerceIn(5.dp, 10.dp)
        val interGridSpacing = (mainSpacing * 1.1f).coerceIn(6.dp, 12.dp)

        // Zusammen mit Button-touchPadding (mainSpacing/2) ergibt sich ein Abstand von ~8.dp..12.dp zum Ziffernblock
        val displayToKeypadSpacing = (mainSpacing * 0.6f).coerceIn(4.dp, 8.dp)

        val effectiveContentWidth = (minOf(availableWidth, containerMaxWidth) - horizontalPadding * 2)
            .coerceAtLeast(220.dp)
        val gridAvailWidth = minOf(effectiveContentWidth, displayMaxWidth)
        val modeBarApproxHeight = 36.dp
        val remainingKeypadHeight = (availableHeight - displayHeight - modeBarApproxHeight -
            displaySectionSpacing - displayToKeypadSpacing - outerVerticalPadding * 2)
            .coerceAtLeast(180.dp)

        val maxMainBtnW = (gridAvailWidth - mainSpacing * 4) / 4f
        val maxMainBtnH = (remainingKeypadHeight - mainSpacing * 5) / 5f
        val minMainBtn = (minInteractiveTouchCell - mainSpacing).coerceAtLeast(42.dp)
        val mainButtonSize = minOf(maxMainBtnW, maxMainBtnH).coerceIn(minMainBtn, base.maxMainButtonSize)

        val maxSciBtnW = (gridAvailWidth - sciSpacing * 5) / 5f
        val minSciBtn = (minInteractiveTouchCell - sciSpacing).coerceAtLeast(40.dp)
        val sciButtonSize = maxSciBtnW.coerceIn(minSciBtn, base.maxSciButtonSize)

        val scaleFactor = (availableWidth / base.referenceWidth.coerceAtLeast(1.dp)).coerceIn(0.75f, 1.35f)

        return ComputedDisplayLayout(
            profileType = profileType,
            orientation = LayoutOrientation.PORTRAIT,
            sizeTier = profileType.sizeTier,
            containerMaxWidth = containerMaxWidth,
            displayMaxWidth = displayMaxWidth,
            displayHeight = displayHeight,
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
            useTwoColumnLandscape = false,
            isCompactModeBar = false,
            scaleFactor = scaleFactor
        )
    }

    /**
     * Landscape-Profil:
     * - Zweispaltiges Layout: Links Display + DEG/Scientific-Leiste, rechts Tastenblock (+ Scientific)
     * - Höhe der Tasten richtet sich strikt nach availableHeight, sodass nichts abgeschnitten wird
     *   und kein vertikales Scrollen erforderlich ist.
     */
    private fun computeLandscapeLayout(
        profileType: DisplayLayoutProfileType,
        availableWidth: Dp,
        availableHeight: Dp,
        isScientificExpanded: Boolean,
        isLowPerformanceMode: Boolean
    ): ComputedDisplayLayout {
        val base = getBaseValues(profileType)

        val horizontalPadding = if (isLowPerformanceMode) {
            base.horizontalPadding
        } else {
            when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> (availableWidth * 0.015f).coerceIn(10.dp, 16.dp)
                DisplaySizeTier.MEDIUM -> (availableWidth * 0.018f).coerceIn(14.dp, 20.dp)
                DisplaySizeTier.EXPANDED -> (availableWidth * 0.020f).coerceIn(18.dp, 28.dp)
            }
        }
        val outerVerticalPadding = if (isLowPerformanceMode) {
            base.outerVerticalPadding
        } else {
            when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> (availableHeight * 0.010f).coerceIn(4.dp, 8.dp)
                DisplaySizeTier.MEDIUM -> (availableHeight * 0.014f).coerceIn(6.dp, 10.dp)
                DisplaySizeTier.EXPANDED -> (availableHeight * 0.016f).coerceIn(8.dp, 14.dp)
            }
        }

        val containerMaxWidth = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> availableWidth.coerceAtMost(980.dp)
            DisplaySizeTier.MEDIUM -> availableWidth.coerceAtMost(1080.dp)
            DisplaySizeTier.EXPANDED -> availableWidth.coerceAtMost(1240.dp)
        }
        val usableWidth = (minOf(availableWidth, containerMaxWidth) - horizontalPadding * 2)
            .coerceAtLeast(320.dp)
        val usableHeight = (availableHeight - outerVerticalPadding * 2)
            .coerceAtLeast(240.dp)

        // Zweispaltig, sobald Breite für linkes Display + rechtes Grid reicht
        val minTwoColWidth = if (isScientificExpanded) 660.dp else 560.dp
        val useTwoColumn = usableWidth >= minTwoColWidth

        val paneSpacing = if (isLowPerformanceMode) {
            base.displayToKeypadSpacing
        } else {
            when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> 10.dp
                DisplaySizeTier.MEDIUM -> 14.dp
                DisplaySizeTier.EXPANDED -> 18.dp
            }
        }

        val displaySectionSpacing = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> 8.dp
            DisplaySizeTier.MEDIUM -> 10.dp
            DisplaySizeTier.EXPANDED -> 12.dp
        }

        if (!useTwoColumn) {
            // Kompakter Split-Screen-Fallback: Display oben, Tasten darunter ohne Abschneiden
            val compactDisplayH = (usableHeight * 0.24f).coerceIn(92.dp, 120.dp)
            val modeBarApproxH = 36.dp
            val remainingH = (usableHeight - compactDisplayH - displaySectionSpacing - modeBarApproxH - 8.dp)
                .coerceAtLeast(160.dp)
            val spacing = 4.dp
            val interSpacing = 8.dp
            val rows = if (isScientificExpanded) 6f else 5f
            val colsWidth = if (isScientificExpanded) {
                (usableWidth - interSpacing) / 9f
            } else {
                usableWidth / 4f
            }
            val cellSize = minOf(remainingH / rows, colsWidth)
            val minBtn = (minInteractiveTouchCell - spacing).coerceAtLeast(42.dp)
            val btnSize = (cellSize - spacing).coerceIn(minBtn, 56.dp)

            return ComputedDisplayLayout(
                profileType = profileType,
                orientation = LayoutOrientation.LANDSCAPE,
                sizeTier = profileType.sizeTier,
                containerMaxWidth = containerMaxWidth,
                displayMaxWidth = usableWidth,
                displayHeight = compactDisplayH,
                leftPaneWidth = usableWidth,
                horizontalPadding = horizontalPadding,
                outerVerticalPadding = outerVerticalPadding,
                displaySectionSpacing = displaySectionSpacing,
                displayToKeypadSpacing = 8.dp,
                mainButtonSize = btnSize,
                mainSpacing = spacing,
                sciButtonSize = btnSize,
                sciSpacing = spacing,
                interGridSpacing = interSpacing,
                useTwoColumnLandscape = false,
                isCompactModeBar = usableWidth < 300.dp,
                scaleFactor = if (isLowPerformanceMode) 1.0f else (usableWidth / base.referenceWidth).coerceIn(0.75f, 1.25f)
            )
        }

        val leftPaneWidth = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> if (isScientificExpanded) {
                (usableWidth * 0.30f).coerceIn(220.dp, 256.dp)
            } else {
                (usableWidth * 0.44f).coerceIn(260.dp, 360.dp)
            }
            DisplaySizeTier.MEDIUM -> if (isScientificExpanded) {
                (usableWidth * 0.31f).coerceIn(248.dp, 300.dp)
            } else {
                (usableWidth * 0.44f).coerceIn(280.dp, 400.dp)
            }
            DisplaySizeTier.EXPANDED -> if (isScientificExpanded) {
                (usableWidth * 0.31f).coerceIn(290.dp, 360.dp)
            } else {
                (usableWidth * 0.42f).coerceIn(340.dp, 440.dp)
            }
        }

        val rightPaneWidth = (usableWidth - leftPaneWidth - paneSpacing).coerceAtLeast(220.dp)

        // Display-Höhe links unabhängig vom Tastatur-Fokus/IME stabil halten
        val maxLandscapeDisplayH = when (profileType.sizeTier) {
            DisplaySizeTier.COMPACT -> 190.dp
            DisplaySizeTier.MEDIUM -> 210.dp
            DisplaySizeTier.EXPANDED -> 240.dp
        }
        val maxAllowedByPane = (usableHeight - displaySectionSpacing - 44.dp).coerceAtLeast(112.dp)
        val displayHeight = if (isLowPerformanceMode) {
            minOf(base.baseDisplayHeight, maxAllowedByPane).coerceIn(112.dp, maxLandscapeDisplayH)
        } else {
            (usableHeight * 0.54f).coerceIn(112.dp, minOf(maxLandscapeDisplayH, maxAllowedByPane))
        }

        val mainSpacing: Dp
        val sciSpacing: Dp
        val interGridSpacing: Dp
        val mainButtonSize: Dp
        val sciButtonSize: Dp

        if (isScientificExpanded) {
            sciSpacing = when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> 4.dp
                DisplaySizeTier.MEDIUM -> 6.dp
                DisplaySizeTier.EXPANDED -> 8.dp
            }
            mainSpacing = sciSpacing
            interGridSpacing = when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> 8.dp
                DisplaySizeTier.MEDIUM -> 12.dp
                DisplaySizeTier.EXPANDED -> 14.dp
            }

            // 6 Reihen Scientific & 5 Reihen Main nebeneinander (9 Spalten): strikt an usableHeight anpassen
            val maxCellFromHeight = usableHeight / 6f
            val maxCellFromWidth = (rightPaneWidth - interGridSpacing) / 9f
            val targetCell = minOf(maxCellFromHeight, maxCellFromWidth)
            val minTouchButton = (minInteractiveTouchCell - sciSpacing).coerceAtLeast(42.dp)
            val computedBtn = if (isLowPerformanceMode) {
                minOf(base.baseSciButtonSize, targetCell - sciSpacing)
            } else {
                targetCell - sciSpacing
            }.coerceIn(minTouchButton, base.maxSciButtonSize)

            sciButtonSize = computedBtn
            mainButtonSize = computedBtn
        } else {
            mainSpacing = when (profileType.sizeTier) {
                DisplaySizeTier.COMPACT -> 4.dp
                DisplaySizeTier.MEDIUM -> 6.dp
                DisplaySizeTier.EXPANDED -> 10.dp
            }
            sciSpacing = base.baseSciSpacing
            interGridSpacing = base.interGridSpacing

            // 5 Reihen Ziffernblock: strikt an usableHeight anpassen, kein Abschneiden
            val maxCellFromHeight = usableHeight / 5f
            val maxCellFromWidth = rightPaneWidth / 4f
            val targetCell = minOf(maxCellFromHeight, maxCellFromWidth)
            val minTouchButton = (minInteractiveTouchCell - mainSpacing).coerceAtLeast(42.dp)
            mainButtonSize = if (isLowPerformanceMode) {
                minOf(base.baseMainButtonSize, targetCell - mainSpacing)
            } else {
                targetCell - mainSpacing
            }.coerceIn(minTouchButton, base.maxMainButtonSize)
            sciButtonSize = base.baseSciButtonSize
        }

        val scaleFactor = if (isLowPerformanceMode) {
            1.0f
        } else {
            (availableWidth / base.referenceWidth.coerceAtLeast(1.dp)).coerceIn(0.75f, 1.30f)
        }

        return ComputedDisplayLayout(
            profileType = profileType,
            orientation = LayoutOrientation.LANDSCAPE,
            sizeTier = profileType.sizeTier,
            containerMaxWidth = containerMaxWidth,
            displayMaxWidth = leftPaneWidth,
            displayHeight = displayHeight,
            leftPaneWidth = leftPaneWidth,
            horizontalPadding = horizontalPadding,
            outerVerticalPadding = outerVerticalPadding,
            displaySectionSpacing = displaySectionSpacing,
            displayToKeypadSpacing = paneSpacing,
            mainButtonSize = mainButtonSize,
            mainSpacing = mainSpacing,
            sciButtonSize = sciButtonSize,
            sciSpacing = sciSpacing,
            interGridSpacing = interGridSpacing,
            useTwoColumnLandscape = true,
            isCompactModeBar = leftPaneWidth < 276.dp,
            scaleFactor = scaleFactor
        )
    }
}
