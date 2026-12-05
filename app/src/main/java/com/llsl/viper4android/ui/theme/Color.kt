package com.llsl.viper4android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Temporary Material 3 fallback tokens until Material 3 is removed at final step.
val md_theme_light_primary = Color(0xFF6100ED)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFFE8DDFF)
val md_theme_light_onPrimaryContainer = Color(0xFF21005E)
val md_theme_light_secondary = Color(0xFF625B71)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFE8DEF8)
val md_theme_light_onSecondaryContainer = Color(0xFF1E192B)
val md_theme_light_tertiary = Color(0xFF7D5260)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFFFD8E4)
val md_theme_light_onTertiaryContainer = Color(0xFF370B1E)
val md_theme_light_error = Color(0xFFB3261E)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFF9DEDC)
val md_theme_light_onErrorContainer = Color(0xFF410E0B)
val md_theme_light_background = Color(0xFFFFFBFE)
val md_theme_light_onBackground = Color(0xFF1C1B1F)
val md_theme_light_surface = Color(0xFFFFFBFE)
val md_theme_light_onSurface = Color(0xFF1C1B1F)
val md_theme_light_surfaceVariant = Color(0xFFE7E0EC)
val md_theme_light_onSurfaceVariant = Color(0xFF49454E)
val md_theme_light_outline = Color(0xFF79747E)
val md_theme_light_outlineVariant = Color(0xFFCAC4D0)

val md_theme_dark_primary = Color(0xFFCFBCFF)
val md_theme_dark_onPrimary = Color(0xFF380095)
val md_theme_dark_primaryContainer = Color(0xFF4F00C9)
val md_theme_dark_onPrimaryContainer = Color(0xFFE8DDFF)
val md_theme_dark_secondary = Color(0xFFCCC2DC)
val md_theme_dark_onSecondary = Color(0xFF332D41)
val md_theme_dark_secondaryContainer = Color(0xFF4A4458)
val md_theme_dark_onSecondaryContainer = Color(0xFFE8DEF8)
val md_theme_dark_tertiary = Color(0xFFEFB8C8)
val md_theme_dark_onTertiary = Color(0xFF4A2532)
val md_theme_dark_tertiaryContainer = Color(0xFF633B48)
val md_theme_dark_onTertiaryContainer = Color(0xFFFFD8E4)
val md_theme_dark_error = Color(0xFFF2B8B5)
val md_theme_dark_onError = Color(0xFF601410)
val md_theme_dark_errorContainer = Color(0xFF8C1D18)
val md_theme_dark_onErrorContainer = Color(0xFFF9DEDC)
val md_theme_dark_background = Color(0xFF1C1B1F)
val md_theme_dark_onBackground = Color(0xFFE6E1E5)
val md_theme_dark_surface = Color(0xFF1C1B1F)
val md_theme_dark_onSurface = Color(0xFFE6E1E5)
val md_theme_dark_surfaceVariant = Color(0xFF49454F)
val md_theme_dark_onSurfaceVariant = Color(0xFFCAC4D0)
val md_theme_dark_outline = Color(0xFF938F99)
val md_theme_dark_outlineVariant = Color(0xFF49454F)

val master_on_container_light = Color(0xFFB8E6C0)
val master_on_onContainer_light = Color(0xFF0A3818)
val master_on_container_dark = Color(0xFF2E5D3A)
val master_on_onContainer_dark = Color(0xFFB8E6C0)

val status_active_green = Color(0xFF1B7F37)
val log_source_app = Color(0xFF1B7F37)
val log_source_driver = Color(0xFF8250DF)
val log_level_info = Color(0xFF0969DA)
val log_level_warn = Color(0xFF9A6700)
val log_level_debug = Color(0xFF57606A)
val log_level_error = Color(0xFFCF222E)
val log_level_unspecified = Color.Unspecified

val md_alert_note = Color(0xFF0969DA)
val md_alert_tip = Color(0xFF1B7F37)
val md_alert_important = Color(0xFF8250DF)
val md_alert_warning = Color(0xFF9A6700)
val md_alert_caution = Color(0xFFCF222E)

@Immutable
data class ViperSemanticColors(
    val statusActiveGreen: Color,
    val masterOnContainer: Color,
    val masterOnContent: Color,
    val logSourceApp: Color,
    val logSourceDriver: Color,
    val logLevelInfo: Color,
    val logLevelWarn: Color,
    val logLevelDebug: Color,
    val logLevelError: Color,
    val mdAlertNote: Color,
    val mdAlertTip: Color,
    val mdAlertImportant: Color,
    val mdAlertWarning: Color,
    val mdAlertCaution: Color,
)

// All semantic foregrounds meet WCAG AA (>= 4.5:1) against Miuix light (#F7F7F7 / #FFFFFF) and dark (#242424 / #000000) surfaces.
val LightViperSemanticColors =
    ViperSemanticColors(
        statusActiveGreen = Color(0xFF1B7F37),
        masterOnContainer = Color(0xFFB8E6C0),
        masterOnContent = Color(0xFF0A3818),
        logSourceApp = Color(0xFF1B7F37),
        logSourceDriver = Color(0xFF8250DF),
        logLevelInfo = Color(0xFF0969DA),
        logLevelWarn = Color(0xFF9A6700),
        logLevelDebug = Color(0xFF57606A),
        logLevelError = Color(0xFFCF222E),
        mdAlertNote = Color(0xFF0969DA),
        mdAlertTip = Color(0xFF1B7F37),
        mdAlertImportant = Color(0xFF8250DF),
        mdAlertWarning = Color(0xFF9A6700),
        mdAlertCaution = Color(0xFFCF222E),
    )

val DarkViperSemanticColors =
    ViperSemanticColors(
        statusActiveGreen = Color(0xFF3FB950),
        masterOnContainer = Color(0xFF2E5D3A),
        masterOnContent = Color(0xFFB8E6C0),
        logSourceApp = Color(0xFF3FB950),
        logSourceDriver = Color(0xFFBC8CFF),
        logLevelInfo = Color(0xFF58A6FF),
        logLevelWarn = Color(0xFFD29922),
        logLevelDebug = Color(0xFF8B949E),
        logLevelError = Color(0xFFF85149),
        mdAlertNote = Color(0xFF58A6FF),
        mdAlertTip = Color(0xFF3FB950),
        mdAlertImportant = Color(0xFFBC8CFF),
        mdAlertWarning = Color(0xFFD29922),
        mdAlertCaution = Color(0xFFF85149),
    )
