package com.limonatalp4.glasscalcproject

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.StorageSanitizer
import com.limonatalp4.glasscalcproject.data.preferences.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StorageSanitizerTest {

    @Test
    fun sanitizeIfNeededRemovesObsoleteWrongTypedAndInvalidValuesWhilePreservingValidSettings(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val now = System.currentTimeMillis()

        val activeBg = File(app.filesDir, "custom_background_active.jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        val orphanBg = File(app.filesDir, "custom_background_old_deleted.jpg").apply {
            writeBytes(byteArrayOf(5, 6, 7, 8))
        }
        val tempFile = File(app.filesDir, "stale_import.tmp").apply {
            writeBytes(byteArrayOf(9, 10))
        }
        val fontsDir = File(app.filesDir, "fonts").apply { mkdirs() }
        val orphanFont = File(fontsDir, "old_font.ttf").apply {
            writeBytes(ByteArray(32) { 1 })
        }
        val cacheFile = File(app.cacheDir, "old_release_cache.bin").apply {
            writeBytes(byteArrayOf(1, 2, 3))
        }
        val codeCacheFile = File(app.codeCacheDir, "old_shader_cache.bin").apply {
            writeBytes(byteArrayOf(4, 5, 6))
        }

        // Simulate SQLCipher encrypted DB files and Keystore vault prefs (MUST NEVER be touched)
        val sqlCipherDbFile = app.getDatabasePath(GlassCalcDatabase.ENCRYPTED_DATABASE_NAME).apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(42, 43, 44, 45))
        }
        val sqlCipherWalFile = File("${sqlCipherDbFile.absolutePath}-wal").apply {
            writeBytes(byteArrayOf(46, 47))
        }
        val vaultPrefs = app.getSharedPreferences("glasscalc_db_key_vault", Context.MODE_PRIVATE)
        vaultPrefs.edit(commit = true) {
            putString("wrapped_db_passphrase_v1", "encrypted_payload_keep_me")
        }

        // Wallpaper prefs with obsolete key and wrong type
        val wallpaperPrefs = app.getSharedPreferences(StorageSanitizer.WALLPAPER_WINDOW_PREFS, Context.MODE_PRIVATE)
        wallpaperPrefs.edit(commit = true) {
            putString("live_wallpaper_enabled", "not_a_boolean")
            putInt("obsolete_wallpaper_v1_key", 99)
        }

        // Seed DataStore with obsolete keys, wrong types, invalid enums, out-of-range numbers, stale caches
        app.dataStore.edit { p ->
            p.clear()
            // Obsolete keys from older APK versions
            p[stringPreferencesKey("removed_old_setting_v1")] = "stale"
            p[booleanPreferencesKey("legacy_blur_toggle_deprecated")] = true
            // Wrong runtime type for existing key (stored Int where String expected / String where Boolean expected)
            p[intPreferencesKey("angle_mode")] = 123
            p[stringPreferencesKey("haptic_feedback_enabled")] = "yes"
            // Removed/invalid enum values
            p[stringPreferencesKey("app_theme")] = "REMOVED_NEON_THEME"
            p[stringPreferencesKey("app_icon")] = "DISCONTINUED_ICON"
            p[stringPreferencesKey("border_glow_mode")] = "BROKEN_MODE"
            p[stringPreferencesKey("language")] = "xx-invalid"
            p[stringPreferencesKey("default_length_unit")] = "parsec"
            p[stringPreferencesKey("default_mass_unit")] = "stone_old"
            p[stringPreferencesKey("performance_manual_tier")] = "ULTRA_LEGACY"
            // Invalid numeric values
            p[floatPreferencesKey("background_scrim_alpha")] = Float.NaN
            p[floatPreferencesKey("border_glow_intensity")] = 2.5f
            p[floatPreferencesKey("border_glow_speed")] = Float.POSITIVE_INFINITY
            p[intPreferencesKey("haptic_intensity")] = 99
            p[intPreferencesKey("simulated_api_level")] = 5
            p[intPreferencesKey("custom_accent_color")] = 0x00FF0000 // fully transparent invalid color
            // Malformed/stale JSON caches
            p[stringPreferencesKey("recent_accent_colors")] = """[0, "bad", -16776961, -16776961]"""
            p[stringPreferencesKey("cached_currency_rates")] =
                """{"base":"EUR","date":"2020-01-01","fetchedAtMillis":1000,"rates":{"USD":1.1}}"""
            // Already-migrated legacy history should be emptied
            p[booleanPreferencesKey("legacy_history_migrated")] = true
            p[stringPreferencesKey("calculation_history")] =
                """[{"id":1,"expression":"2+2","result":"4","timestamp":100}]"""
            // Broken custom font reference should clear font & reset DISPLAY_FONT
            p[stringPreferencesKey("display_font")] = DisplayFont.CUSTOM.name
            p[stringPreferencesKey("custom_font_path")] = File(fontsDir, "missing.ttf").absolutePath
            p[stringPreferencesKey("custom_font_name")] = "Missing Font"
            // Valid settings that MUST be preserved
            p[stringPreferencesKey("custom_background_uri")] = Uri.fromFile(activeBg).toString()
            p[booleanPreferencesKey("copy_on_equals_enabled")] = true
            p[intPreferencesKey("currency_sync_interval_hours")] = 12
            // Older APK versionCode triggers upgrade cleanup
            p[intPreferencesKey("last_sanitized_version_code")] = BuildConfig.VERSION_CODE - 1
        }

        // Even BEFORE cleanup runs, type-safe Flow reads must not crash on wrong-typed values
        assertEquals(AngleMode.DEG, prefs.angleModeFlow.first())
        assertTrue(prefs.hapticFeedbackEnabledFlow.first())
        assertNull(prefs.themeFlow.first())
        assertEquals(AppIconOption.CLASSIC, prefs.appIconFlow.first())
        assertEquals(BorderGlowMode.AURORA, prefs.borderGlowModeFlow.first())
        assertEquals("SYSTEM", prefs.languageFlow.first())
        assertEquals("m", prefs.defaultLengthUnitFlow.first())
        assertEquals("kg", prefs.defaultMassUnitFlow.first())
        assertNull(prefs.performanceManualTierFlow.first())
        assertEquals(GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA, prefs.backgroundScrimAlphaFlow.first(), 1e-4f)
        assertEquals(1.0f, prefs.borderGlowIntensityFlow.first(), 1e-4f)
        assertEquals(GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED, prefs.borderGlowSpeedFlow.first(), 1e-4f)
        assertEquals(10, prefs.hapticIntensityFlow.first())
        assertEquals(30, prefs.simulatedApiLevelFlow.first())
        assertNull(prefs.customAccentColorFlow.first())
        assertNull(prefs.cachedCurrencyRatesFlow.first())
        assertTrue(prefs.historyFlow.first().isEmpty())
        assertFalse(StorageSanitizer.readSafeLiveWallpaperFlag(app))

        // Execute upgrade sanitizer
        val report = StorageSanitizer.sanitizeIfNeeded(app, nowMillis = now, minOrphanAgeMs = 0L)
        assertTrue(report.wasUpgradeRun)
        assertTrue(report.removedOrFixedKeys > 0)

        // Verify obsolete & wrong-typed keys were physically removed from DataStore
        val rawAfter = app.dataStore.data.first().asMap().keys.map { it.name }.toSet()
        assertFalse("removed_old_setting_v1" in rawAfter)
        assertFalse("legacy_blur_toggle_deprecated" in rawAfter)
        assertFalse("angle_mode" in rawAfter)
        assertFalse("haptic_feedback_enabled" in rawAfter)
        assertFalse("cached_currency_rates" in rawAfter)
        assertFalse("custom_font_path" in rawAfter)
        assertFalse("custom_font_name" in rawAfter)
        assertFalse("display_font" in rawAfter)

        // Verify valid settings were preserved
        assertEquals(Uri.fromFile(activeBg).toString(), prefs.customBackgroundUriFlow.first())
        assertTrue(prefs.copyOnEqualsEnabledFlow.first())
        assertEquals(12, prefs.currencySyncIntervalHoursFlow.first())
        assertEquals(listOf(-16776961), prefs.recentAccentColorsFlow.first())
        assertEquals(1.0f, prefs.borderGlowIntensityFlow.first(), 1e-4f)
        assertEquals(10, prefs.hapticIntensityFlow.first())
        assertEquals("[]", app.dataStore.data.first()[GlassCalcPreferences.PreferencesKeys.CALCULATION_HISTORY])

        // Verify wallpaper prefs cleaned
        assertTrue(wallpaperPrefs.all.isEmpty())

        // Verify disposable caches and orphan files cleared while active background stayed
        assertFalse(cacheFile.exists())
        assertFalse(codeCacheFile.exists())
        assertFalse(orphanBg.exists())
        assertFalse(tempFile.exists())
        assertFalse(orphanFont.exists())
        assertTrue(activeBg.exists())

        // CRITICAL: Verify SQLCipher encrypted DB files & Keystore vault were NEVER touched
        assertTrue(sqlCipherDbFile.exists())
        assertEquals(4L, sqlCipherDbFile.length())
        assertTrue(sqlCipherWalFile.exists())
        assertEquals(2L, sqlCipherWalFile.length())
        assertEquals("encrypted_payload_keep_me", vaultPrefs.getString("wrapped_db_passphrase_v1", null))

        // Verify second run on same versionCode/schemaVersion does NOT wipe newly created cache files
        val freshCacheFile = File(app.cacheDir, "fresh_cache.bin").apply { writeBytes(byteArrayOf(7)) }
        val secondReport = StorageSanitizer.sanitizeIfNeeded(app, nowMillis = now)
        assertFalse(secondReport.wasUpgradeRun)
        assertTrue(freshCacheFile.exists())

        // Cleanup test artifacts
        activeBg.delete()
        freshCacheFile.delete()
        sqlCipherDbFile.delete()
        sqlCipherWalFile.delete()
    }

    @Test
    fun sanitizePreservesLegacyAmoledDarkMigrationAndUnmigratedHistory() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val now = System.currentTimeMillis()

        app.dataStore.edit { p ->
            p.clear()
            p[stringPreferencesKey("app_theme")] = "AMOLED_DARK"
            p[booleanPreferencesKey("legacy_history_migrated")] = false
            p[stringPreferencesKey("calculation_history")] =
                """[{"id":1,"expression":"3+4","result":"7","timestamp":100},"corrupted_entry"]"""
            p[stringPreferencesKey("cached_currency_rates")] =
                """{"base":"EUR","date":"2025-06-15","fetchedAtMillis":${now - 1000L},"rates":{"USD":1.08,"BAD":-1,"ZZ":2.0}}"""
        }

        StorageSanitizer.sanitizeIfNeeded(app, nowMillis = now, force = true)
        val prefs = GlassCalcPreferences(app)

        assertEquals(AppTheme.DARK_MODE, prefs.themeFlow.first())
        val history = prefs.historyFlow.first()
        assertEquals(1, history.size)
        assertEquals("3+4", history[0].expression)
        assertEquals("7", history[0].result)

        val rates = prefs.cachedCurrencyRatesFlow.first()
        assertEquals("EUR", rates?.base)
        assertEquals(1.08, rates?.rates?.get("USD") ?: 0.0, 1e-6)
        assertEquals(1, rates?.rates?.size)
    }
}
