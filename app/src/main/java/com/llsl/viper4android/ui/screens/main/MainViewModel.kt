package com.llsl.viper4android.ui.screens.main

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.llsl.viper4android.BULK_OP_CHANNEL_ID
import com.llsl.viper4android.audio.AudioDevice
import com.llsl.viper4android.audio.AudioOutputDetector
import com.llsl.viper4android.data.backup.BackupArchive
import com.llsl.viper4android.data.backup.BackupExistingPreset
import com.llsl.viper4android.data.backup.BackupManifest
import com.llsl.viper4android.data.backup.BackupPayload
import com.llsl.viper4android.data.backup.BackupPreferencesSnapshot
import com.llsl.viper4android.data.backup.BackupPresetSummary
import com.llsl.viper4android.data.backup.BackupRestoreConflictPolicy
import com.llsl.viper4android.data.backup.BackupRestoreMode
import com.llsl.viper4android.data.backup.BackupRestorePlanner
import com.llsl.viper4android.data.backup.BackupRestorePreview
import com.llsl.viper4android.data.backup.BackupRestoreSummary
import com.llsl.viper4android.data.backup.BackupSelection
import com.llsl.viper4android.data.backup.ParsedBackupArchive
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.DsPreset
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.data.presetpack.PRESET_PACK_EXTENSION
import com.llsl.viper4android.data.presetpack.ParsedPresetPack
import com.llsl.viper4android.data.presetpack.PresetPackConflictPolicy
import com.llsl.viper4android.data.presetpack.PresetPackException
import com.llsl.viper4android.data.presetpack.PresetPackExistingPreset
import com.llsl.viper4android.data.presetpack.PresetPackFailureReason
import com.llsl.viper4android.data.presetpack.buildPresetPackPayloadFromFiles
import com.llsl.viper4android.data.presetpack.findPresetPackConflicts
import com.llsl.viper4android.data.presetpack.isPresetPackFileName
import com.llsl.viper4android.data.presetpack.planPresetPackImport
import com.llsl.viper4android.data.presetpack.readPresetPack
import com.llsl.viper4android.data.presetpack.writePresetPack
import com.llsl.viper4android.data.repository.StartupPrefsCache
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_EXCLUDE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_INCLUDE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_APP_FILTER_MODE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_AUTO_CHECK_UPDATES
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_AUTO_START
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_BLUR_ENABLED
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_COLOR_SPEC
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_DEBUG_MODE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_DENSITY_SCALE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_DYNAMIC_COLOR
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_EXCLUDED_APPS
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_GLOBAL_MODE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_HOME_QUICK_CONTROLS
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_INCLUDED_APPS
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_INCLUDE_RC_UPDATES
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_KEY_COLOR
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_LIQUID_BOTTOM_BAR
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_MASTER_ENABLE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_PALETTE_STYLE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_PITCH_BLACK_ENABLED
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_SETUP_COMPLETED
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_SQUIRCLE_ENABLED
import com.llsl.viper4android.data.repository.ViperRepository.Companion.PREF_THEME_MODE
import com.llsl.viper4android.effect.AbPreviewEndReason
import com.llsl.viper4android.effect.AbPreviewSlot
import com.llsl.viper4android.effect.AbPreviewState
import com.llsl.viper4android.effect.BoolListPref
import com.llsl.viper4android.effect.BoolPref
import com.llsl.viper4android.effect.DoubleListPref
import com.llsl.viper4android.effect.EFFECT_GROUPS
import com.llsl.viper4android.effect.ENABLE_PREF_BY_EFFECT_KEY
import com.llsl.viper4android.effect.EffectPref
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.effect.FloatListPref
import com.llsl.viper4android.effect.FloatPref
import com.llsl.viper4android.effect.IntListPref
import com.llsl.viper4android.effect.IntPref
import com.llsl.viper4android.effect.ListPref
import com.llsl.viper4android.effect.NullableLongPref
import com.llsl.viper4android.effect.PRESET_SCHEMA_VERSION
import com.llsl.viper4android.effect.StringPref
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.effect.effectiveAbAudioState
import com.llsl.viper4android.effect.endAbPreviewOnDeviceChange
import com.llsl.viper4android.effect.loadEffectStateFromPrefs
import com.llsl.viper4android.effect.resolveAcceptedAbState
import com.llsl.viper4android.effect.saveEffectPrefs
import com.llsl.viper4android.effect.selectAbPreviewSlot
import com.llsl.viper4android.effect.serializeEffectPrefs
import com.llsl.viper4android.service.ActiveSessionsSnapshot
import com.llsl.viper4android.service.ViperService
import com.llsl.viper4android.ui.screens.assets.LocalAudioAsset
import com.llsl.viper4android.ui.screens.assets.MissingAssetOwner
import com.llsl.viper4android.ui.screens.assets.MissingAudioFile
import com.llsl.viper4android.ui.screens.assets.activeKernelToReload
import com.llsl.viper4android.ui.screens.assets.findMissingAudioFiles
import com.llsl.viper4android.ui.screens.assets.normalizeMissingAssetKey
import com.llsl.viper4android.ui.screens.assets.planMissingAssetRepair
import com.llsl.viper4android.ui.screens.assets.replacementAssetReference
import com.llsl.viper4android.ui.screens.home.QuickControlsCatalog
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import com.llsl.viper4android.ui.screens.preset.PresetBatchImportSummary
import com.llsl.viper4android.ui.screens.preset.PresetImportCandidate
import com.llsl.viper4android.ui.screens.preset.PresetImportFailure
import com.llsl.viper4android.ui.screens.preset.PresetImportFailureReason
import com.llsl.viper4android.ui.screens.preset.PresetImportNamespace
import com.llsl.viper4android.ui.screens.preset.PresetImportNamespaceOptions
import com.llsl.viper4android.ui.screens.preset.PresetImportParseResult
import com.llsl.viper4android.ui.screens.preset.PresetImportReviewState
import com.llsl.viper4android.ui.screens.preset.PresetPackImportFailure
import com.llsl.viper4android.ui.screens.preset.PresetPackImportPreview
import com.llsl.viper4android.ui.screens.preset.PresetPackImportState
import com.llsl.viper4android.ui.screens.preset.RawPresetImportFile
import com.llsl.viper4android.ui.screens.preset.importPresetBatch
import com.llsl.viper4android.ui.screens.preset.parsePresetImportContent
import com.llsl.viper4android.ui.screens.preset.presetImportCopyFileName
import com.llsl.viper4android.ui.screens.preset.saveReviewedPresetImport
import com.llsl.viper4android.ui.screens.setup.AppSetupState
import com.llsl.viper4android.ui.screens.setup.DriverDownloadState
import com.llsl.viper4android.ui.screens.setup.isIgnoringBatteryOptimizations
import com.llsl.viper4android.ui.screens.setup.isModifyAudioRoutingGranted
import com.llsl.viper4android.ui.screens.setup.isNotificationPermissionGranted
import com.llsl.viper4android.ui.theme.DEFAULT_DENSITY_SCALE
import com.llsl.viper4android.ui.theme.ViperKeyColors
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.ui.theme.normalizeDensityScale
import com.llsl.viper4android.ui.theme.parseColorSpec
import com.llsl.viper4android.ui.theme.parsePaletteStyle
import com.llsl.viper4android.utils.DriverDownloader
import com.llsl.viper4android.utils.DriverHalProbe
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.DriverReleaseResult
import com.llsl.viper4android.utils.FileLogger
import com.llsl.viper4android.utils.ReleaseInfo
import com.llsl.viper4android.utils.RootShell
import com.llsl.viper4android.utils.UpdateChecker
import com.llsl.viper4android.utils.UpdateResult
import com.llsl.viper4android.utils.WavDecoder
import com.llsl.viper4android.viper.ParamValue
import com.llsl.viper4android.widget.ViperWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import com.llsl.viper4android.effect.cancelAbPreview as reduceCancelAbPreview
import com.llsl.viper4android.effect.updateAbPreviewSelection as reduceUpdateAbPreviewSelection

@Immutable
data class DriverStatus(
    val installed: Boolean = false,
    val probed: Boolean = false,
    val versionCode: Int = -1,
    val versionName: String = "",
    val architecture: String = "",
    val streaming: Boolean = false,
    val samplingRate: Int = 0,
    val processedFrames: Long = -1L,
    val driverEnabled: Boolean = false,
)

data class UpdateState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgress: Int = 0,
    val release: ReleaseInfo? = null,
    val upToDate: Boolean = false,
    val error: String? = null,
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
)

private data class SetupSystemSnapshot(
    val driverStatus: DriverStatus,
    val aidlModeEnabled: Boolean,
    val isSystemPrivileged: Boolean,
    val rootAvailable: Boolean?,
    val checkingRoot: Boolean,
)

private data class SetupPrefSnapshot(
    val globalModeEnabled: Boolean,
    val autoStartEnabled: Boolean,
    val themeMode: ViperThemeMode,
    val blurEnabled: Boolean,
    val autoCheckUpdates: Boolean,
)

private data class SetupRoutingSnapshot(
    val appFilterMode: String,
    val excludedAppsCount: Int,
    val includedAppsCount: Int,
    val masterEnabled: Boolean,
    val presetsCount: Int,
)

private data class SetupFlagSnapshot(
    val notificationsGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val includeRcUpdates: Boolean,
    val dynamicColorEnabled: Boolean,
)

@Suppress("StaticFieldLeak")
@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        application: Application,
        private val repository: ViperRepository,
        private val updateChecker: UpdateChecker,
        private val driverDownloader: DriverDownloader,
    ) : AndroidViewModel(application) {
        companion object {
            private const val NOTIFY_ID_PRESET_IMPORT = 2
            private const val NOTIFY_ID_PRESET_CLEAR = 3
            private const val NOTIFY_ID_KERNEL_IMPORT = 4
            private const val NOTIFY_ID_VDC_IMPORT = 5
            private const val PROGRESS_NOTIFY_MIN_GAP_MS = 200L
            private const val PROGRESS_DRAIN_DELAY_MS = 250L
            private const val PERSIST_DEBOUNCE_MS = 300L
        }

        val uiState: StateFlow<EffectState>
            field: MutableStateFlow<EffectState> = MutableStateFlow(EffectState())

        val masterEnable: StateFlow<Boolean> = uiStateSlice { it.masterEnable }
        val bypassed: StateFlow<Boolean> =
            repository
                .getBooleanPreference(ViperRepository.PREF_BYPASS, false)
                .distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.Eagerly, false)
        val activeDeviceName: StateFlow<String> = uiStateSlice { it.activeDeviceName }
        val activeDeviceId: StateFlow<String> = uiStateSlice { it.activeDeviceId }

        private fun <T> uiStateSlice(selector: (EffectState) -> T): StateFlow<T> =
            uiState
                .map(selector)
                .distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.Eagerly, selector(uiState.value))

        val presetList: StateFlow<List<Preset>?> =
            repository.getAllPresets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

        val favoriteOrders: StateFlow<Map<String, List<Long>>> =
            repository
                .getAllFavoriteOrders()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

        val favoritePresets: StateFlow<List<Preset>> =
            combine(
                repository.getFavoritePresets(),
                activeDeviceId,
                favoriteOrders,
            ) { favorites, deviceId, orders ->
                FavoriteRotation.resolve(favorites, orders[deviceId].orEmpty())
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val deviceSettingsList: StateFlow<List<DeviceSettings>?> =
            repository.getAllDeviceSettings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

        val driverStatus: StateFlow<DriverStatus>
            field: MutableStateFlow<DriverStatus> = MutableStateFlow(DriverStatus())

        val activeSessionsSnapshot: StateFlow<ActiveSessionsSnapshot>
            field: MutableStateFlow<ActiveSessionsSnapshot> = MutableStateFlow(ActiveSessionsSnapshot())

        val vdcFileList: StateFlow<List<String>>
            field: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())

        val kernelFileList: StateFlow<List<String>>
            field: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())

        val autoStartEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> = MutableStateFlow(false)

        val aidlModeEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> = MutableStateFlow(false)

        val globalModeEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> = MutableStateFlow(false)

        val debugModeEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> = MutableStateFlow(false)

        val includeRcUpdates: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> = MutableStateFlow(false)

        val autoCheckUpdates: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> = MutableStateFlow(false)

        val excludedApps: StateFlow<Set<String>>
            field: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())

        val includedApps: StateFlow<Set<String>>
            field: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())

        val appFilterMode: StateFlow<String>
            field: MutableStateFlow<String> = MutableStateFlow(FILTER_MODE_EXCLUDE)

        val updateState: StateFlow<UpdateState>
            field: MutableStateFlow<UpdateState> = MutableStateFlow(UpdateState())

        val driverDownloadState: StateFlow<DriverDownloadState>
            field: MutableStateFlow<DriverDownloadState> = MutableStateFlow(DriverDownloadState())

        val lastLoadedName: StateFlow<String?>
            field: MutableStateFlow<String?> = MutableStateFlow(null)

        val lastLoadedPresetId: StateFlow<Long?>
            field: MutableStateFlow<Long?> = MutableStateFlow(null)

        val presetImportReviewState: StateFlow<PresetImportReviewState>
            field: MutableStateFlow<PresetImportReviewState> = MutableStateFlow(PresetImportReviewState())

        val presetBatchImportSummary: StateFlow<PresetBatchImportSummary>
            field: MutableStateFlow<PresetBatchImportSummary> = MutableStateFlow(PresetBatchImportSummary())

        val presetPackImportState: StateFlow<PresetPackImportState>
            field: MutableStateFlow<PresetPackImportState> = MutableStateFlow(PresetPackImportState())

        val themeMode: StateFlow<ViperThemeMode>
            field: MutableStateFlow<ViperThemeMode> =
            MutableStateFlow(StartupPrefsCache.readThemeMode(application))

        val dynamicColorEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> =
            MutableStateFlow(StartupPrefsCache.readDynamicColorEnabled(application))

        val blurEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> =
            MutableStateFlow(StartupPrefsCache.readBlurEnabled(application))

        val keyColorKey: StateFlow<String>
            field: MutableStateFlow<String> =
            MutableStateFlow(StartupPrefsCache.readKeyColorKey(application))

        val paletteStyle: StateFlow<ThemePaletteStyle>
            field: MutableStateFlow<ThemePaletteStyle> =
            MutableStateFlow(StartupPrefsCache.readPaletteStyle(application))

        val colorSpec: StateFlow<ThemeColorSpec>
            field: MutableStateFlow<ThemeColorSpec> =
            MutableStateFlow(StartupPrefsCache.readColorSpec(application))

        val squircleEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> =
            MutableStateFlow(StartupPrefsCache.readSquircleEnabled(application))

        val pitchBlackEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> =
            MutableStateFlow(StartupPrefsCache.readPitchBlackEnabled(application))

        val liquidBottomBarEnabled: StateFlow<Boolean>
            field: MutableStateFlow<Boolean> =
            MutableStateFlow(StartupPrefsCache.readLiquidBottomBarEnabled(application))

        val densityScale: StateFlow<Float>
            field: MutableStateFlow<Float> =
            MutableStateFlow(StartupPrefsCache.readDensityScale(application))

        val setupCompleted: StateFlow<Boolean?>
            field: MutableStateFlow<Boolean?> =
            MutableStateFlow(StartupPrefsCache.readSetupCompletedOrNull(application))

        val quickControlKeys: StateFlow<List<String>>
            field: MutableStateFlow<List<String>> =
            MutableStateFlow(QuickControlsCatalog.DEFAULT_KEYS)

        private val isSystemPrivileged = MutableStateFlow(isModifyAudioRoutingGranted(application))
        private val rootAvailable = MutableStateFlow<Boolean?>(null)
        private val checkingRoot = MutableStateFlow(false)
        private val notificationsGranted = MutableStateFlow(isNotificationPermissionGranted(application))
        private val ignoringBatteryOptimizations = MutableStateFlow(isIgnoringBatteryOptimizations(application))

        private val setupSystemState =
            combine(
                driverStatus,
                aidlModeEnabled,
                isSystemPrivileged,
                rootAvailable,
                checkingRoot,
            ) { driver, aidl, privileged, root, probing ->
                SetupSystemSnapshot(
                    driverStatus = driver,
                    aidlModeEnabled = aidl,
                    isSystemPrivileged = privileged,
                    rootAvailable = root,
                    checkingRoot = probing,
                )
            }

        private val setupPrefState =
            combine(
                globalModeEnabled,
                autoStartEnabled,
                themeMode,
                blurEnabled,
                autoCheckUpdates,
            ) { global, autoStart, theme, blur, autoCheck ->
                SetupPrefSnapshot(
                    globalModeEnabled = global,
                    autoStartEnabled = autoStart,
                    themeMode = theme,
                    blurEnabled = blur,
                    autoCheckUpdates = autoCheck,
                )
            }

        private val setupRoutingState =
            combine(
                appFilterMode,
                excludedApps,
                includedApps,
                masterEnable,
                presetList,
            ) { filterMode, excluded, included, master, presets ->
                SetupRoutingSnapshot(
                    appFilterMode = filterMode,
                    excludedAppsCount = excluded.size,
                    includedAppsCount = included.size,
                    masterEnabled = master,
                    presetsCount = presets?.size ?: 0,
                )
            }

        private val setupFlagState =
            combine(
                notificationsGranted,
                ignoringBatteryOptimizations,
                includeRcUpdates,
                dynamicColorEnabled,
            ) { notifications, battery, includeRc, dynamicColor ->
                SetupFlagSnapshot(
                    notificationsGranted = notifications,
                    ignoringBatteryOptimizations = battery,
                    includeRcUpdates = includeRc,
                    dynamicColorEnabled = dynamicColor,
                )
            }

        val appSetupState: StateFlow<AppSetupState> =
            combine(
                setupSystemState,
                setupPrefState,
                setupRoutingState,
                setupFlagState,
            ) { system, prefs, routing, flags ->
                AppSetupState(
                    driverStatus = system.driverStatus,
                    aidlModeEnabled = system.aidlModeEnabled,
                    globalModeEnabled = prefs.globalModeEnabled,
                    isSystemPrivileged = system.isSystemPrivileged,
                    rootAvailable = system.rootAvailable,
                    checkingRoot = system.checkingRoot,
                    notificationsGranted = flags.notificationsGranted,
                    ignoringBatteryOptimizations = flags.ignoringBatteryOptimizations,
                    autoStartEnabled = prefs.autoStartEnabled,
                    themeMode = prefs.themeMode,
                    dynamicColorEnabled = flags.dynamicColorEnabled,
                    blurEnabled = prefs.blurEnabled,
                    appFilterMode = routing.appFilterMode,
                    excludedAppsCount = routing.excludedAppsCount,
                    includedAppsCount = routing.includedAppsCount,
                    masterEnabled = routing.masterEnabled,
                    presetsCount = routing.presetsCount,
                    autoCheckUpdates = prefs.autoCheckUpdates,
                    includeRcUpdates = flags.includeRcUpdates,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSetupState())

        val abPreviewState = MutableStateFlow(AbPreviewState())

        private var viperService: ViperService? = null
        private var serviceBound = false
        private val audioOutputDetector = AudioOutputDetector(application)
        private var pendingPresetPack: ParsedPresetPack? = null
        private var eqPresetsJob: Job? = null
        private var dsPresetsJob: Job? = null
        private var updateCheckJob: Job? = null
        private var updateCheckGeneration = 0L
        private var launchUpdateChecked = false
        private var updateDownloadJob: Job? = null
        private var driverCheckJob: Job? = null
        private var driverCheckGeneration = 0L
        private var driverDownloadJob: Job? = null
        private var halProbeJob: Job? = null
        private var halProbeGeneration = 0L
        private var rootProbeJob: Job? = null
        private var rootProbeGeneration = 0L

        private val serviceConnection =
            object : ServiceConnection {
                override fun onServiceConnected(
                    name: ComponentName?,
                    binder: IBinder?,
                ) {
                    val localBinder = binder as? ViperService.LocalBinder ?: return
                    viperService = localBinder.service
                    serviceBound = true
                    viperService?.setStateProvider {
                        effectiveAbAudioState(abPreviewState.value, uiState.value)
                    }
                    queryDriverStatus()
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    viperService = null
                    serviceBound = false
                }
            }

        init {
            refreshFileLists()
            observeExternalMasterChanges()
            val initialDevice = audioOutputDetector.activeDevice.value
            viewModelScope.launch {
                loadSettingsPreferences()
                refreshSetupEnvironment()
                triggerLaunchUpdateCheckIfEnabled()
                uiState.update { loadEffectStateFromPrefs(repository, it) }
                val dbName = repository.getDeviceSettings(initialDevice)?.deviceName ?: initialDevice.name
                uiState.update { it.copy(activeDeviceName = dbName, activeDeviceId = initialDevice.id) }
                loadEqPresetsForBandCount(uiState.value.eq.bandCount)
                loadDsPresets()
                loadDeviceSettings(initialDevice)
                ensureDeviceEntry(initialDevice)
                bindToService()
                audioOutputDetector.activeDevice.collect { device ->
                    val currentId = uiState.value.activeDeviceId
                    if (device.id != currentId) {
                        if (abPreviewState.value.active) {
                            abPreviewState.value = endAbPreviewOnDeviceChange(abPreviewState.value, device.id)
                        }
                        val deviceName = repository.getDeviceSettings(device)?.deviceName ?: device.name
                        uiState.update { it.copy(activeDeviceName = deviceName, activeDeviceId = device.id) }
                        loadDeviceSettings(device)
                        ViperWidgetUpdater.requestUpdate(getApplication())
                    }
                    ensureDeviceEntry(device)
                }
            }
        }

        override fun onCleared() {
            val preview = abPreviewState.value
            if (preview.active) {
                val restored = reduceCancelAbPreview(preview, uiState.value, AbPreviewEndReason.CANCELLED)
                abPreviewState.value = restored.state
                restored.dispatchState?.let { viperService?.dispatchFullState(it) }
            }
            runBlocking(Dispatchers.IO) { saveCurrentDeviceSettings() }
            audioOutputDetector.stop()
            if (serviceBound) {
                getApplication<Application>().unbindService(serviceConnection)
                serviceBound = false
            }
            viperService = null
        }

        private fun observeExternalMasterChanges() {
            viewModelScope.launch {
                repository
                    .getBooleanPreference(PREF_MASTER_ENABLE, false)
                    .distinctUntilChanged()
                    .collect { enabled ->
                        uiState.update { it.copy(masterEnable = enabled) }
                    }
            }
        }

        private val persistJobs = mutableMapOf<String, Job>()

        fun <T> applyPref(
            pref: EffectPref<T>,
            value: T,
        ) {
            uiState.update { pref.set(it, value) }
            if (pref.paramId != -1 && uiState.value.masterEnable && shouldDispatch(pref)) {
                when (pref) {
                    is BoolPref -> {
                        viperService?.setParam(pref.paramId, ParamValue.Bool(value as Boolean))
                    }

                    is IntPref -> {
                        viperService?.setParam(pref.paramId, ParamValue.IntV(value as Int))
                    }

                    is FloatPref -> {
                        viperService?.setParam(pref.paramId, ParamValue.FloatV(value as Float))
                    }

                    is DoubleListPref -> {
                        @Suppress("UNCHECKED_CAST")
                        viperService?.setParam(pref.paramId, ParamValue.Floats(pref.toFloatArray(value as List<Double>)))
                    }

                    else -> {}
                }
            }
            persistJobs[pref.prefKey]?.cancel()
            persistJobs[pref.prefKey] =
                viewModelScope.launch(Dispatchers.IO) {
                    delay(PERSIST_DEBOUNCE_MS.milliseconds)
                    persistPref(pref, value)
                }
        }

        private fun <E> replaceAt(
            list: List<E>,
            index: Int,
            value: E,
            pad: E,
            count: Int = 5,
        ): List<E> {
            val mutable = list.toMutableList()
            while (mutable.size <= index) mutable.add(pad)
            mutable[index] = value
            return if (mutable.size > count) mutable.take(count) else mutable.toList()
        }

        fun <E> applyBandPref(
            pref: ListPref<E>,
            band: Int,
            value: E,
            count: Int = 5,
        ) {
            val updated = replaceAt(pref.get(uiState.value), band, value, pref.padValue, count)
            applyPref(pref, updated)
            ifMasterOn {
                when (value) {
                    is Boolean -> viperService?.setParam(pref.paramId, ParamValue.Bool(value, band))
                    is Int -> viperService?.setParam(pref.paramId, ParamValue.IntV(value, band))
                    is Float -> viperService?.setParam(pref.paramId, ParamValue.FloatV(value, band))
                }
            }
        }

        private fun shouldDispatch(pref: EffectPref<*>): Boolean {
            val enablePref = ENABLE_PREF_BY_EFFECT_KEY[pref.effectKey] ?: return true
            if (pref === enablePref) return true
            return enablePref.get(uiState.value)
        }

        private inline fun ifMasterOn(block: () -> Unit) {
            if (uiState.value.masterEnable) block()
        }

        @Suppress("UNCHECKED_CAST")
        private suspend fun persistPref(
            pref: EffectPref<*>,
            value: Any?,
        ) {
            when (pref) {
                is IntPref -> {
                    repository.setIntPreference(pref.prefKey, value as Int)
                }

                is FloatPref -> {
                    repository.setFloatPreference(pref.prefKey, value as Float)
                }

                is BoolPref -> {
                    repository.setBooleanPreference(pref.prefKey, value as Boolean)
                }

                is StringPref -> {
                    repository.setStringPreference(pref.prefKey, value as String)
                }

                is NullableLongPref -> {
                    repository.setIntPreference(pref.prefKey, (value as Long?)?.toInt() ?: -1)
                }

                is IntListPref -> {
                    val list = value as List<Int>
                    repository.setStringPreference(pref.prefKey, list.joinToString(";"))
                }

                is FloatListPref -> {
                    val list = value as List<Float>
                    repository.setStringPreference(pref.prefKey, list.joinToString(";") { String.format(Locale.US, "%.4f", it) })
                }

                is BoolListPref -> {
                    val list = value as List<Boolean>
                    repository.setStringPreference(pref.prefKey, list.joinToString(";") { if (it) "1" else "0" })
                }

                is DoubleListPref -> {
                    val list = value as List<Double>
                    repository.setStringPreference(pref.prefKey, list.joinToString(";") { String.format(Locale.US, "%.1f", it) })
                }
            }
        }

        private fun bindToService() {
            val intent = Intent(getApplication(), ViperService::class.java)
            getApplication<Application>().bindService(
                intent,
                serviceConnection,
                Context.BIND_AUTO_CREATE,
            )
        }

        private fun currentVersionName(): String =
            try {
                val app = getApplication<Application>()
                app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""
            } catch (_: Exception) {
                ""
            }

        private fun isRcBuild(): Boolean = currentVersionName().contains("-rc.", ignoreCase = true)

        private suspend fun loadSettingsPreferences() {
            autoStartEnabled.value = repository.getBooleanPreference(PREF_AUTO_START, false).first()
            globalModeEnabled.value = repository.getBooleanPreference(PREF_GLOBAL_MODE, false).first()
            debugModeEnabled.value = repository.getBooleanPreference(PREF_DEBUG_MODE, false).first()
            autoCheckUpdates.value = repository.getBooleanPreference(PREF_AUTO_CHECK_UPDATES, false).first()
            includeRcUpdates.value =
                repository.getBooleanPreference(PREF_INCLUDE_RC_UPDATES, isRcBuild()).first()
            val rawThemeMode = repository.getStringPreference(PREF_THEME_MODE, ViperThemeMode.System.key).first()
            val loadedThemeMode = ViperThemeMode.fromKey(rawThemeMode)
            val storedDynamicColor = repository.getBooleanPreferenceOrNull(PREF_DYNAMIC_COLOR).first()
            val loadedDynamicColor =
                storedDynamicColor ?: ViperThemeMode.isLegacyMonetKey(rawThemeMode)
            themeMode.value = loadedThemeMode
            dynamicColorEnabled.value = loadedDynamicColor
            StartupPrefsCache.writeThemeMode(getApplication(), loadedThemeMode)
            StartupPrefsCache.writeDynamicColorEnabled(getApplication(), loadedDynamicColor)
            if (storedDynamicColor == null || ViperThemeMode.isLegacyMonetKey(rawThemeMode)) {
                repository.setStringPreference(PREF_THEME_MODE, loadedThemeMode.key)
                repository.setBooleanPreference(PREF_DYNAMIC_COLOR, loadedDynamicColor)
            }

            val loadedBlurEnabled = repository.getBooleanPreference(PREF_BLUR_ENABLED, true).first()
            blurEnabled.value = loadedBlurEnabled
            StartupPrefsCache.writeBlurEnabled(getApplication(), loadedBlurEnabled)

            val loadedKeyColor =
                ViperKeyColors.fromKey(repository.getStringPreference(PREF_KEY_COLOR, ViperKeyColors.KEY_DEFAULT).first()).key
            keyColorKey.value = loadedKeyColor
            StartupPrefsCache.writeKeyColorKey(getApplication(), loadedKeyColor)

            val loadedPaletteStyle =
                parsePaletteStyle(repository.getStringPreference(PREF_PALETTE_STYLE, ThemePaletteStyle.TonalSpot.name).first())
            paletteStyle.value = loadedPaletteStyle
            StartupPrefsCache.writePaletteStyle(getApplication(), loadedPaletteStyle)

            val loadedColorSpec =
                parseColorSpec(repository.getStringPreference(PREF_COLOR_SPEC, ThemeColorSpec.Spec2021.name).first())
            colorSpec.value = loadedColorSpec
            StartupPrefsCache.writeColorSpec(getApplication(), loadedColorSpec)

            val loadedSquircle = repository.getBooleanPreference(PREF_SQUIRCLE_ENABLED, true).first()
            squircleEnabled.value = loadedSquircle
            StartupPrefsCache.writeSquircleEnabled(getApplication(), loadedSquircle)

            val loadedPitchBlack = repository.getBooleanPreference(PREF_PITCH_BLACK_ENABLED, false).first()
            pitchBlackEnabled.value = loadedPitchBlack
            StartupPrefsCache.writePitchBlackEnabled(getApplication(), loadedPitchBlack)

            val loadedLiquidBottomBar = repository.getBooleanPreference(PREF_LIQUID_BOTTOM_BAR, false).first()
            liquidBottomBarEnabled.value = loadedLiquidBottomBar
            StartupPrefsCache.writeLiquidBottomBarEnabled(getApplication(), loadedLiquidBottomBar)

            val loadedDensityScale =
                normalizeDensityScale(repository.getFloatPreference(PREF_DENSITY_SCALE, DEFAULT_DENSITY_SCALE).first())
            densityScale.value = loadedDensityScale
            StartupPrefsCache.writeDensityScale(getApplication(), loadedDensityScale)

            val loadedSetupCompleted = repository.getBooleanPreference(PREF_SETUP_COMPLETED, false).first()
            setupCompleted.value = loadedSetupCompleted
            StartupPrefsCache.writeSetupCompleted(getApplication(), loadedSetupCompleted)
            val rawQuickControls = repository.getStringPreference(PREF_HOME_QUICK_CONTROLS, "").first()
            quickControlKeys.value = QuickControlsCatalog.deserializeKeys(rawQuickControls)
            viewModelScope.launch {
                repository
                    .getStringPreference(ViperRepository.PREF_LAST_PRESET_ID, "")
                    .distinctUntilChanged()
                    .collect { raw ->
                        lastLoadedPresetId.value = raw.toLongOrNull()
                    }
            }
            viewModelScope.launch {
                repository
                    .getStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, "")
                    .distinctUntilChanged()
                    .collect { raw ->
                        lastLoadedName.value = raw.ifBlank { null }
                    }
            }
            aidlModeEnabled.value = repository.aidlMode
            viewModelScope.launch {
                repository.getStringSetPreference(PREF_EXCLUDED_APPS).collect { excludedApps.value = it }
            }
            viewModelScope.launch {
                repository.getStringSetPreference(PREF_INCLUDED_APPS).collect { includedApps.value = it }
            }
            viewModelScope.launch {
                repository.getAppFilterMode().collect { appFilterMode.value = it }
            }
        }

        private fun loadEqPresetsForBandCount(bandCount: Int) {
            eqPresetsJob?.cancel()
            eqPresetsJob =
                viewModelScope.launch {
                    repository.getEqPresetsByBandCount(bandCount).collect { presets ->
                        uiState.update { it.copy(eq = it.eq.copy(presets = presets)) }
                    }
                }
        }

        private fun loadDsPresets() {
            dsPresetsJob?.cancel()
            dsPresetsJob =
                viewModelScope.launch {
                    repository.getAllDsPresets().collect { presets ->
                        uiState.update { it.copy(dynamicSystem = it.dynamicSystem.copy(presets = presets)) }
                    }
                }
        }

        fun dispatchFullState() {
            val service = viperService ?: return
            service.dispatchFullState(uiState.value)
        }

        fun resetAllEffects() {
            viewModelScope.launch {
                val current = uiState.value
                val defaults = EffectState()
                val resetState =
                    defaults.copy(
                        masterEnable = current.masterEnable,
                        eq = defaults.eq.copy(presets = current.eq.presets),
                        dynamicSystem = defaults.dynamicSystem.copy(presets = current.dynamicSystem.presets),
                        activeDeviceName = current.activeDeviceName,
                        activeDeviceId = current.activeDeviceId,
                    )
                uiState.value = resetState
                saveEffectPrefs(repository, resetState)
                lastLoadedName.value = null
                lastLoadedPresetId.value = null
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, "")
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, "")
                viperService?.resetAllEffects(resetState)
                ViperWidgetUpdater.requestUpdate(getApplication())
            }
        }

        fun setMasterEnabled(enabled: Boolean) {
            FileLogger.i("ViewModel", "Master: ${if (enabled) "ON" else "OFF"}")
            applyPref(Effects.masterEnable, enabled)
            dispatchFullState()
            viewModelScope.launch {
                repository.setBooleanPreference(PREF_MASTER_ENABLE, enabled)
                ViperWidgetUpdater.requestUpdate(getApplication())
            }
        }

        fun setBypassed(enabled: Boolean) {
            if (!uiState.value.masterEnable) return
            FileLogger.i("ViewModel", "Bypass: ${if (enabled) "ON" else "OFF"}")
            viewModelScope.launch {
                repository.setBooleanPreference(ViperRepository.PREF_BYPASS, enabled)
                ViperService.setBypass(getApplication(), enabled)
                ViperWidgetUpdater.requestUpdate(getApplication())
            }
        }

        fun setConvolverKernel(fileName: String) {
            FileLogger.i("ViewModel", "Convolver kernel: $fileName")
            applyPref(Effects.convolver.kernelFile, fileName)
            if (!uiState.value.convolver.enable) return
            viewModelScope.launch(Dispatchers.IO) { applyConvolverKernel(fileName) }
        }

        private fun applyConvolverKernel(fileName: String) {
            if (!uiState.value.convolver.enable) return
            try {
                ifMasterOn {
                    viperService?.applyConvolverKernel(fileName, force = true)
                }
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to apply kernel: $fileName", e)
            }
        }

        fun setDdcDevice(name: String) {
            FileLogger.i("ViewModel", "DDC device: $name")
            applyPref(Effects.ddc.device, name)
            if (!uiState.value.ddc.enable) return
            viewModelScope.launch(Dispatchers.IO) { applyDdcDevice(name) }
        }

        private fun applyDdcDevice(name: String) {
            if (!uiState.value.ddc.enable) return
            try {
                ifMasterOn {
                    viperService?.applyDdcDevice(name, force = true)
                }
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to apply DDC device: $name", e)
            }
        }

        fun setEqPreset(presetId: Long) {
            viewModelScope.launch {
                val preset = repository.getEqPresetById(presetId) ?: return@launch
                val bands: List<Double> =
                    preset.bands
                        .split(";")
                        .filter { it.isNotBlank() }
                        .mapNotNull { it.toDoubleOrNull() }
                applyPref(Effects.equalizer.presetId, presetId)
                applyPref(Effects.equalizer.bands, bands)
                uiState.update { state ->
                    val updatedMap =
                        state.eq.bandsMap
                            .toMutableMap()
                            .apply { put(state.eq.bandCount, bands) }
                    state.copy(eq = state.eq.copy(bandsMap = updatedMap))
                }
            }
        }

        fun setEqBands(bands: List<Double>) {
            applyPref(Effects.equalizer.presetId, null)
            applyPref(Effects.equalizer.bands, bands)
            uiState.update { state ->
                val updatedMap =
                    state.eq.bandsMap
                        .toMutableMap()
                        .apply { put(state.eq.bandCount, bands) }
                state.copy(eq = state.eq.copy(bandsMap = updatedMap))
            }
        }

        fun setEqBandCount(count: Int) {
            val state = uiState.value
            val oldCount = state.eq.bandCount
            FileLogger.d("ViewModel", "EQ band count: $oldCount -> $count")
            val updatedMap =
                state.eq.bandsMap
                    .toMutableMap()
                    .apply { put(oldCount, state.eq.bands) }
            val defaultBands = List(count) { 0.0 }
            val bands = updatedMap[count] ?: defaultBands
            uiState.update {
                it.copy(
                    eq =
                        it.eq.copy(
                            bandCount = count,
                            bands = bands,
                            presetId = null,
                            bandsMap = updatedMap,
                        ),
                )
            }

            val joinDoubles: (List<Double>) -> String = { list ->
                list.joinToString(";") { String.format(Locale.US, "%.1f", it) }
            }
            viewModelScope.launch {
                repository.setStringPreference("eq_bands_$oldCount", joinDoubles(state.eq.bands))
                repository.setStringPreference("eq_bands_$count", joinDoubles(bands))
                repository.setIntPreference(Effects.equalizer.presetId.prefKey, -1)
            }
            applyPref(Effects.equalizer.bandCount, count)
            applyPref(Effects.equalizer.bands, bands)
            loadEqPresetsForBandCount(count)
        }

        fun addEqPreset(name: String) {
            val state = uiState.value
            val bandsStr =
                state.eq.bands.joinToString(";") {
                    String.format(Locale.US, "%.1f", it)
                }
            val preset =
                EqPreset(
                    name = name,
                    bandCount = state.eq.bandCount,
                    bands = bandsStr,
                )
            viewModelScope.launch {
                val id = repository.saveEqPreset(preset)
                applyPref(Effects.equalizer.presetId, id)
            }
        }

        fun deleteEqPreset(presetId: Long) {
            viewModelScope.launch {
                repository.deleteEqPresetById(presetId)
                if (uiState.value.eq.presetId == presetId) {
                    applyPref(Effects.equalizer.presetId, null)
                }
            }
        }

        fun resetEqBands() {
            val bandCount = uiState.value.eq.bandCount
            val flat = List(bandCount) { 0.0 }
            setEqBands(flat)
            applyPref(Effects.equalizer.presetId, null)
        }

        fun setDynamicSystemXLow(value: Int) {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.xLow, value)
        }

        fun setDynamicSystemXHigh(value: Int) {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.xHigh, value)
        }

        fun setDynamicSystemYLow(value: Int) {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.yLow, value)
        }

        fun setDynamicSystemYHigh(value: Int) {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.yHigh, value)
        }

        fun setDynamicSystemSideGainLow(value: Float) {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.sideGainLow, value)
        }

        fun setDynamicSystemSideGainHigh(value: Float) {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.sideGainHigh, value)
        }

        fun setDynamicSystemPreset(presetId: Long) {
            viewModelScope.launch {
                val preset = repository.getDsPresetById(presetId) ?: return@launch
                applyPref(Effects.dynamicSystem.presetId, presetId)
                applyPref(Effects.dynamicSystem.xLow, preset.xLow)
                applyPref(Effects.dynamicSystem.xHigh, preset.xHigh)
                applyPref(Effects.dynamicSystem.yLow, preset.yLow)
                applyPref(Effects.dynamicSystem.yHigh, preset.yHigh)
                applyPref(Effects.dynamicSystem.sideGainLow, preset.sideGainLow)
                applyPref(Effects.dynamicSystem.sideGainHigh, preset.sideGainHigh)
            }
        }

        fun addDynamicSystemPreset(name: String) {
            val v = uiState.value.dynamicSystem
            viewModelScope.launch {
                val id =
                    repository.saveDsPreset(
                        DsPreset(
                            name = name,
                            xLow = v.xLow,
                            xHigh = v.xHigh,
                            yLow = v.yLow,
                            yHigh = v.yHigh,
                            sideGainLow = v.sideGainLow,
                            sideGainHigh = v.sideGainHigh,
                        ),
                    )
                applyPref(Effects.dynamicSystem.presetId, id)
            }
        }

        fun deleteDynamicSystemPreset(presetId: Long) {
            viewModelScope.launch {
                repository.deleteDsPresetById(presetId)
                if (uiState.value.dynamicSystem.presetId == presetId) {
                    applyPref(Effects.dynamicSystem.presetId, null)
                }
            }
        }

        fun resetDynamicSystemCoefficients() {
            applyPref(Effects.dynamicSystem.presetId, null)
            applyPref(Effects.dynamicSystem.xLow, Effects.dynamicSystem.xLow.defaultValue)
            applyPref(Effects.dynamicSystem.xHigh, Effects.dynamicSystem.xHigh.defaultValue)
            applyPref(Effects.dynamicSystem.yLow, Effects.dynamicSystem.yLow.defaultValue)
            applyPref(Effects.dynamicSystem.yHigh, Effects.dynamicSystem.yHigh.defaultValue)
            applyPref(Effects.dynamicSystem.sideGainLow, Effects.dynamicSystem.sideGainLow.defaultValue)
            applyPref(Effects.dynamicSystem.sideGainHigh, Effects.dynamicSystem.sideGainHigh.defaultValue)
        }

        fun addDynamicEqBand() {
            val state = uiState.value
            val cur = state.dynamicEq
            if (cur.bandCount >= 10) return
            val newCount = cur.bandCount + 1

            fun <T> List<T>.resized(
                size: Int,
                fill: (Int) -> T,
            ): List<T> = List(size) { getOrElse(it, fill) }

            val newFreq =
                if (cur.bandCount == 0) {
                    1000
                } else {
                    (cur.freqs.getOrElse(cur.bandCount - 1) { 1000 } * 2).coerceAtMost(20000)
                }
            applyPref(Effects.dynamicEq.freqs, cur.freqs.resized(newCount) { newFreq })
            applyPref(Effects.dynamicEq.qs, cur.qs.resized(newCount) { 1.5f })
            applyPref(Effects.dynamicEq.gains, cur.gains.resized(newCount) { 0.0f })
            applyPref(Effects.dynamicEq.thresholds, cur.thresholds.resized(newCount) { -30.0f })
            applyPref(Effects.dynamicEq.attacks, cur.attacks.resized(newCount) { 10.0f })
            applyPref(Effects.dynamicEq.releases, cur.releases.resized(newCount) { 100.0f })
            applyPref(Effects.dynamicEq.filterTypes, cur.filterTypes.resized(newCount) { 0 })
            applyPref(Effects.dynamicEq.bandCount, newCount)
        }

        fun removeDynamicEqBand(index: Int) {
            val state = uiState.value
            val cur = state.dynamicEq
            if (cur.bandCount <= 1) return
            if (index !in 0 until cur.bandCount) return
            val newCount = cur.bandCount - 1

            fun <T> List<T>.removeBand(): List<T> = take(cur.bandCount).filterIndexed { idx, _ -> idx != index }

            applyPref(Effects.dynamicEq.bandCount, newCount)
            applyPref(Effects.dynamicEq.freqs, cur.freqs.removeBand())
            applyPref(Effects.dynamicEq.qs, cur.qs.removeBand())
            applyPref(Effects.dynamicEq.gains, cur.gains.removeBand())
            applyPref(Effects.dynamicEq.thresholds, cur.thresholds.removeBand())
            applyPref(Effects.dynamicEq.attacks, cur.attacks.removeBand())
            applyPref(Effects.dynamicEq.releases, cur.releases.removeBand())
            applyPref(Effects.dynamicEq.filterTypes, cur.filterTypes.removeBand())
        }

        fun setPlaybackGainControlEnabled(enabled: Boolean) {
            applyPref(Effects.playbackGainControl.enable, enabled)
            if (enabled) {
                val v = uiState.value.playbackGainControl
                applyPref(Effects.playbackGainControl.strength, v.strength)
                applyPref(Effects.playbackGainControl.maxGain, v.maxGain)
                applyPref(Effects.playbackGainControl.outputThreshold, v.outputThreshold)
            }
        }

        fun setLufsEnabled(enabled: Boolean) {
            applyPref(Effects.lufs.enable, enabled)
            if (enabled) {
                val v = uiState.value.lufs
                applyPref(Effects.lufs.target, v.target)
                applyPref(Effects.lufs.maxGain, v.maxGain)
                applyPref(Effects.lufs.speed, v.speed)
            }
        }

        fun setFetCompressorEnabled(enabled: Boolean) {
            applyPref(Effects.fetCompressor.enable, enabled)
            if (enabled) {
                val v = uiState.value.fetCompressor
                applyPref(Effects.fetCompressor.threshold, v.threshold)
                applyPref(Effects.fetCompressor.ratio, v.ratio)
                applyPref(Effects.fetCompressor.kneeAuto, v.kneeAuto)
                applyPref(Effects.fetCompressor.knee, v.knee)
                applyPref(Effects.fetCompressor.kneeMulti, v.kneeMulti)
                applyPref(Effects.fetCompressor.gainAuto, v.gainAuto)
                applyPref(Effects.fetCompressor.gain, v.gain)
            }
        }

        fun setMultibandCompressorEnabled(enabled: Boolean) {
            applyPref(Effects.multibandCompressor.enable, enabled)
            if (enabled) {
                val mbc = Effects.multibandCompressor
                val intPrefs =
                    listOf(
                        mbc.crossovers,
                    )
                val floatPrefs =
                    listOf(
                        mbc.thresholds,
                        mbc.ratios,
                        mbc.gains,
                        mbc.knees,
                        mbc.kneeMultis,
                        mbc.attacks,
                        mbc.maxAttacks,
                        mbc.releases,
                        mbc.maxReleases,
                        mbc.crests,
                        mbc.adapts,
                    )
                val boolPrefs =
                    listOf(
                        mbc.bandEnables,
                        mbc.kneeAutos,
                        mbc.gainAutos,
                        mbc.attackAutos,
                        mbc.releaseAutos,
                        mbc.noClips,
                    )
                val count = 5
                var i = 0
                for (pref in intPrefs) {
                    val values = pref.get(uiState.value)
                    for (band in 0 until count) {
                        i++
                        applyBandPref(pref, band, values.getOrElse(band) { 0 }, count)
                    }
                }
                for (pref in floatPrefs) {
                    val values = pref.get(uiState.value)
                    for (band in 0 until count) {
                        i++
                        applyBandPref(pref, band, values.getOrElse(band) { 0.0f }, count)
                    }
                }
                for (pref in boolPrefs) {
                    val values = pref.get(uiState.value)
                    for (band in 0 until count) {
                        i++
                        applyBandPref(pref, band, values.getOrElse(band) { false }, count)
                    }
                }
            }
        }

        fun setDdcEnabled(enabled: Boolean) {
            applyPref(Effects.ddc.enable, enabled)
            if (enabled) {
                val v = uiState.value.ddc
                applyPref(Effects.ddc.device, v.device)
                viewModelScope.launch(Dispatchers.IO) {
                    applyDdcDevice(v.device)
                }
            }
        }

        fun setSpectrumExtensionEnabled(enabled: Boolean) {
            applyPref(Effects.spectrumExtension.enable, enabled)
            if (enabled) {
                val v = uiState.value.spectrumExtension
                applyPref(Effects.spectrumExtension.strength, v.strength)
                applyPref(Effects.spectrumExtension.exciter, v.exciter)
            }
        }

        fun setEqEnabled(enabled: Boolean) {
            applyPref(Effects.equalizer.enable, enabled)
            if (enabled) {
                val v = uiState.value.eq
                applyPref(Effects.equalizer.bandCount, v.bandCount)
                applyPref(Effects.equalizer.bands, v.bands)
            }
        }

        fun setDynamicEqEnabled(enabled: Boolean) {
            applyPref(Effects.dynamicEq.enable, enabled)
            if (enabled) {
                val count = uiState.value.dynamicEq.bandCount
                applyPref(Effects.dynamicEq.bandCount, count)
                val intPrefs =
                    listOf(
                        Effects.dynamicEq.freqs,
                        Effects.dynamicEq.filterTypes,
                    )
                val floatPrefs =
                    listOf(
                        Effects.dynamicEq.qs,
                        Effects.dynamicEq.gains,
                        Effects.dynamicEq.thresholds,
                        Effects.dynamicEq.attacks,
                        Effects.dynamicEq.releases,
                    )
                var i = 0
                for (pref in intPrefs) {
                    val values = pref.get(uiState.value)
                    for (band in 0 until count) {
                        i++
                        applyBandPref(pref, band, values[band], count)
                    }
                }
                for (pref in floatPrefs) {
                    val values = pref.get(uiState.value)
                    for (band in 0 until count) {
                        i++
                        applyBandPref(pref, band, values[band], count)
                    }
                }
            }
        }

        fun setConvolverEnabled(enabled: Boolean) {
            applyPref(Effects.convolver.enable, enabled)
            if (enabled) {
                val v = uiState.value.convolver
                applyPref(Effects.convolver.kernelFile, v.kernelFile)
                applyPref(Effects.convolver.crossChannel, v.crossChannel)
                viewModelScope.launch(Dispatchers.IO) {
                    applyConvolverKernel(v.kernelFile)
                }
            }
        }

        fun setFieldSurroundEnabled(enabled: Boolean) {
            applyPref(Effects.fieldSurround.enable, enabled)
            if (enabled) {
                val v = uiState.value.fieldSurround
                applyPref(Effects.fieldSurround.widening, v.widening)
                applyPref(Effects.fieldSurround.midImage, v.midImage)
                applyPref(Effects.fieldSurround.depth, v.depth)
            }
        }

        fun setDiffSurroundEnabled(enabled: Boolean) {
            applyPref(Effects.diffSurround.enable, enabled)
            if (enabled) {
                val v = uiState.value.diffSurround
                applyPref(Effects.diffSurround.delay, v.delay)
                applyPref(Effects.diffSurround.reverse, v.reverse)
                applyPref(Effects.diffSurround.wetDryMix, v.wetDryMix)
                applyPref(Effects.diffSurround.lpCutoff, v.lpCutoff)
            }
        }

        fun setStereoImagerEnabled(enabled: Boolean) {
            applyPref(Effects.stereoImager.enable, enabled)
            if (enabled) {
                val v = uiState.value.stereoImager
                applyPref(Effects.stereoImager.lowWidth, v.lowWidth)
                applyPref(Effects.stereoImager.midWidth, v.midWidth)
                applyPref(Effects.stereoImager.highWidth, v.highWidth)
                applyPref(Effects.stereoImager.lowCrossover, v.lowCrossover)
                applyPref(Effects.stereoImager.highCrossover, v.highCrossover)
            }
        }

        fun setHeadphoneSurroundEnabled(enabled: Boolean) {
            applyPref(Effects.headphoneSurround.enable, enabled)
            if (enabled) {
                val v = uiState.value.headphoneSurround
                applyPref(Effects.headphoneSurround.quality, v.quality)
            }
        }

        fun setReverbEnabled(enabled: Boolean) {
            applyPref(Effects.reverb.enable, enabled)
            if (enabled) {
                val v = uiState.value.reverb
                applyPref(Effects.reverb.roomSize, v.roomSize)
                applyPref(Effects.reverb.width, v.width)
                applyPref(Effects.reverb.damp, v.damp)
                applyPref(Effects.reverb.wet, v.wet)
                applyPref(Effects.reverb.dry, v.dry)
            }
        }

        fun setDynamicSystemEnabled(enabled: Boolean) {
            applyPref(Effects.dynamicSystem.enable, enabled)
            if (enabled) {
                val v = uiState.value.dynamicSystem
                applyPref(Effects.dynamicSystem.strength, v.strength)
                applyPref(Effects.dynamicSystem.xLow, v.xLow)
                applyPref(Effects.dynamicSystem.xHigh, v.xHigh)
                applyPref(Effects.dynamicSystem.yLow, v.yLow)
                applyPref(Effects.dynamicSystem.yHigh, v.yHigh)
                applyPref(Effects.dynamicSystem.sideGainLow, v.sideGainLow)
                applyPref(Effects.dynamicSystem.sideGainHigh, v.sideGainHigh)
            }
        }

        fun setTubeSimulatorEnabled(enabled: Boolean) {
            applyPref(Effects.tubeSimulator.enable, enabled)
            if (enabled) {
                val v = uiState.value.tubeSimulator
                applyPref(Effects.tubeSimulator.model, v.model)
                applyPref(Effects.tubeSimulator.drive, v.drive)
                applyPref(Effects.tubeSimulator.mix, v.mix)
            }
        }

        fun setPsychoacousticBassEnabled(enabled: Boolean) {
            applyPref(Effects.psychoacousticBass.enable, enabled)
            if (enabled) {
                val v = uiState.value.psychoacousticBass
                applyPref(Effects.psychoacousticBass.cutoff, v.cutoff)
                applyPref(Effects.psychoacousticBass.intensity, v.intensity)
                applyPref(Effects.psychoacousticBass.harmonicOrder, v.harmonicOrder)
                applyPref(Effects.psychoacousticBass.originalLevel, v.originalLevel)
            }
        }

        fun setBassEnabled(enabled: Boolean) {
            applyPref(Effects.bass.enable, enabled)
            if (enabled) {
                val v = uiState.value.bass
                applyPref(Effects.bass.mode, v.mode)
                applyPref(Effects.bass.frequency, v.frequency)
                applyPref(Effects.bass.gain, v.gain)
                applyPref(Effects.bass.antiPop, v.antiPop)
            }
        }

        fun setBassMonoEnabled(enabled: Boolean) {
            applyPref(Effects.bassMono.enable, enabled)
            if (enabled) {
                val v = uiState.value.bassMono
                applyPref(Effects.bassMono.mode, v.mode)
                applyPref(Effects.bassMono.frequency, v.frequency)
                applyPref(Effects.bassMono.gain, v.gain)
                applyPref(Effects.bassMono.antiPop, v.antiPop)
            }
        }

        fun setClarityEnabled(enabled: Boolean) {
            applyPref(Effects.clarity.enable, enabled)
            if (enabled) {
                val v = uiState.value.clarity
                applyPref(Effects.clarity.mode, v.mode)
                applyPref(Effects.clarity.gain, v.gain)
            }
        }

        fun setCureEnabled(enabled: Boolean) {
            applyPref(Effects.cure.enable, enabled)
            if (enabled) {
                val v = uiState.value.cure
                applyPref(Effects.cure.crossfeedPreset, v.crossfeedPreset)
            }
        }

        fun setAnalogXEnabled(enabled: Boolean) {
            applyPref(Effects.analogX.enable, enabled)
            if (enabled) {
                val v = uiState.value.analogX
                applyPref(Effects.analogX.mode, v.mode)
            }
        }

        fun setSpeakerCorrectionEnabled(enabled: Boolean) {
            applyPref(Effects.speakerCorrection.enable, enabled)
        }

        private val quickControlTogglers: Map<String, (Boolean) -> Unit> =
            mapOf(
                Effects.playbackGainControl.effectKey to ::setPlaybackGainControlEnabled,
                Effects.lufs.effectKey to ::setLufsEnabled,
                Effects.fetCompressor.effectKey to ::setFetCompressorEnabled,
                Effects.multibandCompressor.effectKey to ::setMultibandCompressorEnabled,
                Effects.dynamicSystem.effectKey to ::setDynamicSystemEnabled,
                Effects.ddc.effectKey to ::setDdcEnabled,
                Effects.spectrumExtension.effectKey to ::setSpectrumExtensionEnabled,
                Effects.equalizer.effectKey to ::setEqEnabled,
                Effects.dynamicEq.effectKey to ::setDynamicEqEnabled,
                Effects.convolver.effectKey to ::setConvolverEnabled,
                Effects.tubeSimulator.effectKey to ::setTubeSimulatorEnabled,
                Effects.psychoacousticBass.effectKey to ::setPsychoacousticBassEnabled,
                Effects.bass.effectKey to ::setBassEnabled,
                Effects.bassMono.effectKey to ::setBassMonoEnabled,
                Effects.clarity.effectKey to ::setClarityEnabled,
                Effects.analogX.effectKey to ::setAnalogXEnabled,
                Effects.fieldSurround.effectKey to ::setFieldSurroundEnabled,
                Effects.diffSurround.effectKey to ::setDiffSurroundEnabled,
                Effects.stereoImager.effectKey to ::setStereoImagerEnabled,
                Effects.headphoneSurround.effectKey to ::setHeadphoneSurroundEnabled,
                Effects.reverb.effectKey to ::setReverbEnabled,
                Effects.cure.effectKey to ::setCureEnabled,
                Effects.speakerCorrection.effectKey to ::setSpeakerCorrectionEnabled,
            )

        fun setQuickControlEnabled(
            effectKey: String,
            enabled: Boolean,
        ) {
            quickControlTogglers[effectKey]?.invoke(enabled)
        }

        private suspend fun ensureDeviceEntry(device: AudioDevice) {
            val existing = repository.getDeviceSettings(device.id)
            if (existing == null) {
                val state = uiState.value
                repository.insertDeviceSettingsIfAbsent(
                    DeviceSettings(
                        deviceId = device.id,
                        deviceName = device.name,
                        isHeadphone = device.isHeadphone,
                        settingsJson = serializeEffectPrefs(state).toString(),
                    ),
                )
            } else {
                repository.updateDeviceLastConnected(device.id)
            }
        }

        private suspend fun saveCurrentDeviceSettings() {
            val state = uiState.value
            val deviceId = state.activeDeviceId.ifEmpty { return }
            val json = serializeEffectPrefs(state).toString()
            val existing = repository.getDeviceSettings(deviceId)
            repository.saveDeviceSettings(
                DeviceSettings(
                    deviceId = deviceId,
                    deviceName = existing?.deviceName ?: state.activeDeviceName,
                    isHeadphone = existing?.isHeadphone ?: false,
                    settingsJson = json,
                ),
            )
        }

        private suspend fun loadDeviceSettings(device: AudioDevice) {
            val saved = repository.getDeviceSettings(device.id) ?: return
            val json = JSONObject(saved.settingsJson)
            uiState.update { deserializeEffectPrefs(json, it) }
            saveEffectPrefs(repository, uiState.value)
            dispatchFullState()
        }

        fun saveSettingsOnBackground() {
            viewModelScope.launch { saveCurrentDeviceSettings() }
        }

        private fun triggerLaunchUpdateCheckIfEnabled() {
            if (launchUpdateChecked) return
            launchUpdateChecked = true
            if (autoCheckUpdates.value) {
                checkForUpdate(silent = true)
                checkForDriverRelease(silent = true)
            }
        }

        fun checkForUpdate(silent: Boolean = false) {
            if (silent &&
                (
                    updateCheckJob?.isActive == true ||
                        updateDownloadJob?.isActive == true ||
                        updateState.value.release != null
                )
            ) {
                return
            }
            val token = ++updateCheckGeneration
            updateCheckJob?.cancel()
            val current = currentVersionName()
            if (!silent) {
                updateState.value = UpdateState(checking = true)
            }
            updateCheckJob =
                viewModelScope.launch {
                    try {
                        val result = updateChecker.check(current, includeRcUpdates.value)
                        if (token != updateCheckGeneration) return@launch
                        if (silent && !autoCheckUpdates.value) return@launch
                        when (result) {
                            is UpdateResult.Available -> {
                                updateState.value = UpdateState(release = result.release)
                            }

                            is UpdateResult.UpToDate -> {
                                if (!silent) {
                                    updateState.value = UpdateState(release = result.release, upToDate = true)
                                }
                            }

                            is UpdateResult.Error -> {
                                if (!silent) {
                                    updateState.value = UpdateState(error = result.message)
                                }
                            }
                        }
                    } finally {
                        if (token == updateCheckGeneration) {
                            updateCheckJob = null
                        }
                    }
                }
        }

        fun downloadAndInstall(
            release: ReleaseInfo,
            onNoAsset: () -> Unit,
        ) {
            if (release.apkUrl == null) {
                onNoAsset()
                return
            }
            if (updateDownloadJob?.isActive == true) return
            updateState.update { it.copy(downloading = true, downloadProgress = 0) }
            updateDownloadJob =
                viewModelScope.launch {
                    try {
                        val apk =
                            updateChecker.download(release) { progress ->
                                updateState.update { it.copy(downloadProgress = progress) }
                            }
                        if (apk != null) {
                            updateState.update { it.copy(downloading = false) }
                            updateChecker.install(apk)
                        } else {
                            updateState.update {
                                it.copy(downloading = false, error = "download failed")
                            }
                        }
                    } finally {
                        updateDownloadJob = null
                    }
                }
        }

        fun cancelDownload() {
            updateDownloadJob?.cancel()
            updateDownloadJob = null
            updateState.update { it.copy(downloading = false, downloadProgress = 0) }
        }

        fun dismissUpdate() {
            updateCheckJob?.cancel()
            updateCheckJob = null
            updateDownloadJob?.cancel()
            updateDownloadJob = null
            updateState.value = UpdateState()
        }

        fun checkForDriverRelease(
            silent: Boolean = false,
            openDialogOnResult: Boolean = false,
        ) {
            if (silent &&
                (
                    driverCheckJob?.isActive == true ||
                        driverDownloadJob?.isActive == true ||
                        driverDownloadState.value.release != null
                )
            ) {
                return
            }
            if (openDialogOnResult && updateState.value.release != null) {
                dismissUpdate()
            }
            val token = ++driverCheckGeneration
            driverCheckJob?.cancel()
            if (!silent || openDialogOnResult) {
                driverDownloadState.update {
                    it.copy(
                        dialogOpen = it.dialogOpen || openDialogOnResult,
                        fetching = true,
                        error = null,
                        downloadedAsset = null,
                        downloadedFileName = null,
                    )
                }
            }
            driverCheckJob =
                viewModelScope.launch {
                    try {
                        val result = driverDownloader.fetchLatestRelease(includeRcUpdates.value)
                        if (token != driverCheckGeneration) return@launch
                        if (silent && !openDialogOnResult && !autoCheckUpdates.value) return@launch
                        when (result) {
                            is DriverReleaseResult.Success -> {
                                applyDriverRelease(result.release)
                            }

                            is DriverReleaseResult.Error -> {
                                driverDownloadState.update {
                                    it.copy(
                                        fetching = false,
                                        error = if (silent && !openDialogOnResult) null else result.message,
                                    )
                                }
                            }
                        }
                    } finally {
                        if (token == driverCheckGeneration) {
                            driverCheckJob = null
                        }
                    }
                }
        }

        fun openDriverDownloadDialog() {
            if (updateState.value.release != null) {
                dismissUpdate()
            }
            val current = driverDownloadState.value
            val hasLoadedRelease = current.release != null && current.error == null
            driverDownloadState.update {
                it.copy(
                    dialogOpen = true,
                    error = if (hasLoadedRelease) null else it.error,
                    downloadedAsset = if (!it.dialogOpen && !it.downloading) null else it.downloadedAsset,
                    downloadedFileName = if (!it.dialogOpen && !it.downloading) null else it.downloadedFileName,
                )
            }
            if (!hasLoadedRelease && !current.fetching && !current.downloading) {
                checkForDriverRelease(silent = false, openDialogOnResult = true)
            } else if (hasLoadedRelease) {
                probeDriverHal(rootAvailable.value)
            }
        }

        fun selectDriverAsset(downloadUrl: String) {
            driverDownloadState.update { it.copy(selectedAssetUrl = downloadUrl) }
        }

        fun startDriverDownload() {
            val current = driverDownloadState.value
            val asset = current.selectedAsset ?: return
            if (driverDownloadJob?.isActive == true) return
            driverDownloadState.update {
                it.copy(
                    downloading = true,
                    downloadProgress = null,
                    downloadedAsset = null,
                    downloadedFileName = null,
                    error = null,
                )
            }
            driverDownloadJob =
                viewModelScope.launch {
                    try {
                        val file =
                            driverDownloader.download(asset) { progress ->
                                driverDownloadState.update { it.copy(downloadProgress = progress) }
                            }
                        if (file != null) {
                            driverDownloadState.update {
                                it.copy(
                                    downloading = false,
                                    downloadProgress = 100,
                                    downloadedAsset = asset,
                                    downloadedFileName = file.name,
                                )
                            }
                        } else {
                            driverDownloadState.update {
                                it.copy(
                                    downloading = false,
                                    downloadProgress = null,
                                    error = "Download or checksum verification failed",
                                )
                            }
                        }
                    } catch (e: CancellationException) {
                        driverDownloadState.update {
                            it.copy(downloading = false, downloadProgress = null)
                        }
                        throw e
                    } finally {
                        driverDownloadJob = null
                    }
                }
        }

        fun saveDownloadedDriverToUri(
            fileName: String,
            targetUri: Uri,
            onResult: (Boolean) -> Unit,
        ) {
            viewModelScope.launch {
                onResult(driverDownloader.copyCachedToUri(fileName, targetUri))
            }
        }

        fun openDownloadedDriverWithManager(
            fileName: String,
            chooserTitle: String,
        ): Boolean = driverDownloader.openWithManager(fileName, chooserTitle)

        fun cancelDriverDownload() {
            driverDownloadJob?.cancel()
            driverDownloadJob = null
            driverDownloadState.update {
                it.copy(downloading = false, downloadProgress = null)
            }
        }

        fun dismissDriverDownloadDialog() {
            driverCheckJob?.cancel()
            driverCheckJob = null
            driverDownloadJob?.cancel()
            driverDownloadJob = null
            driverDownloadState.update {
                it.copy(
                    dialogOpen = false,
                    fetching = false,
                    downloading = false,
                    downloadProgress = null,
                    downloadedAsset = null,
                    downloadedFileName = null,
                    error = null,
                )
            }
        }

        private fun applyDriverRelease(release: DriverReleaseInfo) {
            driverDownloadState.update { current ->
                val useAidl = current.aidlRecommended || aidlModeEnabled.value
                val recommendedUrl = release.preferredAsset(useAidl)?.downloadUrl
                val preservedSelection =
                    current.selectedAssetUrl
                        ?.takeIf { url -> release.assets.any { it.downloadUrl == url } }
                current.copy(
                    fetching = false,
                    release = release,
                    aidlRecommended = useAidl,
                    recommendedAssetUrl = recommendedUrl,
                    selectedAssetUrl = preservedSelection ?: recommendedUrl,
                    error = null,
                )
            }
        }

        fun renameDevice(
            deviceId: String,
            name: String,
        ) {
            viewModelScope.launch {
                repository.renameDevice(deviceId, name)
                if (deviceId == uiState.value.activeDeviceId) {
                    uiState.update { it.copy(activeDeviceName = name) }
                }
            }
        }

        fun deleteDeviceSettings(deviceId: String) {
            viewModelScope.launch { repository.deleteDeviceSettings(deviceId) }
        }

        fun saveDevicePreset(deviceId: String) {
            viewModelScope.launch {
                val existing = repository.getDeviceSettings(deviceId) ?: return@launch
                val json = serializeEffectPrefs(uiState.value).toString()
                repository.saveDeviceSettings(existing.copy(settingsJson = json))
            }
        }

        fun loadDevicePreset(deviceId: String) {
            viewModelScope.launch {
                val saved = repository.getDeviceSettings(deviceId) ?: return@launch
                val json = JSONObject(saved.settingsJson)
                uiState.update { deserializeEffectPrefs(json, it) }
                saveEffectPrefs(repository, uiState.value)
                lastLoadedName.value = saved.deviceName
                lastLoadedPresetId.value = null
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, "")
                dispatchFullState()
            }
        }

        fun copyDeviceProfile(
            sourceDeviceId: String,
            targetDeviceId: String,
            onResult: (Boolean) -> Unit,
        ) {
            if (sourceDeviceId == targetDeviceId) {
                onResult(false)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val source = repository.getDeviceSettings(sourceDeviceId)
                val target = repository.getDeviceSettings(targetDeviceId)
                if (source == null || target == null) {
                    launch(Dispatchers.Main) { onResult(false) }
                    return@launch
                }
                repository.saveDeviceSettings(target.copy(settingsJson = source.settingsJson))
                if (targetDeviceId == uiState.value.activeDeviceId) {
                    val json = JSONObject(source.settingsJson)
                    uiState.update { deserializeEffectPrefs(json, it) }
                    saveEffectPrefs(repository, uiState.value)
                    launch(Dispatchers.Main) {
                        dispatchFullState()
                        onResult(true)
                    }
                } else {
                    launch(Dispatchers.Main) { onResult(true) }
                }
            }
        }

        fun loadLocalAudioAssets(onLoaded: (kernels: List<LocalAudioAsset>, vdcs: List<LocalAudioAsset>) -> Unit) {
            viewModelScope.launch(Dispatchers.IO) {
                val kernelRefs = mutableMapOf<String, Int>()
                val ddcRefs = mutableMapOf<String, Int>()

                fun tallyJson(jsonStr: String) {
                    val obj = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return
                    val conv = obj.optJSONObject("convolver")?.optString("kernelFile", "").orEmpty()
                    if (conv.isNotBlank()) {
                        val key = conv.lowercase()
                        kernelRefs[key] = (kernelRefs[key] ?: 0) + 1
                    }
                    val ddc = obj.optJSONObject("ddc")?.optString("device", "").orEmpty()
                    if (ddc.isNotBlank()) {
                        val key = ddc.lowercase()
                        ddcRefs[key] = (ddcRefs[key] ?: 0) + 1
                    }
                }

                repository.getAllPresets().first().forEach { tallyJson(it.settingsJson) }
                repository.getAllDeviceSettings().first().forEach { tallyJson(it.settingsJson) }

                val kernels =
                    getFilesDir("Kernel")
                        .listFiles { f -> f.isFile }
                        ?.sortedBy { it.name.lowercase() }
                        ?.map { file ->
                            val decoded =
                                runCatching {
                                    WavDecoder.decode(file.readBytes())
                                }.getOrNull()
                            LocalAudioAsset(
                                fileName = file.name,
                                isKernel = true,
                                sizeBytes = file.length(),
                                sampleRate = decoded?.sampleRate,
                                channels = decoded?.channels,
                                referenceCount = kernelRefs[file.name.lowercase()] ?: 0,
                            )
                        }.orEmpty()

                val vdcs =
                    getFilesDir("DDC")
                        .listFiles { f -> f.isFile }
                        ?.sortedBy { it.name.lowercase() }
                        ?.map { file ->
                            LocalAudioAsset(
                                fileName = file.name,
                                isKernel = false,
                                sizeBytes = file.length(),
                                referenceCount = ddcRefs[file.name.lowercase()] ?: 0,
                            )
                        }.orEmpty()

                launch(Dispatchers.Main) { onLoaded(kernels, vdcs) }
            }
        }

        fun deleteLocalAudioAssets(
            isKernel: Boolean,
            fileNames: Set<String>,
            onDone: (Int) -> Unit,
        ) {
            if (fileNames.isEmpty()) {
                onDone(0)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val dir = getFilesDir(if (isKernel) "Kernel" else "DDC")
                val deletedNames = mutableListOf<String>()
                for (name in fileNames) {
                    if (name.contains('/') || name.contains('\\') || name.contains("..")) continue
                    val target = File(dir, name)
                    if (target.exists() && target.isFile && target.delete()) {
                        deletedNames += name
                    }
                }
                if (deletedNames.isNotEmpty()) {
                    if (isKernel) {
                        deletedNames.forEach { viperService?.invalidateKernelCache(it) }
                    }
                    refreshFileLists()
                }
                launch(Dispatchers.Main) { onDone(deletedNames.size) }
            }
        }

        fun loadMissingAudioFiles(onLoaded: (List<MissingAudioFile>) -> Unit) {
            viewModelScope.launch(Dispatchers.IO) {
                val missing =
                    findMissingAudioFiles(
                        presets = repository.getAllPresets().first(),
                        deviceProfiles = repository.getAllDeviceSettings().first(),
                        installedDdcFiles = localDdcFileNames(),
                        installedKernelFiles = localFileNames("Kernel"),
                    )
                launch(Dispatchers.Main) { onLoaded(missing) }
            }
        }

        fun relinkMissingAsset(
            kind: PresetAssetKind,
            missingKey: String,
            selectedOwners: Set<MissingAssetOwner>,
            replacementFileName: String?,
            sourceUri: Uri?,
            onDone: (Int) -> Unit,
        ) {
            if (selectedOwners.isEmpty() || (replacementFileName.isNullOrBlank() && sourceUri == null)) {
                onDone(0)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val destDir = getFilesDir(if (kind == PresetAssetKind.DDC) "DDC" else "Kernel")
                val imported =
                    if (sourceUri != null) {
                        val allowedExtensions =
                            if (kind == PresetAssetKind.DDC) setOf("vdc") else setOf("wav", "irs")
                        if (filterByExtension(listOf(sourceUri), allowedExtensions).isEmpty()) {
                            launch(Dispatchers.Main) { onDone(0) }
                            return@launch
                        }
                        val fallbackName = if (kind == PresetAssetKind.DDC) "relink.vdc" else "relink.irs"
                        copyUriToFile(sourceUri, destDir, fallbackName)
                            ?: run {
                                launch(Dispatchers.Main) { onDone(0) }
                                return@launch
                            }
                    } else {
                        val fileName = replacementFileName?.trim().orEmpty()
                        val candidate = File(destDir, fileName)
                        if (fileName.isEmpty() || !candidate.isFile) {
                            launch(Dispatchers.Main) { onDone(0) }
                            return@launch
                        }
                        null
                    }
                val replacementName = imported?.name ?: replacementFileName!!.trim()
                if (kind == PresetAssetKind.KERNEL && imported != null) {
                    viperService?.invalidateKernelCache(imported.name)
                }
                val plan =
                    planMissingAssetRepair(
                        presets = repository.getAllPresets().first(),
                        deviceProfiles = repository.getAllDeviceSettings().first(),
                        kind = kind,
                        missingKey = missingKey,
                        selectedOwners = selectedOwners,
                        replacementFileName = replacementName,
                    )
                val replacementReference = replacementAssetReference(kind, replacementName)
                plan.updatedPresets.forEach { preset ->
                    repository.updatePreset(preset)
                    writePresetMirrorFile(preset)
                }
                var activeDeviceProfileUpdated = false
                plan.updatedDeviceProfiles.forEach { profile ->
                    repository.saveDeviceSettings(profile)
                    if (profile.deviceId == uiState.value.activeDeviceId) {
                        activeDeviceProfileUpdated = true
                    }
                }
                val activeUpdated =
                    activeDeviceProfileUpdated &&
                        updateActiveDeviceAssetReference(kind, missingKey, replacementReference)
                if (imported != null) {
                    refreshFileLists()
                }
                if (activeUpdated) {
                    saveEffectPrefs(repository, uiState.value)
                    when (kind) {
                        PresetAssetKind.DDC -> applyDdcDevice(replacementReference)
                        PresetAssetKind.KERNEL -> applyConvolverKernel(replacementReference)
                    }
                } else if (imported != null) {
                    when (kind) {
                        PresetAssetKind.DDC -> onDdcFilesReplaced(listOf(imported.name))
                        PresetAssetKind.KERNEL -> onKernelFilesReplaced(listOf(imported.name))
                    }
                }
                launch(Dispatchers.Main) { onDone(plan.changedCount) }
            }
        }

        private fun localFileNames(dirName: String): List<String> =
            getFilesDir(dirName)
                .listFiles { file -> file.isFile }
                ?.map { it.name }
                .orEmpty()

        private fun localDdcFileNames(): List<String> =
            getFilesDir("DDC")
                .listFiles { file -> file.isFile && file.extension.equals("vdc", ignoreCase = true) }
                ?.map { it.name }
                .orEmpty()

        private fun updateActiveDeviceAssetReference(
            kind: PresetAssetKind,
            missingKey: String,
            replacementReference: String,
        ): Boolean =
            when (kind) {
                PresetAssetKind.DDC -> {
                    val current =
                        uiState.value.ddc.device
                            .trim()
                    if (normalizeMissingAssetKey(kind, current) != missingKey) {
                        false
                    } else {
                        uiState.update { it.copy(ddc = it.ddc.copy(device = replacementReference)) }
                        true
                    }
                }

                PresetAssetKind.KERNEL -> {
                    val current =
                        uiState.value.convolver.kernelFile
                            .trim()
                    if (normalizeMissingAssetKey(kind, current) != missingKey) {
                        false
                    } else {
                        uiState.update { it.copy(convolver = it.convolver.copy(kernelFile = replacementReference)) }
                        true
                    }
                }
            }

        private fun onKernelFilesReplaced(fileNames: Collection<String>) {
            if (fileNames.isEmpty()) return
            val names = fileNames.toSet()
            names.forEach { viperService?.invalidateKernelCache(it) }
            val active = activeKernelToReload(uiState.value.convolver.kernelFile, names) ?: return
            if (uiState.value.convolver.enable) {
                applyConvolverKernel(active)
            }
        }

        private fun onDdcFilesReplaced(fileNames: Collection<String>) {
            if (fileNames.isEmpty()) return
            val active =
                uiState.value.ddc.device
                    .trim()
            if (active.isEmpty()) return
            val activeKey = normalizeMissingAssetKey(PresetAssetKind.DDC, active)
            if (fileNames.none { normalizeMissingAssetKey(PresetAssetKind.DDC, it) == activeKey }) return
            if (uiState.value.ddc.enable) {
                applyDdcDevice(active)
            }
        }

        private fun writePresetMirrorFile(preset: Preset) {
            try {
                val file = File(getFilesDir("Preset"), "${sanitizePresetFileName(preset.name)}.json")
                val json = formatPresetExportJson(preset)
                FileOutputStream(file).use { fos ->
                    fos.write(json.toByteArray(Charsets.UTF_8))
                    fos.fd.sync()
                }
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "writePresetMirrorFile failed for ${preset.name}", e)
            }
        }

        fun saveDeviceAsPreset(
            deviceId: String,
            presetName: String,
            onResult: (Boolean) -> Unit,
        ) {
            val trimmed = presetName.trim()
            if (trimmed.isEmpty()) {
                onResult(false)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val source = repository.getDeviceSettings(deviceId)
                if (source == null) {
                    launch(Dispatchers.Main) { onResult(false) }
                    return@launch
                }
                val now = System.currentTimeMillis()
                val newPreset =
                    Preset(
                        name = trimmed,
                        settingsJson = source.settingsJson,
                        createdAt = now,
                        updatedAt = now,
                    )
                repository.savePreset(newPreset)
                try {
                    val file = File(getFilesDir("Preset"), "${sanitizePresetFileName(trimmed)}.json")
                    FileOutputStream(file).use { fos ->
                        fos.write(formatPresetExportJson(newPreset).toByteArray(Charsets.UTF_8))
                        fos.fd.sync()
                    }
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "saveDeviceAsPreset: file write failed for $trimmed", e)
                }
                launch(Dispatchers.Main) { onResult(true) }
            }
        }

        private fun getFilesDir(subDir: String): File {
            val dir = File(getApplication<Application>().getExternalFilesDir(null), subDir)
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

        private val lastBulkProgressNotifyMs = ConcurrentHashMap<Int, Long>()

        private fun updateBulkProgress(
            notificationId: Int,
            title: String,
            current: Int,
            total: Int,
        ) {
            val now = System.currentTimeMillis()
            val last = lastBulkProgressNotifyMs[notificationId] ?: 0L
            if (current < total && now - last < PROGRESS_NOTIFY_MIN_GAP_MS) return
            lastBulkProgressNotifyMs[notificationId] = now
            val app = getApplication<Application>()
            val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification =
                NotificationCompat
                    .Builder(app, BULK_OP_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setContentTitle(title)
                    .setContentText("$current / $total")
                    .setProgress(total, current, false)
                    .setOngoing(true)
                    .setSilent(true)
                    .build()
            nm.notify(notificationId, notification)
        }

        private suspend fun completeBulkProgress(
            notificationId: Int,
            title: String,
            content: String,
        ) {
            delay(PROGRESS_DRAIN_DELAY_MS.milliseconds)
            lastBulkProgressNotifyMs.remove(notificationId)
            val app = getApplication<Application>()
            val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification =
                NotificationCompat
                    .Builder(app, BULK_OP_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(title)
                    .setContentText(content)
                    .setProgress(0, 0, false)
                    .setOngoing(false)
                    .setSilent(true)
                    .setAutoCancel(true)
                    .build()
            nm.notify(notificationId, notification)
        }

        private fun queryDisplayName(uri: Uri): String? =
            getApplication<Application>()
                .contentResolver
                .query(uri, null, null, null, null)
                ?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
                }

        // SAF pickers filter by MIME type, not extension; enforce allowed extensions here.
        private fun filterByExtension(
            uris: List<Uri>,
            allowedExtensions: Set<String>,
        ): List<Uri> =
            uris.filter { uri ->
                val name = queryDisplayName(uri) ?: return@filter false
                allowedExtensions.any { name.endsWith(".$it", ignoreCase = true) }
            }

        private fun copyUriToFile(
            uri: Uri,
            destDir: File,
            fallbackName: String,
        ): File? {
            val context = getApplication<Application>()
            val fileName = queryDisplayName(uri) ?: fallbackName
            val destFile = File(destDir, fileName)
            return try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                        output.fd.sync()
                    }
                }
                destFile
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to copy file", e)
                null
            }
        }

        fun importPresetFiles(
            uris: List<Uri>,
            notificationTitle: String,
            successStr: String,
            onSingleReviewReady: () -> Unit = {},
            onResult: (Boolean) -> Unit = {},
        ) {
            if (uris.isEmpty()) return
            if (uris.size == 1) {
                stageSinglePresetImport(uris.first(), onSingleReviewReady)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val total = uris.size
                val showProgress = total > 10
                val destDir = getFilesDir("Preset")
                val baseState = uiState.value
                val vdcFiles = vdcFileList.value
                val kernelFiles = kernelFileList.value
                val rawFiles =
                    uris.mapIndexed { index, uri ->
                        val fileName = queryDisplayName(uri) ?: "import_$index.json"
                        val allowed =
                            fileName.endsWith(".json", ignoreCase = true) ||
                                fileName.endsWith(".xml", ignoreCase = true)
                        val text = if (allowed) readUriText(uri) else null
                        RawPresetImportFile(
                            fileName = fileName,
                            extensionAllowed = allowed,
                            rawText = text,
                        )
                    }
                val summary =
                    importPresetBatch(
                        files = rawFiles,
                        installedVdcFiles = vdcFiles,
                        installedKernelFiles = kernelFiles,
                        baseState = baseState,
                        savePreset = repository::savePreset,
                        saveCandidate = { candidate, _ ->
                            val safeName = presetImportCopyFileName(candidate)
                            runCatching {
                                File(destDir, safeName).writeText(candidate.settingsJson)
                            }.onFailure { FileLogger.e("ViewModel", "Failed to write preset copy", it) }
                        },
                        onProgress = { completed, count ->
                            if (showProgress) {
                                updateBulkProgress(NOTIFY_ID_PRESET_IMPORT, notificationTitle, completed, count)
                            }
                        },
                    )
                if (showProgress) {
                    completeBulkProgress(
                        NOTIFY_ID_PRESET_IMPORT,
                        notificationTitle,
                        "$successStr: ${summary.savedCount} / ${summary.totalCount}",
                    )
                }
                presetBatchImportSummary.value = summary
                launch(Dispatchers.Main) { onResult(summary.savedCount > 0) }
            }
        }

        private fun stageSinglePresetImport(
            uri: Uri,
            onReviewReady: () -> Unit,
        ) {
            pendingPresetPack = null
            presetPackImportState.value = PresetPackImportState()
            presetImportReviewState.value = PresetImportReviewState(loading = true)
            viewModelScope.launch(Dispatchers.IO) {
                val fileName = queryDisplayName(uri) ?: "import.json"
                if (isPresetPackFileName(fileName)) {
                    presetImportReviewState.value = PresetImportReviewState()
                    presetPackImportState.value = PresetPackImportState(loading = true)
                    val parsedResult = readPresetPackUri(uri)
                    val parsed =
                        parsedResult.getOrNull()
                            ?: run {
                                val reason =
                                    (parsedResult.exceptionOrNull() as? PresetPackException)?.reason
                                        ?: PresetPackFailureReason.INVALID_ARCHIVE
                                presetPackImportState.value =
                                    PresetPackImportState(
                                        failure = PresetPackImportFailure(fileName, reason),
                                    )
                                null
                            }
                    if (parsed != null) {
                        val conflicts =
                            findPresetPackConflicts(
                                payload = parsed.payload,
                                existingPresetNames = repository.getPresetMetaMap().keys,
                                existingDdcFiles = readExistingPackAssets("DDC", parsed.payload.ddcFiles.keys),
                                existingKernelFiles = readExistingPackAssets("Kernel", parsed.payload.kernelFiles.keys),
                            )
                        pendingPresetPack = parsed
                        presetPackImportState.value =
                            PresetPackImportState(
                                preview =
                                    PresetPackImportPreview(
                                        fileName = fileName,
                                        presetNames = parsed.payload.presets.map { it.name.trim() },
                                        ddcFileNames =
                                            parsed.payload.ddcFiles.keys
                                                .sorted(),
                                        kernelFileNames =
                                            parsed.payload.kernelFiles.keys
                                                .sorted(),
                                        conflictSummary = conflicts,
                                    ),
                            )
                    }
                    launch(Dispatchers.Main) { onReviewReady() }
                    return@launch
                }
                val reviewState =
                    when {
                        !fileName.endsWith(".json", ignoreCase = true) &&
                            !fileName.endsWith(".xml", ignoreCase = true) -> {
                            PresetImportReviewState(
                                failure = PresetImportFailure(fileName, PresetImportFailureReason.UNSUPPORTED_EXTENSION),
                            )
                        }

                        else -> {
                            val rawText = readUriText(uri)
                            if (rawText == null) {
                                PresetImportReviewState(
                                    failure = PresetImportFailure(fileName, PresetImportFailureReason.READ_FAILED),
                                )
                            } else {
                                when (
                                    val parsed =
                                        parsePresetImportContent(
                                            rawText = rawText,
                                            sourceFileName = fileName,
                                            installedVdcFiles = vdcFileList.value,
                                            installedKernelFiles = kernelFileList.value,
                                            baseState = uiState.value,
                                        )
                                ) {
                                    is PresetImportParseResult.Success -> {
                                        PresetImportReviewState(candidate = parsed.candidate)
                                    }

                                    is PresetImportParseResult.NeedsNamespaceChoice -> {
                                        PresetImportReviewState(
                                            namespaceOptions =
                                                PresetImportNamespaceOptions(
                                                    headphone = parsed.headphone,
                                                    speaker = parsed.speaker,
                                                ),
                                        )
                                    }

                                    is PresetImportParseResult.Failure -> {
                                        PresetImportReviewState(failure = parsed.failure)
                                    }
                                }
                            }
                        }
                    }
                presetImportReviewState.value = reviewState
                launch(Dispatchers.Main) { onReviewReady() }
            }
        }

        private fun readPresetPackUri(uri: Uri): Result<ParsedPresetPack> =
            try {
                val input = getApplication<Application>().contentResolver.openInputStream(uri)
                if (input == null) {
                    Result.failure(PresetPackException(PresetPackFailureReason.INVALID_ARCHIVE))
                } else {
                    input.use { stream -> readPresetPack(stream) }
                }
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to read preset pack URI $uri", e)
                Result.failure(PresetPackException(PresetPackFailureReason.INVALID_ARCHIVE, e))
            }

        private fun readExistingPackAssets(
            dirName: String,
            assetNames: Collection<String>,
        ): Map<String, ByteArray> {
            val dir = getFilesDir(dirName)
            val result = LinkedHashMap<String, ByteArray>()
            assetNames.forEach { name ->
                val file = File(dir, name)
                if (file.isFile) {
                    try {
                        result[name] = file.readBytes()
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "Failed to read existing pack asset ${file.name}", e)
                    }
                }
            }
            return result
        }

        fun applyPresetPackImport(
            presetPolicy: PresetPackConflictPolicy,
            assetPolicy: PresetPackConflictPolicy,
            onResult: (Boolean) -> Unit,
        ) {
            if (presetPackImportState.value.saving) return
            val parsed = pendingPresetPack
            if (parsed == null) {
                onResult(false)
                return
            }
            presetPackImportState.update { it.copy(saving = true) }
            viewModelScope.launch(Dispatchers.IO) {
                val saved =
                    try {
                        val payload = parsed.payload
                        val existingPresets =
                            repository.getPresetMetaMap().mapValues { (_, meta) ->
                                PresetPackExistingPreset(id = meta.id, isFavorite = meta.isFavorite)
                            }
                        val plan =
                            planPresetPackImport(
                                payload = payload,
                                existingPresets = existingPresets,
                                existingDdcFiles = readExistingPackAssets("DDC", payload.ddcFiles.keys),
                                existingKernelFiles = readExistingPackAssets("Kernel", payload.kernelFiles.keys),
                                presetPolicy = presetPolicy,
                                assetPolicy = assetPolicy,
                            )
                        val ddcDir = getFilesDir("DDC")
                        val kernelDir = getFilesDir("Kernel")
                        plan.ddcFilesToWrite.forEach { (name, bytes) ->
                            writePackAssetFile(ddcDir, name, bytes)
                        }
                        plan.kernelFilesToWrite.forEach { (name, bytes) ->
                            writePackAssetFile(kernelDir, name, bytes)
                        }
                        repository.upsertPresetBatch(plan.toInsert, plan.toUpdate)
                        plan.toInsert.forEach { writePresetMirrorFile(it) }
                        plan.toUpdate.forEach { writePresetMirrorFile(it) }
                        if (plan.ddcFilesToWrite.isNotEmpty() || plan.kernelFilesToWrite.isNotEmpty()) {
                            refreshFileLists()
                        }
                        if (plan.ddcFilesToWrite.isNotEmpty()) {
                            onDdcFilesReplaced(plan.ddcFilesToWrite.keys)
                        }
                        if (plan.kernelFilesToWrite.isNotEmpty()) {
                            onKernelFilesReplaced(plan.kernelFilesToWrite.keys)
                        }
                        true
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "applyPresetPackImport failed", e)
                        false
                    }
                if (saved) {
                    pendingPresetPack = null
                }
                presetPackImportState.update { it.copy(saving = false) }
                launch(Dispatchers.Main) { onResult(saved) }
            }
        }

        private fun writePackAssetFile(
            dir: File,
            name: String,
            bytes: ByteArray,
        ) {
            val target = File(dir, name)
            val temp = File(dir, ".$name.tmp")
            try {
                FileOutputStream(temp).use { fos ->
                    fos.write(bytes)
                    fos.fd.sync()
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            } catch (e: Exception) {
                temp.delete()
                throw e
            }
        }

        fun dismissPresetPackImport() {
            pendingPresetPack = null
            presetPackImportState.value = PresetPackImportState()
        }

        fun setAbPreviewSlot(
            slot: AbPreviewSlot,
            target: EffectState,
            selectedKeys: Set<String>,
            blockedKeys: Set<String>,
            label: String,
        ) {
            val transition =
                selectAbPreviewSlot(
                    current = abPreviewState.value,
                    liveBase = uiState.value,
                    target = target,
                    selectedKeys = selectedKeys,
                    blockedKeys = blockedKeys,
                    slot = slot,
                    label = label,
                )
            abPreviewState.value = transition.state
            transition.dispatchState?.let { viperService?.dispatchFullState(it) }
        }

        fun updateAbPreviewSelection(
            target: EffectState,
            selectedKeys: Set<String>,
            blockedKeys: Set<String>,
        ) {
            val transition =
                reduceUpdateAbPreviewSelection(
                    current = abPreviewState.value,
                    liveBase = uiState.value,
                    target = target,
                    selectedKeys = selectedKeys,
                    blockedKeys = blockedKeys,
                )
            abPreviewState.value = transition.state
            transition.dispatchState?.let { viperService?.dispatchFullState(it) }
        }

        fun cancelAbPreview(reason: AbPreviewEndReason = AbPreviewEndReason.CANCELLED) {
            val transition = reduceCancelAbPreview(abPreviewState.value, uiState.value, reason)
            abPreviewState.value = transition.state
            transition.dispatchState?.let { viperService?.dispatchFullState(it) }
        }

        fun consumeAbPreviewEndedReason() {
            if (abPreviewState.value.endedReason != AbPreviewEndReason.NONE) {
                abPreviewState.update { it.copy(endedReason = AbPreviewEndReason.NONE) }
            }
        }

        fun applyEqPreview(
            target: EffectState,
            onComplete: (Boolean) -> Unit = {},
        ) {
            applySelectivePreset(
                target = target,
                selectedKeys = setOf(Effects.equalizer.effectKey),
                onComplete = onComplete,
            )
        }

        fun applySelectivePreset(
            target: EffectState,
            selectedKeys: Set<String>,
            blockedKeys: Set<String> = emptySet(),
            onComplete: (Boolean) -> Unit = {},
        ) {
            val merged =
                resolveAcceptedAbState(
                    current = abPreviewState.value,
                    liveBase = uiState.value,
                    target = target,
                    selectedKeys = selectedKeys,
                    blockedKeys = blockedKeys,
                )
            if (merged == null) {
                if (abPreviewState.value.active &&
                    abPreviewState.value.deviceId.isNotEmpty() &&
                    abPreviewState.value.deviceId != uiState.value.activeDeviceId
                ) {
                    abPreviewState.value = endAbPreviewOnDeviceChange(abPreviewState.value, uiState.value.activeDeviceId)
                }
                onComplete(false)
                return
            }
            abPreviewState.value = AbPreviewState(endedReason = AbPreviewEndReason.ACCEPTED)
            viewModelScope.launch {
                uiState.value = merged
                saveEffectPrefs(repository, merged)
                saveCurrentDeviceSettings()
                dispatchFullState()
                onComplete(true)
            }
        }

        fun saveReviewedImport(
            candidate: PresetImportCandidate,
            applyAfterSave: Boolean,
            selectedKeys: Set<String>? = null,
            blockedKeys: Set<String> = emptySet(),
            onComplete: (Boolean) -> Unit,
        ) {
            if (presetImportReviewState.value.saving) return
            val effectiveKeys =
                (selectedKeys ?: EFFECT_GROUPS.mapTo(HashSet()) { it.effectKey }) - blockedKeys
            if (applyAfterSave && effectiveKeys.isEmpty()) {
                onComplete(false)
                return
            }
            presetImportReviewState.update { it.copy(saving = true) }
            viewModelScope.launch(Dispatchers.IO) {
                val saved =
                    try {
                        saveReviewedPresetImport(
                            candidate = candidate,
                            applyAfterSave = applyAfterSave,
                            savePreset = repository::savePreset,
                            onApply = { savedId, reviewed ->
                                launch(Dispatchers.Main) {
                                    val applied =
                                        resolveAcceptedAbState(
                                            current = abPreviewState.value,
                                            liveBase = uiState.value,
                                            target = reviewed.parsedState,
                                            selectedKeys = effectiveKeys,
                                            blockedKeys = blockedKeys,
                                        )
                                    if (applied == null) {
                                        if (abPreviewState.value.active) {
                                            abPreviewState.value =
                                                endAbPreviewOnDeviceChange(
                                                    abPreviewState.value,
                                                    uiState.value.activeDeviceId,
                                                )
                                        }
                                        return@launch
                                    }
                                    abPreviewState.value = AbPreviewState(endedReason = AbPreviewEndReason.ACCEPTED)
                                    uiState.value = applied
                                    saveEffectPrefs(repository, applied)
                                    saveCurrentDeviceSettings()
                                    if (selectedKeys == null) {
                                        lastLoadedName.value = reviewed.displayName
                                        lastLoadedPresetId.value = savedId
                                        repository.setStringPreference(
                                            ViperRepository.PREF_LAST_PRESET_NAME,
                                            reviewed.displayName,
                                        )
                                        repository.setStringPreference(
                                            ViperRepository.PREF_LAST_PRESET_ID,
                                            savedId.toString(),
                                        )
                                    }
                                    dispatchFullState()
                                }.join()
                            },
                        )
                        val safeName = presetImportCopyFileName(candidate)
                        runCatching {
                            File(getFilesDir("Preset"), safeName).writeText(candidate.settingsJson)
                        }.onFailure { FileLogger.e("ViewModel", "Failed to write reviewed preset copy", it) }
                        true
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "Failed to save reviewed preset import", e)
                        false
                    }
                presetImportReviewState.value = PresetImportReviewState()
                launch(Dispatchers.Main) {
                    if (!applyAfterSave && abPreviewState.value.active) {
                        cancelAbPreview(AbPreviewEndReason.CANCELLED)
                    }
                    onComplete(saved)
                }
            }
        }

        fun selectPresetImportNamespace(namespace: PresetImportNamespace) {
            val state = presetImportReviewState.value
            if (state.saving || state.selectedNamespace == namespace) return
            val options = state.namespaceOptions ?: return
            if (abPreviewState.value.active) {
                cancelAbPreview(AbPreviewEndReason.CANCELLED)
            }
            val candidate =
                when (namespace) {
                    PresetImportNamespace.Headphone -> options.headphone
                    PresetImportNamespace.Speaker -> options.speaker
                }
            presetImportReviewState.update {
                it.copy(
                    candidate = candidate,
                    selectedNamespace = namespace,
                )
            }
        }

        fun dismissPresetImportReview() {
            presetImportReviewState.value = PresetImportReviewState()
        }

        fun dismissBatchImportSummary() {
            presetBatchImportSummary.update { it.copy(show = false) }
        }

        private fun readUriText(uri: Uri): String? =
            try {
                getApplication<Application>()
                    .contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to read import URI $uri", e)
                null
            }

        fun importKernels(
            uris: List<Uri>,
            notificationTitle: String,
            successStr: String,
            onResult: (Boolean) -> Unit,
        ) {
            val uris = filterByExtension(uris, setOf("wav", "irs"))
            if (uris.isEmpty()) {
                onResult(false)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val total = uris.size
                val showProgress = total > 50
                val destDir = getFilesDir("Kernel")
                val importedNames = mutableListOf<String>()
                for ((index, uri) in uris.withIndex()) {
                    try {
                        val imported = copyUriToFile(uri, destDir, "kernel_${importedNames.size}.wav")
                        if (imported != null) importedNames += imported.name
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "Failed to import kernel from $uri", e)
                    }
                    if (showProgress) {
                        updateBulkProgress(NOTIFY_ID_KERNEL_IMPORT, notificationTitle, index + 1, total)
                    }
                }
                if (showProgress) {
                    completeBulkProgress(
                        NOTIFY_ID_KERNEL_IMPORT,
                        notificationTitle,
                        "$successStr: ${importedNames.size} / $total",
                    )
                }
                if (importedNames.isNotEmpty()) {
                    onKernelFilesReplaced(importedNames)
                    refreshFileLists()
                }
                launch(Dispatchers.Main) { onResult(importedNames.isNotEmpty()) }
            }
        }

        fun importVdcs(
            uris: List<Uri>,
            notificationTitle: String,
            successStr: String,
            onResult: (Boolean) -> Unit,
        ) {
            val uris = filterByExtension(uris, setOf("vdc"))
            if (uris.isEmpty()) {
                onResult(false)
                return
            }
            viewModelScope.launch(Dispatchers.IO) {
                val total = uris.size
                val showProgress = total > 50
                val destDir = getFilesDir("DDC")
                val importedNames = mutableListOf<String>()
                for ((index, uri) in uris.withIndex()) {
                    try {
                        val imported = copyUriToFile(uri, destDir, "imported_${importedNames.size}.vdc")
                        if (imported != null) importedNames += imported.name
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "Failed to import VDC from $uri", e)
                    }
                    if (showProgress) {
                        updateBulkProgress(NOTIFY_ID_VDC_IMPORT, notificationTitle, index + 1, total)
                    }
                }
                if (showProgress) {
                    completeBulkProgress(
                        NOTIFY_ID_VDC_IMPORT,
                        notificationTitle,
                        "$successStr: ${importedNames.size} / $total",
                    )
                }
                if (importedNames.isNotEmpty()) {
                    onDdcFilesReplaced(importedNames)
                    refreshFileLists()
                }
                launch(Dispatchers.Main) { onResult(importedNames.isNotEmpty()) }
            }
        }

        fun refreshFileLists() {
            val ddcDir = getFilesDir("DDC")
            vdcFileList.value = ddcDir
                .listFiles()
                ?.filter { it.extension == "vdc" }
                ?.map { it.nameWithoutExtension }
                ?.sorted() ?: emptyList()

            val kernelDir = getFilesDir("Kernel")
            kernelFileList.value = kernelDir
                .listFiles()
                ?.map { it.name }
                ?.sorted() ?: emptyList()
        }

        fun deleteVdcFile(name: String): Boolean {
            return try {
                val file = File(getFilesDir("DDC"), "$name.vdc")
                if (!file.exists()) return false
                file.delete()
                if (uiState.value.ddc.device == name) {
                    applyPref(Effects.ddc.device, "")
                    if (uiState.value.ddc.enable) {
                        viewModelScope.launch(Dispatchers.IO) { applyDdcDevice("") }
                    }
                }
                refreshFileLists()
                true
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to delete VDC: $name", e)
                false
            }
        }

        fun deleteKernelFile(fileName: String): Boolean {
            return try {
                val file = File(getFilesDir("Kernel"), fileName)
                if (!file.exists()) return false
                file.delete()
                viperService?.invalidateKernelCache(fileName)
                if (uiState.value.convolver.kernelFile == fileName) {
                    applyPref(Effects.convolver.kernelFile, "")
                    if (uiState.value.convolver.enable) {
                        viewModelScope.launch(Dispatchers.IO) { applyConvolverKernel("") }
                    }
                }
                refreshFileLists()
                true
            } catch (e: Exception) {
                FileLogger.e("ViewModel", "Failed to delete kernel: $fileName", e)
                false
            }
        }

        fun savePreset(name: String) {
            val createdAt = System.currentTimeMillis()
            val roomJson = serializeEffectPrefs(uiState.value).toString()
            val fileJson =
                serializeEffectPrefs(
                    uiState.value,
                    name = name,
                    createdAt = createdAt,
                ).toString()
            viewModelScope.launch {
                try {
                    repository.savePreset(
                        Preset(name = name, settingsJson = roomJson, createdAt = createdAt),
                    )
                    val file = File(getFilesDir("Preset"), "$name.json")
                    FileOutputStream(file).use { fos ->
                        fos.write(fileJson.toByteArray(Charsets.UTF_8))
                        fos.fd.sync()
                    }
                    FileLogger.i("ViewModel", "savePreset: $name -> ${file.absolutePath}")
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "savePreset: failed for name=$name", e)
                }
            }
        }

        fun loadPreset(id: Long) {
            viewModelScope.launch {
                val preset = repository.getPresetById(id) ?: return@launch
                val json = JSONObject(preset.settingsJson)
                uiState.update { deserializeEffectPrefs(json, it) }
                saveEffectPrefs(repository, uiState.value)
                lastLoadedName.value = preset.name
                lastLoadedPresetId.value = preset.id
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, preset.name)
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, preset.id.toString())
                dispatchFullState()
                ViperWidgetUpdater.requestUpdate(getApplication())
            }
        }

        fun setPresetFavorite(
            id: Long,
            favorite: Boolean,
        ) {
            viewModelScope.launch {
                repository.setPresetFavorite(id, favorite)
                ViperWidgetUpdater.requestUpdate(getApplication())
            }
        }

        fun deletePreset(id: Long) {
            viewModelScope.launch {
                val preset = repository.getPresetById(id) ?: return@launch
                repository.deletePresetById(id)
                if (lastLoadedPresetId.value == id) {
                    lastLoadedPresetId.value = null
                    lastLoadedName.value = null
                    repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, "")
                    repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, "")
                }
                ViperWidgetUpdater.requestUpdate(getApplication())
                try {
                    File(getFilesDir("Preset"), "${preset.name}.json").delete()
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "deletePreset: file remove failed", e)
                }
            }
        }

        fun clearAllPresets(
            notificationTitle: String,
            successStr: String,
            onResult: (Int) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                val files =
                    getFilesDir("Preset").listFiles { f -> f.isFile && f.extension == "json" }
                        ?: emptyArray()
                val total = files.size
                val showProgress = total > 10
                var deleted = 0
                files.forEachIndexed { index, file ->
                    if (file.delete()) deleted++
                    if (showProgress) {
                        updateBulkProgress(NOTIFY_ID_PRESET_CLEAR, notificationTitle, index + 1, total)
                    }
                }
                repository.deleteAllPresets()
                lastLoadedPresetId.value = null
                lastLoadedName.value = null
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, "")
                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, "")
                ViperWidgetUpdater.requestUpdate(getApplication())
                if (showProgress) {
                    completeBulkProgress(NOTIFY_ID_PRESET_CLEAR, notificationTitle, "$successStr: $deleted / $total")
                }
                FileLogger.i("ViewModel", "clearAllPresets: files deleted=$deleted/$total, db wiped")
                launch(Dispatchers.Main) { onResult(deleted) }
            }
        }

        fun updatePreset(id: Long) {
            viewModelScope.launch {
                val preset = repository.getPresetById(id) ?: return@launch
                val roomJson = serializeEffectPrefs(uiState.value).toString()
                val updatedAt = System.currentTimeMillis()
                repository.updatePreset(
                    preset.copy(settingsJson = roomJson, updatedAt = updatedAt),
                )
                try {
                    val file = File(getFilesDir("Preset"), "${preset.name}.json")
                    val fileJson =
                        serializeEffectPrefs(
                            uiState.value,
                            name = preset.name,
                            createdAt = preset.createdAt,
                        ).toString()
                    FileOutputStream(file).use { fos ->
                        fos.write(fileJson.toByteArray(Charsets.UTF_8))
                        fos.fd.sync()
                    }
                    FileLogger.i("ViewModel", "updatePreset: ${preset.name} -> ${file.absolutePath}")
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "updatePreset: file write failed for ${preset.name}", e)
                }
            }
        }

        fun renamePreset(
            id: Long,
            newName: String,
        ) {
            viewModelScope.launch {
                val preset = repository.getPresetById(id) ?: return@launch
                repository.updatePreset(preset.copy(name = newName))
                if (lastLoadedPresetId.value == id) {
                    lastLoadedName.value = newName
                    repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, newName)
                }
                ViperWidgetUpdater.requestUpdate(getApplication())
                try {
                    val dir = getFilesDir("Preset")
                    val oldFile = File(dir, "${preset.name}.json")
                    val newFile = File(dir, "$newName.json")
                    if (oldFile.exists()) {
                        oldFile.renameTo(newFile)
                    } else {
                        FileOutputStream(newFile).use { fos ->
                            fos.write(preset.settingsJson.toByteArray(Charsets.UTF_8))
                            fos.fd.sync()
                        }
                    }
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "renamePreset: file rename failed", e)
                }
            }
        }

        fun duplicatePreset(
            id: Long,
            newName: String,
            onCreated: (Long) -> Unit = {},
        ) {
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) return
            viewModelScope.launch(Dispatchers.IO) {
                val preset = repository.getPresetById(id) ?: return@launch
                val now = System.currentTimeMillis()
                val newPreset =
                    Preset(
                        name = trimmed,
                        settingsJson = preset.settingsJson,
                        createdAt = now,
                        updatedAt = now,
                    )
                val newId = repository.savePreset(newPreset)
                try {
                    val file = File(getFilesDir("Preset"), "${sanitizePresetFileName(trimmed)}.json")
                    FileOutputStream(file).use { fos ->
                        fos.write(formatPresetExportJson(newPreset).toByteArray(Charsets.UTF_8))
                        fos.fd.sync()
                    }
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "duplicatePreset: file write failed for $trimmed", e)
                }
                launch(Dispatchers.Main) { onCreated(newId) }
            }
        }

        fun exportPresetToUri(
            id: Long,
            uri: Uri,
            onResult: (Boolean) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                val preset = repository.getPresetById(id)
                if (preset == null) {
                    launch(Dispatchers.Main) { onResult(false) }
                    return@launch
                }
                val ok =
                    try {
                        val json = formatPresetExportJson(preset)
                        val context = getApplication<Application>()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } != null
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "exportPresetToUri: failed for id=$id", e)
                        false
                    }
                launch(Dispatchers.Main) { onResult(ok) }
            }
        }

        fun preparePresetShareUri(
            id: Long,
            onResult: (Uri?, String?) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val preset = repository.getPresetById(id)
                    if (preset == null) {
                        launch(Dispatchers.Main) { onResult(null, null) }
                        return@launch
                    }
                    val context = getApplication<Application>()
                    val shareDir = File(context.cacheDir, "presets").apply { mkdirs() }
                    shareDir.listFiles()?.forEach { file ->
                        if (file.isFile && System.currentTimeMillis() - file.lastModified() > 60_000L) {
                            file.delete()
                        }
                    }
                    val fileName = "${sanitizePresetFileName(preset.name)}.v2.json"
                    val outFile = File(shareDir, fileName)
                    FileOutputStream(outFile).use { fos ->
                        fos.write(formatPresetExportJson(preset).toByteArray(Charsets.UTF_8))
                        fos.fd.sync()
                    }
                    val uri =
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            outFile,
                        )
                    launch(Dispatchers.Main) { onResult(uri, preset.name) }
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "preparePresetShareUri: failed for id=$id", e)
                    launch(Dispatchers.Main) { onResult(null, null) }
                }
            }
        }

        fun exportPresetPackToUri(
            presetIds: Collection<Long>,
            uri: Uri,
            onResult: (Boolean) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                val ok =
                    try {
                        val presets = loadSelectedPresets(presetIds)
                        if (presets.isEmpty()) {
                            false
                        } else {
                            val payload =
                                buildPresetPackPayloadFromFiles(
                                    selectedPresets = presets,
                                    ddcDirectory = getFilesDir("DDC"),
                                    kernelDirectory = getFilesDir("Kernel"),
                                )
                            val context = getApplication<Application>()
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                writePresetPack(out, payload)
                            } != null
                        }
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "exportPresetPackToUri failed", e)
                        false
                    }
                launch(Dispatchers.Main) { onResult(ok) }
            }
        }

        fun preparePresetPackShareUri(
            presetIds: Collection<Long>,
            onResult: (Uri?, String?) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val presets = loadSelectedPresets(presetIds)
                    if (presets.isEmpty()) {
                        launch(Dispatchers.Main) { onResult(null, null) }
                        return@launch
                    }
                    val payload =
                        buildPresetPackPayloadFromFiles(
                            selectedPresets = presets,
                            ddcDirectory = getFilesDir("DDC"),
                            kernelDirectory = getFilesDir("Kernel"),
                        )
                    val context = getApplication<Application>()
                    val shareDir = File(context.cacheDir, "presets").apply { mkdirs() }
                    shareDir.listFiles()?.forEach { file ->
                        if (file.isFile && System.currentTimeMillis() - file.lastModified() > 60_000L) {
                            file.delete()
                        }
                    }
                    val fileName =
                        if (presets.size == 1) {
                            "${sanitizePresetFileName(presets.single().name)}.$PRESET_PACK_EXTENSION"
                        } else {
                            "viper4android-presets.$PRESET_PACK_EXTENSION"
                        }
                    val outFile = File(shareDir, fileName)
                    FileOutputStream(outFile).use { fos ->
                        writePresetPack(fos, payload)
                    }
                    val uri =
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            outFile,
                        )
                    launch(Dispatchers.Main) { onResult(uri, fileName) }
                } catch (e: Exception) {
                    FileLogger.e("ViewModel", "preparePresetPackShareUri failed", e)
                    launch(Dispatchers.Main) { onResult(null, null) }
                }
            }
        }

        private suspend fun loadSelectedPresets(presetIds: Collection<Long>): List<Preset> =
            presetIds
                .distinct()
                .mapNotNull { id -> repository.getPresetById(id) }

        private var pendingRestoreArchive: ParsedBackupArchive? = null

        fun createBackupToUri(
            uri: Uri,
            selection: BackupSelection,
            appVersion: String,
            onProgress: (Float) -> Unit,
            onResult: (BackupManifest?) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                val manifest =
                    try {
                        val prefs =
                            if (selection.preferences) {
                                BackupPreferencesSnapshot(
                                    quickControls = quickControlKeys.value,
                                    themeMode = themeMode.value.key,
                                    dynamicColor = dynamicColorEnabled.value,
                                    pitchBlackEnabled = pitchBlackEnabled.value,
                                    blurEnabled = blurEnabled.value,
                                    keyColor = keyColorKey.value,
                                    paletteStyle = paletteStyle.value.name,
                                    colorSpec = colorSpec.value.name,
                                    squircleEnabled = squircleEnabled.value,
                                    liquidBottomBar = liquidBottomBarEnabled.value,
                                    densityScale = densityScale.value,
                                    autoStart = autoStartEnabled.value,
                                    globalMode = globalModeEnabled.value,
                                    appFilterMode = appFilterMode.value,
                                    excludedApps = excludedApps.value,
                                    includedApps = includedApps.value,
                                    autoCheckUpdates = autoCheckUpdates.value,
                                    includeRcUpdates = includeRcUpdates.value,
                                )
                            } else {
                                null
                            }
                        val payload =
                            BackupPayload(
                                appVersion = appVersion,
                                presets = if (selection.presets) repository.getAllPresets().first() else emptyList(),
                                eqPresets = if (selection.eqPresets) repository.getAllEqPresetsList() else emptyList(),
                                dsPresets = if (selection.dsPresets) repository.getAllDsPresetsList() else emptyList(),
                                deviceProfiles = if (selection.deviceProfiles) repository.getAllDeviceSettings().first() else emptyList(),
                                favoriteOrders = if (selection.presets) repository.getAllFavoriteOrdersMap() else emptyMap(),
                                preferences = prefs,
                                ddcFiles = if (selection.assets) BackupArchive.collectDirectoryBytes(getFilesDir("DDC")) else emptyMap(),
                                kernelFiles =
                                    if (selection.assets) BackupArchive.collectDirectoryBytes(getFilesDir("Kernel")) else emptyMap(),
                            )
                        val context = getApplication<Application>()
                        var written: BackupManifest? = null
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            written =
                                BackupArchive.writeArchive(out, payload, selection) { progress ->
                                    launch(Dispatchers.Main) { onProgress(progress) }
                                }
                        }
                        written
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "createBackupToUri failed", e)
                        null
                    }
                launch(Dispatchers.Main) { onResult(manifest) }
            }
        }

        fun inspectBackupUri(
            uri: Uri,
            onResult: (BackupRestorePreview?) -> Unit,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                val preview =
                    try {
                        val context = getApplication<Application>()
                        val parsed =
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                BackupArchive.readArchive(input).getOrNull()
                            }
                        pendingRestoreArchive = parsed
                        if (parsed == null) {
                            null
                        } else {
                            val existing =
                                repository.getPresetMetaMap().mapValues { (_, meta) ->
                                    BackupExistingPreset(meta.id, meta.isFavorite)
                                }
                            BackupRestorePreview(
                                manifest = parsed.manifest,
                                archiveVersion = parsed.manifest.version,
                                presets =
                                    parsed.payload.presets.map {
                                        BackupPresetSummary(name = it.name, isFavorite = it.isFavorite)
                                    },
                                existingPresets = existing,
                            )
                        }
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "inspectBackupUri failed", e)
                        null
                    }
                launch(Dispatchers.Main) { onResult(preview) }
            }
        }

        fun clearPendingRestoreBackup() {
            pendingRestoreArchive = null
        }

        fun restorePendingBackup(
            selection: BackupSelection,
            mode: BackupRestoreMode,
            conflictPolicy: BackupRestoreConflictPolicy,
            onProgress: (Float) -> Unit,
            onResult: (BackupRestoreSummary?) -> Unit,
        ) {
            val archive = pendingRestoreArchive ?: return onResult(null)
            viewModelScope.launch(Dispatchers.IO) {
                val summary =
                    try {
                        val p = archive.payload
                        val totalSteps = 6f
                        var done = 0f

                        fun step() {
                            done += 1f
                            val value = (done / totalSteps).coerceIn(0f, 1f)
                            launch(Dispatchers.Main) { onProgress(value) }
                        }

                        var presetsCount = 0
                        if (selection.presets && p.presets.isNotEmpty()) {
                            val existing =
                                repository.getPresetMetaMap().mapValues { (_, meta) ->
                                    BackupExistingPreset(meta.id, meta.isFavorite)
                                }
                            val plan =
                                BackupRestorePlanner.planPresets(
                                    incoming = p.presets,
                                    existing = existing,
                                    mode = mode,
                                    conflictPolicy = conflictPolicy,
                                    archiveVersion = archive.manifest.version,
                                )
                            if (plan.deleteAll) {
                                repository.deleteAllPresets()
                                lastLoadedPresetId.value = null
                                lastLoadedName.value = null
                                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, "")
                                repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, "")
                            }
                            val insertedIds = repository.upsertPresetBatch(plan.toInsert, plan.toUpdate)
                            if (p.favoriteOrders.isNotEmpty()) {
                                val existingOrders =
                                    if (plan.deleteAll) emptyMap() else repository.getAllFavoriteOrdersMap()
                                val idMap = BackupRestorePlanner.buildPresetIdMap(plan, insertedIds)
                                val plannedOrders =
                                    BackupRestorePlanner.planFavoriteOrders(
                                        incomingOrders = p.favoriteOrders,
                                        existingOrders = existingOrders,
                                        presetIdMap = idMap,
                                        mode = mode,
                                        conflictPolicy = conflictPolicy,
                                    )
                                repository.saveFavoriteOrders(plannedOrders)
                            }
                            presetsCount = plan.restoredCount
                        } else if (selection.presets && mode == BackupRestoreMode.Replace) {
                            repository.clearFavoriteOrders()
                        }
                        step()

                        var eqCount = 0
                        if (selection.eqPresets && p.eqPresets.isNotEmpty()) {
                            if (mode == BackupRestoreMode.Replace) {
                                repository.deleteAllCustomEqPresets()
                                p.eqPresets.forEach { repository.saveEqPreset(it.copy(id = 0, nameKey = null)) }
                                eqCount = p.eqPresets.size
                            } else {
                                val existing =
                                    repository
                                        .getAllEqPresetsList()
                                        .map { it.name.lowercase() to it.bandCount }
                                        .toSet()
                                p.eqPresets.forEach { incoming ->
                                    if ((incoming.name.lowercase() to incoming.bandCount) !in existing) {
                                        repository.saveEqPreset(incoming.copy(id = 0, nameKey = null))
                                        eqCount++
                                    }
                                }
                            }
                        }
                        step()

                        var dsCount = 0
                        if (selection.dsPresets && p.dsPresets.isNotEmpty()) {
                            if (mode == BackupRestoreMode.Replace) {
                                repository.deleteAllCustomDsPresets()
                                p.dsPresets.forEach { repository.saveDsPreset(it.copy(id = 0, nameKey = null)) }
                                dsCount = p.dsPresets.size
                            } else {
                                val existing =
                                    repository
                                        .getAllDsPresetsList()
                                        .map { it.name.lowercase() }
                                        .toSet()
                                p.dsPresets.forEach { incoming ->
                                    if (incoming.name.lowercase() !in existing) {
                                        repository.saveDsPreset(incoming.copy(id = 0, nameKey = null))
                                        dsCount++
                                    }
                                }
                            }
                        }
                        step()

                        var deviceCount = 0
                        if (selection.deviceProfiles && p.deviceProfiles.isNotEmpty()) {
                            if (mode == BackupRestoreMode.Replace) {
                                repository.deleteAllDeviceSettings()
                            }
                            p.deviceProfiles.forEach { profile ->
                                repository.saveDeviceSettings(profile)
                                deviceCount++
                            }
                        }
                        step()

                        var prefsRestored = false
                        val prefs = p.preferences
                        if (selection.preferences && prefs != null) {
                            prefs.quickControls?.let { keys ->
                                saveQuickControls(keys)
                            }
                            prefs.themeMode?.let { modeStr ->
                                setThemeMode(ViperThemeMode.fromKey(modeStr))
                            }
                            prefs.dynamicColor?.let { toggleDynamicColor(it) }
                            prefs.pitchBlackEnabled?.let { togglePitchBlackEnabled(it) }
                            prefs.blurEnabled?.let { toggleBlurEnabled(it) }
                            prefs.keyColor?.let { setKeyColor(it) }
                            prefs.paletteStyle?.let { setPaletteStyle(parsePaletteStyle(it)) }
                            prefs.colorSpec?.let { setColorSpec(parseColorSpec(it)) }
                            prefs.squircleEnabled?.let { toggleSquircleEnabled(it) }
                            prefs.liquidBottomBar?.let { toggleLiquidBottomBar(it) }
                            prefs.densityScale?.let { setDensityScale(it) }
                            prefs.autoStart?.let { toggleAutoStart(it) }
                            prefs.globalMode?.let { toggleGlobalMode(it) }
                            prefs.appFilterMode?.let { setAppFilterMode(it) }
                            prefs.excludedApps?.let { restored ->
                                val next =
                                    if (mode == BackupRestoreMode.Replace) {
                                        restored
                                    } else {
                                        excludedApps.value + restored
                                    }
                                repository.setStringSetPreference(ViperRepository.PREF_EXCLUDED_APPS, next)
                            }
                            prefs.includedApps?.let { restored ->
                                val next =
                                    if (mode == BackupRestoreMode.Replace) {
                                        restored
                                    } else {
                                        includedApps.value + restored
                                    }
                                repository.setStringSetPreference(ViperRepository.PREF_INCLUDED_APPS, next)
                            }
                            prefs.autoCheckUpdates?.let { toggleAutoCheckUpdates(it) }
                            prefs.includeRcUpdates?.let { toggleIncludeRcUpdates(it) }
                            prefsRestored = true
                        }
                        step()

                        var assetsCount = 0
                        if (selection.assets) {
                            val ddcDir = getFilesDir("DDC")
                            p.ddcFiles.forEach { (name, bytes) ->
                                val target = File(ddcDir, name)
                                if (mode == BackupRestoreMode.Replace || !target.exists()) {
                                    target.writeBytes(bytes)
                                    assetsCount++
                                }
                            }
                            val kernelDir = getFilesDir("Kernel")
                            val restoredKernelNames = mutableListOf<String>()
                            p.kernelFiles.forEach { (name, bytes) ->
                                val target = File(kernelDir, name)
                                if (mode == BackupRestoreMode.Replace || !target.exists()) {
                                    target.writeBytes(bytes)
                                    restoredKernelNames += name
                                    assetsCount++
                                }
                            }
                            if (restoredKernelNames.isNotEmpty()) {
                                onKernelFilesReplaced(restoredKernelNames)
                            }
                            if (assetsCount > 0) {
                                refreshFileLists()
                            }
                        }
                        step()
                        pendingRestoreArchive = null
                        ViperWidgetUpdater.requestUpdate(getApplication())
                        BackupRestoreSummary(
                            presetsRestored = presetsCount,
                            eqPresetsRestored = eqCount,
                            dsPresetsRestored = dsCount,
                            deviceProfilesRestored = deviceCount,
                            preferencesRestored = prefsRestored,
                            assetsRestored = assetsCount,
                        )
                    } catch (e: Exception) {
                        FileLogger.e("ViewModel", "restorePendingBackup failed", e)
                        null
                    }
                launch(Dispatchers.Main) { onResult(summary) }
            }
        }

        private fun formatPresetExportJson(preset: Preset): String {
            val obj = JSONObject(preset.settingsJson)
            obj.put("name", preset.name)
            obj.put("createdAt", preset.createdAt)
            return obj.toString(2)
        }

        private fun sanitizePresetFileName(name: String): String =
            name
                .trim()
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                .ifBlank { "preset" }

        private var lastDriverFrames: Long = -1

        fun queryDriverStatus() {
            val service = viperService ?: return
            activeSessionsSnapshot.value = service.getActiveSessionsSnapshot()
            val status = service.probeDriverStatus()
            if (status == null || status.versionCode <= 0) {
                if (driverStatus.value.installed) return
                driverStatus.value = DriverStatus(installed = false, probed = true)
                return
            }
            val streaming = lastDriverFrames >= 0 && status.processedFrames != lastDriverFrames
            lastDriverFrames = status.processedFrames
            driverStatus.value =
                DriverStatus(
                    installed = true,
                    probed = true,
                    versionCode = status.versionCode,
                    versionName = status.versionName,
                    architecture = status.arch,
                    streaming = streaming,
                    samplingRate = status.sampleRate,
                    processedFrames = status.processedFrames,
                    driverEnabled = status.enabled,
                )
        }

        fun enableDebugMode() {
            debugModeEnabled.value = true
            viewModelScope.launch { repository.setBooleanPreference(PREF_DEBUG_MODE, true) }
        }

        fun disableDebugMode() {
            debugModeEnabled.value = false
            viewModelScope.launch { repository.setBooleanPreference(PREF_DEBUG_MODE, false) }
        }

        fun toggleAutoStart(enabled: Boolean) {
            autoStartEnabled.value = enabled
            viewModelScope.launch { repository.setBooleanPreference(PREF_AUTO_START, enabled) }
        }

        fun getActiveSessionsSnapshot(): ActiveSessionsSnapshot =
            viperService?.getActiveSessionsSnapshot()
                ?: ActiveSessionsSnapshot(
                    available = false,
                    globalMode = globalModeEnabled.value,
                    masterEnabled = masterEnable.value,
                )

        fun toggleGlobalMode(enabled: Boolean) {
            globalModeEnabled.value = enabled
            viewModelScope.launch { repository.setBooleanPreference(PREF_GLOBAL_MODE, enabled) }
            viperService?.setGlobalMode(enabled)
        }

        fun toggleIncludeRcUpdates(enabled: Boolean) {
            includeRcUpdates.value = enabled
            viewModelScope.launch { repository.setBooleanPreference(PREF_INCLUDE_RC_UPDATES, enabled) }
        }

        fun toggleAutoCheckUpdates(enabled: Boolean) {
            autoCheckUpdates.value = enabled
            viewModelScope.launch { repository.setBooleanPreference(PREF_AUTO_CHECK_UPDATES, enabled) }
        }

        fun setThemeMode(mode: ViperThemeMode) {
            themeMode.value = mode
            StartupPrefsCache.writeThemeMode(getApplication(), mode)
            viewModelScope.launch { repository.setStringPreference(PREF_THEME_MODE, mode.key) }
        }

        fun toggleDynamicColor(enabled: Boolean) {
            dynamicColorEnabled.value = enabled
            StartupPrefsCache.writeDynamicColorEnabled(getApplication(), enabled)
            viewModelScope.launch { repository.setBooleanPreference(PREF_DYNAMIC_COLOR, enabled) }
        }

        fun toggleBlurEnabled(enabled: Boolean) {
            blurEnabled.value = enabled
            StartupPrefsCache.writeBlurEnabled(getApplication(), enabled)
            viewModelScope.launch { repository.setBooleanPreference(PREF_BLUR_ENABLED, enabled) }
        }

        fun setKeyColor(key: String) {
            val sanitized = ViperKeyColors.fromKey(key).key
            keyColorKey.value = sanitized
            StartupPrefsCache.writeKeyColorKey(getApplication(), sanitized)
            viewModelScope.launch { repository.setStringPreference(PREF_KEY_COLOR, sanitized) }
        }

        fun setPaletteStyle(style: ThemePaletteStyle) {
            paletteStyle.value = style
            StartupPrefsCache.writePaletteStyle(getApplication(), style)
            viewModelScope.launch { repository.setStringPreference(PREF_PALETTE_STYLE, style.name) }
        }

        fun setColorSpec(spec: ThemeColorSpec) {
            colorSpec.value = spec
            StartupPrefsCache.writeColorSpec(getApplication(), spec)
            viewModelScope.launch { repository.setStringPreference(PREF_COLOR_SPEC, spec.name) }
        }

        fun toggleSquircleEnabled(enabled: Boolean) {
            squircleEnabled.value = enabled
            StartupPrefsCache.writeSquircleEnabled(getApplication(), enabled)
            viewModelScope.launch { repository.setBooleanPreference(PREF_SQUIRCLE_ENABLED, enabled) }
        }

        fun togglePitchBlackEnabled(enabled: Boolean) {
            pitchBlackEnabled.value = enabled
            StartupPrefsCache.writePitchBlackEnabled(getApplication(), enabled)
            viewModelScope.launch { repository.setBooleanPreference(PREF_PITCH_BLACK_ENABLED, enabled) }
        }

        fun toggleLiquidBottomBar(enabled: Boolean) {
            liquidBottomBarEnabled.value = enabled
            StartupPrefsCache.writeLiquidBottomBarEnabled(getApplication(), enabled)
            viewModelScope.launch { repository.setBooleanPreference(PREF_LIQUID_BOTTOM_BAR, enabled) }
        }

        fun setDensityScale(scale: Float) {
            val normalized = normalizeDensityScale(scale)
            densityScale.value = normalized
            StartupPrefsCache.writeDensityScale(getApplication(), normalized)
            viewModelScope.launch { repository.setFloatPreference(PREF_DENSITY_SCALE, normalized) }
        }

        fun completeSetup() {
            setupCompleted.value = true
            StartupPrefsCache.writeSetupCompleted(getApplication(), true)
            viewModelScope.launch { repository.setBooleanPreference(PREF_SETUP_COMPLETED, true) }
        }

        fun saveQuickControls(keys: List<String>) {
            val sanitized = QuickControlsCatalog.sanitizeKeys(keys)
            quickControlKeys.value = sanitized
            val encoded = QuickControlsCatalog.serializeKeys(sanitized)
            viewModelScope.launch { repository.setStringPreference(PREF_HOME_QUICK_CONTROLS, encoded) }
        }

        fun saveFavoriteOrders(orders: Map<String, List<Long>>) {
            viewModelScope.launch {
                repository.saveFavoriteOrders(orders)
                ViperWidgetUpdater.requestUpdate(getApplication())
            }
        }

        fun resetQuickControls() {
            saveQuickControls(QuickControlsCatalog.DEFAULT_KEYS)
        }

        fun refreshSetupEnvironment() {
            updateSetupCapabilities()
            probeRootAccess()
        }

        fun refreshSetupOnResume() {
            updateSetupCapabilities()
            if (rootAvailable.value == null && rootProbeJob?.isActive != true) {
                probeRootAccess()
            }
        }

        private fun updateSetupCapabilities() {
            val app = getApplication<Application>()
            queryDriverStatus()
            isSystemPrivileged.value = isModifyAudioRoutingGranted(app)
            notificationsGranted.value = isNotificationPermissionGranted(app)
            ignoringBatteryOptimizations.value = isIgnoringBatteryOptimizations(app)
        }

        private fun probeRootAccess() {
            val generation = ++rootProbeGeneration
            rootProbeJob?.cancel()
            checkingRoot.value = true
            rootProbeJob =
                viewModelScope.launch {
                    val available = withContext(Dispatchers.IO) { RootShell.isRootAvailable() }
                    if (generation == rootProbeGeneration) {
                        rootAvailable.value = available
                        checkingRoot.value = false
                        probeDriverHal(available)
                    }
                }
        }

        private fun probeDriverHal(rootAvailable: Boolean?) {
            val generation = ++halProbeGeneration
            halProbeJob?.cancel()
            halProbeJob =
                viewModelScope.launch {
                    val halInfo = DriverHalProbe.probe(rootAvailable)
                    if (generation != halProbeGeneration) return@launch
                    val runtimeAidl = repository.aidlMode || halInfo.useAidl
                    aidlModeEnabled.value = runtimeAidl
                    driverDownloadState.update { current ->
                        val recommendedUrl = current.release?.preferredAsset(halInfo.useAidl)?.downloadUrl
                        val shouldUpdateSelection =
                            current.selectedAssetUrl == null ||
                                current.selectedAssetUrl == current.recommendedAssetUrl
                        current.copy(
                            aidlRecommended = halInfo.useAidl,
                            halProbeSource = halInfo.source,
                            recommendedAssetUrl = recommendedUrl,
                            selectedAssetUrl = if (shouldUpdateSelection) recommendedUrl else current.selectedAssetUrl,
                        )
                    }
                }
        }

        fun setAppExcluded(
            packageName: String,
            excluded: Boolean,
        ) {
            val next = if (excluded) excludedApps.value + packageName else excludedApps.value - packageName
            excludedApps.value = next
            viewModelScope.launch { repository.setStringSetPreference(PREF_EXCLUDED_APPS, next) }
        }

        fun setAppIncluded(
            packageName: String,
            included: Boolean,
        ) {
            val next = if (included) includedApps.value + packageName else includedApps.value - packageName
            includedApps.value = next
            viewModelScope.launch { repository.setStringSetPreference(PREF_INCLUDED_APPS, next) }
        }

        fun setAppFilterMode(mode: String) {
            appFilterMode.value = mode
            viewModelScope.launch { repository.setAppFilterMode(mode) }
        }

        fun loadInstalledApps(
            onLoaded: (List<InstalledAppInfo>) -> Unit,
            onError: () -> Unit = {},
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val pm = getApplication<Application>().packageManager
                    val apps =
                        pm
                            .getInstalledApplications(PackageManager.GET_META_DATA)
                            .filter { it.enabled }
                            .map {
                                InstalledAppInfo(
                                    packageName = it.packageName,
                                    label = pm.getApplicationLabel(it).toString(),
                                    isSystemApp = it.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                                )
                            }.sortedBy { it.label.lowercase() }
                    withContext(Dispatchers.Main) { onLoaded(apps) }
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) { onError() }
                }
            }
        }
    }
