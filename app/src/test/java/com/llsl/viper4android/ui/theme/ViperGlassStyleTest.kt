package com.llsl.viper4android.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViperGlassStyleTest {
    @Test
    fun fromKeyResolvesAllDefinedStyles() {
        assertEquals(ViperGlassStyle.Off, ViperGlassStyle.fromKey("off"))
        assertEquals(ViperGlassStyle.Standard, ViperGlassStyle.fromKey("standard"))
        assertEquals(ViperGlassStyle.Liquid, ViperGlassStyle.fromKey("liquid"))
    }

    @Test
    fun fromKeyFallsBackToStandardWhenUnknown() {
        assertEquals(ViperGlassStyle.Standard, ViperGlassStyle.fromKey(""))
        assertEquals(ViperGlassStyle.Standard, ViperGlassStyle.fromKey("unknown_style"))
    }

    @Test
    fun fromLegacyBlurEnabledMapsToExpectedStyle() {
        assertEquals(ViperGlassStyle.Standard, ViperGlassStyle.fromLegacyBlurEnabled(true))
        assertEquals(ViperGlassStyle.Off, ViperGlassStyle.fromLegacyBlurEnabled(false))
    }

    @Test
    fun capabilityFlagsMatchEachStyle() {
        assertFalse(ViperGlassStyle.Off.blurEnabled)
        assertFalse(ViperGlassStyle.Off.isLiquid)

        assertTrue(ViperGlassStyle.Standard.blurEnabled)
        assertFalse(ViperGlassStyle.Standard.isLiquid)

        assertTrue(ViperGlassStyle.Liquid.blurEnabled)
        assertTrue(ViperGlassStyle.Liquid.isLiquid)
    }
}
