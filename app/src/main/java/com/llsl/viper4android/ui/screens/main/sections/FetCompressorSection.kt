package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Compress

@Composable
fun FetCompressorSection(
    state: EffectState,
    actions: EffectActions,
) {
    val vals = state.fetCompressor

    EffectSection(
        title = stringResource(R.string.section_fet_compressor),
        enabled = vals.enable,
        onEnabledChange = actions::setFetCompressorEnabled,
        descriptionRes = R.string.effect_desc_fet_compressor,
        icon = MiuixIcons.Symbol.Compress,
    ) {
        CompressorBandControls(
            threshold = vals.threshold,
            ratio = vals.ratio,
            kneeAuto = vals.kneeAuto,
            knee = vals.knee,
            kneeMulti = vals.kneeMulti,
            gainAuto = vals.gainAuto,
            gain = vals.gain,
            attackAuto = vals.attackAuto,
            attack = vals.attack,
            maxAttack = vals.maxAttack,
            releaseAuto = vals.releaseAuto,
            release = vals.release,
            maxRelease = vals.maxRelease,
            crest = vals.crest,
            adapt = vals.adapt,
            noClip = vals.noClip,
            onThresholdChange = { actions.applyPref(Effects.fetCompressor.threshold, it) },
            onRatioChange = { actions.applyPref(Effects.fetCompressor.ratio, it) },
            onKneeAutoChange = { actions.applyPref(Effects.fetCompressor.kneeAuto, it) },
            onKneeChange = { actions.applyPref(Effects.fetCompressor.knee, it) },
            onKneeMultiChange = { actions.applyPref(Effects.fetCompressor.kneeMulti, it) },
            onGainAutoChange = { actions.applyPref(Effects.fetCompressor.gainAuto, it) },
            onGainChange = { actions.applyPref(Effects.fetCompressor.gain, it) },
            onAttackAutoChange = { actions.applyPref(Effects.fetCompressor.attackAuto, it) },
            onAttackChange = { actions.applyPref(Effects.fetCompressor.attack, it) },
            onMaxAttackChange = { actions.applyPref(Effects.fetCompressor.maxAttack, it) },
            onReleaseAutoChange = { actions.applyPref(Effects.fetCompressor.releaseAuto, it) },
            onReleaseChange = { actions.applyPref(Effects.fetCompressor.release, it) },
            onMaxReleaseChange = { actions.applyPref(Effects.fetCompressor.maxRelease, it) },
            onCrestChange = { actions.applyPref(Effects.fetCompressor.crest, it) },
            onAdaptChange = { actions.applyPref(Effects.fetCompressor.adapt, it) },
            onNoClipChange = { actions.applyPref(Effects.fetCompressor.noClip, it) },
        )
    }
}
