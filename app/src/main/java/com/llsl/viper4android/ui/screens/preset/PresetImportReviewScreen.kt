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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.AbPreviewSlot
import com.llsl.viper4android.effect.AbPreviewState
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.blockedGroupKeysForAssets
import com.llsl.viper4android.effect.defaultSelectedGroupKeys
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
import com.llsl.viper4android.ui.screens.main.signalStages
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ImportReviewMaxWidth = 600.dp
private val ImportReviewWideMaxWidth = 840.dp

/**
 * Full-route review screen for single-file preset imports with selective effect-group apply
 * and in-memory A/B preview.
 */
@Composable
fun PresetImportReviewScreen(
    reviewState: PresetImportReviewState,
    currentState: EffectState,
    onSaveOnly: (PresetImportCandidate) -> Unit,
    onSaveAndApply: (PresetImportCandidate, Set<String>, Set<String>) -> Unit,
    onCancel: () -> Unit,
    abPreviewState: AbPreviewState = AbPreviewState(),
    onPreviewSlotChanged: (
        slot: AbPreviewSlot,
        target: EffectState,
        selectedKeys: Set<String>,
        blockedKeys: Set<String>,
        label: String,
    ) -> Unit = { _, _, _, _, _ -> },
    onPreviewSelectionChanged: (
        target: EffectState,
        selectedKeys: Set<String>,
        blockedKeys: Set<String>,
    ) -> Unit = { _, _, _ -> },
    onPreviewEndedReasonConsumed: () -> Unit = {},
    onNamespaceSelected: (PresetImportNamespace) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val candidate = reviewState.candidate
    val liveDiff =
        remember(currentState, candidate) {
            candidate?.let { diffEffectStates(base = currentState, target = it.parsedState) }
        }
    val blockedKeys =
        remember(candidate) {
            candidate?.let { blockedGroupKeysForAssets(it.inspection.requiredAssets) }.orEmpty()
        }
    val defaultSelection =
        remember(liveDiff, blockedKeys) {
            if (liveDiff != null) defaultSelectedGroupKeys(liveDiff, blockedKeys) else emptySet()
        }
    var selectedKeys by remember(candidate?.sourceFileName, candidate?.createdAt, candidate?.settingsJson) {
        mutableStateOf(defaultSelection)
    }
    val effectiveSelectedKeys = remember(selectedKeys, blockedKeys) { selectedKeys - blockedKeys }
    val missingAssetsCount =
        remember(candidate) {
            candidate?.inspection?.requiredAssets?.count { !it.installed } ?: 0
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val contentMaxWidth = if (isWideWindow) ImportReviewWideMaxWidth else ImportReviewMaxWidth

        ViperGlassScaffold(
            title = stringResource(R.string.preset_import_review_title),
            subtitle =
                candidate?.displayName
                    ?: reviewState.namespaceOptions?.headphone?.displayName
                    ?: reviewState.failure?.fileName.orEmpty(),
            isContentScrolled = listState.canScrollBackward,
            navigationIcon = { MiuixBackButton(onClick = onCancel) },
            bottomBar = {
                ImportReviewBottomBar(
                    reviewState = reviewState,
                    selectedCount = effectiveSelectedKeys.size,
                    abPreviewState = abPreviewState,
                    maxWidth = contentMaxWidth,
                    onSelectPreviewSlot = { slot ->
                        val activeCandidate = candidate ?: return@ImportReviewBottomBar
                        onPreviewSlotChanged(
                            slot,
                            activeCandidate.parsedState,
                            effectiveSelectedKeys,
                            blockedKeys,
                            activeCandidate.displayName,
                        )
                    },
                    onCancel = onCancel,
                    onSaveOnly = { candidate?.let(onSaveOnly) },
                    onSaveAndApply = {
                        candidate?.let { onSaveAndApply(it, effectiveSelectedKeys, blockedKeys) }
                    },
                )
            },
            overlay = {
                AbPreviewEndedSnackbarEffect(
                    endedReason = abPreviewState.endedReason,
                    onConsumed = onPreviewEndedReasonConsumed,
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

                    candidate == null && reviewState.namespaceOptions != null -> {
                        item(key = "import_namespace", contentType = "namespace_choice") {
                            ImportNamespaceChooser(
                                selectedNamespace = null,
                                enabled = !reviewState.saving,
                                onNamespaceSelected = onNamespaceSelected,
                                modifier =
                                    Modifier
                                        .widthIn(max = contentMaxWidth)
                                        .padding(bottom = UiDimens.Large),
                            )
                        }
                    }

                    candidate != null && liveDiff != null -> {
                        if (reviewState.namespaceOptions != null) {
                            item(key = "import_namespace", contentType = "namespace_choice") {
                                ImportNamespaceChooser(
                                    selectedNamespace = reviewState.selectedNamespace,
                                    enabled = !reviewState.saving,
                                    onNamespaceSelected = onNamespaceSelected,
                                    modifier =
                                        Modifier
                                            .widthIn(max = contentMaxWidth)
                                            .padding(bottom = UiDimens.Large),
                                )
                            }
                        }

                        item(key = "import_summary", contentType = "summary") {
                            ImportSummaryCard(
                                candidate = candidate,
                                changedCount = liveDiff.changedCount,
                                missingAssetsCount = missingAssetsCount,
                                modifier = Modifier.widthIn(max = contentMaxWidth).padding(bottom = UiDimens.Large),
                            )
                        }

                        if (candidate.unsupportedFields.isNotEmpty()) {
                            item(key = "import_unsupported", contentType = "info_note") {
                                PresetInfoNoteCard(
                                    message =
                                        stringResource(
                                            R.string.preset_import_review_unsupported_fields_message,
                                            candidate.unsupportedFields.joinToString(", "),
                                        ),
                                    modifier =
                                        Modifier
                                            .widthIn(max = contentMaxWidth)
                                            .padding(bottom = UiDimens.Large),
                                )
                            }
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
                            item(key = "import_selection_toolbar", contentType = "selection_toolbar") {
                                SelectiveEffectToolbarRow(
                                    selectedCount = effectiveSelectedKeys.size,
                                    canSelectChanged = defaultSelection.isNotEmpty() && effectiveSelectedKeys != defaultSelection,
                                    canClear = effectiveSelectedKeys.isNotEmpty(),
                                    onSelectChanged = {
                                        selectedKeys = defaultSelection
                                        onPreviewSelectionChanged(
                                            candidate.parsedState,
                                            defaultSelection - blockedKeys,
                                            blockedKeys,
                                        )
                                    },
                                    onClear = {
                                        selectedKeys = emptySet()
                                        onPreviewSelectionChanged(candidate.parsedState, emptySet(), blockedKeys)
                                    },
                                    modifier = Modifier.widthIn(max = contentMaxWidth),
                                )
                            }
                            signalStages.forEach { stage ->
                                val stageEntries = changedEntries.filter { it.category == stage }
                                if (stageEntries.isNotEmpty()) {
                                    item(key = "import_diff_${stage.name}", contentType = "diff_group") {
                                        SelectiveEffectStageCard(
                                            titleRes = stage.labelRes,
                                            entries = stageEntries,
                                            baseState = currentState,
                                            targetState = candidate.parsedState,
                                            selectedKeys = effectiveSelectedKeys,
                                            blockedKeys = blockedKeys,
                                            requiredAssets = candidate.inspection.requiredAssets,
                                            onToggleGroup = { key, checked ->
                                                val nextKeys =
                                                    if (checked) {
                                                        selectedKeys + key
                                                    } else {
                                                        selectedKeys - key
                                                    }
                                                selectedKeys = nextKeys
                                                onPreviewSelectionChanged(
                                                    candidate.parsedState,
                                                    nextKeys - blockedKeys,
                                                    blockedKeys,
                                                )
                                            },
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
            label = stringResource(R.string.preset_import_review_source_format),
            value = importSourceFormatLabel(candidate.sourceFormat),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_import_review_format),
            value = candidate.schemaLabel ?: stringResource(R.string.preset_import_review_unknown_format),
        )
        candidate.namespace?.let { namespace ->
            RowDivider()
            InfoRow(
                label = stringResource(R.string.preset_import_review_namespace_title),
                value = importNamespaceLabel(namespace),
            )
        }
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
private fun ImportNamespaceChooser(
    selectedNamespace: PresetImportNamespace?,
    enabled: Boolean,
    onNamespaceSelected: (PresetImportNamespace) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(R.string.preset_import_review_namespace_title))
        if (selectedNamespace == null) {
            PresetInfoNoteCard(
                message = stringResource(R.string.preset_import_review_namespace_hint),
                modifier = Modifier.fillMaxWidth().padding(bottom = UiDimens.Medium),
            )
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            RadioButtonPreference(
                title = stringResource(R.string.preset_import_namespace_headphone),
                selected = selectedNamespace == PresetImportNamespace.Headphone,
                enabled = enabled,
                onClick = { onNamespaceSelected(PresetImportNamespace.Headphone) },
            )
            RowDivider()
            RadioButtonPreference(
                title = stringResource(R.string.preset_import_namespace_speaker),
                selected = selectedNamespace == PresetImportNamespace.Speaker,
                enabled = enabled,
                onClick = { onNamespaceSelected(PresetImportNamespace.Speaker) },
            )
        }
    }
}

@Composable
private fun importSourceFormatLabel(sourceFormat: PresetImportSourceFormat): String =
    stringResource(
        when (sourceFormat) {
            PresetImportSourceFormat.GroupedJson -> R.string.preset_import_source_grouped_json
            PresetImportSourceFormat.V1Json -> R.string.preset_import_source_v1_json
            PresetImportSourceFormat.LegacyXml -> R.string.preset_import_source_legacy_xml
        },
    )

@Composable
private fun importNamespaceLabel(namespace: PresetImportNamespace): String =
    stringResource(
        when (namespace) {
            PresetImportNamespace.Headphone -> R.string.preset_import_namespace_headphone
            PresetImportNamespace.Speaker -> R.string.preset_import_namespace_speaker
        },
    )

@Composable
private fun ImportReviewBottomBar(
    reviewState: PresetImportReviewState,
    selectedCount: Int,
    abPreviewState: AbPreviewState,
    maxWidth: androidx.compose.ui.unit.Dp,
    onSelectPreviewSlot: (AbPreviewSlot) -> Unit,
    onCancel: () -> Unit,
    onSaveOnly: () -> Unit,
    onSaveAndApply: () -> Unit,
) {
    ViperGlassBottomBar {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxWidth)
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
            ) {
                if (reviewState.candidate != null) {
                    AbPreviewBar(
                        abPreviewState = abPreviewState,
                        canPreviewB = selectedCount > 0 && !reviewState.saving,
                        onSelectSlot = onSelectPreviewSlot,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (reviewState.candidate != null) {
                        val saveEnabled = !reviewState.saving
                        val applyEnabled = !reviewState.saving && selectedCount > 0
                        ReviewActionButton(
                            text = stringResource(android.R.string.cancel),
                            colors = ButtonDefaults.buttonColors(),
                            enabled = saveEnabled,
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                        )
                        ReviewActionButton(
                            text = stringResource(R.string.preset_import_review_save),
                            colors = ButtonDefaults.buttonColors(),
                            enabled = saveEnabled,
                            onClick = onSaveOnly,
                            modifier = Modifier.weight(1f),
                        )
                        ReviewActionButton(
                            text = stringResource(R.string.preset_import_review_save_apply),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            enabled = applyEnabled,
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
        PresetImportFailureReason.UNSUPPORTED_EXTENSION -> {
            stringResource(R.string.preset_import_review_error_unsupported)
        }

        PresetImportFailureReason.READ_FAILED -> {
            stringResource(R.string.preset_import_review_error_read)
        }

        PresetImportFailureReason.INVALID_JSON -> {
            stringResource(R.string.preset_import_review_error_invalid)
        }

        PresetImportFailureReason.INVALID_XML -> {
            stringResource(R.string.preset_import_review_error_invalid_xml)
        }

        PresetImportFailureReason.UNRECOGNIZED_PRESET -> {
            stringResource(R.string.preset_import_review_error_unrecognized)
        }

        PresetImportFailureReason.AMBIGUOUS_NAMESPACE -> {
            stringResource(R.string.preset_import_review_error_ambiguous)
        }

        PresetImportFailureReason.EMPTY_NAME -> {
            stringResource(R.string.preset_import_review_error_empty_name)
        }
    }
