package com.limonatalp4.glasscalcproject

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.repository.HistoryRepository
import com.limonatalp4.glasscalcproject.security.AssistantQueryValidator
import com.limonatalp4.glasscalcproject.security.ValidatedAssistantAction
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import com.limonatalp4.glasscalcproject.worker.CurrencySyncScheduler
import kotlinx.coroutines.flow.first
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
@Config(sdk = [35])
class AssistantAndCurrencySyncTest {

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
    fun assistantValidatorNormalizesGermanAndEnglishVoiceQueries() {
        assertEquals("15×4", AssistantQueryValidator.validateAndSanitizeExpression("15 mal 4"))
        assertEquals(
            "15×4",
            AssistantQueryValidator.validateAndSanitizeExpression("Frag GlassCalc, was 15 mal 4 ist")
        )
        assertEquals(
            "10÷2",
            AssistantQueryValidator.validateAndSanitizeExpression("Ask GlassCalc what is 10 divided by 2")
        )
        assertEquals(
            "12+8-3",
            AssistantQueryValidator.validateAndSanitizeExpression("12 plus 8 minus 3")
        )
        assertEquals(
            "sqrt(16)+2^3",
            AssistantQueryValidator.validateAndSanitizeExpression("Quadratwurzel aus 16 plus 2 hoch 3")
        )
        assertEquals(
            "sin(30)",
            AssistantQueryValidator.validateAndSanitizeExpression("sin 30")
        )
        assertEquals(
            "sqrt(16)",
            AssistantQueryValidator.validateAndSanitizeExpression("sqrt 16")
        )
        assertEquals(
            "1e5+2",
            AssistantQueryValidator.validateAndSanitizeExpression("1e5 + 2")
        )
        assertEquals(
            "2.5e-3",
            AssistantQueryValidator.validateAndSanitizeExpression("2.5E-3")
        )
        assertEquals(
            "sqrt(9+16)",
            AssistantQueryValidator.validateAndSanitizeExpression("wurzel aus (9 plus 16)")
        )
        assertEquals(
            "sqrt(sqrt(16))",
            AssistantQueryValidator.validateAndSanitizeExpression("wurzel aus (wurzel aus 16)")
        )
        assertEquals(
            "sqrt(2+sqrt(9+7))",
            AssistantQueryValidator.validateAndSanitizeExpression("wurzel aus (2 plus wurzel aus (9 plus 7))")
        )
        assertEquals(
            "sqrt(pi)",
            AssistantQueryValidator.validateAndSanitizeExpression("square root of pi")
        )
        assertEquals(
            "√16",
            AssistantQueryValidator.validateAndSanitizeExpression("√16")
        )
        assertEquals(
            "5+5",
            AssistantQueryValidator.validateAndSanitizeExpression("frag glasscalc was ist 5+5")
        )
        assertEquals(
            "15×4",
            AssistantQueryValidator.validateAndSanitizeExpression("Frag GlassCalc, was ist 15 mal 4")
        )
        assertEquals(
            "10÷2",
            AssistantQueryValidator.validateAndSanitizeExpression("frag glasscalc wie viel ist 10 durch 2")
        )
        assertEquals(
            "3+4",
            AssistantQueryValidator.validateAndSanitizeExpression("frag glasscalc, wie viel ist 3 plus 4")
        )
        assertEquals(
            "7×8",
            AssistantQueryValidator.validateAndSanitizeExpression("frag glasscalc wieviel ist 7 mal 8")
        )
        assertEquals(
            "2+2",
            AssistantQueryValidator.validateAndSanitizeExpression("Was ist 2+2?")
        )
        assertEquals(
            "15×4",
            AssistantQueryValidator.validateAndSanitizeExpression("What is 15 times 4?")
        )
        assertEquals(
            "10÷2",
            AssistantQueryValidator.validateAndSanitizeExpression("Ask GlassCalc what is 10 divided by 2? please")
        )
        assertEquals(
            "sqrt(-4)",
            AssistantQueryValidator.validateAndSanitizeExpression("wurzel aus minus 4")
        )
        assertEquals(
            "sqrt(-4)",
            AssistantQueryValidator.validateAndSanitizeExpression("wurzel aus - 4")
        )
        assertEquals(
            "sqrt(16)",
            AssistantQueryValidator.validateAndSanitizeExpression("wurzel aus der zahl 16")
        )
        assertEquals(
            "sqrt(16)",
            AssistantQueryValidator.validateAndSanitizeExpression("Was ist die Wurzel aus der Zahl 16?")
        )
    }

    @Test
    fun assistantValidatorRejectsUnsafeAndMalformedQueries() {
        val dangerousInputs = listOf(
            "",
            "   ",
            "sum(i,1,1e9,i)",
            "prod(i,1,100,i)",
            "for(i,1,10,i)",
            "der(x^2, x)",
            "<script>alert(1)</script>",
            "1+1;drop table",
            "exec(system('id'))",
            "(1+2",
            ")1+2(",
            "1+2+",
            "*5+3",
            "hello world",
            "1+".repeat(90)
        )
        dangerousInputs.forEach { input ->
            assertNull("Input should be rejected: $input", AssistantQueryValidator.validateAndSanitizeExpression(input))
        }
    }

    @Test
    fun assistantIntentParsingAndClearingWorkSafely() {
        val calcIntent = Intent(AssistantQueryValidator.ACTION_ASSISTANT_CALCULATE).apply {
            putExtra(AssistantQueryValidator.EXTRA_QUERY, "Frag GlassCalc, was 15 mal 4 ist")
        }
        val parsedCalc = AssistantQueryValidator.parseAndValidateIntent(calcIntent)
        assertEquals(ValidatedAssistantAction.Calculate("15×4"), parsedCalc)

        val deepLinkIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("glasscalc://calculate?query=18%20geteilt%20durch%203")
        )
        assertEquals(
            ValidatedAssistantAction.Calculate("18÷3"),
            AssistantQueryValidator.parseAndValidateIntent(deepLinkIntent)
        )

        val exchangeIntent = Intent(AssistantQueryValidator.ACTION_ASSISTANT_EXCHANGE_RATE).apply {
            putExtra(AssistantQueryValidator.EXTRA_FROM_CURRENCY, "EUR")
            putExtra(AssistantQueryValidator.EXTRA_TO_CURRENCY, "USD")
        }
        assertEquals(
            ValidatedAssistantAction.OpenExchangeRate,
            AssistantQueryValidator.parseAndValidateIntent(exchangeIntent)
        )

        val exchangeUriIntent = Intent(Intent.ACTION_VIEW, Uri.parse("glasscalc://exchange_rate"))
        assertEquals(
            ValidatedAssistantAction.OpenExchangeRate,
            AssistantQueryValidator.parseAndValidateIntent(exchangeUriIntent)
        )

        AssistantQueryValidator.clearAssistantIntentPayload(calcIntent)
        assertEquals(Intent.ACTION_MAIN, calcIntent.action)
        assertNull(calcIntent.data)
        assertFalse(calcIntent.hasExtra(AssistantQueryValidator.EXTRA_QUERY))
    }

    @Test
    fun manifestKeepsMainActivityUnexportedAndExposesAssistantAlias() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val mainInfo = pm.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        assertFalse("MainActivity must remain exported=false", mainInfo.exported)

        val assistantInfo = pm.getActivityInfo(
            ComponentName(context.packageName, "${context.packageName}.MainActivityAssistant"),
            PackageManager.GET_META_DATA
        )
        assertTrue("MainActivityAssistant alias must be exported=true", assistantInfo.exported)
        assertEquals(MainActivity::class.java.name, assistantInfo.targetActivity)

        val resolveCalc = pm.queryIntentActivities(
            Intent(Intent.ACTION_VIEW, Uri.parse("glasscalc://calculate")).setPackage(context.packageName),
            0
        )
        assertTrue(resolveCalc.any { it.activityInfo.name.endsWith("MainActivityAssistant") })

        val resolveFx = pm.queryIntentActivities(
            Intent(Intent.ACTION_VIEW, Uri.parse("glasscalc://exchange_rate")).setPackage(context.packageName),
            0
        )
        assertTrue(resolveFx.any { it.activityInfo.name.endsWith("MainActivityAssistant") })
    }

    @Test
    fun currencySyncPreferencesAndViewModelPersistAndEvaluateAssistantExpression() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)

        assertTrue(prefs.currencySyncEnabledFlow.first())
        assertEquals(CurrencySyncScheduler.DEFAULT_INTERVAL_HOURS, prefs.currencySyncIntervalHoursFlow.first())

        val vm = CalculatorViewModel(app)
        waitUntil {
            vm.currencySyncEnabled.value &&
                vm.currencySyncIntervalHours.value == CurrencySyncScheduler.DEFAULT_INTERVAL_HOURS
        }

        // Set interval to 6h and disable live updates -> interval stays saved at 6
        vm.setCurrencySyncIntervalHours(6)
        waitUntil {
            vm.currencySyncIntervalHours.value == 6 &&
                runBlocking { prefs.currencySyncIntervalHoursFlow.first() == 6 }
        }
        vm.setCurrencySyncEnabled(false)
        waitUntil {
            !vm.currencySyncEnabled.value &&
                runBlocking { !prefs.currencySyncEnabledFlow.first() }
        }
        assertEquals(6, vm.currencySyncIntervalHours.value)
        assertEquals(6, prefs.currencySyncIntervalHoursFlow.first())

        // Assistant calculate action populates expression and computes result
        vm.handleAssistantAction(ValidatedAssistantAction.Calculate("15×4"))
        waitUntil { vm.expression.value == "15×4" && vm.result.value == "60" }

        // Reset restores default ON and 24h
        vm.resetApp()
        waitUntil {
            vm.currencySyncEnabled.value &&
                vm.currencySyncIntervalHours.value == 24 &&
                runBlocking {
                    prefs.currencySyncEnabledFlow.first() &&
                        prefs.currencySyncIntervalHoursFlow.first() == 24
                }
        }
        assertNotNull(CurrencySyncScheduler)
    }

    @Test
    fun assistantSpacedUnaryAndEmptyParenthesesRegressionTest() {
        assertEquals("sin(-30)", AssistantQueryValidator.validateAndSanitizeExpression("sin minus 30"))
        assertEquals("sin(-30)", AssistantQueryValidator.validateAndSanitizeExpression("sin - 30"))
        assertEquals("sin(30)-5", AssistantQueryValidator.validateAndSanitizeExpression("sin 30 minus 5"))
        assertEquals("sin(-pi)", AssistantQueryValidator.validateAndSanitizeExpression("sin minus pi"))
        assertNull(AssistantQueryValidator.validateAndSanitizeExpression("5()"))
        assertNull(AssistantQueryValidator.validateAndSanitizeExpression("sin()"))
        assertNull(AssistantQueryValidator.validateAndSanitizeExpression("sin ( )"))
    }

    @Test
    fun assistantAppActionsViewWithoutUriAndManifestFiltersWork() {
        val viewQueryIntent = Intent(Intent.ACTION_VIEW).apply {
            putExtra(AssistantQueryValidator.EXTRA_QUERY, "9 mal 7")
        }
        assertNull(AssistantQueryValidator.parseAndValidateIntent(viewQueryIntent))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val assistantComponent = ComponentName(context.packageName, "${context.packageName}.MainActivityAssistant")
        val viewExchangeNoUri = Intent(Intent.ACTION_VIEW).apply {
            component = assistantComponent
        }
        assertNull(AssistantQueryValidator.parseAndValidateIntent(viewExchangeNoUri))

        val explicitCalcIntent = Intent(AssistantQueryValidator.ACTION_ASSISTANT_CALCULATE).apply {
            component = assistantComponent
            putExtra(AssistantQueryValidator.EXTRA_QUERY, "9 mal 7")
        }
        assertEquals(
            ValidatedAssistantAction.Calculate("9×7"),
            AssistantQueryValidator.parseAndValidateIntent(explicitCalcIntent)
        )

        val unsafeFactorialIntent = Intent(AssistantQueryValidator.ACTION_ASSISTANT_CALCULATE).apply {
            component = assistantComponent
            putExtra(AssistantQueryValidator.EXTRA_QUERY, "(10^9)!")
        }
        assertNull(AssistantQueryValidator.parseAndValidateIntent(unsafeFactorialIntent))

        val explicitFxIntent = Intent(AssistantQueryValidator.ACTION_ASSISTANT_EXCHANGE_RATE).apply {
            component = assistantComponent
        }
        assertEquals(
            ValidatedAssistantAction.OpenExchangeRate,
            AssistantQueryValidator.parseAndValidateIntent(explicitFxIntent)
        )

        AssistantQueryValidator.clearAssistantIntentPayload(viewQueryIntent)
        assertEquals(Intent.ACTION_MAIN, viewQueryIntent.action)
        assertFalse(viewQueryIntent.hasExtra(AssistantQueryValidator.EXTRA_QUERY))

        val pm = context.packageManager
        val calcIntentResolve = pm.queryIntentActivities(
            Intent("actions.intent.CALCULATE").setPackage(context.packageName),
            0
        )
        assertTrue(calcIntentResolve.any { it.activityInfo.name.endsWith("MainActivityAssistant") })

        val fxIntentResolve = pm.queryIntentActivities(
            Intent("actions.intent.GET_EXCHANGE_RATE").setPackage(context.packageName),
            0
        )
        assertTrue(fxIntentResolve.any { it.activityInfo.name.endsWith("MainActivityAssistant") })
    }

    @Test
    fun assistantOpaqueUriDoesNotCrash() {
        val opaqueIntent = Intent(Intent.ACTION_VIEW, Uri.parse("glasscalc:calculate"))
        assertNull(AssistantQueryValidator.parseAndValidateIntent(opaqueIntent))
        AssistantQueryValidator.clearAssistantIntentPayload(opaqueIntent)
        assertEquals(Intent.ACTION_MAIN, opaqueIntent.action)
        assertNull(opaqueIntent.data)
    }
}
