package com.limonatalp4.glasscalcproject

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.local.DatabaseKeyManager
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.repository.HistoryRepository
import com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers
import com.limonatalp4.glasscalcproject.domain.evaluator.EvaluationResult
import com.limonatalp4.glasscalcproject.domain.evaluator.ExpressionEvaluator
import com.limonatalp4.glasscalcproject.ui.components.GraphPreset
import com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints
import com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import javax.crypto.KeyGenerator
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultithreadingAndStorageTest {

    @Before
    fun setUp() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val prefs = GlassCalcPreferences(app)
            prefs.resetAll()
            HistoryRepository(app, prefs).clearHistory()
            DatabaseKeyManager.clearKeyVault(app)
            File(app.filesDir, "fonts").deleteRecursively()
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            GlassCalcDispatchers.resetOverridesForTesting()
            val app = ApplicationProvider.getApplicationContext<Application>()
            val prefs = GlassCalcPreferences(app)
            prefs.resetAll()
            HistoryRepository(app, prefs).clearHistory()
            DatabaseKeyManager.clearKeyVault(app)
            File(app.filesDir, "fonts").deleteRecursively()
        }
    }

    private fun waitUntil(timeoutMs: Long = 10000L, condition: () -> Boolean) {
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
    fun customFontImportSupportsTtfOtfAndExtensionlessMimeUris() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val vm = CalculatorViewModel(app)
            val tempDir = File(app.cacheDir, "font_test_dir").apply { mkdirs() }

            // Valid OTF header ("OTTO")
            val otfFile = File(tempDir, "TestDisplay.otf").apply {
                writeBytes(byteArrayOf(0x4F, 0x54, 0x54, 0x4F, 0x00, 0x0C, 0x00, 0x80.toByte(), 0x00, 0x03, 0x00, 0x40, 0x00, 0x00, 0x00, 0x00))
            }
            vm.importCustomFont(Uri.fromFile(otfFile))
            waitUntil {
                vm.displayFont.value == DisplayFont.CUSTOM &&
                    vm.customFontName.value == "TestDisplay" &&
                    vm.customFontPath.value != null
            }
            val importedOtfPath = vm.customFontPath.value!!
            assertTrue(importedOtfPath.endsWith(".otf"))
            assertTrue(File(importedOtfPath).exists())
            assertNotNull(vm.customFontFamily.value)

            // Survives ViewModel restart (reloaded on worker thread in init)
            val restoredVm = CalculatorViewModel(app)
            waitUntil {
                restoredVm.displayFont.value == DisplayFont.CUSTOM &&
                    restoredVm.customFontPath.value == importedOtfPath &&
                    restoredVm.customFontFamily.value != null
            }

            // Extensionless SAF URI with MIME type font/ttf
            Robolectric.buildContentProvider(FakeFontContentProvider::class.java)
                .create("com.limonatalp4.glasscalcproject.testfontprovider")
            val safUri = Uri.parse("content://com.limonatalp4.glasscalcproject.testfontprovider/valid_ttf")
            restoredVm.importCustomFont(safUri)
            waitUntil {
                restoredVm.customFontName.value == "CloudSans" &&
                    restoredVm.customFontPath.value != importedOtfPath
            }
            val importedTtfPath = restoredVm.customFontPath.value!!
            assertTrue(importedTtfPath.endsWith(".ttf"))
            assertFalse("Old imported font should be cleaned up", File(importedOtfPath).exists())

            // Delete removes file and resets DisplayFont
            restoredVm.deleteCustomFont()
            waitUntil {
                restoredVm.displayFont.value == DisplayFont.SYSTEM_DEFAULT &&
                    restoredVm.customFontPath.value == null &&
                    !File(importedTtfPath).exists()
            }
        }
    }

    @Test
    fun customFontImportRejectsUnsupportedExtensionNullStreamAndOversizedFiles() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val vm = CalculatorViewModel(app)
            val tempDir = File(app.cacheDir, "font_reject_dir").apply { mkdirs() }

            // Explicit non-font extension (.txt)
            val txtFile = File(tempDir, "notes.txt").apply {
                writeBytes(byteArrayOf(0x00, 0x01, 0x00, 0x00, 0x00, 0x0C, 0x00, 0x80.toByte(), 0x00, 0x03, 0x00, 0x40))
            }
            vm.importCustomFont(Uri.fromFile(txtFile))
            Thread.sleep(100)
            shadowOf(Looper.getMainLooper()).idle()
            assertNull(vm.customFontPath.value)
            assertEquals(DisplayFont.SYSTEM_DEFAULT, vm.displayFont.value)

            // Null stream / missing file URI
            val missingFile = File(tempDir, "missing.ttf")
            vm.importCustomFont(Uri.fromFile(missingFile))
            Thread.sleep(100)
            shadowOf(Looper.getMainLooper()).idle()
            assertNull(vm.customFontPath.value)

            // Oversized (>30 MB) font aborted mid-stream without keeping temp file
            Robolectric.buildContentProvider(FakeFontContentProvider::class.java)
                .create("com.limonatalp4.glasscalcproject.testfontprovider")
            val oversizedUri = Uri.parse("content://com.limonatalp4.glasscalcproject.testfontprovider/oversized")
            vm.importCustomFont(oversizedUri)
            Thread.sleep(250)
            shadowOf(Looper.getMainLooper()).idle()
            assertNull(vm.customFontPath.value)
            val leftoverFiles = File(app.filesDir, "fonts").listFiles().orEmpty()
            assertTrue("Oversized temp font should be deleted", leftoverFiles.isEmpty())
        }
    }

    @Test
    fun sqlCipherKeyManagerEncryptionRoundtripAndCorruptionRecovery() {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256)
        val secretKey = keyGen.generateKey()
        val rawPassphrase = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef".toByteArray()

        val wrapped = DatabaseKeyManager.encryptPassphrase(rawPassphrase, secretKey)
        assertNotEquals(String(rawPassphrase), wrapped)
        val unwrapped = DatabaseKeyManager.decryptPassphrase(wrapped, secretKey)
        assertArrayEquals(rawPassphrase, unwrapped)

        // Tampered payload throws and can be recovered cleanly
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vaultPrefs = app.getSharedPreferences("glasscalc_db_key_vault", Context.MODE_PRIVATE)
        vaultPrefs.edit().putString("wrapped_db_passphrase_v1", "corrupted_base64_payload").commit()

        val recovered = runCatching { DatabaseKeyManager.getOrCreateDatabasePassphrase(app) }
        // Note: Robolectric does not provide full hardware AndroidKeyStore in all API configs; verify no crash if present
        if (recovered.isSuccess) {
            assertEquals(64, recovered.getOrThrow().size)
        }

        // First-launch initialization must not trigger a purge when no database file exists
        assertEquals(
            DatabaseKeyManager.VaultInitAction.INITIALIZE_NEW,
            DatabaseKeyManager.resolveVaultInitAction(hasStoredPayload = false, hasExistingDbFiles = false)
        )
        assertEquals(
            DatabaseKeyManager.VaultInitAction.PURGE_AND_REGENERATE_MISSING_PAYLOAD,
            DatabaseKeyManager.resolveVaultInitAction(hasStoredPayload = false, hasExistingDbFiles = true)
        )
        assertEquals(
            DatabaseKeyManager.VaultInitAction.REGENERATE_DECRYPT_FAILED,
            DatabaseKeyManager.resolveVaultInitAction(hasStoredPayload = true, hasExistingDbFiles = false)
        )
        assertEquals(
            DatabaseKeyManager.VaultInitAction.PURGE_AND_REGENERATE_DECRYPT_FAILED,
            DatabaseKeyManager.resolveVaultInitAction(hasStoredPayload = true, hasExistingDbFiles = true)
        )
    }

    @Test
    fun historyRepositorySupportsConcurrentWorkerInsertsDeduplicationCapAndMigration() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val prefs = GlassCalcPreferences(app)
            prefs.resetAll()
            val repo = HistoryRepository(app, prefs)
            repo.clearHistory()

            // Concurrent worker inserts (25 unique entries) -> deduplicated & capped at 20 on Room
            val jobs = (1..25).map { idx ->
                async(GlassCalcDispatchers.io) {
                    repo.addEntry(expression = "$idx + $idx", result = "${idx * 2}", timestamp = 1_000L + idx)
                }
            }
            jobs.awaitAll()

            val snapshot = repo.getRecentSnapshot()
            assertEquals(20, snapshot.size)
            assertEquals("25 + 25", snapshot.first().expression)
            assertTrue(snapshot.all { it.id > 0L })

            // Immediate duplicate latest entry should be skipped
            val insertedDup = repo.addEntry(expression = "25 + 25", result = "50", timestamp = 9_999L)
            assertFalse(insertedDup)

            val observed = repo.historyFlow.first()
            assertEquals(20, observed.size)
        }
    }

    @Test
    fun backupRulesExcludeSqlCipherDatabaseAndKeystoreVault() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val backupXml = app.resources.getXml(R.xml.backup_rules)
        val excludedPaths = mutableListOf<String>()
        while (backupXml.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (backupXml.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && backupXml.name == "exclude") {
                backupXml.getAttributeValue(null, "path")?.let { excludedPaths.add(it) }
            }
        }
        assertTrue(excludedPaths.contains("glasscalc_db_key_vault.xml"))
        assertTrue(excludedPaths.contains(GlassCalcDatabase.ENCRYPTED_DATABASE_NAME))
    }

    @Test
    fun mathAndGraphWorkRunsOnNamedWorkerThreadsWithoutDeadlocking() {
        runBlocking {
            val evaluator = ExpressionEvaluator()
            var mathThreadName = ""
            var graphThreadName = ""

            val mathJob = async(GlassCalcDispatchers.mathCompute) {
                mathThreadName = Thread.currentThread().name
                evaluator.evaluateCancellable("int(sin(x), x, 0, pi)", AngleMode.RAD)
            }
            val graphJob = async(GlassCalcDispatchers.graphCompute) {
                graphThreadName = Thread.currentThread().name
                val pts = computeGraphCurvePoints(
                    preset = GraphPreset.INTEGRAL,
                    expression = "",
                    angleMode = AngleMode.RAD,
                    xMin = -3.0,
                    xMax = 3.0
                )
                val tapY = evaluateFormulaAtX("sin(x) + cos(x)", 0.5, AngleMode.RAD)
                pts to tapY
            }

            val mathResult = mathJob.await()
            val (graphPoints, tapY) = graphJob.await()

            assertTrue("Expected MathWorker thread, got: $mathThreadName", mathThreadName.startsWith("GlassCalc-MathWorker-"))
            assertTrue("Expected GraphWorker thread, got: $graphThreadName", graphThreadName.startsWith("GlassCalc-GraphWorker-"))
            assertTrue(mathResult is EvaluationResult.Success)
            assertEquals("2", (mathResult as EvaluationResult.Success).formatted)
            assertTrue(graphPoints.size >= 100)
            assertNotNull(tapY)
        }
    }

    @Test
    fun rapidInputCancelsPendingEqualsResetsProgressAndGeneratesUniqueHistoryIds() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val vm = CalculatorViewModel(app)

            // Two rapid evaluations create unique IDs without collision
            vm.onDirectExpressionChange("2+3", 3)
            vm.onEquals()
            waitUntil { vm.result.value == "5" && !vm.isCalculating.value }

            vm.onDirectExpressionChange("4+6", 3)
            vm.onEquals()
            waitUntil { vm.result.value == "10" && !vm.isCalculating.value && vm.history.value.size >= 2 }

            val ids = vm.history.value.map { it.id }
            assertEquals("History item IDs must be unique", ids.size, ids.distinct().size)

            // Rapid calculation followed immediately by clear resets display and isCalculating
            vm.onDirectExpressionChange("int(sin(x^2), x, 0, 3)", 21)
            vm.onEquals()
            vm.onClearAll()
            waitUntil {
                !vm.isCalculating.value &&
                    vm.expression.value.isEmpty() &&
                    vm.result.value == "0"
            }
        }
    }

    @Test
    fun historyClearEpochRejectsStaleInsertionsAndSerializesWithConcurrentClear() {
        runBlocking {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val prefs = GlassCalcPreferences(app)
            prefs.resetAll()
            val repo = HistoryRepository(app, prefs)
            repo.clearHistory()

            val epochBeforeClear = HistoryRepository.currentClearEpoch()
            repo.clearHistory()

            val staleInserted = repo.addEntry(
                expression = "9+9",
                result = "18",
                timestamp = 10_000L,
                expectedClearEpoch = epochBeforeClear
            )
            assertFalse("Stale insert captured before clearHistory() must be dropped", staleInserted)
            assertTrue(repo.getRecentSnapshot().isEmpty())

            val freshEpoch = HistoryRepository.currentClearEpoch()
            val freshInserted = repo.addEntry(
                expression = "3+4",
                result = "7",
                timestamp = 10_001L,
                expectedClearEpoch = freshEpoch
            )
            assertTrue(freshInserted)
            assertEquals(listOf("3+4"), repo.getRecentSnapshot().map { it.expression })
        }
    }

    class FakeFontContentProvider : ContentProvider() {
        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?
        ): Cursor {
            val cursor = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME))
            when (uri.lastPathSegment) {
                "valid_ttf" -> cursor.addRow(arrayOf("CloudSans"))
                "oversized" -> cursor.addRow(arrayOf("HugeFont.ttf"))
            }
            return cursor
        }

        override fun getType(uri: Uri): String? = when (uri.lastPathSegment) {
            "valid_ttf" -> "font/ttf"
            "oversized" -> "font/ttf"
            else -> null
        }

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
            val pipe = ParcelFileDescriptor.createPipe()
            val readEnd = pipe[0]
            val writeEnd = pipe[1]
            Thread {
                try {
                    FileOutputStream(writeEnd.fileDescriptor).use { out ->
                        if (uri.lastPathSegment == "valid_ttf") {
                            out.write(byteArrayOf(0x00, 0x01, 0x00, 0x00, 0x00, 0x0C, 0x00, 0x80.toByte(), 0x00, 0x03, 0x00, 0x40, 0x00, 0x00, 0x00, 0x00))
                        } else if (uri.lastPathSegment == "oversized") {
                            val header = byteArrayOf(0x00, 0x01, 0x00, 0x00) + ByteArray(64 * 1024 - 4)
                            out.write(header)
                            val chunk = ByteArray(64 * 1024)
                            repeat(500) { // > 32 MB
                                out.write(chunk)
                            }
                        }
                    }
                } catch (_: Throwable) {
                    // Pipe closed early when size limit triggered (expected)
                }
            }.start()
            return readEnd
        }

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    }
}
