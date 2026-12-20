package com.llsl.viper4android.ui.theme

import android.os.Build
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
    @StringRes val labelRes: Int,
) {
    System("system", R.string.theme_mode_system),
    Light("light", R.string.theme_mode_light),
    Dark("dark", R.string.theme_mode_dark),
    ;

    fun toColorSchemeMode(dynamicColor: Boolean): ColorSchemeMode =
        when (this) {
            System -> if (dynamicColor) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
            Light -> if (dynamicColor) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
            Dark -> if (dynamicColor) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
        }

    companion object {
        private const val LEGACY_MONET_SYSTEM = "monet_system"
        private const val LEGACY_MONET_LIGHT = "monet_light"
        private const val LEGACY_MONET_DARK = "monet_dark"

        fun fromKey(key: String): ViperThemeMode =
            when (key) {
                LEGACY_MONET_SYSTEM, System.key -> System
                LEGACY_MONET_LIGHT, Light.key -> Light
                LEGACY_MONET_DARK, Dark.key -> Dark
                else -> System
            }

        fun isLegacyMonetKey(key: String): Boolean = key == LEGACY_MONET_SYSTEM || key == LEGACY_MONET_LIGHT || key == LEGACY_MONET_DARK
    }
}

fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

val LocalViperSemanticColors = staticCompositionLocalOf { LightViperSemanticColors }

object ViperThemeTokens {
    val semanticColors: ViperSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalViperSemanticColors.current
}

@Composable
fun ViperTheme(
    themeMode: ViperThemeMode = ViperThemeMode.System,
    dynamicColorEnabled: Boolean = false,
    blurEnabled: Boolean = true,
    onResolvedDarkThemeChanged: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val mode = themeMode.toColorSchemeMode(dynamicColorEnabled && isDynamicColorSupported())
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
