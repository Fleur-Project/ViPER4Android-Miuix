package com.llsl.viper4android.ui.screens.preset

import com.llsl.viper4android.effect.BassState
import com.llsl.viper4android.effect.ClarityState
import com.llsl.viper4android.effect.ConvolverState
import com.llsl.viper4android.effect.DdcState
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.effect.EqState
import com.llsl.viper4android.effect.OutputState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetInspectionTest {
    @Test
    fun parsesSchemaVersionsCleanly() {
        assertEquals("v2", parseSchemaLabel(2.0))
        assertEquals("v2.1", parseSchemaLabel(2.1))
        assertNull(parseSchemaLabel(0.0))
        assertNull(parseSchemaLabel(Double.NaN))
    }

    @Test
    fun buildsEqAssetsEnabledEffectsAndCustomOutput() {
        val state =
            EffectState(
                eq =
                    EqState(
                        enable = true,
                        bandCount = 10,
                        bands = listOf(2.5, 1.0, 0.0, 0.0, -1.0, 0.0, 0.5, 1.5, 2.0, 3.0),
                    ),
                bass = BassState(enable = true, mode = 1, frequency = 65, gain = 4.0f, antiPop = true),
                ddc = DdcState(enable = true, device = "Sony WH-1000XM4.vdc"),
                convolver = ConvolverState(enable = true, kernelFile = "WarmTube.irs", crossChannel = 0.25f),
                out = OutputState(volume = 0.5f, channelPan = 0.0f, limiter = 0.9f),
            )

        val inspection =
            buildPresetInspection(
                state = state,
                schemaLabel = "v2.1",
                installedVdcFiles = listOf("sony wh-1000xm4.vdc"),
                installedKernelFiles = listOf("Other.irs"),
            )

        assertFalse(inspection.parseFailed)
        assertEquals("v2.1", inspection.schemaLabel)
        assertTrue(inspection.eqEnabled)
        assertEquals(10, inspection.eqBands.size)
        assertEquals(2.5f, inspection.eqBands.first(), 0.001f)
        assertEquals(4, inspection.activeEffectCount)
        assertTrue(inspection.activeEntries.any { it.key == Effects.masterLimiter.effectKey })
        assertTrue(inspection.activeEntries.any { it.key == Effects.bass.effectKey })

        val ddc = inspection.requiredAssets.first { it.kind == PresetAssetKind.DDC }
        assertTrue(ddc.installed)
        assertTrue(ddc.enabled)
        val kernel = inspection.requiredAssets.first { it.kind == PresetAssetKind.KERNEL }
        assertFalse(kernel.installed)
        assertTrue(kernel.enabled)
    }

    @Test
    fun defaultOutputIsNotIncludedWhenUnmodified() {
        val state = EffectState(clarity = ClarityState(enable = true, mode = 2, gain = 2.0f))
        val inspection = buildPresetInspection(state, "v2.1", emptyList(), emptyList())

        assertEquals(1, inspection.activeEffectCount)
        assertEquals(listOf(Effects.clarity.effectKey), inspection.activeEntries.map { it.key })
    }

    @Test
    fun normalizesOptionalVdcSuffixWhenCheckingInstalledAssets() {
        val state =
            EffectState(
                ddc = DdcState(enable = true, device = "Sony WH-1000XM4.vdc"),
                convolver = ConvolverState(enable = true, kernelFile = "WarmTube.irs"),
            )

        val inspection =
            buildPresetInspection(
                state = state,
                schemaLabel = "v2.1",
                installedVdcFiles = listOf("sony wh-1000xm4"),
                installedKernelFiles = listOf("warmtube.irs"),
            )

        assertTrue(inspection.requiredAssets.first { it.kind == PresetAssetKind.DDC }.installed)
        assertTrue(inspection.requiredAssets.first { it.kind == PresetAssetKind.KERNEL }.installed)
    }

    @Test
    fun partialStateWithMissingDdcMarksAssetUnavailable() {
        val state =
            EffectState(
                bass = BassState(enable = true, mode = 1, frequency = 65, gain = 3.0f, antiPop = true),
                ddc = DdcState(enable = true, device = "MissingHeadphone"),
            )

        val inspection =
            buildPresetInspection(
                state = state,
                schemaLabel = "v2.1",
                installedVdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
            )

        assertFalse(inspection.parseFailed)
        assertEquals("v2.1", inspection.schemaLabel)
        assertEquals(2, inspection.activeEffectCount)
        val ddc = inspection.requiredAssets.single()
        assertEquals(PresetAssetKind.DDC, ddc.kind)
        assertFalse(ddc.installed)
    }
}
