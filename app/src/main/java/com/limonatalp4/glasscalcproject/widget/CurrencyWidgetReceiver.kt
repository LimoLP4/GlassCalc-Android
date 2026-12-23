package com.limonatalp4.glasscalcproject.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CurrencyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CurrencyWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val validIds = filterValidAppWidgetIds(context, appWidgetManager, appWidgetIds)
        if (validIds.isNotEmpty()) {
            super.onUpdate(context, appWidgetManager, validIds)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        if (!isValidAppWidgetId(context, appWidgetManager, appWidgetId)) {
            return
        }
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val appContext = context.applicationContext ?: context
                    val currentManager = AppWidgetManager.getInstance(appContext) ?: return@withTimeoutOrNull
                    if (!isValidAppWidgetId(appContext, currentManager, appWidgetId)) {
                        return@withTimeoutOrNull
                    }
                    val manager = GlanceAppWidgetManager(appContext)
                    val glanceId = manager.getGlanceIdBy(appWidgetId)
                    glanceAppWidget.update(appContext, glanceId)
                }
            } catch (_: Throwable) {
                // Ignore if widget ID is not yet registered or was removed
            } finally {
                pendingResult?.let { runCatching { it.finish() } }
            }
        }
    }

    private fun filterValidAppWidgetIds(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ): IntArray {
        return appWidgetIds.filter { id ->
            isValidAppWidgetId(context, appWidgetManager, id)
        }.toIntArray()
    }

    private fun isValidAppWidgetId(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ): Boolean {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return false
        val info = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
            ?: return false
        val expectedProvider = ComponentName(context, CurrencyWidgetReceiver::class.java)
        return info.provider == null || info.provider == expectedProvider
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == Intent.ACTION_LOCALE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED
        ) {
            val forceUpdate = action != PowerManager.ACTION_POWER_SAVE_MODE_CHANGED
            val pendingResult: BroadcastReceiver.PendingResult? = runCatching { goAsync() }.getOrNull()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    withTimeoutOrNull(8_000L) {
                        CurrencyWidget.updateAllWidgets(
                            context = context.applicationContext ?: context,
                            force = forceUpdate
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.e("CurrencyWidgetReceiver", "Widget broadcast update failed for action=$action", t)
                } finally {
                    pendingResult?.let { runCatching { it.finish() } }
                }
            }
        }
    }
}
