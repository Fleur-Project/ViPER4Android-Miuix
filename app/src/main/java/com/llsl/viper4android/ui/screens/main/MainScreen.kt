package com.llsl.viper4android.ui.screens.main

import androidx.annotation.StringRes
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
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperToggleChip
import com.llsl.viper4android.ui.components.centeredEmptyItem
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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.abs

private const val OUTPUT_ACTIVE_EPSILON = 0.005f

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
    activeOnly: Boolean = false,
    onToggleActiveOnly: (Boolean) -> Unit = {},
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
        activeOnly = activeOnly,
        onToggleActiveOnly = onToggleActiveOnly,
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
    activeOnly: Boolean = false,
    onToggleActiveOnly: (Boolean) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
) {
    val categorySections =
        remember(category) {
            TUNE_SECTIONS.filter { category == TuneCategory.All || it.category == category }
        }
    val activeCountInCategory =
        remember(categorySections, state) {
            categorySections.count { it.isActive(state) }
        }
    val filteredSections =
        remember(categorySections, state, activeOnly) {
            if (activeOnly) categorySections.filter { it.isActive(state) } else categorySections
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
            item(key = "tune_active_filter", contentType = "filter") {
                val filterLabel =
                    if (activeCountInCategory > 0) {
                        stringResource(R.string.tune_active_only_count, activeCountInCategory)
                    } else {
                        stringResource(R.string.tune_active_only)
                    }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = UiDimens.XSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViperToggleChip(
                        label = filterLabel,
                        checked = activeOnly,
                        onCheckedChange = onToggleActiveOnly,
                    )
                }
            }
            if (filteredSections.isEmpty()) {
                centeredEmptyItem(R.string.tune_active_empty)
            } else if (isWideWindow) {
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
    Card(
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

/** Full-screen glass search overlay filtering Tune effect cards by localized title and stage. */
@Composable
fun TuneSearchOverlay(
    expanded: Boolean,
    state: EffectState,
    onSelectSection: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sectionTitles = TUNE_SECTIONS.associate { it.key to stringResource(it.titleRes) }
    val categoryLabels = TuneCategory.entries.associateWith { stringResource(it.labelRes) }
    ViperSearchOverlay(
        expanded = expanded,
        label = stringResource(R.string.tune_search),
        onDismissRequest = onDismissRequest,
    ) { contentPadding, listModifier, listState, query ->
        val filtered =
            remember(query, sectionTitles, categoryLabels) {
                if (query.isEmpty()) {
                    TUNE_SECTIONS
                } else {
                    TUNE_SECTIONS.filter { section ->
                        val title = sectionTitles[section.key].orEmpty()
                        val stage = categoryLabels[section.category].orEmpty()
                        title.contains(query, ignoreCase = true) || stage.contains(query, ignoreCase = true)
                    }
                }
            }
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = null,
            modifier = listModifier,
        ) {
            if (filtered.isEmpty()) {
                centeredEmptyItem(R.string.tune_search_empty)
            } else {
                item(key = "tune_search_results", contentType = "section_card") {
                    DialogCard {
                        filtered.forEachIndexed { index, section ->
                            val isActive = section.isActive(state)
                            NavRow(
                                label = sectionTitles[section.key].orEmpty(),
                                subtitle = categoryLabels[section.category],
                                statusColor = if (isActive) MiuixTheme.colorScheme.primary else null,
                                onClick = {
                                    onDismissRequest()
                                    onSelectSection(section.key)
                                },
                            )
                            if (index != filtered.lastIndex) {
                                RowDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

fun tuneSectionListIndex(
    key: String,
    masterEnabled: Boolean,
    isWideWindow: Boolean,
): Int {
    val idx = TUNE_SECTIONS.indexOfFirst { it.key == key }
    if (idx < 0) return 0
    val headerItems = (if (masterEnabled) 0 else 1) + 1
    return headerItems + if (isWideWindow) idx / 2 else idx
}

@Immutable
private data class TuneSectionDescriptor(
    val key: String,
    val category: TuneCategory,
    @param:StringRes val titleRes: Int,
    val isActive: (EffectState) -> Boolean,
)

private fun hasCustomMasterOutput(state: EffectState): Boolean =
    abs(state.out.volume - 1.0f) > OUTPUT_ACTIVE_EPSILON ||
        abs(state.out.channelPan) > OUTPUT_ACTIVE_EPSILON ||
        abs(state.out.limiter - 1.0f) > OUTPUT_ACTIVE_EPSILON

private val TUNE_SECTIONS =
    listOf(
        TuneSectionDescriptor("masterLimiter", TuneCategory.Output, R.string.section_master_limiter, ::hasCustomMasterOutput),
        TuneSectionDescriptor("playbackGainControl", TuneCategory.Dynamics, R.string.section_agc) { it.playbackGainControl.enable },
        TuneSectionDescriptor("lufs", TuneCategory.Dynamics, R.string.section_lufs_targeting) { it.lufs.enable },
        TuneSectionDescriptor(
            "multibandCompressor",
            TuneCategory.Dynamics,
            R.string.section_multiband_compressor,
        ) { it.multibandCompressor.enable },
        TuneSectionDescriptor("fetCompressor", TuneCategory.Dynamics, R.string.section_fet_compressor) { it.fetCompressor.enable },
        TuneSectionDescriptor("ddc", TuneCategory.Tone, R.string.section_ddc) { it.ddc.enable },
        TuneSectionDescriptor("spectrumExtension", TuneCategory.Tone, R.string.section_spectrum_extension) { it.spectrumExtension.enable },
        TuneSectionDescriptor("equalizer", TuneCategory.Tone, R.string.section_equalizer) { it.eq.enable },
        TuneSectionDescriptor("dynamicEq", TuneCategory.Tone, R.string.section_dynamic_eq) { it.dynamicEq.enable },
        TuneSectionDescriptor("convolver", TuneCategory.Tone, R.string.section_convolver) { it.convolver.enable },
        TuneSectionDescriptor("fieldSurround", TuneCategory.Space, R.string.section_field_surround) { it.fieldSurround.enable },
        TuneSectionDescriptor("diffSurround", TuneCategory.Space, R.string.section_diff_surround) { it.diffSurround.enable },
        TuneSectionDescriptor("stereoImager", TuneCategory.Space, R.string.section_stereo_imager) { it.stereoImager.enable },
        TuneSectionDescriptor("headphoneSurround", TuneCategory.Space, R.string.section_headphone_surround) { it.headphoneSurround.enable },
        TuneSectionDescriptor("reverb", TuneCategory.Space, R.string.section_reverb) { it.reverb.enable },
        TuneSectionDescriptor("dynamicSystem", TuneCategory.Dynamics, R.string.section_dynamic_system) { it.dynamicSystem.enable },
        TuneSectionDescriptor("tubeSimulator", TuneCategory.Tone, R.string.section_tube_simulator) { it.tubeSimulator.enable },
        TuneSectionDescriptor("psychoacousticBass", TuneCategory.Tone, R.string.section_psycho_bass) { it.psychoacousticBass.enable },
        TuneSectionDescriptor("bass", TuneCategory.Tone, R.string.section_viper_bass) { it.bass.enable },
        TuneSectionDescriptor("bassMono", TuneCategory.Tone, R.string.section_viper_bass_mono) { it.bassMono.enable },
        TuneSectionDescriptor("clarity", TuneCategory.Tone, R.string.section_viper_clarity) { it.clarity.enable },
        TuneSectionDescriptor("cure", TuneCategory.Space, R.string.section_cure) { it.cure.enable },
        TuneSectionDescriptor("analogX", TuneCategory.Tone, R.string.section_analogx) { it.analogX.enable },
        TuneSectionDescriptor(
            "speakerCorrection",
            TuneCategory.Output,
            R.string.section_speaker_optimization,
        ) { it.speakerCorrection.enable },
    )
