package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.InputDialog
import com.llsl.viper4android.ui.components.LabeledDropdown
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.PresetActionButtonsRow
import com.llsl.viper4android.ui.components.SliderEdit
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.resolvePresetName
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.EarphonesWithMicrophone
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PlaybackGainSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.playbackGainControl
    val enabled = vals.enable
    val strength = vals.strength
    val maxGain = vals.maxGain
    val threshold = vals.outputThreshold

    EffectSection(
        title = stringResource(R.string.section_agc),
        enabled = enabled,
        onEnabledChange = actions::setPlaybackGainControlEnabled,
        descriptionRes = R.string.effect_desc_playback_gain_control,
        icon = MiuixIcons.Symbol.VolumeUp,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_strength),
            value = strength,
            onValueChange = { actions.applyPref(Effects.playbackGainControl.strength, it) },
            valueRange = 0.5f..3.0f,
            valueLabel = String.format(Locale.US, "%.1fx", strength),
            edit =
                SliderEdit(
                    displayValue = strength.toDouble(),
                    displayRange = 0.5..3.0,
                    decimals = 1,
                    unit = "x",
                    onCommit = {
                        actions.applyPref(Effects.playbackGainControl.strength, it.toFloat().coerceIn(0.5f, 3.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_max_gain),
            value = maxGain,
            onValueChange = { actions.applyPref(Effects.playbackGainControl.maxGain, it) },
            valueRange = 1.0f..10.0f,
            valueLabel = String.format(Locale.US, "%.1fx", maxGain),
            edit =
                SliderEdit(
                    displayValue = maxGain.toDouble(),
                    displayRange = 1.0..10.0,
                    decimals = 1,
                    unit = "x",
                    onCommit = {
                        actions.applyPref(Effects.playbackGainControl.maxGain, it.toFloat().coerceIn(1.0f, 10.0f))
                    },
                ),
        )
        val threshDb = if (threshold > 0) scaleToDb(threshold) else -99.9
        LabeledSlider(
            label = stringResource(R.string.label_agc_output_threshold),
            value = threshold,
            onValueChange = { actions.applyPref(Effects.playbackGainControl.outputThreshold, it) },
            valueRange = 0.3f..1.0f,
            valueLabel = String.format(Locale.US, "%.1f dB", threshDb),
            edit =
                SliderEdit(
                    displayValue = threshDb,
                    displayRange = scaleToDb(0.3)..scaleToDb(1.0),
                    decimals = 1,
                    unit = "dB",
                    onCommit = {
                        actions.applyPref(
                            Effects.playbackGainControl.outputThreshold,
                            dbToScale(it).coerceIn(0.3f, 1.0f),
                        )
                    },
                ),
        )
    }
}

@Composable
fun LUFSTargetingSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.lufs
    val enabled = vals.enable
    val target = vals.target
    val maxGain = vals.maxGain
    val speed = vals.speed

    val speedNames =
        listOf(
            stringResource(R.string.label_lufs_speed_slow),
            stringResource(R.string.label_lufs_speed_medium),
            stringResource(R.string.label_lufs_speed_fast),
        )

    EffectSection(
        title = stringResource(R.string.section_lufs_targeting),
        enabled = enabled,
        onEnabledChange = actions::setLufsEnabled,
        descriptionRes = R.string.effect_desc_lufs_targeting,
        icon = MiuixIcons.Symbol.SoundWave,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_lufs_target_lufs),
            value = target,
            onValueChange = { actions.applyPref(Effects.lufs.target, it) },
            valueRange = -24f..-8f,
            valueLabel = String.format(Locale.US, "%.1f LUFS", target),
            edit =
                SliderEdit(
                    displayValue = target.toDouble(),
                    displayRange = -24.0..-8.0,
                    decimals = 1,
                    unit = "LUFS",
                    onCommit = { actions.applyPref(Effects.lufs.target, it.toFloat().coerceIn(-24.0f, -8.0f)) },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_max_gain),
            value = maxGain,
            onValueChange = { actions.applyPref(Effects.lufs.maxGain, it) },
            valueRange = 0f..12f,
            valueLabel = String.format(Locale.US, "%.1f dB", maxGain),
            edit =
                SliderEdit(
                    displayValue = maxGain.toDouble(),
                    displayRange = 0.0..12.0,
                    decimals = 1,
                    unit = "dB",
                    onCommit = { actions.applyPref(Effects.lufs.maxGain, it.toFloat().coerceIn(0.0f, 12.0f)) },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_lufs_speed),
            value = speed.toFloat(),
            onValueChange = { actions.applyPref(Effects.lufs.speed, it.roundToInt()) },
            valueRange = 0f..2f,
            steps = 1,
            valueLabel = speedNames.getOrElse(speed) { speedNames[1] },
        )
    }
}

@Composable
fun DynamicSystemSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.dynamicSystem
    val enabled = vals.enable
    val strength = vals.strength
    val dsPresetId = vals.presetId
    val dsPresets = vals.presets
    val xLow = vals.xLow
    val xHigh = vals.xHigh
    val yLow = vals.yLow
    val yHigh = vals.yHigh
    val sideGainLow = vals.sideGainLow
    val sideGainHigh = vals.sideGainHigh

    var showSaveDialog by remember { mutableStateOf(false) }
    var mountSaveDialog by remember { mutableStateOf(false) }
    var deletePresetId by remember { mutableStateOf<Long?>(null) }

    EffectSection(
        title = stringResource(R.string.section_dynamic_system),
        enabled = enabled,
        onEnabledChange = actions::setDynamicSystemEnabled,
        descriptionRes = R.string.effect_desc_dynamic_system,
        icon = MiuixIcons.Symbol.EarphonesWithMicrophone,
    ) {
        val presetName =
            dsPresets.find { it.id == dsPresetId }?.let { resolvePresetName(it) }
                ?: stringResource(R.string.label_custom)
        LabeledDropdown(
            label = stringResource(R.string.label_preset),
            selectedValue = presetName,
            options = dsPresets.map { resolvePresetName(it) },
            onOptionSelected = { index, _ -> actions.setDynamicSystemPreset(dsPresets[index].id) },
        )

        PresetActionButtonsRow(
            canDelete = dsPresetId != null,
            onSave = {
                mountSaveDialog = true
                showSaveDialog = true
            },
            onDelete = { deletePresetId = dsPresetId },
            onReset = actions::resetDynamicSystemCoefficients,
            modifier = Modifier.padding(vertical = UiDimens.Small),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_strength),
            value = strength,
            onValueChange = { actions.applyPref(Effects.dynamicSystem.strength, it) },
            valueRange = 0f..1f,
            valueLabel = "${(strength * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (strength * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = {
                        actions.applyPref(Effects.dynamicSystem.strength, (it / 100.0).toFloat().coerceIn(0.0f, 1.0f))
                    },
                ),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_x_low_freq),
            value = xLow.toFloat(),
            onValueChange = { actions.setDynamicSystemXLow(snapStep5(it, 0, 2400)) },
            valueRange = 0f..2400f,
            steps = 0,
            valueLabel = "$xLow Hz",
            edit =
                SliderEdit(
                    displayValue = xLow.toDouble(),
                    displayRange = 0.0..2400.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = { actions.setDynamicSystemXLow(it.roundToInt().coerceIn(0, 2400)) },
                ),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_x_high_freq),
            value = xHigh.toFloat(),
            onValueChange = { actions.setDynamicSystemXHigh(snapStep5(it, 0, 12000)) },
            valueRange = 0f..12000f,
            steps = 0,
            valueLabel = "$xHigh Hz",
            edit =
                SliderEdit(
                    displayValue = xHigh.toDouble(),
                    displayRange = 0.0..12000.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = { actions.setDynamicSystemXHigh(it.roundToInt().coerceIn(0, 12000)) },
                ),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_y_low_freq),
            value = yLow.toFloat(),
            onValueChange = { actions.setDynamicSystemYLow(it.roundToInt()) },
            valueRange = 0f..200f,
            steps = 0,
            valueLabel = "$yLow Hz",
            edit =
                SliderEdit(
                    displayValue = yLow.toDouble(),
                    displayRange = 0.0..200.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = { actions.setDynamicSystemYLow(it.roundToInt().coerceIn(0, 200)) },
                ),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_y_high_freq),
            value = yHigh.toFloat(),
            onValueChange = { actions.setDynamicSystemYHigh(it.roundToInt()) },
            valueRange = 0f..300f,
            steps = (300 / 5) - 1,
            valueLabel = "$yHigh Hz",
            edit =
                SliderEdit(
                    displayValue = yHigh.toDouble(),
                    displayRange = 0.0..300.0,
                    decimals = 0,
                    unit = "Hz",
                    onCommit = { actions.setDynamicSystemYHigh(it.roundToInt().coerceIn(0, 300)) },
                ),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_side_gain_low),
            value = sideGainLow,
            onValueChange = actions::setDynamicSystemSideGainLow,
            valueRange = 0f..1f,
            valueLabel = "${(sideGainLow * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (sideGainLow * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = { actions.setDynamicSystemSideGainLow((it / 100.0).toFloat().coerceIn(0.0f, 1.0f)) },
                ),
        )

        LabeledSlider(
            label = stringResource(R.string.label_dynamic_system_side_gain_high),
            value = sideGainHigh,
            onValueChange = actions::setDynamicSystemSideGainHigh,
            valueRange = 0f..1f,
            valueLabel = "${(sideGainHigh * 100.0f).roundToInt()}%",
            edit =
                SliderEdit(
                    displayValue = (sideGainHigh * 100.0f).toDouble(),
                    displayRange = 0.0..100.0,
                    decimals = 0,
                    unit = "%",
                    onCommit = { actions.setDynamicSystemSideGainHigh((it / 100.0).toFloat().coerceIn(0.0f, 1.0f)) },
                ),
        )
    }

    if (mountSaveDialog) {
        InputDialog(
            title = stringResource(R.string.preset_save_title),
            initialValue = "",
            confirmLabel = stringResource(android.R.string.ok),
            onConfirm = { name ->
                actions.addDynamicSystemPreset(name)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false },
            placeholder = stringResource(R.string.preset_name_hint),
            show = showSaveDialog,
            onDismissFinished = {
                if (!showSaveDialog) mountSaveDialog = false
            },
        )
    }

    var lastDeletePresetId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(deletePresetId) {
        if (deletePresetId != null) lastDeletePresetId = deletePresetId
    }

    lastDeletePresetId?.let { targetId ->
        val targetName =
            dsPresets.find { it.id == targetId }?.let { resolvePresetName(it) }
                ?: stringResource(R.string.label_custom)
        ConfirmDialog(
            title = stringResource(R.string.preset_delete_title),
            body = stringResource(R.string.preset_delete_confirm, targetName),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                actions.deleteDynamicSystemPreset(targetId)
                deletePresetId = null
            },
            onDismiss = { deletePresetId = null },
            show = deletePresetId != null,
            onDismissFinished = {
                if (deletePresetId == null) lastDeletePresetId = null
            },
        )
    }
}
