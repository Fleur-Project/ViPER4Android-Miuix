package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.LabeledDropdown
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.LabeledSwitch
import com.llsl.viper4android.ui.components.SliderEdit
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HearingAid
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PsychoacousticBassSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.psychoacousticBass
    val enabled = vals.enable
    val cutoff = vals.cutoff
    val intensity = vals.intensity
    val harmonicOrder = vals.harmonicOrder
    val originalLevel = vals.originalLevel

    val harmonicNames =
        listOf(
            stringResource(R.string.harmonic_2nd),
            stringResource(R.string.harmonic_3rd),
            stringResource(R.string.harmonic_4th),
            stringResource(R.string.harmonic_5th),
        )
    val harmonicValues = listOf(2, 3, 4, 5)
    val harmonicIndex = harmonicValues.indexOf(harmonicOrder).coerceAtLeast(0)

    EffectSection(
        title = stringResource(R.string.section_psycho_bass),
        enabled = enabled,
        onEnabledChange = actions::setPsychoacousticBassEnabled,
        descriptionRes = R.string.effect_desc_psychoacoustic_bass,
        icon = MiuixIcons.Symbol.Speaker,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_psycho_bass_cutoff),
            value = cutoff.toFloat(),
            onValueChange = { actions.applyPref(Effects.psychoacousticBass.cutoff, it.roundToInt()) },
            valueRange = 60f..150f,
            valueLabel = "$cutoff Hz",
            edit =
                SliderEdit(
                    displayValue = cutoff.toDouble(),
                    displayRange = 60.0..150.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = {
                        actions.applyPref(Effects.psychoacousticBass.cutoff, it.roundToInt().coerceIn(60, 150))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_psycho_bass_intensity),
            value = intensity,
            onValueChange = { actions.applyPref(Effects.psychoacousticBass.intensity, it) },
            valueRange = 0f..1f,
            valueLabel = "${(intensity * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (intensity * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.psychoacousticBass.intensity,
                            (it / 100.0).toFloat().coerceIn(0.0f, 1.0f),
                        )
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_psycho_bass_harmonic_order),
            value = harmonicOrder.toFloat(),
            onValueChange = { actions.applyPref(Effects.psychoacousticBass.harmonicOrder, it.roundToInt()) },
            valueRange = 2f..5f,
            steps = 2,
            valueLabel = harmonicNames[harmonicIndex],
        )
        LabeledSlider(
            label = stringResource(R.string.label_psycho_bass_ori_bass_level),
            value = originalLevel,
            onValueChange = { actions.applyPref(Effects.psychoacousticBass.originalLevel, it) },
            valueRange = 0f..1f,
            valueLabel = "${(originalLevel * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (originalLevel * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.psychoacousticBass.originalLevel,
                            (it / 100.0).toFloat().coerceIn(0.0f, 1.0f),
                        )
                    },
                ),
        )
    }
}

@Composable
fun ViperBassSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.bass
    BassVariantSection(
        title = stringResource(R.string.section_viper_bass),
        enabled = vals.enable,
        mode = vals.mode,
        frequency = vals.frequency,
        gain = vals.gain,
        antiPop = vals.antiPop,
        descriptionRes = R.string.effect_desc_viper_bass,
        onEnabledChange = actions::setBassEnabled,
        onModeChange = { actions.applyPref(Effects.bass.mode, it) },
        onFrequencyChange = { actions.applyPref(Effects.bass.frequency, it) },
        onGainChange = { actions.applyPref(Effects.bass.gain, it) },
        onAntiPopChange = { actions.applyPref(Effects.bass.antiPop, it) },
    )
}

@Composable
fun ViperBassMonoSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.bassMono
    BassVariantSection(
        title = stringResource(R.string.section_viper_bass_mono),
        enabled = vals.enable,
        mode = vals.mode,
        frequency = vals.frequency,
        gain = vals.gain,
        antiPop = vals.antiPop,
        descriptionRes = R.string.effect_desc_viper_bass_mono,
        onEnabledChange = actions::setBassMonoEnabled,
        onModeChange = { actions.applyPref(Effects.bassMono.mode, it) },
        onFrequencyChange = { actions.applyPref(Effects.bassMono.frequency, it) },
        onGainChange = { actions.applyPref(Effects.bassMono.gain, it) },
        onAntiPopChange = { actions.applyPref(Effects.bassMono.antiPop, it) },
    )
}

@Composable
private fun BassVariantSection(
    title: String,
    enabled: Boolean,
    mode: Int,
    frequency: Int,
    gain: Float,
    antiPop: Boolean,
    descriptionRes: Int,
    onEnabledChange: (Boolean) -> Unit,
    onModeChange: (Int) -> Unit,
    onFrequencyChange: (Int) -> Unit,
    onGainChange: (Float) -> Unit,
    onAntiPopChange: (Boolean) -> Unit,
) {
    val modeNames =
        listOf(
            stringResource(R.string.bass_mode_natural),
            stringResource(R.string.bass_mode_pure),
            stringResource(R.string.bass_mode_subwoofer),
        )

    EffectSection(
        title = title,
        enabled = enabled,
        onEnabledChange = onEnabledChange,
        descriptionRes = descriptionRes,
        icon = MiuixIcons.Symbol.Music2,
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_mode),
            selectedValue = modeNames.getOrElse(mode) { modeNames[0] },
            options = modeNames,
            onOptionSelected = { index, _ -> onModeChange(index) },
        )
        if (mode != 2) {
            LabeledSlider(
                label = stringResource(R.string.label_frequency),
                value = frequency.toFloat(),
                onValueChange = { onFrequencyChange(it.roundToInt()) },
                valueRange = 15f..150f,
                steps = 134,
                valueLabel = "$frequency Hz",
                edit =
                    SliderEdit(
                        displayValue = frequency.toDouble(),
                        displayRange = 15.0..150.0,
                        decimals = 0,
                        unit = "Hz",
                        onCommit = { onFrequencyChange(it.roundToInt().coerceIn(15, 150)) },
                    ),
            )
        }
        LabeledSlider(
            label = stringResource(R.string.label_gain),
            value = gain,
            onValueChange = onGainChange,
            valueRange = 0.5f..10.0f,
            valueLabel = String.format(Locale.US, "%.1fx", gain),
            edit =
                SliderEdit(
                    displayValue = gain.toDouble(),
                    displayRange = 0.5..10.0,
                    decimals = 1,
                    unit = "x",
                    onCommit = { onGainChange(it.toFloat().coerceIn(0.5f, 10.0f)) },
                ),
        )
        LabeledSwitch(
            label = stringResource(R.string.label_bass_anti_pop),
            checked = antiPop,
            onCheckedChange = onAntiPopChange,
        )
    }
}

@Composable
fun ViperClaritySection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.clarity
    val enabled = vals.enable
    val mode = vals.mode
    val gain = vals.gain

    val modeNames =
        listOf(
            stringResource(R.string.clarity_mode_natural),
            stringResource(R.string.clarity_mode_ozone),
            stringResource(R.string.clarity_mode_xhifi),
        )

    EffectSection(
        title = stringResource(R.string.section_viper_clarity),
        enabled = enabled,
        onEnabledChange = actions::setClarityEnabled,
        descriptionRes = R.string.effect_desc_viper_clarity,
        icon = MiuixIcons.Symbol.HearingAid,
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_mode),
            selectedValue = modeNames.getOrElse(mode) { modeNames[0] },
            options = modeNames,
            onOptionSelected = { index, _ -> actions.applyPref(Effects.clarity.mode, index) },
        )
        LabeledSlider(
            label = stringResource(R.string.label_gain),
            value = gain,
            onValueChange = { actions.applyPref(Effects.clarity.gain, it) },
            valueRange = 0f..4.5f,
            valueLabel = String.format(Locale.US, "%.1fx", gain),
            edit =
                SliderEdit(
                    displayValue = gain.toDouble(),
                    displayRange = 0.0..4.5,
                    decimals = 1,
                    unit = "x",
                    onCommit = { actions.applyPref(Effects.clarity.gain, it.toFloat().coerceIn(0.0f, 4.5f)) },
                ),
        )
    }
}
