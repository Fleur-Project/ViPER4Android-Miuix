package com.llsl.viper4android.effect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AbPreviewTest {
    private val headphonesBase =
        EffectState(
            masterEnable = true,
            activeDeviceId = "bt-hp-1",
            activeDeviceName = "Headphones",
            bass = BassState(enable = true, gain = 2.0f),
            eq = EqState(enable = true, bandCount = 10, bands = List(10) { 0.0 }),
            out = OutputState(volume = 0.8f, limiter = 0.9f),
        )

    private val targetPreset =
        EffectState(
            masterEnable = false,
            activeDeviceId = "other",
            bass = BassState(enable = true, gain = 7.0f),
            eq = EqState(enable = true, bandCount = 15, bands = List(15) { 3.0 }),
            out = OutputState(volume = 0.4f, limiter = 0.5f),
            convolver = ConvolverState(enable = true, kernelFile = "Missing.irs"),
        )

    @Test
    fun switchABAB_togglesInMemoryWithoutMutatingBaselineOrMasterPower() {
        val selected = setOf(Effects.bass.effectKey, Effects.equalizer.effectKey)

        val toB1 =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = selected,
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.B,
                label = "Warm",
            )
        assertTrue(toB1.state.active)
        assertEquals(AbPreviewSlot.B, toB1.state.slot)
        assertNotNull(toB1.dispatchState)
        assertEquals(7.0f, toB1.dispatchState!!.bass.gain, 0.001f)
        assertEquals(15, toB1.dispatchState!!.eq.bandCount)
        assertEquals(0.8f, toB1.dispatchState!!.out.volume, 0.001f)
        assertTrue("Master power must remain independent", toB1.dispatchState!!.masterEnable)

        val toA1 =
            selectAbPreviewSlot(
                current = toB1.state,
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = selected,
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.A,
                label = "Warm",
            )
        assertTrue(toA1.state.active)
        assertEquals(AbPreviewSlot.A, toA1.state.slot)
        assertEquals(2.0f, toA1.dispatchState!!.bass.gain, 0.001f)
        assertEquals(10, toA1.dispatchState!!.eq.bandCount)

        val toB2 =
            selectAbPreviewSlot(
                current = toA1.state,
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = selected,
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.B,
                label = "Warm",
            )
        assertEquals(AbPreviewSlot.B, toB2.state.slot)
        assertEquals(7.0f, toB2.dispatchState!!.bass.gain, 0.001f)
    }

    @Test
    fun cancelAndBackground_whileOnB_restoreBaselineA() {
        val activeB =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.B,
                label = "Warm",
            ).state

        val cancelled = cancelAbPreview(activeB, headphonesBase, AbPreviewEndReason.CANCELLED)
        assertFalse(cancelled.state.active)
        assertEquals(AbPreviewEndReason.CANCELLED, cancelled.state.endedReason)
        assertEquals(2.0f, cancelled.dispatchState!!.bass.gain, 0.001f)

        val backgrounded = cancelAbPreview(activeB, headphonesBase, AbPreviewEndReason.BACKGROUNDED)
        assertFalse(backgrounded.state.active)
        assertEquals(AbPreviewEndReason.BACKGROUNDED, backgrounded.state.endedReason)
        assertEquals(2.0f, backgrounded.dispatchState!!.bass.gain, 0.001f)
    }

    @Test
    fun cancelWhenInactiveOrOnA_dispatchesNothing() {
        val inactive = cancelAbPreview(AbPreviewState(), headphonesBase, AbPreviewEndReason.CANCELLED)
        assertNull(inactive.dispatchState)

        val activeA =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.A,
                label = "Warm",
            ).state
        val cancelledFromA = cancelAbPreview(activeA, headphonesBase, AbPreviewEndReason.CANCELLED)
        assertNull(cancelledFromA.dispatchState)
    }

    @Test
    fun deviceChangeDuringB_endsPreviewAndBlocksAcceptingOntoNewDevice() {
        val activeB =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.B,
                label = "Warm",
            ).state

        val speakerState = headphonesBase.copy(activeDeviceId = "speaker", activeDeviceName = "Speaker")
        val acceptedAfterDisconnect =
            resolveAcceptedAbState(
                current = activeB,
                liveBase = speakerState,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = emptySet(),
            )
        assertNull("Accepting stale B onto speaker must be rejected", acceptedAfterDisconnect)

        val ended = endAbPreviewOnDeviceChange(activeB, "speaker")
        assertFalse(ended.active)
        assertEquals(AbPreviewEndReason.DEVICE_CHANGED, ended.endedReason)
        assertEquals(speakerState, effectiveAbAudioState(activeB, speakerState))
    }

    @Test
    fun acceptingBWhileConnected_updatesOnlySelectedGroupsAndCurrentDevice() {
        val activeB =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = setOf(Effects.convolver.effectKey),
                slot = AbPreviewSlot.B,
                label = "Warm",
            ).state

        val accepted =
            resolveAcceptedAbState(
                current = activeB,
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey, Effects.convolver.effectKey),
                blockedKeys = setOf(Effects.convolver.effectKey),
            )
        assertNotNull(accepted)
        assertEquals("bt-hp-1", accepted!!.activeDeviceId)
        assertEquals(7.0f, accepted.bass.gain, 0.001f)
        assertEquals(10, accepted.eq.bandCount)
        assertFalse(accepted.convolver.enable)
    }

    @Test
    fun effectiveAbAudioState_overlaysLiveMasterEnableDuringB() {
        val activeB =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.B,
                label = "Warm",
            ).state

        val masterOffBase = headphonesBase.copy(masterEnable = false)
        val effective = effectiveAbAudioState(activeB, masterOffBase)
        assertEquals(7.0f, effective.bass.gain, 0.001f)
        assertFalse(effective.masterEnable)
    }

    @Test
    fun selectionChangeToEmpty_whileOnB_restoresBaselineA() {
        val activeB =
            selectAbPreviewSlot(
                current = AbPreviewState(),
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = setOf(Effects.bass.effectKey),
                blockedKeys = emptySet(),
                slot = AbPreviewSlot.B,
                label = "Warm",
            ).state

        val cleared =
            updateAbPreviewSelection(
                current = activeB,
                liveBase = headphonesBase,
                target = targetPreset,
                selectedKeys = emptySet(),
                blockedKeys = emptySet(),
            )
        assertFalse(cleared.state.active)
        assertEquals(2.0f, cleared.dispatchState!!.bass.gain, 0.001f)
    }
}
