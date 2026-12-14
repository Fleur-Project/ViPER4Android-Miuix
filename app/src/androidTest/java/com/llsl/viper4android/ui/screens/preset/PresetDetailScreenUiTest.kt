package com.llsl.viper4android.ui.screens.preset

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.ui.screens.preset.components.CloudPresetActionDialog
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold

class PresetDetailScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun presetDetailDisplaysEqRequiredAssetsAndActiveEffects() {
        val json =
            """
            {
              "schemaVersion": 2.1,
              "equalizer": { "enable": true, "bandCount": 10, "bands": [2.0, 1.0, 0.0, 0.0, -1.0, 0.0, 0.0, 1.0, 2.0, 3.0] },
              "bass": { "enable": true, "mode": 1, "frequency": 65, "gain": 3.5, "antiPop": false },
              "ddc": { "enable": true, "device": "StudioHeadset.vdc" },
              "convolver": { "enable": true, "kernelFile": "WarmTube.irs", "crossChannel": 0.25 }
            }
            """.trimIndent()
        val preset = Preset(id = 42L, name = "Warm Bass", settingsJson = json)

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                Scaffold {
                    PresetDetailScreen(
                        preset = preset,
                        onRename = { _, _ -> },
                        onLoad = {},
                        onUpdate = {},
                        onDelete = {},
                        onBack = {},
                        vdcFiles = listOf("StudioHeadset.vdc"),
                        kernelFiles = emptyList(),
                        isActive = true,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Active").assertExists()
        composeRule.onNodeWithText("4 active").assertExists()
        composeRule.onNodeWithText("v2.1").assertExists()
        composeRule.onNodeWithText("StudioHeadset.vdc").performScrollTo().assertExists()
        composeRule.onNodeWithText("Installed").assertExists()
        composeRule.onNodeWithText("WarmTube.irs").performScrollTo().assertExists()
        composeRule.onNodeWithText("Missing").assertExists()
        composeRule.onNodeWithText("FIR Equalizer").performScrollTo().assertExists()
        composeRule.onNodeWithText("ViPER Bass").performScrollTo().assertExists()
    }

    @Test
    fun cloudPresetActionDialogShowsViewDetailsOnlyWhenInstalled() {
        var viewDetailsClicked = false
        val item =
            CloudRepoItem(
                path = "presets/Warm Bass.json",
                fileName = "Warm Bass.json",
                displayName = "Warm Bass",
                kind = CloudResourceKind.PRESET,
                sizeBytes = 2048L,
                sha = "abc",
            )

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                Scaffold {
                    CloudPresetActionDialog(
                        item = item,
                        installed = true,
                        previewState = CloudPresetPreviewUiState.Idle,
                        show = true,
                        onDownloadAndApply = {},
                        onDownloadOnly = {},
                        onDismiss = {},
                        onDismissFinished = {},
                        onViewDetails = { viewDetailsClicked = true },
                    )
                }
            }
        }

        composeRule.onNodeWithText("View details").performClick()
        assertTrue(viewDetailsClicked)
    }
}
