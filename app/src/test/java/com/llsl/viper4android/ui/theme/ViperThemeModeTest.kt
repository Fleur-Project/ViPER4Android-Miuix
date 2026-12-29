package com.llsl.viper4android.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.darkColorScheme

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

    @Test
    fun toPitchBlackColorsOverridesBackgroundsAndPreservesAccents() {
        val base =
            darkColorScheme(
                surface = Color(0xFF121316),
                background = Color(0xFF181A1F),
                surfaceVariant = Color(0xFF1C1E22),
                surfaceContainer = Color(0xFF242424),
                primary = Color(0xFF3482FF),
                error = Color(0xFFF12522),
            )
        val amoled = base.toPitchBlackColors()

        assertEquals(Color.Black, amoled.surface)
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surfaceVariant)
        assertEquals(Color(0xFF0E0E0E), amoled.surfaceContainer)
        assertEquals(base.primary, amoled.primary)
        assertEquals(base.error, amoled.error)
    }
}
