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
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.HealthyPhoneUsage
import top.yukonga.miuix.kmp.icon.symbol.SoundVibration
import top.yukonga.miuix.kmp.icon.symbol.StereoSpeaker
import top.yukonga.miuix.kmp.icon.symbol.Surround
import top.yukonga.miuix.kmp.icon.symbol.WholeHouseAudio
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FieldSurroundSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.fieldSurround
    val enabled = vals.enable
    val widening = vals.widening
    val midImage = vals.midImage
    val depth = vals.depth

    EffectSection(
        title = stringResource(R.string.section_field_surround),
        enabled = enabled,
        onEnabledChange = actions::setFieldSurroundEnabled,
        descriptionRes = R.string.effect_desc_field_surround,
        icon = MiuixIcons.Symbol.Surround,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_field_surround_widening),
            value = widening,
            onValueChange = { actions.applyPref(Effects.fieldSurround.widening, it) },
            valueRange = 0f..8f,
            steps = 7,
            valueLabel = widening.roundToInt().toString(),
            edit =
                SliderEdit(
                    displayValue = widening.toDouble(),
                    displayRange = 0.0..8.0,
                    decimals = 0,
                    onCommit = { actions.applyPref(Effects.fieldSurround.widening, it.toFloat().coerceIn(0.0f, 8.0f)) },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_field_surround_mid_image),
            value = midImage,
            onValueChange = { actions.applyPref(Effects.fieldSurround.midImage, it) },
            valueRange = 1f..2f,
            valueLabel = String.format(Locale.US, "%.1f", midImage),
            edit =
                SliderEdit(
                    displayValue = midImage.toDouble(),
                    displayRange = 1.0..2.0,
                    decimals = 1,
                    onCommit = { actions.applyPref(Effects.fieldSurround.midImage, it.toFloat().coerceIn(1.0f, 2.0f)) },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_depth),
            value = depth.toFloat(),
            onValueChange = { actions.applyPref(Effects.fieldSurround.depth, it.roundToInt()) },
            valueRange = 200f..950f,
            valueLabel = "${((depth - 200) / 750.0 * 100.0).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = ((depth - 200) / 750.0 * 100.0),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.fieldSurround.depth,
                            (it / 100.0 * 750.0 + 200.0).roundToInt().coerceIn(200, 950),
                        )
                    },
                ),
        )
    }
}

@Composable
fun DiffSurroundSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.diffSurround
    val enabled = vals.enable
    val delay = vals.delay
    val reverse = vals.reverse
    val wetDryMix = vals.wetDryMix
    val lpCutoff = vals.lpCutoff

    EffectSection(
        title = stringResource(R.string.section_diff_surround),
        enabled = enabled,
        onEnabledChange = actions::setDiffSurroundEnabled,
        descriptionRes = R.string.effect_desc_diff_surround,
        icon = MiuixIcons.Symbol.WholeHouseAudio,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_delay),
            value = delay,
            onValueChange = { actions.applyPref(Effects.diffSurround.delay, it) },
            valueRange = 1f..20f,
            steps = 18,
            valueLabel = "${delay.roundToInt()} ms",
            edit =
                SliderEdit(
                    displayValue = delay.toDouble(),
                    displayRange = 1.0..20.0,
                    decimals = 0,
                    unit = "ms",
                    onCommit = { actions.applyPref(Effects.diffSurround.delay, it.toFloat().coerceIn(1.0f, 20.0f)) },
                ),
        )
        LabeledSwitch(
            label = stringResource(R.string.label_diff_surround_reverse),
            checked = reverse,
            onCheckedChange = { actions.applyPref(Effects.diffSurround.reverse, it) },
        )
        LabeledSlider(
            label = stringResource(R.string.label_diff_surround_wet_dry_mix),
            value = wetDryMix,
            onValueChange = { actions.applyPref(Effects.diffSurround.wetDryMix, it) },
            valueRange = 0f..1f,
            valueLabel = "${(wetDryMix * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (wetDryMix * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.diffSurround.wetDryMix,
                            (it / 100.0).toFloat().coerceIn(0.0f, 1.0f),
                        )
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_diff_surround_lp_cutoff),
            value = lpCutoff.toFloat(),
            onValueChange = { actions.applyPref(Effects.diffSurround.lpCutoff, snapStep5(it, 0, 20000)) },
            valueRange = 0f..20000f,
            steps = 0,
            valueLabel = if (lpCutoff == 0) stringResource(R.string.label_off) else "$lpCutoff Hz",
            edit =
                SliderEdit(
                    displayValue = lpCutoff.toDouble(),
                    displayRange = 0.0..20000.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = { actions.applyPref(Effects.diffSurround.lpCutoff, it.roundToInt().coerceIn(0, 20000)) },
                ),
        )
    }
}

@Composable
fun StereoImagerSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.stereoImager
    val enabled = vals.enable
    val lowWidth = vals.lowWidth
    val midWidth = vals.midWidth
    val highWidth = vals.highWidth
    val lowCrossover = vals.lowCrossover
    val highCrossover = vals.highCrossover

    EffectSection(
        title = stringResource(R.string.section_stereo_imager),
        enabled = enabled,
        onEnabledChange = actions::setStereoImagerEnabled,
        descriptionRes = R.string.effect_desc_stereo_imager,
        icon = MiuixIcons.Symbol.StereoSpeaker,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_stereo_imager_low_width),
            value = lowWidth,
            onValueChange = { actions.applyPref(Effects.stereoImager.lowWidth, it) },
            valueRange = 0f..2f,
            valueLabel = "${(lowWidth * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (lowWidth * 100.0f).toDouble(),
                    displayRange = 0.0..200.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.stereoImager.lowWidth,
                            (it / 100.0).toFloat().coerceIn(0.0f, 2.0f),
                        )
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_stereo_imager_mid_width),
            value = midWidth,
            onValueChange = { actions.applyPref(Effects.stereoImager.midWidth, it) },
            valueRange = 0f..2f,
            valueLabel = "${(midWidth * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (midWidth * 100.0f).toDouble(),
                    displayRange = 0.0..200.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.stereoImager.midWidth,
                            (it / 100.0).toFloat().coerceIn(0.0f, 2.0f),
                        )
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_stereo_imager_high_width),
            value = highWidth,
            onValueChange = { actions.applyPref(Effects.stereoImager.highWidth, it) },
            valueRange = 0f..2f,
            valueLabel = "${(highWidth * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (highWidth * 100.0f).toDouble(),
                    displayRange = 0.0..200.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(
                            Effects.stereoImager.highWidth,
                            (it / 100.0).toFloat().coerceIn(0.0f, 2.0f),
                        )
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_stereo_imager_low_crossover),
            value = lowCrossover.toFloat(),
            onValueChange = { actions.applyPref(Effects.stereoImager.lowCrossover, it.roundToInt()) },
            valueRange = 80f..400f,
            steps = 63,
            valueLabel = "$lowCrossover Hz",
            edit =
                SliderEdit(
                    displayValue = lowCrossover.toDouble(),
                    displayRange = 80.0..400.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = {
                        actions.applyPref(Effects.stereoImager.lowCrossover, it.roundToInt().coerceIn(80, 400))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_stereo_imager_high_crossover),
            value = highCrossover.toFloat(),
            onValueChange = { actions.applyPref(Effects.stereoImager.highCrossover, snapStep5(it, 2000, 8000)) },
            valueRange = 2000f..8000f,
            steps = 0,
            valueLabel = "$highCrossover Hz",
            edit =
                SliderEdit(
                    displayValue = highCrossover.toDouble(),
                    displayRange = 2000.0..8000.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = {
                        actions.applyPref(Effects.stereoImager.highCrossover, it.roundToInt().coerceIn(2000, 8000))
                    },
                ),
        )
    }
}

@Composable
fun HeadphoneSurroundSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.headphoneSurround
    val enabled = vals.enable
    val quality = vals.quality

    EffectSection(
        title = stringResource(R.string.section_headphone_surround),
        enabled = enabled,
        onEnabledChange = actions::setHeadphoneSurroundEnabled,
        descriptionRes = R.string.effect_desc_headphone_surround,
        icon = MiuixIcons.Symbol.Earphones,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_vhe_quality),
            value = quality.toFloat(),
            onValueChange = { actions.applyPref(Effects.headphoneSurround.quality, it.roundToInt()) },
            valueRange = 0f..4f,
            steps = 3,
            edit =
                SliderEdit(
                    displayValue = quality.toDouble(),
                    displayRange = 0.0..4.0,
                    decimals = 0,
                    onCommit = { actions.applyPref(Effects.headphoneSurround.quality, it.roundToInt().coerceIn(0, 4)) },
                ),
        )
    }
}

@Composable
fun ReverberationSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.reverb
    val enabled = vals.enable
    val roomSize = vals.roomSize
    val width = vals.width
    val damp = vals.damp
    val wet = vals.wet
    val dry = vals.dry

    EffectSection(
        title = stringResource(R.string.section_reverb),
        enabled = enabled,
        onEnabledChange = actions::setReverbEnabled,
        descriptionRes = R.string.effect_desc_reverb,
        icon = MiuixIcons.Symbol.SoundVibration,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_reverb_room_size),
            value = roomSize,
            onValueChange = { actions.applyPref(Effects.reverb.roomSize, it) },
            valueRange = 0f..1f,
            valueLabel = (roomSize * 10.0f).roundToInt().toString(),
            edit =
                SliderEdit(
                    displayValue = (roomSize * 10.0f).toDouble(),
                    displayRange = 0.0..10.0,
                    decimals = 0,
                    onCommit = {
                        actions.applyPref(Effects.reverb.roomSize, (it / 10.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_width),
            value = width,
            onValueChange = { actions.applyPref(Effects.reverb.width, it) },
            valueRange = 0f..1f,
            valueLabel = (width * 10.0f).roundToInt().toString(),
            edit =
                SliderEdit(
                    displayValue = (width * 10.0f).toDouble(),
                    displayRange = 0.0..10.0,
                    decimals = 0,
                    onCommit = {
                        actions.applyPref(Effects.reverb.width, (it / 10.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_reverb_dampening),
            value = damp,
            onValueChange = { actions.applyPref(Effects.reverb.damp, it) },
            valueRange = 0f..1f,
            valueLabel = (damp * 10.0f).roundToInt().toString(),
            edit =
                SliderEdit(
                    displayValue = (damp * 10.0f).toDouble(),
                    displayRange = 0.0..10.0,
                    decimals = 0,
                    onCommit = {
                        actions.applyPref(Effects.reverb.damp, (it / 10.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_reverb_wet),
            value = wet,
            onValueChange = { actions.applyPref(Effects.reverb.wet, it) },
            valueRange = 0f..1f,
            valueLabel = "${(wet * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (wet * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(Effects.reverb.wet, (it / 100.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_reverb_dry),
            value = dry,
            onValueChange = { actions.applyPref(Effects.reverb.dry, it) },
            valueRange = 0f..1f,
            valueLabel = "${(dry * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (dry * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(Effects.reverb.dry, (it / 100.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )
    }
}

@Composable
fun AuditoryProtectionSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.cure
    val enabled = vals.enable
    val crossfeedPreset = vals.crossfeedPreset

    val strengthNames =
        listOf(
            stringResource(R.string.label_mild),
            stringResource(R.string.label_medium),
            stringResource(R.string.label_strong),
        )

    EffectSection(
        title = stringResource(R.string.section_cure),
        enabled = enabled,
        onEnabledChange = actions::setCureEnabled,
        descriptionRes = R.string.effect_desc_cure,
        icon = MiuixIcons.Symbol.HealthyPhoneUsage,
    ) {
        LabeledDropdown(
            label = stringResource(R.string.label_cure_strength),
            selectedValue = strengthNames.getOrElse(crossfeedPreset) { strengthNames[0] },
            options = strengthNames,
            onOptionSelected = { index, _ ->
                actions.applyPref(Effects.cure.crossfeedPreset, index)
            },
        )
    }
}
