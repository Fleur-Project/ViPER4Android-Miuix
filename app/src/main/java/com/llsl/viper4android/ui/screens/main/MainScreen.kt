package com.llsl.viper4android.ui.screens.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.screens.status.DriverStatusDialog
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Device
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel(),
    onOpenDevices: () -> Unit = {},
    onOpenPresets: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenDebugLog: () -> Unit = {},
    onOpenEqEditor: (Int) -> Unit = {},
) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveSettingsOnBackground()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
    var showDriverStatusDialog by remember { mutableStateOf(false) }

    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    val semanticColors = ViperThemeTokens.semanticColors

    if (showDriverStatusDialog) {
        LaunchedEffect(Unit) {
            while (true) {
                viewModel.queryDriverStatus()
                delay(500.milliseconds)
            }
        }
    }

    Scaffold(
        topBar = {
            val deviceName = state.activeDeviceName
            TopAppBar(
                title = stringResource(R.string.app_name),
                subtitle = deviceName,
                subtitleColor =
                    if (state.masterEnable) {
                        semanticColors.statusActiveGreen
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onOpenDevices) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Device,
                            contentDescription = stringResource(R.string.menu_devices),
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(UiDimens.IconLarge),
                        )
                    }
                    IconButton(onClick = onOpenPresets) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Playlist,
                            contentDescription = stringResource(R.string.menu_presets),
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(UiDimens.IconLarge),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Settings,
                            contentDescription = stringResource(R.string.menu_settings),
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(UiDimens.IconLarge),
                        )
                    }
                    val driverStatusLabel = stringResource(R.string.menu_driver_status)
                    val debugLogLabel = stringResource(R.string.debug_log_title)
                    val overflowItems =
                        buildList {
                            add(
                                DropdownItem(
                                    text = driverStatusLabel,
                                    icon = { iconMod ->
                                        Symbol(
                                            symbol = MiuixIcons.Symbol.Info,
                                            contentDescription = null,
                                            weight = SymbolWeights.Medium,
                                            tint = MiuixTheme.colorScheme.onSurface,
                                            modifier = iconMod.size(UiDimens.IconMedium),
                                        )
                                    },
                                    onClick = { showDriverStatusDialog = true },
                                ),
                            )
                            if (debugMode) {
                                add(
                                    DropdownItem(
                                        text = debugLogLabel,
                                        icon = { iconMod ->
                                            Symbol(
                                                symbol = MiuixIcons.Symbol.Log1,
                                                contentDescription = null,
                                                weight = SymbolWeights.Medium,
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                modifier = iconMod.size(UiDimens.IconMedium),
                                            )
                                        },
                                        onClick = onOpenDebugLog,
                                    ),
                                )
                            }
                        }
                    OverlayIconDropdownMenu(
                        entry = DropdownEntry(items = overflowItems),
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.More,
                            contentDescription = stringResource(R.string.menu_more),
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(UiDimens.IconLarge),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            val masterOn = state.masterEnable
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
            FloatingActionButton(
                onClick = { viewModel.setMasterEnabled(!masterOn) },
                containerColor = containerColor,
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
        },
        floatingActionButtonPosition = FabPosition.End,
    ) { paddingValues ->
        EffectList(
            state = state,
            viewModel = viewModel,
            scrollBehavior = scrollBehavior,
            contentPadding =
                PaddingValues(
                    top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.FabListPadding,
                ),
            onOpenEqEditor = onOpenEqEditor,
        )

        DriverStatusDialog(
            driverStatus = driverStatus,
            show = showDriverStatusDialog,
            onDismiss = { showDriverStatusDialog = false },
        )
    }
}

@Composable
private fun EffectList(
    state: EffectState,
    viewModel: MainViewModel,
    scrollBehavior: ScrollBehavior,
    contentPadding: PaddingValues,
    onOpenEqEditor: (Int) -> Unit,
) {
    val targetAlpha = if (state.masterEnable) 1f else 0.38f
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 200),
        label = "effectListAlpha",
    )
    LazyColumn(
        contentPadding = contentPadding,
        modifier =
            Modifier
                .fillMaxSize()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .scrollEndHaptic()
                .graphicsLayer { this.alpha = alpha },
    ) {
        item { MasterLimiterRows(state, viewModel) }
        item { PlaybackGainSection(state, viewModel) }
        item { LUFSTargetingSection(state, viewModel) }
        item { MultibandCompressorSection(state, viewModel) }
        item { FetCompressorSection(state, viewModel) }
        item { DdcSection(state, viewModel) }
        item { SpectrumExtensionSection(state, viewModel) }
        item { EqualizerSection(state, viewModel, onOpenEqEditor = onOpenEqEditor) }
        item { DynamicEqSection(state, viewModel) }
        item { ConvolverSection(state, viewModel) }
        item { FieldSurroundSection(state, viewModel) }
        item { DiffSurroundSection(state, viewModel) }
        item { StereoImagerSection(state, viewModel) }
        item { HeadphoneSurroundSection(state, viewModel) }
        item { ReverberationSection(state, viewModel) }
        item { DynamicSystemSection(state, viewModel) }
        item { TubeSimulatorSection(state, viewModel) }
        item { PsychoacousticBassSection(state, viewModel) }
        item { ViperBassSection(state, viewModel) }
        item { ViperBassMonoSection(state, viewModel) }
        item { ViperClaritySection(state, viewModel) }
        item { AuditoryProtectionSection(state, viewModel) }
        item { AnalogXSection(state, viewModel) }
        item { SpeakerOptSection(state, viewModel) }
    }
}
