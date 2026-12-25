package com.llsl.viper4android.ui.screens.status

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.audio.AudioDevice
import com.llsl.viper4android.service.ActiveSessionsSnapshot
import com.llsl.viper4android.service.SessionStatus
import com.llsl.viper4android.ui.screens.main.DriverStatus

@Immutable
enum class ProcessingDiagnosisCode {
    CheckingDriver,
    DriverMissing,
    MasterOff,
    Bypassed,
    SessionAccessUnavailable,
    PlayerFilteredOut,
    Processing,
    WaitingForPlayback,
}

@Immutable
data class ProcessingDiagnosis(
    val code: ProcessingDiagnosisCode,
    val processingSessions: Int = 0,
    val filteredOutSessions: Int = 0,
    val unmatchedSessions: Int = 0,
)

@Immutable
data class DiagnosticInput(
    val driverStatus: DriverStatus,
    val masterEnable: Boolean,
    val bypassed: Boolean,
    val globalMode: Boolean,
    val appFilterMode: String,
    val sessions: ActiveSessionsSnapshot,
    val outputKind: String = OUTPUT_KIND_UNKNOWN,
    val ddcEnabled: Boolean = false,
    val convolverEnabled: Boolean = false,
    val ddcReference: String = "",
    val convolverKernelReference: String = "",
    val deviceLabel: String = "",
    val deviceId: String = "",
    val appVersion: String = "",
    val androidRelease: String = "",
    val apiLevel: Int = 0,
    val aidlMode: Boolean = false,
    val generatedAt: String = "",
)

const val OUTPUT_KIND_SPEAKER = "speaker"
const val OUTPUT_KIND_WIRED = "wired"
const val OUTPUT_KIND_BLUETOOTH = "bluetooth"
const val OUTPUT_KIND_USB = "usb"
const val OUTPUT_KIND_ANDROID_AUTO = "android_auto"
const val OUTPUT_KIND_UNKNOWN = "unknown"

private val MAC_ADDRESS_REGEX = Regex("\\b(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}\\b")
private val FILE_PATH_REGEX =
    Regex("/(?:storage|sdcard|data|mnt|vendor|system|oem|product)/[^\\s,;)]+")
private val USB_ID_REGEX = Regex("\\busb:(?:product|address):[^\\s,;)]+")
private val SYNTHETIC_BT_USB_ID_REGEX = Regex("\\b(?:bt|usb)_\\d+\\b")

fun classifyOutputKind(deviceId: String): String =
    when {
        deviceId.isBlank() -> OUTPUT_KIND_UNKNOWN
        deviceId == AudioDevice.ID_SPEAKER -> OUTPUT_KIND_SPEAKER
        deviceId == AudioDevice.ID_WIRED -> OUTPUT_KIND_WIRED
        deviceId == AudioDevice.ID_ANDROID_AUTO -> OUTPUT_KIND_ANDROID_AUTO
        deviceId.startsWith("usb:") || deviceId.startsWith("usb_") -> OUTPUT_KIND_USB
        else -> OUTPUT_KIND_BLUETOOTH
    }

fun diagnoseProcessing(input: DiagnosticInput): ProcessingDiagnosis {
    val processingCount = input.sessions.sessions.count { it.status == SessionStatus.Processing }
    val filteredCount = input.sessions.sessions.count { it.status == SessionStatus.FilteredOut }
    val unmatchedCount = input.sessions.sessions.count { it.status == SessionStatus.Unmatched }

    val code =
        when {
            !input.driverStatus.probed -> ProcessingDiagnosisCode.CheckingDriver
            !input.driverStatus.installed -> ProcessingDiagnosisCode.DriverMissing
            !input.masterEnable -> ProcessingDiagnosisCode.MasterOff
            input.bypassed -> ProcessingDiagnosisCode.Bypassed
            input.driverStatus.streaming -> ProcessingDiagnosisCode.Processing
            !input.globalMode && !input.sessions.available -> ProcessingDiagnosisCode.SessionAccessUnavailable
            !input.globalMode && processingCount == 0 && filteredCount > 0 -> ProcessingDiagnosisCode.PlayerFilteredOut
            else -> ProcessingDiagnosisCode.WaitingForPlayback
        }

    return ProcessingDiagnosis(
        code = code,
        processingSessions = processingCount,
        filteredOutSessions = filteredCount,
        unmatchedSessions = unmatchedCount,
    )
}

fun formatDiagnosticReport(
    input: DiagnosticInput,
    diagnosis: ProcessingDiagnosis = diagnoseProcessing(input),
    includePrivateDetails: Boolean = false,
): String {
    val raw =
        buildString {
            appendLine("ViPER4Android Diagnostic Report")
            if (input.generatedAt.isNotBlank()) {
                appendLine("generatedAt=${input.generatedAt}")
            }
            if (input.appVersion.isNotBlank()) {
                appendLine("appVersion=${input.appVersion}")
            }
            if (input.androidRelease.isNotBlank() || input.apiLevel > 0) {
                appendLine("android=${input.androidRelease} (API ${input.apiLevel})")
            }
            appendLine("backend=${if (input.aidlMode) "aidl" else "legacy"}")
            appendLine("diagnosis=${diagnosis.code.name}")
            appendLine("privacy=${if (includePrivateDetails) "private_included" else "redacted"}")
            appendLine()
            appendLine("[Driver]")
            appendLine("probed=${input.driverStatus.probed}")
            appendLine("installed=${input.driverStatus.installed}")
            appendLine("enabled=${input.driverStatus.driverEnabled}")
            appendLine("streaming=${input.driverStatus.streaming}")
            appendLine("versionCode=${input.driverStatus.versionCode}")
            if (input.driverStatus.versionName.isNotBlank()) {
                appendLine("versionName=${input.driverStatus.versionName}")
            }
            if (input.driverStatus.architecture.isNotBlank()) {
                appendLine("architecture=${input.driverStatus.architecture}")
            }
            appendLine("sampleRateHz=${input.driverStatus.samplingRate}")
            appendLine("processedFrames=${input.driverStatus.processedFrames}")
            appendLine()
            appendLine("[State]")
            appendLine("masterEnable=${input.masterEnable}")
            appendLine("bypassed=${input.bypassed}")
            appendLine("globalMode=${input.globalMode}")
            appendLine("appFilterMode=${input.appFilterMode}")
            appendLine("outputKind=${input.outputKind}")
            appendLine("ddcEnabled=${input.ddcEnabled}")
            appendLine("ddcConfigured=${input.ddcReference.isNotBlank()}")
            appendLine("convolverEnabled=${input.convolverEnabled}")
            appendLine("convolverConfigured=${input.convolverKernelReference.isNotBlank()}")
            appendLine()
            appendLine("[Sessions]")
            appendLine("available=${input.sessions.available}")
            appendLine("processingCount=${diagnosis.processingSessions}")
            appendLine("filteredOutCount=${diagnosis.filteredOutSessions}")
            appendLine("unmatchedCount=${diagnosis.unmatchedSessions}")
            if (includePrivateDetails) {
                appendLine()
                appendLine("[PrivateDetails]")
                if (input.deviceLabel.isNotBlank()) {
                    appendLine("deviceLabel=${input.deviceLabel}")
                }
                if (input.deviceId.isNotBlank()) {
                    appendLine("deviceId=${input.deviceId}")
                }
                if (input.ddcReference.isNotBlank()) {
                    appendLine("ddcReference=${input.ddcReference}")
                }
                if (input.convolverKernelReference.isNotBlank()) {
                    appendLine("convolverKernelReference=${input.convolverKernelReference}")
                }
                if (input.sessions.sessions.isNotEmpty()) {
                    input.sessions.sessions.forEach { session ->
                        appendLine("session=${session.status.name}:${session.packageName}")
                    }
                }
            }
        }.trimEnd()

    return if (includePrivateDetails) {
        raw
    } else {
        redactPrivateIdentifiers(raw)
    }
}

fun redactPrivateIdentifiers(text: String): String =
    text
        .replace(FILE_PATH_REGEX, "[path]")
        .replace(MAC_ADDRESS_REGEX, "[address]")
        .replace(USB_ID_REGEX, "[usb-device]")
        .replace(SYNTHETIC_BT_USB_ID_REGEX, "[device-id]")
