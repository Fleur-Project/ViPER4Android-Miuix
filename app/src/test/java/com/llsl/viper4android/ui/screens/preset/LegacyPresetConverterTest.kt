package com.llsl.viper4android.ui.screens.preset

import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class LegacyPresetConverterTest {
    @Test
    fun convertsLegacyXmlLikePythonConverter() {
        val xml = readFixture("presets/legacy_fixture.xml")
        val expected = JSONObject(readFixture("presets/legacy_fixture_expected.json"))

        val conversion = convertLegacyXmlTo21(xml)

        assertJsonEquivalent(expected, conversion.json)
        assertEquals(listOf("32775", "65567", "99999", "masterEnabled"), conversion.unsupportedFields)
    }

    @Test
    fun convertsV1JsonForBothNamespacesLikePythonConverter() {
        val root = JSONObject(readFixture("presets/v1_fixture.json"))
        val speakerExpected = JSONObject(readFixture("presets/v1_fixture_expected.json"))
        val headphoneExpected = JSONObject(readFixture("presets/v1_fixture_headphone_expected.json"))

        assertJsonEquivalent(
            speakerExpected,
            convertV1JsonTo21(root, PresetImportNamespace.Speaker),
        )
        assertJsonEquivalent(
            headphoneExpected,
            convertV1JsonTo21(root, PresetImportNamespace.Headphone),
        )
    }

    @Test
    fun parsesLegacyXmlIntoReviewedCandidate() {
        val result =
            parsePresetImportContent(
                rawText = readFixture("presets/legacy_fixture.xml"),
                sourceFileName = "legacy_fixture.xml",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
                fallbackCreatedAt = 4321L,
            )

        assertTrue(result is PresetImportParseResult.Success)
        val candidate = (result as PresetImportParseResult.Success).candidate
        assertEquals("legacy_fixture", candidate.displayName)
        assertEquals(PresetImportSourceFormat.LegacyXml, candidate.sourceFormat)
        assertNull(candidate.namespace)
        assertEquals("v2.1", candidate.schemaLabel)
        assertEquals(4321L, candidate.createdAt)
        assertEquals(
            listOf("32775", "65567", "99999", "masterEnabled"),
            candidate.unsupportedFields,
        )
        val state = candidate.parsedState
        assertEquals(150, state.bass.frequency)
        assertEquals(5.5f, state.bass.gain, 0.001f)
        assertEquals(2, state.bass.mode)
        assertTrue(state.bass.enable)
        assertEquals(4.0f, state.clarity.gain, 0.001f)
        assertEquals("Room & Warm.irs", state.convolver.kernelFile)
        assertEquals("Sony WH-1000XM4.vdc", state.ddc.device)
        assertEquals(listOf(1.5f, -2.0f, 0.0f, 0.5f, 3.25f, -1.0f, 0.0f, 2.0f, 1.0f, 1.0f), state.eq.bands.map { it.toFloat() })
        assertTrue(state.dynamicSystem.enable)
        assertEquals(0, state.dynamicSystem.device)
        assertEquals(0.05f, state.dynamicSystem.strength, 0.001f)
        assertEquals(0.8f, state.reverb.roomSize, 0.001f)
    }

    @Test
    fun v1JsonWithBothNamespacesRequiresChoice() {
        val result =
            parsePresetImportContent(
                rawText = readFixture("presets/v1_fixture.json"),
                sourceFileName = "v1_fixture.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
                fallbackCreatedAt = 999L,
            )

        assertTrue(result is PresetImportParseResult.NeedsNamespaceChoice)
        val choice = result as PresetImportParseResult.NeedsNamespaceChoice
        val headphone = choice.headphone
        val speaker = choice.speaker
        assertEquals("Legacy Dual", headphone.displayName)
        assertEquals(PresetImportNamespace.Headphone, headphone.namespace)
        assertEquals(PresetImportNamespace.Speaker, speaker.namespace)
        assertEquals(PresetImportSourceFormat.V1Json, headphone.sourceFormat)
        assertEquals("Test DDC.vdc", headphone.parsedState.ddc.device)
        assertEquals("Speaker DDC.vdc", speaker.parsedState.ddc.device)
        assertEquals(150, headphone.parsedState.bass.frequency)
        assertEquals(4.5f, headphone.parsedState.bass.gain, 0.001f)
        assertEquals(95, speaker.parsedState.bass.frequency)
        assertEquals(2.5f, speaker.parsedState.bass.gain, 0.001f)
        assertEquals(1700000000000L, headphone.createdAt)
        assertEquals(1700000000000L, speaker.createdAt)
        assertTrue(headphone.unsupportedFields.contains("unsupportedLegacyFeature"))
        assertTrue(headphone.unsupportedFields.contains("anotherUnknown"))
        assertTrue(headphone.unsupportedFields.contains("masterEnabled"))
        assertTrue(headphone.unsupportedFields.contains("spkMasterEnabled"))
    }

    @Test
    fun repairsAndNormalizesOlderLegacyXmlLikePythonConverter() {
        val xml = readFixture("presets/legacy_repair_fixture.xml")
        val expected = JSONObject(readFixture("presets/legacy_repair_fixture_expected.json"))

        val conversion = convertLegacyXmlTo21(xml)

        assertJsonEquivalent(expected, conversion.json)
        assertEquals(listOf("masterEnabled"), conversion.unsupportedFields)
        assertEquals("Bass & Treble&", conversion.json.getJSONObject("convolver").getString("kernelFile"))
        assertEquals("DDC & More.vdc", conversion.json.getJSONObject("ddc").getString("device"))
        assertEquals(1.0, conversion.json.getJSONObject("reverb").getDouble("roomSize"), 1e-9)
    }

    @Test
    fun autoDetectsSingleNamespaceV1Presets() {
        val speakerResult =
            parsePresetImportContent(
                rawText = readFixture("presets/v1_speaker_fixture.json"),
                sourceFileName = "v1_speaker_fixture.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
                fallbackCreatedAt = 77L,
            )
        assertTrue(speakerResult is PresetImportParseResult.Success)
        val speaker = (speakerResult as PresetImportParseResult.Success).candidate
        assertEquals(PresetImportSourceFormat.V1Json, speaker.sourceFormat)
        assertEquals(PresetImportNamespace.Speaker, speaker.namespace)
        assertEquals("Speaker Cabin.vdc", speaker.parsedState.ddc.device)
        assertEquals(75, speaker.parsedState.bass.frequency)
        assertEquals(3.0f, speaker.parsedState.bass.gain, 0.001f)
        assertJsonEquivalent(
            JSONObject(readFixture("presets/v1_speaker_fixture_expected.json")),
            convertV1JsonTo21(JSONObject(readFixture("presets/v1_speaker_fixture.json")), PresetImportNamespace.Speaker),
        )
        assertTrue(speaker.unsupportedFields.contains("spkMasterEnabled"))
        assertFalse(speaker.unsupportedFields.contains("masterEnabled"))

        val headphoneResult =
            parsePresetImportContent(
                rawText = readFixture("presets/v1_headphone_fixture.json"),
                sourceFileName = "v1_headphone_fixture.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
                fallbackCreatedAt = 88L,
            )
        assertTrue(headphoneResult is PresetImportParseResult.Success)
        val headphone = (headphoneResult as PresetImportParseResult.Success).candidate
        assertEquals(PresetImportNamespace.Headphone, headphone.namespace)
        assertEquals("Headphone.vdc", headphone.parsedState.ddc.device)
        assertEquals(2.5f, headphone.parsedState.bass.gain, 0.001f)
        assertJsonEquivalent(
            JSONObject(readFixture("presets/v1_headphone_fixture_expected.json")),
            convertV1JsonTo21(JSONObject(readFixture("presets/v1_headphone_fixture.json")), PresetImportNamespace.Headphone),
        )
        assertEquals("v1_speaker_fixture.json", speaker.sourceFileName)
        assertEquals("v1_speaker_fixture.json", presetImportCopyFileName(speaker))
        assertEquals(
            "legacy_fixture.json",
            presetImportCopyFileName(speaker.copy(sourceFileName = "legacy_fixture.xml")),
        )
    }

    @Test
    fun rejectsUnrecognizedAndInvalidFilesBeforeSaving() {
        val invalidJson =
            parsePresetImportContent(
                rawText = "{not-valid-json",
                sourceFileName = "broken.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
            )
        assertEquals(
            PresetImportFailureReason.INVALID_JSON,
            (invalidJson as PresetImportParseResult.Failure).failure.reason,
        )

        val unknownJson =
            parsePresetImportContent(
                rawText = """{"foo": 1}""",
                sourceFileName = "unknown.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
            )
        assertEquals(
            PresetImportFailureReason.UNRECOGNIZED_PRESET,
            (unknownJson as PresetImportParseResult.Failure).failure.reason,
        )

        val unknownXml =
            parsePresetImportContent(
                rawText = """<map><int name="1" value="2"/></map>""",
                sourceFileName = "unknown.xml",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
            )
        assertEquals(
            PresetImportFailureReason.UNRECOGNIZED_PRESET,
            (unknownXml as PresetImportParseResult.Failure).failure.reason,
        )

        val brokenXml =
            parsePresetImportContent(
                rawText = """<map><int name="36868" value="1"/>""",
                sourceFileName = "broken.xml",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = EffectState(),
            )
        assertEquals(
            PresetImportFailureReason.INVALID_XML,
            (brokenXml as PresetImportParseResult.Failure).failure.reason,
        )
    }

    @Test
    fun batchImportSavesXmlAndReportsAmbiguousAndUnrecognizedFiles() =
        runBlocking {
            val savedPresets = mutableListOf<Preset>()
            val files =
                listOf(
                    RawPresetImportFile(
                        fileName = "legacy_fixture.xml",
                        extensionAllowed = true,
                        rawText = readFixture("presets/legacy_fixture.xml"),
                    ),
                    RawPresetImportFile(
                        fileName = "v1_fixture.json",
                        extensionAllowed = true,
                        rawText = readFixture("presets/v1_fixture.json"),
                    ),
                    RawPresetImportFile(
                        fileName = "unknown.xml",
                        extensionAllowed = true,
                        rawText = """<map><int name="1" value="2"/></map>""",
                    ),
                    RawPresetImportFile(
                        fileName = "notes.txt",
                        extensionAllowed = false,
                        rawText = "not a preset",
                    ),
                )

            val summary =
                importPresetBatch(
                    files = files,
                    installedVdcFiles = emptyList(),
                    installedKernelFiles = emptyList(),
                    baseState = EffectState(),
                    saveCandidate = { _, _ -> },
                    savePreset = { preset ->
                        savedPresets += preset
                        savedPresets.size.toLong()
                    },
                )

            assertEquals(4, summary.totalCount)
            assertEquals(1, summary.savedCount)
            assertEquals(listOf("legacy_fixture"), savedPresets.map { it.name })
            assertEquals(
                listOf("v1_fixture.json", "unknown.xml", "notes.txt"),
                summary.failures.map { it.fileName },
            )
            assertEquals(
                listOf(
                    PresetImportFailureReason.AMBIGUOUS_NAMESPACE,
                    PresetImportFailureReason.UNRECOGNIZED_PRESET,
                    PresetImportFailureReason.UNSUPPORTED_EXTENSION,
                ),
                summary.failures.map { it.reason },
            )
        }

    private fun readFixture(path: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream(path)) {
            "Missing test fixture $path"
        }.bufferedReader().use { it.readText() }

    private fun assertJsonEquivalent(
        expected: Any?,
        actual: Any?,
        path: String = "$",
    ) {
        when (expected) {
            is JSONObject -> {
                assertTrue("$path should be a JSON object but was $actual", actual is JSONObject)
                actual as JSONObject
                val expectedKeys = expected.keys().asSequence().toSet()
                val actualKeys = actual.keys().asSequence().toSet()
                assertEquals("$path keys", expectedKeys, actualKeys)
                for (key in expectedKeys) {
                    assertJsonEquivalent(expected.opt(key), actual.opt(key), "$path.$key")
                }
            }

            is JSONArray -> {
                assertTrue("$path should be a JSON array but was $actual", actual is JSONArray)
                actual as JSONArray
                assertEquals("$path length", expected.length(), actual.length())
                for (index in 0 until expected.length()) {
                    assertJsonEquivalent(expected.opt(index), actual.opt(index), "$path[$index]")
                }
            }

            is Number -> {
                assertTrue("$path should be a number but was $actual", actual is Number)
                val e = expected.toDouble()
                val a = (actual as Number).toDouble()
                val tolerance = 1e-9 * max(1.0, max(abs(e), abs(a)))
                assertTrue("$path expected $e but was $a", abs(e - a) <= tolerance)
            }

            else -> {
                assertEquals(path, expected, actual)
            }
        }
    }
}
