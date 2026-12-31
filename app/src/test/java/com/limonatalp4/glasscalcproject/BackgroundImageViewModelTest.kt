package com.limonatalp4.glasscalcproject

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager
import com.limonatalp4.glasscalcproject.ui.util.ShortcutDestination
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperHelper
import com.limonatalp4.glasscalcproject.ui.util.SystemLiveWallpaperStatus
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackgroundImageViewModelTest {

    @Before
    fun setUp() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        GlassCalcPreferences(app).resetAll()
    }

    @After
    fun tearDown() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        GlassCalcPreferences(app).resetAll()
    }

    private fun waitUntil(
        timeoutMs: Long = 5000L,
        message: () -> String = { "Condition was not satisfied within ${timeoutMs}ms" },
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(message(), condition())
    }

    private fun writeSolidPng(target: File, argbColor: Int) {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(argbColor)
        target.outputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
    }

    @Test
    fun testCustomBackgroundImageAndScrimPersistenceAndReset() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        assertEquals(27, BuildConfig.VERSION_CODE)
        assertEquals("1.4.4", BuildConfig.VERSION_NAME)
        assertNull(vm.customBackgroundUri.value)
        assertFalse(vm.useSystemLiveWallpaper.value)
        assertEquals(GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA, vm.backgroundScrimAlpha.value, 1e-4f)

        val tempSourceFile = File(app.cacheDir, "test_wallpaper_source.png")
        writeSolidPng(tempSourceFile, Color.rgb(30, 136, 229))
        try {
            vm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            waitUntil(message = { "Waiting for background URI copy & persist; vm=${vm.customBackgroundUri.value}" }) {
                val vmVal = vm.customBackgroundUri.value
                !vmVal.isNullOrBlank() &&
                    vmVal.contains("custom_background_") &&
                    runBlocking { prefs.customBackgroundUriFlow.first() == vmVal }
            }
            val storedUri = vm.customBackgroundUri.value!!
            assertEquals(storedUri, prefs.customBackgroundUriFlow.first())

            // Scrim opacity clamps into 0f..0.85f and persists
            vm.setBackgroundScrimAlpha(1.25f)
            assertEquals(GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA, vm.backgroundScrimAlpha.value, 1e-4f)
            vm.setBackgroundScrimAlpha(-0.4f)
            assertEquals(0f, vm.backgroundScrimAlpha.value, 1e-4f)
            vm.setBackgroundScrimAlpha(0.62f)
            assertEquals(0.62f, vm.backgroundScrimAlpha.value, 1e-4f)
            waitUntil(message = { "Waiting for scrim persist" }) {
                runBlocking { abs(prefs.backgroundScrimAlphaFlow.first() - 0.62f) < 1e-3f }
            }

            // Fresh ViewModel restores persisted background image URI & scrim alpha
            val restoredVm = CalculatorViewModel(app)
            waitUntil(
                message = {
                    "Expected storedUri=$storedUri scrim=0.62f, got uri=${restoredVm.customBackgroundUri.value}, scrim=${restoredVm.backgroundScrimAlpha.value}, prefsUri=${runBlocking { prefs.customBackgroundUriFlow.first() }}, prefsScrim=${runBlocking { prefs.backgroundScrimAlphaFlow.first() }}"
                }
            ) {
                restoredVm.customBackgroundUri.value == storedUri &&
                    abs(restoredVm.backgroundScrimAlpha.value - 0.62f) < 1e-3f
            }

            // Clear reverts to default gradient
            restoredVm.clearCustomBackgroundImage()
            assertNull(restoredVm.customBackgroundUri.value)
            waitUntil { runBlocking { prefs.customBackgroundUriFlow.first() == null } }

            // Re-set then resetApp() clears both background URI and scrim alpha back to default
            restoredVm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            restoredVm.setBackgroundScrimAlpha(0.75f)
            waitUntil { !restoredVm.customBackgroundUri.value.isNullOrBlank() }

            restoredVm.resetApp()
            assertNull(restoredVm.customBackgroundUri.value)
            assertFalse(restoredVm.useSystemLiveWallpaper.value)
            assertEquals(
                GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA,
                restoredVm.backgroundScrimAlpha.value,
                1e-4f
            )
            waitUntil {
                runBlocking {
                    prefs.customBackgroundUriFlow.first() == null &&
                        !prefs.useSystemLiveWallpaperFlow.first() &&
                        abs(
                            prefs.backgroundScrimAlphaFlow.first() -
                                GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA
                        ) < 1e-3f
                }
            }
        } finally {
            tempSourceFile.delete()
        }
    }

    @Test
    fun testPaletteDominantColorSuggestionApplyAndDismiss() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        val tempSourceFile = File(app.cacheDir, "test_palette_teal.png")
        val targetColor = Color.rgb(0, 150, 136)
        writeSolidPng(tempSourceFile, targetColor)

        try {
            vm.setTheme(AppTheme.MATERIAL_YOU)
            waitUntil { vm.currentTheme.value == AppTheme.MATERIAL_YOU }

            vm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            waitUntil(message = { "Waiting for Palette dominant color extraction" }) {
                vm.suggestedBackgroundAccentColor.value != null
            }

            val suggested = vm.suggestedBackgroundAccentColor.value!!
            assertEquals(0xFF, (suggested ushr 24) and 0xFF)

            // Apply should switch away from MATERIAL_YOU so custom accent color takes effect and clear suggestion
            vm.applySuggestedBackgroundAccentColor()
            assertNull(vm.suggestedBackgroundAccentColor.value)
            assertEquals(suggested, vm.customAccentColor.value)
            waitUntil { vm.currentTheme.value == AppTheme.AUTOMATIC }

            // Re-pick and test dismiss keeps previous custom accent color intact
            vm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            waitUntil { vm.suggestedBackgroundAccentColor.value != null }
            vm.dismissSuggestedBackgroundAccentColor()
            assertNull(vm.suggestedBackgroundAccentColor.value)
            assertEquals(suggested, vm.customAccentColor.value)
        } finally {
            tempSourceFile.delete()
        }
    }

    @Test
    fun testSystemLiveWallpaperMutualExclusivityAndApiGuard() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val activeLiveStatus = SystemLiveWallpaperStatus.Active(
            label = "Aurora Live",
            packageName = "com.example.livewallpaper",
            serviceName = "com.example.livewallpaper.AuroraService",
            componentName = ComponentName(
                "com.example.livewallpaper",
                "com.example.livewallpaper.AuroraService"
            ),
            serviceVerified = true
        )
        val vm = CalculatorViewModel(app).apply {
            liveWallpaperStatusProvider = { _, api ->
                if (api >= Build.VERSION_CODES.S) activeLiveStatus else SystemLiveWallpaperStatus.ApiUnsupported(api)
            }
        }

        val tempSourceFile = File(app.cacheDir, "test_live_wallpaper_clear.png")
        writeSolidPng(tempSourceFile, Color.rgb(255, 87, 34))
        try {
            // Set custom background image first
            vm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            waitUntil { !vm.customBackgroundUri.value.isNullOrBlank() }

            // Enabling Live Wallpaper clears custom image and persists when a real live wallpaper is active
            vm.setUseSystemLiveWallpaper(true)
            assertTrue(vm.useSystemLiveWallpaper.value)
            assertTrue(vm.liveWallpaperStatus.value.isLiveWallpaperDetected)
            assertNull(vm.customBackgroundUri.value)
            assertNull(vm.suggestedBackgroundAccentColor.value)
            waitUntil {
                runBlocking {
                    prefs.useSystemLiveWallpaperFlow.first() &&
                        prefs.customBackgroundUriFlow.first() == null
                }
            }

            // Fresh ViewModel restores Live Wallpaper preference
            val restoredVm = CalculatorViewModel(app).apply {
                liveWallpaperStatusProvider = { _, api ->
                    if (api >= Build.VERSION_CODES.S) activeLiveStatus else SystemLiveWallpaperStatus.ApiUnsupported(api)
                }
            }
            waitUntil { restoredVm.useSystemLiveWallpaper.value }

            // Disabling via clearCustomBackgroundImage reverts to default animated gradient
            restoredVm.clearCustomBackgroundImage()
            assertFalse(restoredVm.useSystemLiveWallpaper.value)
            waitUntil { runBlocking { !prefs.useSystemLiveWallpaperFlow.first() } }

            // Simulated API < 31 prevents enabling System Live Wallpaper even if a service is active
            restoredVm.setSimulatedApi(true, Build.VERSION_CODES.R)
            waitUntil { restoredVm.getEffectiveApiLevel() == Build.VERSION_CODES.R }
            restoredVm.setUseSystemLiveWallpaper(true)
            assertFalse(restoredVm.useSystemLiveWallpaper.value)
            assertTrue(restoredVm.liveWallpaperStatus.value is SystemLiveWallpaperStatus.ApiUnsupported)
        } finally {
            tempSourceFile.delete()
        }
    }

    @Test
    fun testSystemLiveWallpaperVerificationRejectsStaticAndUnsupportedStates() = runBlocking {
        // Pure evaluation checks for all status branches
        val apiUnsupported = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.R,
            hasLiveWallpaperFeature = true,
            isWallpaperSupported = true,
            packageName = "com.example.wp",
            serviceName = "com.example.wp.Service",
            componentName = null,
            serviceVerified = true,
            label = "Live"
        )
        assertTrue(apiUnsupported is SystemLiveWallpaperStatus.ApiUnsupported)
        assertFalse(apiUnsupported.canActivate)

        val missingFeature = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasLiveWallpaperFeature = false,
            isWallpaperSupported = true,
            packageName = "com.example.wp",
            serviceName = "com.example.wp.Service",
            componentName = null,
            serviceVerified = true,
            label = "Live"
        )
        assertTrue(missingFeature is SystemLiveWallpaperStatus.DeviceUnsupported)
        assertFalse(missingFeature.canActivate)

        val wallpaperUnsupported = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasLiveWallpaperFeature = true,
            isWallpaperSupported = false,
            packageName = null,
            serviceName = null,
            componentName = null,
            serviceVerified = false,
            label = null
        )
        assertTrue(wallpaperUnsupported is SystemLiveWallpaperStatus.DeviceUnsupported)

        val securityFailure = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasLiveWallpaperFeature = true,
            isWallpaperSupported = true,
            packageName = null,
            serviceName = null,
            componentName = null,
            serviceVerified = false,
            label = null,
            securityError = true
        )
        assertTrue(securityFailure is SystemLiveWallpaperStatus.VerificationUnavailable)
        assertFalse(securityFailure.canActivate)

        val staticOnly = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasLiveWallpaperFeature = true,
            isWallpaperSupported = true,
            packageName = null,
            serviceName = null,
            componentName = null,
            serviceVerified = false,
            label = null,
            staticWallpaperId = 42
        )
        assertEquals(SystemLiveWallpaperStatus.StaticWallpaperOnly(wallpaperId = 42), staticOnly)
        assertFalse(staticOnly.canActivate)

        val unverifiedService = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasLiveWallpaperFeature = true,
            isWallpaperSupported = true,
            packageName = "com.example.fake",
            serviceName = "com.example.fake.NotAWallpaper",
            componentName = ComponentName("com.example.fake", "com.example.fake.NotAWallpaper"),
            serviceVerified = false,
            label = "Fake",
            staticWallpaperId = 7
        )
        assertTrue(unverifiedService is SystemLiveWallpaperStatus.StaticWallpaperOnly)
        assertFalse(unverifiedService.canActivate)

        val verifiedActive = SystemLiveWallpaperHelper.evaluateStatus(
            effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            hasLiveWallpaperFeature = true,
            isWallpaperSupported = true,
            packageName = "com.example.live",
            serviceName = "com.example.live.LiveService",
            componentName = ComponentName("com.example.live", "com.example.live.LiveService"),
            serviceVerified = true,
            label = "Fluid Aurora"
        )
        assertTrue(verifiedActive is SystemLiveWallpaperStatus.Active)
        assertTrue(verifiedActive.canActivate)
        assertTrue(
            SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
                useSystemLiveWallpaper = true,
                status = verifiedActive,
                effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            )
        )
        assertFalse(
            SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
                useSystemLiveWallpaper = true,
                status = staticOnly,
                effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            )
        )

        // ViewModel must refuse to enable live wallpaper when only a static wallpaper is set
        // and must preserve the existing custom background image.
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        var simulatedStatus: SystemLiveWallpaperStatus = staticOnly
        val vm = CalculatorViewModel(app).apply {
            liveWallpaperStatusProvider = { _, _ -> simulatedStatus }
        }
        val tempSourceFile = File(app.cacheDir, "test_static_reject.png")
        writeSolidPng(tempSourceFile, Color.rgb(33, 150, 243))
        try {
            vm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            waitUntil { !vm.customBackgroundUri.value.isNullOrBlank() }

            vm.setUseSystemLiveWallpaper(true)
            assertFalse(vm.useSystemLiveWallpaper.value)
            assertNotNull("Custom image must not be cleared when live wallpaper activation is rejected", vm.customBackgroundUri.value)
            assertFalse(prefs.useSystemLiveWallpaperFlow.first())

            // Switching to a real live wallpaper allows activation
            simulatedStatus = verifiedActive
            vm.setUseSystemLiveWallpaper(true)
            assertTrue(vm.useSystemLiveWallpaper.value)
            assertTrue(
                SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
                    useSystemLiveWallpaper = vm.useSystemLiveWallpaper.value,
                    status = vm.liveWallpaperStatus.value,
                    effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                )
            )

            // If the user switches back to a static wallpaper in Android settings, refresh disables rendering immediately
            simulatedStatus = staticOnly
            vm.refreshSystemLiveWallpaperStatus(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
            assertFalse(
                SystemLiveWallpaperHelper.shouldRenderLiveWallpaper(
                    useSystemLiveWallpaper = vm.useSystemLiveWallpaper.value,
                    status = vm.liveWallpaperStatus.value,
                    effectiveApiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                )
            )
        } finally {
            tempSourceFile.delete()
        }
    }

    @Test
    fun testDynamicShortcutsRegistrationAndIntentRouting() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        AppShortcutManager.updateDynamicShortcuts(app)

        val shortcutManager = app.getSystemService(ShortcutManager::class.java)
        assertNotNull(shortcutManager)
        val ids = shortcutManager.dynamicShortcuts.sortedBy { it.rank }.map { it.id }
        assertEquals(
            listOf(
                ShortcutDestination.UNIT_CONVERTER.shortcutId,
                ShortcutDestination.GRAPH.shortcutId,
                ShortcutDestination.CURRENCY_CONVERTER.shortcutId
            ),
            ids
        )

        val vm = CalculatorViewModel(app)
        val currencyIntent = Intent(ShortcutDestination.CURRENCY_CONVERTER.action).apply {
            putExtra(AppShortcutManager.EXTRA_SHORTCUT_DESTINATION, ShortcutDestination.CURRENCY_CONVERTER.shortcutId)
        }
        vm.handleShortcutIntent(currencyIntent)
        assertEquals(ShortcutDestination.CURRENCY_CONVERTER, vm.pendingShortcutDestination.value)
        assertFalse(currencyIntent.hasExtra(AppShortcutManager.EXTRA_SHORTCUT_DESTINATION))
        vm.consumeShortcutDestination()
        assertNull(vm.pendingShortcutDestination.value)

        // Unknown action / extra is safely ignored
        val unknownIntent = Intent("com.example.UNKNOWN_ACTION").apply {
            putExtra(AppShortcutManager.EXTRA_SHORTCUT_DESTINATION, "unknown_id")
        }
        vm.handleShortcutIntent(unknownIntent)
        assertNull(vm.pendingShortcutDestination.value)
    }

    @Test
    fun testDynamicWallpaperAccentAndScrimTinting() = runBlocking {
        // 0% scrim returns pure transparent without residual artifacts
        val zeroDark = com.limonatalp4.glasscalcproject.ui.components.resolveDynamicBackgroundScrimColor(
            baseSurfaceColor = androidx.compose.ui.graphics.Color.White,
            accentColor = androidx.compose.ui.graphics.Color.Cyan,
            dominantImageColorArgb = Color.rgb(255, 80, 0),
            isDark = true,
            isTiefschwarz = false,
            scrimAlpha = 0f
        )
        assertEquals(0f, zeroDark.alpha, 1e-4f)

        // Non-zero scrim tints subtly toward dominant wallpaper color while preserving target alpha
        val darkTinted = com.limonatalp4.glasscalcproject.ui.components.resolveDynamicBackgroundScrimColor(
            baseSurfaceColor = androidx.compose.ui.graphics.Color.Black,
            accentColor = androidx.compose.ui.graphics.Color.Cyan,
            dominantImageColorArgb = Color.rgb(220, 40, 40),
            isDark = true,
            isTiefschwarz = false,
            scrimAlpha = 0.40f
        )
        assertEquals(0.40f, darkTinted.alpha, 1e-3f)
        assertTrue("Expected red-tinted dark scrim", darkTinted.red > darkTinted.blue)

        val lightTinted = com.limonatalp4.glasscalcproject.ui.components.resolveDynamicBackgroundScrimColor(
            baseSurfaceColor = androidx.compose.ui.graphics.Color.White,
            accentColor = androidx.compose.ui.graphics.Color.Blue,
            dominantImageColorArgb = Color.rgb(0, 180, 90),
            isDark = false,
            isTiefschwarz = false,
            scrimAlpha = 0.35f
        )
        assertEquals(0.35f, lightTinted.alpha, 1e-3f)
        assertTrue("Expected green-tinted light scrim", lightTinted.green > lightTinted.red)

        // Dynamic wallpaper accent toggle persists and extracts dominant color across VM restart
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)
        val tempSourceFile = File(app.cacheDir, "test_dynamic_accent_orange.png")
        writeSolidPng(tempSourceFile, Color.rgb(255, 112, 67))
        try {
            vm.setTheme(AppTheme.MATERIAL_YOU)
            waitUntil { vm.currentTheme.value == AppTheme.MATERIAL_YOU }

            vm.setAutoWallpaperAccentEnabled(true)
            assertTrue(vm.autoWallpaperAccentEnabled.value)
            waitUntil { vm.currentTheme.value == AppTheme.AUTOMATIC }
            waitUntil { runBlocking { prefs.autoWallpaperAccentEnabledFlow.first() } }

            vm.setCustomBackgroundImage(Uri.fromFile(tempSourceFile))
            waitUntil {
                vm.backgroundDominantColor.value != null && !vm.customBackgroundUri.value.isNullOrBlank()
            }
            // One-shot suggestion stays suppressed while automatic sync is active
            assertNull(vm.suggestedBackgroundAccentColor.value)

            val restoredVm = CalculatorViewModel(app)
            waitUntil {
                restoredVm.autoWallpaperAccentEnabled.value &&
                    restoredVm.backgroundDominantColor.value != null
            }

            restoredVm.resetApp()
            assertFalse(restoredVm.autoWallpaperAccentEnabled.value)
            assertNull(restoredVm.backgroundDominantColor.value)
            waitUntil { runBlocking { !prefs.autoWallpaperAccentEnabledFlow.first() } }
        } finally {
            tempSourceFile.delete()
        }
    }

    @Test
    fun testInvalidImagePreservesPreviousAndMissingFileCleansUp() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        val validFile = File(app.cacheDir, "test_valid_bg.png")
        val corruptFile = File(app.cacheDir, "test_corrupt_bg.jpg")
        writeSolidPng(validFile, Color.rgb(66, 165, 245))
        corruptFile.writeText("not a real image file")

        try {
            vm.setCustomBackgroundImage(Uri.fromFile(validFile))
            waitUntil { !vm.customBackgroundUri.value.isNullOrBlank() && !vm.isBackgroundImageLoading.value }
            val previousValidUri = vm.customBackgroundUri.value!!

            // Invalid/corrupt file must be rejected without wiping the existing valid wallpaper
            vm.setCustomBackgroundImage(Uri.fromFile(corruptFile))
            waitUntil { !vm.isBackgroundImageLoading.value }
            assertEquals(previousValidUri, vm.customBackgroundUri.value)
            assertEquals(previousValidUri, prefs.customBackgroundUriFlow.first())

            // Simulate the persisted local file disappearing on disk before next app start
            val missingFile = Uri.parse(previousValidUri).path?.let { File(it) }
            assertNotNull(missingFile)
            assertTrue(missingFile!!.delete())

            val restartedVm = CalculatorViewModel(app)
            waitUntil {
                restartedVm.customBackgroundUri.value == null &&
                    runBlocking { prefs.customBackgroundUriFlow.first() == null }
            }
            assertNull(restartedVm.backgroundDominantColor.value)
        } finally {
            validFile.delete()
            corruptFile.delete()
        }
    }

    @Test
    fun testPreferencesUnwrapsActivityContextAndFailedPickPreservesSavedWallpaper() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val prefsFromActivity = GlassCalcPreferences(activity)
        assertSame(app, prefsFromActivity.appContext)

        AppShortcutManager.updateDynamicShortcuts(activity, activeIcon = null, languageTag = null)
        val shortcutManager = app.getSystemService(ShortcutManager::class.java)
        assertNotNull(shortcutManager)
        assertEquals(3, shortcutManager.dynamicShortcuts.size)

        val validFile = File(app.cacheDir, "test_cold_valid_bg.png")
        val corruptFile = File(app.cacheDir, "test_cold_corrupt_bg.jpg")
        writeSolidPng(validFile, Color.rgb(30, 136, 229))
        corruptFile.writeText("invalid image bytes")

        try {
            val seedVm = CalculatorViewModel(app)
            seedVm.setCustomBackgroundImage(Uri.fromFile(validFile))
            waitUntil { !seedVm.customBackgroundUri.value.isNullOrBlank() && !seedVm.isBackgroundImageLoading.value }
            val savedUri = seedVm.customBackgroundUri.value!!

            // Trigger an invalid background pick immediately on a fresh ViewModel
            val coldVm = CalculatorViewModel(app)
            coldVm.setCustomBackgroundImage(Uri.fromFile(corruptFile))
            waitUntil { !coldVm.isBackgroundImageLoading.value }
            waitUntil { coldVm.customBackgroundUri.value == savedUri }
            assertEquals(savedUri, prefsFromActivity.customBackgroundUriFlow.first())
        } finally {
            validFile.delete()
            corruptFile.delete()
        }
    }

    @Test
    fun testRapidBackgroundReplacementAndCancelledFontImportCleanup() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        val firstBg = File(app.cacheDir, "test_rapid_bg_first.png")
        val secondBg = File(app.cacheDir, "test_rapid_bg_second.png")
        val fakeFont = File(app.cacheDir, "test_cancelled_font.ttf")
        writeSolidPng(firstBg, Color.rgb(244, 67, 54))
        writeSolidPng(secondBg, Color.rgb(76, 175, 80))
        // Minimal valid TTF header bytes followed by padding
        fakeFont.writeBytes(byteArrayOf(0x00, 0x01, 0x00, 0x00) + ByteArray(64))

        try {
            vm.setCustomBackgroundImage(Uri.fromFile(firstBg))
            vm.setCustomBackgroundImage(Uri.fromFile(secondBg))
            waitUntil(message = { "Waiting for latest background image to settle" }) {
                !vm.isBackgroundImageLoading.value && !vm.customBackgroundUri.value.isNullOrBlank()
            }
            val activeBgUri = vm.customBackgroundUri.value!!
            val bgFiles = app.filesDir.listFiles { file ->
                file.name.startsWith("custom_background_")
            }.orEmpty()
            assertEquals("Only the winning background file should remain", 1, bgFiles.size)
            assertEquals(Uri.fromFile(bgFiles.first()).toString(), activeBgUri)
            waitUntil { runBlocking { prefs.customBackgroundUriFlow.first() == activeBgUri } }

            // Rapidly cancel font import with deleteCustomFont(); state must remain SYSTEM_DEFAULT
            vm.importCustomFont(Uri.fromFile(fakeFont))
            vm.deleteCustomFont()
            waitUntil {
                vm.displayFont.value == com.limonatalp4.glasscalcproject.data.model.DisplayFont.SYSTEM_DEFAULT &&
                    vm.customFontPath.value == null &&
                    runBlocking { prefs.customFontPathFlow.first() == null }
            }
            assertNull(vm.customFontFamily.value)
        } finally {
            firstBg.delete()
            secondBg.delete()
            fakeFont.delete()
        }
    }

    @Test
    fun testManualAccentDisablesAutoWallpaperAccentAndPreferenceWriteValidation() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        // Manual preset selection turns off dynamic wallpaper accent
        vm.setAutoWallpaperAccentEnabled(true)
        assertTrue(vm.autoWallpaperAccentEnabled.value)
        waitUntil { runBlocking { prefs.autoWallpaperAccentEnabledFlow.first() } }

        val purple = 0xFF9333EA.toInt()
        vm.setCustomAccentColor(purple)
        assertFalse(vm.autoWallpaperAccentEnabled.value)
        assertEquals(purple, vm.customAccentColor.value)
        waitUntil {
            runBlocking {
                !prefs.autoWallpaperAccentEnabledFlow.first() &&
                    prefs.customAccentColorFlow.first() == purple
            }
        }

        // Valid hex input also turns off dynamic wallpaper accent
        vm.setAutoWallpaperAccentEnabled(true)
        assertTrue(vm.autoWallpaperAccentEnabled.value)
        waitUntil { runBlocking { prefs.autoWallpaperAccentEnabledFlow.first() } }

        vm.onAccentHexInput("#FF5722")
        assertFalse(vm.autoWallpaperAccentEnabled.value)
        assertEquals(0xFFFF5722.toInt(), vm.customAccentColor.value)
        waitUntil {
            runBlocking {
                !prefs.autoWallpaperAccentEnabledFlow.first() &&
                    prefs.customAccentColorFlow.first() == 0xFFFF5722.toInt()
            }
        }

        // Write-side validation in GlassCalcPreferences and simulated API clamping
        prefs.setLanguage("invalid-tag")
        assertEquals("SYSTEM", prefs.languageFlow.first())
        prefs.setLanguage("DE")
        assertEquals("de", prefs.languageFlow.first())

        prefs.setCustomAccentColor(0x00FF0000)
        assertNull(prefs.customAccentColorFlow.first())

        val green = 0xFF16A34A.toInt()
        prefs.saveRecentAccentColors(listOf(0, 0x00112233, purple, purple, green))
        assertEquals(listOf(purple, green), prefs.recentAccentColorsFlow.first())
        prefs.addRecentAccentColor(0)
        assertEquals(listOf(purple, green), prefs.recentAccentColorsFlow.first())

        vm.setSimulatedApi(true, 99)
        waitUntil { runBlocking { prefs.simulatedApiEnabledFlow.first() && prefs.simulatedApiLevelFlow.first() == 40 } }
        vm.setSimulatedApi(true, 10)
        waitUntil { runBlocking { prefs.simulatedApiLevelFlow.first() == 21 } }
    }
}

