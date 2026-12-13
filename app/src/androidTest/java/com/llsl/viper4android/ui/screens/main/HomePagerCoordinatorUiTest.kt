package com.llsl.viper4android.ui.screens.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text

class HomePagerCoordinatorUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectSnapAndCancelSyncCoordinatorWithPagerState() {
        lateinit var coordinator: HomePagerCoordinator
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                val pagerState = rememberPagerState(pageCount = { HOME_PAGE_COUNT })
                coordinator = rememberHomePagerCoordinator(pagerState)
                Column {
                    Button(onClick = { coordinator.select(3) }) { Text("Select 3") }
                    Button(onClick = { coordinator.snapTo(1) }) { Text("Snap 1") }
                    Button(onClick = { coordinator.cancelAndSync() }) { Text("Cancel") }
                    HorizontalPager(state = pagerState, overscrollEffect = null) { page ->
                        Text("Page $page")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Select 3").performClick()
        composeRule.waitForIdle()
        assertEquals(3, coordinator.selectedPage)
        assertEquals(3, coordinator.pagerState.currentPage)
        assertFalse(coordinator.isNavigating)

        composeRule.onNodeWithText("Snap 1").performClick()
        composeRule.waitForIdle()
        assertEquals(1, coordinator.selectedPage)
        assertEquals(1, coordinator.pagerState.currentPage)
        assertFalse(coordinator.isNavigating)

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        coordinator.syncFromPager()
        assertEquals(1, coordinator.selectedPage)
        assertFalse(coordinator.isNavigating)
    }
}
