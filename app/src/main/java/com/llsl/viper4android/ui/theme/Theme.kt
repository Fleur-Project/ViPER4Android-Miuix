package com.llsl.viper4android.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

enum class ViperThemeMode(
    val key: String,
    val colorSchemeMode: ColorSchemeMode,
    @StringRes val labelRes: Int,
) {
    MonetSystem("monet_system", ColorSchemeMode.MonetSystem, R.string.theme_mode_monet_system),
    MonetLight("monet_light", ColorSchemeMode.MonetLight, R.string.theme_mode_monet_light),
    MonetDark("monet_dark", ColorSchemeMode.MonetDark, R.string.theme_mode_monet_dark),
    System("system", ColorSchemeMode.System, R.string.theme_mode_system),
    Light("light", ColorSchemeMode.Light, R.string.theme_mode_light),
    Dark("dark", ColorSchemeMode.Dark, R.string.theme_mode_dark),
    ;

    companion object {
        fun fromKey(key: String): ViperThemeMode = entries.firstOrNull { it.key == key } ?: MonetSystem
    }
}

val LocalViperSemanticColors = staticCompositionLocalOf { LightViperSemanticColors }

object ViperThemeTokens {
    val semanticColors: ViperSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalViperSemanticColors.current
}

@Composable
fun ViperTheme(
    themeMode: ViperThemeMode = ViperThemeMode.MonetSystem,
    blurEnabled: Boolean = true,
    onResolvedDarkThemeChanged: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val mode = themeMode.colorSchemeMode
    val controller = remember(mode) { ThemeController(mode) }

    MiuixTheme(controller = controller) {
        val isDarkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
        val semanticColors = if (isDarkSurface) DarkViperSemanticColors else LightViperSemanticColors

        LaunchedEffect(isDarkSurface, onResolvedDarkThemeChanged) {
            onResolvedDarkThemeChanged?.invoke(isDarkSurface)
        }

        CompositionLocalProvider(
            LocalViperSemanticColors provides semanticColors,
            LocalViperBlurEnabled provides blurEnabled,
            content = content,
        )
    }
}
