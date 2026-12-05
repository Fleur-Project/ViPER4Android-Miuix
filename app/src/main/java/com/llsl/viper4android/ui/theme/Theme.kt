package com.llsl.viper4android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

val LocalViperSemanticColors = staticCompositionLocalOf { LightViperSemanticColors }

object ViperThemeTokens {
    val semanticColors: ViperSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalViperSemanticColors.current
}

/**
 * @param darkTheme Resolves the dark palette. Defaults to the system setting.
 * @param dynamicColor Derives colors from the wallpaper instead of the static Miuix palettes.
 */
@Composable
fun ViperTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val mode =
        when {
            dynamicColor && darkTheme -> ColorSchemeMode.MonetDark
            dynamicColor -> ColorSchemeMode.MonetLight
            darkTheme -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.Light
        }
    val controller = remember(mode) { ThemeController(mode) }

    MiuixTheme(controller = controller) {
        val isDarkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
        val semanticColors = if (isDarkSurface) DarkViperSemanticColors else LightViperSemanticColors

        CompositionLocalProvider(
            LocalViperSemanticColors provides semanticColors,
            content = content,
        )
    }
}
