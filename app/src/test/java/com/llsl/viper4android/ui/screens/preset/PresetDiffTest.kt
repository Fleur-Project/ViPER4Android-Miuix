package com.llsl.viper4android.ui.screens.preset

import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.effect.BassState
import com.llsl.viper4android.effect.ClarityState
import com.llsl.viper4android.effect.DdcState
import com.llsl.viper4android.effect.DynamicSystemState
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.effect.EqState
import com.llsl.viper4android.effect.OutputState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetDiffTest {
    @Test
    fun identicalStatesReportZeroChanges() {
        val state =
            EffectState(
                eq = EqState(enable = true, bandCount = 10, bands = List(10) { 1.0 }),
                bass = BassState(enable = true, mode = 1, frequency = 60, gain = 2.0f),
            )
        val diff = diffEffectStates(state, state)
        assertEquals(0, diff.changedCount)
        assertFalse(diff.eqChanged)
    }

    @Test
    fun ignoresUiOnlyPresetListsWhenComparing() {
        val base =
            EffectState(
                eq =
                    EqState(
                        enable = true,
                        presetId = 1L,
                        presets = listOf(EqPreset(id = 1L, name = "A", bandCount = 10, bands = "0")),
                        bandCount = 10,
                        bands = List(10) { 0.0 },
                    ),
                dynamicSystem = DynamicSystemState(enable = true, presetId = 2L, strength = 0.5f),
            )
        val target =
            EffectState(
                eq = EqState(enable = true, presetId = null, presets = emptyList(), bandCount = 10, bands = List(10) { 0.0 }),
                dynamicSystem = DynamicSystemState(enable = true, presetId = null, strength = 0.5f),
            )
        val diff = diffEffectStates(base, target)
        assertEquals(0, diff.changedCount)
        assertFalse(diff.eqChanged)
    }

    @Test
    fun classifiesAddedRemovedAndModifiedEntries() {
        val base =
            EffectState(
                bass = BassState(enable = true, mode = 0, frequency = 60, gain = 2.0f),
                clarity = ClarityState(enable = true, mode = 0, gain = 1.5f),
                ddc = DdcState(enable = true, device = "ModelA.vdc"),
                out = OutputState(volume = 1.0f, channelPan = 0.0f, limiter = 1.0f),
            )
        val target =
            EffectState(
                bass = BassState(enable = false, mode = 0, frequency = 60, gain = 2.0f),
                clarity = ClarityState(enable = true, mode = 2, gain = 3.0f),
                ddc = DdcState(enable = true, device = "modela.vdc"),
                eq = EqState(enable = true, bandCount = 10, bands = List(10) { 2.0 }),
                out = OutputState(volume = 0.8f, channelPan = 0.0f, limiter = 1.0f),
            )

        val diff = diffEffectStates(base, target)
        assertEquals(2, diff.addedCount)
        assertEquals(1, diff.removedCount)
        assertEquals(1, diff.modifiedCount)
        assertTrue(diff.eqChanged)

        val byKey = diff.entries.associateBy { it.key }
        assertEquals(DiffKind.Removed, byKey[Effects.bass.effectKey]?.kind)
        assertEquals(DiffKind.Modified, byKey[Effects.clarity.effectKey]?.kind)
        assertEquals(DiffKind.Unchanged, byKey[Effects.ddc.effectKey]?.kind)
        assertEquals(DiffKind.Added, byKey[Effects.equalizer.effectKey]?.kind)
        assertEquals(DiffKind.Added, byKey[Effects.masterLimiter.effectKey]?.kind)
    }

    @Test
    fun detectsBandCountChangeBetweenTenAndThirtyOneBands() {
        val base =
            EffectState(
                eq = EqState(enable = true, bandCount = 10, bands = List(10) { 0.0 }),
            )
        val target =
            EffectState(
                eq = EqState(enable = true, bandCount = 31, bands = List(31) { 1.5 }),
            )

        val diff = diffEffectStates(base, target)
        assertTrue(diff.eqChanged)
        assertEquals(31, diff.eqBandCount)
        assertEquals(10, diff.baseEqBands.size)
        assertEquals(31, diff.targetEqBands.size)
    }
}
