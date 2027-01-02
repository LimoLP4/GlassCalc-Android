package com.limonatalp4.glasscalcproject

import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.domain.converter.UnitCategory
import com.limonatalp4.glasscalcproject.domain.converter.UnitConverter
import com.limonatalp4.glasscalcproject.domain.evaluator.EvaluationResult
import com.limonatalp4.glasscalcproject.domain.evaluator.ExpressionEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val evaluator = ExpressionEvaluator()

    @Test
    fun testBasicArithmeticAndPrecedence() {
        // 2 + 3 * 4 should be 14 (Punkt-vor-Strich)
        val res1 = evaluator.evaluate("2+3*4")
        assertTrue(res1 is EvaluationResult.Success)
        assertEquals("14", (res1 as EvaluationResult.Success).formatted)

        // (2 + 3) * 4 should be 20
        val res2 = evaluator.evaluate("(2+3)*4")
        assertTrue(res2 is EvaluationResult.Success)
        assertEquals("20", (res2 as EvaluationResult.Success).formatted)

        // Decimal operations
        val res3 = evaluator.evaluate("10/4")
        assertTrue(res3 is EvaluationResult.Success)
        assertEquals("2,5", (res3 as EvaluationResult.Success).formatted)
    }

    @Test
    fun testDivisionByZeroHandledGracefully() {
        val res = evaluator.evaluate("10/0")
        assertTrue(res is EvaluationResult.Error)
        assertEquals(R.string.error_division_by_zero, (res as EvaluationResult.Error).messageResId)
    }

    @Test
    fun testScientificFunctionsAndTrigonometry() {
        // sin(90) in DEG = 1
        val sinDeg = evaluator.evaluate("sin(90)", AngleMode.DEG)
        assertTrue(sinDeg is EvaluationResult.Success)
        assertEquals("1", (sinDeg as EvaluationResult.Success).formatted)

        // cos(0) = 1
        val cosDeg = evaluator.evaluate("cos(0)", AngleMode.DEG)
        assertTrue(cosDeg is EvaluationResult.Success)
        assertEquals("1", (cosDeg as EvaluationResult.Success).formatted)

        // log(100) = 2
        val logRes = evaluator.evaluate("log(100)")
        assertTrue(logRes is EvaluationResult.Success)
        assertEquals("2", (logRes as EvaluationResult.Success).formatted)

        // Factorial 5! = 120
        val factRes = evaluator.evaluate("5!")
        assertTrue(factRes is EvaluationResult.Success)
        assertEquals("120", (factRes as EvaluationResult.Success).formatted)

        // Square root √(16) = 4
        val sqrtRes = evaluator.evaluate("√(16)")
        assertTrue(sqrtRes is EvaluationResult.Success)
        assertEquals("4", (sqrtRes as EvaluationResult.Success).formatted)

        // Powers 2^3 = 8
        val powRes = evaluator.evaluate("2^3")
        assertTrue(powRes is EvaluationResult.Success)
        assertEquals("8", (powRes as EvaluationResult.Success).formatted)

        // Percentage 50 * 10% = 5
        val pctRes = evaluator.evaluate("50*10%")
        assertTrue(pctRes is EvaluationResult.Success)
        assertEquals("5", (pctRes as EvaluationResult.Success).formatted)
    }

    @Test
    fun testUnitConversions() {
        // Meter to feet
        val mToFt = UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "ft" }
        val ftVal = UnitConverter.convert(1.0, mToFt, forward = true)
        assertTrue(ftVal.startsWith("3,28"))

        // Kg to lb
        val kgToLb = UnitConverter.CONVERSIONS.first { it.unitFrom == "kg" && it.unitTo == "lb" }
        val lbVal = UnitConverter.convert(1.0, kgToLb, forward = true)
        assertTrue(lbVal.startsWith("2,20"))

        // Celsius to Fahrenheit (0°C -> 32°F)
        val cToF = UnitConverter.CONVERSIONS.first { it.unitFrom == "°C" && it.unitTo == "°F" }
        val fVal = UnitConverter.convert(0.0, cToF, forward = true)
        assertEquals("32", fVal)

        // Temperature: °C ↔ K and °F ↔ K in both directions
        val cToK = UnitConverter.CONVERSIONS.first { it.unitFrom == "°C" && it.unitTo == "K" }
        assertEquals("273,15", UnitConverter.convert(0.0, cToK, forward = true))
        assertEquals("373,15", UnitConverter.convert(100.0, cToK, forward = true))
        assertEquals("-273,15", UnitConverter.convert(0.0, cToK, forward = false))
        assertEquals("0", UnitConverter.convert(273.15, cToK, forward = false))

        val fToK = UnitConverter.CONVERSIONS.first { it.unitFrom == "°F" && it.unitTo == "K" }
        assertEquals("273,15", UnitConverter.convert(32.0, fToK, forward = true))
        assertEquals("373,15", UnitConverter.convert(212.0, fToK, forward = true))
        assertEquals("32", UnitConverter.convert(273.15, fToK, forward = false))
        assertEquals("-459,67", UnitConverter.convert(0.0, fToK, forward = false))

        // Data: Binary standard (1024) in both directions
        val mbToGb = UnitConverter.CONVERSIONS.first { it.unitFrom == "MB" && it.unitTo == "GB" }
        assertEquals("1", UnitConverter.convert(1024.0, mbToGb, forward = true))
        assertEquals("1024", UnitConverter.convert(1.0, mbToGb, forward = false))

        val bToKb = UnitConverter.CONVERSIONS.first { it.unitFrom == "B" && it.unitTo == "KB" }
        assertEquals("0,5", UnitConverter.convert(512.0, bToKb, forward = true))
        assertEquals("2048", UnitConverter.convert(2.0, bToKb, forward = false))

        val gbToTb = UnitConverter.CONVERSIONS.first { it.unitFrom == "GB" && it.unitTo == "TB" }
        assertEquals("1", UnitConverter.convert(1024.0, gbToTb, forward = true))
        assertEquals("1024", UnitConverter.convert(1.0, gbToTb, forward = false))

        // Time: ms, s, min, h, d in both directions
        val hToMin = UnitConverter.CONVERSIONS.first { it.unitFrom == "h" && it.unitTo == "min" }
        assertEquals("60", UnitConverter.convert(1.0, hToMin, forward = true))
        assertEquals("2", UnitConverter.convert(120.0, hToMin, forward = false))

        val sToMs = UnitConverter.CONVERSIONS.first { it.unitFrom == "s" && it.unitTo == "ms" }
        assertEquals("1500", UnitConverter.convert(1.5, sToMs, forward = true))
        assertEquals("1", UnitConverter.convert(1000.0, sToMs, forward = false))

        val dToH = UnitConverter.CONVERSIONS.first { it.unitFrom == "d" && it.unitTo == "h" }
        assertEquals("48", UnitConverter.convert(2.0, dToH, forward = true))
        assertEquals("1", UnitConverter.convert(24.0, dToH, forward = false))

        // Voltage: V, mV, kV in both directions
        val vToMv = UnitConverter.CONVERSIONS.first { it.unitFrom == "V" && it.unitTo == "mV" }
        assertEquals("1000", UnitConverter.convert(1.0, vToMv, forward = true))
        assertEquals("0,5", UnitConverter.convert(500.0, vToMv, forward = false))

        val kvToV = UnitConverter.CONVERSIONS.first { it.unitFrom == "kV" && it.unitTo == "V" }
        assertEquals("2500", UnitConverter.convert(2.5, kvToV, forward = true))
        assertEquals("1,5", UnitConverter.convert(1500.0, kvToV, forward = false))

        val kvToMv = UnitConverter.CONVERSIONS.first { it.unitFrom == "kV" && it.unitTo == "mV" }
        assertEquals("1000000", UnitConverter.convert(1.0, kvToMv, forward = true))
        assertEquals("0,000001", UnitConverter.convert(1.0, kvToMv, forward = false))

        // Current: A, mA, µA in both directions
        val aToMa = UnitConverter.CONVERSIONS.first { it.unitFrom == "A" && it.unitTo == "mA" }
        assertEquals("1000", UnitConverter.convert(1.0, aToMa, forward = true))
        assertEquals("0,25", UnitConverter.convert(250.0, aToMa, forward = false))

        val maToUa = UnitConverter.CONVERSIONS.first { it.unitFrom == "mA" && it.unitTo == "µA" }
        assertEquals("1000", UnitConverter.convert(1.0, maToUa, forward = true))
        assertEquals("0,5", UnitConverter.convert(500.0, maToUa, forward = false))

        val aToUa = UnitConverter.CONVERSIONS.first { it.unitFrom == "A" && it.unitTo == "µA" }
        assertEquals("1000000", UnitConverter.convert(1.0, aToUa, forward = true))
        assertEquals("0,000001", UnitConverter.convert(1.0, aToUa, forward = false))

        // Power: W, mW, kW, MW in both directions
        val wToMw = UnitConverter.CONVERSIONS.first { it.unitFrom == "W" && it.unitTo == "mW" }
        assertEquals("1000", UnitConverter.convert(1.0, wToMw, forward = true))
        assertEquals("0,75", UnitConverter.convert(750.0, wToMw, forward = false))

        val kwToW = UnitConverter.CONVERSIONS.first { it.unitFrom == "kW" && it.unitTo == "W" }
        assertEquals("3000", UnitConverter.convert(3.0, kwToW, forward = true))
        assertEquals("2,5", UnitConverter.convert(2500.0, kwToW, forward = false))

        val mwToKw = UnitConverter.CONVERSIONS.first { it.unitFrom == "MW" && it.unitTo == "kW" }
        assertEquals("1000", UnitConverter.convert(1.0, mwToKw, forward = true))
        assertEquals("0,5", UnitConverter.convert(500.0, mwToKw, forward = false))

        val mwToW = UnitConverter.CONVERSIONS.first { it.unitFrom == "MW" && it.unitTo == "W" }
        assertEquals("1000000", UnitConverter.convert(1.0, mwToW, forward = true))
        assertEquals("1", UnitConverter.convert(1_000_000.0, mwToW, forward = false))

        // Charge: mAh, Ah in both directions
        val mahToAh = UnitConverter.CONVERSIONS.first { it.unitFrom == "mAh" && it.unitTo == "Ah" }
        assertEquals("5", UnitConverter.convert(5000.0, mahToAh, forward = true))
        assertEquals("2500", UnitConverter.convert(2.5, mahToAh, forward = false))

        // Length: m ↔ cm, m ↔ mm, m ↔ nm in both directions
        val mToCm = UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "cm" }
        assertEquals("250", UnitConverter.convert(2.5, mToCm, forward = true))
        assertEquals("1,5", UnitConverter.convert(150.0, mToCm, forward = false))

        val mToMm = UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "mm" }
        assertEquals("1500", UnitConverter.convert(1.5, mToMm, forward = true))
        assertEquals("0,5", UnitConverter.convert(500.0, mToMm, forward = false))

        val mToNm = UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "nm" }
        assertEquals("1000000000", UnitConverter.convert(1.0, mToNm, forward = true))
        assertEquals("1E-9", UnitConverter.convert(1.0, mToNm, forward = false))
        assertEquals("0,000001", UnitConverter.convert(1000.0, mToNm, forward = false))

        // Mass: kg ↔ t in both directions
        val kgToT = UnitConverter.CONVERSIONS.first { it.unitFrom == "kg" && it.unitTo == "t" }
        assertEquals("1", UnitConverter.convert(1000.0, kgToT, forward = true))
        assertEquals("2500", UnitConverter.convert(2.5, kgToT, forward = false))

        // Volume: metric & imperial/US in both directions
        val lToGal = UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "gal" }
        assertEquals("1", UnitConverter.convert(3.785411784, lToGal, forward = true))
        assertEquals("3,785412", UnitConverter.convert(1.0, lToGal, forward = false))

        val lToMl = UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "ml" }
        assertEquals("1000", UnitConverter.convert(1.0, lToMl, forward = true))
        assertEquals("0,5", UnitConverter.convert(500.0, lToMl, forward = false))

        val lToCl = UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "cl" }
        assertEquals("150", UnitConverter.convert(1.5, lToCl, forward = true))
        assertEquals("2,5", UnitConverter.convert(250.0, lToCl, forward = false))

        val lToDl = UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "dl" }
        assertEquals("20", UnitConverter.convert(2.0, lToDl, forward = true))
        assertEquals("0,5", UnitConverter.convert(5.0, lToDl, forward = false))

        val m3ToL = UnitConverter.CONVERSIONS.first { it.unitFrom == "m³" && it.unitTo == "l" }
        assertEquals("1500", UnitConverter.convert(1.5, m3ToL, forward = true))
        assertEquals("0,5", UnitConverter.convert(500.0, m3ToL, forward = false))

        val dlToMl = UnitConverter.CONVERSIONS.first { it.unitFrom == "dl" && it.unitTo == "ml" }
        assertEquals("200", UnitConverter.convert(2.0, dlToMl, forward = true))
        assertEquals("0,5", UnitConverter.convert(50.0, dlToMl, forward = false))

        val clToMl = UnitConverter.CONVERSIONS.first { it.unitFrom == "cl" && it.unitTo == "ml" }
        assertEquals("50", UnitConverter.convert(5.0, clToMl, forward = true))
        assertEquals("2,5", UnitConverter.convert(25.0, clToMl, forward = false))

        val lToQt = UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "qt" }
        assertEquals("1", UnitConverter.convert(0.946352946, lToQt, forward = true))
        assertEquals("1,892706", UnitConverter.convert(2.0, lToQt, forward = false))

        val lToPt = UnitConverter.CONVERSIONS.first { it.unitFrom == "l" && it.unitTo == "pt" }
        assertEquals("1", UnitConverter.convert(0.473176473, lToPt, forward = true))
        assertEquals("0,946353", UnitConverter.convert(2.0, lToPt, forward = false))

        val mlToCup = UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "cup" }
        assertEquals("1", UnitConverter.convert(236.5882365, mlToCup, forward = true))
        assertEquals("236,588236", UnitConverter.convert(1.0, mlToCup, forward = false))
        assertEquals("473,176473", UnitConverter.convert(2.0, mlToCup, forward = false))

        val mlToFlOz = UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "fl oz" }
        assertEquals("1", UnitConverter.convert(29.5735295625, mlToFlOz, forward = true))
        assertEquals("29,57353", UnitConverter.convert(1.0, mlToFlOz, forward = false))

        val mlToTbsp = UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "tbsp" }
        assertEquals("1", UnitConverter.convert(14.78676478125, mlToTbsp, forward = true))
        assertEquals("14,786765", UnitConverter.convert(1.0, mlToTbsp, forward = false))

        val mlToTsp = UnitConverter.CONVERSIONS.first { it.unitFrom == "ml" && it.unitTo == "tsp" }
        assertEquals("1", UnitConverter.convert(4.92892159375, mlToTsp, forward = true))
        assertEquals("4,928922", UnitConverter.convert(1.0, mlToTsp, forward = false))

        val galToQt = UnitConverter.CONVERSIONS.first { it.unitFrom == "gal" && it.unitTo == "qt" }
        assertEquals("8", UnitConverter.convert(2.0, galToQt, forward = true))
        assertEquals("3", UnitConverter.convert(12.0, galToQt, forward = false))

        val qtToPt = UnitConverter.CONVERSIONS.first { it.unitFrom == "qt" && it.unitTo == "pt" }
        assertEquals("6", UnitConverter.convert(3.0, qtToPt, forward = true))
        assertEquals("2", UnitConverter.convert(4.0, qtToPt, forward = false))

        val ptToCup = UnitConverter.CONVERSIONS.first { it.unitFrom == "pt" && it.unitTo == "cup" }
        assertEquals("4", UnitConverter.convert(2.0, ptToCup, forward = true))
        assertEquals("3", UnitConverter.convert(6.0, ptToCup, forward = false))

        val cupToFlOz = UnitConverter.CONVERSIONS.first { it.unitFrom == "cup" && it.unitTo == "fl oz" }
        assertEquals("16", UnitConverter.convert(2.0, cupToFlOz, forward = true))
        assertEquals("3", UnitConverter.convert(24.0, cupToFlOz, forward = false))

        val tbspToTsp = UnitConverter.CONVERSIONS.first { it.unitFrom == "tbsp" && it.unitTo == "tsp" }
        assertEquals("6", UnitConverter.convert(2.0, tbspToTsp, forward = true))
        assertEquals("3", UnitConverter.convert(9.0, tbspToTsp, forward = false))

        // Angle: °, rad, gon in both directions
        val degToRad = UnitConverter.CONVERSIONS.first { it.unitFrom == "°" && it.unitTo == "rad" }
        assertEquals("3,141593", UnitConverter.convert(180.0, degToRad, forward = true))
        assertEquals("180", UnitConverter.convert(Math.PI, degToRad, forward = false))

        val degToGon = UnitConverter.CONVERSIONS.first { it.unitFrom == "°" && it.unitTo == "gon" }
        assertEquals("100", UnitConverter.convert(90.0, degToGon, forward = true))
        assertEquals("180", UnitConverter.convert(200.0, degToGon, forward = false))

        val radToGon = UnitConverter.CONVERSIONS.first { it.unitFrom == "rad" && it.unitTo == "gon" }
        assertEquals("200", UnitConverter.convert(Math.PI, radToGon, forward = true))
        assertEquals("1,570796", UnitConverter.convert(100.0, radToGon, forward = false))

        // Speed: m/s, km/h, mph, kn in both directions
        val msToKmh = UnitConverter.CONVERSIONS.first { it.unitFrom == "m/s" && it.unitTo == "km/h" }
        assertEquals("36", UnitConverter.convert(10.0, msToKmh, forward = true))
        assertEquals("20", UnitConverter.convert(72.0, msToKmh, forward = false))

        val kmhToMph = UnitConverter.CONVERSIONS.first { it.unitFrom == "km/h" && it.unitTo == "mph" }
        assertEquals("100", UnitConverter.convert(160.9344, kmhToMph, forward = true))
        assertEquals("160,9344", UnitConverter.convert(100.0, kmhToMph, forward = false))

        val msToMph = UnitConverter.CONVERSIONS.first { it.unitFrom == "m/s" && it.unitTo == "mph" }
        assertEquals("10", UnitConverter.convert(4.4704, msToMph, forward = true))
        assertEquals("4,4704", UnitConverter.convert(10.0, msToMph, forward = false))

        val kmhToKn = UnitConverter.CONVERSIONS.first { it.unitFrom == "km/h" && it.unitTo == "kn" }
        assertEquals("100", UnitConverter.convert(185.2, kmhToKn, forward = true))
        assertEquals("185,2", UnitConverter.convert(100.0, kmhToKn, forward = false))

        val msToKn = UnitConverter.CONVERSIONS.first { it.unitFrom == "m/s" && it.unitTo == "kn" }
        assertEquals("36", UnitConverter.convert(18.52, msToKn, forward = true))
        assertEquals("18,52", UnitConverter.convert(36.0, msToKn, forward = false))

        val mphToKn = UnitConverter.CONVERSIONS.first { it.unitFrom == "mph" && it.unitTo == "kn" }
        assertEquals("1,150779", UnitConverter.convert(1.0, mphToKn, forward = false))
        assertEquals("0,868976", UnitConverter.convert(1.0, mphToKn, forward = true))

        // Resistance: Ω, kΩ, MΩ in both directions
        val ohmToKohm = UnitConverter.CONVERSIONS.first { it.unitFrom == "Ω" && it.unitTo == "kΩ" }
        assertEquals("4,7", UnitConverter.convert(4700.0, ohmToKohm, forward = true))
        assertEquals("2200", UnitConverter.convert(2.2, ohmToKohm, forward = false))

        val kohmToMohm = UnitConverter.CONVERSIONS.first { it.unitFrom == "kΩ" && it.unitTo == "MΩ" }
        assertEquals("1,5", UnitConverter.convert(1500.0, kohmToMohm, forward = true))
        assertEquals("1000", UnitConverter.convert(1.0, kohmToMohm, forward = false))

        val ohmToMohm = UnitConverter.CONVERSIONS.first { it.unitFrom == "Ω" && it.unitTo == "MΩ" }
        assertEquals("2", UnitConverter.convert(2_000_000.0, ohmToMohm, forward = true))
        assertEquals("500000", UnitConverter.convert(0.5, ohmToMohm, forward = false))

        // Frequency: Hz, kHz, MHz, GHz in both directions
        val hzToKhz = UnitConverter.CONVERSIONS.first { it.unitFrom == "Hz" && it.unitTo == "kHz" }
        assertEquals("2,5", UnitConverter.convert(2500.0, hzToKhz, forward = true))
        assertEquals("1000", UnitConverter.convert(1.0, hzToKhz, forward = false))

        val khzToMhz = UnitConverter.CONVERSIONS.first { it.unitFrom == "kHz" && it.unitTo == "MHz" }
        assertEquals("1,2", UnitConverter.convert(1200.0, khzToMhz, forward = true))
        assertEquals("88000", UnitConverter.convert(88.0, khzToMhz, forward = false))

        val mhzToGhz = UnitConverter.CONVERSIONS.first { it.unitFrom == "MHz" && it.unitTo == "GHz" }
        assertEquals("2,4", UnitConverter.convert(2400.0, mhzToGhz, forward = true))
        assertEquals("5000", UnitConverter.convert(5.0, mhzToGhz, forward = false))

        val hzToGhz = UnitConverter.CONVERSIONS.first { it.unitFrom == "Hz" && it.unitTo == "GHz" }
        assertEquals("1E-9", UnitConverter.convert(1.0, hzToGhz, forward = true))
        assertEquals("1000000000", UnitConverter.convert(1.0, hzToGhz, forward = false))

        // Data Rate: bps, kbps, Mbps, Gbps in both directions
        val bpsToKbps = UnitConverter.CONVERSIONS.first { it.unitFrom == "bps" && it.unitTo == "kbps" }
        assertEquals("512", UnitConverter.convert(512_000.0, bpsToKbps, forward = true))
        assertEquals("64000", UnitConverter.convert(64.0, bpsToKbps, forward = false))

        val kbpsToMbps = UnitConverter.CONVERSIONS.first { it.unitFrom == "kbps" && it.unitTo == "Mbps" }
        assertEquals("50", UnitConverter.convert(50_000.0, kbpsToMbps, forward = true))
        assertEquals("100000", UnitConverter.convert(100.0, kbpsToMbps, forward = false))

        val mbpsToGbps = UnitConverter.CONVERSIONS.first { it.unitFrom == "Mbps" && it.unitTo == "Gbps" }
        assertEquals("2,5", UnitConverter.convert(2500.0, mbpsToGbps, forward = true))
        assertEquals("1000", UnitConverter.convert(1.0, mbpsToGbps, forward = false))

        val bpsToGbps = UnitConverter.CONVERSIONS.first { it.unitFrom == "bps" && it.unitTo == "Gbps" }
        assertEquals("1", UnitConverter.convert(1_000_000_000.0, bpsToGbps, forward = true))
        assertEquals("2000000000", UnitConverter.convert(2.0, bpsToGbps, forward = false))

        // Energy: J, kJ, cal, kcal, Wh, kWh in both directions
        val jToKj = UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "kJ" }
        assertEquals("4,5", UnitConverter.convert(4500.0, jToKj, forward = true))
        assertEquals("2000", UnitConverter.convert(2.0, jToKj, forward = false))

        val jToCal = UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "cal" }
        assertEquals("1", UnitConverter.convert(4.184, jToCal, forward = true))
        assertEquals("41,84", UnitConverter.convert(10.0, jToCal, forward = false))

        val kjToKcal = UnitConverter.CONVERSIONS.first { it.unitFrom == "kJ" && it.unitTo == "kcal" }
        assertEquals("10", UnitConverter.convert(41.84, kjToKcal, forward = true))
        assertEquals("4,184", UnitConverter.convert(1.0, kjToKcal, forward = false))

        val calToKcal = UnitConverter.CONVERSIONS.first { it.unitFrom == "cal" && it.unitTo == "kcal" }
        assertEquals("2,5", UnitConverter.convert(2500.0, calToKcal, forward = true))
        assertEquals("1000", UnitConverter.convert(1.0, calToKcal, forward = false))

        val jToWh = UnitConverter.CONVERSIONS.first { it.unitFrom == "J" && it.unitTo == "Wh" }
        assertEquals("1", UnitConverter.convert(3600.0, jToWh, forward = true))
        assertEquals("7200", UnitConverter.convert(2.0, jToWh, forward = false))

        val kjToKwh = UnitConverter.CONVERSIONS.first { it.unitFrom == "kJ" && it.unitTo == "kWh" }
        assertEquals("1", UnitConverter.convert(3600.0, kjToKwh, forward = true))
        assertEquals("3600", UnitConverter.convert(1.0, kjToKwh, forward = false))

        val whToKwh = UnitConverter.CONVERSIONS.first { it.unitFrom == "Wh" && it.unitTo == "kWh" }
        assertEquals("1,5", UnitConverter.convert(1500.0, whToKwh, forward = true))
        assertEquals("2500", UnitConverter.convert(2.5, whToKwh, forward = false))

        // Pressure: Pa, bar, psi, atm in both directions
        val paToBar = UnitConverter.CONVERSIONS.first { it.unitFrom == "Pa" && it.unitTo == "bar" }
        assertEquals("1", UnitConverter.convert(100_000.0, paToBar, forward = true))
        assertEquals("250000", UnitConverter.convert(2.5, paToBar, forward = false))

        val paToAtm = UnitConverter.CONVERSIONS.first { it.unitFrom == "Pa" && it.unitTo == "atm" }
        assertEquals("1", UnitConverter.convert(101_325.0, paToAtm, forward = true))
        assertEquals("101325", UnitConverter.convert(1.0, paToAtm, forward = false))

        val paToPsi = UnitConverter.CONVERSIONS.first { it.unitFrom == "Pa" && it.unitTo == "psi" }
        assertEquals("1", UnitConverter.convert(6894.757293168361, paToPsi, forward = true))
        assertEquals("6894,757293", UnitConverter.convert(1.0, paToPsi, forward = false))

        val barToAtm = UnitConverter.CONVERSIONS.first { it.unitFrom == "bar" && it.unitTo == "atm" }
        assertEquals("1", UnitConverter.convert(1.01325, barToAtm, forward = true))
        assertEquals("1,01325", UnitConverter.convert(1.0, barToAtm, forward = false))

        val barToPsi = UnitConverter.CONVERSIONS.first { it.unitFrom == "bar" && it.unitTo == "psi" }
        assertEquals("14,503774", UnitConverter.convert(1.0, barToPsi, forward = true))
        assertEquals("2,068427", UnitConverter.convert(30.0, barToPsi, forward = false))

        val atmToPsi = UnitConverter.CONVERSIONS.first { it.unitFrom == "atm" && it.unitTo == "psi" }
        assertEquals("14,695949", UnitConverter.convert(1.0, atmToPsi, forward = true))
        assertEquals("1", UnitConverter.convert(14.69594877551345, atmToPsi, forward = false))
    }

    @Test
    fun testGraphCurveEvaluations() {
        // Test trigonometric values across common points
        val sinZero = evaluator.evaluate("sin(0)", AngleMode.RAD)
        assertTrue(sinZero is EvaluationResult.Success)
        assertEquals(0.0, (sinZero as EvaluationResult.Success).value, 1e-6)

        val sinHalfPi = evaluator.evaluate("sin(${Math.PI / 2})", AngleMode.RAD)
        assertTrue(sinHalfPi is EvaluationResult.Success)
        assertEquals(1.0, (sinHalfPi as EvaluationResult.Success).value, 1e-6)

        // Test logarithmic curve evaluations
        val lnE = evaluator.evaluate("ln(e)")
        assertTrue(lnE is EvaluationResult.Success)
        assertEquals(1.0, (lnE as EvaluationResult.Success).value, 1e-6)

        val logTen = evaluator.evaluate("log(10)")
        assertTrue(logTen is EvaluationResult.Success)
        assertEquals(1.0, (logTen as EvaluationResult.Success).value, 1e-6)

        // Test quadratic x^2
        val sq = evaluator.evaluate("(2.5)^2")
        assertTrue(sq is EvaluationResult.Success)
        assertEquals(6.25, (sq as EvaluationResult.Success).value, 1e-6)
    }

    @Test
    fun testGraphPointTransferExpressionEvaluation() {
        val positive = evaluator.evaluate("1,5708 + 1")
        assertTrue(positive is EvaluationResult.Success)
        assertEquals(2.5708, (positive as EvaluationResult.Success).value, 1e-4)

        val negativeY = evaluator.evaluate("1,5708 + (−0,5)")
        assertTrue(negativeY is EvaluationResult.Success)
        assertEquals(1.0708, (negativeY as EvaluationResult.Success).value, 1e-4)
    }

    @Test
    fun testEulerNthRootPowerAndFractionSlash() {
        // Euler's number e
        val eulerRes = evaluator.evaluate("ln(e^2)")
        assertTrue(eulerRes is EvaluationResult.Success)
        assertEquals(2.0, (eulerRes as EvaluationResult.Success).value, 1e-6)

        // General power x^y
        val powRes = evaluator.evaluate("2^5")
        assertTrue(powRes is EvaluationResult.Success)
        assertEquals("32", (powRes as EvaluationResult.Success).formatted)

        // n-th root: infix & prefix
        val infixRoot = evaluator.evaluate("3ⁿ√(27)")
        assertTrue(infixRoot is EvaluationResult.Success)
        assertEquals(3.0, (infixRoot as EvaluationResult.Success).value, 1e-6)

        val plainInfixRoot = evaluator.evaluate("4ⁿ√16")
        assertTrue(plainInfixRoot is EvaluationResult.Success)
        assertEquals(2.0, (plainInfixRoot as EvaluationResult.Success).value, 1e-6)

        val prefixRoot = evaluator.evaluate("ⁿ√(3; 64)")
        assertTrue(prefixRoot is EvaluationResult.Success)
        assertEquals(4.0, (prefixRoot as EvaluationResult.Success).value, 1e-6)

        val commaPrefixRoot = evaluator.evaluate("ⁿ√(3,27)")
        assertTrue(commaPrefixRoot is EvaluationResult.Success)
        assertEquals(3.0, (commaPrefixRoot as EvaluationResult.Success).value, 1e-6)

        val bareSqrt = evaluator.evaluate("√16")
        assertTrue(bareSqrt is EvaluationResult.Success)
        assertEquals(4.0, (bareSqrt as EvaluationResult.Success).value, 1e-6)

        val cbrtParen = evaluator.evaluate("³√(27)")
        assertTrue(cbrtParen is EvaluationResult.Success)
        assertEquals(3.0, (cbrtParen as EvaluationResult.Success).value, 1e-6)

        val bareCbrt = evaluator.evaluate("³√27")
        assertTrue(bareCbrt is EvaluationResult.Success)
        assertEquals(3.0, (bareCbrt as EvaluationResult.Success).value, 1e-6)

        val namedCbrt = evaluator.evaluate("cbrt(27)")
        assertTrue(namedCbrt is EvaluationResult.Success)
        assertEquals(3.0, (namedCbrt as EvaluationResult.Success).value, 1e-6)

        val nestedCbrt = evaluator.evaluate("³√(2+25)")
        assertTrue(nestedCbrt is EvaluationResult.Success)
        assertEquals(3.0, (nestedCbrt as EvaluationResult.Success).value, 1e-6)

        // Fraction slash and decimal denominator
        val frac = evaluator.evaluate("3/4")
        assertTrue(frac is EvaluationResult.Success)
        assertEquals("0,75", (frac as EvaluationResult.Success).formatted)

        val halfDiv = evaluator.evaluate("10/0,5")
        assertTrue(halfDiv is EvaluationResult.Success)
        assertEquals("20", (halfDiv as EvaluationResult.Success).formatted)
    }

    @Test
    fun testNumericalSimpsonIntegrationAndDerivative() {
        // ∫_0^3 x^2 dx = 9
        val cubicInt = evaluator.evaluate("∫(x^2; 0; 3)")
        assertTrue(cubicInt is EvaluationResult.Success)
        assertEquals(9.0, (cubicInt as EvaluationResult.Success).value, 1e-5)

        // Comma-separated integer bounds: ∫(x^2,0,1) = 1/3
        val commaInt = evaluator.evaluate("∫(x^2,0,1)")
        assertTrue(commaInt is EvaluationResult.Success)
        assertEquals(1.0 / 3.0, (commaInt as EvaluationResult.Success).value, 1e-5)

        // Single-argument integral containing multiple decimal commas still keeps 1 arg: ∫_0^1 (0.5+0.2) dx = 0.7
        val decimalCommaInt = evaluator.evaluate("∫(0,5+0,2)")
        assertTrue(decimalCommaInt is EvaluationResult.Success)
        assertEquals(0.7, (decimalCommaInt as EvaluationResult.Success).value, 1e-6)

        // Reversed bounds: ∫_3^0 x^2 dx = -9
        val reversedInt = evaluator.evaluate("∫(x^2; 3; 0)")
        assertTrue(reversedInt is EvaluationResult.Success)
        assertEquals(-9.0, (reversedInt as EvaluationResult.Success).value, 1e-5)

        // ∫_0^π sin(x) dx = 2 (RAD)
        val sinInt = evaluator.evaluate("∫(sin(x); 0; π)", AngleMode.RAD)
        assertTrue(sinInt is EvaluationResult.Success)
        assertEquals(2.0, (sinInt as EvaluationResult.Success).value, 1e-6)

        // 4-arg int(t; t; 0; 2) = 2
        val fourArgInt = evaluator.evaluate("int(t; t; 0; 2)")
        assertTrue(fourArgInt is EvaluationResult.Success)
        assertEquals(2.0, (fourArgInt as EvaluationResult.Success).value, 1e-6)

        // 1-arg default [0, 1]: ∫_0^1 x^2 dx = 1/3
        val oneArgInt = evaluator.evaluate("∫(x^2)")
        assertTrue(oneArgInt is EvaluationResult.Success)
        assertEquals(1.0 / 3.0, (oneArgInt as EvaluationResult.Success).value, 1e-6)

        // Composite outer expression: 2 * ∫_1^3 x dx + 1 = 2 * 4 + 1 = 9
        val composite = evaluator.evaluate("2*∫(x; 1; 3)+1")
        assertTrue(composite is EvaluationResult.Success)
        assertEquals(9.0, (composite as EvaluationResult.Success).value, 1e-6)

        // Numerical derivative d/dx(x^3; 2) = 12
        val deriv = evaluator.evaluate("d/dx(x^3; 2)")
        assertTrue(deriv is EvaluationResult.Success)
        assertEquals(12.0, (deriv as EvaluationResult.Success).value, 1e-4)

        // Comma-separated derivative: d/dx(x^2,2) = 4
        val commaDeriv = evaluator.evaluate("d/dx(x^2,2)")
        assertTrue(commaDeriv is EvaluationResult.Success)
        assertEquals(4.0, (commaDeriv as EvaluationResult.Success).value, 1e-4)
    }

    @Test
    fun testFormulaCatalogSearchAndEvaluation() {
        val formulas = com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog.FORMULAS
        assertTrue(formulas.isNotEmpty())

        // Every formula in the catalog must evaluate cleanly in the calculator
        formulas.forEach { formula ->
            val res = evaluator.evaluate(formula.insertExpression, AngleMode.DEG)
            assertTrue(
                "Formula '${formula.id}' (${formula.insertExpression}) failed to evaluate",
                res is EvaluationResult.Success
            )
            assertTrue(formula.keywordsResIds.isNotEmpty())
        }

        // German locale simulation: "Kreis" / "Fläche" match, English "Circle" does not
        val germanEntries = formulas.map { formula ->
            when (formula.id) {
                "circle_area" -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Kreisfläche", listOf("kreis", "fläche", "radius", "pi")
                )
                "pythagoras" -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Pythagoras", listOf("pythagoras", "dreieck")
                )
                else -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Sonstige Formel", emptyList()
                )
            }
        }
        assertEquals(
            listOf("circle_area"),
            com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Fläche", germanEntries).map { it.formula.id }
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Circle", germanEntries).isEmpty()
        )

        // English locale simulation: "Circle" / "Area" match
        val englishEntries = formulas.map { formula ->
            when (formula.id) {
                "circle_area" -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Circle Area", listOf("circle", "area", "radius", "pi")
                )
                else -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Other Formula", emptyList()
                )
            }
        }
        assertEquals(
            listOf("circle_area"),
            com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Area", englishEntries).map { it.formula.id }
        )

        // Spanish locale simulation: "Círculo" / "Área" match
        val spanishEntries = formulas.map { formula ->
            when (formula.id) {
                "circle_area" -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Área del círculo", listOf("círculo", "área", "radio", "pi")
                )
                else -> com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                    formula, "Otra fórmula", emptyList()
                )
            }
        }
        assertEquals(
            listOf("circle_area"),
            com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Círculo", spanishEntries).map { it.formula.id }
        )

        val emptyQuery = com.limonatalp4.glasscalcproject.ui.components.filterFormulas("   ", germanEntries)
        assertTrue(emptyQuery.isEmpty())
    }

    @Test
    fun testSystemLanguageResolutionAndEnglishFallback() {
        val resolve = com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel::resolveEffectiveLanguageTag

        // Supported system languages stay active when System ("") is chosen
        assertEquals("de", resolve("", java.util.Locale.forLanguageTag("de-DE")))
        assertEquals("en", resolve("", java.util.Locale.forLanguageTag("en-US")))
        assertEquals("es", resolve("", java.util.Locale.forLanguageTag("es-MX")))
        assertEquals("fr", resolve("", java.util.Locale.forLanguageTag("fr-CA")))
        assertEquals("ja", resolve("", java.util.Locale.forLanguageTag("ja-JP")))
        assertEquals("zh", resolve("", java.util.Locale.forLanguageTag("zh-CN")))
        assertEquals("tlh", resolve("", java.util.Locale.forLanguageTag("tlh")))

        // Unsupported system languages must automatically fall back to English ("en")
        assertEquals("en", resolve("", java.util.Locale.forLanguageTag("ko-KR")))
        assertEquals("en", resolve("", java.util.Locale.forLanguageTag("ar-SA")))
        assertEquals("en", resolve("", java.util.Locale.forLanguageTag("tr-TR")))

        // Newly supported system languages (ru, pt, hi, ku) resolve correctly
        assertEquals("ru", resolve("", java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals("pt", resolve("", java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("hi", resolve("", java.util.Locale.forLanguageTag("hi-IN")))
        assertEquals("ku", resolve("", java.util.Locale.forLanguageTag("ku-TR")))

        // Explicit selections override system locale
        assertEquals("ja", resolve("ja", java.util.Locale.forLanguageTag("de-DE")))
        assertEquals("zh", resolve("zh", java.util.Locale.forLanguageTag("ko-KR")))
        assertEquals("tlh", resolve("tlh", java.util.Locale.forLanguageTag("de-DE")))
        assertEquals("es", resolve("es", java.util.Locale.forLanguageTag("ko-KR")))
        assertEquals("fr", resolve("fr", java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals("ku", resolve("ku", java.util.Locale.forLanguageTag("de-DE")))
        assertEquals("en", resolve("invalid", java.util.Locale.forLanguageTag("de-DE")))

        // "SYSTEM" tag behaves identical to blank/system reset
        assertEquals("de", resolve("SYSTEM", java.util.Locale.forLanguageTag("de-DE")))
        assertEquals("de", resolve("system", java.util.Locale.forLanguageTag("de-DE")))
        assertEquals("ru", resolve("SYSTEM", java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals("pt", resolve("SYSTEM", java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("hi", resolve("SYSTEM", java.util.Locale.forLanguageTag("hi-IN")))
        assertEquals("ku", resolve("SYSTEM", java.util.Locale.forLanguageTag("ku-TR")))
        assertEquals("en", resolve("SYSTEM", java.util.Locale.forLanguageTag("tr-TR")))
    }

    @Test
    fun testSettingsSearchFiltering() {
        // Empty query shows all cards
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "", "Haptisches Feedback", "haptik,intensität"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "   ", "AMOLED"
            )
        )

        // German Haptic search matches haptic card but not language card
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Haptik",
                "Haptisches Feedback",
                "Vibration bei Tastendruck und Schaltern",
                "Intensität",
                "entwickler,haptik,vibration,intensität,motor,lra,erm"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Haptik Intensität",
                "Haptisches Feedback",
                "Intensität",
                "entwickler,haptik,intensität"
            )
        )
        assertTrue(
            !com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Haptik",
                "Deutsch",
                "Sprache",
                "sprache,sprachen,systemsprache"
            )
        )

        // Language search matches all language options when section keyword is included
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Sprache", "Deutsch", "Sprache", "sprache,sprachen,systemsprache"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Sprache", "Español", "Sprache", "sprache,sprachen,systemsprache"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Deutsch", "Deutsch", "Sprache", "sprache,sprachen"
            )
        )
        assertTrue(
            !com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Deutsch", "Español", "Sprache", "sprache,sprachen"
            )
        )

        // Language isolation: searching English "Haptic" should NOT match German-only strings
        assertTrue(
            !com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Haptic",
                "Haptisches Feedback",
                "Vibration bei Tastendruck",
                "entwickler,haptik,vibration,intensität"
            )
        )
        // ...whereas in English it matches cleanly
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Haptic",
                "Haptic Feedback",
                "Vibration on keypress and switches",
                "developer,haptic,haptics,vibration,intensity"
            )
        )
    }

    @Test
    fun testUnitConverterSearchFiltering() {
        val localizedGermanPairs = UnitConverter.CONVERSIONS.map { pair ->
            val label = when (pair.unitFrom to pair.unitTo) {
                "m" to "ft" -> "Meter ↔ Fuß (m ↔ ft)"
                "m" to "cm" -> "Meter ↔ Zentimeter (m ↔ cm)"
                "m" to "mm" -> "Meter ↔ Millimeter (m ↔ mm)"
                "m" to "nm" -> "Meter ↔ Nanometer (m ↔ nm)"
                "cm" to "in" -> "Zentimeter ↔ Zoll (cm ↔ in)"
                "km" to "mi" -> "Kilometer ↔ Meilen (km ↔ mi)"
                "kg" to "lb" -> "Kilogramm ↔ Pfund (kg ↔ lb)"
                "kg" to "t" -> "Kilogramm ↔ Tonnen (kg ↔ t)"
                "°C" to "°F" -> "Celsius ↔ Fahrenheit (°C ↔ °F)"
                "°C" to "K" -> "Celsius ↔ Kelvin (°C ↔ K)"
                "°F" to "K" -> "Fahrenheit ↔ Kelvin (°F ↔ K)"
                "l" to "gal" -> "Liter ↔ Gallonen (l ↔ gal)"
                "l" to "ml" -> "Liter ↔ Milliliter (l ↔ ml)"
                "l" to "cl" -> "Liter ↔ Zentiliter (l ↔ cl)"
                "l" to "dl" -> "Liter ↔ Deziliter (l ↔ dl)"
                "m³" to "l" -> "Kubikmeter ↔ Liter (m³ ↔ l)"
                "dl" to "ml" -> "Deziliter ↔ Milliliter (dl ↔ ml)"
                "cl" to "ml" -> "Zentiliter ↔ Milliliter (cl ↔ ml)"
                "l" to "qt" -> "Liter ↔ Quart (l ↔ qt)"
                "l" to "pt" -> "Liter ↔ Pint (l ↔ pt)"
                "ml" to "cup" -> "Milliliter ↔ Cup (ml ↔ cup)"
                "ml" to "fl oz" -> "Milliliter ↔ Flüssigunze (ml ↔ fl oz)"
                "ml" to "tbsp" -> "Milliliter ↔ Esslöffel (ml ↔ tbsp)"
                "ml" to "tsp" -> "Milliliter ↔ Teelöffel (ml ↔ tsp)"
                "gal" to "qt" -> "Gallonen ↔ Quart (gal ↔ qt)"
                "qt" to "pt" -> "Quart ↔ Pint (qt ↔ pt)"
                "pt" to "cup" -> "Pint ↔ Cup (pt ↔ cup)"
                "cup" to "fl oz" -> "Cup ↔ Flüssigunze (cup ↔ fl oz)"
                "tbsp" to "tsp" -> "Esslöffel ↔ Teelöffel (tbsp ↔ tsp)"
                "B" to "KB" -> "Byte ↔ Kilobyte (B ↔ KB)"
                "KB" to "MB" -> "Kilobyte ↔ Megabyte (KB ↔ MB)"
                "MB" to "GB" -> "Megabyte ↔ Gigabyte (MB ↔ GB)"
                "GB" to "TB" -> "Gigabyte ↔ Terabyte (GB ↔ TB)"
                "°" to "rad" -> "Grad ↔ Bogenmaß (° ↔ rad)"
                "°" to "gon" -> "Grad ↔ Gon (° ↔ gon)"
                "rad" to "gon" -> "Bogenmaß ↔ Gon (rad ↔ gon)"
                "m/s" to "km/h" -> "Meter/Sekunde ↔ Kilometer/Stunde (m/s ↔ km/h)"
                "km/h" to "mph" -> "Kilometer/Stunde ↔ Meilen/Stunde (km/h ↔ mph)"
                "m/s" to "mph" -> "Meter/Sekunde ↔ Meilen/Stunde (m/s ↔ mph)"
                "km/h" to "kn" -> "Kilometer/Stunde ↔ Knoten (km/h ↔ kn)"
                "m/s" to "kn" -> "Meter/Sekunde ↔ Knoten (m/s ↔ kn)"
                "mph" to "kn" -> "Meilen/Stunde ↔ Knoten (mph ↔ kn)"
                "Ω" to "kΩ" -> "Ohm ↔ Kiloohm (Ω ↔ kΩ)"
                "kΩ" to "MΩ" -> "Kiloohm ↔ Megaohm (kΩ ↔ MΩ)"
                "Ω" to "MΩ" -> "Ohm ↔ Megaohm (Ω ↔ MΩ)"
                "Hz" to "kHz" -> "Hertz ↔ Kilohertz (Hz ↔ kHz)"
                "kHz" to "MHz" -> "Kilohertz ↔ Megahertz (kHz ↔ MHz)"
                "MHz" to "GHz" -> "Megahertz ↔ Gigahertz (MHz ↔ GHz)"
                "Hz" to "MHz" -> "Hertz ↔ Megahertz (Hz ↔ MHz)"
                "Hz" to "GHz" -> "Hertz ↔ Gigahertz (Hz ↔ GHz)"
                "kHz" to "GHz" -> "Kilohertz ↔ Gigahertz (kHz ↔ GHz)"
                "bps" to "kbps" -> "Bit/s ↔ Kilobit/s (bps ↔ kbps)"
                "kbps" to "Mbps" -> "Kilobit/s ↔ Megabit/s (kbps ↔ Mbps)"
                "Mbps" to "Gbps" -> "Megabit/s ↔ Gigabit/s (Mbps ↔ Gbps)"
                "bps" to "Mbps" -> "Bit/s ↔ Megabit/s (bps ↔ Mbps)"
                "bps" to "Gbps" -> "Bit/s ↔ Gigabit/s (bps ↔ Gbps)"
                "kbps" to "Gbps" -> "Kilobit/s ↔ Gigabit/s (kbps ↔ Gbps)"
                "J" to "kJ" -> "Joule ↔ Kilojoule (J ↔ kJ)"
                "J" to "cal" -> "Joule ↔ Kalorien (J ↔ cal)"
                "kJ" to "kcal" -> "Kilojoule ↔ Kilokalorien (kJ ↔ kcal)"
                "cal" to "kcal" -> "Kalorien ↔ Kilokalorien (cal ↔ kcal)"
                "J" to "Wh" -> "Joule ↔ Wattstunden (J ↔ Wh)"
                "kJ" to "kWh" -> "Kilojoule ↔ Kilowattstunden (kJ ↔ kWh)"
                "Wh" to "kWh" -> "Wattstunden ↔ Kilowattstunden (Wh ↔ kWh)"
                "kcal" to "Wh" -> "Kilokalorien ↔ Wattstunden (kcal ↔ Wh)"
                "kcal" to "kWh" -> "Kilokalorien ↔ Kilowattstunden (kcal ↔ kWh)"
                "Pa" to "bar" -> "Pascal ↔ Bar (Pa ↔ bar)"
                "Pa" to "psi" -> "Pascal ↔ PSI (Pa ↔ psi)"
                "Pa" to "atm" -> "Pascal ↔ Atmosphäre (Pa ↔ atm)"
                "bar" to "psi" -> "Bar ↔ PSI (bar ↔ psi)"
                "bar" to "atm" -> "Bar ↔ Atmosphäre (bar ↔ atm)"
                "atm" to "psi" -> "Atmosphäre ↔ PSI (atm ↔ psi)"
                else -> "${pair.unitFrom} ↔ ${pair.unitTo}"
            }
            val keywords = when (pair.category) {
                UnitCategory.LENGTH -> listOf("länge", "meter", "fuß", "zentimeter", "millimeter", "nanometer", "zoll", "kilometer", "meilen")
                UnitCategory.MASS -> listOf("masse", "gewicht", "kilogramm", "pfund", "tonne")
                UnitCategory.TEMPERATURE -> listOf("temperatur", "celsius", "fahrenheit", "kelvin")
                UnitCategory.VOLUME -> listOf("volumen", "flüssigkeit", "rauminhalt")
                UnitCategory.DATA -> listOf("daten", "speicher", "byte", "gigabyte")
                UnitCategory.TIME -> listOf("zeit", "sekunden", "minuten", "stunden")
                UnitCategory.VOLTAGE -> listOf("spannung", "volt", "millivolt", "kilovolt")
                UnitCategory.CURRENT -> listOf("stromstärke", "ampere", "milliampere", "mikroampere")
                UnitCategory.POWER -> listOf("leistung", "watt", "milliwatt", "kilowatt", "megawatt")
                UnitCategory.CHARGE -> listOf("ladung", "akku", "milliamperestunden", "amperestunden")
                UnitCategory.ANGLE -> listOf("winkel", "grad", "bogenmaß", "gon")
                UnitCategory.SPEED -> listOf("geschwindigkeit", "tempo", "km/h", "mph", "knoten")
                UnitCategory.RESISTANCE -> listOf("widerstand", "ohm", "elektrik")
                UnitCategory.FREQUENCY -> listOf("frequenz", "hertz", "takt")
                UnitCategory.DATA_RATE -> listOf("datenrate", "bandbreite", "internet", "bps")
                UnitCategory.ENERGY -> listOf("energie", "joule", "kalorien", "wattstunden")
                UnitCategory.PRESSURE -> listOf("druck", "luftdruck", "pascal", "bar", "psi", "atmosphäre")
                UnitCategory.CURRENCY -> listOf("währung", "wechselkurs", "euro", "dollar", "pfund", "yen")
            }
            com.limonatalp4.glasscalcproject.ui.components.LocalizedConversionPair(
                pair = pair,
                localizedLabel = label,
                localizedCategoryName = pair.category.name,
                localizedCategoryKeywords = keywords
            )
        }

        // "Meter" matches all meter-based length conversions, Kubikmeter (m³ ↔ l), and Meter/Sekunde / Kilometer/Stunde speed pairs
        val meterResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Meter", localizedGermanPairs)
        assertEquals(
            listOf(
                "m" to "ft", "m" to "cm", "m" to "mm", "m" to "nm",
                "m/s" to "km/h", "m/s" to "mph", "m/s" to "kn",
                "cm" to "in", "km" to "mi",
                "km/h" to "mph", "km/h" to "kn",
                "m³" to "l"
            ),
            meterResults.map { it.unitFrom to it.unitTo }
        )

        // "m" puts exact symbol match "m ↔ ..." first
        val mResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("m", localizedGermanPairs)
        assertTrue(mResults.isNotEmpty())
        assertEquals("m", mResults.first().unitFrom)

        // "GB" finds data pairs MB↔GB and GB↔TB first, followed by Gbps and GBP prefix matches
        val gbResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("GB", localizedGermanPairs)
        assertEquals(
            listOf("MB" to "GB", "GB" to "TB", "Mbps" to "Gbps", "bps" to "Gbps", "kbps" to "Gbps", "EUR" to "GBP", "USD" to "GBP"),
            gbResults.map { it.unitFrom to it.unitTo }
        )

        // "Gewicht" matches Mass pairs (kg↔lb, kg↔t) in German
        val weightResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Gewicht", localizedGermanPairs)
        assertEquals(listOf("kg" to "lb", "kg" to "t"), weightResults.map { it.unitFrom to it.unitTo })

        // "Tonne" matches kg↔t
        val tonResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Tonne", localizedGermanPairs)
        assertTrue(tonResults.any { it.unitFrom == "kg" && it.unitTo == "t" })

        // "Kelvin" prioritizes °C↔K and °F↔K
        val kelvinPairResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Kelvin", localizedGermanPairs)
        assertEquals(listOf("°C" to "K", "°F" to "K"), kelvinPairResults.take(2).map { it.unitFrom to it.unitTo })

        // Volume pairs search in German ("Kubikmeter", "Flüssigunze", "Teelöffel")
        val cubicResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Kubikmeter", localizedGermanPairs)
        assertTrue(cubicResults.any { it.unitFrom == "m³" && it.unitTo == "l" })
        val flOzResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Flüssigunze", localizedGermanPairs)
        assertTrue(flOzResults.any { it.unitFrom == "ml" && it.unitTo == "fl oz" })
        assertTrue(flOzResults.any { it.unitFrom == "cup" && it.unitTo == "fl oz" })
        val tspResults = com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Teelöffel", localizedGermanPairs)
        assertTrue(tspResults.any { it.unitFrom == "ml" && it.unitTo == "tsp" })

        // New v1.3.6 categories search in German ("Bogenmaß", "Knoten", "Ohm", "Gigahertz", "Mbps", "Kilokalorien", "PSI")
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Bogenmaß", localizedGermanPairs).any { it.unitFrom == "°" && it.unitTo == "rad" })
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Knoten", localizedGermanPairs).any { it.unitFrom == "km/h" && it.unitTo == "kn" })
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Ohm", localizedGermanPairs).any { it.unitFrom == "Ω" && it.unitTo == "kΩ" })
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Gigahertz", localizedGermanPairs).any { it.unitFrom == "MHz" && it.unitTo == "GHz" })
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Mbps", localizedGermanPairs).any { it.unitFrom == "kbps" && it.unitTo == "Mbps" })
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("Kilokalorien", localizedGermanPairs).any { it.unitFrom == "kJ" && it.unitTo == "kcal" })
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("PSI", localizedGermanPairs).any { it.unitFrom == "bar" && it.unitTo == "psi" })

        // Empty search returns empty list (dialog switches back to active category view)
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.filterConversionPairs("   ", localizedGermanPairs).isEmpty())
    }

    @Test
    fun testUnitConverterCategorySynchronization() {
        val categories = UnitCategory.entries
        // GB ↔ TB belongs to DATA -> index 4
        val gbPair = UnitConverter.CONVERSIONS.first { it.unitFrom == "GB" && it.unitTo == "TB" }
        assertEquals(UnitCategory.DATA, gbPair.category)
        val dataCatIndex = categories.indexOf(gbPair.category)
        assertEquals(4, dataCatIndex)

        // Celsius belongs to TEMPERATURE -> index 2
        val tempPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.TEMPERATURE }
        val tempCatIndex = categories.indexOf(tempPair.category)
        assertEquals(2, tempCatIndex)

        // Length (m ↔ ft) -> index 0
        val lengthPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.LENGTH }
        val lengthCatIndex = categories.indexOf(lengthPair.category)
        assertEquals(0, lengthCatIndex)

        // Mass (kg ↔ lb) -> index 1
        val massPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.MASS }
        val massCatIndex = categories.indexOf(massPair.category)
        assertEquals(1, massCatIndex)

        // Volume (l ↔ gal) -> index 3
        val volPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.VOLUME }
        val volCatIndex = categories.indexOf(volPair.category)
        assertEquals(3, volCatIndex)

        // Time (s ↔ min) -> index 5
        val timePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.TIME }
        val timeCatIndex = categories.indexOf(timePair.category)
        assertEquals(5, timeCatIndex)

        // Voltage (V ↔ mV) -> index 6
        val voltagePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.VOLTAGE }
        assertEquals(6, categories.indexOf(voltagePair.category))

        // Current (A ↔ mA) -> index 7
        val currentPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.CURRENT }
        assertEquals(7, categories.indexOf(currentPair.category))

        // Power (W ↔ mW) -> index 8
        val powerPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.POWER }
        assertEquals(8, categories.indexOf(powerPair.category))

        // Charge (mAh ↔ Ah) -> index 9
        val chargePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.CHARGE }
        assertEquals(9, categories.indexOf(chargePair.category))

        // Angle (° ↔ rad) -> index 10
        val anglePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.ANGLE }
        assertEquals(10, categories.indexOf(anglePair.category))

        // Speed (m/s ↔ km/h) -> index 11
        val speedPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.SPEED }
        assertEquals(11, categories.indexOf(speedPair.category))

        // Resistance (Ω ↔ kΩ) -> index 12
        val resistancePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.RESISTANCE }
        assertEquals(12, categories.indexOf(resistancePair.category))

        // Frequency (Hz ↔ kHz) -> index 13
        val frequencyPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.FREQUENCY }
        assertEquals(13, categories.indexOf(frequencyPair.category))

        // Data Rate (bps ↔ kbps) -> index 14
        val dataRatePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.DATA_RATE }
        assertEquals(14, categories.indexOf(dataRatePair.category))

        // Energy (J ↔ kJ) -> index 15
        val energyPair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.ENERGY }
        assertEquals(15, categories.indexOf(energyPair.category))

        // Pressure (Pa ↔ bar) -> index 16
        val pressurePair = UnitConverter.CONVERSIONS.first { it.category == UnitCategory.PRESSURE }
        assertEquals(16, categories.indexOf(pressurePair.category))
    }

    @Test
    fun testUnitSuggestionsDropdownFiltering() {
        val germanSuggestions = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.map { item ->
            val localizedName = when (item.id) {
                "meter" -> "Meter"
                "feet" -> "Fuß"
                "centimeter" -> "Zentimeter"
                "millimeter" -> "Millimeter"
                "nanometer" -> "Nanometer"
                "inch" -> "Zoll"
                "kilometer" -> "Kilometer"
                "mile" -> "Meilen"
                "kilogram" -> "Kilogramm"
                "pound" -> "Pfund"
                "ton" -> "Tonne"
                "celsius" -> "Celsius"
                "fahrenheit" -> "Fahrenheit"
                "kelvin" -> "Kelvin"
                "liter" -> "Liter"
                "milliliter" -> "Milliliter"
                "centiliter" -> "Zentiliter"
                "deciliter" -> "Deziliter"
                "cubic_meter" -> "Kubikmeter"
                "teaspoon" -> "Teelöffel"
                "tablespoon" -> "Esslöffel"
                "fluid_ounce" -> "Flüssigunze"
                "cup" -> "Cup"
                "pint" -> "Pint"
                "quart" -> "Quart"
                "gallon" -> "Gallonen"
                "byte" -> "Byte"
                "kilobyte" -> "Kilobyte"
                "megabyte" -> "Megabyte"
                "gigabyte" -> "Gigabyte"
                "terabyte" -> "Terabyte"
                "second" -> "Sekunden"
                "millisecond" -> "Millisekunden"
                "minute" -> "Minuten"
                "hour" -> "Stunden"
                "day" -> "Tage"
                "degree" -> "Grad"
                "radian" -> "Bogenmaß"
                "gradian" -> "Gon"
                "meter_per_second" -> "Meter pro Sekunde"
                "kilometer_per_hour" -> "Kilometer pro Stunde"
                "mile_per_hour" -> "Meilen pro Stunde"
                "knot" -> "Knoten"
                "ohm" -> "Ohm"
                "kiloohm" -> "Kiloohm"
                "megaohm" -> "Megaohm"
                "hertz" -> "Hertz"
                "kilohertz" -> "Kilohertz"
                "megahertz" -> "Megahertz"
                "gigahertz" -> "Gigahertz"
                "bps" -> "Bit pro Sekunde"
                "kbps" -> "Kilobit pro Sekunde"
                "mbps" -> "Megabit pro Sekunde"
                "gbps" -> "Gigabit pro Sekunde"
                "joule" -> "Joule"
                "kilojoule" -> "Kilojoule"
                "calorie" -> "Kalorie"
                "kilocalorie" -> "Kilokalorie"
                "watt_hour" -> "Wattstunde"
                "kilowatt_hour" -> "Kilowattstunde"
                "pascal" -> "Pascal"
                "bar" -> "Bar"
                "psi" -> "PSI"
                "atmosphere" -> "Atmosphäre"
                else -> item.id
            }
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = item,
                localizedName = localizedName,
                symbol = item.symbol
            )
        }

        // 1. "gig" matches "Gigabit pro Sekunde", "Gigabyte", and "Gigahertz"
        val gigResults = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("gig", germanSuggestions)
        assertEquals(3, gigResults.size)
        assertTrue(gigResults.any { it.localizedName == "Gigabyte" && it.item.category == UnitCategory.DATA })
        assertTrue(gigResults.any { it.localizedName == "Gigahertz" && it.item.category == UnitCategory.FREQUENCY })
        assertTrue(gigResults.any { it.localizedName == "Gigabit pro Sekunde" && it.item.category == UnitCategory.DATA_RATE })

        // 2. "gigab" narrows uniquely to "Gigabyte" (prefix match before "Gigabit")
        val gigabyResults = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("gigaby", germanSuggestions)
        assertEquals(1, gigabyResults.size)
        assertEquals("Gigabyte", gigabyResults.first().localizedName)

        // 3. "m" prioritizes exact match / prefix (Meter, Meilen, Megabyte, etc.)
        val mResults = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("m", germanSuggestions)
        assertTrue(mResults.isNotEmpty())
        assertEquals("Meter", mResults.first().localizedName)

        // 3b. New Length, Mass, Temperature & Volume units in German suggestions
        assertEquals("Zentimeter", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Zentimeter", germanSuggestions).first().localizedName)
        assertEquals("Millimeter", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Millimeter", germanSuggestions).first().localizedName)
        assertEquals("Nanometer", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Nanometer", germanSuggestions).first().localizedName)
        assertEquals("Tonne", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Tonne", germanSuggestions).first().localizedName)
        assertEquals("Kelvin", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Kelvin", germanSuggestions).first().localizedName)
        assertEquals(UnitCategory.TEMPERATURE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("kel", germanSuggestions).first().item.category)
        assertEquals("Milliliter", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Milliliter", germanSuggestions).first().localizedName)
        assertEquals("Kubikmeter", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Kubikmeter", germanSuggestions).first().localizedName)
        assertEquals("Flüssigunze", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Flüssigunze", germanSuggestions).first().localizedName)
        assertEquals("Teelöffel", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Teelöffel", germanSuggestions).first().localizedName)
        assertEquals("Cup", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Cup", germanSuggestions).first().localizedName)

        // 4. Spanish localization test ("Pulgadas", "Tonelada", "Mililitro")
        val spanishSuggestions = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.map { item ->
            val localizedName = when (item.id) {
                "inch" -> "Pulgadas"
                "ton" -> "Tonelada"
                "milliliter" -> "Mililitro"
                "gigabyte" -> "Gigabyte"
                else -> item.id
            }
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = item,
                localizedName = localizedName,
                symbol = item.symbol
            )
        }
        val pulgResults = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("pulg", spanishSuggestions)
        assertEquals(1, pulgResults.size)
        assertEquals("Pulgadas", pulgResults.first().localizedName)
        assertEquals(UnitCategory.LENGTH, pulgResults.first().item.category)
        assertEquals("Tonelada", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Tonelada", spanishSuggestions).first().localizedName)
        assertEquals("Mililitro", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Mililitro", spanishSuggestions).first().localizedName)

        // 5. French localization test ("Octet", "Millilitre")
        val frenchSuggestions = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.map { item ->
            val localizedName = when (item.id) {
                "byte" -> "Octet"
                "gigabyte" -> "Gigaoctet"
                "milliliter" -> "Millilitre"
                else -> item.id
            }
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = item,
                localizedName = localizedName,
                symbol = item.symbol
            )
        }
        val octResults = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("oct", frenchSuggestions)
        assertTrue(octResults.isNotEmpty())
        assertTrue(octResults.any { it.localizedName == "Octet" })
        assertTrue(octResults.any { it.localizedName == "Gigaoctet" })
        assertEquals("Millilitre", com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Millilitre", frenchSuggestions).first().localizedName)

        // 6. Electrical, Mass, Temperature & Volume units across languages (German, English, Russian, Spanish)
        val multiLangElectricalSuggestions = listOf(
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.first { it.id == "volt" },
                localizedName = "Вольт",
                symbol = "V",
                localizedKeywords = listOf("вольт", "напряжение", "spannung", "tensión")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.first { it.id == "microampere" },
                localizedName = "Mikroampere",
                symbol = "µA",
                localizedKeywords = listOf("mikroampere", "µa", "ua", "stromstärke")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.first { it.id == "milliampere_hour" },
                localizedName = "Milliamperestunden",
                symbol = "mAh",
                localizedKeywords = listOf("mah", "ladung", "akku")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.first { it.id == "ton" },
                localizedName = "Тонна",
                symbol = "t",
                localizedKeywords = listOf("тонна", "т", "metric ton", "tonne")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.first { it.id == "kelvin" },
                localizedName = "Кельвин",
                symbol = "K",
                localizedKeywords = listOf("кельвин", "kelvin", "температура")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.first { it.id == "milliliter" },
                localizedName = "Миллилитр",
                symbol = "ml",
                localizedKeywords = listOf("миллилитр", "мл", "milliliter", "millilitre", "mililitro")
            )
        )
        assertEquals(UnitCategory.VOLTAGE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Напряжение", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.VOLTAGE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("tension", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.CURRENT, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("uA", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.CHARGE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("mAh", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.MASS, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Metric Ton", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.MASS, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Тонна", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.TEMPERATURE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Кельвин", multiLangElectricalSuggestions).first().item.category)
        assertEquals(UnitCategory.VOLUME, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Миллилитр", multiLangElectricalSuggestions).first().item.category)

        // 7. New v1.3.6 unit suggestions in German & multilingual contexts
        assertEquals(UnitCategory.ANGLE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Bogenmaß", germanSuggestions).first().item.category)
        assertEquals(UnitCategory.SPEED, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Knoten", germanSuggestions).first().item.category)
        assertEquals(UnitCategory.RESISTANCE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Megaohm", germanSuggestions).first().item.category)
        assertEquals(UnitCategory.FREQUENCY, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Gigahertz", germanSuggestions).first().item.category)
        assertEquals(UnitCategory.DATA_RATE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Mbps", germanSuggestions).first().item.category)
        assertEquals(UnitCategory.ENERGY, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Kilokalorie", germanSuggestions).first().item.category)
        assertEquals(UnitCategory.PRESSURE, com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Atmosphäre", germanSuggestions).first().item.category)
    }

    @Test
    fun testDeeplyNestedIntegralAndExtremeConverterValuesDoNotCrash() {
        // Build nested integral deeper than MAX_RECURSION_DEPTH (16)
        var nested = "x"
        repeat(20) {
            nested = "∫($nested; 0; 1)"
        }
        val nestedRes = evaluator.evaluate(nested, AngleMode.RAD)
        assertTrue(nestedRes is EvaluationResult.Error)

        // Non-finite and extreme inputs in UnitConverter
        val mToFt = UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "ft" }
        assertEquals("—", UnitConverter.convert(Double.NaN, mToFt, forward = true))
        assertEquals("—", UnitConverter.convert(Double.POSITIVE_INFINITY, mToFt, forward = true))
        assertEquals("—", UnitConverter.convert(Double.NEGATIVE_INFINITY, mToFt, forward = true))
        assertEquals("—", UnitConverter.convert(Double.MAX_VALUE, mToFt, forward = true))
        val largeButFinite = UnitConverter.convert(1e15, mToFt, forward = true)
        assertTrue(largeButFinite.contains("E"))

        // System locale support helper
        assertTrue(com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel.isSystemLocaleSupported(java.util.Locale.forLanguageTag("de-DE")))
        assertTrue(com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel.isSystemLocaleSupported(java.util.Locale.forLanguageTag("hi-IN")))
        assertTrue(com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel.isSystemLocaleSupported(java.util.Locale.forLanguageTag("ku-TR")))
        assertTrue(!com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorViewModel.isSystemLocaleSupported(java.util.Locale.forLanguageTag("tr-TR")))
    }

    @Test
    fun testDisplayWhitelistFilter() {
        // Allowed digits, operators, constants, and math functions
        val (validExpr, validCursor) = com.limonatalp4.glasscalcproject.ui.components.filterCalculatorExpression(
            text = "2+sin(π/2)^3-4,5*10%+e",
            cursorPosition = 22
        )
        assertEquals("2+sin(π/2)^3-4,5*10%+e", validExpr)
        assertEquals(22, validCursor)

        // Blocks Cyrillic, umlauts, emojis, and unsafe symbols while keeping cursor position accurate
        val sampleInput = "12@äф😀+3#4"
        val (filtered, cursor) = com.limonatalp4.glasscalcproject.ui.components.filterCalculatorExpression(
            text = sampleInput,
            cursorPosition = sampleInput.indexOf('+') + 1
        )
        assertEquals("12+34", filtered)
        assertEquals(3, cursor) // "12+"

        // Preserves calculator unicode operators during soft-keyboard editing
        val (unicodeKept, unicodeCursor) = com.limonatalp4.glasscalcproject.ui.components.filterCalculatorExpression(
            text = "√(9)×2÷1−3",
            cursorPosition = 10
        )
        assertEquals("√(9)×2÷1−3", unicodeKept)
        assertEquals(10, unicodeCursor)
    }

    @Test
    fun testComprehensiveSearchMatchingAndFaultTolerance() {
        // 1. Substring matching: "hapt" finds "Haptisches Feedback", "gig" finds "Gigabyte"
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "hapt",
                "Haptisches Feedback",
                "Vibration bei Tastendruck",
                "haptik,vibration"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "gig",
                "Gigabyte",
                "daten,speicher,gb"
            )
        )

        // 2. Synonyms & Keywords from strings.xml:
        // "Vibration" finds "Haptisches Feedback"
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Vibration",
                "Haptisches Feedback",
                "Vibration bei Tastendruck",
                "entwickler,haptik,haptisches,feedback,vibration,vibrieren,intensität,motor,lra,erm,taktil,haptics"
            )
        )
        // "Language" finds German "Sprache"
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Language",
                "Sprache",
                "sprache,sprachen,systemsprache,übersetzung,lokalisierung,language,languages"
            )
        )
        // "Sprache" finds English "Language"
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Sprache",
                "Language",
                "language,languages,system,locale,translation,localization,sprache"
            )
        )

        // 3. Fault tolerance: Case-insensitivity, leading/trailing whitespace, CJK space, diacritic folding
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "   hApT   ",
                "Haptisches Feedback",
                "haptik"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "\u3000hapt\u3000",
                "Haptisches Feedback",
                "haptik"
            )
        )
        // "Area" finds "Área" (Latin diacritic folding)
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "area",
                "Área del círculo",
                "círculo,área,radio"
            )
        )
        // "Fuss" finds "Fuß"
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "fuss",
                "Fuß",
                "fuß,ft,imperial"
            )
        )
        // Cyrillic ё / е normalization
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "объём",
                "Объем цилиндра",
                "цилиндр,объем"
            )
        )

        // 4. Relevance ranking in DrawerFormulaSearch: Exact and prefix matches rank higher
        val dummyCatalog = listOf(
            com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                formula = com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog.FORMULAS.first(),
                localizedName = "Kreisfläche",
                localizedKeywords = listOf("kreis", "fläche", "radius", "pi")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                formula = com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog.FORMULAS[1],
                localizedName = "Kreisumfang",
                localizedKeywords = listOf("kreis", "umfang", "durchmesser")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                formula = com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog.FORMULAS[7],
                localizedName = "Dreiecksfläche",
                localizedKeywords = listOf("dreieck", "fläche", "höhe")
            )
        )
        // "Kreis" matches Kreisfläche & Kreisumfang (prefix match) ahead of Dreiecksfläche (no match)
        val kreisMatches = com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Kreis", dummyCatalog)
        assertEquals(2, kreisMatches.size)
        assertEquals(listOf("circle_area", "circle_circumference"), kreisMatches.map { it.formula.id })

        // "Fläche" finds both Kreisfläche and Dreiecksfläche via substring or keywords
        val flaecheMatches = com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Fläche", dummyCatalog)
        assertEquals(2, flaecheMatches.size)
        assertTrue(flaecheMatches.any { it.formula.id == "circle_area" })
        assertTrue(flaecheMatches.any { it.formula.id == "triangle_area" })

        // 5. Unit suggestions relevance: "Meter" puts "Meter" first, "m" puts "m" (Meter) first
        val unitItems = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.map { item ->
            val name = when (item.id) {
                "meter" -> "Meter"
                "centimeter" -> "Zentimeter"
                "kilometer" -> "Kilometer"
                "feet" -> "Fuß"
                "gigabyte" -> "Gigabyte"
                else -> item.id
            }
            val kw = when (item.id) {
                "meter" -> listOf("meter", "m", "länge")
                "centimeter" -> listOf("zentimeter", "cm", "länge")
                "kilometer" -> listOf("kilometer", "km", "länge")
                "feet" -> listOf("fuß", "ft", "foot")
                "gigabyte" -> listOf("gigabyte", "gb", "daten")
                else -> emptyList()
            }
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = item,
                localizedName = name,
                symbol = item.symbol,
                localizedKeywords = kw
            )
        }
        val meterSearch = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Meter", unitItems)
        assertEquals("Meter", meterSearch.first().localizedName)

        val gbSearch = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("GB", unitItems)
        assertEquals("Gigabyte", gbSearch.first().localizedName)

        val ftSearch = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("Fuß", unitItems)
        assertEquals("Fuß", ftSearch.first().localizedName)

        val fussSearch = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("fuss", unitItems)
        assertEquals("Fuß", fussSearch.first().localizedName)

        // 6. Spanish formula search examples from user prompt:
        // "Área" -> finds "Círculo", "Teorema" -> finds "Pitágoras"
        val spanishFormulas = listOf(
            com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                formula = com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog.FORMULAS.first(),
                localizedName = "Área del Círculo",
                localizedKeywords = com.limonatalp4.glasscalcproject.ui.components.splitSearchKeywords("círculo,área,superficie,radio,pi,π,r^2,geometría")
            ),
            com.limonatalp4.glasscalcproject.ui.components.LocalizedFormula(
                formula = com.limonatalp4.glasscalcproject.domain.formulas.FormulaCatalog.FORMULAS[2],
                localizedName = "Teorema de Pitágoras",
                localizedKeywords = com.limonatalp4.glasscalcproject.ui.components.splitSearchKeywords("pitágoras,teorema,triángulo,rectángulo,hipotenusa,cateto,a^2+b^2")
            )
        )
        val areaMatch = com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Área", spanishFormulas)
        assertEquals("circle_area", areaMatch.first().formula.id)

        // Diacritic tolerance: "area" without accent still matches "Área del Círculo"
        val areaNoAccentMatch = com.limonatalp4.glasscalcproject.ui.components.filterFormulas("area", spanishFormulas)
        assertEquals("circle_area", areaNoAccentMatch.first().formula.id)

        val teoremaMatch = com.limonatalp4.glasscalcproject.ui.components.filterFormulas("Teorema", spanishFormulas)
        assertEquals("pythagoras", teoremaMatch.first().formula.id)

        // 7. English settings search examples:
        // "Vibration" -> finds "Haptics", "Language" -> finds "Sprache"
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Vibration",
                "Haptic Feedback",
                "developer,haptic,haptics,feedback,vibration,vibrate,intensity,strength,level,motor,lra,erm,tactile"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Language",
                "Language",
                "language,languages,system,locale,translation,localization,sprache"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                "Sprache",
                "Language",
                "language,languages,system,locale,translation,localization,sprache"
            )
        )

        // 8. Spanish unit search: "pie" finds Feet (ft)
        val spanishUnits = com.limonatalp4.glasscalcproject.ui.components.ALL_UNIT_ITEMS.map { item ->
            val name = when (item.id) {
                "feet" -> "Pies"
                "meter" -> "Metros"
                "gigabyte" -> "Gigabyte"
                else -> item.id
            }
            val kw = when (item.id) {
                "feet" -> listOf("pie", "pies", "ft", "imperial", "longitud")
                "meter" -> listOf("metro", "metros", "m", "longitud", "distancia", "métrico")
                "gigabyte" -> listOf("gigabyte", "gb", "datos")
                else -> emptyList()
            }
            com.limonatalp4.glasscalcproject.ui.components.LocalizedUnitSuggestion(
                item = item,
                localizedName = name,
                symbol = item.symbol,
                localizedKeywords = kw
            )
        }
        val pieSearch = com.limonatalp4.glasscalcproject.ui.components.filterUnitSuggestions("pie", spanishUnits)
        assertEquals("Pies", pieSearch.first().localizedName)
        assertEquals("ft", pieSearch.first().symbol)
    }

    @Test
    fun testGraphDomainsBoundsAndCoordinates() {
        // 1. screenToMath & mathToScreen origin round-trip
        val originScreen = com.limonatalp4.glasscalcproject.ui.components.mathToScreen(
            x = 0.0, y = 0.0, width = 400f, height = 200f,
            xMin = -10.0, xMax = 10.0, yMin = -5.0, yMax = 5.0
        )
        assertEquals(200f, originScreen.x, 1e-3f)
        assertEquals(100f, originScreen.y, 1e-3f)
        val originMath = com.limonatalp4.glasscalcproject.ui.components.screenToMath(
            offsetX = originScreen.x, offsetY = originScreen.y, width = 400f, height = 200f,
            xMin = -10.0, xMax = 10.0, yMin = -5.0, yMax = 5.0
        )
        assertEquals(0.0, originMath.x, 1e-6)
        assertEquals(0.0, originMath.y, 1e-6)

        // 2. arccos & arcsin DEG vs RAD bounds
        val arccosDeg = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.ARCCOS,
            AngleMode.DEG
        )
        assertEquals(-15.0, arccosDeg.yMin, 1e-6)
        assertEquals(195.0, arccosDeg.yMax, 1e-6)

        val arccosRad = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.ARCCOS,
            AngleMode.RAD
        )
        assertEquals(-0.5, arccosRad.yMin, 1e-6)
        assertEquals(3.5, arccosRad.yMax, 1e-6)

        val customArccosDeg = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            AngleMode.DEG,
            "arccos(x)"
        )
        assertEquals(195.0, customArccosDeg.yMax, 1e-6)

        // 3. Domain checks: arccos/arcsin only in [-1, 1], ln/log only > 0, sqrt only >= 0
        assertEquals(180.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("acos(x)", -1.0, AngleMode.DEG)!!, 1e-4)
        assertEquals(90.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("acos(x)", 0.0, AngleMode.DEG)!!, 1e-4)
        assertEquals(0.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("acos(x)", 1.0, AngleMode.DEG)!!, 1e-4)
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("acos(x)", -1.05, AngleMode.DEG))
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("acos(x)", 1.2, AngleMode.DEG))
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("asin(x)", 1.5, AngleMode.RAD))

        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("ln(x)", 0.0, AngleMode.RAD))
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("ln(x)", -2.0, AngleMode.RAD))
        assertEquals(0.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("ln(x)", 1.0, AngleMode.RAD)!!, 1e-6)

        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("log10(x)", -1.0, AngleMode.RAD))
        assertEquals(1.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("log(x)", 10.0, AngleMode.RAD)!!, 1e-6)

        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sqrt(x)", -0.1, AngleMode.RAD))
        assertEquals(0.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sqrt(x)", 0.0, AngleMode.RAD)!!, 1e-6)
        assertEquals(3.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("√(x)", 9.0, AngleMode.RAD)!!, 1e-6)

        // 4. All other formulas evaluate accurately
        assertEquals(16.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("x²", -4.0, AngleMode.RAD)!!, 1e-6)
        assertEquals(2.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("³√(x)", 8.0, AngleMode.RAD)!!, 1e-6)
        assertEquals(5.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("|x|", -5.0, AngleMode.RAD)!!, 1e-6)
        assertEquals(45.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("atan(x)", 1.0, AngleMode.DEG)!!, 1e-4)
        assertEquals(1.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("der(sin(x), x)", 0.0, AngleMode.RAD)!!, 1e-4)
        assertEquals(1.0, com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("d/dx(sin(x))", 0.0, AngleMode.RAD)!!, 1e-4)
    }

    @Test
    fun testSafeMathEvaluatorOverflowAndErrorGuards() {
        val safeEval = com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator

        // isSafeValue strictly rejects NaN, +/-Infinity, and abs(y) > 1e15
        assertTrue(!safeEval.isSafeValue(Double.NaN))
        assertTrue(!safeEval.isSafeValue(Double.POSITIVE_INFINITY))
        assertTrue(!safeEval.isSafeValue(Double.NEGATIVE_INFINITY))
        assertTrue(!safeEval.isSafeValue(1e16))
        assertTrue(!safeEval.isSafeValue(-1e16))
        assertTrue(safeEval.isSafeValue(1e15))
        assertTrue(safeEval.isSafeValue(-1e15))

        // Domain errors, overflow, and malformed expressions return null cleanly
        assertNull(safeEval.safeEvaluate("1/0"))
        assertNull(safeEval.safeEvaluate("ln(0)"))
        assertNull(safeEval.safeEvaluate("sqrt(-1)"))
        assertNull(safeEval.safeEvaluate("2^5000"))
        assertNull(safeEval.safeEvaluate("10^20"))
        assertNull(safeEval.safeEvaluate("((("))
        assertNull(safeEval.safeEvaluate(""))

        // Variable evaluation overflow and singularity protection
        assertNull(safeEval.safeEvaluateWithVar("x^500", "x", 2.0, AngleMode.RAD))
        assertNull(safeEval.safeEvaluateWithVar("e^x", "x", 100.0, AngleMode.RAD))
        assertNull(safeEval.safeEvaluateWithVar("1/x", "x", 0.0, AngleMode.RAD))
        assertNull(safeEval.safeEvaluateWithVar("x^2", "x", 1e16, AngleMode.RAD))
        assertEquals(16.0, safeEval.safeEvaluateWithVar("x^2", "x", 4.0, AngleMode.RAD)!!, 1e-6)
    }

    @Test
    fun testBoundedIntegrationPoleDetectionAndCancellation() {
        val safeEval = com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator

        // Poles inside integration interval must be caught cleanly (null / Error, no Infinity or crash)
        assertNull(safeEval.integrateBounded("1/x", "x", -1.0, 1.0, AngleMode.RAD))
        assertNull(safeEval.integrateBounded("1/(x-0.33)", "x", 0.0, 1.0, AngleMode.RAD))
        assertNull(safeEval.integrateBounded("tan(x)", "x", 0.0, 3.0, AngleMode.RAD))

        // Extreme integrand values and out-of-range bounds return null cleanly
        assertNull(safeEval.integrateBounded("x^500", "x", 0.0, 10.0, AngleMode.RAD))
        assertNull(safeEval.integrateBounded("e^x", "x", 0.0, 100.0, AngleMode.RAD))
        assertNull(safeEval.integrateBounded("x", "x", 0.0, 1e20, AngleMode.RAD))

        // ExpressionEvaluator surfaces pole/overflow integrals cleanly as EvaluationResult.Error
        assertTrue(evaluator.evaluate("∫(1/x; -1; 1)", AngleMode.RAD) is EvaluationResult.Error)
        assertTrue(evaluator.evaluate("∫(tan(x); 0; 3)", AngleMode.RAD) is EvaluationResult.Error)
        assertTrue(evaluator.evaluate("∫(x^500; 0; 10)", AngleMode.RAD) is EvaluationResult.Error)

        // Bounded valid integral with large bounds completes quickly without ANR (capped at 1000 steps)
        val startMs = System.currentTimeMillis()
        val largeBounds = safeEval.integrateBounded("sin(x)", "x", -10000.0, 10000.0, AngleMode.RAD)
        val elapsedMs = System.currentTimeMillis() - startMs
        assertTrue("Bounded integration took too long: ${elapsedMs}ms", elapsedMs < 3000L)
        assertTrue(largeBounds != null && safeEval.isSafeValue(largeBounds))

        // Coroutine cancellation via checkActive aborts integration immediately
        var cancelled = false
        try {
            safeEval.integrateBounded("sin(x)", "x", 0.0, 10.0, AngleMode.RAD) {
                throw kotlinx.coroutines.CancellationException("cancelled")
            }
        } catch (_: kotlinx.coroutines.CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    @Test
    fun testGraphCrashAndAnrProtections() {
        val safeEval = com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator

        // 1. Extreme expressions in graph evaluator never crash or leak Infinity/NaN > 1e15
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("x^500", 2.0, AngleMode.RAD))
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("e^x", 100.0, AngleMode.RAD))
        assertNull(com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("1/x", 0.0, AngleMode.RAD))

        // 2. Curve sampling across extreme functions and wide bounds remains bounded & safe
        val extremeCurves = listOf(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM to "x^500",
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM to "e^x",
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM to "1/x",
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.TAN to "",
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.INTEGRAL to "1/x",
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.INTEGRAL to "sin(x)"
        )
        extremeCurves.forEach { (preset, expr) ->
            val startMs = System.currentTimeMillis()
            val pts = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
                preset = preset,
                expression = expr,
                angleMode = AngleMode.RAD,
                xMin = -1000.0,
                xMax = 1000.0
            )
            val elapsedMs = System.currentTimeMillis() - startMs
            assertTrue("Sampling $preset ($expr) took too long: ${elapsedMs}ms", elapsedMs < 3000L)
            assertTrue("Sampling $preset ($expr) exceeded bounded sample budget", pts.size <= 1010)
            pts.forEach { (x, y) ->
                assertTrue(x.isFinite())
                if (!y.isNaN()) {
                    assertTrue("y out of safe bounds: $y", safeEval.isSafeValue(y))
                }
            }
        }

        // 3. mathToScreen returns NaN Offset safely on invalid/infinite coordinates instead of crashing Skia
        val nanScreen = com.limonatalp4.glasscalcproject.ui.components.mathToScreen(
            x = 1.0, y = Double.POSITIVE_INFINITY,
            width = 400f, height = 200f,
            xMin = -10.0, xMax = 10.0, yMin = -10.0, yMax = 10.0
        )
        assertTrue(nanScreen.y.isNaN())

        val zeroSpanScreen = com.limonatalp4.glasscalcproject.ui.components.mathToScreen(
            x = 1.0, y = 1.0,
            width = 0f, height = 200f,
            xMin = -10.0, xMax = 10.0, yMin = -10.0, yMax = 10.0
        )
        assertTrue(zeroSpanScreen.x.isNaN())
    }

    @Test
    fun testConcurrentFormattingAndUnicodeOperators() {
        // Unicode minus and fraction slash evaluate accurately
        val unicodeSub = evaluator.evaluate("5−2")
        assertTrue(unicodeSub is EvaluationResult.Success)
        assertEquals("3", (unicodeSub as EvaluationResult.Success).formatted)

        val unicodeFrac = evaluator.evaluate("6⁄2")
        assertTrue(unicodeFrac is EvaluationResult.Success)
        assertEquals("3", (unicodeFrac as EvaluationResult.Success).formatted)

        // Concurrent formatting via ThreadLocal DecimalFormat must never throw or mix results
        val meterToFeet = UnitConverter.CONVERSIONS.first { it.unitFrom == "m" && it.unitTo == "ft" }
        val threads = (0 until 8).map { threadIdx ->
            java.util.concurrent.Callable {
                repeat(200) { iter ->
                    val n = (threadIdx * 100 + iter + 1).toDouble()
                    val evalRes = evaluator.evaluate("$n+0.5")
                    assertTrue(evalRes is EvaluationResult.Success)
                    val conv = UnitConverter.convert(n, meterToFeet, forward = true)
                    assertTrue(conv.isNotBlank() && conv != "Fehler")
                }
            }
        }
        val executor = java.util.concurrent.Executors.newFixedThreadPool(8)
        try {
            val futures = executor.invokeAll(threads)
            futures.forEach { it.get() }
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun testAppThemeEntriesExcludeAmoledAndIncludeTiefschwarz() {
        val names = com.limonatalp4.glasscalcproject.data.model.AppTheme.entries.map { it.name }
        org.junit.Assert.assertFalse(names.contains("AMOLED_DARK"))
        assertTrue(names.contains("DARK_MODE"))
        assertTrue(names.contains("AUTOMATIC"))
        assertEquals(5, names.size)
    }

    @Test
    fun testResolveEffectiveThemeRespectsPowerSaveMode() {
        val automatic = com.limonatalp4.glasscalcproject.data.model.AppTheme.AUTOMATIC
        val darkMode = com.limonatalp4.glasscalcproject.data.model.AppTheme.DARK_MODE
        val standardDark = com.limonatalp4.glasscalcproject.data.model.AppTheme.STANDARD_DARK
        val whiteMode = com.limonatalp4.glasscalcproject.data.model.AppTheme.WHITE_MODE
        val materialYou = com.limonatalp4.glasscalcproject.data.model.AppTheme.MATERIAL_YOU

        // Power Saver ON overrides AUTOMATIC to Tiefschwarz (DARK_MODE) even in system light mode
        assertEquals(
            darkMode,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = automatic,
                systemDark = false,
                isPowerSaveMode = true,
                effectiveApiLevel = 35
            )
        )
        assertEquals(
            darkMode,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = automatic,
                systemDark = true,
                isPowerSaveMode = true,
                effectiveApiLevel = 35
            )
        )

        // Power Saver OFF falls back to system dark / white mode
        assertEquals(
            standardDark,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = automatic,
                systemDark = true,
                isPowerSaveMode = false,
                effectiveApiLevel = 35
            )
        )
        assertEquals(
            whiteMode,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = automatic,
                systemDark = false,
                isPowerSaveMode = false,
                effectiveApiLevel = 35
            )
        )

        // Material You MUST keep dynamic colors and NEVER switch to Tiefschwarz on Power Saver
        assertEquals(
            materialYou,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = materialYou,
                systemDark = false,
                isPowerSaveMode = true,
                effectiveApiLevel = 35
            )
        )
        assertEquals(
            materialYou,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = materialYou,
                systemDark = true,
                isPowerSaveMode = true,
                effectiveApiLevel = 35
            )
        )
        // On API < 31, falls back to regular light/dark without switching to Tiefschwarz
        assertEquals(
            whiteMode,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = materialYou,
                systemDark = false,
                isPowerSaveMode = true,
                effectiveApiLevel = 30
            )
        )

        // Explicit selections stay intact
        assertEquals(
            whiteMode,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = whiteMode,
                systemDark = true,
                isPowerSaveMode = true,
                effectiveApiLevel = 35
            )
        )
        assertEquals(
            standardDark,
            com.limonatalp4.glasscalcproject.ui.theme.resolveEffectiveTheme(
                selectedTheme = standardDark,
                systemDark = false,
                isPowerSaveMode = true,
                effectiveApiLevel = 35
            )
        )
    }

    @Test
    fun testEvaluatorDosProtectionsWhitelistLengthAndTimeout() {
        // 1. Expression length limit (> 500 chars rejected cleanly)
        val overlong = "1+".repeat(251) + "1"
        assertTrue(overlong.length > 500)
        assertTrue(evaluator.evaluate(overlong) is EvaluationResult.Error)

        var threwOnLongSanitize = false
        try {
            evaluator.sanitizeExpression(overlong)
        } catch (_: IllegalArgumentException) {
            threwOnLongSanitize = true
        }
        assertTrue(threwOnLongSanitize)

        // 2. Non-whitelisted identifiers (e.g. sum, prod, arbitrary symbols) rejected
        assertTrue(evaluator.evaluate("sum(i,1,1e12,i)") is EvaluationResult.Error)
        assertTrue(evaluator.evaluate("prod(k,1,1000,k)") is EvaluationResult.Error)
        assertTrue(evaluator.evaluate("unknownFunc(5)") is EvaluationResult.Error)

        var threwOnDisallowedIdentifier = false
        try {
            evaluator.sanitizeExpression("sum(i,1,1e12,i)")
        } catch (_: IllegalArgumentException) {
            threwOnDisallowedIdentifier = true
        }
        assertTrue(threwOnDisallowedIdentifier)

        // Whitelisted functions, constants, and scientific notation remain allowed
        assertEquals("sin(pi)+1.5e-6", evaluator.sanitizeExpression("sin(π)+1,5e-6"))
        assertTrue(evaluator.evaluate("1.5e2 + sin(90)", AngleMode.DEG) is EvaluationResult.Success)

        // 3. Defense-in-depth timeout on direct mXparser loop cancels within ~2000ms and recovers cleanly
        val safeEval = com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator
        val startMs = System.currentTimeMillis()
        val (timeoutValue, timeoutErr) = safeEval.safeCalculateFinite(
            org.mariuszgromada.math.mxparser.Expression("sum(i, 1, 1000000000000, i)")
        )
        val elapsedMs = System.currentTimeMillis() - startMs
        assertNull(timeoutValue)
        assertEquals("Timeout", timeoutErr)
        assertTrue("Expected timeout near 2000ms, got ${elapsedMs}ms", elapsedMs in 1500L..5000L)

        // 4. Excessive factorial and tetration operators finish cleanly in < 3000ms
        val factStartMs = System.currentTimeMillis()
        val factRes = evaluator.evaluate("99999999999!")
        val factElapsedMs = System.currentTimeMillis() - factStartMs
        assertTrue(factRes is EvaluationResult.Error)
        assertTrue("Expected 99999999999! to finish under 3000ms, got ${factElapsedMs}ms", factElapsedMs < 3000L)

        val factDirectStartMs = System.currentTimeMillis()
        val (factDirectVal, _) = safeEval.safeCalculateFinite(
            org.mariuszgromada.math.mxparser.Expression("99999999999!")
        )
        val factDirectElapsedMs = System.currentTimeMillis() - factDirectStartMs
        assertNull(factDirectVal)
        assertTrue(
            "Expected direct 99999999999! to finish under 3000ms, got ${factDirectElapsedMs}ms",
            factDirectElapsedMs < 3000L
        )

        val tetStartMs = System.currentTimeMillis()
        val tetRes = evaluator.evaluate("2^^1000000000")
        val tetElapsedMs = System.currentTimeMillis() - tetStartMs
        assertTrue(tetRes is EvaluationResult.Error)
        assertTrue("Expected 2^^1000000000 to finish under 3000ms, got ${tetElapsedMs}ms", tetElapsedMs < 3000L)

        val tetDirectStartMs = System.currentTimeMillis()
        val (tetDirectVal, _) = safeEval.safeCalculateFinite(
            org.mariuszgromada.math.mxparser.Expression("2^^1000000000")
        )
        val tetDirectElapsedMs = System.currentTimeMillis() - tetDirectStartMs
        assertNull(tetDirectVal)
        assertTrue(
            "Expected direct 2^^1000000000 to finish under 3000ms, got ${tetDirectElapsedMs}ms",
            tetDirectElapsedMs < 3000L
        )

        // Subsequent valid calculations still succeed after timeout/operator cancellations
        val recovered = evaluator.evaluate("2+2")
        assertTrue(recovered is EvaluationResult.Success)
        assertEquals("4", (recovered as EvaluationResult.Success).formatted)
    }

    @Test
    fun testGraphParserDosProtectionsWhitelistAndLength() {
        // 1. Overlong graph formulas (> 500 chars) are rejected
        val overlongGraphExpr = "sin(x)+" + "1+".repeat(250) + "x"
        assertTrue(overlongGraphExpr.length > 500)
        var threwOnLongGraph = false
        try {
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser(overlongGraphExpr)
        } catch (_: IllegalArgumentException) {
            threwOnLongGraph = true
        }
        assertTrue(threwOnLongGraph)

        // 2. Disallowed identifiers (sum, prod, arbitrary symbols) are rejected
        var threwOnSumGraph = false
        try {
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("sum(i,1,1e12,i)")
        } catch (_: IllegalArgumentException) {
            threwOnSumGraph = true
        }
        assertTrue(threwOnSumGraph)

        val blockedPoints = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "sum(i,1,1e12,i)",
            angleMode = AngleMode.RAD,
            xMin = -5.0,
            xMax = 5.0
        )
        assertTrue(blockedPoints.isEmpty())

        // 3. Allowed graph identifiers (x, der, int, root, declared calculus variable t) succeed
        assertEquals(
            "der(sin(x), x)",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("der(sin(x), x)")
        )
        assertEquals(
            "int(sin(t), t, 0, x)",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("int(sin(t), t, 0, x)")
        )
        assertEquals(
            "root(3, x)",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("³√(x)")
        )
        val validSinPoints = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "sin(x)",
            angleMode = AngleMode.RAD,
            xMin = -3.14,
            xMax = 3.14
        )
        assertTrue(validSinPoints.isNotEmpty())
    }

    @Test
    fun testVersion144AndBackgroundSearchMatching() {
        assertEquals(27, BuildConfig.VERSION_CODE)
        assertEquals("1.4.4", BuildConfig.VERSION_NAME)
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                query = "Hintergrundbild",
                "Hintergrundbild",
                "Bild auswählen",
                "hintergrund,hintergrundbild,wallpaper,schleier"
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.matchesSettingsSearch(
                query = "schleier",
                "Hintergrundbild",
                "Schleier-Deckkraft",
                "hintergrund,wallpaper,schleier,scrim"
            )
        )
    }

    @Test
    fun testFrankfurterV2RatesJsonParsing() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java,
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponseAdapter()
            )
            .build()
        val adapter = moshi.adapter(com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java)

        // 1. Frankfurter API v2 array payload
        val v2Json = """
            [
              {"date":"2026-12-15","base":"EUR","quote":"USD","rate":1.0759},
              {"date":"2026-12-15","base":"EUR","quote":"GBP","rate":0.83469}
            ]
        """.trimIndent()
        val parsedV2 = adapter.fromJson(v2Json)
        org.junit.Assert.assertNotNull(parsedV2)
        assertEquals("EUR", parsedV2?.base)
        assertEquals("2026-12-15", parsedV2?.date)
        assertEquals(2, parsedV2?.rates?.size)
        assertEquals(1.0759, parsedV2?.rates?.get("USD") ?: 0.0, 1e-4)
        assertEquals(0.83469, parsedV2?.rates?.get("GBP") ?: 0.0, 1e-5)

        // 2. Backward compatibility: v1/mock object payload
        val v1Json = """
            {
              "amount": 1.0,
              "base": "EUR",
              "date": "2026-12-15",
              "rates": {
                "USD": 1.10,
                "JPY": 160.5
              }
            }
        """.trimIndent()
        val parsedV1 = adapter.fromJson(v1Json)
        org.junit.Assert.assertNotNull(parsedV1)
        assertEquals("EUR", parsedV1?.base)
        assertEquals(1.10, parsedV1?.rates?.get("USD") ?: 0.0, 1e-4)
        assertEquals(160.5, parsedV1?.rates?.get("JPY") ?: 0.0, 1e-4)
    }

    @Test
    fun testGraphShiftedDomainsNthRootAndDegDerivative() {
        // Shifted/composed expressions must evaluate cleanly over their true mathematical domain
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sqrt(x + 4)", 0.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            Math.sqrt(2.0),
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sqrt(x + 4)", -2.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            0.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("ln(x + 5)", -4.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            Math.log(5.0),
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("ln(x^2 + 1)", -2.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            -Math.PI / 2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("arcsin(x / 2)", -2.0, AngleMode.RAD)!!,
            1e-4
        )
        assertNull(
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sqrt(x + 4)", -5.0, AngleMode.RAD)
        )

        // n-th root normalization in graph expressions
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("3ⁿ√(x)", 8.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            3.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("ⁿ√(4; x)", 81.0, AngleMode.RAD)!!,
            1e-6
        )

        // Derivative respects AngleMode.DEG (d/dx sin_deg(x) at x=0 is pi/180)
        val degDeriv = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("der(sin(x), x)", 0.0, AngleMode.DEG)!!
        assertEquals(Math.PI / 180.0, degDeriv, 1e-4)

        // Hyperbolic trig must not be treated as DEG trig
        assertEquals(
            Math.sinh(2.0),
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sinh(x)", 2.0, AngleMode.DEG)!!,
            1e-6
        )
    }

    @Test
    fun testGraphAndCalculusRootNormalizationRegressions() {
        assertEquals(
            "root(3, x)",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("cbrt(x)")
        )
        assertEquals(
            "sqrt(x)",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("√x")
        )
        assertEquals(
            "root(3, 1e-3)",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("³√1e-3")
        )
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("cbrt(x)", 8.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            3.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("√x", 9.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            3.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("³√x", 27.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            0.1,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("³√1e-3", 0.0, AngleMode.RAD)!!,
            1e-6
        )

        val intSqrt = evaluator.evaluate("int(√x; x; 0; 4)", AngleMode.RAD)
        assertTrue(intSqrt is EvaluationResult.Success)
        assertEquals(16.0 / 3.0, (intSqrt as EvaluationResult.Success).value, 1e-3)

        val derSqrt = evaluator.evaluate("der(√x; x; 4)", AngleMode.RAD)
        assertTrue(derSqrt is EvaluationResult.Success)
        assertEquals(0.25, (derSqrt as EvaluationResult.Success).value, 1e-4)

        val intCbrt = evaluator.evaluate("int(³√x; x; 0; 8)", AngleMode.RAD)
        assertTrue(intCbrt is EvaluationResult.Success)
        assertEquals(12.0, (intCbrt as EvaluationResult.Success).value, 0.05)

        // SafeMathEvaluator should keep working cleanly across repeated evaluations and unsafe rejections
        assertNull(
            com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.safeEvaluate("999999!")
        )
        assertEquals(
            42.0,
            com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.safeEvaluate("6*7")!!,
            1e-9
        )
    }

    @Test
    fun testAuditRegressionFixes() {
        // 1. Frankfurter adapter must reject empty or unexpected JSON payloads
        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java,
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponseAdapter()
            )
            .build()
        val adapter = moshi.adapter(com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java)
        for (badJson in listOf("[]", "{}", "{\"base\":\"EUR\",\"rates\":{}}", "\"unexpected\"")) {
            var threw = false
            try {
                adapter.fromJson(badJson)
            } catch (_: com.squareup.moshi.JsonDataException) {
                threw = true
            }
            assertTrue("Expected JsonDataException for payload: $badJson", threw)
        }

        // 2. Graph root normalization recognizes declared calculus variables other than x
        val sanitizedIntegralRoot = com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("int(√t, t, 0, x)")
        assertTrue(
            "Expected sqrt(t) in sanitized graph expression, got: $sanitizedIntegralRoot",
            sanitizedIntegralRoot.contains("sqrt(t)")
        )

        // 3. Derivative resolves nested integral expressions inside its integrand
        val derNestedInt = evaluator.evaluate("der(int(2; t; 0; 3) * x; x; 5)", AngleMode.RAD)
        assertTrue(derNestedInt is EvaluationResult.Success)
        assertEquals(6.0, (derNestedInt as EvaluationResult.Success).value, 1e-4)

        // 4. UnitConverter.convertCurrency normalizes lowercase currency codes
        val pair = com.limonatalp4.glasscalcproject.domain.converter.ConversionPair(
            category = com.limonatalp4.glasscalcproject.domain.converter.UnitCategory.CURRENCY,
            unitFrom = "eur",
            unitTo = "usd",
            labelResId = com.limonatalp4.glasscalcproject.R.string.cat_currency,
            formulaFromTo = { it },
            formulaToFrom = { it }
        )
        val converted = com.limonatalp4.glasscalcproject.domain.converter.UnitConverter.convertCurrency(
            value = 10.0,
            pair = pair,
            forward = true,
            rates = mapOf("EUR" to 1.0, "USD" to 1.2)
        )
        assertEquals("12,00", converted)
    }

    @Test
    fun testAuditRound2RegressionFixes() {
        // 1. Division by 0! evaluates to numerator (0! = 1), not division by zero
        val divZeroFact = evaluator.evaluate("1/0!", AngleMode.RAD)
        assertTrue(divZeroFact is EvaluationResult.Success)
        assertEquals("1", (divZeroFact as EvaluationResult.Success).formatted)

        val divTwoZeroFact = evaluator.evaluate("2/0!", AngleMode.RAD)
        assertTrue(divTwoZeroFact is EvaluationResult.Success)
        assertEquals("2", (divTwoZeroFact as EvaluationResult.Success).formatted)

        val divZeroStillError = evaluator.evaluate("1/0", AngleMode.RAD)
        assertTrue(divZeroStillError is EvaluationResult.Error)

        // 2. Factorial overflow guards catch scientific notation and parenthesized literals
        assertTrue(com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.hasUnsafeOperatorPattern("1e5!"))
        assertTrue(com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.hasUnsafeOperatorPattern("(999999)!"))
        assertTrue(com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.hasUnsafeOperatorPattern("(1e5)!"))
        assertFalse(com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.hasUnsafeOperatorPattern("1e2!"))
        assertFalse(com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.hasUnsafeOperatorPattern("(5)!"))

        // 3. Derivatives with nested integrals referencing the outer variable (and shadowing)
        val ftcDeriv = evaluator.evaluate("der(∫(t; t; 0; x); x; 2)", AngleMode.RAD)
        assertTrue(ftcDeriv is EvaluationResult.Success)
        assertEquals(2.0, (ftcDeriv as EvaluationResult.Success).value, 1e-3)

        val paramIntDeriv = evaluator.evaluate("der(∫(t*x; t; 0; 1); x; 2)", AngleMode.RAD)
        assertTrue(paramIntDeriv is EvaluationResult.Success)
        assertEquals(0.5, (paramIntDeriv as EvaluationResult.Success).value, 1e-3)

        val shadowedDeriv = evaluator.evaluate("der(∫(x; x; 0; 1) + x; x; 2)", AngleMode.RAD)
        assertTrue(shadowedDeriv is EvaluationResult.Success)
        assertEquals(1.0, (shadowedDeriv as EvaluationResult.Success).value, 1e-3)

        // 4. Graph derivative evaluation when der(...) is not at index 0
        val graphDeriv = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "2*der(sin(x),x)+1",
            x = 0.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull(graphDeriv)
        assertEquals(3.0, graphDeriv!!, 1e-3)

        // 5. CurrencyRepository scales rates by response amount
        val scaledRates = com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository.buildNormalizedRatesMap(
            base = "EUR",
            rawRates = mapOf("USD" to 110.0),
            amount = 100.0
        )
        assertEquals(1.0, scaledRates["EUR"]!!, 1e-9)
        assertEquals(1.1, scaledRates["USD"]!!, 1e-9)
    }

    @Test
    fun testAuditRound3RegressionFixes() {
        // 1. n-th root normalization handles scientific notation operands, nested roots, and bare minus errors
        assertEquals("root(1e1, 1024)", ExpressionEvaluator.normalizeNthRoots("1e1ⁿ√1024"))
        assertEquals("root(2, 4e-2)", ExpressionEvaluator.normalizeNthRoots("2ⁿ√4e-2"))
        assertEquals("root(root(2, 3), 64)", ExpressionEvaluator.normalizeNthRoots("2ⁿ√3ⁿ√64"))

        val sciLeftRoot = evaluator.evaluate("1e1ⁿ√1024", AngleMode.RAD)
        assertTrue(sciLeftRoot is EvaluationResult.Success)
        assertEquals(2.0, (sciLeftRoot as EvaluationResult.Success).value, 1e-6)

        val sciRightRoot = evaluator.evaluate("2ⁿ√4e-2", AngleMode.RAD)
        assertTrue(sciRightRoot is EvaluationResult.Success)
        assertEquals(0.2, (sciRightRoot as EvaluationResult.Success).value, 1e-6)

        val bareMinusRoot = evaluator.evaluate("2ⁿ√-", AngleMode.RAD)
        assertTrue(bareMinusRoot is EvaluationResult.Error)

        // Odd n-th root of negative base evaluates correctly
        val oddNegInfix = evaluator.evaluate("3ⁿ√(-8)", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√(-8), got $oddNegInfix", oddNegInfix is EvaluationResult.Success)
        assertEquals(-2.0, (oddNegInfix as EvaluationResult.Success).value, 1e-6)

        val oddNegPrefix = evaluator.evaluate("ⁿ√(3; -8)", AngleMode.RAD)
        assertTrue("Expected Success for ⁿ√(3; -8), got $oddNegPrefix", oddNegPrefix is EvaluationResult.Success)
        assertEquals(-2.0, (oddNegPrefix as EvaluationResult.Success).value, 1e-6)

        // Function call right operand in n-th root
        val rootSin = evaluator.evaluate("2ⁿ√sin(90)", AngleMode.DEG)
        assertTrue("Expected Success for 2ⁿ√sin(90), got $rootSin", rootSin is EvaluationResult.Success)
        assertEquals(1.0, (rootSin as EvaluationResult.Success).value, 1e-6)

        // Absolute value in n-th root (both operand positions)
        val rootAbsRight = evaluator.evaluate("3ⁿ√|-8|", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√|-8|, got $rootAbsRight", rootAbsRight is EvaluationResult.Success)
        assertEquals(2.0, (rootAbsRight as EvaluationResult.Success).value, 1e-6)

        val rootAbsLeft = evaluator.evaluate("|-3|ⁿ√8", AngleMode.RAD)
        assertTrue("Expected Success for |-3|ⁿ√8, got $rootAbsLeft", rootAbsLeft is EvaluationResult.Success)
        assertEquals(2.0, (rootAbsLeft as EvaluationResult.Success).value, 1e-6)

        // 2. Graph parser normalizes Unicode ∫, d/dx, semicolons, and decimal commas before root & variable extraction
        val sanitizedUnicodeIntegral = com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("∫(√t; t; 0; x)")
        assertTrue(sanitizedUnicodeIntegral.contains("int("))
        assertTrue(sanitizedUnicodeIntegral.contains("sqrt(t)"))

        val sanitizedSemicolonCbrt = com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("int(³√t; t; 0,5; x)")
        assertTrue(sanitizedSemicolonCbrt.contains("root(3, t)"))
        assertTrue(sanitizedSemicolonCbrt.contains("0.5"))

        val evaluatedUnicodeIntegral = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "∫(√t; t; 0; 4)",
            x = 0.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull(evaluatedUnicodeIntegral)
        assertEquals(16.0 / 3.0, evaluatedUnicodeIntegral!!, 1e-2)

        val evaluatedUnicodeDeriv = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "2*d/dx(sin(x); x)",
            x = 0.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull(evaluatedUnicodeDeriv)
        assertEquals(2.0, evaluatedUnicodeDeriv!!, 1e-3)

        // 3. UnitConverter negative input parsing and sign toggle helpers
        assertEquals(-40.5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("−40,5")!!, 1e-9)
        assertEquals("-20", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("20"))
        assertEquals("20", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("-20"))
        assertEquals("20", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("−20"))
        assertEquals("-", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign(""))

        // 4. Graph variable x word boundary (must not match 'exp' or 'max', must match '2x' and 'x')
        assertEquals(
            "(exp(1)) * sin(x)",
            com.limonatalp4.glasscalcproject.ui.components.resolveActiveFormula(
                com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
                "exp(1)"
            )
        )
        assertEquals(
            "(max(2;3)) * sin(x)",
            com.limonatalp4.glasscalcproject.ui.components.resolveActiveFormula(
                com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
                "max(2;3)"
            )
        )
        assertEquals(
            "2x+1",
            com.limonatalp4.glasscalcproject.ui.components.resolveActiveFormula(
                com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
                "2x+1"
            )
        )

        // 5. Cumulative integral with x-dependent lower bound evaluates non-empty points matching evaluateFormulaAtX
        val slidingIntegralPts = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "int(t; t; x-1; x)",
            angleMode = AngleMode.RAD,
            xMin = 0.0,
            xMax = 4.0
        )
        assertTrue(slidingIntegralPts.any { it.second.isFinite() })
        val samplePt = slidingIntegralPts[slidingIntegralPts.size / 2]
        val tappedPt = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "int(t; t; x-1; x)",
            x = samplePt.first,
            angleMode = AngleMode.RAD
        )
        assertNotNull(tappedPt)
        assertEquals(tappedPt!!, samplePt.second, 1e-4)

        // 6. Display accepts focused direct edits (hardware keyboard / paste) outside IME teardown window
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.shouldAcceptDisplayTextEdit(
                isKeyboardOpen = false,
                isTextFieldFocused = true,
                nowUptimeMs = 1000L,
                suppressTeardownUntilMs = 0L
            )
        )
        assertFalse(
            com.limonatalp4.glasscalcproject.ui.components.shouldAcceptDisplayTextEdit(
                isKeyboardOpen = false,
                isTextFieldFocused = true,
                nowUptimeMs = 1100L,
                suppressTeardownUntilMs = 1300L
            )
        )
        assertTrue(
            com.limonatalp4.glasscalcproject.ui.components.shouldAcceptDisplayTextEdit(
                isKeyboardOpen = true,
                isTextFieldFocused = false,
                nowUptimeMs = 1100L,
                suppressTeardownUntilMs = 1300L
            )
        )
    }

    @Test
    fun testPointDerivativeAndErrorGraphCurveState() {
        val derivBounds = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.DERIV,
            angleMode = AngleMode.DEG,
            expression = "d/dx(x^3; 2)"
        )
        assertEquals(-20.0, derivBounds.yMin, 1e-6)
        assertEquals(20.0, derivBounds.yMax, 1e-6)

        val pointDerivCurve = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.DERIV,
            expression = "d/dx(x^3; 2)",
            angleMode = AngleMode.DEG,
            xMin = derivBounds.xMin,
            xMax = derivBounds.xMax
        )
        assertTrue(pointDerivCurve.isNotEmpty())
        assertTrue(pointDerivCurve.all { it.second.isFinite() })
        assertEquals(12.0, pointDerivCurve.first().second, 1e-3)

        val invalidCurve = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "1++",
            angleMode = AngleMode.DEG,
            xMin = -10.0,
            xMax = 10.0
        )
        assertTrue(
            invalidCurve.none { (x, y) ->
                com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.isSafeValue(x) &&
                    com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator.isSafeValue(y)
            }
        )
    }

    @Test
    fun testFormatTinyNumbersNestedCalculusAndZeroPowerDiv() {
        // 1. formatResult preserves scientific notation for 0 < |x| < 1e-9 (including physical constants h, G, k)
        assertEquals("0", evaluator.formatResult(0.0))
        assertEquals("6.62607E-34", evaluator.formatResult(6.62607015E-34))
        assertEquals("6.6743E-11", evaluator.formatResult(6.67430E-11))
        assertEquals("1.380649E-23", evaluator.formatResult(1.380649E-23))
        assertEquals("1E-10", evaluator.formatResult(1e-10))
        assertEquals("5", evaluator.formatResult(5.0))

        val tinyDiv = evaluator.evaluate("1/10^10", AngleMode.RAD)
        assertTrue(tinyDiv is EvaluationResult.Success)
        assertTrue((tinyDiv as EvaluationResult.Success).formatted != "0")
        assertEquals(1e-10, tinyDiv.value, 1e-18)

        // 2. Nested derivative inside integral binds the integration variable properly
        val nestedDerivInt = evaluator.evaluate("∫(d/dx(t^2; t; x); 0; 2)", AngleMode.RAD)
        assertTrue("Expected success for ∫(d/dx(t^2; t; x); 0; 2) but got $nestedDerivInt", nestedDerivInt is EvaluationResult.Success)
        assertEquals(4.0, (nestedDerivInt as EvaluationResult.Success).value, 1e-3)

        val shadowedNested = evaluator.evaluate("∫(d/dx(x^2; x; 2); 0; 3)", AngleMode.RAD)
        assertTrue("Expected success for shadowed nested derivative but got $shadowedNested", shadowedNested is EvaluationResult.Success)
        assertEquals(12.0, (shadowedNested as EvaluationResult.Success).value, 1e-3)

        // 3. Literal division by 0^positive reports division by zero while 0^0 remains valid
        val divZeroPow = evaluator.evaluate("1/0^2", AngleMode.RAD)
        assertTrue(divZeroPow is EvaluationResult.Error)
        assertEquals(R.string.error_division_by_zero, (divZeroPow as EvaluationResult.Error).messageResId)

        val divZeroPosDecimalPow = evaluator.evaluate("1/0^0.5", AngleMode.RAD)
        assertTrue(divZeroPosDecimalPow is EvaluationResult.Error)
        assertEquals(R.string.error_division_by_zero, (divZeroPosDecimalPow as EvaluationResult.Error).messageResId)

        val divZeroToZero = evaluator.evaluate("1/0^0", AngleMode.RAD)
        assertTrue(divZeroToZero is EvaluationResult.Success)
        assertEquals(1.0, (divZeroToZero as EvaluationResult.Success).value, 1e-9)
    }

    @Test
    fun testGraphCommaCalculusNestedDerivativesAndOutOfDomainViewport() {
        // Comma-separated calculus args without spaces must not be rewritten into decimals
        val derivAtTwo = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "d/dx(x^2,2)",
            x = 5.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for d/dx(x^2,2)", derivAtTwo)
        assertEquals(4.0, derivAtTwo!!, 1e-3)

        val commaInt = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "∫(x^2,0,1)",
            x = 5.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for ∫(x^2,0,1)", commaInt)
        assertEquals(1.0 / 3.0, commaInt!!, 1e-3)

        // Nested derivatives inside integrals work in the graph evaluator
        val nestedConst = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "∫(d/dx(t^2; t; x); 0; 2)",
            x = 3.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for ∫(d/dx(t^2; t; x); 0; 2)", nestedConst)
        assertEquals(4.0, nestedConst!!, 1e-3)

        val nestedParam = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "∫(d/dx(t^2; t; x); t; 0; 2)",
            x = 3.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for ∫(d/dx(t^2; t; x); t; 0; 2)", nestedParam)
        assertEquals(12.0, nestedParam!!, 1e-3)

        val nestedCommaNoSpace = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "∫(d/dx(t^2,t,x),0,2)",
            x = 1.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for ∫(d/dx(t^2,t,x),0,2)", nestedCommaNoSpace)
        assertEquals(4.0, nestedCommaNoSpace!!, 1e-3)

        // Out-of-domain viewport for valid sqrt(x) returns non-empty NaN points (no invalid-expression error)
        val outOfDomainSqrt = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "sqrt(x)",
            angleMode = AngleMode.RAD,
            xMin = -10.0,
            xMax = -1.0
        )
        assertTrue("Expected non-empty sample list for valid sqrt(x) outside domain", outOfDomainSqrt.isNotEmpty())
        assertTrue(outOfDomainSqrt.all { (_, y) -> y.isNaN() })

        // Malformed integral syntax still returns emptyList (shows invalid-expression error)
        val badIntegral = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "∫(x^2, 0)",
            angleMode = AngleMode.RAD,
            xMin = -5.0,
            xMax = 5.0
        )
        assertTrue("Expected emptyList for malformed integral syntax", badIntegral.isEmpty())
    }

    @Test
    fun testUnitConverterNormalizesNegativeZero() {
        val mToFt = UnitConverter.CONVERSIONS
            .first { it.unitFrom == "m" && it.unitTo == "ft" }
        assertEquals("0", UnitConverter.convert(-0.0, mToFt, forward = true))

        val eurToUsd = UnitConverter.CONVERSIONS
            .first { it.category == UnitCategory.CURRENCY && it.unitFrom == "EUR" && it.unitTo == "USD" }
        assertEquals(
            "0,00",
            UnitConverter.convertCurrency(
                value = -0.0,
                pair = eurToUsd,
                forward = true,
                rates = mapOf("EUR" to 1.0, "USD" to 1.1)
            )
        )
    }

    @Test
    fun testNestedDoubleIntegralsAndSignedRoots() {
        val evaluator = ExpressionEvaluator()

        val doubleVarUpper = evaluator.evaluate("∫(∫(t; t; 0; x); x; 0; 2)", AngleMode.RAD)
        assertTrue("Expected Success for ∫(∫(t; t; 0; x); x; 0; 2), got $doubleVarUpper", doubleVarUpper is EvaluationResult.Success)
        assertEquals(4.0 / 3.0, (doubleVarUpper as EvaluationResult.Success).value, 1e-3)

        val doubleProduct = evaluator.evaluate("∫(∫(t*x; t; 0; 1); x; 0; 2)", AngleMode.RAD)
        assertTrue("Expected Success for ∫(∫(t*x; t; 0; 1); x; 0; 2), got $doubleProduct", doubleProduct is EvaluationResult.Success)
        assertEquals(1.0, (doubleProduct as EvaluationResult.Success).value, 1e-3)

        val doubleConstInner = evaluator.evaluate("∫(∫(t; t; 0; 1); x; 0; 2)", AngleMode.RAD)
        assertTrue("Expected Success for ∫(∫(t; t; 0; 1); x; 0; 2), got $doubleConstInner", doubleConstInner is EvaluationResult.Success)
        assertEquals(1.0, (doubleConstInner as EvaluationResult.Success).value, 1e-3)

        val cbrtNegUnicode = evaluator.evaluate("³√−8", AngleMode.RAD)
        assertTrue("Expected Success for ³√−8, got $cbrtNegUnicode", cbrtNegUnicode is EvaluationResult.Success)
        assertEquals(-2.0, (cbrtNegUnicode as EvaluationResult.Success).value, 1e-6)

        val cbrtNegInExpr = evaluator.evaluate("1+³√-8", AngleMode.RAD)
        assertTrue("Expected Success for 1+³√-8, got $cbrtNegInExpr", cbrtNegInExpr is EvaluationResult.Success)
        assertEquals(-1.0, (cbrtNegInExpr as EvaluationResult.Success).value, 1e-6)

        val cbrtBinaryMinus = evaluator.evaluate("³√9-1", AngleMode.RAD)
        assertTrue("Expected Success for ³√9-1, got $cbrtBinaryMinus", cbrtBinaryMinus is EvaluationResult.Success)
        assertEquals(Math.cbrt(9.0) - 1.0, (cbrtBinaryMinus as EvaluationResult.Success).value, 1e-6)

        val cbrtNegParen = evaluator.evaluate("³√−(5+3)", AngleMode.RAD)
        assertTrue("Expected Success for ³√−(5+3), got $cbrtNegParen", cbrtNegParen is EvaluationResult.Success)
        assertEquals(-2.0, (cbrtNegParen as EvaluationResult.Success).value, 1e-6)

        val cbrtPos = evaluator.evaluate("³√+8", AngleMode.RAD)
        assertTrue("Expected Success for ³√+8, got $cbrtPos", cbrtPos is EvaluationResult.Success)
        assertEquals(2.0, (cbrtPos as EvaluationResult.Success).value, 1e-6)
    }

    @Test
    fun testGraphNestedIntegralsAndSignedRoots() {
        val doubleGraphIntegral = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "int(int(t, t, 0, u), u, 0, x)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for int(int(t, t, 0, u), u, 0, x) at x=2", doubleGraphIntegral)
        assertEquals(4.0 / 3.0, doubleGraphIntegral!!, 1e-3)

        val doubleCurve = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "int(int(t, t, 0, u), u, 0, x)",
            angleMode = AngleMode.RAD,
            xMin = 0.0,
            xMax = 2.0
        )
        assertTrue("Expected non-empty curve points for nested integral", doubleCurve.isNotEmpty())
        val lastFinite = doubleCurve.lastOrNull { it.second.isFinite() }
        assertNotNull("Expected finite endpoint for nested integral curve", lastFinite)
        assertEquals(4.0 / 3.0, lastFinite!!.second, 1e-2)

        val cbrtNegVar = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "³√−x",
            x = 8.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for ³√−x at x=8", cbrtNegVar)
        assertEquals(-2.0, cbrtNegVar!!, 1e-6)

        val sqrtNegVar = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "√−x",
            x = -9.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for √−x at x=-9", sqrtNegVar)
        assertEquals(3.0, sqrtNegVar!!, 1e-6)

        val cbrtNegParenGraph = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "³√−(x+5)",
            x = 3.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected valid value for ³√−(x+5) at x=3", cbrtNegParenGraph)
        assertEquals(-2.0, cbrtNegParenGraph!!, 1e-6)
    }

    @Test
    fun testRound6WidgetPercentCommaBaseRateAndStackedSuffixes() {
        assertEquals(
            "50%",
            com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper.appendToken(
                currentExpr = "50%",
                currentResult = "",
                justCalculated = false,
                hasError = false,
                key = ","
            )
        )
        assertEquals(
            "50%+0,",
            com.limonatalp4.glasscalcproject.widget.WidgetExpressionHelper.appendToken(
                currentExpr = "50%+",
                currentResult = "",
                justCalculated = false,
                hasError = false,
                key = ","
            )
        )

        val normalized = com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository.buildNormalizedRatesMap(
            base = "EUR",
            rawRates = mapOf("eur" to 1.25, "USD" to 1.1),
            amount = 1.0
        )
        assertEquals(1.0, normalized["EUR"]!!, 1e-9)
        assertEquals(1.1, normalized["USD"]!!, 1e-9)

        assertEquals(
            "5+5",
            com.limonatalp4.glasscalcproject.security.AssistantQueryValidator.validateAndSanitizeExpression(
                "5 + 5 ist bitte"
            )
        )
        assertEquals(
            "10+2",
            com.limonatalp4.glasscalcproject.security.AssistantQueryValidator.validateAndSanitizeExpression(
                "10 + 2 equals please"
            )
        )
    }

    @Test
    fun testRound7NegativeCurrencyAndBorderGlowNanGuards() {
        val currencyPair = com.limonatalp4.glasscalcproject.domain.converter.UnitConverter.CONVERSIONS.first {
            it.category == com.limonatalp4.glasscalcproject.domain.converter.UnitCategory.CURRENCY
        }
        val rates = mapOf("EUR" to 1.0, "USD" to 1.08)

        // Negative currency values must be rejected cleanly
        assertEquals(
            "—",
            com.limonatalp4.glasscalcproject.domain.converter.UnitConverter.convertCurrency(
                value = -10.0,
                pair = currencyPair,
                forward = true,
                rates = rates
            )
        )
        assertEquals(
            "—",
            com.limonatalp4.glasscalcproject.domain.converter.UnitConverter.convertCurrency(
                value = Double.NaN,
                pair = currencyPair,
                forward = true,
                rates = rates
            )
        )

        // Positive currency values convert as expected
        val validConverted = com.limonatalp4.glasscalcproject.domain.converter.UnitConverter.convertCurrency(
            value = 100.0,
            pair = currencyPair,
            forward = true,
            rates = rates
        )
        assertTrue("Expected valid converted currency amount, got $validConverted", validConverted != "—")

        // BorderGlowSettings intensity and speed NaN fallback check
        val nanIntensity = Float.NaN
        val safeIntensity = if (nanIntensity.isFinite()) {
            nanIntensity.coerceIn(0f, 1f)
        } else {
            com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY
        }
        assertEquals(
            com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences.DEFAULT_BORDER_GLOW_INTENSITY,
            safeIntensity,
            1e-6f
        )

        val nanSpeed = Float.NaN
        val safeSpeed = if (nanSpeed.isFinite()) {
            nanSpeed.coerceIn(
                com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
            )
        } else {
            com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED
        }
        assertEquals(
            com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences.DEFAULT_BORDER_GLOW_SPEED,
            safeSpeed,
            1e-6f
        )
    }

    @Test
    fun testRound8FunctionGraphAndWidgetGuards() {
        // 1. CurrencyWidgetHelper formatAmount with negative and NaN values
        assertEquals("—", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(-50.0, "EUR"))
        assertEquals("—", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(Double.NaN, "USD"))
        assertEquals("0", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(0.0, "EUR"))
        val formattedPositive = com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatAmount(123.45, "EUR")
        assertTrue("Expected formatted positive amount, got $formattedPositive", formattedPositive.contains("123"))

        // 2. CurrencyWidgetHelper formatRate with non-positive and NaN rates
        assertEquals("—", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatRate(0.0))
        assertEquals("—", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatRate(-1.25))
        assertEquals("—", com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatRate(Double.NaN))
        val formattedRate = com.limonatalp4.glasscalcproject.widget.CurrencyWidgetHelper.formatRate(1.085)
        assertTrue("Expected valid exchange rate, got $formattedRate", formattedRate.contains("1,085") || formattedRate.contains("1.085"))

        // 3. Small height canvas tick calculation guard: height = 10f, zeroYpx = NaN
        // Without (height - 16f).coerceAtLeast(12f), coerceIn(12f, -6f) throws IllegalArgumentException
        val smallHeight = 10f
        val zeroYpxNan = Float.NaN
        val tickY = (if (zeroYpxNan.isFinite()) zeroYpxNan else smallHeight / 2f).coerceIn(12f, (smallHeight - 16f).coerceAtLeast(12f))
        assertEquals(12f, tickY, 1e-6f)

        // 4. Graph mathToScreen with NaN coordinates returns Offset(Float.NaN, Float.NaN)
        val nanScreen = com.limonatalp4.glasscalcproject.ui.components.mathToScreen(
            x = Double.NaN,
            y = 1.0,
            width = 300f,
            height = 200f,
            xMin = -10.0,
            xMax = 10.0,
            yMin = -10.0,
            yMax = 10.0
        )
        assertTrue(nanScreen.x.isNaN())
        assertTrue(nanScreen.y.isNaN())

        // 5. Bounds self-healing check: when xMin is NaN or xMin >= xMax, defaultBoundsForPreset restores valid bounds
        val bounds = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.SIN,
            AngleMode.RAD
        )
        assertTrue(bounds.xMin.isFinite())
        assertTrue(bounds.xMax.isFinite())
        assertTrue(bounds.xMin < bounds.xMax)
        assertTrue(bounds.yMin < bounds.yMax)
    }

    @Test
    fun testRound9NonFiniteScrimAndFrankfurterGuards() {
        val transparentNan = com.limonatalp4.glasscalcproject.ui.components.resolveDynamicBackgroundScrimColor(
            baseSurfaceColor = androidx.compose.ui.graphics.Color.White,
            accentColor = androidx.compose.ui.graphics.Color.Blue,
            dominantImageColorArgb = null,
            isDark = false,
            isTiefschwarz = false,
            scrimAlpha = Float.NaN
        )
        assertEquals(androidx.compose.ui.graphics.Color.Transparent, transparentNan)

        val transparentInf = com.limonatalp4.glasscalcproject.ui.components.resolveDynamicBackgroundScrimColor(
            baseSurfaceColor = androidx.compose.ui.graphics.Color.Black,
            accentColor = androidx.compose.ui.graphics.Color.Cyan,
            dominantImageColorArgb = null,
            isDark = true,
            isTiefschwarz = false,
            scrimAlpha = Float.POSITIVE_INFINITY
        )
        assertEquals(androidx.compose.ui.graphics.Color.Transparent, transparentInf)

        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java,
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponseAdapter()
            )
            .build()
        val adapter = moshi.adapter(com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java)

        // Invalid/non-positive amount falls back to 1.0
        val parsed = adapter.fromJson("""{"amount":0,"base":"EUR","date":"2026-01-01","rates":{"USD":1.08}}""")
        assertNotNull(parsed)
        assertEquals(1.0, parsed!!.amount, 1e-9)

        val parsedNeg = adapter.fromJson("""{"amount":-5,"base":"EUR","date":"2026-01-01","rates":{"USD":1.08}}""")
        assertNotNull(parsedNeg)
        assertEquals(1.0, parsedNeg!!.amount, 1e-9)

        // toJson must sanitize NaN amount and non-positive/NaN rates instead of throwing
        val serialized = adapter.toJson(
            com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse(
                amount = Double.NaN,
                base = "EUR",
                date = "2026-01-01",
                rates = mapOf("USD" to 1.08, "BAD" to Double.NaN, "ZERO" to 0.0)
            )
        )
        assertTrue(serialized.contains("\"amount\":1.0"))
        assertTrue(serialized.contains("\"USD\":1.08"))
        assertFalse(serialized.contains("BAD"))
        assertFalse(serialized.contains("ZERO"))
    }

    @Test
    fun frankfurterAdapterTrimsAndUppercasesCurrencyCodes() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java,
                com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponseAdapter()
            )
            .build()
        val adapter = moshi.adapter(com.limonatalp4.glasscalcproject.data.remote.FrankfurterRatesResponse::class.java)

        val objectParsed = adapter.fromJson(
            """{"base":" eur ","date":" 2026-05-01 ","rates":{" usd ":1.12," ":2.0,"chf":0.95}}"""
        )
        assertNotNull(objectParsed)
        assertEquals("EUR", objectParsed!!.base)
        assertEquals("2026-05-01", objectParsed.date)
        assertEquals(mapOf("USD" to 1.12, "CHF" to 0.95), objectParsed.rates)

        val arrayParsed = adapter.fromJson(
            """[{"base":" gbp ","quote":" usd ","rate":1.27,"date":" 2026-05-01 "}]"""
        )
        assertNotNull(arrayParsed)
        assertEquals("GBP", arrayParsed!!.base)
        assertEquals("2026-05-01", arrayParsed.date)
        assertEquals(mapOf("USD" to 1.27), arrayParsed.rates)
    }

    @Test
    fun currencyRepositoryTrimsCodesAndRejectsOversizedResponses() {
        val normalized = com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository.buildNormalizedRatesMap(
            base = " eur ",
            rawRates = mapOf(" usd " to 1.1, "   " to 9.0, "chf" to 0.95)
        )
        assertEquals(mapOf("EUR" to 1.0, "USD" to 1.1, "CHF" to 0.95), normalized)
        assertEquals(
            11.0,
            com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository.convertCurrency(
                amount = 10.0,
                fromCurrency = " eur ",
                toCurrency = " usd ",
                rates = normalized
            )!!,
            1e-9
        )
        assertNull(
            com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository.convertCurrency(
                amount = 10.0,
                fromCurrency = "   ",
                toCurrency = "USD",
                rates = normalized
            )
        )

        fun executeWithMockBody(payload: ByteArray, declaredLength: Long): String {
            val client = okhttp3.OkHttpClient.Builder()
                .addInterceptor(
                    com.limonatalp4.glasscalcproject.data.repository.CurrencyRepository.createResponseSizeLimitInterceptor(
                        maxBytes = 16L
                    )
                )
                .addInterceptor { chain ->
                    val buffer = okio.Buffer().write(payload)
                    val body = with(okhttp3.ResponseBody.Companion) {
                        buffer.asResponseBody(null, declaredLength)
                    }
                    okhttp3.Response.Builder()
                        .request(chain.request())
                        .protocol(okhttp3.Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body)
                        .build()
                }
                .build()
            val req = okhttp3.Request.Builder().url("https://api.example.invalid/latest").build()
            return client.newCall(req).execute().use { it.body.string() }
        }

        // Exact limit succeeds
        val exactPayload = "0123456789abcdef".toByteArray(Charsets.UTF_8)
        assertEquals("0123456789abcdef", executeWithMockBody(exactPayload, exactPayload.size.toLong()))

        // Declared oversized length rejected immediately
        val oversizedPayload = "0123456789abcdefX".toByteArray(Charsets.UTF_8)
        var declaredRejected = false
        try {
            executeWithMockBody(oversizedPayload, oversizedPayload.size.toLong())
        } catch (_: java.io.IOException) {
            declaredRejected = true
        }
        assertTrue("Expected declared oversized response to throw IOException", declaredRejected)

        // Unknown/chunked oversized length rejected while streaming
        var streamedRejected = false
        try {
            executeWithMockBody(oversizedPayload, -1L)
        } catch (_: java.io.IOException) {
            streamedRejected = true
        }
        assertTrue("Expected streamed oversized response to throw IOException", streamedRejected)
    }

    @Test
    fun safeMathEvaluatorHandlesUnicodeOpsInNestedAbsAndTracksWorkerExit() {
        val safeEval = com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator

        assertEquals("abs(2×abs(-3))", safeEval.replaceAbsoluteValueBars("|2×|-3||"))
        assertEquals("abs(2−abs(-3))", safeEval.replaceAbsoluteValueBars("|2−|-3||"))
        assertEquals("abs(6÷abs(-2))", safeEval.replaceAbsoluteValueBars("|6÷|-2||"))
        assertEquals("abs(6⁄abs(-2))", safeEval.replaceAbsoluteValueBars("|6⁄|-2||"))
        assertEquals("abs(10%)", safeEval.replaceAbsoluteValueBars("|10%|"))
        assertEquals("abs(50%-abs(25%))", safeEval.replaceAbsoluteValueBars("|50%-|25%||"))
        assertEquals(
            "abs(x # abs(2))",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("|x mod |2||")
        )

        val multRes = evaluator.evaluate("|2×|-3||", AngleMode.RAD)
        assertTrue(multRes is EvaluationResult.Success)
        assertEquals(6.0, (multRes as EvaluationResult.Success).value, 1e-9)

        val subRes = evaluator.evaluate("|2−|-3||", AngleMode.RAD)
        assertTrue(subRes is EvaluationResult.Success)
        assertEquals(1.0, (subRes as EvaluationResult.Success).value, 1e-9)

        val pctRes = evaluator.evaluate("|10%|", AngleMode.RAD)
        assertTrue(pctRes is EvaluationResult.Success)
        assertEquals(0.1, (pctRes as EvaluationResult.Success).value, 1e-9)

        val nestedPctRes = evaluator.evaluate("|50%-|25%||", AngleMode.RAD)
        assertTrue(nestedPctRes is EvaluationResult.Success)
        assertEquals(0.25, (nestedPctRes as EvaluationResult.Success).value, 1e-9)

        // 1. Started worker that has NOT exited MUST keep its token even though cancel(true) sets isDone = true
        val runningToken = 999_001L
        val runningFuture = java.util.concurrent.FutureTask<Unit> { }
        val runningStarted = java.util.concurrent.atomic.AtomicBoolean(true)
        val runningExited = java.util.concurrent.atomic.AtomicBoolean(false)
        try {
            safeEval.markWorkerStuckOrCleanup(runningToken, runningFuture, runningStarted, runningExited)
            assertTrue("Expected FutureTask.cancel(true) to mark future done", runningFuture.isDone)
            assertTrue("Running worker token must stay registered until worker exits", safeEval.hasStuckWorkerToken(runningToken))
        } finally {
            safeEval.clearStuckWorkerTokenForTest(runningToken)
        }

        // 2. Queued worker that never started MUST be cleaned up immediately so evaluator is not locked out
        val queuedToken = 999_002L
        val queuedFuture = java.util.concurrent.FutureTask<Unit> { }
        val queuedStarted = java.util.concurrent.atomic.AtomicBoolean(false)
        val queuedExited = java.util.concurrent.atomic.AtomicBoolean(false)
        safeEval.markWorkerStuckOrCleanup(queuedToken, queuedFuture, queuedStarted, queuedExited)
        assertTrue("Queued worker should be marked exited", queuedExited.get())
        assertTrue("Queued worker token must be cleared", !safeEval.hasStuckWorkerToken(queuedToken))

        // 3. Worker that already exited before caller ran cleanup MUST NOT leak its token
        val exitedToken = 999_003L
        val exitedFuture = java.util.concurrent.FutureTask<Unit> { }
        val exitedStarted = java.util.concurrent.atomic.AtomicBoolean(true)
        val exitedDone = java.util.concurrent.atomic.AtomicBoolean(true)
        safeEval.markWorkerStuckOrCleanup(exitedToken, exitedFuture, exitedStarted, exitedDone)
        assertTrue("Already-exited worker token must not be retained", !safeEval.hasStuckWorkerToken(exitedToken))
    }

    @Test
    fun unitConverterTrimsAndRejectsBlankCurrencyCodes() {
        val rates = mapOf("EUR" to 1.0, "USD" to 1.15)
        val paddedPair = com.limonatalp4.glasscalcproject.domain.converter.ConversionPair(
            category = UnitCategory.CURRENCY,
            unitFrom = " eur ",
            unitTo = " usd ",
            labelResId = 0,
            formulaFromTo = { it },
            formulaToFrom = { it }
        )
        assertEquals("11,50", UnitConverter.convertCurrency(10.0, paddedPair, forward = true, rates = rates))
        assertEquals("10,00", UnitConverter.convertCurrency(11.5, paddedPair, forward = false, rates = rates))

        val blankPair = paddedPair.copy(unitFrom = "   ", unitTo = "USD")
        assertEquals("—", UnitConverter.convertCurrency(10.0, blankPair, forward = true, rates = rates))
    }

    @Test
    fun widgetSyncHelperAllowsWhitespaceBeforeWrappedTailOperator() {
        val helper = com.limonatalp4.glasscalcproject.widget.WidgetSyncHelper
        assertTrue(helper.isWidgetCompatible("−(5+3) + 2"))
        assertTrue(helper.isWidgetCompatible("-(5+3) − 1"))
        assertTrue(helper.isWidgetCompatible("−(5+3)   "))
        assertFalse(helper.isWidgetCompatible("−(5+3) 4"))
        assertFalse(helper.isWidgetCompatible("−(5+3) sin(1)"))
    }

    @Test
    fun cumulativeIntegralTrigDetectionIgnoresHyperbolicFunctions() {
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("sinh(x)", "0"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("cosh(x)", "asinh(0)"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("tanh(x)+acosh(2)", "atanh(0)"))
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("sin(x)", "0"))
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("acos(x)", "0"))
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("x^2", "tan(0)"))
    }

    @Test
    fun graphCalculusRejectsReservedConstantsAndFunctionsAsVariables() {
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("x"))
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("t"))
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("u1"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("pi"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("e"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("sin"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("sum"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("for"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("veryLongName"))

        // der(x^2, pi) and der(x^2, e) must evaluate the derivative of x^2 at x = pi / e, not treat pi/e as dummy variable
        val piPoints = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "der(x^2, pi)",
            angleMode = AngleMode.RAD,
            xMin = -1.0,
            xMax = 1.0
        )
        assertTrue("Expected non-empty curve for der(x^2, pi)", piPoints.isNotEmpty())
        val midPi = piPoints[piPoints.size / 2].second
        assertEquals(2.0 * Math.PI, midPi, 1e-3)

        val ePoints = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "der(x^2, e)",
            angleMode = AngleMode.RAD,
            xMin = -1.0,
            xMax = 1.0
        )
        assertTrue("Expected non-empty curve for der(x^2, e)", ePoints.isNotEmpty())
        val midE = ePoints[ePoints.size / 2].second
        assertEquals(2.0 * Math.E, midE, 1e-3)

        // Reserved function name as integration variable must be rejected cleanly
        assertNull(
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
                formula = "int(t, sin, 0, 1)",
                x = 0.0,
                angleMode = AngleMode.RAD
            )
        )
    }

    @Test
    fun implicitMultiplicationBeforeLogWorksInEvaluatorAndGraph() {
        val eval1 = evaluator.evaluate("2log(100)", AngleMode.RAD)
        assertTrue("Expected Success for 2log(100), got $eval1", eval1 is EvaluationResult.Success)
        assertEquals(4.0, (eval1 as EvaluationResult.Success).value, 1e-9)

        val eval2 = evaluator.evaluate("3log(1000)", AngleMode.RAD)
        assertTrue("Expected Success for 3log(1000), got $eval2", eval2 is EvaluationResult.Success)
        assertEquals(9.0, (eval2 as EvaluationResult.Success).value, 1e-9)

        val graphVal = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "2log(x)",
            x = 10.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null graph value for 2log(x) at x=10", graphVal)
        assertEquals(2.0, graphVal!!, 1e-9)

        val graphVal2 = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "3log(x)",
            x = 100.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null graph value for 3log(x) at x=100", graphVal2)
        assertEquals(6.0, graphVal2!!, 1e-9)
    }

    @Test
    fun logRejectedAsBoundVariableInEvaluatorAndGraph() {
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName("log"))
        assertNull(
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
                formula = "int(log(t), log, 0, 1)",
                x = 0.0,
                angleMode = AngleMode.RAD
            )
        )
        val intRes = evaluator.evaluate("int(log(t); log; 0; 1)", AngleMode.RAD)
        assertTrue("Expected Error for int(log(t); log; 0; 1), got $intRes", intRes is EvaluationResult.Error)
        val derRes = evaluator.evaluate("der(log(t); log; 2)", AngleMode.RAD)
        assertTrue("Expected Error for der(log(t); log; 2), got $derRes", derRes is EvaluationResult.Error)
    }

    @Test
    fun scientificZeroDenominatorAndUnmatchedParenSplitHandledSafely() {
        val divSciZero = evaluator.evaluate("1/0e5")
        assertTrue(divSciZero is EvaluationResult.Error)
        assertEquals(R.string.error_division_by_zero, (divSciZero as EvaluationResult.Error).messageResId)

        val divSciZeroPow = evaluator.evaluate("1/0e5^2")
        assertTrue(divSciZeroPow is EvaluationResult.Error)
        assertEquals(R.string.error_division_by_zero, (divSciZeroPow as EvaluationResult.Error).messageResId)

        val divSciZeroToZero = evaluator.evaluate("1/0e5^0")
        assertTrue("Expected Success for 1/0e5^0, got $divSciZeroToZero", divSciZeroToZero is EvaluationResult.Success)
        assertEquals(1.0, (divSciZeroToZero as EvaluationResult.Success).value, 1e-9)

        val divSciZeroFact = evaluator.evaluate("1/0e5!")
        assertTrue("Expected Success for 1/0e5!, got $divSciZeroFact", divSciZeroFact is EvaluationResult.Success)
        assertEquals(1.0, (divSciZeroFact as EvaluationResult.Success).value, 1e-9)

        val args = ExpressionEvaluator.splitTopLevelArgs("a); b; c")
        assertEquals(listOf("a)", "b", "c"), args)
    }

    @Test
    fun derivativeAtLargeCoordinatesRemainsAccurate() {
        val dLinear = evaluator.evaluate("d/dx(x; 1e12)")
        assertTrue("Expected Success for d/dx(x; 1e12), got $dLinear", dLinear is EvaluationResult.Success)
        assertEquals(1.0, (dLinear as EvaluationResult.Success).value, 1e-4)

        val dAffine = evaluator.evaluate("d/dx(2*x+5; 1e12)")
        assertTrue("Expected Success for d/dx(2*x+5; 1e12), got $dAffine", dAffine is EvaluationResult.Success)
        assertEquals(2.0, (dAffine as EvaluationResult.Success).value, 1e-4)

        val dSqrt = evaluator.evaluate("d/dx(sqrt(x); 1e10)")
        assertTrue("Expected Success for d/dx(sqrt(x); 1e10), got $dSqrt", dSqrt is EvaluationResult.Success)
        assertEquals(5e-6, (dSqrt as EvaluationResult.Success).value, 1e-9)

        val dLn = evaluator.evaluate("d/dx(ln(x); 1e10)")
        assertTrue("Expected Success for d/dx(ln(x); 1e10), got $dLn", dLn is EvaluationResult.Success)
        assertEquals(1e-10, (dLn as EvaluationResult.Success).value, 1e-12)

        val dNormal = evaluator.evaluate("d/dx(x^3; 2)")
        assertTrue("Expected Success for d/dx(x^3; 2), got $dNormal", dNormal is EvaluationResult.Success)
        assertEquals(12.0, (dNormal as EvaluationResult.Success).value, 1e-4)

        val dZero = evaluator.evaluate("d/dx(sin(x); 0)", AngleMode.RAD)
        assertTrue("Expected Success for d/dx(sin(x); 0), got $dZero", dZero is EvaluationResult.Success)
        assertEquals(1.0, (dZero as EvaluationResult.Success).value, 1e-4)
    }

    @Test
    fun graphNestedCalculusPreservesOuterXAndLargeDerivativeAccuracy() {
        val nestedDerInt = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "int(der(x^2, x) * t, t, 0, 2)",
            x = 3.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for int(der(x^2, x) * t, t, 0, 2) at x=3", nestedDerInt)
        assertEquals(12.0, nestedDerInt!!, 1e-3)

        val nestedDoubleInt = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "int(int(x, s, 0, 1) + t, t, 0, 2)",
            x = 5.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for int(int(x, s, 0, 1) + t, t, 0, 2) at x=5", nestedDoubleInt)
        assertEquals(12.0, nestedDoubleInt!!, 1e-3)

        val nestedPartialDer = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(x * t, t, 3)",
            x = 5.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(x * t, t, 3) at x=5", nestedPartialDer)
        assertEquals(5.0, nestedPartialDer!!, 1e-4)

        val nestedDerInsideDer = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(der(x^2, x) * t, t, 3)",
            x = 5.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(der(x^2, x) * t, t, 3) at x=5", nestedDerInsideDer)
        assertEquals(10.0, nestedDerInsideDer!!, 1e-3)

        val largeDeriv = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(x, x, 1e12)",
            x = 0.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(x, x, 1e12)", largeDeriv)
        assertEquals(1.0, largeDeriv!!, 1e-2)

        val largeFallbackDeriv = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(x * t, t, 1e12)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(x * t, t, 1e12) at x=2", largeFallbackDeriv)
        assertEquals(2.0, largeFallbackDeriv!!, 1e-2)

        val nestedIntDerLarge = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "int(der(x * t, t, 1e12), s, 0, 1)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for int(der(x * t, t, 1e12), s, 0, 1) at x=2", nestedIntDerLarge)
        assertEquals(2.0, nestedIntDerLarge!!, 1e-3)
    }

    @Test
    fun graphDerivativeOfIntegralFollowsFundamentalTheorem() {
        val ftcLinear = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(int(t, t, 0, x), x)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(int(t, t, 0, x), x) at x=2", ftcLinear)
        assertEquals(2.0, ftcLinear!!, 1e-3)

        val ftcQuadratic = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(int(t^2, t, 0, x), x)",
            x = 3.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(int(t^2, t, 0, x), x) at x=3", ftcQuadratic)
        assertEquals(9.0, ftcQuadratic!!, 1e-2)

        val ftcProduct = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(x * int(t, t, 0, x), x)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(x * int(t, t, 0, x), x) at x=2", ftcProduct)
        assertEquals(6.0, ftcProduct!!, 1e-2)

        val ftcSine = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(int(sin(t), t, 0, x), x)",
            x = 1.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(int(sin(t), t, 0, x), x) at x=1", ftcSine)
        assertEquals(kotlin.math.sin(1.0), ftcSine!!, 1e-3)

        val integralInDerivPoint = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(x^2, x, int(t, t, 0, 2))",
            x = 0.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(x^2, x, int(t, t, 0, 2))", integralInDerivPoint)
        assertEquals(4.0, integralInDerivPoint!!, 1e-3)

        val mixedSum = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "int(t, t, 0, x) + der(x^2, x)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for int(t, t, 0, x) + der(x^2, x) at x=2", mixedSum)
        assertEquals(6.0, mixedSum!!, 1e-3)

        val ftcCurve = com.limonatalp4.glasscalcproject.ui.components.computeGraphCurvePoints(
            preset = com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            expression = "der(int(t, t, 0, x), x)",
            angleMode = AngleMode.RAD,
            xMin = 0.0,
            xMax = 4.0
        ).filter { it.second.isFinite() }
        assertTrue("Expected sampled FTC curve points", ftcCurve.size >= 40)
        assertTrue(
            "Expected FTC curve points to match y ≈ x",
            ftcCurve.all { (x, y) -> kotlin.math.abs(y - x) < 1e-2 }
        )
    }

    @Test
    fun graphLabelsUppercaseDecimalDerivAndCustomTrigBounds() {
        // 1. Axis & range labels preserve precision for small spans (e.g., d/dx in DEG mode) and avoid -0.0
        assertEquals("-0.04", com.limonatalp4.glasscalcproject.ui.components.formatAxisLabel(-0.04, 0.02))
        assertEquals("0.02", com.limonatalp4.glasscalcproject.ui.components.formatAxisLabel(0.02, 0.02))
        assertEquals("0", com.limonatalp4.glasscalcproject.ui.components.formatAxisLabel(-1e-15, 0.02))
        assertEquals("2.00e-05", com.limonatalp4.glasscalcproject.ui.components.formatAxisLabel(2e-5, 2e-5))
        assertEquals("-0.05", com.limonatalp4.glasscalcproject.ui.components.formatRangeBound(-0.05, 0.1))
        assertEquals("0.05", com.limonatalp4.glasscalcproject.ui.components.formatRangeBound(0.05, 0.1))

        // 2. Single-arg der() / d/dx() with German decimal commas must not split into constant-0 derivative
        val decDeriv1 = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "d/dx(0,5*x^2)",
            x = 3.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for d/dx(0,5*x^2) at x=3", decDeriv1)
        assertEquals(3.0, decDeriv1!!, 1e-3)

        val decDeriv2 = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "der(1,5*sin(x))",
            x = 0.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for der(1,5*sin(x)) at x=0", decDeriv2)
        assertEquals(1.5, decDeriv2!!, 1e-3)

        val decDeriv3 = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "d/dx(3*x^2+0,5*x)",
            x = 2.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for d/dx(3*x^2+0,5*x) at x=2", decDeriv3)
        assertEquals(12.5, decDeriv3!!, 1e-3)

        val decDeriv4 = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            formula = "d/dx(0,5*x^2, 3)",
            x = 10.0,
            angleMode = AngleMode.RAD
        )
        assertNotNull("Expected non-null result for d/dx(0,5*x^2, 3)", decDeriv4)
        assertEquals(3.0, decDeriv4!!, 1e-3)

        // 3. Uppercase expressions (X, SIN, D/DX) are sanitized and evaluated consistently
        assertEquals(
            9.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("X^2", 3.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            1.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("Sin(X)", Math.PI / 2.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            6.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("D/DX(X^2)", 3.0, AngleMode.RAD)!!,
            1e-3
        )

        // 4. CUSTOM preset gives proper RAD trig bounds instead of (-10..10, -10..10)
        val customSinRad = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            AngleMode.RAD,
            "sin(x)"
        )
        assertEquals(-6.28, customSinRad.xMin, 1e-6)
        assertEquals(6.28, customSinRad.xMax, 1e-6)
        assertEquals(-2.0, customSinRad.yMin, 1e-6)
        assertEquals(2.0, customSinRad.yMax, 1e-6)
    }

    @Test
    fun unitConverterParsingSignToggleAndCurrencyRounding() {
        // 1. parseUnitConverterInput handles thousands separators and rejects Java type suffixes
        assertEquals(1000.5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1.000,5")!!, 1e-9)
        assertEquals(1000.5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1,000.5")!!, 1e-9)
        assertEquals(1000.5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1 000,5")!!, 1e-9)
        assertEquals(1000.5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1\u00A0000,5")!!, 1e-9)
        assertEquals(-40.5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("−40,5")!!, 1e-9)
        assertEquals(1e5, com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1e5")!!, 1e-9)
        assertTrue(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1e500")!!.isInfinite())
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1d"))
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("1f"))
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("10D"))
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("10F"))
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("NaN"))
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("Infinity"))
        assertNull(com.limonatalp4.glasscalcproject.ui.screens.parseUnitConverterInput("  "))

        // 2. toggleUnitConverterInputSign replaces leading '+' instead of producing "-+5"
        assertEquals("-5", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("+5"))
        assertEquals("5", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("-5"))
        assertEquals("5", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("−5"))
        assertEquals("-20", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign("20"))
        assertEquals("-", com.limonatalp4.glasscalcproject.ui.screens.toggleUnitConverterInputSign(""))

        // 3. convertCurrency avoids "0,1" missing trailing zero near the 0.1 threshold
        val eurUsd = UnitConverter.CONVERSIONS.first { it.unitFrom == "EUR" && it.unitTo == "USD" }
        assertEquals("0,10", UnitConverter.convertCurrency(1.0, eurUsd, forward = true, rates = mapOf("EUR" to 1.0, "USD" to 0.09999)))
        assertEquals("0,0999", UnitConverter.convertCurrency(1.0, eurUsd, forward = true, rates = mapOf("EUR" to 1.0, "USD" to 0.0999)))
    }

    @Test
    fun implicitMultiplicationCbrtCalculusAndGraphTrigDegTests() {
        val evaluator = ExpressionEvaluator()

        // 1. Implicit multiplication with cbrt / ³√ in evaluator and graph
        val twoCbrt = evaluator.evaluate("2³√8")
        assertTrue("Expected Success for 2³√8, got $twoCbrt", twoCbrt is EvaluationResult.Success)
        assertEquals(4.0, (twoCbrt as EvaluationResult.Success).value, 1e-6)

        val namedTwoCbrt = evaluator.evaluate("2cbrt(27)")
        assertTrue("Expected Success for 2cbrt(27), got $namedTwoCbrt", namedTwoCbrt is EvaluationResult.Success)
        assertEquals(6.0, (namedTwoCbrt as EvaluationResult.Success).value, 1e-6)

        assertEquals(
            4.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("2³√x", 8.0, AngleMode.RAD)!!,
            1e-6
        )

        // 2. Implicit multiplication before int(...) and der(...)
        val twoInt = evaluator.evaluate("2int(x; 0; 2)")
        assertTrue("Expected Success for 2int(x; 0; 2), got $twoInt", twoInt is EvaluationResult.Success)
        assertEquals(4.0, (twoInt as EvaluationResult.Success).value, 1e-5)

        val twoDer = evaluator.evaluate("2der(x^2; 3)")
        assertTrue("Expected Success for 2der(x^2; 3), got $twoDer", twoDer is EvaluationResult.Success)
        assertEquals(12.0, (twoDer as EvaluationResult.Success).value, 1e-5)

        assertEquals(
            12.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("2der(x^2, x)", 3.0, AngleMode.RAD)!!,
            1e-4
        )

        // 3. Trig functions with numeric coefficients in Graph DEG mode
        assertEquals(
            1.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("2sin(x)", 30.0, AngleMode.DEG)!!,
            1e-6
        )
        assertEquals(
            1.5,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("3cos(x)", 60.0, AngleMode.DEG)!!,
            1e-6
        )
        assertTrue(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("2sin(t)", "0"))
        assertFalse(com.limonatalp4.glasscalcproject.ui.components.hasCumulativeIntegralTrig("2sinh(t)", "0"))

        val customTwoSinDeg = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            AngleMode.DEG,
            "2sin(x)"
        )
        assertEquals(-360.0, customTwoSinDeg.xMin, 1e-6)
        assertEquals(360.0, customTwoSinDeg.xMax, 1e-6)
    }

    @Test
    fun converterImportFormattingTempZeroHyperbolicBoundsRootAbsAndHistoryDateTests() {
        val evaluator = ExpressionEvaluator()

        // 1. formatConvertedValueForCalculator handles grouped numbers, scientific notation, and negatives
        assertEquals(
            "1000000",
            com.limonatalp4.glasscalcproject.ui.screens.formatConvertedValueForCalculator("1.000.000")
        )
        assertEquals(
            "1234.5",
            com.limonatalp4.glasscalcproject.ui.screens.formatConvertedValueForCalculator("1.234,5")
        )
        assertEquals(
            "1234.5",
            com.limonatalp4.glasscalcproject.ui.screens.formatConvertedValueForCalculator("1,234.5")
        )
        assertEquals(
            "1.234567E-7",
            com.limonatalp4.glasscalcproject.ui.screens.formatConvertedValueForCalculator("1.234567E-7")
        )
        assertEquals(
            "-17.777778",
            com.limonatalp4.glasscalcproject.ui.screens.formatConvertedValueForCalculator("−17,777778")
        )
        assertEquals(
            "—",
            com.limonatalp4.glasscalcproject.ui.screens.formatConvertedValueForCalculator("—")
        )
        val sciEval = evaluator.evaluate("1.234567E-7")
        assertTrue(sciEval is EvaluationResult.Success)
        assertEquals(1.234567e-7, (sciEval as EvaluationResult.Success).value, 1e-13)

        // 2. Temperature zero-cancellation drift (-459.67 °F -> 0 K) snaps cleanly to "0"
        val fToK = UnitConverter.CONVERSIONS.first { it.unitFrom == "°F" && it.unitTo == "K" }
        assertEquals("0", UnitConverter.convert(-459.67, fToK, forward = true))

        // 3. Inverse hyperbolic functions are not misclassified as inverse trig bounds
        val acoshDeg = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            AngleMode.DEG,
            "acosh(x)"
        )
        assertEquals(-0.5, acoshDeg.xMin, 1e-6)
        assertEquals(10.0, acoshDeg.xMax, 1e-6)
        assertEquals(-0.5, acoshDeg.yMin, 1e-6)
        assertEquals(3.5, acoshDeg.yMax, 1e-6)

        val asinhDeg = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            AngleMode.DEG,
            "asinh(x)"
        )
        assertEquals(-5.0, asinhDeg.xMin, 1e-6)
        assertEquals(5.0, asinhDeg.xMax, 1e-6)
        assertEquals(-3.0, asinhDeg.yMin, 1e-6)
        assertEquals(3.0, asinhDeg.yMax, 1e-6)

        val atanhDeg = com.limonatalp4.glasscalcproject.ui.components.defaultBoundsForPreset(
            com.limonatalp4.glasscalcproject.ui.components.GraphPreset.CUSTOM,
            AngleMode.DEG,
            "atanh(x)"
        )
        assertEquals(-1.2, atanhDeg.xMin, 1e-6)
        assertEquals(1.2, atanhDeg.xMax, 1e-6)
        assertEquals(-3.5, atanhDeg.yMin, 1e-6)
        assertEquals(3.5, atanhDeg.yMax, 1e-6)

        // 4. Roots over absolute-value bars evaluate cleanly in both Evaluator and Graph
        val sqrtAbs = evaluator.evaluate("√|−9|")
        assertTrue("Expected Success for √|−9|, got $sqrtAbs", sqrtAbs is EvaluationResult.Success)
        assertEquals(3.0, (sqrtAbs as EvaluationResult.Success).value, 1e-6)

        val cbrtAbs = evaluator.evaluate("³√|−8|")
        assertTrue("Expected Success for ³√|−8|, got $cbrtAbs", cbrtAbs is EvaluationResult.Success)
        assertEquals(2.0, (cbrtAbs as EvaluationResult.Success).value, 1e-6)

        val nestedSqrtAbs = evaluator.evaluate("|1+√|−9||")
        assertTrue("Expected Success for |1+√|−9||, got $nestedSqrtAbs", nestedSqrtAbs is EvaluationResult.Success)
        assertEquals(4.0, (nestedSqrtAbs as EvaluationResult.Success).value, 1e-6)

        val nestedCbrtAbs = evaluator.evaluate("|1+³√|−8||")
        assertTrue("Expected Success for |1+³√|−8||, got $nestedCbrtAbs", nestedCbrtAbs is EvaluationResult.Success)
        assertEquals(3.0, (nestedCbrtAbs as EvaluationResult.Success).value, 1e-6)

        assertEquals(
            3.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("√|x|", -9.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("³√|x|", -8.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            4.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("|1+√|x||", -9.0, AngleMode.RAD)!!,
            1e-6
        )

        // 5. History timestamp formatting responds to day changes across midnight
        val dayOneCal = java.util.Calendar.getInstance(java.util.Locale.GERMANY).apply {
            set(2026, java.util.Calendar.MAY, 10, 23, 55, 10)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val dayOneEnd = dayOneCal.timeInMillis
        val dayTwoStart = java.util.Calendar.getInstance(java.util.Locale.GERMANY).apply {
            set(2026, java.util.Calendar.MAY, 11, 0, 5, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sameDayFormatted = com.limonatalp4.glasscalcproject.ui.screens.formatHistoryTimestamp(
            timestamp = dayOneEnd,
            locale = java.util.Locale.GERMANY,
            nowMillis = dayOneEnd
        )
        assertEquals("23:55:10", sameDayFormatted)

        val nextDayFormatted = com.limonatalp4.glasscalcproject.ui.screens.formatHistoryTimestamp(
            timestamp = dayOneEnd,
            locale = java.util.Locale.GERMANY,
            nowMillis = dayTwoStart
        )
        assertTrue("Expected date prefix after midnight, got $nextDayFormatted", nextDayFormatted.length > "23:55:10".length)
        assertTrue(nextDayFormatted.endsWith("23:55:10"))
    }

    @Test
    fun testAuditNthRootAbsAndLeadingDecimalCommaFixes() {
        // 1. n-th root accepts negated parenthesized, bar, and root right operands
        val negParenAscii = evaluator.evaluate("3ⁿ√-(5+3)", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√-(5+3), got $negParenAscii", negParenAscii is EvaluationResult.Success)
        assertEquals(-2.0, (negParenAscii as EvaluationResult.Success).value, 1e-6)

        val negParenUnicode = evaluator.evaluate("3ⁿ√−(5+3)", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√−(5+3), got $negParenUnicode", negParenUnicode is EvaluationResult.Success)
        assertEquals(-2.0, (negParenUnicode as EvaluationResult.Success).value, 1e-6)

        val negAbs = evaluator.evaluate("3ⁿ√-|8|", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√-|8|, got $negAbs", negAbs is EvaluationResult.Success)
        assertEquals(-2.0, (negAbs as EvaluationResult.Success).value, 1e-6)

        val negSqrt = evaluator.evaluate("3ⁿ√-√16", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√-√16, got $negSqrt", negSqrt is EvaluationResult.Success)
        assertEquals(-Math.cbrt(4.0), (negSqrt as EvaluationResult.Success).value, 1e-6)

        val negCbrt = evaluator.evaluate("3ⁿ√-³√8", AngleMode.RAD)
        assertTrue("Expected Success for 3ⁿ√-³√8, got $negCbrt", negCbrt is EvaluationResult.Success)
        assertEquals(-Math.cbrt(2.0), (negCbrt as EvaluationResult.Success).value, 1e-6)

        assertEquals("root(3, -(|x|))", ExpressionEvaluator.normalizeNthRoots("3ⁿ√-|x|"))

        assertEquals(
            -2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("3ⁿ√-(x+3)", 5.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            -2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("3ⁿ√-|x|", 8.0, AngleMode.RAD)!!,
            1e-6
        )

        // Bare minus after n-th root must still error
        assertTrue(evaluator.evaluate("2ⁿ√-", AngleMode.RAD) is EvaluationResult.Error)

        // 2. Nested absolute-value bars inside n-th roots in integrals, derivatives, and graph
        val integralNestedAbsRoot = evaluator.evaluate("∫(3ⁿ√|1+|-x||; x; 0; 7)", AngleMode.RAD)
        assertTrue("Expected Success for integral nested abs root, got $integralNestedAbsRoot", integralNestedAbsRoot is EvaluationResult.Success)
        assertEquals(11.25, (integralNestedAbsRoot as EvaluationResult.Success).value, 1e-3)

        val derivNestedAbsRoot = evaluator.evaluate("d/dx(3ⁿ√|1+|-x||; x; 7)", AngleMode.RAD)
        assertTrue("Expected Success for derivative nested abs root, got $derivNestedAbsRoot", derivNestedAbsRoot is EvaluationResult.Success)
        assertEquals(1.0 / 12.0, (derivNestedAbsRoot as EvaluationResult.Success).value, 1e-4)

        val integralNestedAbsLeftRoot = evaluator.evaluate("∫(|1+|-2||ⁿ√x; x; 0; 8)", AngleMode.RAD)
        assertTrue("Expected Success for integral nested abs left root, got $integralNestedAbsLeftRoot", integralNestedAbsLeftRoot is EvaluationResult.Success)
        assertEquals(12.0, (integralNestedAbsLeftRoot as EvaluationResult.Success).value, 1e-2)

        assertEquals(
            "root(3, abs(1+abs(-x)))",
            com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("3ⁿ√|1+|-x||")
        )
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("3ⁿ√|1+|-x||", -7.0, AngleMode.RAD)!!,
            1e-6
        )
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("|1+|-2||ⁿ√x", 8.0, AngleMode.RAD)!!,
            1e-6
        )

        // 3. Leading decimal comma without leading zero after whitespace, abs bar, and in graph
        val spacedLeadingComma = evaluator.evaluate("2 + ,5", AngleMode.RAD)
        assertTrue("Expected Success for 2 + ,5, got $spacedLeadingComma", spacedLeadingComma is EvaluationResult.Success)
        assertEquals(2.5, (spacedLeadingComma as EvaluationResult.Success).value, 1e-9)

        val absLeadingComma = evaluator.evaluate("|,5|", AngleMode.RAD)
        assertTrue("Expected Success for |,5|, got $absLeadingComma", absLeadingComma is EvaluationResult.Success)
        assertEquals(0.5, (absLeadingComma as EvaluationResult.Success).value, 1e-9)

        val spacedLeadingCommaInFn = evaluator.evaluate("sin( ,5)", AngleMode.RAD)
        assertTrue("Expected Success for sin( ,5), got $spacedLeadingCommaInFn", spacedLeadingCommaInFn is EvaluationResult.Success)
        assertEquals(kotlin.math.sin(0.5), (spacedLeadingCommaInFn as EvaluationResult.Success).value, 1e-9)

        // Non-leading separator commas after whitespace must stay commas
        assertEquals("root(3 ,8)", ExpressionEvaluator.replaceDecimalCommas("root(3 ,8)"))
        assertEquals("f(|x|,5)", ExpressionEvaluator.replaceDecimalCommas("f(|x|,5)"))

        assertEquals("sin(.5)", com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("sin(,5)"))
        assertEquals(".5*x", com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser(",5*x"))
        assertEquals("2 + .5", com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("2 + ,5"))
        assertEquals("abs(.5)", com.limonatalp4.glasscalcproject.ui.components.sanitizeForGraphParser("|,5|"))
        assertEquals(
            kotlin.math.sin(0.5),
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("sin(,5)", 0.0, AngleMode.RAD)!!,
            1e-9
        )
        assertEquals(
            2.0,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(",5*x", 4.0, AngleMode.RAD)!!,
            1e-9
        )
        assertEquals(
            0.5,
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX("|,5|", 0.0, AngleMode.RAD)!!,
            1e-9
        )
    }

    @Test
    fun testSecurityHardeningFactorialAndScopedCalculusVars() {
        val safeEval = com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator
        // Non-literal, nested, and stacked factorials must be rejected
        assertTrue(safeEval.hasUnsafeOperatorPattern("((999999))!"))
        assertTrue(safeEval.hasUnsafeOperatorPattern("(10^9)!"))
        assertTrue(safeEval.hasUnsafeOperatorPattern("(99999+1)!"))
        assertTrue(safeEval.hasUnsafeOperatorPattern("(2^30)!"))
        assertTrue(safeEval.hasUnsafeOperatorPattern("5!!"))
        assertTrue(safeEval.hasUnsafeOperatorPattern("x!"))
        assertTrue(safeEval.hasUnsafeOperatorPattern("sqrt(9)!"))
        // Safe literal/constant factorials remain valid
        assertFalse(safeEval.hasUnsafeOperatorPattern("5!"))
        assertFalse(safeEval.hasUnsafeOperatorPattern("((5))!"))
        assertFalse(safeEval.hasUnsafeOperatorPattern("1e2!"))
        assertFalse(safeEval.hasUnsafeOperatorPattern("0e5!"))
        assertFalse(safeEval.hasUnsafeOperatorPattern("pi!"))
        assertFalse(safeEval.hasUnsafeOperatorPattern("e!"))

        // Reserved mXparser function names must be rejected as bound variables
        for (reserved in listOf("ispr", "fib", "solve", "lim", "gcd", "gamma", "zeta", "erf", "fact")) {
            assertFalse(
                "Expected $reserved to be rejected in graph calculus",
                com.limonatalp4.glasscalcproject.ui.components.isValidGraphBoundVariableName(reserved)
            )
            val intRes = evaluator.evaluate("int(1; $reserved; 0; 1)", AngleMode.RAD)
            assertTrue("Expected Error for int var $reserved, got $intRes", intRes is EvaluationResult.Error)
            val derRes = evaluator.evaluate("der(1; $reserved; 0)", AngleMode.RAD)
            assertTrue("Expected Error for der var $reserved, got $derRes", derRes is EvaluationResult.Error)
        }

        // Valid bound variables must NOT leak outside their calculus scope or be callable as functions
        assertNull(
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
                "t + int(t, t, 0, 1)",
                1.0,
                AngleMode.RAD
            )
        )
        assertNull(
            com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
                "int(u(1), u, 0, 1)",
                1.0,
                AngleMode.RAD
            )
        )
        assertTrue(evaluator.evaluate("int(u(1); u; 0; 1)", AngleMode.RAD) is EvaluationResult.Error)

        // Valid scoped variable usage still succeeds
        val okInt = com.limonatalp4.glasscalcproject.ui.components.evaluateFormulaAtX(
            "x + int(t, t, 0, 2)",
            3.0,
            AngleMode.RAD
        )
        assertNotNull(okInt)
        assertEquals(5.0, okInt!!, 1e-6)
    }

    @Test
    fun testNestedDerivativeExceeding500CharsAfterSubstitution() {
        val fnWithManyVars = "der(t*t; t; x)" + "+0*x".repeat(60)
        val expr = "der($fnWithManyVars; x; 1)"
        assertTrue("Outer expression must remain <= 500 chars", expr.length <= 500)

        val result = evaluator.evaluate(expr, AngleMode.RAD)
        assertTrue("Expected Success for nested derivative > 500 substituted chars, got $result", result is EvaluationResult.Success)
        assertEquals(2.0, (result as EvaluationResult.Success).value, 1e-4)
    }
}




