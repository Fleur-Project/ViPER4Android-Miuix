package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.presetpack.PresetPackAssetKind
import com.llsl.viper4android.data.presetpack.PresetPackConflictPolicy
import com.llsl.viper4android.data.presetpack.PresetPackFailureReason
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.isWideScreenWindow
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val PackReviewMaxWidth = 600.dp
private val PackReviewWideMaxWidth = 840.dp

@Composable
fun PresetPackImportReviewScreen(
    state: PresetPackImportState,
    onImport: (PresetPackConflictPolicy, PresetPackConflictPolicy) -> Unit,
    onCancel: () -> Unit,
) {
    val listState = rememberLazyListState()
    val preview = state.preview
    var presetPolicy by remember(preview?.fileName) {
        mutableStateOf(PresetPackConflictPolicy.KeepLocal)
    }
    var assetPolicy by remember(preview?.fileName) {
        mutableStateOf(PresetPackConflictPolicy.KeepLocal)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val contentMaxWidth = if (isWideWindow) PackReviewWideMaxWidth else PackReviewMaxWidth

        ViperGlassScaffold(
            title = stringResource(R.string.preset_pack_import_title),
            subtitle = preview?.fileName ?: state.failure?.fileName.orEmpty(),
            isContentScrolled = listState.canScrollBackward,
            navigationIcon = { MiuixBackButton(onClick = onCancel) },
            bottomBar = {
                PackReviewBottomBar(
                    canImport = preview != null,
                    saving = state.saving,
                    maxWidth = contentMaxWidth,
                    onCancel = onCancel,
                    onImport = { onImport(presetPolicy, assetPolicy) },
                )
            },
        ) { paddingValues, scrollModifier ->
            val layoutDirection = LocalLayoutDirection.current
            val contentPadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )

            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = null,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = scrollModifier,
            ) {
                when {
                    state.loading -> {
                        centeredLoadingItem(R.string.preset_pack_import_loading)
                    }

                    state.failure != null -> {
                        item(key = "pack_import_failure", contentType = "error") {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = contentMaxWidth)) {
                                PresetInfoNoteCard(
                                    message = formatPresetPackFailureMessage(state.failure),
                                    isError = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    preview != null -> {
                        item(key = "pack_import_summary", contentType = "summary") {
                            PackSummaryCard(
                                preview = preview,
                                modifier =
                                    Modifier
                                        .widthIn(max = contentMaxWidth)
                                        .padding(bottom = UiDimens.Large),
                            )
                        }

                        if (preview.conflictSummary.presetConflictCount > 0) {
                            item(key = "pack_preset_conflicts", contentType = "conflict_policy") {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = contentMaxWidth)
                                            .padding(bottom = UiDimens.Large),
                                ) {
                                    DialogSectionLabel(
                                        label = stringResource(R.string.preset_pack_conflicts_presets),
                                    )
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        RadioButtonPreference(
                                            title = stringResource(R.string.preset_pack_policy_keep_local_presets),
                                            selected = presetPolicy == PresetPackConflictPolicy.KeepLocal,
                                            enabled = !state.saving,
                                            onClick = { presetPolicy = PresetPackConflictPolicy.KeepLocal },
                                        )
                                        RowDivider()
                                        RadioButtonPreference(
                                            title = stringResource(R.string.preset_pack_policy_use_pack_presets),
                                            selected = presetPolicy == PresetPackConflictPolicy.UsePack,
                                            enabled = !state.saving,
                                            onClick = { presetPolicy = PresetPackConflictPolicy.UsePack },
                                        )
                                    }
                                }
                            }
                        }

                        if (preview.conflictSummary.assetConflictCount > 0) {
                            item(key = "pack_asset_conflicts", contentType = "conflict_policy") {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = contentMaxWidth)
                                            .padding(bottom = UiDimens.Large),
                                ) {
                                    DialogSectionLabel(
                                        label = stringResource(R.string.preset_pack_conflicts_assets),
                                    )
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        RadioButtonPreference(
                                            title = stringResource(R.string.preset_pack_policy_keep_local_assets),
                                            selected = assetPolicy == PresetPackConflictPolicy.KeepLocal,
                                            enabled = !state.saving,
                                            onClick = { assetPolicy = PresetPackConflictPolicy.KeepLocal },
                                        )
                                        RowDivider()
                                        RadioButtonPreference(
                                            title = stringResource(R.string.preset_pack_policy_use_pack_assets),
                                            selected = assetPolicy == PresetPackConflictPolicy.UsePack,
                                            enabled = !state.saving,
                                            onClick = { assetPolicy = PresetPackConflictPolicy.UsePack },
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "pack_presets_header", contentType = "section_header") {
                            DialogSectionLabel(
                                label = stringResource(R.string.preset_pack_summary_presets),
                                modifier = Modifier.fillMaxWidth().widthIn(max = contentMaxWidth),
                            )
                        }
                        item(key = "pack_presets_list", contentType = "preview_list") {
                            GlassCard(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = contentMaxWidth)
                                        .padding(bottom = UiDimens.Large),
                            ) {
                                preview.presetNames.forEachIndexed { index, name ->
                                    if (index > 0) RowDivider()
                                    val isConflict = name in preview.conflictSummary.presetNames
                                    val action =
                                        when {
                                            !isConflict -> PackPreviewAction.Add
                                            presetPolicy == PresetPackConflictPolicy.KeepLocal -> PackPreviewAction.Skip
                                            else -> PackPreviewAction.Replace
                                        }
                                    PackPreviewRow(
                                        title = name,
                                        action = action,
                                    )
                                }
                            }
                        }

                        val allAssets =
                            preview.ddcFileNames.map { it to PresetPackAssetKind.DDC } +
                                preview.kernelFileNames.map { it to PresetPackAssetKind.KERNEL }
                        if (allAssets.isNotEmpty()) {
                            item(key = "pack_assets_header", contentType = "section_header") {
                                DialogSectionLabel(
                                    label = stringResource(R.string.preset_pack_summary_assets),
                                    modifier = Modifier.fillMaxWidth().widthIn(max = contentMaxWidth),
                                )
                            }
                            item(key = "pack_assets_list", contentType = "preview_list") {
                                GlassCard(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = contentMaxWidth)
                                            .padding(bottom = UiDimens.Large),
                                ) {
                                    allAssets.forEachIndexed { index, (fileName, kind) ->
                                        if (index > 0) RowDivider()
                                        val isConflict =
                                            preview.conflictSummary.assetConflicts.any {
                                                it.kind == kind && it.fileName == fileName
                                            }
                                        val action =
                                            when {
                                                !isConflict -> {
                                                    PackPreviewAction.Add
                                                }

                                                assetPolicy == PresetPackConflictPolicy.KeepLocal -> {
                                                    PackPreviewAction.KeepLocal
                                                }

                                                else -> {
                                                    PackPreviewAction.Replace
                                                }
                                            }
                                        PackPreviewRow(
                                            title = fileName,
                                            subtitle =
                                                stringResource(
                                                    when (kind) {
                                                        PresetPackAssetKind.DDC -> {
                                                            R.string.preset_pack_asset_kind_ddc
                                                        }

                                                        PresetPackAssetKind.KERNEL -> {
                                                            R.string.preset_pack_asset_kind_kernel
                                                        }
                                                    },
                                                ),
                                            action = action,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackSummaryCard(
    preview: PresetPackImportPreview,
    modifier: Modifier = Modifier,
) {
    DialogCard(modifier = modifier.fillMaxWidth()) {
        InfoRow(
            label = stringResource(R.string.preset_import_review_file),
            value = preview.fileName,
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_pack_summary_presets),
            value = preview.presetCount.toString(),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_pack_summary_ddc),
            value = preview.ddcFileCount.toString(),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_pack_summary_kernels),
            value = preview.kernelFileCount.toString(),
        )
    }
}

private enum class PackPreviewAction(
    val labelRes: Int,
) {
    Add(R.string.preset_pack_preview_add),
    Replace(R.string.preset_pack_preview_replace),
    Skip(R.string.preset_pack_preview_skip),
    KeepLocal(R.string.preset_pack_preview_keep_local),
}

@Composable
private fun PackPreviewRow(
    title: String,
    action: PackPreviewAction,
    subtitle: String? = null,
) {
    val actionColor: Color =
        when (action) {
            PackPreviewAction.Add -> MiuixTheme.colorScheme.primary
            PackPreviewAction.Replace -> MiuixTheme.colorScheme.error
            PackPreviewAction.Skip, PackPreviewAction.KeepLocal -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = stringResource(action.labelRes),
            style = MiuixTheme.textStyles.body2,
            color = actionColor,
        )
    }
}

@Composable
private fun PackReviewBottomBar(
    canImport: Boolean,
    saving: Boolean,
    maxWidth: androidx.compose.ui.unit.Dp,
    onCancel: () -> Unit,
    onImport: () -> Unit,
) {
    ViperGlassBottomBar {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxWidth)
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
            ) {
                if (canImport) {
                    PackActionButton(
                        text = stringResource(android.R.string.cancel),
                        colors = ButtonDefaults.buttonColors(),
                        enabled = !saving,
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    )
                    PackActionButton(
                        text = stringResource(R.string.preset_pack_import_action),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        enabled = !saving,
                        onClick = onImport,
                        modifier = Modifier.weight(1.2f),
                    )
                } else {
                    PackActionButton(
                        text = stringResource(R.string.action_close),
                        colors = ButtonDefaults.buttonColors(),
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PackActionButton(
    text: String,
    colors: ButtonColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        insideMargin =
            PaddingValues(
                horizontal = UiDimens.Large,
                vertical = ButtonDefaults.InsideMargin.calculateTopPadding(),
            ),
        modifier = modifier.defaultMinSize(minHeight = UiDimens.MinTouchTarget),
    ) {
        Text(
            text = text,
            color = if (enabled) colors.contentColor else colors.disabledContentColor,
            style = MiuixTheme.textStyles.button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun formatPresetPackFailureMessage(failure: PresetPackImportFailure): String =
    when (failure.reason) {
        PresetPackFailureReason.INVALID_ARCHIVE -> stringResource(R.string.preset_pack_error_invalid_archive)
        PresetPackFailureReason.MISSING_MANIFEST -> stringResource(R.string.preset_pack_error_missing_manifest)
        PresetPackFailureReason.MISSING_PRESETS -> stringResource(R.string.preset_pack_error_missing_presets)
        PresetPackFailureReason.UNSUPPORTED_FORMAT -> stringResource(R.string.preset_pack_error_unsupported_format)
        PresetPackFailureReason.UNSUPPORTED_VERSION -> stringResource(R.string.preset_pack_error_unsupported_version)
        PresetPackFailureReason.INVALID_MANIFEST -> stringResource(R.string.preset_pack_error_invalid_manifest)
        PresetPackFailureReason.INVALID_PRESETS -> stringResource(R.string.preset_pack_error_invalid_presets)
        PresetPackFailureReason.INVALID_PRESET_NAME -> stringResource(R.string.preset_pack_error_invalid_preset_name)
        PresetPackFailureReason.INVALID_PRESET_JSON -> stringResource(R.string.preset_pack_error_invalid_preset_json)
        PresetPackFailureReason.DUPLICATE_PRESET_NAME -> stringResource(R.string.preset_pack_error_duplicate_preset)
        PresetPackFailureReason.UNSAFE_PATH -> stringResource(R.string.preset_pack_error_unsafe_path)
        PresetPackFailureReason.DUPLICATE_ENTRY -> stringResource(R.string.preset_pack_error_duplicate_entry)
        PresetPackFailureReason.UNKNOWN_ENTRY -> stringResource(R.string.preset_pack_error_unknown_entry)
        PresetPackFailureReason.TOO_MANY_ENTRIES -> stringResource(R.string.preset_pack_error_too_many_entries)
        PresetPackFailureReason.TOO_MANY_PRESETS -> stringResource(R.string.preset_pack_error_too_many_presets)
        PresetPackFailureReason.ENTRY_TOO_LARGE -> stringResource(R.string.preset_pack_error_entry_too_large)
        PresetPackFailureReason.PACK_TOO_LARGE -> stringResource(R.string.preset_pack_error_pack_too_large)
        PresetPackFailureReason.INVALID_ASSET_NAME -> stringResource(R.string.preset_pack_error_invalid_asset_name)
        PresetPackFailureReason.INVALID_ASSET_TYPE -> stringResource(R.string.preset_pack_error_invalid_asset_type)
        PresetPackFailureReason.COUNT_MISMATCH -> stringResource(R.string.preset_pack_error_count_mismatch)
    }
