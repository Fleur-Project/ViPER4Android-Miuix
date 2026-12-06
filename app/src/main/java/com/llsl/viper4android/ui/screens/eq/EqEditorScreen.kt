package com.llsl.viper4android.ui.screens.eq

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.ui.components.EqEditorContent
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold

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
    val listState = rememberLazyListState()

    ViperGlassScaffold(
        title = stringResource(R.string.section_equalizer),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
    ) { paddingValues, scrollModifier ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            state = listState,
            contentPadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                ),
            overscrollEffect = null,
            modifier = scrollModifier,
        ) {
            item(key = "eq_editor_content", contentType = "eq_editor") {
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
