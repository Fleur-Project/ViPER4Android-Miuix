package com.llsl.viper4android.ui.screens.assets

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import com.llsl.viper4android.ui.screens.preset.normalizeVdcKey
import org.json.JSONObject

@Immutable
enum class MissingAssetOwnerKind {
    PRESET,
    DEVICE_PROFILE,
}

@Immutable
data class MissingAssetOwner(
    val kind: MissingAssetOwnerKind,
    val id: String,
    val name: String,
    val referenceName: String,
)

@Immutable
data class MissingAudioFile(
    val kind: PresetAssetKind,
    val key: String,
    val displayName: String,
    val owners: List<MissingAssetOwner>,
)

@Immutable
data class MissingAssetRepairPlan(
    val updatedPresets: List<Preset>,
    val updatedDeviceProfiles: List<DeviceSettings>,
) {
    val changedCount: Int
        get() = updatedPresets.size + updatedDeviceProfiles.size
}

private const val GROUP_DDC = "ddc"
private const val GROUP_CONVOLVER = "convolver"
private const val FIELD_DDC_DEVICE = "device"
private const val FIELD_KERNEL_FILE = "kernelFile"

internal fun normalizeMissingAssetKey(
    kind: PresetAssetKind,
    reference: String,
): String =
    when (kind) {
        PresetAssetKind.DDC -> normalizeVdcKey(reference)
        PresetAssetKind.KERNEL -> reference.trim().lowercase()
    }

fun replacementAssetReference(
    kind: PresetAssetKind,
    fileName: String,
): String =
    when (kind) {
        PresetAssetKind.DDC -> stripVdcSuffix(fileName.trim())
        PresetAssetKind.KERNEL -> fileName.trim()
    }

private fun displayNameForMissing(
    kind: PresetAssetKind,
    reference: String,
): String {
    val trimmed = reference.trim()
    return when (kind) {
        PresetAssetKind.DDC -> if (trimmed.endsWith(".vdc", ignoreCase = true)) trimmed else "$trimmed.vdc"
        PresetAssetKind.KERNEL -> trimmed
    }
}

private fun stripVdcSuffix(name: String): String = if (name.endsWith(".vdc", ignoreCase = true)) name.dropLast(4) else name

fun findMissingAudioFiles(
    presets: List<Preset>,
    deviceProfiles: List<DeviceSettings>,
    installedDdcFiles: List<String>,
    installedKernelFiles: List<String>,
): List<MissingAudioFile> {
    val installedDdcKeys = installedDdcFiles.mapTo(HashSet()) { normalizeVdcKey(it) }
    val installedKernelKeys = installedKernelFiles.mapTo(HashSet()) { it.trim().lowercase() }
    val groups = LinkedHashMap<Pair<PresetAssetKind, String>, Group>()

    fun record(
        kind: PresetAssetKind,
        reference: String,
        owner: MissingAssetOwner,
    ) {
        val key = normalizeMissingAssetKey(kind, reference)
        if (key.isEmpty()) return
        val installed =
            when (kind) {
                PresetAssetKind.DDC -> key in installedDdcKeys
                PresetAssetKind.KERNEL -> key in installedKernelKeys
            }
        if (installed) return
        val group =
            groups.getOrPut(kind to key) {
                Group(kind, key, displayNameForMissing(kind, reference))
            }
        if (owner !in group.owners) group.owners += owner
    }

    fun scan(
        settingsJson: String,
        ownerOf: (reference: String) -> MissingAssetOwner,
    ) {
        val root = runCatching { JSONObject(settingsJson) }.getOrNull() ?: return
        val state = deserializeEffectPrefs(root, EffectState())
        val ddc = state.ddc.device.trim()
        if (ddc.isNotEmpty()) record(PresetAssetKind.DDC, ddc, ownerOf(ddc))
        val kernel = state.convolver.kernelFile.trim()
        if (kernel.isNotEmpty()) record(PresetAssetKind.KERNEL, kernel, ownerOf(kernel))
    }

    presets.forEach { preset ->
        scan(preset.settingsJson) { reference ->
            MissingAssetOwner(
                kind = MissingAssetOwnerKind.PRESET,
                id = preset.id.toString(),
                name = preset.name,
                referenceName = reference,
            )
        }
    }
    deviceProfiles.forEach { profile ->
        scan(profile.settingsJson) { reference ->
            MissingAssetOwner(
                kind = MissingAssetOwnerKind.DEVICE_PROFILE,
                id = profile.deviceId,
                name = profile.deviceName,
                referenceName = reference,
            )
        }
    }

    return groups.values
        .map { group ->
            MissingAudioFile(
                kind = group.kind,
                key = group.key,
                displayName = group.displayName,
                owners =
                    group.owners.sortedWith(
                        compareBy<MissingAssetOwner>({ it.kind.ordinal }, { it.name.lowercase() }),
                    ),
            )
        }.sortedWith(compareBy<MissingAudioFile>({ it.kind.ordinal }, { it.displayName.lowercase() }))
}

private class Group(
    val kind: PresetAssetKind,
    val key: String,
    val displayName: String,
) {
    val owners: MutableList<MissingAssetOwner> = mutableListOf()
}

internal fun rewriteMissingAssetReference(
    settingsJson: String,
    kind: PresetAssetKind,
    missingKey: String,
    replacementReference: String,
): String? {
    val root = runCatching { JSONObject(settingsJson) }.getOrNull() ?: return null
    val groupKey = if (kind == PresetAssetKind.DDC) GROUP_DDC else GROUP_CONVOLVER
    val fieldKey = if (kind == PresetAssetKind.DDC) FIELD_DDC_DEVICE else FIELD_KERNEL_FILE
    val group = root.optJSONObject(groupKey) ?: return null
    val current = group.optString(fieldKey, "").trim()
    if (current.isEmpty() || normalizeMissingAssetKey(kind, current) != missingKey) return null
    group.put(fieldKey, replacementReference)
    return root.toString()
}

fun planMissingAssetRepair(
    presets: List<Preset>,
    deviceProfiles: List<DeviceSettings>,
    kind: PresetAssetKind,
    missingKey: String,
    selectedOwners: Set<MissingAssetOwner>,
    replacementFileName: String,
): MissingAssetRepairPlan {
    val replacement = replacementAssetReference(kind, replacementFileName)
    if (replacement.isEmpty()) return MissingAssetRepairPlan(emptyList(), emptyList())
    val selectedIds = selectedOwners.mapTo(HashSet()) { it.kind to it.id }
    val updatedPresets =
        presets.mapNotNull { preset ->
            if (MissingAssetOwnerKind.PRESET to preset.id.toString() !in selectedIds) return@mapNotNull null
            val updated =
                rewriteMissingAssetReference(preset.settingsJson, kind, missingKey, replacement)
                    ?: return@mapNotNull null
            preset.copy(settingsJson = updated)
        }
    val updatedProfiles =
        deviceProfiles.mapNotNull { profile ->
            if (MissingAssetOwnerKind.DEVICE_PROFILE to profile.deviceId !in selectedIds) return@mapNotNull null
            val updated =
                rewriteMissingAssetReference(profile.settingsJson, kind, missingKey, replacement)
                    ?: return@mapNotNull null
            profile.copy(settingsJson = updated)
        }
    return MissingAssetRepairPlan(updatedPresets, updatedProfiles)
}
