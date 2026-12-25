package com.llsl.viper4android.data.backup

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset

@Immutable
enum class BackupRestoreConflictPolicy {
    KeepLocal,
    UseBackup,
}

@Immutable
enum class BackupPresetAction {
    Add,
    Replace,
    Skip,
}

@Immutable
data class BackupPresetSummary(
    val name: String,
    val isFavorite: Boolean,
)

@Immutable
data class BackupExistingPreset(
    val id: Long,
    val isFavorite: Boolean,
)

@Immutable
data class BackupRestorePreview(
    val manifest: BackupManifest,
    val archiveVersion: Int,
    val presets: List<BackupPresetSummary> = emptyList(),
    val existingPresets: Map<String, BackupExistingPreset> = emptyMap(),
) {
    val presetConflicts: Int
        get() = presets.count { it.name in existingPresets }
}

@Immutable
data class BackupPresetPreviewItem(
    val name: String,
    val action: BackupPresetAction,
    val isFavorite: Boolean,
)

@Immutable
data class PresetRestorePlan(
    val deleteAll: Boolean = false,
    val toInsert: List<Preset> = emptyList(),
    val toInsertSourceIds: List<Long> = emptyList(),
    val toUpdate: List<Preset> = emptyList(),
    val matchedIdMap: Map<Long, Long> = emptyMap(),
    val preview: List<BackupPresetPreviewItem> = emptyList(),
) {
    val restoredCount: Int
        get() = preview.count { it.action != BackupPresetAction.Skip }
}

object BackupRestorePlanner {
    fun previewPresets(
        preview: BackupRestorePreview,
        mode: BackupRestoreMode,
        conflictPolicy: BackupRestoreConflictPolicy,
    ): List<BackupPresetPreviewItem> =
        preview.presets.map { item ->
            val existing = preview.existingPresets[item.name]
            BackupPresetPreviewItem(
                name = item.name,
                action = displayAction(existing != null, mode, conflictPolicy),
                isFavorite = resolveFavorite(item.isFavorite, existing, preview.archiveVersion),
            )
        }

    fun planPresets(
        incoming: List<Preset>,
        existing: Map<String, BackupExistingPreset>,
        mode: BackupRestoreMode,
        conflictPolicy: BackupRestoreConflictPolicy,
        archiveVersion: Int,
    ): PresetRestorePlan {
        val toInsert = mutableListOf<Preset>()
        val toInsertSourceIds = mutableListOf<Long>()
        val toUpdate = mutableListOf<Preset>()
        val matchedIdMap = LinkedHashMap<Long, Long>()
        val preview = mutableListOf<BackupPresetPreviewItem>()
        incoming.forEach { preset ->
            val match = existing[preset.name]
            val favorite = resolveFavorite(preset.isFavorite, match, archiveVersion)
            val action = displayAction(match != null, mode, conflictPolicy)
            preview += BackupPresetPreviewItem(preset.name, action, favorite)
            when {
                action == BackupPresetAction.Skip -> {
                    if (match != null && preset.id > 0L) {
                        matchedIdMap[preset.id] = match.id
                    }
                }

                mode == BackupRestoreMode.Replace || action == BackupPresetAction.Add -> {
                    toInsert += preset.copy(id = 0, isFavorite = favorite)
                    toInsertSourceIds += preset.id.takeIf { it > 0L } ?: 0L
                }

                else -> {
                    toUpdate += preset.copy(id = match?.id ?: 0, isFavorite = favorite)
                    if (match != null && preset.id > 0L) {
                        matchedIdMap[preset.id] = match.id
                    }
                }
            }
        }
        return PresetRestorePlan(
            deleteAll = mode == BackupRestoreMode.Replace,
            toInsert = toInsert,
            toInsertSourceIds = toInsertSourceIds,
            toUpdate = toUpdate,
            matchedIdMap = matchedIdMap,
            preview = preview,
        )
    }

    fun buildPresetIdMap(
        plan: PresetRestorePlan,
        insertedIds: List<Long>,
    ): Map<Long, Long> {
        val idMap = LinkedHashMap<Long, Long>(plan.matchedIdMap.size + insertedIds.size)
        idMap.putAll(plan.matchedIdMap)
        val count = minOf(plan.toInsertSourceIds.size, insertedIds.size)
        for (index in 0 until count) {
            val sourceId = plan.toInsertSourceIds[index]
            val localId = insertedIds[index]
            if (sourceId > 0L && localId > 0L) {
                idMap[sourceId] = localId
            }
        }
        return idMap
    }

    fun planFavoriteOrders(
        incomingOrders: Map<String, List<Long>>,
        existingOrders: Map<String, List<Long>>,
        presetIdMap: Map<Long, Long>,
        mode: BackupRestoreMode,
        conflictPolicy: BackupRestoreConflictPolicy,
    ): Map<String, List<Long>> {
        if (incomingOrders.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, List<Long>>()
        for ((deviceId, backupIds) in incomingOrders) {
            if (deviceId.isBlank()) continue
            val remapped = FavoriteRotation.remapIds(backupIds, presetIdMap)
            val existing = FavoriteRotation.sanitizeIds(existingOrders[deviceId].orEmpty())
            val merged =
                when {
                    mode == BackupRestoreMode.Replace -> remapped
                    conflictPolicy == BackupRestoreConflictPolicy.UseBackup -> (remapped + existing).distinct()
                    else -> (existing + remapped).distinct()
                }
            if (merged.isNotEmpty()) {
                result[deviceId] = merged
            }
        }
        return result
    }

    private fun displayAction(
        existsLocally: Boolean,
        mode: BackupRestoreMode,
        conflictPolicy: BackupRestoreConflictPolicy,
    ): BackupPresetAction =
        when {
            mode == BackupRestoreMode.Replace -> if (existsLocally) BackupPresetAction.Replace else BackupPresetAction.Add
            !existsLocally -> BackupPresetAction.Add
            conflictPolicy == BackupRestoreConflictPolicy.UseBackup -> BackupPresetAction.Replace
            else -> BackupPresetAction.Skip
        }

    private fun resolveFavorite(
        incomingFavorite: Boolean,
        existing: BackupExistingPreset?,
        archiveVersion: Int,
    ): Boolean =
        if (archiveVersion >= BACKUP_ARCHIVE_VERSION) {
            incomingFavorite
        } else {
            existing?.isFavorite ?: false
        }
}
