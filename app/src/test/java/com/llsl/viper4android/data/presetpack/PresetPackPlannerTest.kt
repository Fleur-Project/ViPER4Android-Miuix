package com.llsl.viper4android.data.presetpack

import com.llsl.viper4android.data.model.Preset
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetPackPlannerTest {
    private val payload =
        PresetPackPayload(
            presets =
                listOf(
                    Preset(id = 0L, name = "Shared A", settingsJson = """{"convolver":{"kernelFile":"room.irs"}}"""),
                    Preset(id = 0L, name = "Shared B", settingsJson = """{"convolver":{"kernelFile":"room.irs"}}"""),
                    Preset(id = 0L, name = "Existing", settingsJson = """{"schemaVersion":2.1}"""),
                ),
            ddcFiles = mapOf("Sony.vdc" to "new-ddc".toByteArray()),
            kernelFiles = mapOf("room.irs" to "new-kernel".toByteArray()),
        )

    @Test
    fun cleanImportInsertsBothPresetsAndOneKernelCopy() {
        val plan =
            planPresetPackImport(
                payload = payload,
                existingPresets = emptyMap(),
                existingDdcFiles = emptyMap(),
                existingKernelFiles = emptyMap(),
                presetPolicy = PresetPackConflictPolicy.KeepLocal,
                assetPolicy = PresetPackConflictPolicy.KeepLocal,
            )

        assertEquals(3, plan.toInsert.size)
        assertTrue(plan.toUpdate.isEmpty())
        assertEquals(setOf("room.irs"), plan.kernelFilesToWrite.keys)
        assertEquals(setOf("Sony.vdc"), plan.ddcFilesToWrite.keys)
        assertArrayEquals("new-kernel".toByteArray(), plan.kernelFilesToWrite["room.irs"])
        assertEquals(3, plan.importedPresetCount)
        assertEquals(0, plan.skippedPresetCount)
    }

    @Test
    fun reportsPresetAndAssetConflictsBeforeImport() {
        val conflicts =
            findPresetPackConflicts(
                payload = payload,
                existingPresetNames = setOf("Existing"),
                existingDdcFiles = mapOf("Sony.vdc" to "old-ddc".toByteArray()),
                existingKernelFiles = mapOf("room.irs" to "new-kernel".toByteArray()),
            )

        assertEquals(listOf("Existing"), conflicts.presetNames)
        assertEquals(1, conflicts.presetConflictCount)
        assertEquals(listOf(PresetPackAssetConflict(PresetPackAssetKind.DDC, "Sony.vdc")), conflicts.assetConflicts)
        assertTrue(conflicts.hasConflicts)
    }

    @Test
    fun keepLocalSkipsConflictsWhileUsePackReplacesThem() {
        val existingPresets = mapOf("Existing" to PresetPackExistingPreset(id = 42L, isFavorite = true))
        val existingDdc = mapOf("Sony.vdc" to "old-ddc".toByteArray())
        val existingKernels = mapOf("room.irs" to "new-kernel".toByteArray())

        val keep =
            planPresetPackImport(
                payload = payload,
                existingPresets = existingPresets,
                existingDdcFiles = existingDdc,
                existingKernelFiles = existingKernels,
                presetPolicy = PresetPackConflictPolicy.KeepLocal,
                assetPolicy = PresetPackConflictPolicy.KeepLocal,
            )
        assertEquals(2, keep.toInsert.size)
        assertTrue(keep.toUpdate.isEmpty())
        assertEquals(1, keep.skippedPresetCount)
        assertTrue(keep.ddcFilesToWrite.isEmpty())
        assertTrue(keep.kernelFilesToWrite.isEmpty())
        assertEquals(
            PresetPackPresetAction.Skip,
            keep.presetPreview.single { it.name == "Existing" }.action,
        )
        assertEquals(
            PresetPackAssetAction.KeepSame,
            keep.assetPreview.single { it.kind == PresetPackAssetKind.KERNEL }.action,
        )
        assertFalse(keep.assetPreview.any { it.action == PresetPackAssetAction.Add && it.kind == PresetPackAssetKind.KERNEL })

        val usePack =
            planPresetPackImport(
                payload = payload,
                existingPresets = existingPresets,
                existingDdcFiles = existingDdc,
                existingKernelFiles = existingKernels,
                presetPolicy = PresetPackConflictPolicy.UsePack,
                assetPolicy = PresetPackConflictPolicy.UsePack,
            )
        assertEquals(2, usePack.toInsert.size)
        assertEquals(42L, usePack.toUpdate.single().id)
        assertEquals(3, usePack.importedPresetCount)
        assertEquals(setOf("Sony.vdc"), usePack.ddcFilesToWrite.keys)
        // Same kernel bytes do not need to be rewritten even when UsePack is selected.
        assertTrue(usePack.kernelFilesToWrite.isEmpty())
    }
}
