package com.llsl.viper4android.ui.screens.setup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.utils.DriverAsset
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.DriverVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold

class DriverDownloadDialogUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val aidlAsset =
        DriverAsset(
            name = "ViPER4Android-RE-AIDL-v2.1.3.zip",
            downloadUrl = "https://example.com/aidl-2.1.3.zip",
            sizeBytes = 940000L,
            sha256 = null,
            variant = DriverVariant.AIDL,
        )

    private val legacyAsset =
        DriverAsset(
            name = "ViPER4Android-RE-v2.1.3.zip",
            downloadUrl = "https://example.com/legacy-2.1.3.zip",
            sizeBytes = 620000L,
            sha256 = null,
            variant = DriverVariant.NON_AIDL,
        )

    private val release =
        DriverReleaseInfo(
            tagName = "v2.1.3",
            name = "2.1.3",
            body = "App Requirements: 2.1.2+",
            htmlUrl = "https://github.com/likelikeslike/ViPERFX_RE/releases/tag/v2.1.3",
            minAppVersion = "2.1.2",
            prerelease = false,
            assets = listOf(aidlAsset, legacyAsset),
        )

    @Test
    fun readyStateSelectsVariantAndTriggersDownloadOrGithub() {
        var selectedUrl = ""
        var downloadClicked = false
        var githubUrl = ""

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                Scaffold {
                    DriverDownloadDialog(
                        state =
                            DriverDownloadState(
                                dialogOpen = true,
                                release = release,
                                aidlRecommended = true,
                                recommendedAssetUrl = aidlAsset.downloadUrl,
                                selectedAssetUrl = aidlAsset.downloadUrl,
                            ),
                        driverStatus = DriverStatus(installed = false, probed = true),
                        currentAppVersion = "2.1.2",
                        show = true,
                        onSelectAsset = { selectedUrl = it },
                        onDownload = { downloadClicked = true },
                        onSaveAs = {},
                        onOpenWith = {},
                        onViewOnGithub = { githubUrl = it },
                        onRetry = {},
                        onCancelDownload = {},
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("ViPER4Android-RE-AIDL-v2.1.3.zip").assertExists()
        composeRule.onNodeWithText("ViPER4Android-RE-v2.1.3.zip").performClick()
        assertEquals(legacyAsset.downloadUrl, selectedUrl)

        composeRule.onNodeWithText("Download").performClick()
        assertTrue(downloadClicked)

        composeRule.onNodeWithText("View on GitHub").performClick()
        assertEquals(release.htmlUrl, githubUrl)
    }

    @Test
    fun downloadingStateShowsProgressAndCancels() {
        var cancelled = false

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                Scaffold {
                    DriverDownloadDialog(
                        state =
                            DriverDownloadState(
                                dialogOpen = true,
                                release = release,
                                selectedAssetUrl = aidlAsset.downloadUrl,
                                downloading = true,
                                downloadProgress = 42,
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
                        onCancelDownload = { cancelled = true },
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Downloading… 42%").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(cancelled)
    }

    @Test
    fun downloadedStateTriggersSaveAsAndOpenWith() {
        var saveFile = ""
        var openFile = ""

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                Scaffold {
                    DriverDownloadDialog(
                        state =
                            DriverDownloadState(
                                dialogOpen = true,
                                release = release,
                                downloadedAsset = aidlAsset,
                                downloadedFileName = aidlAsset.name,
                            ),
                        driverStatus = DriverStatus(installed = false, probed = true),
                        currentAppVersion = "2.1.2",
                        show = true,
                        onSelectAsset = {},
                        onDownload = {},
                        onSaveAs = { saveFile = it },
                        onOpenWith = { openFile = it },
                        onViewOnGithub = {},
                        onRetry = {},
                        onCancelDownload = {},
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Downloaded").assertExists()
        composeRule.onNodeWithText("Save As").performClick()
        assertEquals(aidlAsset.name, saveFile)
        composeRule.onNodeWithText("Open with").performClick()
        assertEquals(aidlAsset.name, openFile)
    }

    @Test
    fun errorStateShowsMessageAndRetries() {
        var retried = false

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                Scaffold {
                    DriverDownloadDialog(
                        state =
                            DriverDownloadState(
                                dialogOpen = true,
                                error = "HTTP 503",
                            ),
                        driverStatus = DriverStatus(installed = false, probed = true),
                        currentAppVersion = "2.1.2",
                        show = true,
                        onSelectAsset = {},
                        onDownload = {},
                        onSaveAs = {},
                        onOpenWith = {},
                        onViewOnGithub = {},
                        onRetry = { retried = true },
                        onCancelDownload = {},
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("HTTP 503").assertExists()
        composeRule.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }

    @Test
    fun downloadedStateShowsInlineFeedbackAndDismissKeepsSnapshot() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            var dialogState by remember {
                mutableStateOf(
                    DriverDownloadState(
                        dialogOpen = true,
                        release = release,
                        downloadedAsset = aidlAsset,
                        downloadedFileName = aidlAsset.name,
                    ),
                )
            }
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                Scaffold {
                    DriverDownloadDialogHost(
                        state = dialogState,
                        driverStatus = DriverStatus(installed = false, probed = true),
                        currentAppVersion = "2.1.2",
                        onSelectAsset = {},
                        onStartDownload = {},
                        onSaveToUri = { _, _, _ -> },
                        onOpenWithManager = { _, _ -> false },
                        onRetry = {},
                        onCancelDownload = {},
                        onDismiss = {
                            dialogState =
                                dialogState.copy(
                                    dialogOpen = false,
                                    downloadedAsset = null,
                                    downloadedFileName = null,
                                )
                        },
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("Open with").performClick()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("No app found to open module zip; use Save As instead").assertExists()

        composeRule.onNodeWithText("Close").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithText("Downloaded").assertExists()
    }
}
