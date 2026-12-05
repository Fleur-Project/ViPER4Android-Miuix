package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AccountsSync
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PresetsTabContent(
    presets: List<Preset>,
    contentPadding: PaddingValues,
    onSelectPreset: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (presets.isEmpty()) {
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
            modifier = modifier,
        ) {
            item {
                DialogCard {
                    presets.forEachIndexed { index, preset ->
                        NavRow(
                            label = preset.name,
                            subtitle = stringResource(R.string.preset_tap_for_details),
                            onClick = { onSelectPreset(preset.id) },
                        )
                        if (index != presets.lastIndex) {
                            RowDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PresetsTabDialogs(
    presetsCount: Int,
    showSaveInput: Boolean,
    showClearAllConfirm: Boolean,
    onSave: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismissSave: () -> Unit,
    onDismissClearAll: () -> Unit,
) {
    InputDialog(
        title = stringResource(R.string.preset_save_title),
        initialValue = "",
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { name ->
            onSave(name)
            onDismissSave()
        },
        onDismiss = onDismissSave,
        placeholder = stringResource(R.string.preset_name_hint),
        show = showSaveInput,
    )

    ConfirmDialog(
        title = stringResource(R.string.preset_clear_all_title),
        body = stringResource(R.string.preset_clear_all_confirm, presetsCount),
        confirmLabel = stringResource(R.string.preset_clear_all),
        destructive = true,
        onConfirm = {
            onClearAll()
            onDismissClearAll()
        },
        onDismiss = onDismissClearAll,
        show = showClearAllConfirm,
    )
}

@Composable
fun PresetDetailScreen(
    preset: Preset?,
    onRename: (Long, String) -> Unit,
    onLoad: (Long) -> Unit,
    onUpdate: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var showLoadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ViperGlassScaffold(
        title = preset?.name ?: stringResource(R.string.menu_presets),
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        actions = {
            if (preset != null) {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Edit,
                    contentDescription = stringResource(R.string.action_rename),
                    onClick = { showRenameDialog = true },
                )
            }
        },
        dialogs = {
            if (preset != null) {
                InputDialog(
                    title = stringResource(R.string.preset_rename_title),
                    initialValue = preset.name,
                    confirmLabel = stringResource(R.string.action_rename),
                    onConfirm = { name ->
                        onRename(preset.id, name)
                        showRenameDialog = false
                    },
                    onDismiss = { showRenameDialog = false },
                    show = showRenameDialog,
                )

                ConfirmDialog(
                    title = stringResource(R.string.preset_update_title),
                    body = stringResource(R.string.preset_update_confirm, preset.name),
                    confirmLabel = stringResource(R.string.action_update),
                    onConfirm = {
                        onUpdate(preset.id)
                        showUpdateConfirm = false
                    },
                    onDismiss = { showUpdateConfirm = false },
                    show = showUpdateConfirm,
                )

                ConfirmDialog(
                    title = stringResource(R.string.preset_load_title),
                    body = stringResource(R.string.preset_load_confirm, preset.name),
                    confirmLabel = stringResource(R.string.action_load),
                    onConfirm = {
                        showLoadConfirm = false
                        onLoad(preset.id)
                    },
                    onDismiss = { showLoadConfirm = false },
                    show = showLoadConfirm,
                )

                ConfirmDialog(
                    title = stringResource(R.string.preset_delete_title),
                    body = stringResource(R.string.preset_delete_confirm, preset.name),
                    confirmLabel = stringResource(R.string.action_delete),
                    destructive = true,
                    onConfirm = {
                        showDeleteConfirm = false
                        onDelete(preset.id)
                    },
                    onDismiss = { showDeleteConfirm = false },
                    show = showDeleteConfirm,
                )
            }
        },
    ) { paddingValues, scrollModifier ->
        val contentPadding =
            PaddingValues(
                start = UiDimens.Standard,
                end = UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        if (preset == null) {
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
                modifier = scrollModifier,
            ) {
                item {
                    PresetDetailCard(
                        preset = preset,
                        onLoad = { showLoadConfirm = true },
                        onUpdate = { showUpdateConfirm = true },
                        onDelete = { showDeleteConfirm = true },
                    )
                }
            }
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
