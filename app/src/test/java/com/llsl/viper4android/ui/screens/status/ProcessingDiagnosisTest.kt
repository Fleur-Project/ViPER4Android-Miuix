package com.llsl.viper4android.ui.screens.status

import com.llsl.viper4android.audio.AudioDevice
import com.llsl.viper4android.service.ActiveSessionInfo
import com.llsl.viper4android.service.ActiveSessionsSnapshot
import com.llsl.viper4android.service.SessionStatus
import com.llsl.viper4android.ui.screens.main.DriverStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingDiagnosisTest {
    private val installedIdleDriver =
        DriverStatus(
            installed = true,
            probed = true,
            versionCode = 2721,
            versionName = "2.7.2.1",
            architecture = "arm64-v8a",
            streaming = false,
            samplingRate = 48000,
            processedFrames = 1024L,
            driverEnabled = true,
        )

    private fun baseInput(
        driverStatus: DriverStatus = installedIdleDriver,
        masterEnable: Boolean = true,
        bypassed: Boolean = false,
        globalMode: Boolean = false,
        sessions: ActiveSessionsSnapshot = ActiveSessionsSnapshot(available = true, masterEnabled = true),
    ) = DiagnosticInput(
        driverStatus = driverStatus,
        masterEnable = masterEnable,
        bypassed = bypassed,
        globalMode = globalMode,
        appFilterMode = "exclude",
        sessions = sessions,
        outputKind = OUTPUT_KIND_BLUETOOTH,
    )

    @Test
    fun distinguishesBypassFilteredPlayerAndUnavailableSessionAccess() {
        val bypassDiag = diagnoseProcessing(baseInput(bypassed = true))
        assertEquals(ProcessingDiagnosisCode.Bypassed, bypassDiag.code)

        val unavailableDiag =
            diagnoseProcessing(
                baseInput(
                    sessions = ActiveSessionsSnapshot(available = false, masterEnabled = true),
                ),
            )
        assertEquals(ProcessingDiagnosisCode.SessionAccessUnavailable, unavailableDiag.code)

        val filteredDiag =
            diagnoseProcessing(
                baseInput(
                    sessions =
                        ActiveSessionsSnapshot(
                            available = true,
                            masterEnabled = true,
                            sessions =
                                listOf(
                                    ActiveSessionInfo(1, "com.example.filtered", SessionStatus.FilteredOut),
                                ),
                        ),
                ),
            )
        assertEquals(ProcessingDiagnosisCode.PlayerFilteredOut, filteredDiag.code)
        assertEquals(1, filteredDiag.filteredOutSessions)
        assertEquals(0, filteredDiag.processingSessions)
    }

    @Test
    fun pausedPlaybackNeverTriggersMissingDriverDiagnosis() {
        val globalPaused = diagnoseProcessing(baseInput(globalMode = true))
        assertEquals(ProcessingDiagnosisCode.WaitingForPlayback, globalPaused.code)

        val perAppPaused =
            diagnoseProcessing(
                baseInput(
                    globalMode = false,
                    sessions =
                        ActiveSessionsSnapshot(
                            available = true,
                            masterEnabled = true,
                            sessions = listOf(ActiveSessionInfo(2, "com.example.music", SessionStatus.Processing)),
                        ),
                ),
            )
        assertEquals(ProcessingDiagnosisCode.WaitingForPlayback, perAppPaused.code)

        val masterOff = diagnoseProcessing(baseInput(masterEnable = false))
        assertEquals(ProcessingDiagnosisCode.MasterOff, masterOff.code)

        val streaming = diagnoseProcessing(baseInput(driverStatus = installedIdleDriver.copy(streaming = true)))
        assertEquals(ProcessingDiagnosisCode.Processing, streaming.code)

        val missing =
            diagnoseProcessing(
                baseInput(driverStatus = DriverStatus(installed = false, probed = true)),
            )
        assertEquals(ProcessingDiagnosisCode.DriverMissing, missing.code)

        val unprobed =
            diagnoseProcessing(
                baseInput(driverStatus = DriverStatus(installed = false, probed = false)),
            )
        assertEquals(ProcessingDiagnosisCode.CheckingDriver, unprobed.code)
    }

    @Test
    fun defaultReportOmitsPrivateIdentifiersFromFixture() {
        val fixture =
            DiagnosticInput(
                driverStatus = installedIdleDriver,
                masterEnable = true,
                bypassed = false,
                globalMode = false,
                appFilterMode = "exclude",
                sessions =
                    ActiveSessionsSnapshot(
                        available = true,
                        masterEnabled = true,
                        sessions =
                            listOf(
                                ActiveSessionInfo(11, "com.spotify.music", SessionStatus.FilteredOut),
                                ActiveSessionInfo(12, "com.example.secretplayer", SessionStatus.Unmatched),
                            ),
                    ),
                outputKind = OUTPUT_KIND_BLUETOOTH,
                ddcEnabled = true,
                convolverEnabled = true,
                ddcReference = "/data/user/0/com.llsl.viper4android/files/DDC/Sony.vdc",
                convolverKernelReference = "/storage/emulated/0/ViPER4Android/Kernel/room.irs",
                deviceLabel = "Alice's XM5",
                deviceId = "AA:BB:CC:DD:EE:FF",
                appVersion = "2.1.2",
                androidRelease = "15",
                apiLevel = 35,
                aidlMode = true,
                generatedAt = "2026-12-25T02:30:00Z",
            )

        val redacted = formatDiagnosticReport(fixture, includePrivateDetails = false)
        assertTrue(redacted.contains("diagnosis=PlayerFilteredOut"))
        assertTrue(redacted.contains("privacy=redacted"))
        assertTrue(redacted.contains("outputKind=bluetooth"))
        assertTrue(redacted.contains("filteredOutCount=1"))
        assertTrue(redacted.contains("unmatchedCount=1"))
        assertTrue(redacted.contains("ddcConfigured=true"))
        assertTrue(redacted.contains("convolverConfigured=true"))

        assertFalse(redacted.contains("com.spotify.music"))
        assertFalse(redacted.contains("com.example.secretplayer"))
        assertFalse(redacted.contains("AA:BB:CC:DD:EE:FF"))
        assertFalse(redacted.contains("Alice's XM5"))
        assertFalse(redacted.contains("/storage/emulated/0"))
        assertFalse(redacted.contains("/data/user/0"))
        assertFalse(redacted.contains("Sony.vdc"))
        assertFalse(redacted.contains("room.irs"))

        val withPrivate = formatDiagnosticReport(fixture, includePrivateDetails = true)
        assertTrue(withPrivate.contains("privacy=private_included"))
        assertTrue(withPrivate.contains("com.spotify.music"))
        assertTrue(withPrivate.contains("AA:BB:CC:DD:EE:FF"))
        assertTrue(withPrivate.contains("/storage/emulated/0/ViPER4Android/Kernel/room.irs"))
    }

    @Test
    fun sanitizerRedactsPathsAndHardwareIds() {
        val raw =
            "device=usb:product:Qudelix-5K mac=12:34:56:78:9A:BC bt=bt_42 " +
                "path=/storage/emulated/0/Kernel/test.irs"
        val cleaned = redactPrivateIdentifiers(raw)
        assertFalse(cleaned.contains("Qudelix-5K"))
        assertFalse(cleaned.contains("12:34:56:78:9A:BC"))
        assertFalse(cleaned.contains("bt_42"))
        assertFalse(cleaned.contains("/storage/emulated/0/Kernel/test.irs"))
    }

    @Test
    fun classifyOutputKindMapsAllDeviceIdFormats() {
        assertEquals(OUTPUT_KIND_UNKNOWN, classifyOutputKind(""))
        assertEquals(OUTPUT_KIND_SPEAKER, classifyOutputKind(AudioDevice.ID_SPEAKER))
        assertEquals(OUTPUT_KIND_WIRED, classifyOutputKind(AudioDevice.ID_WIRED))
        assertEquals(OUTPUT_KIND_ANDROID_AUTO, classifyOutputKind(AudioDevice.ID_ANDROID_AUTO))
        assertEquals(OUTPUT_KIND_USB, classifyOutputKind("usb:product:Qudelix-5K"))
        assertEquals(OUTPUT_KIND_USB, classifyOutputKind("usb_12"))
        assertEquals(OUTPUT_KIND_BLUETOOTH, classifyOutputKind("AA:BB:CC:DD:EE:FF"))
        assertEquals(OUTPUT_KIND_BLUETOOTH, classifyOutputKind("bt_7"))
    }
}
