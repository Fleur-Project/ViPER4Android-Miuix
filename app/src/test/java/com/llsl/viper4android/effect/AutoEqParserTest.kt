package com.llsl.viper4android.effect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoEqParserTest {
    @Test
    fun parsesAndResamplesGraphicEqAcrossAllSupportedBandCounts() {
        val raw =
            "GraphicEQ: 20 -2.0; 100 0.0; 500 2.0; 1000 4.0; 4000 0.0; 16000 -4.0"

        listOf(10, 15, 25, 31).forEach { count ->
            val result = AutoEqParser.parseGraphicEq(raw, count).getOrThrow()
            assertEquals(count, result.size)
            assertTrue(result.all { it in -12.0..12.0 })
        }

        val tenBand = AutoEqParser.parseGraphicEq(raw, 10).getOrThrow()
        assertEquals(4.0, tenBand[5], 0.1) // 1kHz exact match
        assertEquals(0.0, tenBand[7], 0.1) // 4kHz exact match
        assertEquals(-4.0, tenBand[9], 0.1) // 16kHz exact match
    }

    @Test
    fun clampsOutOfRangeAndRejectsInvalidInput() {
        val outOfRange = "GraphicEQ: 20 -20.0; 20000 18.5"
        val resampled = AutoEqParser.parseGraphicEq(outOfRange, 10).getOrThrow()
        assertTrue(resampled.all { it in -12.0..12.0 })

        assertTrue(AutoEqParser.parseGraphicEq("not valid data", 10).isFailure)
        assertTrue(AutoEqParser.parseGraphicEq("GraphicEQ: -5 2.0; 0 NaN", 10).isFailure)
    }

    @Test
    fun blendKeepsCurrentAtZeroAndUsesMidpointAtFifty() {
        val current = listOf(-2.0, 4.0, -12.0)
        val imported = listOf(4.0, -2.0, 12.0)

        assertEquals(current, AutoEqParser.blendBands(current, imported, 0))
        assertEquals(listOf(1.0, 1.0, 0.0), AutoEqParser.blendBands(current, imported, 50))
        assertEquals(imported, AutoEqParser.blendBands(current, imported, 100))
    }

    @Test
    fun blendAtFullStrengthMatchesResampledParserAcrossBandCounts() {
        val raw =
            "GraphicEQ: 20 -2.0; 100 0.0; 500 2.0; 1000 4.0; 4000 0.0; 16000 -4.0"
        listOf(10, 15, 25, 31).forEach { count ->
            val current = List(count) { index -> ((index % 5) - 2) * 0.5 }
            val parsed = AutoEqParser.parseGraphicEq(raw, count).getOrThrow()

            assertEquals(current, AutoEqParser.blendBands(current, parsed, 0))
            assertEquals(parsed, AutoEqParser.blendBands(current, parsed, 100))
            val half = AutoEqParser.blendBands(current, parsed, 50)
            assertEquals(count, half.size)
            assertTrue(half.all { it in -12.0..12.0 })
            half.forEachIndexed { index, value ->
                val midpoint = (current[index] + (parsed[index] - current[index]) * 0.5).coerceIn(-12.0, 12.0)
                assertEquals(Math.round(midpoint * 10.0) / 10.0, value, 1e-9)
            }
        }
    }

    @Test
    fun parserIgnoresUtf8BomBeforeGraphicEqLine() {
        val raw = "\uFEFFGraphicEQ: 100 -2.0; 1000 4.0; 10000 -4.0"

        assertEquals(
            AutoEqParser.parseGraphicEq(raw.removePrefix("\uFEFF"), 10).getOrThrow(),
            AutoEqParser.parseGraphicEq(raw, 10).getOrThrow(),
        )
    }

    @Test
    fun formattedGraphicEqRoundTripsAcrossBandCounts() {
        val raw =
            "GraphicEQ: 20 -2.0; 100 0.0; 500 2.0; 1000 4.0; 4000 0.0; 16000 -4.0"
        listOf(10, 15, 25, 31).forEach { count ->
            val bands = AutoEqParser.parseGraphicEq(raw, count).getOrThrow()
            val exported = AutoEqParser.formatGraphicEq(bands, count)

            assertTrue(exported.startsWith("GraphicEQ:"))
            assertEquals(bands, AutoEqParser.parseGraphicEq(exported, count).getOrThrow())
        }
    }

    @Test
    fun curveToolsNormalizeInvertTiltShiftAndSmooth() {
        val bands = listOf(4.0, 2.0, 0.0, -2.0)

        assertEquals(listOf(0.0, -2.0, -4.0, -6.0), AutoEqParser.normalizeHeadroom(bands))
        assertEquals(listOf(-4.0, -2.0, 0.0, 2.0), AutoEqParser.invertBands(bands))
        assertEquals(listOf(5.0, 3.0, 1.0, -1.0), AutoEqParser.shiftBands(bands, 1.0))

        val tilted = AutoEqParser.tiltBands(List(3) { 0.0 }, 2.0)
        assertEquals(listOf(-2.0, 0.0, 2.0), tilted)

        val spiky = listOf(0.0, 8.0, 0.0)
        assertEquals(listOf(0.0, 4.0, 0.0), AutoEqParser.smoothBands(spiky))
    }
}
