package com.llsl.viper4android.ui.screens.setup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.utils.DriverAsset
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.DriverVariant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SetupScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun firstRunWalksThroughHyperOsWizardStepsAndSkipsOrCompletes() {
        var skipped = false
        var finished = false
        var lastGlobalMode = false

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    AppSetupState(
                        driverStatus = DriverStatus(installed = true, probed = true, versionName = "v2.5.0.4", architecture = "arm64"),
                        aidlModeEnabled = true,
                        globalModeEnabled = false,
                        rootAvailable = false,
                        notificationsGranted = false,
                        ignoringBatteryOptimizations = false,
                    ),
                )
            }
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                SetupScreenContent(
                    state = state,
                    isFirstRun = true,
                    onGlobalModeChanged = { global ->
                        lastGlobalMode = global
                        state = state.copy(globalModeEnabled = global)
                    },
                    onAutoStartChanged = { state = state.copy(autoStartEnabled = it) },
                    onThemeModeChanged = { state = state.copy(themeMode = it) },
                    onDynamicColorChanged = { state = state.copy(dynamicColorEnabled = it) },
                    onBlurEnabledChanged = { state = state.copy(blurEnabled = it) },
                    onRequestNotifications = {},
                    onOpenBatterySettings = {},
                    onOpenDriverModule = {},
                    onRecheck = {},
                    onSkip = { skipped = true },
                    onFinish = { finished = true },
                    onBack = {},
                )
            }
        }

        // Welcome step
        composeRule.onNodeWithText("ViPER4Android").assertExists()
        composeRule.onNodeWithText("Skip").performClick()
        assertTrue(skipped)

        // Advance to Appearance (Skip should only exist on Welcome)
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.onNodeWithText("Personalize look").assertExists()
        composeRule.onNodeWithText("Dynamic color").assertExists()
        composeRule.onNodeWithText("Skip").assertDoesNotExist()

        // Advance to Driver
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Audio driver").assertExists()
        composeRule.onNodeWithText("Installed").assertExists()
        composeRule.onNodeWithText("AIDL").assertExists()

        // Advance to Processing Mode and verify dependent Per-app filter hint
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Global only").assertExists()
        composeRule.onNodeWithText("Global mode").performClick()
        assertTrue(lastGlobalMode)
        composeRule.onNodeWithText("Only applies in Per-app mode").assertExists()

        // Step backward with Previous then advance to System & Ready
        composeRule.onNodeWithText("Previous").performClick()
        composeRule.onNodeWithText("Audio driver").assertExists()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("System & updates").assertExists()
        composeRule.onNodeWithText("Auto-check for updates").assertExists()

        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("You're all set").assertExists()
        composeRule.onNodeWithText("Start using ViPER").performClick()
        assertTrue(finished)
    }

    @Test
    fun reEntryShowsMissingDriverGuidanceAndRecheckDoneActions() {
        var rechecked = false
        var doneClicked = false

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                SetupScreenContent(
                    state =
                        AppSetupState(
                            driverStatus = DriverStatus(installed = false, probed = true),
                            aidlModeEnabled = false,
                            globalModeEnabled = true,
                            notificationsGranted = true,
                            ignoringBatteryOptimizations = true,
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
                    onRecheck = { rechecked = true },
                    onSkip = {},
                    onFinish = { doneClicked = true },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Missing").assertExists()
        composeRule.onNodeWithText("Get ViPERFX driver module").assertExists()
        composeRule.onNodeWithContentDescription("Recheck").performClick()
        assertTrue(rechecked)

        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Done").performClick()
        assertTrue(doneClicked)
    }

    @Test
    fun unprobedDriverShowsCheckingStateWithoutMissingPrompt() {
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                SetupScreenContent(
                    state =
                        AppSetupState(
                            driverStatus = DriverStatus(installed = false, probed = false),
                            globalModeEnabled = true,
                        ),
                    isFirstRun = true,
                    initialStepIndex = 2,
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

        composeRule.onNodeWithText("Checking DSP driver…").assertExists()
        composeRule.onNodeWithText("Missing").assertDoesNotExist()
        composeRule.onNodeWithText("Get ViPERFX driver module").assertDoesNotExist()
    }

    @Test
    fun installedOlderDriverShowsUpdateRowAndOpensDownloadDialog() {
        var downloadOpened = false
        val release =
            DriverReleaseInfo(
                tagName = "v2.1.3",
                name = "2.1.3",
                body = "",
                htmlUrl = "https://github.com/likelikeslike/ViPERFX_RE/releases/tag/v2.1.3",
                minAppVersion = null,
                prerelease = false,
                assets =
                    listOf(
                        DriverAsset(
                            name = "ViPER4Android-RE-AIDL-v2.1.3.zip",
                            downloadUrl = "https://example.com/aidl-2.1.3.zip",
                            sizeBytes = 940000L,
                            sha256 = null,
                            variant = DriverVariant.AIDL,
                        ),
                    ),
            )

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                SetupScreenContent(
                    state =
                        AppSetupState(
                            driverStatus = DriverStatus(installed = true, probed = true, versionName = "v2.1.2"),
                            globalModeEnabled = true,
                        ),
                    driverDownloadState = DriverDownloadState(release = release),
                    isFirstRun = false,
                    initialStepIndex = 1,
                    onGlobalModeChanged = {},
                    onAutoStartChanged = {},
                    onThemeModeChanged = {},
                    onBlurEnabledChanged = {},
                    onRequestNotifications = {},
                    onOpenBatterySettings = {},
                    onOpenDriverModule = { downloadOpened = true },
                    onRecheck = {},
                    onSkip = {},
                    onFinish = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Driver update available").performClick()
        assertTrue(downloadOpened)
    }
}
