package com.llsl.viper4android.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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

enum class ViperGlassStyle(
    val key: String,
    @StringRes val labelRes: Int,
) {
    Miuix("miuix", R.string.glass_style_miuix),
    LiquidGlass("liquid_glass", R.string.glass_style_liquid_glass),
    ;

    companion object {
        fun fromKey(key: String): ViperGlassStyle = entries.firstOrNull { it.key == key } ?: Miuix
    }
}

@Immutable
data class ViperLiquidPalette(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val surfaceTint: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val barSurface: Color,
    val trackColor: Color,
    val pillSelectionTint: Color,
    val dimScrim: Color,
    val borderStroke: Color,
    val fallbackCardSurface: Color,
    val fallbackElevatedSurface: Color,
)

private val DefaultLiquidPalette =
    ViperLiquidPalette(
        isDark = false,
        accent = Color(0xFF0088FF),
        onAccent = Color.White,
        surfaceTint = Color(0xFFFAFAFA).copy(alpha = 0.56f),
        cardSurface = Color.White.copy(alpha = 0.52f),
        elevatedSurface = Color(0xFFFAFAFA).copy(alpha = 0.68f),
        barSurface = Color(0xFFFAFAFA).copy(alpha = 0.44f),
        trackColor = Color(0xFF787878).copy(alpha = 0.20f),
        pillSelectionTint = Color.Black.copy(alpha = 0.09f),
        dimScrim = Color(0xFF29293A).copy(alpha = 0.24f),
        borderStroke = Color.White.copy(alpha = 0.55f),
        fallbackCardSurface = Color(0xFFF6F7FA).copy(alpha = 0.90f),
        fallbackElevatedSurface = Color(0xFFFCFCFE).copy(alpha = 0.94f),
    )

val LocalViperSemanticColors = staticCompositionLocalOf { LightViperSemanticColors }
val LocalViperGlassStyle = staticCompositionLocalOf { ViperGlassStyle.Miuix }
val LocalViperLiquidPalette = staticCompositionLocalOf { DefaultLiquidPalette }

object ViperThemeTokens {
    val semanticColors: ViperSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalViperSemanticColors.current

    val glassStyle: ViperGlassStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalViperGlassStyle.current

    val liquidPalette: ViperLiquidPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalViperLiquidPalette.current
}

@Composable
private fun rememberLiquidPalette(isDark: Boolean): ViperLiquidPalette {
    val scheme = MiuixTheme.colorScheme
    return remember(
        isDark,
        scheme.primary,
        scheme.onPrimary,
        scheme.surface,
        scheme.surfaceContainer,
        scheme.surfaceContainerHigh,
    ) {
        if (isDark) {
            ViperLiquidPalette(
                isDark = true,
                accent = scheme.primary,
                onAccent = scheme.onPrimary,
                surfaceTint = scheme.surfaceContainer.copy(alpha = 0.48f),
                cardSurface = scheme.surfaceContainer.copy(alpha = 0.52f),
                elevatedSurface = scheme.surfaceContainerHigh.copy(alpha = 0.62f),
                barSurface = Color(0xFF141519).copy(alpha = 0.48f),
                trackColor = Color(0xFF787880).copy(alpha = 0.36f),
                pillSelectionTint = Color.White.copy(alpha = 0.12f),
                dimScrim = Color(0xFF0A0B0E).copy(alpha = 0.56f),
                borderStroke = Color.White.copy(alpha = 0.18f),
                fallbackCardSurface = scheme.surfaceContainer.copy(alpha = 0.92f),
                fallbackElevatedSurface = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
            )
        } else {
            ViperLiquidPalette(
                isDark = false,
                accent = scheme.primary,
                onAccent = scheme.onPrimary,
                surfaceTint = Color(0xFFFAFAFA).copy(alpha = 0.56f),
                cardSurface = Color.White.copy(alpha = 0.56f),
                elevatedSurface = Color(0xFFFAFAFA).copy(alpha = 0.72f),
                barSurface = Color(0xFFFAFAFA).copy(alpha = 0.46f),
                trackColor = Color(0xFF787878).copy(alpha = 0.22f),
                pillSelectionTint = Color.Black.copy(alpha = 0.08f),
                dimScrim = Color(0xFF29293A).copy(alpha = 0.24f),
                borderStroke = Color.White.copy(alpha = 0.65f),
                fallbackCardSurface = scheme.surfaceContainer.copy(alpha = 0.92f),
                fallbackElevatedSurface = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
            )
        }
    }
}

@Composable
fun ViperTheme(
    themeMode: ViperThemeMode = ViperThemeMode.MonetSystem,
    blurEnabled: Boolean = true,
    glassStyle: ViperGlassStyle = ViperGlassStyle.Miuix,
    onResolvedDarkThemeChanged: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val mode = themeMode.colorSchemeMode
    val controller = remember(mode) { ThemeController(mode) }

    MiuixTheme(controller = controller) {
        val isDarkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
        val semanticColors = if (isDarkSurface) DarkViperSemanticColors else LightViperSemanticColors
        val liquidPalette = rememberLiquidPalette(isDark = isDarkSurface)

        LaunchedEffect(isDarkSurface, onResolvedDarkThemeChanged) {
            onResolvedDarkThemeChanged?.invoke(isDarkSurface)
        }

        CompositionLocalProvider(
            LocalViperSemanticColors provides semanticColors,
            LocalViperBlurEnabled provides blurEnabled,
            LocalViperGlassStyle provides glassStyle,
            LocalViperLiquidPalette provides liquidPalette,
            content = content,
        )
    }
}
