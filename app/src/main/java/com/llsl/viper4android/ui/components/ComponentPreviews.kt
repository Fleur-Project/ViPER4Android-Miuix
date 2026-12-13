package com.llsl.viper4android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.setup.AppSetupState
import com.llsl.viper4android.ui.screens.setup.DriverDownloadDialog
import com.llsl.viper4android.ui.screens.setup.DriverDownloadState
import com.llsl.viper4android.ui.screens.setup.SetupScreenContent
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.utils.DriverAsset
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.DriverVariant
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * Deterministic component previews using explicit Light/Dark [ThemeController] and a [Scaffold] popup host.
 * Android Studio previews do not validate RuntimeShader blur, system back, or IME.
 */
@Composable
private fun PreviewMiuixSurface(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val controller =
        remember(darkTheme) {
            ThemeController(if (darkTheme) ColorSchemeMode.Dark else ColorSchemeMode.Light)
        }
    MiuixTheme(controller = controller) {
        Scaffold(containerColor = MiuixTheme.colorScheme.surface) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(innerPadding)
                        .padding(UiDimens.Standard),
                verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun CoreControlsPreviewContent() {
    val samplePreset =
        Preset(
            id = 1L,
            name = "Warm Studio Reference",
            settingsJson = """{"equalizer":{"bands":[2.0,3.5,1.5,-1.0,0.0,1.0,2.5,3.0,2.0,1.0]}}""",
            updatedAt = 1_700_000_000_000L,
        )
    DialogCard {
        Column(modifier = Modifier.padding(horizontal = UiDimens.Standard)) {
            LabeledSwitch(
                label = "Master Enable",
                subtitle = "Process audio output",
                checked = true,
                onCheckedChange = {},
            )
            LabeledSlider(
                label = "Output Gain",
                value = 1.2f,
                onValueChange = {},
                valueRange = 0.01f..2.0f,
                valueLabel = "+1.6 dB",
                edit = SliderEdit(displayValue = 1.6, displayRange = -40.0..6.0, decimals = 1, unit = "dB", onCommit = {}),
            )
            LabeledDropdown(
                label = "Tube Model",
                selectedValue = "12AX7",
                options = listOf("12AX7", "12AU7", "6N1P"),
                onOptionSelected = { _, _ -> },
            )
        }
    }
    PresetCard(
        preset = samplePreset,
        lastLoaded = true,
        onClick = {},
    )
    EqCurveGraph(
        bands = listOf(2f, 3.5f, 1.5f, -1f, 0f, 1f, 2.5f, 3f, 2f, 1f),
        onClick = {},
        modifier = Modifier.height(UiDimens.EqGraphHeight),
    )
    PresetActionButtonsRow(
        canDelete = true,
        onSave = {},
        onDelete = {},
        onReset = {},
    )
}

@Preview(name = "Components Light", showBackground = true)
@Composable
private fun CoreComponentsLightPreview() {
    PreviewMiuixSurface(darkTheme = false) {
        CoreControlsPreviewContent()
    }
}

@Preview(name = "Components Dark", showBackground = true)
@Composable
private fun CoreComponentsDarkPreview() {
    PreviewMiuixSurface(darkTheme = true) {
        CoreControlsPreviewContent()
    }
}

@Preview(name = "Components Font 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun CoreComponentsLargeFontPreview() {
    PreviewMiuixSurface(darkTheme = false) {
        CoreControlsPreviewContent()
    }
}

@Preview(name = "App Setup Welcome Light", showBackground = true)
@Composable
private fun AppSetupLightPreview() {
    val controller = remember { ThemeController(ColorSchemeMode.Light) }
    MiuixTheme(controller = controller) {
        SetupScreenContent(
            state =
                AppSetupState(
                    driverStatus = DriverStatus(installed = true, probed = true, versionName = "v2.5.0.4", architecture = "arm64"),
                    aidlModeEnabled = true,
                    globalModeEnabled = false,
                    rootAvailable = true,
                    notificationsGranted = false,
                    ignoringBatteryOptimizations = false,
                    themeMode = ViperThemeMode.Light,
                ),
            isFirstRun = true,
            initialStepIndex = 0,
            onGlobalModeChanged = {},
            onAutoStartChanged = {},
            onThemeModeChanged = {},
            onBlurEnabledChanged = {},
            onRequestNotifications = {},
            onOpenBatterySettings = {},
            onOpenDriverModule = {},
            onRecheck = {},
            onSkip = {},
            onFinish = {},
            onBack = {},
        )
    }
}

@Preview(name = "App Setup Driver Dark", showBackground = true)
@Composable
private fun AppSetupDarkPreview() {
    val controller = remember { ThemeController(ColorSchemeMode.Dark) }
    MiuixTheme(controller = controller) {
        SetupScreenContent(
            state =
                AppSetupState(
                    driverStatus = DriverStatus(installed = false, probed = true),
                    aidlModeEnabled = false,
                    globalModeEnabled = true,
                    rootAvailable = false,
                    notificationsGranted = true,
                    ignoringBatteryOptimizations = true,
                    themeMode = ViperThemeMode.Dark,
                ),
            isFirstRun = false,
            initialStepIndex = 1,
            onGlobalModeChanged = {},
            onAutoStartChanged = {},
            onThemeModeChanged = {},
            onBlurEnabledChanged = {},
            onRequestNotifications = {},
            onOpenBatterySettings = {},
            onOpenDriverModule = {},
            onRecheck = {},
            onSkip = {},
            onFinish = {},
            onBack = {},
        )
    }
}

@Preview(name = "Driver Download Dialog Light", showBackground = true)
@Composable
private fun DriverDownloadDialogLightPreview() {
    val controller = remember { ThemeController(ColorSchemeMode.Light) }
    val aidlAsset =
        DriverAsset(
            name = "ViPER4Android-RE-AIDL-v2.1.2.zip",
            downloadUrl = "https://github.com/likelikeslike/ViPERFX_RE/releases/download/v2.1.2/ViPER4Android-RE-AIDL-v2.1.2.zip",
            sizeBytes = 938331L,
            sha256 = null,
            variant = DriverVariant.AIDL,
        )
    val legacyAsset =
        DriverAsset(
            name = "ViPER4Android-RE-v2.1.2.zip",
            downloadUrl = "https://github.com/likelikeslike/ViPERFX_RE/releases/download/v2.1.2/ViPER4Android-RE-v2.1.2.zip",
            sizeBytes = 618428L,
            sha256 = null,
            variant = DriverVariant.NON_AIDL,
        )
    MiuixTheme(controller = controller) {
        Scaffold {
            DriverDownloadDialog(
                state =
                    DriverDownloadState(
                        dialogOpen = true,
                        aidlRecommended = true,
                        recommendedAssetUrl = aidlAsset.downloadUrl,
                        selectedAssetUrl = aidlAsset.downloadUrl,
                        release =
                            DriverReleaseInfo(
                                tagName = "v2.1.2",
                                name = "2.1.2",
                                body = "App Requirements: 2.1.1+",
                                htmlUrl = "https://github.com/likelikeslike/ViPERFX_RE/releases/tag/v2.1.2",
                                minAppVersion = "2.1.1",
                                prerelease = false,
                                assets = listOf(aidlAsset, legacyAsset),
                            ),
                    ),
                driverStatus = DriverStatus(installed = false, probed = true),
                currentAppVersion = "2.1.2",
                show = true,
                onSelectAsset = {},
                onDownload = {},
                onSaveAs = {},
                onOpenWith = {},
                onViewOnGithub = {},
                onRetry = {},
                onCancelDownload = {},
                onDismiss = {},
            )
        }
    }
}
