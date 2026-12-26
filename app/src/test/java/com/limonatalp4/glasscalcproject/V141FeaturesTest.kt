package com.limonatalp4.glasscalcproject

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import java.io.File
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.SizeMode
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.local.DatabaseKeyManager
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.local.HistoryDao
import com.limonatalp4.glasscalcproject.data.local.HistoryEntry
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.dataStore
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterApiService
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.data.repository.HistoryRepository
import com.limonatalp4.glasscalcproject.performance.HardwareDeviceSpecs
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import com.limonatalp4.glasscalcproject.widget.ConvertCurrencyAction
import com.limonatalp4.glasscalcproject.widget.CurrencyKeyAction
import com.limonatalp4.glasscalcproject.widget.CurrencyWidget
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetReceiver
import com.limonatalp4.glasscalcproject.widget.CycleCurrencyAction
import com.limonatalp4.glasscalcproject.widget.SelectCurrencyFieldAction
import com.limonatalp4.glasscalcproject.widget.SwapCurrencyAction
import javax.crypto.KeyGenerator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class V141FeaturesTest {

    @Before
    fun setUp() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        prefs.resetAll()
        HistoryRepository(app, prefs).clearHistory()
    }

    @After
    fun tearDown() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        prefs.resetAll()
        HistoryRepository(app, prefs).clearHistory()
    }

    private fun waitUntil(timeoutMs: Long = 5000L, condition: () -> Boolean) {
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
    fun roomHistoryRepositoryInsertsDeduplicatesCapsAt20AndDeletes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = GlassCalcDatabase.createInMemory(context)
        try {
            val repo = HistoryRepository(db.historyDao(), preferences = null)

            // Duplicate consecutive latest entry is skipped
            assertTrue(repo.addEntry("2+2", "4", timestamp = 1000L))
            assertFalse(repo.addEntry("2+2", "4", timestamp = 1001L))
            assertEquals(1, repo.getRecentSnapshot().size)

            // Insert 25 more distinct entries -> must stay capped at 20 newest-first
            for (i in 1..25) {
                repo.addEntry("$i+1", "${i + 1}", timestamp = 2000L + i)
            }
            val recent = repo.getRecentSnapshot()
            assertEquals(20, recent.size)
            assertEquals("25+1", recent.first().expression)
            assertEquals("6+1", recent.last().expression)

            // Delete a specific entry by ID
            val targetId = recent[0].id
            repo.deleteEntry(targetId)
            val afterDelete = repo.getRecentSnapshot()
            assertEquals(19, afterDelete.size)
            assertFalse(afterDelete.any { it.id == targetId })

            // Clear all entries
            repo.clearHistory()
            assertTrue(repo.getRecentSnapshot().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun roomHistoryMigratesLegacyDataStoreEntriesOnceAndPreservesOrder() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        val db = GlassCalcDatabase.createInMemory(context)
        try {
            // Seed legacy DataStore state: unmigrated flag + 2 legacy entries (newest first)
            context.dataStore.edit {
                it[booleanPreferencesKey("legacy_history_migrated")] = false
            }
            prefs.addHistoryItem(CalculationHistoryItem(id = 1L, expression = "10+5", result = "15", timestamp = 100L))
            prefs.addHistoryItem(CalculationHistoryItem(id = 2L, expression = "9×9", result = "81", timestamp = 200L))
            assertEquals(2, prefs.historyFlow.first().size)

            val repo = HistoryRepository(db.historyDao(), prefs)
            repo.migrateLegacyHistoryIfNeeded()

            val migrated = repo.getRecentSnapshot()
            assertEquals(2, migrated.size)
            assertEquals("9×9", migrated[0].expression)
            assertEquals("81", migrated[0].result)
            assertEquals("10+5", migrated[1].expression)
            assertEquals("15", migrated[1].result)

            // Legacy DataStore history must be cleared and migration flag set
            assertTrue(prefs.legacyHistoryMigratedFlow.first())
            assertTrue(prefs.historyFlow.first().isEmpty())

            // Re-running migration is idempotent and does not duplicate
            repo.migrateLegacyHistoryIfNeeded()
            assertEquals(2, repo.getRecentSnapshot().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun roomHistoryMigrationPreservesNonConsecutiveDuplicatesAndNormalizesText() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = GlassCalcDatabase.createInMemory(context)
        try {
            val dao = db.historyDao()
            val batch = listOf(
                com.limonatalp4.glasscalcproject.data.local.HistoryEntry(expression = "2+2", result = "4", timestamp = 100L),
                com.limonatalp4.glasscalcproject.data.local.HistoryEntry(expression = "2+2", result = "4", timestamp = 150L),
                com.limonatalp4.glasscalcproject.data.local.HistoryEntry(expression = "3+3", result = "6", timestamp = 200L),
                com.limonatalp4.glasscalcproject.data.local.HistoryEntry(expression = " 2+2 ", result = " 4 ", timestamp = 300L)
            )
            dao.insertMigratedEntries(batch)

            val recent = dao.getRecentSnapshot()
            assertEquals(3, recent.size)
            assertEquals("2+2" to "4", recent[0].expression to recent[0].result)
            assertEquals(300L, recent[0].timestamp)
            assertEquals("3+3" to "6", recent[1].expression to recent[1].result)
            assertEquals("2+2" to "4", recent[2].expression to recent[2].result)
            assertEquals(100L, recent[2].timestamp)

            // Re-inserting the same batch stays idempotent
            dao.insertMigratedEntries(batch)
            assertEquals(3, dao.getRecentSnapshot().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun clearHistorySerializesWithInFlightLegacyMigrationAcrossInstances() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GlassCalcPreferences(context)
        val db = GlassCalcDatabase.createInMemory(context)
        val migrationInsideInsert = CompletableDeferred<Unit>()
        val allowMigrationInsert = CompletableDeferred<Unit>()
        val clearFinished = CompletableDeferred<Unit>()
        try {
            // Seed unmigrated legacy history entries
            context.dataStore.edit {
                it[booleanPreferencesKey("legacy_history_migrated")] = false
            }
            prefs.addHistoryItem(CalculationHistoryItem(id = 1L, expression = "10+5", result = "15", timestamp = 100L))
            prefs.addHistoryItem(CalculationHistoryItem(id = 2L, expression = "9×9", result = "81", timestamp = 200L))
            assertEquals(2, prefs.historyFlow.first().size)

            val realDao = db.historyDao()
            val pausedInsertDao = object : HistoryDao by realDao {
                override suspend fun insertMigratedEntries(
                    entriesOldestFirst: List<HistoryEntry>,
                    limit: Int
                ) {
                    migrationInsideInsert.complete(Unit)
                    allowMigrationInsert.await()
                    realDao.insertMigratedEntries(entriesOldestFirst, limit)
                }
            }
            val migratingRepo = HistoryRepository(pausedInsertDao, prefs)
            val clearingRepo = HistoryRepository(realDao, prefs)

            val migrateJob = launch { migratingRepo.migrateLegacyHistoryIfNeeded() }
            withTimeout(5000L) { migrationInsideInsert.await() }

            val clearJob = launch {
                clearingRepo.clearHistory()
                clearFinished.complete(Unit)
            }

            // Wait briefly and confirm clearHistory() is blocked on the shared migration mutex
            Thread.sleep(100)
            assertFalse("clearHistory() must wait for in-flight legacy migration", clearFinished.isCompleted)

            allowMigrationInsert.complete(Unit)
            withTimeout(5000L) {
                migrateJob.join()
                clearJob.join()
            }

            assertTrue("Cleared history must not be resurrected by migration", clearingRepo.getRecentSnapshot().isEmpty())
            assertTrue(prefs.legacyHistoryMigratedFlow.first())
            assertTrue(prefs.historyFlow.first().isEmpty())

            // Re-running migration afterwards must keep history empty
            clearingRepo.migrateLegacyHistoryIfNeeded()
            assertTrue(clearingRepo.getRecentSnapshot().isEmpty())
        } finally {
            allowMigrationInsert.complete(Unit)
            db.close()
        }
    }

    @Test
    fun displayFontSelectionMapsCorrectlyPersistsAndResets() = runBlocking {
        assertEquals(FontFamily.Default, DisplayFont.SYSTEM_DEFAULT.toFontFamily())
        assertEquals(FontFamily.Monospace, DisplayFont.MONOSPACE.toFontFamily())
        assertEquals(FontFamily.Serif, DisplayFont.SERIF.toFontFamily())

        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)
        assertEquals(DisplayFont.SYSTEM_DEFAULT, vm.displayFont.value)

        vm.setDisplayFont(DisplayFont.MONOSPACE)
        assertEquals(DisplayFont.MONOSPACE, vm.displayFont.value)
        waitUntil { runBlocking { prefs.displayFontFlow.first() == DisplayFont.MONOSPACE } }

        val restoredVm = CalculatorViewModel(app)
        waitUntil { restoredVm.displayFont.value == DisplayFont.MONOSPACE }

        restoredVm.resetApp()
        waitUntil {
            restoredVm.displayFont.value == DisplayFont.SYSTEM_DEFAULT &&
                runBlocking { prefs.displayFontFlow.first() == DisplayFont.SYSTEM_DEFAULT }
        }
    }

    @Test
    fun customFontModelAndPreferenceStorageAndViewModelLifecycle() = runBlocking {
        // 1. Model resolution
        assertEquals(FontFamily.Default, DisplayFont.CUSTOM.toFontFamily(null))
        val testFamily = FontFamily.Cursive
        assertEquals(testFamily, DisplayFont.CUSTOM.toFontFamily(testFamily))

        // 2. Preferences persistence
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        assertNull(prefs.customFontPathFlow.first())
        assertNull(prefs.customFontNameFlow.first())

        prefs.setCustomFont("/data/test/custom.ttf", "My Font")
        assertEquals("/data/test/custom.ttf", prefs.customFontPathFlow.first())
        assertEquals("My Font", prefs.customFontNameFlow.first())

        prefs.setCustomFont(null, null)
        assertNull(prefs.customFontPathFlow.first())
        assertNull(prefs.customFontNameFlow.first())

        // 3. ViewModel invalid file import rejection
        val vm = CalculatorViewModel(app)
        val tempDir = File(app.cacheDir, "test_fonts").apply { mkdirs() }
        val invalidFile = File(tempDir, "invalid.ttf").apply {
            writeBytes("not-a-valid-font-header".toByteArray())
        }
        vm.importCustomFont(Uri.fromFile(invalidFile))
        waitUntil { vm.customFontPath.value == null }
        assertNull(vm.customFontPath.value)
        assertNull(vm.customFontFamily.value)
        assertEquals(DisplayFont.SYSTEM_DEFAULT, vm.displayFont.value)

        // 4. Deleting custom font resets font to SYSTEM_DEFAULT
        vm.setDisplayFont(DisplayFont.SERIF)
        vm.deleteCustomFont()
        assertEquals(DisplayFont.SYSTEM_DEFAULT, vm.displayFont.value)
        assertNull(vm.customFontPath.value)
        assertNull(vm.customFontName.value)
        assertNull(vm.customFontFamily.value)

        // 5. ResetApp restores clean state
        vm.resetApp()
        waitUntil {
            vm.customFontPath.value == null &&
                vm.customFontName.value == null &&
                vm.customFontFamily.value == null &&
                vm.displayFont.value == DisplayFont.SYSTEM_DEFAULT
        }
    }

    @Test
    fun copyOnEqualsEmitsResultOnlyWhenDeveloperToggleIsEnabled() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CalculatorViewModel(app)
        val emitted = mutableListOf<String>()
        val job = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            vm.copyOnEqualsEvents.collect { emitted.add(it) }
        }

        try {
            assertFalse(vm.copyOnEqualsEnabled.value)

            // Disabled by default -> onEquals must NOT emit clipboard event
            vm.onDirectExpressionChange("4+5", 3)
            vm.onEquals()
            waitUntil { vm.result.value == "9" && vm.history.value.isNotEmpty() }
            assertTrue(emitted.isEmpty())

            // Enable Copy-on-Equals -> onEquals emits formatted result
            vm.setCopyOnEqualsEnabled(true)
            waitUntil { vm.copyOnEqualsEnabled.value }
            vm.onDirectExpressionChange("7×8", 3)
            vm.onEquals()
            waitUntil { emitted.contains("56") }
            assertEquals(listOf("56"), emitted)

            // Reset restores default false
            vm.resetApp()
            waitUntil { !vm.copyOnEqualsEnabled.value }
        } finally {
            job.cancel()
        }
    }

    @Test
    fun currencyWidgetHelperHandlesCyclingKeypadInputAndConversions() {
        // Cycling skips the other selected currency to avoid duplicates like EUR -> EUR
        assertEquals("GBP", CurrencyWidgetHelper.cycleCurrencyCode("EUR", "USD"))
        assertEquals("EUR", CurrencyWidgetHelper.cycleCurrencyCode("INR", "USD"))

        // Keypad input handling
        assertEquals("5", CurrencyWidgetHelper.applyKeypadToken("0", "5"))
        assertEquals("50", CurrencyWidgetHelper.applyKeypadToken("5", "0"))
        assertEquals("50,", CurrencyWidgetHelper.applyKeypadToken("50", ","))
        assertEquals("50,", CurrencyWidgetHelper.applyKeypadToken("50,", ","))
        assertEquals("50,2", CurrencyWidgetHelper.applyKeypadToken("50,", "2"))
        assertEquals("50,", CurrencyWidgetHelper.applyKeypadToken("50,2", "DEL"))
        assertEquals("0", CurrencyWidgetHelper.applyKeypadToken("5", "DEL"))
        assertEquals("0", CurrencyWidgetHelper.applyKeypadToken("50,25", "C"))

        // Bidirectional currency conversion math
        val rates = mapOf("EUR" to 1.0, "USD" to 1.10, "GBP" to 0.85, "JPY" to 165.0)
        assertEquals(
            "110",
            CurrencyWidgetHelper.computeCurrencyConversion("100", "EUR", "USD", rates)
        )
        assertEquals(
            "100",
            CurrencyWidgetHelper.computeCurrencyConversion("110", "USD", "EUR", rates)
        )
        assertEquals(
            "1500",
            CurrencyWidgetHelper.computeCurrencyConversion("10", "USD", "JPY", rates)
        )
        assertNull(CurrencyWidgetHelper.computeCurrencyConversion("", "EUR", "USD", rates))
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun currencyWidgetManifestReceiverAndActionsAreConfiguredSafely() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val component = ComponentName(context, CurrencyWidgetReceiver::class.java)

        val receiverInfo = pm.getReceiverInfo(component, PackageManager.GET_META_DATA)
        assertFalse("CurrencyWidgetReceiver must not be exported", receiverInfo.exported)
        assertEquals(
            R.xml.currency_widget_info,
            receiverInfo.metaData?.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER) ?: 0
        )

        val resolved = pm.queryBroadcastReceivers(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName),
            0
        )
        assertTrue(
            resolved.any { it.activityInfo.name == CurrencyWidgetReceiver::class.java.name }
        )

        val widget = CurrencyWidget()
        assertTrue(widget.sizeMode is SizeMode.Responsive)
        assertTrue(CurrencyWidgetReceiver().glanceAppWidget is CurrencyWidget)

        val callbackClasses = listOf(
            SelectCurrencyFieldAction::class.java,
            CycleCurrencyAction::class.java,
            SwapCurrencyAction::class.java,
            CurrencyKeyAction::class.java,
            ConvertCurrencyAction::class.java
        )
        callbackClasses.forEach { clazz ->
            assertNotNull(clazz.getDeclaredConstructor().newInstance())
        }
        val params = actionParametersOf(
            CurrencyWidget.PARAM_FIELD to CurrencyWidget.FIELD_SOURCE,
            CurrencyWidget.PARAM_KEY to "7"
        )
        assertEquals("7", params[CurrencyWidget.PARAM_KEY])

        // Compose GlanceRemoteViews cleanly across responsive sizes
        val remoteViews = GlanceRemoteViews().compose(
            context = context,
            size = CurrencyWidget.SIZE_212X330
        ) {
            GlanceTheme {
                androidx.glance.layout.Box {
                    androidx.glance.text.Text(text = context.getString(R.string.widget_currency_convert))
                }
            }
        }.remoteViews
        assertNotNull(remoteViews)
    }

    @Test
    fun databaseKeyManagerAesGcmEncryptDecryptRoundTrip() {
        val keyGenerator = KeyGenerator.getInstance("AES")
        keyGenerator.init(256)
        val secretKey = keyGenerator.generateKey()
        val rawPassphrase = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
            .toByteArray(Charsets.UTF_8)

        val wrapped1 = DatabaseKeyManager.encryptPassphrase(rawPassphrase, secretKey)
        val wrapped2 = DatabaseKeyManager.encryptPassphrase(rawPassphrase, secretKey)
        assertTrue(wrapped1.isNotBlank())
        assertTrue("Randomized GCM IV must produce distinct ciphertexts", wrapped1 != wrapped2)

        val decrypted1 = DatabaseKeyManager.decryptPassphrase(wrapped1, secretKey)
        val decrypted2 = DatabaseKeyManager.decryptPassphrase(wrapped2, secretKey)
        assertArrayEquals(rawPassphrase, decrypted1)
        assertArrayEquals(rawPassphrase, decrypted2)
    }

    @Test
    fun legacyPlaintextHistoryDatabaseMigratesAndIsPurged() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacyFile = context.getDatabasePath(GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)
        legacyFile.parentFile?.mkdirs()
        GlassCalcDatabase.purgeDatabaseFiles(context, GlassCalcDatabase.LEGACY_UNENCRYPTED_DATABASE_NAME)

        FrameworkSQLiteDatabase.openOrCreateDatabase(legacyFile, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS history_entries (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "expression TEXT NOT NULL, " +
                    "result TEXT NOT NULL, " +
                    "timestamp INTEGER NOT NULL)"
            )
            db.execSQL("INSERT INTO history_entries (expression, result, timestamp) VALUES ('3+4', '7', 1000)")
            db.execSQL("INSERT INTO history_entries (expression, result, timestamp) VALUES ('8×5', '40', 2000)")
        }
        assertTrue(legacyFile.exists())

        val readResult = GlassCalcDatabase.readLegacyPlaintextDatabase(context)
        assertTrue(readResult.readSucceeded)
        val extracted = readResult.entries
        assertEquals(2, extracted.size)
        assertEquals("3+4", extracted[0].expression)
        assertEquals("7", extracted[0].result)
        assertEquals("8×5", extracted[1].expression)
        assertEquals("40", extracted[1].result)
        assertTrue("Plaintext legacy DB must remain until target insert commits", legacyFile.exists())

        val targetDb = GlassCalcDatabase.createInMemory(context)
        try {
            GlassCalcDatabase.migrateLegacyEntriesOnOpen(context, targetDb.openHelper.writableDatabase, extracted)
            assertFalse("Plaintext legacy DB must be deleted after migration", legacyFile.exists())
        } finally {
            targetDb.close()
        }
    }

    @Test
    fun apkIntegrityCheckerVerifiesSha256AndBlocksTamperedCurrencyRequests() = runBlocking {
        val certBytes = "mock-release-certificate-der-payload".toByteArray(Charsets.UTF_8)
        val expectedSha256 = ApkIntegrityChecker.computeSha256Hex(certBytes)
        val formattedWithColons = expectedSha256.chunked(2).joinToString(":").lowercase()

        val validResult = ApkIntegrityChecker.verifyCertificates(
            certificateBytesList = listOf(certBytes),
            expectedReleaseSha256 = formattedWithColons,
            allowDebugBypass = false
        )
        assertTrue(validResult.isValid)
        assertFalse(validResult.isTampered)
        assertEquals(expectedSha256, validResult.actualSha256)

        val tamperedBytes = "tampered-certificate".toByteArray(Charsets.UTF_8)
        val tamperedResult = ApkIntegrityChecker.verifyCertificates(
            certificateBytesList = listOf(tamperedBytes),
            expectedReleaseSha256 = expectedSha256,
            allowDebugBypass = false
        )
        assertFalse(tamperedResult.isValid)
        assertTrue(tamperedResult.isTampered)

        assertEquals(
            "8D3617F3520ADBEA7DC3C9A0C59B338361245CA8D7306B82570D20FB237E48A3",
            ApkIntegrityChecker.EXPECTED_RELEASE_CERT_SHA256
        )

        val debugBypassResult = ApkIntegrityChecker.verifyCertificates(
            certificateBytesList = listOf(tamperedBytes),
            expectedReleaseSha256 = expectedSha256,
            allowDebugBypass = true
        )
        assertTrue(debugBypassResult.isValid)
        assertFalse(debugBypassResult.isTampered)
        assertTrue(debugBypassResult.isDebugBuild)

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val debugAppCheck = ApkIntegrityChecker.verifyAppSignature(
            context = appContext,
            allowDebugBypass = true
        )
        assertTrue(debugAppCheck.isValid)
        assertFalse(debugAppCheck.isTampered)
        assertTrue(debugAppCheck.isDebugBuild)

        // Verify CurrencyRepository blocks network calls when integrity check fails
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        var apiWasCalled = false
        val fakeApi = object : FrankfurterApiService {
            override suspend fun getLatestRates(base: String, quotes: String?): FrankfurterRatesResponse {
                apiWasCalled = true
                return FrankfurterRatesResponse(amount = 1.0, base = base, date = "2026-01-01", rates = emptyMap())
            }
        }
        val repo = CurrencyRepository(
            context = app,
            preferences = prefs,
            apiServiceOverride = fakeApi,
            isIntegrityAllowed = { false }
        )
        repo.loadRatesIfNeeded(forceRefresh = true)
        assertFalse("Currency API must not be invoked when APK integrity is compromised", apiWasCalled)
        assertTrue(repo.ratesState.value.hasError)
        assertTrue(repo.ratesState.value.rates.isEmpty())
    }

    @Test
    fun performanceManagerDetectsHardwareAndEnforcesLowEndBelowApi31() {
        val lowRamTier = PerformanceManager.detectHardwareTierFromSpecs(
            HardwareDeviceSpecs(isLowRamDevice = true, totalRamMb = 8192L, cpuCores = 8, sdkInt = 35)
        )
        assertEquals(PerformanceTier.LOW_END, lowRamTier)

        val oldSdkTier = PerformanceManager.detectHardwareTierFromSpecs(
            HardwareDeviceSpecs(isLowRamDevice = false, totalRamMb = 8192L, cpuCores = 8, sdkInt = 28)
        )
        assertEquals(PerformanceTier.LOW_END, oldSdkTier)

        val midTier = PerformanceManager.detectHardwareTierFromSpecs(
            HardwareDeviceSpecs(isLowRamDevice = false, totalRamMb = 6144L, cpuCores = 6, sdkInt = 34)
        )
        assertEquals(PerformanceTier.MID_RANGE, midTier)

        val highTier = PerformanceManager.detectHardwareTierFromSpecs(
            HardwareDeviceSpecs(isLowRamDevice = false, totalRamMb = 8192L, cpuCores = 8, sdkInt = 35)
        )
        assertEquals(PerformanceTier.HIGH_END, highTier)

        // API < 31 strictly clamps even manual HIGH_END override to LOW_END and disables all depth/micro-animations
        val clampedProfile = PerformanceManager.resolveProfile(
            hardwareTier = PerformanceTier.HIGH_END,
            isManualOverride = true,
            manualTier = PerformanceTier.HIGH_END,
            effectiveApiLevel = 29
        )
        assertEquals(PerformanceTier.LOW_END, clampedProfile.effectiveTier)
        assertTrue(clampedProfile.isForcedLowEndByApi)
        assertTrue(clampedProfile.isManualAboveHardware)
        assertFalse(clampedProfile.supportsBlur)
        assertFalse(clampedProfile.allowIdleAnimations)
        assertFalse(clampedProfile.allowParallax)
        assertFalse(clampedProfile.allowColoredShadows)
        assertFalse(clampedProfile.allowSpecularHighlights)
        assertFalse(clampedProfile.allowAccentRippleGlow)
        assertFalse(clampedProfile.allowButtonBounce)
        assertFalse(clampedProfile.allowOdometerResult)

        // API >= 31 on MID_RANGE enables parallax, shadows, glow, bounce, and odometer, while disabling HIGH_END-only specular highlights
        val midProfile = PerformanceManager.resolveProfile(
            hardwareTier = PerformanceTier.MID_RANGE,
            isManualOverride = false,
            manualTier = PerformanceTier.MID_RANGE,
            effectiveApiLevel = 35
        )
        assertEquals(PerformanceTier.MID_RANGE, midProfile.effectiveTier)
        assertFalse(midProfile.isForcedLowEndByApi)
        assertTrue(midProfile.supportsBlur)
        assertTrue(midProfile.allowIdleAnimations)
        assertTrue(midProfile.allowParallax)
        assertTrue(midProfile.allowColoredShadows)
        assertFalse(midProfile.allowSpecularHighlights)
        assertTrue(midProfile.allowAccentRippleGlow)
        assertTrue(midProfile.allowButtonBounce)
        assertTrue(midProfile.allowOdometerResult)

        // API >= 31 on LOW_END disables all heavy depth and micro-animation effects
        val lowProfile = PerformanceManager.resolveProfile(
            hardwareTier = PerformanceTier.HIGH_END,
            isManualOverride = true,
            manualTier = PerformanceTier.LOW_END,
            effectiveApiLevel = 35
        )
        assertEquals(PerformanceTier.LOW_END, lowProfile.effectiveTier)
        assertFalse(lowProfile.supportsBlur)
        assertFalse(lowProfile.allowIdleAnimations)
        assertFalse(lowProfile.allowParallax)
        assertFalse(lowProfile.allowColoredShadows)
        assertFalse(lowProfile.allowSpecularHighlights)
        assertFalse(lowProfile.allowAccentRippleGlow)
        assertFalse(lowProfile.allowButtonBounce)
        assertFalse(lowProfile.allowOdometerResult)

        // API >= 31 allows HIGH_END blur, idle animations, and all depth & micro-animation effects including specular highlights
        val fullProfile = PerformanceManager.resolveProfile(
            hardwareTier = PerformanceTier.MID_RANGE,
            isManualOverride = true,
            manualTier = PerformanceTier.HIGH_END,
            effectiveApiLevel = 35
        )
        assertEquals(PerformanceTier.HIGH_END, fullProfile.effectiveTier)
        assertFalse(fullProfile.isForcedLowEndByApi)
        assertTrue(fullProfile.isManualAboveHardware)
        assertTrue(fullProfile.supportsBlur)
        assertTrue(fullProfile.allowIdleAnimations)
        assertTrue(fullProfile.allowParallax)
        assertTrue(fullProfile.allowColoredShadows)
        assertTrue(fullProfile.allowSpecularHighlights)
        assertTrue(fullProfile.allowAccentRippleGlow)
        assertTrue(fullProfile.allowButtonBounce)
        assertTrue(fullProfile.allowOdometerResult)

        // Unknown RAM (0 MB when getMemoryInfo fails) must fall back conservatively to MID_RANGE
        val unknownRamTier = PerformanceManager.detectHardwareTierFromSpecs(
            HardwareDeviceSpecs(isLowRamDevice = false, totalRamMb = 0L, cpuCores = 8, sdkInt = 35)
        )
        assertEquals(PerformanceTier.MID_RANGE, unknownRamTier)

        // API 30 (Android 11) high-end hardware must be detected as HIGH_END and retain all non-blur effects
        val android11HighTier = PerformanceManager.detectHardwareTierFromSpecs(
            HardwareDeviceSpecs(isLowRamDevice = false, totalRamMb = 8192L, cpuCores = 8, sdkInt = 30)
        )
        assertEquals(PerformanceTier.HIGH_END, android11HighTier)
        val android11HighProfile = PerformanceManager.resolveProfile(
            hardwareTier = android11HighTier,
            isManualOverride = false,
            manualTier = PerformanceTier.HIGH_END,
            effectiveApiLevel = 30
        )
        assertEquals(PerformanceTier.HIGH_END, android11HighProfile.effectiveTier)
        assertFalse(android11HighProfile.isForcedLowEndByApi)
        assertFalse(android11HighProfile.supportsBlur)
        assertTrue(android11HighProfile.allowIdleAnimations)
        assertTrue(android11HighProfile.allowParallax)
        assertTrue(android11HighProfile.allowColoredShadows)
        assertTrue(android11HighProfile.allowSpecularHighlights)
        assertTrue(android11HighProfile.allowAccentRippleGlow)
        assertTrue(android11HighProfile.allowButtonBounce)
        assertTrue(android11HighProfile.allowOdometerResult)
        assertTrue(android11HighProfile.allowBorderGlow)
        assertTrue(android11HighProfile.allowAnimatedBorderGlow)
        assertEquals(1.0f, android11HighProfile.borderGlowQualityScale)

        // API 31-32 and API 36+ keep HIGH_END/MID_RANGE effects while matching hardware blur guard (33..35)
        listOf(31, 32, 36).forEach { api ->
            val profile = PerformanceManager.resolveProfile(
                hardwareTier = PerformanceTier.HIGH_END,
                isManualOverride = false,
                manualTier = PerformanceTier.HIGH_END,
                effectiveApiLevel = api
            )
            assertEquals(PerformanceTier.HIGH_END, profile.effectiveTier)
            assertFalse(profile.isForcedLowEndByApi)
            assertFalse("Expected supportsBlur=false on API $api", profile.supportsBlur)
            assertTrue(profile.allowBorderGlow)
            assertTrue(profile.allowParallax)
        }
        val api33Profile = PerformanceManager.resolveProfile(
            hardwareTier = PerformanceTier.HIGH_END,
            isManualOverride = false,
            manualTier = PerformanceTier.HIGH_END,
            effectiveApiLevel = 33
        )
        assertTrue(api33Profile.supportsBlur)
    }

    @Test
    fun calculatorViewModelRestoresWarmStartStateSynchronouslyFromSavedStateHandle() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle(
            mapOf(
                "calc_expression" to "12+30",
                "calc_cursor" to 2,
                "calc_result" to "42",
                "calc_scientific_expanded" to true,
                "calc_graph_locked" to true
            )
        )
        val vm = CalculatorViewModel(app, handle)

        assertEquals("12+30", vm.expression.value)
        assertEquals(2, vm.cursorPosition.value)
        assertEquals("42", vm.result.value)
        assertTrue(vm.isScientificExpanded.value)
        assertTrue(vm.isGraphLocked.value)

        vm.toggleScientificPanel()
        vm.setGraphLocked(false)
        assertFalse(vm.isScientificExpanded.value)
        assertFalse(vm.isGraphLocked.value)
        assertEquals(false, handle.get<Boolean>("calc_scientific_expanded"))
        assertEquals(false, handle.get<Boolean>("calc_graph_locked"))
    }
}
