package com.llsl.viper4android.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.llsl.viper4android.R
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

const val MIN_DENSITY_SCALE = 0.8f
const val MAX_DENSITY_SCALE = 1.1f
const val DEFAULT_DENSITY_SCALE = 1f

val DENSITY_SCALE_KEY_POINTS = listOf(80f, 90f, 100f, 110f)

fun normalizeDensityScale(value: Float): Float =
    if (value.isFinite()) {
        value.coerceIn(MIN_DENSITY_SCALE, MAX_DENSITY_SCALE)
    } else {
        DEFAULT_DENSITY_SCALE
    }

@Immutable
data class ViperKeyColor(
    val key: String,
    @param:StringRes val labelRes: Int,
    val color: Color?,
)

object ViperKeyColors {
    const val KEY_DEFAULT = ""

    val entries: List<ViperKeyColor> =
        listOf(
            ViperKeyColor(KEY_DEFAULT, R.string.key_color_default, null),
            ViperKeyColor("blue", R.string.key_color_blue, Color(0xFF3482FF)),
            ViperKeyColor("green", R.string.key_color_green, Color(0xFF36D167)),
            ViperKeyColor("purple", R.string.key_color_purple, Color(0xFF7C4DFF)),
            ViperKeyColor("yellow", R.string.key_color_yellow, Color(0xFFFFB21D)),
            ViperKeyColor("orange", R.string.key_color_orange, Color(0xFFFF5722)),
            ViperKeyColor("pink", R.string.key_color_pink, Color(0xFFE91E63)),
            ViperKeyColor("teal", R.string.key_color_teal, Color(0xFF00BCD4)),
        )

    private val byKey: Map<String, ViperKeyColor> = entries.associateBy { it.key }

    fun fromKey(key: String?): ViperKeyColor = byKey[key] ?: entries.first()

    fun resolveColor(key: String?): Color? = fromKey(key).color
}

fun parsePaletteStyle(name: String?): ThemePaletteStyle =
    ThemePaletteStyle.entries.firstOrNull { it.name == name } ?: ThemePaletteStyle.TonalSpot

fun parseColorSpec(name: String?): ThemeColorSpec = ThemeColorSpec.entries.firstOrNull { it.name == name } ?: ThemeColorSpec.Spec2021

fun isColorSpec2025Supported(style: ThemePaletteStyle): Boolean =
    style == ThemePaletteStyle.TonalSpot ||
        style == ThemePaletteStyle.Neutral ||
        style == ThemePaletteStyle.Vibrant ||
        style == ThemePaletteStyle.Expressive

fun resolveEffectiveColorSpecLabel(
    style: ThemePaletteStyle,
    requested: ThemeColorSpec,
): String =
    when {
        style == ThemePaletteStyle.Cmf -> "Spec2026"
        !isColorSpec2025Supported(style) -> ThemeColorSpec.Spec2021.name
        else -> requested.name
    }
