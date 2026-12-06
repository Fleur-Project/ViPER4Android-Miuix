package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogIconActionRow
import com.llsl.viper4android.ui.components.IconActionItem
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.InputDialog
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.PresetCard
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.showViperSnackbar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun PresetsTabContent(
    presets: List<Preset>?,
    lastLoadedName: String?,
    contentPadding: PaddingValues,
    onSelectPreset: (Long) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        verticalArrangement = Arrangement.spacedBy(UiDimens.Small),
        modifier = modifier,
    ) {
        when {
            presets == null -> {
                centeredLoadingItem(R.string.preset_loading)
            }

            presets.isEmpty() -> {
                centeredEmptyItem(R.string.preset_empty)
            }

            else -> {
                presetListItems(
                    presets = presets,
                    lastLoadedName = lastLoadedName,
                    onSelectPreset = onSelectPreset,
                )
            }
        }
    }
}

private fun LazyListScope.presetListItems(
    presets: List<Preset>,
    lastLoadedName: String?,
    onSelectPreset: (Long) -> Unit,
) {
    items(
        items = presets,
        key = { preset -> preset.id },
        contentType = { "preset" },
    ) { preset ->
        PresetCard(
            preset = preset,
            lastLoaded = preset.name == lastLoadedName,
            onClick = { onSelectPreset(preset.id) },
        )
    }
}

/** Full-screen Miuix glass search overlay filtering saved presets by name. */
@Composable
fun PresetSearchOverlay(
    expanded: Boolean,
    presets: List<Preset>,
    lastLoadedName: String?,
    onSelectPreset: (Long) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ViperSearchOverlay(
        expanded = expanded,
        label = stringResource(R.string.preset_search),
        onDismissRequest = onDismissRequest,
    ) { contentPadding, listModifier, listState, query ->
        val filtered =
            remember(presets, query) {
                if (query.isEmpty()) {
                    presets
                } else {
                    presets.filter { preset -> preset.name.contains(query, ignoreCase = true) }
                }
            }
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = null,
            verticalArrangement = Arrangement.spacedBy(UiDimens.Small),
            modifier = listModifier,
        ) {
            if (filtered.isEmpty()) {
                centeredEmptyItem(R.string.preset_search_empty)
            } else {
                presetListItems(
                    presets = filtered,
                    lastLoadedName = lastLoadedName,
                    onSelectPreset = { presetId ->
                        onDismissRequest()
                        onSelectPreset(presetId)
                    },
                )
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
    var mountSaveInput by remember { mutableStateOf(showSaveInput) }
    LaunchedEffect(showSaveInput) {
        if (showSaveInput) mountSaveInput = true
    }
    var mountClearAll by remember { mutableStateOf(showClearAllConfirm) }
    LaunchedEffect(showClearAllConfirm) {
        if (showClearAllConfirm) mountClearAll = true
    }

    if (mountSaveInput) {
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
            onDismissFinished = {
                if (!showSaveInput) mountSaveInput = false
            },
        )
    }

    if (mountClearAll) {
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
            onDismissFinished = {
                if (!showClearAllConfirm) mountClearAll = false
            },
        )
    }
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
    var cachedPreset by remember { mutableStateOf(preset) }
    LaunchedEffect(preset) {
        if (preset != null) cachedPreset = preset
    }
    val displayPreset = preset ?: cachedPreset

    var showRenameDialog by remember { mutableStateOf(false) }
    var mountRenameDialog by remember { mutableStateOf(false) }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var mountUpdateConfirm by remember { mutableStateOf(false) }
    var showLoadConfirm by remember { mutableStateOf(false) }
    var mountLoadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var mountDeleteConfirm by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val updatedStr = stringResource(R.string.action_updated)

    ViperGlassScaffold(
        title = displayPreset?.name ?: stringResource(R.string.menu_presets),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        actions = {
            if (displayPreset != null) {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Edit,
                    contentDescription = stringResource(R.string.action_rename),
                    onClick = {
                        mountRenameDialog = true
                        showRenameDialog = true
                    },
                )
            }
        },
        dialogs = {
            val snackbarHostState = LocalViperSnackbarHostState.current
            val dialogPreset = displayPreset
            if (dialogPreset != null) {
                if (mountRenameDialog) {
                    InputDialog(
                        title = stringResource(R.string.preset_rename_title),
                        initialValue = dialogPreset.name,
                        confirmLabel = stringResource(R.string.action_rename),
                        onConfirm = { name ->
                            onRename(dialogPreset.id, name)
                            showRenameDialog = false
                        },
                        onDismiss = { showRenameDialog = false },
                        placeholder = stringResource(R.string.preset_name_hint),
                        show = showRenameDialog,
                        onDismissFinished = {
                            if (!showRenameDialog) mountRenameDialog = false
                        },
                    )
                }

                if (mountUpdateConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.preset_update_title),
                        body = stringResource(R.string.preset_update_confirm, dialogPreset.name),
                        confirmLabel = stringResource(R.string.action_update),
                        onConfirm = {
                            onUpdate(dialogPreset.id)
                            showUpdateConfirm = false
                            scope.showViperSnackbar(snackbarHostState, updatedStr)
                        },
                        onDismiss = { showUpdateConfirm = false },
                        show = showUpdateConfirm,
                        onDismissFinished = {
                            if (!showUpdateConfirm) mountUpdateConfirm = false
                        },
                    )
                }

                if (mountLoadConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.preset_load_title),
                        body = stringResource(R.string.preset_load_confirm, dialogPreset.name),
                        confirmLabel = stringResource(R.string.action_load),
                        onConfirm = {
                            showLoadConfirm = false
                            onLoad(dialogPreset.id)
                        },
                        onDismiss = { showLoadConfirm = false },
                        show = showLoadConfirm,
                        onDismissFinished = {
                            if (!showLoadConfirm) mountLoadConfirm = false
                        },
                    )
                }

                if (mountDeleteConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.preset_delete_title),
                        body = stringResource(R.string.preset_delete_confirm, dialogPreset.name),
                        confirmLabel = stringResource(R.string.action_delete),
                        destructive = true,
                        onConfirm = {
                            showDeleteConfirm = false
                            onDelete(dialogPreset.id)
                        },
                        onDismiss = { showDeleteConfirm = false },
                        show = showDeleteConfirm,
                        onDismissFinished = {
                            if (!showDeleteConfirm) mountDeleteConfirm = false
                        },
                    )
                }
            }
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
            if (displayPreset == null) {
                centeredEmptyItem(R.string.preset_empty)
            } else {
                item(key = "preset_detail", contentType = "detail_card") {
                    PresetDetailCard(
                        preset = displayPreset,
                        onLoad = {
                            mountLoadConfirm = true
                            showLoadConfirm = true
                        },
                        onUpdate = {
                            mountUpdateConfirm = true
                            showUpdateConfirm = true
                        },
                        onDelete = {
                            mountDeleteConfirm = true
                            showDeleteConfirm = true
                        },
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
    val locale = LocalLocale.current.platformLocale
    val formatter = remember(locale) { SimpleDateFormat("yyyy-MM-dd HH:mm", locale) }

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
                modifier = Modifier.weight(1f),
            )
            IconActionItem(
                symbol = MiuixIcons.Symbol.Save,
                label = stringResource(R.string.action_update),
                onClick = onUpdate,
                modifier = Modifier.weight(1f),
            )
            IconActionItem(
                symbol = MiuixIcons.Symbol.Delete,
                label = stringResource(R.string.action_delete),
                onClick = onDelete,
                tint = MiuixTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
