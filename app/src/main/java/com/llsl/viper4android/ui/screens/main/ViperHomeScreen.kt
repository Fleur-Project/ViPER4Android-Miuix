package com.llsl.viper4android.ui.screens.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.LocalViperContentBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperLayeredScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.liquid.LiquidBottomTabs
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.components.viperPageScroll
import com.llsl.viper4android.ui.screens.device.DevicesTabContent
import com.llsl.viper4android.ui.screens.home.FavoriteOrderSheet
import com.llsl.viper4android.ui.screens.home.HomePage
import com.llsl.viper4android.ui.screens.home.QuickControlsCustomizeSheet
import com.llsl.viper4android.ui.screens.main.sections.asEffectActions
import com.llsl.viper4android.ui.screens.preset.PresetBatchImportSheet
import com.llsl.viper4android.ui.screens.preset.PresetBatchImportSummary
import com.llsl.viper4android.ui.screens.preset.PresetPackShareSheet
import com.llsl.viper4android.ui.screens.preset.PresetSearchOverlay
import com.llsl.viper4android.ui.screens.preset.PresetsTabContent
import com.llsl.viper4android.ui.screens.preset.PresetsTabDialogs
import com.llsl.viper4android.ui.screens.settings.BackupRestoreSheet
import com.llsl.viper4android.ui.screens.settings.SettingsTabContent
import com.llsl.viper4android.ui.screens.settings.SettingsUpdateDialogs
import com.llsl.viper4android.ui.screens.settings.readAppVersionInfo
import com.llsl.viper4android.ui.screens.setup.DriverDownloadDialogHost
import com.llsl.viper4android.ui.screens.setup.DriverDownloadState
import com.llsl.viper4android.ui.screens.status.DiagnosticInput
import com.llsl.viper4android.ui.screens.status.DriverStatusDialog
import com.llsl.viper4android.ui.screens.status.classifyOutputKind
import com.llsl.viper4android.ui.screens.status.diagnoseProcessing
import com.llsl.viper4android.ui.theme.ViperThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.icon.symbol.Device
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import kotlin.time.Duration.Companion.milliseconds
import com.kyant.backdrop.backdrops.layerBackdrop as liquidLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberLiquidLayerBackdrop

private const val TAB_HOME = 0
private const val TAB_TUNE = 1
private const val TAB_DEVICES = 2
private const val TAB_PRESETS = 3
private const val TAB_SETTINGS = 4

@Composable
fun ViperHomeScreen(
    viewModel: MainViewModel,
    pagerCoordinator: HomePagerCoordinator,
    isTopRoute: Boolean,
    onOpenDeviceDetail: (String) -> Unit,
    onOpenPresetDetail: (Long) -> Unit,
    onOpenCloudPresets: () -> Unit,
    onOpenAudioAssets: () -> Unit = {},
    onOpenAppFilter: () -> Unit,
    onOpenAppearance: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onOpenDebugLog: () -> Unit,
    onOpenEqEditor: (Int) -> Unit,
    onOpenSetup: () -> Unit,
    onOpenImportReview: () -> Unit = {},
    pendingImportSnackbarRes: Int? = null,
    onImportSnackbarConsumed: () -> Unit = {},
) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveSettingsOnBackground()
    }

    val pagerState = pagerCoordinator.pagerState
    val coroutineScope = rememberCoroutineScope()
    var tuneCategory by rememberSaveable { mutableStateOf(TuneCategory.All) }

    var presetSearchExpanded by remember { mutableStateOf(false) }
    var showPresetsMoreMenu by remember { mutableStateOf(false) }
    val presetsMoreAnchor = rememberGlassPopupAnchor()
    var showTuneMoreMenu by remember { mutableStateOf(false) }
    val tuneMoreAnchor = rememberGlassPopupAnchor()
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var mountResetAllConfirm by remember { mutableStateOf(false) }
    var showBackupRestoreSheet by remember { mutableStateOf(false) }
    var mountBackupRestoreSheet by remember { mutableStateOf(false) }
    var showPresetPackSheet by remember { mutableStateOf(false) }
    var mountPresetPackSheet by remember { mutableStateOf(false) }
    val searchBarAlpha = rememberGlassSearchBarAlpha(presetSearchExpanded)

    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val driverDownloadState by viewModel.driverDownloadState.collectAsStateWithLifecycle()
    val batchImportSummary by viewModel.presetBatchImportSummary.collectAsStateWithLifecycle()
    val quickControlKeys by viewModel.quickControlKeys.collectAsStateWithLifecycle()
    val favoritePresets by viewModel.favoritePresets.collectAsStateWithLifecycle()
    val favoriteOrders by viewModel.favoriteOrders.collectAsStateWithLifecycle()
    val activeDeviceId by viewModel.activeDeviceId.collectAsStateWithLifecycle()
    val activeDeviceName by viewModel.activeDeviceName.collectAsStateWithLifecycle()
    val deviceSettingsList by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
    var showCustomizeQuickControls by remember { mutableStateOf(false) }
    var mountCustomizeQuickControls by remember { mutableStateOf(false) }
    var customizeQuickControlsSession by remember { mutableIntStateOf(0) }
    var showFavoriteOrderSheet by remember { mutableStateOf(false) }
    var mountFavoriteOrderSheet by remember { mutableStateOf(false) }
    var favoriteOrderSheetSession by remember { mutableIntStateOf(0) }
    var mountBatchImportSheet by remember { mutableStateOf(false) }
    var lastBatchImportSummary by remember { mutableStateOf(PresetBatchImportSummary()) }
    var batchImportSheetSession by remember { mutableIntStateOf(0) }
    var showDriverStatusDialog by remember { mutableStateOf(false) }
    var mountDriverStatusDialog by remember { mutableStateOf(false) }
    var showSavePresetInput by remember { mutableStateOf(false) }
    var showClearAllPresetsConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(batchImportSummary.show, batchImportSummary) {
        if (batchImportSummary.show) {
            batchImportSheetSession++
            lastBatchImportSummary = batchImportSummary
            mountBatchImportSheet = true
        }
    }

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled =
            isTopRoute &&
                !presetSearchExpanded &&
                !showCustomizeQuickControls &&
                !showFavoriteOrderSheet &&
                !batchImportSummary.show &&
                !showDriverStatusDialog &&
                !showSavePresetInput &&
                !showClearAllPresetsConfirm &&
                !showResetAllConfirm &&
                !showBackupRestoreSheet &&
                !showPresetPackSheet &&
                updateState.release == null &&
                !driverDownloadState.dialogOpen &&
                pagerCoordinator.selectedPage != TAB_HOME,
        onBackCompleted = { pagerCoordinator.select(TAB_HOME) },
    )

    LaunchedEffect(pagerState.currentPage) {
        pagerCoordinator.syncFromPager()
        if (pagerState.currentPage != TAB_PRESETS) {
            presetSearchExpanded = false
            showPresetsMoreMenu = false
        }
        if (pagerState.currentPage != TAB_TUNE) {
            showTuneMoreMenu = false
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage == TAB_HOME) {
            viewModel.queryDriverStatus()
        }
    }

    if (showDriverStatusDialog) {
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    viewModel.queryDriverStatus()
                    delay(500.milliseconds)
                }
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
    val appNameLabel = stringResource(R.string.app_name)
    val tuneLabel = stringResource(R.string.tab_tune)
    val homeLabel = stringResource(R.string.tab_home)
    val devicesLabel = stringResource(R.string.menu_devices)
    val presetsLabel = stringResource(R.string.menu_presets)
    val settingsLabel = stringResource(R.string.menu_settings)
    val navItems =
        remember(homeLabel, tuneLabel, devicesLabel, presetsLabel, settingsLabel) {
            listOf(
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.HomeScreen.toImageVector(weight = SymbolWeights.Medium),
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

    val tuneAllLabel = stringResource(TuneCategory.All.labelRes)
    val tuneDynamicsLabel = stringResource(TuneCategory.Dynamics.labelRes)
    val tuneToneLabel = stringResource(TuneCategory.Tone.labelRes)
    val tuneSpaceLabel = stringResource(TuneCategory.Space.labelRes)
    val tuneOutputLabel = stringResource(TuneCategory.Output.labelRes)
    val tuneCategoryLabels =
        remember(tuneAllLabel, tuneDynamicsLabel, tuneToneLabel, tuneSpaceLabel, tuneOutputLabel) {
            listOf(tuneAllLabel, tuneDynamicsLabel, tuneToneLabel, tuneSpaceLabel, tuneOutputLabel)
        }

    val cloudPresetsLabel = stringResource(R.string.cloud_presets_title)
    val savePresetLabel = stringResource(R.string.preset_save_current)
    val clearAllPresetsLabel = stringResource(R.string.preset_clear_all)
    val presetPackLabel = stringResource(R.string.preset_pack_share_title)
    val driverStatusLabel = stringResource(R.string.menu_driver_status)
    val resetAllEffectsLabel = stringResource(R.string.tune_reset_all)
    val resetAllDoneLabel = stringResource(R.string.tune_reset_all_done)
    val tuneMoreEntries =
        remember(driverStatusLabel, resetAllEffectsLabel) {
            listOf(
                DropdownEntry(
                    items =
                        listOf(
                            DropdownItem(
                                text = driverStatusLabel,
                                onClick = {
                                    showTuneMoreMenu = false
                                    mountDriverStatusDialog = true
                                    showDriverStatusDialog = true
                                },
                            ),
                            DropdownItem(
                                text = resetAllEffectsLabel,
                                onClick = {
                                    showTuneMoreMenu = false
                                    mountResetAllConfirm = true
                                    showResetAllConfirm = true
                                },
                            ),
                        ),
                ),
            )
        }
    val presetsMoreEntries =
        remember(savePresetLabel, clearAllPresetsLabel, presetPackLabel) {
            listOf(
                DropdownEntry(
                    items =
                        listOf(
                            DropdownItem(
                                text = savePresetLabel,
                                onClick = {
                                    showPresetsMoreMenu = false
                                    showSavePresetInput = true
                                },
                            ),
                            DropdownItem(
                                text = presetPackLabel,
                                onClick = {
                                    showPresetsMoreMenu = false
                                    mountPresetPackSheet = true
                                    showPresetPackSheet = true
                                },
                            ),
                            DropdownItem(
                                text = clearAllPresetsLabel,
                                onClick = {
                                    showPresetsMoreMenu = false
                                    showClearAllPresetsConfirm = true
                                },
                            ),
                        ),
                ),
            )
        }

    val pagerFlingBehavior =
        PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )
    val railState = rememberGlassNavigationRailState(initialExpanded = true)
    val navRailExpandStr = stringResource(R.string.nav_rail_expand)
    val navRailCollapseStr = stringResource(R.string.nav_rail_collapse)
    val liquidBottomBarEnabled by viewModel.liquidBottomBarEnabled.collectAsStateWithLifecycle()
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val surfaceColor = MiuixTheme.colorScheme.surface

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        val useLiquidBottomBar = !isWideWindow && liquidBottomBarEnabled && blurEnabled && shaderSupported
        val liquidBackdrop =
            if (useLiquidBottomBar) {
                rememberLiquidLayerBackdrop(
                    onDraw = {
                        drawRect(surfaceColor)
                        drawContent()
                    },
                )
            } else {
                null
            }
        val railClearanceModifier = Modifier.railStartClearance(railState = railState, enabled = isWideWindow)

        ViperLayeredScaffold(
            floatingActionButton = { contentBackdrop ->
                AnimatedVisibility(
                    visible = pagerCoordinator.selectedPage == TAB_PRESETS && !presetSearchExpanded,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                ) {
                    GlassFloatingActionButton(
                        onClick = onOpenCloudPresets,
                        backdrop = contentBackdrop,
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.CloudFill,
                            contentDescription = cloudPresetsLabel,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(UiDimens.IconLarge),
                        )
                    }
                }
            },
            bottomBar = { contentBackdrop ->
                if (!isWideWindow) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val navModifier =
                            Modifier
                                .padding(horizontal = UiDimens.NavBarHorizontalPadding)
                                .widthIn(max = UiDimens.NavBarMaxContentWidth)
                        if (useLiquidBottomBar) {
                            LiquidBottomTabs(
                                items = navItems,
                                selectedIndex = pagerCoordinator.selectedPage,
                                onSelect = pagerCoordinator::select,
                                backdrop = liquidBackdrop,
                                visible = !presetSearchExpanded,
                                modifier = navModifier,
                            )
                        } else {
                            GlassNavigationBar(
                                items = navItems,
                                selectedIndex = pagerCoordinator.selectedPage,
                                onSelect = pagerCoordinator::select,
                                backdrop = contentBackdrop,
                                visible = !presetSearchExpanded,
                                modifier = navModifier,
                            )
                        }
                    }
                }
            },
            overlay = { overlayBackdrop ->
                val snackbarHostState = LocalViperSnackbarHostState.current
                val pendingImportMsg = pendingImportSnackbarRes?.let { stringResource(it) }
                LaunchedEffect(isTopRoute, pendingImportSnackbarRes) {
                    if (isTopRoute && pendingImportMsg != null) {
                        coroutineScope.showViperSnackbar(snackbarHostState, pendingImportMsg)
                        onImportSnackbarConsumed()
                    }
                }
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
                    HomeDriverStatusOverlay(
                        viewModel = viewModel,
                        driverDownloadState = driverDownloadState,
                        show = showDriverStatusDialog,
                        onDismiss = { showDriverStatusDialog = false },
                        onDismissFinished = {
                            if (!showDriverStatusDialog) mountDriverStatusDialog = false
                        },
                    )
                }

                HomePresetsOverlay(
                    viewModel = viewModel,
                    showSaveInput = showSavePresetInput,
                    showClearAllConfirm = showClearAllPresetsConfirm,
                    presetSearchExpanded = presetSearchExpanded,
                    clearAllProgressStr = clearAllProgressStr,
                    clearedStr = clearedStr,
                    onEmptyPresets = { showPresetsMoreMenu = false },
                    onDismissSave = { showSavePresetInput = false },
                    onDismissClearAll = { showClearAllPresetsConfirm = false },
                    onSelectPreset = onOpenPresetDetail,
                    onDismissSearch = { presetSearchExpanded = false },
                )

                GlassIconDropdownMenu(
                    show = showPresetsMoreMenu,
                    onDismissRequest = { showPresetsMoreMenu = false },
                    anchor = presetsMoreAnchor,
                    anchorContent = {
                        Symbol(
                            symbol = MiuixIcons.Symbol.More,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                        )
                    },
                    entries = presetsMoreEntries,
                    backdrop = overlayBackdrop,
                    collapseOnSelection = true,
                )

                GlassIconDropdownMenu(
                    show = showTuneMoreMenu,
                    onDismissRequest = { showTuneMoreMenu = false },
                    anchor = tuneMoreAnchor,
                    anchorContent = {
                        Symbol(
                            symbol = MiuixIcons.Symbol.More,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                        )
                    },
                    entries = tuneMoreEntries,
                    backdrop = overlayBackdrop,
                    collapseOnSelection = true,
                )

                if (mountResetAllConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.tune_reset_all_title),
                        body = stringResource(R.string.tune_reset_all_body),
                        confirmLabel = stringResource(R.string.tune_reset_all),
                        destructive = true,
                        show = showResetAllConfirm,
                        onConfirm = {
                            showResetAllConfirm = false
                            viewModel.resetAllEffects()
                            coroutineScope.showViperSnackbar(snackbarHostState, resetAllDoneLabel)
                        },
                        onDismiss = { showResetAllConfirm = false },
                        onDismissFinished = {
                            if (!showResetAllConfirm) mountResetAllConfirm = false
                        },
                    )
                }

                if (mountPresetPackSheet) {
                    HomePresetPackShareSheet(
                        viewModel = viewModel,
                        show = showPresetPackSheet,
                        onDismissRequest = { showPresetPackSheet = false },
                        onDismissFinished = {
                            if (!showPresetPackSheet) mountPresetPackSheet = false
                        },
                    )
                }

                if (mountBackupRestoreSheet) {
                    BackupRestoreSheet(
                        show = showBackupRestoreSheet,
                        appVersion = appVersionName,
                        onCreateBackup = viewModel::createBackupToUri,
                        onInspectBackup = viewModel::inspectBackupUri,
                        onRestoreBackup = viewModel::restorePendingBackup,
                        onClearPendingBackup = viewModel::clearPendingRestoreBackup,
                        onNotify = { msg -> coroutineScope.showViperSnackbar(snackbarHostState, msg) },
                        onDismissRequest = { showBackupRestoreSheet = false },
                        onDismissFinished = {
                            if (!showBackupRestoreSheet) mountBackupRestoreSheet = false
                        },
                    )
                }

                val updateOverlayActive =
                    isTopRoute &&
                        !presetSearchExpanded &&
                        !showCustomizeQuickControls &&
                        !showFavoriteOrderSheet &&
                        !showDriverStatusDialog &&
                        !showSavePresetInput &&
                        !showClearAllPresetsConfirm &&
                        !showResetAllConfirm &&
                        !showBackupRestoreSheet &&
                        !showPresetPackSheet &&
                        !driverDownloadState.dialogOpen
                LaunchedEffect(updateOverlayActive, updateState.release) {
                    if (updateOverlayActive && updateState.release != null) {
                        showPresetsMoreMenu = false
                        showTuneMoreMenu = false
                    }
                }
                SettingsUpdateDialogs(
                    appVersionName = appVersionName,
                    updateState = updateState,
                    onDownloadInstallUpdate = viewModel::downloadAndInstall,
                    onCancelDownload = viewModel::cancelDownload,
                    onDismissUpdate = viewModel::dismissUpdate,
                    active = updateOverlayActive,
                )

                HomeDriverDownloadOverlay(
                    viewModel = viewModel,
                    driverDownloadState = driverDownloadState,
                    currentAppVersion = appVersionName,
                    active =
                        isTopRoute &&
                            !presetSearchExpanded &&
                            !showCustomizeQuickControls &&
                            !showFavoriteOrderSheet &&
                            !showDriverStatusDialog &&
                            !showSavePresetInput &&
                            !showClearAllPresetsConfirm &&
                            !showResetAllConfirm &&
                            !showBackupRestoreSheet &&
                            !showPresetPackSheet &&
                            (driverDownloadState.dialogOpen || updateState.release == null),
                )

                if (mountCustomizeQuickControls) {
                    val activeSession = customizeQuickControlsSession
                    QuickControlsCustomizeSheet(
                        show = showCustomizeQuickControls,
                        initialSelectedKeys = quickControlKeys,
                        onConfirm = viewModel::saveQuickControls,
                        onDismissRequest = { showCustomizeQuickControls = false },
                        onDismissFinished = {
                            if (!showCustomizeQuickControls && customizeQuickControlsSession == activeSession) {
                                mountCustomizeQuickControls = false
                            }
                        },
                    )
                }

                if (mountFavoriteOrderSheet) {
                    val activeSession = favoriteOrderSheetSession
                    FavoriteOrderSheet(
                        show = showFavoriteOrderSheet,
                        activeDeviceId = activeDeviceId,
                        activeDeviceName = activeDeviceName,
                        devices = deviceSettingsList.orEmpty(),
                        favorites = favoritePresets,
                        initialOrders = favoriteOrders,
                        onConfirm = viewModel::saveFavoriteOrders,
                        onDismissRequest = { showFavoriteOrderSheet = false },
                        onDismissFinished = {
                            if (!showFavoriteOrderSheet && favoriteOrderSheetSession == activeSession) {
                                mountFavoriteOrderSheet = false
                            }
                        },
                    )
                }

                if (mountBatchImportSheet) {
                    val activeSession = batchImportSheetSession
                    PresetBatchImportSheet(
                        show = batchImportSummary.show,
                        summary = if (batchImportSummary.show) batchImportSummary else lastBatchImportSummary,
                        onDismissRequest = viewModel::dismissBatchImportSummary,
                        onDismissFinished = {
                            if (!batchImportSummary.show && batchImportSheetSession == activeSession) {
                                mountBatchImportSheet = false
                            }
                        },
                    )
                }
            },
        ) { paddingValues ->
            val layoutDirection = LocalLayoutDirection.current
            val horizontalInsetStart = paddingValues.calculateStartPadding(layoutDirection)
            val horizontalInsetEnd = paddingValues.calculateEndPadding(layoutDirection)
            val bottomInset = paddingValues.calculateBottomPadding() + UiDimens.Standard

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = false,
                overscrollEffect = null,
                flingBehavior = pagerFlingBehavior,
                pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                modifier =
                    railClearanceModifier
                        .fillMaxSize()
                        .then(if (liquidBackdrop != null) Modifier.liquidLayerBackdrop(liquidBackdrop) else Modifier)
                        .pagerGestureOverride(
                            pagerState = pagerState,
                            flingBehavior = pagerFlingBehavior,
                            enabled = !presetSearchExpanded,
                            onTriggered = {
                                showPresetsMoreMenu = false
                                showTuneMoreMenu = false
                                pagerCoordinator.cancelAndSync()
                            },
                        ).then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
            ) { page ->
                val pageListState = listStates[page]
                val pageScrollBehavior = scrollBehaviors[page]
                val pageScrollModifier = Modifier.viperPageScroll(pageScrollBehavior)
                val isPageScrolled by remember(pageListState, pageScrollBehavior) {
                    derivedStateOf {
                        pageListState.canScrollBackward || pageScrollBehavior.state.overscrollOffset < -1f
                    }
                }
                val pageTitle =
                    when (page) {
                        TAB_HOME -> appNameLabel
                        TAB_TUNE -> tuneLabel
                        TAB_DEVICES -> devicesLabel
                        TAB_PRESETS -> presetsLabel
                        TAB_SETTINGS -> settingsLabel
                        else -> appNameLabel
                    }

                HomeTabScaffold(
                    title = pageTitle,
                    scrollBehavior = pageScrollBehavior,
                    isContentScrolled = isPageScrolled,
                    expandable = !isWideWindow,
                    isWideWindow = isWideWindow,
                    railState = railState,
                    searchBarAlpha = { searchBarAlpha.value },
                    presetSearchExpanded = presetSearchExpanded,
                    actions = {
                        when (page) {
                            TAB_HOME -> {
                                HomeTopActions(
                                    viewModel = viewModel,
                                    onOpenDebugLog = onOpenDebugLog,
                                )
                            }

                            TAB_TUNE -> {
                                TuneTopActions(
                                    viewModel = viewModel,
                                    isPageScrolled = isPageScrolled,
                                    tuneMoreAnchor = tuneMoreAnchor,
                                    onToggleMoreMenu = { showTuneMoreMenu = !showTuneMoreMenu },
                                )
                            }

                            TAB_PRESETS -> {
                                PresetsTopActions(
                                    viewModel = viewModel,
                                    isPageScrolled = isPageScrolled,
                                    presetsMoreAnchor = presetsMoreAnchor,
                                    savePresetLabel = savePresetLabel,
                                    onShowSavePreset = { showSavePresetInput = true },
                                    onOpenSearch = {
                                        showPresetsMoreMenu = false
                                        presetSearchExpanded = true
                                    },
                                    onToggleMoreMenu = { showPresetsMoreMenu = !showPresetsMoreMenu },
                                )
                            }
                        }
                    },
                    bottomContent = { pageBackdrop ->
                        if (page == TAB_TUNE) {
                            val blurEnabled = LocalViperBlurEnabled.current
                            GlassScrollableTabRow(
                                tabs = tuneCategoryLabels,
                                selectedIndex = tuneCategory.ordinal,
                                onSelect = { index -> selectTuneCategory(TuneCategory.entries[index]) },
                                backdrop = pageBackdrop,
                                surfaceAlpha = if (blurEnabled && isPageScrolled) 1f else 0f,
                                contentPadding = PaddingValues(horizontal = GlassTopAppBarDefaults.HorizontalPadding),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = UiDimens.Compact, bottom = UiDimens.Large),
                            )
                        }
                    },
                ) { topContentPadding ->
                    val listContentPadding =
                        PaddingValues(
                            start = horizontalInsetStart + UiDimens.Standard,
                            end = horizontalInsetEnd + UiDimens.Standard,
                            top = topContentPadding + UiDimens.Large,
                            bottom = bottomInset,
                        )
                    val tuneContentPadding =
                        PaddingValues(
                            start = horizontalInsetStart + UiDimens.Standard,
                            end = horizontalInsetEnd + UiDimens.Standard,
                            top = topContentPadding + UiDimens.Medium,
                            bottom = bottomInset,
                        )
                    val presetsContentPadding =
                        PaddingValues(
                            start = horizontalInsetStart + UiDimens.Standard,
                            end = horizontalInsetEnd + UiDimens.Standard,
                            top = topContentPadding + UiDimens.Large,
                            bottom = bottomInset + GlassFloatingActionButtonDefaults.Size + UiDimens.Standard,
                        )

                    when (page) {
                        TAB_HOME -> {
                            HomeTabSlot(
                                viewModel = viewModel,
                                quickControlKeys = quickControlKeys,
                                listState = pageListState,
                                contentPadding = listContentPadding,
                                onCustomizeQuickControls = {
                                    customizeQuickControlsSession++
                                    mountCustomizeQuickControls = true
                                    showCustomizeQuickControls = true
                                },
                                onOrderFavorites = {
                                    favoriteOrderSheetSession++
                                    mountFavoriteOrderSheet = true
                                    showFavoriteOrderSheet = true
                                },
                                onOpenTuneCategory = { category ->
                                    selectTuneCategory(category)
                                    pagerCoordinator.select(TAB_TUNE)
                                },
                                onSaveCurrent = { showSavePresetInput = true },
                                onOpenPresets = { pagerCoordinator.select(TAB_PRESETS) },
                                onOpenSetup = onOpenSetup,
                                onOpenDriverStatus = {
                                    mountDriverStatusDialog = true
                                    showDriverStatusDialog = true
                                },
                                modifier = pageScrollModifier,
                            )
                        }

                        TAB_TUNE -> {
                            TuneTabSlot(
                                viewModel = viewModel,
                                category = tuneCategory,
                                listState = pageListState,
                                contentPadding = tuneContentPadding,
                                onOpenHome = { pagerCoordinator.select(TAB_HOME) },
                                onOpenEqEditor = onOpenEqEditor,
                                modifier = pageScrollModifier,
                            )
                        }

                        TAB_DEVICES -> {
                            DevicesTabSlot(
                                viewModel = viewModel,
                                listState = pageListState,
                                contentPadding = listContentPadding,
                                onSelectDevice = onOpenDeviceDetail,
                                modifier = pageScrollModifier,
                            )
                        }

                        TAB_PRESETS -> {
                            PresetsTabSlot(
                                viewModel = viewModel,
                                listState = pageListState,
                                contentPadding = presetsContentPadding,
                                scrollBehavior = presetsScrollBehavior,
                                onSelectPreset = onOpenPresetDetail,
                                modifier = pageScrollModifier,
                            )
                        }

                        TAB_SETTINGS -> {
                            SettingsTabSlot(
                                viewModel = viewModel,
                                appVersionName = appVersionName,
                                listState = pageListState,
                                contentPadding = listContentPadding,
                                onOpenAppFilter = onOpenAppFilter,
                                onOpenSetup = onOpenSetup,
                                onOpenImportReview = onOpenImportReview,
                                onOpenBackupRestore = {
                                    mountBackupRestoreSheet = true
                                    showBackupRestoreSheet = true
                                },
                                onOpenAudioAssets = onOpenAudioAssets,
                                onOpenAppearance = onOpenAppearance,
                                onOpenAbout = onOpenAbout,
                                modifier = pageScrollModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopActions(
    viewModel: MainViewModel,
    onOpenDebugLog: () -> Unit,
) {
    val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
    if (debugMode) {
        ViperTopBarIconButton(
            symbol = MiuixIcons.Symbol.Log1,
            contentDescription = stringResource(R.string.debug_log_title),
            onClick = onOpenDebugLog,
        )
    }
}

@Composable
private fun TuneTopActions(
    viewModel: MainViewModel,
    isPageScrolled: Boolean,
    tuneMoreAnchor: GlassPopupAnchor,
    onToggleMoreMenu: () -> Unit,
) {
    val masterEnable by viewModel.masterEnable.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val bypassStateDesc =
        stringResource(
            if (masterEnable) R.string.status_active else R.string.status_inactive,
        )
    Row(horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
        ViperTopBarIconButton(
            symbol = MiuixIcons.Symbol.Power,
            contentDescription = stringResource(R.string.action_ab_bypass),
            tint =
                if (masterEnable) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            semanticRole = Role.Switch,
            modifier =
                Modifier.semantics {
                    toggleableState =
                        if (masterEnable) {
                            ToggleableState.On
                        } else {
                            ToggleableState.Off
                        }
                    stateDescription = bypassStateDesc
                },
            onClick = {
                val next = !masterEnable
                haptic.performHapticFeedback(
                    if (next) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                )
                viewModel.setMasterEnabled(next)
            },
        )
        GlassIconButton(
            onClick = onToggleMoreMenu,
            inheritTopBarMaterial = true,
            modifier =
                Modifier
                    .semantics { role = Role.Button }
                    .glassPopupAnchor(
                        anchor = tuneMoreAnchor,
                        cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                        floating = isPageScrolled,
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
                        .glassPopupAnchorContent(tuneMoreAnchor),
            )
        }
    }
}

@Composable
private fun PresetsTopActions(
    viewModel: MainViewModel,
    isPageScrolled: Boolean,
    presetsMoreAnchor: GlassPopupAnchor,
    savePresetLabel: String,
    onShowSavePreset: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleMoreMenu: () -> Unit,
) {
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    Row(horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
        if (presets.isNullOrEmpty()) {
            ViperTopBarIconButton(
                symbol = MiuixIcons.Symbol.Add,
                contentDescription = savePresetLabel,
                onClick = onShowSavePreset,
            )
        } else {
            ViperTopBarIconButton(
                symbol = MiuixIcons.Symbol.Search,
                contentDescription = stringResource(R.string.preset_search),
                onClick = onOpenSearch,
            )
            GlassIconButton(
                onClick = onToggleMoreMenu,
                inheritTopBarMaterial = true,
                modifier =
                    Modifier
                        .semantics { role = Role.Button }
                        .glassPopupAnchor(
                            anchor = presetsMoreAnchor,
                            cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                            floating = isPageScrolled,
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
                            .glassPopupAnchorContent(presetsMoreAnchor),
                )
            }
        }
    }
}

@Composable
private fun HomeDriverStatusOverlay(
    viewModel: MainViewModel,
    driverDownloadState: DriverDownloadState,
    show: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val context = LocalContext.current
    val appVersionName = remember(context) { readAppVersionInfo(context).versionName }
    val effectState by viewModel.uiState.collectAsStateWithLifecycle()
    val bypassed by viewModel.bypassed.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()
    val aidlMode by viewModel.aidlModeEnabled.collectAsStateWithLifecycle()
    val sessions by viewModel.activeSessionsSnapshot.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val diagnosticInput =
        remember(effectState, driverStatus, bypassed, globalMode, appFilterMode, aidlMode, sessions, appVersionName) {
            DiagnosticInput(
                driverStatus = driverStatus,
                masterEnable = effectState.masterEnable,
                bypassed = bypassed,
                globalMode = globalMode,
                appFilterMode = appFilterMode,
                sessions = sessions,
                outputKind = classifyOutputKind(effectState.activeDeviceId),
                ddcEnabled = effectState.ddc.enable,
                convolverEnabled = effectState.convolver.enable,
                ddcReference = effectState.ddc.device,
                convolverKernelReference = effectState.convolver.kernelFile,
                deviceLabel = effectState.activeDeviceName,
                deviceId = effectState.activeDeviceId,
                appVersion = appVersionName,
                androidRelease =
                    android.os.Build.VERSION.RELEASE
                        .orEmpty(),
                apiLevel = android.os.Build.VERSION.SDK_INT,
                aidlMode = aidlMode,
            )
        }
    val diagnosis = remember(diagnosticInput) { diagnoseProcessing(diagnosticInput) }
    val driverUpdateTag =
        driverDownloadState.release?.tagName?.takeIf {
            driverDownloadState.isUpdateFor(driverStatus.installed, driverStatus.versionName)
        }
    DriverStatusDialog(
        driverStatus = driverStatus,
        show = show,
        driverUpdateTag = driverUpdateTag,
        onDownloadDriver = viewModel::openDriverDownloadDialog,
        diagnosis = diagnosis,
        diagnosticInput = diagnosticInput,
        onDismiss = onDismiss,
        onDismissFinished = onDismissFinished,
    )
}

@Composable
private fun HomePresetsOverlay(
    viewModel: MainViewModel,
    showSaveInput: Boolean,
    showClearAllConfirm: Boolean,
    presetSearchExpanded: Boolean,
    clearAllProgressStr: String,
    clearedStr: String,
    onEmptyPresets: () -> Unit,
    onDismissSave: () -> Unit,
    onDismissClearAll: () -> Unit,
    onSelectPreset: (Long) -> Unit,
    onDismissSearch: () -> Unit,
) {
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val lastLoadedName by viewModel.lastLoadedName.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current

    LaunchedEffect(presets) {
        if (presets.isNullOrEmpty()) {
            onEmptyPresets()
        }
    }

    PresetsTabDialogs(
        presetsCount = presets?.size ?: 0,
        showSaveInput = showSaveInput,
        showClearAllConfirm = showClearAllConfirm,
        onSave = viewModel::savePreset,
        onClearAll = {
            viewModel.clearAllPresets(
                notificationTitle = clearAllProgressStr,
                successStr = clearedStr,
            ) { count ->
                coroutineScope.showViperSnackbar(snackbarHostState, "$clearedStr: $count")
            }
        },
        onDismissSave = onDismissSave,
        onDismissClearAll = onDismissClearAll,
    )

    PresetSearchOverlay(
        expanded = presetSearchExpanded,
        presets = presets.orEmpty(),
        lastLoadedName = lastLoadedName,
        onSelectPreset = onSelectPreset,
        onDismissRequest = onDismissSearch,
    )
}

@Composable
private fun HomePresetPackShareSheet(
    viewModel: MainViewModel,
    show: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current

    PresetPackShareSheet(
        show = show,
        presets = presets.orEmpty(),
        onSharePack = viewModel::preparePresetPackShareUri,
        onExportPack = viewModel::exportPresetPackToUri,
        onNotify = { message -> coroutineScope.showViperSnackbar(snackbarHostState, message) },
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    )
}

@Composable
private fun HomeDriverDownloadOverlay(
    viewModel: MainViewModel,
    driverDownloadState: DriverDownloadState,
    currentAppVersion: String,
    active: Boolean,
) {
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    DriverDownloadDialogHost(
        state = driverDownloadState,
        driverStatus = driverStatus,
        currentAppVersion = currentAppVersion,
        active = active,
        onSelectAsset = viewModel::selectDriverAsset,
        onStartDownload = viewModel::startDriverDownload,
        onSaveToUri = viewModel::saveDownloadedDriverToUri,
        onOpenWithManager = viewModel::openDownloadedDriverWithManager,
        onRetry = { viewModel.checkForDriverRelease(silent = false, openDialogOnResult = true) },
        onCancelDownload = viewModel::cancelDriverDownload,
        onDismiss = viewModel::dismissDriverDownloadDialog,
    )
}

@Composable
private fun HomeTabSlot(
    viewModel: MainViewModel,
    quickControlKeys: List<String>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onCustomizeQuickControls: () -> Unit,
    onOrderFavorites: () -> Unit,
    onOpenTuneCategory: (TuneCategory) -> Unit,
    onSaveCurrent: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenDriverStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectState by viewModel.uiState.collectAsStateWithLifecycle()
    val bypassed by viewModel.bypassed.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()
    val sessions by viewModel.activeSessionsSnapshot.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val homeDiagnosis =
        remember(effectState.masterEnable, effectState.activeDeviceId, bypassed, globalMode, appFilterMode, sessions, driverStatus) {
            diagnoseProcessing(
                DiagnosticInput(
                    driverStatus = driverStatus,
                    masterEnable = effectState.masterEnable,
                    bypassed = bypassed,
                    globalMode = globalMode,
                    appFilterMode = appFilterMode,
                    sessions = sessions,
                    outputKind = classifyOutputKind(effectState.activeDeviceId),
                ),
            )
        }
    val activeDeviceName by viewModel.activeDeviceName.collectAsStateWithLifecycle()
    val lastLoadedName by viewModel.lastLoadedName.collectAsStateWithLifecycle()
    val lastLoadedPresetId by viewModel.lastLoadedPresetId.collectAsStateWithLifecycle()
    val favoritePresets by viewModel.favoritePresets.collectAsStateWithLifecycle()
    val setupState by viewModel.appSetupState.collectAsStateWithLifecycle()

    val setupBannerRes =
        when {
            driverStatus.probed && !driverStatus.installed -> {
                R.string.setup_banner_driver_missing
            }

            setupState.hasMissingPrerequisite -> {
                R.string.setup_banner_mode_blocked
            }

            else -> {
                null
            }
        }

    HomePage(
        state = effectState,
        driverStatus = driverStatus,
        activeDeviceName = activeDeviceName,
        lastLoaded = lastLoadedName,
        lastLoadedPresetId = lastLoadedPresetId,
        quickControlKeys = quickControlKeys,
        listState = listState,
        contentPadding = contentPadding,
        onToggleMaster = viewModel::setMasterEnabled,
        bypassed = bypassed,
        onToggleBypass = viewModel::setBypassed,
        diagnosis = homeDiagnosis,
        onToggleQuickControl = viewModel::setQuickControlEnabled,
        onCustomizeQuickControls = onCustomizeQuickControls,
        onOpenTuneCategory = onOpenTuneCategory,
        onSaveCurrent = onSaveCurrent,
        onOpenPresets = onOpenPresets,
        setupBannerRes = setupBannerRes,
        onOpenSetup = onOpenSetup,
        onOpenDriverStatus = onOpenDriverStatus,
        favoritePresets = favoritePresets,
        onLoadPreset = viewModel::loadPreset,
        onOrderFavorites = onOrderFavorites,
        modifier = modifier,
    )
}

@Composable
private fun TuneTabSlot(
    viewModel: MainViewModel,
    category: TuneCategory,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenHome: () -> Unit,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectState by viewModel.uiState.collectAsStateWithLifecycle()
    val vdcFiles by viewModel.vdcFileList.collectAsStateWithLifecycle()
    val kernelFiles by viewModel.kernelFileList.collectAsStateWithLifecycle()
    val effectActions = remember(viewModel) { viewModel.asEffectActions() }

    TunePage(
        state = effectState,
        vdcFiles = vdcFiles,
        kernelFiles = kernelFiles,
        actions = effectActions,
        category = category,
        listState = listState,
        contentPadding = contentPadding,
        onOpenHome = onOpenHome,
        onOpenEqEditor = onOpenEqEditor,
        modifier = modifier,
    )
}

@Composable
private fun DevicesTabSlot(
    viewModel: MainViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onSelectDevice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val deviceSettings by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
    val activeDeviceId by viewModel.activeDeviceId.collectAsStateWithLifecycle()

    DevicesTabContent(
        devices = deviceSettings,
        activeDeviceId = activeDeviceId,
        contentPadding = contentPadding,
        onSelectDevice = onSelectDevice,
        listState = listState,
        modifier = modifier,
    )
}

@Composable
private fun PresetsTabSlot(
    viewModel: MainViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    onSelectPreset: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val lastLoadedName by viewModel.lastLoadedName.collectAsStateWithLifecycle()

    PresetsTabContent(
        presets = presets,
        lastLoadedName = lastLoadedName,
        listState = listState,
        contentPadding = contentPadding,
        onSelectPreset = onSelectPreset,
        onToggleFavorite = viewModel::setPresetFavorite,
        onJumpScroll = { isAtTop ->
            val barState = scrollBehavior.state
            if (isAtTop) {
                barState.heightOffset = 0f
                barState.contentOffset = 0f
            } else {
                barState.heightOffset = barState.heightOffsetLimit
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun SettingsTabSlot(
    viewModel: MainViewModel,
    appVersionName: String,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAppFilter: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenImportReview: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAudioAssets: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoStart by viewModel.autoStartEnabled.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val blurEnabled by viewModel.blurEnabled.collectAsStateWithLifecycle()
    val liquidBottomBarEnabled by viewModel.liquidBottomBarEnabled.collectAsStateWithLifecycle()
    val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()
    val excludedApps by viewModel.excludedApps.collectAsStateWithLifecycle()
    val includedApps by viewModel.includedApps.collectAsStateWithLifecycle()

    SettingsPage(
        autoStart = autoStart,
        globalMode = globalMode,
        themeMode = themeMode,
        dynamicColorEnabled = dynamicColorEnabled,
        blurEnabled = blurEnabled,
        liquidBottomBarEnabled = liquidBottomBarEnabled,
        appFilterMode = appFilterMode,
        excludedAppsCount = excludedApps.size,
        includedAppsCount = includedApps.size,
        appVersionName = appVersionName,
        listState = listState,
        contentPadding = contentPadding,
        onAutoStartChanged = viewModel::toggleAutoStart,
        onGlobalModeChanged = viewModel::toggleGlobalMode,
        onThemeModeChanged = viewModel::setThemeMode,
        onDynamicColorChanged = viewModel::toggleDynamicColor,
        onBlurEnabledChanged = viewModel::toggleBlurEnabled,
        onImportPresets = { uris, title, successStr, onResult ->
            viewModel.importPresetFiles(
                uris = uris,
                notificationTitle = title,
                successStr = successStr,
                onSingleReviewReady = onOpenImportReview,
                onResult = onResult,
            )
        },
        onImportKernels = viewModel::importKernels,
        onImportVdcs = viewModel::importVdcs,
        onOpenAppFilter = onOpenAppFilter,
        onOpenSetup = onOpenSetup,
        onOpenBackupRestore = onOpenBackupRestore,
        onOpenAudioAssets = onOpenAudioAssets,
        onOpenAppearance = onOpenAppearance,
        onOpenAbout = onOpenAbout,
        modifier = modifier,
    )
}

@Composable
private fun SettingsPage(
    autoStart: Boolean,
    globalMode: Boolean,
    themeMode: ViperThemeMode,
    dynamicColorEnabled: Boolean,
    blurEnabled: Boolean,
    liquidBottomBarEnabled: Boolean,
    appFilterMode: String,
    excludedAppsCount: Int,
    includedAppsCount: Int,
    appVersionName: String,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onAutoStartChanged: (Boolean) -> Unit,
    onGlobalModeChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onImportPresets: (List<Uri>, String, String, (Boolean) -> Unit) -> Unit,
    onImportKernels: (List<Uri>, String, String, (Boolean) -> Unit) -> Unit,
    onImportVdcs: (List<Uri>, String, String, (Boolean) -> Unit) -> Unit,
    onOpenAppFilter: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAudioAssets: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current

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
                onImportPresets(uris, importPresetStr, importSuccessStr) { _ ->
                }
            }
        }

    val importKernelLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                onImportKernels(uris, importKernelStr, importSuccessStr) { success ->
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
                onImportVdcs(uris, importVdcStr, importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    coroutineScope.showViperSnackbar(snackbarHostState, msg)
                }
            }
        }

    SettingsTabContent(
        autoStartEnabled = autoStart,
        globalModeEnabled = globalMode,
        themeMode = themeMode,
        dynamicColorEnabled = dynamicColorEnabled,
        blurEnabled = blurEnabled,
        liquidBottomBarEnabled = liquidBottomBarEnabled,
        appFilterMode = appFilterMode,
        excludedAppsCount = excludedAppsCount,
        includedAppsCount = includedAppsCount,
        appVersionName = appVersionName,
        contentPadding = contentPadding,
        onAutoStartChanged = onAutoStartChanged,
        onGlobalModeChanged = onGlobalModeChanged,
        onThemeModeChanged = onThemeModeChanged,
        onDynamicColorChanged = onDynamicColorChanged,
        onBlurEnabledChanged = onBlurEnabledChanged,
        onOpenAppFilter = onOpenAppFilter,
        onOpenSetup = onOpenSetup,
        onImportPreset = {
            importPresetLauncher.launch(
                arrayOf("application/json", "application/xml", "text/xml", "application/zip", "application/octet-stream"),
            )
        },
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
        onOpenBackupRestore = onOpenBackupRestore,
        onOpenAudioAssets = onOpenAudioAssets,
        onOpenAppearance = onOpenAppearance,
        onOpenAbout = onOpenAbout,
        listState = listState,
        modifier = modifier,
    )
}
