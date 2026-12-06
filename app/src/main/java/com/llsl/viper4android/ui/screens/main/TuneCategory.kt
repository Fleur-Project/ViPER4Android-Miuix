package com.llsl.viper4android.ui.screens.main

import androidx.annotation.StringRes
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState

enum class TuneCategory(
    @StringRes val labelRes: Int,
) {
    All(R.string.tune_category_all),
    Dynamics(R.string.tune_category_dynamics),
    Tone(R.string.tune_category_tone),
    Space(R.string.tune_category_space),
    Output(R.string.tune_category_output),
}

/** Effect keys grouped by the stage they affect. Order is not used for display. */
private data class TuneEffect(
    val category: TuneCategory,
    val isEnabled: (EffectState) -> Boolean,
)

private val TUNE_EFFECTS =
    listOf(
        TuneEffect(TuneCategory.Output) { true },
        TuneEffect(TuneCategory.Dynamics) { it.playbackGainControl.enable },
        TuneEffect(TuneCategory.Dynamics) { it.lufs.enable },
        TuneEffect(TuneCategory.Dynamics) { it.fetCompressor.enable },
        TuneEffect(TuneCategory.Dynamics) { it.multibandCompressor.enable },
        TuneEffect(TuneCategory.Dynamics) { it.dynamicSystem.enable },
        TuneEffect(TuneCategory.Tone) { it.ddc.enable },
        TuneEffect(TuneCategory.Tone) { it.spectrumExtension.enable },
        TuneEffect(TuneCategory.Tone) { it.eq.enable },
        TuneEffect(TuneCategory.Tone) { it.dynamicEq.enable },
        TuneEffect(TuneCategory.Tone) { it.convolver.enable },
        TuneEffect(TuneCategory.Tone) { it.psychoacousticBass.enable },
        TuneEffect(TuneCategory.Tone) { it.bass.enable },
        TuneEffect(TuneCategory.Tone) { it.bassMono.enable },
        TuneEffect(TuneCategory.Tone) { it.clarity.enable },
        TuneEffect(TuneCategory.Tone) { it.analogX.enable },
        TuneEffect(TuneCategory.Tone) { it.tubeSimulator.enable },
        TuneEffect(TuneCategory.Space) { it.fieldSurround.enable },
        TuneEffect(TuneCategory.Space) { it.diffSurround.enable },
        TuneEffect(TuneCategory.Space) { it.stereoImager.enable },
        TuneEffect(TuneCategory.Space) { it.headphoneSurround.enable },
        TuneEffect(TuneCategory.Space) { it.reverb.enable },
        TuneEffect(TuneCategory.Space) { it.cure.enable },
        TuneEffect(TuneCategory.Output) { it.speakerCorrection.enable },
    )

fun TuneCategory.activeCount(state: EffectState): Int = TUNE_EFFECTS.count { effect -> effect.category == this && effect.isEnabled(state) }

fun TuneCategory.totalCount(): Int = TUNE_EFFECTS.count { effect -> effect.category == this }

val signalStages: List<TuneCategory> =
    listOf(TuneCategory.Dynamics, TuneCategory.Tone, TuneCategory.Space, TuneCategory.Output)
