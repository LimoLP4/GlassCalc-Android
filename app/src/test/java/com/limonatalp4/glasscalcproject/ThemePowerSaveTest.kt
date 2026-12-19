package com.limonatalp4.glasscalcproject

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.model.AccentColorOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.ui.components.ButtonType
import com.limonatalp4.glasscalcproject.ui.components.DisplayVisualColors
import com.limonatalp4.glasscalcproject.ui.components.GlassCalculatorButton
import com.limonatalp4.glasscalcproject.ui.components.resolveButtonVisualColors
import com.limonatalp4.glasscalcproject.ui.components.resolveDisplayVisualColors
import com.limonatalp4.glasscalcproject.ui.theme.DarkPrimaryBlue
import com.limonatalp4.glasscalcproject.ui.theme.GlassCalcTheme
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.PrimaryBlue
import com.limonatalp4.glasscalcproject.ui.theme.calculateContrastContentColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemePowerSaveTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun automaticThemeReactsDynamicallyToPowerSaveModeBroadcast() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(false)

        var latestIsTiefschwarz = false
        var latestIsDark = false
        var latestBgColor = Color.Unspecified
        var latestCardBgColor = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.AUTOMATIC) {
                val glassProps = LocalGlassProperties.current
                val colorScheme = MaterialTheme.colorScheme
                latestIsTiefschwarz = glassProps.isTiefschwarz
                latestIsDark = glassProps.isDark
                latestBgColor = colorScheme.background
                latestCardBgColor = glassProps.cardBackground
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(latestIsTiefschwarz)

        // Enable Power Saver Mode and broadcast system change
        shadowPowerManager.setIsPowerSaveMode(true)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertTrue(latestIsTiefschwarz)
        assertTrue(latestIsDark)
        assertEquals(Color.Black, latestBgColor)
        assertEquals(Color.Black, latestCardBgColor)

        // Disable Power Saver Mode and verify fallback away from Tiefschwarz
        shadowPowerManager.setIsPowerSaveMode(false)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse(latestIsTiefschwarz)
    }

    @Test
    @Config(sdk = [35], qualifiers = "night")
    fun automaticThemeReturnsToStandardDarkWhenPowerSaveModeIsDisabledInDarkSystemMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(false)

        var latestIsTiefschwarz = true
        var latestIsDark = false
        var latestBgColor = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.AUTOMATIC) {
                val glassProps = LocalGlassProperties.current
                val colorScheme = MaterialTheme.colorScheme
                latestIsTiefschwarz = glassProps.isTiefschwarz
                latestIsDark = glassProps.isDark
                latestBgColor = colorScheme.background
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(latestIsTiefschwarz)
        assertTrue(latestIsDark)
        assertEquals(Color(0xFF1A1C1E), latestBgColor)

        // Enable Power Save -> AMOLED (Tiefschwarz)
        shadowPowerManager.setIsPowerSaveMode(true)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertTrue(latestIsTiefschwarz)
        assertEquals(Color.Black, latestBgColor)

        // Disable Power Save -> immediately back to Standard Dark
        shadowPowerManager.setIsPowerSaveMode(false)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse(latestIsTiefschwarz)
        assertTrue(latestIsDark)
        assertEquals(Color(0xFF1A1C1E), latestBgColor)
    }

    @Test
    fun calculatorViewModelReactsBidirectionallyToPowerSaveBroadcast() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val powerManager = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(false)

        val viewModel = com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel(app)
        assertFalse(viewModel.isPowerSaveMode.value)

        shadowPowerManager.setIsPowerSaveMode(true)
        app.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue(viewModel.isPowerSaveMode.value)

        shadowPowerManager.setIsPowerSaveMode(false)
        app.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(viewModel.isPowerSaveMode.value)
    }

    @Test
    fun materialYouDoesNotSwitchToTiefschwarzWhenPowerSaverTogglesOnAndOff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(false)

        var latestIsTiefschwarz = false
        var latestIsMaterialYou = false

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.MATERIAL_YOU, simulatedApiLevel = 35) {
                val glassProps = LocalGlassProperties.current
                latestIsTiefschwarz = glassProps.isTiefschwarz
                latestIsMaterialYou = glassProps.isMaterialYou
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(latestIsTiefschwarz)
        assertTrue(latestIsMaterialYou)

        shadowPowerManager.setIsPowerSaveMode(true)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse("Material You must never switch to Tiefschwarz on Power Saver", latestIsTiefschwarz)
        assertTrue(latestIsMaterialYou)

        shadowPowerManager.setIsPowerSaveMode(false)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse(latestIsTiefschwarz)
        assertTrue(latestIsMaterialYou)
    }

    @Test
    fun manualWhiteThemeDoesNotSwitchToTiefschwarzWhenPowerSaverIsActive() {
        var isWhiteModeTiefschwarz = true

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE, powerSaveModeOverride = true) {
                isWhiteModeTiefschwarz = LocalGlassProperties.current.isTiefschwarz
            }
        }
        composeTestRule.waitForIdle()
        assertFalse(isWhiteModeTiefschwarz)
    }

    @Test
    fun manualStandardDarkThemeDoesNotSwitchToTiefschwarzWhenPowerSaverIsActive() {
        var isStandardDarkTiefschwarz = true

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.STANDARD_DARK, powerSaveModeOverride = true) {
                isStandardDarkTiefschwarz = LocalGlassProperties.current.isTiefschwarz
            }
        }
        composeTestRule.waitForIdle()
        assertFalse(isStandardDarkTiefschwarz)
    }

    @Test
    fun manualAmoledThemeRemainsUnchangedWhenPowerSaverTogglesOnAndOff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(true)

        var latestIsTiefschwarz = false
        var latestBgColor = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.DARK_MODE) {
                latestIsTiefschwarz = LocalGlassProperties.current.isTiefschwarz
                latestBgColor = MaterialTheme.colorScheme.background
            }
        }

        composeTestRule.waitForIdle()
        assertTrue(latestIsTiefschwarz)
        assertEquals(Color.Black, latestBgColor)

        // Power Save OFF must keep manual AMOLED intact
        shadowPowerManager.setIsPowerSaveMode(false)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertTrue(latestIsTiefschwarz)
        assertEquals(Color.Black, latestBgColor)

        // Power Save ON again must still keep manual AMOLED intact
        shadowPowerManager.setIsPowerSaveMode(true)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertTrue(latestIsTiefschwarz)
        assertEquals(Color.Black, latestBgColor)
    }

    @Test
    fun manualStandardDarkThemeRemainsUnchangedWhenPowerSaverTogglesOnAndOff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(false)

        var latestIsTiefschwarz = true
        var latestBgColor = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.STANDARD_DARK) {
                latestIsTiefschwarz = LocalGlassProperties.current.isTiefschwarz
                latestBgColor = MaterialTheme.colorScheme.background
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(latestIsTiefschwarz)
        assertEquals(Color(0xFF1A1C1E), latestBgColor)

        shadowPowerManager.setIsPowerSaveMode(true)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse(latestIsTiefschwarz)
        assertEquals(Color(0xFF1A1C1E), latestBgColor)

        shadowPowerManager.setIsPowerSaveMode(false)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse(latestIsTiefschwarz)
        assertEquals(Color(0xFF1A1C1E), latestBgColor)
    }

    @Test
    fun manualWhiteThemeRemainsUnchangedWhenPowerSaverTogglesOnAndOff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPowerManager = Shadows.shadowOf(powerManager)
        shadowPowerManager.setIsPowerSaveMode(false)

        var latestIsTiefschwarz = true
        var latestIsDark = true

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE) {
                val props = LocalGlassProperties.current
                latestIsTiefschwarz = props.isTiefschwarz
                latestIsDark = props.isDark
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(latestIsTiefschwarz)
        assertFalse(latestIsDark)

        shadowPowerManager.setIsPowerSaveMode(true)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertFalse(latestIsTiefschwarz)
        assertFalse(latestIsDark)
    }

    @Test
    fun customAccentColorOverridesNonMaterialYouThemesWithAccessibleContrast() {
        val customPurple = AccentColorOption.PURPLE.colorArgb!!

        var defaultLightPrimary = Color.Unspecified
        var customLightPrimary = Color.Unspecified
        var customLightOnPrimary = Color.Unspecified
        var customLightContainer = Color.Unspecified
        var customLightOnContainer = Color.Unspecified

        var defaultDarkPrimary = Color.Unspecified
        var customDarkPrimary = Color.Unspecified
        var customDarkOnPrimary = Color.Unspecified
        var customAmoledPrimary = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = null) {
                defaultLightPrimary = MaterialTheme.colorScheme.primary
            }
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = customPurple) {
                customLightPrimary = MaterialTheme.colorScheme.primary
                customLightOnPrimary = MaterialTheme.colorScheme.onPrimary
                customLightContainer = MaterialTheme.colorScheme.primaryContainer
                customLightOnContainer = MaterialTheme.colorScheme.onPrimaryContainer
            }
            GlassCalcTheme(selectedTheme = AppTheme.STANDARD_DARK, customAccentColorArgb = null) {
                defaultDarkPrimary = MaterialTheme.colorScheme.primary
            }
            GlassCalcTheme(selectedTheme = AppTheme.STANDARD_DARK, customAccentColorArgb = customPurple) {
                customDarkPrimary = MaterialTheme.colorScheme.primary
                customDarkOnPrimary = MaterialTheme.colorScheme.onPrimary
            }
            GlassCalcTheme(selectedTheme = AppTheme.DARK_MODE, customAccentColorArgb = customPurple) {
                customAmoledPrimary = MaterialTheme.colorScheme.primary
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(PrimaryBlue, defaultLightPrimary)
        assertEquals(DarkPrimaryBlue, defaultDarkPrimary)
        assertNotEquals(defaultLightPrimary, customLightPrimary)
        assertNotEquals(defaultDarkPrimary, customDarkPrimary)
        assertEquals(customDarkPrimary, customAmoledPrimary)

        assertTrue(
            ColorUtils.calculateContrast(customLightOnPrimary.toArgb(), customLightPrimary.toArgb()) >= 4.5
        )
        assertTrue(
            ColorUtils.calculateContrast(customLightOnContainer.toArgb(), customLightContainer.toArgb()) >= 4.5
        )
        assertTrue(
            ColorUtils.calculateContrast(customDarkOnPrimary.toArgb(), customDarkPrimary.toArgb()) >= 4.5
        )
    }

    @Test
    fun materialYouThemeIgnoresCustomAccentColor() {
        val customCoral = AccentColorOption.CORAL.colorArgb!!
        var materialYouDefaultPrimary = Color.Unspecified
        var materialYouWithCustomPrimary = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(
                selectedTheme = AppTheme.MATERIAL_YOU,
                simulatedApiLevel = 35,
                customAccentColorArgb = null
            ) {
                materialYouDefaultPrimary = MaterialTheme.colorScheme.primary
            }
            GlassCalcTheme(
                selectedTheme = AppTheme.MATERIAL_YOU,
                simulatedApiLevel = 35,
                customAccentColorArgb = customCoral
            ) {
                materialYouWithCustomPrimary = MaterialTheme.colorScheme.primary
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(materialYouDefaultPrimary, materialYouWithCustomPrimary)
    }

    @Test
    fun calculateContrastContentColorPicksDarkForLightAndLightForDarkLuminance() {
        assertEquals(Color.Black, calculateContrastContentColor(Color(0xFFFFFFFF)))
        assertEquals(Color.Black, calculateContrastContentColor(Color(0xFFFFF59D)))
        assertEquals(Color.Black, calculateContrastContentColor(Color(0xFF80DEEA)))

        assertEquals(Color.White, calculateContrastContentColor(Color(0xFF000000)))
        assertEquals(Color.White, calculateContrastContentColor(Color(0xFF1A237E)))
        assertEquals(Color.White, calculateContrastContentColor(Color(0xFF4F46E5)))
    }

    @Test
    fun customAccentButtonTextContrastAdaptsToLightAndDarkAccentsAcrossThemes() {
        val lightYellowAccent = 0xFFFFF59D.toInt() // luminance > 0.5
        val pureWhiteAccent = 0xFFFFFFFF.toInt()   // luminance == 1.0
        val darkNavyAccent = 0xFF1A237E.toInt()    // luminance < 0.05
        val pureBlackAccent = 0xFF000000.toInt()   // luminance == 0.0

        val accentTypes = listOf(ButtonType.ACTION_CLEAR, ButtonType.OPERATOR, ButtonType.EQUALS)
        val capturedScenarios = mutableListOf<Triple<List<com.limonatalp4.glasscalcproject.ui.components.ButtonVisualColors>, Color, Boolean>>()

        composeTestRule.setContent {
            val themeCases = listOf(
                AppTheme.DARK_MODE to lightYellowAccent,
                AppTheme.WHITE_MODE to pureWhiteAccent,
                AppTheme.WHITE_MODE to darkNavyAccent,
                AppTheme.DARK_MODE to pureBlackAccent
            )
            themeCases.forEach { (theme, accentArgb) ->
                GlassCalcTheme(selectedTheme = theme, customAccentColorArgb = accentArgb) {
                    val props = LocalGlassProperties.current
                    val cs = MaterialTheme.colorScheme
                    val results = accentTypes.map { type ->
                        resolveButtonVisualColors(
                            type = type,
                            customAccentColor = props.customAccentColor,
                            primaryColor = cs.primary,
                            onPrimaryColor = cs.onPrimary,
                            primaryContainerColor = cs.primaryContainer,
                            onPrimaryContainerColor = cs.onPrimaryContainer,
                            tertiaryContainerColor = cs.tertiaryContainer,
                            onTertiaryContainerColor = cs.onTertiaryContainer,
                            surfaceVariantColor = cs.surfaceVariant,
                            screenBackgroundColor = cs.background,
                            buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                            isTiefschwarz = props.isTiefschwarz,
                            isDark = props.isDark
                        )
                    }
                    val numberColors = resolveButtonVisualColors(
                        type = ButtonType.NUMBER,
                        customAccentColor = props.customAccentColor,
                        primaryColor = cs.primary,
                        onPrimaryColor = cs.onPrimary,
                        primaryContainerColor = cs.primaryContainer,
                        onPrimaryContainerColor = cs.onPrimaryContainer,
                        tertiaryContainerColor = cs.tertiaryContainer,
                        onTertiaryContainerColor = cs.onTertiaryContainer,
                        surfaceVariantColor = cs.surfaceVariant,
                        screenBackgroundColor = cs.background,
                        buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                        isTiefschwarz = props.isTiefschwarz,
                        isDark = props.isDark
                    )
                    assertEquals(cs.primary, numberColors.contentColor)
                    val expectedFillBase = if (props.isTiefschwarz) cs.primaryContainer else cs.primary
                    capturedScenarios += Triple(results, expectedFillBase, props.isTiefschwarz)
                    if (theme == AppTheme.DARK_MODE && accentArgb == lightYellowAccent) {
                        GlassCalculatorButton(text = "AC", type = ButtonType.ACTION_CLEAR, onClick = {})
                        GlassCalculatorButton(text = "+", type = ButtonType.OPERATOR, onClick = {})
                        GlassCalculatorButton(text = "=", type = ButtonType.EQUALS, onClick = {})
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        capturedScenarios.forEach { (results, expectedFillBase, _) ->
            val first = results.first()
            results.forEach { visual ->
                // AC, DEL, operators and '=' must share the exact same glassy accent colors
                assertEquals(first, visual)
                assertEquals(expectedFillBase.red, visual.topColor.red, 0.001f)
                assertEquals(expectedFillBase.green, visual.topColor.green, 0.001f)
                assertEquals(expectedFillBase.blue, visual.topColor.blue, 0.001f)
                assertTrue(
                    "Accent keypad buttons should balance accent boldness with glass translucency (alpha=${visual.topColor.alpha})",
                    visual.topColor.alpha in 0.50f..0.88f
                )
                assertTrue(
                    ColorUtils.calculateContrast(
                        visual.contentColor.toArgb(),
                        visual.effectiveBackground.toArgb()
                    ) >= 4.5
                )
            }
        }
    }

    @Test
    fun amoledButtonsToneDownGlareWhileMaintainingDistinctionAndContrast() {
        var numberColors: com.limonatalp4.glasscalcproject.ui.components.ButtonVisualColors? = null
        var operatorColors: com.limonatalp4.glasscalcproject.ui.components.ButtonVisualColors? = null
        var functionColors: com.limonatalp4.glasscalcproject.ui.components.ButtonVisualColors? = null
        var equalsColors: com.limonatalp4.glasscalcproject.ui.components.ButtonVisualColors? = null

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.DARK_MODE) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                assertTrue(props.isTiefschwarz)

                fun resolve(type: ButtonType) = resolveButtonVisualColors(
                    type = type,
                    customAccentColor = props.customAccentColor,
                    primaryColor = cs.primary,
                    onPrimaryColor = cs.onPrimary,
                    primaryContainerColor = cs.primaryContainer,
                    onPrimaryContainerColor = cs.onPrimaryContainer,
                    tertiaryContainerColor = cs.tertiaryContainer,
                    onTertiaryContainerColor = cs.onTertiaryContainer,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isTiefschwarz = props.isTiefschwarz
                )

                numberColors = resolve(ButtonType.NUMBER)
                operatorColors = resolve(ButtonType.OPERATOR)
                functionColors = resolve(ButtonType.FUNCTION)
                equalsColors = resolve(ButtonType.EQUALS)
            }
        }
        composeTestRule.waitForIdle()

        val allButtons = listOf(
            numberColors!!,
            operatorColors!!,
            functionColors!!,
            equalsColors!!
        )
        allButtons.forEach { visual ->
            // Must stand out from pure black (#000000) yet avoid glaring high luminance
            assertTrue(visual.effectiveBackground.toArgb() != android.graphics.Color.BLACK)
            assertTrue(
                "AMOLED button fill should stay toned down: lum=${ColorUtils.calculateLuminance(visual.effectiveBackground.toArgb())}",
                ColorUtils.calculateLuminance(visual.effectiveBackground.toArgb()) < 0.25
            )
            assertTrue(
                "AMOLED button text must maintain >= 4.5 contrast",
                ColorUtils.calculateContrast(
                    visual.contentColor.toArgb(),
                    visual.effectiveBackground.toArgb()
                ) >= 4.5
            )
        }
    }

    @Test
    fun displayGlassStyleRespectsAllThemeModesAndContrast() {
        var amoledDisplay: DisplayVisualColors? = null
        var standardDarkDisplay: DisplayVisualColors? = null
        var lightDisplay: DisplayVisualColors? = null
        var materialYouDisplay: DisplayVisualColors? = null
        var materialYouWithCustomDisplay: DisplayVisualColors? = null
        var lightBrightAccentDisplay: DisplayVisualColors? = null

        var standardDarkPrimary = Color.Unspecified
        var lightPrimary = Color.Unspecified
        var materialYouPrimary = Color.Unspecified

        composeTestRule.setContent {
            GlassCalcTheme(selectedTheme = AppTheme.DARK_MODE) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                amoledDisplay = resolveDisplayVisualColors(
                    effectiveAccentColor = props.effectiveAccentColor,
                    primaryColor = cs.primary,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isDark = props.isDark,
                    isTiefschwarz = props.isTiefschwarz,
                    isMaterialYou = props.isMaterialYou
                )
            }
            GlassCalcTheme(selectedTheme = AppTheme.STANDARD_DARK) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                standardDarkPrimary = cs.primary
                standardDarkDisplay = resolveDisplayVisualColors(
                    effectiveAccentColor = props.effectiveAccentColor,
                    primaryColor = cs.primary,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isDark = props.isDark,
                    isTiefschwarz = props.isTiefschwarz,
                    isMaterialYou = props.isMaterialYou
                )
            }
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                lightPrimary = cs.primary
                lightDisplay = resolveDisplayVisualColors(
                    effectiveAccentColor = props.effectiveAccentColor,
                    primaryColor = cs.primary,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isDark = props.isDark,
                    isTiefschwarz = props.isTiefschwarz,
                    isMaterialYou = props.isMaterialYou
                )
            }
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = 0xFFFFFFFF.toInt()) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                lightBrightAccentDisplay = resolveDisplayVisualColors(
                    effectiveAccentColor = props.effectiveAccentColor,
                    primaryColor = cs.primary,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isDark = props.isDark,
                    isTiefschwarz = props.isTiefschwarz,
                    isMaterialYou = props.isMaterialYou
                )
            }
            GlassCalcTheme(selectedTheme = AppTheme.MATERIAL_YOU, simulatedApiLevel = 35) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                materialYouPrimary = cs.primary
                materialYouDisplay = resolveDisplayVisualColors(
                    effectiveAccentColor = props.effectiveAccentColor,
                    primaryColor = cs.primary,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isDark = props.isDark,
                    isTiefschwarz = props.isTiefschwarz,
                    isMaterialYou = props.isMaterialYou
                )
            }
            GlassCalcTheme(
                selectedTheme = AppTheme.MATERIAL_YOU,
                simulatedApiLevel = 35,
                customAccentColorArgb = AccentColorOption.CORAL.colorArgb
            ) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                materialYouWithCustomDisplay = resolveDisplayVisualColors(
                    effectiveAccentColor = props.effectiveAccentColor,
                    primaryColor = cs.primary,
                    surfaceVariantColor = cs.surfaceVariant,
                    screenBackgroundColor = cs.background,
                    buttonBackgroundAlpha = props.buttonBackgroundAlpha,
                    isDark = props.isDark,
                    isTiefschwarz = props.isTiefschwarz,
                    isMaterialYou = props.isMaterialYou
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tiefschwarz preserves pure OLED black and omits diagonal sheen
        assertEquals(Color.Black, amoledDisplay!!.surfaceBaseColor)
        assertEquals(Color.Black, amoledDisplay!!.effectiveBackground)
        assertEquals(0f, amoledDisplay!!.sheenTopAlpha, 0.0001f)

        // Standard Dark & Light remain genuinely translucent while keeping result contrast >= 4.5
        assertEquals(Color.Transparent, standardDarkDisplay!!.surfaceBaseColor)
        assertTrue(standardDarkDisplay!!.topColor.alpha in 0.15f..0.35f)
        assertTrue(
            ColorUtils.calculateContrast(
                standardDarkPrimary.toArgb(),
                standardDarkDisplay!!.effectiveBackground.toArgb()
            ) >= 4.5
        )

        assertTrue(lightDisplay!!.topColor.alpha in 0.40f..0.65f)
        assertTrue(
            ColorUtils.calculateContrast(
                lightPrimary.toArgb(),
                lightDisplay!!.effectiveBackground.toArgb()
            ) >= 4.5
        )

        // Pale custom accents on Light mode must still produce visible darkened borders
        assertTrue(
            ColorUtils.calculateContrast(
                lightBrightAccentDisplay!!.borderMidColor.toArgb(),
                lightBrightAccentDisplay!!.effectiveBackground.toArgb()
            ) >= 1.15
        )

        // Material You uses Monet colors and ignores custom accent override
        assertEquals(materialYouDisplay, materialYouWithCustomDisplay)
        assertTrue(
            ColorUtils.calculateContrast(
                materialYouPrimary.toArgb(),
                materialYouDisplay!!.effectiveBackground.toArgb()
            ) >= 4.5
        )
    }
}

