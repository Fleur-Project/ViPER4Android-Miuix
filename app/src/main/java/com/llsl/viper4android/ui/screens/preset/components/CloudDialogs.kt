package com.llsl.viper4android.ui.screens.preset.components

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.llsl.viper4android.R
import com.llsl.viper4android.data.remote.CloudBatchCompanionSummary
import com.llsl.viper4android.data.remote.CloudConflictResolution
import com.llsl.viper4android.data.remote.CloudPresetSyncStatus
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.shortRevision
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.screens.preset.CloudBatchConfirmDraft
import com.llsl.viper4android.ui.screens.preset.CloudBatchPreviewUiState
import com.llsl.viper4android.ui.screens.preset.CloudPresetPreviewUiState
import com.llsl.viper4android.ui.screens.preset.CloudPresetReviewUiState
import com.llsl.viper4android.ui.screens.preset.DiffKind
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MAX_BATCH_PREVIEW_COMPANIONS = 4

internal sealed interface CloudActiveOverlay {
    val sessionId: Long

    data class PresetAction(
        override val sessionId: Long,
        val item: CloudRepoItem,
        val installed: Boolean,
    ) : CloudActiveOverlay

    data class OverwriteConfirm(
        override val sessionId: Long,
        val item: CloudRepoItem,
    ) : CloudActiveOverlay

    data class BatchConfirm(
        override val sessionId: Long,
        val draft: CloudBatchConfirmDraft,
    ) : CloudActiveOverlay

    data class UpdateReview(
        override val sessionId: Long,
        val item: CloudRepoItem,
    ) : CloudActiveOverlay
}

@Composable
internal fun CloudPresetActionDialog(
    item: CloudRepoItem,
    installed: Boolean,
    previewState: CloudPresetPreviewUiState,
    show: Boolean,
    onDownloadAndApply: () -> Unit,
    onDownloadOnly: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onViewDetails: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val semanticColors = ViperThemeTokens.semanticColors
    val presetSizeLabel =
        remember(item.sizeBytes, context) {
            Formatter.formatShortFileSize(context, item.sizeBytes)
        }
    val summary =
        if (installed) {
            stringResource(R.string.cloud_preset_action_installed)
        } else {
            null
        }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = item.displayName,
        summary = summary,
        onDismissFinished = onDismissFinished,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Standard)) {
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
            ) {
                GlassCard(
                    colors = viperGlassDialogCardColors(),
                    insideMargin = PaddingValues(UiDimens.Large),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.cloud_preset_item_label),
                                style = MiuixTheme.textStyles.body2,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = presetSizeLabel,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }

                        when (previewState) {
                            CloudPresetPreviewUiState.Idle,
                            CloudPresetPreviewUiState.Loading,
                            -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    InfiniteProgressIndicator(
                                        color = MiuixTheme.colorScheme.primary,
                                        size = UiDimens.IconSmall,
                                    )
                                    Spacer(modifier = Modifier.width(UiDimens.Medium))
                                    Text(
                                        text = stringResource(R.string.cloud_checking_assets),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }

                            is CloudPresetPreviewUiState.Failed -> {
                                Text(
                                    text = stringResource(R.string.cloud_check_assets_failed),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = semanticColors.logLevelError,
                                )
                            }

                            is CloudPresetPreviewUiState.Loaded -> {
                                val preview = previewState.preview
                                if (preview.companions.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.cloud_no_bundled_assets),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                } else {
                                    preview.companions.forEach { asset ->
                                        val kindLabel = asset.kind.localizedLabel()
                                        val assetSize =
                                            remember(asset.sizeBytes, context) {
                                                Formatter.formatShortFileSize(context, asset.sizeBytes)
                                            }
                                        val statusText =
                                            when {
                                                !asset.availableInRepo -> stringResource(R.string.cloud_asset_unavailable)
                                                asset.alreadyInstalled -> stringResource(R.string.cloud_asset_saved_size, assetSize)
                                                else -> assetSize
                                            }
                                        val statusColor =
                                            when {
                                                !asset.availableInRepo -> semanticColors.logLevelError
                                                asset.alreadyInstalled -> semanticColors.statusActiveGreen
                                                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "$kindLabel · ${asset.name}",
                                                style = MiuixTheme.textStyles.body2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                                            Text(
                                                text = statusText,
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = statusColor,
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider()
                                val totalLabel =
                                    remember(preview.missingDownloadBytes, context) {
                                        Formatter.formatShortFileSize(context, preview.missingDownloadBytes)
                                    }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.cloud_total_download_size),
                                        style = MiuixTheme.textStyles.footnote1,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = totalLabel,
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Large)) {
                ViperGlassDialogButton(
                    text = stringResource(R.string.cloud_action_download_apply),
                    onClick = onDownloadAndApply,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (installed && onViewDetails != null) {
                    ViperGlassDialogButton(
                        text = stringResource(R.string.cloud_action_view_details),
                        onClick = onViewDetails,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                ViperGlassDialogButton(
                    text = stringResource(R.string.cloud_action_download),
                    onClick = onDownloadOnly,
                    modifier = Modifier.fillMaxWidth(),
                )
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun CloudBatchConfirmDialog(
    draft: CloudBatchConfirmDraft,
    previewState: CloudBatchPreviewUiState,
    show: Boolean,
    onConfirm: (estimatedTotalBytes: Long) -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val context = LocalContext.current
    val semanticColors = ViperThemeTokens.semanticColors
    val activeSummary =
        when (previewState) {
            is CloudBatchPreviewUiState.Loaded -> previewState.summary
            is CloudBatchPreviewUiState.Scanning -> previewState.partialSummary
            else -> null
        }
    val estimatedTotalBytes = draft.baseBytes + (activeSummary?.missingDownloadBytes ?: 0L)

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = stringResource(R.string.cloud_batch_confirm_title),
        summary = stringResource(R.string.cloud_selected_count, draft.totalCount),
        onDismissFinished = onDismissFinished,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Standard)) {
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                GlassCard(
                    colors = viperGlassDialogCardColors(),
                    insideMargin = PaddingValues(UiDimens.Large),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                        draft.categorySummaries.forEach { category ->
                            val sizeLabel =
                                remember(category.totalBytes, context) {
                                    Formatter.formatShortFileSize(context, category.totalBytes)
                                }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text =
                                        stringResource(
                                            R.string.cloud_batch_confirm_category_count,
                                            category.kind.localizedLabel(),
                                            category.count,
                                        ),
                                    style = MiuixTheme.textStyles.body2,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = sizeLabel,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        if (draft.overwriteCount > 0) {
                            val overwriteSizeLabel =
                                remember(draft.overwriteBytes, context) {
                                    Formatter.formatShortFileSize(context, draft.overwriteBytes)
                                }
                            HorizontalDivider()
                            Text(
                                text =
                                    stringResource(
                                        R.string.cloud_batch_confirm_overwrite_summary,
                                        draft.overwriteCount,
                                        overwriteSizeLabel,
                                    ),
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.Medium,
                                color = semanticColors.logLevelError,
                            )
                            val joinedSamples = draft.overwriteSampleNames.joinToString(", ")
                            if (joinedSamples.isNotEmpty()) {
                                val remaining = draft.overwriteCount - draft.overwriteSampleNames.size
                                val sampleText =
                                    if (remaining > 0) {
                                        stringResource(R.string.cloud_batch_confirm_overwrite_more, joinedSamples, remaining)
                                    } else {
                                        joinedSamples
                                    }
                                Text(
                                    text = sampleText,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                GlassCard(
                    colors = viperGlassDialogCardColors(),
                    insideMargin = PaddingValues(UiDimens.Large),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                        if (draft.presetCount > 0) {
                            when (previewState) {
                                CloudBatchPreviewUiState.Idle -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        InfiniteProgressIndicator(
                                            color = MiuixTheme.colorScheme.primary,
                                            size = UiDimens.IconSmall,
                                        )
                                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                                        Text(
                                            text =
                                                stringResource(
                                                    R.string.cloud_batch_checking_assets,
                                                    0,
                                                    draft.presetCount,
                                                ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }

                                is CloudBatchPreviewUiState.Scanning -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        InfiniteProgressIndicator(
                                            color = MiuixTheme.colorScheme.primary,
                                            size = UiDimens.IconSmall,
                                        )
                                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                                        Text(
                                            text =
                                                stringResource(
                                                    R.string.cloud_batch_checking_assets,
                                                    previewState.scannedPresets,
                                                    previewState.totalPresets,
                                                ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    previewState.partialSummary?.let { partial ->
                                        BundledCompanionSummaryContent(
                                            summary = partial,
                                            showEmptyMessage = false,
                                            context = context,
                                            successColor = semanticColors.statusActiveGreen,
                                            errorColor = semanticColors.logLevelError,
                                        )
                                    }
                                }

                                is CloudBatchPreviewUiState.Failed -> {
                                    Text(
                                        text = stringResource(R.string.cloud_check_assets_failed),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = semanticColors.logLevelError,
                                    )
                                }

                                is CloudBatchPreviewUiState.Loaded -> {
                                    BundledCompanionSummaryContent(
                                        summary = previewState.summary,
                                        showEmptyMessage = true,
                                        context = context,
                                        successColor = semanticColors.statusActiveGreen,
                                        errorColor = semanticColors.logLevelError,
                                    )
                                }
                            }
                            HorizontalDivider()
                        }

                        val exactResolved =
                            draft.presetCount == 0 ||
                                (previewState is CloudBatchPreviewUiState.Loaded && previewState.summary.failedPresetCount == 0)
                        val rawTotalLabel =
                            remember(estimatedTotalBytes, context) {
                                Formatter.formatShortFileSize(context, estimatedTotalBytes)
                            }
                        val totalLabel =
                            if (exactResolved) {
                                rawTotalLabel
                            } else {
                                stringResource(R.string.cloud_batch_size_at_least, rawTotalLabel)
                            }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.cloud_total_download_size),
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = totalLabel,
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                ViperGlassDialogButton(
                    text = stringResource(R.string.cloud_action_download),
                    onClick = { onConfirm(estimatedTotalBytes) },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BundledCompanionSummaryContent(
    summary: CloudBatchCompanionSummary,
    showEmptyMessage: Boolean,
    context: Context,
    successColor: Color,
    errorColor: Color,
) {
    val hasDetails =
        summary.companionsToDownload.isNotEmpty() ||
            summary.alreadySavedCount > 0 ||
            summary.unavailableNames.isNotEmpty() ||
            summary.failedPresetCount > 0
    if (!hasDetails) {
        if (showEmptyMessage) {
            Text(
                text = stringResource(R.string.cloud_no_bundled_assets),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        return
    }

    if (summary.ddcToDownloadCount > 0) {
        val ddcBytesLabel =
            remember(summary.ddcToDownloadBytes, context) {
                Formatter.formatShortFileSize(context, summary.ddcToDownloadBytes)
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.cloud_batch_assets_ddc, summary.ddcToDownloadCount),
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = ddcBytesLabel,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }

    if (summary.kernelToDownloadCount > 0) {
        val kernelBytesLabel =
            remember(summary.kernelToDownloadBytes, context) {
                Formatter.formatShortFileSize(context, summary.kernelToDownloadBytes)
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.cloud_batch_assets_kernels, summary.kernelToDownloadCount),
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = kernelBytesLabel,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }

    if (summary.companionsToDownload.isNotEmpty()) {
        val shownCompanions = summary.companionsToDownload.take(MAX_BATCH_PREVIEW_COMPANIONS)
        val joinedCompanions = shownCompanions.joinToString(", ") { it.name }
        val remainingCompanions = summary.companionsToDownload.size - shownCompanions.size
        val companionLine =
            if (remainingCompanions > 0) {
                stringResource(
                    R.string.cloud_batch_confirm_overwrite_more,
                    joinedCompanions,
                    remainingCompanions,
                )
            } else {
                joinedCompanions
            }
        Text(
            text = companionLine,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (summary.alreadySavedCount > 0) {
        val savedBytesLabel =
            remember(summary.alreadySavedBytes, context) {
                Formatter.formatShortFileSize(context, summary.alreadySavedBytes)
            }
        Text(
            text =
                stringResource(
                    R.string.cloud_batch_assets_saved_skipped,
                    summary.alreadySavedCount,
                    savedBytesLabel,
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = successColor,
        )
    }

    if (summary.unavailableNames.isNotEmpty()) {
        Text(
            text =
                stringResource(
                    R.string.cloud_batch_assets_unavailable,
                    summary.unavailableNames.size,
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = errorColor,
        )
    }

    if (summary.failedPresetCount > 0) {
        Text(
            text =
                stringResource(
                    R.string.cloud_batch_assets_partial_failed,
                    summary.failedPresetCount,
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = errorColor,
        )
    }
}

@Composable
internal fun CloudUpdateReviewDialog(
    item: CloudRepoItem,
    reviewState: CloudPresetReviewUiState,
    show: Boolean,
    onResolve: (CloudConflictResolution) -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    val windowHeightDp =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    val loadedData = (reviewState as? CloudPresetReviewUiState.Loaded)?.data
    val isConflict = loadedData?.status == CloudPresetSyncStatus.Conflict

    val title =
        stringResource(
            if (isConflict) R.string.cloud_update_conflict_title else R.string.cloud_update_review_title,
        )

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = title,
        summary = item.displayName,
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ScrollableDialogBody(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = windowHeightDp * 0.6f),
            ) {
                when (reviewState) {
                    CloudPresetReviewUiState.Idle,
                    CloudPresetReviewUiState.Loading,
                    -> {
                        GlassCard(
                            colors = viperGlassDialogCardColors(),
                            insideMargin = PaddingValues(UiDimens.Standard),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                InfiniteProgressIndicator(
                                    color = MiuixTheme.colorScheme.primary,
                                    size = UiDimens.IconSmall,
                                )
                                Spacer(modifier = Modifier.width(UiDimens.Medium))
                                Text(
                                    text = stringResource(R.string.cloud_update_loading_remote),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }

                    is CloudPresetReviewUiState.Failed -> {
                        GlassCard(
                            colors = viperGlassDialogCardColors(),
                            insideMargin = PaddingValues(UiDimens.Standard),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.cloud_update_load_failed),
                                style = MiuixTheme.textStyles.body2,
                                color = semanticColors.logLevelError,
                            )
                        }
                    }

                    is CloudPresetReviewUiState.Loaded -> {
                        val data = reviewState.data
                        val diff = data.diff
                        val fromRev = shortRevision(data.source?.sourceRevision.orEmpty())
                        val toRev = shortRevision(data.item.sha)
                        val bodyRes =
                            if (data.status == CloudPresetSyncStatus.Conflict) {
                                R.string.cloud_update_conflict_body
                            } else {
                                R.string.cloud_update_available_body
                            }
                        Text(
                            text = stringResource(bodyRes),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(modifier = Modifier.height(UiDimens.Medium))
                        GlassCard(
                            colors = viperGlassDialogCardColors(),
                            insideMargin = PaddingValues(UiDimens.Large),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Compact)) {
                                Text(
                                    text = stringResource(R.string.cloud_update_revisions, fromRev, toRev),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                if (diff.changedCount == 0 && !diff.eqChanged) {
                                    Text(
                                        text = stringResource(R.string.cloud_update_no_tuning_diff),
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.cloud_update_diff_summary,
                                                diff.addedCount,
                                                diff.modifiedCount,
                                                diff.removedCount,
                                            ),
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                    if (diff.eqChanged) {
                                        Text(
                                            text = stringResource(R.string.cloud_update_eq_changed),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.primary,
                                        )
                                    }
                                    val changedEntries =
                                        remember(diff) {
                                            diff.entries.filter { it.kind != DiffKind.Unchanged }.take(6)
                                        }
                                    changedEntries.forEach { entry ->
                                        val prefix =
                                            when (entry.kind) {
                                                DiffKind.Added -> "+"
                                                DiffKind.Removed -> "−"
                                                DiffKind.Modified -> "~"
                                                DiffKind.Unchanged -> ""
                                            }
                                        val entryColor =
                                            when (entry.kind) {
                                                DiffKind.Added -> semanticColors.statusActiveGreen
                                                DiffKind.Removed -> semanticColors.logLevelError
                                                DiffKind.Modified -> semanticColors.mdAlertWarning
                                                DiffKind.Unchanged -> MiuixTheme.colorScheme.onSurface
                                            }
                                        Text(
                                            text = "$prefix ${stringResource(entry.titleRes)}",
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = entryColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(UiDimens.Standard))
            if (loadedData != null) {
                Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                    ) {
                        ViperGlassDialogButton(
                            text = stringResource(R.string.cloud_update_keep_local),
                            onClick = { onResolve(CloudConflictResolution.KeepLocal) },
                            modifier = Modifier.weight(1f),
                        )
                        ViperGlassDialogButton(
                            text = stringResource(R.string.cloud_update_save_separate),
                            onClick = { onResolve(CloudConflictResolution.SaveSeparate) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ViperGlassDialogButton(
                        text = stringResource(R.string.cloud_update_replace_local),
                        onClick = { onResolve(CloudConflictResolution.ReplaceLocal) },
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            } else {
                ViperGlassDialogButton(
                    text = stringResource(R.string.action_close),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
