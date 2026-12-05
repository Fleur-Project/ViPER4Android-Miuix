package com.llsl.viper4android.ui.screens.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.ui.components.ActionRow
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.IndicatorInfoRow
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.main.UpdateState
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import com.llsl.viper4android.utils.ReleaseInfo
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun SettingsScreen(
    autoStartEnabled: Boolean,
    globalModeEnabled: Boolean,
    appFilterMode: String,
    excludedAppsCount: Int,
    includedAppsCount: Int,
    aidlModeActive: Boolean,
    debugModeEnabled: Boolean,
    driverStatus: DriverStatus,
    appVersionName: String,
    updateState: UpdateState,
    onAutoStartChanged: (Boolean) -> Unit,
    onGlobalModeChanged: (Boolean) -> Unit,
    onOpenAppFilter: () -> Unit,
    onImportPreset: () -> Unit,
    onImportKernel: () -> Unit,
    onDebugUnlocked: () -> Unit,
    onImportVdc: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadInstallUpdate: (ReleaseInfo, () -> Unit) -> Unit,
    onDismissUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tapCount = remember { mutableIntStateOf(0) }
    val debugModeEnabledStr = stringResource(R.string.debug_mode_enabled)
    val debugAlreadyEnabledStr = stringResource(R.string.debug_already_enabled)
    val updateCheckingStr = stringResource(R.string.update_checking)
    val updateNoApkStr = stringResource(R.string.update_no_apk_asset)
    val updateCheckFailedFmt = stringResource(R.string.update_check_failed)
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    LaunchedEffect(updateState.checking) {
        if (updateState.checking) {
            Toast.makeText(context, updateCheckingStr, Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(updateState.error) {
        val err = updateState.error
        if (err != null) {
            Toast.makeText(context, updateCheckFailedFmt.format(err), Toast.LENGTH_LONG).show()
            onDismissUpdate()
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.menu_settings),
                navigationIcon = { MiuixBackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = UiDimens.Standard,
                    end = UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                ),
            modifier =
                Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .scrollEndHaptic(),
        ) {
            item {
                DialogSectionLabel(label = stringResource(R.string.settings_general_section))
                DialogCard {
                    ToggleRow(
                        label = stringResource(R.string.settings_auto_start),
                        subtitle = stringResource(R.string.settings_auto_start_desc),
                        checked = autoStartEnabled,
                        onCheckedChange = onAutoStartChanged,
                    )
                    RowDivider()
                    ToggleRow(
                        label = stringResource(R.string.settings_global_mode),
                        subtitle = stringResource(R.string.settings_global_mode_desc),
                        checked = globalModeEnabled,
                        onCheckedChange = onGlobalModeChanged,
                    )
                    if (!globalModeEnabled) {
                        RowDivider()
                        val isIncludeMode = appFilterMode == ViperRepository.FILTER_MODE_INCLUDE
                        NavRow(
                            label = stringResource(R.string.settings_per_app_filter),
                            subtitle =
                                if (isIncludeMode) {
                                    stringResource(R.string.settings_app_filter_include_summary, includedAppsCount)
                                } else {
                                    stringResource(R.string.settings_app_filter_exclude_summary, excludedAppsCount)
                                },
                            onClick = onOpenAppFilter,
                        )
                    }
                }
            }

            item {
                DialogSectionLabel(label = stringResource(R.string.settings_files_section))
                DialogCard {
                    ActionRow(
                        label = stringResource(R.string.settings_import_preset),
                        subtitle = stringResource(R.string.settings_import_preset_desc),
                        onClick = onImportPreset,
                        symbol = MiuixIcons.Symbol.Download,
                    )
                    RowDivider()
                    ActionRow(
                        label = stringResource(R.string.settings_import_kernel),
                        subtitle = stringResource(R.string.settings_import_kernel_desc),
                        onClick = onImportKernel,
                        symbol = MiuixIcons.Symbol.Download,
                    )
                    RowDivider()
                    ActionRow(
                        label = stringResource(R.string.settings_import_vdc),
                        subtitle = stringResource(R.string.settings_import_vdc_desc),
                        onClick = onImportVdc,
                        symbol = MiuixIcons.Symbol.Download,
                    )
                }
            }

            item {
                DialogSectionLabel(label = stringResource(R.string.settings_about_section))
                DialogCard {
                    InfoRow(
                        label = stringResource(R.string.settings_driver_version),
                        value = if (driverStatus.installed) driverStatus.versionName else "-",
                        onClick = {
                            if (debugModeEnabled) {
                                Toast.makeText(context, debugAlreadyEnabledStr, Toast.LENGTH_SHORT).show()
                            } else {
                                tapCount.intValue++
                                if (tapCount.intValue >= 7) {
                                    tapCount.intValue = 0
                                    onDebugUnlocked()
                                    Toast.makeText(context, debugModeEnabledStr, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                    RowDivider()
                    InfoRow(
                        label = stringResource(R.string.settings_driver_arch),
                        value = if (driverStatus.installed) driverStatus.architecture else "-",
                    )
                    if (aidlModeActive) {
                        RowDivider()
                        IndicatorInfoRow(
                            label = stringResource(R.string.settings_aidl_mode),
                            indicatorColor = ViperThemeTokens.semanticColors.statusActiveGreen,
                            statusLabel = stringResource(R.string.status_active),
                        )
                    }
                    RowDivider()
                    InfoRow(
                        label = stringResource(R.string.settings_app_version),
                        value = appVersionName,
                        onClick = onCheckUpdate,
                    )
                }
            }
        }

        updateState.release?.let { release ->
            UpdateDialog(
                release = release,
                currentVersion = appVersionName,
                upToDate = updateState.upToDate,
                downloading = updateState.downloading,
                downloadProgress = updateState.downloadProgress,
                onDownloadInstall = {
                    onDownloadInstallUpdate(release) {
                        Toast.makeText(context, updateNoApkStr, Toast.LENGTH_SHORT).show()
                    }
                },
                onViewOnGithub = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, release.htmlUrl.toUri()))
                },
                onDismiss = onDismissUpdate,
            )
        }
    }
}
