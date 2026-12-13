package com.limonatalp4.glasscalcproject.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import kotlinx.coroutines.CancellationException

class CurrencySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val preferences = GlassCalcPreferences(applicationContext)
            val repository = CurrencyRepository(applicationContext, preferences)
            repository.loadRatesIfNeeded(forceRefresh = true)
            Result.success()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.retry()
        }
    }
}
