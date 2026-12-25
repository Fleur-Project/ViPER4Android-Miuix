package com.llsl.viper4android.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.backup.BackupManifest
import com.llsl.viper4android.data.backup.BackupPresetAction
import com.llsl.viper4android.data.backup.BackupPresetPreviewItem
import com.llsl.viper4android.data.backup.BackupRestoreConflictPolicy
import com.llsl.viper4android.data.backup.BackupRestoreMode
import com.llsl.viper4android.data.backup.BackupRestorePlanner
import com.llsl.viper4android.data.backup.BackupRestorePreview
import com.llsl.viper4android.data.backup.BackupRestoreSummary
import com.llsl.viper4android.data.backup.BackupSelection
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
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
    onInspectBackup: (Uri, (BackupRestorePreview?) -> Unit) -> Unit,
    onRestoreBackup: (
        BackupSelection,
        BackupRestoreMode,
        BackupRestoreConflictPolicy,
        (Float) -> Unit,
        (BackupRestoreSummary?) -> Unit,
    ) -> Unit,
    onClearPendingBackup: () -> Unit,
    onNotify: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    var backupSelection by remember { mutableStateOf(BackupSelection()) }
    var restoreSelection by remember { mutableStateOf(BackupSelection()) }
    var restoreMode by remember { mutableStateOf(BackupRestoreMode.Merge) }
    var conflictPolicy by remember { mutableStateOf(BackupRestoreConflictPolicy.KeepLocal) }
    var inspectedPreview by remember { mutableStateOf<BackupRestorePreview?>(null) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(show) {
        if (show) {
            busy = false
            progress = 0f
            inspectedPreview = null
            backupSelection = BackupSelection()
            restoreSelection = BackupSelection()
            restoreMode = BackupRestoreMode.Merge
            conflictPolicy = BackupRestoreConflictPolicy.KeepLocal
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
            onInspectBackup(uri) { preview ->
                busy = false
                if (preview == null) {
                    inspectedPreview = null
                    onNotify(restoreInvalidStr)
                } else {
                    val manifest = preview.manifest
                    inspectedPreview = preview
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

            val preview = inspectedPreview
            val manifest = preview?.manifest
            if (manifest == null) {
                DialogSectionLabel(label = stringResource(R.string.backup_create_section))
                GlassCard {
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_presets),
                        checked = backupSelection.presets,
                        enabled = !busy,
                        onCheckedChange = { backupSelection = backupSelection.copy(presets = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_eq_presets),
                        checked = backupSelection.eqPresets,
                        enabled = !busy,
                        onCheckedChange = { backupSelection = backupSelection.copy(eqPresets = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_ds_presets),
                        checked = backupSelection.dsPresets,
                        enabled = !busy,
                        onCheckedChange = { backupSelection = backupSelection.copy(dsPresets = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_devices),
                        checked = backupSelection.deviceProfiles,
                        enabled = !busy,
                        onCheckedChange = { backupSelection = backupSelection.copy(deviceProfiles = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_preferences),
                        checked = backupSelection.preferences,
                        enabled = !busy,
                        onCheckedChange = { backupSelection = backupSelection.copy(preferences = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_assets),
                        checked = backupSelection.assets,
                        enabled = !busy,
                        onCheckedChange = { backupSelection = backupSelection.copy(assets = it) },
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
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_presets_count, manifest.presetCount),
                        summary =
                            if (manifest.favoriteOrderCount > 0) {
                                stringResource(R.string.backup_item_presets_with_orders, manifest.favoriteOrderCount)
                            } else {
                                null
                            },
                        checked = restoreSelection.presets,
                        enabled = !busy && manifest.presetCount > 0,
                        onCheckedChange = { restoreSelection = restoreSelection.copy(presets = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_eq_presets_count, manifest.eqPresetCount),
                        checked = restoreSelection.eqPresets,
                        enabled = !busy && manifest.eqPresetCount > 0,
                        onCheckedChange = { restoreSelection = restoreSelection.copy(eqPresets = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_ds_presets_count, manifest.dsPresetCount),
                        checked = restoreSelection.dsPresets,
                        enabled = !busy && manifest.dsPresetCount > 0,
                        onCheckedChange = { restoreSelection = restoreSelection.copy(dsPresets = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_devices_count, manifest.deviceProfileCount),
                        checked = restoreSelection.deviceProfiles,
                        enabled = !busy && manifest.deviceProfileCount > 0,
                        onCheckedChange = { restoreSelection = restoreSelection.copy(deviceProfiles = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title = stringResource(R.string.backup_item_preferences),
                        checked = restoreSelection.preferences,
                        enabled = !busy && manifest.hasPreferences,
                        onCheckedChange = { restoreSelection = restoreSelection.copy(preferences = it) },
                    )
                    RowDivider()
                    CheckboxPreference(
                        title =
                            stringResource(
                                R.string.backup_item_assets_count,
                                manifest.ddcFileCount + manifest.kernelFileCount,
                            ),
                        checked = restoreSelection.assets,
                        enabled = !busy && (manifest.ddcFileCount + manifest.kernelFileCount > 0),
                        onCheckedChange = { restoreSelection = restoreSelection.copy(assets = it) },
                    )
                }

                Spacer(modifier = Modifier.height(UiDimens.Medium))
                DialogSectionLabel(label = stringResource(R.string.backup_restore_mode_label))
                GlassCard {
                    RadioButtonPreference(
                        title = stringResource(R.string.backup_mode_merge),
                        selected = restoreMode == BackupRestoreMode.Merge,
                        enabled = !busy,
                        onClick = { restoreMode = BackupRestoreMode.Merge },
                    )
                    RowDivider()
                    RadioButtonPreference(
                        title = stringResource(R.string.backup_mode_replace),
                        selected = restoreMode == BackupRestoreMode.Replace,
                        enabled = !busy,
                        onClick = { restoreMode = BackupRestoreMode.Replace },
                    )
                }

                if (restoreSelection.presets && preview.presets.isNotEmpty()) {
                    val presetPreviewItems =
                        remember(preview, restoreMode, conflictPolicy) {
                            BackupRestorePlanner.previewPresets(preview, restoreMode, conflictPolicy)
                        }
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    DialogSectionLabel(label = stringResource(R.string.backup_restore_preview_label))
                    if (restoreMode == BackupRestoreMode.Merge && preview.presetConflicts > 0) {
                        GlassCard {
                            RadioButtonPreference(
                                title = stringResource(R.string.backup_conflict_keep_local),
                                selected = conflictPolicy == BackupRestoreConflictPolicy.KeepLocal,
                                enabled = !busy,
                                onClick = { conflictPolicy = BackupRestoreConflictPolicy.KeepLocal },
                            )
                            RowDivider()
                            RadioButtonPreference(
                                title = stringResource(R.string.backup_conflict_use_backup),
                                selected = conflictPolicy == BackupRestoreConflictPolicy.UseBackup,
                                enabled = !busy,
                                onClick = { conflictPolicy = BackupRestoreConflictPolicy.UseBackup },
                            )
                        }
                        Spacer(modifier = Modifier.height(UiDimens.Medium))
                    }
                    GlassCard {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .verticalScroll(rememberScrollState()),
                        ) {
                            presetPreviewItems.forEachIndexed { index, item ->
                                if (index > 0) RowDivider()
                                PresetPreviewRow(item)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(UiDimens.Large))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                ) {
                    Button(
                        onClick = {
                            inspectedPreview = null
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
                            onRestoreBackup(restoreSelection, restoreMode, conflictPolicy, { p -> progress = p }) { summary ->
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
private fun PresetPreviewRow(item: BackupPresetPreviewItem) {
    val actionLabel =
        stringResource(
            when (item.action) {
                BackupPresetAction.Add -> R.string.backup_preview_action_add
                BackupPresetAction.Replace -> R.string.backup_preview_action_replace
                BackupPresetAction.Skip -> R.string.backup_preview_action_skip
            },
        )
    val actionColor =
        when (item.action) {
            BackupPresetAction.Add -> MiuixTheme.colorScheme.primary
            BackupPresetAction.Replace -> MiuixTheme.colorScheme.error
            BackupPresetAction.Skip -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
    ) {
        if (item.isFavorite) {
            Symbol(
                symbol = MiuixIcons.Symbol.FavoritesFill,
                contentDescription = stringResource(R.string.preset_favorited_desc),
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiDimens.IconSmall),
            )
            Spacer(modifier = Modifier.width(UiDimens.Small))
        }
        Text(
            text = item.name,
            style = MiuixTheme.textStyles.body1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(UiDimens.Small))
        Text(
            text = actionLabel,
            style = MiuixTheme.textStyles.body2,
            color = actionColor,
        )
    }
}
