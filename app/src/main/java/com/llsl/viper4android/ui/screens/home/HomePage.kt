package com.llsl.viper4android.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.main.MainViewModel
import com.llsl.viper4android.ui.screens.main.TuneCategory
import com.llsl.viper4android.ui.screens.main.activeCount
import com.llsl.viper4android.ui.screens.main.signalStages
import com.llsl.viper4android.ui.screens.main.totalCount
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Compress
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.icon.symbol.Surround
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

@Composable
fun HomePage(
    viewModel: MainViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenTuneCategory: (TuneCategory) -> Unit,
    onSaveCurrent: () -> Unit,
    onOpenPresets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val activeDeviceName by viewModel.activeDeviceName.collectAsStateWithLifecycle()
    val lastLoaded by viewModel.lastLoadedName.collectAsStateWithLifecycle()

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        verticalArrangement = Arrangement.spacedBy(UiDimens.Small),
        modifier = modifier,
    ) {
        item(key = "master_hero", contentType = "hero") {
            MasterHero(
                masterOn = state.masterEnable,
                driverStatus = driverStatus,
                deviceName = activeDeviceName,
                onToggle = { viewModel.setMasterEnabled(!state.masterEnable) },
            )
        }

        item(key = "signal_path", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.home_signal_path))
            DialogCard {
                signalStages.forEachIndexed { index, stage ->
                    NavRow(
                        label = stringResource(stage.labelRes),
                        subtitle =
                            stringResource(
                                R.string.home_stage_count,
                                stage.activeCount(state),
                                stage.totalCount(),
                            ),
                        leadingSymbol = stage.symbol(),
                        statusColor =
                            if (stage.activeCount(state) > 0) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                null
                            },
                        onClick = { onOpenTuneCategory(stage) },
                    )
                    if (index != signalStages.lastIndex) {
                        RowDivider()
                    }
                }
            }
        }

        item(key = "presets", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.menu_presets))
            DialogCard {
                InfoRow(
                    label = stringResource(R.string.home_last_loaded),
                    value = lastLoaded ?: stringResource(R.string.home_none_loaded),
                )
                RowDivider()
                NavRow(
                    label = stringResource(R.string.home_save_current),
                    subtitle = stringResource(R.string.home_save_current_desc),
                    leadingSymbol = MiuixIcons.Symbol.Add,
                    onClick = onSaveCurrent,
                )
                RowDivider()
                NavRow(
                    label = stringResource(R.string.home_open_presets),
                    subtitle = stringResource(R.string.home_open_presets_desc),
                    leadingSymbol = MiuixIcons.Symbol.Playlist,
                    onClick = onOpenPresets,
                )
            }
        }

        item(key = "quick_controls", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.home_quick_controls))
            DialogCard {
                ToggleRow(
                    label = stringResource(R.string.section_equalizer),
                    checked = state.eq.enable,
                    enabled = state.masterEnable,
                    onCheckedChange = viewModel::setEqEnabled,
                )
                RowDivider()
                ToggleRow(
                    label = stringResource(R.string.section_viper_bass),
                    checked = state.bass.enable,
                    enabled = state.masterEnable,
                    onCheckedChange = viewModel::setBassEnabled,
                )
                RowDivider()
                ToggleRow(
                    label = stringResource(R.string.section_viper_clarity),
                    checked = state.clarity.enable,
                    enabled = state.masterEnable,
                    onCheckedChange = viewModel::setClarityEnabled,
                )
                RowDivider()
                ToggleRow(
                    label = stringResource(R.string.section_spectrum_extension),
                    checked = state.spectrumExtension.enable,
                    enabled = state.masterEnable,
                    onCheckedChange = viewModel::setSpectrumExtensionEnabled,
                )
            }
        }
    }
}

@Composable
private fun MasterHero(
    masterOn: Boolean,
    driverStatus: DriverStatus,
    deviceName: String,
    onToggle: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val sinkFeedback = remember { SinkFeedback() }
    val stateDesc =
        stringResource(
            if (masterOn) R.string.status_active else R.string.status_inactive,
        )
    val stateColor by
        animateColorAsState(
            targetValue =
                if (masterOn) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            label = "masterStateColor",
        )
    val powerContainerColor by
        animateColorAsState(
            targetValue =
                if (masterOn) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.surfaceContainerHighest
                },
            label = "masterPowerContainer",
        )
    val powerContentColor by
        animateColorAsState(
            targetValue =
                if (masterOn) {
                    MiuixTheme.colorScheme.onPrimary
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            label = "masterPowerContent",
        )
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .pressable(
                    interactionSource = interactionSource,
                    indication = sinkFeedback,
                    delay = null,
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = masterOn,
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = Role.Switch,
                        onValueChange = {
                            haptic.performHapticFeedback(
                                if (masterOn) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                            )
                            onToggle()
                        },
                    ).semantics { stateDescription = stateDesc }
                    .padding(UiDimens.Standard),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.master_enable),
                    style = MiuixTheme.textStyles.title3,
                )
                Spacer(modifier = Modifier.height(UiDimens.XSmall))
                Text(
                    text = stateDesc,
                    style = MiuixTheme.textStyles.body2,
                    color = stateColor,
                )
                Spacer(modifier = Modifier.height(UiDimens.Tiny))
                Text(
                    text = driverSummaryText(driverStatus),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                if (deviceName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(UiDimens.Tiny))
                    Text(
                        text = deviceName,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(UiDimens.Standard))
            Box(
                modifier =
                    Modifier
                        .size(UiDimens.MinTouchTarget + UiDimens.Medium)
                        .clip(CircleShape)
                        .background(powerContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Power,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = powerContentColor,
                    modifier = Modifier.size(UiDimens.IconLarge + UiDimens.XSmall),
                )
            }
        }
    }
}

@Composable
private fun driverSummaryText(driverStatus: DriverStatus): String {
    if (!driverStatus.installed) {
        return stringResource(R.string.driver_not_found)
    }
    val rate =
        if (driverStatus.samplingRate > 0) {
            stringResource(R.string.home_sampling_rate, driverStatus.samplingRate)
        } else {
            null
        }
    val streaming =
        stringResource(
            if (driverStatus.streaming) R.string.driver_streaming else R.string.home_driver_idle,
        )
    return listOfNotNull(streaming, rate).joinToString(" · ")
}

private fun TuneCategory.symbol(): VariableSymbol =
    when (this) {
        TuneCategory.Dynamics -> MiuixIcons.Symbol.Compress
        TuneCategory.Tone -> MiuixIcons.Symbol.Tune
        TuneCategory.Space -> MiuixIcons.Symbol.Surround
        TuneCategory.Output -> MiuixIcons.Symbol.Speaker
        TuneCategory.All -> MiuixIcons.Symbol.Tune
    }
