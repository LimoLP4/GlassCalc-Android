package com.limonatalp4.glasscalcproject.worker

import android.content.Context
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.performance.PerformanceManager
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
import java.util.concurrent.TimeUnit

object CurrencySyncScheduler {
    internal const val WORK_NAME = "currency_sync_periodic_work"
    const val DEFAULT_INTERVAL_HOURS = 24
    const val MIN_INTERVAL_HOURS = 1
    const val MAX_INTERVAL_HOURS = 24

    fun schedule(
        context: Context,
        enabled: Boolean,
        intervalHours: Int,
        isManualOverride: Boolean = false,
        manualTier: PerformanceTier? = null,
        simulatedApiEnabled: Boolean = false,
        simulatedApiLevel: Int = Build.VERSION.SDK_INT
    ) {
        val appContext = context.applicationContext ?: context
        val workManager = runCatching { WorkManager.getInstance(appContext) }.getOrNull() ?: return
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val hardwareTier = PerformanceManager.detectHardwareTier(appContext)
        val effectiveApiLevel = if (simulatedApiEnabled) simulatedApiLevel else Build.VERSION.SDK_INT
        val profile = PerformanceManager.resolveProfile(
            hardwareTier = hardwareTier,
            isManualOverride = isManualOverride,
            manualTier = manualTier ?: hardwareTier,
            effectiveApiLevel = effectiveApiLevel
        )
        val effectiveHours = CurrencyWidgetPerformancePolicy
            .minBackgroundSyncHours(profile, intervalHours)
            .coerceIn(MIN_INTERVAL_HOURS, MAX_INTERVAL_HOURS)
            .toLong()

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<CurrencySyncWorker>(effectiveHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
