package com.llsl.viper4android.ui.screens.setup

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.settings.openUrlOrCopy
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import com.llsl.viper4android.utils.DriverAsset
import com.llsl.viper4android.utils.DriverDownloader
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.DriverVariant
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class DriverDialogFeedback(
    val message: String,
    val isError: Boolean,
)

@Composable
fun DriverDownloadDialogHost(
    state: DriverDownloadState,
    driverStatus: DriverStatus,
    currentAppVersion: String,
    active: Boolean = true,
    onSelectAsset: (String) -> Unit,
    onStartDownload: () -> Unit,
    onSaveToUri: (String, Uri, (Boolean) -> Unit) -> Unit,
    onOpenWithManager: (String, String) -> Boolean,
    onRetry: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    val savedStr = stringResource(R.string.driver_download_saved)
    val saveFailedStr = stringResource(R.string.driver_download_save_failed)
    val openFailedStr = stringResource(R.string.driver_download_open_with_failed)
    val linkFailedStr = stringResource(R.string.update_open_link_failed)
    val chooserTitle = stringResource(R.string.driver_download_open_with_chooser)
    val driverTitle = stringResource(R.string.driver_download_title)

    var mountDialog by remember { mutableStateOf(false) }
    var dialogSession by remember { mutableIntStateOf(0) }
    var lastDisplayState by remember { mutableStateOf<DriverDownloadState?>(null) }
    var inlineFeedback by remember { mutableStateOf<DriverDialogFeedback?>(null) }
    var pendingSaveFileName by remember { mutableStateOf<String?>(null) }

    val saveLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/zip"),
        ) { uri ->
            val fileName = pendingSaveFileName
            pendingSaveFileName = null
            if (uri != null && fileName != null) {
                onSaveToUri(fileName, uri) { saved ->
                    inlineFeedback =
                        DriverDialogFeedback(
                            message = if (saved) savedStr else saveFailedStr,
                            isError = !saved,
                        )
                }
            }
        }

    val dialogVisible = active && state.dialogOpen
    val currentDialogVisible by rememberUpdatedState(dialogVisible)

    LaunchedEffect(dialogVisible) {
        if (dialogVisible) {
            dialogSession += 1
            mountDialog = true
            inlineFeedback = null
        }
    }

    LaunchedEffect(
        state.fetching,
        state.downloading,
        state.downloadedFileName,
        state.error,
        state.release?.tagName,
    ) {
        inlineFeedback = null
    }

    if (dialogVisible) {
        SideEffect {
            lastDisplayState = state
        }
    }

    if (mountDialog) {
        val displayState = if (dialogVisible) state else (lastDisplayState ?: state)
        val closeSession = dialogSession
        DriverDownloadDialog(
            state = displayState,
            driverStatus = driverStatus,
            currentAppVersion = currentAppVersion,
            show = dialogVisible,
            feedback = inlineFeedback,
            onSelectAsset = {
                inlineFeedback = null
                onSelectAsset(it)
            },
            onDownload = {
                inlineFeedback = null
                onStartDownload()
            },
            onSaveAs = { fileName ->
                inlineFeedback = null
                pendingSaveFileName = fileName
                saveLauncher.launch(fileName)
            },
            onOpenWith = { fileName ->
                if (!onOpenWithManager(fileName, chooserTitle)) {
                    inlineFeedback = DriverDialogFeedback(message = openFailedStr, isError = true)
                }
            },
            onViewOnGithub = { url ->
                openUrlOrCopy(context, url, driverTitle) {
                    inlineFeedback = DriverDialogFeedback(message = linkFailedStr, isError = true)
                }
            },
            onRetry = {
                inlineFeedback = null
                onRetry()
            },
            onCancelDownload = {
                inlineFeedback = null
                onCancelDownload()
            },
            onDismiss = onDismiss,
            onDismissFinished = {
                if (!currentDialogVisible && closeSession == dialogSession) {
                    mountDialog = false
                    lastDisplayState = null
                    inlineFeedback = null
                }
            },
        )
    }
}

@Composable
fun DriverDownloadDialog(
    state: DriverDownloadState,
    driverStatus: DriverStatus,
    currentAppVersion: String,
    show: Boolean = true,
    feedback: DriverDialogFeedback? = null,
    onSelectAsset: (String) -> Unit,
    onDownload: () -> Unit,
    onSaveAs: (String) -> Unit,
    onOpenWith: (String) -> Unit,
    onViewOnGithub: (String) -> Unit,
    onRetry: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
) {
    val backdrop = LocalViperBackdrop.current
    val semanticColors = ViperThemeTokens.semanticColors

    GlassDialog(
        onDismissRequest = {
            if (state.downloading) onCancelDownload()
            onDismiss()
        },
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.driver_download_title),
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            when {
                state.fetching -> {
                    FetchingBody(onCancel = onDismiss)
                }

                state.error != null -> {
                    ErrorBody(
                        message = state.error,
                        onViewOnGithub = {
                            onViewOnGithub(state.release?.htmlUrl ?: DriverDownloader.RELEASES_PAGE_URL)
                        },
                        onRetry = onRetry,
                    )
                }

                state.downloading -> {
                    DownloadingBody(
                        assetName = state.selectedAsset?.name.orEmpty(),
                        progress = state.downloadProgress,
                        onCancel = onCancelDownload,
                    )
                }

                state.downloadedFileName != null && state.downloadedAsset != null -> {
                    DownloadedBody(
                        asset = state.downloadedAsset,
                        fileName = state.downloadedFileName,
                        onSaveAs = { onSaveAs(state.downloadedFileName) },
                        onOpenWith = { onOpenWith(state.downloadedFileName) },
                        onClose = onDismiss,
                    )
                }

                state.release != null -> {
                    ReleaseSelectionBody(
                        release = state.release,
                        state = state,
                        driverStatus = driverStatus,
                        currentAppVersion = currentAppVersion,
                        onSelectAsset = onSelectAsset,
                        onDownload = onDownload,
                        onViewOnGithub = { onViewOnGithub(state.release.htmlUrl) },
                    )
                }
            }
            if (feedback != null) {
                Text(
                    text = feedback.message,
                    style = MiuixTheme.textStyles.footnote1,
                    color = if (feedback.isError) MiuixTheme.colorScheme.error else semanticColors.statusActiveGreen,
                    modifier =
                        Modifier
                            .padding(top = UiDimens.Medium)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun FetchingBody(onCancel: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = UiDimens.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InfiniteProgressIndicator()
        Spacer(modifier = Modifier.width(UiDimens.Large))
        Text(
            text = stringResource(R.string.driver_download_checking),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurface,
        )
    }
    Spacer(modifier = Modifier.height(UiDimens.Standard))
    ViperGlassDialogButton(
        text = stringResource(android.R.string.cancel),
        onClick = onCancel,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ErrorBody(
    message: String,
    onViewOnGithub: () -> Unit,
    onRetry: () -> Unit,
) {
    Text(
        text = message,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.error,
    )
    Spacer(modifier = Modifier.height(UiDimens.Standard))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
    ) {
        ViperGlassDialogButton(
            text = stringResource(R.string.update_view_on_github),
            onClick = onViewOnGithub,
            modifier = Modifier.weight(1f),
        )
        ViperGlassDialogButton(
            text = stringResource(R.string.driver_download_retry),
            onClick = onRetry,
            modifier = Modifier.weight(1f),
            role = GlassDialogButtonRole.Primary,
        )
    }
}

@Composable
private fun DownloadingBody(
    assetName: String,
    progress: Int?,
    onCancel: () -> Unit,
) {
    if (assetName.isNotEmpty()) {
        Text(
            text = assetName,
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(UiDimens.Compact))
    }
    Text(
        text =
            if (progress != null) {
                stringResource(R.string.driver_download_downloading, progress)
            } else {
                stringResource(R.string.driver_download_downloading_indeterminate)
            },
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
    Spacer(modifier = Modifier.height(UiDimens.Compact))
    if (progress != null) {
        LinearProgressIndicator(
            progress = { progress / 100f },
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    Spacer(modifier = Modifier.height(UiDimens.Standard))
    ViperGlassDialogButton(
        text = stringResource(android.R.string.cancel),
        onClick = onCancel,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.DownloadedBody(
    asset: DriverAsset,
    fileName: String,
    onSaveAs: () -> Unit,
    onOpenWith: () -> Unit,
    onClose: () -> Unit,
) {
    val backdrop = LocalViperBackdrop.current
    val semanticColors = ViperThemeTokens.semanticColors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = fileName,
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(UiDimens.Medium))
        ViperCompactTag(
            text = stringResource(R.string.driver_download_ready),
            containerColor = semanticColors.statusActiveGreen.copy(alpha = 0.14f),
            contentColor = semanticColors.statusActiveGreen,
            leadingSymbol = MiuixIcons.Symbol.Ok,
        )
    }
    Spacer(modifier = Modifier.height(UiDimens.Medium))
    GlassCard(
        colors = viperGlassDialogCardColors(backdrop),
        modifier =
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
    ) {
        ScrollableDialogBody(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(UiDimens.XLarge)) {
                Text(
                    text = stringResource(R.string.driver_download_flash_note),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                if (asset.variant == DriverVariant.AIDL) {
                    Spacer(modifier = Modifier.height(UiDimens.Compact))
                    Text(
                        text = stringResource(R.string.driver_download_aml_note),
                        style = MiuixTheme.textStyles.footnote1,
                        color = semanticColors.logLevelWarn,
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(UiDimens.Standard))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
    ) {
        ViperGlassDialogButton(
            text = stringResource(R.string.driver_download_save_as),
            onClick = onSaveAs,
            modifier = Modifier.weight(1f),
        )
        ViperGlassDialogButton(
            text = stringResource(R.string.driver_download_open_with),
            onClick = onOpenWith,
            modifier = Modifier.weight(1f),
            role = GlassDialogButtonRole.Primary,
        )
    }
    Spacer(modifier = Modifier.height(UiDimens.Medium))
    ViperGlassDialogButton(
        text = stringResource(R.string.action_close),
        onClick = onClose,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.ReleaseSelectionBody(
    release: DriverReleaseInfo,
    state: DriverDownloadState,
    driverStatus: DriverStatus,
    currentAppVersion: String,
    onSelectAsset: (String) -> Unit,
    onDownload: () -> Unit,
    onViewOnGithub: () -> Unit,
) {
    val context = LocalContext.current
    val backdrop = LocalViperBackdrop.current
    val semanticColors = ViperThemeTokens.semanticColors
    val selectedAsset = state.selectedAsset

    Text(
        text =
            if (driverStatus.installed && driverStatus.versionName.isNotBlank()) {
                stringResource(R.string.driver_download_latest_installed, release.tagName, driverStatus.versionName)
            } else {
                stringResource(R.string.driver_download_latest, release.tagName)
            },
        style = MiuixTheme.textStyles.subtitle,
        color = MiuixTheme.colorScheme.primary,
    )
    Text(
        text =
            stringResource(
                if (state.aidlRecommended) R.string.driver_download_hal_aidl else R.string.driver_download_hal_legacy,
            ),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(top = UiDimens.Tiny),
    )
    if (state.requiresNewerApp(currentAppVersion)) {
        Text(
            text = stringResource(R.string.driver_download_app_requirement, release.minAppVersion.orEmpty()),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.error,
            modifier = Modifier.padding(top = UiDimens.Tiny),
        )
    }
    Spacer(modifier = Modifier.height(UiDimens.Medium))
    GlassCard(
        colors = viperGlassDialogCardColors(backdrop),
        modifier =
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
    ) {
        ScrollableDialogBody(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = UiDimens.ReleaseNotesHeight),
        ) {
            Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                release.assets.forEachIndexed { index, asset ->
                    val sizeLabel =
                        if (asset.sizeBytes > 0L) {
                            Formatter.formatShortFileSize(context, asset.sizeBytes)
                        } else {
                            "-"
                        }
                    val variantSummary =
                        when (asset.variant) {
                            DriverVariant.AIDL -> stringResource(R.string.driver_download_variant_aidl, sizeLabel)
                            DriverVariant.NON_AIDL -> stringResource(R.string.driver_download_variant_legacy, sizeLabel)
                            null -> sizeLabel
                        }
                    val summary =
                        if (asset.downloadUrl == state.recommendedAssetUrl) {
                            "$variantSummary · ${stringResource(R.string.driver_download_recommended)}"
                        } else {
                            variantSummary
                        }
                    RadioButtonPreference(
                        title = asset.name,
                        summary = summary,
                        selected = asset.downloadUrl == selectedAsset?.downloadUrl,
                        onClick = { onSelectAsset(asset.downloadUrl) },
                    )
                    if (index != release.assets.lastIndex) {
                        RowDivider()
                    }
                }
            }
            if (selectedAsset?.variant == DriverVariant.AIDL) {
                RowDivider()
                Text(
                    text = stringResource(R.string.driver_download_aml_note),
                    style = MiuixTheme.textStyles.footnote1,
                    color = semanticColors.logLevelWarn,
                    modifier =
                        Modifier.padding(
                            horizontal = UiDimens.Standard,
                            vertical = UiDimens.Medium,
                        ),
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(UiDimens.Standard))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
    ) {
        ViperGlassDialogButton(
            text = stringResource(R.string.update_view_on_github),
            onClick = onViewOnGithub,
            modifier = Modifier.weight(1f),
        )
        ViperGlassDialogButton(
            text = stringResource(R.string.driver_download_action),
            onClick = onDownload,
            enabled = selectedAsset != null,
            modifier = Modifier.weight(1f),
            role = GlassDialogButtonRole.Primary,
        )
    }
}
