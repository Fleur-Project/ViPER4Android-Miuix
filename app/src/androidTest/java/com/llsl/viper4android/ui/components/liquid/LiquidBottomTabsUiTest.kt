package com.llsl.viper4android.ui.components.liquid

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.toImageVector

class LiquidBottomTabsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectsTabOnTapWithNullBackdropFallback() {
        var selected = 0
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                Scaffold {
                    var current by remember { mutableIntStateOf(0) }
                    val items =
                        remember {
                            listOf(
                                GlassNavigationItem(MiuixIcons.Symbol.HomeScreen.toImageVector(), "Home"),
                                GlassNavigationItem(MiuixIcons.Symbol.Tune.toImageVector(), "Tune"),
                                GlassNavigationItem(MiuixIcons.Symbol.Settings.toImageVector(), "Settings"),
                            )
                        }
                    LiquidBottomTabs(
                        items = items,
                        selectedIndex = current,
                        onSelect = {
                            current = it
                            selected = it
                        },
                        backdrop = null,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Home").assertIsSelected()
        composeRule.onNodeWithText("Tune").performClick().assertIsSelected()
        assertEquals(1, selected)
    }

    @Test
    fun dragsAcrossBarToChangeTab() {
        var selected = 0
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Dark, blurEnabled = false) {
                Scaffold {
                    var current by remember { mutableIntStateOf(0) }
                    val items =
                        remember {
                            listOf(
                                GlassNavigationItem(MiuixIcons.Symbol.HomeScreen.toImageVector(), "Home"),
                                GlassNavigationItem(MiuixIcons.Symbol.Tune.toImageVector(), "Tune"),
                                GlassNavigationItem(MiuixIcons.Symbol.Settings.toImageVector(), "Settings"),
                            )
                        }
                    LiquidBottomTabs(
                        items = items,
                        selectedIndex = current,
                        onSelect = {
                            current = it
                            selected = it
                        },
                        backdrop = null,
                        modifier = Modifier.testTag("liquid_tabs"),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("liquid_tabs").performTouchInput {
            swipeRight(startX = width * 0.16f, endX = width * 0.84f)
        }
        composeRule.onNodeWithText("Settings").assertIsSelected()
        assertEquals(2, selected)

        composeRule.onNodeWithTag("liquid_tabs").performTouchInput {
            swipeLeft(startX = width * 0.84f, endX = width * 0.16f)
        }
        composeRule.onNodeWithText("Home").assertIsSelected()
        assertEquals(0, selected)
    }
}
