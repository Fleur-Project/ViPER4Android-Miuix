package com.llsl.viper4android.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.net.toUri
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.ui.components.ActionRow
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.IndicatorInfoRow
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.main.UpdateState
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import com.llsl.viper4android.utils.ReleaseInfo
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsUpdateDialogs(
    appVersionName: String,
    updateState: UpdateState,
    onDownloadInstallUpdate: (ReleaseInfo, () -> Unit) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current
    val updateCheckingStr = stringResource(R.string.update_checking)
    val updateNoApkStr = stringResource(R.string.update_no_apk_asset)
    val updateCheckFailedFmt = stringResource(R.string.update_check_failed)
    val updateOpenLinkFailedStr = stringResource(R.string.update_open_link_failed)

    LaunchedEffect(updateState.checking) {
        if (updateState.checking) {
            coroutineScope.showViperSnackbar(snackbarHostState, updateCheckingStr)
        }
    }
    LaunchedEffect(updateState.error) {
        val err = updateState.error
        if (err != null) {
            coroutineScope.showViperSnackbar(
                hostState = snackbarHostState,
                message = updateCheckFailedFmt.format(err),
                duration = SnackbarDuration.Long,
            )
            onDismissUpdate()
        }
    }

    var lastRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    LaunchedEffect(updateState.release) {
        if (updateState.release != null) lastRelease = updateState.release
    }

    lastRelease?.let { release ->
        UpdateDialog(
            release = release,
            currentVersion = appVersionName,
            upToDate = updateState.upToDate,
            downloading = updateState.downloading,
            downloadProgress = updateState.downloadProgress,
            onDownloadInstall = {
                onDownloadInstallUpdate(release) {
                    onDismissUpdate()
                    coroutineScope.showViperSnackbar(snackbarHostState, updateNoApkStr)
                }
            },
            onCancelDownload = onCancelDownload,
            onViewOnGithub = {
                openReleaseUrlOrCopy(
                    context = context,
                    release = release,
                    onOpenFailed = {
                        onDismissUpdate()
                        coroutineScope.showViperSnackbar(snackbarHostState, updateOpenLinkFailedStr)
                    },
                )
            },
            onDismiss = onDismissUpdate,
            show = updateState.release != null,
            onDismissFinished = {
                if (updateState.release == null) lastRelease = null
            },
        )
    }
}

private fun openReleaseUrlOrCopy(
    context: Context,
    release: ReleaseInfo,
    onOpenFailed: () -> Unit,
) {
    val launched =
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, release.htmlUrl.toUri()))
        }.isSuccess
    if (!launched) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(release.name, release.htmlUrl))
        onOpenFailed()
    }
}

@Composable
fun SettingsTabContent(
    autoStartEnabled: Boolean,
    globalModeEnabled: Boolean,
    appFilterMode: String,
    excludedAppsCount: Int,
    includedAppsCount: Int,
    aidlModeActive: Boolean,
    debugModeEnabled: Boolean,
    driverStatus: DriverStatus,
    appVersionName: String,
    includeRcUpdates: Boolean,
    contentPadding: PaddingValues,
    onAutoStartChanged: (Boolean) -> Unit,
    onGlobalModeChanged: (Boolean) -> Unit,
    onOpenAppFilter: () -> Unit,
    onImportPreset: () -> Unit,
    onImportKernel: () -> Unit,
    onDebugUnlocked: () -> Unit,
    onImportVdc: () -> Unit,
    onCheckUpdate: () -> Unit,
    onIncludeRcUpdatesChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current
    val tapCount = remember { mutableIntStateOf(0) }
    val debugModeEnabledStr = stringResource(R.string.debug_mode_enabled)
    val debugAlreadyEnabledStr = stringResource(R.string.debug_already_enabled)

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        modifier = modifier,
    ) {
        item(key = "general", contentType = "section_card") {
            DialogSectionLabel(
                label = stringResource(R.string.settings_general_section),
                modifier = Modifier,
            )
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
                RowDivider()
                val isIncludeMode = appFilterMode == ViperRepository.FILTER_MODE_INCLUDE
                NavRow(
                    label = stringResource(R.string.settings_per_app_filter),
                    subtitle =
                        when {
                            globalModeEnabled -> stringResource(R.string.per_app_filter_global_disabled)
                            isIncludeMode -> stringResource(R.string.per_app_filter_include_summary, includedAppsCount)
                            else -> stringResource(R.string.per_app_filter_exclude_summary, excludedAppsCount)
                        },
                    enabled = !globalModeEnabled,
                    onClick = onOpenAppFilter,
                )
            }
        }

        item(key = "files", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.settings_files_section))
            DialogCard {
                ActionRow(
                    label = stringResource(R.string.settings_import_preset),
                    subtitle = stringResource(R.string.settings_import_preset_desc),
                    onClick = onImportPreset,
                    symbol = MiuixIcons.Symbol.Import,
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.settings_import_kernel),
                    subtitle = stringResource(R.string.settings_import_kernel_desc),
                    onClick = onImportKernel,
                    symbol = MiuixIcons.Symbol.Import,
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.settings_import_vdc),
                    subtitle = stringResource(R.string.settings_import_vdc_desc),
                    onClick = onImportVdc,
                    symbol = MiuixIcons.Symbol.Import,
                )
            }
        }

        item(key = "about", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.settings_about_section))
            DialogCard {
                InfoRow(
                    label = stringResource(R.string.settings_driver_version),
                    value = if (driverStatus.installed) driverStatus.versionName else "-",
                    onClick = {
                        if (debugModeEnabled) {
                            coroutineScope.showViperSnackbar(snackbarHostState, debugAlreadyEnabledStr)
                        } else {
                            tapCount.intValue++
                            if (tapCount.intValue >= 7) {
                                tapCount.intValue = 0
                                onDebugUnlocked()
                                coroutineScope.showViperSnackbar(snackbarHostState, debugModeEnabledStr)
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
                ToggleRow(
                    label = stringResource(R.string.settings_include_rc_updates),
                    subtitle = stringResource(R.string.settings_include_rc_updates_desc),
                    checked = includeRcUpdates,
                    onCheckedChange = onIncludeRcUpdatesChanged,
                )
                RowDivider()
                ArrowPreference(
                    title = stringResource(R.string.settings_app_version),
                    endActions = {
                        Text(
                            text = appVersionName,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = onCheckUpdate,
                )
            }
        }
    }
}
