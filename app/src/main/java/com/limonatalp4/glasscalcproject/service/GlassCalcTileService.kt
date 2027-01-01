package com.limonatalp4.glasscalcproject.service

import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.limonatalp4.glasscalcproject.MainActivity
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.ui.util.AppShortcutManager
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetConfigActivity

class GlassCalcTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        syncTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { launchCalculator() }
        } else {
            launchCalculator()
        }
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        tile.label = getString(R.string.app_name)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_tile_gc)
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(R.string.nav_calculator)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = getString(R.string.qs_tile_desc)
            tile.contentDescription = getString(R.string.qs_tile_desc)
        }
        tile.updateTile()
    }

    private fun findExistingCalculatorTask(): ActivityManager.AppTask? {
        val activityManager = getSystemService(ActivityManager::class.java) ?: return null
        val mainActivityClass = MainActivity::class.java.name
        val configActivityClass = CurrencyWidgetConfigActivity::class.java.name
        val validLauncherAliases = AppIconOption.entries.mapTo(HashSet()) { it.aliasClassName }
        return runCatching {
            activityManager.appTasks.firstOrNull { appTask ->
                val taskInfo = runCatching { appTask.taskInfo }.getOrNull() ?: return@firstOrNull false
                val baseActivity = taskInfo.baseActivity
                val baseClass = baseActivity?.className
                val topClass = taskInfo.topActivity?.className
                topClass == mainActivityClass ||
                    (baseActivity?.packageName == packageName &&
                        baseClass != null &&
                        baseClass != configActivityClass &&
                        topClass != configActivityClass &&
                        (baseClass == mainActivityClass || baseClass in validLauncherAliases))
            }
        }.getOrNull()
    }

    private fun launchCalculator() {
        val existingTask = findExistingCalculatorTask()
        val launcherComponent = AppShortcutManager.resolveActiveLauncherComponent(this)
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            component = launcherComponent
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val startMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
            } else {
                @Suppress("DEPRECATION")
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            }
            val balOptions = ActivityOptions.makeBasic()
                .setPendingIntentCreatorBackgroundActivityStartMode(startMode)
                .toBundle()

            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                balOptions
            )
            runCatching {
                startActivityAndCollapse(pendingIntent)
            }.onFailure {
                bringExistingTaskOrStartFallback(existingTask, launchIntent)
            }
        } else {
            runCatching {
                @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
                startActivityAndCollapse(launchIntent)
            }.onFailure {
                bringExistingTaskOrStartFallback(existingTask, launchIntent)
            }
        }
    }

    private fun bringExistingTaskOrStartFallback(
        existingTask: ActivityManager.AppTask?,
        launchIntent: Intent
    ) {
        val movedToFront = existingTask?.let { task ->
            runCatching {
                task.moveToFront()
                true
            }.getOrDefault(false)
        } ?: false

        if (!movedToFront) {
            try {
                startActivity(launchIntent)
            } catch (_: Throwable) {
            }
        }
    }
}
