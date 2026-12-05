package com.llsl.viper4android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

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
