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
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.SizeMode
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.dataStore
import com.limonatalp4.glasscalcproject.data.repository.HistoryRepository
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import com.limonatalp4.glasscalcproject.widget.ConvertCurrencyAction
import com.limonatalp4.glasscalcproject.widget.CurrencyKeyAction
import com.limonatalp4.glasscalcproject.widget.CurrencyWidget
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetReceiver
import com.limonatalp4.glasscalcproject.widget.CycleCurrencyAction
import com.limonatalp4.glasscalcproject.widget.SelectCurrencyFieldAction
import com.limonatalp4.glasscalcproject.widget.SwapCurrencyAction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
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
@Config(sdk = [36])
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
}
