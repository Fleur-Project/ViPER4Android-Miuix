package com.llsl.viper4android.ui.screens.eq

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.ui.components.EqEditorContent
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.isWideScreenWindow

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)

        ViperGlassScaffold(
            title = stringResource(R.string.section_equalizer),
            expandable = !isWideWindow,
            isContentScrolled = listState.canScrollBackward,
            navigationIcon = { MiuixBackButton(onClick = onBack) },
        ) { paddingValues, scrollModifier ->
            val layoutDirection = LocalLayoutDirection.current
            val basePadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )
            if (isWideWindow) {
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
                    twoPane = true,
                    listState = listState,
                    contentPadding = basePadding,
                    scrollModifier = scrollModifier,
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = basePadding,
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
    }
}
