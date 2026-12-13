package com.llsl.viper4android.ui.screens.setup

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.screens.settings.readAppVersionInfo
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.BatteryPowerSavingMode
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.FileDownloads
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SetupScreen(
    state: AppSetupState,
    isFirstRun: Boolean,
    driverDownloadState: DriverDownloadState = DriverDownloadState(),
    onGlobalModeChanged: (Boolean) -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onOpenDriverDownload: () -> Unit = {},
    onSelectDriverAsset: (String) -> Unit = {},
    onStartDriverDownload: () -> Unit = {},
    onSaveDownloadedDriver: (String, Uri, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onOpenDownloadedDriver: (String, String) -> Boolean = { _, _ -> false },
    onRetryDriverDownload: () -> Unit = {},
    onCancelDriverDownload: () -> Unit = {},
    onDismissDriverDownload: () -> Unit = {},
    onRecheck: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current
    val settingsOpenFailedStr = stringResource(R.string.setup_settings_open_failed)

    var notificationPromptAttempted by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) {
            onRecheck()
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRecheck()
    }

    val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navBackState,
        isBackEnabled = isFirstRun && !driverDownloadState.dialogOpen,
        onBackCompleted = onSkip,
    )

    SetupScreenContent(
        state = state,
        isFirstRun = isFirstRun,
        driverDownloadState = driverDownloadState,
        onGlobalModeChanged = onGlobalModeChanged,
        onAutoStartChanged = onAutoStartChanged,
        onThemeModeChanged = onThemeModeChanged,
        onBlurEnabledChanged = onBlurEnabledChanged,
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
    onGlobalModeChanged: (Boolean) -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenDriverModule: () -> Unit,
    onSelectDriverAsset: (String) -> Unit = {},
    onStartDriverDownload: () -> Unit = {},
    onSaveDownloadedDriver: (String, Uri, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onOpenDownloadedDriver: (String, String) -> Boolean = { _, _ -> false },
    onRetryDriverDownload: () -> Unit = {},
    onCancelDriverDownload: () -> Unit = {},
    onDismissDriverDownload: () -> Unit = {},
    onRecheck: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    val currentAppVersion = remember(context) { readAppVersionInfo(context).versionName }
    val shaderSupported = remember { isRuntimeShaderSupported() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)

        ViperGlassScaffold(
            title = stringResource(R.string.setup_title),
            subtitle = if (isFirstRun) stringResource(R.string.setup_subtitle_first_run) else "",
            expandable = !isWideWindow,
            isContentScrolled = listState.canScrollBackward,
            navigationIcon =
                if (!isFirstRun) {
                    { MiuixBackButton(onClick = onBack) }
                } else {
                    {}
                },
            actions = {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Refresh,
                    contentDescription = stringResource(R.string.setup_recheck),
                    onClick = onRecheck,
                )
            },
            bottomBar = {
                SetupBottomBar(
                    isFirstRun = isFirstRun,
                    onRecheck = onRecheck,
                    onSkip = onSkip,
                    onFinish = onFinish,
                )
            },
            dialogs = {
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
        ) { paddingValues, scrollModifier ->
            val layoutDirection = LocalLayoutDirection.current
            val contentPadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )

            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = null,
                modifier = scrollModifier,
            ) {
                if (isWideWindow) {
                    item(key = "setup_wide_grid", contentType = "setup_wide_grid") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                DriverSection(
                                    state = state,
                                    driverDownloadState = driverDownloadState,
                                    onOpenDriverModule = onOpenDriverModule,
                                )
                                Spacer(modifier = Modifier.height(UiDimens.Large))
                                ProcessingModeSection(
                                    state = state,
                                    onGlobalModeChanged = onGlobalModeChanged,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                PermissionsSection(
                                    state = state,
                                    onRequestNotifications = onRequestNotifications,
                                    onOpenBatterySettings = onOpenBatterySettings,
                                    onAutoStartChanged = onAutoStartChanged,
                                )
                                Spacer(modifier = Modifier.height(UiDimens.Large))
                                AppearanceSection(
                                    themeMode = state.themeMode,
                                    blurEnabled = state.blurEnabled,
                                    shaderSupported = shaderSupported,
                                    onThemeModeChanged = onThemeModeChanged,
                                    onBlurEnabledChanged = onBlurEnabledChanged,
                                )
                            }
                        }
                    }
                } else {
                    item(key = "setup_driver", contentType = "driver_section") {
                        DriverSection(
                            state = state,
                            driverDownloadState = driverDownloadState,
                            onOpenDriverModule = onOpenDriverModule,
                        )
                    }
                    item(key = "setup_mode", contentType = "mode_section") {
                        Spacer(modifier = Modifier.height(UiDimens.Large))
                        ProcessingModeSection(
                            state = state,
                            onGlobalModeChanged = onGlobalModeChanged,
                        )
                    }
                    item(key = "setup_permissions", contentType = "permissions_section") {
                        Spacer(modifier = Modifier.height(UiDimens.Large))
                        PermissionsSection(
                            state = state,
                            onRequestNotifications = onRequestNotifications,
                            onOpenBatterySettings = onOpenBatterySettings,
                            onAutoStartChanged = onAutoStartChanged,
                        )
                    }
                    item(key = "setup_appearance", contentType = "appearance_section") {
                        Spacer(modifier = Modifier.height(UiDimens.Large))
                        AppearanceSection(
                            themeMode = state.themeMode,
                            blurEnabled = state.blurEnabled,
                            shaderSupported = shaderSupported,
                            onThemeModeChanged = onThemeModeChanged,
                            onBlurEnabledChanged = onBlurEnabledChanged,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupBottomBar(
    isFirstRun: Boolean,
    onRecheck: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    ViperGlassBottomBar {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
            horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SetupActionButton(
                text = stringResource(if (isFirstRun) R.string.setup_skip else R.string.setup_recheck),
                onClick = if (isFirstRun) onSkip else onRecheck,
                colors = ButtonDefaults.buttonColors(),
                modifier = Modifier.weight(1f),
            )
            SetupActionButton(
                text = stringResource(if (isFirstRun) R.string.setup_finish else R.string.setup_done),
                onClick = onFinish,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SetupActionButton(
    text: String,
    onClick: () -> Unit,
    colors: ButtonColors,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        colors = colors,
        insideMargin =
            PaddingValues(
                horizontal = UiDimens.Large,
                vertical = ButtonDefaults.InsideMargin.calculateTopPadding(),
            ),
        modifier = modifier,
    ) {
        Text(
            text = text,
            color = colors.contentColor,
            style = MiuixTheme.textStyles.button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DriverSection(
    state: AppSetupState,
    driverDownloadState: DriverDownloadState,
    onOpenDriverModule: () -> Unit,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    val driverUpdateAvailable =
        driverDownloadState.isUpdateFor(
            installed = state.driverStatus.installed,
            installedVersionName = state.driverStatus.versionName,
        )
    val latestTag = driverDownloadState.release?.tagName
    val driverSummary =
        when {
            !state.driverStatus.probed -> {
                stringResource(R.string.setup_checking_driver)
            }

            state.driverStatus.installed -> {
                listOf(state.driverStatus.versionName, state.driverStatus.architecture)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifEmpty { stringResource(R.string.setup_status_installed) }
            }

            else -> {
                stringResource(R.string.driver_not_found)
            }
        }

    DialogSectionLabel(
        label = stringResource(R.string.setup_driver_section),
        modifier = Modifier,
    )
    DialogCard {
        BasicComponent(
            title = stringResource(R.string.setup_driver_status),
            summary = driverSummary,
            endActions = {
                when {
                    !state.driverStatus.probed -> {
                        InfiniteProgressIndicator()
                    }

                    state.driverStatus.installed -> {
                        ViperCompactTag(
                            text = stringResource(R.string.setup_status_installed),
                            containerColor = semanticColors.statusActiveGreen.copy(alpha = 0.14f),
                            contentColor = semanticColors.statusActiveGreen,
                            leadingSymbol = MiuixIcons.Symbol.Ok,
                        )
                    }

                    else -> {
                        ViperCompactTag(
                            text = stringResource(R.string.setup_status_missing),
                            containerColor = MiuixTheme.colorScheme.errorContainer,
                            contentColor = MiuixTheme.colorScheme.onErrorContainer,
                            leadingSymbol = MiuixIcons.Symbol.Error1,
                        )
                    }
                }
            },
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.setup_hal_backend),
            value =
                stringResource(
                    if (state.aidlModeEnabled) R.string.about_backend_aidl else R.string.about_backend_legacy,
                ),
        )
        if (state.driverStatus.probed && !state.driverStatus.installed) {
            RowDivider()
            NavRow(
                label = stringResource(R.string.setup_get_driver_module),
                subtitle =
                    if (latestTag != null) {
                        stringResource(R.string.setup_driver_download_tag_hint, latestTag)
                    } else {
                        stringResource(R.string.setup_driver_download_hint)
                    },
                leadingSymbol = MiuixIcons.Symbol.FileDownloads,
                onClick = onOpenDriverModule,
            )
        } else if (driverUpdateAvailable && latestTag != null) {
            RowDivider()
            NavRow(
                label = stringResource(R.string.setup_driver_update_title),
                subtitle =
                    stringResource(
                        R.string.setup_driver_update_hint,
                        latestTag,
                        state.driverStatus.versionName.ifBlank { "-" },
                    ),
                leadingSymbol = MiuixIcons.Symbol.FileDownloads,
                statusColor = MiuixTheme.colorScheme.primary,
                onClick = onOpenDriverModule,
            )
        }
    }
}

@Composable
private fun ProcessingModeSection(
    state: AppSetupState,
    onGlobalModeChanged: (Boolean) -> Unit,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    val accessSummary =
        when {
            state.isSystemPrivileged -> stringResource(R.string.setup_access_privileged)
            state.checkingRoot -> stringResource(R.string.setup_checking_root)
            state.rootAvailable == true -> stringResource(R.string.setup_access_root)
            else -> stringResource(R.string.setup_access_unavailable)
        }

    DialogSectionLabel(
        label = stringResource(R.string.setup_mode_section),
        modifier = Modifier,
    )
    DialogCard(modifier = Modifier.selectableGroup()) {
        BasicComponent(
            title = stringResource(R.string.setup_privileged_access),
            summary = accessSummary,
            endActions = {
                if (state.checkingRoot && !state.isSystemPrivileged) {
                    InfiniteProgressIndicator()
                } else if (state.hasPerAppAccess) {
                    ViperCompactTag(
                        text = stringResource(R.string.setup_status_ready),
                        containerColor = semanticColors.statusActiveGreen.copy(alpha = 0.14f),
                        contentColor = semanticColors.statusActiveGreen,
                        leadingSymbol = MiuixIcons.Symbol.Ok,
                    )
                } else {
                    ViperCompactTag(
                        text = stringResource(R.string.setup_status_global_only),
                        containerColor = semanticColors.logLevelWarn.copy(alpha = 0.14f),
                        contentColor = semanticColors.logLevelWarn,
                        leadingSymbol = MiuixIcons.Symbol.Info,
                    )
                }
            },
        )
        RowDivider()
        RadioButtonPreference(
            title = stringResource(R.string.setup_mode_per_app),
            summary =
                stringResource(
                    if (state.hasPerAppAccess) {
                        R.string.setup_mode_per_app_desc
                    } else {
                        R.string.setup_mode_per_app_missing_desc
                    },
                ),
            selected = !state.globalModeEnabled,
            radioButtonLocation = RadioButtonLocation.End,
            onClick = { onGlobalModeChanged(false) },
        )
        RowDivider()
        RadioButtonPreference(
            title = stringResource(R.string.settings_global_mode),
            summary = stringResource(R.string.setup_mode_global_desc),
            selected = state.globalModeEnabled,
            radioButtonLocation = RadioButtonLocation.End,
            onClick = { onGlobalModeChanged(true) },
        )
    }
}

@Composable
private fun PermissionsSection(
    state: AppSetupState,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
) {
    val semanticColors = ViperThemeTokens.semanticColors

    DialogSectionLabel(
        label = stringResource(R.string.setup_permissions_section),
        modifier = Modifier,
    )
    DialogCard {
        PermissionStatusRow(
            symbol = MiuixIcons.Symbol.Notifications,
            title = stringResource(R.string.setup_notifications),
            summary = stringResource(R.string.setup_notifications_desc),
            badgeText =
                stringResource(
                    if (state.notificationsGranted) R.string.setup_status_granted else R.string.setup_status_needed,
                ),
            granted = state.notificationsGranted,
            activeGreen = semanticColors.statusActiveGreen,
            warningAmber = semanticColors.logLevelWarn,
            onClick = if (state.notificationsGranted) null else onRequestNotifications,
        )
        RowDivider()
        PermissionStatusRow(
            symbol = MiuixIcons.Symbol.BatteryPowerSavingMode,
            title = stringResource(R.string.setup_battery_optimization),
            summary = stringResource(R.string.setup_battery_optimization_desc),
            badgeText =
                stringResource(
                    if (state.ignoringBatteryOptimizations) {
                        R.string.setup_status_unrestricted
                    } else {
                        R.string.setup_status_restricted
                    },
                ),
            granted = state.ignoringBatteryOptimizations,
            activeGreen = semanticColors.statusActiveGreen,
            warningAmber = semanticColors.logLevelWarn,
            onClick = onOpenBatterySettings,
        )
        RowDivider()
        ToggleRow(
            label = stringResource(R.string.settings_auto_start),
            subtitle = stringResource(R.string.settings_auto_start_desc),
            checked = state.autoStartEnabled,
            onCheckedChange = onAutoStartChanged,
        )
    }
}

@Composable
private fun PermissionStatusRow(
    symbol: VariableSymbol,
    title: String,
    summary: String,
    badgeText: String,
    granted: Boolean,
    activeGreen: Color,
    warningAmber: Color,
    onClick: (() -> Unit)?,
) {
    BasicComponent(
        title = title,
        summary = summary,
        startAction = {
            Symbol(
                symbol = symbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = if (granted) activeGreen else warningAmber,
                modifier = Modifier.size(UiDimens.IconLarge),
            )
        },
        endActions = {
            ViperCompactTag(
                text = badgeText,
                containerColor = (if (granted) activeGreen else warningAmber).copy(alpha = 0.14f),
                contentColor = if (granted) activeGreen else warningAmber,
                leadingSymbol = if (granted) MiuixIcons.Symbol.Ok else MiuixIcons.Symbol.Info,
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun AppearanceSection(
    themeMode: ViperThemeMode,
    blurEnabled: Boolean,
    shaderSupported: Boolean,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
) {
    val themeModes = ViperThemeMode.entries
    val themeModeLabels = themeModes.map { stringResource(it.labelRes) }
    val backdrop = LocalViperBackdrop.current

    DialogSectionLabel(
        label = stringResource(R.string.settings_appearance_section),
        modifier = Modifier,
    )
    DialogCard {
        GlassDropdownPreference(
            items = themeModeLabels,
            selectedIndex = themeModes.indexOf(themeMode).coerceAtLeast(0),
            title = stringResource(R.string.settings_theme_mode),
            backdrop = backdrop,
            onSelectedIndexChange = { index ->
                themeModes.getOrNull(index)?.let(onThemeModeChanged)
            },
        )
        RowDivider()
        ToggleRow(
            label = stringResource(R.string.settings_blur_enabled),
            subtitle =
                stringResource(
                    if (shaderSupported) R.string.settings_blur_enabled_desc else R.string.settings_blur_unsupported,
                ),
            checked = blurEnabled && shaderSupported,
            enabled = shaderSupported,
            onCheckedChange = onBlurEnabledChanged,
        )
    }
}
