package com.llsl.viper4android.ui.screens.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold

class QuickControlsCustomizeSheetUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeCustomizeOpensSheetAndCancelsWithoutMutatingSavedKeys() {
        var savedKeys = listOf(Effects.equalizer.effectKey, Effects.bass.effectKey)

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                var showSheet by remember { mutableStateOf(false) }
                var keys by remember { mutableStateOf(savedKeys) }

                Scaffold {
                    HomePage(
                        state = EffectState(masterEnable = true),
                        driverStatus = DriverStatus(),
                        activeDeviceName = "Speaker",
                        lastLoaded = null,
                        quickControlKeys = keys,
                        listState = rememberLazyListState(),
                        contentPadding = PaddingValues(),
                        onToggleMaster = {},
                        onToggleQuickControl = { _, _ -> },
                        onCustomizeQuickControls = { showSheet = true },
                        onOpenTuneCategory = {},
                        onSaveCurrent = {},
                        onOpenPresets = {},
                    )
                    QuickControlsCustomizeSheet(
                        show = showSheet,
                        initialSelectedKeys = keys,
                        onConfirm = {
                            savedKeys = it
                            keys = it
                        },
                        onDismissRequest = { showSheet = false },
                        onDismissFinished = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Customize").performScrollTo().performClick()
        composeRule.onNodeWithText("Customize Quick controls").assertExists()
        composeRule.onNodeWithText("FIR Equalizer").performClick()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(Effects.equalizer.effectKey, Effects.bass.effectKey), savedKeys)
    }

    @Test
    fun enforcesMinimumOneAndCommitsAddedControl() {
        var savedKeys = listOf(Effects.equalizer.effectKey)

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                var showSheet by remember { mutableStateOf(true) }

                Scaffold {
                    QuickControlsCustomizeSheet(
                        show = showSheet,
                        initialSelectedKeys = savedKeys,
                        onConfirm = { savedKeys = it },
                        onDismissRequest = { showSheet = false },
                        onDismissFinished = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Keep at least one control").assertExists()
        composeRule.onNodeWithText("FIR Equalizer").assertIsNotEnabled()
        composeRule.onNodeWithText("Reverberation").performScrollTo().performClick()
        composeRule.onNodeWithText("2 selected").assertExists()
        composeRule.onNodeWithContentDescription("Save").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(Effects.equalizer.effectKey, Effects.reverb.effectKey),
            savedKeys,
        )
    }
}
