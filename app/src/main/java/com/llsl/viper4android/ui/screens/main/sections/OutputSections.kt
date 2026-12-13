package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.SliderEdit
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.TvSoundbar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MasterLimiterRows(
    state: EffectState,
    actions: EffectActions,
) {
    val outputVolume = state.out.volume
    val channelPan = state.out.channelPan
    val limiter = state.out.limiter
    val gainDb = if (outputVolume > 0) scaleToDb(outputVolume) else -99.9
    val limDb = if (limiter > 0) scaleToDb(limiter) else -99.9
    val left = ((1.0f - channelPan) * 50.0f).roundToInt()
    val right = ((1.0f + channelPan) * 50.0f).roundToInt()
    EffectSection(
        title = stringResource(R.string.section_master_limiter),
        enabled = true,
        onEnabledChange = {},
        descriptionRes = R.string.effect_desc_master_limiter,
        icon = MiuixIcons.Symbol.Tune,
        hasEnableSwitch = false,
        initiallyExpanded = true,
    ) {
        LabeledSlider(
            label = stringResource(R.string.label_output_volume),
            value = outputVolume,
            onValueChange = { actions.applyPref(Effects.masterLimiter.outputVolume, it) },
            valueRange = 0.01f..2.0f,
            valueLabel = String.format(Locale.US, "%.1f dB", gainDb),
            edit =
                SliderEdit(
                    displayValue = gainDb,
                    displayRange = scaleToDb(0.01)..scaleToDb(2.0),
                    decimals = 1,
                    unit = "dB",
                    onCommit = {
                        actions.applyPref(Effects.masterLimiter.outputVolume, dbToScale(it).coerceIn(0.01f, 2.0f))
                    },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_output_pan),
            value = channelPan,
            onValueChange = { actions.applyPref(Effects.masterLimiter.channelPan, it) },
            valueRange = -1.0f..1.0f,
            valueLabel = "$left:$right",
            edit =
                SliderEdit(
                    displayValue = channelPan.toDouble(),
                    displayRange = -1.0..1.0,
                    decimals = 2,
                    onCommit = { actions.applyPref(Effects.masterLimiter.channelPan, it.toFloat().coerceIn(-1.0f, 1.0f)) },
                ),
        )
        LabeledSlider(
            label = stringResource(R.string.label_output_limiter),
            value = limiter,
            onValueChange = { actions.applyPref(Effects.masterLimiter.threshold, it) },
            valueRange = 0.3f..1.0f,
            valueLabel = String.format(Locale.US, "%.1f dB", limDb),
            edit =
                SliderEdit(
                    displayValue = limDb,
                    displayRange = scaleToDb(0.3)..scaleToDb(1.0),
                    decimals = 1,
                    unit = "dB",
                    onCommit = {
                        actions.applyPref(Effects.masterLimiter.threshold, dbToScale(it).coerceIn(0.3f, 1.0f))
                    },
                ),
        )
    }
}

@Composable
fun SpeakerOptSection(
    state: EffectState,
    actions: EffectActions,
) {
    EffectSection(
        title = stringResource(R.string.section_speaker_optimization),
        enabled = state.speakerCorrection.enable,
        onEnabledChange = actions::setSpeakerCorrectionEnabled,
        descriptionRes = R.string.effect_desc_speaker_correction,
        icon = MiuixIcons.Symbol.TvSoundbar,
        toggleOnly = true,
    ) {}
}
