package com.llsl.viper4android.ui.screens.main

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import kotlin.math.abs

const val HOME_PAGE_COUNT = 5

@Stable
class HomePagerCoordinator(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null
    private var generation: Int = 0

    fun select(target: Int) {
        if (target !in 0 until pagerState.pageCount) return
        if (target == selectedPage && !isNavigating) return

        val token = ++generation
        navJob?.cancel()
        selectedPage = target
        isNavigating = true
        navJob =
            scope.launch {
                try {
                    if (abs(target - pagerState.currentPage) > 1) {
                        pagerState.scrollToPage(target)
                    } else {
                        pagerState.springAnimateToPage(target)
                    }
                } finally {
                    if (token == generation) {
                        isNavigating = false
                        selectedPage = pagerState.currentPage
                        navJob = null
                    }
                }
            }
    }

    fun cancelAndSync() {
        ++generation
        navJob?.cancel()
        navJob = null
        isNavigating = false
        selectedPage = pagerState.currentPage
    }

    fun snapTo(target: Int) {
        if (target !in 0 until pagerState.pageCount) return
        ++generation
        navJob?.cancel()
        navJob = null
        isNavigating = false
        selectedPage = target
        pagerState.requestScrollToPage(target)
    }

    fun syncFromPager() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberHomePagerCoordinator(
    pagerState: PagerState,
    scope: CoroutineScope = rememberCoroutineScope(),
): HomePagerCoordinator =
    remember(pagerState, scope) {
        HomePagerCoordinator(pagerState, scope)
    }
