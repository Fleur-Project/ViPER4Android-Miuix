package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.effect.compressorRawToDb
import com.llsl.viper4android.effect.compressorRawToRatio
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.EqCurveGraph
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.screens.main.sections.scaleToDb
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val EQ_FLAT_EPSILON = 0.05f

@Composable
internal fun PresetEqPreviewCard(
    inspection: PresetInspection,
    modifier: Modifier = Modifier,
) {
    val eqBands = inspection.eqBands
    val bandCount = inspection.state.eq.bandCount
    val minDb = eqBands.minOrNull() ?: 0f
    val maxDb = eqBands.maxOrNull() ?: 0f
    val isFlat = eqBands.all { abs(it) < EQ_FLAT_EPSILON }
    val summary =
        if (isFlat) {
            stringResource(R.string.preset_eq_flat, bandCount)
        } else {
            stringResource(R.string.preset_eq_summary, bandCount, minDb, maxDb)
        }
    val semanticColors = ViperThemeTokens.semanticColors

    Column(modifier = modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(R.string.section_equalizer))
        DialogCard {
            BasicComponent(
                title = summary,
                startAction = {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Tune,
                        contentDescription = null,
                        weight = SymbolWeights.Medium,
                        tint =
                            if (inspection.eqEnabled) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                },
                endActions = {
                    ViperCompactTag(
                        text =
                            stringResource(
                                if (inspection.eqEnabled) {
                                    R.string.preset_eq_status_on
                                } else {
                                    R.string.preset_eq_status_off
                                },
                            ),
                        containerColor =
                            if (inspection.eqEnabled) {
                                semanticColors.statusActiveGreen.copy(alpha = 0.14f)
                            } else {
                                MiuixTheme.colorScheme.surfaceContainerHighest
                            },
                        contentColor =
                            if (inspection.eqEnabled) {
                                semanticColors.statusActiveGreen
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                    )
                },
            )
            if (eqBands.size >= bandCount && bandCount >= 2) {
                EqCurveGraph(
                    bands = eqBands,
                    onClick = {},
                    clickable = false,
                    bandCount = bandCount,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = UiDimens.Standard,
                                end = UiDimens.Standard,
                                bottom = UiDimens.Standard,
                            ).height(UiDimens.EqGraphHeight),
                )
            }
        }
    }
}

@Composable
internal fun PresetRequiredAssetsCard(
    assets: List<PresetRequiredAsset>,
    modifier: Modifier = Modifier,
) {
    val semanticColors = ViperThemeTokens.semanticColors

    Column(modifier = modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(R.string.preset_detail_required_files))
        DialogCard {
            assets.forEachIndexed { index, asset ->
                val kindLabel =
                    stringResource(
                        when (asset.kind) {
                            PresetAssetKind.DDC -> R.string.cloud_tab_ddc
                            PresetAssetKind.KERNEL -> R.string.cloud_tab_kernels
                        },
                    )
                val symbol =
                    when (asset.kind) {
                        PresetAssetKind.DDC -> MiuixIcons.Symbol.Earphones
                        PresetAssetKind.KERNEL -> MiuixIcons.Symbol.File
                    }
                BasicComponent(
                    title = asset.name,
                    summary = kindLabel,
                    startAction = {
                        Symbol(
                            symbol = symbol,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            modifier = Modifier.size(UiDimens.IconMedium),
                        )
                    },
                    endActions = {
                        ViperCompactTag(
                            text =
                                stringResource(
                                    if (asset.installed) R.string.preset_asset_installed else R.string.preset_asset_missing,
                                ),
                            containerColor =
                                if (asset.installed) {
                                    semanticColors.statusActiveGreen.copy(alpha = 0.14f)
                                } else {
                                    MiuixTheme.colorScheme.errorContainer
                                },
                            contentColor =
                                if (asset.installed) {
                                    semanticColors.statusActiveGreen
                                } else {
                                    MiuixTheme.colorScheme.onErrorContainer
                                },
                            leadingSymbol =
                                if (asset.installed) MiuixIcons.Symbol.Ok else MiuixIcons.Symbol.Error1,
                        )
                    },
                )
                if (index != assets.lastIndex) {
                    RowDivider()
                }
            }
        }
    }
}

@Composable
internal fun PresetCategoryEffectsCard(
    titleRes: Int,
    entries: List<PresetEffectEntry>,
    state: EffectState,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(titleRes))
        DialogCard {
            entries.forEachIndexed { index, entry ->
                val summary = formatPresetEffectSummary(entry.key, state)
                BasicComponent(
                    title = stringResource(entry.titleRes),
                    summary = summary,
                    startAction = {
                        Symbol(
                            symbol = entry.symbol,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(UiDimens.IconMedium),
                        )
                    },
                )
                if (index != entries.lastIndex) {
                    RowDivider()
                }
            }
        }
    }
}

@Composable
internal fun PresetInfoNoteCard(
    message: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
) {
    DialogCard(modifier = modifier) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(UiDimens.Standard),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Symbol(
                symbol = if (isError) MiuixIcons.Symbol.Error1 else MiuixIcons.Symbol.Info,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint =
                    if (isError) {
                        MiuixTheme.colorScheme.error
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                modifier = Modifier.size(UiDimens.IconMedium),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Text(
                text = message,
                style = MiuixTheme.textStyles.body2,
                color =
                    if (isError) {
                        MiuixTheme.colorScheme.error
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
            )
        }
    }
}

@Composable
internal fun formatPresetEffectSummary(
    effectKey: String,
    state: EffectState,
): String =
    when (effectKey) {
        Effects.playbackGainControl.effectKey -> {
            val v = state.playbackGainControl
            val threshDb = if (v.outputThreshold > 0f) scaleToDb(v.outputThreshold) else -99.9
            String.format(Locale.US, "%.1fx · %.1fx · %.1f dB", v.strength, v.maxGain, threshDb)
        }

        Effects.lufs.effectKey -> {
            val v = state.lufs
            val speed =
                when (v.speed) {
                    0 -> stringResource(R.string.label_lufs_speed_slow)
                    2 -> stringResource(R.string.label_lufs_speed_fast)
                    else -> stringResource(R.string.label_lufs_speed_medium)
                }
            String.format(Locale.US, "%.1f LUFS · +%.1f dB · %s", v.target, v.maxGain, speed)
        }

        Effects.multibandCompressor.effectKey -> {
            val active = state.multibandCompressor.bandEnables.count { it }
            stringResource(R.string.preset_summary_bands_active, active, state.multibandCompressor.bandEnables.size)
        }

        Effects.fetCompressor.effectKey -> {
            val v = state.fetCompressor
            val thresholdDb = compressorRawToDb(v.threshold).roundToInt()
            val ratioDisplay = compressorRawToRatio(v.ratio)
            String.format(Locale.US, "%d dB · %.1f", thresholdDb, ratioDisplay)
        }

        Effects.dynamicSystem.effectKey -> {
            "${(state.dynamicSystem.strength * 100f).roundToInt()}%"
        }

        Effects.ddc.effectKey -> {
            state.ddc.device.ifBlank { stringResource(R.string.label_none) }
        }

        Effects.spectrumExtension.effectKey -> {
            val v = state.spectrumExtension
            String.format(Locale.US, "%d Hz · %.1fx", v.strength, v.exciter)
        }

        Effects.equalizer.effectKey -> {
            val bandCount = state.eq.bandCount
            val bands =
                state.eq.bands
                    .take(bandCount)
                    .map { it.toFloat() }
            if (bands.all { abs(it) < EQ_FLAT_EPSILON }) {
                stringResource(R.string.preset_eq_flat, bandCount)
            } else {
                val minDb = bands.minOrNull() ?: 0f
                val maxDb = bands.maxOrNull() ?: 0f
                stringResource(R.string.preset_eq_summary, bandCount, minDb, maxDb)
            }
        }

        Effects.dynamicEq.effectKey -> {
            stringResource(R.string.preset_summary_bands_count, state.dynamicEq.bandCount)
        }

        Effects.convolver.effectKey -> {
            val v = state.convolver
            val kernel = v.kernelFile.ifBlank { stringResource(R.string.label_none) }
            "$kernel · ${(v.crossChannel * 100f).roundToInt()}%"
        }

        Effects.tubeSimulator.effectKey -> {
            val v = state.tubeSimulator
            val model =
                when (v.model) {
                    1 -> stringResource(R.string.label_tube_model_12au7)
                    2 -> stringResource(R.string.label_tube_model_6n1p)
                    else -> stringResource(R.string.label_tube_model_12ax7)
                }
            "$model · ${(v.drive * 100f).roundToInt()}% · ${(v.mix * 100f).roundToInt()}%"
        }

        Effects.psychoacousticBass.effectKey -> {
            val v = state.psychoacousticBass
            "${v.cutoff} Hz · ${(v.intensity * 100f).roundToInt()}%"
        }

        Effects.bass.effectKey -> {
            formatBassSummary(state.bass.mode, state.bass.frequency, state.bass.gain)
        }

        Effects.bassMono.effectKey -> {
            formatBassSummary(state.bassMono.mode, state.bassMono.frequency, state.bassMono.gain)
        }

        Effects.clarity.effectKey -> {
            val v = state.clarity
            val mode =
                when (v.mode) {
                    1 -> stringResource(R.string.clarity_mode_ozone)
                    2 -> stringResource(R.string.clarity_mode_xhifi)
                    else -> stringResource(R.string.clarity_mode_natural)
                }
            String.format(Locale.US, "%s · %.1fx", mode, v.gain)
        }

        Effects.analogX.effectKey -> {
            when (state.analogX.mode) {
                1 -> stringResource(R.string.label_medium)
                2 -> stringResource(R.string.label_strong)
                else -> stringResource(R.string.label_mild)
            }
        }

        Effects.fieldSurround.effectKey -> {
            val v = state.fieldSurround
            val depthPct = ((v.depth - 200) / 750.0 * 100.0).roundToInt()
            "${v.widening.roundToInt()} · $depthPct%"
        }

        Effects.diffSurround.effectKey -> {
            val v = state.diffSurround
            "${v.delay.roundToInt()} ms · ${(v.wetDryMix * 100f).roundToInt()}%"
        }

        Effects.stereoImager.effectKey -> {
            val v = state.stereoImager
            "${(v.lowWidth * 100f).roundToInt()}% / ${(v.midWidth * 100f).roundToInt()}% / ${(v.highWidth * 100f).roundToInt()}%"
        }

        Effects.headphoneSurround.effectKey -> {
            stringResource(R.string.preset_summary_vhe_level, state.headphoneSurround.quality + 1)
        }

        Effects.reverb.effectKey -> {
            val v = state.reverb
            stringResource(R.string.preset_summary_reverb, (v.roomSize * 10f).roundToInt(), (v.wet * 100f).roundToInt())
        }

        Effects.cure.effectKey -> {
            when (state.cure.crossfeedPreset) {
                1 -> stringResource(R.string.label_medium)
                2 -> stringResource(R.string.label_strong)
                else -> stringResource(R.string.label_mild)
            }
        }

        Effects.speakerCorrection.effectKey -> {
            stringResource(R.string.status_active)
        }

        Effects.masterLimiter.effectKey -> {
            val v = state.out
            val gainDb = if (v.volume > 0f) scaleToDb(v.volume) else -99.9
            val limDb = if (v.limiter > 0f) scaleToDb(v.limiter) else -99.9
            val left = ((1.0f - v.channelPan) * 50.0f).roundToInt()
            val right = ((1.0f + v.channelPan) * 50.0f).roundToInt()
            String.format(Locale.US, "%.1f dB · %d:%d · %.1f dB", gainDb, left, right, limDb)
        }

        else -> {
            stringResource(R.string.status_active)
        }
    }

@Composable
private fun formatBassSummary(
    mode: Int,
    frequency: Int,
    gain: Float,
): String {
    val modeLabel =
        when (mode) {
            1 -> stringResource(R.string.bass_mode_pure)
            2 -> stringResource(R.string.bass_mode_subwoofer)
            else -> stringResource(R.string.bass_mode_natural)
        }
    return if (mode == 2) {
        String.format(Locale.US, "%s · %.1fx", modeLabel, gain)
    } else {
        String.format(Locale.US, "%s · %d Hz · %.1fx", modeLabel, frequency, gain)
    }
}
