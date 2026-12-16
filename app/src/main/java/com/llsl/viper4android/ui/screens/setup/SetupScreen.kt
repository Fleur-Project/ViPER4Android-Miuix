package com.llsl.viper4android.ui.screens.setup

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperLayeredScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.liquid.LocalLiquidContentBackdrop
import com.llsl.viper4android.ui.components.liquid.ViperLiquidButton
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import com.llsl.viper4android.ui.components.liquid.viperLiquidSurface
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.screens.settings.readAppVersionInfo
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import com.llsl.viper4android.ui.theme.ViperThemeMode
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private val TopStripHeight = 56.dp
private val CapsuleHeight = 6.dp
private val CapsuleActiveWidth = 22.dp
private val CapsuleInactiveWidth = 8.dp
private val SetupBottomMaxWidth = 560.dp
private val SetupBottomWideMaxWidth = 840.dp

@Composable
fun SetupScreen(
    state: AppSetupState,
    isFirstRun: Boolean,
    driverDownloadState: DriverDownloadState = DriverDownloadState(),
    onGlobalModeChanged: (Boolean) -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onGlassStyleChanged: (ViperGlassStyle) -> Unit = {},
    onAutoCheckUpdatesChanged: (Boolean) -> Unit = {},
    onIncludeRcUpdatesChanged: (Boolean) -> Unit = {},
    onMasterEnabledChanged: (Boolean) -> Unit = {},
    onOpenAppFilter: () -> Unit = {},
    onOpenCloudPresets: () -> Unit = {},
    onImportPresets: (List<Uri>, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onOpenDriverDownload: () -> Unit = {},
    onSelectDriverAsset: (String) -> Unit = {},
    onStartDriverDownload: () -> Unit = {},
    onSaveDownloadedDriver: (String, Uri, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onOpenDownloadedDriver: (String, String) -> Boolean = { _, _ -> false },
    onRetryDriverDownload: () -> Unit = {},
    onCancelDriverDownload: () -> Unit = {},
    onDismissDriverDownload: () -> Unit = {},
    onRecheck: () -> Unit,
    onResumeRecheck: () -> Unit = onRecheck,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current

    val settingsOpenFailedStr = stringResource(R.string.setup_settings_open_failed)
    val importSuccessStr = stringResource(R.string.import_success)
    val importFailedStr = stringResource(R.string.import_failed)
    val importPresetTitle = stringResource(R.string.settings_import_preset)
    val qsTileLabel = stringResource(R.string.qs_tile_master_label)
    val qsTileAddedStr = stringResource(R.string.setup_qs_tile_added)
    val qsTileExistsStr = stringResource(R.string.setup_qs_tile_exists)
    val qsTileUnavailableStr = stringResource(R.string.setup_qs_tile_unavailable)

    var notificationPromptAttempted by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) {
            onRecheck()
        }

    val importPresetLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                onImportPresets(uris, importPresetTitle, importSuccessStr) { success ->
                    val message = if (success) importSuccessStr else importFailedStr
                    coroutineScope.showViperSnackbar(snackbarHostState, message)
                }
            }
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onResumeRecheck()
    }

    SetupScreenContent(
        state = state,
        isFirstRun = isFirstRun,
        driverDownloadState = driverDownloadState,
        onGlobalModeChanged = onGlobalModeChanged,
        onAutoStartChanged = onAutoStartChanged,
        onThemeModeChanged = onThemeModeChanged,
        onBlurEnabledChanged = onBlurEnabledChanged,
        onGlassStyleChanged = onGlassStyleChanged,
        onAutoCheckUpdatesChanged = onAutoCheckUpdatesChanged,
        onIncludeRcUpdatesChanged = onIncludeRcUpdatesChanged,
        onMasterEnabledChanged = onMasterEnabledChanged,
        onOpenAppFilter = onOpenAppFilter,
        onOpenCloudPresets = onOpenCloudPresets,
        onImportPreset = { importPresetLauncher.launch(arrayOf("application/json")) },
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (!notificationPromptAttempted) {
                    notificationPromptAttempted = true
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else if (!openNotificationSettings(context)) {
                    coroutineScope.showViperSnackbar(snackbarHostState, settingsOpenFailedStr)
                }
            }
        },
        onOpenBatterySettings = {
            if (!openBatteryOptimizationSettings(context)) {
                coroutineScope.showViperSnackbar(snackbarHostState, settingsOpenFailedStr)
            }
        },
        onRequestQuickSettingsTile = {
            requestAddQuickSettingsTile(context, qsTileLabel) { outcome ->
                val message =
                    when (outcome) {
                        TilePinOutcome.ADDED -> qsTileAddedStr
                        TilePinOutcome.ALREADY_ADDED -> qsTileExistsStr
                        TilePinOutcome.UNAVAILABLE -> qsTileUnavailableStr
                        TilePinOutcome.DISMISSED -> null
                    }
                if (message != null) {
                    coroutineScope.showViperSnackbar(snackbarHostState, message)
                }
            }
        },
        onOpenDriverModule = onOpenDriverDownload,
        onSelectDriverAsset = onSelectDriverAsset,
        onStartDriverDownload = onStartDriverDownload,
        onSaveDownloadedDriver = onSaveDownloadedDriver,
        onOpenDownloadedDriver = onOpenDownloadedDriver,
        onRetryDriverDownload = onRetryDriverDownload,
        onCancelDriverDownload = onCancelDriverDownload,
        onDismissDriverDownload = onDismissDriverDownload,
        onRecheck = onRecheck,
        onSkip = onSkip,
        onFinish = onFinish,
        onBack = onBack,
    )
}

@Composable
fun SetupScreenContent(
    state: AppSetupState,
    isFirstRun: Boolean,
    driverDownloadState: DriverDownloadState = DriverDownloadState(),
    initialStepIndex: Int = 0,
    onGlobalModeChanged: (Boolean) -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onGlassStyleChanged: (ViperGlassStyle) -> Unit = {},
    onAutoCheckUpdatesChanged: (Boolean) -> Unit = {},
    onIncludeRcUpdatesChanged: (Boolean) -> Unit = {},
    onMasterEnabledChanged: (Boolean) -> Unit = {},
    onOpenAppFilter: () -> Unit = {},
    onOpenCloudPresets: () -> Unit = {},
    onImportPreset: () -> Unit = {},
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRequestQuickSettingsTile: () -> Unit = {},
    onOpenDriverModule: () -> Unit,
    onSelectDriverAsset: (String) -> Unit = {},
    onStartDriverDownload: () -> Unit = {},
    onSaveDownloadedDriver: (String, Uri, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onOpenDownloadedDriver: (String, String) -> Boolean = { _, _ -> false },
    onRetryDriverDownload: () -> Unit = {},
    onCancelDriverDownload: () -> Unit = {},
    onDismissDriverDownload: () -> Unit = {},
    onRecheck: () -> Unit,
    onResumeRecheck: () -> Unit = onRecheck,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentAppVersion = remember(context) { readAppVersionInfo(context).versionName }
    val shaderSupported = remember { isRuntimeShaderSupported() }

    val steps = remember(isFirstRun) { stepsForSetup(isFirstRun) }
    var currentStepIndex by rememberSaveable(isFirstRun) {
        mutableIntStateOf(initialStepIndex.coerceIn(0, steps.lastIndex))
    }
    val safeStepIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeStepIndex]
    val pagerState = rememberPagerState(initialPage = safeStepIndex) { steps.size }
    val stepListStates = steps.map { rememberLazyListState() }

    LaunchedEffect(safeStepIndex) {
        if (pagerState.currentPage != safeStepIndex) {
            pagerState.springAnimateToPage(safeStepIndex)
        }
    }

    val goToStep: (Int) -> Unit = { target ->
        currentStepIndex = target.coerceIn(0, steps.lastIndex)
    }

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled = !driverDownloadState.dialogOpen && (safeStepIndex > 0 || isFirstRun),
        onBackCompleted = {
            if (safeStepIndex > 0) {
                goToStep(safeStepIndex - 1)
            } else {
                onSkip()
            }
        },
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)

        ViperLayeredScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { contentBackdrop ->
                SetupTopStrip(
                    step = currentStep,
                    stepIndex = safeStepIndex,
                    stepCount = steps.size,
                    isFirstRun = isFirstRun,
                    listState = stepListStates[safeStepIndex],
                    contentBackdrop = contentBackdrop,
                    onBack = {
                        if (safeStepIndex > 0) {
                            goToStep(safeStepIndex - 1)
                        } else {
                            onBack()
                        }
                    },
                    onSkip = onSkip,
                    onRecheck = onRecheck,
                )
            },
            bottomBar = { _ ->
                SetupBottomBar(
                    step = currentStep,
                    stepIndex = safeStepIndex,
                    stepCount = steps.size,
                    isFirstRun = isFirstRun,
                    wideContent = isWideWindow && currentStep == SetupStep.System,
                    onSkip = onSkip,
                    onRecheck = onRecheck,
                    onPrevious = { goToStep(safeStepIndex - 1) },
                    onNext = { goToStep(safeStepIndex + 1) },
                    onFinish = onFinish,
                    onBack = onBack,
                )
            },
            overlay = { _ ->
                DriverDownloadDialogHost(
                    state = driverDownloadState,
                    driverStatus = state.driverStatus,
                    currentAppVersion = currentAppVersion,
                    onSelectAsset = onSelectDriverAsset,
                    onStartDownload = onStartDriverDownload,
                    onSaveToUri = onSaveDownloadedDriver,
                    onOpenWithManager = onOpenDownloadedDriver,
                    onRetry = onRetryDriverDownload,
                    onCancelDownload = onCancelDriverDownload,
                    onDismiss = onDismissDriverDownload,
                )
            },
        ) { paddingValues ->
            val layoutDirection = LocalLayoutDirection.current
            val stepContentPadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = false,
                overscrollEffect = null,
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                val pageStep = steps[pageIndex]
                val pageListState = stepListStates[pageIndex]
                SetupStepList(
                    listState = pageListState,
                    contentPadding = stepContentPadding,
                    wideTwoColumn = isWideWindow && pageStep == SetupStep.System,
                ) { wideTwoCol ->
                    when (pageStep) {
                        SetupStep.Welcome -> {
                            WelcomeStepContent()
                        }

                        SetupStep.Appearance -> {
                            AppearanceStepContent(
                                themeMode = state.themeMode,
                                blurEnabled = state.blurEnabled,
                                shaderSupported = shaderSupported,
                                onThemeModeChanged = onThemeModeChanged,
                                onBlurEnabledChanged = onBlurEnabledChanged,
                                glassStyle = state.glassStyle,
                                onGlassStyleChanged = onGlassStyleChanged,
                            )
                        }

                        SetupStep.Driver -> {
                            DriverStepContent(
                                state = state,
                                driverDownloadState = driverDownloadState,
                                onOpenDriverModule = onOpenDriverModule,
                            )
                        }

                        SetupStep.ProcessingMode -> {
                            ProcessingModeStepContent(
                                state = state,
                                onGlobalModeChanged = onGlobalModeChanged,
                                onOpenAppFilter = onOpenAppFilter,
                            )
                        }

                        SetupStep.System -> {
                            SystemStepContent(
                                state = state,
                                wideTwoColumn = wideTwoCol,
                                onRequestNotifications = onRequestNotifications,
                                onOpenBatterySettings = onOpenBatterySettings,
                                onAutoStartChanged = onAutoStartChanged,
                                onRequestQuickSettingsTile = onRequestQuickSettingsTile,
                                onAutoCheckUpdatesChanged = onAutoCheckUpdatesChanged,
                                onIncludeRcUpdatesChanged = onIncludeRcUpdatesChanged,
                            )
                        }

                        SetupStep.Ready -> {
                            ReadyStepContent(
                                state = state,
                                onMasterEnabledChanged = onMasterEnabledChanged,
                                onOpenCloudPresets = onOpenCloudPresets,
                                onImportPreset = onImportPreset,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupTopStrip(
    step: SetupStep,
    stepIndex: Int,
    stepCount: Int,
    isFirstRun: Boolean,
    listState: LazyListState,
    contentBackdrop: Backdrop?,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onRecheck: () -> Unit,
) {
    val blurEnabled = LocalViperBlurEnabled.current
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val isScrolled by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val blurAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "setupTopStripBlurAlpha",
    )
    val showBack = stepIndex > 0 || !isFirstRun
    val showRecheckAction =
        step == SetupStep.Driver || step == SetupStep.ProcessingMode || step == SetupStep.System
    val showSkipAction =
        isFirstRun &&
            step != SetupStep.Welcome &&
            !showRecheckAction &&
            stepIndex < stepCount - 1

    Box(modifier = Modifier.fillMaxWidth()) {
        if (isLiquidGlassSelected()) {
            val palette = LocalViperLiquidPalette.current
            if (blurAlpha > 0.01f) {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .viperLiquidSurface(
                                backdrop = LocalLiquidContentBackdrop.current,
                                shape = com.kyant.shapes.RoundedRectangle(0.dp),
                                surfaceColor = palette.barSurface.copy(alpha = palette.barSurface.alpha * blurAlpha),
                                fallbackColor = MiuixTheme.colorScheme.surface.copy(alpha = 0.94f * blurAlpha),
                                blurRadius = 12.dp * blurAlpha,
                                refractionHeight = if (blurAlpha > 0.25f) 8.dp * blurAlpha else 0.dp,
                                refractionAmount = if (blurAlpha > 0.25f) 14.dp * blurAlpha else 0.dp,
                                highlight = { null },
                                shadow = { null },
                            ),
                )
            }
        } else {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .background(MiuixTheme.colorScheme.surface),
            )
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .glassPanel(
                            backdrop = if (blurEnabled) contentBackdrop else null,
                            shape = GlassShape(UiDimens.None),
                            alpha = blurAlpha,
                            material = GlassMaterials.actionBarMask(isDark),
                            stroke = null,
                            shadow = null,
                            shading = false,
                            fallback = Modifier.background(MiuixTheme.colorScheme.surface),
                        ),
            )
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ).height(TopStripHeight)
                    .padding(horizontal = UiDimens.Standard),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (showBack) {
                    MiuixBackButton(onClick = onBack)
                }
            }

            StepProgressCapsules(
                stepIndex = stepIndex,
                stepCount = stepCount,
                modifier = Modifier.padding(horizontal = UiDimens.Medium),
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd,
            ) {
                when {
                    showRecheckAction -> {
                        ViperTopBarIconButton(
                            symbol = MiuixIcons.Symbol.Refresh,
                            contentDescription = stringResource(R.string.setup_recheck),
                            onClick = onRecheck,
                        )
                    }

                    showSkipAction -> {
                        TextButton(
                            text = stringResource(R.string.setup_skip),
                            onClick = onSkip,
                            colors = ButtonDefaults.textButtonColors(),
                            minHeight = UiDimens.MinTouchTarget,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepProgressCapsules(
    stepIndex: Int,
    stepCount: Int,
    modifier: Modifier = Modifier,
) {
    val stepDescription = stringResource(R.string.setup_step_indicator, stepIndex + 1, stepCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Compact),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier.semantics {
                contentDescription = stepDescription
                progressBarRangeInfo =
                    ProgressBarRangeInfo(
                        current = (stepIndex + 1).toFloat(),
                        range = 1f..stepCount.coerceAtLeast(1).toFloat(),
                    )
            },
    ) {
        for (i in 0 until stepCount) {
            val isActive = i == stepIndex
            val isCompleted = i < stepIndex
            val width by animateDpAsState(
                targetValue = if (isActive) CapsuleActiveWidth else CapsuleInactiveWidth,
                animationSpec = tween(durationMillis = 220),
                label = "stepCapsuleWidth",
            )
            val color =
                when {
                    isActive -> MiuixTheme.colorScheme.primary
                    isCompleted -> MiuixTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else -> MiuixTheme.colorScheme.surfaceContainerHighest
                }
            Box(
                modifier =
                    Modifier
                        .size(width = width, height = CapsuleHeight)
                        .squircleSurface(
                            color = color,
                            cornerRadius = CapsuleHeight / 2,
                        ),
            )
        }
    }
}

@Composable
private fun SetupBottomBar(
    step: SetupStep,
    stepIndex: Int,
    stepCount: Int,
    isFirstRun: Boolean,
    wideContent: Boolean,
    onSkip: () -> Unit,
    onRecheck: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val isLastStep = stepIndex == stepCount - 1
    ViperGlassBottomBar {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (wideContent) SetupBottomWideMaxWidth else SetupBottomMaxWidth)
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    step == SetupStep.Welcome -> {
                        SetupActionButton(
                            text = stringResource(R.string.setup_skip),
                            onClick = onSkip,
                            colors = ButtonDefaults.buttonColors(),
                            modifier = Modifier.weight(1f),
                        )
                        SetupActionButton(
                            text = stringResource(R.string.setup_get_started),
                            trailingSymbol = MiuixIcons.Symbol.Next,
                            onClick = onNext,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.weight(1.3f),
                        )
                    }

                    isLastStep -> {
                        SetupActionButton(
                            text = stringResource(R.string.setup_previous),
                            onClick = onPrevious,
                            colors = ButtonDefaults.buttonColors(),
                            modifier = Modifier.weight(1f),
                        )
                        SetupActionButton(
                            text = stringResource(if (isFirstRun) R.string.setup_start_using else R.string.setup_done),
                            onClick = onFinish,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.weight(1.2f),
                        )
                    }

                    else -> {
                        val secondaryText =
                            when {
                                stepIndex > 0 -> stringResource(R.string.setup_previous)
                                isFirstRun -> stringResource(R.string.setup_skip)
                                else -> stringResource(R.string.action_close)
                            }
                        val secondaryAction =
                            when {
                                stepIndex > 0 -> onPrevious
                                isFirstRun -> onSkip
                                else -> onBack
                            }
                        SetupActionButton(
                            text = secondaryText,
                            onClick = secondaryAction,
                            colors = ButtonDefaults.buttonColors(),
                            modifier = Modifier.weight(1f),
                        )
                        SetupActionButton(
                            text = stringResource(R.string.setup_next),
                            trailingSymbol = MiuixIcons.Symbol.Next,
                            onClick = onNext,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupActionButton(
    text: String,
    onClick: () -> Unit,
    colors: ButtonColors,
    modifier: Modifier = Modifier,
    trailingSymbol: VariableSymbol? = null,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    if (isLiquidGlassSelected()) {
        val palette = LocalViperLiquidPalette.current
        val isPrimary = colors.containerColor == MiuixTheme.colorScheme.primary
        val tint = if (isPrimary) palette.accent else Color.Unspecified
        val textColor = if (isPrimary) palette.onAccent else MiuixTheme.colorScheme.onSurface
        ViperLiquidButton(
            onClick = onClick,
            backdrop = LocalLiquidContentBackdrop.current,
            tint = tint,
            modifier = modifier.defaultMinSize(minHeight = UiDimens.MinTouchTarget),
        ) {
            Text(
                text = text,
                color = textColor,
                style = MiuixTheme.textStyles.button,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingSymbol != null) {
                Spacer(modifier = Modifier.width(UiDimens.XSmall))
                Symbol(
                    symbol = trailingSymbol,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = textColor,
                    modifier =
                        Modifier
                            .size(UiDimens.IconSmall)
                            .graphicsLayer {
                                if (isRtl) scaleX = -1f
                            },
                )
            }
        }
        return
    }
    Button(
        onClick = onClick,
        colors = colors,
        insideMargin =
            PaddingValues(
                horizontal = UiDimens.Large,
                vertical = ButtonDefaults.InsideMargin.calculateTopPadding(),
            ),
        modifier = modifier.defaultMinSize(minHeight = UiDimens.MinTouchTarget),
    ) {
        Text(
            text = text,
            color = colors.contentColor,
            style = MiuixTheme.textStyles.button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingSymbol != null) {
            Spacer(modifier = Modifier.width(UiDimens.XSmall))
            Symbol(
                symbol = trailingSymbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = colors.contentColor,
                modifier =
                    Modifier
                        .size(UiDimens.IconSmall)
                        .graphicsLayer {
                            if (isRtl) scaleX = -1f
                        },
            )
        }
    }
}
