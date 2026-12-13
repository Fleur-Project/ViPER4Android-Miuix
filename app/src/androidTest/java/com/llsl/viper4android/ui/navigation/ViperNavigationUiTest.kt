package com.llsl.viper4android.ui.navigation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.setup.AppSetupState
import com.llsl.viper4android.ui.screens.setup.SetupScreenContent
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack

class ViperNavigationUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun navDisplayPushesAndPopsViperRoutes() {
        lateinit var currentStack: List<NavKey>
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                val backStack = rememberNavBackStack<NavKey>(ViperRoute.Home)
                currentStack = backStack
                NavDisplay(backStack = backStack) {
                    entry<ViperRoute.Home> {
                        Button(onClick = { backStack.add(ViperRoute.EqEditor(bandCount = 10)) }) {
                            Text("Open EQ")
                        }
                    }
                    entry<ViperRoute.EqEditor> { route ->
                        Button(
                            onClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            },
                        ) {
                            Text("EQ ${route.bandCount}")
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("Open EQ").performClick()
        composeRule.onNodeWithText("EQ 10").assertExists()
        assertEquals(listOf(ViperRoute.Home, ViperRoute.EqEditor(bandCount = 10)), currentStack.toList())

        composeRule.onNodeWithText("EQ 10").performClick()
        composeRule.onNodeWithText("Open EQ").assertExists()
        assertEquals(listOf(ViperRoute.Home), currentStack.toList())
    }

    @Test
    fun navDisplayPushesAndPopsSetupRoutes() {
        lateinit var currentStack: List<NavKey>
        var completed = false

        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                val backStack = rememberNavBackStack<NavKey>(ViperRoute.Home)
                currentStack = backStack
                val popToHome: () -> Unit = {
                    if (backStack.size > 1) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                }
                NavDisplay(backStack = backStack) {
                    entry<ViperRoute.Home> {
                        Button(onClick = { backStack.add(ViperRoute.FirstRunSetup) }) {
                            Text("First Run Setup")
                        }
                        Button(onClick = { backStack.add(ViperRoute.Setup) }) {
                            Text("Re-enter Setup")
                        }
                    }
                    entry<ViperRoute.FirstRunSetup> {
                        SetupScreenContent(
                            state =
                                AppSetupState(
                                    driverStatus = DriverStatus(installed = true, probed = true),
                                ),
                            isFirstRun = true,
                            onGlobalModeChanged = {},
                            onAutoStartChanged = {},
                            onThemeModeChanged = {},
                            onBlurEnabledChanged = {},
                            onRequestNotifications = {},
                            onOpenBatterySettings = {},
                            onOpenDriverModule = {},
                            onRecheck = {},
                            onSkip = {
                                completed = true
                                popToHome()
                            },
                            onFinish = popToHome,
                            onBack = popToHome,
                        )
                    }
                    entry<ViperRoute.Setup> {
                        SetupScreenContent(
                            state =
                                AppSetupState(
                                    driverStatus = DriverStatus(installed = true, probed = true),
                                ),
                            isFirstRun = false,
                            initialStepIndex = 4,
                            onGlobalModeChanged = {},
                            onAutoStartChanged = {},
                            onThemeModeChanged = {},
                            onBlurEnabledChanged = {},
                            onRequestNotifications = {},
                            onOpenBatterySettings = {},
                            onOpenDriverModule = {},
                            onRecheck = {},
                            onSkip = popToHome,
                            onFinish = popToHome,
                            onBack = popToHome,
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("First Run Setup").performClick()
        assertEquals(listOf(ViperRoute.Home, ViperRoute.FirstRunSetup), currentStack.toList())
        composeRule.onNodeWithText("Skip").performClick()
        assertTrue(completed)
        assertEquals(listOf(ViperRoute.Home), currentStack.toList())

        composeRule.onNodeWithText("Re-enter Setup").performClick()
        assertEquals(listOf(ViperRoute.Home, ViperRoute.Setup), currentStack.toList())
        composeRule.onNodeWithText("Done").performClick()
        assertEquals(listOf(ViperRoute.Home), currentStack.toList())
    }
}
