package com.llsl.viper4android.effect

import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import com.llsl.viper4android.ui.screens.preset.PresetRequiredAsset
import com.llsl.viper4android.ui.screens.preset.diffEffectStates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectiveApplyTest {
    @Test
    fun appliesOnlyThirtyOneBandEqOntoTenBandSetup() {
        val tenBandGains = listOf(1.0, -1.0, 0.5, 0.0, 0.0, 0.0, 0.5, 1.0, 1.5, 2.0)
        val thirtyOneBandGains = List(31) { index -> (index % 5) - 2.0 }
        val existingPresets = listOf(EqPreset(id = 7L, name = "Mine", bandCount = 10, bands = "1,0"))
        val base =
            EffectState(
                masterEnable = true,
                activeDeviceId = "bt:AA:BB",
                activeDeviceName = "Headphones",
                eq =
                    EqState(
                        enable = false,
                        bandCount = 10,
                        presetId = 7L,
                        bands = tenBandGains,
                        bandsMap = mapOf(10 to tenBandGains),
                        presets = existingPresets,
                    ),
                bass = BassState(enable = true, mode = 1, frequency = 60, gain = 3.0f, antiPop = true),
                out = OutputState(volume = 0.85f, channelPan = -0.1f, limiter = 0.9f),
            )
        val target =
            EffectState(
                masterEnable = false,
                activeDeviceId = "speaker",
                activeDeviceName = "Speaker",
                eq =
                    EqState(
                        enable = true,
                        bandCount = 31,
                        presetId = 99L,
                        bands = thirtyOneBandGains,
                    ),
                bass = BassState(enable = false, mode = 2, frequency = 90, gain = 8.0f, antiPop = false),
                out = OutputState(volume = 1.5f, channelPan = 0.4f, limiter = 0.6f),
            )

        val merged =
            applySelectedEffectGroups(
                base = base,
                target = target,
                selectedKeys = setOf(Effects.equalizer.effectKey),
            )

        assertTrue(merged.eq.enable)
        assertEquals(31, merged.eq.bandCount)
        assertEquals(thirtyOneBandGains, merged.eq.bands)
        assertEquals(tenBandGains, merged.eq.bandsMap[10])
        assertEquals(thirtyOneBandGains, merged.eq.bandsMap[31])
        assertEquals(existingPresets, merged.eq.presets)

        // Unselected groups, master power, and active device stay unchanged.
        assertEquals(base.bass, merged.bass)
        assertEquals(base.out, merged.out)
        assertTrue(merged.masterEnable)
        assertEquals("bt:AA:BB", merged.activeDeviceId)
        assertEquals("Headphones", merged.activeDeviceName)

        // Source target stays unchanged.
        assertEquals(31, target.eq.bandCount)
        assertEquals(thirtyOneBandGains, target.eq.bands)
    }

    @Test
    fun everyEffectGroupAppliesIndependentlyWithoutTouchingOtherGroupsOrMaster() {
        val base = EffectState(masterEnable = true, activeDeviceId = "dev-a", activeDeviceName = "Dev A")
        val target =
            EffectState(
                masterEnable = false,
                activeDeviceId = "dev-b",
                activeDeviceName = "Dev B",
                out = OutputState(volume = 0.7f, channelPan = 0.25f, limiter = 0.8f),
                playbackGainControl = PlaybackGainControlState(enable = true, strength = 2.0f, maxGain = 3.0f, outputThreshold = 0.8f),
                lufs = LufsState(enable = true, target = -16.0f, maxGain = 8.0f, speed = 2),
                fetCompressor = FetCompressorState(enable = true, noClip = false),
                multibandCompressor = MultibandCompressorState(enable = true),
                ddc = DdcState(enable = true, device = "ModelX"),
                spectrumExtension = SpectrumExtensionState(enable = true, strength = 9000, exciter = 0.5f),
                eq = EqState(enable = true, bandCount = 15, bands = List(15) { 2.0 }),
                dynamicEq = DynamicEqState(enable = true, bandCount = 4),
                convolver = ConvolverState(enable = true, kernelFile = "Warm.irs", crossChannel = 0.2f),
                fieldSurround = FieldSurroundState(enable = true, depth = 1, midImage = 1.2f),
                diffSurround = DiffSurroundState(enable = true, delay = 20.0f),
                stereoImager = StereoImagerState(enable = true),
                headphoneSurround = HeadphoneSurroundState(enable = true, quality = 2),
                reverb = ReverbState(enable = true, roomSize = 0.5f),
                dynamicSystem = DynamicSystemState(enable = true, strength = 0.8f),
                psychoacousticBass = PsychoacousticBassState(enable = true),
                bass = BassState(enable = true, gain = 5.0f),
                bassMono = BassMonoState(enable = true),
                clarity = ClarityState(enable = true, gain = 4.0f),
                cure = CureState(enable = true, crossfeedPreset = 2),
                tubeSimulator = TubeSimulatorState(enable = true),
                analogX = AnalogXState(enable = true, mode = 2),
                speakerCorrection = SpeakerCorrectionState(enable = true),
            )

        for (group in EFFECT_GROUPS) {
            val merged =
                applySelectedEffectGroups(
                    base = base,
                    target = target,
                    selectedKeys = setOf(group.effectKey),
                )
            assertTrue("masterEnable must stay independent for ${group.effectKey}", merged.masterEnable)
            assertEquals("activeDeviceId must stay unchanged for ${group.effectKey}", "dev-a", merged.activeDeviceId)
            for (pref in group.prefs) {
                assertEquals(
                    "Expected ${group.effectKey}.${pref.jsonKey} to copy from target",
                    pref.get(target),
                    pref.get(merged),
                )
            }
            for (otherGroup in EFFECT_GROUPS) {
                if (otherGroup.effectKey == group.effectKey) continue
                for (pref in otherGroup.prefs) {
                    assertEquals(
                        "Expected unselected ${otherGroup.effectKey}.${pref.jsonKey} to stay unchanged when applying ${group.effectKey}",
                        pref.get(base),
                        pref.get(merged),
                    )
                }
            }
        }
    }

    @Test
    fun missingAssetsBlockOnlyEnabledMissingGroups() {
        val blocked =
            blockedGroupKeysForAssets(
                listOf(
                    PresetRequiredAsset(PresetAssetKind.KERNEL, name = "Missing.irs", enabled = true, installed = false),
                    PresetRequiredAsset(PresetAssetKind.DDC, name = "MissingOff.vdc", enabled = false, installed = false),
                ),
            )

        assertEquals(setOf(Effects.convolver.effectKey), blocked)
        assertFalse(Effects.ddc.effectKey in blocked)

        val base = EffectState()
        val target =
            EffectState(
                eq = EqState(enable = true, bandCount = 10, bands = List(10) { 2.0 }),
                convolver = ConvolverState(enable = true, kernelFile = "Missing.irs"),
                ddc = DdcState(enable = false, device = "MissingOff.vdc"),
            )
        val merged =
            applySelectedEffectGroups(
                base = base,
                target = target,
                selectedKeys = setOf(Effects.equalizer.effectKey, Effects.convolver.effectKey, Effects.ddc.effectKey),
                blockedKeys = blocked,
            )

        assertTrue(merged.eq.enable)
        assertFalse(merged.convolver.enable)
        assertEquals("", merged.convolver.kernelFile)
        assertEquals("MissingOff.vdc", merged.ddc.device)
    }

    @Test
    fun missingEnabledDdcAlsoBlocksDdc() {
        val blocked =
            blockedGroupKeysForAssets(
                listOf(
                    PresetRequiredAsset(PresetAssetKind.DDC, name = "MissingOn.vdc", enabled = true, installed = false),
                ),
            )
        assertEquals(setOf(Effects.ddc.effectKey), blocked)
    }

    @Test
    fun defaultSelectionExcludesMasterLimiterUnchangedAndBlockedGroups() {
        val base = EffectState(clarity = ClarityState(enable = true, gain = 1.0f))
        val target =
            EffectState(
                clarity = ClarityState(enable = true, gain = 1.0f),
                bass = BassState(enable = true, gain = 4.0f),
                convolver = ConvolverState(enable = true, kernelFile = "Missing.irs"),
                out = OutputState(volume = 0.5f, channelPan = 0.2f, limiter = 0.8f),
            )
        val diff = diffEffectStates(base, target)
        val blocked = setOf(Effects.convolver.effectKey)

        val defaults = defaultSelectedGroupKeys(diff, blocked)
        assertEquals(setOf(Effects.bass.effectKey), defaults)

        val explicitOut =
            applySelectedEffectGroups(
                base = base,
                target = target,
                selectedKeys = setOf(Effects.masterLimiter.effectKey),
                blockedKeys = blocked,
            )
        assertEquals(0.5f, explicitOut.out.volume, 0.001f)
        assertEquals(0.2f, explicitOut.out.channelPan, 0.001f)
        assertEquals(0.8f, explicitOut.out.limiter, 0.001f)
    }
}
