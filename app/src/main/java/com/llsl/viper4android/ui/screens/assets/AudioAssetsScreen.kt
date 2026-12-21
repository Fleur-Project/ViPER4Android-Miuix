package com.llsl.viper4android.ui.screens.assets

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Immutable
data class LocalAudioAsset(
    val fileName: String,
    val isKernel: Boolean,
    val sizeBytes: Long,
    val sampleRate: Int? = null,
    val channels: Int? = null,
    val referenceCount: Int = 0,
)

@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun AudioAssetsScreen(
    onLoadAssets: ((kernels: List<LocalAudioAsset>, vdcs: List<LocalAudioAsset>) -> Unit) -> Unit,
    onLoadMissingFiles: ((List<MissingAudioFile>) -> Unit) -> Unit,
    onDeleteAssets: (isKernel: Boolean, fileNames: Set<String>, onDone: (Int) -> Unit) -> Unit,
    onImportKernels: (List<Uri>, String, String, (Boolean) -> Unit) -> Unit,
    onImportVdcs: (List<Uri>, String, String, (Boolean) -> Unit) -> Unit,
    onRelinkMissingAsset: (
        kind: PresetAssetKind,
        missingKey: String,
        selectedOwners: Set<MissingAssetOwner>,
        replacementFileName: String?,
        sourceUri: Uri?,
        onDone: (Int) -> Unit,
    ) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var snackbarHostState by remember { mutableStateOf<SnackbarHostState?>(null) }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var missingLoading by remember { mutableStateOf(true) }
    var kernels by remember { mutableStateOf<List<LocalAudioAsset>>(emptyList()) }
    var vdcs by remember { mutableStateOf<List<LocalAudioAsset>>(emptyList()) }
    var missingFiles by remember { mutableStateOf<List<MissingAudioFile>>(emptyList()) }
    var selectedNames by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var mountDeleteConfirm by remember { mutableStateOf(false) }
    var lastRelinkTarget by remember { mutableStateOf<MissingAudioFile?>(null) }
    var showRelinkSheet by remember { mutableStateOf(false) }
    var mountRelinkSheet by remember { mutableStateOf(false) }

    fun reload() {
        loading = true
        missingLoading = true
        onLoadAssets { loadedKernels, loadedVdcs ->
            kernels = loadedKernels
            vdcs = loadedVdcs
            loading = false
        }
        onLoadMissingFiles { loaded ->
            missingFiles = loaded
            missingLoading = false
        }
    }

    fun openRelink(file: MissingAudioFile) {
        searchExpanded = false
        lastRelinkTarget = file
        mountRelinkSheet = true
        showRelinkSheet = true
    }

    LaunchedEffect(Unit) { reload() }
    LaunchedEffect(selectedTab) { selectedNames = emptySet() }

    val importKernelLabel = stringResource(R.string.settings_import_kernel)
    val importVdcLabel = stringResource(R.string.settings_import_vdc)
    val importSuccessStr = stringResource(R.string.import_success)
    val importFailedStr = stringResource(R.string.import_failed)
    val deletedFmt = stringResource(R.string.assets_deleted_count)
    val relinkSuccessFmt = stringResource(R.string.assets_relink_success)
    val relinkFailedStr = stringResource(R.string.assets_relink_failed)

    val importKernelLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) {
                onImportKernels(uris, importKernelLabel, importSuccessStr) { ok ->
                    scope.showViperSnackbar(snackbarHostState, if (ok) importSuccessStr else importFailedStr)
                    if (ok) reload()
                }
            }
        }
    val importVdcLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) {
                onImportVdcs(uris, importVdcLabel, importSuccessStr) { ok ->
                    scope.showViperSnackbar(snackbarHostState, if (ok) importSuccessStr else importFailedStr)
                    if (ok) reload()
                }
            }
        }

    val tabLabels =
        listOf(
            stringResource(R.string.assets_tab_kernels),
            stringResource(R.string.assets_tab_ddc),
            stringResource(R.string.assets_tab_missing),
        )
    val isKernelTab = selectedTab == 0
    val isMissingTab = selectedTab == 2
    val activeItems =
        when {
            isKernelTab -> kernels
            isMissingTab -> emptyList()
            else -> vdcs
        }
    val selectedAssets = remember(activeItems, selectedNames) { activeItems.filter { it.fileName in selectedNames } }
    val selectedRefTotal = remember(selectedAssets) { selectedAssets.sumOf { it.referenceCount } }

    ViperGlassScaffold(
        title = stringResource(R.string.assets_title),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Search,
                    contentDescription = stringResource(R.string.assets_search),
                    onClick = { searchExpanded = true },
                )
                if (!isMissingTab) {
                    ViperTopBarIconButton(
                        symbol = MiuixIcons.Symbol.Import,
                        contentDescription = if (isKernelTab) importKernelLabel else importVdcLabel,
                        onClick = {
                            if (isKernelTab) {
                                importKernelLauncher.launch(arrayOf("audio/*", "application/octet-stream", "*/*"))
                            } else {
                                importVdcLauncher.launch(arrayOf("*/*"))
                            }
                        },
                    )
                }
            }
        },
        topBarBottomContent = { contentBackdrop ->
            val blurEnabled = LocalViperBlurEnabled.current
            GlassTabRow(
                tabs = tabLabels,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                backdrop = contentBackdrop,
                surfaceAlpha = if (blurEnabled && listState.canScrollBackward) 1f else 0f,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiDimens.Large)
                        .padding(top = UiDimens.Compact, bottom = UiDimens.Large),
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !searchExpanded && !isMissingTab && selectedNames.isNotEmpty(),
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                val totalBytes = remember(selectedAssets) { selectedAssets.sumOf { it.sizeBytes } }
                ViperGlassBottomBar {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.cloud_selected_count, selectedNames.size),
                                style = MiuixTheme.textStyles.headline2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = Formatter.formatShortFileSize(context, totalBytes),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            text = stringResource(R.string.action_clear),
                            onClick = { selectedNames = emptySet() },
                        )
                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                        Button(
                            onClick = {
                                mountDeleteConfirm = true
                                showDeleteConfirm = true
                            },
                            colors =
                                ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.error,
                                    disabledColor = MiuixTheme.colorScheme.disabledSecondaryVariant,
                                ),
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete),
                                style = MiuixTheme.textStyles.button,
                                color = MiuixTheme.colorScheme.onError,
                            )
                        }
                    }
                }
            }
        },
        overlay = {
            val currentSnackbarHost = LocalViperSnackbarHostState.current
            LaunchedEffect(currentSnackbarHost) { snackbarHostState = currentSnackbarHost }

            ViperSearchOverlay(
                expanded = searchExpanded,
                label = stringResource(R.string.assets_search),
                onDismissRequest = { searchExpanded = false },
            ) { contentPadding, listModifier, searchListState, query ->
                if (isMissingTab) {
                    val filteredMissing =
                        remember(missingFiles, query) {
                            if (query.isEmpty()) {
                                missingFiles
                            } else {
                                missingFiles.filter { file ->
                                    file.displayName.contains(query, ignoreCase = true) ||
                                        file.owners.any { it.name.contains(query, ignoreCase = true) }
                                }
                            }
                        }
                    LazyColumn(
                        state = searchListState,
                        contentPadding = contentPadding,
                        overscrollEffect = null,
                        modifier = listModifier,
                    ) {
                        if (filteredMissing.isEmpty()) {
                            centeredEmptyItem(R.string.assets_search_empty)
                        } else {
                            itemsIndexed(
                                items = filteredMissing,
                                key = { _, item -> "missing_${item.kind.ordinal}_${item.key}" },
                                contentType = { _, _ -> "missing_row" },
                            ) { index, file ->
                                GroupedCardRow(
                                    isFirst = index == 0,
                                    isLast = index == filteredMissing.lastIndex,
                                ) {
                                    MissingFileRow(
                                        file = file,
                                        onRelink = { openRelink(file) },
                                    )
                                    if (index != filteredMissing.lastIndex) RowDivider()
                                }
                            }
                        }
                    }
                } else {
                    val filtered =
                        remember(activeItems, query) {
                            if (query.isEmpty()) {
                                activeItems
                            } else {
                                activeItems.filter { it.fileName.contains(query, ignoreCase = true) }
                            }
                        }
                    LazyColumn(
                        state = searchListState,
                        contentPadding = contentPadding,
                        overscrollEffect = null,
                        modifier = listModifier,
                    ) {
                        if (filtered.isEmpty()) {
                            centeredEmptyItem(R.string.assets_search_empty)
                        } else {
                            itemsIndexed(
                                items = filtered,
                                key = { _, item -> item.fileName },
                                contentType = { _, _ -> "asset_row" },
                            ) { index, asset ->
                                val isSelected = asset.fileName in selectedNames
                                GroupedCardRow(
                                    isFirst = index == 0,
                                    isLast = index == filtered.lastIndex,
                                ) {
                                    AssetRowContent(
                                        asset = asset,
                                        isSelected = isSelected,
                                        onToggleSelect = {
                                            selectedNames =
                                                if (isSelected) selectedNames - asset.fileName else selectedNames + asset.fileName
                                        },
                                    )
                                    if (index != filtered.lastIndex) RowDivider()
                                }
                            }
                        }
                    }
                }
            }
        },
        dialogs = {
            if (mountDeleteConfirm) {
                val body =
                    if (selectedRefTotal > 0) {
                        stringResource(R.string.assets_delete_confirm_referenced, selectedNames.size, selectedRefTotal)
                    } else {
                        stringResource(R.string.assets_delete_confirm, selectedNames.size)
                    }
                ConfirmDialog(
                    title = stringResource(R.string.assets_delete_title),
                    body = body,
                    confirmLabel = stringResource(R.string.action_delete),
                    destructive = true,
                    show = showDeleteConfirm,
                    onConfirm = {
                        val toDelete = selectedNames
                        showDeleteConfirm = false
                        onDeleteAssets(isKernelTab, toDelete) { deleted ->
                            selectedNames = emptySet()
                            scope.showViperSnackbar(snackbarHostState, deletedFmt.format(deleted))
                            reload()
                        }
                    },
                    onDismiss = { showDeleteConfirm = false },
                    onDismissFinished = {
                        if (!showDeleteConfirm) mountDeleteConfirm = false
                    },
                )
            }
            if (mountRelinkSheet) {
                val candidates =
                    remember(lastRelinkTarget, kernels, vdcs) {
                        when (lastRelinkTarget?.kind) {
                            PresetAssetKind.KERNEL -> kernels.map { it.fileName }
                            PresetAssetKind.DDC -> vdcs.map { it.fileName }
                            null -> emptyList()
                        }
                    }
                MissingAssetRelinkSheet(
                    show = showRelinkSheet,
                    missingFile = lastRelinkTarget,
                    installedFiles = candidates,
                    onRelink = onRelinkMissingAsset,
                    onResult = { changed ->
                        if (changed > 0) {
                            showRelinkSheet = false
                            scope.showViperSnackbar(snackbarHostState, relinkSuccessFmt.format(changed))
                            reload()
                        } else {
                            scope.showViperSnackbar(snackbarHostState, relinkFailedStr)
                        }
                    },
                    onDismissRequest = { showRelinkSheet = false },
                    onDismissFinished = {
                        if (!showRelinkSheet) {
                            mountRelinkSheet = false
                            lastRelinkTarget = null
                        }
                    },
                )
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

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = null,
                modifier = scrollModifier,
            ) {
                when {
                    isMissingTab -> {
                        when {
                            missingLoading -> {
                                centeredLoadingItem(R.string.assets_loading)
                            }

                            missingFiles.isEmpty() -> {
                                centeredEmptyItem(R.string.assets_missing_empty)
                            }

                            else -> {
                                itemsIndexed(
                                    items = missingFiles,
                                    key = { _, item -> "missing_${item.kind.ordinal}_${item.key}" },
                                    contentType = { _, _ -> "missing_row" },
                                ) { index, file ->
                                    GroupedCardRow(
                                        isFirst = index == 0,
                                        isLast = index == missingFiles.lastIndex,
                                    ) {
                                        MissingFileRow(
                                            file = file,
                                            onRelink = { openRelink(file) },
                                        )
                                        if (index != missingFiles.lastIndex) RowDivider()
                                    }
                                }
                            }
                        }
                    }

                    loading -> {
                        centeredLoadingItem(R.string.assets_loading)
                    }

                    activeItems.isEmpty() -> {
                        centeredEmptyItem(if (isKernelTab) R.string.assets_empty_kernels else R.string.assets_empty_ddc)
                    }

                    else -> {
                        itemsIndexed(
                            items = activeItems,
                            key = { _, item -> item.fileName },
                            contentType = { _, _ -> "asset_row" },
                        ) { index, asset ->
                            val isSelected = asset.fileName in selectedNames
                            GroupedCardRow(
                                isFirst = index == 0,
                                isLast = index == activeItems.lastIndex,
                            ) {
                                AssetRowContent(
                                    asset = asset,
                                    isSelected = isSelected,
                                    onToggleSelect = {
                                        selectedNames =
                                            if (isSelected) selectedNames - asset.fileName else selectedNames + asset.fileName
                                    },
                                )
                                if (index != activeItems.lastIndex) RowDivider()
                            }
                        }
                    }
                }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                trackPadding = contentPadding,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun MissingFileRow(
    file: MissingAudioFile,
    onRelink: () -> Unit,
) {
    val kindLabel =
        stringResource(
            if (file.kind == PresetAssetKind.KERNEL) {
                R.string.assets_tab_kernels
            } else {
                R.string.assets_tab_ddc
            },
        )
    val summary =
        buildString {
            append(kindLabel)
            append(" · ")
            append(stringResource(R.string.assets_missing_referenced_by, file.owners.size))
            file.owners.forEach { owner ->
                append('\n')
                val ownerKindLabel =
                    stringResource(
                        when (owner.kind) {
                            MissingAssetOwnerKind.PRESET -> R.string.assets_missing_owner_preset
                            MissingAssetOwnerKind.DEVICE_PROFILE -> R.string.assets_missing_owner_device
                        },
                    )
                append(stringResource(R.string.assets_missing_owner_line, ownerKindLabel, owner.name))
            }
        }
    BasicComponent(
        title = file.displayName,
        summary = summary,
        endActions = {
            TextButton(
                text = stringResource(R.string.assets_relink_apply),
                onClick = onRelink,
            )
        },
        onClick = onRelink,
    )
}

@Composable
private fun AssetRowContent(
    asset: LocalAudioAsset,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
) {
    val context = LocalContext.current
    val sizeLabel = remember(asset.sizeBytes, context) { Formatter.formatShortFileSize(context, asset.sizeBytes) }
    val summary =
        buildString {
            append(sizeLabel)
            if (asset.sampleRate != null && asset.channels != null) {
                append(" · ")
                append(stringResource(R.string.assets_wav_info, asset.sampleRate, asset.channels))
            }
            if (asset.referenceCount > 0) {
                append(" · ")
                append(stringResource(R.string.assets_used_by_count, asset.referenceCount))
            }
        }

    BasicComponent(
        title = asset.fileName,
        summary = summary,
        startAction = {
            Checkbox(
                state = ToggleableState(isSelected),
                onClick = null,
            )
        },
        endActions = {
            if (asset.referenceCount > 0) {
                Badge(
                    containerColor = MiuixTheme.colorScheme.secondaryVariant,
                    contentColor = MiuixTheme.colorScheme.onSecondaryVariant,
                ) {
                    Text(
                        text = asset.referenceCount.toString(),
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        },
        onClick = onToggleSelect,
    )
}
