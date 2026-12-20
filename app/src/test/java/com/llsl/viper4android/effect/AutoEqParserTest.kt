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
