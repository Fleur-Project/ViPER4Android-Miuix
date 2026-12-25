package com.llsl.viper4android.data.remote

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.CloudPresetSource
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.ui.screens.preset.diffEffectStates
import org.json.JSONObject

@Immutable
enum class CloudPresetSyncStatus {
    NotInstalled,
    UpToDate,
    LocalModified,
    UpdateAvailable,
    Conflict,
}

@Immutable
enum class CloudConflictResolution {
    KeepLocal,
    ReplaceLocal,
    SaveSeparate,
}

@Immutable
data class CloudPresetMatch(
    val item: CloudRepoItem,
    val localPreset: Preset?,
    val source: CloudPresetSource?,
    val status: CloudPresetSyncStatus,
)

fun shortRevision(sha: String): String {
    val trimmed = sha.trim()
    return if (trimmed.isEmpty()) "unknown" else trimmed.take(7)
}

fun hasPresetTuningChanged(
    baselineJson: String,
    currentJson: String,
): Boolean {
    if (baselineJson.trim() == currentJson.trim()) return false
    return runCatching {
        val baseState = deserializeEffectPrefs(JSONObject(baselineJson), EffectState())
        val currentState = deserializeEffectPrefs(JSONObject(currentJson), EffectState())
        diffEffectStates(baseState, currentState).changedCount > 0
    }.getOrElse { true }
}

fun classifyCloudPresetUpdate(
    remoteSha: String,
    localPreset: Preset?,
    source: CloudPresetSource?,
): CloudPresetSyncStatus {
    if (localPreset == null) return CloudPresetSyncStatus.NotInstalled
    if (source == null) {
        return if (remoteSha.isNotBlank()) {
            CloudPresetSyncStatus.UpdateAvailable
        } else {
            CloudPresetSyncStatus.UpToDate
        }
    }
    val remoteChanged = remoteSha.isNotBlank() && source.sourceRevision != remoteSha
    val localChanged = hasPresetTuningChanged(source.lastImportedJson, localPreset.settingsJson)
    return when {
        remoteChanged && localChanged -> CloudPresetSyncStatus.Conflict
        remoteChanged -> CloudPresetSyncStatus.UpdateAvailable
        localChanged -> CloudPresetSyncStatus.LocalModified
        else -> CloudPresetSyncStatus.UpToDate
    }
}

fun findBestLocalMatch(
    item: CloudRepoItem,
    presets: List<Preset>,
    sources: List<CloudPresetSource>,
): Pair<Preset?, CloudPresetSource?> {
    if (presets.isEmpty()) return null to null
    val presetById = presets.associateBy { it.id }
    val sourceMatches =
        sources
            .filter { it.sourcePath == item.path }
            .mapNotNull { source ->
                val preset = presetById[source.presetId] ?: return@mapNotNull null
                preset to source
            }
    if (sourceMatches.isNotEmpty()) {
        val exactRevision =
            sourceMatches.firstOrNull { (_, source) ->
                item.sha.isNotBlank() && source.sourceRevision == item.sha
            }
        if (exactRevision != null) return exactRevision
        return sourceMatches.minWith(
            compareByDescending<Pair<Preset, CloudPresetSource>> { it.first.isFavorite }
                .thenBy { it.first.createdAt }
                .thenBy { it.first.id },
        )
    }

    val byName = presets.firstOrNull { it.name == item.displayName } ?: return null to null
    val sourceForName = sources.firstOrNull { it.presetId == byName.id }
    return byName to sourceForName
}

fun uniqueSeparatePresetName(
    baseName: String,
    existingNames: Collection<String>,
): String {
    val taken = existingNames.mapTo(HashSet(existingNames.size)) { it.lowercase() }
    val trimmedBase = baseName.trim().ifEmpty { "Preset" }
    val firstCandidate = "$trimmedBase (Updated)"
    if (firstCandidate.lowercase() !in taken) return firstCandidate
    var index = 2
    while (true) {
        val candidate = "$trimmedBase (Updated $index)"
        if (candidate.lowercase() !in taken) return candidate
        index++
    }
}
