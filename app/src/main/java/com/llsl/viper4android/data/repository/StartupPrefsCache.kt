package com.llsl.viper4android.data.repository

import android.content.Context
import androidx.core.content.edit
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import com.llsl.viper4android.ui.theme.ViperThemeMode

/**
 * Synchronous SharedPreferences mirror for cold-start appearance and onboarding flags so the first
 * Compose frame renders with the persisted theme, glass style, and initial route instead of flashing defaults.
 */
object StartupPrefsCache {
    private const val PREFS_NAME = "viper_startup_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_BLUR_ENABLED = "blur_enabled"
    private const val KEY_GLASS_STYLE = "glass_style"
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

    fun readGlassStyle(context: Context): ViperGlassStyle {
        val sp = prefs(context)
        val rawStyle = sp.getString(KEY_GLASS_STYLE, null)
        if (rawStyle != null) {
            return ViperGlassStyle.fromKey(rawStyle)
        }
        if (sp.contains(KEY_BLUR_ENABLED)) {
            return ViperGlassStyle.fromLegacyBlurEnabled(sp.getBoolean(KEY_BLUR_ENABLED, true))
        }
        return ViperGlassStyle.Standard
    }

    fun writeGlassStyle(
        context: Context,
        style: ViperGlassStyle,
    ) {
        prefs(context).edit { putString(KEY_GLASS_STYLE, style.key) }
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
