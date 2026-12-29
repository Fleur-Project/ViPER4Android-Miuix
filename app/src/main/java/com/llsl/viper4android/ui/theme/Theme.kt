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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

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
    pitchBlackEnabled: Boolean = false,
    blurEnabled: Boolean = true,
    keyColorKey: String = ViperKeyColors.KEY_DEFAULT,
    paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TonalSpot,
    colorSpec: ThemeColorSpec = ThemeColorSpec.Spec2021,
    squircleEnabled: Boolean = true,
    densityScale: Float = DEFAULT_DENSITY_SCALE,
    onResolvedDarkThemeChanged: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val resolvedKeyColor = ViperKeyColors.resolveColor(keyColorKey)
    val useMonet = dynamicColorEnabled && (resolvedKeyColor != null || isDynamicColorSupported())
    val mode = themeMode.toColorSchemeMode(useMonet)
    val controller =
        remember(mode, resolvedKeyColor, paletteStyle, colorSpec) {
            ThemeController(
                colorSchemeMode = mode,
                keyColor = resolvedKeyColor,
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
            )
        }
    val currentDensity = LocalDensity.current
    val normalizedScale = normalizeDensityScale(densityScale)
    val scaledDensity =
        remember(currentDensity, normalizedScale) {
            if (normalizedScale == DEFAULT_DENSITY_SCALE) {
                currentDensity
            } else {
                Density(
                    density = currentDensity.density * normalizedScale,
                    fontScale = currentDensity.fontScale,
                )
            }
        }

    MiuixTheme(controller = controller) {
        val baseColors = MiuixTheme.colorScheme
        val isDarkSurface = baseColors.surface.luminance() < 0.5f
        val semanticColors = if (isDarkSurface) DarkViperSemanticColors else LightViperSemanticColors

        LaunchedEffect(isDarkSurface, onResolvedDarkThemeChanged) {
            onResolvedDarkThemeChanged?.invoke(isDarkSurface)
        }

        val themedContent: @Composable () -> Unit = {
            CompositionLocalProvider(
                LocalViperSemanticColors provides semanticColors,
                LocalViperBlurEnabled provides blurEnabled,
                LocalSquircleEnabled provides squircleEnabled,
                LocalDensity provides scaledDensity,
                content = content,
            )
        }

        if (isDarkSurface && pitchBlackEnabled) {
            MiuixTheme(colors = baseColors.toPitchBlackColors(), content = themedContent)
        } else {
            themedContent()
        }
    }
}
