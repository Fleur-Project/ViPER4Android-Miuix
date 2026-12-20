package com.llsl.viper4android.ui.screens.settings

import com.llsl.viper4android.ui.screens.main.InstalledAppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterListOrderTest {
    private fun app(
        pkg: String,
        label: String,
        isSystem: Boolean = false,
    ) = InstalledAppInfo(packageName = pkg, label = label, isSystemApp = isSystem)

    @Test
    fun partitionsSelectedBeforeUnselectedAndSortsCaseInsensitively() {
        val input =
            listOf(
                app("com.example.zeta", "Zeta"),
                app("com.example.beta", "beta"),
                app("com.example.alpha", "Alpha"),
                app("com.example.delta", "Delta"),
            )
        val pinned = setOf("com.example.zeta", "com.example.beta")

        val result = partitionAppFilterApps(input, pinned)

        assertEquals(
            listOf("com.example.beta", "com.example.zeta"),
            result.selected.map { it.packageName },
        )
        assertEquals(
            listOf("com.example.alpha", "com.example.delta"),
            result.unselected.map { it.packageName },
        )
    }

    @Test
    fun breaksLabelTiesByPackageName() {
        val input =
            listOf(
                app("com.work.music", "Music"),
                app("com.personal.music", "music"),
                app("com.z.player", "Player"),
                app("com.a.player", "player"),
            )
        val pinned = setOf("com.work.music", "com.personal.music")

        val result = partitionAppFilterApps(input, pinned)

        assertEquals(
            listOf("com.personal.music", "com.work.music"),
            result.selected.map { it.packageName },
        )
        assertEquals(
            listOf("com.a.player", "com.z.player"),
            result.unselected.map { it.packageName },
        )
    }

    @Test
    fun handlesEmptyPinnedAllSelectedAndEmptyInput() {
        val input =
            listOf(
                app("com.example.b", "B"),
                app("com.example.a", "A"),
            )

        val noneSelected = partitionAppFilterApps(input, emptySet())
        assertTrue(noneSelected.selected.isEmpty())
        assertEquals(listOf("com.example.a", "com.example.b"), noneSelected.unselected.map { it.packageName })

        val allSelected = partitionAppFilterApps(input, setOf("com.example.a", "com.example.b"))
        assertEquals(listOf("com.example.a", "com.example.b"), allSelected.selected.map { it.packageName })
        assertTrue(allSelected.unselected.isEmpty())

        val empty = partitionAppFilterApps(emptyList(), setOf("com.example.a"))
        assertTrue(empty.selected.isEmpty())
        assertTrue(empty.unselected.isEmpty())
    }

    @Test
    fun ignoresPinnedPackagesNotPresentInVisibleApps() {
        val input =
            listOf(
                app("com.example.visible", "Visible"),
                app("com.example.other", "Other"),
            )
        val pinned = setOf("com.example.visible", "com.android.hidden.system")

        val result = partitionAppFilterApps(input, pinned)

        assertEquals(listOf("com.example.visible"), result.selected.map { it.packageName })
        assertEquals(listOf("com.example.other"), result.unselected.map { it.packageName })
    }
}
