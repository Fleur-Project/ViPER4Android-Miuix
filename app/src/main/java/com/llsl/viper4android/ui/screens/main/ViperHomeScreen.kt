package com.llsl.viper4android.ui.screens.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.LocalViperContentBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperLayeredScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.components.viperPageScroll
import com.llsl.viper4android.ui.screens.device.DevicesTabContent
import com.llsl.viper4android.ui.screens.home.HomePage
import com.llsl.viper4android.ui.screens.preset.PresetSearchOverlay
import com.llsl.viper4android.ui.screens.preset.PresetsTabContent
import com.llsl.viper4android.ui.screens.preset.PresetsTabDialogs
import com.llsl.viper4android.ui.screens.settings.SettingsTabContent
import com.llsl.viper4android.ui.screens.settings.readAppVersionInfo
import com.llsl.viper4android.ui.screens.status.DriverStatusDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Device
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

const val HOME_PAGE_COUNT = 5
private const val TAB_HOME = 0
private const val TAB_TUNE = 1
private const val TAB_DEVICES = 2
private const val TAB_PRESETS = 3
private const val TAB_SETTINGS = 4

@Stable
class HomePagerCoordinator(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null
    private var generation: Int = 0

    fun select(target: Int) {
        if (target !in 0 until pagerState.pageCount) return
        if (target == selectedPage && !isNavigating) return

        val token = ++generation
        navJob?.cancel()
        selectedPage = target
        isNavigating = true
        navJob =
            scope.launch {
                try {
                    if (abs(target - pagerState.currentPage) > 1) {
                        pagerState.scrollToPage(target)
                    } else {
                        pagerState.springAnimateToPage(target)
                    }
                } finally {
                    if (token == generation) {
                        isNavigating = false
                        selectedPage = pagerState.currentPage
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
        selectedPage = pagerState.currentPage
    }

    fun snapTo(target: Int) {
        if (target !in 0 until pagerState.pageCount) return
        ++generation
        navJob?.cancel()
        navJob = null
        isNavigating = false
        selectedPage = target
        pagerState.requestScrollToPage(target)
    }

    fun syncFromPager() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberHomePagerCoordinator(
    pagerState: PagerState,
    scope: CoroutineScope = rememberCoroutineScope(),
): HomePagerCoordinator =
    remember(pagerState, scope) {
        HomePagerCoordinator(pagerState, scope)
    }

@Composable
fun ViperHomeScreen(
    viewModel: MainViewModel,
    pagerCoordinator: HomePagerCoordinator,
    isTopRoute: Boolean,
    onOpenDeviceDetail: (String) -> Unit,
    onOpenPresetDetail: (Long) -> Unit,
    onOpenCloudPresets: () -> Unit,
    onOpenAppFilter: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDebugLog: () -> Unit,
    onOpenEqEditor: (Int) -> Unit,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveSettingsOnBackground()
    }

    val pagerState = pagerCoordinator.pagerState
    val coroutineScope = rememberCoroutineScope()
    var tuneCategory by rememberSaveable { mutableStateOf(TuneCategory.All) }

    var presetSearchExpanded by remember { mutableStateOf(false) }
    val searchBarAlpha = rememberGlassSearchBarAlpha(presetSearchExpanded)

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled = isTopRoute && !presetSearchExpanded && pagerCoordinator.selectedPage != TAB_HOME,
        onBackCompleted = { pagerCoordinator.select(TAB_HOME) },
    )

    LaunchedEffect(pagerState.currentPage) {
        pagerCoordinator.syncFromPager()
        if (pagerState.currentPage != TAB_PRESETS) {
            presetSearchExpanded = false
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage == TAB_HOME) {
            viewModel.queryDriverStatus()
        }
    }

    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val lastLoadedName by viewModel.lastLoadedName.collectAsStateWithLifecycle()

    var showDriverStatusDialog by remember { mutableStateOf(false) }
    var mountDriverStatusDialog by remember { mutableStateOf(false) }
    var showSavePresetInput by remember { mutableStateOf(false) }
    var showClearAllPresetsConfirm by remember { mutableStateOf(false) }

    if (showDriverStatusDialog) {
        LaunchedEffect(Unit) {
            while (true) {
                viewModel.queryDriverStatus()
                delay(500.milliseconds)
            }
        }
    }

    val context = LocalContext.current
    val appVersionName = remember(context) { readAppVersionInfo(context).versionName }

    val clearAllProgressStr = stringResource(R.string.preset_clear_all_progress)
    val clearedStr = stringResource(R.string.preset_cleared)
    val homeScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val tuneScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val devicesScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val presetsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val settingsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val scrollBehaviors =
        remember(
            homeScrollBehavior,
            tuneScrollBehavior,
            devicesScrollBehavior,
            presetsScrollBehavior,
            settingsScrollBehavior,
        ) {
            listOf(
                homeScrollBehavior,
                tuneScrollBehavior,
                devicesScrollBehavior,
                presetsScrollBehavior,
                settingsScrollBehavior,
            )
        }
    val homeListState = rememberLazyListState()
    val tuneListState = rememberLazyListState()
    val devicesListState = rememberLazyListState()
    val presetsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val listStates =
        remember(homeListState, tuneListState, devicesListState, presetsListState, settingsListState) {
            listOf(homeListState, tuneListState, devicesListState, presetsListState, settingsListState)
        }

    fun selectTuneCategory(category: TuneCategory) {
        if (tuneCategory == category) return
        tuneCategory = category
        tuneScrollBehavior.state.heightOffset = 0f
        tuneScrollBehavior.state.contentOffset = 0f
        coroutineScope.launch { tuneListState.scrollToItem(0) }
    }

    val currentPage = pagerCoordinator.selectedPage
    val isContentScrolled by remember(pagerCoordinator, listStates, scrollBehaviors) {
        derivedStateOf {
            val page = pagerCoordinator.selectedPage
            listStates[page].canScrollBackward || scrollBehaviors[page].state.overscrollOffset < -1f
        }
    }

    val tuneLabel = stringResource(R.string.tab_tune)
    val homeLabel = stringResource(R.string.tab_home)
    val devicesLabel = stringResource(R.string.menu_devices)
    val presetsLabel = stringResource(R.string.menu_presets)
    val settingsLabel = stringResource(R.string.menu_settings)
    val navItems =
        remember(homeLabel, tuneLabel, devicesLabel, presetsLabel, settingsLabel) {
            listOf(
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.HomeButton.toImageVector(weight = SymbolWeights.Medium),
                    label = homeLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Tune.toImageVector(weight = SymbolWeights.Medium),
                    label = tuneLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Device.toImageVector(weight = SymbolWeights.Medium),
                    label = devicesLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Playlist.toImageVector(weight = SymbolWeights.Medium),
                    label = presetsLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Medium),
                    label = settingsLabel,
                ),
            )
        }

    val topBarTitle =
        when (currentPage) {
            TAB_HOME -> stringResource(R.string.app_name)
            TAB_TUNE -> stringResource(R.string.tab_tune)
            TAB_DEVICES -> stringResource(R.string.device_dialog_title)
            TAB_PRESETS -> stringResource(R.string.menu_presets)
            TAB_SETTINGS -> stringResource(R.string.menu_settings)
            else -> stringResource(R.string.app_name)
        }
    val tuneCategoryLabels =
        TuneCategory.entries.map { category ->
            stringResource(category.labelRes)
        }

    val pagerFlingBehavior =
        PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )
    val railState = rememberGlassNavigationRailState(initialExpanded = true)
    val navRailExpandStr = stringResource(R.string.nav_rail_expand)
    val navRailCollapseStr = stringResource(R.string.nav_rail_collapse)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val railClearanceModifier = Modifier.railStartClearance(railState = railState, enabled = isWideWindow)

        ViperLayeredScaffold(
            topBar = { contentBackdrop ->
                val centerObstructionStart =
                    if (isWideWindow && !railState.expanded && railState.collapsedWidth > 0.dp) {
                        railState.collapsedStart
                    } else {
                        Dp.Unspecified
                    }
                GlassTopAppBar(
                    title = topBarTitle,
                    isContentScrolled = isContentScrolled,
                    contentModifier =
                        railClearanceModifier
                            .glassSearchBarTransition(presetSearchExpanded) { searchBarAlpha.value }
                            .then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    expandable = !isWideWindow,
                    progressiveBlur = contentBackdrop != null,
                    backdrop = contentBackdrop,
                    scrollBehavior = scrollBehaviors[currentPage],
                    centerObstructionStart = centerObstructionStart,
                    actions = {
                        when (currentPage) {
                            TAB_HOME,
                            TAB_TUNE,
                            -> {
                                ViperTopBarIconButton(
                                    symbol = MiuixIcons.Symbol.Info,
                                    contentDescription = stringResource(R.string.menu_driver_status),
                                    onClick = {
                                        mountDriverStatusDialog = true
                                        showDriverStatusDialog = true
                                    },
                                )
                                if (debugMode) {
                                    ViperTopBarIconButton(
                                        symbol = MiuixIcons.Symbol.Log1,
                                        contentDescription = stringResource(R.string.debug_log_title),
                                        onClick = onOpenDebugLog,
                                    )
                                }
                            }

                            TAB_PRESETS -> {
                                ViperTopBarIconButton(
                                    symbol = MiuixIcons.Symbol.CloudFill,
                                    contentDescription = stringResource(R.string.cloud_presets_title),
                                    onClick = onOpenCloudPresets,
                                )
                                if (!presets.isNullOrEmpty()) {
                                    ViperTopBarIconButton(
                                        symbol = MiuixIcons.Symbol.Search,
                                        contentDescription = stringResource(R.string.preset_search),
                                        onClick = { presetSearchExpanded = true },
                                    )
                                    ViperTopBarIconButton(
                                        symbol = MiuixIcons.Symbol.Delete,
                                        contentDescription = stringResource(R.string.preset_clear_all),
                                        onClick = { showClearAllPresetsConfirm = true },
                                    )
                                }
                                ViperTopBarIconButton(
                                    symbol = MiuixIcons.Symbol.Add,
                                    contentDescription = stringResource(R.string.preset_save_current),
                                    onClick = { showSavePresetInput = true },
                                )
                            }
                        }
                    },
                    bottomContent = {
                        AnimatedVisibility(
                            visible = currentPage == TAB_TUNE,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            GlassScrollableTabRow(
                                tabs = tuneCategoryLabels,
                                selectedIndex = tuneCategory.ordinal,
                                onSelect = { index -> selectTuneCategory(TuneCategory.entries[index]) },
                                backdrop = contentBackdrop,
                                surfaceAlpha = if (isContentScrolled) 1f else 0f,
                                contentPadding = PaddingValues(horizontal = GlassTopAppBarDefaults.HorizontalPadding),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = UiDimens.Compact, bottom = UiDimens.Large),
                            )
                        }
                    },
                )
            },
            bottomBar = { contentBackdrop ->
                if (!isWideWindow) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassNavigationBar(
                            items = navItems,
                            selectedIndex = pagerCoordinator.selectedPage,
                            onSelect = pagerCoordinator::select,
                            backdrop = contentBackdrop,
                            visible = !presetSearchExpanded,
                            modifier =
                                Modifier
                                    .padding(horizontal = UiDimens.NavBarHorizontalPadding)
                                    .widthIn(max = UiDimens.NavBarMaxContentWidth),
                        )
                    }
                }
            },
            overlay = {
                val snackbarHostState = LocalViperSnackbarHostState.current
                if (isWideWindow) {
                    GlassNavigationRail(
                        items = navItems,
                        selectedIndex = pagerCoordinator.selectedPage,
                        onSelect = pagerCoordinator::select,
                        backdrop = LocalViperContentBackdrop.current,
                        state = railState,
                        expandContentDescription = navRailExpandStr,
                        collapseContentDescription = navRailCollapseStr,
                        modifier =
                            Modifier
                                .graphicsLayer { alpha = searchBarAlpha.value }
                                .then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    )
                }

                if (mountDriverStatusDialog) {
                    DriverStatusDialog(
                        driverStatus = driverStatus,
                        show = showDriverStatusDialog,
                        onDismiss = { showDriverStatusDialog = false },
                        onDismissFinished = {
                            if (!showDriverStatusDialog) mountDriverStatusDialog = false
                        },
                    )
                }

                PresetsTabDialogs(
                    presetsCount = presets?.size ?: 0,
                    showSaveInput = showSavePresetInput,
                    showClearAllConfirm = showClearAllPresetsConfirm,
                    onSave = viewModel::savePreset,
                    onClearAll = {
                        viewModel.clearAllPresets(
                            notificationTitle = clearAllProgressStr,
                            successStr = clearedStr,
                        ) { count ->
                            coroutineScope.showViperSnackbar(snackbarHostState, "$clearedStr: $count")
                        }
                    },
                    onDismissSave = { showSavePresetInput = false },
                    onDismissClearAll = { showClearAllPresetsConfirm = false },
                )

                PresetSearchOverlay(
                    expanded = presetSearchExpanded,
                    presets = presets.orEmpty(),
                    lastLoadedName = lastLoadedName,
                    onSelectPreset = onOpenPresetDetail,
                    onDismissRequest = { presetSearchExpanded = false },
                )
            },
        ) { paddingValues ->
            val layoutDirection = LocalLayoutDirection.current
            val horizontalInsetStart = paddingValues.calculateStartPadding(layoutDirection)
            val horizontalInsetEnd = paddingValues.calculateEndPadding(layoutDirection)
            val listContentPadding =
                PaddingValues(
                    start = horizontalInsetStart + UiDimens.Standard,
                    end = horizontalInsetEnd + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )
            val tuneContentPadding =
                PaddingValues(
                    start = horizontalInsetStart,
                    end = horizontalInsetEnd,
                    top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                userScrollEnabled = false,
                overscrollEffect = null,
                flingBehavior = pagerFlingBehavior,
                pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                modifier =
                    railClearanceModifier
                        .fillMaxSize()
                        .pagerGestureOverride(
                            pagerState = pagerState,
                            flingBehavior = pagerFlingBehavior,
                            enabled = !presetSearchExpanded,
                            onTriggered = { pagerCoordinator.cancelAndSync() },
                        ).then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
            ) { page ->
                val pageScrollModifier = Modifier.viperPageScroll(scrollBehaviors[page])
                when (page) {
                    TAB_HOME -> {
                        HomePage(
                            viewModel = viewModel,
                            listState = listStates[page],
                            contentPadding = listContentPadding,
                            onOpenTuneCategory = { category ->
                                selectTuneCategory(category)
                                pagerCoordinator.select(TAB_TUNE)
                            },
                            onSaveCurrent = { showSavePresetInput = true },
                            onOpenPresets = { pagerCoordinator.select(TAB_PRESETS) },
                            modifier = pageScrollModifier,
                        )
                    }

                    TAB_TUNE -> {
                        TunePage(
                            viewModel = viewModel,
                            category = tuneCategory,
                            listState = listStates[page],
                            contentPadding = tuneContentPadding,
                            onOpenHome = { pagerCoordinator.select(TAB_HOME) },
                            onOpenEqEditor = onOpenEqEditor,
                            modifier = pageScrollModifier,
                        )
                    }

                    TAB_DEVICES -> {
                        DevicesPage(
                            viewModel = viewModel,
                            listState = listStates[page],
                            contentPadding = listContentPadding,
                            onOpenDeviceDetail = onOpenDeviceDetail,
                            modifier = pageScrollModifier,
                        )
                    }

                    TAB_PRESETS -> {
                        PresetsTabContent(
                            presets = presets,
                            lastLoadedName = lastLoadedName,
                            listState = listStates[page],
                            contentPadding = listContentPadding,
                            onSelectPreset = onOpenPresetDetail,
                            onJumpScroll = { isAtTop ->
                                val barState = presetsScrollBehavior.state
                                if (isAtTop) {
                                    barState.heightOffset = 0f
                                    barState.contentOffset = 0f
                                } else {
                                    barState.heightOffset = barState.heightOffsetLimit
                                }
                            },
                            modifier = pageScrollModifier,
                        )
                    }

                    TAB_SETTINGS -> {
                        SettingsPage(
                            viewModel = viewModel,
                            appVersionName = appVersionName,
                            listState = listStates[page],
                            contentPadding = listContentPadding,
                            onOpenAppFilter = onOpenAppFilter,
                            onOpenAbout = onOpenAbout,
                            modifier = pageScrollModifier,
                        )
                    }
                }
            }
        }
    }
}

private fun isWideScreenWindow(
    width: Dp,
    height: Dp,
): Boolean = width > 0.dp && height > 0.dp && (width >= 840.dp || (width >= 600.dp && height / width < 1.2f))

private fun Modifier.railStartClearance(
    railState: GlassNavigationRailState,
    enabled: Boolean,
): Modifier {
    if (!enabled) return this
    return this.layout { measurable, constraints ->
        val startClearancePx =
            ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * railState.progress)
                .roundToPx()
                .coerceIn(0, constraints.maxWidth)
        val placeable =
            measurable.measure(
                constraints.copy(
                    minWidth = (constraints.minWidth - startClearancePx).coerceAtLeast(0),
                    maxWidth = (constraints.maxWidth - startClearancePx).coerceAtLeast(0),
                ),
            )
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative(startClearancePx, 0)
        }
    }
}

@Composable
private fun DevicesPage(
    viewModel: MainViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenDeviceDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val devices by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
    val activeDeviceId by viewModel.activeDeviceId.collectAsStateWithLifecycle()
    DevicesTabContent(
        devices = devices,
        activeDeviceId = activeDeviceId,
        contentPadding = contentPadding,
        onSelectDevice = onOpenDeviceDetail,
        listState = listState,
        modifier = modifier,
    )
}

@Composable
private fun SettingsPage(
    viewModel: MainViewModel,
    appVersionName: String,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAppFilter: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current
    val autoStart by viewModel.autoStartEnabled.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val excludedApps by viewModel.excludedApps.collectAsStateWithLifecycle()
    val includedApps by viewModel.includedApps.collectAsStateWithLifecycle()
    val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()

    val importSuccessStr = stringResource(R.string.import_success)
    val importFailedStr = stringResource(R.string.import_failed)
    val importPresetStr = stringResource(R.string.settings_import_preset)
    val importKernelStr = stringResource(R.string.settings_import_kernel)
    val importVdcStr = stringResource(R.string.settings_import_vdc)

    val importPresetLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importPresetFiles(uris, notificationTitle = importPresetStr, successStr = importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    coroutineScope.showViperSnackbar(snackbarHostState, msg)
                }
            }
        }

    val importKernelLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importKernels(uris, notificationTitle = importKernelStr, successStr = importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    coroutineScope.showViperSnackbar(snackbarHostState, msg)
                }
            }
        }

    val importVdcLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importVdcs(uris, notificationTitle = importVdcStr, successStr = importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    coroutineScope.showViperSnackbar(snackbarHostState, msg)
                }
            }
        }

    SettingsTabContent(
        autoStartEnabled = autoStart,
        globalModeEnabled = globalMode,
        appFilterMode = appFilterMode,
        excludedAppsCount = excludedApps.size,
        includedAppsCount = includedApps.size,
        appVersionName = appVersionName,
        contentPadding = contentPadding,
        onAutoStartChanged = viewModel::toggleAutoStart,
        onGlobalModeChanged = viewModel::toggleGlobalMode,
        onOpenAppFilter = onOpenAppFilter,
        onImportPreset = { importPresetLauncher.launch(arrayOf("application/json")) },
        onImportKernel = {
            importKernelLauncher.launch(
                arrayOf(
                    "audio/*",
                    "application/octet-stream",
                    "*/*",
                ),
            )
        },
        onImportVdc = { importVdcLauncher.launch(arrayOf("*/*")) },
        onOpenAbout = onOpenAbout,
        listState = listState,
        modifier = modifier,
    )
}
