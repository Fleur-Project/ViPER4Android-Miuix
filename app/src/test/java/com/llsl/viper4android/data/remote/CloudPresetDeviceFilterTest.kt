package com.llsl.viper4android.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class CloudPresetDeviceFilterTest {
    private fun preset(displayName: String) =
        CloudRepoItem(
            path = "Preset/$displayName.json",
            fileName = "$displayName.json",
            displayName = displayName,
            kind = CloudResourceKind.PRESET,
            sizeBytes = 1024L,
            sha = "abc",
        )

    @Test
    fun classifiesModernAndLegacyOutputSuffixesAccurately() {
        assertEquals(CloudPresetDeviceFilter.SPEAKER, preset("60s_Radio-speaker").deviceFilter)
        assertEquals(CloudPresetDeviceFilter.HEADSET, preset("AKG_BASS-headset").deviceFilter)
        assertEquals(CloudPresetDeviceFilter.BLUETOOTH, preset("Adi-bluetooth").deviceFilter)
        assertEquals(CloudPresetDeviceFilter.USB, preset("Auriculares-usb").deviceFilter)

        assertEquals(CloudPresetDeviceFilter.SPEAKER, preset("Zombiefelix-speaker-Legacy").deviceFilter)
        assertEquals(CloudPresetDeviceFilter.HEADSET, preset("Zombiefelix-headset-Legacy").deviceFilter)
        assertEquals(CloudPresetDeviceFilter.BLUETOOTH, preset("wrongway213-bluetooth-Legacy").deviceFilter)
        assertEquals(CloudPresetDeviceFilter.USB, preset("jacobh25_headset_Profile-usb-Legacy").deviceFilter)
    }

    @Test
    fun prioritizesTrailingRouteOverEmbeddedKeywordsAndLeavesUnmatchedUnderAllOnly() {
        assertEquals(
            CloudPresetDeviceFilter.BLUETOOTH,
            preset("sonophilos-Speakers-bluetooth-Legacy").deviceFilter,
        )
        assertEquals(
            CloudPresetDeviceFilter.HEADSET,
            preset("sonophilos-Speakers-headset-Legacy").deviceFilter,
        )
        assertEquals(CloudPresetDeviceFilter.ALL, preset("CustomPreset").deviceFilter)

        val ddcItem =
            CloudRepoItem(
                path = "DDC/SpeakerTest.vdc",
                fileName = "SpeakerTest.vdc",
                displayName = "SpeakerTest",
                kind = CloudResourceKind.DDC,
                sizeBytes = 512L,
                sha = "def",
            )
        assertEquals(CloudPresetDeviceFilter.ALL, ddcItem.deviceFilter)
    }

    @Test
    fun filtersPresetListBySelectedDeviceRoute() {
        val items =
            listOf(
                preset("Alpha-speaker"),
                preset("Beta-headset"),
                preset("Gamma-bluetooth-Legacy"),
                preset("Delta-usb"),
                preset("Unknown"),
            )
        assertEquals(items, items.filterByPresetDevice(CloudPresetDeviceFilter.ALL))
        assertEquals(listOf("Alpha-speaker"), items.filterByPresetDevice(CloudPresetDeviceFilter.SPEAKER).map { it.displayName })
        assertEquals(listOf("Beta-headset"), items.filterByPresetDevice(CloudPresetDeviceFilter.HEADSET).map { it.displayName })
        assertEquals(
            listOf("Gamma-bluetooth-Legacy"),
            items.filterByPresetDevice(CloudPresetDeviceFilter.BLUETOOTH).map { it.displayName },
        )
        assertEquals(listOf("Delta-usb"), items.filterByPresetDevice(CloudPresetDeviceFilter.USB).map { it.displayName })
    }
}
