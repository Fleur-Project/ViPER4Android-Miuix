package com.llsl.viper4android.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.screens.main.TuneCategory
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Audio
import top.yukonga.miuix.kmp.icon.symbol.Compress
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.EarphonesWithMicrophone
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.HearingAid
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.icon.symbol.SoundVibration
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.icon.symbol.StereoSpeaker
import top.yukonga.miuix.kmp.icon.symbol.Surround
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.TvSoundbar
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.icon.symbol.WholeHouseAudio
import top.yukonga.miuix.kmp.symbol.VariableSymbol

@Immutable
data class QuickControlItem(
    val key: String,
    @param:StringRes val labelRes: Int,
    val category: TuneCategory,
    val symbol: VariableSymbol,
    val isEnabled: (EffectState) -> Boolean,
)

/** Catalog of all 23 toggleable ViPER effects available for Home Quick controls. */
object QuickControlsCatalog {
    val all: List<QuickControlItem> =
        listOf(
            QuickControlItem(
                key = Effects.playbackGainControl.effectKey,
                labelRes = R.string.section_agc,
                category = TuneCategory.Dynamics,
                symbol = MiuixIcons.Symbol.VolumeUp,
                isEnabled = { it.playbackGainControl.enable },
            ),
            QuickControlItem(
                key = Effects.lufs.effectKey,
                labelRes = R.string.section_lufs_targeting,
                category = TuneCategory.Dynamics,
                symbol = MiuixIcons.Symbol.SoundWave,
                isEnabled = { it.lufs.enable },
            ),
            QuickControlItem(
                key = Effects.multibandCompressor.effectKey,
                labelRes = R.string.section_multiband_compressor,
                category = TuneCategory.Dynamics,
                symbol = MiuixIcons.Symbol.Compress,
                isEnabled = { it.multibandCompressor.enable },
            ),
            QuickControlItem(
                key = Effects.fetCompressor.effectKey,
                labelRes = R.string.section_fet_compressor,
                category = TuneCategory.Dynamics,
                symbol = MiuixIcons.Symbol.Compress,
                isEnabled = { it.fetCompressor.enable },
            ),
            QuickControlItem(
                key = Effects.dynamicSystem.effectKey,
                labelRes = R.string.section_dynamic_system,
                category = TuneCategory.Dynamics,
                symbol = MiuixIcons.Symbol.EarphonesWithMicrophone,
                isEnabled = { it.dynamicSystem.enable },
            ),
            QuickControlItem(
                key = Effects.ddc.effectKey,
                labelRes = R.string.section_ddc,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Earphones,
                isEnabled = { it.ddc.enable },
            ),
            QuickControlItem(
                key = Effects.spectrumExtension.effectKey,
                labelRes = R.string.section_spectrum_extension,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Audio,
                isEnabled = { it.spectrumExtension.enable },
            ),
            QuickControlItem(
                key = Effects.equalizer.effectKey,
                labelRes = R.string.section_equalizer,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Tune,
                isEnabled = { it.eq.enable },
            ),
            QuickControlItem(
                key = Effects.dynamicEq.effectKey,
                labelRes = R.string.section_dynamic_eq,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.SoundWave,
                isEnabled = { it.dynamicEq.enable },
            ),
            QuickControlItem(
                key = Effects.convolver.effectKey,
                labelRes = R.string.section_convolver,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.File,
                isEnabled = { it.convolver.enable },
            ),
            QuickControlItem(
                key = Effects.tubeSimulator.effectKey,
                labelRes = R.string.section_tube_simulator,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Music1,
                isEnabled = { it.tubeSimulator.enable },
            ),
            QuickControlItem(
                key = Effects.psychoacousticBass.effectKey,
                labelRes = R.string.section_psycho_bass,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Speaker,
                isEnabled = { it.psychoacousticBass.enable },
            ),
            QuickControlItem(
                key = Effects.bass.effectKey,
                labelRes = R.string.section_viper_bass,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Music2,
                isEnabled = { it.bass.enable },
            ),
            QuickControlItem(
                key = Effects.bassMono.effectKey,
                labelRes = R.string.section_viper_bass_mono,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Music2,
                isEnabled = { it.bassMono.enable },
            ),
            QuickControlItem(
                key = Effects.clarity.effectKey,
                labelRes = R.string.section_viper_clarity,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.HearingAid,
                isEnabled = { it.clarity.enable },
            ),
            QuickControlItem(
                key = Effects.analogX.effectKey,
                labelRes = R.string.section_analogx,
                category = TuneCategory.Tone,
                symbol = MiuixIcons.Symbol.Processor,
                isEnabled = { it.analogX.enable },
            ),
            QuickControlItem(
                key = Effects.fieldSurround.effectKey,
                labelRes = R.string.section_field_surround,
                category = TuneCategory.Space,
                symbol = MiuixIcons.Symbol.Surround,
                isEnabled = { it.fieldSurround.enable },
            ),
            QuickControlItem(
                key = Effects.diffSurround.effectKey,
                labelRes = R.string.section_diff_surround,
                category = TuneCategory.Space,
                symbol = MiuixIcons.Symbol.WholeHouseAudio,
                isEnabled = { it.diffSurround.enable },
            ),
            QuickControlItem(
                key = Effects.stereoImager.effectKey,
                labelRes = R.string.section_stereo_imager,
                category = TuneCategory.Space,
                symbol = MiuixIcons.Symbol.StereoSpeaker,
                isEnabled = { it.stereoImager.enable },
            ),
            QuickControlItem(
                key = Effects.headphoneSurround.effectKey,
                labelRes = R.string.section_headphone_surround,
                category = TuneCategory.Space,
                symbol = MiuixIcons.Symbol.Earphones,
                isEnabled = { it.headphoneSurround.enable },
            ),
            QuickControlItem(
                key = Effects.reverb.effectKey,
                labelRes = R.string.section_reverb,
                category = TuneCategory.Space,
                symbol = MiuixIcons.Symbol.SoundVibration,
                isEnabled = { it.reverb.enable },
            ),
            QuickControlItem(
                key = Effects.cure.effectKey,
                labelRes = R.string.section_cure,
                category = TuneCategory.Space,
                symbol = MiuixIcons.Symbol.SecurityStatus,
                isEnabled = { it.cure.enable },
            ),
            QuickControlItem(
                key = Effects.speakerCorrection.effectKey,
                labelRes = R.string.section_speaker_optimization,
                category = TuneCategory.Output,
                symbol = MiuixIcons.Symbol.TvSoundbar,
                isEnabled = { it.speakerCorrection.enable },
            ),
        )

    val DEFAULT_KEYS: List<String> =
        listOf(
            Effects.equalizer.effectKey,
            Effects.bass.effectKey,
            Effects.clarity.effectKey,
            Effects.spectrumExtension.effectKey,
        )

    private val byKey: Map<String, QuickControlItem> = all.associateBy { it.key }

    fun findByKey(key: String): QuickControlItem? = byKey[key]

    fun resolveItems(keys: List<String>): List<QuickControlItem> = keys.mapNotNull(::findByKey)

    fun sanitizeKeys(keys: List<String>): List<String> {
        val cleaned =
            keys
                .asSequence()
                .map { it.trim() }
                .filter { it in byKey }
                .distinct()
                .toList()
        return cleaned.ifEmpty { DEFAULT_KEYS }
    }

    fun serializeKeys(keys: List<String>): String = sanitizeKeys(keys).joinToString(",")

    fun deserializeKeys(raw: String): List<String> {
        if (raw.isBlank()) return DEFAULT_KEYS
        return sanitizeKeys(raw.split(","))
    }
}
