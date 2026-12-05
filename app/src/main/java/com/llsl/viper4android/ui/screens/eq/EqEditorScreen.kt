package com.llsl.viper4android.ui.screens.eq

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.ui.components.EqEditorContent
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun EqEditorScreen(
    bands: List<Float>,
    onBandsChange: (List<Double>) -> Unit,
    presetId: Long?,
    presets: List<EqPreset>,
    onPresetSelect: (Long) -> Unit,
    onPresetAdd: (String) -> Unit,
    onPresetDelete: (Long) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    bandCount: Int = 10,
) {
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.section_equalizer),
                navigationIcon = { MiuixBackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = UiDimens.Standard,
                    end = UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                ),
            modifier =
                Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .scrollEndHaptic(),
        ) {
            item {
                EqEditorContent(
                    bands = bands,
                    onBandsChange = onBandsChange,
                    presetId = presetId,
                    presets = presets,
                    onPresetSelect = onPresetSelect,
                    onPresetAdd = onPresetAdd,
                    onPresetDelete = onPresetDelete,
                    onReset = onReset,
                    bandCount = bandCount,
                    scrollableBands = false,
                )
            }
        }
    }
}
