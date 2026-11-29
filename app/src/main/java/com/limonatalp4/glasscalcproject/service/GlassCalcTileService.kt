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
        }
        tile.contentDescription = getString(R.string.qs_tile_desc)
        tile.updateTile()
    }

    private fun findExistingCalculatorTask(): ActivityManager.AppTask? {
        val activityManager = getSystemService(ActivityManager::class.java) ?: return null
        return runCatching {
            activityManager.appTasks.firstOrNull { appTask ->
                val taskInfo = runCatching { appTask.taskInfo }.getOrNull() ?: return@firstOrNull false
                val basePkg = taskInfo.baseActivity?.packageName
                val topClass = taskInfo.topActivity?.className
                basePkg == packageName || topClass == MainActivity::class.java.name
            }
        }.getOrNull()
    }

    private fun launchCalculator() {
        val existingTask = findExistingCalculatorTask()
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val balOptions = ActivityOptions.makeBasic().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    setPendingIntentCreatorBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                } else {
                    setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                }
            }.toBundle()

            val pendingIntent = PendingIntent.getActivity(
                this,
                QS_TILE_REQUEST_CODE,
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
                @Suppress("DEPRECATION")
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
            runCatching { startActivity(launchIntent) }
        }
    }

    companion object {
        private const val QS_TILE_REQUEST_CODE = 1042
    }
}
