package com.llsl.viper4android.ui.screens.preset

import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.ui.screens.preset.components.buildCloudSectionData
import com.llsl.viper4android.ui.screens.preset.components.isItemInstalled
import com.llsl.viper4android.ui.screens.preset.components.partitionCloudItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSectionDataTest {
    private val comparator =
        compareBy<CloudRepoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.displayName }
            .thenBy { it.path }

    private fun item(
        displayName: String,
        kind: CloudResourceKind = CloudResourceKind.PRESET,
        fileName: String = "$displayName.json",
        path: String = "presets/$fileName",
    ) = CloudRepoItem(
        path = path,
        fileName = fileName,
        displayName = displayName,
        kind = kind,
        sizeBytes = 1024L,
        sha = "abc",
    )

    @Test
    fun buildCloudSectionDataSeparatesSavedAndIndexesOnlyAvailableItems() {
        val items =
            listOf(
                item("Zeta"),
                item("Alpha"),
                item("Beta"),
                item("Gamma"),
            )
        val savedNames = setOf("Zeta", "Alpha")

        val data =
            buildCloudSectionData(
                items = items,
                comparator = comparator,
                isSaved = { it.displayName in savedNames },
            )

        assertFalse(data.isEmpty)
        assertEquals(listOf("Alpha", "Zeta"), data.savedItems.map { it.displayName })
        assertEquals(listOf("Beta", "Gamma"), data.availableIndexed.sortedItems.map { it.displayName })
        assertEquals(mapOf('B' to 0, 'G' to 1), data.availableIndexed.sectionFirstIndex)
        assertEquals(listOf('B', 'G'), data.availableIndexed.indexToSection)
    }

    @Test
    fun partitionCloudItemsPlacesSavedBeforeAvailableSorted() {
        val items =
            listOf(
                item("Delta"),
                item("charlie"),
                item("Alpha"),
                item("Bravo"),
            )
        val savedNames = setOf("Delta", "Bravo")

        val ordered =
            partitionCloudItems(
                items = items,
                comparator = comparator,
                isSaved = { it.displayName in savedNames },
            )

        assertEquals(listOf("Bravo", "Delta", "Alpha", "charlie"), ordered.map { it.displayName })
    }

    @Test
    fun buildCloudSectionDataHandlesNoneAllAndEmptyInput() {
        val items = listOf(item("Beta"), item("Alpha"))

        val noneSaved = buildCloudSectionData(items, comparator) { false }
        assertFalse(noneSaved.isEmpty)
        assertTrue(noneSaved.savedItems.isEmpty())
        assertEquals(listOf("Alpha", "Beta"), noneSaved.availableIndexed.sortedItems.map { it.displayName })

        val allSaved = buildCloudSectionData(items, comparator) { true }
        assertFalse(allSaved.isEmpty)
        assertEquals(listOf("Alpha", "Beta"), allSaved.savedItems.map { it.displayName })
        assertTrue(allSaved.availableIndexed.sortedItems.isEmpty())
        assertTrue(allSaved.availableIndexed.sectionFirstIndex.isEmpty())

        val empty = buildCloudSectionData(emptyList(), comparator) { true }
        assertTrue(empty.isEmpty)
    }

    @Test
    fun isItemInstalledMatchesPresetsAndDdcsByDisplayNameAndKernelsByFileName() {
        val preset = item("Bass Boost", CloudResourceKind.PRESET, fileName = "Bass Boost.json", path = "p/1")
        val ddc = item("Sony WH", CloudResourceKind.DDC, fileName = "Sony WH.vdc", path = "d/1")
        val kernel = item("Tube Warm", CloudResourceKind.KERNEL, fileName = "tube_warm.irs", path = "k/1")

        assertTrue(isItemInstalled(preset, setOf("Bass Boost"), emptySet(), emptySet()))
        assertFalse(isItemInstalled(preset, setOf("Bass Boost.json"), emptySet(), emptySet()))

        assertTrue(isItemInstalled(ddc, emptySet(), setOf("Sony WH"), emptySet()))
        assertFalse(isItemInstalled(ddc, emptySet(), setOf("Sony WH.vdc"), emptySet()))

        assertTrue(isItemInstalled(kernel, emptySet(), emptySet(), setOf("tube_warm.irs")))
        assertFalse(isItemInstalled(kernel, emptySet(), emptySet(), setOf("Tube Warm")))
    }
}
