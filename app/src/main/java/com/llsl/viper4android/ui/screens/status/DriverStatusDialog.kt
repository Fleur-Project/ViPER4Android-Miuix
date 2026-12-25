package com.llsl.viper4android.ui.screens.status

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DriverStatusDialog(
    driverStatus: DriverStatus,
    onDismiss: () -> Unit,
    show: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    driverUpdateTag: String? = null,
    onDownloadDriver: (() -> Unit)? = null,
    diagnosis: ProcessingDiagnosis? = null,
    diagnosticInput: DiagnosticInput? = null,
) {
    val backdrop = LocalViperBackdrop.current
    val context = LocalContext.current
    val snackbarHostState = LocalViperSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val windowHeightDp =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    val showDownloadButton =
        onDownloadDriver != null && ((driverStatus.probed && !driverStatus.installed) || driverUpdateTag != null)

    var includePrivateDetails by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) includePrivateDetails = false
    }

    val resolvedDiagnosis =
        remember(diagnosis, diagnosticInput, driverStatus) {
            diagnosis
                ?: diagnosticInput?.let(::diagnoseProcessing)
                ?: fallbackDiagnosis(driverStatus)
        }

    val copiedStr = stringResource(R.string.diagnostic_report_copied)
    val savedStr = stringResource(R.string.diagnostic_report_saved)
    val saveFailedStr = stringResource(R.string.diagnostic_report_save_failed)
    val clipLabel = stringResource(R.string.diagnostic_report_title)

    val saveLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val input = diagnosticInput ?: return@rememberLauncherForActivityResult
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val ok =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
                            val report =
                                formatDiagnosticReport(
                                    input = input.copy(generatedAt = timestamp),
                                    diagnosis = resolvedDiagnosis,
                                    includePrivateDetails = includePrivateDetails,
                                )
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(report.toByteArray(Charsets.UTF_8))
                            } ?: error("Output stream unavailable")
                        }.isSuccess
                    }
                scope.showViperSnackbar(snackbarHostState, if (ok) savedStr else saveFailedStr)
            }
        }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.menu_driver_status),
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ScrollableDialogBody(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = windowHeightDp * 0.65f),
            ) {
                DiagnosisCard(
                    diagnosis = resolvedDiagnosis,
                    cardColor = viperGlassDialogCardColors(backdrop),
                )
                Spacer(modifier = Modifier.height(UiDimens.Medium))
                if (driverStatus.installed) {
                    if (driverUpdateTag != null) {
                        Text(
                            text = stringResource(R.string.about_driver_module_update, driverUpdateTag),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = UiDimens.Medium),
                        )
                    }
                    GlassCard(
                        colors = viperGlassDialogCardColors(backdrop),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        InfoRow(
                            label = stringResource(R.string.driver_version_code),
                            value = driverStatus.versionCode.toString(),
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_version_name),
                            value = driverStatus.versionName,
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_architecture),
                            value = driverStatus.architecture,
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_streaming),
                            value =
                                if (driverStatus.streaming) {
                                    stringResource(R.string.status_active)
                                } else {
                                    stringResource(R.string.status_inactive)
                                },
                        )
                        if (driverStatus.processedFrames >= 0L) {
                            RowDivider()
                            InfoRow(
                                label = stringResource(R.string.driver_processed_frames),
                                value = driverStatus.processedFrames.toString(),
                            )
                        }
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_sampling_rate),
                            value =
                                if (driverStatus.samplingRate > 0) {
                                    "${driverStatus.samplingRate} Hz"
                                } else {
                                    stringResource(R.string.status_unknown)
                                },
                        )
                        if (diagnosticInput != null && !diagnosticInput.globalMode) {
                            RowDivider()
                            InfoRow(
                                label = stringResource(R.string.driver_session_access),
                                value =
                                    stringResource(
                                        if (diagnosticInput.sessions.available) {
                                            R.string.status_active
                                        } else {
                                            R.string.status_inactive
                                        },
                                    ),
                            )
                            RowDivider()
                            InfoRow(
                                label = stringResource(R.string.driver_filtered_players),
                                value = resolvedDiagnosis.filteredOutSessions.toString(),
                            )
                        }
                    }
                }
                if (diagnosticInput != null) {
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    GlassCard(
                        colors = viperGlassDialogCardColors(backdrop),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ToggleRow(
                            label = stringResource(R.string.diagnostic_report_include_private),
                            checked = includePrivateDetails,
                            onCheckedChange = { includePrivateDetails = it },
                        )
                        Text(
                            text = stringResource(R.string.diagnostic_report_privacy_note),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = UiDimens.Standard)
                                    .padding(bottom = UiDimens.Large),
                        )
                    }
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                    ) {
                        ViperGlassDialogButton(
                            text = stringResource(R.string.diagnostic_report_copy),
                            onClick = {
                                val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
                                val report =
                                    formatDiagnosticReport(
                                        input = diagnosticInput.copy(generatedAt = timestamp),
                                        diagnosis = resolvedDiagnosis,
                                        includePrivateDetails = includePrivateDetails,
                                    )
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText(clipLabel, report))
                                scope.showViperSnackbar(snackbarHostState, copiedStr)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        ViperGlassDialogButton(
                            text = stringResource(R.string.diagnostic_report_save),
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                                saveLauncher.launch("viper4android-diagnostics-$stamp.txt")
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(UiDimens.Standard))
            if (showDownloadButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                ) {
                    ViperGlassDialogButton(
                        text = stringResource(android.R.string.ok),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    ViperGlassDialogButton(
                        text =
                            stringResource(
                                if (!driverStatus.installed) R.string.driver_download_action else R.string.action_update,
                            ),
                        onClick = {
                            onDismiss()
                            onDownloadDriver.invoke()
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            } else {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.ok),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}

@Composable
private fun DiagnosisCard(
    diagnosis: ProcessingDiagnosis,
    cardColor: top.yukonga.miuix.kmp.basic.CardColors,
) {
    val accent = diagnosisAccentColor(diagnosis.code)
    GlassCard(
        colors = cardColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(UiDimens.Standard),
        ) {
            Text(
                text = stringResource(diagnosisTitleRes(diagnosis.code)),
                style = MiuixTheme.textStyles.headline1,
                color = accent,
            )
            Spacer(modifier = Modifier.height(UiDimens.XSmall))
            Text(
                text = stringResource(diagnosisBodyRes(diagnosis.code)),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

fun diagnosisTitleRes(code: ProcessingDiagnosisCode): Int =
    when (code) {
        ProcessingDiagnosisCode.CheckingDriver -> R.string.diagnosis_checking_title
        ProcessingDiagnosisCode.DriverMissing -> R.string.diagnosis_driver_missing_title
        ProcessingDiagnosisCode.MasterOff -> R.string.diagnosis_master_off_title
        ProcessingDiagnosisCode.Bypassed -> R.string.diagnosis_bypassed_title
        ProcessingDiagnosisCode.SessionAccessUnavailable -> R.string.diagnosis_session_unavailable_title
        ProcessingDiagnosisCode.PlayerFilteredOut -> R.string.diagnosis_player_filtered_title
        ProcessingDiagnosisCode.Processing -> R.string.diagnosis_processing_title
        ProcessingDiagnosisCode.WaitingForPlayback -> R.string.diagnosis_waiting_title
    }

private fun diagnosisBodyRes(code: ProcessingDiagnosisCode): Int =
    when (code) {
        ProcessingDiagnosisCode.CheckingDriver -> R.string.diagnosis_checking_body
        ProcessingDiagnosisCode.DriverMissing -> R.string.diagnosis_driver_missing_body
        ProcessingDiagnosisCode.MasterOff -> R.string.diagnosis_master_off_body
        ProcessingDiagnosisCode.Bypassed -> R.string.diagnosis_bypassed_body
        ProcessingDiagnosisCode.SessionAccessUnavailable -> R.string.diagnosis_session_unavailable_body
        ProcessingDiagnosisCode.PlayerFilteredOut -> R.string.diagnosis_player_filtered_body
        ProcessingDiagnosisCode.Processing -> R.string.diagnosis_processing_body
        ProcessingDiagnosisCode.WaitingForPlayback -> R.string.diagnosis_waiting_body
    }

@Composable
fun diagnosisAccentColor(code: ProcessingDiagnosisCode): Color {
    val semanticColors = ViperThemeTokens.semanticColors
    return when (code) {
        ProcessingDiagnosisCode.DriverMissing -> MiuixTheme.colorScheme.error

        ProcessingDiagnosisCode.Processing -> semanticColors.statusActiveGreen

        ProcessingDiagnosisCode.Bypassed,
        ProcessingDiagnosisCode.SessionAccessUnavailable,
        ProcessingDiagnosisCode.PlayerFilteredOut,
        -> semanticColors.mdAlertWarning

        ProcessingDiagnosisCode.CheckingDriver,
        ProcessingDiagnosisCode.MasterOff,
        ProcessingDiagnosisCode.WaitingForPlayback,
        -> MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
}

private fun fallbackDiagnosis(driverStatus: DriverStatus): ProcessingDiagnosis =
    ProcessingDiagnosis(
        code =
            when {
                !driverStatus.probed -> ProcessingDiagnosisCode.CheckingDriver
                !driverStatus.installed -> ProcessingDiagnosisCode.DriverMissing
                driverStatus.streaming -> ProcessingDiagnosisCode.Processing
                else -> ProcessingDiagnosisCode.WaitingForPlayback
            },
    )
