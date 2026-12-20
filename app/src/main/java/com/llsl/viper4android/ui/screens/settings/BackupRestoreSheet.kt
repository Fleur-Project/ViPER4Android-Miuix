package com.llsl.viper4android.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.llsl.viper4android.R
import com.llsl.viper4android.data.backup.BackupManifest
import com.llsl.viper4android.data.backup.BackupRestoreMode
import com.llsl.viper4android.data.backup.BackupRestoreSummary
import com.llsl.viper4android.data.backup.BackupSelection
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupRestoreSheet(
    show: Boolean,
    appVersion: String,
    onCreateBackup: (Uri, BackupSelection, String, (Float) -> Unit, (BackupManifest?) -> Unit) -> Unit,
    onInspectBackup: (Uri, (BackupManifest?) -> Unit) -> Unit,
    onRestoreBackup: (BackupSelection, BackupRestoreMode, (Float) -> Unit, (BackupRestoreSummary?) -> Unit) -> Unit,
    onClearPendingBackup: () -> Unit,
    onNotify: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    var backupSelection by remember { mutableStateOf(BackupSelection()) }
    var restoreSelection by remember { mutableStateOf(BackupSelection()) }
    var restoreMode by remember { mutableStateOf(BackupRestoreMode.Merge) }
    var inspectedManifest by remember { mutableStateOf<BackupManifest?>(null) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(show) {
        if (show) {
            busy = false
            progress = 0f
            inspectedManifest = null
            backupSelection = BackupSelection()
            restoreSelection = BackupSelection()
            restoreMode = BackupRestoreMode.Merge
        } else {
            onClearPendingBackup()
        }
    }

    val backupSuccessStr = stringResource(R.string.backup_export_success)
    val backupFailedStr = stringResource(R.string.backup_export_failed)
    val restoreInvalidStr = stringResource(R.string.backup_restore_invalid)
    val restoreSuccessFmt = stringResource(R.string.backup_restore_success)
    val restoreFailedStr = stringResource(R.string.backup_restore_failed)

    val createLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            busy = true
            progress = 0f
            onCreateBackup(uri, backupSelection, appVersion, { p -> progress = p }) { manifest ->
                busy = false
                if (manifest != null) {
                    onNotify(backupSuccessStr)
                    onDismissRequest()
                } else {
                    onNotify(backupFailedStr)
                }
            }
        }

    val openLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            busy = true
            progress = 0f
            onInspectBackup(uri) { manifest ->
                busy = false
                if (manifest == null) {
                    inspectedManifest = null
                    onNotify(restoreInvalidStr)
                } else {
                    inspectedManifest = manifest
                    restoreSelection =
                        BackupSelection(
                            presets = manifest.presetCount > 0,
                            eqPresets = manifest.eqPresetCount > 0,
                            dsPresets = manifest.dsPresetCount > 0,
                            deviceProfiles = manifest.deviceProfileCount > 0,
                            preferences = manifest.hasPreferences,
                            assets = manifest.ddcFileCount + manifest.kernelFileCount > 0,
                        )
                }
            }
        }

    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassBottomSheet(
        onDismissRequest = { if (!busy) onDismissRequest() },
        show = show,
        backdrop = LocalViperBackdrop.current,
        progressiveBlur = true,
        title = stringResource(R.string.backup_sheet_title),
        startAction = {
            GlassIconButton(
                onClick = { if (!busy) onDismissRequest() },
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = stringResource(R.string.action_close),
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                )
            }
        },
        onDismissFinished = onDismissFinished,
    ) { sheetPadding ->
        ScrollableDialogBody(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = windowHeightDp * 0.78f)
                    .padding(
                        top = sheetPadding.calculateTopPadding(),
                        bottom = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard,
                    ),
        ) {
            if (busy) {
                GlassCard {
                    Column(modifier = Modifier.padding(UiDimens.Standard)) {
                        Text(
                            text = stringResource(R.string.backup_in_progress),
                            style = MiuixTheme.textStyles.body2,
                        )
                        Spacer(modifier = Modifier.height(UiDimens.Medium))
                        LinearProgressIndicator(progress = { progress })
                    }
                }
                Spacer(modifier = Modifier.height(UiDimens.Large))
            }

            val manifest = inspectedManifest
            if (manifest == null) {
                DialogSectionLabel(label = stringResource(R.string.backup_create_section))
                GlassCard {
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_presets),
                        checked = backupSelection.presets,
                        enabled = !busy,
                        onToggle = { backupSelection = backupSelection.copy(presets = !backupSelection.presets) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_eq_presets),
                        checked = backupSelection.eqPresets,
                        enabled = !busy,
                        onToggle = { backupSelection = backupSelection.copy(eqPresets = !backupSelection.eqPresets) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_ds_presets),
                        checked = backupSelection.dsPresets,
                        enabled = !busy,
                        onToggle = { backupSelection = backupSelection.copy(dsPresets = !backupSelection.dsPresets) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_devices),
                        checked = backupSelection.deviceProfiles,
                        enabled = !busy,
                        onToggle = {
                            backupSelection = backupSelection.copy(deviceProfiles = !backupSelection.deviceProfiles)
                        },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_preferences),
                        checked = backupSelection.preferences,
                        enabled = !busy,
                        onToggle = { backupSelection = backupSelection.copy(preferences = !backupSelection.preferences) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_assets),
                        checked = backupSelection.assets,
                        enabled = !busy,
                        onToggle = { backupSelection = backupSelection.copy(assets = !backupSelection.assets) },
                    )
                }

                Spacer(modifier = Modifier.height(UiDimens.Large))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                ) {
                    Button(
                        onClick = { openLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_action_restore),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    Button(
                        onClick = {
                            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            createLauncher.launch("viper4android-backup-$dateStamp.zip")
                        },
                        enabled = !busy && backupSelection.hasAnySelected,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_action_create),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            } else {
                DialogSectionLabel(label = stringResource(R.string.backup_restore_section))
                GlassCard {
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_presets_count, manifest.presetCount),
                        checked = restoreSelection.presets,
                        enabled = !busy && manifest.presetCount > 0,
                        onToggle = { restoreSelection = restoreSelection.copy(presets = !restoreSelection.presets) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_eq_presets_count, manifest.eqPresetCount),
                        checked = restoreSelection.eqPresets,
                        enabled = !busy && manifest.eqPresetCount > 0,
                        onToggle = { restoreSelection = restoreSelection.copy(eqPresets = !restoreSelection.eqPresets) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_ds_presets_count, manifest.dsPresetCount),
                        checked = restoreSelection.dsPresets,
                        enabled = !busy && manifest.dsPresetCount > 0,
                        onToggle = { restoreSelection = restoreSelection.copy(dsPresets = !restoreSelection.dsPresets) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_devices_count, manifest.deviceProfileCount),
                        checked = restoreSelection.deviceProfiles,
                        enabled = !busy && manifest.deviceProfileCount > 0,
                        onToggle = {
                            restoreSelection = restoreSelection.copy(deviceProfiles = !restoreSelection.deviceProfiles)
                        },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label = stringResource(R.string.backup_item_preferences),
                        checked = restoreSelection.preferences,
                        enabled = !busy && manifest.hasPreferences,
                        onToggle = { restoreSelection = restoreSelection.copy(preferences = !restoreSelection.preferences) },
                    )
                    RowDivider()
                    BackupCheckboxRow(
                        label =
                            stringResource(
                                R.string.backup_item_assets_count,
                                manifest.ddcFileCount + manifest.kernelFileCount,
                            ),
                        checked = restoreSelection.assets,
                        enabled = !busy && (manifest.ddcFileCount + manifest.kernelFileCount > 0),
                        onToggle = { restoreSelection = restoreSelection.copy(assets = !restoreSelection.assets) },
                    )
                }

                Spacer(modifier = Modifier.height(UiDimens.Medium))
                DialogSectionLabel(label = stringResource(R.string.backup_restore_mode_label))
                GlassCard {
                    BackupRadioRow(
                        label = stringResource(R.string.backup_mode_merge),
                        selected = restoreMode == BackupRestoreMode.Merge,
                        enabled = !busy,
                        onSelect = { restoreMode = BackupRestoreMode.Merge },
                    )
                    RowDivider()
                    BackupRadioRow(
                        label = stringResource(R.string.backup_mode_replace),
                        selected = restoreMode == BackupRestoreMode.Replace,
                        enabled = !busy,
                        onSelect = { restoreMode = BackupRestoreMode.Replace },
                    )
                }

                Spacer(modifier = Modifier.height(UiDimens.Large))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                ) {
                    Button(
                        onClick = {
                            inspectedManifest = null
                            onClearPendingBackup()
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(android.R.string.cancel),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    Button(
                        onClick = {
                            busy = true
                            progress = 0f
                            onRestoreBackup(restoreSelection, restoreMode, { p -> progress = p }) { summary ->
                                busy = false
                                if (summary != null) {
                                    val totalItems =
                                        summary.presetsRestored +
                                            summary.eqPresetsRestored +
                                            summary.dsPresetsRestored +
                                            summary.deviceProfilesRestored +
                                            summary.assetsRestored
                                    onNotify(restoreSuccessFmt.format(totalItems))
                                    onDismissRequest()
                                } else {
                                    onNotify(restoreFailedStr)
                                }
                            }
                        },
                        enabled = !busy && restoreSelection.hasAnySelected,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_action_restore),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupCheckboxRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Checkbox, onClick = onToggle)
                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
    ) {
        Checkbox(
            state = ToggleableState(checked),
            onClick = null,
            enabled = enabled,
        )
        Spacer(modifier = Modifier.width(UiDimens.Medium))
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color =
                if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.disabledOnSurface
                },
        )
    }
}

@Composable
private fun BackupRadioRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.RadioButton, onClick = onSelect)
                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
        )
        Spacer(modifier = Modifier.width(UiDimens.Medium))
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color =
                if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.disabledOnSurface
                },
        )
    }
}
