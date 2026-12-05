package com.llsl.viper4android.ui.screens.main

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.constrainWidth
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperLayeredScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.viperPageScroll
import com.llsl.viper4android.ui.screens.device.DevicesTabContent
import com.llsl.viper4android.ui.screens.preset.PresetsTabContent
import com.llsl.viper4android.ui.screens.preset.PresetsTabDialogs
import com.llsl.viper4android.ui.screens.settings.SettingsTabContent
import com.llsl.viper4android.ui.screens.settings.SettingsUpdateDialogs
import com.llsl.viper4android.ui.screens.status.DriverStatusDialog
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Device
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import kotlin.time.Duration.Companion.milliseconds

const val HOME_PAGE_COUNT = 4
private const val TAB_EFFECTS = 0
private const val TAB_DEVICES = 1
private const val TAB_PRESETS = 2
private const val TAB_SETTINGS = 3

@Composable
fun ViperHomeScreen(
    viewModel: MainViewModel,
    pagerState: PagerState,
    isTopRoute: Boolean,
    onOpenDeviceDetail: (String) -> Unit,
    onOpenPresetDetail: (Long) -> Unit,
    onOpenAppFilter: () -> Unit,
    onOpenDebugLog: () -> Unit,
    onOpenEqEditor: (Int) -> Unit,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveSettingsOnBackground()
    }

    val coroutineScope = rememberCoroutineScope()
    var pendingTabTarget by remember { mutableStateOf<Int?>(null) }

    fun scrollToTab(target: Int) {
        coroutineScope.launch {
            pendingTabTarget = target
            try {
                pagerState.springAnimateToPage(target)
            } finally {
                if (pendingTabTarget == target) {
                    pendingTabTarget = null
                }
            }
        }
    }

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled = isTopRoute && pagerState.currentPage != TAB_EFFECTS,
        onBackCompleted = { scrollToTab(TAB_EFFECTS) },
    )

    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage == TAB_SETTINGS) {
            viewModel.queryDriverStatus()
        }
    }

    val masterEnable by viewModel.masterEnable.collectAsStateWithLifecycle()
    val activeDeviceName by viewModel.activeDeviceName.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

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
    val appVersionName =
        remember {
            try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
            } catch (_: Exception) {
                ""
            }
        }

    val clearAllProgressStr = stringResource(R.string.preset_clear_all_progress)
    val clearedStr = stringResource(R.string.preset_cleared)
    val effectsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val devicesScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val presetsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val settingsScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val scrollBehaviors =
        remember(
            effectsScrollBehavior,
            devicesScrollBehavior,
            presetsScrollBehavior,
            settingsScrollBehavior,
        ) {
            listOf(
                effectsScrollBehavior,
                devicesScrollBehavior,
                presetsScrollBehavior,
                settingsScrollBehavior,
            )
        }
    val effectsListState = rememberLazyListState()
    val devicesListState = rememberLazyListState()
    val presetsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val listStates =
        remember(effectsListState, devicesListState, presetsListState, settingsListState) {
            listOf(effectsListState, devicesListState, presetsListState, settingsListState)
        }
    val currentPage = pagerState.currentPage
    val isContentScrolled by remember(currentPage, listStates) {
        derivedStateOf { listStates[currentPage].canScrollBackward }
    }
    val semanticColors = ViperThemeTokens.semanticColors

    val effectsLabel = stringResource(R.string.tab_effects)
    val devicesLabel = stringResource(R.string.menu_devices)
    val presetsLabel = stringResource(R.string.menu_presets)
    val settingsLabel = stringResource(R.string.menu_settings)
    val navItems =
        remember(effectsLabel, devicesLabel, presetsLabel, settingsLabel) {
            listOf(
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Tune.toImageVector(weight = SymbolWeights.Medium),
                    label = null,
                    contentDescription = effectsLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Device.toImageVector(weight = SymbolWeights.Medium),
                    label = null,
                    contentDescription = devicesLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Playlist.toImageVector(weight = SymbolWeights.Medium),
                    label = null,
                    contentDescription = presetsLabel,
                ),
                GlassNavigationItem(
                    icon = MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Medium),
                    label = null,
                    contentDescription = settingsLabel,
                ),
            )
        }

    val topBarTitle =
        when (currentPage) {
            TAB_DEVICES -> stringResource(R.string.device_dialog_title)
            TAB_PRESETS -> stringResource(R.string.menu_presets)
            TAB_SETTINGS -> stringResource(R.string.menu_settings)
            else -> stringResource(R.string.app_name)
        }
    val topBarSubtitle = if (currentPage == TAB_EFFECTS) activeDeviceName else ""

    val pagerFlingBehavior =
        PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )

    ViperLayeredScaffold(
        topBar = { contentBackdrop ->
            GlassTopAppBar(
                title = topBarTitle,
                isContentScrolled = isContentScrolled,
                subtitle = topBarSubtitle,
                expandable = true,
                progressiveBlur = contentBackdrop != null,
                backdrop = contentBackdrop,
                scrollBehavior = scrollBehaviors[currentPage],
                actions = {
                    when (currentPage) {
                        TAB_EFFECTS -> {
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
                            if (presets.isNotEmpty()) {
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
            )
        },
        bottomBar = { contentBackdrop ->
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val navItemCount = navItems.size
                GlassNavigationBar(
                    items = navItems,
                    selectedIndex = pendingTabTarget ?: currentPage,
                    onSelect = ::scrollToTab,
                    backdrop = contentBackdrop,
                    modifier =
                        Modifier
                            .windowInsetsPadding(
                                WindowInsets.navigationBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal),
                            ).padding(horizontal = UiDimens.NavBarHorizontalPadding)
                            .layout { measurable, constraints ->
                                val actionWidth =
                                    (GlassNavigationBarDefaults.Height + GlassNavigationBarDefaults.ActionSpacing).roundToPx()
                                val destinationGap =
                                    (UiDimens.ListItemGap * (navItemCount - 1) - UiDimens.Compact).roundToPx()
                                val available = constraints.maxWidth - actionWidth + destinationGap
                                val width =
                                    if (constraints.hasBoundedWidth &&
                                        available > UiDimens.NavBarWideBreakpoint.roundToPx()
                                    ) {
                                        constraints.constrainWidth(UiDimens.NavBarMaxContentWidth.roundToPx() + actionWidth)
                                    } else {
                                        constraints.maxWidth
                                    }
                                val placeable =
                                    measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                            },
                    trailingAction = {
                        MasterPowerGlassButton(
                            masterOn = masterEnable,
                            semanticColors = semanticColors,
                            backdrop = contentBackdrop,
                            onToggle = { viewModel.setMasterEnabled(!masterEnable) },
                        )
                    },
                )
            }
        },
        overlay = {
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
                presetsCount = presets.size,
                showSaveInput = showSavePresetInput,
                showClearAllConfirm = showClearAllPresetsConfirm,
                onSave = viewModel::savePreset,
                onClearAll = {
                    viewModel.clearAllPresets(
                        notificationTitle = clearAllProgressStr,
                        successStr = clearedStr,
                    ) { count ->
                        Toast.makeText(context, "$clearedStr: $count", Toast.LENGTH_SHORT).show()
                    }
                },
                onDismissSave = { showSavePresetInput = false },
                onDismissClearAll = { showClearAllPresetsConfirm = false },
            )

            SettingsUpdateDialogs(
                appVersionName = appVersionName,
                updateState = updateState,
                onDownloadInstallUpdate = { release, onNoApk ->
                    viewModel.downloadAndInstall(release, onNoApk)
                },
                onDismissUpdate = viewModel::dismissUpdate,
            )
        },
    ) { paddingValues ->
        val listContentPadding =
            PaddingValues(
                start = UiDimens.Standard,
                end = UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = false,
            flingBehavior = pagerFlingBehavior,
            pageNestedScrollConnection = PagerGestureNestedScrollConnection,
            modifier =
                Modifier
                    .fillMaxSize()
                    .pagerGestureOverride(
                        pagerState = pagerState,
                        flingBehavior = pagerFlingBehavior,
                    ),
        ) { page ->
            val pageScrollModifier = Modifier.viperPageScroll(scrollBehaviors[page])
            when (page) {
                TAB_EFFECTS -> {
                    EffectsPage(
                        viewModel = viewModel,
                        listState = listStates[page],
                        contentPadding =
                            PaddingValues(
                                top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                            ),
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
                        listState = listStates[page],
                        contentPadding = listContentPadding,
                        onSelectPreset = onOpenPresetDetail,
                        modifier = pageScrollModifier,
                    )
                }

                TAB_SETTINGS -> {
                    SettingsPage(
                        viewModel = viewModel,
                        driverStatus = driverStatus,
                        debugMode = debugMode,
                        appVersionName = appVersionName,
                        listState = listStates[page],
                        contentPadding = listContentPadding,
                        onOpenAppFilter = onOpenAppFilter,
                        modifier = pageScrollModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectsPage(
    viewModel: MainViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenEqEditor: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    EffectList(
        state = state,
        viewModel = viewModel,
        contentPadding = contentPadding,
        onOpenEqEditor = onOpenEqEditor,
        listState = listState,
        modifier = modifier,
    )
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
private fun MasterPowerGlassButton(
    masterOn: Boolean,
    semanticColors: com.llsl.viper4android.ui.theme.ViperSemanticColors,
    backdrop: Backdrop?,
    onToggle: () -> Unit,
) {
    val masterStateDesc =
        stringResource(
            if (masterOn) R.string.status_active else R.string.status_inactive,
        )
    val containerColor =
        if (masterOn) {
            semanticColors.masterOnContainer
        } else {
            MiuixTheme.colorScheme.errorContainer
        }
    val onContainerColor =
        if (masterOn) {
            semanticColors.masterOnContent
        } else {
            MiuixTheme.colorScheme.onErrorContainer
        }
    val baseButtonMaterial = GlassTopAppBarDefaults.buttonMaterial()
    val fabMaterial =
        remember(baseButtonMaterial, containerColor) {
            baseButtonMaterial.copy(
                third =
                    GlassColorLayer(
                        color = containerColor.copy(alpha = 0.88f),
                        mode = GlassColorBlendMode.SrcOver,
                    ),
            )
        }
    GlassFloatingActionButton(
        onClick = onToggle,
        backdrop = backdrop,
        size = GlassNavigationBarDefaults.Height,
        material = fabMaterial,
        fill = containerColor,
        modifier =
            Modifier.semantics {
                toggleableState = ToggleableState(masterOn)
                stateDescription = masterStateDesc
            },
    ) {
        Symbol(
            symbol = MiuixIcons.Symbol.Power,
            contentDescription = stringResource(R.string.master_enable),
            weight = SymbolWeights.Medium,
            tint = onContainerColor,
            modifier = Modifier.size(UiDimens.IconLarge),
        )
    }
}

@Composable
private fun SettingsPage(
    viewModel: MainViewModel,
    driverStatus: DriverStatus,
    debugMode: Boolean,
    appVersionName: String,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAppFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val autoStart by viewModel.autoStartEnabled.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val aidlMode by viewModel.aidlModeEnabled.collectAsStateWithLifecycle()
    val excludedApps by viewModel.excludedApps.collectAsStateWithLifecycle()
    val includedApps by viewModel.includedApps.collectAsStateWithLifecycle()
    val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()
    val includeRcUpdates by viewModel.includeRcUpdates.collectAsStateWithLifecycle()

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
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }

    SettingsTabContent(
        autoStartEnabled = autoStart,
        globalModeEnabled = globalMode,
        appFilterMode = appFilterMode,
        excludedAppsCount = excludedApps.size,
        includedAppsCount = includedApps.size,
        aidlModeActive = aidlMode,
        debugModeEnabled = debugMode,
        driverStatus = driverStatus,
        appVersionName = appVersionName,
        includeRcUpdates = includeRcUpdates,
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
        onDebugUnlocked = viewModel::enableDebugMode,
        onImportVdc = { importVdcLauncher.launch(arrayOf("*/*")) },
        onCheckUpdate = { viewModel.checkForUpdate() },
        onIncludeRcUpdatesChanged = viewModel::toggleIncludeRcUpdates,
        listState = listState,
        modifier = modifier,
    )
}
