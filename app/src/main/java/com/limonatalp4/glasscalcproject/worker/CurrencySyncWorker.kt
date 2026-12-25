package com.limonatalp4.glasscalcproject.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.preferences.WidgetAppSettings
import com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import com.limonatalp4.glasscalcproject.widget.CurrencyWidget
import com.limonatalp4.glasscalcproject.widget.CurrencyWidgetPerformancePolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class CurrencySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val isIntegrityValid = if (!BuildConfig.DEBUG) {
                val integrity = ApkIntegrityChecker.verifyAppSignature(applicationContext)
                if (integrity.isTampered) {
                    return Result.failure()
                }
                true
            } else {
                true
            }
            val preferences = GlassCalcPreferences(applicationContext)
            val settings = try {
                withTimeoutOrNull(1000L) {
                    preferences.widgetAppSettingsFlow.first()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            } ?: WidgetAppSettings()
            val profile = CurrencyWidgetPerformancePolicy.resolveProfile(applicationContext, settings)

            if (profile.effectiveTier == PerformanceTier.LOW_END || profile.isForcedLowEndByApi) {
                val cached = try {
                    withTimeoutOrNull(1000L) {
                        preferences.cachedCurrencyRatesFlow.first()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (cached != null && cached.rates.isNotEmpty()) {
                    val ageMs = System.currentTimeMillis() - cached.fetchedAtMillis
                    if (ageMs in 0L until CurrencyWidgetPerformancePolicy.LOW_END_CACHE_FRESH_MS) {
                        CurrencyWidget.updateAllWidgets(applicationContext, force = false)
                        return Result.success()
                    }
                }
            }

            val repository = CurrencyRepository(
                context = applicationContext,
                preferences = preferences,
                isIntegrityAllowed = { isIntegrityValid }
            )
            repository.loadRatesIfNeeded(forceRefresh = true)
            val state = repository.ratesState.value
            if (state.hasError || state.isOfflineFallback) {
                Result.retry()
            } else if (state.hasRates) {
                CurrencyWidget.updateAllWidgets(applicationContext, force = true)
                Result.success()
            } else {
                Result.success()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.retry()
        }
    }
}
