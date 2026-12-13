package com.llsl.viper4android.ui.components

import androidx.compose.ui.unit.dp
import com.llsl.viper4android.ui.screens.main.sections.dbToScale
import com.llsl.viper4android.ui.screens.main.sections.scaleToDb
import com.llsl.viper4android.ui.screens.main.sections.snapStep5
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiHelpersTest {
    @Test
    fun wideScreenWindowThresholdsBehaveAsExpected() {
        assertFalse(isWideScreenWindow(0.dp, 800.dp))
        assertFalse(isWideScreenWindow(800.dp, 0.dp))
        assertFalse(isWideScreenWindow(411.dp, 915.dp))
        assertFalse(isWideScreenWindow(600.dp, 750.dp))
        assertTrue(isWideScreenWindow(640.dp, 700.dp))
        assertTrue(isWideScreenWindow(840.dp, 1100.dp))
    }

    @Test
    fun numericParsingAndSteppingClampAndFormatCleanly() {
        assertEquals(2.5, parseDecimalInput(" 2,5 ") ?: Double.NaN, 1e-6)
        assertEquals(-12.0, parseDecimalInput("-12.0") ?: Double.NaN, 1e-6)
        assertNull(parseDecimalInput("abc"))
        assertNull(parseDecimalInput("NaN"))
        assertNull(parseDecimalInput("Infinity"))

        assertEquals("0.1", stepSliderValue(0.0, 0.1, -12.0..12.0, decimals = 1))
        assertEquals("12.0", stepSliderValue(11.95, 0.1, -12.0..12.0, decimals = 1))
        assertEquals("-12.0", stepSliderValue(-11.98, -0.1, -12.0..12.0, decimals = 1))
        assertEquals("50", stepSliderValue(49.0, 1.0, 0.0..100.0, decimals = 0))
    }

    @Test
    fun eqPlotBoundsAndHitTestingMapCoordinatesAccurately() {
        val bounds =
            computeEqPlotBounds(
                totalWidth = 500f,
                totalHeight = 300f,
                paddingLeft = 50f,
                paddingRight = 20f,
                paddingTop = 30f,
                paddingBottom = 30f,
                bandCount = 10,
            )

        assertEquals(0, eqBandIndexAtX(0f, bounds, bandCount = 10))
        assertEquals(0, eqBandIndexAtX(bounds.left, bounds, bandCount = 10))
        assertEquals(9, eqBandIndexAtX(bounds.right, bounds, bandCount = 10))
        assertEquals(9, eqBandIndexAtX(999f, bounds, bandCount = 10))

        assertEquals(12f, eqDbAtY(bounds.top, bounds), 0.05f)
        assertEquals(0f, eqDbAtY((bounds.top + bounds.bottom) / 2f, bounds), 0.05f)
        assertEquals(-12f, eqDbAtY(bounds.bottom, bounds), 0.05f)
    }

    @Test
    fun effectMathHelpersRoundTripAndSnapCleanly() {
        assertEquals(15, snapStep5(13f, 0, 100))
        assertEquals(0, snapStep5(-10f, 0, 100))
        assertEquals(100, snapStep5(120f, 0, 100))

        val scale = dbToScale(6.0)
        assertEquals(6.0, scaleToDb(scale), 1e-4)
    }
}
