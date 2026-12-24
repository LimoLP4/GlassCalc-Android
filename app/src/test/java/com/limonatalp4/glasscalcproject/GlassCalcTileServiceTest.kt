package com.limonatalp4.glasscalcproject

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.os.Binder
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.service.GlassCalcTileService
import com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
class GlassCalcTileServiceTest {

    @Test
    @Config(sdk = [33])
    fun onClickOnApi33StartsExportedLauncherAliasAndCollapsesImmediately() {
        val controller = Robolectric.buildService(GlassCalcTileService::class.java).create()
        val service = controller.get()

        service.onTileAdded()
        val tile = service.qsTile
        assertNotNull(tile)
        assertEquals(Tile.STATE_INACTIVE, tile.state)

        service.onClick()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull("Expected launcher alias to be started on single tile click", startedIntent)
        val expectedComponent = AppShortcutManager.resolveActiveLauncherComponent(app)
        assertEquals(expectedComponent, startedIntent.component)
        assertTrue(
            "Tile launch target must be exported so SystemUI on API < 34 can start it",
            app.packageManager.getActivityInfo(startedIntent.component!!, 0).exported
        )
        assertEquals(Intent.ACTION_MAIN, startedIntent.action)
        assertTrue(startedIntent.categories?.contains(Intent.CATEGORY_LAUNCHER) == true)
        assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0)
        assertTrue((startedIntent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0)
    }

    @Test
    @Config(sdk = [35])
    fun onClickOnApi35StartsPendingIntentForExportedLauncherAliasImmediately() {
        val controller = Robolectric.buildService(GlassCalcTileService::class.java).create()
        val service = controller.get()

        val capturedPendingIntents = mutableListOf<PendingIntent>()
        val iqsInterface = Class.forName("android.service.quicksettings.IQSService")
        val proxy = Proxy.newProxyInstance(
            iqsInterface.classLoader,
            arrayOf(iqsInterface)
        ) { _, method, args ->
            if (method.name == "startActivity" && args != null) {
                args.filterIsInstance<PendingIntent>().firstOrNull()?.let { capturedPendingIntents += it }
            }
            null
        }
        TileService::class.java.getDeclaredField("mService").apply {
            isAccessible = true
            set(service, proxy)
        }
        TileService::class.java.getDeclaredField("mTileToken").apply {
            isAccessible = true
            set(service, Binder())
        }

        service.onStartListening()
        val tile = service.qsTile
        assertNotNull(tile)
        assertEquals(Tile.STATE_INACTIVE, tile.state)

        // Tap once, then tap again as when reopening from Recents/background
        service.onClick()
        service.onClick()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val expectedComponent = AppShortcutManager.resolveActiveLauncherComponent(app)
        assertEquals(2, capturedPendingIntents.size)
        capturedPendingIntents.forEach { pendingIntent ->
            val savedIntent = Shadows.shadowOf(pendingIntent).savedIntent
            assertEquals(expectedComponent, savedIntent.component)
            assertEquals(Intent.ACTION_MAIN, savedIntent.action)
            assertTrue(savedIntent.categories?.contains(Intent.CATEGORY_LAUNCHER) == true)
            assertTrue((savedIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
            assertTrue((savedIntent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0)
            assertTrue((savedIntent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0)
        }
    }
}
