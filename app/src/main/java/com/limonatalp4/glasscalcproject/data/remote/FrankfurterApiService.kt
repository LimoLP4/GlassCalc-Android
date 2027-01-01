package com.limonatalp4.glasscalcproject.data.remote

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.Locale

@JsonClass(generateAdapter = true)
data class FrankfurterRateItem(
    val date: String = "",
    val base: String = "EUR",
    val quote: String = "",
    val rate: Double = 1.0
)

@JsonClass(generateAdapter = true)
data class FrankfurterCurrencyItem(
    val iso_code: String = "",
    val name: String = "",
    val symbol: String? = null,
    val type: String? = null
)

@JsonClass(generateAdapter = false)
data class FrankfurterRatesResponse(
    val amount: Double = 1.0,
    val base: String = "EUR",
    val date: String = "",
    val rates: Map<String, Double> = emptyMap()
)

class FrankfurterRatesResponseAdapter : JsonAdapter<FrankfurterRatesResponse>() {

    private fun JsonReader.nextSafeDouble(): Double? {
        return when (peek()) {
            JsonReader.Token.NUMBER -> nextDouble()
            JsonReader.Token.STRING -> nextString().toDoubleOrNull()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextSafeString(): String {
        return when (peek()) {
            JsonReader.Token.STRING -> nextString()
            else -> {
                skipValue()
                ""
            }
        }
    }

    override fun fromJson(reader: JsonReader): FrankfurterRatesResponse {
        return when (reader.peek()) {
            JsonReader.Token.BEGIN_ARRAY -> {
                reader.beginArray()
                var baseCurrency = ""
                var latestDate = ""
                val ratesMap = LinkedHashMap<String, Double>()
                val latestDateByQuote = HashMap<String, String>()
                while (reader.hasNext()) {
                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        reader.beginObject()
                        var itemBase = ""
                        var itemQuote = ""
                        var itemRate: Double? = null
                        var itemDate = ""
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "base" -> itemBase = reader.nextSafeString()
                                "quote" -> itemQuote = reader.nextSafeString()
                                "rate" -> itemRate = reader.nextSafeDouble()
                                "date" -> itemDate = reader.nextSafeString()
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                        val normalizedBase = itemBase.trim().uppercase(Locale.ROOT)
                        val normalizedQuote = itemQuote.trim().uppercase(Locale.ROOT)
                        val normalizedDate = itemDate.trim()
                        if (normalizedBase.isNotEmpty()) {
                            if (baseCurrency.isEmpty()) {
                                baseCurrency = normalizedBase
                            } else if (baseCurrency != normalizedBase) {
                                continue
                            }
                        }
                        if (normalizedDate.isNotEmpty() && (latestDate.isEmpty() || normalizedDate > latestDate)) {
                            latestDate = normalizedDate
                        }
                        if (normalizedQuote.isNotEmpty() && itemRate != null && itemRate.isFinite() && itemRate > 0.0) {
                            val existingDate = latestDateByQuote[normalizedQuote]
                            val shouldReplace = when {
                                existingDate == null -> true
                                normalizedDate.isEmpty() -> existingDate.isEmpty()
                                existingDate.isEmpty() -> true
                                else -> normalizedDate >= existingDate
                            }
                            if (shouldReplace) {
                                ratesMap[normalizedQuote] = itemRate
                                latestDateByQuote[normalizedQuote] = normalizedDate
                            }
                        }
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endArray()
                if (baseCurrency.isEmpty()) baseCurrency = "EUR"
                if (ratesMap.isEmpty()) {
                    throw JsonDataException("Frankfurter rates array contained no valid exchange rates")
                }
                FrankfurterRatesResponse(
                    amount = 1.0,
                    base = baseCurrency,
                    date = latestDate,
                    rates = ratesMap
                )
            }
            JsonReader.Token.BEGIN_OBJECT -> {
                reader.beginObject()
                var amount = 1.0
                var baseCurrency = "EUR"
                var latestDate = ""
                var singleQuote = ""
                var singleRate: Double? = null
                val ratesMap = LinkedHashMap<String, Double>()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "amount" -> amount = reader.nextSafeDouble()?.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                        "base" -> baseCurrency = reader.nextSafeString().trim().uppercase(Locale.ROOT).ifBlank { "EUR" }
                        "date" -> latestDate = reader.nextSafeString().trim()
                        "quote" -> singleQuote = reader.nextSafeString().trim()
                        "rate" -> singleRate = reader.nextSafeDouble()
                        "rates", "quotes" -> {
                            when (reader.peek()) {
                                JsonReader.Token.BEGIN_OBJECT -> {
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        val q = reader.nextName().trim()
                                        val r = reader.nextSafeDouble()
                                        if (q.isNotEmpty() && r != null && r.isFinite() && r > 0.0) {
                                            ratesMap[q.uppercase(Locale.ROOT)] = r
                                        }
                                    }
                                    reader.endObject()
                                }
                                JsonReader.Token.BEGIN_ARRAY -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                            reader.beginObject()
                                            var nestedQuote = ""
                                            var nestedRate: Double? = null
                                            while (reader.hasNext()) {
                                                when (reader.nextName()) {
                                                    "quote" -> nestedQuote = reader.nextSafeString()
                                                    "rate" -> nestedRate = reader.nextSafeDouble()
                                                    else -> reader.skipValue()
                                                }
                                            }
                                            reader.endObject()
                                            val trimmedNestedQuote = nestedQuote.trim()
                                            if (trimmedNestedQuote.isNotEmpty() && nestedRate != null && nestedRate.isFinite() && nestedRate > 0.0) {
                                                ratesMap[trimmedNestedQuote.uppercase(Locale.ROOT)] = nestedRate
                                            }
                                        } else {
                                            reader.skipValue()
                                        }
                                    }
                                    reader.endArray()
                                }
                                else -> reader.skipValue()
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                val trimmedSingleQuote = singleQuote.trim()
                if (trimmedSingleQuote.isNotEmpty() && singleRate != null && singleRate.isFinite() && singleRate > 0.0) {
                    ratesMap[trimmedSingleQuote.uppercase(Locale.ROOT)] = singleRate
                }
                if (ratesMap.isEmpty()) {
                    throw JsonDataException("Frankfurter rates object contained no valid exchange rates")
                }
                FrankfurterRatesResponse(
                    amount = amount,
                    base = baseCurrency,
                    date = latestDate,
                    rates = ratesMap
                )
            }
            else -> {
                reader.skipValue()
                throw JsonDataException("Unexpected JSON token for Frankfurter rates response")
            }
        }
    }

    override fun toJson(writer: JsonWriter, value: FrankfurterRatesResponse?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        val safeAmount = if (value.amount.isFinite() && value.amount > 0.0) value.amount else 1.0
        writer.name("amount").value(safeAmount)
        writer.name("base").value(value.base)
        writer.name("date").value(value.date)
        writer.name("rates")
        writer.beginObject()
        for ((k, v) in value.rates) {
            if (v.isFinite() && v > 0.0) {
                writer.name(k).value(v)
            }
        }
        writer.endObject()
        writer.endObject()
    }
}

interface FrankfurterApiService {
    @GET("v2/rates")
    suspend fun getLatestRates(
        @Query("base") base: String = "EUR",
        @Query("quotes") quotes: String? = null
    ): FrankfurterRatesResponse

    @GET("v2/currencies")
    suspend fun getCurrencies(): List<FrankfurterCurrencyItem> = emptyList()

    companion object {
        const val BASE_URL = "https://api.frankfurter.dev/"
    }
}
