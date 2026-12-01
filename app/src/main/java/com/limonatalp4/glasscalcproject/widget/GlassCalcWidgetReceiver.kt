package com.limonatalp4.glasscalcproject.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GlassCalcWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GlassCalcWidget()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext ?: context
                val manager = GlanceAppWidgetManager(appContext)
                val glanceId = manager.getGlanceIdBy(appWidgetId)
                glanceAppWidget.update(appContext, glanceId)
            } catch (_: Throwable) {
                // Ignore if widget ID is not yet registered in GlanceAppWidgetManager
            } finally {
                pendingResult?.let { runCatching { it.finish() } }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == Intent.ACTION_LOCALE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED
        ) {
            val pendingResult: BroadcastReceiver.PendingResult? = runCatching { goAsync() }.getOrNull()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    GlassCalcWidget.updateAllWidgets(context.applicationContext ?: context)
                } finally {
                    pendingResult?.let { runCatching { it.finish() } }
                }
            }
        }
    }
}
