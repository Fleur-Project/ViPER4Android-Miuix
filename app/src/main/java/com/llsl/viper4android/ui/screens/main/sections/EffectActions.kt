package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.runtime.Stable
import com.llsl.viper4android.effect.EffectPref
import com.llsl.viper4android.effect.ListPref
import com.llsl.viper4android.ui.screens.main.MainViewModel

@Stable
interface EffectActions {
    fun <T> applyPref(
        pref: EffectPref<T>,
        value: T,
    )

    fun <E> applyBandPref(
        pref: ListPref<E>,
        band: Int,
        value: E,
        count: Int = 5,
    )

    fun setPlaybackGainControlEnabled(enabled: Boolean)

    fun setLufsEnabled(enabled: Boolean)

    fun setFetCompressorEnabled(enabled: Boolean)

    fun setMultibandCompressorEnabled(enabled: Boolean)

    fun setDdcEnabled(enabled: Boolean)

    fun setDdcDevice(name: String)

    fun deleteVdcFile(name: String)

    fun setSpectrumExtensionEnabled(enabled: Boolean)

    fun setEqEnabled(enabled: Boolean)

    fun setEqBandCount(count: Int)

    fun setDynamicEqEnabled(enabled: Boolean)

    fun addDynamicEqBand()

    fun removeDynamicEqBand(index: Int)

    fun setConvolverEnabled(enabled: Boolean)

    fun setConvolverKernel(fileName: String)

    fun deleteKernelFile(name: String)

    fun setFieldSurroundEnabled(enabled: Boolean)

    fun setDiffSurroundEnabled(enabled: Boolean)

    fun setStereoImagerEnabled(enabled: Boolean)

    fun setHeadphoneSurroundEnabled(enabled: Boolean)

    fun setReverbEnabled(enabled: Boolean)

    fun setDynamicSystemEnabled(enabled: Boolean)

    fun setDynamicSystemPreset(presetId: Long)

    fun setDynamicSystemXLow(value: Int)

    fun setDynamicSystemXHigh(value: Int)

    fun setDynamicSystemYLow(value: Int)

    fun setDynamicSystemYHigh(value: Int)

    fun setDynamicSystemSideGainLow(value: Float)

    fun setDynamicSystemSideGainHigh(value: Float)

    fun addDynamicSystemPreset(name: String)

    fun deleteDynamicSystemPreset(presetId: Long)

    fun resetDynamicSystemCoefficients()

    fun setTubeSimulatorEnabled(enabled: Boolean)

    fun setPsychoacousticBassEnabled(enabled: Boolean)

    fun setBassEnabled(enabled: Boolean)

    fun setBassMonoEnabled(enabled: Boolean)

    fun setClarityEnabled(enabled: Boolean)

    fun setCureEnabled(enabled: Boolean)

    fun setAnalogXEnabled(enabled: Boolean)

    fun setSpeakerCorrectionEnabled(enabled: Boolean)
}

fun MainViewModel.asEffectActions(): EffectActions =
    object : EffectActions {
        override fun <T> applyPref(
            pref: EffectPref<T>,
            value: T,
        ) = this@asEffectActions.applyPref(pref, value)

        override fun <E> applyBandPref(
            pref: ListPref<E>,
            band: Int,
            value: E,
            count: Int,
        ) = this@asEffectActions.applyBandPref(pref, band, value, count)

        override fun setPlaybackGainControlEnabled(enabled: Boolean) =
            this@asEffectActions.setPlaybackGainControlEnabled(enabled)

        override fun setLufsEnabled(enabled: Boolean) = this@asEffectActions.setLufsEnabled(enabled)

        override fun setFetCompressorEnabled(enabled: Boolean) = this@asEffectActions.setFetCompressorEnabled(enabled)

        override fun setMultibandCompressorEnabled(enabled: Boolean) =
            this@asEffectActions.setMultibandCompressorEnabled(enabled)

        override fun setDdcEnabled(enabled: Boolean) = this@asEffectActions.setDdcEnabled(enabled)

        override fun setDdcDevice(name: String) = this@asEffectActions.setDdcDevice(name)

        override fun deleteVdcFile(name: String) {
            this@asEffectActions.deleteVdcFile(name)
        }

        override fun setSpectrumExtensionEnabled(enabled: Boolean) =
            this@asEffectActions.setSpectrumExtensionEnabled(enabled)

        override fun setEqEnabled(enabled: Boolean) = this@asEffectActions.setEqEnabled(enabled)

        override fun setEqBandCount(count: Int) = this@asEffectActions.setEqBandCount(count)

        override fun setDynamicEqEnabled(enabled: Boolean) = this@asEffectActions.setDynamicEqEnabled(enabled)

        override fun addDynamicEqBand() = this@asEffectActions.addDynamicEqBand()

        override fun removeDynamicEqBand(index: Int) = this@asEffectActions.removeDynamicEqBand(index)

        override fun setConvolverEnabled(enabled: Boolean) = this@asEffectActions.setConvolverEnabled(enabled)

        override fun setConvolverKernel(fileName: String) = this@asEffectActions.setConvolverKernel(fileName)

        override fun deleteKernelFile(name: String) {
            this@asEffectActions.deleteKernelFile(name)
        }

        override fun setFieldSurroundEnabled(enabled: Boolean) = this@asEffectActions.setFieldSurroundEnabled(enabled)

        override fun setDiffSurroundEnabled(enabled: Boolean) = this@asEffectActions.setDiffSurroundEnabled(enabled)

        override fun setStereoImagerEnabled(enabled: Boolean) = this@asEffectActions.setStereoImagerEnabled(enabled)

        override fun setHeadphoneSurroundEnabled(enabled: Boolean) =
            this@asEffectActions.setHeadphoneSurroundEnabled(enabled)

        override fun setReverbEnabled(enabled: Boolean) = this@asEffectActions.setReverbEnabled(enabled)

        override fun setDynamicSystemEnabled(enabled: Boolean) = this@asEffectActions.setDynamicSystemEnabled(enabled)

        override fun setDynamicSystemPreset(presetId: Long) = this@asEffectActions.setDynamicSystemPreset(presetId)

        override fun setDynamicSystemXLow(value: Int) = this@asEffectActions.setDynamicSystemXLow(value)

        override fun setDynamicSystemXHigh(value: Int) = this@asEffectActions.setDynamicSystemXHigh(value)

        override fun setDynamicSystemYLow(value: Int) = this@asEffectActions.setDynamicSystemYLow(value)

        override fun setDynamicSystemYHigh(value: Int) = this@asEffectActions.setDynamicSystemYHigh(value)

        override fun setDynamicSystemSideGainLow(value: Float) =
            this@asEffectActions.setDynamicSystemSideGainLow(value)

        override fun setDynamicSystemSideGainHigh(value: Float) =
            this@asEffectActions.setDynamicSystemSideGainHigh(value)

        override fun addDynamicSystemPreset(name: String) = this@asEffectActions.addDynamicSystemPreset(name)

        override fun deleteDynamicSystemPreset(presetId: Long) =
            this@asEffectActions.deleteDynamicSystemPreset(presetId)

        override fun resetDynamicSystemCoefficients() = this@asEffectActions.resetDynamicSystemCoefficients()

        override fun setTubeSimulatorEnabled(enabled: Boolean) = this@asEffectActions.setTubeSimulatorEnabled(enabled)

        override fun setPsychoacousticBassEnabled(enabled: Boolean) =
            this@asEffectActions.setPsychoacousticBassEnabled(enabled)

        override fun setBassEnabled(enabled: Boolean) = this@asEffectActions.setBassEnabled(enabled)

        override fun setBassMonoEnabled(enabled: Boolean) = this@asEffectActions.setBassMonoEnabled(enabled)

        override fun setClarityEnabled(enabled: Boolean) = this@asEffectActions.setClarityEnabled(enabled)

        override fun setCureEnabled(enabled: Boolean) = this@asEffectActions.setCureEnabled(enabled)

        override fun setAnalogXEnabled(enabled: Boolean) = this@asEffectActions.setAnalogXEnabled(enabled)

        override fun setSpeakerCorrectionEnabled(enabled: Boolean) =
            this@asEffectActions.setSpeakerCorrectionEnabled(enabled)
    }
