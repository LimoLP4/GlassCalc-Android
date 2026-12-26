package com.limonatalp4.glasscalcproject.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterApiService
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse
import com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponseAdapter
import com.limonatalp4.glasscalcproject.security.ApkIntegrityChecker
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

@Immutable
data class CurrencyRatesUiState(
    val rates: Map<String, Double> = emptyMap(),
    val base: String = "EUR",
    val date: String = "",
    val fetchedAtMillis: Long = 0L,
    val isLoading: Boolean = false,
    val isFromCache: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val hasError: Boolean = false
) {
    val hasRates: Boolean get() = rates.isNotEmpty()
}

class CurrencyRepository(
    context: Context,
    private val preferences: GlassCalcPreferences,
    apiServiceOverride: FrankfurterApiService? = null,
    private val isIntegrityAllowed: (() -> Boolean)? = null
) {
    private val appContext = context.applicationContext ?: context
    private val refreshMutex = Mutex()

    private val apiService: FrankfurterApiService by lazy {
        apiServiceOverride ?: run {
            val moshi = Moshi.Builder()
                .add(FrankfurterRatesResponse::class.java, FrankfurterRatesResponseAdapter())
                .apply {
                    try {
                        addLast(KotlinJsonAdapterFactory())
                    } catch (_: Throwable) {
                        // KSP codegen fallback
                    }
                }
                .build()
            Retrofit.Builder()
                .baseUrl(FrankfurterApiService.BASE_URL)
                .client(sharedOkHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(FrankfurterApiService::class.java)
        }
    }

    private val _ratesState = MutableStateFlow(CurrencyRatesUiState())
    val ratesState: StateFlow<CurrencyRatesUiState> = _ratesState.asStateFlow()

    suspend fun loadRatesIfNeeded(forceRefresh: Boolean = false) {
        val allowed = isIntegrityAllowed?.invoke()
            ?: !ApkIntegrityChecker.verifyAppSignature(appContext).isTampered
        if (!allowed) {
            _ratesState.value = CurrencyRatesUiState(
                rates = emptyMap(),
                base = DEFAULT_BASE,
                date = "",
                fetchedAtMillis = 0L,
                isLoading = false,
                isFromCache = false,
                isOfflineFallback = false,
                hasError = true
            )
            return
        }
        refreshMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = try {
                preferences.cachedCurrencyRatesFlow.first()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }

            if (!forceRefresh && _ratesState.value.hasRates && (now - _ratesState.value.fetchedAtMillis) in 0L until CACHE_TTL_MS) {
                return
            }

            if (cached != null && cached.rates.isNotEmpty()) {
                val normalizedCached = buildNormalizedRatesMap(cached.base, cached.rates)
                if (normalizedCached.size > 1) {
                    val cacheFresh = (now - cached.fetchedAtMillis) in 0L until CACHE_TTL_MS
                    if (!forceRefresh && cacheFresh) {
                        _ratesState.value = CurrencyRatesUiState(
                            rates = normalizedCached,
                            base = cached.base,
                            date = cached.date,
                            fetchedAtMillis = cached.fetchedAtMillis,
                            isLoading = false,
                            isFromCache = true,
                            isOfflineFallback = false,
                            hasError = false
                        )
                        return
                    }
                    _ratesState.value = CurrencyRatesUiState(
                        rates = normalizedCached,
                        base = cached.base,
                        date = cached.date,
                        fetchedAtMillis = cached.fetchedAtMillis,
                        isLoading = true,
                        isFromCache = true,
                        isOfflineFallback = false,
                        hasError = false
                    )
                } else {
                    _ratesState.value = _ratesState.value.copy(
                        isLoading = true,
                        hasError = false,
                        isOfflineFallback = false
                    )
                }
            } else {
                _ratesState.value = _ratesState.value.copy(
                    isLoading = true,
                    hasError = false,
                    isOfflineFallback = false
                )
            }

            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.getLatestRates(base = DEFAULT_BASE)
                }
                val responseBase = response.base.trim().uppercase(Locale.ROOT)
                val normalized = buildNormalizedRatesMap(
                    base = responseBase,
                    rawRates = response.rates,
                    amount = response.amount
                )
                val hasTargetRates = normalized.keys.any { !it.equals(responseBase, ignoreCase = true) }
                if (!hasTargetRates) {
                    throw IllegalStateException("Currency API returned no target exchange rates")
                }
                val fetchedAt = System.currentTimeMillis()
                try {
                    withContext(Dispatchers.IO) {
                        preferences.saveCachedCurrencyRates(
                            base = responseBase,
                            date = response.date,
                            rates = normalized,
                            fetchedAtMillis = fetchedAt
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // Cache persistence failure should not discard freshly fetched live rates.
                }
                _ratesState.value = CurrencyRatesUiState(
                    rates = normalized,
                    base = responseBase,
                    date = response.date,
                    fetchedAtMillis = fetchedAt,
                    isLoading = false,
                    isFromCache = false,
                    isOfflineFallback = false,
                    hasError = false
                )
            } catch (ce: CancellationException) {
                _ratesState.value = _ratesState.value.copy(isLoading = false)
                throw ce
            } catch (_: Throwable) {
                val fallback = _ratesState.value
                if (fallback.hasRates) {
                    _ratesState.value = fallback.copy(
                        isLoading = false,
                        isFromCache = true,
                        isOfflineFallback = true,
                        hasError = false
                    )
                } else {
                    _ratesState.value = CurrencyRatesUiState(
                        rates = emptyMap(),
                        base = DEFAULT_BASE,
                        date = "",
                        fetchedAtMillis = 0L,
                        isLoading = false,
                        isFromCache = false,
                        isOfflineFallback = false,
                        hasError = true
                    )
                }
            }
        }
    }

    fun clearInMemoryState() {
        _ratesState.value = CurrencyRatesUiState()
    }

    companion object {
        const val DEFAULT_BASE = "EUR"
        const val CACHE_TTL_MS = 60L * 60L * 1000L
        internal const val MAX_RESPONSE_BYTES = 1L * 1024L * 1024L

        internal fun createResponseSizeLimitInterceptor(
            maxBytes: Long = MAX_RESPONSE_BYTES
        ): Interceptor = Interceptor { chain ->
            val response = chain.proceed(chain.request())
            val body = response.body
            val declaredLength = body.contentLength()
            if (declaredLength > maxBytes) {
                response.close()
                throw IOException("Currency API response exceeds size limit ($declaredLength > $maxBytes bytes)")
            }
            val limitedSource = object : ForwardingSource(body.source()) {
                private var totalBytesRead = 0L

                override fun read(sink: Buffer, byteCount: Long): Long {
                    val remaining = maxBytes - totalBytesRead
                    val toRead = if (remaining >= 0L) minOf(byteCount, remaining + 1L) else 1L
                    val bytesRead = super.read(sink, toRead)
                    if (bytesRead != -1L) {
                        totalBytesRead += bytesRead
                        if (totalBytesRead > maxBytes) {
                            throw IOException("Currency API response exceeds size limit ($maxBytes bytes)")
                        }
                    }
                    return bytesRead
                }
            }
            val boundedBody = limitedSource.buffer().asResponseBody(body.contentType(), declaredLength)
            response.newBuilder().body(boundedBody).build()
        }

        private val sharedOkHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
                .followSslRedirects(false)
                .addInterceptor(createResponseSizeLimitInterceptor())
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .build()
        }

        fun buildNormalizedRatesMap(
            base: String,
            rawRates: Map<String, Double>,
            amount: Double = 1.0
        ): Map<String, Double> {
            val scale = if (amount.isFinite() && amount > 0.0) amount else 1.0
            val map = LinkedHashMap<String, Double>(rawRates.size + 1)
            val baseUpper = base.trim().uppercase(Locale.ROOT)
            if (baseUpper.isNotEmpty()) {
                map[baseUpper] = 1.0
            }
            rawRates.forEach { (code, value) ->
                val codeUpper = code.trim().uppercase(Locale.ROOT)
                if (codeUpper.isEmpty() || codeUpper == baseUpper) return@forEach
                if (value.isFinite() && value > 0.0) {
                    val normalizedRate = value / scale
                    if (normalizedRate.isFinite() && normalizedRate > 0.0) {
                        map[codeUpper] = normalizedRate
                    }
                }
            }
            return map
        }

        fun convertCurrency(
            amount: Double,
            fromCurrency: String,
            toCurrency: String,
            rates: Map<String, Double>
        ): Double? {
            if (!amount.isFinite() || rates.isEmpty()) return null
            val fromCode = fromCurrency.trim().uppercase(Locale.ROOT)
            val toCode = toCurrency.trim().uppercase(Locale.ROOT)
            if (fromCode.isEmpty() || toCode.isEmpty()) return null
            if (fromCode == toCode) return amount
            val fromRate = rates[fromCode] ?: return null
            val toRate = rates[toCode] ?: return null
            if (!fromRate.isFinite() || !toRate.isFinite() || fromRate <= 0.0 || toRate <= 0.0) return null
            val converted = amount * (toRate / fromRate)
            return if (converted.isFinite()) converted else null
        }

        fun formatExchangeRate(
            fromCurrency: String,
            toCurrency: String,
            rates: Map<String, Double>
        ): Double? = convertCurrency(1.0, fromCurrency, toCurrency, rates)
    }
}
