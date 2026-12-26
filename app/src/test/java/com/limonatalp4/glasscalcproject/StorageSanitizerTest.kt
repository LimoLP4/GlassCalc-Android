package com.limonatalp4.glasscalcproject

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.net.Uri
import androidx.core.content.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.local.HistoryEntry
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

    @Test
    fun legacyMigrationInsertsEntriesAndDeletesLegacyFilesOnlyAfterCommitSuccess() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        try {
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = listOf(
                    Triple("3+4", "7", 1000L),
                    Triple("8×5", "40", 2000L)
                )
            )

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.readSucceeded)
            assertTrue(readResult.legacyFileExisted)
            val extracted = readResult.entries
            assertEquals(2, extracted.size)
            assertTrue("Legacy DB must not be deleted while only read into memory", legacyFile.exists())

            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }
            val shmFile = File("${legacyFile.absolutePath}-shm").apply { writeBytes(byteArrayOf(3, 4)) }
            val journalFile = File("${legacyFile.absolutePath}-journal").apply { writeBytes(byteArrayOf(5, 6)) }

            val db = Room.inMemoryDatabaseBuilder(app, GlassCalcDatabase::class.java)
                .allowMainThreadQueries()
                .addCallback(GlassCalcDatabase.createLegacyMigrationCallback(app, extracted))
                .build()
            try {
                db.openHelper.writableDatabase
                val entries = db.historyDao().getRecentSnapshot(20)
                assertEquals(2, entries.size)
                assertEquals("8×5", entries[0].expression)
                assertEquals("40", entries[0].result)
                assertEquals("3+4", entries[1].expression)
                assertEquals("7", entries[1].result)

                assertFalse("Legacy DB must be removed after onOpen transaction commits", legacyFile.exists())
                assertFalse(walFile.exists())
                assertFalse(shmFile.exists())
                assertFalse(journalFile.exists())
                assertTrue(extracted.isEmpty())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        }
    }

    @Test
    fun legacyMigrationPreservesLegacyFileWhenInsertFails() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        try {
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = listOf(
                    Triple("3+4", "7", 1000L),
                    Triple("8×5", "40", 2000L)
                )
            )
            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }
            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.readSucceeded)
            val extracted = readResult.entries
            assertEquals(2, extracted.size)

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                val sqliteDb = db.openHelper.writableDatabase
                sqliteDb.execSQL(
                    """
                    CREATE TRIGGER fail_second_legacy_insert
                    BEFORE INSERT ON history_entries
                    WHEN NEW.expression = '8×5'
                    BEGIN
                        SELECT RAISE(ABORT, 'Simulated insert failure');
                    END
                    """.trimIndent()
                )

                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, sqliteDb, extracted)

                // Transaction rolled back completely, legacy files remain for retry on next start
                assertTrue(db.historyDao().getRecentSnapshot(20).isEmpty())
                assertTrue("Legacy DB must survive insert failure", legacyFile.exists())
                assertTrue(walFile.exists())
                assertEquals(2, extracted.size)

                // Once the failure cause disappears on the next start, migration succeeds and cleans up
                sqliteDb.execSQL("DROP TRIGGER fail_second_legacy_insert")
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, sqliteDb, extracted)

                val recovered = db.historyDao().getRecentSnapshot(20)
                assertEquals(2, recovered.size)
                assertFalse(legacyFile.exists())
                assertFalse(walFile.exists())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        }
    }

    @Test
    fun legacyMigrationIsIdempotentAcrossRepeatedRunsWithoutDuplicates() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        try {
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = listOf(
                    Triple("3+4", "7", 1000L),
                    Triple("8×5", "40", 2000L)
                )
            )
            val firstRead = GlassCalcDatabase.readLegacyPlaintextDatabase(app).entries
            val secondRead = GlassCalcDatabase.readLegacyPlaintextDatabase(app).entries
            assertEquals(2, firstRead.size)
            assertEquals(2, secondRead.size)

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                val sqliteDb = db.openHelper.writableDatabase
                // First migration run
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, sqliteDb, firstRead)
                assertEquals(2, db.historyDao().getRecentSnapshot(20).size)
                assertFalse(legacyFile.exists())

                // Simulate crash before legacy cleanup by re-running migration with previously read entries
                createLegacyPlaintextDb(
                    legacyFile = legacyFile,
                    rows = listOf(
                        Triple("3+4", "7", 1000L),
                        Triple("8×5", "40", 2000L)
                    )
                )
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, sqliteDb, secondRead)

                val entries = db.historyDao().getRecentSnapshot(20)
                assertEquals(2, entries.size)
                assertEquals("8×5", entries[0].expression)
                assertEquals("3+4", entries[1].expression)
                assertFalse(legacyFile.exists())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        }
    }

    @Test
    fun legacyMigrationImportsLegacyEntriesWhenTargetAlreadyHasNewUserEntry() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        try {
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = listOf(
                    Triple("3+4", "7", 1000L),
                    Triple("8×5", "40", 2000L)
                )
            )
            val extracted = GlassCalcDatabase.readLegacyPlaintextDatabase(app).entries
            assertEquals(2, extracted.size)

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                // Simulate a new calculation created by the user between an aborted migration and the next launch
                db.historyDao().insert(
                    HistoryEntry(
                        expression = "9+1",
                        result = "10",
                        timestamp = 3000L
                    )
                )

                val sqliteDb = db.openHelper.writableDatabase
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, sqliteDb, extracted)

                val entries = db.historyDao().getRecentSnapshot(20)
                assertEquals(3, entries.size)
                assertEquals("9+1", entries[0].expression)
                assertEquals("10", entries[0].result)
                assertEquals("8×5", entries[1].expression)
                assertEquals("40", entries[1].result)
                assertEquals("3+4", entries[2].expression)
                assertEquals("7", entries[2].result)
                assertFalse(legacyFile.exists())
                assertTrue(extracted.isEmpty())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        }
    }

    @Test
    fun legacyMigrationSkipsIdenticalExistingEntryWithoutCreatingDuplicate() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        try {
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = listOf(
                    Triple("3+4", "7", 1000L),
                    Triple("8×5", "40", 2000L)
                )
            )
            val extracted = GlassCalcDatabase.readLegacyPlaintextDatabase(app).entries
            assertEquals(2, extracted.size)

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                // Seed an entry identical to one of the legacy entries (same expression, result, timestamp)
                db.historyDao().insert(
                    HistoryEntry(
                        expression = "3+4",
                        result = "7",
                        timestamp = 1000L
                    )
                )

                val sqliteDb = db.openHelper.writableDatabase
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, sqliteDb, extracted)

                val entries = db.historyDao().getRecentSnapshot(20)
                assertEquals(2, entries.size)
                assertEquals(1, entries.count { it.expression == "3+4" && it.result == "7" && it.timestamp == 1000L })
                assertEquals(1, entries.count { it.expression == "8×5" && it.result == "40" && it.timestamp == 2000L })
                assertFalse(legacyFile.exists())
                assertTrue(extracted.isEmpty())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        }
    }

    @Test
    fun legacyMigrationPurgesEmptyLegacyDatabaseViaPreparePath() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = emptyList()
            )
            assertTrue(legacyFile.exists())

            // readLegacyPlaintextDatabase alone does NOT delete the file
            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.legacyFileExisted)
            assertTrue(readResult.readSucceeded)
            assertTrue(readResult.entries.isEmpty())
            assertTrue("readLegacyPlaintextDatabase must not delete the file itself", legacyFile.exists())

            // buildDatabase's actual path (prepareLegacyEntriesForMigration + migrateLegacyEntriesOnOpen) purges it
            val preparedEntries = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertTrue(preparedEntries.isEmpty())
            assertFalse("Empty legacy DB must be purged after clean read with 0 valid rows", legacyFile.exists())
            assertFalse(File("${legacyFile.absolutePath}-wal").exists())
            assertFalse(File("${legacyFile.absolutePath}-shm").exists())
            assertFalse(File("${legacyFile.absolutePath}-journal").exists())

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, db.openHelper.writableDatabase, preparedEntries)
                assertTrue(db.historyDao().getRecentSnapshot(20).isEmpty())
                assertFalse(legacyFile.exists())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationPreservesInvalidCorruptLegacyDatabaseWhenReadFails() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            legacyFile.writeBytes("not-a-valid-sqlite-database-file-random-bytes".toByteArray(Charsets.UTF_8))
            assertTrue(legacyFile.exists())

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.legacyFileExisted)
            assertFalse("Corrupt legacy DB must report readSucceeded=false", readResult.readSucceeded)
            assertTrue(readResult.entries.isEmpty())
            assertTrue("readLegacyPlaintextDatabase must not let framework delete corrupt file", legacyFile.exists())

            // Single failed start preserves the legacy file and records failure attempt 1
            val preparedEntries = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertTrue(preparedEntries.isEmpty())
            assertTrue("Corrupt legacy DB must remain preserved after 1 failed start", legacyFile.exists())
            assertEquals(1, getLegacyFailedReadAttempts(app))

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, db.openHelper.writableDatabase, preparedEntries)
                assertTrue("migrateLegacyEntriesOnOpen must not delete legacy file after failed read", legacyFile.exists())
                assertTrue(db.historyDao().getRecentSnapshot(20).isEmpty())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationPurgesCorruptLegacyDatabaseAfterThreeConsecutiveFailedReads() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            legacyFile.writeBytes("corrupt-legacy-sqlite-bytes".toByteArray(Charsets.UTF_8))
            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }
            val shmFile = File("${legacyFile.absolutePath}-shm").apply { writeBytes(byteArrayOf(3, 4)) }

            // Attempt 1 -> file remains, counter = 1
            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app).isEmpty())
            assertEquals(1, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())
            assertTrue(walFile.exists())

            // Attempt 2 -> file remains, counter = 2
            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app).isEmpty())
            assertEquals(2, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())
            assertTrue(walFile.exists())

            // Attempt 3 -> legacy file and sidecars are purged, counter is reset
            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app).isEmpty())
            assertFalse("Legacy DB must be purged on 3rd consecutive failed read", legacyFile.exists())
            assertFalse(walFile.exists())
            assertFalse(shmFile.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationResetsFailureCounterAfterSuccessfulRead() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            // Two consecutive failures
            legacyFile.writeBytes("corrupt-legacy-sqlite-bytes".toByteArray(Charsets.UTF_8))
            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app).isEmpty())
            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app).isEmpty())
            assertEquals(2, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())

            // Next start succeeds -> counter must be cleared
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            createLegacyPlaintextDb(
                legacyFile = legacyFile,
                rows = listOf(Triple("5+5", "10", 1500L))
            )
            val entries = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertEquals(1, entries.size)
            assertFalse("Successful read must remove failed_read_attempts counter", hasLegacyFailedReadAttempts(app))

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, db.openHelper.writableDatabase, entries)
                assertFalse(legacyFile.exists())
                assertEquals(1, db.historyDao().getRecentSnapshot(20).size)
            } finally {
                db.close()
            }

            // A subsequent single failure starts back at attempt 1 and must NOT delete the file
            legacyFile.writeBytes("newly-corrupt-bytes".toByteArray(Charsets.UTF_8))
            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app).isEmpty())
            assertEquals(1, getLegacyFailedReadAttempts(app))
            assertTrue("File must not be deleted on first failure after counter reset", legacyFile.exists())
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationPurgesOrphanedSidecarsWhenMainLegacyDatabaseIsMissing() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            assertFalse(legacyFile.exists())
            // Orphaned sidecar files without main DB may still hold plaintext history and must be purged
            val orphanWal = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(7, 8)) }
            val orphanShm = File("${legacyFile.absolutePath}-shm").apply { writeBytes(byteArrayOf(9, 10)) }
            val orphanJournal = File("${legacyFile.absolutePath}-journal").apply { writeBytes(byteArrayOf(11, 12)) }

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertFalse(readResult.legacyFileExisted)
            assertTrue(readResult.readSucceeded)
            assertTrue(readResult.entries.isEmpty())

            val preparedEntries = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertTrue(preparedEntries.isEmpty())
            assertFalse("Orphaned -wal must be purged when main legacy DB is missing", orphanWal.exists())
            assertFalse("Orphaned -shm must be purged when main legacy DB is missing", orphanShm.exists())
            assertFalse("Orphaned -journal must be purged when main legacy DB is missing", orphanJournal.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))

            val db = GlassCalcDatabase.createInMemory(app)
            try {
                GlassCalcDatabase.migrateLegacyEntriesOnOpen(app, db.openHelper.writableDatabase, preparedEntries)
                assertFalse(legacyFile.exists())
                assertTrue(db.historyDao().getRecentSnapshot(20).isEmpty())
            } finally {
                db.close()
            }
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun isPermanentLegacyReadFailureClassifiesExceptionsCorrectly() {
        assertTrue(GlassCalcDatabase.isPermanentLegacyReadFailure(SQLiteDatabaseCorruptException()))
        assertTrue(
            GlassCalcDatabase.isPermanentLegacyReadFailure(
                SQLiteException("no such table: history_entries")
            )
        )
        assertTrue(
            GlassCalcDatabase.isPermanentLegacyReadFailure(
                SQLiteException("NO SUCH TABLE: history_entries")
            )
        )
        assertTrue(
            GlassCalcDatabase.isPermanentLegacyReadFailure(
                SQLiteException("no such column: expression")
            )
        )
        assertTrue(
            GlassCalcDatabase.isPermanentLegacyReadFailure(
                SQLiteException("file is not a database")
            )
        )
        assertTrue(
            GlassCalcDatabase.isPermanentLegacyReadFailure(
                SQLiteException("DATABASE DISK IMAGE IS MALFORMED")
            )
        )
        assertFalse(GlassCalcDatabase.isPermanentLegacyReadFailure(SQLiteDatabaseLockedException()))
        assertFalse(GlassCalcDatabase.isPermanentLegacyReadFailure(SQLiteDiskIOException()))
        assertFalse(GlassCalcDatabase.isPermanentLegacyReadFailure(SQLiteFullException()))
        assertFalse(GlassCalcDatabase.isPermanentLegacyReadFailure(RuntimeException("transient")))
    }

    @Test
    fun legacyMigrationPurgesDatabaseWithoutHistoryTableViaPreparePath() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            FrameworkSQLiteDatabase.openOrCreateDatabase(legacyFile, null).use { db ->
                db.execSQL("CREATE TABLE other_table (id INTEGER PRIMARY KEY, value TEXT)")
            }
            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.legacyFileExisted)
            assertTrue(readResult.readSucceeded)
            assertTrue(readResult.entries.isEmpty())
            assertTrue(legacyFile.exists())

            val prepared = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertTrue(prepared.isEmpty())
            assertFalse(legacyFile.exists())
            assertFalse(walFile.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationPurgesZeroByteLegacyDatabaseViaPreparePath() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            legacyFile.writeBytes(ByteArray(0))
            assertTrue(legacyFile.exists())

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.legacyFileExisted)
            assertTrue(readResult.readSucceeded)
            assertTrue(readResult.entries.isEmpty())
            assertTrue(legacyFile.exists())

            val prepared = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertTrue(prepared.isEmpty())
            assertFalse(legacyFile.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationPurgesDatabaseWithIncompleteHistoryTableColumnsViaPreparePath() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            FrameworkSQLiteDatabase.openOrCreateDatabase(legacyFile, null).use { db ->
                db.execSQL("CREATE TABLE history_entries (id INTEGER PRIMARY KEY, expression TEXT)")
            }

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.legacyFileExisted)
            assertTrue(readResult.readSucceeded)
            assertTrue(readResult.entries.isEmpty())

            val prepared = GlassCalcDatabase.prepareLegacyEntriesForMigration(app)
            assertTrue(prepared.isEmpty())
            assertFalse(legacyFile.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationTransientFailurePreservesFileAndDoesNotCreateCounterAfterFiveRuns() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            legacyFile.writeBytes("valid-or-locked-legacy-bytes".toByteArray(Charsets.UTF_8))
            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }

            val transientReader: (Context) -> GlassCalcDatabase.Companion.LegacyReadResult = {
                GlassCalcDatabase.Companion.LegacyReadResult(
                    entries = mutableListOf(),
                    readSucceeded = false,
                    legacyFileExisted = true,
                    permanentFailure = false
                )
            }

            repeat(5) {
                assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app, transientReader).isEmpty())
            }

            assertTrue("Legacy DB must remain intact after transient failures", legacyFile.exists())
            assertTrue("Legacy WAL must remain intact after transient failures", walFile.exists())
            assertFalse("Transient failures must not write failed_read_attempts", hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationPermanentFailureReaderPurgesFilesAndResetsCounterAfterThreeRuns() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            legacyFile.writeBytes("corrupt-legacy-bytes".toByteArray(Charsets.UTF_8))
            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }
            val shmFile = File("${legacyFile.absolutePath}-shm").apply { writeBytes(byteArrayOf(3, 4)) }
            val journalFile = File("${legacyFile.absolutePath}-journal").apply { writeBytes(byteArrayOf(5, 6)) }

            val permanentReader: (Context) -> GlassCalcDatabase.Companion.LegacyReadResult = {
                GlassCalcDatabase.Companion.LegacyReadResult(
                    entries = mutableListOf(),
                    readSucceeded = false,
                    legacyFileExisted = true,
                    permanentFailure = true
                )
            }

            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app, permanentReader).isEmpty())
            assertEquals(1, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())

            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app, permanentReader).isEmpty())
            assertEquals(2, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())

            assertTrue(GlassCalcDatabase.prepareLegacyEntriesForMigration(app, permanentReader).isEmpty())
            assertFalse(legacyFile.exists())
            assertFalse(walFile.exists())
            assertFalse(shmFile.exists())
            assertFalse(journalFile.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun legacyMigrationTransientFailureBetweenPermanentFailuresLeavesCounterUnchanged() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        clearLegacyMigrationState(app)

        try {
            legacyFile.writeBytes("corrupt-legacy-bytes".toByteArray(Charsets.UTF_8))
            val walFile = File("${legacyFile.absolutePath}-wal").apply { writeBytes(byteArrayOf(1, 2)) }

            val permanentReader: (Context) -> GlassCalcDatabase.Companion.LegacyReadResult = {
                GlassCalcDatabase.Companion.LegacyReadResult(
                    entries = mutableListOf(),
                    readSucceeded = false,
                    legacyFileExisted = true,
                    permanentFailure = true
                )
            }
            val transientReader: (Context) -> GlassCalcDatabase.Companion.LegacyReadResult = {
                GlassCalcDatabase.Companion.LegacyReadResult(
                    entries = mutableListOf(),
                    readSucceeded = false,
                    legacyFileExisted = true,
                    permanentFailure = false
                )
            }

            // Permanent 1 -> counter = 1
            GlassCalcDatabase.prepareLegacyEntriesForMigration(app, permanentReader)
            assertEquals(1, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())

            // Transient in between -> counter remains 1, files untouched
            GlassCalcDatabase.prepareLegacyEntriesForMigration(app, transientReader)
            assertEquals(1, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())
            assertTrue(walFile.exists())

            // Permanent 2 -> counter = 2, files still preserved
            GlassCalcDatabase.prepareLegacyEntriesForMigration(app, permanentReader)
            assertEquals(2, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())

            // Another transient -> counter remains 2
            GlassCalcDatabase.prepareLegacyEntriesForMigration(app, transientReader)
            assertEquals(2, getLegacyFailedReadAttempts(app))
            assertTrue(legacyFile.exists())

            // Permanent 3 -> purged & counter reset
            GlassCalcDatabase.prepareLegacyEntriesForMigration(app, permanentReader)
            assertFalse(legacyFile.exists())
            assertFalse(walFile.exists())
            assertFalse(hasLegacyFailedReadAttempts(app))
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
            clearLegacyMigrationState(app)
        }
    }

    @Test
    fun serializeCurrencyRatesJsonFiltersInvalidEntriesAndPersistsCleanly(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val now = System.currentTimeMillis()

        val serialized = GlassCalcPreferences.serializeCurrencyRatesJson(
            com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates(
                base = " eur ",
                date = " 2026-05-01 ",
                rates = mapOf(
                    "usd" to 1.09,
                    "NAN" to Double.NaN,
                    "INF" to Double.POSITIVE_INFINITY,
                    "NEG" to -1.5,
                    "ZERO" to 0.0,
                    "   " to 2.0,
                    "chf" to 0.96
                ),
                fetchedAtMillis = now
            )
        )
        val reparsed = StorageSanitizer.parseValidatedCurrencyRatesJson(serialized, nowMillis = now)
        assertEquals("EUR", reparsed?.base)
        assertEquals("2026-05-01", reparsed?.date)
        assertEquals(2, reparsed?.rates?.size)
        assertEquals(1.09, reparsed?.rates?.get("USD") ?: 0.0, 1e-6)
        assertEquals(0.96, reparsed?.rates?.get("CHF") ?: 0.0, 1e-6)

        prefs.saveCachedCurrencyRates(
            base = "EUR",
            date = "2026-05-01",
            rates = mapOf(
                "USD" to 1.10,
                "BROKEN" to Double.NaN,
                "BADINF" to Double.NEGATIVE_INFINITY
            ),
            fetchedAtMillis = now
        )
        val stored = prefs.cachedCurrencyRatesFlow.first()
        assertEquals(1, stored?.rates?.size)
        assertEquals(1.10, stored?.rates?.get("USD") ?: 0.0, 1e-6)
    }

    @Test
    fun legacyMigrationKeepsNewestTwentyEntriesWhenSourceExceedsLimit() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val legacyFile = app.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        try {
            val rows = (1..25).map { i -> Triple("$i+0", "$i", i * 1000L) }
            createLegacyPlaintextDb(legacyFile, rows)

            val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(app)
            assertTrue(readResult.readSucceeded)
            assertEquals(20, readResult.entries.size)
            assertEquals("6+0", readResult.entries.first().expression)
            assertEquals("25+0", readResult.entries.last().expression)
        } finally {
            GlassCalcDatabase.purgeDatabaseFiles(app, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        }
    }

    @Test
    fun sanitizeRejectsExternalFileSchemeBackgroundUriOutsideFilesDir() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val externalFile = File(app.cacheDir, "outside_bg.jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        try {
            app.dataStore.edit { p ->
                p.clear()
                p[stringPreferencesKey("custom_background_uri")] = Uri.fromFile(externalFile).toString()
            }
            StorageSanitizer.sanitizeIfNeeded(app, force = true)
            assertNull(GlassCalcPreferences(app).customBackgroundUriFlow.first())
        } finally {
            externalFile.delete()
        }
    }

    @Test
    fun preferencesSanitizesLegacyHistoryAndNonNumericRecentColors() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val longExpr = "1".repeat(600)
        val entriesJson = buildString {
            append("[")
            append("""{"id":1,"expression":"  ","result":"5","timestamp":10},""")
            append("""{"id":2,"expression":"2\u0000+2","result":"4\u0000","timestamp":20},""")
            append("""{"id":3,"expression":"$longExpr","result":"${"9".repeat(200)}","timestamp":30}""")
            for (i in 4..30) {
                append(""",{"id":$i,"expression":"$i+0","result":"$i","timestamp":${i * 10L}}""")
            }
            append("]")
        }
        app.dataStore.edit { p ->
            p.clear()
            p[booleanPreferencesKey("legacy_history_migrated")] = false
            p[stringPreferencesKey("calculation_history")] = entriesJson
            p[stringPreferencesKey("recent_accent_colors")] = """["-16776961", -16711936, "bad"]"""
        }

        val history = prefs.historyFlow.first()
        assertEquals(20, history.size)
        assertEquals("2+2", history[0].expression)
        assertEquals("4", history[0].result)
        assertEquals(512, history[1].expression.length)
        assertEquals(128, history[1].result.length)

        val recentColors = prefs.recentAccentColorsFlow.first()
        assertEquals(listOf(-16711936), recentColors)
    }

    @Test
    fun databaseKeyManagerHandlesNonStringWrappedPassphraseWithoutThrowing() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vaultPrefs = app.getSharedPreferences("glasscalc_db_key_vault", Context.MODE_PRIVATE)
        vaultPrefs.edit(commit = true) {
            clear()
            putInt("wrapped_db_passphrase_v1", 42)
        }
        assertNull(
            com.limonatalp4.glasscalcproject.data.local.DatabaseKeyManager.readWrappedPassphrasePayload(vaultPrefs)
        )

        vaultPrefs.edit(commit = true) {
            putString("wrapped_db_passphrase_v1", "wrapped-payload")
        }
        assertEquals(
            "wrapped-payload",
            com.limonatalp4.glasscalcproject.data.local.DatabaseKeyManager.readWrappedPassphrasePayload(vaultPrefs)
        )
        vaultPrefs.edit(commit = true) { clear() }
    }

    private fun clearLegacyMigrationState(context: Context) {
        context.getSharedPreferences(GlassCalcDatabase.LEGACY_MIGRATION_STATE_PREFS, Context.MODE_PRIVATE)
            .edit(commit = true) { clear() }
    }

    private fun getLegacyFailedReadAttempts(context: Context): Int =
        context.getSharedPreferences(GlassCalcDatabase.LEGACY_MIGRATION_STATE_PREFS, Context.MODE_PRIVATE)
            .getInt(GlassCalcDatabase.KEY_FAILED_READ_ATTEMPTS, 0)

    private fun hasLegacyFailedReadAttempts(context: Context): Boolean =
        context.getSharedPreferences(GlassCalcDatabase.LEGACY_MIGRATION_STATE_PREFS, Context.MODE_PRIVATE)
            .contains(GlassCalcDatabase.KEY_FAILED_READ_ATTEMPTS)

    private fun createLegacyPlaintextDb(
        legacyFile: File,
        rows: List<Triple<String, String, Long>>
    ) {
        FrameworkSQLiteDatabase.openOrCreateDatabase(legacyFile, null).use { legacyDb ->
            legacyDb.execSQL(
                "CREATE TABLE IF NOT EXISTS history_entries (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "expression TEXT NOT NULL, " +
                    "result TEXT NOT NULL, " +
                    "timestamp INTEGER NOT NULL)"
            )
            rows.forEach { (expr, res, ts) ->
                legacyDb.execSQL(
                    "INSERT INTO history_entries (expression, result, timestamp) VALUES (?, ?, ?)",
                    arrayOf<Any>(expr, res, ts)
                )
            }
        }
    }
}
