package com.llsl.viper4android.data.repository

import android.content.Context
import androidx.core.content.edit
import com.llsl.viper4android.ui.theme.DEFAULT_DENSITY_SCALE
import com.llsl.viper4android.ui.theme.ViperKeyColors
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.ui.theme.normalizeDensityScale
import com.llsl.viper4android.ui.theme.parseColorSpec
import com.llsl.viper4android.ui.theme.parsePaletteStyle
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

/**
 * Synchronous SharedPreferences mirror for cold-start appearance and onboarding flags so the first
 * Compose frame renders with the persisted theme, blur, and initial route instead of flashing defaults.
 */
object StartupPrefsCache {
    private const val PREFS_NAME = "viper_startup_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_PITCH_BLACK_ENABLED = "pitch_black_enabled"
    private const val KEY_BLUR_ENABLED = "blur_enabled"
    private const val KEY_KEY_COLOR = "theme_key_color"
    private const val KEY_PALETTE_STYLE = "theme_palette_style"
    private const val KEY_COLOR_SPEC = "theme_color_spec"
    private const val KEY_SQUIRCLE_ENABLED = "squircle_enabled"
    private const val KEY_LIQUID_BOTTOM_BAR = "liquid_bottom_bar"
    private const val KEY_DENSITY_SCALE = "density_scale"
    private const val KEY_SETUP_COMPLETED = "setup_completed"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readThemeMode(context: Context): ViperThemeMode {
        val raw = prefs(context).getString(KEY_THEME_MODE, ViperThemeMode.System.key)
        return ViperThemeMode.fromKey(raw ?: ViperThemeMode.System.key)
    }

    fun writeThemeMode(
        context: Context,
        mode: ViperThemeMode,
    ) {
        prefs(context).edit { putString(KEY_THEME_MODE, mode.key) }
    }

    fun readDynamicColorEnabled(context: Context): Boolean {
        val sp = prefs(context)
        if (sp.contains(KEY_DYNAMIC_COLOR)) {
            return sp.getBoolean(KEY_DYNAMIC_COLOR, false)
        }
        val rawTheme = sp.getString(KEY_THEME_MODE, null)
        return rawTheme != null && ViperThemeMode.isLegacyMonetKey(rawTheme)
    }

    fun writeDynamicColorEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    fun readPitchBlackEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_PITCH_BLACK_ENABLED, false)

    fun writePitchBlackEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_PITCH_BLACK_ENABLED, enabled) }
    }

    fun readBlurEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BLUR_ENABLED, true)

    fun writeBlurEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_BLUR_ENABLED, enabled) }
    }

    fun readKeyColorKey(context: Context): String =
        ViperKeyColors.fromKey(prefs(context).getString(KEY_KEY_COLOR, ViperKeyColors.KEY_DEFAULT)).key

    fun writeKeyColorKey(
        context: Context,
        key: String,
    ) {
        prefs(context).edit { putString(KEY_KEY_COLOR, ViperKeyColors.fromKey(key).key) }
    }

    fun readPaletteStyle(context: Context): ThemePaletteStyle = parsePaletteStyle(prefs(context).getString(KEY_PALETTE_STYLE, null))

    fun writePaletteStyle(
        context: Context,
        style: ThemePaletteStyle,
    ) {
        prefs(context).edit { putString(KEY_PALETTE_STYLE, style.name) }
    }

    fun readColorSpec(context: Context): ThemeColorSpec = parseColorSpec(prefs(context).getString(KEY_COLOR_SPEC, null))

    fun writeColorSpec(
        context: Context,
        spec: ThemeColorSpec,
    ) {
        prefs(context).edit { putString(KEY_COLOR_SPEC, spec.name) }
    }

    fun readSquircleEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SQUIRCLE_ENABLED, true)

    fun writeSquircleEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_SQUIRCLE_ENABLED, enabled) }
    }

    fun readLiquidBottomBarEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LIQUID_BOTTOM_BAR, false)

    fun writeLiquidBottomBarEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_LIQUID_BOTTOM_BAR, enabled) }
    }

    fun readDensityScale(context: Context): Float = normalizeDensityScale(prefs(context).getFloat(KEY_DENSITY_SCALE, DEFAULT_DENSITY_SCALE))

    fun writeDensityScale(
        context: Context,
        scale: Float,
    ) {
        prefs(context).edit { putFloat(KEY_DENSITY_SCALE, normalizeDensityScale(scale)) }
    }

    fun readSetupCompletedOrNull(context: Context): Boolean? {
        val sp = prefs(context)
        return if (sp.contains(KEY_SETUP_COMPLETED)) {
            sp.getBoolean(KEY_SETUP_COMPLETED, false)
        } else {
            null
        }
    }

    fun writeSetupCompleted(
        context: Context,
        completed: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_SETUP_COMPLETED, completed) }
    }
}
