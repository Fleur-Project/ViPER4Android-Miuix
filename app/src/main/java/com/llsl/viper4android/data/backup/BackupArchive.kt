package com.llsl.viper4android.data.backup

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.DsPreset
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

const val BACKUP_ARCHIVE_VERSION = 2
const val LEGACY_BACKUP_ARCHIVE_VERSION = 1
const val ENTRY_MANIFEST = "manifest.json"
const val ENTRY_PRESETS = "presets.json"
const val ENTRY_EQ_PRESETS = "eq_presets.json"
const val ENTRY_DS_PRESETS = "ds_presets.json"
const val ENTRY_DEVICE_PROFILES = "device_profiles.json"
const val ENTRY_FAVORITE_ORDERS = "favorite_orders.json"
const val ENTRY_PREFERENCES = "preferences.json"
const val DIR_DDC = "ddc/"
const val DIR_KERNELS = "kernels/"

private const val MAX_JSON_ENTRY_BYTES = 16 * 1024 * 1024
private const val MAX_ASSET_ENTRY_BYTES = 32 * 1024 * 1024

private val backupJson =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

private val backupPrettyJson =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

@Immutable
enum class BackupRestoreMode {
    Merge,
    Replace,
}

@Immutable
data class BackupSelection(
    val presets: Boolean = true,
    val eqPresets: Boolean = true,
    val dsPresets: Boolean = true,
    val deviceProfiles: Boolean = true,
    val preferences: Boolean = true,
    val assets: Boolean = false,
) {
    val hasAnySelected: Boolean
        get() = presets || eqPresets || dsPresets || deviceProfiles || preferences || assets
}

@Immutable
@Serializable
data class BackupPreferencesSnapshot(
    val quickControls: List<String>? = null,
    val themeMode: String? = null,
    val dynamicColor: Boolean? = null,
    val pitchBlackEnabled: Boolean? = null,
    val blurEnabled: Boolean? = null,
    val keyColor: String? = null,
    val paletteStyle: String? = null,
    val colorSpec: String? = null,
    val squircleEnabled: Boolean? = null,
    val liquidBottomBar: Boolean? = null,
    val densityScale: Float? = null,
    val autoStart: Boolean? = null,
    val globalMode: Boolean? = null,
    val appFilterMode: String? = null,
    val excludedApps: Set<String>? = null,
    val includedApps: Set<String>? = null,
    val autoCheckUpdates: Boolean? = null,
    val includeRcUpdates: Boolean? = null,
)

@Immutable
@Serializable
data class BackupManifest(
    val version: Int = -1,
    val createdAt: Long = 0L,
    val appVersion: String = "",
    val presetCount: Int = 0,
    val eqPresetCount: Int = 0,
    val dsPresetCount: Int = 0,
    val deviceProfileCount: Int = 0,
    val favoriteOrderCount: Int = 0,
    val hasPreferences: Boolean = false,
    val ddcFileCount: Int = 0,
    val kernelFileCount: Int = 0,
)

@Serializable
private data class BackupPresetDto(
    val name: String,
    val settingsJson: String,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val isFavorite: Boolean? = null,
    val id: Long? = null,
)

@Serializable
private data class BackupEqPresetDto(
    val name: String,
    val bandCount: Int,
    val bands: String,
)

@Serializable
private data class BackupDsPresetDto(
    val name: String,
    val xLow: Int = 0,
    val xHigh: Int = 0,
    val yLow: Int = 0,
    val yHigh: Int = 0,
    val sideGainLow: Float = 0f,
    val sideGainHigh: Float = 0f,
)

@Serializable
private data class BackupDeviceProfileDto(
    val deviceId: String,
    val deviceName: String,
    val isHeadphone: Boolean = false,
    val settingsJson: String,
    val lastConnected: Long = 0L,
)

data class BackupPayload(
    val appVersion: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val presets: List<Preset> = emptyList(),
    val eqPresets: List<EqPreset> = emptyList(),
    val dsPresets: List<DsPreset> = emptyList(),
    val deviceProfiles: List<DeviceSettings> = emptyList(),
    val favoriteOrders: Map<String, List<Long>> = emptyMap(),
    val preferences: BackupPreferencesSnapshot? = null,
    val ddcFiles: Map<String, ByteArray> = emptyMap(),
    val kernelFiles: Map<String, ByteArray> = emptyMap(),
)

data class ParsedBackupArchive(
    val manifest: BackupManifest,
    val payload: BackupPayload,
)

@Immutable
data class BackupRestoreSummary(
    val presetsRestored: Int = 0,
    val eqPresetsRestored: Int = 0,
    val dsPresetsRestored: Int = 0,
    val deviceProfilesRestored: Int = 0,
    val preferencesRestored: Boolean = false,
    val assetsRestored: Int = 0,
)

object BackupArchive {
    fun isSafeZipEntryName(name: String): Boolean {
        if (name.isEmpty() || name.contains('\u0000')) return false
        if (name.startsWith('/') || name.startsWith('\\') || name.contains('\\')) return false
        if (name.contains(':')) return false
        val segments = name.split('/')
        return segments.none { it == ".." || it == "." }
    }

    fun writeArchive(
        outputStream: OutputStream,
        payload: BackupPayload,
        selection: BackupSelection,
        onProgress: (Float) -> Unit = {},
    ): BackupManifest {
        val customEq = payload.eqPresets.filter { it.nameKey == null }
        val customDs = payload.dsPresets.filter { it.nameKey == null }
        val safeDdc = payload.ddcFiles.filterKeys { isSafeAssetFileName(it) }
        val safeKernels = payload.kernelFiles.filterKeys { isSafeAssetFileName(it) }
        val exportedFavoriteOrders =
            if (selection.presets) {
                payload.favoriteOrders
                    .asSequence()
                    .filter { (deviceId, ids) ->
                        deviceId.isNotBlank() &&
                            ids.isNotEmpty() &&
                            (selection.deviceProfiles || deviceId in FavoriteRotation.BUILTIN_OUTPUT_IDS)
                    }.associate { (deviceId, ids) ->
                        deviceId to FavoriteRotation.sanitizeIds(ids)
                    }.filterValues { it.isNotEmpty() }
            } else {
                emptyMap()
            }

        val manifest =
            BackupManifest(
                version = BACKUP_ARCHIVE_VERSION,
                createdAt = payload.createdAt,
                appVersion = payload.appVersion,
                presetCount = if (selection.presets) payload.presets.size else 0,
                eqPresetCount = if (selection.eqPresets) customEq.size else 0,
                dsPresetCount = if (selection.dsPresets) customDs.size else 0,
                deviceProfileCount = if (selection.deviceProfiles) payload.deviceProfiles.size else 0,
                favoriteOrderCount = exportedFavoriteOrders.size,
                hasPreferences = selection.preferences && payload.preferences != null,
                ddcFileCount = if (selection.assets) safeDdc.size else 0,
                kernelFileCount = if (selection.assets) safeKernels.size else 0,
            )

        val totalSteps =
            (
                1 +
                    (if (selection.presets) 1 else 0) +
                    (if (exportedFavoriteOrders.isNotEmpty()) 1 else 0) +
                    (if (selection.eqPresets) 1 else 0) +
                    (if (selection.dsPresets) 1 else 0) +
                    (if (selection.deviceProfiles) 1 else 0) +
                    (if (manifest.hasPreferences) 1 else 0) +
                    (if (selection.assets) safeDdc.size + safeKernels.size else 0)
            ).coerceAtLeast(1)
        var done = 0

        ZipOutputStream(outputStream).use { zip ->
            fun writeTextEntry(
                name: String,
                content: String,
            ) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                done++
                onProgress(done.toFloat() / totalSteps)
            }

            writeTextEntry(ENTRY_MANIFEST, backupPrettyJson.encodeToString(manifest))
            if (selection.presets) {
                val dtos =
                    payload.presets.map {
                        BackupPresetDto(
                            name = it.name,
                            settingsJson = it.settingsJson,
                            createdAt = it.createdAt,
                            updatedAt = it.updatedAt,
                            isFavorite = it.isFavorite,
                            id = it.id.takeIf { id -> id > 0L },
                        )
                    }
                writeTextEntry(ENTRY_PRESETS, backupJson.encodeToString(dtos))
            }
            if (exportedFavoriteOrders.isNotEmpty()) {
                writeTextEntry(ENTRY_FAVORITE_ORDERS, backupJson.encodeToString(exportedFavoriteOrders))
            }
            if (selection.eqPresets) {
                val dtos = customEq.map { BackupEqPresetDto(it.name, it.bandCount, it.bands) }
                writeTextEntry(ENTRY_EQ_PRESETS, backupJson.encodeToString(dtos))
            }
            if (selection.dsPresets) {
                val dtos =
                    customDs.map {
                        BackupDsPresetDto(it.name, it.xLow, it.xHigh, it.yLow, it.yHigh, it.sideGainLow, it.sideGainHigh)
                    }
                writeTextEntry(ENTRY_DS_PRESETS, backupJson.encodeToString(dtos))
            }
            if (selection.deviceProfiles) {
                val dtos =
                    payload.deviceProfiles.map {
                        BackupDeviceProfileDto(it.deviceId, it.deviceName, it.isHeadphone, it.settingsJson, it.lastConnected)
                    }
                writeTextEntry(ENTRY_DEVICE_PROFILES, backupJson.encodeToString(dtos))
            }
            if (manifest.hasPreferences && payload.preferences != null) {
                writeTextEntry(ENTRY_PREFERENCES, backupJson.encodeToString(payload.preferences))
            }
            if (selection.assets) {
                for ((name, bytes) in safeDdc) {
                    zip.putNextEntry(ZipEntry("$DIR_DDC$name"))
                    zip.write(bytes)
                    zip.closeEntry()
                    done++
                    onProgress(done.toFloat() / totalSteps)
                }
                for ((name, bytes) in safeKernels) {
                    zip.putNextEntry(ZipEntry("$DIR_KERNELS$name"))
                    zip.write(bytes)
                    zip.closeEntry()
                    done++
                    onProgress(done.toFloat() / totalSteps)
                }
            }
        }
        return manifest
    }

    fun readArchive(
        inputStream: InputStream,
        onProgress: (Float) -> Unit = {},
    ): Result<ParsedBackupArchive> =
        runCatching {
            var manifest: BackupManifest? = null
            var presets: List<Preset> = emptyList()
            var eqPresets: List<EqPreset> = emptyList()
            var dsPresets: List<DsPreset> = emptyList()
            var deviceProfiles: List<DeviceSettings> = emptyList()
            var favoriteOrders: Map<String, List<Long>> = emptyMap()
            var preferences: BackupPreferencesSnapshot? = null
            val ddcFiles = mutableMapOf<String, ByteArray>()
            val kernelFiles = mutableMapOf<String, ByteArray>()

            ZipInputStream(inputStream).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    if (!isSafeZipEntryName(name)) {
                        throw IllegalArgumentException("Unsafe zip entry: $name")
                    }
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    when {
                        name == ENTRY_MANIFEST -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            val parsed = backupJson.decodeFromString<BackupManifest>(text)
                            require(parsed.version in LEGACY_BACKUP_ARCHIVE_VERSION..BACKUP_ARCHIVE_VERSION) {
                                "Unsupported backup version: ${parsed.version}"
                            }
                            manifest = parsed
                        }

                        name == ENTRY_PRESETS -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            presets =
                                backupJson
                                    .decodeFromString<List<BackupPresetDto>>(text)
                                    .filter { it.name.isNotBlank() && it.settingsJson.isNotEmpty() }
                                    .map {
                                        Preset(
                                            id = it.id?.takeIf { id -> id > 0L } ?: 0L,
                                            name = it.name.trim(),
                                            settingsJson = it.settingsJson,
                                            createdAt = if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis(),
                                            updatedAt = if (it.updatedAt > 0L) it.updatedAt else System.currentTimeMillis(),
                                            isFavorite = it.isFavorite == true,
                                        )
                                    }
                        }

                        name == ENTRY_EQ_PRESETS -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            eqPresets =
                                backupJson
                                    .decodeFromString<List<BackupEqPresetDto>>(text)
                                    .filter { it.name.isNotBlank() && it.bandCount > 0 && it.bands.isNotEmpty() }
                                    .map { EqPreset(name = it.name.trim(), nameKey = null, bandCount = it.bandCount, bands = it.bands) }
                        }

                        name == ENTRY_DS_PRESETS -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            dsPresets =
                                backupJson
                                    .decodeFromString<List<BackupDsPresetDto>>(text)
                                    .filter { it.name.isNotBlank() }
                                    .map {
                                        DsPreset(
                                            name = it.name.trim(),
                                            nameKey = null,
                                            xLow = it.xLow,
                                            xHigh = it.xHigh,
                                            yLow = it.yLow,
                                            yHigh = it.yHigh,
                                            sideGainLow = it.sideGainLow,
                                            sideGainHigh = it.sideGainHigh,
                                        )
                                    }
                        }

                        name == ENTRY_DEVICE_PROFILES -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            deviceProfiles =
                                backupJson
                                    .decodeFromString<List<BackupDeviceProfileDto>>(text)
                                    .filter { it.deviceId.isNotEmpty() && it.deviceName.isNotEmpty() && it.settingsJson.isNotEmpty() }
                                    .map {
                                        DeviceSettings(
                                            deviceId = it.deviceId,
                                            deviceName = it.deviceName,
                                            isHeadphone = it.isHeadphone,
                                            settingsJson = it.settingsJson,
                                            lastConnected = it.lastConnected,
                                        )
                                    }
                        }

                        name == ENTRY_FAVORITE_ORDERS -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            favoriteOrders =
                                backupJson
                                    .decodeFromString<Map<String, List<Long>>>(text)
                                    .filterKeys { it.isNotBlank() }
                                    .mapValues { (_, ids) -> FavoriteRotation.sanitizeIds(ids) }
                                    .filterValues { it.isNotEmpty() }
                        }

                        name == ENTRY_PREFERENCES -> {
                            val text = readEntryBytes(zip, MAX_JSON_ENTRY_BYTES).toString(Charsets.UTF_8)
                            preferences = backupJson.decodeFromString<BackupPreferencesSnapshot>(text)
                        }

                        name.startsWith(DIR_DDC) -> {
                            val fileName = name.removePrefix(DIR_DDC)
                            if (isSafeAssetFileName(fileName)) {
                                ddcFiles[fileName] = readEntryBytes(zip, MAX_ASSET_ENTRY_BYTES)
                            }
                        }

                        name.startsWith(DIR_KERNELS) -> {
                            val fileName = name.removePrefix(DIR_KERNELS)
                            if (isSafeAssetFileName(fileName)) {
                                kernelFiles[fileName] = readEntryBytes(zip, MAX_ASSET_ENTRY_BYTES)
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }

            val finalManifest = manifest ?: throw IllegalArgumentException("Missing $ENTRY_MANIFEST")
            onProgress(1f)
            ParsedBackupArchive(
                manifest = finalManifest,
                payload =
                    BackupPayload(
                        appVersion = finalManifest.appVersion,
                        createdAt = finalManifest.createdAt,
                        presets = presets,
                        eqPresets = eqPresets,
                        dsPresets = dsPresets,
                        deviceProfiles = deviceProfiles,
                        favoriteOrders = favoriteOrders,
                        preferences = preferences,
                        ddcFiles = ddcFiles,
                        kernelFiles = kernelFiles,
                    ),
            )
        }

    fun collectDirectoryBytes(dir: File): Map<String, ByteArray> {
        if (!dir.exists() || !dir.isDirectory) return emptyMap()
        val files = dir.listFiles { f -> f.isFile && isSafeAssetFileName(f.name) } ?: return emptyMap()
        return files.associate { it.name to it.readBytes() }
    }

    private fun isSafeAssetFileName(name: String): Boolean =
        name.isNotBlank() &&
            !name.contains('/') &&
            !name.contains('\\') &&
            !name.contains("..") &&
            !name.contains('\u0000')

    private fun readEntryBytes(
        zip: ZipInputStream,
        maxBytes: Int,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            total += read
            require(total <= maxBytes) { "Zip entry exceeds $maxBytes bytes" }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
