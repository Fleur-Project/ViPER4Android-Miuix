package com.llsl.viper4android.ui.navigation

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llsl.viper4android.effect.AbPreviewEndReason
import com.llsl.viper4android.ui.screens.about.AboutScreen
import com.llsl.viper4android.ui.screens.assets.AudioAssetsScreen
import com.llsl.viper4android.ui.screens.debug.DebugLogScreen
import com.llsl.viper4android.ui.screens.device.DeviceDetailScreen
import com.llsl.viper4android.ui.screens.eq.EqEditorScreen
import com.llsl.viper4android.ui.screens.main.HOME_PAGE_COUNT
import com.llsl.viper4android.ui.screens.main.MainViewModel
import com.llsl.viper4android.ui.screens.main.ViperHomeScreen
import com.llsl.viper4android.ui.screens.main.rememberHomePagerCoordinator
import com.llsl.viper4android.ui.screens.preset.CloudPresetsScreen
import com.llsl.viper4android.ui.screens.preset.PresetCompareScreen
import com.llsl.viper4android.ui.screens.preset.PresetDetailScreen
import com.llsl.viper4android.ui.screens.preset.PresetImportReviewScreen
import com.llsl.viper4android.ui.screens.preset.PresetPackImportReviewScreen
import com.llsl.viper4android.ui.screens.settings.AppFilterScreen
import com.llsl.viper4android.ui.screens.settings.AppearanceScreen
import com.llsl.viper4android.ui.screens.settings.readAppVersionInfo
import com.llsl.viper4android.ui.screens.setup.SetupScreen
import com.llsl.viper4android.ui.screens.status.DiagnosticInput
import com.llsl.viper4android.ui.screens.status.classifyOutputKind
import com.llsl.viper4android.ui.screens.status.diagnoseProcessing
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Serializable
sealed interface ViperRoute : NavKey {
    @Serializable
    data object Home : ViperRoute

    @Serializable
    data class DeviceDetail(
        val deviceId: String,
    ) : ViperRoute

    @Serializable
    data class PresetDetail(
        val presetId: Long,
    ) : ViperRoute

    @Serializable
    data class PresetCompare(
        val presetId: Long,
    ) : ViperRoute

    @Serializable
    data object PresetImportReview : ViperRoute

    @Serializable
    data object CloudPresets : ViperRoute

    @Serializable
    data object AudioAssets : ViperRoute

    @Serializable
    data object AppFilter : ViperRoute

    @Serializable
    data object Appearance : ViperRoute

    @Serializable
    data object About : ViperRoute

    @Serializable
    data object DebugLog : ViperRoute

    @Serializable
    data class EqEditor(
        val bandCount: Int,
    ) : ViperRoute

    @Serializable
    data object FirstRunSetup : ViperRoute

    @Serializable
    data object Setup : ViperRoute
}

@Composable
fun ViperNavigation(
    viewModel: MainViewModel = hiltViewModel(),
    pendingShortcutIntent: Intent? = null,
    onShortcutConsumed: () -> Unit = {},
) {
    val setupCompleted by viewModel.setupCompleted.collectAsStateWithLifecycle()
    val resolvedSetupCompleted = setupCompleted
    if (resolvedSetupCompleted == null) {
        Box(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface))
        return
    }
    val pendingImportSnackbarResState = remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val pendingCompareSnackbarResState = remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }

    val backStack =
        rememberNavBackStack<ViperRoute>(
            *(if (resolvedSetupCompleted) arrayOf(ViperRoute.Home) else arrayOf(ViperRoute.Home, ViperRoute.FirstRunSetup)),
        )
    val homePagerState = rememberPagerState(pageCount = { HOME_PAGE_COUNT })
    val homePagerCoordinator = rememberHomePagerCoordinator(homePagerState)
    val swipeDismissDirection =
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
            NavSwipeDirection.RightToLeft
        } else {
            NavSwipeDirection.LeftToRight
        }

    fun pushRoute(route: ViperRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    LaunchedEffect(pendingShortcutIntent, resolvedSetupCompleted) {
        val shortcutIntent = pendingShortcutIntent ?: return@LaunchedEffect
        if (!resolvedSetupCompleted) return@LaunchedEffect
        when (shortcutIntent.getStringExtra(LauncherShortcuts.EXTRA_SHORTCUT_ROUTE)) {
            LauncherShortcuts.ROUTE_EQ_EDITOR -> {
                pushRoute(ViperRoute.EqEditor(viewModel.uiState.value.eq.bandCount))
            }

            LauncherShortcuts.ROUTE_CLOUD_PRESETS -> {
                pushRoute(ViperRoute.CloudPresets)
            }

            LauncherShortcuts.ROUTE_PRESET_DETAIL -> {
                val id = shortcutIntent.getLongExtra(LauncherShortcuts.EXTRA_SHORTCUT_PRESET_ID, -1L)
                if (id > 0L) pushRoute(ViperRoute.PresetDetail(id))
            }
        }
        onShortcutConsumed()
    }

    fun popRoute() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    fun returnToHome() {
        homePagerCoordinator.snapTo(0)
        while (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    val isMultiWindow = LocalActivity.current?.isInMultiWindowMode == true
    val navCornerRadius = if (isMultiWindow) 0.dp else rememberNavSystemCornerRadius()
    val backdropColor = MiuixTheme.colorScheme.surface
    val navEffects =
        remember(navCornerRadius, backdropColor) {
            NavDisplayEffects(
                cornerClipRadius = navCornerRadius,
                backdropColor = backdropColor,
            )
        }
    val expansionTransition =
        remember(backdropColor) {
            NavTransitions.expansion(containerColor = backdropColor)
        }

    NavDisplay(
        backStack = backStack,
        onBack = ::popRoute,
        transition = NavTransitions.MiuixDefault,
        effects = navEffects,
    ) {
        entry<ViperRoute.Home> {
            ViperHomeScreen(
                viewModel = viewModel,
                pagerCoordinator = homePagerCoordinator,
                isTopRoute = backStack.lastOrNull() == ViperRoute.Home,
                onOpenDeviceDetail = { deviceId -> pushRoute(ViperRoute.DeviceDetail(deviceId)) },
                onOpenPresetDetail = { presetId -> pushRoute(ViperRoute.PresetDetail(presetId)) },
                onOpenCloudPresets = { pushRoute(ViperRoute.CloudPresets) },
                onOpenAudioAssets = { pushRoute(ViperRoute.AudioAssets) },
                onOpenAppFilter = { pushRoute(ViperRoute.AppFilter) },
                onOpenAppearance = { pushRoute(ViperRoute.Appearance) },
                onOpenAbout = { pushRoute(ViperRoute.About) },
                onOpenDebugLog = { pushRoute(ViperRoute.DebugLog) },
                onOpenEqEditor = { bandCount -> pushRoute(ViperRoute.EqEditor(bandCount)) },
                onOpenSetup = { pushRoute(ViperRoute.Setup) },
                onOpenImportReview = { pushRoute(ViperRoute.PresetImportReview) },
                pendingImportSnackbarRes = pendingImportSnackbarResState.value,
                onImportSnackbarConsumed = { pendingImportSnackbarResState.value = null },
            )
        }

        entry<ViperRoute.DeviceDetail>(
            transition = expansionTransition,
            swipeDismiss = swipeDismissDirection,
        ) { route ->
            val activeDeviceId by viewModel.activeDeviceId.collectAsStateWithLifecycle()
            val deviceSettings by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
            val vdcFiles by viewModel.vdcFileList.collectAsStateWithLifecycle()
            val kernelFiles by viewModel.kernelFileList.collectAsStateWithLifecycle()
            val device =
                remember(deviceSettings, route.deviceId) {
                    deviceSettings?.find { it.deviceId == route.deviceId }
                }
            DeviceDetailScreen(
                device = device,
                activeDeviceId = activeDeviceId,
                onRename = viewModel::renameDevice,
                onLoad = { deviceId ->
                    viewModel.loadDevicePreset(deviceId)
                    returnToHome()
                },
                onUpdate = viewModel::saveDevicePreset,
                onDelete = { deviceId ->
                    viewModel.deleteDeviceSettings(deviceId)
                    popRoute()
                },
                onBack = ::popRoute,
                allDevices = deviceSettings.orEmpty(),
                vdcFiles = vdcFiles,
                kernelFiles = kernelFiles,
                onCopyToDevice = viewModel::copyDeviceProfile,
                onSaveAsPreset = viewModel::saveDeviceAsPreset,
            )
        }

        entry<ViperRoute.PresetDetail>(
            transition = expansionTransition,
            swipeDismiss = swipeDismissDirection,
        ) { route ->
            val presets by viewModel.presetList.collectAsStateWithLifecycle()
            val vdcFiles by viewModel.vdcFileList.collectAsStateWithLifecycle()
            val kernelFiles by viewModel.kernelFileList.collectAsStateWithLifecycle()
            val lastLoadedName by viewModel.lastLoadedName.collectAsStateWithLifecycle()
            val preset =
                remember(presets, route.presetId) {
                    presets?.find { it.id == route.presetId }
                }
            PresetDetailScreen(
                preset = preset,
                onRename = viewModel::renamePreset,
                onLoad = { id ->
                    viewModel.loadPreset(id)
                    returnToHome()
                },
                onUpdate = viewModel::updatePreset,
                onDelete = { id ->
                    viewModel.deletePreset(id)
                    popRoute()
                },
                onBack = ::popRoute,
                onExport = viewModel::exportPresetToUri,
                onShare = viewModel::preparePresetShareUri,
                onDuplicate = { id, newName, onDone ->
                    viewModel.duplicatePreset(id, newName) { onDone() }
                },
                onCompare = { id -> pushRoute(ViperRoute.PresetCompare(id)) },
                onToggleFavorite = viewModel::setPresetFavorite,
                vdcFiles = vdcFiles,
                kernelFiles = kernelFiles,
                isActive = preset != null && preset.name == lastLoadedName,
                pendingSnackbarRes = pendingCompareSnackbarResState.value,
                onSnackbarConsumed = { pendingCompareSnackbarResState.value = null },
            )
        }

        entry<ViperRoute.PresetCompare>(
            transition = NavTransitions.Modal,
            swipeDismiss = swipeDismissDirection,
        ) { route ->
            val presets by viewModel.presetList.collectAsStateWithLifecycle()
            val currentState by viewModel.uiState.collectAsStateWithLifecycle()
            val vdcFiles by viewModel.vdcFileList.collectAsStateWithLifecycle()
            val kernelFiles by viewModel.kernelFileList.collectAsStateWithLifecycle()
            val abPreviewState by viewModel.abPreviewState.collectAsStateWithLifecycle()
            val preset =
                remember(presets, route.presetId) {
                    presets?.find { it.id == route.presetId }
                }
            AbPreviewLifecycleGuard(
                onBackgrounded = { viewModel.cancelAbPreview(AbPreviewEndReason.BACKGROUNDED) },
                onDisposed = { viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED) },
            )
            PresetCompareScreen(
                preset = preset,
                currentState = currentState,
                onBack = {
                    viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED)
                    popRoute()
                },
                installedVdcFiles = vdcFiles,
                installedKernelFiles = kernelFiles,
                abPreviewState = abPreviewState,
                onPreviewSlotChanged = viewModel::setAbPreviewSlot,
                onPreviewSelectionChanged = viewModel::updateAbPreviewSelection,
                onPreviewEndedReasonConsumed = viewModel::consumeAbPreviewEndedReason,
                onApplySelected = { target, selectedKeys, blockedKeys ->
                    viewModel.applySelectivePreset(
                        target = target,
                        selectedKeys = selectedKeys,
                        blockedKeys = blockedKeys,
                    ) { ok ->
                        if (ok) {
                            pendingCompareSnackbarResState.value =
                                com.llsl.viper4android.R.string.preset_apply_selected_done
                            popRoute()
                        }
                    }
                },
            )
        }

        entry<ViperRoute.PresetImportReview>(swipeDismiss = NavSwipeDirection.None) {
            val reviewState by viewModel.presetImportReviewState.collectAsStateWithLifecycle()
            val packState by viewModel.presetPackImportState.collectAsStateWithLifecycle()
            if (packState.hasContent) {
                PresetPackImportReviewScreen(
                    state = packState,
                    onImport = { presetPolicy, assetPolicy ->
                        viewModel.applyPresetPackImport(presetPolicy, assetPolicy) { ok ->
                            pendingImportSnackbarResState.value =
                                if (ok) {
                                    com.llsl.viper4android.R.string.preset_pack_import_success
                                } else {
                                    com.llsl.viper4android.R.string.preset_pack_import_failed
                                }
                            viewModel.dismissPresetPackImport()
                            popRoute()
                        }
                    },
                    onCancel = {
                        viewModel.dismissPresetPackImport()
                        popRoute()
                    },
                )
            } else {
                val currentState by viewModel.uiState.collectAsStateWithLifecycle()
                val abPreviewState by viewModel.abPreviewState.collectAsStateWithLifecycle()
                AbPreviewLifecycleGuard(
                    onBackgrounded = { viewModel.cancelAbPreview(AbPreviewEndReason.BACKGROUNDED) },
                    onDisposed = { viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED) },
                )
                PresetImportReviewScreen(
                    reviewState = reviewState,
                    currentState = currentState,
                    abPreviewState = abPreviewState,
                    onPreviewSlotChanged = viewModel::setAbPreviewSlot,
                    onPreviewSelectionChanged = viewModel::updateAbPreviewSelection,
                    onPreviewEndedReasonConsumed = viewModel::consumeAbPreviewEndedReason,
                    onNamespaceSelected = viewModel::selectPresetImportNamespace,
                    onSaveOnly = { candidate ->
                        viewModel.saveReviewedImport(candidate, applyAfterSave = false) { ok ->
                            pendingImportSnackbarResState.value =
                                if (ok) {
                                    com.llsl.viper4android.R.string.preset_import_review_saved
                                } else {
                                    com.llsl.viper4android.R.string.preset_import_review_save_failed
                                }
                            popRoute()
                        }
                    },
                    onSaveAndApply = { candidate, selectedKeys, blockedKeys ->
                        viewModel.saveReviewedImport(
                            candidate = candidate,
                            applyAfterSave = true,
                            selectedKeys = selectedKeys,
                            blockedKeys = blockedKeys,
                        ) { ok ->
                            pendingImportSnackbarResState.value =
                                if (ok) {
                                    com.llsl.viper4android.R.string.preset_import_review_saved_applied
                                } else {
                                    com.llsl.viper4android.R.string.preset_import_review_save_failed
                                }
                            popRoute()
                        }
                    },
                    onCancel = {
                        viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED)
                        viewModel.dismissPresetImportReview()
                        popRoute()
                    },
                )
            }
        }

        entry<ViperRoute.CloudPresets>(swipeDismiss = NavSwipeDirection.None) {
            val presets by viewModel.presetList.collectAsStateWithLifecycle()
            CloudPresetsScreen(
                onLocalFilesChanged = viewModel::refreshFileLists,
                onApplyPreset = viewModel::loadPreset,
                onBack = ::popRoute,
                onViewPresetDetail = { presetName ->
                    presets?.find { it.name == presetName }?.let { matched ->
                        pushRoute(ViperRoute.PresetDetail(matched.id))
                    }
                },
            )
        }

        entry<ViperRoute.AudioAssets>(swipeDismiss = swipeDismissDirection) {
            AudioAssetsScreen(
                onLoadAssets = viewModel::loadLocalAudioAssets,
                onLoadMissingFiles = viewModel::loadMissingAudioFiles,
                onDeleteAssets = viewModel::deleteLocalAudioAssets,
                onImportKernels = viewModel::importKernels,
                onImportVdcs = viewModel::importVdcs,
                onRelinkMissingAsset = viewModel::relinkMissingAsset,
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.AppFilter>(swipeDismiss = swipeDismissDirection) {
            val excludedApps by viewModel.excludedApps.collectAsStateWithLifecycle()
            val includedApps by viewModel.includedApps.collectAsStateWithLifecycle()
            val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()

            AppFilterScreen(
                filterMode = appFilterMode,
                onFilterModeChange = viewModel::setAppFilterMode,
                excludedApps = excludedApps,
                includedApps = includedApps,
                onToggleExcluded = viewModel::setAppExcluded,
                onToggleIncluded = viewModel::setAppIncluded,
                loadInstalledApps = viewModel::loadInstalledApps,
                onBack = ::popRoute,
                onGetActiveSessions = viewModel::getActiveSessionsSnapshot,
            )
        }

        entry<ViperRoute.About>(swipeDismiss = swipeDismissDirection) {
            val context = LocalContext.current
            val appVersionName = remember(context) { readAppVersionInfo(context).versionName }
            val effectState by viewModel.uiState.collectAsStateWithLifecycle()
            val bypassed by viewModel.bypassed.collectAsStateWithLifecycle()
            val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
            val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()
            val sessions by viewModel.activeSessionsSnapshot.collectAsStateWithLifecycle()
            val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
            val aidlMode by viewModel.aidlModeEnabled.collectAsStateWithLifecycle()
            val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
            val autoCheckUpdates by viewModel.autoCheckUpdates.collectAsStateWithLifecycle()
            val includeRcUpdates by viewModel.includeRcUpdates.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val driverDownloadState by viewModel.driverDownloadState.collectAsStateWithLifecycle()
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

            AboutScreen(
                driverStatus = driverStatus,
                aidlModeActive = aidlMode,
                debugModeEnabled = debugMode,
                autoCheckUpdates = autoCheckUpdates,
                includeRcUpdates = includeRcUpdates,
                updateState = updateState,
                driverDownloadState = driverDownloadState,
                diagnosis = diagnosis,
                diagnosticInput = diagnosticInput,
                isTopRoute = backStack.lastOrNull() == ViperRoute.About,
                onRefreshDriverStatus = viewModel::queryDriverStatus,
                onDebugUnlocked = viewModel::enableDebugMode,
                onAutoCheckUpdatesChanged = viewModel::toggleAutoCheckUpdates,
                onIncludeRcUpdatesChanged = viewModel::toggleIncludeRcUpdates,
                onCheckUpdate = { viewModel.checkForUpdate() },
                onDownloadInstallUpdate = { release, onNoApk ->
                    viewModel.downloadAndInstall(release, onNoApk)
                },
                onCancelDownload = viewModel::cancelDownload,
                onDismissUpdate = viewModel::dismissUpdate,
                onOpenDriverDownload = viewModel::openDriverDownloadDialog,
                onSelectDriverAsset = viewModel::selectDriverAsset,
                onStartDriverDownload = viewModel::startDriverDownload,
                onSaveDownloadedDriver = viewModel::saveDownloadedDriverToUri,
                onOpenDownloadedDriver = viewModel::openDownloadedDriverWithManager,
                onRetryDriverDownload = {
                    viewModel.checkForDriverRelease(silent = false, openDialogOnResult = true)
                },
                onCancelDriverDownload = viewModel::cancelDriverDownload,
                onDismissDriverDownload = viewModel::dismissDriverDownloadDialog,
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.Appearance>(swipeDismiss = swipeDismissDirection) {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
            val pitchBlackEnabled by viewModel.pitchBlackEnabled.collectAsStateWithLifecycle()
            val keyColorKey by viewModel.keyColorKey.collectAsStateWithLifecycle()
            val paletteStyle by viewModel.paletteStyle.collectAsStateWithLifecycle()
            val colorSpec by viewModel.colorSpec.collectAsStateWithLifecycle()
            val squircleEnabled by viewModel.squircleEnabled.collectAsStateWithLifecycle()
            val blurEnabled by viewModel.blurEnabled.collectAsStateWithLifecycle()
            val liquidBottomBarEnabled by viewModel.liquidBottomBarEnabled.collectAsStateWithLifecycle()
            val densityScale by viewModel.densityScale.collectAsStateWithLifecycle()
            AppearanceScreen(
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColorEnabled,
                pitchBlackEnabled = pitchBlackEnabled,
                keyColorKey = keyColorKey,
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
                squircleEnabled = squircleEnabled,
                blurEnabled = blurEnabled,
                liquidBottomBarEnabled = liquidBottomBarEnabled,
                densityScale = densityScale,
                onThemeModeChanged = viewModel::setThemeMode,
                onDynamicColorChanged = viewModel::toggleDynamicColor,
                onPitchBlackEnabledChanged = viewModel::togglePitchBlackEnabled,
                onKeyColorChanged = viewModel::setKeyColor,
                onPaletteStyleChanged = viewModel::setPaletteStyle,
                onColorSpecChanged = viewModel::setColorSpec,
                onSquircleEnabledChanged = viewModel::toggleSquircleEnabled,
                onBlurEnabledChanged = viewModel::toggleBlurEnabled,
                onLiquidBottomBarChanged = viewModel::toggleLiquidBottomBar,
                onDensityScaleChanged = viewModel::setDensityScale,
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.DebugLog>(swipeDismiss = swipeDismissDirection) {
            DebugLogScreen(
                onDisableDebug = {
                    viewModel.disableDebugMode()
                    popRoute()
                },
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.EqEditor>(
            transition = expansionTransition,
            swipeDismiss = swipeDismissDirection,
        ) { route ->
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val eqVals = state.eq
            val bands = remember(eqVals.bands) { eqVals.bands.map { it.toFloat() } }
            val abPreviewState by viewModel.abPreviewState.collectAsStateWithLifecycle()
            AbPreviewLifecycleGuard(
                onBackgrounded = { viewModel.cancelAbPreview(AbPreviewEndReason.BACKGROUNDED) },
                onDisposed = { viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED) },
            )
            EqEditorScreen(
                bands = bands,
                onBandsChange = viewModel::setEqBands,
                presetId = eqVals.presetId,
                presets = eqVals.presets,
                onPresetSelect = viewModel::setEqPreset,
                onPresetAdd = viewModel::addEqPreset,
                onPresetDelete = viewModel::deleteEqPreset,
                onReset = viewModel::resetEqBands,
                onBack = {
                    viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED)
                    popRoute()
                },
                currentState = state,
                bandCount = route.bandCount,
                abPreviewState = abPreviewState,
                onPreviewSlotChanged = viewModel::setAbPreviewSlot,
                onPreviewEndedReasonConsumed = viewModel::consumeAbPreviewEndedReason,
                onCancelPreview = { viewModel.cancelAbPreview(AbPreviewEndReason.CANCELLED) },
                onApplyPreview = { target, onComplete ->
                    viewModel.applyEqPreview(target, onComplete)
                },
            )
        }

        entry<ViperRoute.FirstRunSetup>(swipeDismiss = NavSwipeDirection.None) {
            val setupState by viewModel.appSetupState.collectAsStateWithLifecycle()
            SetupRouteContent(
                state = setupState,
                isFirstRun = true,
                viewModel = viewModel,
                onOpenAppFilter = { pushRoute(ViperRoute.AppFilter) },
                onOpenCloudPresets = { pushRoute(ViperRoute.CloudPresets) },
                onOpenImportReview = { pushRoute(ViperRoute.PresetImportReview) },
                pendingImportSnackbarRes = pendingImportSnackbarResState.value,
                onImportSnackbarConsumed = { pendingImportSnackbarResState.value = null },
                onDismiss = ::popRoute,
            )
        }

        entry<ViperRoute.Setup>(swipeDismiss = NavSwipeDirection.None) {
            val setupState by viewModel.appSetupState.collectAsStateWithLifecycle()
            SetupRouteContent(
                state = setupState,
                isFirstRun = false,
                viewModel = viewModel,
                onOpenAppFilter = { pushRoute(ViperRoute.AppFilter) },
                onOpenCloudPresets = { pushRoute(ViperRoute.CloudPresets) },
                onOpenImportReview = { pushRoute(ViperRoute.PresetImportReview) },
                pendingImportSnackbarRes = pendingImportSnackbarResState.value,
                onImportSnackbarConsumed = { pendingImportSnackbarResState.value = null },
                onDismiss = ::popRoute,
            )
        }
    }
}

@Composable
private fun AbPreviewLifecycleGuard(
    onBackgrounded: () -> Unit,
    onDisposed: () -> Unit,
) {
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) {
            onBackgrounded()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (activity?.isChangingConfigurations != true) {
                onDisposed()
            }
        }
    }
}

@Composable
private fun SetupRouteContent(
    state: com.llsl.viper4android.ui.screens.setup.AppSetupState,
    isFirstRun: Boolean,
    viewModel: MainViewModel,
    onOpenAppFilter: () -> Unit,
    onOpenCloudPresets: () -> Unit,
    onOpenImportReview: () -> Unit,
    pendingImportSnackbarRes: Int?,
    onImportSnackbarConsumed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val driverDownloadState by viewModel.driverDownloadState.collectAsStateWithLifecycle()
    val batchImportSummary by viewModel.presetBatchImportSummary.collectAsStateWithLifecycle()
    SetupScreen(
        state = state,
        isFirstRun = isFirstRun,
        driverDownloadState = driverDownloadState,
        batchImportSummary = batchImportSummary,
        pendingImportSnackbarRes = pendingImportSnackbarRes,
        onImportSnackbarConsumed = onImportSnackbarConsumed,
        onDismissBatchImportSummary = viewModel::dismissBatchImportSummary,
        onGlobalModeChanged = viewModel::toggleGlobalMode,
        onAutoStartChanged = viewModel::toggleAutoStart,
        onThemeModeChanged = viewModel::setThemeMode,
        onDynamicColorChanged = viewModel::toggleDynamicColor,
        onBlurEnabledChanged = viewModel::toggleBlurEnabled,
        onAutoCheckUpdatesChanged = viewModel::toggleAutoCheckUpdates,
        onIncludeRcUpdatesChanged = viewModel::toggleIncludeRcUpdates,
        onMasterEnabledChanged = viewModel::setMasterEnabled,
        onOpenAppFilter = onOpenAppFilter,
        onOpenCloudPresets = onOpenCloudPresets,
        onImportPresets = { uris, title, successStr, onResult ->
            viewModel.importPresetFiles(
                uris = uris,
                notificationTitle = title,
                successStr = successStr,
                onSingleReviewReady = onOpenImportReview,
                onResult = onResult,
            )
        },
        onOpenDriverDownload = viewModel::openDriverDownloadDialog,
        onSelectDriverAsset = viewModel::selectDriverAsset,
        onStartDriverDownload = viewModel::startDriverDownload,
        onSaveDownloadedDriver = viewModel::saveDownloadedDriverToUri,
        onOpenDownloadedDriver = viewModel::openDownloadedDriverWithManager,
        onRetryDriverDownload = {
            viewModel.checkForDriverRelease(silent = false, openDialogOnResult = true)
        },
        onCancelDriverDownload = viewModel::cancelDriverDownload,
        onDismissDriverDownload = viewModel::dismissDriverDownloadDialog,
        onRecheck = viewModel::refreshSetupEnvironment,
        onResumeRecheck = viewModel::refreshSetupOnResume,
        onSkip = {
            viewModel.completeSetup()
            onDismiss()
        },
        onFinish = {
            viewModel.completeSetup()
            onDismiss()
        },
        onBack = onDismiss,
    )
}
