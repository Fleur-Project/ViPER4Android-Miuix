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
import com.llsl.viper4android.ui.screens.device.DevicesScreen
import com.llsl.viper4android.ui.screens.eq.EqEditorScreen
import com.llsl.viper4android.ui.screens.main.MainScreen
import com.llsl.viper4android.ui.screens.main.MainViewModel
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
    data object Presets : ViperRoute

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
    val context = LocalContext.current

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val deviceSettings by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val autoStart by viewModel.autoStartEnabled.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val aidlMode by viewModel.aidlModeEnabled.collectAsStateWithLifecycle()
    val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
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

    val clearAllProgressStr = stringResource(R.string.preset_clear_all_progress)
    val clearedStr = stringResource(R.string.preset_cleared)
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

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        transition = NavTransitions.MiuixDefault,
    ) {
        entry<ViperRoute.Main> {
            MainScreen(
                viewModel = viewModel,
                onOpenDevices = { backStack.add(ViperRoute.Devices) },
                onOpenPresets = { backStack.add(ViperRoute.Presets) },
                onOpenSettings = { backStack.add(ViperRoute.Settings) },
                onOpenDebugLog = { backStack.add(ViperRoute.DebugLog) },
                onOpenEqEditor = { bandCount -> backStack.add(ViperRoute.EqEditor(bandCount)) },
            )
        }

        entry<ViperRoute.Devices>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            DevicesScreen(
                devices = deviceSettings,
                activeDeviceId = state.activeDeviceId,
                onRename = viewModel::renameDevice,
                onLoad = { deviceId ->
                    viewModel.loadDevicePreset(deviceId)
                    backStack.removeLastOrNull()
                },
                onUpdate = viewModel::saveDevicePreset,
                onDelete = viewModel::deleteDeviceSettings,
                onBack = { backStack.removeLastOrNull() },
            )
        }

        entry<ViperRoute.Presets>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            PresetsScreen(
                presets = presets,
                onSave = viewModel::savePreset,
                onLoad = { id ->
                    viewModel.loadPreset(id)
                    backStack.removeLastOrNull()
                },
                onDelete = viewModel::deletePreset,
                onRename = viewModel::renamePreset,
                onUpdate = viewModel::updatePreset,
                onClearAll = {
                    viewModel.clearAllPresets(
                        notificationTitle = clearAllProgressStr,
                        successStr = clearedStr,
                    ) { count ->
                        Toast.makeText(context, "$clearedStr: $count", Toast.LENGTH_SHORT).show()
                    }
                },
                onBack = { backStack.removeLastOrNull() },
            )
        }

        entry<ViperRoute.Settings>(swipeDismiss = NavSwipeDirection.LeftToRight) {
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
                onOpenAppFilter = { backStack.add(ViperRoute.AppFilter) },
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
                onBack = { backStack.removeLastOrNull() },
            )
        }

        entry<ViperRoute.AppFilter>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            AppFilterScreen(
                filterMode = appFilterMode,
                onFilterModeChange = viewModel::setAppFilterMode,
                excludedApps = excludedApps,
                includedApps = includedApps,
                onToggleExcluded = viewModel::setAppExcluded,
                onToggleIncluded = viewModel::setAppIncluded,
                loadInstalledApps = viewModel::loadInstalledApps,
                onBack = { backStack.removeLastOrNull() },
            )
        }

        entry<ViperRoute.DebugLog>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            DebugLogScreen(
                onDisableDebug = {
                    viewModel.disableDebugMode()
                    backStack.removeLastOrNull()
                },
                onBack = { backStack.removeLastOrNull() },
            )
        }

        entry<ViperRoute.EqEditor>(swipeDismiss = NavSwipeDirection.LeftToRight) { route ->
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
                onBack = { backStack.removeLastOrNull() },
                bandCount = route.bandCount,
            )
        }
    }
}
