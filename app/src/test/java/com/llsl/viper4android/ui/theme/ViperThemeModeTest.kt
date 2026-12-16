package com.llsl.viper4android.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

class ViperThemeModeTest {
    @Test
    fun fromKeyResolvesAllDefinedModes() {
        assertEquals(ViperThemeMode.MonetSystem, ViperThemeMode.fromKey("monet_system"))
        assertEquals(ViperThemeMode.MonetLight, ViperThemeMode.fromKey("monet_light"))
        assertEquals(ViperThemeMode.MonetDark, ViperThemeMode.fromKey("monet_dark"))
        assertEquals(ViperThemeMode.System, ViperThemeMode.fromKey("system"))
        assertEquals(ViperThemeMode.Light, ViperThemeMode.fromKey("light"))
        assertEquals(ViperThemeMode.Dark, ViperThemeMode.fromKey("dark"))
    }

    @Test
    fun fromKeyFallsBackToMonetSystemWhenUnknown() {
        assertEquals(ViperThemeMode.MonetSystem, ViperThemeMode.fromKey(""))
        assertEquals(ViperThemeMode.MonetSystem, ViperThemeMode.fromKey("unknown_mode"))
    }

    @Test
    fun colorSchemeModesMapToExpectedMiuixModes() {
        assertEquals(ColorSchemeMode.MonetSystem, ViperThemeMode.MonetSystem.colorSchemeMode)
        assertEquals(ColorSchemeMode.MonetLight, ViperThemeMode.MonetLight.colorSchemeMode)
        assertEquals(ColorSchemeMode.MonetDark, ViperThemeMode.MonetDark.colorSchemeMode)
        assertEquals(ColorSchemeMode.System, ViperThemeMode.System.colorSchemeMode)
        assertEquals(ColorSchemeMode.Light, ViperThemeMode.Light.colorSchemeMode)
        assertEquals(ColorSchemeMode.Dark, ViperThemeMode.Dark.colorSchemeMode)
    }

    @Test
    fun glassStyleFromKeyResolvesAllDefinedStylesAndFallsBackToMiuix() {
        assertEquals(ViperGlassStyle.Miuix, ViperGlassStyle.fromKey("miuix"))
        assertEquals(ViperGlassStyle.LiquidGlass, ViperGlassStyle.fromKey("liquid_glass"))
        assertEquals(ViperGlassStyle.Miuix, ViperGlassStyle.fromKey(""))
        assertEquals(ViperGlassStyle.Miuix, ViperGlassStyle.fromKey("unknown_style"))
    }
}
