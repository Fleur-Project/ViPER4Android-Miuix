package com.llsl.viper4android.ui.screens.preset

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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.data.remote.CloudIndexCatalog
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.ui.components.AlphabetFastScroller
import com.llsl.viper4android.ui.components.AlphabetIndexData
import com.llsl.viper4android.ui.components.AlphabetScrollerContentEndReserve
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.buildAlphabetIndex
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Refresh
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
private const val BATCH_CONFIRM_THRESHOLD_BYTES = 5L * 1024L * 1024L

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
    val keyboardController = LocalSoftwareKeyboardController.current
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

    val pagerState = rememberPagerState(pageCount = { CLOUD_PAGE_COUNT })
    val tabCoordinator = remember(pagerState, scope) { CloudTabCoordinator(pagerState, scope) }
    LaunchedEffect(pagerState.currentPage) {
        tabCoordinator.syncFromPager()
    }

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled = isSelectionMode,
        onBackCompleted = viewModel::clearSelection,
    )

    val listStates =
        remember {
            List(CLOUD_PAGE_COUNT) { LazyListState() }
        }
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val searchState = rememberTextFieldState()

    val isContentScrolled by remember(tabCoordinator, listStates, scrollBehavior) {
        derivedStateOf {
            val activeList = listStates[tabCoordinator.selectedTab]
            activeList.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f
        }
    }

    var showPresetActionDialog by remember { mutableStateOf(false) }
    var mountPresetActionDialog by remember { mutableStateOf(false) }
    var presetActionTarget by remember { mutableStateOf<CloudRepoItem?>(null) }
    var presetActionInstalled by remember { mutableStateOf(false) }

    var showOverwriteDialog by remember { mutableStateOf(false) }
    var overwriteTarget by remember { mutableStateOf<CloudRepoItem?>(null) }
    var mountOverwriteDialog by remember { mutableStateOf(false) }
    var showBatchConfirm by remember { mutableStateOf(false) }
    var mountBatchConfirm by remember { mutableStateOf(false) }
    var batchConfirmCount by remember { mutableIntStateOf(0) }
    var batchConfirmSizeLabel by remember { mutableStateOf("") }

    val locale = LocalLocale.current.platformLocale
    val itemComparator =
        remember(locale) {
            val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
            compareBy<CloudRepoItem, String>(collator) { it.displayName }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }
        }

    val readyCatalog = (catalogState as? CloudCatalogUiState.Ready)?.catalog
    val activeKind = CloudResourceKind.entries[tabCoordinator.selectedTab]
    val activeRawItems =
        remember(readyCatalog, activeKind) {
            when (activeKind) {
                CloudResourceKind.PRESET -> readyCatalog?.presets.orEmpty()
                CloudResourceKind.DDC -> readyCatalog?.ddcs.orEmpty()
                CloudResourceKind.KERNEL -> readyCatalog?.kernels.orEmpty()
            }
        }
    val visibleActiveItems by remember(activeRawItems, itemComparator) {
        derivedStateOf {
            val query = searchState.text.toString().trim()
            val filtered =
                if (query.isEmpty()) {
                    activeRawItems
                } else {
                    activeRawItems.filter { it.displayName.contains(query, ignoreCase = true) }
                }
            filtered.sortedWith(itemComparator)
        }
    }

    val tabLabels =
        listOf(
            stringResource(R.string.cloud_tab_presets),
            stringResource(R.string.cloud_tab_ddc),
            stringResource(R.string.cloud_tab_kernels),
        )
    val refreshTexts =
        listOf(
            stringResource(R.string.cloud_refresh_pull),
            stringResource(R.string.cloud_refresh_release),
            stringResource(R.string.cloud_refresh_progress),
            stringResource(R.string.cloud_refresh_done),
        )

    val pagerFlingBehavior =
        PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )

    val selectedItemsLookup =
        remember(readyCatalog) {
            if (readyCatalog == null) {
                emptyMap()
            } else {
                buildMap<String, CloudRepoItem>(
                    readyCatalog.presets.size + readyCatalog.ddcs.size + readyCatalog.kernels.size,
                ) {
                    readyCatalog.presets.forEach { put(it.path, it) }
                    readyCatalog.ddcs.forEach { put(it.path, it) }
                    readyCatalog.kernels.forEach { put(it.path, it) }
                }
            }
        }
    val selectedTotalBytes by remember(selectedPaths, selectedItemsLookup) {
        derivedStateOf {
            selectedPaths.sumOf { selectedItemsLookup[it]?.sizeBytes ?: 0L }
        }
    }

    ViperGlassScaffold(
        title =
            if (isSelectionMode) {
                stringResource(R.string.cloud_selected_count, selectedPaths.size)
            } else {
                stringResource(R.string.cloud_presets_title)
            },
        isContentScrolled = isContentScrolled,
        scrollBehavior = scrollBehavior,
        navigationIcon = {
            if (isSelectionMode) {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = stringResource(android.R.string.cancel),
                    onClick = viewModel::clearSelection,
                )
            } else {
                MiuixBackButton(onClick = onBack)
            }
        },
        actions = {
            if (readyCatalog != null) {
                if (isSelectionMode) {
                    ViperTopBarIconButton(
                        symbol = MiuixIcons.Symbol.SelectAll,
                        contentDescription = stringResource(R.string.cloud_action_select_all),
                        onClick = {
                            viewModel.toggleSelectAllVisible(visibleActiveItems.map { it.path })
                        },
                    )
                } else {
                    ViperTopBarIconButton(
                        symbol = MiuixIcons.Symbol.SelectAll,
                        contentDescription = stringResource(R.string.cloud_action_multi_select),
                        onClick = { viewModel.enterSelectionMode() },
                    )
                    ViperTopBarIconButton(
                        symbol = MiuixIcons.Symbol.Refresh,
                        contentDescription = stringResource(R.string.cloud_action_refresh),
                        onClick = { viewModel.loadCatalog(forceRefresh = true) },
                    )
                }
            }
        },
        topBarBottomContent = { contentBackdrop ->
            if (readyCatalog != null) {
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
                visible = isSelectionMode || batchProgress != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                CloudSelectionBottomBar(
                    selectedCount = selectedPaths.size,
                    selectedBytes = selectedTotalBytes,
                    batchProgress = batchProgress,
                    onClearSelection = viewModel::clearSelection,
                    onCancelBatch = viewModel::cancelBatchDownload,
                    onDownloadBatch = {
                        val shouldConfirm =
                            selectedTotalBytes >= BATCH_CONFIRM_THRESHOLD_BYTES ||
                                selectedPaths.any { path ->
                                    val item = selectedItemsLookup[path] ?: return@any false
                                    isItemInstalled(item, installedPresets, installedDdcs, installedKernels)
                                }
                        if (shouldConfirm) {
                            batchConfirmCount = selectedPaths.size
                            batchConfirmSizeLabel = Formatter.formatShortFileSize(context, selectedTotalBytes)
                            mountBatchConfirm = true
                            showBatchConfirm = true
                        } else {
                            viewModel.downloadSelected(onLocalFilesChanged)
                        }
                    },
                )
            }
        },
        dialogs = {
            val pendingPreset = presetActionTarget
            if (mountPresetActionDialog && pendingPreset != null) {
                CloudPresetActionDialog(
                    item = pendingPreset,
                    installed = presetActionInstalled,
                    previewState = presetPreviewState,
                    show = showPresetActionDialog,
                    onDownloadAndApply = {
                        showPresetActionDialog = false
                        viewModel.downloadSingle(
                            item = pendingPreset,
                            onLocalFilesChanged = onLocalFilesChanged,
                            applyAfterDownload = true,
                            onApplyPreset = onApplyPreset,
                        )
                    },
                    onDownloadOnly = {
                        showPresetActionDialog = false
                        viewModel.downloadSingle(
                            item = pendingPreset,
                            onLocalFilesChanged = onLocalFilesChanged,
                        )
                    },
                    onDismiss = { showPresetActionDialog = false },
                    onDismissFinished = {
                        if (!showPresetActionDialog) {
                            mountPresetActionDialog = false
                            presetActionTarget = null
                            viewModel.clearPresetPreview()
                        }
                    },
                )
            }

            val pendingItem = overwriteTarget
            if (mountOverwriteDialog && pendingItem != null) {
                ConfirmDialog(
                    title = stringResource(R.string.cloud_overwrite_title),
                    body = stringResource(R.string.cloud_overwrite_confirm, pendingItem.displayName),
                    confirmLabel = stringResource(R.string.cloud_action_download),
                    onConfirm = {
                        showOverwriteDialog = false
                        viewModel.downloadSingle(pendingItem, onLocalFilesChanged)
                    },
                    onDismiss = { showOverwriteDialog = false },
                    show = showOverwriteDialog,
                    onDismissFinished = {
                        if (!showOverwriteDialog) {
                            mountOverwriteDialog = false
                            overwriteTarget = null
                        }
                    },
                )
            }

            if (mountBatchConfirm) {
                ConfirmDialog(
                    title = stringResource(R.string.cloud_batch_confirm_title),
                    body = stringResource(R.string.cloud_batch_confirm_body, batchConfirmCount, batchConfirmSizeLabel),
                    confirmLabel = stringResource(R.string.cloud_action_download),
                    onConfirm = {
                        showBatchConfirm = false
                        viewModel.downloadSelected(onLocalFilesChanged)
                    },
                    onDismiss = { showBatchConfirm = false },
                    show = showBatchConfirm,
                    onDismissFinished = {
                        if (!showBatchConfirm) mountBatchConfirm = false
                    },
                )
            }
        },
    ) { paddingValues, scrollModifier ->
        val snackbarHostState = LocalViperSnackbarHostState.current
        LaunchedEffect(viewModel, snackbarHostState) {
            viewModel.events.collect { event ->
                val message =
                    when (event) {
                        is CloudUiEvent.SingleDownloaded -> {
                            val sizeLabel = Formatter.formatShortFileSize(context, event.totalDownloadedBytes)
                            val assetsLabel = event.companionNames.joinToString(", ")
                            when {
                                event.applied && event.companionNames.isNotEmpty() ->
                                    context.getString(
                                        R.string.cloud_downloaded_applied_companions,
                                        event.name,
                                        sizeLabel,
                                        assetsLabel,
                                    )

                                event.applied ->
                                    context.getString(R.string.cloud_downloaded_applied, event.name, sizeLabel)

                                event.companionNames.isNotEmpty() ->
                                    context.getString(
                                        R.string.cloud_downloaded_with_companions,
                                        event.name,
                                        sizeLabel,
                                        assetsLabel,
                                    )

                                else ->
                                    context.getString(R.string.cloud_downloaded_single, event.name, sizeLabel)
                            }
                        }

                        is CloudUiEvent.BatchFinished -> {
                            val summary = event.summary
                            val sizeLabel = Formatter.formatShortFileSize(context, summary.totalDownloadedBytes)
                            if (summary.companionCount > 0) {
                                context.getString(
                                    R.string.cloud_batch_done_companions,
                                    summary.succeededCount,
                                    summary.requestedCount,
                                    sizeLabel,
                                    summary.companionCount,
                                )
                            } else {
                                context.getString(
                                    R.string.cloud_batch_done,
                                    summary.succeededCount,
                                    summary.requestedCount,
                                    sizeLabel,
                                )
                            }
                        }

                        is CloudUiEvent.BatchCancelled -> {
                            context.getString(R.string.cloud_batch_cancelled, event.completed, event.total)
                        }

                        is CloudUiEvent.Error -> {
                            context.getString(R.string.cloud_download_failed, event.name, event.detail)
                        }
                    }
                val duration =
                    if (event is CloudUiEvent.Error || event is CloudUiEvent.BatchFinished) {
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
        val horizontalPadding = PaddingValues(start = horizontalStart, end = horizontalEnd)
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val baseListPadding =
            PaddingValues(
                start = horizontalStart,
                end = horizontalEnd,
                top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                bottom = maxOf(paddingValues.calculateBottomPadding(), imeBottom) + UiDimens.Standard,
            )

        when (val state = catalogState) {
            CloudCatalogUiState.Loading -> {
                LazyColumn(
                    contentPadding = baseListPadding,
                    overscrollEffect = null,
                    modifier = scrollModifier,
                ) {
                    centeredLoadingItem(R.string.cloud_loading)
                }
            }

            is CloudCatalogUiState.Error -> {
                LazyColumn(
                    contentPadding = baseListPadding,
                    overscrollEffect = null,
                    modifier = scrollModifier,
                ) {
                    item(key = "cloud_error", contentType = "cloud_error") {
                        Box(
                            modifier = Modifier.fillParentMaxSize().padding(horizontal = UiDimens.Standard),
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
                                )
                                Button(
                                    onClick = { viewModel.loadCatalog(forceRefresh = true) },
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_retry),
                                        style = MiuixTheme.textStyles.button,
                                        color = ButtonDefaults.buttonColorsPrimary().contentColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is CloudCatalogUiState.Ready -> {
                val catalog = state.catalog
                PullToRefresh(
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.loadCatalog(forceRefresh = true) },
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
                                    onTriggered = { tabCoordinator.cancelAndSync() },
                                ),
                    ) { pageIndex ->
                        val pageKind = CloudResourceKind.entries[pageIndex]
                        val rawItems =
                            remember(catalog, pageKind) {
                                when (pageKind) {
                                    CloudResourceKind.PRESET -> catalog.presets
                                    CloudResourceKind.DDC -> catalog.ddcs
                                    CloudResourceKind.KERNEL -> catalog.kernels
                                }
                            }
                        val indexed by remember(rawItems, itemComparator) {
                            derivedStateOf {
                                val query = searchState.text.toString().trim()
                                val filtered =
                                    if (query.isEmpty()) {
                                        rawItems
                                    } else {
                                        rawItems.filter { it.displayName.contains(query, ignoreCase = true) }
                                    }
                                buildAlphabetIndex(
                                    items = filtered,
                                    comparator = itemComparator,
                                    nameSelector = { it.displayName },
                                )
                            }
                        }
                        CloudResourcePage(
                            indexed = indexed,
                            totalRepoCount = rawItems.size,
                            staleError = state.staleError,
                            searchState = searchState,
                            listState = listStates[pageIndex],
                            contentPadding = baseListPadding,
                            horizontalPadding = horizontalPadding,
                            scrollModifier = scrollModifier,
                            isSelectionMode = isSelectionMode,
                            selectedPaths = selectedPaths,
                            downloadingPaths = downloadingPaths,
                            installedPresets = installedPresets,
                            installedDdcs = installedDdcs,
                            installedKernels = installedKernels,
                            onSearchAction = { keyboardController?.hide() },
                            onJumpScroll = { isAtTop ->
                                if (isAtTop) {
                                    scrollBehavior.state.heightOffset = 0f
                                    scrollBehavior.state.contentOffset = 0f
                                } else {
                                    scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit
                                }
                            },
                            onItemClick = { item, installed ->
                                when {
                                    isSelectionMode -> viewModel.toggleSelection(item.path)

                                    item.kind == CloudResourceKind.PRESET -> {
                                        presetActionTarget = item
                                        presetActionInstalled = installed
                                        mountPresetActionDialog = true
                                        showPresetActionDialog = true
                                        viewModel.inspectPreset(item)
                                    }

                                    installed -> {
                                        overwriteTarget = item
                                        mountOverwriteDialog = true
                                        showOverwriteDialog = true
                                    }

                                    else -> viewModel.downloadSingle(item, onLocalFilesChanged)
                                }
                            },
                            onItemLongClick = { item ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isSelectionMode) {
                                    viewModel.toggleSelection(item.path)
                                } else {
                                    viewModel.enterSelectionMode(item.path)
                                }
                            },
                            semanticErrorColor = semanticColors.logLevelError,
                            semanticSuccessColor = semanticColors.statusActiveGreen,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudResourcePage(
    indexed: AlphabetIndexData<CloudRepoItem>,
    totalRepoCount: Int,
    staleError: String?,
    searchState: TextFieldState,
    listState: LazyListState,
    contentPadding: PaddingValues,
    horizontalPadding: PaddingValues,
    scrollModifier: Modifier,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    downloadingPaths: Set<String>,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
    onSearchAction: () -> Unit,
    onJumpScroll: (isAtTop: Boolean) -> Unit,
    onItemClick: (CloudRepoItem, Boolean) -> Unit,
    onItemLongClick: (CloudRepoItem) -> Unit,
    semanticErrorColor: androidx.compose.ui.graphics.Color,
    semanticSuccessColor: androidx.compose.ui.graphics.Color,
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
            modifier = scrollModifier,
        ) {
            item(key = "cloud_controls", contentType = "cloud_controls") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CloudSearchField(
                        state = searchState,
                        onSearchAction = onSearchAction,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (staleError != null) {
                        Spacer(modifier = Modifier.height(UiDimens.Medium))
                        Card(
                            insideMargin = PaddingValues(UiDimens.Large),
                            modifier = Modifier.fillMaxWidth(),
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
                    Text(
                        text = "${items.size} / $totalRepoCount",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(vertical = UiDimens.XSmall),
                    )
                }
            }

            if (items.isEmpty()) {
                item(key = "cloud_empty", contentType = "cloud_empty") {
                    Box(modifier = Modifier.padding(horizontal = UiDimens.Standard)) {
                        DialogEmptyState(text = stringResource(R.string.cloud_empty))
                    }
                }
            } else {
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formattedSize,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    if (installed) {
                                        Text(
                                            text = " · ${stringResource(R.string.cloud_installed_label)}",
                                            style = MiuixTheme.textStyles.footnote1,
                                            fontWeight = FontWeight.Medium,
                                            color = semanticSuccessColor,
                                        )
                                    }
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
                                            contentDescription = stringResource(R.string.cloud_installed_label),
                                            weight = SymbolWeights.Medium,
                                            tint = semanticSuccessColor,
                                            modifier = Modifier.size(UiDimens.IconSmall),
                                        )
                                        if (!isSelectionMode) {
                                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                                            Symbol(
                                                symbol = MiuixIcons.Symbol.Download,
                                                contentDescription = stringResource(R.string.cloud_action_download),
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
                                        contentDescription = stringResource(R.string.cloud_action_download),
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
        }
        if (showFastScroller) {
            AlphabetFastScroller(
                listState = listState,
                sectionFirstIndex = indexed.sectionFirstIndex,
                indexToSection = indexed.indexToSection,
                contentPadding =
                    PaddingValues(
                        start = horizontalPadding.calculateStartPadding(layoutDirection),
                        end = horizontalPadding.calculateEndPadding(layoutDirection),
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
                headerCount = 1,
                onJumpScroll = onJumpScroll,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
private fun CloudSearchField(
    state: TextFieldState,
    onSearchAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasQuery = state.text.isNotEmpty()
    TextField(
        state = state,
        label = stringResource(R.string.cloud_search_hint),
        useLabelAsPlaceholder = true,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearchAction() },
        leadingIcon = {
            Symbol(
                symbol = MiuixIcons.Symbol.Search,
                contentDescription = null,
                weight = SymbolWeights.Regular,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier =
                    Modifier
                        .padding(start = UiDimens.Standard, end = UiDimens.Medium)
                        .size(UiDimens.IconMedium),
            )
        },
        trailingIcon =
            if (hasQuery) {
                {
                    SearchClearButton(
                        onClick = { state.clearText() },
                        contentDescription = stringResource(R.string.action_clear),
                        modifier =
                            Modifier.defaultMinSize(
                                minWidth = UiDimens.MinTouchTarget,
                                minHeight = UiDimens.MinTouchTarget,
                            ),
                    )
                }
            } else {
                null
            },
        modifier = modifier,
    )
}

@Composable
private fun CloudSelectionBottomBar(
    selectedCount: Int,
    selectedBytes: Long,
    batchProgress: CloudBatchProgress?,
    onClearSelection: () -> Unit,
    onCancelBatch: () -> Unit,
    onDownloadBatch: () -> Unit,
) {
    val context = LocalContext.current
    ViperGlassBottomBar {
        if (batchProgress != null) {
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
                                batchProgress.completed,
                                batchProgress.total,
                                batchProgress.currentName,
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
                    text = stringResource(android.R.string.cancel),
                    onClick = onCancelBatch,
                )
            }
        } else {
            val formattedTotal =
                remember(selectedBytes, context) {
                    Formatter.formatShortFileSize(context, selectedBytes)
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
                        text = stringResource(R.string.cloud_selected_count, selectedCount),
                        style = MiuixTheme.textStyles.headline2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selectedCount > 0) {
                        Text(
                            text = formattedTotal,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(
                        text = stringResource(R.string.cloud_action_download),
                        style = MiuixTheme.textStyles.button,
                        color =
                            if (selectedCount > 0) {
                                ButtonDefaults.buttonColorsPrimary().contentColor
                            } else {
                                ButtonDefaults.buttonColorsPrimary().disabledContentColor
                            },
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
        Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Large)) {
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
                                    val kindLabel =
                                        when (asset.kind) {
                                            CloudResourceKind.DDC -> stringResource(R.string.cloud_tab_ddc)
                                            CloudResourceKind.KERNEL -> stringResource(R.string.cloud_tab_kernels)
                                            CloudResourceKind.PRESET -> stringResource(R.string.cloud_tab_presets)
                                        }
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
