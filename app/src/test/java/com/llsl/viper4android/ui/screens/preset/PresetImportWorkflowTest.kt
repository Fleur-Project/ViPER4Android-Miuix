package com.llsl.viper4android.ui.screens.preset

import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.BassState
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.viper.BulkKind
import com.llsl.viper4android.viper.DriverStatus
import com.llsl.viper4android.viper.ParamValue
import com.llsl.viper4android.viper.ViperTransport
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeViperTransport : ViperTransport {
    override var bulkSideChannels: ((ddcDevice: String, convolverKernel: String, force: Boolean) -> Unit)? = null
    var setCalls = 0
    val pushedStates = mutableListOf<EffectState>()

    override fun set(
        param: Int,
        value: ParamValue,
    ) {
        setCalls++
    }

    override fun pushFullState(
        state: EffectState,
        forceBulk: Boolean,
    ) {
        pushedStates += state
    }

    override fun probeStatus(): DriverStatus? = null

    override fun shouldStream(
        kind: BulkKind,
        key: String,
        force: Boolean,
    ): Boolean = true

    override fun markStreamed(
        kind: BulkKind,
        key: String,
    ) {}
}

class PresetImportWorkflowTest {
    private val sampleCandidate =
        PresetImportCandidate(
            displayName = "Warm Bass",
            sourceFileName = "warm_bass.json",
            schemaVersion = 2.1,
            schemaLabel = "v2.1",
            settingsJson = """{"schemaVersion":2.1}""",
            parsedState =
                EffectState(
                    bass = BassState(enable = true, mode = 1, frequency = 70, gain = 4.0f, antiPop = true),
                ),
            createdAt = 100L,
            inspection =
                buildPresetInspection(
                    state =
                        EffectState(
                            bass = BassState(enable = true, mode = 1, frequency = 70, gain = 4.0f, antiPop = true),
                        ),
                    schemaLabel = "v2.1",
                    installedVdcFiles = emptyList(),
                    installedKernelFiles = emptyList(),
                ),
        )

    @Test
    fun saveOnlyAddsOnePresetAndSendsZeroDriverCommands() =
        runBlocking {
            val savedPresets = mutableListOf<Preset>()
            val transport = FakeViperTransport()

            val savedId =
                saveReviewedPresetImport(
                    candidate = sampleCandidate,
                    applyAfterSave = false,
                    savePreset = { preset ->
                        savedPresets += preset
                        42L
                    },
                    onApply = { _, reviewed ->
                        transport.pushFullState(reviewed.parsedState)
                    },
                )

            assertEquals(42L, savedId)
            assertEquals(1, savedPresets.size)
            assertEquals("Warm Bass", savedPresets.single().name)
            assertEquals(0, transport.setCalls)
            assertTrue(transport.pushedStates.isEmpty())
        }

    @Test
    fun saveAndApplyPushesExactReviewedCandidateStateOnce() =
        runBlocking {
            val savedPresets = mutableListOf<Preset>()
            val transport = FakeViperTransport()

            saveReviewedPresetImport(
                candidate = sampleCandidate,
                applyAfterSave = true,
                savePreset = { preset ->
                    savedPresets += preset
                    99L
                },
                onApply = { _, reviewed ->
                    transport.pushFullState(reviewed.parsedState)
                },
            )

            assertEquals(1, savedPresets.size)
            assertEquals(1, transport.pushedStates.size)
            assertEquals(sampleCandidate.parsedState, transport.pushedStates.single())
        }

    @Test
    fun mixedBatchKeepsValidImportsIdentifiesFailuresAndSendsZeroCommands() =
        runBlocking {
            val savedPresets = mutableListOf<Preset>()
            val transport = FakeViperTransport()
            val files =
                listOf(
                    RawPresetImportFile("valid.json", extensionAllowed = true, rawText = "{}"),
                    RawPresetImportFile("corrupt.json", extensionAllowed = true, rawText = "{bad"),
                    RawPresetImportFile("notes.txt", extensionAllowed = false, rawText = "hello"),
                    RawPresetImportFile("unreadable.json", extensionAllowed = true, rawText = null),
                )

            val summary =
                importPresetBatch(
                    files = files,
                    installedVdcFiles = emptyList(),
                    installedKernelFiles = emptyList(),
                    baseState = EffectState(),
                    saveCandidate = { _, _ -> },
                    parseFile = { file ->
                        if (file.fileName == "valid.json") {
                            PresetImportParseResult.Success(sampleCandidate)
                        } else {
                            PresetImportParseResult.Failure(
                                PresetImportFailure(file.fileName, PresetImportFailureReason.INVALID_JSON),
                            )
                        }
                    },
                    savePreset = { preset ->
                        savedPresets += preset
                        savedPresets.size.toLong()
                    },
                )

            assertEquals(4, summary.totalCount)
            assertEquals(1, summary.savedCount)
            assertEquals(1, savedPresets.size)
            assertEquals("Warm Bass", savedPresets.single().name)
            assertEquals(
                listOf("corrupt.json", "notes.txt", "unreadable.json"),
                summary.failures.map { it.fileName },
            )
            assertEquals(
                listOf(
                    PresetImportFailureReason.INVALID_JSON,
                    PresetImportFailureReason.UNSUPPORTED_EXTENSION,
                    PresetImportFailureReason.READ_FAILED,
                ),
                summary.failures.map { it.reason },
            )
            assertEquals(0, transport.setCalls)
            assertTrue(transport.pushedStates.isEmpty())
        }
}
