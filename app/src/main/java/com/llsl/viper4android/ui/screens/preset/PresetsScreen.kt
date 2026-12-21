package com.llsl.viper4android.ui.screens.preset

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.components.AlphabetFastScroller
import com.llsl.viper4android.ui.components.AlphabetScrollerContentEndReserve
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
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.buildAlphabetIndex
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.navigation.ViperRoute
import com.llsl.viper4android.ui.screens.main.signalStages
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private const val MIN_PRESETS_FOR_FAST_SCROLLER = 8

@Composable
private fun rememberPresetComparator(): Comparator<Preset> {
    val locale = LocalLocale.current.platformLocale
    return remember(locale) {
        val collator =
            Collator.getInstance(locale).apply {
                strength = Collator.SECONDARY
            }
        compareBy<Preset, String>(collator) { it.name }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
    }
}

@Composable
fun PresetsTabContent(
    presets: List<Preset>?,
    lastLoadedName: String?,
    contentPadding: PaddingValues,
    onSelectPreset: (Long) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onJumpScroll: ((isAtTop: Boolean) -> Unit)? = null,
    onToggleFavorite: ((Long, Boolean) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current
    var pendingFavoritePreset by remember { mutableStateOf<Preset?>(null) }
    var showFavoriteDialog by remember { mutableStateOf(false) }
    var mountFavoriteDialog by remember { mutableStateOf(false) }
    val addedStr = stringResource(R.string.preset_favorite_added)
    val removedStr = stringResource(R.string.preset_favorite_removed)

    val layoutDirection = LocalLayoutDirection.current
    val comparator = rememberPresetComparator()
    val indexed =
        remember(presets, comparator) {
            presets?.let { buildAlphabetIndex(items = it, comparator = comparator, nameSelector = { p -> p.name }) }
        }
    val showFastScroller by remember(indexed, listState) {
        derivedStateOf {
            (indexed?.sortedItems?.size ?: 0) >= MIN_PRESETS_FOR_FAST_SCROLLER &&
                (listState.canScrollForward || listState.canScrollBackward)
        }
    }
    val listContentPadding =
        if (showFastScroller) {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection) + AlphabetScrollerContentEndReserve,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            )
        } else {
            contentPadding
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val rowPairs =
            remember(indexed, isWideWindow) {
                if (isWideWindow) indexed?.sortedItems?.chunked(2) else null
            }
        val effectiveSectionFirstIndex =
            remember(indexed, isWideWindow) {
                val map = indexed?.sectionFirstIndex ?: return@remember emptyMap()
                if (isWideWindow) map.mapValues { (_, idx) -> idx / 2 } else map
            }
        val effectiveIndexToSection =
            remember(indexed, isWideWindow) {
                val list = indexed?.indexToSection ?: return@remember emptyList()
                if (isWideWindow) list.chunked(2).map { it.first() } else list
            }

        LazyColumn(
            state = listState,
            contentPadding = listContentPadding,
            overscrollEffect = null,
            verticalArrangement = Arrangement.spacedBy(if (isWideWindow) UiDimens.Large else UiDimens.Small),
            modifier = modifier,
        ) {
            when {
                indexed == null -> {
                    centeredLoadingItem(R.string.preset_loading)
                }

                indexed.sortedItems.isEmpty() -> {
                    centeredEmptyItem(R.string.preset_empty)
                }

                isWideWindow && rowPairs != null -> {
                    items(
                        items = rowPairs,
                        key = { pair -> pair.first().id },
                        contentType = { "preset_pair" },
                    ) { pair ->
                        val cardColor = CardDefaults.defaultColors().color
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                        ) {
                            PresetCard(
                                preset = pair[0],
                                lastLoaded = pair[0].name == lastLoadedName,
                                onClick = { onSelectPreset(pair[0].id) },
                                pressFeedbackType = PressFeedbackType.None,
                                holdDownState = showFavoriteDialog && pendingFavoritePreset?.id == pair[0].id,
                                onLongPress =
                                    onToggleFavorite?.let {
                                        {
                                            pendingFavoritePreset = pair[0]
                                            mountFavoriteDialog = true
                                            showFavoriteDialog = true
                                        }
                                    },
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .navTransitionSource(
                                            route = ViperRoute.PresetDetail(pair[0].id),
                                            cornerRadius = CardDefaults.CornerRadius,
                                            containerColor = cardColor,
                                            sourceKey = pair[0].id.toString(),
                                        ),
                            )
                            if (pair.size > 1) {
                                PresetCard(
                                    preset = pair[1],
                                    lastLoaded = pair[1].name == lastLoadedName,
                                    onClick = { onSelectPreset(pair[1].id) },
                                    pressFeedbackType = PressFeedbackType.None,
                                    holdDownState = showFavoriteDialog && pendingFavoritePreset?.id == pair[1].id,
                                    onLongPress =
                                        onToggleFavorite?.let {
                                            {
                                                pendingFavoritePreset = pair[1]
                                                mountFavoriteDialog = true
                                                showFavoriteDialog = true
                                            }
                                        },
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .navTransitionSource(
                                                route = ViperRoute.PresetDetail(pair[1].id),
                                                cornerRadius = CardDefaults.CornerRadius,
                                                containerColor = cardColor,
                                                sourceKey = pair[1].id.toString(),
                                            ),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                else -> {
                    presetListItems(
                        presets = indexed.sortedItems,
                        lastLoadedName = lastLoadedName,
                        onSelectPreset = onSelectPreset,
                        useTransitionSource = true,
                        heldPresetId = if (showFavoriteDialog) pendingFavoritePreset?.id else null,
                        onLongPressPreset =
                            onToggleFavorite?.let {
                                { preset ->
                                    pendingFavoritePreset = preset
                                    mountFavoriteDialog = true
                                    showFavoriteDialog = true
                                }
                            },
                    )
                }
            }
        }
        if (showFastScroller && indexed != null) {
            AlphabetFastScroller(
                listState = listState,
                sectionFirstIndex = effectiveSectionFirstIndex,
                indexToSection = effectiveIndexToSection,
                contentPadding = contentPadding,
                onJumpScroll = onJumpScroll,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        if (mountFavoriteDialog) {
            val target = pendingFavoritePreset
            if (target != null && onToggleFavorite != null) {
                val nextFav = !target.isFavorite
                ConfirmDialog(
                    title =
                        stringResource(
                            if (nextFav) R.string.preset_favorite_add else R.string.preset_favorite_remove,
                        ),
                    body =
                        stringResource(
                            if (nextFav) R.string.preset_favorite_dialog_add else R.string.preset_favorite_dialog_remove,
                            target.name,
                        ),
                    confirmLabel =
                        stringResource(
                            if (nextFav) R.string.preset_favorite_add else R.string.preset_favorite_remove,
                        ),
                    show = showFavoriteDialog,
                    onConfirm = {
                        showFavoriteDialog = false
                        onToggleFavorite(target.id, nextFav)
                        scope.showViperSnackbar(snackbarHostState, if (nextFav) addedStr else removedStr)
                    },
                    onDismiss = { showFavoriteDialog = false },
                    onDismissFinished = {
                        if (!showFavoriteDialog) {
                            mountFavoriteDialog = false
                            pendingFavoritePreset = null
                        }
                    },
                )
            }
        }
    }
}

private fun LazyListScope.presetListItems(
    presets: List<Preset>,
    lastLoadedName: String?,
    onSelectPreset: (Long) -> Unit,
    useTransitionSource: Boolean = false,
    heldPresetId: Long? = null,
    onLongPressPreset: ((Preset) -> Unit)? = null,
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
            pressFeedbackType = if (useTransitionSource) PressFeedbackType.None else PressFeedbackType.Sink,
            holdDownState = heldPresetId == preset.id,
            onLongPress = onLongPressPreset?.let { handler -> { handler(preset) } },
            modifier =
                if (useTransitionSource) {
                    Modifier.navTransitionSource(
                        route = ViperRoute.PresetDetail(preset.id),
                        cornerRadius = CardDefaults.CornerRadius,
                        containerColor = CardDefaults.defaultColors().color,
                        sourceKey = preset.id.toString(),
                    )
                } else {
                    Modifier
                },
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
    val comparator = rememberPresetComparator()
    ViperSearchOverlay(
        expanded = expanded,
        label = stringResource(R.string.preset_search),
        onDismissRequest = onDismissRequest,
    ) { contentPadding, listModifier, listState, query ->
        val filtered =
            remember(presets, query, comparator) {
                val matched =
                    if (query.isEmpty()) {
                        presets
                    } else {
                        presets.filter { preset -> preset.name.contains(query, ignoreCase = true) }
                    }
                matched.sortedWith(comparator)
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
    onExport: (Long, Uri, (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(false) },
    onShare: (Long, (Uri?, String?) -> Unit) -> Unit = { _, cb -> cb(null, null) },
    onDuplicate: (Long, String, () -> Unit) -> Unit = { _, _, cb -> cb() },
    onCompare: (Long) -> Unit = {},
    onToggleFavorite: (Long, Boolean) -> Unit = { _, _ -> },
    vdcFiles: List<String> = emptyList(),
    kernelFiles: List<String> = emptyList(),
    isActive: Boolean = false,
    pendingSnackbarRes: Int? = null,
    onSnackbarConsumed: () -> Unit = {},
) {
    var cachedPreset by remember { mutableStateOf(preset) }
    LaunchedEffect(preset) {
        if (preset != null) cachedPreset = preset
    }
    val displayPreset = preset ?: cachedPreset

    var showRenameDialog by remember { mutableStateOf(false) }
    var mountRenameDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    var mountDuplicateDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val moreAnchor = rememberGlassPopupAnchor()
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var mountUpdateConfirm by remember { mutableStateOf(false) }
    var showLoadConfirm by remember { mutableStateOf(false) }
    var mountLoadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var mountDeleteConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var snackbarHostState by remember { mutableStateOf<SnackbarHostState?>(null) }
    val updatedStr = stringResource(R.string.action_updated)
    val exportLabel = stringResource(R.string.preset_export)
    val exportSuccessStr = stringResource(R.string.preset_export_success)
    val exportFailedStr = stringResource(R.string.preset_export_failed)
    val shareLabel = stringResource(R.string.preset_share)
    val shareFailedStr = stringResource(R.string.preset_share_failed)
    val duplicateLabel = stringResource(R.string.preset_duplicate)
    val duplicatedStr = stringResource(R.string.preset_duplicated)
    val compareLabel = stringResource(R.string.preset_compare)
    val copySuffixStr = stringResource(R.string.preset_copy_suffix)

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val targetId = displayPreset?.id ?: return@rememberLauncherForActivityResult
            if (uri == null) return@rememberLauncherForActivityResult
            onExport(targetId, uri) { ok ->
                scope.showViperSnackbar(
                    snackbarHostState,
                    if (ok) exportSuccessStr else exportFailedStr,
                )
            }
        }

    val moreEntries =
        remember(displayPreset?.id, displayPreset?.name, exportLabel, shareLabel, duplicateLabel, compareLabel, shareFailedStr) {
            val active = displayPreset ?: return@remember emptyList()
            listOf(
                DropdownEntry(
                    items =
                        listOf(
                            DropdownItem(
                                text = compareLabel,
                                onClick = {
                                    showMoreMenu = false
                                    onCompare(active.id)
                                },
                            ),
                            DropdownItem(
                                text = exportLabel,
                                onClick = {
                                    showMoreMenu = false
                                    val safeName =
                                        active.name
                                            .trim()
                                            .replace(Regex("""[\\/:*?"<>|]"""), "_")
                                            .ifBlank { "preset" }
                                    exportLauncher.launch("$safeName.v2.json")
                                },
                            ),
                            DropdownItem(
                                text = shareLabel,
                                onClick = {
                                    showMoreMenu = false
                                    onShare(active.id) { uri, name ->
                                        if (uri == null) {
                                            scope.showViperSnackbar(snackbarHostState, shareFailedStr)
                                            return@onShare
                                        }
                                        val shareIntent =
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, name ?: active.name)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(shareIntent, shareLabel))
                                        }.onFailure {
                                            scope.showViperSnackbar(snackbarHostState, shareFailedStr)
                                        }
                                    }
                                },
                            ),
                            DropdownItem(
                                text = duplicateLabel,
                                onClick = {
                                    showMoreMenu = false
                                    mountDuplicateDialog = true
                                    showDuplicateDialog = true
                                },
                            ),
                        ),
                ),
            )
        }

    ViperGlassScaffold(
        title = displayPreset?.name ?: stringResource(R.string.menu_presets),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        actions = {
            if (displayPreset != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                    ViperTopBarIconButton(
                        symbol = MiuixIcons.Symbol.Edit,
                        contentDescription = stringResource(R.string.action_rename),
                        onClick = {
                            mountRenameDialog = true
                            showRenameDialog = true
                        },
                    )
                    GlassIconButton(
                        onClick = { showMoreMenu = !showMoreMenu },
                        inheritTopBarMaterial = true,
                        modifier =
                            Modifier
                                .semantics { role = Role.Button }
                                .glassPopupAnchor(
                                    anchor = moreAnchor,
                                    cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                    floating = listState.canScrollBackward,
                                ),
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.More,
                            contentDescription = stringResource(R.string.cloud_more_actions),
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier =
                                Modifier
                                    .size(UiDimens.GlassTopBarIcon)
                                    .glassPopupAnchorContent(moreAnchor),
                        )
                    }
                }
            }
        },
        overlay = { overlayBackdrop ->
            val currentSnackbarHost = LocalViperSnackbarHostState.current
            LaunchedEffect(currentSnackbarHost) {
                snackbarHostState = currentSnackbarHost
            }
            val pendingSnackbarMsg = pendingSnackbarRes?.let { stringResource(it) }
            LaunchedEffect(currentSnackbarHost, pendingSnackbarRes) {
                if (pendingSnackbarMsg != null) {
                    scope.showViperSnackbar(currentSnackbarHost, pendingSnackbarMsg)
                    onSnackbarConsumed()
                }
            }
            GlassIconDropdownMenu(
                show = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
                anchor = moreAnchor,
                anchorContent = {
                    Symbol(
                        symbol = MiuixIcons.Symbol.More,
                        contentDescription = null,
                        weight = SymbolWeights.Medium,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                    )
                },
                entries = moreEntries,
                backdrop = overlayBackdrop,
                collapseOnSelection = true,
            )
        },
        dialogs = {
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

                if (mountDuplicateDialog) {
                    InputDialog(
                        title = stringResource(R.string.preset_duplicate_title),
                        initialValue = "${dialogPreset.name} ($copySuffixStr)",
                        confirmLabel = stringResource(R.string.preset_duplicate),
                        onConfirm = { name ->
                            onDuplicate(dialogPreset.id, name) {
                                scope.showViperSnackbar(snackbarHostState, duplicatedStr)
                            }
                            showDuplicateDialog = false
                        },
                        onDismiss = { showDuplicateDialog = false },
                        placeholder = stringResource(R.string.preset_name_hint),
                        show = showDuplicateDialog,
                        onDismissFinished = {
                            if (!showDuplicateDialog) mountDuplicateDialog = false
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

        val activePreset = displayPreset
        val inspection =
            remember(
                activePreset?.id,
                activePreset?.updatedAt,
                activePreset?.settingsJson,
                vdcFiles,
                kernelFiles,
            ) {
                activePreset?.let { inspectPreset(it, vdcFiles, kernelFiles) }
            }
        val showEqCard =
            inspection != null &&
                !inspection.parseFailed &&
                (inspection.eqEnabled || inspection.eqBands.any { abs(it) >= 0.05f })
        val categoryGroups =
            remember(inspection) {
                if (inspection == null) {
                    emptyList()
                } else {
                    signalStages.mapNotNull { stage ->
                        val entries = inspection.activeEntries.filter { it.category == stage }
                        if (entries.isEmpty()) null else stage to entries
                    }
                }
            }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = null,
                modifier = scrollModifier,
            ) {
                if (activePreset == null || inspection == null) {
                    centeredEmptyItem(R.string.preset_empty)
                } else {
                    if (isWideWindow) {
                        item(key = "preset_detail_wide", contentType = "detail_wide") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
                                ) {
                                    PresetDetailCard(
                                        preset = activePreset,
                                        inspection = inspection,
                                        isActive = isActive,
                                        onLoad = {
                                            mountLoadConfirm = true
                                            showLoadConfirm = true
                                        },
                                        onUpdate = {
                                            mountUpdateConfirm = true
                                            showUpdateConfirm = true
                                        },
                                        onToggleFavorite = {
                                            onToggleFavorite(activePreset.id, !activePreset.isFavorite)
                                        },
                                        onDelete = {
                                            mountDeleteConfirm = true
                                            showDeleteConfirm = true
                                        },
                                    )
                                    if (inspection.requiredAssets.isNotEmpty()) {
                                        PresetRequiredAssetsCard(assets = inspection.requiredAssets)
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
                                ) {
                                    when {
                                        inspection.parseFailed -> {
                                            PresetInfoNoteCard(
                                                message = stringResource(R.string.preset_detail_parse_failed),
                                                isError = true,
                                            )
                                        }

                                        !showEqCard && categoryGroups.isEmpty() -> {
                                            PresetInfoNoteCard(
                                                message = stringResource(R.string.preset_detail_no_active_effects),
                                            )
                                        }

                                        else -> {
                                            if (showEqCard) {
                                                PresetEqPreviewCard(inspection = inspection)
                                            }
                                            categoryGroups.forEach { (stage, entries) ->
                                                PresetCategoryEffectsCard(
                                                    titleRes = stage.labelRes,
                                                    entries = entries,
                                                    state = inspection.state,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "preset_detail", contentType = "detail_card") {
                            PresetDetailCard(
                                preset = activePreset,
                                inspection = inspection,
                                isActive = isActive,
                                onLoad = {
                                    mountLoadConfirm = true
                                    showLoadConfirm = true
                                },
                                onUpdate = {
                                    mountUpdateConfirm = true
                                    showUpdateConfirm = true
                                },
                                onToggleFavorite = {
                                    onToggleFavorite(activePreset.id, !activePreset.isFavorite)
                                },
                                onDelete = {
                                    mountDeleteConfirm = true
                                    showDeleteConfirm = true
                                },
                            )
                        }

                        if (inspection.parseFailed) {
                            item(key = "preset_parse_failed", contentType = "info_note") {
                                Spacer(modifier = Modifier.height(UiDimens.Large))
                                PresetInfoNoteCard(
                                    message = stringResource(R.string.preset_detail_parse_failed),
                                    isError = true,
                                )
                            }
                        } else {
                            if (inspection.requiredAssets.isNotEmpty()) {
                                item(key = "preset_required_assets", contentType = "assets_card") {
                                    PresetRequiredAssetsCard(assets = inspection.requiredAssets)
                                }
                            }
                            if (showEqCard) {
                                item(key = "preset_eq_preview", contentType = "eq_card") {
                                    PresetEqPreviewCard(inspection = inspection)
                                }
                            }
                            if (categoryGroups.isEmpty()) {
                                item(key = "preset_no_effects", contentType = "info_note") {
                                    Spacer(modifier = Modifier.height(UiDimens.Large))
                                    PresetInfoNoteCard(
                                        message = stringResource(R.string.preset_detail_no_active_effects),
                                    )
                                }
                            } else {
                                categoryGroups.forEach { (stage, entries) ->
                                    item(key = "preset_stage_${stage.name}", contentType = "stage_card") {
                                        PresetCategoryEffectsCard(
                                            titleRes = stage.labelRes,
                                            entries = entries,
                                            state = inspection.state,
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
private fun PresetDetailCard(
    preset: Preset,
    inspection: PresetInspection,
    isActive: Boolean,
    onLoad: () -> Unit,
    onUpdate: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val formatter = remember(locale) { SimpleDateFormat("yyyy-MM-dd HH:mm", locale) }
    val semanticColors = ViperThemeTokens.semanticColors

    DialogCard {
        if (isActive) {
            BasicComponent(
                title = stringResource(R.string.home_last_loaded),
                endActions = {
                    ViperCompactTag(
                        text = stringResource(R.string.status_active),
                        containerColor = semanticColors.statusActiveGreen.copy(alpha = 0.14f),
                        contentColor = semanticColors.statusActiveGreen,
                    )
                },
            )
            RowDivider()
        }
        if (!inspection.parseFailed) {
            InfoRow(
                label = stringResource(R.string.preset_label_effects),
                value = stringResource(R.string.preset_effects_count, inspection.activeEffectCount),
            )
            RowDivider()
            inspection.schemaLabel?.let { schema ->
                InfoRow(
                    label = stringResource(R.string.preset_label_schema),
                    value = schema,
                )
                RowDivider()
            }
        }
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
                symbol = MiuixIcons.Symbol.Import,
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
                symbol = if (preset.isFavorite) MiuixIcons.Symbol.FavoritesFill else MiuixIcons.Symbol.Favorites,
                label =
                    stringResource(
                        if (preset.isFavorite) R.string.preset_favorite_remove else R.string.preset_favorite_add,
                    ),
                onClick = onToggleFavorite,
                tint = if (preset.isFavorite) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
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
