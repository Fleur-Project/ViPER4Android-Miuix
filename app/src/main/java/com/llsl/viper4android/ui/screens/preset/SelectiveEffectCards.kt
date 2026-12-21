package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EXPLICIT_OPT_IN_GROUP_KEYS
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.preference.CheckboxLocation
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SelectiveEffectToolbarRow(
    selectedCount: Int,
    canSelectChanged: Boolean,
    canClear: Boolean,
    onSelectChanged: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = UiDimens.Large, bottom = UiDimens.Compact),
    ) {
        Text(
            text = stringResource(R.string.preset_selected_count, selectedCount),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            text = stringResource(R.string.preset_select_changed),
            onClick = onSelectChanged,
            enabled = canSelectChanged,
            colors = ButtonDefaults.textButtonColors(),
            modifier = Modifier.defaultMinSize(minHeight = UiDimens.MinTouchTarget),
        )
        TextButton(
            text = stringResource(R.string.preset_select_clear),
            onClick = onClear,
            enabled = canClear,
            colors = ButtonDefaults.textButtonColors(),
            modifier = Modifier.defaultMinSize(minHeight = UiDimens.MinTouchTarget),
        )
    }
}

@Composable
internal fun SelectiveEffectStageCard(
    titleRes: Int,
    entries: List<EffectDiffEntry>,
    baseState: EffectState,
    targetState: EffectState,
    selectedKeys: Set<String>,
    blockedKeys: Set<String>,
    requiredAssets: List<PresetRequiredAsset>,
    onToggleGroup: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    val offLabel = stringResource(R.string.preset_compare_off)
    val explicitHint = stringResource(R.string.preset_output_explicit_hint)
    val blockedAssetsByGroup =
        remember(requiredAssets) {
            buildMap {
                for (asset in requiredAssets) {
                    if (!asset.enabled || asset.installed) continue
                    val key =
                        when (asset.kind) {
                            PresetAssetKind.KERNEL -> Effects.convolver.effectKey
                            PresetAssetKind.DDC -> Effects.ddc.effectKey
                        }
                    put(key, asset)
                }
            }
        }

    Column(modifier = modifier.fillMaxWidth()) {
        DialogSectionLabel(label = stringResource(titleRes))
        DialogCard {
            entries.forEachIndexed { index, entry ->
                val isBlocked = entry.key in blockedKeys
                val blockedAsset = blockedAssetsByGroup[entry.key]
                val isChecked = !isBlocked && entry.key in selectedKeys
                val baseText =
                    if (entry.baseEnabled) {
                        formatPresetEffectSummary(entry.key, baseState)
                    } else {
                        offLabel
                    }
                val targetText =
                    if (entry.targetEnabled) {
                        formatPresetEffectSummary(entry.key, targetState)
                    } else {
                        offLabel
                    }
                val diffSummary =
                    if (entry.kind == DiffKind.Unchanged) {
                        targetText
                    } else {
                        "$baseText → $targetText"
                    }
                val summary =
                    if (entry.key in EXPLICIT_OPT_IN_GROUP_KEYS) {
                        "$diffSummary\n$explicitHint"
                    } else {
                        diffSummary
                    }
                val (badgeLabel, badgeContainer, badgeContent) =
                    when (entry.kind) {
                        DiffKind.Added -> {
                            Triple(
                                stringResource(R.string.preset_compare_added),
                                semanticColors.statusActiveGreen.copy(alpha = 0.14f),
                                semanticColors.statusActiveGreen,
                            )
                        }

                        DiffKind.Removed -> {
                            Triple(
                                stringResource(R.string.preset_compare_removed),
                                MiuixTheme.colorScheme.error.copy(alpha = 0.14f),
                                MiuixTheme.colorScheme.error,
                            )
                        }

                        DiffKind.Modified -> {
                            Triple(
                                stringResource(R.string.preset_compare_modified),
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                                MiuixTheme.colorScheme.primary,
                            )
                        }

                        DiffKind.Unchanged -> {
                            Triple(
                                stringResource(R.string.preset_compare_unchanged),
                                MiuixTheme.colorScheme.surfaceContainerHighest,
                                MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }

                CheckboxPreference(
                    title = stringResource(entry.titleRes),
                    summary = summary,
                    checked = isChecked,
                    enabled = !isBlocked,
                    checkboxLocation = CheckboxLocation.Start,
                    onCheckedChange = { checked ->
                        if (!isBlocked) {
                            onToggleGroup(entry.key, checked)
                        }
                    },
                    endActions = {
                        ViperCompactTag(
                            text = badgeLabel,
                            containerColor = badgeContainer,
                            contentColor = badgeContent,
                        )
                    },
                    bottomAction =
                        if (isBlocked && blockedAsset != null) {
                            {
                                val warningRes =
                                    when (blockedAsset.kind) {
                                        PresetAssetKind.KERNEL -> R.string.preset_blocked_missing_kernel
                                        PresetAssetKind.DDC -> R.string.preset_blocked_missing_ddc
                                    }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(top = UiDimens.Compact),
                                ) {
                                    Symbol(
                                        symbol = MiuixIcons.Symbol.Error1,
                                        contentDescription = null,
                                        weight = SymbolWeights.Medium,
                                        tint = MiuixTheme.colorScheme.error,
                                        modifier = Modifier.size(UiDimens.IconSmall),
                                    )
                                    Spacer(modifier = Modifier.width(UiDimens.Compact))
                                    Text(
                                        text = stringResource(warningRes, blockedAsset.name),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.error,
                                    )
                                }
                            }
                        } else {
                            null
                        },
                )
                if (index != entries.lastIndex) {
                    RowDivider()
                }
            }
        }
    }
}
