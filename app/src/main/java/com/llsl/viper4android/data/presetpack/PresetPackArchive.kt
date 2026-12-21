package com.llsl.viper4android.data.presetpack

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.Preset
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

const val PRESET_PACK_EXTENSION = "viperpack"
const val PRESET_PACK_MIME_TYPE = "application/zip"
const val PRESET_PACK_FORMAT = "viper4android-preset-pack"
const val PRESET_PACK_VERSION = 1
const val PACK_ENTRY_MANIFEST = "manifest.json"
const val PACK_ENTRY_PRESETS = "presets.json"
const val PACK_DIR_DDC = "ddc/"
const val PACK_DIR_KERNELS = "kernels/"

const val MAX_PACK_ARCHIVE_BYTES = 64L * 1024 * 1024
const val MAX_PACK_JSON_ENTRY_BYTES = 4 * 1024 * 1024
const val MAX_PACK_ASSET_ENTRY_BYTES = 32 * 1024 * 1024
const val MAX_PACK_TOTAL_UNCOMPRESSED_BYTES = 96L * 1024 * 1024
const val MAX_PACK_ENTRIES = 256
const val MAX_PACK_PRESETS = 100
const val MAX_PACK_FILE_NAME_LENGTH = 200

@Immutable
enum class PresetPackFailureReason {
    INVALID_ARCHIVE,
    MISSING_MANIFEST,
    MISSING_PRESETS,
    UNSUPPORTED_FORMAT,
    UNSUPPORTED_VERSION,
    INVALID_MANIFEST,
    INVALID_PRESETS,
    INVALID_PRESET_NAME,
    INVALID_PRESET_JSON,
    DUPLICATE_PRESET_NAME,
    UNSAFE_PATH,
    DUPLICATE_ENTRY,
    UNKNOWN_ENTRY,
    TOO_MANY_ENTRIES,
    TOO_MANY_PRESETS,
    ENTRY_TOO_LARGE,
    PACK_TOO_LARGE,
    INVALID_ASSET_NAME,
    INVALID_ASSET_TYPE,
    COUNT_MISMATCH,
}

class PresetPackException(
    val reason: PresetPackFailureReason,
    cause: Throwable? = null,
) : IllegalArgumentException(reason.name, cause)

@Immutable
data class PresetPackManifest(
    val format: String = PRESET_PACK_FORMAT,
    val version: Int = PRESET_PACK_VERSION,
    val createdAt: Long = 0L,
    val presetCount: Int = 0,
    val ddcFileCount: Int = 0,
    val kernelFileCount: Int = 0,
)

data class PresetPackPayload(
    val presets: List<Preset>,
    val ddcFiles: Map<String, ByteArray> = emptyMap(),
    val kernelFiles: Map<String, ByteArray> = emptyMap(),
)

data class ParsedPresetPack(
    val manifest: PresetPackManifest,
    val payload: PresetPackPayload,
)

fun buildPresetPackPayload(
    selectedPresets: List<Preset>,
    installedDdcFiles: Map<String, ByteArray>,
    installedKernelFiles: Map<String, ByteArray>,
): PresetPackPayload {
    val references = collectPresetPackReferences(selectedPresets)
    val ddcByKey =
        installedDdcFiles.entries
            .filter { isSafePackAssetFileName(it.key) && hasAssetExtension(it.key, "vdc") }
            .sortedBy { it.key }
            .associateBy { normalizePackDdcKey(it.key) }
    val kernelByKey =
        installedKernelFiles.entries
            .filter { isSafePackAssetFileName(it.key) && hasKernelExtension(it.key) }
            .sortedBy { it.key }
            .associateBy { normalizePackKernelKey(it.key) }

    val bundledDdc = LinkedHashMap<String, ByteArray>()
    val bundledKernels = LinkedHashMap<String, ByteArray>()
    references.ddcKeys.forEach { key ->
        ddcByKey[key]?.let { bundledDdc[it.key] = it.value }
    }
    references.kernelKeys.forEach { key ->
        kernelByKey[key]?.let { bundledKernels[it.key] = it.value }
    }

    return PresetPackPayload(
        presets = selectedPresets,
        ddcFiles = bundledDdc,
        kernelFiles = bundledKernels,
    )
}

fun buildPresetPackPayloadFromFiles(
    selectedPresets: List<Preset>,
    ddcDirectory: File,
    kernelDirectory: File,
): PresetPackPayload {
    val references = collectPresetPackReferences(selectedPresets)
    val ddcByKey =
        ddcDirectory
            .listFiles { file -> file.isFile && isSafePackAssetFileName(file.name) && hasAssetExtension(file.name, "vdc") }
            .orEmpty()
            .sortedBy { it.name }
            .associateBy { normalizePackDdcKey(it.name) }
    val kernelByKey =
        kernelDirectory
            .listFiles { file -> file.isFile && isSafePackAssetFileName(file.name) && hasKernelExtension(file.name) }
            .orEmpty()
            .sortedBy { it.name }
            .associateBy { normalizePackKernelKey(it.name) }

    val bundledDdc = LinkedHashMap<String, ByteArray>()
    val bundledKernels = LinkedHashMap<String, ByteArray>()
    references.ddcKeys.forEach { key ->
        ddcByKey[key]?.let { file ->
            if (file.length() > MAX_PACK_ASSET_ENTRY_BYTES) fail(PresetPackFailureReason.ENTRY_TOO_LARGE)
            bundledDdc[file.name] = file.readBytes()
        }
    }
    references.kernelKeys.forEach { key ->
        kernelByKey[key]?.let { file ->
            if (file.length() > MAX_PACK_ASSET_ENTRY_BYTES) fail(PresetPackFailureReason.ENTRY_TOO_LARGE)
            bundledKernels[file.name] = file.readBytes()
        }
    }

    return PresetPackPayload(
        presets = selectedPresets,
        ddcFiles = bundledDdc,
        kernelFiles = bundledKernels,
    )
}

private data class PresetPackReferences(
    val ddcKeys: Set<String>,
    val kernelKeys: Set<String>,
)

private fun collectPresetPackReferences(selectedPresets: List<Preset>): PresetPackReferences {
    val ddcKeys = LinkedHashSet<String>()
    val kernelKeys = LinkedHashSet<String>()
    selectedPresets.forEach { preset ->
        val root = runCatching { JSONObject(preset.settingsJson) }.getOrNull() ?: return@forEach
        val ddcReference =
            root
                .optJSONObject("ddc")
                ?.optString("device", "")
                ?.trim()
                .orEmpty()
        if (ddcReference.isNotEmpty()) {
            ddcKeys += normalizePackDdcKey(ddcReference)
        }
        val kernelReference =
            root
                .optJSONObject("convolver")
                ?.optString("kernelFile", "")
                ?.trim()
                .orEmpty()
        if (kernelReference.isNotEmpty()) {
            kernelKeys += normalizePackKernelKey(kernelReference)
        }
    }
    return PresetPackReferences(ddcKeys = ddcKeys, kernelKeys = kernelKeys)
}

fun writePresetPack(
    outputStream: OutputStream,
    payload: PresetPackPayload,
    createdAt: Long = System.currentTimeMillis(),
): PresetPackManifest {
    val presets = payload.presets
    if (presets.isEmpty() || presets.size > MAX_PACK_PRESETS) {
        fail(if (presets.isEmpty()) PresetPackFailureReason.INVALID_PRESETS else PresetPackFailureReason.TOO_MANY_PRESETS)
    }
    val presetNames = HashSet<String>(presets.size)
    presets.forEach { preset ->
        val name = preset.name.trim()
        if (name.isEmpty()) fail(PresetPackFailureReason.INVALID_PRESET_NAME)
        if (!presetNames.add(name)) fail(PresetPackFailureReason.DUPLICATE_PRESET_NAME)
        validatePresetSettingsJson(preset.settingsJson)
    }
    validatePackAssets(payload.ddcFiles, ddc = true)
    validatePackAssets(payload.kernelFiles, ddc = false)
    val totalAssetBytes = payload.ddcFiles.values.sumOf { it.size.toLong() } + payload.kernelFiles.values.sumOf { it.size.toLong() }
    if (totalAssetBytes > MAX_PACK_TOTAL_UNCOMPRESSED_BYTES) fail(PresetPackFailureReason.PACK_TOO_LARGE)
    if (presets.size + payload.ddcFiles.size + payload.kernelFiles.size + 2 > MAX_PACK_ENTRIES) {
        fail(PresetPackFailureReason.TOO_MANY_ENTRIES)
    }

    val manifest =
        PresetPackManifest(
            createdAt = createdAt,
            presetCount = presets.size,
            ddcFileCount = payload.ddcFiles.size,
            kernelFileCount = payload.kernelFiles.size,
        )
    val manifestJson = manifestToJson(manifest).toString()
    val presetsJson = presetsToJson(presets).toString()
    if (manifestJson.toByteArray(Charsets.UTF_8).size > MAX_PACK_JSON_ENTRY_BYTES ||
        presetsJson.toByteArray(Charsets.UTF_8).size > MAX_PACK_JSON_ENTRY_BYTES
    ) {
        fail(PresetPackFailureReason.ENTRY_TOO_LARGE)
    }

    ZipOutputStream(outputStream).use { zip ->
        zip.putNextEntry(ZipEntry(PACK_ENTRY_MANIFEST))
        zip.write(manifestJson.toByteArray(Charsets.UTF_8))
        zip.closeEntry()

        zip.putNextEntry(ZipEntry(PACK_ENTRY_PRESETS))
        zip.write(presetsJson.toByteArray(Charsets.UTF_8))
        zip.closeEntry()

        payload.ddcFiles.toSortedMap().forEach { (name, bytes) ->
            zip.putNextEntry(ZipEntry("$PACK_DIR_DDC$name"))
            zip.write(bytes)
            zip.closeEntry()
        }
        payload.kernelFiles.toSortedMap().forEach { (name, bytes) ->
            zip.putNextEntry(ZipEntry("$PACK_DIR_KERNELS$name"))
            zip.write(bytes)
            zip.closeEntry()
        }
    }
    return manifest
}

fun readPresetPack(inputStream: InputStream): Result<ParsedPresetPack> =
    try {
        Result.success(readPresetPackOrThrow(inputStream))
    } catch (e: PresetPackException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(PresetPackException(PresetPackFailureReason.INVALID_ARCHIVE, e))
    }

fun isPresetPackFileName(fileName: String): Boolean = fileName.trim().endsWith(".$PRESET_PACK_EXTENSION", ignoreCase = true)

fun isSafePresetPackEntryName(name: String): Boolean {
    if (name.isEmpty() || name.length > MAX_PACK_FILE_NAME_LENGTH * 2) return false
    if (name.any { it.code < 0x20 }) return false
    if (name.startsWith('/') || name.startsWith('\\') || name.contains('\\') || name.contains(':')) return false
    if (name.contains("..")) return false
    val segments = name.split('/')
    return segments.none { it == ".." || it == "." }
}

private fun validatePackAssets(
    files: Map<String, ByteArray>,
    ddc: Boolean,
) {
    val lowerNames = HashSet<String>(files.size)
    files.forEach { (name, bytes) ->
        if (!isSafePackAssetFileName(name)) fail(PresetPackFailureReason.INVALID_ASSET_NAME)
        val extensionAllowed = if (ddc) hasAssetExtension(name, "vdc") else hasKernelExtension(name)
        if (!extensionAllowed) fail(PresetPackFailureReason.INVALID_ASSET_TYPE)
        if (!lowerNames.add(name.lowercase())) fail(PresetPackFailureReason.DUPLICATE_ENTRY)
        if (bytes.size > MAX_PACK_ASSET_ENTRY_BYTES) fail(PresetPackFailureReason.ENTRY_TOO_LARGE)
    }
}

private fun validatePresetSettingsJson(settingsJson: String) {
    if (settingsJson.isBlank()) fail(PresetPackFailureReason.INVALID_PRESET_JSON)
    try {
        JSONObject(settingsJson)
    } catch (e: Exception) {
        throw PresetPackException(PresetPackFailureReason.INVALID_PRESET_JSON, e)
    }
}

private fun readPresetPackOrThrow(inputStream: InputStream): ParsedPresetPack {
    val counting = CountingInputStream(inputStream, MAX_PACK_ARCHIVE_BYTES)
    var manifest: PresetPackManifest? = null
    var presets: List<Preset>? = null
    val ddcFiles = LinkedHashMap<String, ByteArray>()
    val kernelFiles = LinkedHashMap<String, ByteArray>()
    val ddcNames = HashSet<String>()
    val kernelNames = HashSet<String>()
    val seenEntries = HashSet<String>()
    var entryCount = 0
    var totalUncompressed = 0L

    try {
        ZipInputStream(counting).use { zip ->
            while (true) {
                val entry =
                    try {
                        zip.nextEntry
                    } catch (e: PresetPackException) {
                        throw e
                    } catch (e: Exception) {
                        throw PresetPackException(PresetPackFailureReason.INVALID_ARCHIVE, e)
                    } ?: break
                val name = entry.name
                entryCount++
                if (entryCount > MAX_PACK_ENTRIES) fail(PresetPackFailureReason.TOO_MANY_ENTRIES)
                if (!isSafePresetPackEntryName(name)) fail(PresetPackFailureReason.UNSAFE_PATH)
                if (!seenEntries.add(name)) fail(PresetPackFailureReason.DUPLICATE_ENTRY)
                if (entry.isDirectory) {
                    zip.closeEntry()
                    continue
                }

                val isJsonEntry = name == PACK_ENTRY_MANIFEST || name == PACK_ENTRY_PRESETS
                val isDdcEntry = name.startsWith(PACK_DIR_DDC)
                val isKernelEntry = name.startsWith(PACK_DIR_KERNELS)
                if (!isJsonEntry && !isDdcEntry && !isKernelEntry) {
                    fail(PresetPackFailureReason.UNKNOWN_ENTRY)
                }
                val entryLimit = if (isJsonEntry) MAX_PACK_JSON_ENTRY_BYTES else MAX_PACK_ASSET_ENTRY_BYTES
                val bytes = readZipEntryBytes(zip, entryLimit)
                totalUncompressed += bytes.size
                if (totalUncompressed > MAX_PACK_TOTAL_UNCOMPRESSED_BYTES) {
                    fail(PresetPackFailureReason.PACK_TOO_LARGE)
                }

                when {
                    name == PACK_ENTRY_MANIFEST -> {
                        manifest = parseManifest(bytes.toString(Charsets.UTF_8))
                    }

                    name == PACK_ENTRY_PRESETS -> {
                        presets = parsePresets(bytes.toString(Charsets.UTF_8))
                    }

                    isDdcEntry -> {
                        val fileName = name.removePrefix(PACK_DIR_DDC)
                        if (!isSafePackAssetFileName(fileName)) fail(PresetPackFailureReason.INVALID_ASSET_NAME)
                        if (!hasAssetExtension(fileName, "vdc")) fail(PresetPackFailureReason.INVALID_ASSET_TYPE)
                        if (!ddcNames.add(fileName.lowercase())) fail(PresetPackFailureReason.DUPLICATE_ENTRY)
                        ddcFiles[fileName] = bytes
                    }

                    isKernelEntry -> {
                        val fileName = name.removePrefix(PACK_DIR_KERNELS)
                        if (!isSafePackAssetFileName(fileName)) fail(PresetPackFailureReason.INVALID_ASSET_NAME)
                        if (!hasKernelExtension(fileName)) fail(PresetPackFailureReason.INVALID_ASSET_TYPE)
                        if (!kernelNames.add(fileName.lowercase())) fail(PresetPackFailureReason.DUPLICATE_ENTRY)
                        kernelFiles[fileName] = bytes
                    }
                }
                zip.closeEntry()
            }
        }
    } catch (e: PresetPackException) {
        throw e
    } catch (e: Exception) {
        throw PresetPackException(PresetPackFailureReason.INVALID_ARCHIVE, e)
    }

    if (entryCount == 0) fail(PresetPackFailureReason.INVALID_ARCHIVE)
    val parsedManifest = manifest ?: fail(PresetPackFailureReason.MISSING_MANIFEST)
    val parsedPresets = presets ?: fail(PresetPackFailureReason.MISSING_PRESETS)
    if (parsedManifest.presetCount != parsedPresets.size ||
        parsedManifest.ddcFileCount != ddcFiles.size ||
        parsedManifest.kernelFileCount != kernelFiles.size
    ) {
        fail(PresetPackFailureReason.COUNT_MISMATCH)
    }
    return ParsedPresetPack(
        manifest = parsedManifest,
        payload =
            PresetPackPayload(
                presets = parsedPresets,
                ddcFiles = ddcFiles,
                kernelFiles = kernelFiles,
            ),
    )
}

private fun readZipEntryBytes(
    zip: ZipInputStream,
    maxBytes: Int,
): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0
    try {
        while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) fail(PresetPackFailureReason.ENTRY_TOO_LARGE)
            out.write(buffer, 0, read)
        }
    } catch (e: PresetPackException) {
        throw e
    } catch (e: Exception) {
        throw PresetPackException(PresetPackFailureReason.INVALID_ARCHIVE, e)
    }
    return out.toByteArray()
}

private fun parseManifest(text: String): PresetPackManifest {
    val root =
        try {
            JSONObject(text)
        } catch (e: Exception) {
            throw PresetPackException(PresetPackFailureReason.INVALID_MANIFEST, e)
        }
    if (root.optString("format", "") != PRESET_PACK_FORMAT) fail(PresetPackFailureReason.UNSUPPORTED_FORMAT)
    val version = root.optInt("version", -1)
    if (version != PRESET_PACK_VERSION) fail(PresetPackFailureReason.UNSUPPORTED_VERSION)
    val presetCount = root.optInt("presetCount", -1)
    val ddcCount = root.optInt("ddcFileCount", -1)
    val kernelCount = root.optInt("kernelFileCount", -1)
    if (presetCount < 0 || ddcCount < 0 || kernelCount < 0) fail(PresetPackFailureReason.INVALID_MANIFEST)
    return PresetPackManifest(
        format = PRESET_PACK_FORMAT,
        version = version,
        createdAt = root.optLong("createdAt", 0L).coerceAtLeast(0L),
        presetCount = presetCount,
        ddcFileCount = ddcCount,
        kernelFileCount = kernelCount,
    )
}

private fun parsePresets(text: String): List<Preset> {
    val array =
        try {
            JSONArray(text)
        } catch (e: Exception) {
            throw PresetPackException(PresetPackFailureReason.INVALID_PRESETS, e)
        }
    if (array.length() <= 0) fail(PresetPackFailureReason.INVALID_PRESETS)
    if (array.length() > MAX_PACK_PRESETS) fail(PresetPackFailureReason.TOO_MANY_PRESETS)
    val names = HashSet<String>(array.length())
    val now = System.currentTimeMillis()
    val result = ArrayList<Preset>(array.length())
    for (index in 0 until array.length()) {
        val item = array.optJSONObject(index) ?: fail(PresetPackFailureReason.INVALID_PRESETS)
        val name = item.optString("name", "").trim()
        if (name.isEmpty()) fail(PresetPackFailureReason.INVALID_PRESET_NAME)
        if (!names.add(name)) fail(PresetPackFailureReason.DUPLICATE_PRESET_NAME)
        val settingsJson = item.optString("settingsJson", "")
        validatePresetSettingsJson(settingsJson)
        val createdAt = item.optLong("createdAt", 0L).takeIf { it > 0L } ?: now
        val updatedAt = item.optLong("updatedAt", 0L).takeIf { it > 0L } ?: createdAt
        result +=
            Preset(
                name = name,
                settingsJson = settingsJson,
                createdAt = createdAt,
                updatedAt = updatedAt,
                isFavorite = item.optBoolean("isFavorite", false),
            )
    }
    return result
}

private fun manifestToJson(manifest: PresetPackManifest): JSONObject =
    JSONObject()
        .put("format", manifest.format)
        .put("version", manifest.version)
        .put("createdAt", manifest.createdAt)
        .put("presetCount", manifest.presetCount)
        .put("ddcFileCount", manifest.ddcFileCount)
        .put("kernelFileCount", manifest.kernelFileCount)

private fun presetsToJson(presets: List<Preset>): JSONArray {
    val array = JSONArray()
    presets.forEach { preset ->
        array.put(
            JSONObject()
                .put("name", preset.name.trim())
                .put("settingsJson", preset.settingsJson)
                .put("createdAt", preset.createdAt)
                .put("updatedAt", preset.updatedAt)
                .put("isFavorite", preset.isFavorite),
        )
    }
    return array
}

fun isSafePackAssetFileName(name: String): Boolean {
    if (name.isEmpty() || name.length > MAX_PACK_FILE_NAME_LENGTH) return false
    if (name != name.trim()) return false
    if (name.any { it.code < 0x20 }) return false
    if (name == "." || name == "..") return false
    if (name.contains("..") || name.contains('/') || name.contains('\\') || name.contains(':')) return false
    return true
}

private fun hasAssetExtension(
    fileName: String,
    extension: String,
): Boolean = fileName.substringAfterLast('.', "").equals(extension, ignoreCase = true)

private fun hasKernelExtension(fileName: String): Boolean = fileName.substringAfterLast('.', "").lowercase() in setOf("irs", "wav")

private fun normalizePackDdcKey(reference: String): String =
    reference
        .trim()
        .lowercase()
        .removeSuffix(".vdc")

private fun normalizePackKernelKey(reference: String): String = reference.trim().lowercase()

private fun fail(reason: PresetPackFailureReason): Nothing = throw PresetPackException(reason)

private class CountingInputStream(
    input: InputStream,
    private val maxBytes: Long,
) : FilterInputStream(input) {
    private var count = 0L

    override fun read(): Int {
        val value = super.read()
        if (value >= 0) bump(1)
        return value
    }

    override fun read(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Int {
        val read = super.read(b, off, len)
        if (read > 0) bump(read.toLong())
        return read
    }

    override fun skip(n: Long): Long {
        val skipped = super.skip(n)
        if (skipped > 0) bump(skipped)
        return skipped
    }

    private fun bump(delta: Long) {
        count += delta
        if (count > maxBytes) fail(PresetPackFailureReason.PACK_TOO_LARGE)
    }
}
