package com.llsl.viper4android.ui.navigation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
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
}
