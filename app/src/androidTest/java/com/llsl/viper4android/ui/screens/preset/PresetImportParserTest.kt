package com.llsl.viper4android.ui.screens.preset

import com.llsl.viper4android.effect.BassState
import com.llsl.viper4android.effect.EffectState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetImportParserTest {
    @Test
    fun parsePresetImportJsonHandlesPartialPresetMissingAssetsAndInvalidJson() {
        val baseState =
            EffectState(
                bass = BassState(enable = true, mode = 1, frequency = 65, gain = 3.0f, antiPop = true),
            )
        val partialJson =
            """
            {
              "schemaVersion": 2.1,
              "name": "DDC Only",
              "ddc": { "enable": true, "device": "MissingHeadphone" }
            }
            """.trimIndent()

        val result =
            parsePresetImportJson(
                rawJson = partialJson,
                sourceFileName = "ddc_only.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = baseState,
                fallbackCreatedAt = 1234L,
            )

        assertTrue(result is PresetImportParseResult.Success)
        val candidate = (result as PresetImportParseResult.Success).candidate
        assertEquals("DDC Only", candidate.displayName)
        assertEquals("v2.1", candidate.schemaLabel)
        assertTrue(candidate.parsedState.bass.enable)
        assertEquals(65, candidate.parsedState.bass.frequency)
        val ddc = candidate.inspection.requiredAssets.single()
        assertEquals(PresetAssetKind.DDC, ddc.kind)
        assertFalse(ddc.installed)

        val badResult =
            parsePresetImportJson(
                rawJson = "{not-valid-json",
                sourceFileName = "broken.json",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
                baseState = baseState,
            )
        assertTrue(badResult is PresetImportParseResult.Failure)
        assertEquals(
            PresetImportFailureReason.INVALID_JSON,
            (badResult as PresetImportParseResult.Failure).failure.reason,
        )
    }
}
