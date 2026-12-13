package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.compressorDbToRaw
import com.llsl.viper4android.effect.compressorMsToSeconds
import com.llsl.viper4android.effect.compressorRatioToRaw
import com.llsl.viper4android.effect.compressorRawToDb
import com.llsl.viper4android.effect.compressorRawToRatio
import com.llsl.viper4android.effect.compressorSecondsToMs
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.LabeledSwitch
import com.llsl.viper4android.ui.components.SliderEdit
import java.util.Locale
import kotlin.math.roundToInt

/** Shared dynamics parameters used by both single-band FET and multiband compressors. */
@Composable
internal fun CompressorBandControls(
    threshold: Float,
    ratio: Float,
    kneeAuto: Boolean,
    knee: Float,
    kneeMulti: Float,
    gainAuto: Boolean,
    gain: Float,
    attackAuto: Boolean,
    attack: Float,
    maxAttack: Float,
    releaseAuto: Boolean,
    release: Float,
    maxRelease: Float,
    crest: Float,
    adapt: Float,
    noClip: Boolean,
    onThresholdChange: (Float) -> Unit,
    onRatioChange: (Float) -> Unit,
    onKneeAutoChange: (Boolean) -> Unit,
    onKneeChange: (Float) -> Unit,
    onKneeMultiChange: (Float) -> Unit,
    onGainAutoChange: (Boolean) -> Unit,
    onGainChange: (Float) -> Unit,
    onAttackAutoChange: (Boolean) -> Unit,
    onAttackChange: (Float) -> Unit,
    onMaxAttackChange: (Float) -> Unit,
    onReleaseAutoChange: (Boolean) -> Unit,
    onReleaseChange: (Float) -> Unit,
    onMaxReleaseChange: (Float) -> Unit,
    onCrestChange: (Float) -> Unit,
    onAdaptChange: (Float) -> Unit,
    onNoClipChange: (Boolean) -> Unit,
) {
    val thresholdDb = compressorRawToDb(threshold)
    val ratioDisplay = compressorRawToRatio(ratio)
    val kneeDb = compressorRawToDb(knee)
    val gainDb = compressorRawToDb(gain)
    val attackMs = compressorSecondsToMs(attack)
    val maxAttackMs = compressorSecondsToMs(maxAttack)
    val releaseMs = compressorSecondsToMs(release)
    val maxReleaseMs = compressorSecondsToMs(maxRelease)
    val crestMs = compressorSecondsToMs(crest)

    LabeledSlider(
        label = stringResource(R.string.label_threshold),
        value = thresholdDb,
        onValueChange = { onThresholdChange(compressorDbToRaw(it)) },
        valueRange = -48f..0f,
        valueLabel = "${thresholdDb.roundToInt()} dB",
        edit =
            SliderEdit(
                displayValue = thresholdDb.toDouble(),
                displayRange = -48.0..0.0,
                decimals = 0,
                unit = "dB",
                onCommit = { onThresholdChange(compressorDbToRaw(it.toFloat().coerceIn(-48.0f, 0.0f))) },
            ),
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_ratio),
        value = ratioDisplay,
        onValueChange = { onRatioChange(compressorRatioToRaw(it)) },
        valueRange = 0f..2f,
        valueLabel = String.format(Locale.US, "%.1f", ratioDisplay),
        edit =
            SliderEdit(
                displayValue = ratioDisplay.toDouble(),
                displayRange = 0.0..2.0,
                decimals = 1,
                onCommit = { onRatioChange(compressorRatioToRaw(it.toFloat().coerceIn(0.0f, 2.0f))) },
            ),
    )
    LabeledSwitch(
        label = stringResource(R.string.label_fet_auto_knee),
        checked = kneeAuto,
        onCheckedChange = onKneeAutoChange,
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_knee),
        value = kneeDb,
        onValueChange = { onKneeChange(compressorDbToRaw(it)) },
        valueRange = 0f..12f,
        enabled = !kneeAuto,
        valueLabel = "${kneeDb.roundToInt()} dB",
        edit =
            SliderEdit(
                displayValue = kneeDb.toDouble(),
                displayRange = 0.0..12.0,
                decimals = 0,
                unit = "dB",
                onCommit = { onKneeChange(compressorDbToRaw(it.toFloat().coerceIn(0.0f, 12.0f))) },
            ),
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_knee_multi),
        value = kneeMulti,
        onValueChange = onKneeMultiChange,
        valueRange = 0f..4f,
        valueLabel = String.format(Locale.US, "%.1fx", kneeMulti),
        edit =
            SliderEdit(
                displayValue = kneeMulti.toDouble(),
                displayRange = 0.0..4.0,
                decimals = 1,
                unit = "x",
                onCommit = { onKneeMultiChange(it.toFloat().coerceIn(0.0f, 4.0f)) },
            ),
    )
    LabeledSwitch(
        label = stringResource(R.string.label_fet_auto_gain),
        checked = gainAuto,
        onCheckedChange = onGainAutoChange,
    )
    LabeledSlider(
        label = stringResource(R.string.label_gain),
        value = gainDb,
        onValueChange = { onGainChange(compressorDbToRaw(it)) },
        valueRange = 0f..24f,
        enabled = !gainAuto,
        valueLabel = "${gainDb.roundToInt()} dB",
        edit =
            SliderEdit(
                displayValue = gainDb.toDouble(),
                displayRange = 0.0..24.0,
                decimals = 0,
                unit = "dB",
                onCommit = { onGainChange(compressorDbToRaw(it.toFloat().coerceIn(0.0f, 24.0f))) },
            ),
    )
    LabeledSwitch(
        label = stringResource(R.string.label_fet_auto_attack),
        checked = attackAuto,
        onCheckedChange = onAttackAutoChange,
    )
    LabeledSlider(
        label = stringResource(R.string.label_attack),
        value = attackMs.coerceIn(1f, 100f),
        onValueChange = { onAttackChange(compressorMsToSeconds(it)) },
        valueRange = 1f..100f,
        enabled = !attackAuto,
        valueLabel = "${attackMs.roundToInt()} ms",
        edit =
            SliderEdit(
                displayValue = attackMs.toDouble(),
                displayRange = 1.0..100.0,
                decimals = 0,
                unit = "ms",
                onCommit = { onAttackChange(compressorMsToSeconds(it.toFloat().coerceIn(1.0f, 100.0f))) },
            ),
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_max_attack),
        value = maxAttackMs.coerceIn(1f, 100f),
        onValueChange = { onMaxAttackChange(compressorMsToSeconds(it)) },
        valueRange = 1f..100f,
        valueLabel = "${maxAttackMs.roundToInt()} ms",
        edit =
            SliderEdit(
                displayValue = maxAttackMs.toDouble(),
                displayRange = 1.0..100.0,
                decimals = 0,
                unit = "ms",
                onCommit = { onMaxAttackChange(compressorMsToSeconds(it.toFloat().coerceIn(1.0f, 100.0f))) },
            ),
    )
    LabeledSwitch(
        label = stringResource(R.string.label_fet_auto_release),
        checked = releaseAuto,
        onCheckedChange = onReleaseAutoChange,
    )
    LabeledSlider(
        label = stringResource(R.string.label_release),
        value = releaseMs.coerceIn(5f, 500f),
        onValueChange = { onReleaseChange(compressorMsToSeconds(it)) },
        valueRange = 5f..500f,
        enabled = !releaseAuto,
        valueLabel = "${releaseMs.roundToInt()} ms",
        edit =
            SliderEdit(
                displayValue = releaseMs.toDouble(),
                displayRange = 5.0..500.0,
                decimals = 0,
                unit = "ms",
                onCommit = { onReleaseChange(compressorMsToSeconds(it.toFloat().coerceIn(5.0f, 500.0f))) },
            ),
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_max_release),
        value = maxReleaseMs.coerceIn(5f, 500f),
        onValueChange = { onMaxReleaseChange(compressorMsToSeconds(it)) },
        valueRange = 5f..500f,
        valueLabel = "${maxReleaseMs.roundToInt()} ms",
        edit =
            SliderEdit(
                displayValue = maxReleaseMs.toDouble(),
                displayRange = 5.0..500.0,
                decimals = 0,
                unit = "ms",
                onCommit = { onMaxReleaseChange(compressorMsToSeconds(it.toFloat().coerceIn(5.0f, 500.0f))) },
            ),
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_crest),
        value = crestMs.coerceIn(5f, 300f),
        onValueChange = { onCrestChange(compressorMsToSeconds(it)) },
        valueRange = 5f..300f,
        valueLabel = "${crestMs.roundToInt()} ms",
        edit =
            SliderEdit(
                displayValue = crestMs.toDouble(),
                displayRange = 5.0..300.0,
                decimals = 0,
                unit = "ms",
                onCommit = { onCrestChange(compressorMsToSeconds(it.toFloat().coerceIn(5.0f, 300.0f))) },
            ),
    )
    LabeledSlider(
        label = stringResource(R.string.label_fet_adapt),
        value = adapt,
        onValueChange = onAdaptChange,
        valueRange = 1f..16f,
        valueLabel = String.format(Locale.US, "%.1fs", adapt),
        edit =
            SliderEdit(
                displayValue = adapt.toDouble(),
                displayRange = 1.0..16.0,
                decimals = 1,
                unit = "s",
                onCommit = { onAdaptChange(it.toFloat().coerceIn(1.0f, 16.0f)) },
            ),
    )
    LabeledSwitch(
        label = stringResource(R.string.label_fet_no_clip),
        checked = noClip,
        onCheckedChange = onNoClipChange,
    )
}
