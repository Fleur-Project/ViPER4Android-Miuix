package com.llsl.viper4android.data.presetpack

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.Preset

@Immutable
enum class PresetPackConflictPolicy {
    KeepLocal,
    UsePack,
}

@Immutable
data class PresetPackExistingPreset(
    val id: Long,
    val isFavorite: Boolean,
)

@Immutable
enum class PresetPackPresetAction {
    Add,
    Replace,
    Skip,
}

@Immutable
data class PresetPackPresetPreview(
    val name: String,
    val isFavorite: Boolean,
    val action: PresetPackPresetAction,
)

@Immutable
enum class PresetPackAssetKind {
    DDC,
    KERNEL,
}

@Immutable
data class PresetPackAssetConflict(
    val kind: PresetPackAssetKind,
    val fileName: String,
)

@Immutable
data class PresetPackConflictSummary(
    val presetNames: List<String> = emptyList(),
    val assetConflicts: List<PresetPackAssetConflict> = emptyList(),
) {
    val presetConflictCount: Int get() = presetNames.size
    val assetConflictCount: Int get() = assetConflicts.size
    val hasConflicts: Boolean get() = presetNames.isNotEmpty() || assetConflicts.isNotEmpty()
}

@Immutable
enum class PresetPackAssetAction {
    Add,
    Replace,
    KeepExisting,
    KeepSame,
}

@Immutable
data class PresetPackAssetPreview(
    val kind: PresetPackAssetKind,
    val fileName: String,
    val action: PresetPackAssetAction,
)

data class PresetPackImportPlan(
    val toInsert: List<Preset>,
    val toUpdate: List<Preset>,
    val ddcFilesToWrite: Map<String, ByteArray>,
    val kernelFilesToWrite: Map<String, ByteArray>,
    val presetPreview: List<PresetPackPresetPreview>,
    val assetPreview: List<PresetPackAssetPreview>,
) {
    val importedPresetCount: Int get() = toInsert.size + toUpdate.size
    val skippedPresetCount: Int get() = presetPreview.count { it.action == PresetPackPresetAction.Skip }
    val writtenAssetCount: Int get() = ddcFilesToWrite.size + kernelFilesToWrite.size
    val skippedAssetCount: Int get() =
        assetPreview.count {
            it.action != PresetPackAssetAction.Add &&
                it.action != PresetPackAssetAction.Replace
        }
}

fun findPresetPackConflicts(
    payload: PresetPackPayload,
    existingPresetNames: Set<String>,
    existingDdcFiles: Map<String, ByteArray>,
    existingKernelFiles: Map<String, ByteArray>,
): PresetPackConflictSummary {
    val presetNames = payload.presets.map { it.name.trim() }.filter { it in existingPresetNames }
    val assetConflicts = mutableListOf<PresetPackAssetConflict>()
    payload.ddcFiles.toSortedMap().forEach { (name, bytes) ->
        val existing = existingDdcFiles[name] ?: return@forEach
        if (!existing.contentEquals(bytes)) {
            assetConflicts += PresetPackAssetConflict(PresetPackAssetKind.DDC, name)
        }
    }
    payload.kernelFiles.toSortedMap().forEach { (name, bytes) ->
        val existing = existingKernelFiles[name] ?: return@forEach
        if (!existing.contentEquals(bytes)) {
            assetConflicts += PresetPackAssetConflict(PresetPackAssetKind.KERNEL, name)
        }
    }
    return PresetPackConflictSummary(
        presetNames = presetNames,
        assetConflicts = assetConflicts,
    )
}

fun planPresetPackImport(
    payload: PresetPackPayload,
    existingPresets: Map<String, PresetPackExistingPreset>,
    existingDdcFiles: Map<String, ByteArray>,
    existingKernelFiles: Map<String, ByteArray>,
    presetPolicy: PresetPackConflictPolicy,
    assetPolicy: PresetPackConflictPolicy,
): PresetPackImportPlan {
    val toInsert = mutableListOf<Preset>()
    val toUpdate = mutableListOf<Preset>()
    val presetPreview = mutableListOf<PresetPackPresetPreview>()
    payload.presets.forEach { preset ->
        val name = preset.name.trim()
        val existing = existingPresets[name]
        when {
            existing == null -> {
                toInsert += preset.copy(id = 0, name = name)
                presetPreview += PresetPackPresetPreview(name, preset.isFavorite, PresetPackPresetAction.Add)
            }

            presetPolicy == PresetPackConflictPolicy.KeepLocal -> {
                presetPreview += PresetPackPresetPreview(name, existing.isFavorite, PresetPackPresetAction.Skip)
            }

            else -> {
                toUpdate += preset.copy(id = existing.id, name = name)
                presetPreview += PresetPackPresetPreview(name, preset.isFavorite, PresetPackPresetAction.Replace)
            }
        }
    }

    val ddcToWrite = LinkedHashMap<String, ByteArray>()
    val kernelsToWrite = LinkedHashMap<String, ByteArray>()
    val assetPreview = mutableListOf<PresetPackAssetPreview>()
    payload.ddcFiles.toSortedMap().forEach { (name, bytes) ->
        val outcome =
            planAssetWrite(
                incoming = bytes,
                existing = existingDdcFiles[name],
                policy = assetPolicy,
            )
        outcome.bytesToWrite?.let { ddcToWrite[name] = it }
        assetPreview += PresetPackAssetPreview(PresetPackAssetKind.DDC, name, outcome.action)
    }
    payload.kernelFiles.toSortedMap().forEach { (name, bytes) ->
        val outcome =
            planAssetWrite(
                incoming = bytes,
                existing = existingKernelFiles[name],
                policy = assetPolicy,
            )
        outcome.bytesToWrite?.let { kernelsToWrite[name] = it }
        assetPreview += PresetPackAssetPreview(PresetPackAssetKind.KERNEL, name, outcome.action)
    }

    return PresetPackImportPlan(
        toInsert = toInsert,
        toUpdate = toUpdate,
        ddcFilesToWrite = ddcToWrite,
        kernelFilesToWrite = kernelsToWrite,
        presetPreview = presetPreview,
        assetPreview = assetPreview,
    )
}

private data class AssetWriteOutcome(
    val action: PresetPackAssetAction,
    val bytesToWrite: ByteArray?,
)

private fun planAssetWrite(
    incoming: ByteArray,
    existing: ByteArray?,
    policy: PresetPackConflictPolicy,
): AssetWriteOutcome =
    when {
        existing == null -> AssetWriteOutcome(PresetPackAssetAction.Add, incoming)
        existing.contentEquals(incoming) -> AssetWriteOutcome(PresetPackAssetAction.KeepSame, null)
        policy == PresetPackConflictPolicy.KeepLocal -> AssetWriteOutcome(PresetPackAssetAction.KeepExisting, null)
        else -> AssetWriteOutcome(PresetPackAssetAction.Replace, incoming)
    }
