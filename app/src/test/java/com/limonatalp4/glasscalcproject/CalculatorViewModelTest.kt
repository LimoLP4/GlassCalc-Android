package com.limonatalp4.glasscalcproject

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.model.AccentColorOption
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterApiService
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.domain.converter.UnitConverter
import com.limonatalp4.glasscalcproject.ui.util.AppIconManager
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalculatorViewModelTest {

    @Before
    fun setUp() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        prefs.resetAll()
        com.limonatalp4.glasscalcproject.data.repository.HistoryRepository(app, prefs).clearHistory()
        AppIconManager.applyAppIcon(app, AppIconOption.CLASSIC)
    }

    @After
    fun tearDown() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        prefs.resetAll()
        com.limonatalp4.glasscalcproject.data.repository.HistoryRepository(app, prefs).clearHistory()
        AppIconManager.applyAppIcon(app, AppIconOption.CLASSIC)
    }

    private fun waitUntil(timeoutMs: Long = 8000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not satisfied within ${timeoutMs}ms", condition())
    }

    @Test
    fun testUnicodeMinusLivePreviewAndChainingAfterEquals() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        // Live preview with Unicode minus '−'
        vm.onCharacterInput("5")
        vm.onCharacterInput("−")
        vm.onCharacterInput("2")
        waitUntil { vm.result.value == "3" }
        assertEquals("3", vm.result.value)

        // Evaluate '=' then chain with Unicode '−'
        vm.onEquals()
        waitUntil { vm.history.value.isNotEmpty() && vm.result.value == "3" }

        vm.onCharacterInput("−")
        vm.onCharacterInput("1")
        assertEquals("3−1", vm.expression.value)
        waitUntil { vm.result.value == "2" }
        assertEquals("2", vm.result.value)
    }

    @Test
    fun testToggleAngleModeUsesFreshModeAndResetClearsGraphLock() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        // Default is DEG: sin(90) == 1
        assertEquals(AngleMode.DEG, vm.angleMode.value)
        vm.onDirectExpressionChange("sin(90)", 7)
        waitUntil { vm.result.value == "1" }
        assertEquals("1", vm.result.value)

        // Toggle to RAD: sin(90) != 1 (~0.89399666)
        vm.toggleAngleMode()
        waitUntil { vm.angleMode.value == AngleMode.RAD && vm.result.value != "1" }
        assertEquals(AngleMode.RAD, vm.angleMode.value)
        assertTrue(vm.result.value != "1")

        // Graph lock resets on resetApp()
        vm.setGraphLocked(true)
        assertTrue(vm.isGraphLocked.value)
        vm.resetApp()
        waitUntil {
            !vm.isGraphLocked.value &&
                vm.expression.value.isEmpty() &&
                vm.result.value == "0"
        }
        assertFalse(vm.isGraphLocked.value)
        assertEquals("", vm.expression.value)
        assertEquals("0", vm.result.value)
    }

    @Test
    fun testSetAppIconSwitchesLauncherAliasInBackgroundAndPersistsUntilReset() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = app.packageManager
        val vm = CalculatorViewModel(app)

        assertEquals(AppIconOption.CLASSIC, vm.currentAppIcon.value)

        // Foreground selection updates UI state immediately without killing/restarting foreground alias
        vm.setAppIcon(AppIconOption.MATERIAL_YOU)
        waitUntil { vm.currentAppIcon.value == AppIconOption.MATERIAL_YOU }
        val classicBeforeBackground = pm.getComponentEnabledSetting(
            ComponentName(app, AppIconOption.CLASSIC.aliasClassName)
        )
        assertTrue(
            classicBeforeBackground == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                classicBeforeBackground == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        )
        assertTrue(
            pm.getComponentEnabledSetting(
                ComponentName(app, AppIconOption.MATERIAL_YOU.aliasClassName)
            ) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        )

        // Moving to background (onAppStop) applies the PackageManager alias change asynchronously
        vm.onAppStop()
        waitUntil {
            vm.currentAppIcon.value == AppIconOption.MATERIAL_YOU &&
                pm.getComponentEnabledSetting(
                    ComponentName(app, AppIconOption.MATERIAL_YOU.aliasClassName)
                ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
                AppIconOption.entries.filter { it != AppIconOption.MATERIAL_YOU }.all { otherOption ->
                    pm.getComponentEnabledSetting(
                        ComponentName(app, otherOption.aliasClassName)
                    ) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
        }

        AppIconOption.entries.forEach { option ->
            val state = pm.getComponentEnabledSetting(ComponentName(app, option.aliasClassName))
            if (option == AppIconOption.MATERIAL_YOU) {
                assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, state)
            } else {
                assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, state)
            }
        }

        listOf(
            AppIconOption.BLUE,
            AppIconOption.ORANGE,
            AppIconOption.CYAN,
            AppIconOption.GOLD,
            AppIconOption.PINK,
            AppIconOption.INDIGO,
            AppIconOption.TEAL,
            AppIconOption.LIME,
            AppIconOption.CORAL,
            AppIconOption.MAGENTA,
            AppIconOption.LAVENDER,
            AppIconOption.BRONZE,
            AppIconOption.SLATE
        ).forEach { targetOption ->
            vm.setAppIcon(targetOption)
            waitUntil { vm.currentAppIcon.value == targetOption }
            vm.onAppStop()
            waitUntil {
                vm.currentAppIcon.value == targetOption &&
                    pm.getComponentEnabledSetting(
                        ComponentName(app, targetOption.aliasClassName)
                    ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
                    AppIconOption.entries.filter { it != targetOption }.all { otherOption ->
                        pm.getComponentEnabledSetting(
                            ComponentName(app, otherOption.aliasClassName)
                        ) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    }
            }
            AppIconOption.entries.filter { it != targetOption }.forEach { otherOption ->
                assertEquals(
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    pm.getComponentEnabledSetting(ComponentName(app, otherOption.aliasClassName))
                )
            }
        }

        vm.resetApp()
        waitUntil { vm.currentAppIcon.value == AppIconOption.CLASSIC }
        vm.onAppStop()
        waitUntil {
            vm.currentAppIcon.value == AppIconOption.CLASSIC &&
                pm.getComponentEnabledSetting(
                    ComponentName(app, AppIconOption.CLASSIC.aliasClassName)
                ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
                AppIconOption.entries.filter { it != AppIconOption.CLASSIC }.all { otherOption ->
                    pm.getComponentEnabledSetting(
                        ComponentName(app, otherOption.aliasClassName)
                    ) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
        }
        AppIconOption.entries.filter { it != AppIconOption.CLASSIC }.forEach { option ->
            assertEquals(
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                pm.getComponentEnabledSetting(ComponentName(app, option.aliasClassName))
            )
        }
    }

    @Test
    fun testMaterialYouAppIconFallsBackToClassicBelowApi33() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = app.packageManager
        val vm = CalculatorViewModel(app)

        vm.setAppIcon(AppIconOption.MATERIAL_YOU)
        vm.onAppStop()
        waitUntil {
            vm.currentAppIcon.value == AppIconOption.MATERIAL_YOU &&
                pm.getComponentEnabledSetting(
                    ComponentName(app, AppIconOption.MATERIAL_YOU.aliasClassName)
                ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }

        // Drop simulated API below 33 -> UI falls back immediately, launcher alias updates on onAppStop()
        vm.setSimulatedApi(enabled = true, level = 32)
        waitUntil { vm.currentAppIcon.value == AppIconOption.CLASSIC }
        vm.onAppStop()
        waitUntil {
            pm.getComponentEnabledSetting(
                ComponentName(app, AppIconOption.CLASSIC.aliasClassName)
            ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
                pm.getComponentEnabledSetting(
                    ComponentName(app, AppIconOption.MATERIAL_YOU.aliasClassName)
                ) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        assertEquals(AppIconOption.CLASSIC, vm.currentAppIcon.value)

        // Calling setAppIcon(MATERIAL_YOU) while simulated API is 32 falls back to CLASSIC
        vm.setAppIcon(AppIconOption.MATERIAL_YOU)
        waitUntil { vm.currentAppIcon.value == AppIconOption.CLASSIC }

        // Restore simulated API >= 33 -> Material You can be selected again
        vm.setSimulatedApi(enabled = true, level = 33)
        waitUntil { vm.simulatedApiLevel.value == 33 }
        vm.setAppIcon(AppIconOption.MATERIAL_YOU)
        vm.onAppStop()
        waitUntil {
            vm.currentAppIcon.value == AppIconOption.MATERIAL_YOU &&
                pm.getComponentEnabledSetting(
                    ComponentName(app, AppIconOption.MATERIAL_YOU.aliasClassName)
                ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
    }

    @Test
    @Config(sdk = [32])
    fun testMaterialYouAppIconRejectedOnRealDeviceBelowApi33() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = app.packageManager
        val vm = CalculatorViewModel(app)

        vm.setAppIcon(AppIconOption.MATERIAL_YOU)
        assertEquals(AppIconOption.CLASSIC, vm.currentAppIcon.value)
        vm.onAppStop()
        waitUntil {
            val classicState = pm.getComponentEnabledSetting(
                ComponentName(app, AppIconOption.CLASSIC.aliasClassName)
            )
            vm.currentAppIcon.value == AppIconOption.CLASSIC &&
                (classicState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    classicState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) &&
                pm.getComponentEnabledSetting(
                    ComponentName(app, AppIconOption.MATERIAL_YOU.aliasClassName)
                ) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        assertEquals(AppIconOption.CLASSIC, vm.currentAppIcon.value)
    }

    @Test
    fun testRapidSequentialCharacterInputDoesNotDropKeysAndEvaluatesAsynchronously() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        // Rapid "17" input must commit immediately and synchronously to state
        vm.onCharacterInput("1")
        vm.onCharacterInput("7")
        assertEquals("17", vm.expression.value)
        assertEquals("17", vm.displayState.value.expression)
        assertEquals(2, vm.displayState.value.cursorPosition)

        // Rapid "486+4586" input must keep all characters without blocking or dropping
        vm.onClearAll()
        assertEquals("", vm.expression.value)
        listOf("4", "8", "6", "+", "4", "5", "8", "6").forEach { key ->
            vm.onCharacterInput(key)
        }
        assertEquals("486+4586", vm.expression.value)
        assertEquals("486+4586", vm.displayState.value.expression)
        waitUntil { vm.result.value == "5072" }
        assertEquals("5072", vm.result.value)

        // Rapid "17" immediately after '=' must cleanly replace previous expression with both digits
        vm.onEquals()
        waitUntil { vm.history.value.isNotEmpty() }
        vm.onCharacterInput("1")
        vm.onCharacterInput("7")
        assertEquals("17", vm.expression.value)
    }

    @Test
    fun testCustomAccentColorPersistsInDataStoreAndResets() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        assertNull(vm.customAccentColor.value)
        assertNull(prefs.customAccentColorFlow.first())

        val teal = AccentColorOption.TEAL.colorArgb!!
        vm.setCustomAccentColor(teal)
        assertEquals(teal, vm.customAccentColor.value)
        waitUntil { runBlocking { prefs.customAccentColorFlow.first() == teal } }

        // Fresh ViewModel loads persisted custom accent color
        val restoredVm = CalculatorViewModel(app)
        waitUntil { restoredVm.customAccentColor.value == teal }
        assertEquals(teal, restoredVm.customAccentColor.value)

        // Resetting to null removes custom accent override
        restoredVm.setCustomAccentColor(null)
        assertNull(restoredVm.customAccentColor.value)
        waitUntil { runBlocking { prefs.customAccentColorFlow.first() == null } }

        // Selecting Coral then calling resetApp() clears it cleanly
        val coral = AccentColorOption.CORAL.colorArgb!!
        restoredVm.setCustomAccentColor(coral)
        assertEquals(coral, restoredVm.customAccentColor.value)
        waitUntil { runBlocking { prefs.customAccentColorFlow.first() == coral } }

        restoredVm.resetApp()
        assertNull(restoredVm.customAccentColor.value)
        assertEquals("", restoredVm.accentHexInput.value)
        assertFalse(restoredVm.isAccentHexInvalid.value)
        waitUntil { runBlocking { prefs.customAccentColorFlow.first() == null } }
    }

    @Test
    fun testCustomAccentHexInputSanitizationValidationAndPersistence() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        // Filters non-hex characters, uppercases hex, and clamps to 6 hex digits
        assertEquals("", CalculatorViewModel.sanitizeAccentHexInput("xyz"))
        assertEquals("#", CalculatorViewModel.sanitizeAccentHexInput("#"))
        assertEquals("#FF5722", CalculatorViewModel.sanitizeAccentHexInput("ff57z22g99"))

        // Selecting a preset circle updates hex input cleanly
        val purple = AccentColorOption.PURPLE.colorArgb!!
        vm.setCustomAccentColor(purple)
        assertEquals("#9333EA", vm.accentHexInput.value)
        assertFalse(vm.isAccentHexInvalid.value)

        // Partial/incomplete hex triggers invalid flag without overwriting last valid persisted color
        vm.onAccentHexInput("#FF5")
        assertEquals("#FF5", vm.accentHexInput.value)
        assertTrue(vm.isAccentHexInvalid.value)
        assertEquals(purple, vm.customAccentColor.value)

        // Valid 6-digit hex immediately clears error, updates color, and persists via DataStore
        vm.onAccentHexInput("ff5722")
        assertEquals("#FF5722", vm.accentHexInput.value)
        assertFalse(vm.isAccentHexInvalid.value)
        val orangeArgb = 0xFFFF5722.toInt()
        assertEquals(orangeArgb, vm.customAccentColor.value)
        assertNull(AccentColorOption.findPresetOrNull(orangeArgb))
        waitUntil { runBlocking { prefs.customAccentColorFlow.first() == orangeArgb } }

        // Fresh ViewModel restores custom hex color and fills accentHexInput
        val restoredVm = CalculatorViewModel(app)
        waitUntil { restoredVm.customAccentColor.value == orangeArgb }
        assertEquals("#FF5722", restoredVm.accentHexInput.value)
        assertFalse(restoredVm.isAccentHexInvalid.value)

        // Typing preset hex automatically matches preset enum
        restoredVm.onAccentHexInput("#9333EA")
        assertEquals(AccentColorOption.PURPLE, AccentColorOption.findPresetOrNull(restoredVm.customAccentColor.value))
    }

    @Test
    fun testRecentAccentColorsTrackCirclesAndHexCappedAtFiveAndReset() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        assertTrue(vm.recentAccentColors.value.isEmpty())

        val teal = AccentColorOption.TEAL.colorArgb!!
        val coral = AccentColorOption.CORAL.colorArgb!!
        val purple = AccentColorOption.PURPLE.colorArgb!!
        val green = AccentColorOption.GREEN.colorArgb!!
        val amber = AccentColorOption.AMBER.colorArgb!!
        val customHex = 0xFFFF5722.toInt()

        // Selecting Standard/Default (null) does not record null into recent colors
        vm.setCustomAccentColor(null)
        assertTrue(vm.recentAccentColors.value.isEmpty())

        // Pick 5 preset colors + 1 valid hex -> MRU order, capped at 5
        vm.setCustomAccentColor(teal)
        vm.setCustomAccentColor(coral)
        vm.setCustomAccentColor(purple)
        vm.setCustomAccentColor(green)
        vm.setCustomAccentColor(amber)
        // Partial hex must not be added
        vm.onAccentHexInput("#FF5")
        assertEquals(listOf(amber, green, purple, coral, teal), vm.recentAccentColors.value)

        // Complete valid hex becomes most recent, evicting oldest (teal)
        vm.onAccentHexInput("#FF5722")
        assertEquals(listOf(customHex, amber, green, purple, coral), vm.recentAccentColors.value)

        // Selecting an existing recent color moves it to index 0 without duplication
        vm.setCustomAccentColor(purple)
        assertEquals(listOf(purple, customHex, amber, green, coral), vm.recentAccentColors.value)

        waitUntil {
            runBlocking { prefs.recentAccentColorsFlow.first() } == listOf(purple, customHex, amber, green, coral)
        }

        // Fresh ViewModel restores persisted recent colors
        val restoredVm = CalculatorViewModel(app)
        waitUntil {
            restoredVm.recentAccentColors.value == listOf(purple, customHex, amber, green, coral)
        }

        // resetApp clears recent accent colors
        restoredVm.resetApp()
        assertTrue(restoredVm.recentAccentColors.value.isEmpty())
        waitUntil { runBlocking { prefs.recentAccentColorsFlow.first().isEmpty() } }
    }

    @Test
    fun testCurrencyRepositoryCachesRatesAndFallsBackOffline() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)

        val onlineApi = object : FrankfurterApiService {
            var callCount = 0
            override suspend fun getLatestRates(base: String, quotes: String?): FrankfurterRatesResponse {
                callCount++
                return FrankfurterRatesResponse(
                    amount = 1.0,
                    base = "EUR",
                    date = "2026-11-26",
                    rates = mapOf("USD" to 1.10, "GBP" to 0.85, "JPY" to 165.0)
                )
            }
        }

        val repo = CurrencyRepository(app, prefs, apiServiceOverride = onlineApi)
        repo.loadRatesIfNeeded(forceRefresh = false)

        val state = repo.ratesState.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertFalse(state.isOfflineFallback)
        assertEquals("2026-11-26", state.date)
        assertEquals(1.0, state.rates["EUR"] ?: 0.0, 1e-6)
        assertEquals(1.10, state.rates["USD"] ?: 0.0, 1e-6)

        // Calling again within TTL uses cached state without hitting network
        repo.loadRatesIfNeeded(forceRefresh = false)
        assertEquals(1, onlineApi.callCount)

        // Bidirectional currency conversion
        val eurUsdPair = UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "USD" }
        assertEquals("110,00", UnitConverter.convertCurrency(100.0, eurUsdPair, forward = true, rates = state.rates))
        assertEquals("100,00", UnitConverter.convertCurrency(110.0, eurUsdPair, forward = false, rates = state.rates))

        // Cross-currency conversion (USD -> JPY)
        val usdJpyPair = UnitConverter.CONVERSIONS.first { it.unitFrom == "USD" && it.unitTo == "JPY" }
        assertEquals("1500,00", UnitConverter.convertCurrency(10.0, usdJpyPair, forward = true, rates = state.rates))

        // Offline force-refresh falls back cleanly to persisted DataStore cache
        val failingApi = object : FrankfurterApiService {
            override suspend fun getLatestRates(base: String, quotes: String?): FrankfurterRatesResponse {
                throw IOException("Network unavailable")
            }
        }
        val offlineWithCacheRepo = CurrencyRepository(app, prefs, apiServiceOverride = failingApi)
        offlineWithCacheRepo.loadRatesIfNeeded(forceRefresh = true)
        val fallbackState = offlineWithCacheRepo.ratesState.value
        assertTrue(fallbackState.hasRates)
        assertTrue(fallbackState.isOfflineFallback)
        assertFalse(fallbackState.hasError)
        assertEquals("2026-11-26", fallbackState.date)

        // Offline cold start without any cache reports error cleanly
        prefs.resetAll()
        val offlineNoCacheRepo = CurrencyRepository(app, prefs, apiServiceOverride = failingApi)
        offlineNoCacheRepo.loadRatesIfNeeded(forceRefresh = true)
        assertFalse(offlineNoCacheRepo.ratesState.value.hasRates)
        assertTrue(offlineNoCacheRepo.ratesState.value.hasError)
    }

    @Test
    fun testColdStartRestoresSavedStateWithoutWipingAndToggleSignAndModDelete() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)

        // 1. Cold-start restoration keeps persisted expression intact instead of racing to "" / "0"
        prefs.saveCalculationState("12+34", "46")
        val vm = CalculatorViewModel(app)
        waitUntil { vm.expression.value == "12+34" && vm.result.value == "46" }
        assertEquals("12+34", vm.expression.value)
        assertEquals("46", vm.result.value)
        assertEquals("12+34" to "46", prefs.savedStateFlow.first())

        // 2. onToggleSign on multi-term expression wraps/unwraps cleanly and evaluates correctly
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }
        vm.onDirectExpressionChange("5+3", 3)
        vm.onToggleSign()
        assertEquals("−(5+3)", vm.expression.value)
        waitUntil { vm.result.value == "-8" }
        vm.onToggleSign()
        assertEquals("5+3", vm.expression.value)
        waitUntil { vm.result.value == "8" }

        // 3. onToggleSign immediately after onEquals chains from the result
        vm.onEquals()
        waitUntil { vm.result.value == "8" && vm.history.value.isNotEmpty() }
        vm.onToggleSign()
        assertEquals("−8", vm.expression.value)
        waitUntil { vm.result.value == "-8" }

        // 4. onDelete removes " mod " and scientific function tokens cleanly
        vm.onDirectExpressionChange("10 mod ", 7)
        vm.onDelete()
        assertEquals("10", vm.expression.value)

        listOf("asinh(", "log10(", "cbrt(", "floor(", "exp(").forEach { token ->
            val expr = "2+$token"
            vm.onDirectExpressionChange(expr, expr.length)
            vm.onDelete()
            assertEquals("2+", vm.expression.value)
        }
    }

    @Test
    fun testMissingCustomFontFallsBackToSystemDefaultAndShortcutResolvesEnabledAlias() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)

        // Missing custom font file on startup must cleanly fall back to SYSTEM_DEFAULT
        prefs.setDisplayFont(com.limonatalp4.glasscalcproject.data.model.DisplayFont.CUSTOM)
        prefs.setCustomFont("/nonexistent/path/missing.ttf", "MissingFont")
        val vm = CalculatorViewModel(app)
        waitUntil {
            runBlocking {
                prefs.customFontPathFlow.first() == null &&
                    prefs.displayFontFlow.first() == com.limonatalp4.glasscalcproject.data.model.DisplayFont.SYSTEM_DEFAULT
            }
        }
        assertEquals(com.limonatalp4.glasscalcproject.data.model.DisplayFont.SYSTEM_DEFAULT, vm.displayFont.value)
        assertNull(vm.customFontFamily.value)

        // Shortcut manager never returns a disabled explicit alias when another alias is enabled
        AppIconManager.applyAppIcon(app, AppIconOption.BLUE)
        val resolved = com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager.resolveActiveLauncherComponent(
            context = app,
            explicitIcon = AppIconOption.CLASSIC
        )
        assertEquals(AppIconOption.BLUE.aliasClassName, resolved.className)
    }

    @Test
    fun testLivePreviewClearsStaleErrorsAndToggleAngleUpdatesWithoutAutoResultAndResetClearsLocale() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)

        // 1. Live preview clears errorMessage on valid recovery and clears stale result on error
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }
        vm.onDirectExpressionChange("1/0", 3)
        vm.onEquals()
        waitUntil { vm.errorMessage.value != null && vm.result.value == "Error" }

        vm.onDirectExpressionChange("1/2", 3)
        waitUntil { vm.result.value == "0,5" && vm.errorMessage.value == null }
        assertEquals("0,5", vm.result.value)
        assertNull(vm.errorMessage.value)

        // Incomplete expression clears stale "0.5" instead of leaving it behind
        vm.onDelete()
        assertEquals("1/", vm.expression.value)
        waitUntil { vm.result.value == "0" && vm.errorMessage.value == null }

        // 2. With auto-result disabled, toggleAngleMode() re-evaluates an already evaluated expression
        vm.setAutoResultEnabled(false)
        waitUntil { !vm.isAutoResultEnabled.value }
        vm.onClearAll()
        if (vm.angleMode.value != AngleMode.DEG) {
            vm.toggleAngleMode()
            waitUntil { vm.angleMode.value == AngleMode.DEG }
        }
        vm.onDirectExpressionChange("sin(90)", 7)
        assertEquals("0", vm.result.value)
        vm.onEquals()
        waitUntil { vm.result.value == "1" }

        vm.toggleAngleMode()
        waitUntil { vm.angleMode.value == AngleMode.RAD && vm.result.value != "1" && vm.result.value != "0" }

        // 3. resetApp() resets AppCompatDelegate application locales alongside language state
        val activityController = org.robolectric.Robolectric.buildActivity(
            androidx.appcompat.app.AppCompatActivity::class.java
        ).apply {
            get().setTheme(androidx.appcompat.R.style.Theme_AppCompat_NoActionBar)
            create()
        }
        try {
            vm.setLanguage("fr")
            waitUntil {
                vm.language.value == "fr" &&
                    androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().toLanguageTags().contains("fr")
            }
            vm.resetApp()
            waitUntil {
                vm.language.value == "SYSTEM" &&
                    !androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().toLanguageTags().contains("fr")
            }
        } finally {
            activityController.destroy()
        }
    }

    @Test
    fun testAppStartDoesNotOverwriteFreshInputAndParenthesesLivePreview() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        prefs.saveCalculationState("99", "99")

        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        // Simulating cold start: handleAssistantAction + immediate onAppStart must not revert to "99"
        vm.handleAssistantAction(com.limonatalp4.glasscalcproject.security.ValidatedAssistantAction.Calculate("4×5"))
        vm.onAppStart()
        waitUntil { vm.expression.value == "4×5" && vm.result.value == "20" }
        assertEquals("4×5", vm.expression.value)
        assertEquals("20", vm.result.value)

        // Parentheses implicit multiplication triggers live preview
        vm.onClearAll()
        vm.onDirectExpressionChange("2(3)", 4)
        waitUntil { vm.result.value == "6" }
        assertEquals("6", vm.result.value)
    }

    @Test
    fun testRapidAngleModeToggleAndImmediateEqualsAndReset() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)

        // Rapid double-toggle flips DEG -> RAD -> DEG synchronously without dropping the second toggle
        val vm = CalculatorViewModel(app)
        assertEquals(AngleMode.DEG, vm.angleMode.value)
        vm.toggleAngleMode()
        assertEquals(AngleMode.RAD, vm.angleMode.value)
        vm.toggleAngleMode()
        assertEquals(AngleMode.DEG, vm.angleMode.value)
        waitUntil { runBlocking { prefs.angleModeFlow.first() == AngleMode.DEG } }

        // Immediate toggleAngleMode() followed synchronously by onEquals() must evaluate in the new mode
        vm.onDirectExpressionChange("sin(90)", 7)
        vm.toggleAngleMode()
        assertEquals(AngleMode.RAD, vm.angleMode.value)
        vm.onEquals()
        waitUntil { vm.result.value != "0" && vm.history.value.isNotEmpty() }
        assertTrue("Expected sin(90) in RAD (~0.893997), got ${vm.result.value}", vm.result.value != "1")
        assertTrue(vm.result.value.startsWith("0,893"))

        // resetApp() resets angleMode synchronously to DEG and persists it
        vm.resetApp()
        assertEquals(AngleMode.DEG, vm.angleMode.value)
        waitUntil { runBlocking { prefs.angleModeFlow.first() == AngleMode.DEG } }
    }

    @Test
    fun testStartupRecentAccentColorsDoNotOverwriteReset() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val teal = AccentColorOption.TEAL.colorArgb!!
        val coral = AccentColorOption.CORAL.colorArgb!!
        prefs.saveRecentAccentColors(listOf(teal, coral))

        val vm = CalculatorViewModel(app)
        // Call setCustomAccentColor and immediate resetApp before async DataStore startup load finishes
        vm.setCustomAccentColor(AccentColorOption.PURPLE.colorArgb!!)
        vm.resetApp()
        assertTrue(vm.recentAccentColors.value.isEmpty())

        waitUntil { runBlocking { prefs.recentAccentColorsFlow.first().isEmpty() } }
        // Give any in-flight init collector time to settle and confirm recentAccentColors stays empty
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.recentAccentColors.value.isEmpty())
    }

    @Test
    fun testDisplaySelectionOverrideReconcilesAcrossEqualsAndKeypadDelete() {
        // Path A: Selecting 0..3 on "1+2" (cursor 3 -> 0), settling at 0, then pressing '=' (cursor -> 3)
        val initialOverride = com.limonatalp4.glasscalcproject.ui.components.DisplaySelectionOverride(
            text = "1+2",
            pendingPrevCursor = 3,
            targetCursor = 0,
            range = androidx.compose.ui.text.TextRange(0, 3)
        )
        // Transient frame before ViewModel emits cursor 0 keeps selection 0..3
        assertEquals(
            androidx.compose.ui.text.TextRange(0, 3),
            com.limonatalp4.glasscalcproject.ui.components.resolveEffectiveDisplaySelection(initialOverride, "1+2", 3)
        )
        val afterTransient = com.limonatalp4.glasscalcproject.ui.components.reconcileDisplaySelectionOverride(
            initialOverride,
            "1+2",
            3
        )
        assertEquals(initialOverride, afterTransient)

        // Frame after ViewModel emits cursor 0 preserves 0..3 and clears pendingPrevCursor
        assertEquals(
            androidx.compose.ui.text.TextRange(0, 3),
            com.limonatalp4.glasscalcproject.ui.components.resolveEffectiveDisplaySelection(afterTransient, "1+2", 0)
        )
        val settled = com.limonatalp4.glasscalcproject.ui.components.reconcileDisplaySelectionOverride(
            afterTransient,
            "1+2",
            0
        )
        assertNull(settled?.pendingPrevCursor)

        // Pressing '=' moves cursor back to 3 on same "1+2": must collapse to TextRange(3) and clear override
        assertEquals(
            androidx.compose.ui.text.TextRange(3),
            com.limonatalp4.glasscalcproject.ui.components.resolveEffectiveDisplaySelection(settled, "1+2", 3)
        )
        assertNull(
            com.limonatalp4.glasscalcproject.ui.components.reconcileDisplaySelectionOverride(settled, "1+2", 3)
        )

        // Path B: Selecting 1..4 on "12+3", typing keypad digit -> "152+3", then deleting back -> "12+3"
        val rangeOverride = com.limonatalp4.glasscalcproject.ui.components.DisplaySelectionOverride(
            text = "12+3",
            pendingPrevCursor = null,
            targetCursor = 1,
            range = androidx.compose.ui.text.TextRange(1, 4)
        )
        val afterInsert = com.limonatalp4.glasscalcproject.ui.components.reconcileDisplaySelectionOverride(
            rangeOverride,
            "152+3",
            2
        )
        assertNull(afterInsert)
        // Deleting back to "12+3" with cursor at 1 must remain collapsed at 1
        assertEquals(
            androidx.compose.ui.text.TextRange(1),
            com.limonatalp4.glasscalcproject.ui.components.resolveEffectiveDisplaySelection(afterInsert, "12+3", 1)
        )
    }

    @Test
    fun testConcurrentSettingsMutationsAndImmediateResetDoNotResurrectStalePreferences() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        vm.setLanguage("en")
        vm.setCurrencySyncEnabled(false)
        vm.setCurrencySyncIntervalHours(3)
        vm.setPerformanceProfile(true, com.limonatalp4.glasscalcproject.data.model.PerformanceTier.LOW_END)
        vm.setDisplayFont(com.limonatalp4.glasscalcproject.data.model.DisplayFont.MONOSPACE)
        vm.setCopyOnEqualsEnabled(true)
        vm.resetApp()

        waitUntil {
            vm.language.value == "SYSTEM" &&
                vm.currencySyncEnabled.value &&
                vm.currencySyncIntervalHours.value == 24 &&
                !vm.performanceProfile.value.isManualOverride &&
                vm.displayFont.value == com.limonatalp4.glasscalcproject.data.model.DisplayFont.SYSTEM_DEFAULT &&
                !vm.copyOnEqualsEnabled.value &&
                runBlocking {
                    prefs.languageFlow.first() == "SYSTEM" &&
                        prefs.currencySyncEnabledFlow.first() &&
                        prefs.currencySyncIntervalHoursFlow.first() == 24 &&
                        !prefs.performanceOverrideEnabledFlow.first() &&
                        prefs.displayFontFlow.first() == com.limonatalp4.glasscalcproject.data.model.DisplayFont.SYSTEM_DEFAULT &&
                        !prefs.copyOnEqualsEnabledFlow.first()
                }
        }
        Thread.sleep(50)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("SYSTEM", vm.language.value)
        assertTrue(vm.currencySyncEnabled.value)
        assertEquals(24, vm.currencySyncIntervalHours.value)
    }

    @Test
    fun testSettingsMutationsImmediatelyAfterResetPersistDeterministically() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        vm.setLanguage("en")
        vm.resetApp()
        vm.setLanguage("de")
        vm.setCurrencySyncEnabled(false)
        vm.setCurrencySyncIntervalHours(6)

        waitUntil {
            vm.language.value == "de" &&
                !vm.currencySyncEnabled.value &&
                vm.currencySyncIntervalHours.value == 6 &&
                runBlocking {
                    prefs.languageFlow.first() == "de" &&
                        !prefs.currencySyncEnabledFlow.first() &&
                        prefs.currencySyncIntervalHoursFlow.first() == 6
                }
        }
        Thread.sleep(50)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("de", vm.language.value)
        assertFalse(vm.currencySyncEnabled.value)
        assertEquals(6, vm.currencySyncIntervalHours.value)
    }

    @Test
    fun testEqualsFollowedImmediatelyByClearOrResetDoesNotResurrectSavedState() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        repeat(5) { idx ->
            val expr = "${idx + 12}*${idx + 34}"
            vm.onDirectExpressionChange(expr, expr.length)
            vm.onEquals()
            vm.onClearAll()

            waitUntil {
                vm.expression.value.isEmpty() &&
                    vm.result.value == "0" &&
                    runBlocking { prefs.savedStateFlow.first() == ("" to "0") }
            }
            Thread.sleep(60)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("", vm.expression.value)
            assertEquals("0", vm.result.value)
            assertEquals("" to "0", prefs.savedStateFlow.first())
        }

        vm.onDirectExpressionChange("99+1", 4)
        vm.onEquals()
        vm.resetApp()
        waitUntil {
            vm.expression.value.isEmpty() &&
                vm.result.value == "0" &&
                runBlocking { prefs.savedStateFlow.first() == ("" to "0") }
        }
        Thread.sleep(80)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("" to "0", prefs.savedStateFlow.first())
    }

    @Test
    fun testToggleSignPreservesScientificNotationExponent() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)

        vm.onDirectExpressionChange("1/10^10", 7)
        vm.onEquals()
        waitUntil { vm.result.value == "1E-10" }

        vm.onToggleSign()
        assertEquals("−1E-10", vm.expression.value)

        vm.onDirectExpressionChange("−1/10^10", 8)
        vm.onEquals()
        waitUntil { vm.result.value == "-1E-10" }

        vm.onToggleSign()
        assertEquals("1E-10", vm.expression.value)
    }

    @Test
    fun testAbsoluteValueBarsTriggerLivePreview() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        vm.onDirectExpressionChange("|5|", 3)
        waitUntil { vm.result.value == "5" }
        assertEquals("5", vm.result.value)

        vm.onDirectExpressionChange("|42|", 4)
        waitUntil { vm.result.value == "42" }
        assertEquals("42", vm.result.value)

        vm.onDirectExpressionChange("|0|", 3)
        waitUntil { vm.result.value == "0" }
        assertEquals("0", vm.result.value)
    }

    @Test
    fun testResetAppPreventsDelayedSettingsMutationsFromOverwritingDefaults() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        repeat(5) {
            vm.toggleAngleMode()
            vm.setCustomAccentColor(0xFF12AB34.toInt())
            vm.onAccentHexInput("FF00AA")
            vm.setBackgroundScrimAlpha(0.75f)
            vm.setBorderGlowIntensity(0.95f)
            vm.setBorderGlowSpeed(1.8f)
            vm.setUseSystemLiveWallpaper(true)
            vm.resetApp()
        }

        waitUntil {
            vm.angleMode.value == AngleMode.DEG &&
                vm.customAccentColor.value == null &&
                !vm.useSystemLiveWallpaper.value &&
                vm.backgroundScrimAlpha.value == GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA &&
                vm.borderGlowIntensity.value == GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY &&
                vm.borderGlowSpeed.value == GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED
        }
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(AngleMode.DEG, prefs.angleModeFlow.first())
        assertNull(prefs.customAccentColorFlow.first())
        assertEquals(false, prefs.useSystemLiveWallpaperFlow.first())
        assertEquals(
            GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA,
            prefs.backgroundScrimAlphaFlow.first(),
            1e-4f
        )
        assertEquals(
            GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY,
            prefs.borderGlowIntensityFlow.first(),
            1e-4f
        )
        assertEquals(
            GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED,
            prefs.borderGlowSpeedFlow.first(),
            1e-4f
        )
    }

    @Test
    fun testNumericConstantsInsertImplicitMultiplicationWithoutInvalidDecimals() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        vm.onDirectExpressionChange("2", 1)
        vm.onConstant("3.141592653589793")
        assertEquals("2×3.141592653589793", vm.expression.value)

        vm.onDirectExpressionChange("1,5", 3)
        vm.onConstant("9.80665")
        assertEquals("1,5×9.80665", vm.expression.value)

        vm.onDirectExpressionChange("1,", 2)
        vm.onConstant("9.80665")
        assertEquals("1,0×9.80665", vm.expression.value)

        vm.onDirectExpressionChange("2", 0)
        vm.onConstant("9.80665")
        assertEquals("9.80665×2", vm.expression.value)

        vm.onDirectExpressionChange("2", 1)
        vm.onConstant("π")
        assertEquals("2π", vm.expression.value)
    }

    @Test
    fun testSetDisplayFontCancelsInFlightCustomFontImport() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        val tempFont = java.io.File.createTempFile("race_font_", ".ttf", app.cacheDir)
        try {
            // Minimal valid SFNT/TTF 4-byte header + padding so header validation passes if reached
            tempFont.writeBytes(byteArrayOf(0x00, 0x01, 0x00, 0x00) + ByteArray(64))
            val uri = android.net.Uri.fromFile(tempFont)

            vm.importCustomFont(uri)
            vm.setDisplayFont(com.limonatalp4.glasscalcproject.data.model.DisplayFont.SERIF)

            waitUntil {
                vm.displayFont.value == com.limonatalp4.glasscalcproject.data.model.DisplayFont.SERIF
            }
            Thread.sleep(200)
            shadowOf(Looper.getMainLooper()).idle()

            assertEquals(
                com.limonatalp4.glasscalcproject.data.model.DisplayFont.SERIF,
                vm.displayFont.value
            )
            assertEquals(
                com.limonatalp4.glasscalcproject.data.model.DisplayFont.SERIF,
                prefs.displayFontFlow.first()
            )
        } finally {
            tempFont.delete()
        }
    }

    @Test
    fun testTypingPiTriggersLivePreview() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        vm.setAutoResultEnabled(true)
        waitUntil { vm.isAutoResultEnabled.value }

        vm.onDirectExpressionChange("pi", 2)
        waitUntil { vm.result.value != "0" && vm.result.value != "Error" }
        assertEquals("3,14159265", vm.result.value)
    }
}

