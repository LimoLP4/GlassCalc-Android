package com.limonatalp4.glasscalcproject.domain.converter

import androidx.compose.runtime.Immutable
import com.limonatalp4.glasscalcproject.R
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class UnitCategory(val stringResId: Int) {
    LENGTH(R.string.cat_length),
    MASS(R.string.cat_mass),
    TEMPERATURE(R.string.cat_temp),
    VOLUME(R.string.cat_volume),
    DATA(R.string.cat_data),
    TIME(R.string.cat_time),
    VOLTAGE(R.string.cat_voltage),
    CURRENT(R.string.cat_current),
    POWER(R.string.cat_power),
    CHARGE(R.string.cat_charge),
    ANGLE(R.string.cat_angle),
    SPEED(R.string.cat_speed),
    RESISTANCE(R.string.cat_resistance),
    FREQUENCY(R.string.cat_frequency),
    DATA_RATE(R.string.cat_data_rate),
    ENERGY(R.string.cat_energy),
    PRESSURE(R.string.cat_pressure),
    CURRENCY(R.string.cat_currency)
}

@Immutable
data class ConversionPair(
    val category: UnitCategory,
    val unitFrom: String,
    val unitTo: String,
    val labelResId: Int,
    val formulaFromTo: (Double) -> Double,
    val formulaToFrom: (Double) -> Double
)

object UnitConverter {
    private val FORMAT = ThreadLocal.withInitial {
        DecimalFormat("#,##0.######", DecimalFormatSymbols(Locale.GERMANY)).apply {
            isGroupingUsed = false
        }
    }
    private val SCIENTIFIC_FORMAT = ThreadLocal.withInitial {
        DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
    }

    val CONVERSIONS = listOf(
        // Length
        ConversionPair(
            category = UnitCategory.LENGTH,
            unitFrom = "m",
            unitTo = "ft",
            labelResId = R.string.unit_m_ft,
            formulaFromTo = { it * 3.280839895 },
            formulaToFrom = { it / 3.280839895 }
        ),
        ConversionPair(
            category = UnitCategory.LENGTH,
            unitFrom = "m",
            unitTo = "cm",
            labelResId = R.string.unit_m_cm,
            formulaFromTo = { it * 100.0 },
            formulaToFrom = { it / 100.0 }
        ),
        ConversionPair(
            category = UnitCategory.LENGTH,
            unitFrom = "m",
            unitTo = "mm",
            labelResId = R.string.unit_m_mm,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.LENGTH,
            unitFrom = "m",
            unitTo = "nm",
            labelResId = R.string.unit_m_nm,
            formulaFromTo = { it * 1_000_000_000.0 },
            formulaToFrom = { it / 1_000_000_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.LENGTH,
            unitFrom = "cm",
            unitTo = "in",
            labelResId = R.string.unit_cm_in,
            formulaFromTo = { it * 0.3937007874 },
            formulaToFrom = { it / 0.3937007874 }
        ),
        ConversionPair(
            category = UnitCategory.LENGTH,
            unitFrom = "km",
            unitTo = "mi",
            labelResId = R.string.unit_km_mi,
            formulaFromTo = { it * 0.6213711922 },
            formulaToFrom = { it / 0.6213711922 }
        ),
        // Mass
        ConversionPair(
            category = UnitCategory.MASS,
            unitFrom = "kg",
            unitTo = "lb",
            labelResId = R.string.unit_kg_lb,
            formulaFromTo = { it * 2.2046226218 },
            formulaToFrom = { it / 2.2046226218 }
        ),
        ConversionPair(
            category = UnitCategory.MASS,
            unitFrom = "kg",
            unitTo = "t",
            labelResId = R.string.unit_kg_t,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        // Temperature
        ConversionPair(
            category = UnitCategory.TEMPERATURE,
            unitFrom = "°C",
            unitTo = "°F",
            labelResId = R.string.unit_c_f,
            formulaFromTo = { (it * 9.0 / 5.0) + 32.0 },
            formulaToFrom = { (it - 32.0) * 5.0 / 9.0 }
        ),
        ConversionPair(
            category = UnitCategory.TEMPERATURE,
            unitFrom = "°C",
            unitTo = "K",
            labelResId = R.string.unit_c_k,
            formulaFromTo = { it + 273.15 },
            formulaToFrom = { it - 273.15 }
        ),
        ConversionPair(
            category = UnitCategory.TEMPERATURE,
            unitFrom = "°F",
            unitTo = "K",
            labelResId = R.string.unit_f_k,
            formulaFromTo = { (it - 32.0) * 5.0 / 9.0 + 273.15 },
            formulaToFrom = { (it - 273.15) * 9.0 / 5.0 + 32.0 }
        ),
        // Volume
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "l",
            unitTo = "gal",
            labelResId = R.string.unit_l_gal,
            formulaFromTo = { it * 0.2641720524 },
            formulaToFrom = { it / 0.2641720524 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "l",
            unitTo = "ml",
            labelResId = R.string.unit_l_ml,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "l",
            unitTo = "cl",
            labelResId = R.string.unit_l_cl,
            formulaFromTo = { it * 100.0 },
            formulaToFrom = { it / 100.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "l",
            unitTo = "dl",
            labelResId = R.string.unit_l_dl,
            formulaFromTo = { it * 10.0 },
            formulaToFrom = { it / 10.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "m³",
            unitTo = "l",
            labelResId = R.string.unit_m3_l,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "dl",
            unitTo = "ml",
            labelResId = R.string.unit_dl_ml,
            formulaFromTo = { it * 100.0 },
            formulaToFrom = { it / 100.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "cl",
            unitTo = "ml",
            labelResId = R.string.unit_cl_ml,
            formulaFromTo = { it * 10.0 },
            formulaToFrom = { it / 10.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "l",
            unitTo = "qt",
            labelResId = R.string.unit_l_qt,
            formulaFromTo = { it / 0.946352946 },
            formulaToFrom = { it * 0.946352946 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "l",
            unitTo = "pt",
            labelResId = R.string.unit_l_pt,
            formulaFromTo = { it / 0.473176473 },
            formulaToFrom = { it * 0.473176473 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "ml",
            unitTo = "cup",
            labelResId = R.string.unit_ml_cup,
            formulaFromTo = { it / 236.5882365 },
            formulaToFrom = { it * 236.5882365 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "ml",
            unitTo = "fl oz",
            labelResId = R.string.unit_ml_floz,
            formulaFromTo = { it / 29.5735295625 },
            formulaToFrom = { it * 29.5735295625 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "ml",
            unitTo = "tbsp",
            labelResId = R.string.unit_ml_tbsp,
            formulaFromTo = { it / 14.78676478125 },
            formulaToFrom = { it * 14.78676478125 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "ml",
            unitTo = "tsp",
            labelResId = R.string.unit_ml_tsp,
            formulaFromTo = { it / 4.92892159375 },
            formulaToFrom = { it * 4.92892159375 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "gal",
            unitTo = "qt",
            labelResId = R.string.unit_gal_qt,
            formulaFromTo = { it * 4.0 },
            formulaToFrom = { it / 4.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "qt",
            unitTo = "pt",
            labelResId = R.string.unit_qt_pt,
            formulaFromTo = { it * 2.0 },
            formulaToFrom = { it / 2.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "pt",
            unitTo = "cup",
            labelResId = R.string.unit_pt_cup,
            formulaFromTo = { it * 2.0 },
            formulaToFrom = { it / 2.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "cup",
            unitTo = "fl oz",
            labelResId = R.string.unit_cup_floz,
            formulaFromTo = { it * 8.0 },
            formulaToFrom = { it / 8.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLUME,
            unitFrom = "tbsp",
            unitTo = "tsp",
            labelResId = R.string.unit_tbsp_tsp,
            formulaFromTo = { it * 3.0 },
            formulaToFrom = { it / 3.0 }
        ),
        // Data (Binary standard: 1024)
        ConversionPair(
            category = UnitCategory.DATA,
            unitFrom = "B",
            unitTo = "KB",
            labelResId = R.string.unit_b_kb,
            formulaFromTo = { it / 1024.0 },
            formulaToFrom = { it * 1024.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA,
            unitFrom = "KB",
            unitTo = "MB",
            labelResId = R.string.unit_kb_mb,
            formulaFromTo = { it / 1024.0 },
            formulaToFrom = { it * 1024.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA,
            unitFrom = "MB",
            unitTo = "GB",
            labelResId = R.string.unit_mb_gb,
            formulaFromTo = { it / 1024.0 },
            formulaToFrom = { it * 1024.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA,
            unitFrom = "GB",
            unitTo = "TB",
            labelResId = R.string.unit_gb_tb,
            formulaFromTo = { it / 1024.0 },
            formulaToFrom = { it * 1024.0 }
        ),
        // Time
        ConversionPair(
            category = UnitCategory.TIME,
            unitFrom = "s",
            unitTo = "ms",
            labelResId = R.string.unit_s_ms,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.TIME,
            unitFrom = "min",
            unitTo = "s",
            labelResId = R.string.unit_min_s,
            formulaFromTo = { it * 60.0 },
            formulaToFrom = { it / 60.0 }
        ),
        ConversionPair(
            category = UnitCategory.TIME,
            unitFrom = "h",
            unitTo = "min",
            labelResId = R.string.unit_h_min,
            formulaFromTo = { it * 60.0 },
            formulaToFrom = { it / 60.0 }
        ),
        ConversionPair(
            category = UnitCategory.TIME,
            unitFrom = "d",
            unitTo = "h",
            labelResId = R.string.unit_d_h,
            formulaFromTo = { it * 24.0 },
            formulaToFrom = { it / 24.0 }
        ),
        // Voltage
        ConversionPair(
            category = UnitCategory.VOLTAGE,
            unitFrom = "V",
            unitTo = "mV",
            labelResId = R.string.unit_v_mv,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLTAGE,
            unitFrom = "kV",
            unitTo = "V",
            labelResId = R.string.unit_kv_v,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.VOLTAGE,
            unitFrom = "kV",
            unitTo = "mV",
            labelResId = R.string.unit_kv_mv,
            formulaFromTo = { it * 1_000_000.0 },
            formulaToFrom = { it / 1_000_000.0 }
        ),
        // Current
        ConversionPair(
            category = UnitCategory.CURRENT,
            unitFrom = "A",
            unitTo = "mA",
            labelResId = R.string.unit_a_ma,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.CURRENT,
            unitFrom = "mA",
            unitTo = "µA",
            labelResId = R.string.unit_ma_ua,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.CURRENT,
            unitFrom = "A",
            unitTo = "µA",
            labelResId = R.string.unit_a_ua,
            formulaFromTo = { it * 1_000_000.0 },
            formulaToFrom = { it / 1_000_000.0 }
        ),
        // Power
        ConversionPair(
            category = UnitCategory.POWER,
            unitFrom = "W",
            unitTo = "mW",
            labelResId = R.string.unit_w_mw,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.POWER,
            unitFrom = "kW",
            unitTo = "W",
            labelResId = R.string.unit_kw_w,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.POWER,
            unitFrom = "MW",
            unitTo = "kW",
            labelResId = R.string.unit_mw_kw,
            formulaFromTo = { it * 1000.0 },
            formulaToFrom = { it / 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.POWER,
            unitFrom = "MW",
            unitTo = "W",
            labelResId = R.string.unit_mw_w,
            formulaFromTo = { it * 1_000_000.0 },
            formulaToFrom = { it / 1_000_000.0 }
        ),
        // Charge
        ConversionPair(
            category = UnitCategory.CHARGE,
            unitFrom = "mAh",
            unitTo = "Ah",
            labelResId = R.string.unit_mah_ah,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        // Angle
        ConversionPair(
            category = UnitCategory.ANGLE,
            unitFrom = "°",
            unitTo = "rad",
            labelResId = R.string.unit_deg_rad,
            formulaFromTo = { it * Math.PI / 180.0 },
            formulaToFrom = { it * 180.0 / Math.PI }
        ),
        ConversionPair(
            category = UnitCategory.ANGLE,
            unitFrom = "°",
            unitTo = "gon",
            labelResId = R.string.unit_deg_gon,
            formulaFromTo = { it * 10.0 / 9.0 },
            formulaToFrom = { it * 0.9 }
        ),
        ConversionPair(
            category = UnitCategory.ANGLE,
            unitFrom = "rad",
            unitTo = "gon",
            labelResId = R.string.unit_rad_gon,
            formulaFromTo = { it * 200.0 / Math.PI },
            formulaToFrom = { it * Math.PI / 200.0 }
        ),
        // Speed
        ConversionPair(
            category = UnitCategory.SPEED,
            unitFrom = "m/s",
            unitTo = "km/h",
            labelResId = R.string.unit_ms_kmh,
            formulaFromTo = { it * 3.6 },
            formulaToFrom = { it / 3.6 }
        ),
        ConversionPair(
            category = UnitCategory.SPEED,
            unitFrom = "km/h",
            unitTo = "mph",
            labelResId = R.string.unit_kmh_mph,
            formulaFromTo = { it / 1.609344 },
            formulaToFrom = { it * 1.609344 }
        ),
        ConversionPair(
            category = UnitCategory.SPEED,
            unitFrom = "m/s",
            unitTo = "mph",
            labelResId = R.string.unit_ms_mph,
            formulaFromTo = { it / 0.44704 },
            formulaToFrom = { it * 0.44704 }
        ),
        ConversionPair(
            category = UnitCategory.SPEED,
            unitFrom = "km/h",
            unitTo = "kn",
            labelResId = R.string.unit_kmh_kn,
            formulaFromTo = { it / 1.852 },
            formulaToFrom = { it * 1.852 }
        ),
        ConversionPair(
            category = UnitCategory.SPEED,
            unitFrom = "m/s",
            unitTo = "kn",
            labelResId = R.string.unit_ms_kn,
            formulaFromTo = { it * 3.6 / 1.852 },
            formulaToFrom = { it * 1.852 / 3.6 }
        ),
        ConversionPair(
            category = UnitCategory.SPEED,
            unitFrom = "mph",
            unitTo = "kn",
            labelResId = R.string.unit_mph_kn,
            formulaFromTo = { it * 1.609344 / 1.852 },
            formulaToFrom = { it * 1.852 / 1.609344 }
        ),
        // Resistance
        ConversionPair(
            category = UnitCategory.RESISTANCE,
            unitFrom = "Ω",
            unitTo = "kΩ",
            labelResId = R.string.unit_ohm_kohm,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.RESISTANCE,
            unitFrom = "kΩ",
            unitTo = "MΩ",
            labelResId = R.string.unit_kohm_mohm,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.RESISTANCE,
            unitFrom = "Ω",
            unitTo = "MΩ",
            labelResId = R.string.unit_ohm_mohm,
            formulaFromTo = { it / 1_000_000.0 },
            formulaToFrom = { it * 1_000_000.0 }
        ),
        // Frequency
        ConversionPair(
            category = UnitCategory.FREQUENCY,
            unitFrom = "Hz",
            unitTo = "kHz",
            labelResId = R.string.unit_hz_khz,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.FREQUENCY,
            unitFrom = "kHz",
            unitTo = "MHz",
            labelResId = R.string.unit_khz_mhz,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.FREQUENCY,
            unitFrom = "MHz",
            unitTo = "GHz",
            labelResId = R.string.unit_mhz_ghz,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.FREQUENCY,
            unitFrom = "Hz",
            unitTo = "MHz",
            labelResId = R.string.unit_hz_mhz,
            formulaFromTo = { it / 1_000_000.0 },
            formulaToFrom = { it * 1_000_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.FREQUENCY,
            unitFrom = "Hz",
            unitTo = "GHz",
            labelResId = R.string.unit_hz_ghz,
            formulaFromTo = { it / 1_000_000_000.0 },
            formulaToFrom = { it * 1_000_000_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.FREQUENCY,
            unitFrom = "kHz",
            unitTo = "GHz",
            labelResId = R.string.unit_khz_ghz,
            formulaFromTo = { it / 1_000_000.0 },
            formulaToFrom = { it * 1_000_000.0 }
        ),
        // Data Rate (SI decimal: 1000)
        ConversionPair(
            category = UnitCategory.DATA_RATE,
            unitFrom = "bps",
            unitTo = "kbps",
            labelResId = R.string.unit_bps_kbps,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA_RATE,
            unitFrom = "kbps",
            unitTo = "Mbps",
            labelResId = R.string.unit_kbps_mbps,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA_RATE,
            unitFrom = "Mbps",
            unitTo = "Gbps",
            labelResId = R.string.unit_mbps_gbps,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA_RATE,
            unitFrom = "bps",
            unitTo = "Mbps",
            labelResId = R.string.unit_bps_mbps,
            formulaFromTo = { it / 1_000_000.0 },
            formulaToFrom = { it * 1_000_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA_RATE,
            unitFrom = "bps",
            unitTo = "Gbps",
            labelResId = R.string.unit_bps_gbps,
            formulaFromTo = { it / 1_000_000_000.0 },
            formulaToFrom = { it * 1_000_000_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.DATA_RATE,
            unitFrom = "kbps",
            unitTo = "Gbps",
            labelResId = R.string.unit_kbps_gbps,
            formulaFromTo = { it / 1_000_000.0 },
            formulaToFrom = { it * 1_000_000.0 }
        ),
        // Energy
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "J",
            unitTo = "kJ",
            labelResId = R.string.unit_j_kj,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "J",
            unitTo = "cal",
            labelResId = R.string.unit_j_cal,
            formulaFromTo = { it / 4.184 },
            formulaToFrom = { it * 4.184 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "kJ",
            unitTo = "kcal",
            labelResId = R.string.unit_kj_kcal,
            formulaFromTo = { it / 4.184 },
            formulaToFrom = { it * 4.184 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "cal",
            unitTo = "kcal",
            labelResId = R.string.unit_cal_kcal,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "J",
            unitTo = "Wh",
            labelResId = R.string.unit_j_wh,
            formulaFromTo = { it / 3600.0 },
            formulaToFrom = { it * 3600.0 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "kJ",
            unitTo = "kWh",
            labelResId = R.string.unit_kj_kwh,
            formulaFromTo = { it / 3600.0 },
            formulaToFrom = { it * 3600.0 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "Wh",
            unitTo = "kWh",
            labelResId = R.string.unit_wh_kwh,
            formulaFromTo = { it / 1000.0 },
            formulaToFrom = { it * 1000.0 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "kcal",
            unitTo = "Wh",
            labelResId = R.string.unit_kcal_wh,
            formulaFromTo = { it * 4.184 / 3.6 },
            formulaToFrom = { it * 3.6 / 4.184 }
        ),
        ConversionPair(
            category = UnitCategory.ENERGY,
            unitFrom = "kcal",
            unitTo = "kWh",
            labelResId = R.string.unit_kcal_kwh,
            formulaFromTo = { it * 4.184 / 3600.0 },
            formulaToFrom = { it * 3600.0 / 4.184 }
        ),
        // Pressure
        ConversionPair(
            category = UnitCategory.PRESSURE,
            unitFrom = "Pa",
            unitTo = "bar",
            labelResId = R.string.unit_pa_bar,
            formulaFromTo = { it / 100_000.0 },
            formulaToFrom = { it * 100_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.PRESSURE,
            unitFrom = "Pa",
            unitTo = "psi",
            labelResId = R.string.unit_pa_psi,
            formulaFromTo = { it / 6894.757293168361 },
            formulaToFrom = { it * 6894.757293168361 }
        ),
        ConversionPair(
            category = UnitCategory.PRESSURE,
            unitFrom = "Pa",
            unitTo = "atm",
            labelResId = R.string.unit_pa_atm,
            formulaFromTo = { it / 101_325.0 },
            formulaToFrom = { it * 101_325.0 }
        ),
        ConversionPair(
            category = UnitCategory.PRESSURE,
            unitFrom = "bar",
            unitTo = "psi",
            labelResId = R.string.unit_bar_psi,
            formulaFromTo = { it * 100_000.0 / 6894.757293168361 },
            formulaToFrom = { it * 6894.757293168361 / 100_000.0 }
        ),
        ConversionPair(
            category = UnitCategory.PRESSURE,
            unitFrom = "bar",
            unitTo = "atm",
            labelResId = R.string.unit_bar_atm,
            formulaFromTo = { it / 1.01325 },
            formulaToFrom = { it * 1.01325 }
        ),
        ConversionPair(
            category = UnitCategory.PRESSURE,
            unitFrom = "atm",
            unitTo = "psi",
            labelResId = R.string.unit_atm_psi,
            formulaFromTo = { it * 101_325.0 / 6894.757293168361 },
            formulaToFrom = { it * 6894.757293168361 / 101_325.0 }
        ),
        // Currency (live conversion via CurrencyRepository / Frankfurter API)
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "USD",
            labelResId = R.string.unit_eur_usd,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "GBP",
            labelResId = R.string.unit_eur_gbp,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "CHF",
            labelResId = R.string.unit_eur_chf,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "JPY",
            labelResId = R.string.unit_eur_jpy,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "USD",
            unitTo = "GBP",
            labelResId = R.string.unit_usd_gbp,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "USD",
            unitTo = "JPY",
            labelResId = R.string.unit_usd_jpy,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "USD",
            unitTo = "CHF",
            labelResId = R.string.unit_usd_chf,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "CAD",
            labelResId = R.string.unit_eur_cad,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "AUD",
            labelResId = R.string.unit_eur_aud,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "CNY",
            labelResId = R.string.unit_eur_cny,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "USD",
            unitTo = "CNY",
            labelResId = R.string.unit_usd_cny,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "PLN",
            labelResId = R.string.unit_eur_pln,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "SEK",
            labelResId = R.string.unit_eur_sek,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "NOK",
            labelResId = R.string.unit_eur_nok,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        ),
        ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = "EUR",
            unitTo = "INR",
            labelResId = R.string.unit_eur_inr,
            formulaFromTo = { Double.NaN },
            formulaToFrom = { Double.NaN }
        )
    )

    private val CURRENCY_FORMAT = ThreadLocal.withInitial {
        DecimalFormat("#,##0.####", DecimalFormatSymbols(Locale.GERMANY)).apply {
            isGroupingUsed = false
            minimumFractionDigits = 2
        }
    }

    private fun formatWithLocale(value: Double, locale: Locale, isCurrency: Boolean = false): String {
        val formatter = if (isCurrency) {
            if (locale == Locale.GERMANY) {
                CURRENCY_FORMAT.get() ?: DecimalFormat("#,##0.####", DecimalFormatSymbols(Locale.GERMANY)).apply {
                    isGroupingUsed = false
                    minimumFractionDigits = 2
                }
            } else {
                DecimalFormat("#,##0.####", DecimalFormatSymbols(locale)).apply {
                    isGroupingUsed = false
                    minimumFractionDigits = 2
                }
            }
        } else {
            if (locale == Locale.GERMANY) {
                FORMAT.get() ?: DecimalFormat("#,##0.######", DecimalFormatSymbols(Locale.GERMANY)).apply {
                    isGroupingUsed = false
                }
            } else {
                DecimalFormat("#,##0.######", DecimalFormatSymbols(locale)).apply {
                    isGroupingUsed = false
                }
            }
        }
        return formatter.format(value)
    }

    fun convert(
        value: Double,
        pair: ConversionPair,
        forward: Boolean,
        locale: Locale = Locale.GERMANY
    ): String {
        if (!value.isFinite()) return "—"
        val rawRes = if (forward) pair.formulaFromTo(value) else pair.formulaToFrom(value)
        if (!rawRes.isFinite()) return "—"
        val snappedRes = if (
            pair.category == UnitCategory.TEMPERATURE &&
            abs(value) >= 1.0 &&
            abs(rawRes) < 1e-12
        ) {
            0.0
        } else {
            rawRes
        }
        val res = if (snappedRes == 0.0) 0.0 else snappedRes
        if (abs(res) >= 1e12 || (abs(res) < 1e-6 && res != 0.0)) {
            val formatter = SCIENTIFIC_FORMAT.get() ?: DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
            return formatter.format(res)
        }
        return formatWithLocale(res, locale, isCurrency = false)
    }

    fun convertCurrency(
        value: Double,
        pair: ConversionPair,
        forward: Boolean,
        rates: Map<String, Double>,
        locale: Locale = Locale.GERMANY
    ): String {
        if (!value.isFinite() || value < 0.0 || rates.isEmpty()) return "—"
        val fromCode = (if (forward) pair.unitFrom else pair.unitTo).trim().uppercase(Locale.ROOT)
        val toCode = (if (forward) pair.unitTo else pair.unitFrom).trim().uppercase(Locale.ROOT)
        if (fromCode.isEmpty() || toCode.isEmpty()) return "—"
        val fromRate = rates[fromCode] ?: return "—"
        val toRate = rates[toCode] ?: return "—"
        if (!fromRate.isFinite() || !toRate.isFinite() || fromRate <= 0.0 || toRate <= 0.0) return "—"
        val rawRes = value * (toRate / fromRate)
        if (!rawRes.isFinite()) return "—"
        val res = if (rawRes == 0.0) 0.0 else rawRes
        if (abs(res) >= 1e12 || (abs(res) < 1e-6 && res != 0.0)) {
            val formatter = SCIENTIFIC_FORMAT.get() ?: DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
            return formatter.format(res)
        }
        return if (abs(res) > 0.0 && abs(res) < 0.09995) {
            formatWithLocale(res, locale, isCurrency = false)
        } else {
            formatWithLocale(res, locale, isCurrency = true)
        }
    }
}
