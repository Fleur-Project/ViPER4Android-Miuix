package com.llsl.viper4android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.Colors

@Immutable
data class ViperSemanticColors(
    val statusActiveGreen: Color,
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

// Meet WCAG AA (>= 4.5:1) against Miuix 0.9.5-rc05 light/Monet containers and 14% tinted chips/callouts.
val LightViperSemanticColors =
    ViperSemanticColors(
        statusActiveGreen = Color(0xFF105D27),
        logSourceApp = Color(0xFF105D27),
        logSourceDriver = Color(0xFF5D2DB2),
        logLevelInfo = Color(0xFF0449A0),
        logLevelWarn = Color(0xFF6F4700),
        logLevelDebug = Color(0xFF434A54),
        logLevelError = Color(0xFF9F1622),
        mdAlertNote = Color(0xFF0449A0),
        mdAlertTip = Color(0xFF105D27),
        mdAlertImportant = Color(0xFF5D2DB2),
        mdAlertWarning = Color(0xFF6F4700),
        mdAlertCaution = Color(0xFF9F1622),
    )

val DarkViperSemanticColors =
    ViperSemanticColors(
        statusActiveGreen = Color(0xFF3FB950),
        logSourceApp = Color(0xFF3FB950),
        logSourceDriver = Color(0xFFBC8CFF),
        logLevelInfo = Color(0xFF58A6FF),
        logLevelWarn = Color(0xFFD29922),
        logLevelDebug = Color(0xFFA0AAB5),
        logLevelError = Color(0xFFFF7B72),
        mdAlertNote = Color(0xFF58A6FF),
        mdAlertTip = Color(0xFF3FB950),
        mdAlertImportant = Color(0xFFBC8CFF),
        mdAlertWarning = Color(0xFFD29922),
        mdAlertCaution = Color(0xFFFF7B72),
    )

internal fun Colors.toPitchBlackColors(): Colors =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceVariant = Color.Black,
        surfaceContainer = Color(0xFF0E0E0E),
        surfaceContainerHigh = Color(0xFF141414),
        surfaceContainerHighest = Color(0xFF1C1C1C),
        outline = Color(0xFF262626),
        dividerLine = Color(0xFF1C1C1C),
    )
