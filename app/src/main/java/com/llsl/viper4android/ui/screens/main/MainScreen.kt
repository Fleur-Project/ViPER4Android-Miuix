package com.llsl.viper4android.ui.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCard
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.screens.main.sections.AnalogXSection
import com.llsl.viper4android.ui.screens.main.sections.AuditoryProtectionSection
import com.llsl.viper4android.ui.screens.main.sections.ConvolverSection
import com.llsl.viper4android.ui.screens.main.sections.DdcSection
import com.llsl.viper4android.ui.screens.main.sections.DiffSurroundSection
import com.llsl.viper4android.ui.screens.main.sections.DynamicEqSection
import com.llsl.viper4android.ui.screens.main.sections.DynamicSystemSection
import com.llsl.viper4android.ui.screens.main.sections.EffectActions
import com.llsl.viper4android.ui.screens.main.sections.EqualizerSection
import com.llsl.viper4android.ui.screens.main.sections.FetCompressorSection
import com.llsl.viper4android.ui.screens.main.sections.FieldSurroundSection
import com.llsl.viper4android.ui.screens.main.sections.HeadphoneSurroundSection
import com.llsl.viper4android.ui.screens.main.sections.LUFSTargetingSection
import com.llsl.viper4android.ui.screens.main.sections.MasterLimiterRows
import com.llsl.viper4android.ui.screens.main.sections.MultibandCompressorSection
import com.llsl.viper4android.ui.screens.main.sections.PlaybackGainSection
import com.llsl.viper4android.ui.screens.main.sections.PsychoacousticBassSection
import com.llsl.viper4android.ui.screens.main.sections.ReverberationSection
import com.llsl.viper4android.ui.screens.main.sections.SpeakerOptSection
import com.llsl.viper4android.ui.screens.main.sections.SpectrumExtensionSection
import com.llsl.viper4android.ui.screens.main.sections.StereoImagerSection
import com.llsl.viper4android.ui.screens.main.sections.TubeSimulatorSection
import com.llsl.viper4android.ui.screens.main.sections.ViperBassMonoSection
import com.llsl.viper4android.ui.screens.main.sections.ViperBassSection
import com.llsl.viper4android.ui.screens.main.sections.ViperClaritySection
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun TunePage(
    state: EffectState,
    vdcFiles: List<String>,
    kernelFiles: List<String>,
    actions: EffectActions,
    category: TuneCategory,
    contentPadding: PaddingValues,
    onOpenHome: () -> Unit,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    EffectList(
        state = state,
        vdcFiles = vdcFiles,
        kernelFiles = kernelFiles,
        actions = actions,
        category = category,
        contentPadding = contentPadding,
        onOpenHome = onOpenHome,
        onOpenEqEditor = onOpenEqEditor,
        modifier = modifier,
        listState = listState,
    )
}

@Composable
fun EffectList(
    state: EffectState,
    vdcFiles: List<String>,
    kernelFiles: List<String>,
    actions: EffectActions,
    category: TuneCategory,
    contentPadding: PaddingValues,
    onOpenHome: () -> Unit,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val filteredSections =
        remember(category) {
            TUNE_SECTIONS.filter { category == TuneCategory.All || it.category == category }
        }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val sectionPairs =
            remember(filteredSections, isWideWindow) {
                if (isWideWindow) filteredSections.chunked(2) else emptyList()
            }

        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = null,
            modifier = modifier,
        ) {
            if (!state.masterEnable) {
                item(key = "master_off_banner", contentType = "banner") {
                    MasterOffBanner(
                        onClick = onOpenHome,
                        modifier = Modifier.padding(vertical = UiDimens.XSmall),
                    )
                }
            }
            if (isWideWindow) {
                items(
                    items = sectionPairs,
                    key = { pair -> pair.first().key },
                    contentType = { "effect_section_pair" },
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            TuneSectionContent(
                                key = pair[0].key,
                                state = state,
                                vdcFiles = vdcFiles,
                                kernelFiles = kernelFiles,
                                actions = actions,
                                onOpenEqEditor = onOpenEqEditor,
                            )
                        }
                        if (pair.size > 1) {
                            Box(modifier = Modifier.weight(1f)) {
                                TuneSectionContent(
                                    key = pair[1].key,
                                    state = state,
                                    vdcFiles = vdcFiles,
                                    kernelFiles = kernelFiles,
                                    actions = actions,
                                    onOpenEqEditor = onOpenEqEditor,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = filteredSections,
                    key = { section -> section.key },
                    contentType = { "effect_section" },
                ) { section ->
                    TuneSectionContent(
                        key = section.key,
                        state = state,
                        vdcFiles = vdcFiles,
                        kernelFiles = kernelFiles,
                        actions = actions,
                        onOpenEqEditor = onOpenEqEditor,
                    )
                }
            }
        }
    }
}

@Composable
private fun TuneSectionContent(
    key: String,
    state: EffectState,
    vdcFiles: List<String>,
    kernelFiles: List<String>,
    actions: EffectActions,
    onOpenEqEditor: (Int) -> Unit,
) {
    when (key) {
        "masterLimiter" -> MasterLimiterRows(state, actions)
        "playbackGainControl" -> PlaybackGainSection(state, actions)
        "lufs" -> LUFSTargetingSection(state, actions)
        "multibandCompressor" -> MultibandCompressorSection(state, actions)
        "fetCompressor" -> FetCompressorSection(state, actions)
        "ddc" -> DdcSection(state, vdcFiles, actions)
        "spectrumExtension" -> SpectrumExtensionSection(state, actions)
        "equalizer" -> EqualizerSection(state, actions, onOpenEqEditor = onOpenEqEditor)
        "dynamicEq" -> DynamicEqSection(state, actions)
        "convolver" -> ConvolverSection(state, kernelFiles, actions)
        "fieldSurround" -> FieldSurroundSection(state, actions)
        "diffSurround" -> DiffSurroundSection(state, actions)
        "stereoImager" -> StereoImagerSection(state, actions)
        "headphoneSurround" -> HeadphoneSurroundSection(state, actions)
        "reverb" -> ReverberationSection(state, actions)
        "dynamicSystem" -> DynamicSystemSection(state, actions)
        "tubeSimulator" -> TubeSimulatorSection(state, actions)
        "psychoacousticBass" -> PsychoacousticBassSection(state, actions)
        "bass" -> ViperBassSection(state, actions)
        "bassMono" -> ViperBassMonoSection(state, actions)
        "clarity" -> ViperClaritySection(state, actions)
        "cure" -> AuditoryProtectionSection(state, actions)
        "analogX" -> AnalogXSection(state, actions)
        "speakerCorrection" -> SpeakerOptSection(state, actions)
    }
}

@Composable
private fun MasterOffBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    ViperCard(
        onClick = onClick,
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = UiDimens.Standard,
                        vertical = UiDimens.Large,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Symbol(
                symbol = MiuixIcons.Symbol.Info,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiDimens.IconMedium),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Text(
                text = stringResource(R.string.home_master_off),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Symbol(
                symbol = MiuixIcons.Symbol.Next,
                contentDescription = null,
                weight = SymbolWeights.Light,
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier =
                    Modifier
                        .size(UiDimens.IconSmall)
                        .graphicsLayer {
                            if (isRtl) scaleX = -1f
                        },
            )
        }
    }
}

@Immutable
private data class TuneSectionDescriptor(
    val key: String,
    val category: TuneCategory,
)

private val TUNE_SECTIONS =
    listOf(
        TuneSectionDescriptor("masterLimiter", TuneCategory.Output),
        TuneSectionDescriptor("playbackGainControl", TuneCategory.Dynamics),
        TuneSectionDescriptor("lufs", TuneCategory.Dynamics),
        TuneSectionDescriptor("multibandCompressor", TuneCategory.Dynamics),
        TuneSectionDescriptor("fetCompressor", TuneCategory.Dynamics),
        TuneSectionDescriptor("ddc", TuneCategory.Tone),
        TuneSectionDescriptor("spectrumExtension", TuneCategory.Tone),
        TuneSectionDescriptor("equalizer", TuneCategory.Tone),
        TuneSectionDescriptor("dynamicEq", TuneCategory.Tone),
        TuneSectionDescriptor("convolver", TuneCategory.Tone),
        TuneSectionDescriptor("fieldSurround", TuneCategory.Space),
        TuneSectionDescriptor("diffSurround", TuneCategory.Space),
        TuneSectionDescriptor("stereoImager", TuneCategory.Space),
        TuneSectionDescriptor("headphoneSurround", TuneCategory.Space),
        TuneSectionDescriptor("reverb", TuneCategory.Space),
        TuneSectionDescriptor("dynamicSystem", TuneCategory.Dynamics),
        TuneSectionDescriptor("tubeSimulator", TuneCategory.Tone),
        TuneSectionDescriptor("psychoacousticBass", TuneCategory.Tone),
        TuneSectionDescriptor("bass", TuneCategory.Tone),
        TuneSectionDescriptor("bassMono", TuneCategory.Tone),
        TuneSectionDescriptor("clarity", TuneCategory.Tone),
        TuneSectionDescriptor("cure", TuneCategory.Space),
        TuneSectionDescriptor("analogX", TuneCategory.Tone),
        TuneSectionDescriptor("speakerCorrection", TuneCategory.Output),
    )
