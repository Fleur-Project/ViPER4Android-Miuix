package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.effect.compressorAdaptAmountToSeconds
import com.llsl.viper4android.effect.compressorDbToRaw
import com.llsl.viper4android.effect.compressorMsToSeconds
import com.llsl.viper4android.effect.compressorRatioToRaw
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.LabeledSwitch
import com.llsl.viper4android.ui.components.SliderEdit
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Compress
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun MultibandCompressorSection(
    state: EffectState,
    actions: EffectActions,
) {
    val multibandCompressorVals = state.multibandCompressor
    val crossoverDefaults = listOf(120, 500, 4000, 8000)
    val bandEnables = multibandCompressorVals.bandEnables
    val crossovers = multibandCompressorVals.crossovers

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabNames =
        listOf(
            stringResource(R.string.multiband_band_sub),
            stringResource(R.string.multiband_band_low),
            stringResource(R.string.multiband_band_mid),
            stringResource(R.string.multiband_band_pres),
            stringResource(R.string.multiband_band_air),
        )
    val b = selectedTab

    val threshold = multibandCompressorVals.thresholds.getOrElse(b) { compressorDbToRaw(-18.0f) }
    val ratio = multibandCompressorVals.ratios.getOrElse(b) { compressorRatioToRaw(0.5f) }
    val gain = multibandCompressorVals.gains.getOrElse(b) { 0.0f }
    val knee = multibandCompressorVals.knees.getOrElse(b) { 0.0f }
    val kneeMulti = multibandCompressorVals.kneeMultis.getOrElse(b) { 0.0f }
    val attack = multibandCompressorVals.attacks.getOrElse(b) { compressorMsToSeconds(1.0f) }
    val maxAttack = multibandCompressorVals.maxAttacks.getOrElse(b) { compressorMsToSeconds(44.0f) }
    val release = multibandCompressorVals.releases.getOrElse(b) { compressorMsToSeconds(100.0f) }
    val maxRelease = multibandCompressorVals.maxReleases.getOrElse(b) { compressorMsToSeconds(200.0f) }
    val crest = multibandCompressorVals.crests.getOrElse(b) { compressorMsToSeconds(100.0f) }
    val adapt = multibandCompressorVals.adapts.getOrElse(b) { compressorAdaptAmountToSeconds(0.5f) }
    val bandEnabled = bandEnables.getOrElse(b) { true }
    val kneeAuto = multibandCompressorVals.kneeAutos.getOrElse(b) { true }
    val gainAuto = multibandCompressorVals.gainAutos.getOrElse(b) { true }
    val attackAuto = multibandCompressorVals.attackAutos.getOrElse(b) { true }
    val releaseAuto = multibandCompressorVals.releaseAutos.getOrElse(b) { true }
    val noClip = multibandCompressorVals.noClips.getOrElse(b) { true }

    EffectSection(
        title = stringResource(R.string.section_multiband_compressor),
        enabled = multibandCompressorVals.enable,
        onEnabledChange = actions::setMultibandCompressorEnabled,
        descriptionRes = R.string.effect_desc_multiband_compressor,
        icon = MiuixIcons.Symbol.Compress,
    ) {
        TabRow(
            tabs = tabNames,
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
        )

        val lowFreq =
            if (b == 0) 20 else crossovers.getOrElse(b - 1) { crossoverDefaults.getOrElse(b - 1) { 20 } }
        val highFreq =
            if (b < 4) crossovers.getOrElse(b) { crossoverDefaults.getOrElse(b) { 20000 } } else 20000
        Text(
            text =
                stringResource(
                    R.string.multiband_range_hz,
                    lowFreq.toString(),
                    if (b < 4) "$highFreq" else "20000+",
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = UiDimens.Medium, bottom = UiDimens.XSmall),
        )

        LabeledSwitch(
            label = stringResource(R.string.label_band_enabled),
            checked = bandEnabled,
            onCheckedChange = { actions.applyBandPref(Effects.multibandCompressor.bandEnables, b, it) },
        )

        if (b < 4) {
            val crossoverHardMin = intArrayOf(30, 80, 300, 2000)
            val crossoverHardMax = intArrayOf(300, 2000, 8000, 16000)
            val neighborMin =
                if (b > 0) crossovers.getOrElse(b - 1) { crossoverDefaults.getOrElse(b - 1) { 20 } } + 50 else 30
            val neighborMax =
                if (b < 3) crossovers.getOrElse(b + 1) { crossoverDefaults.getOrElse(b + 1) { 20000 } } - 50 else 16000
            val minCrossover = maxOf(crossoverHardMin[b], neighborMin)
            val maxCrossover = minOf(crossoverHardMax[b], neighborMax)
            LabeledSlider(
                label = stringResource(R.string.label_upper_crossover),
                value =
                    crossovers
                        .getOrElse(b) { crossoverDefaults[b] }
                        .toFloat()
                        .coerceIn(minCrossover.toFloat(), maxCrossover.toFloat()),
                onValueChange = {
                    actions.applyBandPref(
                        Effects.multibandCompressor.crossovers,
                        b,
                        snapStep5(it, minCrossover, maxCrossover),
                    )
                },
                valueRange = minCrossover.toFloat()..maxCrossover.toFloat(),
                steps = 0,
                valueLabel = "${crossovers.getOrElse(b) { crossoverDefaults[b] }} Hz",
                edit =
                    SliderEdit(
                        displayValue = crossovers.getOrElse(b) { crossoverDefaults[b] }.toDouble(),
                        displayRange = minCrossover.toDouble()..maxCrossover.toDouble(),
                        decimals = 0,
                        unit = "Hz",
                        onCommit = {
                            actions.applyBandPref(
                                Effects.multibandCompressor.crossovers,
                                b,
                                it.roundToInt().coerceIn(minCrossover, maxCrossover),
                            )
                        },
                    ),
            )
        }

        CompressorBandControls(
            threshold = threshold,
            ratio = ratio,
            kneeAuto = kneeAuto,
            knee = knee,
            kneeMulti = kneeMulti,
            gainAuto = gainAuto,
            gain = gain,
            attackAuto = attackAuto,
            attack = attack,
            maxAttack = maxAttack,
            releaseAuto = releaseAuto,
            release = release,
            maxRelease = maxRelease,
            crest = crest,
            adapt = adapt,
            noClip = noClip,
            onThresholdChange = { actions.applyBandPref(Effects.multibandCompressor.thresholds, b, it) },
            onRatioChange = { actions.applyBandPref(Effects.multibandCompressor.ratios, b, it) },
            onKneeAutoChange = { actions.applyBandPref(Effects.multibandCompressor.kneeAutos, b, it) },
            onKneeChange = { actions.applyBandPref(Effects.multibandCompressor.knees, b, it) },
            onKneeMultiChange = { actions.applyBandPref(Effects.multibandCompressor.kneeMultis, b, it) },
            onGainAutoChange = { actions.applyBandPref(Effects.multibandCompressor.gainAutos, b, it) },
            onGainChange = { actions.applyBandPref(Effects.multibandCompressor.gains, b, it) },
            onAttackAutoChange = { actions.applyBandPref(Effects.multibandCompressor.attackAutos, b, it) },
            onAttackChange = { actions.applyBandPref(Effects.multibandCompressor.attacks, b, it) },
            onMaxAttackChange = { actions.applyBandPref(Effects.multibandCompressor.maxAttacks, b, it) },
            onReleaseAutoChange = { actions.applyBandPref(Effects.multibandCompressor.releaseAutos, b, it) },
            onReleaseChange = { actions.applyBandPref(Effects.multibandCompressor.releases, b, it) },
            onMaxReleaseChange = { actions.applyBandPref(Effects.multibandCompressor.maxReleases, b, it) },
            onCrestChange = { actions.applyBandPref(Effects.multibandCompressor.crests, b, it) },
            onAdaptChange = { actions.applyBandPref(Effects.multibandCompressor.adapts, b, it) },
            onNoClipChange = { actions.applyBandPref(Effects.multibandCompressor.noClips, b, it) },
        )
    }
}
