package com.llsl.viper4android.ui.screens.preset

import android.text.format.Formatter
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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.data.remote.CloudConflictResolution
import com.llsl.viper4android.data.remote.CloudPresetDeviceFilter
import com.llsl.viper4android.data.remote.CloudPresetSyncStatus
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.data.remote.filterByPresetDevice
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.components.viperPageScroll
import com.llsl.viper4android.ui.screens.preset.components.CLOUD_PAGE_COUNT
import com.llsl.viper4android.ui.screens.preset.components.CloudActiveOverlay
import com.llsl.viper4android.ui.screens.preset.components.CloudBatchConfirmDialog
import com.llsl.viper4android.ui.screens.preset.components.CloudPresetActionDialog
import com.llsl.viper4android.ui.screens.preset.components.CloudResourcePage
import com.llsl.viper4android.ui.screens.preset.components.CloudSelectionBottomBar
import com.llsl.viper4android.ui.screens.preset.components.CloudTabCoordinator
import com.llsl.viper4android.ui.screens.preset.components.CloudUpdateReviewDialog
import com.llsl.viper4android.ui.screens.preset.components.buildCloudSectionData
import com.llsl.viper4android.ui.screens.preset.components.cloudRepoItems
import com.llsl.viper4android.ui.screens.preset.components.isItemInstalled
import com.llsl.viper4android.ui.screens.preset.components.labelRes
import com.llsl.viper4android.ui.screens.preset.components.localizedLabel
import com.llsl.viper4android.ui.screens.preset.components.partitionCloudItems
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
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
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import java.text.Collator

@Composable
fun CloudPresetsScreen(
    onLocalFilesChanged: () -> Unit,
    onApplyPreset: (Long) -> Unit,
    onBack: () -> Unit,
    viewModel: CloudPresetsViewModel = hiltViewModel(),
    onViewPresetDetail: ((String) -> Unit)? = null,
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
    val presetSyncStatuses by viewModel.presetSyncStatuses.collectAsStateWithLifecycle()
    val installedDdcs by viewModel.installedDdcNames.collectAsStateWithLifecycle()
    val installedKernels by viewModel.installedKernelNames.collectAsStateWithLifecycle()
    val presetPreviewState by viewModel.presetPreviewState.collectAsStateWithLifecycle()
    val presetReviewState by viewModel.presetReviewState.collectAsStateWithLifecycle()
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
    var showFilterMenu by remember { mutableStateOf(false) }
    val filterAnchor = rememberGlassPopupAnchor()
    var presetDeviceFilter by rememberSaveable { mutableStateOf(CloudPresetDeviceFilter.ALL) }

    LaunchedEffect(tabCoordinator.selectedTab) {
        if (tabCoordinator.selectedTab != CloudResourceKind.PRESET.ordinal) {
            showFilterMenu = false
        }
    }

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
        isBackEnabled = isSelectionMode && !searchExpanded && !showFilterMenu && !showMoreMenu && activeOverlay == null,
        onBackCompleted = {
            if (batchProgress != null) {
                viewModel.cancelBatchDownload()
            } else {
                viewModel.clearSelection()
            }
        },
    )

    val listStates = remember { List(CLOUD_PAGE_COUNT) { LazyListState() } }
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
    val activeVisibleItems =
        remember(activeRawItems, activeKind, presetDeviceFilter) {
            if (activeKind == CloudResourceKind.PRESET) {
                activeRawItems.filterByPresetDevice(presetDeviceFilter)
            } else {
                activeRawItems
            }
        }

    val presetSections =
        remember(readyCatalog, presetDeviceFilter, itemComparator, installedPresets, installedDdcs, installedKernels, presetSyncStatuses) {
            readyCatalog?.presets?.let { items ->
                buildCloudSectionData(
                    items = items.filterByPresetDevice(presetDeviceFilter),
                    comparator = itemComparator,
                    isSaved = {
                        isItemInstalled(it, installedPresets, installedDdcs, installedKernels) ||
                            presetSyncStatuses.containsKey(it.path)
                    },
                )
            }
        }
    val ddcSections =
        remember(readyCatalog, itemComparator, installedPresets, installedDdcs, installedKernels) {
            readyCatalog?.ddcs?.let { items ->
                buildCloudSectionData(
                    items = items,
                    comparator = itemComparator,
                    isSaved = { isItemInstalled(it, installedPresets, installedDdcs, installedKernels) },
                )
            }
        }
    val kernelSections =
        remember(readyCatalog, itemComparator, installedPresets, installedDdcs, installedKernels) {
            readyCatalog?.kernels?.let { items ->
                buildCloudSectionData(
                    items = items,
                    comparator = itemComparator,
                    isSaved = { isItemInstalled(it, installedPresets, installedDdcs, installedKernels) },
                )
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

    val selectedItemsLookup = remember(readyCatalog) { readyCatalog?.itemByPath.orEmpty() }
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
                val syncStatus = presetSyncStatuses[item.path]
                if (syncStatus == CloudPresetSyncStatus.Conflict ||
                    syncStatus == CloudPresetSyncStatus.UpdateAvailable
                ) {
                    openOverlay { sessionId -> CloudActiveOverlay.UpdateReview(sessionId, item) }
                    viewModel.openUpdateReview(item)
                } else {
                    openOverlay { sessionId -> CloudActiveOverlay.PresetAction(sessionId, item, installed) }
                    viewModel.inspectPreset(item)
                }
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

    val allFilterLabel = stringResource(CloudPresetDeviceFilter.ALL.labelRes())
    val speakerFilterLabel = stringResource(CloudPresetDeviceFilter.SPEAKER.labelRes())
    val headsetFilterLabel = stringResource(CloudPresetDeviceFilter.HEADSET.labelRes())
    val bluetoothFilterLabel = stringResource(CloudPresetDeviceFilter.BLUETOOTH.labelRes())
    val usbFilterLabel = stringResource(CloudPresetDeviceFilter.USB.labelRes())
    val presetFilterCounts =
        remember(readyCatalog) {
            readyCatalog?.presets?.let { presets ->
                val counts = IntArray(CloudPresetDeviceFilter.entries.size)
                counts[CloudPresetDeviceFilter.ALL.ordinal] = presets.size
                for (item in presets) {
                    val filter = item.deviceFilter
                    if (filter != CloudPresetDeviceFilter.ALL) {
                        counts[filter.ordinal]++
                    }
                }
                counts
            }
        }
    val filterEntries =
        remember(
            presetDeviceFilter,
            presetFilterCounts,
            allFilterLabel,
            speakerFilterLabel,
            headsetFilterLabel,
            bluetoothFilterLabel,
            usbFilterLabel,
        ) {
            val labels =
                listOf(
                    allFilterLabel,
                    speakerFilterLabel,
                    headsetFilterLabel,
                    bluetoothFilterLabel,
                    usbFilterLabel,
                )
            listOf(
                DropdownEntry(
                    items =
                        CloudPresetDeviceFilter.entries.map { option ->
                            val count = presetFilterCounts?.get(option.ordinal) ?: 0
                            DropdownItem(
                                text = labels[option.ordinal],
                                summary = if (presetFilterCounts != null) count.toString() else null,
                                enabled = option == CloudPresetDeviceFilter.ALL || count > 0,
                                selected = presetDeviceFilter == option,
                                onClick = { presetDeviceFilter = option },
                            )
                        },
                ),
            )
        }
    val filterContentDesc = stringResource(R.string.cloud_action_filter)
    val filterActive = presetDeviceFilter != CloudPresetDeviceFilter.ALL
    val filterIconTint =
        if (filterActive) {
            MiuixTheme.colorScheme.primary
        } else {
            MiuixTheme.colorScheme.onSurface
        }
    val showFilterAction = activeKind == CloudResourceKind.PRESET && hasActiveItems

    ViperGlassScaffold(
        title =
            if (isSelectionMode) {
                stringResource(R.string.cloud_selection_title)
            } else {
                stringResource(R.string.cloud_presets_title)
            },
        subtitle =
            if (activeKind == CloudResourceKind.PRESET && filterActive) {
                stringResource(presetDeviceFilter.labelRes())
            } else {
                ""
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
                    if (showFilterAction && (!isSelectionMode || batchProgress == null)) {
                        GlassIconButton(
                            onClick = {
                                showMoreMenu = false
                                showFilterMenu = !showFilterMenu
                            },
                            inheritTopBarMaterial = true,
                            modifier =
                                Modifier
                                    .semantics { role = Role.Button }
                                    .glassPopupAnchor(
                                        anchor = filterAnchor,
                                        cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                        floating = isContentScrolled,
                                    ),
                        ) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Filter,
                                contentDescription = filterContentDesc,
                                weight = SymbolWeights.Medium,
                                tint = filterIconTint,
                                modifier = Modifier.size(UiDimens.GlassTopBarIcon).glassPopupAnchorContent(filterAnchor),
                            )
                        }
                    }
                    if (isSelectionMode) {
                        if (batchProgress == null && hasActiveItems) {
                            ViperTopBarIconButton(
                                symbol = MiuixIcons.Symbol.Search,
                                contentDescription = stringResource(R.string.cloud_search_desc),
                                onClick = {
                                    showFilterMenu = false
                                    showMoreMenu = false
                                    searchExpanded = true
                                },
                            )
                            ViperTopBarIconButton(
                                symbol = MiuixIcons.Symbol.SelectAll,
                                contentDescription = stringResource(R.string.cloud_action_select_all),
                                enabled = activeVisibleItems.isNotEmpty(),
                                onClick = {
                                    showFilterMenu = false
                                    viewModel.toggleSelectAllVisible(activeVisibleItems.map { it.path })
                                },
                            )
                        }
                    } else {
                        if (hasActiveItems) {
                            ViperTopBarIconButton(
                                symbol = MiuixIcons.Symbol.Search,
                                contentDescription = stringResource(R.string.cloud_search_desc),
                                onClick = {
                                    showFilterMenu = false
                                    showMoreMenu = false
                                    searchExpanded = true
                                },
                            )
                        }
                        GlassIconButton(
                            onClick = {
                                showFilterMenu = false
                                showMoreMenu = !showMoreMenu
                            },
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
                                modifier = Modifier.size(UiDimens.GlassTopBarIcon).glassPopupAnchorContent(moreAnchor),
                            )
                        }
                    }
                }
            }
        },
        topBarBottomContent = { contentBackdrop ->
            if (catalogState !is CloudCatalogUiState.Error) {
                val blurEnabled = LocalViperBlurEnabled.current
                GlassTabRow(
                    tabs = tabLabels,
                    selectedIndex = tabCoordinator.selectedTab,
                    onSelect = tabCoordinator::select,
                    backdrop = contentBackdrop,
                    surfaceAlpha = if (blurEnabled && isContentScrolled) 1f else 0f,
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
                        onViewDetails =
                            if (currentOverlay.installed && onViewPresetDetail != null) {
                                {
                                    activeOverlay = null
                                    onViewPresetDetail(currentOverlay.item.displayName)
                                }
                            } else {
                                null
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

                is CloudActiveOverlay.UpdateReview -> {
                    CloudUpdateReviewDialog(
                        item = currentOverlay.item,
                        reviewState = presetReviewState,
                        show = activeOverlay == currentOverlay,
                        onResolve = { resolution ->
                            activeOverlay = null
                            viewModel.resolveUpdate(
                                item = currentOverlay.item,
                                resolution = resolution,
                                onLocalFilesChanged = onLocalFilesChanged,
                            )
                        },
                        onDismiss = { activeOverlay = null },
                        onDismissFinished = {
                            if (activeOverlay?.sessionId != currentOverlay.sessionId) {
                                if (retainedOverlay?.sessionId == currentOverlay.sessionId) {
                                    retainedOverlay = null
                                }
                                viewModel.clearUpdateReview()
                            }
                        },
                    )
                }

                null -> {}
            }
        },
        overlay = { overlayBackdrop ->
            GlassIconDropdownMenu(
                show = showFilterMenu,
                onDismissRequest = { showFilterMenu = false },
                anchor = filterAnchor,
                anchorContent = {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Filter,
                        contentDescription = null,
                        weight = SymbolWeights.Medium,
                        tint = filterIconTint,
                        modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                    )
                },
                entries = filterEntries,
                backdrop = overlayBackdrop,
                collapseOnSelection = true,
            )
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
            val searchCategoryLabel =
                if (activeKind == CloudResourceKind.PRESET && presetDeviceFilter != CloudPresetDeviceFilter.ALL) {
                    "${activeKind.localizedLabel()} · ${stringResource(presetDeviceFilter.labelRes())}"
                } else {
                    activeKind.localizedLabel()
                }
            ViperSearchOverlay(
                expanded = searchExpanded,
                label = stringResource(R.string.cloud_search_category_hint, searchCategoryLabel),
                onDismissRequest = { searchExpanded = false },
            ) { searchPadding, searchModifier, searchListState, query ->
                val filtered =
                    remember(activeVisibleItems, query, itemComparator, installedPresets, installedDdcs, installedKernels) {
                        val matched =
                            if (query.isEmpty()) {
                                activeVisibleItems
                            } else {
                                activeVisibleItems.filter { it.displayName.contains(query, ignoreCase = true) }
                            }
                        partitionCloudItems(
                            items = matched,
                            comparator = itemComparator,
                            isSaved = { isItemInstalled(it, installedPresets, installedDdcs, installedKernels) },
                        )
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
                            syncStatuses = presetSyncStatuses,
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
                                event.applyFailed -> {
                                    resources.getString(R.string.cloud_downloaded_apply_failed, event.name, sizeLabel)
                                }

                                event.applied && event.companionNames.isNotEmpty() -> {
                                    resources.getString(
                                        R.string.cloud_downloaded_applied_companions,
                                        event.name,
                                        sizeLabel,
                                        assetsLabel,
                                    )
                                }

                                event.applied -> {
                                    resources.getString(R.string.cloud_downloaded_applied, event.name, sizeLabel)
                                }

                                event.companionNames.isNotEmpty() -> {
                                    resources.getString(
                                        R.string.cloud_downloaded_with_companions,
                                        event.name,
                                        sizeLabel,
                                        assetsLabel,
                                    )
                                }

                                else -> {
                                    resources.getString(R.string.cloud_downloaded_single, event.name, sizeLabel)
                                }
                            }
                        }

                        is CloudUiEvent.UpdateResolved -> {
                            val result = event.result
                            when (result.resolution) {
                                CloudConflictResolution.KeepLocal -> {
                                    resources.getString(R.string.cloud_update_kept_local, result.originalName)
                                }

                                CloudConflictResolution.ReplaceLocal -> {
                                    resources.getString(R.string.cloud_update_replaced_local, result.savedName)
                                }

                                CloudConflictResolution.SaveSeparate -> {
                                    resources.getString(R.string.cloud_update_saved_separate, result.savedName)
                                }
                            }
                        }

                        is CloudUiEvent.BatchFinished -> {
                            val summary = event.summary
                            val sizeLabel = Formatter.formatShortFileSize(context, summary.totalDownloadedBytes)
                            val baseMsg =
                                when {
                                    summary.succeededCount == 0 && summary.failedCount > 0 -> {
                                        resources.getString(R.string.cloud_batch_all_failed, summary.requestedCount)
                                    }

                                    summary.failedCount > 0 -> {
                                        resources.getString(
                                            R.string.cloud_batch_partial_failed,
                                            summary.succeededCount,
                                            summary.requestedCount,
                                            sizeLabel,
                                            summary.failedCount,
                                        )
                                    }

                                    summary.companionCount > 0 -> {
                                        resources.getString(
                                            R.string.cloud_batch_done_companions,
                                            summary.succeededCount,
                                            summary.requestedCount,
                                            sizeLabel,
                                            summary.companionCount,
                                        )
                                    }

                                    else -> {
                                        resources.getString(
                                            R.string.cloud_batch_done,
                                            summary.succeededCount,
                                            summary.requestedCount,
                                            sizeLabel,
                                        )
                                    }
                                }
                            if (summary.skippedConflictCount > 0) {
                                "$baseMsg · ${resources.getString(R.string.cloud_batch_skipped_conflicts, summary.skippedConflictCount)}"
                            } else {
                                baseMsg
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
                        beyondViewportPageCount = 1,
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
                                val pageKind = CloudResourceKind.entries[pageIndex]
                                val sections =
                                    when (pageKind) {
                                        CloudResourceKind.PRESET -> presetSections
                                        CloudResourceKind.DDC -> ddcSections
                                        CloudResourceKind.KERNEL -> kernelSections
                                    } ?: remember(
                                        state.catalog,
                                        pageKind,
                                        presetDeviceFilter,
                                        itemComparator,
                                        installedPresets,
                                        installedDdcs,
                                        installedKernels,
                                    ) {
                                        val rawItems =
                                            when (pageKind) {
                                                CloudResourceKind.PRESET -> {
                                                    state.catalog.presets.filterByPresetDevice(presetDeviceFilter)
                                                }

                                                CloudResourceKind.DDC -> {
                                                    state.catalog.ddcs
                                                }

                                                CloudResourceKind.KERNEL -> {
                                                    state.catalog.kernels
                                                }
                                            }
                                        buildCloudSectionData(
                                            items = rawItems,
                                            comparator = itemComparator,
                                            isSaved = { isItemInstalled(it, installedPresets, installedDdcs, installedKernels) },
                                        )
                                    }
                                val isPresetTabWithItems =
                                    pageKind == CloudResourceKind.PRESET && state.catalog.presets.isNotEmpty()
                                LaunchedEffect(presetDeviceFilter) {
                                    if (pageKind == CloudResourceKind.PRESET) {
                                        val listState = listStates[pageIndex]
                                        if (listState.firstVisibleItemIndex != 0 ||
                                            listState.firstVisibleItemScrollOffset != 0
                                        ) {
                                            listState.scrollToItem(0)
                                        }
                                    }
                                }
                                CloudResourcePage(
                                    sections = sections,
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
                                    syncStatuses = presetSyncStatuses,
                                    onResetFilter =
                                        if (isPresetTabWithItems && filterActive) {
                                            { presetDeviceFilter = CloudPresetDeviceFilter.ALL }
                                        } else {
                                            null
                                        },
                                    modifier = Modifier.viperPageScroll(pageScrollBehavior),
                                )
                            }

                            is CloudCatalogUiState.Error -> {}
                        }
                    }
                }
            }
        }
    }
}
