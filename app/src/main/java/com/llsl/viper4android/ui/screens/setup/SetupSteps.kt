package com.llsl.viper4android.ui.screens.setup

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.components.ViperGlassDropdownPreference
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.BatteryPowerSavingMode
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal enum class SetupStep {
    Welcome,
    Appearance,
    Driver,
    ProcessingMode,
    System,
    Ready,
}

internal fun stepsForSetup(isFirstRun: Boolean): List<SetupStep> =
    if (isFirstRun) {
        SetupStep.entries
    } else {
        SetupStep.entries.filter { it != SetupStep.Welcome }
    }

private val SetupMaxContentWidth = 560.dp
private val SetupWideMaxContentWidth = 840.dp
private val SetupHeroIconBoxSize = 60.dp
private val SetupHeroIconSize = 30.dp
private val SetupHeroCornerRadius = 18.dp
private val SetupHeroBottomSpacing = 28.dp

@Composable
internal fun SetupStepList(
    listState: LazyListState,
    contentPadding: PaddingValues,
    wideTwoColumn: Boolean = false,
    content: @Composable (isWideTwoColumn: Boolean) -> Unit,
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical(),
    ) {
        item(key = "step_content", contentType = "step_content") {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(
                            max = if (wideTwoColumn) SetupWideMaxContentWidth else SetupMaxContentWidth,
                        ),
            ) {
                content(wideTwoColumn)
            }
        }
    }
}

@Composable
internal fun SetupHeroHeader(
    symbol: VariableSymbol,
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    centered: Boolean = false,
    tint: Color = MiuixTheme.colorScheme.primary,
    containerColor: Color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        horizontalAlignment = alignment,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = UiDimens.Large, bottom = SetupHeroBottomSpacing),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(SetupHeroIconBoxSize)
                    .squircleSurface(
                        color = containerColor,
                        cornerRadius = SetupHeroCornerRadius,
                    ),
        ) {
            Symbol(
                symbol = symbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = tint,
                modifier = Modifier.size(SetupHeroIconSize),
            )
        }
        Spacer(modifier = Modifier.height(UiDimens.Standard))
        Text(
            text = stringResource(titleRes),
            style = MiuixTheme.textStyles.title1,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurface,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(UiDimens.Medium))
        Text(
            text = stringResource(subtitleRes),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun WelcomeStepContent() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SetupHeroHeader(
            symbol = MiuixIcons.Symbol.SoundWave,
            titleRes = R.string.setup_welcome_title,
            subtitleRes = R.string.setup_welcome_subtitle,
            centered = true,
        )
        DialogCard {
            WelcomeHighlightRow(
                symbol = MiuixIcons.Symbol.Theme,
                title = stringResource(R.string.setup_welcome_item_appearance),
                summary = stringResource(R.string.setup_welcome_item_appearance_desc),
            )
            RowDivider()
            WelcomeHighlightRow(
                symbol = MiuixIcons.Symbol.Tune,
                title = stringResource(R.string.setup_welcome_item_driver),
                summary = stringResource(R.string.setup_welcome_item_driver_desc),
            )
            RowDivider()
            WelcomeHighlightRow(
                symbol = MiuixIcons.Symbol.SecurityStatus,
                title = stringResource(R.string.setup_welcome_item_routing),
                summary = stringResource(R.string.setup_welcome_item_routing_desc),
            )
        }
    }
}

@Composable
private fun WelcomeHighlightRow(
    symbol: VariableSymbol,
    title: String,
    summary: String,
) {
    BasicComponent(
        title = title,
        summary = summary,
        startAction = {
            Symbol(
                symbol = symbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiDimens.IconLarge),
            )
        },
    )
}

@Composable
internal fun AppearanceStepContent(
    themeMode: ViperThemeMode,
    dynamicColorEnabled: Boolean,
    dynamicColorSupported: Boolean,
    glassStyle: ViperGlassStyle,
    shaderSupported: Boolean,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onGlassStyleChanged: (ViperGlassStyle) -> Unit,
) {
    val themeModes = ViperThemeMode.entries
    val glassStyles = ViperGlassStyle.entries
    val glassStyleLabels = glassStyles.map { stringResource(it.labelRes) }
    val backdrop = LocalViperBackdrop.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SetupHeroHeader(
            symbol = MiuixIcons.Symbol.Theme,
            titleRes = R.string.setup_appearance_hero_title,
            subtitleRes = R.string.setup_appearance_hero_desc,
        )
        DialogSectionLabel(
            label = stringResource(R.string.settings_theme_mode),
            modifier = Modifier,
        )
        DialogCard(modifier = Modifier.selectableGroup()) {
            themeModes.forEachIndexed { index, mode ->
                RadioButtonPreference(
                    title = stringResource(mode.labelRes),
                    selected = mode == themeMode,
                    radioButtonLocation = RadioButtonLocation.End,
                    onClick = { onThemeModeChanged(mode) },
                )
                if (index != themeModes.lastIndex) {
                    RowDivider()
                }
            }
        }
        Spacer(modifier = Modifier.height(UiDimens.Large))
        DialogCard {
            ToggleRow(
                label = stringResource(R.string.settings_dynamic_color),
                subtitle =
                    stringResource(
                        if (dynamicColorSupported) {
                            R.string.settings_dynamic_color_desc
                        } else {
                            R.string.settings_dynamic_color_unsupported
                        },
                    ),
                checked = dynamicColorEnabled && dynamicColorSupported,
                enabled = dynamicColorSupported,
                onCheckedChange = onDynamicColorChanged,
            )
            RowDivider()
            ViperGlassDropdownPreference(
                items = glassStyleLabels,
                selectedIndex =
                    glassStyles
                        .indexOf(if (shaderSupported) glassStyle else ViperGlassStyle.Off)
                        .coerceAtLeast(0),
                title = stringResource(R.string.settings_glass_style),
                summary =
                    stringResource(
                        if (shaderSupported) glassStyle.descRes else R.string.settings_blur_unsupported,
                    ),
                enabled = shaderSupported,
                backdrop = backdrop,
                onSelectedIndexChange = { index ->
                    glassStyles.getOrNull(index)?.let(onGlassStyleChanged)
                },
            )
        }
    }
}

@Composable
internal fun DriverStepContent(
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

    Column(modifier = Modifier.fillMaxWidth()) {
        SetupHeroHeader(
            symbol = MiuixIcons.Symbol.Tune,
            titleRes = R.string.setup_driver_hero_title,
            subtitleRes = R.string.setup_driver_hero_desc,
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
                    leadingSymbol = MiuixIcons.Symbol.Download,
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
                    leadingSymbol = MiuixIcons.Symbol.Download,
                    statusColor = MiuixTheme.colorScheme.primary,
                    onClick = onOpenDriverModule,
                )
            }
        }
        Spacer(modifier = Modifier.height(UiDimens.Standard))
        Text(
            text = stringResource(R.string.setup_driver_reboot_note),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = UiDimens.Standard),
        )
    }
}

@Composable
internal fun ProcessingModeStepContent(
    state: AppSetupState,
    onGlobalModeChanged: (Boolean) -> Unit,
    onOpenAppFilter: () -> Unit,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    val accessSummary =
        when {
            state.isSystemPrivileged -> stringResource(R.string.setup_access_privileged)
            state.checkingRoot -> stringResource(R.string.setup_checking_root)
            state.rootAvailable == true -> stringResource(R.string.setup_access_root)
            else -> stringResource(R.string.setup_access_unavailable)
        }
    val isIncludeMode = state.appFilterMode == ViperRepository.FILTER_MODE_INCLUDE
    val filterSummary =
        when {
            state.globalModeEnabled -> stringResource(R.string.setup_per_app_filter_global_hint)
            isIncludeMode -> stringResource(R.string.per_app_filter_include_summary, state.includedAppsCount)
            else -> stringResource(R.string.per_app_filter_exclude_summary, state.excludedAppsCount)
        }

    Column(modifier = Modifier.fillMaxWidth()) {
        SetupHeroHeader(
            symbol = MiuixIcons.Symbol.Filter,
            titleRes = R.string.setup_mode_hero_title,
            subtitleRes = R.string.setup_mode_hero_desc,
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
            RowDivider()
            NavRow(
                label = stringResource(R.string.settings_per_app_filter),
                subtitle = filterSummary,
                leadingSymbol = MiuixIcons.Symbol.Filter,
                enabled = !state.globalModeEnabled,
                onClick = onOpenAppFilter,
            )
        }
    }
}

@Composable
internal fun SystemStepContent(
    state: AppSetupState,
    wideTwoColumn: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onRequestQuickSettingsTile: () -> Unit,
    onAutoCheckUpdatesChanged: (Boolean) -> Unit,
    onIncludeRcUpdatesChanged: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SetupHeroHeader(
            symbol = MiuixIcons.Symbol.SecurityStatus,
            titleRes = R.string.setup_system_hero_title,
            subtitleRes = R.string.setup_system_hero_desc,
        )
        if (wideTwoColumn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SystemPermissionsCard(
                        state = state,
                        onRequestNotifications = onRequestNotifications,
                        onOpenBatterySettings = onOpenBatterySettings,
                        onAutoStartChanged = onAutoStartChanged,
                        onRequestQuickSettingsTile = onRequestQuickSettingsTile,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    UpdatesCard(
                        state = state,
                        onAutoCheckUpdatesChanged = onAutoCheckUpdatesChanged,
                        onIncludeRcUpdatesChanged = onIncludeRcUpdatesChanged,
                    )
                }
            }
        } else {
            SystemPermissionsCard(
                state = state,
                onRequestNotifications = onRequestNotifications,
                onOpenBatterySettings = onOpenBatterySettings,
                onAutoStartChanged = onAutoStartChanged,
                onRequestQuickSettingsTile = onRequestQuickSettingsTile,
            )
            Spacer(modifier = Modifier.height(UiDimens.Large))
            UpdatesCard(
                state = state,
                onAutoCheckUpdatesChanged = onAutoCheckUpdatesChanged,
                onIncludeRcUpdatesChanged = onIncludeRcUpdatesChanged,
            )
        }
    }
}

@Composable
private fun SystemPermissionsCard(
    state: AppSetupState,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onRequestQuickSettingsTile: () -> Unit,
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
            onClick = if (state.ignoringBatteryOptimizations) null else onOpenBatterySettings,
        )
        RowDivider()
        ToggleRow(
            label = stringResource(R.string.settings_auto_start),
            subtitle = stringResource(R.string.settings_auto_start_desc),
            checked = state.autoStartEnabled,
            onCheckedChange = onAutoStartChanged,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RowDivider()
            NavRow(
                label = stringResource(R.string.setup_qs_tile),
                subtitle = stringResource(R.string.setup_qs_tile_desc),
                leadingSymbol = MiuixIcons.Symbol.Power,
                onClick = onRequestQuickSettingsTile,
            )
        }
    }
}

@Composable
private fun UpdatesCard(
    state: AppSetupState,
    onAutoCheckUpdatesChanged: (Boolean) -> Unit,
    onIncludeRcUpdatesChanged: (Boolean) -> Unit,
) {
    DialogSectionLabel(
        label = stringResource(R.string.about_updates_section),
        modifier = Modifier,
    )
    DialogCard {
        ToggleRow(
            label = stringResource(R.string.settings_auto_check_updates),
            subtitle = stringResource(R.string.settings_auto_check_updates_desc),
            checked = state.autoCheckUpdates,
            onCheckedChange = onAutoCheckUpdatesChanged,
        )
        RowDivider()
        ToggleRow(
            label = stringResource(R.string.settings_include_rc_updates),
            subtitle = stringResource(R.string.settings_include_rc_updates_desc),
            checked = state.includeRcUpdates,
            onCheckedChange = onIncludeRcUpdatesChanged,
        )
    }
}

@Composable
internal fun ReadyStepContent(
    state: AppSetupState,
    onMasterEnabledChanged: (Boolean) -> Unit,
    onOpenCloudPresets: () -> Unit,
    onImportPreset: () -> Unit,
) {
    val semanticColors = ViperThemeTokens.semanticColors
    val cloudSubtitle =
        if (state.presetsCount > 0) {
            stringResource(R.string.setup_cloud_presets_count_desc, state.presetsCount)
        } else {
            stringResource(R.string.setup_cloud_presets_desc)
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SetupHeroHeader(
            symbol = MiuixIcons.Symbol.Ok,
            titleRes = R.string.setup_ready_hero_title,
            subtitleRes = R.string.setup_ready_hero_desc,
            centered = true,
            tint = semanticColors.statusActiveGreen,
            containerColor = semanticColors.statusActiveGreen.copy(alpha = 0.14f),
        )
        DialogSectionLabel(
            label = stringResource(R.string.setup_presets_section),
            modifier = Modifier.fillMaxWidth(),
        )
        DialogCard {
            ToggleRow(
                label = stringResource(R.string.setup_enable_master),
                subtitle =
                    stringResource(
                        if (state.driverStatus.installed) {
                            R.string.setup_enable_master_desc
                        } else {
                            R.string.setup_enable_master_requires_driver
                        },
                    ),
                checked = state.masterEnabled && state.driverStatus.installed,
                enabled = state.driverStatus.installed,
                onCheckedChange = onMasterEnabledChanged,
            )
            RowDivider()
            NavRow(
                label = stringResource(R.string.setup_cloud_presets),
                subtitle = cloudSubtitle,
                leadingSymbol = MiuixIcons.Symbol.CloudFill,
                onClick = onOpenCloudPresets,
            )
            RowDivider()
            NavRow(
                label = stringResource(R.string.settings_import_preset),
                subtitle = stringResource(R.string.setup_import_preset_desc),
                leadingSymbol = MiuixIcons.Symbol.Import,
                onClick = onImportPreset,
            )
        }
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
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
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
