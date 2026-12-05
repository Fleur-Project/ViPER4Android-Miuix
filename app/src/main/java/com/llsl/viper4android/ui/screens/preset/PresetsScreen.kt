package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.DialogIconActionRow
import com.llsl.viper4android.ui.components.IconActionItem
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.InputDialog
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AccountsSync
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PresetsScreen(
    presets: List<Preset>,
    onSave: (String) -> Unit,
    onLoad: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onRename: (Long, String) -> Unit,
    onUpdate: (Long) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
) {
    var showSaveInput by remember { mutableStateOf(false) }
    var renamingId by remember { mutableLongStateOf(-1L) }
    var renameInitialName by remember { mutableStateOf("") }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var updateTarget by remember { mutableStateOf<Preset?>(null) }
    var loadTarget by remember { mutableStateOf<Preset?>(null) }
    var deleteTarget by remember { mutableStateOf<Preset?>(null) }
    var selectedPresetId by remember { mutableLongStateOf(-1L) }

    val selectedPreset = presets.find { it.id == selectedPresetId }
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = selectedPreset?.name ?: stringResource(R.string.menu_presets),
                navigationIcon = {
                    MiuixBackButton(
                        onClick = {
                            if (selectedPreset != null) {
                                selectedPresetId = -1L
                            } else {
                                onBack()
                            }
                        },
                    )
                },
                actions = {
                    if (selectedPreset != null) {
                        IconButton(
                            onClick = {
                                renameInitialName = selectedPreset.name
                                renamingId = selectedPreset.id
                            },
                        ) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Edit,
                                contentDescription = stringResource(R.string.action_rename),
                                weight = SymbolWeights.Medium,
                                tint = MiuixTheme.colorScheme.onBackground,
                                modifier = Modifier.size(UiDimens.IconLarge),
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            if (selectedPreset == null) {
                Surface(color = MiuixTheme.colorScheme.surface) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                    ) {
                        TextButton(
                            text = stringResource(R.string.preset_clear_all),
                            onClick = { showClearAllConfirm = true },
                            enabled = presets.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            colors =
                                ButtonDefaults.textButtonColors(
                                    textColor = MiuixTheme.colorScheme.error,
                                ),
                        )
                        TextButton(
                            text = stringResource(R.string.preset_save_current),
                            onClick = { showSaveInput = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
        },
    ) { paddingValues ->
        val contentPadding =
            PaddingValues(
                start = UiDimens.Standard,
                end = UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        if (selectedPreset != null) {
            LazyColumn(
                contentPadding = contentPadding,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .scrollEndHaptic(),
            ) {
                item {
                    PresetDetailCard(
                        preset = selectedPreset,
                        onLoad = { loadTarget = selectedPreset },
                        onUpdate = { updateTarget = selectedPreset },
                        onDelete = { deleteTarget = selectedPreset },
                    )
                }
            }
        } else if (presets.isEmpty()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                verticalArrangement = Arrangement.Center,
            ) {
                DialogEmptyState(text = stringResource(R.string.preset_empty))
            }
        } else {
            LazyColumn(
                contentPadding = contentPadding,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .scrollEndHaptic(),
            ) {
                item {
                    DialogCard {
                        presets.forEachIndexed { index, preset ->
                            NavRow(
                                label = preset.name,
                                subtitle = stringResource(R.string.preset_tap_for_details),
                                onClick = { selectedPresetId = preset.id },
                            )
                            if (index != presets.lastIndex) {
                                RowDivider()
                            }
                        }
                    }
                }
            }
        }

        if (showSaveInput) {
            InputDialog(
                title = stringResource(R.string.preset_save_title),
                initialValue = "",
                confirmLabel = stringResource(R.string.action_save),
                onConfirm = { name ->
                    onSave(name)
                    showSaveInput = false
                },
                onDismiss = { showSaveInput = false },
                placeholder = stringResource(R.string.preset_name_hint),
            )
        }

        if (renamingId >= 0) {
            InputDialog(
                title = stringResource(R.string.preset_rename_title),
                initialValue = renameInitialName,
                confirmLabel = stringResource(R.string.action_rename),
                onConfirm = { name ->
                    onRename(renamingId, name)
                    renamingId = -1L
                },
                onDismiss = { renamingId = -1L },
            )
        }

        if (showClearAllConfirm) {
            ConfirmDialog(
                title = stringResource(R.string.preset_clear_all_title),
                body = stringResource(R.string.preset_clear_all_confirm, presets.size),
                confirmLabel = stringResource(R.string.preset_clear_all),
                destructive = true,
                onConfirm = {
                    onClearAll()
                    showClearAllConfirm = false
                },
                onDismiss = { showClearAllConfirm = false },
            )
        }

        updateTarget?.let { target ->
            ConfirmDialog(
                title = stringResource(R.string.preset_update_title),
                body = stringResource(R.string.preset_update_confirm, target.name),
                confirmLabel = stringResource(R.string.action_update),
                onConfirm = {
                    onUpdate(target.id)
                    updateTarget = null
                },
                onDismiss = { updateTarget = null },
            )
        }

        loadTarget?.let { target ->
            ConfirmDialog(
                title = stringResource(R.string.preset_load_title),
                body = stringResource(R.string.preset_load_confirm, target.name),
                confirmLabel = stringResource(R.string.action_load),
                onConfirm = {
                    onLoad(target.id)
                    loadTarget = null
                },
                onDismiss = { loadTarget = null },
            )
        }

        deleteTarget?.let { target ->
            ConfirmDialog(
                title = stringResource(R.string.preset_delete_title),
                body = stringResource(R.string.preset_delete_confirm, target.name),
                confirmLabel = stringResource(R.string.action_delete),
                destructive = true,
                onConfirm = {
                    onDelete(target.id)
                    if (selectedPresetId == target.id) {
                        selectedPresetId = -1L
                    }
                    deleteTarget = null
                },
                onDismiss = { deleteTarget = null },
            )
        }
    }
}

@Composable
private fun PresetDetailCard(
    preset: Preset,
    onLoad: () -> Unit,
    onUpdate: () -> Unit,
    onDelete: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    DialogCard {
        InfoRow(
            label = stringResource(R.string.preset_label_created),
            value = formatter.format(Date(preset.createdAt)),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_label_updated),
            value = formatter.format(Date(preset.updatedAt)),
        )
        RowDivider()
        DialogIconActionRow {
            IconActionItem(
                symbol = MiuixIcons.Symbol.PhoneBackupRestore,
                label = stringResource(R.string.action_load),
                onClick = onLoad,
            )
            IconActionItem(
                symbol = MiuixIcons.Symbol.AccountsSync,
                label = stringResource(R.string.action_update),
                onClick = onUpdate,
            )
            IconActionItem(
                symbol = MiuixIcons.Symbol.Delete,
                label = stringResource(R.string.action_delete),
                onClick = onDelete,
                tint = MiuixTheme.colorScheme.error,
            )
        }
    }
}
