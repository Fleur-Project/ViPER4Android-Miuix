package com.llsl.viper4android.ui.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun TunePage(
    viewModel: MainViewModel,
    category: TuneCategory,
    onCategoryChange: (TuneCategory) -> Unit,
    contentPadding: PaddingValues,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tabs =
        TuneCategory.entries.map { tuneCategory ->
            stringResource(tuneCategory.labelRes)
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
    ) {
        TabRow(
            tabs = tabs,
            selectedTabIndex = category.ordinal,
            onTabSelected = { index -> onCategoryChange(TuneCategory.entries[index]) },
            modifier =
                Modifier.padding(
                    horizontal = UiDimens.Standard,
                    vertical = UiDimens.Small,
                ),
        )
        if (!state.masterEnable) {
            MasterOffBanner(
                modifier =
                    Modifier.padding(
                        horizontal = UiDimens.Standard,
                        vertical = UiDimens.Tiny,
                    ),
            )
        }
        EffectList(
            state = state,
            viewModel = viewModel,
            category = category,
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
            onOpenEqEditor = onOpenEqEditor,
            modifier = modifier.weight(1f),
            listState = listState,
        )
    }
}

@Composable
fun EffectList(
    state: EffectState,
    viewModel: MainViewModel,
    category: TuneCategory,
    contentPadding: PaddingValues,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val sections =
        listOf(
            TuneSection("masterLimiter", TuneCategory.Output) { MasterLimiterRows(state, viewModel) },
            TuneSection("playbackGainControl", TuneCategory.Dynamics) { PlaybackGainSection(state, viewModel) },
            TuneSection("lufs", TuneCategory.Dynamics) { LUFSTargetingSection(state, viewModel) },
            TuneSection("multibandCompressor", TuneCategory.Dynamics) { MultibandCompressorSection(state, viewModel) },
            TuneSection("fetCompressor", TuneCategory.Dynamics) { FetCompressorSection(state, viewModel) },
            TuneSection("ddc", TuneCategory.Tone) { DdcSection(state, viewModel) },
            TuneSection("spectrumExtension", TuneCategory.Tone) { SpectrumExtensionSection(state, viewModel) },
            TuneSection("equalizer", TuneCategory.Tone) {
                EqualizerSection(state, viewModel, onOpenEqEditor = onOpenEqEditor)
            },
            TuneSection("dynamicEq", TuneCategory.Tone) { DynamicEqSection(state, viewModel) },
            TuneSection("convolver", TuneCategory.Tone) { ConvolverSection(state, viewModel) },
            TuneSection("fieldSurround", TuneCategory.Space) { FieldSurroundSection(state, viewModel) },
            TuneSection("diffSurround", TuneCategory.Space) { DiffSurroundSection(state, viewModel) },
            TuneSection("stereoImager", TuneCategory.Space) { StereoImagerSection(state, viewModel) },
            TuneSection("headphoneSurround", TuneCategory.Space) { HeadphoneSurroundSection(state, viewModel) },
            TuneSection("reverb", TuneCategory.Space) { ReverberationSection(state, viewModel) },
            TuneSection("dynamicSystem", TuneCategory.Dynamics) { DynamicSystemSection(state, viewModel) },
            TuneSection("tubeSimulator", TuneCategory.Tone) { TubeSimulatorSection(state, viewModel) },
            TuneSection("psychoacousticBass", TuneCategory.Tone) { PsychoacousticBassSection(state, viewModel) },
            TuneSection("bass", TuneCategory.Tone) { ViperBassSection(state, viewModel) },
            TuneSection("bassMono", TuneCategory.Tone) { ViperBassMonoSection(state, viewModel) },
            TuneSection("clarity", TuneCategory.Tone) { ViperClaritySection(state, viewModel) },
            TuneSection("cure", TuneCategory.Space) { AuditoryProtectionSection(state, viewModel) },
            TuneSection("analogX", TuneCategory.Tone) { AnalogXSection(state, viewModel) },
            TuneSection("speakerCorrection", TuneCategory.Output) { SpeakerOptSection(state, viewModel) },
        )

    LaunchedEffect(category) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        verticalArrangement = Arrangement.spacedBy(UiDimens.Tiny),
        modifier = modifier,
    ) {
        sections.forEach { section ->
            if (category == TuneCategory.All || section.category == category) {
                item(key = section.key) {
                    section.content()
                }
            }
        }
    }
}

@Composable
private fun MasterOffBanner(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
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
            )
        }
    }
}

private class TuneSection(
    val key: String,
    val category: TuneCategory,
    val content: @Composable () -> Unit,
)
