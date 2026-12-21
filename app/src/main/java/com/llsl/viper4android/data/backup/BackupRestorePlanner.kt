package com.llsl.viper4android.data.backup

import androidx.compose.runtime.Immutable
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
    val toUpdate: List<Preset> = emptyList(),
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
        val toUpdate = mutableListOf<Preset>()
        val preview = mutableListOf<BackupPresetPreviewItem>()
        incoming.forEach { preset ->
            val match = existing[preset.name]
            val favorite = resolveFavorite(preset.isFavorite, match, archiveVersion)
            val action = displayAction(match != null, mode, conflictPolicy)
            preview += BackupPresetPreviewItem(preset.name, action, favorite)
            when {
                action == BackupPresetAction.Skip -> {}

                mode == BackupRestoreMode.Replace || action == BackupPresetAction.Add -> {
                    toInsert += preset.copy(id = 0, isFavorite = favorite)
                }

                else -> {
                    toUpdate += preset.copy(id = match?.id ?: 0, isFavorite = favorite)
                }
            }
        }
        return PresetRestorePlan(
            deleteAll = mode == BackupRestoreMode.Replace,
            toInsert = toInsert,
            toUpdate = toUpdate,
            preview = preview,
        )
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
