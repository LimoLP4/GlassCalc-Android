package com.limonatalp4.glasscalcproject

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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

    @Test
    fun testCustomBackgroundImageAndScrimPersistenceAndReset() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = GlassCalcPreferences(app)
        val vm = CalculatorViewModel(app)

        assertEquals(24, BuildConfig.VERSION_CODE)
        assertEquals("1.4.1", BuildConfig.VERSION_NAME)
        assertNull(vm.customBackgroundUri.value)
        assertEquals(GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA, vm.backgroundScrimAlpha.value, 1e-4f)

        val tempSourceFile = File(app.cacheDir, "test_wallpaper_source.png")
        tempSourceFile.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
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
            assertEquals(
                GlassCalcPreferences.DEFAULT_BACKGROUND_SCRIM_ALPHA,
                restoredVm.backgroundScrimAlpha.value,
                1e-4f
            )
            waitUntil {
                runBlocking {
                    prefs.customBackgroundUriFlow.first() == null &&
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
}
