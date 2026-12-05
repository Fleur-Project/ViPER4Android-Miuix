package com.llsl.viper4android.ui.navigation

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.screens.debug.DebugLogScreen
import com.llsl.viper4android.ui.screens.device.DeviceDetailScreen
import com.llsl.viper4android.ui.screens.device.DevicesScreen
import com.llsl.viper4android.ui.screens.eq.EqEditorScreen
import com.llsl.viper4android.ui.screens.main.MainScreen
import com.llsl.viper4android.ui.screens.main.MainViewModel
import com.llsl.viper4android.ui.screens.preset.PresetDetailScreen
import com.llsl.viper4android.ui.screens.preset.PresetsScreen
import com.llsl.viper4android.ui.screens.settings.AppFilterScreen
import com.llsl.viper4android.ui.screens.settings.SettingsScreen
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions

@Serializable
sealed interface ViperRoute : NavKey {
    @Serializable
    data object Main : ViperRoute

    @Serializable
    data object Devices : ViperRoute

    @Serializable
    data class DeviceDetail(
        val deviceId: String,
    ) : ViperRoute

    @Serializable
    data object Presets : ViperRoute

    @Serializable
    data class PresetDetail(
        val presetId: Long,
    ) : ViperRoute

    @Serializable
    data object Settings : ViperRoute

    @Serializable
    data object AppFilter : ViperRoute

    @Serializable
    data object DebugLog : ViperRoute

    @Serializable
    data class EqEditor(
        val bandCount: Int,
    ) : ViperRoute
}

@Composable
fun ViperNavigation(viewModel: MainViewModel = hiltViewModel()) {
    val backStack = rememberNavBackStack<ViperRoute>(ViperRoute.Main)

    fun pushRoute(route: ViperRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popRoute() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = ::popRoute,
        transition = NavTransitions.MiuixDefault,
    ) {
        entry<ViperRoute.Main> {
            MainScreen(
                viewModel = viewModel,
                onOpenDevices = { pushRoute(ViperRoute.Devices) },
                onOpenPresets = { pushRoute(ViperRoute.Presets) },
                onOpenSettings = { pushRoute(ViperRoute.Settings) },
                onOpenDebugLog = { pushRoute(ViperRoute.DebugLog) },
                onOpenEqEditor = { bandCount -> pushRoute(ViperRoute.EqEditor(bandCount)) },
            )
        }

        entry<ViperRoute.Devices>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val deviceSettings by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
            DevicesScreen(
                devices = deviceSettings,
                activeDeviceId = state.activeDeviceId,
                onSelectDevice = { deviceId -> pushRoute(ViperRoute.DeviceDetail(deviceId)) },
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.DeviceDetail>(swipeDismiss = NavSwipeDirection.LeftToRight) { route ->
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val deviceSettings by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
            val device =
                remember(deviceSettings, route.deviceId) {
                    deviceSettings.find { it.deviceId == route.deviceId }
                }
            DeviceDetailScreen(
                device = device,
                activeDeviceId = state.activeDeviceId,
                onRename = viewModel::renameDevice,
                onLoad = { deviceId ->
                    viewModel.loadDevicePreset(deviceId)
                    while (backStack.size > 1) {
                        backStack.removeLastOrNull()
                    }
                },
                onUpdate = viewModel::saveDevicePreset,
                onDelete = { deviceId ->
                    viewModel.deleteDeviceSettings(deviceId)
                    popRoute()
                },
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.Presets>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            val context = LocalContext.current
            val presets by viewModel.presetList.collectAsStateWithLifecycle()
            val clearAllProgressStr = stringResource(R.string.preset_clear_all_progress)
            val clearedStr = stringResource(R.string.preset_cleared)

            PresetsScreen(
                presets = presets,
                onSave = viewModel::savePreset,
                onClearAll = {
                    viewModel.clearAllPresets(
                        notificationTitle = clearAllProgressStr,
                        successStr = clearedStr,
                    ) { count ->
                        Toast.makeText(context, "$clearedStr: $count", Toast.LENGTH_SHORT).show()
                    }
                },
                onSelectPreset = { id -> pushRoute(ViperRoute.PresetDetail(id)) },
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.PresetDetail>(swipeDismiss = NavSwipeDirection.LeftToRight) { route ->
            val presets by viewModel.presetList.collectAsStateWithLifecycle()
            val preset =
                remember(presets, route.presetId) {
                    presets.find { it.id == route.presetId }
                }
            PresetDetailScreen(
                preset = preset,
                onRename = viewModel::renamePreset,
                onLoad = { id ->
                    viewModel.loadPreset(id)
                    while (backStack.size > 1) {
                        backStack.removeLastOrNull()
                    }
                },
                onUpdate = viewModel::updatePreset,
                onDelete = { id ->
                    viewModel.deletePreset(id)
                    popRoute()
                },
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.Settings>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            val context = LocalContext.current
            val autoStart by viewModel.autoStartEnabled.collectAsStateWithLifecycle()
            val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
            val aidlMode by viewModel.aidlModeEnabled.collectAsStateWithLifecycle()
            val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
            val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val excludedApps by viewModel.excludedApps.collectAsStateWithLifecycle()
            val includedApps by viewModel.includedApps.collectAsStateWithLifecycle()
            val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()

            val appVersionName =
                remember {
                    try {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
                    } catch (_: Exception) {
                        ""
                    }
                }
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

            LaunchedEffect(Unit) {
                viewModel.queryDriverStatus()
            }

            SettingsScreen(
                autoStartEnabled = autoStart,
                globalModeEnabled = globalMode,
                appFilterMode = appFilterMode,
                excludedAppsCount = excludedApps.size,
                includedAppsCount = includedApps.size,
                aidlModeActive = aidlMode,
                debugModeEnabled = debugMode,
                driverStatus = driverStatus,
                appVersionName = appVersionName,
                updateState = updateState,
                onAutoStartChanged = viewModel::toggleAutoStart,
                onGlobalModeChanged = viewModel::toggleGlobalMode,
                onOpenAppFilter = { pushRoute(ViperRoute.AppFilter) },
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
                onDownloadInstallUpdate = { release, onNoApk ->
                    viewModel.downloadAndInstall(release, onNoApk)
                },
                onDismissUpdate = viewModel::dismissUpdate,
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.AppFilter>(swipeDismiss = NavSwipeDirection.LeftToRight) {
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
            )
        }

        entry<ViperRoute.DebugLog>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            DebugLogScreen(
                onDisableDebug = {
                    viewModel.disableDebugMode()
                    popRoute()
                },
                onBack = ::popRoute,
            )
        }

        entry<ViperRoute.EqEditor>(swipeDismiss = NavSwipeDirection.LeftToRight) { route ->
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val eqVals = state.eq
            val bands = remember(eqVals.bands) { eqVals.bands.map { it.toFloat() } }
            EqEditorScreen(
                bands = bands,
                onBandsChange = viewModel::setEqBands,
                presetId = eqVals.presetId,
                presets = eqVals.presets,
                onPresetSelect = viewModel::setEqPreset,
                onPresetAdd = viewModel::addEqPreset,
                onPresetDelete = viewModel::deleteEqPreset,
                onReset = viewModel::resetEqBands,
                onBack = ::popRoute,
                bandCount = route.bandCount,
            )
        }
    }
}
