package com.llsl.viper4android.ui.screens.preset.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.remote.CloudResourceKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val CLOUD_PAGE_COUNT = 3

@Stable
internal class CloudTabCoordinator(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    var selectedTab by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null
    private var generation = 0

    fun select(target: Int) {
        if (target !in 0 until pagerState.pageCount) return
        if (target == selectedTab && !isNavigating) return

        val token = ++generation
        navJob?.cancel()
        selectedTab = target
        isNavigating = true
        navJob =
            scope.launch {
                try {
                    pagerState.scrollToPage(target)
                } finally {
                    if (token == generation) {
                        isNavigating = false
                        selectedTab = pagerState.currentPage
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
        selectedTab = pagerState.currentPage
    }

    fun syncFromPager() {
        if (!isNavigating && selectedTab != pagerState.currentPage) {
            selectedTab = pagerState.currentPage
        }
    }
}

@Composable
internal fun CloudResourceKind.localizedLabel(): String =
    when (this) {
        CloudResourceKind.PRESET -> stringResource(R.string.cloud_tab_presets)
        CloudResourceKind.DDC -> stringResource(R.string.cloud_tab_ddc)
        CloudResourceKind.KERNEL -> stringResource(R.string.cloud_tab_kernels)
    }
