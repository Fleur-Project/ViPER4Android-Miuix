package com.llsl.viper4android.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.screens.main.sections.EffectSection
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Text

class EffectSectionAndPresetUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun effectSectionTogglesExpandedStateDescription() {
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                var enabled by remember { mutableStateOf(true) }
                EffectSection(
                    title = "ViPER Bass",
                    enabled = enabled,
                    onEnabledChange = { enabled = it },
                    descriptionRes = R.string.section_viper_bass,
                ) {
                    Text("Bass details")
                }
            }
        }

        composeRule.onNodeWithText("ViPER Bass").assert(hasStateDescription("Collapsed"))
        composeRule.onNodeWithText("ViPER Bass").performClick()
        composeRule.onNodeWithText("ViPER Bass").assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithText("Bass details").assertExists()
    }

    @Test
    fun presetCardMergesSummaryAndHandlesClick() {
        var clicked = false
        val preset =
            Preset(
                id = 1L,
                name = "Warm Studio",
                settingsJson = """{"equalizer":{"bands":[2.0,1.0,0.0,-1.0,2.5]}}""",
                updatedAt = System.currentTimeMillis(),
            )
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                PresetCard(
                    preset = preset,
                    lastLoaded = true,
                    onClick = { clicked = true },
                )
            }
        }

        composeRule.onNodeWithText("Warm Studio").performClick()
        composeRule.onNodeWithText("Last loaded").assertExists()
        assertTrue(clicked)
    }

    @Test
    fun effectSectionTogglesExpandedInLiquidGlassMode() {
        composeRule.setContent {
            ViperTheme(
                themeMode = ViperThemeMode.Light,
                blurEnabled = false,
                glassStyle = ViperGlassStyle.LiquidGlass,
            ) {
                var enabled by remember { mutableStateOf(false) }
                EffectSection(
                    title = "ViPER Bass",
                    enabled = enabled,
                    onEnabledChange = { enabled = it },
                    descriptionRes = R.string.section_viper_bass,
                ) {
                    Text("Liquid bass details")
                }
            }
        }

        composeRule.onNodeWithText("ViPER Bass").assert(hasStateDescription("Collapsed"))
        composeRule.onNodeWithText("ViPER Bass").performClick()
        composeRule.onNodeWithText("ViPER Bass").assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithText("Liquid bass details").assertExists()
    }
}
