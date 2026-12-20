package com.llsl.viper4android.ui.screens.preset

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.screens.home.QuickControlsCatalog
import com.llsl.viper4android.ui.screens.main.TuneCategory
import kotlin.math.abs

private const val DIFF_FLOAT_EPSILON = 0.005f
private const val DIFF_DOUBLE_EPSILON = 0.005

@Immutable
enum class DiffKind {
    Unchanged,
    Added,
    Removed,
    Modified,
}

@Immutable
data class EffectDiffEntry(
    val key: String,
    val category: TuneCategory,
    @param:StringRes val titleRes: Int,
    val kind: DiffKind,
    val baseEnabled: Boolean,
    val targetEnabled: Boolean,
)

@Immutable
data class PresetDiffResult(
    val entries: List<EffectDiffEntry>,
    val addedCount: Int,
    val removedCount: Int,
    val modifiedCount: Int,
    val baseEqBands: List<Float>,
    val targetEqBands: List<Float>,
    val eqBandCount: Int,
    val eqChanged: Boolean,
) {
    val changedCount: Int get() = addedCount + removedCount + modifiedCount
}

fun diffEffectStates(
    base: EffectState,
    target: EffectState,
): PresetDiffResult {
    val entries = mutableListOf<EffectDiffEntry>()
    var added = 0
    var removed = 0
    var modified = 0

    for (item in QuickControlsCatalog.all) {
        val baseEnabled = item.isEnabled(base)
        val targetEnabled = item.isEnabled(target)
        val kind =
            when {
                !baseEnabled && targetEnabled -> DiffKind.Added
                baseEnabled && !targetEnabled -> DiffKind.Removed
                baseEnabled && targetEnabled && !effectParamsEqual(item.key, base, target) -> DiffKind.Modified
                else -> DiffKind.Unchanged
            }
        when (kind) {
            DiffKind.Added -> {
                added++
            }

            DiffKind.Removed -> {
                removed++
            }

            DiffKind.Modified -> {
                modified++
            }

            DiffKind.Unchanged -> {}
        }
        entries +=
            EffectDiffEntry(
                key = item.key,
                category = item.category,
                titleRes = item.labelRes,
                kind = kind,
                baseEnabled = baseEnabled,
                targetEnabled = targetEnabled,
            )
    }

    val baseCustomOut = hasCustomOutput(base)
    val targetCustomOut = hasCustomOutput(target)
    val outKind =
        when {
            !baseCustomOut && targetCustomOut -> DiffKind.Added
            baseCustomOut && !targetCustomOut -> DiffKind.Removed
            baseCustomOut && targetCustomOut && !effectParamsEqual(Effects.masterLimiter.effectKey, base, target) -> DiffKind.Modified
            else -> DiffKind.Unchanged
        }
    when (outKind) {
        DiffKind.Added -> {
            added++
        }

        DiffKind.Removed -> {
            removed++
        }

        DiffKind.Modified -> {
            modified++
        }

        DiffKind.Unchanged -> {}
    }
    entries +=
        EffectDiffEntry(
            key = Effects.masterLimiter.effectKey,
            category = TuneCategory.Output,
            titleRes = R.string.section_master_limiter,
            kind = outKind,
            baseEnabled = baseCustomOut,
            targetEnabled = targetCustomOut,
        )

    val eqBandCount = maxOf(base.eq.bandCount, target.eq.bandCount).coerceAtLeast(0)
    val baseEqBands =
        base.eq.bands
            .take(base.eq.bandCount.coerceAtLeast(0))
            .map { it.toFloat() }
    val targetEqBands =
        target.eq.bands
            .take(target.eq.bandCount.coerceAtLeast(0))
            .map { it.toFloat() }
    val eqChanged =
        base.eq.enable != target.eq.enable ||
            !eqParamsEqual(base, target)

    return PresetDiffResult(
        entries = entries,
        addedCount = added,
        removedCount = removed,
        modifiedCount = modified,
        baseEqBands = baseEqBands,
        targetEqBands = targetEqBands,
        eqBandCount = eqBandCount,
        eqChanged = eqChanged,
    )
}

private fun hasCustomOutput(state: EffectState): Boolean =
    abs(state.out.volume - 1.0f) > DIFF_FLOAT_EPSILON ||
        abs(state.out.channelPan) > DIFF_FLOAT_EPSILON ||
        abs(state.out.limiter - 1.0f) > DIFF_FLOAT_EPSILON

private fun eqParamsEqual(
    base: EffectState,
    target: EffectState,
): Boolean {
    if (base.eq.bandCount != target.eq.bandCount) return false
    val n = base.eq.bandCount.coerceAtLeast(0)
    val a = base.eq.bands.take(n)
    val b = target.eq.bands.take(n)
    if (a.size != b.size) return false
    return a.indices.all { abs(a[it] - b[it]) <= DIFF_DOUBLE_EPSILON }
}

private fun effectParamsEqual(
    key: String,
    base: EffectState,
    target: EffectState,
): Boolean =
    when (key) {
        Effects.playbackGainControl.effectKey -> {
            val a = base.playbackGainControl
            val b = target.playbackGainControl
            floatEq(a.strength, b.strength) &&
                floatEq(a.maxGain, b.maxGain) &&
                floatEq(a.outputThreshold, b.outputThreshold)
        }

        Effects.lufs.effectKey -> {
            val a = base.lufs
            val b = target.lufs
            floatEq(a.target, b.target) &&
                floatEq(a.maxGain, b.maxGain) &&
                a.speed == b.speed
        }

        Effects.fetCompressor.effectKey -> {
            base.fetCompressor.copy(enable = true) == target.fetCompressor.copy(enable = true)
        }

        Effects.multibandCompressor.effectKey -> {
            base.multibandCompressor.copy(enable = true) == target.multibandCompressor.copy(enable = true)
        }

        Effects.dynamicSystem.effectKey -> {
            val a = base.dynamicSystem
            val b = target.dynamicSystem
            a.xLow == b.xLow &&
                a.xHigh == b.xHigh &&
                a.yLow == b.yLow &&
                a.yHigh == b.yHigh &&
                floatEq(a.sideGainLow, b.sideGainLow) &&
                floatEq(a.sideGainHigh, b.sideGainHigh) &&
                floatEq(a.strength, b.strength)
        }

        Effects.ddc.effectKey -> {
            base.ddc.device.equals(target.ddc.device, ignoreCase = true)
        }

        Effects.spectrumExtension.effectKey -> {
            base.spectrumExtension.strength == target.spectrumExtension.strength &&
                floatEq(base.spectrumExtension.exciter, target.spectrumExtension.exciter)
        }

        Effects.equalizer.effectKey -> {
            eqParamsEqual(base, target)
        }

        Effects.dynamicEq.effectKey -> {
            base.dynamicEq.copy(enable = true) == target.dynamicEq.copy(enable = true)
        }

        Effects.convolver.effectKey -> {
            base.convolver.kernelFile.equals(target.convolver.kernelFile, ignoreCase = true) &&
                floatEq(base.convolver.crossChannel, target.convolver.crossChannel)
        }

        Effects.psychoacousticBass.effectKey -> {
            base.psychoacousticBass.copy(enable = true) == target.psychoacousticBass.copy(enable = true)
        }

        Effects.bass.effectKey -> {
            base.bass.copy(enable = true) == target.bass.copy(enable = true)
        }

        Effects.bassMono.effectKey -> {
            base.bassMono.copy(enable = true) == target.bassMono.copy(enable = true)
        }

        Effects.clarity.effectKey -> {
            base.clarity.copy(enable = true) == target.clarity.copy(enable = true)
        }

        Effects.analogX.effectKey -> {
            base.analogX.mode == target.analogX.mode
        }

        Effects.tubeSimulator.effectKey -> {
            base.tubeSimulator.copy(enable = true) == target.tubeSimulator.copy(enable = true)
        }

        Effects.fieldSurround.effectKey -> {
            base.fieldSurround.copy(enable = true) == target.fieldSurround.copy(enable = true)
        }

        Effects.diffSurround.effectKey -> {
            base.diffSurround.copy(enable = true) == target.diffSurround.copy(enable = true)
        }

        Effects.stereoImager.effectKey -> {
            base.stereoImager.copy(enable = true) == target.stereoImager.copy(enable = true)
        }

        Effects.headphoneSurround.effectKey -> {
            base.headphoneSurround.quality == target.headphoneSurround.quality
        }

        Effects.reverb.effectKey -> {
            base.reverb.copy(enable = true) == target.reverb.copy(enable = true)
        }

        Effects.cure.effectKey -> {
            base.cure.crossfeedPreset == target.cure.crossfeedPreset
        }

        Effects.speakerCorrection.effectKey -> {
            true
        }

        Effects.masterLimiter.effectKey -> {
            floatEq(base.out.volume, target.out.volume) &&
                floatEq(base.out.channelPan, target.out.channelPan) &&
                floatEq(base.out.limiter, target.out.limiter)
        }

        else -> {
            true
        }
    }

private fun floatEq(
    a: Float,
    b: Float,
): Boolean = abs(a - b) <= DIFF_FLOAT_EPSILON
