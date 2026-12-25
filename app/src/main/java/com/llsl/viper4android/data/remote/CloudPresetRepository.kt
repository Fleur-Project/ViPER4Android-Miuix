package com.llsl.viper4android.data.remote

import android.content.Context
import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.dao.PresetMeta
import com.llsl.viper4android.data.model.CloudPresetSource
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.effect.serializeEffectPrefs
import com.llsl.viper4android.ui.screens.preset.PresetDiffResult
import com.llsl.viper4android.ui.screens.preset.diffEffectStates
import com.llsl.viper4android.utils.FileLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class CloudResourceKind(
    val folder: String,
) {
    PRESET("Preset"),
    DDC("DDC"),
    KERNEL("Kernel"),
}

enum class CloudPresetDeviceFilter {
    ALL,
    SPEAKER,
    HEADSET,
    BLUETOOTH,
    USB,
}

private val PRESET_DEVICE_SUFFIX_REGEX =
    Regex("-(speaker|headset|bluetooth|usb)(?:-legacy)?$", RegexOption.IGNORE_CASE)

@Immutable
data class CloudRepoItem(
    val path: String,
    val fileName: String,
    val displayName: String,
    val kind: CloudResourceKind,
    val sizeBytes: Long,
    val sha: String,
) {
    val deviceFilter: CloudPresetDeviceFilter
        get() {
            if (kind != CloudResourceKind.PRESET) return CloudPresetDeviceFilter.ALL
            val route =
                PRESET_DEVICE_SUFFIX_REGEX
                    .find(displayName)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.lowercase()
            return when (route) {
                "speaker" -> CloudPresetDeviceFilter.SPEAKER
                "headset" -> CloudPresetDeviceFilter.HEADSET
                "bluetooth" -> CloudPresetDeviceFilter.BLUETOOTH
                "usb" -> CloudPresetDeviceFilter.USB
                else -> CloudPresetDeviceFilter.ALL
            }
        }
}

fun List<CloudRepoItem>.filterByPresetDevice(filter: CloudPresetDeviceFilter): List<CloudRepoItem> =
    if (filter == CloudPresetDeviceFilter.ALL) {
        this
    } else {
        filter { it.deviceFilter == filter }
    }

@Immutable
data class CloudPresetManifestEntry(
    val sha: String,
    val ddc: String?,
    val kernel: String?,
)

@Immutable
data class CloudIndexCatalog(
    val presets: List<CloudRepoItem>,
    val ddcs: List<CloudRepoItem>,
    val kernels: List<CloudRepoItem>,
    val fetchedAtMs: Long,
    val fromCache: Boolean,
    val presetManifest: Map<String, CloudPresetManifestEntry> = emptyMap(),
) {
    val itemByPath: Map<String, CloudRepoItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildMap(presets.size + ddcs.size + kernels.size) {
            presets.forEach { put(it.path, it) }
            ddcs.forEach { put(it.path, it) }
            kernels.forEach { put(it.path, it) }
        }
    }

    val ddcByLowerDisplayName: Map<String, CloudRepoItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildMap(ddcs.size) {
            ddcs.forEach { putIfAbsent(it.displayName.lowercase(), it) }
        }
    }

    val kernelByLowerFileName: Map<String, CloudRepoItem> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildMap(kernels.size) {
            kernels.forEach { putIfAbsent(it.fileName.lowercase(), it) }
        }
    }
}

sealed interface CloudCatalogFetchResult {
    data class Success(
        val catalog: CloudIndexCatalog,
        val staleError: String? = null,
    ) : CloudCatalogFetchResult

    data class Failure(
        val message: String,
    ) : CloudCatalogFetchResult
}

@Immutable
data class CloudCompanionAsset(
    val kind: CloudResourceKind,
    val name: String,
    val sizeBytes: Long,
    val availableInRepo: Boolean,
    val alreadyInstalled: Boolean,
)

@Immutable
data class CloudPresetPreview(
    val presetSizeBytes: Long,
    val companions: List<CloudCompanionAsset>,
) {
    val missingDownloadBytes: Long
        get() =
            presetSizeBytes +
                companions
                    .filter { it.availableInRepo && !it.alreadyInstalled }
                    .sumOf { it.sizeBytes }

    val totalBundledBytes: Long
        get() =
            presetSizeBytes +
                companions
                    .filter { it.availableInRepo }
                    .sumOf { it.sizeBytes }
}

@Immutable
data class CloudBatchCompanionSummary(
    val companionsToDownload: List<CloudCompanionAsset>,
    val ddcToDownloadCount: Int = 0,
    val ddcToDownloadBytes: Long = 0L,
    val kernelToDownloadCount: Int = 0,
    val kernelToDownloadBytes: Long = 0L,
    val alreadySavedCount: Int,
    val alreadySavedBytes: Long = 0L,
    val unavailableNames: List<String>,
    val failedPresetCount: Int,
) {
    val missingDownloadBytes: Long
        get() = ddcToDownloadBytes + kernelToDownloadBytes
}

@Immutable
data class CloudSingleDownloadResult(
    val itemName: String,
    val companionCount: Int,
    val companionNames: List<String> = emptyList(),
    val totalDownloadedBytes: Long = 0L,
    val savedPresetId: Long? = null,
)

@Immutable
data class CloudBatchDownloadSummary(
    val requestedCount: Int,
    val succeededCount: Int,
    val companionCount: Int,
    val totalDownloadedBytes: Long = 0L,
    val failedCount: Int,
    val failedPaths: Set<String> = emptySet(),
    val skippedConflictCount: Int = 0,
)

@Immutable
data class CloudPresetReviewData(
    val item: CloudRepoItem,
    val localPreset: Preset,
    val source: CloudPresetSource?,
    val status: CloudPresetSyncStatus,
    val diff: PresetDiffResult,
)

@Immutable
data class CloudUpdateResolutionResult(
    val resolution: CloudConflictResolution,
    val originalName: String,
    val savedName: String,
    val savedPresetId: Long?,
)

private data class CachedPresetDeps(
    val ddc: String?,
    val kernel: String?,
    val lastAccessMs: Long,
)

private data class PendingPresetSave(
    val preset: Preset,
    val isUpdate: Boolean,
    val sourcePath: String,
    val sourceRevision: String,
)

private data class ParsedTreeResult(
    val presets: List<CloudRepoItem>,
    val ddcs: List<CloudRepoItem>,
    val kernels: List<CloudRepoItem>,
    val manifestSha: String?,
)

@Singleton
class CloudPresetRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val client: OkHttpClient,
        private val viperRepository: ViperRepository,
    ) {
        companion object {
            private const val TAG = "CloudPresets"
            private const val REPO_OWNER = "Fleur-Project"
            private const val REPO_NAME = "ViPER4Android-Presets-Repository"
            private const val REPO_BRANCH = "main"
            private const val TREE_API_URL =
                "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/git/trees/$REPO_BRANCH?recursive=1"
            private const val PRESETS_MANIFEST_PATH = "presets_index.json"
            private const val CACHE_TREE_FILE = "cloud_presets_tree.json"
            private const val CACHE_META_FILE = "cloud_presets_meta.json"
            private const val CACHE_MANIFEST_FILE = "cloud_presets_manifest.json"
            private const val CACHE_MANIFEST_META_FILE = "cloud_presets_manifest_meta.json"
            private const val CACHE_DEPS_FILE = "cloud_preset_deps_v1.json"
            private const val CACHE_JSON_DIR = "cloud_preset_json"
            private const val CACHE_TTL_MS = 12 * 60 * 60 * 1000L
            private const val PREVIEW_RAM_CACHE_LIMIT = 128
            private const val DEPS_CACHE_MAX_ENTRIES = 5000
            private const val DEPS_CACHE_PRUNE_TO = 4000
            private const val JSON_DISK_CACHE_MAX_FILES = 2500
            private const val JSON_DISK_CACHE_PRUNE_TO = 2000
            private const val INSPECT_CONCURRENCY = 12
            private const val DOWNLOAD_CONCURRENCY = 10
            private const val DB_BATCH_SIZE = 100
            private const val PROGRESS_THROTTLE_MS = 120L
            private const val INSPECT_EMIT_STEP = 25
            private const val MAX_HTTP_RETRIES = 2
        }

        private val cacheLock = Any()
        private val depsLock = Any()
        private val jsonDiskLock = Any()
        private val fileLocks = ConcurrentHashMap<String, Mutex>()
        private val previewJsonCache = LinkedHashMap<String, String>(PREVIEW_RAM_CACHE_LIMIT, 0.75f, true)
        private var depsCacheMap: ConcurrentHashMap<String, CachedPresetDeps>? = null

        @Volatile
        private var depsCacheDirty = false

        private suspend fun <T> withFileLock(
            destFile: File,
            block: suspend () -> T,
        ): T {
            val lock = fileLocks.getOrPut(destFile.absolutePath) { Mutex() }
            return lock.withLock { block() }
        }

        suspend fun inspectPreset(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): CloudPresetPreview =
            withContext(Dispatchers.IO) {
                val installedDdcs = listInstalledFileNamesLower("DDC")
                val installedKernels = listInstalledFileNamesLower("Kernel")
                val (ddcName, kernelName) = resolveItemDeps(item, catalog)
                CloudPresetPreview(
                    presetSizeBytes = item.sizeBytes,
                    companions =
                        resolveCompanionsFromDeps(
                            ddcName = ddcName,
                            kernelName = kernelName,
                            catalog = catalog,
                            installedDdcLower = installedDdcs,
                            installedKernelLower = installedKernels,
                        ),
                )
            }

        suspend fun inspectBatch(
            items: List<CloudRepoItem>,
            catalog: CloudIndexCatalog,
            onProgress: (scannedPresets: Int, totalPresets: Int, partial: CloudBatchCompanionSummary) -> Unit = { _, _, _ -> },
        ): CloudBatchCompanionSummary =
            withContext(Dispatchers.IO) {
                val presetItems = items.filter { it.kind == CloudResourceKind.PRESET }
                val totalPresets = presetItems.size
                if (totalPresets == 0) {
                    return@withContext CloudBatchCompanionSummary(
                        companionsToDownload = emptyList(),
                        alreadySavedCount = 0,
                        unavailableNames = emptyList(),
                        failedPresetCount = 0,
                    )
                }

                val explicitDdcKeys =
                    items
                        .asSequence()
                        .filter { it.kind == CloudResourceKind.DDC }
                        .mapTo(HashSet()) { sanitizeFileName(it.fileName).lowercase() }
                val explicitKernelKeys =
                    items
                        .asSequence()
                        .filter { it.kind == CloudResourceKind.KERNEL }
                        .mapTo(HashSet()) { sanitizeFileName(it.fileName).lowercase() }
                val installedDdcLower = listInstalledFileNamesLower("DDC")
                val installedKernelLower = listInstalledFileNamesLower("Kernel")

                val stateMutex = Mutex()
                val discovered = LinkedHashMap<Pair<CloudResourceKind, String>, CloudCompanionAsset>()
                var failedPresetCount = 0
                var scannedCount = 0
                var lastEmitMs = 0L

                fun buildSummarySnapshot(): CloudBatchCompanionSummary {
                    val toDownload = mutableListOf<CloudCompanionAsset>()
                    var ddcCount = 0
                    var ddcBytes = 0L
                    var kernelCount = 0
                    var kernelBytes = 0L
                    var alreadySavedCount = 0
                    var alreadySavedBytes = 0L
                    val unavailableNames = mutableListOf<String>()
                    discovered.values.forEach { asset ->
                        when {
                            !asset.availableInRepo -> {
                                unavailableNames.add(asset.name)
                            }

                            asset.alreadyInstalled -> {
                                alreadySavedCount++
                                alreadySavedBytes += asset.sizeBytes
                            }

                            else -> {
                                toDownload.add(asset)
                                when (asset.kind) {
                                    CloudResourceKind.DDC -> {
                                        ddcCount++
                                        ddcBytes += asset.sizeBytes
                                    }

                                    CloudResourceKind.KERNEL -> {
                                        kernelCount++
                                        kernelBytes += asset.sizeBytes
                                    }

                                    CloudResourceKind.PRESET -> {}
                                }
                            }
                        }
                    }
                    return CloudBatchCompanionSummary(
                        companionsToDownload = toDownload,
                        ddcToDownloadCount = ddcCount,
                        ddcToDownloadBytes = ddcBytes,
                        kernelToDownloadCount = kernelCount,
                        kernelToDownloadBytes = kernelBytes,
                        alreadySavedCount = alreadySavedCount,
                        alreadySavedBytes = alreadySavedBytes,
                        unavailableNames = unavailableNames,
                        failedPresetCount = failedPresetCount,
                    )
                }

                fun recordResolved(companions: List<CloudCompanionAsset>?) {
                    scannedCount++
                    if (companions == null) {
                        failedPresetCount++
                    } else {
                        companions.forEach { asset ->
                            val normalizedKey = sanitizeFileName(asset.name).lowercase()
                            val alreadySelectedExplicitly =
                                when (asset.kind) {
                                    CloudResourceKind.DDC -> normalizedKey in explicitDdcKeys
                                    CloudResourceKind.KERNEL -> normalizedKey in explicitKernelKeys
                                    CloudResourceKind.PRESET -> false
                                }
                            if (!alreadySelectedExplicitly) {
                                discovered.putIfAbsent(asset.kind to normalizedKey, asset)
                            }
                        }
                    }
                }

                val networkMisses = mutableListOf<CloudRepoItem>()
                for (preset in presetItems) {
                    coroutineContext.ensureActive()
                    val cachedDeps = lookupInstantDeps(preset, catalog)
                    if (cachedDeps != null) {
                        recordResolved(
                            resolveCompanionsFromDeps(
                                ddcName = cachedDeps.ddc,
                                kernelName = cachedDeps.kernel,
                                catalog = catalog,
                                installedDdcLower = installedDdcLower,
                                installedKernelLower = installedKernelLower,
                            ),
                        )
                    } else {
                        networkMisses.add(preset)
                    }
                }

                if (scannedCount > 0 && networkMisses.isNotEmpty()) {
                    val snapshot = buildSummarySnapshot()
                    lastEmitMs = System.currentTimeMillis()
                    onProgress(scannedCount, totalPresets, snapshot)
                }

                try {
                    if (networkMisses.isNotEmpty()) {
                        val gate = Semaphore(INSPECT_CONCURRENCY)
                        val inFlightJson = ConcurrentHashMap<String, CompletableDeferred<String>>()
                        coroutineScope {
                            networkMisses
                                .map { preset ->
                                    async {
                                        gate.withPermit {
                                            val companions =
                                                try {
                                                    val (ddcName, kernelName) =
                                                        resolveItemDepsWithDeduplication(preset, catalog, inFlightJson)
                                                    resolveCompanionsFromDeps(
                                                        ddcName = ddcName,
                                                        kernelName = kernelName,
                                                        catalog = catalog,
                                                        installedDdcLower = installedDdcLower,
                                                        installedKernelLower = installedKernelLower,
                                                    )
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    FileLogger.w(TAG, "Batch inspect failed for ${preset.path}: ${e.message}")
                                                    null
                                                }
                                            var emitSnapshot: Pair<Int, CloudBatchCompanionSummary>? = null
                                            stateMutex.withLock {
                                                recordResolved(companions)
                                                val now = System.currentTimeMillis()
                                                if (scannedCount == totalPresets ||
                                                    scannedCount % INSPECT_EMIT_STEP == 0 ||
                                                    (now - lastEmitMs) >= PROGRESS_THROTTLE_MS
                                                ) {
                                                    lastEmitMs = now
                                                    emitSnapshot = scannedCount to buildSummarySnapshot()
                                                }
                                            }
                                            emitSnapshot?.let { (count, summary) ->
                                                onProgress(count, totalPresets, summary)
                                            }
                                        }
                                    }
                                }.awaitAll()
                        }
                    }
                    buildSummarySnapshot()
                } finally {
                    withContext(NonCancellable) {
                        flushDepsCacheIfDirty()
                    }
                }
            }

        private fun lookupInstantDeps(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): CachedPresetDeps? {
            val manifestEntry = catalog.presetManifest[item.path]
            if (manifestEntry != null && (manifestEntry.sha.isEmpty() || manifestEntry.sha == item.sha)) {
                return CachedPresetDeps(
                    ddc = manifestEntry.ddc,
                    kernel = manifestEntry.kernel,
                    lastAccessMs = System.currentTimeMillis(),
                )
            }
            val key = presetCacheKey(item)
            getDepsCache()[key]?.let { existing ->
                val touched = existing.copy(lastAccessMs = System.currentTimeMillis())
                getDepsCache()[key] = touched
                return touched
            }
            val diskText = readJsonFromDiskCache(item) ?: return null
            return parseAndStoreDeps(item, diskText)
        }

        private suspend fun resolveItemDeps(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): Pair<String?, String?> {
            lookupInstantDeps(item, catalog)?.let { return it.ddc to it.kernel }
            val rawJson = fetchPresetJsonCached(item)
            val parsed = parseAndStoreDeps(item, rawJson)
            return parsed.ddc to parsed.kernel
        }

        private suspend fun resolveItemDepsWithDeduplication(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
            inFlightJson: ConcurrentHashMap<String, CompletableDeferred<String>>,
        ): Pair<String?, String?> {
            lookupInstantDeps(item, catalog)?.let { return it.ddc to it.kernel }
            val key = presetCacheKey(item)
            val existingDeferred = inFlightJson[key]
            val rawJson =
                if (existingDeferred != null) {
                    existingDeferred.await()
                } else {
                    val created = CompletableDeferred<String>()
                    val race = inFlightJson.putIfAbsent(key, created)
                    if (race != null) {
                        race.await()
                    } else {
                        try {
                            val text = fetchPresetJsonCached(item)
                            created.complete(text)
                            text
                        } catch (e: Throwable) {
                            created.completeExceptionally(e)
                            throw e
                        } finally {
                            inFlightJson.remove(key, created)
                        }
                    }
                }
            val parsed = parseAndStoreDeps(item, rawJson)
            return parsed.ddc to parsed.kernel
        }

        private fun parseAndStoreDeps(
            item: CloudRepoItem,
            rawJson: String,
        ): CachedPresetDeps {
            val parsed = deserializeEffectPrefs(JSONObject(rawJson), EffectState())
            val ddc = stripVdcExtension(parsed.ddc.device.trim()).takeIf { parsed.ddc.enable && it.isNotEmpty() }
            val kernel =
                parsed.convolver.kernelFile
                    .trim()
                    .takeIf { parsed.convolver.enable && it.isNotEmpty() }
            val entry = CachedPresetDeps(ddc = ddc, kernel = kernel, lastAccessMs = System.currentTimeMillis())
            getDepsCache()[presetCacheKey(item)] = entry
            depsCacheDirty = true
            return entry
        }

        private fun resolveCompanionsFromDeps(
            ddcName: String?,
            kernelName: String?,
            catalog: CloudIndexCatalog,
            installedDdcLower: Set<String>,
            installedKernelLower: Set<String>,
        ): List<CloudCompanionAsset> =
            buildList {
                if (!ddcName.isNullOrEmpty()) {
                    val match = findMatchingDdc(catalog, ddcName)
                    val displayName = match?.fileName ?: "$ddcName.vdc"
                    val installedName = sanitizeFileName(displayName).lowercase()
                    add(
                        CloudCompanionAsset(
                            kind = CloudResourceKind.DDC,
                            name = displayName,
                            sizeBytes = match?.sizeBytes ?: 0L,
                            availableInRepo = match != null,
                            alreadyInstalled = installedName in installedDdcLower,
                        ),
                    )
                }
                if (!kernelName.isNullOrEmpty()) {
                    val match = findMatchingKernel(catalog, kernelName)
                    val fileName = sanitizeFileName(match?.fileName ?: kernelName)
                    add(
                        CloudCompanionAsset(
                            kind = CloudResourceKind.KERNEL,
                            name = match?.fileName ?: fileName,
                            sizeBytes = match?.sizeBytes ?: 0L,
                            availableInRepo = match != null,
                            alreadyInstalled = fileName.lowercase() in installedKernelLower,
                        ),
                    )
                }
            }

        suspend fun fetchCatalog(forceRefresh: Boolean = false): CloudCatalogFetchResult =
            withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val cached = readCachedCatalog()
                if (!forceRefresh && cached != null && (now - cached.second.fetchedAtMs) < CACHE_TTL_MS) {
                    val cachedManifestSha = cached.third
                    val catalog =
                        if (cachedManifestSha != null && cached.second.presetManifest.isEmpty()) {
                            val manifest = loadOrFetchManifest(cachedManifestSha, forceRefresh = false)
                            cached.second.copy(fromCache = true, presetManifest = manifest)
                        } else {
                            cached.second.copy(fromCache = true)
                        }
                    return@withContext CloudCatalogFetchResult.Success(catalog)
                }

                try {
                    val requestBuilder =
                        Request
                            .Builder()
                            .url(TREE_API_URL)
                            .header("Accept", "application/vnd.github+json")
                    val cachedEtag = cached?.first
                    if (!cachedEtag.isNullOrBlank()) {
                        requestBuilder.header("If-None-Match", cachedEtag)
                    }

                    client.newCall(requestBuilder.build()).execute().use { response ->
                        if (response.code == 304 && cached != null) {
                            writeCacheMeta(cached.first, now)
                            val cachedManifestSha = cached.third
                            val updatedCatalog =
                                if (cachedManifestSha != null) {
                                    val manifest = loadOrFetchManifest(cachedManifestSha, forceRefresh)
                                    cached.second.copy(fetchedAtMs = now, fromCache = false, presetManifest = manifest)
                                } else {
                                    cached.second.copy(fetchedAtMs = now, fromCache = false)
                                }
                            return@withContext CloudCatalogFetchResult.Success(updatedCatalog)
                        }
                        if (!response.isSuccessful) {
                            val err = "HTTP ${response.code}"
                            return@withContext if (cached != null) {
                                CloudCatalogFetchResult.Success(
                                    catalog = cached.second.copy(fromCache = true),
                                    staleError = err,
                                )
                            } else {
                                CloudCatalogFetchResult.Failure(err)
                            }
                        }

                        val body = response.body.string()
                        val etag = response.header("ETag").orEmpty()
                        val parsed = parseTreeJson(body)
                        val manifest =
                            parsed.manifestSha?.let { loadOrFetchManifest(it, forceRefresh) }.orEmpty()
                        val catalog =
                            CloudIndexCatalog(
                                presets = parsed.presets,
                                ddcs = parsed.ddcs,
                                kernels = parsed.kernels,
                                fetchedAtMs = now,
                                fromCache = false,
                                presetManifest = manifest,
                            )
                        writeCache(body, etag, now)
                        CloudCatalogFetchResult.Success(catalog)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    FileLogger.e(TAG, "Failed to fetch cloud tree", e)
                    val msg = e.message ?: "Network error"
                    if (cached != null) {
                        CloudCatalogFetchResult.Success(
                            catalog = cached.second.copy(fromCache = true),
                            staleError = msg,
                        )
                    } else {
                        CloudCatalogFetchResult.Failure(msg)
                    }
                }
            }

        suspend fun downloadItem(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): CloudSingleDownloadResult =
            withContext(Dispatchers.IO) {
                try {
                    when (item.kind) {
                        CloudResourceKind.PRESET -> {
                            val allPresets = viperRepository.getAllPresets().first()
                            val allSources = viperRepository.getAllCloudPresetSourcesList()
                            val (existing, _) = findBestLocalMatch(item, allPresets, allSources)
                            val prepared =
                                preparePresetForSave(
                                    item = item,
                                    catalog = catalog,
                                    existingId = existing?.id,
                                    existingCreatedAt = existing?.createdAt,
                                    existingIsFavorite = existing?.isFavorite == true,
                                    targetPresetName = existing?.name ?: item.displayName,
                                    syncDisk = true,
                                    companionTracker = null,
                                )
                            val savedPresetId =
                                if (existing != null) {
                                    viperRepository.updatePreset(prepared.preset)
                                    existing.id
                                } else {
                                    viperRepository.savePreset(prepared.preset)
                                }
                            viperRepository.saveCloudPresetSource(
                                CloudPresetSource(
                                    presetId = savedPresetId,
                                    sourcePath = item.path,
                                    sourceRevision = item.sha,
                                    lastImportedJson = prepared.preset.settingsJson,
                                    updatedAt = prepared.preset.updatedAt,
                                ),
                            )
                            CloudSingleDownloadResult(
                                itemName = prepared.preset.name,
                                companionCount = prepared.downloadedCompanionNames.size,
                                companionNames = prepared.downloadedCompanionNames,
                                totalDownloadedBytes = prepared.totalDownloadedBytes,
                                savedPresetId = savedPresetId,
                            )
                        }

                        CloudResourceKind.DDC -> {
                            downloadFileToDir(item.path, getFilesDir("DDC"), sanitizeFileName(item.fileName), syncDisk = true)
                            CloudSingleDownloadResult(
                                itemName = item.displayName,
                                companionCount = 0,
                                totalDownloadedBytes = item.sizeBytes,
                            )
                        }

                        CloudResourceKind.KERNEL -> {
                            downloadFileToDir(item.path, getFilesDir("Kernel"), sanitizeFileName(item.fileName), syncDisk = true)
                            CloudSingleDownloadResult(
                                itemName = item.displayName,
                                companionCount = 0,
                                totalDownloadedBytes = item.sizeBytes,
                            )
                        }
                    }
                } finally {
                    withContext(NonCancellable) {
                        flushDepsCacheIfDirty()
                    }
                }
            }

        suspend fun downloadBatch(
            items: List<CloudRepoItem>,
            catalog: CloudIndexCatalog,
            onActivePathsChanged: (Set<String>) -> Unit = {},
            onProgress: (completed: Int, total: Int, downloadedBytes: Long, currentName: String) -> Unit,
        ): CloudBatchDownloadSummary =
            withContext(Dispatchers.IO) {
                val total = items.size
                if (total == 0) {
                    return@withContext CloudBatchDownloadSummary(
                        requestedCount = 0,
                        succeededCount = 0,
                        companionCount = 0,
                        totalDownloadedBytes = 0L,
                        failedCount = 0,
                        failedPaths = emptySet(),
                    )
                }

                val existingMetaMap = viperRepository.getPresetMetaMap()
                val existingPresets = viperRepository.getAllPresets().first()
                val existingSources = viperRepository.getAllCloudPresetSourcesList()
                val metaByName = ConcurrentHashMap<String, PresetMeta>(existingMetaMap)
                val companionLocks = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

                val completedCount = AtomicInteger(0)
                val succeededCount = AtomicInteger(0)
                val companionCount = AtomicInteger(0)
                val skippedConflictCount = AtomicInteger(0)
                val downloadedBytes = AtomicLong(0L)
                val failedPaths = LinkedHashSet<String>()
                val activePaths = LinkedHashSet<String>()
                val progressLock = Any()
                var lastEmitMs = 0L

                val dbBufferMutex = Mutex()
                val pendingDbSaves = mutableListOf<PendingPresetSave>()

                suspend fun flushDbBatch(force: Boolean) {
                    val batch: List<PendingPresetSave> =
                        dbBufferMutex.withLock {
                            if (pendingDbSaves.isEmpty() || (!force && pendingDbSaves.size < DB_BATCH_SIZE)) {
                                emptyList()
                            } else {
                                pendingDbSaves.toList().also { pendingDbSaves.clear() }
                            }
                        }
                    if (batch.isEmpty()) return
                    // Keep the newest entry per preset name so a single SQLite batch never inserts duplicates.
                    val deduped = LinkedHashMap<String, PendingPresetSave>(batch.size)
                    batch.forEach { deduped[it.preset.name] = it }
                    val toInsert = mutableListOf<PendingPresetSave>()
                    val toUpdate = mutableListOf<PendingPresetSave>()
                    deduped.values.forEach { entry ->
                        if (entry.isUpdate) toUpdate.add(entry) else toInsert.add(entry)
                    }
                    val insertedIds =
                        viperRepository.upsertPresetBatch(
                            toInsert = toInsert.map { it.preset },
                            toUpdate = toUpdate.map { it.preset },
                        )
                    val sourcesToSave = mutableListOf<CloudPresetSource>()
                    toUpdate.forEach { entry ->
                        if (entry.preset.id > 0L) {
                            sourcesToSave +=
                                CloudPresetSource(
                                    presetId = entry.preset.id,
                                    sourcePath = entry.sourcePath,
                                    sourceRevision = entry.sourceRevision,
                                    lastImportedJson = entry.preset.settingsJson,
                                    updatedAt = entry.preset.updatedAt,
                                )
                        }
                    }
                    val count = minOf(toInsert.size, insertedIds.size)
                    for (index in 0 until count) {
                        val entry = toInsert[index]
                        val newId = insertedIds[index]
                        if (newId > 0L) {
                            sourcesToSave +=
                                CloudPresetSource(
                                    presetId = newId,
                                    sourcePath = entry.sourcePath,
                                    sourceRevision = entry.sourceRevision,
                                    lastImportedJson = entry.preset.settingsJson,
                                    updatedAt = entry.preset.updatedAt,
                                )
                        }
                    }
                    viperRepository.saveCloudPresetSources(sourcesToSave)
                }

                fun emitProgressIfNeeded(
                    currentName: String,
                    force: Boolean,
                ) {
                    val snapshot: Pair<Set<String>, Triple<Int, Long, String>>? =
                        synchronized(progressLock) {
                            val now = System.currentTimeMillis()
                            val done = completedCount.get()
                            if (!force && done < total && (now - lastEmitMs) < PROGRESS_THROTTLE_MS) {
                                null
                            } else {
                                lastEmitMs = now
                                activePaths.toSet() to Triple(done, downloadedBytes.get(), currentName)
                            }
                        }
                    if (snapshot != null) {
                        onActivePathsChanged(snapshot.first)
                        onProgress(snapshot.second.first, total, snapshot.second.second, snapshot.second.third)
                    }
                }

                onProgress(0, total, 0L, items.first().displayName)

                try {
                    val gate = Semaphore(DOWNLOAD_CONCURRENCY)
                    coroutineScope {
                        items
                            .map { item ->
                                async {
                                    gate.withPermit {
                                        coroutineContext.ensureActive()
                                        synchronized(progressLock) {
                                            activePaths.add(item.path)
                                        }
                                        emitProgressIfNeeded(item.displayName, force = false)

                                        try {
                                            when (item.kind) {
                                                CloudResourceKind.PRESET -> {
                                                    val (matchedPreset, matchedSource) =
                                                        findBestLocalMatch(item, existingPresets, existingSources)
                                                    val syncStatus =
                                                        classifyCloudPresetUpdate(item.sha, matchedPreset, matchedSource)
                                                    if (syncStatus == CloudPresetSyncStatus.Conflict) {
                                                        skippedConflictCount.incrementAndGet()
                                                        return@withPermit
                                                    }
                                                    val meta = metaByName[matchedPreset?.name ?: item.displayName]
                                                    val prepared =
                                                        preparePresetForSave(
                                                            item = item,
                                                            catalog = catalog,
                                                            existingId = matchedPreset?.id ?: meta?.id,
                                                            existingCreatedAt = matchedPreset?.createdAt ?: meta?.createdAt,
                                                            existingIsFavorite = matchedPreset?.isFavorite ?: meta?.isFavorite ?: false,
                                                            targetPresetName = matchedPreset?.name ?: item.displayName,
                                                            syncDisk = false,
                                                            companionTracker = companionLocks,
                                                        )
                                                    dbBufferMutex.withLock {
                                                        pendingDbSaves.add(
                                                            PendingPresetSave(
                                                                preset = prepared.preset,
                                                                isUpdate = matchedPreset != null || meta != null,
                                                                sourcePath = item.path,
                                                                sourceRevision = item.sha,
                                                            ),
                                                        )
                                                    }
                                                    flushDbBatch(force = false)
                                                    succeededCount.incrementAndGet()
                                                    companionCount.addAndGet(prepared.downloadedCompanionNames.size)
                                                    downloadedBytes.addAndGet(prepared.totalDownloadedBytes)
                                                }

                                                CloudResourceKind.DDC -> {
                                                    downloadFileToDir(
                                                        repoPath = item.path,
                                                        destDir = getFilesDir("DDC"),
                                                        destFileName = sanitizeFileName(item.fileName),
                                                        syncDisk = false,
                                                    )
                                                    succeededCount.incrementAndGet()
                                                    downloadedBytes.addAndGet(item.sizeBytes)
                                                }

                                                CloudResourceKind.KERNEL -> {
                                                    downloadFileToDir(
                                                        repoPath = item.path,
                                                        destDir = getFilesDir("Kernel"),
                                                        destFileName = sanitizeFileName(item.fileName),
                                                        syncDisk = false,
                                                    )
                                                    succeededCount.incrementAndGet()
                                                    downloadedBytes.addAndGet(item.sizeBytes)
                                                }
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            FileLogger.e(TAG, "Batch item failed: ${item.path}", e)
                                            synchronized(progressLock) {
                                                failedPaths.add(item.path)
                                            }
                                        } finally {
                                            val done = completedCount.incrementAndGet()
                                            synchronized(progressLock) {
                                                activePaths.remove(item.path)
                                            }
                                            emitProgressIfNeeded(item.displayName, force = done == total)
                                        }
                                    }
                                }
                            }.awaitAll()
                    }
                } finally {
                    withContext(NonCancellable) {
                        runCatching { flushDbBatch(force = true) }
                            .onFailure { FileLogger.w(TAG, "Final batch DB flush failed: ${it.message}") }
                        flushDepsCacheIfDirty()
                        onActivePathsChanged(emptySet())
                    }
                }

                CloudBatchDownloadSummary(
                    requestedCount = total,
                    succeededCount = succeededCount.get(),
                    companionCount = companionCount.get(),
                    totalDownloadedBytes = downloadedBytes.get(),
                    failedCount = failedPaths.size,
                    failedPaths = failedPaths.toSet(),
                    skippedConflictCount = skippedConflictCount.get(),
                )
            }

        suspend fun prepareRemotePresetReview(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): CloudPresetReviewData =
            withContext(Dispatchers.IO) {
                val allPresets = viperRepository.getAllPresets().first()
                val allSources = viperRepository.getAllCloudPresetSourcesList()
                val (localPreset, source) = findBestLocalMatch(item, allPresets, allSources)
                requireNotNull(localPreset) { "No local preset found for ${item.displayName}" }
                val rawJson = fetchPresetJsonCached(item)
                val obj = JSONObject(rawJson)
                val remoteParsed = deserializeEffectPrefs(obj, EffectState())
                val resolvedDdc = stripVdcExtension(remoteParsed.ddc.device.trim())
                val matchedDdc = if (remoteParsed.ddc.enable && resolvedDdc.isNotEmpty()) findMatchingDdc(catalog, resolvedDdc) else null
                val resolvedKernel = remoteParsed.convolver.kernelFile.trim()
                val matchedKernel =
                    if (remoteParsed.convolver.enable && resolvedKernel.isNotEmpty()) {
                        findMatchingKernel(catalog, resolvedKernel)
                    } else {
                        null
                    }
                val normalizedRemote =
                    remoteParsed.copy(
                        ddc = remoteParsed.ddc.copy(device = matchedDdc?.displayName ?: resolvedDdc),
                        convolver =
                            remoteParsed.convolver.copy(
                                kernelFile = matchedKernel?.let { sanitizeFileName(it.fileName) } ?: resolvedKernel,
                            ),
                    )
                val localState = deserializeEffectPrefs(JSONObject(localPreset.settingsJson), EffectState())
                val status = classifyCloudPresetUpdate(item.sha, localPreset, source)
                CloudPresetReviewData(
                    item = item,
                    localPreset = localPreset,
                    source = source,
                    status = status,
                    diff = diffEffectStates(localState, normalizedRemote),
                )
            }

        suspend fun resolveCloudPresetUpdate(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
            existingPreset: Preset,
            resolution: CloudConflictResolution,
        ): CloudUpdateResolutionResult =
            withContext(Dispatchers.IO) {
                when (resolution) {
                    CloudConflictResolution.KeepLocal -> {
                        CloudUpdateResolutionResult(
                            resolution = resolution,
                            originalName = existingPreset.name,
                            savedName = existingPreset.name,
                            savedPresetId = existingPreset.id,
                        )
                    }

                    CloudConflictResolution.ReplaceLocal -> {
                        val prepared =
                            preparePresetForSave(
                                item = item,
                                catalog = catalog,
                                existingId = existingPreset.id,
                                existingCreatedAt = existingPreset.createdAt,
                                existingIsFavorite = existingPreset.isFavorite,
                                targetPresetName = existingPreset.name,
                                syncDisk = true,
                                companionTracker = null,
                            )
                        viperRepository.updatePreset(prepared.preset)
                        viperRepository.saveCloudPresetSource(
                            CloudPresetSource(
                                presetId = existingPreset.id,
                                sourcePath = item.path,
                                sourceRevision = item.sha,
                                lastImportedJson = prepared.preset.settingsJson,
                                updatedAt = prepared.preset.updatedAt,
                            ),
                        )
                        CloudUpdateResolutionResult(
                            resolution = resolution,
                            originalName = existingPreset.name,
                            savedName = existingPreset.name,
                            savedPresetId = existingPreset.id,
                        )
                    }

                    CloudConflictResolution.SaveSeparate -> {
                        val allNames = viperRepository.getAllPresets().first().map { it.name }
                        val separateName = uniqueSeparatePresetName(existingPreset.name, allNames)
                        val prepared =
                            preparePresetForSave(
                                item = item,
                                catalog = catalog,
                                existingId = null,
                                existingCreatedAt = null,
                                existingIsFavorite = false,
                                targetPresetName = separateName,
                                syncDisk = true,
                                companionTracker = null,
                            )
                        val newId = viperRepository.savePreset(prepared.preset)
                        viperRepository.saveCloudPresetSource(
                            CloudPresetSource(
                                presetId = newId,
                                sourcePath = item.path,
                                sourceRevision = item.sha,
                                lastImportedJson = prepared.preset.settingsJson,
                                updatedAt = prepared.preset.updatedAt,
                            ),
                        )
                        CloudUpdateResolutionResult(
                            resolution = resolution,
                            originalName = existingPreset.name,
                            savedName = separateName,
                            savedPresetId = newId,
                        )
                    }
                }
            }

        fun getInstalledDdcNames(): Set<String> =
            getFilesDir("DDC")
                .listFiles()
                ?.asSequence()
                ?.filter { it.isFile && it.extension.equals("vdc", ignoreCase = true) }
                ?.map { it.nameWithoutExtension }
                ?.toSet()
                ?: emptySet()

        fun getInstalledKernelNames(): Set<String> =
            getFilesDir("Kernel")
                .listFiles()
                ?.asSequence()
                ?.filter { it.isFile }
                ?.map { it.name }
                ?.toSet()
                ?: emptySet()

        private fun listInstalledFileNamesLower(subDir: String): Set<String> =
            getFilesDir(subDir)
                .list()
                ?.mapTo(HashSet()) { it.lowercase() }
                ?: emptySet()

        private data class PreparedPresetSave(
            val preset: Preset,
            val downloadedCompanionNames: List<String>,
            val totalDownloadedBytes: Long,
        )

        private suspend fun preparePresetForSave(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
            existingId: Long?,
            existingCreatedAt: Long?,
            existingIsFavorite: Boolean = false,
            targetPresetName: String = item.displayName,
            syncDisk: Boolean,
            companionTracker: ConcurrentHashMap<String, CompletableDeferred<Boolean>>?,
        ): PreparedPresetSave {
            val rawJson = fetchPresetJsonCached(item)
            val obj = JSONObject(rawJson)
            val parsed = deserializeEffectPrefs(obj, EffectState())
            val downloadedCompanions = mutableListOf<String>()
            var totalBytes = item.sizeBytes

            // Normalize legacy `.vdc` suffix so ViperService.applyDdcDevice("$name.vdc") resolves cleanly.
            var resolvedDdcName = stripVdcExtension(parsed.ddc.device.trim())
            if (parsed.ddc.enable && resolvedDdcName.isNotEmpty()) {
                val matchedDdc = findMatchingDdc(catalog, resolvedDdcName)
                if (matchedDdc != null) {
                    resolvedDdcName = matchedDdc.displayName
                    val safeDdcFile = sanitizeFileName(matchedDdc.fileName)
                    val downloaded =
                        ensureCompanionDownloaded(
                            kindKey = "DDC:$safeDdcFile",
                            repoPath = matchedDdc.path,
                            destDir = getFilesDir("DDC"),
                            destFileName = safeDdcFile,
                            syncDisk = syncDisk,
                            tracker = companionTracker,
                        )
                    if (downloaded) {
                        downloadedCompanions.add(matchedDdc.fileName)
                        totalBytes += matchedDdc.sizeBytes
                    }
                }
            }

            var resolvedKernelName = parsed.convolver.kernelFile.trim()
            if (parsed.convolver.enable && resolvedKernelName.isNotEmpty()) {
                val matchedKernel = findMatchingKernel(catalog, resolvedKernelName)
                if (matchedKernel != null) {
                    resolvedKernelName = sanitizeFileName(matchedKernel.fileName)
                    val downloaded =
                        ensureCompanionDownloaded(
                            kindKey = "Kernel:$resolvedKernelName",
                            repoPath = matchedKernel.path,
                            destDir = getFilesDir("Kernel"),
                            destFileName = resolvedKernelName,
                            syncDisk = syncDisk,
                            tracker = companionTracker,
                        )
                    if (downloaded) {
                        downloadedCompanions.add(matchedKernel.fileName)
                        totalBytes += matchedKernel.sizeBytes
                    }
                }
            }

            coroutineContext.ensureActive()

            val ddcDep = resolvedDdcName.takeIf { parsed.ddc.enable && it.isNotEmpty() }
            val kernelDep = resolvedKernelName.takeIf { parsed.convolver.enable && it.isNotEmpty() }
            getDepsCache()[presetCacheKey(item)] =
                CachedPresetDeps(
                    ddc = ddcDep,
                    kernel = kernelDep,
                    lastAccessMs = System.currentTimeMillis(),
                )
            depsCacheDirty = true

            val normalizedState =
                parsed.copy(
                    ddc = parsed.ddc.copy(device = resolvedDdcName),
                    convolver = parsed.convolver.copy(kernelFile = resolvedKernelName),
                )
            val presetName = targetPresetName
            val createdAt = existingCreatedAt ?: obj.optLong("createdAt", System.currentTimeMillis())
            val now = System.currentTimeMillis()

            val fileJson =
                serializeEffectPrefs(
                    normalizedState,
                    name = presetName,
                    createdAt = createdAt,
                ).toString()
            val presetFile = File(getFilesDir("Preset"), "${sanitizeFileName(presetName)}.json")
            writeTextAtomically(presetFile, fileJson, syncDisk = syncDisk)

            val roomJson = serializeEffectPrefs(normalizedState).toString()
            val preset =
                Preset(
                    id = existingId ?: 0L,
                    name = presetName,
                    settingsJson = roomJson,
                    createdAt = createdAt,
                    updatedAt = now,
                    isFavorite = existingIsFavorite,
                )

            return PreparedPresetSave(
                preset = preset,
                downloadedCompanionNames = downloadedCompanions,
                totalDownloadedBytes = totalBytes,
            )
        }

        private suspend fun ensureCompanionDownloaded(
            kindKey: String,
            repoPath: String,
            destDir: File,
            destFileName: String,
            syncDisk: Boolean,
            tracker: ConcurrentHashMap<String, CompletableDeferred<Boolean>>?,
        ): Boolean {
            if (tracker == null) {
                return downloadCompanionIfMissing(repoPath, destDir, destFileName, syncDisk)
            }
            val existing = tracker[kindKey]
            if (existing != null) {
                existing.await()
                return false
            }
            val created = CompletableDeferred<Boolean>()
            val raced = tracker.putIfAbsent(kindKey, created)
            if (raced != null) {
                raced.await()
                return false
            }
            return try {
                val downloaded = downloadCompanionIfMissing(repoPath, destDir, destFileName, syncDisk)
                created.complete(downloaded)
                downloaded
            } catch (e: Throwable) {
                tracker.remove(kindKey, created)
                created.completeExceptionally(e)
                throw e
            }
        }

        private suspend fun downloadCompanionIfMissing(
            repoPath: String,
            destDir: File,
            destFileName: String,
            syncDisk: Boolean,
        ): Boolean {
            val destFile = File(destDir, destFileName)
            return withFileLock(destFile) {
                if (destFile.exists()) return@withFileLock false
                downloadFileToDirLocked(repoPath, destDir, destFile, syncDisk)
                true
            }
        }

        private suspend fun fetchPresetJsonCached(item: CloudRepoItem): String {
            val cacheKey = presetCacheKey(item)
            synchronized(previewJsonCache) {
                previewJsonCache[cacheKey]?.let { return it }
            }
            readJsonFromDiskCache(item)?.let { diskText ->
                synchronized(previewJsonCache) {
                    putRamCacheLocked(cacheKey, diskText)
                }
                return diskText
            }
            val text = fetchRawText(item.path)
            synchronized(previewJsonCache) {
                putRamCacheLocked(cacheKey, text)
            }
            writeJsonToDiskCache(item, text)
            return text
        }

        private fun putRamCacheLocked(
            cacheKey: String,
            text: String,
        ) {
            if (previewJsonCache.size >= PREVIEW_RAM_CACHE_LIMIT) {
                val oldestKey = previewJsonCache.keys.firstOrNull()
                if (oldestKey != null) previewJsonCache.remove(oldestKey)
            }
            previewJsonCache[cacheKey] = text
        }

        private fun presetCacheKey(item: CloudRepoItem): String = item.sha.ifBlank { item.path }

        private fun jsonDiskCacheFile(item: CloudRepoItem): File? {
            if (item.sha.isBlank()) return null
            val safeSha = item.sha.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val dir = File(context.cacheDir, CACHE_JSON_DIR)
            if (!dir.exists()) dir.mkdirs()
            return File(dir, "$safeSha.json")
        }

        private fun readJsonFromDiskCache(item: CloudRepoItem): String? {
            val file = jsonDiskCacheFile(item) ?: return null
            if (!file.exists()) return null
            return runCatching { file.readText() }.getOrNull()
        }

        private fun writeJsonToDiskCache(
            item: CloudRepoItem,
            text: String,
        ) {
            val file = jsonDiskCacheFile(item) ?: return
            runCatching {
                synchronized(jsonDiskLock) {
                    writeTextAtomically(file, text, syncDisk = false)
                    val dir = file.parentFile ?: return@synchronized
                    val files = dir.listFiles() ?: return@synchronized
                    if (files.size > JSON_DISK_CACHE_MAX_FILES) {
                        files
                            .sortedBy { it.lastModified() }
                            .take(files.size - JSON_DISK_CACHE_PRUNE_TO)
                            .forEach { it.delete() }
                    }
                }
            }.onFailure { e ->
                FileLogger.w(TAG, "Failed to write preset disk cache: ${e.message}")
            }
        }

        private fun getDepsCache(): ConcurrentHashMap<String, CachedPresetDeps> {
            depsCacheMap?.let { return it }
            synchronized(depsLock) {
                depsCacheMap?.let { return it }
                val loaded = ConcurrentHashMap<String, CachedPresetDeps>()
                val file = File(context.cacheDir, CACHE_DEPS_FILE)
                if (file.exists()) {
                    runCatching {
                        val root = JSONObject(file.readText())
                        val keys = root.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val obj = root.optJSONObject(key) ?: continue
                            loaded[key] =
                                CachedPresetDeps(
                                    ddc = obj.optString("ddc").takeIf { it.isNotEmpty() },
                                    kernel = obj.optString("kernel").takeIf { it.isNotEmpty() },
                                    lastAccessMs = obj.optLong("ts", 0L),
                                )
                        }
                    }.onFailure { e ->
                        FileLogger.w(TAG, "Ignoring corrupt deps cache: ${e.message}")
                    }
                }
                depsCacheMap = loaded
                return loaded
            }
        }

        private fun flushDepsCacheIfDirty() {
            if (!depsCacheDirty) return
            synchronized(depsLock) {
                if (!depsCacheDirty) return
                val map = depsCacheMap ?: return
                runCatching {
                    if (map.size > DEPS_CACHE_MAX_ENTRIES) {
                        val victims =
                            map.entries
                                .sortedBy { it.value.lastAccessMs }
                                .take(map.size - DEPS_CACHE_PRUNE_TO)
                        victims.forEach { map.remove(it.key) }
                    }
                    val root = JSONObject()
                    map.forEach { (key, deps) ->
                        val entry = JSONObject()
                        if (!deps.ddc.isNullOrEmpty()) entry.put("ddc", deps.ddc)
                        if (!deps.kernel.isNullOrEmpty()) entry.put("kernel", deps.kernel)
                        entry.put("ts", deps.lastAccessMs)
                        root.put(key, entry)
                    }
                    writeTextAtomically(File(context.cacheDir, CACHE_DEPS_FILE), root.toString(), syncDisk = false)
                    depsCacheDirty = false
                }.onFailure { e ->
                    FileLogger.w(TAG, "Failed to persist deps cache: ${e.message}")
                }
            }
        }

        private fun findMatchingDdc(
            catalog: CloudIndexCatalog,
            rawName: String,
        ): CloudRepoItem? {
            val bare = stripVdcExtension(rawName).lowercase()
            return catalog.ddcByLowerDisplayName[bare]
        }

        private fun findMatchingKernel(
            catalog: CloudIndexCatalog,
            rawFileName: String,
        ): CloudRepoItem? {
            val clean = rawFileName.substringAfterLast('/').substringAfterLast('\\').lowercase()
            return catalog.kernelByLowerFileName[clean]
        }

        private fun stripVdcExtension(name: String): String = if (name.endsWith(".vdc", ignoreCase = true)) name.dropLast(4) else name

        private suspend fun Call.awaitResponse(): Response =
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { cancel() }
                enqueue(
                    object : Callback {
                        override fun onFailure(
                            call: Call,
                            e: IOException,
                        ) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(e)
                            }
                        }

                        override fun onResponse(
                            call: Call,
                            response: Response,
                        ) {
                            if (continuation.isActive) {
                                continuation.resume(response)
                            } else {
                                response.close()
                            }
                        }
                    },
                )
            }

        private suspend fun <T> executeWithRetry(
            repoPath: String,
            block: suspend () -> T,
        ): T {
            var attempt = 0
            while (true) {
                coroutineContext.ensureActive()
                try {
                    return block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: RetryableHttpException) {
                    if (attempt >= MAX_HTTP_RETRIES) throw e
                    delay(250L * (1 shl attempt))
                    attempt++
                } catch (e: IOException) {
                    if (attempt >= MAX_HTTP_RETRIES) throw e
                    FileLogger.w(TAG, "Retrying $repoPath (${attempt + 1}/$MAX_HTTP_RETRIES): ${e.message}")
                    delay(250L * (1 shl attempt))
                    attempt++
                }
            }
        }

        private class RetryableHttpException(
            message: String,
        ) : IOException(message)

        private suspend fun fetchRawText(repoPath: String): String =
            executeWithRetry(repoPath) {
                val request = Request.Builder().url(buildRawUrl(repoPath)).build()
                client.newCall(request).awaitResponse().use { response ->
                    if (response.code == 429 || response.code >= 500) {
                        throw RetryableHttpException("HTTP ${response.code} for $repoPath")
                    }
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $repoPath")
                    response.body.string()
                }
            }

        private suspend fun downloadFileToDir(
            repoPath: String,
            destDir: File,
            destFileName: String,
            syncDisk: Boolean = true,
        ) {
            val destFile = File(destDir, destFileName)
            withFileLock(destFile) {
                downloadFileToDirLocked(repoPath, destDir, destFile, syncDisk)
            }
        }

        private suspend fun downloadFileToDirLocked(
            repoPath: String,
            destDir: File,
            destFile: File,
            syncDisk: Boolean,
        ) {
            executeWithRetry(repoPath) {
                val tmpFile = File.createTempFile("${destFile.name}.", ".downloading", destDir)
                val request = Request.Builder().url(buildRawUrl(repoPath)).build()
                try {
                    client.newCall(request).awaitResponse().use { response ->
                        if (response.code == 429 || response.code >= 500) {
                            throw RetryableHttpException("HTTP ${response.code} for $repoPath")
                        }
                        if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $repoPath")
                        response.body.byteStream().use { input ->
                            FileOutputStream(tmpFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    output.write(buffer, 0, read)
                                }
                                if (syncDisk) output.fd.sync()
                            }
                        }
                    }
                    replaceFileAtomically(tmpFile, destFile)
                } catch (e: Exception) {
                    tmpFile.delete()
                    throw e
                }
            }
        }

        private fun replaceFileAtomically(
            tmpFile: File,
            destFile: File,
        ) {
            if (tmpFile.renameTo(destFile)) return
            if (destFile.exists()) {
                val backupFile = File(destFile.parentFile, "${destFile.name}.bak")
                backupFile.delete()
                if (!destFile.renameTo(backupFile)) {
                    throw IOException("Failed to prepare replacement for ${destFile.name}")
                }
                if (tmpFile.renameTo(destFile)) {
                    backupFile.delete()
                    return
                }
                backupFile.renameTo(destFile)
            }
            throw IOException("Failed to rename temp file to ${destFile.name}")
        }

        private fun writeTextAtomically(
            destFile: File,
            text: String,
            syncDisk: Boolean = true,
        ) {
            val parent = destFile.parentFile ?: throw IOException("Missing parent for ${destFile.name}")
            val tmpFile = File.createTempFile("${destFile.name}.", ".writing", parent)
            try {
                FileOutputStream(tmpFile).use { fos ->
                    fos.write(text.toByteArray(Charsets.UTF_8))
                    if (syncDisk) fos.fd.sync()
                }
                replaceFileAtomically(tmpFile, destFile)
            } catch (e: Exception) {
                tmpFile.delete()
                throw e
            }
        }

        private fun buildRawUrl(repoPath: String): HttpUrl =
            HttpUrl
                .Builder()
                .scheme("https")
                .host("raw.githubusercontent.com")
                .addPathSegment(REPO_OWNER)
                .addPathSegment(REPO_NAME)
                .addPathSegment(REPO_BRANCH)
                .apply {
                    repoPath
                        .split('/')
                        .filter { it.isNotEmpty() }
                        .forEach(::addPathSegment)
                }.build()

        private fun sanitizeFileName(name: String): String {
            val leaf = name.substringAfterLast('/').substringAfterLast('\\')
            return leaf.replace("..", "_").ifBlank { "cloud_file" }
        }

        private fun getFilesDir(subDir: String): File {
            val dir = File(context.getExternalFilesDir(null), subDir)
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

        private fun parseTreeJson(rawJson: String): ParsedTreeResult {
            val root = JSONObject(rawJson)
            val tree = root.optJSONArray("tree") ?: return ParsedTreeResult(emptyList(), emptyList(), emptyList(), null)
            val presets = ArrayList<CloudRepoItem>(1050)
            val ddcs = ArrayList<CloudRepoItem>(650)
            val kernels = ArrayList<CloudRepoItem>(2400)
            var manifestSha: String? = null

            for (i in 0 until tree.length()) {
                val entry = tree.optJSONObject(i) ?: continue
                if (entry.optString("type") != "blob") continue
                val path = entry.optString("path")
                if (path.isBlank()) continue
                val sha = entry.optString("sha")
                if (path == PRESETS_MANIFEST_PATH) {
                    manifestSha = sha.ifBlank { "present" }
                    continue
                }
                val slashIdx = path.indexOf('/')
                if (slashIdx <= 0) continue
                val folder = path.substring(0, slashIdx)
                val fileName = path.substring(slashIdx + 1)
                if (fileName.contains('/')) continue
                val size = entry.optLong("size", 0L)

                when {
                    folder == CloudResourceKind.PRESET.folder && fileName.endsWith(".json", ignoreCase = true) -> {
                        presets.add(
                            CloudRepoItem(
                                path = path,
                                fileName = fileName,
                                displayName = fileName.substringBeforeLast('.'),
                                kind = CloudResourceKind.PRESET,
                                sizeBytes = size,
                                sha = sha,
                            ),
                        )
                    }

                    folder == CloudResourceKind.DDC.folder && fileName.endsWith(".vdc", ignoreCase = true) -> {
                        ddcs.add(
                            CloudRepoItem(
                                path = path,
                                fileName = fileName,
                                displayName = fileName.substringBeforeLast('.'),
                                kind = CloudResourceKind.DDC,
                                sizeBytes = size,
                                sha = sha,
                            ),
                        )
                    }

                    folder == CloudResourceKind.KERNEL.folder &&
                        (fileName.endsWith(".irs", ignoreCase = true) || fileName.endsWith(".wav", ignoreCase = true)) -> {
                        kernels.add(
                            CloudRepoItem(
                                path = path,
                                fileName = fileName,
                                displayName = fileName,
                                kind = CloudResourceKind.KERNEL,
                                sizeBytes = size,
                                sha = sha,
                            ),
                        )
                    }
                }
            }

            return ParsedTreeResult(
                presets = presets,
                ddcs = ddcs,
                kernels = kernels,
                manifestSha = manifestSha,
            )
        }

        private suspend fun loadOrFetchManifest(
            manifestSha: String,
            forceRefresh: Boolean,
        ): Map<String, CloudPresetManifestEntry> {
            val cached = readCachedManifest(manifestSha)
            if (!forceRefresh && cached != null) return cached
            return try {
                val raw = fetchRawText(PRESETS_MANIFEST_PATH)
                val parsed = parseManifestJson(raw)
                writeCachedManifest(raw, manifestSha)
                parsed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FileLogger.w(TAG, "Optional manifest fetch failed, falling back to per-preset scan: ${e.message}")
                cached ?: emptyMap()
            }
        }

        // Supports either {"presets": {"Preset/Foo.json": {...}}} or top-level {"Preset/Foo.json": {...}}.
        private fun parseManifestJson(rawJson: String): Map<String, CloudPresetManifestEntry> {
            val root = JSONObject(rawJson)
            val entriesObj = root.optJSONObject("presets") ?: root
            val map = HashMap<String, CloudPresetManifestEntry>(entriesObj.length())
            val keys = entriesObj.keys()
            while (keys.hasNext()) {
                val path = keys.next()
                val obj = entriesObj.optJSONObject(path) ?: continue
                map[path] =
                    CloudPresetManifestEntry(
                        sha = obj.optString("sha"),
                        ddc = obj.optString("ddc").takeIf { it.isNotEmpty() },
                        kernel = obj.optString("kernel").takeIf { it.isNotEmpty() },
                    )
            }
            return map
        }

        private fun readCachedManifest(expectedSha: String?): Map<String, CloudPresetManifestEntry>? =
            synchronized(cacheLock) {
                val file = File(context.cacheDir, CACHE_MANIFEST_FILE)
                if (!file.exists()) return null
                val metaFile = File(context.cacheDir, CACHE_MANIFEST_META_FILE)
                val cachedSha =
                    if (metaFile.exists()) {
                        runCatching { JSONObject(metaFile.readText()).optString("sha") }.getOrNull()
                    } else {
                        null
                    }
                if (expectedSha != null && cachedSha != expectedSha) return null
                return runCatching { parseManifestJson(file.readText()) }.getOrNull()
            }

        private fun writeCachedManifest(
            rawJson: String,
            sha: String,
        ) {
            synchronized(cacheLock) {
                writeTextAtomically(File(context.cacheDir, CACHE_MANIFEST_FILE), rawJson)
                val meta = JSONObject().put("sha", sha).toString()
                writeTextAtomically(File(context.cacheDir, CACHE_MANIFEST_META_FILE), meta)
            }
        }

        private fun readCachedCatalog(): Triple<String, CloudIndexCatalog, String?>? =
            synchronized(cacheLock) {
                val treeFile = File(context.cacheDir, CACHE_TREE_FILE)
                if (!treeFile.exists()) return null
                return try {
                    val metaFile = File(context.cacheDir, CACHE_META_FILE)
                    val meta = if (metaFile.exists()) JSONObject(metaFile.readText()) else JSONObject()
                    val etag = meta.optString("etag")
                    val fetchedAtMs = meta.optLong("fetchedAtMs", treeFile.lastModified())
                    val parsed = parseTreeJson(treeFile.readText())
                    val manifest =
                        parsed.manifestSha?.let { readCachedManifest(it) }.orEmpty()
                    val catalog =
                        CloudIndexCatalog(
                            presets = parsed.presets,
                            ddcs = parsed.ddcs,
                            kernels = parsed.kernels,
                            fetchedAtMs = fetchedAtMs,
                            fromCache = true,
                            presetManifest = manifest,
                        )
                    Triple(etag, catalog, parsed.manifestSha)
                } catch (e: Exception) {
                    FileLogger.w(TAG, "Corrupt cloud cache ignored: ${e.message}")
                    null
                }
            }

        private fun writeCache(
            treeJson: String,
            etag: String,
            fetchedAtMs: Long,
        ) {
            synchronized(cacheLock) {
                writeTextAtomically(File(context.cacheDir, CACHE_TREE_FILE), treeJson)
                writeCacheMetaLocked(etag, fetchedAtMs)
            }
        }

        private fun writeCacheMeta(
            etag: String,
            fetchedAtMs: Long,
        ) {
            synchronized(cacheLock) {
                writeCacheMetaLocked(etag, fetchedAtMs)
            }
        }

        private fun writeCacheMetaLocked(
            etag: String,
            fetchedAtMs: Long,
        ) {
            val meta =
                JSONObject()
                    .put("etag", etag)
                    .put("fetchedAtMs", fetchedAtMs)
                    .toString()
            writeTextAtomically(File(context.cacheDir, CACHE_META_FILE), meta)
        }
    }
