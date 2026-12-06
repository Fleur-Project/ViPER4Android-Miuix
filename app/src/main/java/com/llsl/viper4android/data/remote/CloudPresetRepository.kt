package com.llsl.viper4android.data.remote

import android.content.Context
import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.effect.serializeEffectPrefs
import com.llsl.viper4android.utils.FileLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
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

@Immutable
data class CloudRepoItem(
    val path: String,
    val fileName: String,
    val displayName: String,
    val kind: CloudResourceKind,
    val sizeBytes: Long,
    val sha: String,
)

@Immutable
data class CloudIndexCatalog(
    val presets: List<CloudRepoItem>,
    val ddcs: List<CloudRepoItem>,
    val kernels: List<CloudRepoItem>,
    val fetchedAtMs: Long,
    val fromCache: Boolean,
)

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
    val alreadySavedCount: Int,
    val unavailableNames: List<String>,
    val failedPresetCount: Int,
) {
    val missingDownloadBytes: Long
        get() = companionsToDownload.sumOf { it.sizeBytes }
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
            private const val CACHE_TREE_FILE = "cloud_presets_tree.json"
            private const val CACHE_META_FILE = "cloud_presets_meta.json"
            private const val CACHE_TTL_MS = 12 * 60 * 60 * 1000L
        }

        private val cacheLock = Any()
        private val fileLocks = ConcurrentHashMap<String, Mutex>()
        private val previewJsonCache = LinkedHashMap<String, String>(32, 0.75f, true)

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
                CloudPresetPreview(
                    presetSizeBytes = item.sizeBytes,
                    companions = resolvePresetCompanions(item, catalog),
                )
            }

        suspend fun inspectBatch(
            items: List<CloudRepoItem>,
            catalog: CloudIndexCatalog,
        ): CloudBatchCompanionSummary =
            withContext(Dispatchers.IO) {
                val presetItems = items.filter { it.kind == CloudResourceKind.PRESET }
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

                val gate = Semaphore(4)
                var failedPresetCount = 0
                val discovered = LinkedHashMap<Pair<CloudResourceKind, String>, CloudCompanionAsset>()

                val results =
                    coroutineScope {
                        presetItems
                            .map { preset ->
                                async {
                                    gate.withPermit {
                                        try {
                                            resolvePresetCompanions(preset, catalog)
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            FileLogger.w(TAG, "Batch inspect failed for ${preset.path}: ${e.message}")
                                            null
                                        }
                                    }
                                }
                            }.awaitAll()
                    }

                results.forEach { companions ->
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

                val toDownload = mutableListOf<CloudCompanionAsset>()
                var alreadySavedCount = 0
                val unavailableNames = mutableListOf<String>()
                discovered.values.forEach { asset ->
                    when {
                        !asset.availableInRepo -> unavailableNames.add(asset.name)
                        asset.alreadyInstalled -> alreadySavedCount++
                        else -> toDownload.add(asset)
                    }
                }

                CloudBatchCompanionSummary(
                    companionsToDownload = toDownload,
                    alreadySavedCount = alreadySavedCount,
                    unavailableNames = unavailableNames,
                    failedPresetCount = failedPresetCount,
                )
            }

        private suspend fun resolvePresetCompanions(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): List<CloudCompanionAsset> {
            val rawJson = fetchPresetJsonCached(item)
            val parsed = deserializeEffectPrefs(JSONObject(rawJson), EffectState())
            return buildList {
                val rawDdc = stripVdcExtension(parsed.ddc.device.trim())
                if (parsed.ddc.enable && rawDdc.isNotEmpty()) {
                    val match = findMatchingDdc(catalog, rawDdc)
                    val displayName = match?.fileName ?: "$rawDdc.vdc"
                    val installedName = sanitizeFileName(displayName)
                    val exists = File(getFilesDir("DDC"), installedName).exists()
                    add(
                        CloudCompanionAsset(
                            kind = CloudResourceKind.DDC,
                            name = displayName,
                            sizeBytes = match?.sizeBytes ?: 0L,
                            availableInRepo = match != null,
                            alreadyInstalled = exists,
                        ),
                    )
                }
                val rawKernel = parsed.convolver.kernelFile.trim()
                if (parsed.convolver.enable && rawKernel.isNotEmpty()) {
                    val match = findMatchingKernel(catalog, rawKernel)
                    val fileName = sanitizeFileName(match?.fileName ?: rawKernel)
                    val exists = File(getFilesDir("Kernel"), fileName).exists()
                    add(
                        CloudCompanionAsset(
                            kind = CloudResourceKind.KERNEL,
                            name = match?.fileName ?: fileName,
                            sizeBytes = match?.sizeBytes ?: 0L,
                            availableInRepo = match != null,
                            alreadyInstalled = exists,
                        ),
                    )
                }
            }
        }

        suspend fun fetchCatalog(forceRefresh: Boolean = false): CloudCatalogFetchResult =
            withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val cached = readCachedCatalog()
                if (!forceRefresh && cached != null && (now - cached.second.fetchedAtMs) < CACHE_TTL_MS) {
                    return@withContext CloudCatalogFetchResult.Success(cached.second.copy(fromCache = true))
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
                            return@withContext CloudCatalogFetchResult.Success(
                                cached.second.copy(fetchedAtMs = now, fromCache = false),
                            )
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
                        val catalog = parseTreeJson(body, fetchedAtMs = now, fromCache = false)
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
                when (item.kind) {
                    CloudResourceKind.PRESET -> downloadPresetWithDependencies(item, catalog)
                    CloudResourceKind.DDC -> {
                        downloadFileToDir(item.path, getFilesDir("DDC"), sanitizeFileName(item.fileName))
                        CloudSingleDownloadResult(
                            itemName = item.displayName,
                            companionCount = 0,
                            totalDownloadedBytes = item.sizeBytes,
                        )
                    }

                    CloudResourceKind.KERNEL -> {
                        downloadFileToDir(item.path, getFilesDir("Kernel"), sanitizeFileName(item.fileName))
                        CloudSingleDownloadResult(
                            itemName = item.displayName,
                            companionCount = 0,
                            totalDownloadedBytes = item.sizeBytes,
                        )
                    }
                }
            }

        suspend fun downloadBatch(
            items: List<CloudRepoItem>,
            catalog: CloudIndexCatalog,
            onActiveItemChanged: (activePath: String?) -> Unit = {},
            onItemSucceeded: (CloudRepoItem) -> Unit = {},
            onProgress: (completed: Int, total: Int, currentName: String) -> Unit,
        ): CloudBatchDownloadSummary =
            withContext(Dispatchers.IO) {
                var succeeded = 0
                var companions = 0
                var totalBytes = 0L
                val failedPaths = LinkedHashSet<String>()
                val total = items.size
                try {
                    items.forEachIndexed { index, item ->
                        coroutineContext.ensureActive()
                        onActiveItemChanged(item.path)
                        onProgress(index, total, item.displayName)
                        try {
                            val result = downloadItem(item, catalog)
                            succeeded++
                            companions += result.companionCount
                            totalBytes += result.totalDownloadedBytes
                            onItemSucceeded(item)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            FileLogger.e(TAG, "Batch item failed: ${item.path}", e)
                            failedPaths.add(item.path)
                        }
                        onProgress(index + 1, total, item.displayName)
                    }
                } finally {
                    onActiveItemChanged(null)
                }
                CloudBatchDownloadSummary(
                    requestedCount = total,
                    succeededCount = succeeded,
                    companionCount = companions,
                    totalDownloadedBytes = totalBytes,
                    failedCount = failedPaths.size,
                    failedPaths = failedPaths,
                )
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

        private suspend fun downloadPresetWithDependencies(
            item: CloudRepoItem,
            catalog: CloudIndexCatalog,
        ): CloudSingleDownloadResult {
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
                    val destFile = File(getFilesDir("DDC"), safeDdcFile)
                    if (!destFile.exists()) {
                        downloadFileToDir(matchedDdc.path, getFilesDir("DDC"), safeDdcFile)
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
                    val destFile = File(getFilesDir("Kernel"), resolvedKernelName)
                    if (!destFile.exists()) {
                        downloadFileToDir(matchedKernel.path, getFilesDir("Kernel"), resolvedKernelName)
                        downloadedCompanions.add(matchedKernel.fileName)
                        totalBytes += matchedKernel.sizeBytes
                    }
                }
            }

            coroutineContext.ensureActive()

            val normalizedState =
                parsed.copy(
                    ddc = parsed.ddc.copy(device = resolvedDdcName),
                    convolver = parsed.convolver.copy(kernelFile = resolvedKernelName),
                )
            val presetName = item.displayName
            val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            val now = System.currentTimeMillis()
            val existing = viperRepository.getPresetByName(presetName)

            val fileJson =
                serializeEffectPrefs(
                    normalizedState,
                    name = presetName,
                    createdAt = existing?.createdAt ?: createdAt,
                ).toString()
            val presetFile = File(getFilesDir("Preset"), "${sanitizeFileName(presetName)}.json")
            writeTextAtomically(presetFile, fileJson)

            val roomJson = serializeEffectPrefs(normalizedState).toString()
            val savedPresetId =
                if (existing != null) {
                    viperRepository.updatePreset(existing.copy(settingsJson = roomJson, updatedAt = now))
                    existing.id
                } else {
                    viperRepository.savePreset(
                        Preset(
                            name = presetName,
                            settingsJson = roomJson,
                            createdAt = createdAt,
                            updatedAt = now,
                        ),
                    )
                }

            return CloudSingleDownloadResult(
                itemName = presetName,
                companionCount = downloadedCompanions.size,
                companionNames = downloadedCompanions,
                totalDownloadedBytes = totalBytes,
                savedPresetId = savedPresetId,
            )
        }

        private suspend fun fetchPresetJsonCached(item: CloudRepoItem): String {
            val cacheKey = item.sha.ifBlank { item.path }
            synchronized(previewJsonCache) {
                previewJsonCache[cacheKey]?.let { return it }
            }
            val text = fetchRawText(item.path)
            synchronized(previewJsonCache) {
                if (previewJsonCache.size >= 32) {
                    val oldestKey = previewJsonCache.keys.firstOrNull()
                    if (oldestKey != null) previewJsonCache.remove(oldestKey)
                }
                previewJsonCache[cacheKey] = text
            }
            return text
        }

        private fun findMatchingDdc(
            catalog: CloudIndexCatalog,
            rawName: String,
        ): CloudRepoItem? {
            val bare = stripVdcExtension(rawName)
            return catalog.ddcs.firstOrNull { it.displayName.equals(bare, ignoreCase = true) }
        }

        private fun findMatchingKernel(
            catalog: CloudIndexCatalog,
            rawFileName: String,
        ): CloudRepoItem? {
            val clean = rawFileName.substringAfterLast('/').substringAfterLast('\\')
            return catalog.kernels.firstOrNull { it.fileName.equals(clean, ignoreCase = true) }
        }

        private fun stripVdcExtension(name: String): String =
            if (name.endsWith(".vdc", ignoreCase = true)) name.dropLast(4) else name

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

        private suspend fun fetchRawText(repoPath: String): String {
            val request = Request.Builder().url(buildRawUrl(repoPath)).build()
            client.newCall(request).awaitResponse().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $repoPath")
                return response.body.string()
            }
        }

        private suspend fun downloadFileToDir(
            repoPath: String,
            destDir: File,
            destFileName: String,
        ) {
            val destFile = File(destDir, destFileName)
            withFileLock(destFile) {
                val tmpFile = File.createTempFile("${destFile.name}.", ".downloading", destDir)
                val request = Request.Builder().url(buildRawUrl(repoPath)).build()
                try {
                    client.newCall(request).awaitResponse().use { response ->
                        if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $repoPath")
                        response.body.byteStream().use { input ->
                            FileOutputStream(tmpFile).use { output ->
                                val buffer = ByteArray(8 * 1024)
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    output.write(buffer, 0, read)
                                }
                                output.fd.sync()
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
        ) {
            val parent = destFile.parentFile ?: throw IOException("Missing parent for ${destFile.name}")
            val tmpFile = File.createTempFile("${destFile.name}.", ".writing", parent)
            try {
                FileOutputStream(tmpFile).use { fos ->
                    fos.write(text.toByteArray(Charsets.UTF_8))
                    fos.fd.sync()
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

        private fun parseTreeJson(
            rawJson: String,
            fetchedAtMs: Long,
            fromCache: Boolean,
        ): CloudIndexCatalog {
            val root = JSONObject(rawJson)
            val tree = root.optJSONArray("tree") ?: return CloudIndexCatalog(emptyList(), emptyList(), emptyList(), fetchedAtMs, fromCache)
            val presets = ArrayList<CloudRepoItem>(1050)
            val ddcs = ArrayList<CloudRepoItem>(650)
            val kernels = ArrayList<CloudRepoItem>(2400)

            for (i in 0 until tree.length()) {
                val entry = tree.optJSONObject(i) ?: continue
                if (entry.optString("type") != "blob") continue
                val path = entry.optString("path")
                if (path.isBlank()) continue
                val slashIdx = path.indexOf('/')
                if (slashIdx <= 0) continue
                val folder = path.substring(0, slashIdx)
                val fileName = path.substring(slashIdx + 1)
                if (fileName.contains('/')) continue
                val size = entry.optLong("size", 0L)
                val sha = entry.optString("sha")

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

            return CloudIndexCatalog(
                presets = presets,
                ddcs = ddcs,
                kernels = kernels,
                fetchedAtMs = fetchedAtMs,
                fromCache = fromCache,
            )
        }

        private fun readCachedCatalog(): Pair<String, CloudIndexCatalog>? =
            synchronized(cacheLock) {
                val treeFile = File(context.cacheDir, CACHE_TREE_FILE)
                if (!treeFile.exists()) return null
                return try {
                    val metaFile = File(context.cacheDir, CACHE_META_FILE)
                    val meta = if (metaFile.exists()) JSONObject(metaFile.readText()) else JSONObject()
                    val etag = meta.optString("etag")
                    val fetchedAtMs = meta.optLong("fetchedAtMs", treeFile.lastModified())
                    val catalog = parseTreeJson(treeFile.readText(), fetchedAtMs = fetchedAtMs, fromCache = true)
                    etag to catalog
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
