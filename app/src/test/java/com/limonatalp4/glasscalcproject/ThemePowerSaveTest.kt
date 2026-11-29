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
import com.limonatalp4.glasscalcproject.ui.components.GlassCalculatorButton
import com.limonatalp4.glasscalcproject.ui.components.resolveButtonVisualColors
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
        val lightDarkResults = mutableListOf<Pair<Color, Color>>()
        val lightWhiteResults = mutableListOf<Pair<Color, Color>>()
        val darkNavyResults = mutableListOf<Pair<Color, Color>>()
        val darkBlackResults = mutableListOf<Pair<Color, Color>>()

        composeTestRule.setContent {
            // Light yellow accent in DARK_MODE
            GlassCalcTheme(selectedTheme = AppTheme.DARK_MODE, customAccentColorArgb = lightYellowAccent) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                accentTypes.forEach { type ->
                    val colors = resolveButtonVisualColors(
                        type = type,
                        customAccentColor = props.customAccentColor,
                        primaryColor = cs.primary,
                        primaryContainerColor = cs.primaryContainer,
                        onPrimaryContainerColor = cs.onPrimaryContainer,
                        tertiaryContainerColor = cs.tertiaryContainer,
                        onTertiaryContainerColor = cs.onTertiaryContainer,
                        surfaceVariantColor = cs.surfaceVariant,
                        screenBackgroundColor = cs.background,
                        buttonBackgroundAlpha = props.buttonBackgroundAlpha
                    )
                    lightDarkResults += colors.contentColor to colors.effectiveBackground
                }
                GlassCalculatorButton(text = "AC", type = ButtonType.ACTION_CLEAR, onClick = {})
                GlassCalculatorButton(text = "+", type = ButtonType.OPERATOR, onClick = {})
                GlassCalculatorButton(text = "=", type = ButtonType.EQUALS, onClick = {})
            }

            // Pure white accent in WHITE_MODE
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = pureWhiteAccent) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                accentTypes.forEach { type ->
                    val colors = resolveButtonVisualColors(
                        type = type,
                        customAccentColor = props.customAccentColor,
                        primaryColor = cs.primary,
                        primaryContainerColor = cs.primaryContainer,
                        onPrimaryContainerColor = cs.onPrimaryContainer,
                        tertiaryContainerColor = cs.tertiaryContainer,
                        onTertiaryContainerColor = cs.onTertiaryContainer,
                        surfaceVariantColor = cs.surfaceVariant,
                        screenBackgroundColor = cs.background,
                        buttonBackgroundAlpha = props.buttonBackgroundAlpha
                    )
                    lightWhiteResults += colors.contentColor to colors.effectiveBackground
                }
            }

            // Dark navy accent in WHITE_MODE
            GlassCalcTheme(selectedTheme = AppTheme.WHITE_MODE, customAccentColorArgb = darkNavyAccent) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                accentTypes.forEach { type ->
                    val colors = resolveButtonVisualColors(
                        type = type,
                        customAccentColor = props.customAccentColor,
                        primaryColor = cs.primary,
                        primaryContainerColor = cs.primaryContainer,
                        onPrimaryContainerColor = cs.onPrimaryContainer,
                        tertiaryContainerColor = cs.tertiaryContainer,
                        onTertiaryContainerColor = cs.onTertiaryContainer,
                        surfaceVariantColor = cs.surfaceVariant,
                        screenBackgroundColor = cs.background,
                        buttonBackgroundAlpha = props.buttonBackgroundAlpha
                    )
                    darkNavyResults += colors.contentColor to colors.effectiveBackground
                }
            }

            // Pure black accent in DARK_MODE
            GlassCalcTheme(selectedTheme = AppTheme.DARK_MODE, customAccentColorArgb = pureBlackAccent) {
                val props = LocalGlassProperties.current
                val cs = MaterialTheme.colorScheme
                accentTypes.forEach { type ->
                    val colors = resolveButtonVisualColors(
                        type = type,
                        customAccentColor = props.customAccentColor,
                        primaryColor = cs.primary,
                        primaryContainerColor = cs.primaryContainer,
                        onPrimaryContainerColor = cs.onPrimaryContainer,
                        tertiaryContainerColor = cs.tertiaryContainer,
                        onTertiaryContainerColor = cs.onTertiaryContainer,
                        surfaceVariantColor = cs.surfaceVariant,
                        screenBackgroundColor = cs.background,
                        buttonBackgroundAlpha = props.buttonBackgroundAlpha
                    )
                    darkBlackResults += colors.contentColor to colors.effectiveBackground
                }
            }
        }
        composeTestRule.waitForIdle()

        lightDarkResults.forEach { (textColor, bgColor) ->
            assertEquals(Color.Black, textColor)
            assertTrue(ColorUtils.calculateContrast(textColor.toArgb(), bgColor.toArgb()) >= 4.5)
        }
        lightWhiteResults.forEach { (textColor, bgColor) ->
            assertEquals(Color.Black, textColor)
            assertTrue(ColorUtils.calculateContrast(textColor.toArgb(), bgColor.toArgb()) >= 4.5)
        }
        darkNavyResults.forEach { (textColor, bgColor) ->
            assertEquals(Color.White, textColor)
            assertTrue(ColorUtils.calculateContrast(textColor.toArgb(), bgColor.toArgb()) >= 4.5)
        }
        darkBlackResults.forEach { (textColor, bgColor) ->
            assertEquals(Color.White, textColor)
            assertTrue(ColorUtils.calculateContrast(textColor.toArgb(), bgColor.toArgb()) >= 4.5)
        }
    }
}

