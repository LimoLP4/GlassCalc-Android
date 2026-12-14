package com.limonatalp4.glasscalcproject.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import com.limonatalp4.glasscalcproject.widget.CurrencyWidget
import kotlinx.coroutines.CancellationException

class CurrencySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val integrity = ApkIntegrityChecker.verifyAppSignature(applicationContext)
            if (integrity.isTampered) {
                return Result.failure()
            }
            val preferences = GlassCalcPreferences(applicationContext)
            val repository = CurrencyRepository(
                context = applicationContext,
                preferences = preferences,
                isIntegrityAllowed = { !integrity.isTampered }
            )
            repository.loadRatesIfNeeded(forceRefresh = true)
            val state = repository.ratesState.value
            if (state.hasRates) {
                CurrencyWidget.requestUpdateAll(applicationContext)
                Result.success()
            } else if (state.hasError) {
                Result.retry()
            } else {
                Result.success()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.retry()
        }
    }
}
