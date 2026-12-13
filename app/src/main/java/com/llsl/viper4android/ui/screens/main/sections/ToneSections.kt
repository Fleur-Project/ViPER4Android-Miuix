package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.LabeledDropdown
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.SliderEdit
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Audio
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.MemoryFunction
import top.yukonga.miuix.kmp.icon.symbol.Music1
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DdcSection(
    state: EffectState,
    vdcFiles: List<String>,
    actions: EffectActions,
) {
    val vals = state.ddc
    val enabled = vals.enable
    val device = vals.device

    val vdcNoneLabel = stringResource(R.string.label_none)
    val cdvOptions = listOf(vdcNoneLabel) + vdcFiles

    EffectSection(
        title = stringResource(R.string.section_ddc),
        enabled = enabled,
        onEnabledChange = actions::setDdcEnabled,
        descriptionRes = R.string.effect_desc_ddc,
        icon = MiuixIcons.Symbol.Earphones,
        summary = device.takeIf { it.isNotBlank() },
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_ddc_device),
            selectedValue = device.ifEmpty { vdcNoneLabel },
            options = cdvOptions,
            onOptionSelected = { _, value ->
                actions.setDdcDevice(if (value == vdcNoneLabel) "" else value)
            },
            onDeleteOption = { _, name -> actions.deleteVdcFile(name) },
            isOptionDeletable = { _, name -> name != vdcNoneLabel },
        )
    }
}

@Composable
fun SpectrumExtensionSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.spectrumExtension
    val enabled = vals.enable
    val strength = vals.strength
    val exciter = vals.exciter

    EffectSection(
        title = stringResource(R.string.section_spectrum_extension),
        enabled = enabled,
        onEnabledChange = actions::setSpectrumExtensionEnabled,
        descriptionRes = R.string.effect_desc_spectrum_extension,
        icon = MiuixIcons.Symbol.Audio,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_strength),
            value = strength.toFloat(),
            onValueChange = { actions.applyPref(Effects.spectrumExtension.strength, snapStep5(it, 2200, 8200)) },
            valueRange = 2200f..8200f,
            steps = 0,
            valueLabel = "$strength Hz",
            edit =
                SliderEdit(
                    displayValue = strength.toDouble(),
                    displayRange = 2200.0..8200.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = {
                        actions.applyPref(Effects.spectrumExtension.strength, it.roundToInt().coerceIn(2200, 8200))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_vse_exciter),
            value = exciter,
            onValueChange = { actions.applyPref(Effects.spectrumExtension.exciter, it) },
            valueRange = 0f..6f,
            valueLabel = String.format(Locale.US, "%.1fx", exciter),
            edit =
                SliderEdit(
                    displayValue = exciter.toDouble(),
                    displayRange = 0.0..6.0,
                    decimals = 1,
                    unit = "x",
                    onCommit = {
                        actions.applyPref(Effects.spectrumExtension.exciter, it.toFloat().coerceIn(0.0f, 6.0f))
                    },
                ),
        )
    }
}

@Composable
fun ConvolverSection(
    state: EffectState,
    kernelFiles: List<String>,
    actions: EffectActions,
) {
    val vals = state.convolver
    val enabled = vals.enable
    val kernel = vals.kernelFile
    val crossChannel = vals.crossChannel

    val kernelNoneLabel = stringResource(R.string.label_none)
    val kernelOptions = listOf(kernelNoneLabel) + kernelFiles

    EffectSection(
        title = stringResource(R.string.section_convolver),
        enabled = enabled,
        onEnabledChange = actions::setConvolverEnabled,
        descriptionRes = R.string.effect_desc_convolver,
        icon = MiuixIcons.Symbol.File,
        summary = kernel.takeIf { it.isNotBlank() },
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_convolver_kernel),
            selectedValue = kernel.ifEmpty { kernelNoneLabel },
            options = kernelOptions,
            onOptionSelected = { _, value ->
                actions.setConvolverKernel(if (value == kernelNoneLabel) "" else value)
            },
            onDeleteOption = { _, name -> actions.deleteKernelFile(name) },
            isOptionDeletable = { _, name -> name != kernelNoneLabel },
        )
        LabeledSlider(
            label = stringResource(R.string.label_convolver_cross_channel),
            value = crossChannel,
            onValueChange = { actions.applyPref(Effects.convolver.crossChannel, it) },
            valueRange = 0f..1f,
            valueLabel = "${(crossChannel * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (crossChannel * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    onCommit = {
                        actions.applyPref(
                            Effects.convolver.crossChannel,
                            (it / 100.0).toFloat().coerceIn(0.0f, 1.0f),
                        )
                    },
                ),
        )
    }
}

@Composable
fun TubeSimulatorSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.tubeSimulator
    val enabled = vals.enable
    val model = vals.model
    val drive = vals.drive
    val mix = vals.mix
    val modelOptions =
        listOf(
            stringResource(R.string.label_tube_model_12ax7),
            stringResource(R.string.label_tube_model_12au7),
            stringResource(R.string.label_tube_model_6n1p),
        )

    EffectSection(
        title = stringResource(R.string.section_tube_simulator),
        enabled = enabled,
        onEnabledChange = actions::setTubeSimulatorEnabled,
        descriptionRes = R.string.effect_desc_tube_simulator,
        icon = MiuixIcons.Symbol.Music1,
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_tube_model),
            selectedValue = modelOptions.getOrElse(model) { modelOptions.first() },
            options = modelOptions,
            onOptionSelected = { index, _ -> actions.applyPref(Effects.tubeSimulator.model, index) },
        )
        LabeledSlider(
            label = stringResource(R.string.label_tube_drive),
            value = drive,
            onValueChange = { actions.applyPref(Effects.tubeSimulator.drive, it) },
            valueRange = 0.0f..1.0f,
            valueLabel = String.format(Locale.US, "%.0f%%", drive * 100.0f),
            edit =
                SliderEdit(
                    displayValue = (drive * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(Effects.tubeSimulator.drive, (it / 100.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_tube_mix),
            value = mix,
            onValueChange = { actions.applyPref(Effects.tubeSimulator.mix, it) },
            valueRange = 0.0f..1.0f,
            valueLabel = String.format(Locale.US, "%.0f%%", mix * 100.0f),
            edit =
                SliderEdit(
                    displayValue = (mix * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(Effects.tubeSimulator.mix, (it / 100.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
    }
}

@Composable
fun AnalogXSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.analogX
    val enabled = vals.enable
    val mode = vals.mode

    val modeNames =
        listOf(
            stringResource(R.string.label_mild),
            stringResource(R.string.label_medium),
            stringResource(R.string.label_strong),
        )

    EffectSection(
        title = stringResource(R.string.section_analogx),
        enabled = enabled,
        onEnabledChange = actions::setAnalogXEnabled,
        descriptionRes = R.string.effect_desc_analogx,
        icon = MiuixIcons.Symbol.MemoryFunction,
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_mode),
            selectedValue = modeNames.getOrElse(mode) { modeNames[0] },
            options = modeNames,
            onOptionSelected = { index, _ -> actions.applyPref(Effects.analogX.mode, index) },
        )
    }
}
