package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.domain.converter.ConversionPair
import com.limonatalp4.glasscalcproject.domain.converter.UnitCategory
import com.limonatalp4.glasscalcproject.domain.converter.UnitConverter
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import java.util.Locale

@Immutable
data class UnitItem(
    val id: String,
    val symbol: String,
    val category: UnitCategory,
    val nameResId: Int,
    val defaultPair: ConversionPair,
    val keywordsResId: Int
)

val ALL_UNIT_ITEMS: List<UnitItem> by lazy {
    listOf(
        // Length
        UnitItem("meter", "m", UnitCategory.LENGTH, R.string.unit_name_meter, UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "ft" }, R.string.unit_keywords_meter),
        UnitItem("feet", "ft", UnitCategory.LENGTH, R.string.unit_name_feet, UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "ft" }, R.string.unit_keywords_feet),
        UnitItem("centimeter", "cm", UnitCategory.LENGTH, R.string.unit_name_centimeter, UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "cm" }, R.string.unit_keywords_centimeter),
        UnitItem("millimeter", "mm", UnitCategory.LENGTH, R.string.unit_name_millimeter, UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "mm" }, R.string.unit_keywords_millimeter),
        UnitItem("nanometer", "nm", UnitCategory.LENGTH, R.string.unit_name_nanometer, UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "nm" }, R.string.unit_keywords_nanometer),
        UnitItem("inch", "in", UnitCategory.LENGTH, R.string.unit_name_inch, UnitConverter.CONVERSIONS.first { it.unitFrom == "cm" && it.unitTo == "in" }, R.string.unit_keywords_inch),
        UnitItem("kilometer", "km", UnitCategory.LENGTH, R.string.unit_name_kilometer, UnitConverter.CONVERSIONS.first { it.unitFrom == "km" && it.unitTo == "mi" }, R.string.unit_keywords_kilometer),
        UnitItem("mile", "mi", UnitCategory.LENGTH, R.string.unit_name_mile, UnitConverter.CONVERSIONS.first { it.unitFrom == "km" && it.unitTo == "mi" }, R.string.unit_keywords_mile),

        // Mass
        UnitItem("kilogram", "kg", UnitCategory.MASS, R.string.unit_name_kilogram, UnitConverter.CONVERSIONS.first { it.unitFrom == "kg" && it.unitTo == "lb" }, R.string.unit_keywords_kilogram),
        UnitItem("pound", "lb", UnitCategory.MASS, R.string.unit_name_pound, UnitConverter.CONVERSIONS.first { it.unitFrom == "kg" && it.unitTo == "lb" }, R.string.unit_keywords_pound),
        UnitItem("ton", "t", UnitCategory.MASS, R.string.unit_name_ton, UnitConverter.CONVERSIONS.first { it.unitFrom == "kg" && it.unitTo == "t" }, R.string.unit_keywords_ton),

        // Temperature
        UnitItem("celsius", "°C", UnitCategory.TEMPERATURE, R.string.unit_name_celsius, UnitConverter.CONVERSIONS.first { it.unitFrom == "°C" && it.unitTo == "°F" }, R.string.unit_keywords_celsius),
        UnitItem("fahrenheit", "°F", UnitCategory.TEMPERATURE, R.string.unit_name_fahrenheit, UnitConverter.CONVERSIONS.first { it.unitFrom == "°C" && it.unitTo == "°F" }, R.string.unit_keywords_fahrenheit),
        UnitItem("kelvin", "K", UnitCategory.TEMPERATURE, R.string.unit_name_kelvin, UnitConverter.CONVERSIONS.first { it.unitFrom == "°C" && it.unitTo == "K" }, R.string.unit_keywords_kelvin),

        // Volume
        UnitItem("liter", "l", UnitCategory.VOLUME, R.string.unit_name_liter, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "gal" }, R.string.unit_keywords_liter),
        UnitItem("milliliter", "ml", UnitCategory.VOLUME, R.string.unit_name_milliliter, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "ml" }, R.string.unit_keywords_milliliter),
        UnitItem("centiliter", "cl", UnitCategory.VOLUME, R.string.unit_name_centiliter, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "cl" }, R.string.unit_keywords_centiliter),
        UnitItem("deciliter", "dl", UnitCategory.VOLUME, R.string.unit_name_deciliter, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "dl" }, R.string.unit_keywords_deciliter),
        UnitItem("cubic_meter", "m³", UnitCategory.VOLUME, R.string.unit_name_cubic_meter, UnitConverter.CONVERSIONS.first { it.unitFrom == "m³" && it.unitTo == "l" }, R.string.unit_keywords_cubic_meter),
        UnitItem("teaspoon", "tsp", UnitCategory.VOLUME, R.string.unit_name_teaspoon, UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "tsp" }, R.string.unit_keywords_teaspoon),
        UnitItem("tablespoon", "tbsp", UnitCategory.VOLUME, R.string.unit_name_tablespoon, UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "tbsp" }, R.string.unit_keywords_tablespoon),
        UnitItem("fluid_ounce", "fl oz", UnitCategory.VOLUME, R.string.unit_name_fluid_ounce, UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "fl oz" }, R.string.unit_keywords_fluid_ounce),
        UnitItem("cup", "cup", UnitCategory.VOLUME, R.string.unit_name_cup, UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "cup" }, R.string.unit_keywords_cup),
        UnitItem("pint", "pt", UnitCategory.VOLUME, R.string.unit_name_pint, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "pt" }, R.string.unit_keywords_pint),
        UnitItem("quart", "qt", UnitCategory.VOLUME, R.string.unit_name_quart, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "qt" }, R.string.unit_keywords_quart),
        UnitItem("gallon", "gal", UnitCategory.VOLUME, R.string.unit_name_gallon, UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "gal" }, R.string.unit_keywords_gallon),

        // Data
        UnitItem("byte", "B", UnitCategory.DATA, R.string.unit_name_byte, UnitConverter.CONVERSIONS.first { it.unitFrom == "B" && it.unitTo == "KB" }, R.string.unit_keywords_byte),
        UnitItem("kilobyte", "KB", UnitCategory.DATA, R.string.unit_name_kilobyte, UnitConverter.CONVERSIONS.first { it.unitFrom == "KB" && it.unitTo == "MB" }, R.string.unit_keywords_kilobyte),
        UnitItem("megabyte", "MB", UnitCategory.DATA, R.string.unit_name_megabyte, UnitConverter.CONVERSIONS.first { it.unitFrom == "MB" && it.unitTo == "GB" }, R.string.unit_keywords_megabyte),
        UnitItem("gigabyte", "GB", UnitCategory.DATA, R.string.unit_name_gigabyte, UnitConverter.CONVERSIONS.first { it.unitFrom == "GB" && it.unitTo == "TB" }, R.string.unit_keywords_gigabyte),
        UnitItem("terabyte", "TB", UnitCategory.DATA, R.string.unit_name_terabyte, UnitConverter.CONVERSIONS.first { it.unitFrom == "GB" && it.unitTo == "TB" }, R.string.unit_keywords_terabyte),

        // Time
        UnitItem("second", "s", UnitCategory.TIME, R.string.unit_name_seconds, UnitConverter.CONVERSIONS.first { it.unitFrom == "s" && it.unitTo == "ms" }, R.string.unit_keywords_second),
        UnitItem("millisecond", "ms", UnitCategory.TIME, R.string.unit_name_milliseconds, UnitConverter.CONVERSIONS.first { it.unitFrom == "s" && it.unitTo == "ms" }, R.string.unit_keywords_millisecond),
        UnitItem("minute", "min", UnitCategory.TIME, R.string.unit_name_minutes, UnitConverter.CONVERSIONS.first { it.unitFrom == "min" && it.unitTo == "s" }, R.string.unit_keywords_minute),
        UnitItem("hour", "h", UnitCategory.TIME, R.string.unit_name_hours, UnitConverter.CONVERSIONS.first { it.unitFrom == "h" && it.unitTo == "min" }, R.string.unit_keywords_hour),
        UnitItem("day", "d", UnitCategory.TIME, R.string.unit_name_days, UnitConverter.CONVERSIONS.first { it.unitFrom == "d" && it.unitTo == "h" }, R.string.unit_keywords_day),

        // Voltage
        UnitItem("volt", "V", UnitCategory.VOLTAGE, R.string.unit_name_volt, UnitConverter.CONVERSIONS.first { it.unitFrom == "V" && it.unitTo == "mV" }, R.string.unit_keywords_volt),
        UnitItem("millivolt", "mV", UnitCategory.VOLTAGE, R.string.unit_name_millivolt, UnitConverter.CONVERSIONS.first { it.unitFrom == "V" && it.unitTo == "mV" }, R.string.unit_keywords_millivolt),
        UnitItem("kilovolt", "kV", UnitCategory.VOLTAGE, R.string.unit_name_kilovolt, UnitConverter.CONVERSIONS.first { it.unitFrom == "kV" && it.unitTo == "V" }, R.string.unit_keywords_kilovolt),

        // Current
        UnitItem("ampere", "A", UnitCategory.CURRENT, R.string.unit_name_ampere, UnitConverter.CONVERSIONS.first { it.unitFrom == "A" && it.unitTo == "mA" }, R.string.unit_keywords_ampere),
        UnitItem("milliampere", "mA", UnitCategory.CURRENT, R.string.unit_name_milliampere, UnitConverter.CONVERSIONS.first { it.unitFrom == "A" && it.unitTo == "mA" }, R.string.unit_keywords_milliampere),
        UnitItem("microampere", "µA", UnitCategory.CURRENT, R.string.unit_name_microampere, UnitConverter.CONVERSIONS.first { it.unitFrom == "mA" && it.unitTo == "µA" }, R.string.unit_keywords_microampere),

        // Power
        UnitItem("watt", "W", UnitCategory.POWER, R.string.unit_name_watt, UnitConverter.CONVERSIONS.first { it.unitFrom == "W" && it.unitTo == "mW" }, R.string.unit_keywords_watt),
        UnitItem("milliwatt", "mW", UnitCategory.POWER, R.string.unit_name_milliwatt, UnitConverter.CONVERSIONS.first { it.unitFrom == "W" && it.unitTo == "mW" }, R.string.unit_keywords_milliwatt),
        UnitItem("kilowatt", "kW", UnitCategory.POWER, R.string.unit_name_kilowatt, UnitConverter.CONVERSIONS.first { it.unitFrom == "kW" && it.unitTo == "W" }, R.string.unit_keywords_kilowatt),
        UnitItem("megawatt", "MW", UnitCategory.POWER, R.string.unit_name_megawatt, UnitConverter.CONVERSIONS.first { it.unitFrom == "MW" && it.unitTo == "kW" }, R.string.unit_keywords_megawatt),

        // Charge
        UnitItem("milliampere_hour", "mAh", UnitCategory.CHARGE, R.string.unit_name_milliampere_hour, UnitConverter.CONVERSIONS.first { it.unitFrom == "mAh" && it.unitTo == "Ah" }, R.string.unit_keywords_milliampere_hour),
        UnitItem("ampere_hour", "Ah", UnitCategory.CHARGE, R.string.unit_name_ampere_hour, UnitConverter.CONVERSIONS.first { it.unitFrom == "mAh" && it.unitTo == "Ah" }, R.string.unit_keywords_ampere_hour),

        // Angle
        UnitItem("degree", "°", UnitCategory.ANGLE, R.string.unit_name_degree, UnitConverter.CONVERSIONS.first { it.unitFrom == "°" && it.unitTo == "rad" }, R.string.unit_keywords_degree),
        UnitItem("radian", "rad", UnitCategory.ANGLE, R.string.unit_name_radian, UnitConverter.CONVERSIONS.first { it.unitFrom == "°" && it.unitTo == "rad" }, R.string.unit_keywords_radian),
        UnitItem("gradian", "gon", UnitCategory.ANGLE, R.string.unit_name_gradian, UnitConverter.CONVERSIONS.first { it.unitFrom == "°" && it.unitTo == "gon" }, R.string.unit_keywords_gradian),

        // Speed
        UnitItem("meter_per_second", "m/s", UnitCategory.SPEED, R.string.unit_name_meter_per_second, UnitConverter.CONVERSIONS.first { it.unitFrom == "m/s" && it.unitTo == "km/h" }, R.string.unit_keywords_meter_per_second),
        UnitItem("kilometer_per_hour", "km/h", UnitCategory.SPEED, R.string.unit_name_kilometer_per_hour, UnitConverter.CONVERSIONS.first { it.unitFrom == "m/s" && it.unitTo == "km/h" }, R.string.unit_keywords_kilometer_per_hour),
        UnitItem("mile_per_hour", "mph", UnitCategory.SPEED, R.string.unit_name_mile_per_hour, UnitConverter.CONVERSIONS.first { it.unitFrom == "km/h" && it.unitTo == "mph" }, R.string.unit_keywords_mile_per_hour),
        UnitItem("knot", "kn", UnitCategory.SPEED, R.string.unit_name_knot, UnitConverter.CONVERSIONS.first { it.unitFrom == "km/h" && it.unitTo == "kn" }, R.string.unit_keywords_knot),

        // Resistance
        UnitItem("ohm", "Ω", UnitCategory.RESISTANCE, R.string.unit_name_ohm, UnitConverter.CONVERSIONS.first { it.unitFrom == "Ω" && it.unitTo == "kΩ" }, R.string.unit_keywords_ohm),
        UnitItem("kiloohm", "kΩ", UnitCategory.RESISTANCE, R.string.unit_name_kiloohm, UnitConverter.CONVERSIONS.first { it.unitFrom == "Ω" && it.unitTo == "kΩ" }, R.string.unit_keywords_kiloohm),
        UnitItem("megaohm", "MΩ", UnitCategory.RESISTANCE, R.string.unit_name_megaohm, UnitConverter.CONVERSIONS.first { it.unitFrom == "kΩ" && it.unitTo == "MΩ" }, R.string.unit_keywords_megaohm),

        // Frequency
        UnitItem("hertz", "Hz", UnitCategory.FREQUENCY, R.string.unit_name_hertz, UnitConverter.CONVERSIONS.first { it.unitFrom == "Hz" && it.unitTo == "kHz" }, R.string.unit_keywords_hertz),
        UnitItem("kilohertz", "kHz", UnitCategory.FREQUENCY, R.string.unit_name_kilohertz, UnitConverter.CONVERSIONS.first { it.unitFrom == "Hz" && it.unitTo == "kHz" }, R.string.unit_keywords_kilohertz),
        UnitItem("megahertz", "MHz", UnitCategory.FREQUENCY, R.string.unit_name_megahertz, UnitConverter.CONVERSIONS.first { it.unitFrom == "kHz" && it.unitTo == "MHz" }, R.string.unit_keywords_megahertz),
        UnitItem("gigahertz", "GHz", UnitCategory.FREQUENCY, R.string.unit_name_gigahertz, UnitConverter.CONVERSIONS.first { it.unitFrom == "MHz" && it.unitTo == "GHz" }, R.string.unit_keywords_gigahertz),

        // Data Rate
        UnitItem("bps", "bps", UnitCategory.DATA_RATE, R.string.unit_name_bps, UnitConverter.CONVERSIONS.first { it.unitFrom == "bps" && it.unitTo == "kbps" }, R.string.unit_keywords_bps),
        UnitItem("kbps", "kbps", UnitCategory.DATA_RATE, R.string.unit_name_kbps, UnitConverter.CONVERSIONS.first { it.unitFrom == "bps" && it.unitTo == "kbps" }, R.string.unit_keywords_kbps),
        UnitItem("mbps", "Mbps", UnitCategory.DATA_RATE, R.string.unit_name_mbps, UnitConverter.CONVERSIONS.first { it.unitFrom == "kbps" && it.unitTo == "Mbps" }, R.string.unit_keywords_mbps),
        UnitItem("gbps", "Gbps", UnitCategory.DATA_RATE, R.string.unit_name_gbps, UnitConverter.CONVERSIONS.first { it.unitFrom == "Mbps" && it.unitTo == "Gbps" }, R.string.unit_keywords_gbps),

        // Energy
        UnitItem("joule", "J", UnitCategory.ENERGY, R.string.unit_name_joule, UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "kJ" }, R.string.unit_keywords_joule),
        UnitItem("kilojoule", "kJ", UnitCategory.ENERGY, R.string.unit_name_kilojoule, UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "kJ" }, R.string.unit_keywords_kilojoule),
        UnitItem("calorie", "cal", UnitCategory.ENERGY, R.string.unit_name_calorie, UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "cal" }, R.string.unit_keywords_calorie),
        UnitItem("kilocalorie", "kcal", UnitCategory.ENERGY, R.string.unit_name_kilocalorie, UnitConverter.CONVERSIONS.first { it.unitFrom == "kJ" && it.unitTo == "kcal" }, R.string.unit_keywords_kilocalorie),
        UnitItem("watt_hour", "Wh", UnitCategory.ENERGY, R.string.unit_name_watt_hour, UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "Wh" }, R.string.unit_keywords_watt_hour),
        UnitItem("kilowatt_hour", "kWh", UnitCategory.ENERGY, R.string.unit_name_kilowatt_hour, UnitConverter.CONVERSIONS.first { it.unitFrom == "Wh" && it.unitTo == "kWh" }, R.string.unit_keywords_kilowatt_hour),

        // Pressure
        UnitItem("pascal", "Pa", UnitCategory.PRESSURE, R.string.unit_name_pascal, UnitConverter.CONVERSIONS.first { it.unitFrom == "Pa" && it.unitTo == "bar" }, R.string.unit_keywords_pascal),
        UnitItem("bar", "bar", UnitCategory.PRESSURE, R.string.unit_name_bar, UnitConverter.CONVERSIONS.first { it.unitFrom == "Pa" && it.unitTo == "bar" }, R.string.unit_keywords_bar),
        UnitItem("psi", "psi", UnitCategory.PRESSURE, R.string.unit_name_psi, UnitConverter.CONVERSIONS.first { it.unitFrom == "bar" && it.unitTo == "psi" }, R.string.unit_keywords_psi),
        UnitItem("atmosphere", "atm", UnitCategory.PRESSURE, R.string.unit_name_atmosphere, UnitConverter.CONVERSIONS.first { it.unitFrom == "bar" && it.unitTo == "atm" }, R.string.unit_keywords_atmosphere),

        // Currency
        UnitItem("eur", "EUR", UnitCategory.CURRENCY, R.string.unit_name_eur, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "USD" }, R.string.unit_keywords_eur),
        UnitItem("usd", "USD", UnitCategory.CURRENCY, R.string.unit_name_usd, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "USD" }, R.string.unit_keywords_usd),
        UnitItem("gbp", "GBP", UnitCategory.CURRENCY, R.string.unit_name_gbp, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "GBP" }, R.string.unit_keywords_gbp),
        UnitItem("chf", "CHF", UnitCategory.CURRENCY, R.string.unit_name_chf, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "CHF" }, R.string.unit_keywords_chf),
        UnitItem("jpy", "JPY", UnitCategory.CURRENCY, R.string.unit_name_jpy, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "JPY" }, R.string.unit_keywords_jpy),
        UnitItem("cad", "CAD", UnitCategory.CURRENCY, R.string.unit_name_cad, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "CAD" }, R.string.unit_keywords_cad),
        UnitItem("aud", "AUD", UnitCategory.CURRENCY, R.string.unit_name_aud, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "AUD" }, R.string.unit_keywords_aud),
        UnitItem("cny", "CNY", UnitCategory.CURRENCY, R.string.unit_name_cny, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "CNY" }, R.string.unit_keywords_cny),
        UnitItem("pln", "PLN", UnitCategory.CURRENCY, R.string.unit_name_pln, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "PLN" }, R.string.unit_keywords_pln),
        UnitItem("sek", "SEK", UnitCategory.CURRENCY, R.string.unit_name_sek, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "SEK" }, R.string.unit_keywords_sek),
        UnitItem("nok", "NOK", UnitCategory.CURRENCY, R.string.unit_name_nok, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "NOK" }, R.string.unit_keywords_nok),
        UnitItem("inr", "INR", UnitCategory.CURRENCY, R.string.unit_name_inr, UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "INR" }, R.string.unit_keywords_inr)
    )
}

@Immutable
data class LocalizedUnitSuggestion(
    val item: UnitItem,
    val localizedName: String,
    val symbol: String,
    val localizedKeywords: List<String> = emptyList()
)

fun filterUnitSuggestions(
    query: String,
    suggestions: List<LocalizedUnitSuggestion>
): List<LocalizedUnitSuggestion> {
    val tokens = tokenizeSearchQuery(query)
    if (tokens.isEmpty()) return emptyList()

    return suggestions.mapNotNull { suggestion ->
        val score = computeMatchScore(
            tokens = tokens,
            primaryNames = listOf(suggestion.localizedName, suggestion.symbol),
            keywords = suggestion.localizedKeywords
        ) ?: return@mapNotNull null
        suggestion to score
    }
    .sortedWith(
        compareBy<Pair<LocalizedUnitSuggestion, Int>> { it.second }
            .thenBy { it.first.localizedName.lowercase(Locale.ROOT) }
    )
    .map { it.first }
}

@Composable
fun UnitConverterSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier,
    onSearchSubmit: (() -> Unit)? = null
) {
    val shape = GlassDialogDefaults.PillShape
    val searchBarBgColor = GlassDialogDefaults.searchBarBackgroundColor(isTiefschwarz)
    val searchBarBorder = LocalGlassProperties.current.containerBorderStroke
    val textColor = MaterialTheme.colorScheme.primary
    val hintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current
    val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
    val currentHapticIntensity by rememberUpdatedState(hapticIntensity)

    val focusRequester = remember { FocusRequester() }
    val pillInteractionSource = remember { MutableInteractionSource() }
    val textFieldInteractionSource = remember { MutableInteractionSource() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isSearchFocused by remember { mutableStateOf(false) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isSearchFocused, imeBottomPx) {
        if (isSearchFocused) {
            delay(80)
            bringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(textFieldInteractionSource) {
        textFieldInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                HapticUtil.performAppHaptic(
                    context = context,
                    view = view,
                    enabled = currentHapticEnabled,
                    intensityLevel = currentHapticIntensity
                )
            }
        }
    }

    val iconPillShape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassDialogDefaults.SearchBarHeight)
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(shape)
            .background(searchBarBgColor)
            .border(searchBarBorder, shape = shape)
            .clickable(
                interactionSource = pillInteractionSource,
                indication = null
            ) {
                HapticUtil.performAppHaptic(
                    context = context,
                    view = view,
                    enabled = currentHapticEnabled,
                    intensityLevel = currentHapticIntensity
                )
                focusRequester.requestFocus()
            }
            .padding(
                start = 6.dp,
                end = if (query.isNotEmpty()) 0.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(iconPillShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .border(
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    ),
                    shape = iconPillShape
                )
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            val searchPlaceholderDesc = stringResource(R.string.converter_search_placeholder)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                interactionSource = textFieldInteractionSource,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onSearchSubmit?.invoke()
                    }
                ),
                textStyle = TextStyle(
                    color = textColor,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        isSearchFocused = focusState.isFocused
                    }
                    .semantics { contentDescription = searchPlaceholderDesc }
                    .testTag("converter_search_input"),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.converter_search_placeholder),
                                color = hintColor,
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
        if (query.isNotEmpty()) {
            val clearInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onClearClick,
                interactionSource = clearInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .pressScale(clearInteraction)
                    .testTag("btn_clear_converter_search")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconPillShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .border(
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            shape = iconPillShape
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.converter_search_clear),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun UnitSuggestionsDropdown(
    suggestions: List<LocalizedUnitSuggestion>,
    onSelectSuggestion: (LocalizedUnitSuggestion) -> Unit,
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val textColor = colorScheme.primary
    val dividerColor = colorScheme.outline.copy(alpha = 0.12f)

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("unit_suggestions_dropdown"),
        shape = GlassDialogDefaults.NestedPanelShape,
        customBgColor = if (isTiefschwarz) Color(0xFF0A0A0A) else colorScheme.surfaceVariant.copy(alpha = 0.45f),
        borderStroke = LocalGlassProperties.current.containerBorderStroke
    ) {
        val displayedSuggestions = remember(suggestions) { suggestions.take(8) }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (isImeVisible) 150.dp else 220.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            if (displayedSuggestions.isEmpty()) {
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = stringResource(R.string.converter_search_empty),
                            color = colorScheme.primary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = displayedSuggestions,
                    key = { _, suggestion -> suggestion.item.id }
                ) { index, suggestion ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (index > 0) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = dividerColor,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectSuggestion(suggestion)
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                                .testTag("unit_suggestion_${suggestion.item.id}"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = suggestion.localizedName,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

// Legacy pair filtering maintained for backwards compatibility and tests
@Immutable
data class LocalizedConversionPair(
    val pair: ConversionPair,
    val localizedLabel: String,
    val localizedCategoryName: String,
    val localizedCategoryKeywords: List<String>
)

fun categoryKeywordsResId(category: UnitCategory): Int = when (category) {
    UnitCategory.LENGTH -> R.string.converter_keywords_length
    UnitCategory.MASS -> R.string.converter_keywords_mass
    UnitCategory.TEMPERATURE -> R.string.converter_keywords_temp
    UnitCategory.VOLUME -> R.string.converter_keywords_volume
    UnitCategory.DATA -> R.string.converter_keywords_data
    UnitCategory.TIME -> R.string.converter_keywords_time
    UnitCategory.VOLTAGE -> R.string.converter_keywords_voltage
    UnitCategory.CURRENT -> R.string.converter_keywords_current
    UnitCategory.POWER -> R.string.converter_keywords_power
    UnitCategory.CHARGE -> R.string.converter_keywords_charge
    UnitCategory.ANGLE -> R.string.converter_keywords_angle
    UnitCategory.SPEED -> R.string.converter_keywords_speed
    UnitCategory.RESISTANCE -> R.string.converter_keywords_resistance
    UnitCategory.FREQUENCY -> R.string.converter_keywords_frequency
    UnitCategory.DATA_RATE -> R.string.converter_keywords_data_rate
    UnitCategory.ENERGY -> R.string.converter_keywords_energy
    UnitCategory.PRESSURE -> R.string.converter_keywords_pressure
    UnitCategory.CURRENCY -> R.string.converter_keywords_currency
}

fun filterConversionPairs(
    query: String,
    localizedPairs: List<LocalizedConversionPair>
): List<ConversionPair> {
    val tokens = tokenizeSearchQuery(query)
    if (tokens.isEmpty()) return emptyList()

    return localizedPairs
        .mapNotNull { entry ->
            val score = computeMatchScore(
                tokens = tokens,
                primaryNames = listOf(
                    entry.pair.unitFrom,
                    entry.pair.unitTo,
                    entry.localizedLabel
                ),
                secondaryNames = listOf(entry.localizedCategoryName),
                keywords = entry.localizedCategoryKeywords
            ) ?: return@mapNotNull null
            entry.pair to score
        }
        .sortedBy { it.second }
        .map { it.first }
}

@Composable
fun ConverterSearchEmptyState(
    isTiefschwarz: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("converter_search_empty"),
        shape = GlassDialogDefaults.SearchEmptyStateShape,
        customBgColor = if (isTiefschwarz) Color.Black else colorScheme.surfaceVariant.copy(alpha = 0.45f),
        borderStroke = LocalGlassProperties.current.containerBorderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.converter_search_empty),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}
