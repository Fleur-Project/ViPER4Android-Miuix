package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.screens.main.signalStages
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ImportReviewMaxWidth = 600.dp
private val ImportReviewWideMaxWidth = 840.dp

/**
 * Full-route review screen for single-file preset imports.
 * Structured with live diff computation against [currentState] so ROADMAP items 02 (effect-group
 * selection) and 03 (in-memory A/B preview) can plug in without replacing the host route.
 */
@Composable
fun PresetImportReviewScreen(
    reviewState: PresetImportReviewState,
    currentState: EffectState,
    onSaveOnly: (PresetImportCandidate) -> Unit,
    onSaveAndApply: (PresetImportCandidate) -> Unit,
    onCancel: () -> Unit,
) {
    val listState = rememberLazyListState()
    val candidate = reviewState.candidate
    val liveDiff =
        remember(currentState, candidate) {
            candidate?.let { diffEffectStates(base = currentState, target = it.parsedState) }
        }
    val missingAssetsCount =
        remember(candidate) {
            candidate?.inspection?.requiredAssets?.count { !it.installed } ?: 0
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val contentMaxWidth = if (isWideWindow) ImportReviewWideMaxWidth else ImportReviewMaxWidth

        ViperGlassScaffold(
            title = stringResource(R.string.preset_import_review_title),
            subtitle = candidate?.displayName ?: reviewState.failure?.fileName.orEmpty(),
            isContentScrolled = listState.canScrollBackward,
            navigationIcon = { MiuixBackButton(onClick = onCancel) },
            bottomBar = {
                ImportReviewBottomBar(
                    reviewState = reviewState,
                    maxWidth = contentMaxWidth,
                    onCancel = onCancel,
                    onSaveOnly = { candidate?.let(onSaveOnly) },
                    onSaveAndApply = { candidate?.let(onSaveAndApply) },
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
                    reviewState.loading -> {
                        centeredLoadingItem(R.string.preset_import_review_loading)
                    }

                    reviewState.failure != null -> {
                        item(key = "import_failure", contentType = "error") {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = contentMaxWidth)) {
                                PresetInfoNoteCard(
                                    message = formatImportFailureMessage(reviewState.failure),
                                    isError = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    candidate != null && liveDiff != null -> {
                        item(key = "import_summary", contentType = "summary") {
                            ImportSummaryCard(
                                candidate = candidate,
                                changedCount = liveDiff.changedCount,
                                missingAssetsCount = missingAssetsCount,
                                modifier = Modifier.widthIn(max = contentMaxWidth).padding(bottom = UiDimens.Large),
                            )
                        }

                        if (candidate.inspection.requiredAssets.isNotEmpty()) {
                            item(key = "import_assets", contentType = "assets") {
                                PresetRequiredAssetsCard(
                                    assets = candidate.inspection.requiredAssets,
                                    modifier = Modifier.widthIn(max = contentMaxWidth).padding(bottom = UiDimens.Large),
                                )
                            }
                        }

                        item(key = "import_eq", contentType = "eq") {
                            PresetEqPreviewCard(
                                inspection = candidate.inspection,
                                modifier = Modifier.widthIn(max = contentMaxWidth).padding(bottom = UiDimens.Large),
                            )
                        }

                        item(key = "import_diff_header", contentType = "section_header") {
                            DialogSectionLabel(
                                label = stringResource(R.string.preset_import_review_changed_effects),
                                modifier = Modifier.fillMaxWidth().widthIn(max = contentMaxWidth),
                            )
                        }

                        val changedEntries = liveDiff.entries.filter { it.kind != DiffKind.Unchanged }
                        if (changedEntries.isEmpty()) {
                            item(key = "import_no_changes", contentType = "info_note") {
                                PresetInfoNoteCard(
                                    message = stringResource(R.string.preset_import_review_no_changes),
                                    modifier = Modifier.widthIn(max = contentMaxWidth),
                                )
                            }
                        } else {
                            signalStages.forEach { stage ->
                                val stageEntries = changedEntries.filter { it.category == stage }
                                if (stageEntries.isNotEmpty()) {
                                    item(key = "import_diff_${stage.name}", contentType = "diff_group") {
                                        ImportDiffGroupCard(
                                            titleRes = stage.labelRes,
                                            entries = stageEntries,
                                            modifier =
                                                Modifier
                                                    .widthIn(max = contentMaxWidth)
                                                    .padding(bottom = UiDimens.Large),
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
private fun ImportSummaryCard(
    candidate: PresetImportCandidate,
    changedCount: Int,
    missingAssetsCount: Int,
    modifier: Modifier = Modifier,
) {
    DialogCard(modifier = modifier.fillMaxWidth()) {
        InfoRow(
            label = stringResource(R.string.preset_import_review_file),
            value = candidate.sourceFileName,
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_import_review_format),
            value = candidate.schemaLabel ?: stringResource(R.string.preset_import_review_unknown_format),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_import_review_active_effects),
            value = candidate.inspection.activeEffectCount.toString(),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_import_review_changed_effects),
            value = changedCount.toString(),
        )
        if (missingAssetsCount > 0) {
            RowDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(UiDimens.Standard),
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Error1,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.error,
                    modifier = Modifier.size(UiDimens.IconMedium),
                )
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                Text(
                    text = stringResource(R.string.preset_import_review_missing_assets, missingAssetsCount),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ImportDiffGroupCard(
    titleRes: Int,
    entries: List<EffectDiffEntry>,
    modifier: Modifier = Modifier,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    Column(modifier = modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(titleRes))
        DialogCard {
            entries.forEachIndexed { index, entry ->
                val (badgeRes, badgeColor) =
                    when (entry.kind) {
                        DiffKind.Added -> R.string.preset_import_review_diff_added to semanticColors.statusActiveGreen
                        DiffKind.Removed -> R.string.preset_import_review_diff_removed to MiuixTheme.colorScheme.error
                        DiffKind.Modified -> R.string.preset_import_review_diff_modified to MiuixTheme.colorScheme.primary
                        DiffKind.Unchanged -> R.string.preset_import_review_diff_modified to MiuixTheme.colorScheme.onSurfaceVariantSummary
                    }
                BasicComponent(
                    title = stringResource(entry.titleRes),
                    endActions = {
                        ViperCompactTag(
                            text = stringResource(badgeRes),
                            containerColor = badgeColor.copy(alpha = 0.14f),
                            contentColor = badgeColor,
                        )
                    },
                )
                if (index != entries.lastIndex) {
                    RowDivider()
                }
            }
        }
    }
}

@Composable
private fun ImportReviewBottomBar(
    reviewState: PresetImportReviewState,
    maxWidth: androidx.compose.ui.unit.Dp,
    onCancel: () -> Unit,
    onSaveOnly: () -> Unit,
    onSaveAndApply: () -> Unit,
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
                if (reviewState.candidate != null) {
                    val enabled = !reviewState.saving
                    ReviewActionButton(
                        text = stringResource(android.R.string.cancel),
                        colors = ButtonDefaults.buttonColors(),
                        enabled = enabled,
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    )
                    ReviewActionButton(
                        text = stringResource(R.string.preset_import_review_save),
                        colors = ButtonDefaults.buttonColors(),
                        enabled = enabled,
                        onClick = onSaveOnly,
                        modifier = Modifier.weight(1f),
                    )
                    ReviewActionButton(
                        text = stringResource(R.string.preset_import_review_save_apply),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        enabled = enabled,
                        onClick = onSaveAndApply,
                        modifier = Modifier.weight(1.2f),
                    )
                } else {
                    ReviewActionButton(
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
private fun ReviewActionButton(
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
internal fun formatImportFailureMessage(failure: PresetImportFailure): String =
    when (failure.reason) {
        PresetImportFailureReason.UNSUPPORTED_EXTENSION -> stringResource(R.string.preset_import_review_error_unsupported)
        PresetImportFailureReason.READ_FAILED -> stringResource(R.string.preset_import_review_error_read)
        PresetImportFailureReason.INVALID_JSON -> stringResource(R.string.preset_import_review_error_invalid)
        PresetImportFailureReason.EMPTY_NAME -> stringResource(R.string.preset_import_review_error_empty_name)
    }
