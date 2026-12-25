package com.llsl.viper4android.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

class ViperAppearanceTest {
    @Test
    fun normalizeDensityScale_clampsAndHandlesNonFinite() {
        assertEquals(0.8f, normalizeDensityScale(0.5f), 0.0001f)
        assertEquals(1.1f, normalizeDensityScale(1.8f), 0.0001f)
        assertEquals(0.95f, normalizeDensityScale(0.95f), 0.0001f)
        assertEquals(DEFAULT_DENSITY_SCALE, normalizeDensityScale(Float.NaN), 0.0001f)
        assertEquals(DEFAULT_DENSITY_SCALE, normalizeDensityScale(Float.POSITIVE_INFINITY), 0.0001f)
    }

    @Test
    fun keyColors_resolvesKnownAndFallsBackToDefault() {
        assertNull(ViperKeyColors.resolveColor(""))
        assertNull(ViperKeyColors.resolveColor(null))
        assertNull(ViperKeyColors.resolveColor("unknown"))
        assertNotNull(ViperKeyColors.resolveColor("blue"))
        assertEquals("teal", ViperKeyColors.fromKey("teal").key)
    }

    @Test
    fun paletteStyleAndColorSpec_parseSafelyAndEnforceSupportRules() {
        assertEquals(ThemePaletteStyle.Vibrant, parsePaletteStyle("Vibrant"))
        assertEquals(ThemePaletteStyle.TonalSpot, parsePaletteStyle("nonexistent"))
        assertEquals(ThemeColorSpec.Spec2025, parseColorSpec("Spec2025"))
        assertEquals(ThemeColorSpec.Spec2021, parseColorSpec(null))

        assertTrue(isColorSpec2025Supported(ThemePaletteStyle.TonalSpot))
        assertTrue(isColorSpec2025Supported(ThemePaletteStyle.Expressive))
        assertFalse(isColorSpec2025Supported(ThemePaletteStyle.Rainbow))
        assertFalse(isColorSpec2025Supported(ThemePaletteStyle.Cmf))

        assertEquals("Spec2026", resolveEffectiveColorSpecLabel(ThemePaletteStyle.Cmf, ThemeColorSpec.Spec2025))
        assertEquals("Spec2021", resolveEffectiveColorSpecLabel(ThemePaletteStyle.Monochrome, ThemeColorSpec.Spec2025))
        assertEquals("Spec2025", resolveEffectiveColorSpecLabel(ThemePaletteStyle.Vibrant, ThemeColorSpec.Spec2025))
    }
}
