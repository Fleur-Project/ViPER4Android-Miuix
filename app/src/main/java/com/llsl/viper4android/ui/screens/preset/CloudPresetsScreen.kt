package com.llsl.viper4android.ui.screens.preset

import android.content.Context
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.data.remote.CloudBatchCompanionSummary
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.ui.components.AlphabetFastScroller
import com.llsl.viper4android.ui.components.AlphabetIndexData
import com.llsl.viper4android.ui.components.AlphabetScrollerContentEndReserve
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.buildAlphabetIndex
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.components.viperPageScroll
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import java.text.Collator

private const val CLOUD_PAGE_COUNT = 3
private const val MIN_ITEMS_FOR_FAST_SCROLLER = 8
private const val MAX_BATCH_PREVIEW_COMPANIONS = 4

private sealed interface CloudActiveOverlay {
    val sessionId: Long

    data class PresetAction(
        override val sessionId: Long,
        val item: CloudRepoItem,
        val installed: Boolean,
    ) : CloudActiveOverlay

    data class OverwriteConfirm(
        override val sessionId: Long,
        val item: CloudRepoItem,
    ) : CloudActiveOverlay

    data class BatchConfirm(
        override val sessionId: Long,
        val draft: CloudBatchConfirmDraft,
    ) : CloudActiveOverlay
}

@Stable
private class CloudTabCoordinator(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    var selectedTab by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null
    private var generation = 0

    fun select(target: Int) {
        if (target !in 0 until pagerState.pageCount) return
        if (target == selectedTab && !isNavigating) return

        val token = ++generation
        navJob?.cancel()
        selectedTab = target
        isNavigating = true
        navJob =
            scope.launch {
                try {
                    pagerState.scrollToPage(target)
                } finally {
                    if (token == generation) {
                        isNavigating = false
                        selectedTab = pagerState.currentPage
                        navJob = null
                    }
                }
            }
    }

    fun cancelAndSync() {
        ++generation
        navJob?.cancel()
        navJob = null
        isNavigating = false
        selectedTab = pagerState.currentPage
    }

    fun syncFromPager() {
        if (!isNavigating && selectedTab != pagerState.currentPage) {
            selectedTab = pagerState.currentPage
        }
    }
}

@Composable
fun CloudPresetsScreen(
    onLocalFilesChanged: () -> Unit,
    onApplyPreset: (Long) -> Unit,
    onBack: () -> Unit,
    viewModel: CloudPresetsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val semanticColors = ViperThemeTokens.semanticColors

    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val downloadingPaths by viewModel.downloadingPaths.collectAsStateWithLifecycle()
    val selectedPaths by viewModel.selectedPaths.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val batchProgress by viewModel.batchProgress.collectAsStateWithLifecycle()
    val installedPresets by viewModel.installedPresetNames.collectAsStateWithLifecycle()
    val installedDdcs by viewModel.installedDdcNames.collectAsStateWithLifecycle()
    val installedKernels by viewModel.installedKernelNames.collectAsStateWithLifecycle()
    val presetPreviewState by viewModel.presetPreviewState.collectAsStateWithLifecycle()
    val batchPreviewState by viewModel.batchPreviewState.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(pageCount = { CLOUD_PAGE_COUNT })
    val tabCoordinator = remember(pagerState, scope) { CloudTabCoordinator(pagerState, scope) }
    LaunchedEffect(pagerState.currentPage) {
        tabCoordinator.syncFromPager()
    }

    var searchExpanded by remember { mutableStateOf(false) }
    val searchBarAlpha = rememberGlassSearchBarAlpha(searchExpanded)
    var showMoreMenu by remember { mutableStateOf(false) }
    val moreAnchor = rememberGlassPopupAnchor()

    var activeOverlay by remember { mutableStateOf<CloudActiveOverlay?>(null) }
    var retainedOverlay by remember { mutableStateOf<CloudActiveOverlay?>(null) }
    var nextOverlaySessionId by remember { mutableLongStateOf(0L) }

    fun openOverlay(create: (Long) -> CloudActiveOverlay) {
        val next = create(++nextOverlaySessionId)
        activeOverlay = next
        retainedOverlay = next
    }

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled = isSelectionMode && !searchExpanded && activeOverlay == null,
        onBackCompleted = {
            if (batchProgress != null) {
                viewModel.cancelBatchDownload()
            } else {
                viewModel.clearSelection()
            }
        },
    )

    val listStates =
        remember {
            List(CLOUD_PAGE_COUNT) { LazyListState() }
        }
    val presetsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val ddcScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val kernelsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val scrollBehaviors =
        remember(presetsScrollBehavior, ddcScrollBehavior, kernelsScrollBehavior) {
            listOf(presetsScrollBehavior, ddcScrollBehavior, kernelsScrollBehavior)
        }
    val activeScrollBehavior = scrollBehaviors[tabCoordinator.selectedTab]

    val readyCatalog = (catalogState as? CloudCatalogUiState.Ready)?.catalog
    LaunchedEffect(readyCatalog) {
        if (readyCatalog == null) {
            searchExpanded = false
            showMoreMenu = false
        }
    }
    LaunchedEffect(searchExpanded, isSelectionMode, activeOverlay) {
        if (searchExpanded || isSelectionMode || activeOverlay != null) {
            showMoreMenu = false
        }
    }

    val isContentScrolled by remember(readyCatalog, tabCoordinator, listStates, scrollBehaviors) {
        derivedStateOf {
            val page = tabCoordinator.selectedTab
            readyCatalog != null &&
                (listStates[page].canScrollBackward || scrollBehaviors[page].state.overscrollOffset < -1f)
        }
    }

    val locale = LocalLocale.current.platformLocale
    val itemComparator =
        remember(locale) {
            val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
            compareBy<CloudRepoItem, String>(collator) { it.displayName }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }
        }

    val activeKind = CloudResourceKind.entries[tabCoordinator.selectedTab]
    val activeRawItems =
        remember(readyCatalog, activeKind) {
            when (activeKind) {
                CloudResourceKind.PRESET -> readyCatalog?.presets.orEmpty()
                CloudResourceKind.DDC -> readyCatalog?.ddcs.orEmpty()
                CloudResourceKind.KERNEL -> readyCatalog?.kernels.orEmpty()
            }
        }

    val presetsTabLabel = stringResource(R.string.cloud_tab_presets)
    val ddcTabLabel = stringResource(R.string.cloud_tab_ddc)
    val kernelsTabLabel = stringResource(R.string.cloud_tab_kernels)
    val tabLabels =
        remember(presetsTabLabel, ddcTabLabel, kernelsTabLabel) {
            listOf(presetsTabLabel, ddcTabLabel, kernelsTabLabel)
        }
    val pullText = stringResource(R.string.cloud_refresh_pull)
    val releaseText = stringResource(R.string.cloud_refresh_release)
    val progressText = stringResource(R.string.cloud_refresh_progress)
    val doneText = stringResource(R.string.cloud_refresh_done)
    val refreshTexts =
        remember(pullText, releaseText, progressText, doneText) {
            listOf(pullText, releaseText, progressText, doneText)
        }

    val pagerFlingBehavior =
        PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )

    val selectedItemsLookup =
        remember(readyCatalog) {
            readyCatalog?.itemByPath.orEmpty()
        }
    val selectedStats by remember(selectedPaths, selectedItemsLookup) {
        derivedStateOf {
            var bytes = 0L
            var presetCount = 0
            var ddcCount = 0
            var kernelCount = 0
            for (path in selectedPaths) {
                val item = selectedItemsLookup[path] ?: continue
                bytes += item.sizeBytes
                when (item.kind) {
                    CloudResourceKind.PRESET -> presetCount++
                    CloudResourceKind.DDC -> ddcCount++
                    CloudResourceKind.KERNEL -> kernelCount++
                }
            }
            Triple(bytes, presetCount > 0, intArrayOf(presetCount, ddcCount, kernelCount))
        }
    }
    var isPreparingBatch by remember { mutableStateOf(false) }

    fun handleItemClick(
        item: CloudRepoItem,
        installed: Boolean,
        fromSearch: Boolean,
    ) {
        when {
            isSelectionMode -> {
                if (batchProgress == null) {
                    viewModel.toggleSelection(item.path)
                }
            }

            item.kind == CloudResourceKind.PRESET -> {
                if (fromSearch) searchExpanded = false
                openOverlay { sessionId -> CloudActiveOverlay.PresetAction(sessionId, item, installed) }
                viewModel.inspectPreset(item)
            }

            installed -> {
                if (fromSearch) searchExpanded = false
                openOverlay { sessionId -> CloudActiveOverlay.OverwriteConfirm(sessionId, item) }
            }

            else -> {
                if (fromSearch) searchExpanded = false
                viewModel.downloadSingle(item, onLocalFilesChanged)
            }
        }
    }

    fun handleItemLongClick(item: CloudRepoItem) {
        if (batchProgress != null) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (isSelectionMode) {
            viewModel.toggleSelection(item.path)
        } else {
            viewModel.enterSelectionMode(item.path)
        }
    }

    val multiSelectLabel = stringResource(R.string.cloud_action_multi_select)
    val refreshLabel = stringResource(R.string.cloud_action_refresh)
    val hasActiveItems = activeRawItems.isNotEmpty()
    val moreEntries =
        remember(hasActiveItems, multiSelectLabel, refreshLabel) {
            listOf(
                DropdownEntry(
                    items =
                        buildList {
                            if (hasActiveItems) {
                                add(
                                    DropdownItem(
                                        text = multiSelectLabel,
                                        onClick = { viewModel.enterSelectionMode() },
                                    ),
                                )
                            }
                            add(
                                DropdownItem(
                                    text = refreshLabel,
                                    onClick = { viewModel.loadCatalog(forceRefresh = true) },
                                ),
                            )
                        },
                ),
            )
        }

    ViperGlassScaffold(
        title =
            if (isSelectionMode) {
                stringResource(R.string.cloud_selection_title)
            } else {
                stringResource(R.string.cloud_presets_title)
            },
        expandable = false,
        isContentScrolled = isContentScrolled,
        topBarContentModifier =
            Modifier
                .glassSearchBarTransition(searchExpanded) { searchBarAlpha.value }
                .then(if (searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
        topBarBackgroundAlpha = { searchBarAlpha.value },
        scrollBehavior = activeScrollBehavior,
        navigationIcon = {
            if (isSelectionMode) {
                val isCancelling = batchProgress?.isCancelling == true
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription =
                        stringResource(
                            if (isCancelling) R.string.cloud_cancelling else android.R.string.cancel,
                        ),
                    enabled = !isCancelling,
                    onClick = {
                        if (batchProgress != null) {
                            viewModel.cancelBatchDownload()
                        } else {
                            viewModel.clearSelection()
                        }
                    },
                )
            } else {
                MiuixBackButton(onClick = onBack)
            }
        },
        actions = {
            if (readyCatalog != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                    if (isSelectionMode) {
                        if (batchProgress == null && hasActiveItems) {
                            ViperTopBarIconButton(
                                symbol = MiuixIcons.Symbol.Search,
                                contentDescription = stringResource(R.string.cloud_search_desc),
                                onClick = { searchExpanded = true },
                            )
                            ViperTopBarIconButton(
                                symbol = MiuixIcons.Symbol.SelectAll,
                                contentDescription = stringResource(R.string.cloud_action_select_all),
                                onClick = {
                                    viewModel.toggleSelectAllVisible(activeRawItems.map { it.path })
                                },
                            )
                        }
                    } else {
                        if (hasActiveItems) {
                            ViperTopBarIconButton(
                                symbol = MiuixIcons.Symbol.Search,
                                contentDescription = stringResource(R.string.cloud_search_desc),
                                onClick = { searchExpanded = true },
                            )
                        }
                        GlassIconButton(
                            onClick = { showMoreMenu = !showMoreMenu },
                            inheritTopBarMaterial = true,
                            modifier =
                                Modifier
                                    .semantics { role = Role.Button }
                                    .glassPopupAnchor(
                                        anchor = moreAnchor,
                                        cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                        floating = isContentScrolled,
                                    ),
                        ) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.More,
                                contentDescription = stringResource(R.string.cloud_more_actions),
                                weight = SymbolWeights.Medium,
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(UiDimens.IconLarge).glassPopupAnchorContent(moreAnchor),
                            )
                        }
                    }
                }
            }
        },
        topBarBottomContent = { contentBackdrop ->
            if (catalogState !is CloudCatalogUiState.Error) {
                GlassTabRow(
                    tabs = tabLabels,
                    selectedIndex = tabCoordinator.selectedTab,
                    onSelect = tabCoordinator::select,
                    backdrop = contentBackdrop,
                    surfaceAlpha = if (isContentScrolled) 1f else 0f,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = UiDimens.Large)
                            .padding(top = UiDimens.Compact, bottom = UiDimens.Large),
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = (!searchExpanded && isSelectionMode) || batchProgress != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                val kindCounts = selectedStats.third
                val activeCategoryBreakdown =
                    remember(kindCounts, tabLabels) {
                        val parts =
                            tabLabels.indices.mapNotNull { idx ->
                                val count = kindCounts[idx]
                                if (count > 0) "${tabLabels[idx]} $count" else null
                            }
                        if (parts.size > 1) parts.joinToString(" · ") else null
                    }
                CloudSelectionBottomBar(
                    selectedCount = selectedPaths.size,
                    selectedBytes = selectedStats.first,
                    selectedHasPresets = selectedStats.second,
                    categoryBreakdown = activeCategoryBreakdown,
                    batchProgress = batchProgress,
                    onClearSelection = viewModel::clearSelectedPaths,
                    onCancelBatch = viewModel::cancelBatchDownload,
                    onDownloadBatch = {
                        if (isPreparingBatch || batchProgress != null || activeOverlay != null) return@CloudSelectionBottomBar
                        isPreparingBatch = true
                        scope.launch {
                            try {
                                val draft = viewModel.buildBatchConfirmDraft() ?: return@launch
                                openOverlay { sessionId ->
                                    CloudActiveOverlay.BatchConfirm(sessionId = sessionId, draft = draft)
                                }
                                viewModel.inspectBatchSelection()
                            } finally {
                                isPreparingBatch = false
                            }
                        }
                    },
                )
            }
        },
        dialogs = {
            when (val currentOverlay = retainedOverlay) {
                is CloudActiveOverlay.PresetAction -> {
                    CloudPresetActionDialog(
                        item = currentOverlay.item,
                        installed = currentOverlay.installed,
                        previewState = presetPreviewState,
                        show = activeOverlay == currentOverlay,
                        onDownloadAndApply = {
                            activeOverlay = null
                            viewModel.downloadSingle(
                                item = currentOverlay.item,
                                onLocalFilesChanged = onLocalFilesChanged,
                                applyAfterDownload = true,
                                onApplyPreset = onApplyPreset,
                            )
                        },
                        onDownloadOnly = {
                            activeOverlay = null
                            viewModel.downloadSingle(
                                item = currentOverlay.item,
                                onLocalFilesChanged = onLocalFilesChanged,
                            )
                        },
                        onDismiss = { activeOverlay = null },
                        onDismissFinished = {
                            if (activeOverlay?.sessionId != currentOverlay.sessionId) {
                                if (retainedOverlay?.sessionId == currentOverlay.sessionId) {
                                    retainedOverlay = null
                                }
                                viewModel.clearPresetPreview()
                            }
                        },
                    )
                }

                is CloudActiveOverlay.OverwriteConfirm -> {
                    ConfirmDialog(
                        title = stringResource(R.string.cloud_overwrite_title),
                        body =
                            stringResource(
                                R.string.cloud_overwrite_confirm,
                                currentOverlay.item.displayName,
                            ),
                        confirmLabel = stringResource(R.string.cloud_action_download),
                        onConfirm = {
                            activeOverlay = null
                            viewModel.downloadSingle(currentOverlay.item, onLocalFilesChanged)
                        },
                        onDismiss = { activeOverlay = null },
                        show = activeOverlay == currentOverlay,
                        onDismissFinished = {
                            if (activeOverlay?.sessionId != currentOverlay.sessionId &&
                                retainedOverlay?.sessionId == currentOverlay.sessionId
                            ) {
                                retainedOverlay = null
                            }
                        },
                    )
                }

                is CloudActiveOverlay.BatchConfirm -> {
                    CloudBatchConfirmDialog(
                        draft = currentOverlay.draft,
                        previewState = batchPreviewState,
                        show = activeOverlay == currentOverlay,
                        onConfirm = { estimatedTotalBytes ->
                            activeOverlay = null
                            viewModel.downloadSelected(
                                onLocalFilesChanged = onLocalFilesChanged,
                                estimatedTotalBytes = estimatedTotalBytes,
                            )
                        },
                        onDismiss = { activeOverlay = null },
                        onDismissFinished = {
                            if (activeOverlay?.sessionId != currentOverlay.sessionId) {
                                if (retainedOverlay?.sessionId == currentOverlay.sessionId) {
                                    retainedOverlay = null
                                }
                                viewModel.clearBatchPreview()
                            }
                        },
                    )
                }

                null -> Unit
            }
        },
        overlay = { overlayBackdrop ->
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
                        modifier = Modifier.size(UiDimens.IconLarge),
                    )
                },
                entries = moreEntries,
                backdrop = overlayBackdrop,
                collapseOnSelection = true,
            )
            ViperSearchOverlay(
                expanded = searchExpanded,
                label = stringResource(R.string.cloud_search_category_hint, activeKind.localizedLabel()),
                onDismissRequest = { searchExpanded = false },
            ) { searchPadding, searchModifier, searchListState, query ->
                val filtered =
                    remember(activeRawItems, query, itemComparator) {
                        val matched =
                            if (query.isEmpty()) {
                                activeRawItems
                            } else {
                                activeRawItems.filter { it.displayName.contains(query, ignoreCase = true) }
                            }
                        matched.sortedWith(itemComparator)
                    }
                LazyColumn(
                    state = searchListState,
                    contentPadding = searchPadding,
                    overscrollEffect = null,
                    modifier = searchModifier,
                ) {
                    if (filtered.isEmpty()) {
                        centeredEmptyItem(R.string.cloud_empty)
                    } else {
                        cloudRepoItems(
                            items = filtered,
                            context = context,
                            isSelectionMode = isSelectionMode,
                            selectedPaths = selectedPaths,
                            downloadingPaths = downloadingPaths,
                            installedPresets = installedPresets,
                            installedDdcs = installedDdcs,
                            installedKernels = installedKernels,
                            semanticSuccessColor = semanticColors.statusActiveGreen,
                            onItemClick = { item, installed ->
                                handleItemClick(item, installed, fromSearch = true)
                            },
                            onItemLongClick = ::handleItemLongClick,
                        )
                    }
                }
            }
        },
    ) { paddingValues, scrollModifier ->
        val snackbarHostState = LocalViperSnackbarHostState.current
        val resources = LocalResources.current
        LaunchedEffect(viewModel, snackbarHostState, resources) {
            viewModel.events.collect { event ->
                val message =
                    when (event) {
                        is CloudUiEvent.SingleDownloaded -> {
                            val sizeLabel = Formatter.formatShortFileSize(context, event.totalDownloadedBytes)
                            val assetsLabel = event.companionNames.joinToString(", ")
                            when {
                                event.applyFailed ->
                                    resources.getString(R.string.cloud_downloaded_apply_failed, event.name, sizeLabel)

                                event.applied && event.companionNames.isNotEmpty() ->
                                    resources.getString(
                                        R.string.cloud_downloaded_applied_companions,
                                        event.name,
                                        sizeLabel,
                                        assetsLabel,
                                    )

                                event.applied ->
                                    resources.getString(R.string.cloud_downloaded_applied, event.name, sizeLabel)

                                event.companionNames.isNotEmpty() ->
                                    resources.getString(
                                        R.string.cloud_downloaded_with_companions,
                                        event.name,
                                        sizeLabel,
                                        assetsLabel,
                                    )

                                else ->
                                    resources.getString(R.string.cloud_downloaded_single, event.name, sizeLabel)
                            }
                        }

                        is CloudUiEvent.BatchFinished -> {
                            val summary = event.summary
                            val sizeLabel = Formatter.formatShortFileSize(context, summary.totalDownloadedBytes)
                            when {
                                summary.succeededCount == 0 && summary.failedCount > 0 ->
                                    resources.getString(R.string.cloud_batch_all_failed, summary.requestedCount)

                                summary.failedCount > 0 ->
                                    resources.getString(
                                        R.string.cloud_batch_partial_failed,
                                        summary.succeededCount,
                                        summary.requestedCount,
                                        sizeLabel,
                                        summary.failedCount,
                                    )

                                summary.companionCount > 0 ->
                                    resources.getString(
                                        R.string.cloud_batch_done_companions,
                                        summary.succeededCount,
                                        summary.requestedCount,
                                        sizeLabel,
                                        summary.companionCount,
                                    )

                                else ->
                                    resources.getString(
                                        R.string.cloud_batch_done,
                                        summary.succeededCount,
                                        summary.requestedCount,
                                        sizeLabel,
                                    )
                            }
                        }

                        is CloudUiEvent.BatchCancelled -> {
                            resources.getString(R.string.cloud_batch_cancelled, event.completed, event.total)
                        }

                        is CloudUiEvent.RefreshFailed -> {
                            resources.getString(R.string.cloud_refresh_failed, event.detail)
                        }

                        is CloudUiEvent.Error -> {
                            val detail = event.detail ?: resources.getString(R.string.cloud_download_failed_generic)
                            resources.getString(R.string.cloud_download_failed, event.name, detail)
                        }
                    }
                val duration =
                    if (event is CloudUiEvent.Error ||
                        event is CloudUiEvent.RefreshFailed ||
                        event is CloudUiEvent.BatchFinished
                    ) {
                        SnackbarDuration.Long
                    } else {
                        SnackbarDuration.Short
                    }
                scope.showViperSnackbar(snackbarHostState, message, duration = duration)
            }
        }

        val layoutDirection = LocalLayoutDirection.current
        val horizontalStart = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard
        val horizontalEnd = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard
        val baseListPadding =
            PaddingValues(
                start = horizontalStart,
                end = horizontalEnd,
                top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        when (val state = catalogState) {
            is CloudCatalogUiState.Error -> {
                LazyColumn(
                    contentPadding = baseListPadding,
                    overscrollEffect = null,
                    modifier = scrollModifier,
                ) {
                    item(key = "cloud_error", contentType = "cloud_error") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
                            ) {
                                Text(
                                    text = stringResource(R.string.cloud_load_failed, state.message),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    textAlign = TextAlign.Center,
                                )
                                val primaryColors = ButtonDefaults.buttonColorsPrimary()
                                Button(
                                    onClick = { viewModel.loadCatalog(forceRefresh = true) },
                                    colors = primaryColors,
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_retry),
                                        style = MiuixTheme.textStyles.button,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CloudCatalogUiState.Loading,
            is CloudCatalogUiState.Ready,
            -> {
                PullToRefresh(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        if (readyCatalog != null) {
                            viewModel.loadCatalog(forceRefresh = true)
                        }
                    },
                    contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                    topAppBarScrollBehavior = null,
                    refreshTexts = refreshTexts,
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 0,
                        userScrollEnabled = false,
                        overscrollEffect = null,
                        flingBehavior = pagerFlingBehavior,
                        pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .pagerGestureOverride(
                                    pagerState = pagerState,
                                    flingBehavior = pagerFlingBehavior,
                                    enabled = !searchExpanded,
                                    onTriggered = { tabCoordinator.cancelAndSync() },
                                ).then(if (searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    ) { pageIndex ->
                        val pageScrollBehavior = scrollBehaviors[pageIndex]
                        when (state) {
                            CloudCatalogUiState.Loading -> {
                                LazyColumn(
                                    state = listStates[pageIndex],
                                    contentPadding = baseListPadding,
                                    overscrollEffect = null,
                                    modifier = Modifier.viperPageScroll(pageScrollBehavior),
                                ) {
                                    centeredLoadingItem(R.string.cloud_loading)
                                }
                            }

                            is CloudCatalogUiState.Ready -> {
                                val catalog = state.catalog
                                val pageKind = CloudResourceKind.entries[pageIndex]
                                val rawItems =
                                    remember(catalog, pageKind) {
                                        when (pageKind) {
                                            CloudResourceKind.PRESET -> catalog.presets
                                            CloudResourceKind.DDC -> catalog.ddcs
                                            CloudResourceKind.KERNEL -> catalog.kernels
                                        }
                                    }
                                val indexed =
                                    remember(rawItems, itemComparator) {
                                        buildAlphabetIndex(
                                            items = rawItems,
                                            comparator = itemComparator,
                                            nameSelector = { it.displayName },
                                        )
                                    }
                                CloudResourcePage(
                                    indexed = indexed,
                                    staleError = state.staleError,
                                    listState = listStates[pageIndex],
                                    contentPadding = baseListPadding,
                                    isSelectionMode = isSelectionMode,
                                    selectedPaths = selectedPaths,
                                    downloadingPaths = downloadingPaths,
                                    installedPresets = installedPresets,
                                    installedDdcs = installedDdcs,
                                    installedKernels = installedKernels,
                                    onJumpScroll = { isAtTop ->
                                        if (isAtTop) {
                                            pageScrollBehavior.state.contentOffset = 0f
                                        }
                                    },
                                    onItemClick = { item, installed ->
                                        handleItemClick(item, installed, fromSearch = false)
                                    },
                                    onItemLongClick = ::handleItemLongClick,
                                    semanticErrorColor = semanticColors.logLevelError,
                                    semanticSuccessColor = semanticColors.statusActiveGreen,
                                    modifier = Modifier.viperPageScroll(pageScrollBehavior),
                                )
                            }

                            is CloudCatalogUiState.Error -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudResourcePage(
    indexed: AlphabetIndexData<CloudRepoItem>,
    staleError: String?,
    listState: LazyListState,
    contentPadding: PaddingValues,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    downloadingPaths: Set<String>,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
    onJumpScroll: (isAtTop: Boolean) -> Unit,
    onItemClick: (CloudRepoItem, Boolean) -> Unit,
    onItemLongClick: (CloudRepoItem) -> Unit,
    semanticErrorColor: Color,
    semanticSuccessColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val items = indexed.sortedItems
    val showFastScroller by remember(items, listState) {
        derivedStateOf {
            items.size >= MIN_ITEMS_FOR_FAST_SCROLLER &&
                (listState.canScrollForward || listState.canScrollBackward)
        }
    }
    val effectivePadding =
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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = effectivePadding,
            overscrollEffect = null,
            modifier = modifier,
        ) {
            if (staleError != null) {
                item(key = "cloud_stale_warning", contentType = "cloud_stale_warning") {
                    Card(
                        insideMargin = PaddingValues(UiDimens.Large),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = UiDimens.Medium),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Info,
                                contentDescription = null,
                                weight = SymbolWeights.Medium,
                                tint = semanticErrorColor,
                                modifier = Modifier.size(UiDimens.IconMedium),
                            )
                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                            Text(
                                text = stringResource(R.string.cloud_cached_warning, staleError),
                                style = MiuixTheme.textStyles.footnote1,
                                color = semanticErrorColor,
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                centeredEmptyItem(R.string.cloud_empty)
            } else {
                cloudRepoItems(
                    items = items,
                    context = context,
                    isSelectionMode = isSelectionMode,
                    selectedPaths = selectedPaths,
                    downloadingPaths = downloadingPaths,
                    installedPresets = installedPresets,
                    installedDdcs = installedDdcs,
                    installedKernels = installedKernels,
                    semanticSuccessColor = semanticSuccessColor,
                    onItemClick = onItemClick,
                    onItemLongClick = onItemLongClick,
                )
            }
        }
        if (showFastScroller) {
            AlphabetFastScroller(
                listState = listState,
                sectionFirstIndex = indexed.sectionFirstIndex,
                indexToSection = indexed.indexToSection,
                contentPadding = contentPadding,
                headerCount = if (staleError != null) 1 else 0,
                onJumpScroll = onJumpScroll,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

private fun LazyListScope.cloudRepoItems(
    items: List<CloudRepoItem>,
    context: Context,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    downloadingPaths: Set<String>,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
    semanticSuccessColor: Color,
    onItemClick: (CloudRepoItem, Boolean) -> Unit,
    onItemLongClick: (CloudRepoItem) -> Unit,
) {
    itemsIndexed(
        items = items,
        key = { _, item -> item.path },
        contentType = { _, _ -> "cloud_repo_item" },
    ) { index, item ->
        val isLast = index == items.lastIndex
        val installed = isItemInstalled(item, installedPresets, installedDdcs, installedKernels)
        val isSelected = item.path in selectedPaths
        val isDownloading = item.path in downloadingPaths
        val formattedSize =
            remember(item.sizeBytes, context) {
                Formatter.formatShortFileSize(context, item.sizeBytes)
            }

        GroupedCardRow(
            isFirst = index == 0,
            isLast = isLast,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = UiDimens.MinTouchTarget)
                        .combinedClickable(
                            role = if (isSelectionMode) Role.Checkbox else Role.Button,
                            onClick = { onItemClick(item, installed) },
                            onLongClick = { onItemLongClick(item) },
                        ).padding(
                            horizontal = UiDimens.Standard,
                            vertical = UiDimens.Large,
                        ),
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        state = ToggleableState(isSelected),
                        onClick = null,
                    )
                    Spacer(modifier = Modifier.width(UiDimens.Large))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MiuixTheme.textStyles.headline2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(UiDimens.Tiny))
                    if (installed) {
                        val installedLabel = stringResource(R.string.cloud_installed_label)
                        Text(
                            text = stringResource(R.string.cloud_item_installed_subtitle, formattedSize, installedLabel),
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = semanticSuccessColor,
                        )
                    } else {
                        Text(
                            text = formattedSize,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                when {
                    isDownloading -> {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = UiDimens.IconMedium,
                        )
                    }

                    installed -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Ok,
                                contentDescription = null,
                                weight = SymbolWeights.Medium,
                                tint = semanticSuccessColor,
                                modifier = Modifier.size(UiDimens.IconSmall),
                            )
                            if (!isSelectionMode) {
                                Spacer(modifier = Modifier.width(UiDimens.Medium))
                                Symbol(
                                    symbol = MiuixIcons.Symbol.Download,
                                    contentDescription = null,
                                    weight = SymbolWeights.Regular,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(UiDimens.IconMedium),
                                )
                            }
                        }
                    }

                    !isSelectionMode -> {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Download,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(UiDimens.IconMedium),
                        )
                    }
                }
            }
            if (!isLast) {
                RowDivider()
            }
        }
    }
}

@Composable
private fun CloudSelectionBottomBar(
    selectedCount: Int,
    selectedBytes: Long,
    selectedHasPresets: Boolean,
    categoryBreakdown: String?,
    batchProgress: CloudBatchProgress?,
    onClearSelection: () -> Unit,
    onCancelBatch: () -> Unit,
    onDownloadBatch: () -> Unit,
) {
    val context = LocalContext.current
    ViperGlassBottomBar {
        if (batchProgress != null) {
            val activeStep = (batchProgress.completed + 1).coerceAtMost(batchProgress.total.coerceAtLeast(1))
            val progressDetail =
                when {
                    batchProgress.estimatedTotalBytes > 0L -> {
                        val doneBytesLabel = Formatter.formatShortFileSize(context, batchProgress.downloadedBytes)
                        val totalBytesLabel = Formatter.formatShortFileSize(context, batchProgress.estimatedTotalBytes)
                        "$doneBytesLabel / $totalBytesLabel"
                    }

                    batchProgress.downloadedBytes > 0L -> {
                        Formatter.formatShortFileSize(context, batchProgress.downloadedBytes)
                    }

                    else -> {
                        batchProgress.currentName
                    }
                }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                            stringResource(
                                R.string.cloud_downloading_progress,
                                activeStep,
                                batchProgress.total,
                                progressDetail,
                            ),
                        style = MiuixTheme.textStyles.footnote1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(UiDimens.Small))
                    LinearProgressIndicator(
                        progress = {
                            if (batchProgress.total <= 0) 0f else batchProgress.completed.toFloat() / batchProgress.total
                        },
                    )
                }
                Spacer(modifier = Modifier.width(UiDimens.Large))
                TextButton(
                    text =
                        stringResource(
                            if (batchProgress.isCancelling) {
                                R.string.cloud_cancelling
                            } else {
                                android.R.string.cancel
                            },
                        ),
                    onClick = onCancelBatch,
                    enabled = !batchProgress.isCancelling,
                )
            }
        } else {
            val formattedTotal =
                remember(selectedBytes, context) {
                    Formatter.formatShortFileSize(context, selectedBytes)
                }
            val sizeSummary =
                if (selectedHasPresets) {
                    stringResource(R.string.cloud_selected_size_plus_assets, formattedTotal)
                } else {
                    formattedTotal
                }
            val detailSummary =
                if (categoryBreakdown != null) {
                    "$categoryBreakdown · $sizeSummary"
                } else {
                    sizeSummary
                }
            val primaryColors = ButtonDefaults.buttonColorsPrimary()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_selected_count, selectedCount),
                        style = MiuixTheme.textStyles.headline2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selectedCount > 0) {
                        Text(
                            text = detailSummary,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TextButton(
                    text = stringResource(R.string.action_clear),
                    onClick = onClearSelection,
                    enabled = selectedCount > 0,
                )
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                Button(
                    onClick = onDownloadBatch,
                    enabled = selectedCount > 0,
                    colors = primaryColors,
                ) {
                    Text(
                        text = stringResource(R.string.cloud_action_download),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudPresetActionDialog(
    item: CloudRepoItem,
    installed: Boolean,
    previewState: CloudPresetPreviewUiState,
    show: Boolean,
    onDownloadAndApply: () -> Unit,
    onDownloadOnly: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val context = LocalContext.current
    val semanticColors = ViperThemeTokens.semanticColors
    val presetSizeLabel =
        remember(item.sizeBytes, context) {
            Formatter.formatShortFileSize(context, item.sizeBytes)
        }
    val summary =
        if (installed) {
            stringResource(R.string.cloud_preset_action_installed)
        } else {
            null
        }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = item.displayName,
        summary = summary,
        onDismissFinished = onDismissFinished,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Standard)) {
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
            ) {
                GlassCard(
                    colors = viperGlassDialogCardColors(),
                    insideMargin = PaddingValues(UiDimens.Large),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.cloud_preset_item_label),
                                style = MiuixTheme.textStyles.body2,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = presetSizeLabel,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }

                        when (previewState) {
                            CloudPresetPreviewUiState.Idle,
                            CloudPresetPreviewUiState.Loading,
                            -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    InfiniteProgressIndicator(
                                        color = MiuixTheme.colorScheme.primary,
                                        size = UiDimens.IconSmall,
                                    )
                                    Spacer(modifier = Modifier.width(UiDimens.Medium))
                                    Text(
                                        text = stringResource(R.string.cloud_checking_assets),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }

                            is CloudPresetPreviewUiState.Failed -> {
                                Text(
                                    text = stringResource(R.string.cloud_check_assets_failed),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = semanticColors.logLevelError,
                                )
                            }

                            is CloudPresetPreviewUiState.Loaded -> {
                                val preview = previewState.preview
                                if (preview.companions.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.cloud_no_bundled_assets),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                } else {
                                    preview.companions.forEach { asset ->
                                        val kindLabel = asset.kind.localizedLabel()
                                        val assetSize =
                                            remember(asset.sizeBytes, context) {
                                                Formatter.formatShortFileSize(context, asset.sizeBytes)
                                            }
                                        val statusText =
                                            when {
                                                !asset.availableInRepo -> stringResource(R.string.cloud_asset_unavailable)
                                                asset.alreadyInstalled -> stringResource(R.string.cloud_asset_saved_size, assetSize)
                                                else -> assetSize
                                            }
                                        val statusColor =
                                            when {
                                                !asset.availableInRepo -> semanticColors.logLevelError
                                                asset.alreadyInstalled -> semanticColors.statusActiveGreen
                                                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "$kindLabel · ${asset.name}",
                                                style = MiuixTheme.textStyles.body2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                                            Text(
                                                text = statusText,
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = statusColor,
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider()
                                val totalLabel =
                                    remember(preview.missingDownloadBytes, context) {
                                        Formatter.formatShortFileSize(context, preview.missingDownloadBytes)
                                    }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.cloud_total_download_size),
                                        style = MiuixTheme.textStyles.footnote1,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = totalLabel,
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Large)) {
                ViperGlassDialogButton(
                    text = stringResource(R.string.cloud_action_download_apply),
                    onClick = onDownloadAndApply,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
                ViperGlassDialogButton(
                    text = stringResource(R.string.cloud_action_download),
                    onClick = onDownloadOnly,
                    modifier = Modifier.fillMaxWidth(),
                )
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun CloudBatchConfirmDialog(
    draft: CloudBatchConfirmDraft,
    previewState: CloudBatchPreviewUiState,
    show: Boolean,
    onConfirm: (estimatedTotalBytes: Long) -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val context = LocalContext.current
    val semanticColors = ViperThemeTokens.semanticColors
    val activeSummary =
        when (previewState) {
            is CloudBatchPreviewUiState.Loaded -> previewState.summary
            is CloudBatchPreviewUiState.Scanning -> previewState.partialSummary
            else -> null
        }
    val estimatedTotalBytes = draft.baseBytes + (activeSummary?.missingDownloadBytes ?: 0L)

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = stringResource(R.string.cloud_batch_confirm_title),
        summary = stringResource(R.string.cloud_selected_count, draft.totalCount),
        onDismissFinished = onDismissFinished,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Standard)) {
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                GlassCard(
                    colors = viperGlassDialogCardColors(),
                    insideMargin = PaddingValues(UiDimens.Large),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                        draft.categorySummaries.forEach { category ->
                            val sizeLabel =
                                remember(category.totalBytes, context) {
                                    Formatter.formatShortFileSize(context, category.totalBytes)
                                }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text =
                                        stringResource(
                                            R.string.cloud_batch_confirm_category_count,
                                            category.kind.localizedLabel(),
                                            category.count,
                                        ),
                                    style = MiuixTheme.textStyles.body2,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = sizeLabel,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        if (draft.overwriteCount > 0) {
                            val overwriteSizeLabel =
                                remember(draft.overwriteBytes, context) {
                                    Formatter.formatShortFileSize(context, draft.overwriteBytes)
                                }
                            HorizontalDivider()
                            Text(
                                text =
                                    stringResource(
                                        R.string.cloud_batch_confirm_overwrite_summary,
                                        draft.overwriteCount,
                                        overwriteSizeLabel,
                                    ),
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.Medium,
                                color = semanticColors.logLevelError,
                            )
                            val joinedSamples = draft.overwriteSampleNames.joinToString(", ")
                            if (joinedSamples.isNotEmpty()) {
                                val remaining = draft.overwriteCount - draft.overwriteSampleNames.size
                                val sampleText =
                                    if (remaining > 0) {
                                        stringResource(R.string.cloud_batch_confirm_overwrite_more, joinedSamples, remaining)
                                    } else {
                                        joinedSamples
                                    }
                                Text(
                                    text = sampleText,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                GlassCard(
                    colors = viperGlassDialogCardColors(),
                    insideMargin = PaddingValues(UiDimens.Large),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                        if (draft.presetCount > 0) {
                            when (previewState) {
                                CloudBatchPreviewUiState.Idle -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        InfiniteProgressIndicator(
                                            color = MiuixTheme.colorScheme.primary,
                                            size = UiDimens.IconSmall,
                                        )
                                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                                        Text(
                                            text =
                                                stringResource(
                                                    R.string.cloud_batch_checking_assets,
                                                    0,
                                                    draft.presetCount,
                                                ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }

                                is CloudBatchPreviewUiState.Scanning -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        InfiniteProgressIndicator(
                                            color = MiuixTheme.colorScheme.primary,
                                            size = UiDimens.IconSmall,
                                        )
                                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                                        Text(
                                            text =
                                                stringResource(
                                                    R.string.cloud_batch_checking_assets,
                                                    previewState.scannedPresets,
                                                    previewState.totalPresets,
                                                ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    previewState.partialSummary?.let { partial ->
                                        BundledCompanionSummaryContent(
                                            summary = partial,
                                            showEmptyMessage = false,
                                            context = context,
                                            successColor = semanticColors.statusActiveGreen,
                                            errorColor = semanticColors.logLevelError,
                                        )
                                    }
                                }

                                is CloudBatchPreviewUiState.Failed -> {
                                    Text(
                                        text = stringResource(R.string.cloud_check_assets_failed),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = semanticColors.logLevelError,
                                    )
                                }

                                is CloudBatchPreviewUiState.Loaded -> {
                                    BundledCompanionSummaryContent(
                                        summary = previewState.summary,
                                        showEmptyMessage = true,
                                        context = context,
                                        successColor = semanticColors.statusActiveGreen,
                                        errorColor = semanticColors.logLevelError,
                                    )
                                }
                            }
                            HorizontalDivider()
                        }

                        val exactResolved =
                            draft.presetCount == 0 ||
                                (previewState is CloudBatchPreviewUiState.Loaded && previewState.summary.failedPresetCount == 0)
                        val rawTotalLabel =
                            remember(estimatedTotalBytes, context) {
                                Formatter.formatShortFileSize(context, estimatedTotalBytes)
                            }
                        val totalLabel =
                            if (exactResolved) {
                                rawTotalLabel
                            } else {
                                stringResource(R.string.cloud_batch_size_at_least, rawTotalLabel)
                            }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.cloud_total_download_size),
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = totalLabel,
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                ViperGlassDialogButton(
                    text = stringResource(R.string.cloud_action_download),
                    onClick = { onConfirm(estimatedTotalBytes) },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BundledCompanionSummaryContent(
    summary: CloudBatchCompanionSummary,
    showEmptyMessage: Boolean,
    context: Context,
    successColor: Color,
    errorColor: Color,
) {
    val hasDetails =
        summary.companionsToDownload.isNotEmpty() ||
            summary.alreadySavedCount > 0 ||
            summary.unavailableNames.isNotEmpty() ||
            summary.failedPresetCount > 0
    if (!hasDetails) {
        if (showEmptyMessage) {
            Text(
                text = stringResource(R.string.cloud_no_bundled_assets),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        return
    }

    if (summary.ddcToDownloadCount > 0) {
        val ddcBytesLabel =
            remember(summary.ddcToDownloadBytes, context) {
                Formatter.formatShortFileSize(context, summary.ddcToDownloadBytes)
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.cloud_batch_assets_ddc, summary.ddcToDownloadCount),
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = ddcBytesLabel,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }

    if (summary.kernelToDownloadCount > 0) {
        val kernelBytesLabel =
            remember(summary.kernelToDownloadBytes, context) {
                Formatter.formatShortFileSize(context, summary.kernelToDownloadBytes)
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.cloud_batch_assets_kernels, summary.kernelToDownloadCount),
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = kernelBytesLabel,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }

    if (summary.companionsToDownload.isNotEmpty()) {
        val shownCompanions = summary.companionsToDownload.take(MAX_BATCH_PREVIEW_COMPANIONS)
        val joinedCompanions = shownCompanions.joinToString(", ") { it.name }
        val remainingCompanions = summary.companionsToDownload.size - shownCompanions.size
        val companionLine =
            if (remainingCompanions > 0) {
                stringResource(
                    R.string.cloud_batch_confirm_overwrite_more,
                    joinedCompanions,
                    remainingCompanions,
                )
            } else {
                joinedCompanions
            }
        Text(
            text = companionLine,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (summary.alreadySavedCount > 0) {
        val savedBytesLabel =
            remember(summary.alreadySavedBytes, context) {
                Formatter.formatShortFileSize(context, summary.alreadySavedBytes)
            }
        Text(
            text =
                stringResource(
                    R.string.cloud_batch_assets_saved_skipped,
                    summary.alreadySavedCount,
                    savedBytesLabel,
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = successColor,
        )
    }

    if (summary.unavailableNames.isNotEmpty()) {
        Text(
            text =
                stringResource(
                    R.string.cloud_batch_assets_unavailable,
                    summary.unavailableNames.size,
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = errorColor,
        )
    }

    if (summary.failedPresetCount > 0) {
        Text(
            text =
                stringResource(
                    R.string.cloud_batch_assets_partial_failed,
                    summary.failedPresetCount,
                ),
            style = MiuixTheme.textStyles.footnote1,
            color = errorColor,
        )
    }
}

@Composable
private fun CloudResourceKind.localizedLabel(): String =
    when (this) {
        CloudResourceKind.PRESET -> stringResource(R.string.cloud_tab_presets)
        CloudResourceKind.DDC -> stringResource(R.string.cloud_tab_ddc)
        CloudResourceKind.KERNEL -> stringResource(R.string.cloud_tab_kernels)
    }

private fun isItemInstalled(
    item: CloudRepoItem,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
): Boolean =
    when (item.kind) {
        CloudResourceKind.PRESET -> item.displayName in installedPresets
        CloudResourceKind.DDC -> item.displayName in installedDdcs
        CloudResourceKind.KERNEL -> item.fileName in installedKernels
    }
