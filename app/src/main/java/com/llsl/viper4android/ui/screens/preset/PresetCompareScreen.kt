package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.AbPreviewSlot
import com.llsl.viper4android.effect.AbPreviewState
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.blockedGroupKeysForAssets
import com.llsl.viper4android.effect.defaultSelectedGroupKeys
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.EqCurveGraph
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperFilterChip
import com.llsl.viper4android.ui.components.ViperFilterRow
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.screens.main.signalStages
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PresetCompareScreen(
    preset: Preset?,
    currentState: EffectState,
    onBack: () -> Unit,
    installedVdcFiles: List<String> = emptyList(),
    installedKernelFiles: List<String> = emptyList(),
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
    onApplySelected: (target: EffectState, selectedKeys: Set<String>, blockedKeys: Set<String>) -> Unit = { _, _, _ -> },
) {
    val listState = rememberLazyListState()
    var changedOnly by rememberSaveable { mutableStateOf(true) }

    val targetInspection =
        remember(
            preset?.id,
            preset?.updatedAt,
            preset?.settingsJson,
            installedVdcFiles,
            installedKernelFiles,
        ) {
            preset?.let {
                inspectSettingsJson(
                    settingsJson = it.settingsJson,
                    installedVdcFiles = installedVdcFiles,
                    installedKernelFiles = installedKernelFiles,
                )
            }
        }
    val diff =
        remember(currentState, targetInspection) {
            if (targetInspection != null && !targetInspection.parseFailed) {
                diffEffectStates(base = currentState, target = targetInspection.state)
            } else {
                null
            }
        }
    val blockedKeys =
        remember(targetInspection) {
            if (targetInspection != null && !targetInspection.parseFailed) {
                blockedGroupKeysForAssets(targetInspection.requiredAssets)
            } else {
                emptySet()
            }
        }
    val defaultSelection =
        remember(diff, blockedKeys) {
            if (diff != null) defaultSelectedGroupKeys(diff, blockedKeys) else emptySet()
        }
    var selectedKeys by remember(preset?.id, preset?.settingsJson) {
        mutableStateOf(defaultSelection)
    }
    val effectiveSelectedKeys = remember(selectedKeys, blockedKeys) { selectedKeys - blockedKeys }
    val hasValidTarget = preset != null && targetInspection != null && !targetInspection.parseFailed && diff != null
    val subtitleText =
        if (preset != null) {
            "${stringResource(R.string.preset_compare_current)} → ${preset.name}"
        } else {
            ""
        }

    val filterLabels =
        listOf(
            stringResource(R.string.preset_compare_filter_changed),
            stringResource(R.string.preset_compare_filter_all),
        )

    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val showSegmentedHeader = blurEnabled && shaderSupported

    ViperGlassScaffold(
        title = stringResource(R.string.preset_compare_title),
        subtitle = subtitleText,
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        topBarBottomContent = { contentBackdrop ->
            if (showSegmentedHeader && contentBackdrop != null) {
                GlassSegmentedTabRow(
                    tabs = filterLabels,
                    selectedIndex = if (changedOnly) 0 else 1,
                    onSelect = { index -> changedOnly = index == 0 },
                    backdrop = contentBackdrop,
                    surfaceAlpha = if (listState.canScrollBackward) 1f else 0f,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = UiDimens.Large)
                            .padding(top = UiDimens.Compact, bottom = UiDimens.Large),
                )
            }
        },
        bottomBar = {
            CompareBottomBar(
                hasValidTarget = hasValidTarget,
                selectedCount = effectiveSelectedKeys.size,
                abPreviewState = abPreviewState,
                onSelectPreviewSlot = { slot ->
                    val target = targetInspection?.state ?: return@CompareBottomBar
                    val label = preset?.name.orEmpty()
                    onPreviewSlotChanged(slot, target, effectiveSelectedKeys, blockedKeys, label)
                },
                onCancel = onBack,
                onApplySelected = {
                    val target = targetInspection?.state ?: return@CompareBottomBar
                    onApplySelected(target, effectiveSelectedKeys, blockedKeys)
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
            modifier = scrollModifier,
        ) {
            when {
                preset == null -> {
                    centeredEmptyItem(R.string.preset_empty)
                }

                targetInspection == null || targetInspection.parseFailed || diff == null -> {
                    item(key = "compare_parse_failed", contentType = "info_note") {
                        PresetInfoNoteCard(
                            message = stringResource(R.string.preset_detail_parse_failed),
                            isError = true,
                        )
                    }
                }

                else -> {
                    if (!showSegmentedHeader) {
                        item(key = "compare_filter", contentType = "filter") {
                            ViperFilterRow(
                                modifier = Modifier.padding(bottom = UiDimens.Medium),
                            ) {
                                ViperFilterChip(
                                    label = filterLabels[0],
                                    isSelected = changedOnly,
                                    onClick = { changedOnly = true },
                                )
                                ViperFilterChip(
                                    label = filterLabels[1],
                                    isSelected = !changedOnly,
                                    onClick = { changedOnly = false },
                                )
                            }
                        }
                    }

                    item(key = "compare_summary", contentType = "summary") {
                        DialogSectionLabel(label = stringResource(R.string.preset_compare_summary))
                        DialogCard {
                            InfoRow(
                                label =
                                    if (diff.changedCount == 0) {
                                        stringResource(R.string.preset_compare_no_changes)
                                    } else {
                                        stringResource(
                                            R.string.preset_compare_counts,
                                            diff.addedCount,
                                            diff.removedCount,
                                            diff.modifiedCount,
                                        )
                                    },
                                value = if (diff.changedCount == 0) "0" else diff.changedCount.toString(),
                            )
                        }
                    }

                    if (diff.eqChanged || !changedOnly) {
                        val targetState = targetInspection.state
                        item(key = "compare_eq", contentType = "eq_delta") {
                            EqCompareCard(
                                baseBandCount = currentState.eq.bandCount,
                                targetBandCount = targetState.eq.bandCount,
                                baseBands = diff.baseEqBands,
                                targetBands = diff.targetEqBands,
                            )
                        }
                    }

                    val targetState = targetInspection.state
                    val visibleGroups =
                        signalStages.mapNotNull { stage ->
                            val entries =
                                diff.entries.filter { entry ->
                                    entry.category == stage && (!changedOnly || entry.kind != DiffKind.Unchanged)
                                }
                            if (entries.isEmpty()) null else stage to entries
                        }

                    if (visibleGroups.isEmpty() && changedOnly) {
                        item(key = "compare_empty", contentType = "info_note") {
                            Spacer(modifier = Modifier.height(UiDimens.Large))
                            PresetInfoNoteCard(
                                message = stringResource(R.string.preset_compare_no_changes),
                            )
                        }
                    } else {
                        item(key = "compare_selection_toolbar", contentType = "selection_toolbar") {
                            SelectiveEffectToolbarRow(
                                selectedCount = effectiveSelectedKeys.size,
                                canSelectChanged = defaultSelection.isNotEmpty() && effectiveSelectedKeys != defaultSelection,
                                canClear = effectiveSelectedKeys.isNotEmpty(),
                                onSelectChanged = {
                                    selectedKeys = defaultSelection
                                    onPreviewSelectionChanged(targetState, defaultSelection - blockedKeys, blockedKeys)
                                },
                                onClear = {
                                    selectedKeys = emptySet()
                                    onPreviewSelectionChanged(targetState, emptySet(), blockedKeys)
                                },
                            )
                        }
                        visibleGroups.forEach { (stage, entries) ->
                            item(key = "compare_stage_${stage.name}", contentType = "stage_card") {
                                SelectiveEffectStageCard(
                                    titleRes = stage.labelRes,
                                    entries = entries,
                                    baseState = currentState,
                                    targetState = targetState,
                                    selectedKeys = effectiveSelectedKeys,
                                    blockedKeys = blockedKeys,
                                    requiredAssets = targetInspection.requiredAssets,
                                    onToggleGroup = { key, checked ->
                                        val nextKeys =
                                            if (checked) {
                                                selectedKeys + key
                                            } else {
                                                selectedKeys - key
                                            }
                                        selectedKeys = nextKeys
                                        onPreviewSelectionChanged(targetState, nextKeys - blockedKeys, blockedKeys)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqCompareCard(
    baseBandCount: Int,
    targetBandCount: Int,
    baseBands: List<Float>,
    targetBands: List<Float>,
) {
    val primaryColor = MiuixTheme.colorScheme.primary
    val secondaryColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f)
    val graphBandCount = targetBandCount.coerceAtLeast(2)

    Column(modifier = Modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(R.string.preset_compare_eq_delta))
        DialogCard {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(UiDimens.Standard),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = UiDimens.Medium),
                ) {
                    EqLegendItem(
                        label = stringResource(R.string.preset_compare_eq_legend_current),
                        color = secondaryColor,
                        dashed = true,
                    )
                    EqLegendItem(
                        label = stringResource(R.string.preset_compare_eq_legend_target),
                        color = primaryColor,
                        dashed = false,
                    )
                }
                EqCurveGraph(
                    bandsProvider = { targetBands },
                    secondaryBandsProvider = { baseBands },
                    onClick = {},
                    clickable = false,
                    bandCount = graphBandCount,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(UiDimens.EqGraphHeight),
                )
                if (baseBandCount != targetBandCount) {
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    Text(
                        text =
                            stringResource(
                                R.string.preset_compare_eq_band_mismatch,
                                baseBandCount,
                                targetBandCount,
                            ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EqLegendItem(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    dashed: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(
            modifier =
                Modifier
                    .width(20.dp)
                    .height(UiDimens.Tiny),
        ) {
            val y = size.height / 2f
            drawLine(
                color = color,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = size.height,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) else null,
            )
        }
        Spacer(modifier = Modifier.width(UiDimens.Compact))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun CompareBottomBar(
    hasValidTarget: Boolean,
    selectedCount: Int,
    abPreviewState: AbPreviewState,
    onSelectPreviewSlot: (AbPreviewSlot) -> Unit,
    onCancel: () -> Unit,
    onApplySelected: () -> Unit,
) {
    ViperGlassBottomBar {
        Column(
            verticalArrangement = Arrangement.spacedBy(UiDimens.Medium),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
        ) {
            if (hasValidTarget) {
                AbPreviewBar(
                    abPreviewState = abPreviewState,
                    canPreviewB = selectedCount > 0,
                    onSelectSlot = onSelectPreviewSlot,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (hasValidTarget) {
                    val applyEnabled = selectedCount > 0
                    val cancelColors = ButtonDefaults.buttonColors()
                    val applyColors = ButtonDefaults.buttonColorsPrimary()
                    Button(
                        onClick = onCancel,
                        colors = cancelColors,
                        modifier =
                            Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = UiDimens.MinTouchTarget),
                    ) {
                        Text(
                            text = stringResource(android.R.string.cancel),
                            color = cancelColors.contentColor,
                            style = MiuixTheme.textStyles.button,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onApplySelected,
                        enabled = applyEnabled,
                        colors = applyColors,
                        modifier =
                            Modifier
                                .weight(1.4f)
                                .defaultMinSize(minHeight = UiDimens.MinTouchTarget),
                    ) {
                        Text(
                            text =
                                if (applyEnabled) {
                                    "${stringResource(R.string.preset_apply_selected)} ($selectedCount)"
                                } else {
                                    stringResource(R.string.preset_apply_selected)
                                },
                            color = if (applyEnabled) applyColors.contentColor else applyColors.disabledContentColor,
                            style = MiuixTheme.textStyles.button,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    val closeColors = ButtonDefaults.buttonColors()
                    Button(
                        onClick = onCancel,
                        colors = closeColors,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = UiDimens.MinTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            color = closeColors.contentColor,
                            style = MiuixTheme.textStyles.button,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
