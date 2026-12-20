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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.ui.components.ActionRow
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.screens.main.UpdateState
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.ui.theme.isDynamicColorSupported
import com.llsl.viper4android.utils.ReleaseInfo
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

@Composable
fun SettingsUpdateDialogs(
    appVersionName: String,
    updateState: UpdateState,
    onDownloadInstallUpdate: (ReleaseInfo, () -> Unit) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissUpdate: () -> Unit,
    active: Boolean = true,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalViperSnackbarHostState.current
    val updateCheckingStr = stringResource(R.string.update_checking)
    val updateNoApkStr = stringResource(R.string.update_no_apk_asset)
    val updateCheckFailedFmt = stringResource(R.string.update_check_failed)
    val updateOpenLinkFailedStr = stringResource(R.string.update_open_link_failed)

    LaunchedEffect(active, updateState.checking) {
        if (active && updateState.checking) {
            coroutineScope.showViperSnackbar(snackbarHostState, updateCheckingStr)
        }
    }
    LaunchedEffect(active, updateState.error) {
        val err = updateState.error
        if (active && err != null) {
            coroutineScope.showViperSnackbar(
                hostState = snackbarHostState,
                message = updateCheckFailedFmt.format(err),
                duration = SnackbarDuration.Long,
            )
            onDismissUpdate()
        }
    }

    var lastRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    LaunchedEffect(active, updateState.release) {
        val release = updateState.release
        if (active && release != null) {
            lastRelease = release
        }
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
                openUrlOrCopy(
                    context = context,
                    url = release.htmlUrl,
                    clipLabel = release.name,
                    onOpenFailed = {
                        onDismissUpdate()
                        coroutineScope.showViperSnackbar(snackbarHostState, updateOpenLinkFailedStr)
                    },
                )
            },
            onDismiss = onDismissUpdate,
            show = active && updateState.release != null,
            onDismissFinished = {
                if (!active || updateState.release == null) {
                    lastRelease = null
                }
            },
        )
    }
}

data class AppVersionInfo(
    val versionName: String,
    val versionCode: Long,
)

fun readAppVersionInfo(context: Context): AppVersionInfo =
    try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        AppVersionInfo(
            versionName = info.versionName.orEmpty(),
            versionCode = info.longVersionCode,
        )
    } catch (_: Exception) {
        AppVersionInfo(versionName = "", versionCode = 0L)
    }

fun openUrlOrCopy(
    context: Context,
    url: String,
    clipLabel: String,
    onOpenFailed: () -> Unit,
) {
    val launched =
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }.isSuccess
    if (!launched) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(clipLabel, url))
        onOpenFailed()
    }
}

@Composable
fun SettingsTabContent(
    autoStartEnabled: Boolean,
    globalModeEnabled: Boolean,
    themeMode: ViperThemeMode,
    dynamicColorEnabled: Boolean,
    blurEnabled: Boolean,
    appFilterMode: String,
    excludedAppsCount: Int,
    includedAppsCount: Int,
    appVersionName: String,
    contentPadding: PaddingValues,
    onAutoStartChanged: (Boolean) -> Unit,
    onGlobalModeChanged: (Boolean) -> Unit,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onOpenAppFilter: () -> Unit,
    onOpenSetup: () -> Unit,
    onImportPreset: () -> Unit,
    onImportKernel: () -> Unit,
    onImportVdc: () -> Unit,
    onOpenBackupRestore: () -> Unit = {},
    onOpenAudioAssets: () -> Unit = {},
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val themeModes = ViperThemeMode.entries
    val themeModeLabels = themeModes.map { stringResource(it.labelRes) }
    val dynamicColorSupported = remember { isDynamicColorSupported() }
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val backdrop = LocalViperBackdrop.current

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
                RowDivider()
                NavRow(
                    label = stringResource(R.string.setup_title),
                    subtitle = stringResource(R.string.setup_settings_desc),
                    onClick = onOpenSetup,
                )
            }
        }

        item(key = "appearance", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.settings_appearance_section))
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
                RowDivider()
                NavRow(
                    label = stringResource(R.string.backup_sheet_title),
                    subtitle = stringResource(R.string.backup_entry_desc),
                    onClick = onOpenBackupRestore,
                )
                RowDivider()
                NavRow(
                    label = stringResource(R.string.assets_title),
                    subtitle = stringResource(R.string.assets_entry_desc),
                    onClick = onOpenAudioAssets,
                )
            }
        }

        item(key = "about", contentType = "section_card") {
            DialogSectionLabel(label = stringResource(R.string.settings_about_section))
            DialogCard {
                NavRow(
                    label = stringResource(R.string.settings_about_section),
                    subtitle =
                        if (appVersionName.isNotEmpty()) {
                            stringResource(R.string.about_summary_version, appVersionName)
                        } else {
                            null
                        },
                    leadingSymbol = MiuixIcons.Symbol.Info,
                    onClick = onOpenAbout,
                )
            }
        }
    }
}
