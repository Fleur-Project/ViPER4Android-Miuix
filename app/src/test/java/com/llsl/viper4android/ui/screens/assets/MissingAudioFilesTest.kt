package com.llsl.viper4android.ui.screens.assets

import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.ConvolverState
import com.llsl.viper4android.effect.DdcState
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.effect.serializeEffectPrefs
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MissingAudioFilesTest {
    private fun preset(
        id: Long,
        name: String,
        ddc: String = "",
        kernel: String = "",
    ) = Preset(
        id = id,
        name = name,
        settingsJson = settingsJson(ddc = ddc, kernel = kernel),
    )

    private fun profile(
        id: String,
        name: String,
        ddc: String = "",
        kernel: String = "",
    ) = DeviceSettings(
        deviceId = id,
        deviceName = name,
        isHeadphone = true,
        settingsJson = settingsJson(ddc = ddc, kernel = kernel),
    )

    private fun settingsJson(
        ddc: String = "",
        kernel: String = "",
    ): String =
        serializeEffectPrefs(
            EffectState(
                ddc = DdcState(enable = ddc.isNotEmpty(), device = ddc),
                convolver = ConvolverState(enable = kernel.isNotEmpty(), kernelFile = kernel),
            ),
        ).toString()

    private fun references(settingsJson: String): Pair<String, String> {
        val state = deserializeEffectPrefs(JSONObject(settingsJson), EffectState())
        return state.ddc.device to state.convolver.kernelFile
    }

    @Test
    fun listsMissingFilesAcrossPresetsAndDeviceProfiles() {
        val presets =
            listOf(
                preset(1L, "Daily", ddc = "Sony WH-1000XM4.vdc", kernel = "Warm.irs"),
                preset(2L, "Gaming", kernel = "MissingKernel.irs"),
            )
        val profiles =
            listOf(
                profile("bt:1", "Headphones", ddc = "Sony WH-1000XM4"),
            )

        val missing =
            findMissingAudioFiles(
                presets = presets,
                deviceProfiles = profiles,
                installedDdcFiles = listOf("Other.vdc"),
                installedKernelFiles = listOf("warm.IRS"),
            )

        assertEquals(2, missing.size)
        val ddc = missing.first { it.kind == PresetAssetKind.DDC }
        assertEquals("sony wh-1000xm4", ddc.key)
        assertEquals("Sony WH-1000XM4.vdc", ddc.displayName)
        assertEquals(
            listOf(
                MissingAssetOwnerKind.PRESET to "Daily",
                MissingAssetOwnerKind.DEVICE_PROFILE to "Headphones",
            ),
            ddc.owners.map { it.kind to it.name },
        )

        val kernel = missing.first { it.kind == PresetAssetKind.KERNEL }
        assertEquals("missingkernel.irs", kernel.key)
        assertEquals("MissingKernel.irs", kernel.displayName)
        assertEquals(listOf("Gaming"), kernel.owners.map { it.name })
    }

    @Test
    fun resolvesInstalledDdcWithOrWithoutVdcSuffix() {
        val presets =
            listOf(
                preset(1L, "WithoutSuffix", ddc = "Sony WH-1000XM4"),
                preset(2L, "WithSuffix", ddc = "LegacyProfile.vdc"),
            )

        val missing =
            findMissingAudioFiles(
                presets = presets,
                deviceProfiles = emptyList(),
                installedDdcFiles = listOf("Sony WH-1000XM4.vdc", "legacyprofile"),
                installedKernelFiles = emptyList(),
            )

        assertTrue(missing.isEmpty())
    }

    @Test
    fun repairingOnePresetLeavesTheOtherFlagged() {
        val first = preset(1L, "First", kernel = "SharedKernel.irs")
        val second = preset(2L, "Second", kernel = "SharedKernel.irs")
        val initial =
            findMissingAudioFiles(
                presets = listOf(first, second),
                deviceProfiles = emptyList(),
                installedDdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
            ).single()
        assertEquals(listOf("First", "Second"), initial.owners.map { it.name })

        val plan =
            planMissingAssetRepair(
                presets = listOf(first, second),
                deviceProfiles = emptyList(),
                kind = PresetAssetKind.KERNEL,
                missingKey = initial.key,
                selectedOwners = setOf(initial.owners.first()),
                replacementFileName = "Replacement.irs",
            )

        val updated = plan.updatedPresets.single()
        assertEquals(1L, updated.id)
        assertEquals("Replacement.irs", references(updated.settingsJson).second)
        assertEquals(1, plan.changedCount)

        val merged = listOf(updated, second)
        val remaining =
            findMissingAudioFiles(
                presets = merged,
                deviceProfiles = emptyList(),
                installedDdcFiles = emptyList(),
                installedKernelFiles = listOf("Replacement.irs"),
            ).single()
        assertEquals("sharedkernel.irs", remaining.key)
        assertEquals(listOf("Second"), remaining.owners.map { it.name })
    }

    @Test
    fun relinkRewritesOnlySelectedDdcReferencesAndStripsReplacementSuffix() {
        val preset = preset(1L, "Preset", ddc = "Legacy.vdc")
        val selectedProfile = profile("bt:1", "Headphones", ddc = "Legacy")
        val otherProfile = profile("speaker", "Speaker", ddc = "Other.vdc")
        val initial =
            findMissingAudioFiles(
                presets = listOf(preset),
                deviceProfiles = listOf(selectedProfile, otherProfile),
                installedDdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
            )
        val legacy = initial.first { it.key == "legacy" }
        assertEquals(
            setOf(MissingAssetOwnerKind.PRESET, MissingAssetOwnerKind.DEVICE_PROFILE),
            legacy.owners.map { it.kind }.toSet(),
        )
        val profileOwner = legacy.owners.first { it.kind == MissingAssetOwnerKind.DEVICE_PROFILE }

        val plan =
            planMissingAssetRepair(
                presets = listOf(preset),
                deviceProfiles = listOf(selectedProfile, otherProfile),
                kind = PresetAssetKind.DDC,
                missingKey = legacy.key,
                selectedOwners = setOf(profileOwner),
                replacementFileName = "NewProfile.vdc",
            )

        assertTrue(plan.updatedPresets.isEmpty())
        val updatedProfile = plan.updatedDeviceProfiles.single()
        assertEquals("bt:1", updatedProfile.deviceId)
        assertEquals("NewProfile", references(updatedProfile.settingsJson).first)

        val mergedProfiles = listOf(updatedProfile, otherProfile)
        val remaining =
            findMissingAudioFiles(
                presets = listOf(preset),
                deviceProfiles = mergedProfiles,
                installedDdcFiles = listOf("newprofile.vdc"),
                installedKernelFiles = emptyList(),
            )
        assertEquals(2, remaining.size)
        val stillLegacy = remaining.first { it.key == "legacy" }
        assertEquals(listOf(MissingAssetOwnerKind.PRESET), stillLegacy.owners.map { it.kind })
        val stillOther = remaining.first { it.key == "other" }
        assertEquals(listOf("Speaker"), stillOther.owners.map { it.name })
    }

    @Test
    fun replacementReferencesResolveDdcSuffixButKeepKernelName() {
        assertEquals("Profile", replacementAssetReference(PresetAssetKind.DDC, "Profile.VDC"))
        assertEquals("Profile", replacementAssetReference(PresetAssetKind.DDC, " Profile "))
        assertEquals("Room.irs", replacementAssetReference(PresetAssetKind.KERNEL, "Room.irs"))
        assertEquals("SONY", replacementAssetReference(PresetAssetKind.DDC, "SONY.vdc"))
    }

    @Test
    fun ignoresBlankReferencesAndMalformedSettingsJson() {
        val preset =
            Preset(
                id = 1L,
                name = "Broken",
                settingsJson = "{not json",
            )
        val missing =
            findMissingAudioFiles(
                presets = listOf(preset, preset(2L, "Empty")),
                deviceProfiles = emptyList(),
                installedDdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
            )
        assertTrue(missing.isEmpty())
    }

    @Test
    fun planReturnsEmptyWhenReplacementReferenceIsBlank() {
        val first = preset(1L, "First", kernel = "Shared.irs")
        val missing =
            findMissingAudioFiles(
                presets = listOf(first),
                deviceProfiles = emptyList(),
                installedDdcFiles = emptyList(),
                installedKernelFiles = emptyList(),
            ).single()
        val plan =
            planMissingAssetRepair(
                presets = listOf(first),
                deviceProfiles = emptyList(),
                kind = PresetAssetKind.KERNEL,
                missingKey = missing.key,
                selectedOwners = missing.owners.toSet(),
                replacementFileName = "   ",
            )
        assertTrue(plan.updatedPresets.isEmpty())
        assertTrue(plan.updatedDeviceProfiles.isEmpty())
        assertEquals(0, plan.changedCount)
    }

    @Test
    fun activeKernelHelperReturnsKernelOnlyWhenReplacedFileMatches() {
        assertEquals("Room.irs", activeKernelToReload("Room.irs", listOf("Room.irs", "Other.wav")))
        assertNull(activeKernelToReload("Room.irs", listOf("Other.wav")))
        assertNull(activeKernelToReload("", listOf("Room.irs")))
        assertNull(activeKernelToReload("room.irs", listOf("Room.irs")))
    }
}
