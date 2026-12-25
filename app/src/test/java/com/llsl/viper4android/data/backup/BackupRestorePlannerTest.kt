package com.llsl.viper4android.data.backup

import com.llsl.viper4android.data.model.Preset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRestorePlannerTest {
    private fun preset(
        name: String,
        favorite: Boolean = false,
        settingsJson: String = "{\"schemaVersion\":2.1}",
    ) = Preset(name = name, settingsJson = settingsJson, isFavorite = favorite)

    @Test
    fun freshRestoreKeepsFavoriteStars() {
        val plan =
            BackupRestorePlanner.planPresets(
                incoming = listOf(preset("Daily", favorite = true), preset("Gaming")),
                existing = emptyMap(),
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )

        assertEquals(2, plan.toInsert.size)
        assertTrue(plan.toInsert.first { it.name == "Daily" }.isFavorite)
        assertFalse(plan.toInsert.first { it.name == "Gaming" }.isFavorite)
        assertTrue(plan.toUpdate.isEmpty())
        assertEquals(2, plan.restoredCount)
    }

    @Test
    fun mergingLegacyArchivePreservesExistingStars() {
        val existing = mapOf("Daily" to BackupExistingPreset(id = 7L, isFavorite = true))
        val plan =
            BackupRestorePlanner.planPresets(
                incoming = listOf(preset("Daily", favorite = false)),
                existing = existing,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.UseBackup,
                archiveVersion = LEGACY_BACKUP_ARCHIVE_VERSION,
            )

        val updated = plan.toUpdate.single()
        assertEquals(7L, updated.id)
        assertTrue(updated.isFavorite)
    }

    @Test
    fun mergingLegacyArchiveAddsNewPresetsUnstarred() {
        val plan =
            BackupRestorePlanner.planPresets(
                incoming = listOf(preset("Legacy", favorite = false)),
                existing = emptyMap(),
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
                archiveVersion = LEGACY_BACKUP_ARCHIVE_VERSION,
            )

        assertFalse(plan.toInsert.single().isFavorite)
    }

    @Test
    fun sameNamePresetsRequireExplicitReplaceChoice() {
        val existing = mapOf("Daily" to BackupExistingPreset(id = 5L, isFavorite = false))
        val incoming = listOf(preset("Daily", favorite = true))

        val keepPlan =
            BackupRestorePlanner.planPresets(
                incoming = incoming,
                existing = existing,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )
        assertTrue(keepPlan.toUpdate.isEmpty())
        assertTrue(keepPlan.toInsert.isEmpty())
        assertEquals(0, keepPlan.restoredCount)
        assertEquals(BackupPresetAction.Skip, keepPlan.preview.single().action)

        val replacePlan =
            BackupRestorePlanner.planPresets(
                incoming = incoming,
                existing = existing,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.UseBackup,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )
        val updated = replacePlan.toUpdate.single()
        assertEquals(5L, updated.id)
        assertTrue(updated.isFavorite)
        assertEquals(BackupPresetAction.Replace, replacePlan.preview.single().action)
        assertEquals(1, replacePlan.restoredCount)
    }

    @Test
    fun replaceModeReinsertsAllPresetsWithArchiveStars() {
        val existing = mapOf("Daily" to BackupExistingPreset(id = 3L, isFavorite = false))
        val plan =
            BackupRestorePlanner.planPresets(
                incoming = listOf(preset("Daily", favorite = true)),
                existing = existing,
                mode = BackupRestoreMode.Replace,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )

        assertTrue(plan.deleteAll)
        assertTrue(plan.toUpdate.isEmpty())
        val inserted = plan.toInsert.single()
        assertEquals(0L, inserted.id)
        assertTrue(inserted.isFavorite)
        assertEquals(BackupPresetAction.Replace, plan.preview.single().action)
        assertEquals(1, plan.restoredCount)
    }

    @Test
    fun previewMatchesPlanAcrossModesAndConflictChoices() {
        val preview =
            BackupRestorePreview(
                manifest = BackupManifest(version = BACKUP_ARCHIVE_VERSION, presetCount = 2),
                archiveVersion = BACKUP_ARCHIVE_VERSION,
                presets =
                    listOf(
                        BackupPresetSummary(name = "Daily", isFavorite = true),
                        BackupPresetSummary(name = "New", isFavorite = false),
                    ),
                existingPresets = mapOf("Daily" to BackupExistingPreset(id = 1L, isFavorite = false)),
            )
        assertEquals(1, preview.presetConflicts)

        val mergeItems = BackupRestorePlanner.previewPresets(preview, BackupRestoreMode.Merge, BackupRestoreConflictPolicy.KeepLocal)
        assertEquals(
            listOf(BackupPresetAction.Skip, BackupPresetAction.Add),
            mergeItems.map { it.action },
        )
        assertTrue(mergeItems.first().isFavorite)

        val mergeReplaceItems =
            BackupRestorePlanner.previewPresets(preview, BackupRestoreMode.Merge, BackupRestoreConflictPolicy.UseBackup)
        assertEquals(
            listOf(BackupPresetAction.Replace, BackupPresetAction.Add),
            mergeReplaceItems.map { it.action },
        )

        val replaceItems =
            BackupRestorePlanner.previewPresets(preview, BackupRestoreMode.Replace, BackupRestoreConflictPolicy.KeepLocal)
        assertEquals(
            listOf(BackupPresetAction.Replace, BackupPresetAction.Add),
            replaceItems.map { it.action },
        )
    }

    @Test
    fun remapsFavoriteOrdersForAddedReplacedAndSkippedPresets() {
        val existing = mapOf("Daily" to BackupExistingPreset(id = 5L, isFavorite = true))
        val incoming =
            listOf(
                Preset(id = 10L, name = "Daily", settingsJson = "{}", isFavorite = true),
                Preset(id = 20L, name = "Rock", settingsJson = "{}", isFavorite = true),
            )
        val incomingOrders = mapOf("speaker" to listOf(20L, 999L, 10L))
        val existingOrders = mapOf("speaker" to listOf(5L, 7L))

        val keepPlan =
            BackupRestorePlanner.planPresets(
                incoming = incoming,
                existing = existing,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )
        val keepIdMap = BackupRestorePlanner.buildPresetIdMap(keepPlan, insertedIds = listOf(42L))
        assertEquals(mapOf(10L to 5L, 20L to 42L), keepIdMap)
        val keepOrders =
            BackupRestorePlanner.planFavoriteOrders(
                incomingOrders = incomingOrders,
                existingOrders = existingOrders,
                presetIdMap = keepIdMap,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
            )
        assertEquals(listOf(5L, 7L, 42L), keepOrders["speaker"])

        val useBackupPlan =
            BackupRestorePlanner.planPresets(
                incoming = incoming,
                existing = existing,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.UseBackup,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )
        val useBackupIdMap = BackupRestorePlanner.buildPresetIdMap(useBackupPlan, insertedIds = listOf(43L))
        assertEquals(mapOf(10L to 5L, 20L to 43L), useBackupIdMap)
        val useBackupOrders =
            BackupRestorePlanner.planFavoriteOrders(
                incomingOrders = incomingOrders,
                existingOrders = existingOrders,
                presetIdMap = useBackupIdMap,
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.UseBackup,
            )
        assertEquals(listOf(43L, 5L, 7L), useBackupOrders["speaker"])

        val replacePlan =
            BackupRestorePlanner.planPresets(
                incoming = incoming,
                existing = existing,
                mode = BackupRestoreMode.Replace,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
                archiveVersion = BACKUP_ARCHIVE_VERSION,
            )
        val replaceIdMap = BackupRestorePlanner.buildPresetIdMap(replacePlan, insertedIds = listOf(100L, 101L))
        assertEquals(mapOf(10L to 100L, 20L to 101L), replaceIdMap)
        val replaceOrders =
            BackupRestorePlanner.planFavoriteOrders(
                incomingOrders = incomingOrders,
                existingOrders = existingOrders,
                presetIdMap = replaceIdMap,
                mode = BackupRestoreMode.Replace,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
            )
        assertEquals(listOf(101L, 100L), replaceOrders["speaker"])
    }

    @Test
    fun emptyIncomingOrdersReturnEmptyPlan() {
        val result =
            BackupRestorePlanner.planFavoriteOrders(
                incomingOrders = emptyMap(),
                existingOrders = mapOf("speaker" to listOf(5L)),
                presetIdMap = mapOf(10L to 5L),
                mode = BackupRestoreMode.Merge,
                conflictPolicy = BackupRestoreConflictPolicy.KeepLocal,
            )
        assertTrue(result.isEmpty())
    }
}
