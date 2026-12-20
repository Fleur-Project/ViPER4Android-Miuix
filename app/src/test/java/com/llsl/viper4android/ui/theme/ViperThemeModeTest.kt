package com.llsl.viper4android.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

class ViperThemeModeTest {
    @Test
    fun fromKeyResolvesDefinedAndLegacyModes() {
        assertEquals(ViperThemeMode.System, ViperThemeMode.fromKey("system"))
        assertEquals(ViperThemeMode.Light, ViperThemeMode.fromKey("light"))
        assertEquals(ViperThemeMode.Dark, ViperThemeMode.fromKey("dark"))
        assertEquals(ViperThemeMode.System, ViperThemeMode.fromKey("monet_system"))
        assertEquals(ViperThemeMode.Light, ViperThemeMode.fromKey("monet_light"))
        assertEquals(ViperThemeMode.Dark, ViperThemeMode.fromKey("monet_dark"))
    }

    @Test
    fun fromKeyFallsBackToSystemWhenUnknown() {
        assertEquals(ViperThemeMode.System, ViperThemeMode.fromKey(""))
        assertEquals(ViperThemeMode.System, ViperThemeMode.fromKey("unknown_mode"))
    }

    @Test
    fun isLegacyMonetKeyIdentifiesOnlyLegacyMonetKeys() {
        assertTrue(ViperThemeMode.isLegacyMonetKey("monet_system"))
        assertTrue(ViperThemeMode.isLegacyMonetKey("monet_light"))
        assertTrue(ViperThemeMode.isLegacyMonetKey("monet_dark"))
        assertFalse(ViperThemeMode.isLegacyMonetKey("system"))
        assertFalse(ViperThemeMode.isLegacyMonetKey("light"))
        assertFalse(ViperThemeMode.isLegacyMonetKey("dark"))
        assertFalse(ViperThemeMode.isLegacyMonetKey(""))
        assertFalse(ViperThemeMode.isLegacyMonetKey("unknown_mode"))
    }

    @Test
    fun toColorSchemeModeMapsPolarityAndDynamicColorToMiuixModes() {
        assertEquals(ColorSchemeMode.System, ViperThemeMode.System.toColorSchemeMode(dynamicColor = false))
        assertEquals(ColorSchemeMode.Light, ViperThemeMode.Light.toColorSchemeMode(dynamicColor = false))
        assertEquals(ColorSchemeMode.Dark, ViperThemeMode.Dark.toColorSchemeMode(dynamicColor = false))
        assertEquals(ColorSchemeMode.MonetSystem, ViperThemeMode.System.toColorSchemeMode(dynamicColor = true))
        assertEquals(ColorSchemeMode.MonetLight, ViperThemeMode.Light.toColorSchemeMode(dynamicColor = true))
        assertEquals(ColorSchemeMode.MonetDark, ViperThemeMode.Dark.toColorSchemeMode(dynamicColor = true))
    }
}
