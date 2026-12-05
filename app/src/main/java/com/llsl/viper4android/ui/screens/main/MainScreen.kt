package com.llsl.viper4android.ui.screens.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.llsl.viper4android.effect.EffectState

@Composable
fun EffectList(
    state: EffectState,
    viewModel: MainViewModel,
    contentPadding: PaddingValues,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val targetAlpha = if (state.masterEnable) 1f else 0.38f
    val alphaState =
        animateFloatAsState(
            targetValue = targetAlpha,
            animationSpec = tween(durationMillis = 200),
            label = "effectListAlpha",
        )
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        modifier = modifier.graphicsLayer { alpha = alphaState.value },
    ) {
        item { MasterLimiterRows(state, viewModel) }
        item { PlaybackGainSection(state, viewModel) }
        item { LUFSTargetingSection(state, viewModel) }
        item { MultibandCompressorSection(state, viewModel) }
        item { FetCompressorSection(state, viewModel) }
        item { DdcSection(state, viewModel) }
        item { SpectrumExtensionSection(state, viewModel) }
        item { EqualizerSection(state, viewModel, onOpenEqEditor = onOpenEqEditor) }
        item { DynamicEqSection(state, viewModel) }
        item { ConvolverSection(state, viewModel) }
        item { FieldSurroundSection(state, viewModel) }
        item { DiffSurroundSection(state, viewModel) }
        item { StereoImagerSection(state, viewModel) }
        item { HeadphoneSurroundSection(state, viewModel) }
        item { ReverberationSection(state, viewModel) }
        item { DynamicSystemSection(state, viewModel) }
        item { TubeSimulatorSection(state, viewModel) }
        item { PsychoacousticBassSection(state, viewModel) }
        item { ViperBassSection(state, viewModel) }
        item { ViperBassMonoSection(state, viewModel) }
        item { ViperClaritySection(state, viewModel) }
        item { AuditoryProtectionSection(state, viewModel) }
        item { AnalogXSection(state, viewModel) }
        item { SpeakerOptSection(state, viewModel) }
    }
}
