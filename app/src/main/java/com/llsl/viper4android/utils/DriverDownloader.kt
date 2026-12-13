package com.llsl.viper4android.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

enum class DriverVariant {
    AIDL,
    NON_AIDL,
}

@Immutable
data class DriverAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String?,
    val variant: DriverVariant?,
)

@Immutable
data class DriverReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val minAppVersion: String?,
    val prerelease: Boolean,
    val assets: List<DriverAsset>,
) {
    fun preferredAsset(aidlPreferred: Boolean): DriverAsset? {
        val target = if (aidlPreferred) DriverVariant.AIDL else DriverVariant.NON_AIDL
        return assets.firstOrNull { it.variant == target } ?: assets.firstOrNull()
    }
}

sealed interface DriverReleaseResult {
    data class Success(
        val release: DriverReleaseInfo,
    ) : DriverReleaseResult

    data class Error(
        val message: String,
    ) : DriverReleaseResult
}

@Serializable
internal data class GitHubDriverReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubDriverAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubDriverAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    val digest: String? = null,
)

internal data class ParsedGitHubDriverRelease(
    val info: DriverReleaseInfo,
    val draft: Boolean,
)

@Singleton
class DriverDownloader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val client: OkHttpClient,
    ) {
        companion object {
            private const val TAG = "DriverDownloader"
            const val REPO_OWNER = "likelikeslike"
            const val REPO_NAME = "ViPERFX_RE"
            const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
            private const val RELEASES_API_URL =
                "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=100"
            private const val DRIVER_CACHE_DIR = "driver"
            private const val BUFFER_SIZE = 8192
            private val JSON = Json { ignoreUnknownKeys = true }
            private val APP_REQUIREMENTS_PATTERN =
                Regex("""(?is)app\s*requirements?\s*:?\s*(?:\r?\n\s*)*v?(\d+(?:\.\d+)+)\+?""")

            internal fun parseDriverReleasesJson(json: String): List<ParsedGitHubDriverRelease> =
                JSON.decodeFromString<List<GitHubDriverReleaseDto>>(json).map(::toParsedRelease)

            private fun toParsedRelease(dto: GitHubDriverReleaseDto): ParsedGitHubDriverRelease {
                val assets =
                    dto.assets.mapNotNull { asset ->
                        if (!asset.name.endsWith(".zip", ignoreCase = true) || asset.browserDownloadUrl.isBlank()) {
                            return@mapNotNull null
                        }
                        val digest =
                            asset.digest
                                ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
                                ?.substringAfter(':')
                                ?.trim()
                                ?.takeIf { it.length == 64 }
                        DriverAsset(
                            name = asset.name,
                            downloadUrl = asset.browserDownloadUrl,
                            sizeBytes = asset.size.coerceAtLeast(0L),
                            sha256 = digest,
                            variant = classifyAssetVariant(asset.name),
                        )
                    }
                val bodyText = dto.body.orEmpty()
                return ParsedGitHubDriverRelease(
                    info =
                        DriverReleaseInfo(
                            tagName = dto.tagName,
                            name = dto.name.orEmpty().ifBlank { dto.tagName },
                            body = bodyText,
                            htmlUrl = dto.htmlUrl.ifBlank { RELEASES_PAGE_URL },
                            minAppVersion = parseMinAppVersion(bodyText),
                            prerelease = dto.prerelease,
                            assets = assets,
                        ),
                    draft = dto.draft,
                )
            }

            internal fun selectLatestDriverRelease(
                releases: List<ParsedGitHubDriverRelease>,
                includePrerelease: Boolean,
            ): DriverReleaseInfo? {
                val valid =
                    releases.filter {
                        !it.draft &&
                            it.info.tagName.isNotBlank() &&
                            it.info.assets.isNotEmpty()
                    }
                val candidates =
                    valid
                        .filter { includePrerelease || !it.info.prerelease }
                        .ifEmpty { valid }
                return candidates
                    .maxWithOrNull { a, b ->
                        ReleaseVersion.compare(a.info.tagName, b.info.tagName)
                    }?.info
            }

            internal fun classifyAssetVariant(name: String): DriverVariant =
                if (name.contains("aidl", ignoreCase = true)) {
                    DriverVariant.AIDL
                } else {
                    DriverVariant.NON_AIDL
                }

            internal fun parseMinAppVersion(body: String): String? =
                APP_REQUIREMENTS_PATTERN
                    .find(body)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }

            internal fun sanitizeAssetFileName(name: String): String =
                name
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .replace(Regex("""[^\w.\-+]"""), "_")
                    .ifBlank { "viperfx_module.zip" }

            internal fun verifyDownloadedZip(
                file: File,
                expectedSha256: String?,
                actualSha256: String,
            ): Boolean {
                if (!file.isFile || file.length() < 4L) return false
                val header = ByteArray(4)
                val read = file.inputStream().use { it.read(header) }
                if (read < 4) return false
                val isZipMagic =
                    header[0] == 0x50.toByte() &&
                        header[1] == 0x4B.toByte() &&
                        header[2] == 0x03.toByte() &&
                        header[3] == 0x04.toByte()
                if (!isZipMagic) return false
                if (expectedSha256 != null && !expectedSha256.equals(actualSha256, ignoreCase = true)) {
                    return false
                }
                return true
            }
        }

        suspend fun fetchLatestRelease(includePrerelease: Boolean): DriverReleaseResult =
            withContext(Dispatchers.IO) {
                try {
                    val request =
                        Request
                            .Builder()
                            .url(RELEASES_API_URL)
                            .header("Accept", "application/vnd.github+json")
                            .build()
                    val json =
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                throw IllegalStateException("HTTP ${response.code}")
                            }
                            response.body.string()
                        }
                    val parsed = parseDriverReleasesJson(json)
                    val release =
                        selectLatestDriverRelease(parsed, includePrerelease)
                            ?: return@withContext DriverReleaseResult.Error("No matching driver releases found")
                    DriverReleaseResult.Success(release)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    FileLogger.e(TAG, "Driver release check failed", e)
                    DriverReleaseResult.Error(e.message ?: "unknown error")
                }
            }

        suspend fun download(
            asset: DriverAsset,
            onProgress: (Int?) -> Unit,
        ): File? =
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, DRIVER_CACHE_DIR).apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val outFile = File(dir, sanitizeAssetFileName(asset.name))
                try {
                    val request = Request.Builder().url(asset.downloadUrl).build()
                    val digest = MessageDigest.getInstance("SHA-256")
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("HTTP ${response.code}")
                        }
                        val body = response.body
                        val total = body.contentLength()
                        if (total <= 0L) {
                            onProgress(null)
                        }
                        var lastPercent = -1
                        body.byteStream().use { input ->
                            outFile.outputStream().use { output ->
                                val buffer = ByteArray(BUFFER_SIZE)
                                var downloaded = 0L
                                var read: Int
                                while (input.read(buffer).also { read = it } != -1) {
                                    output.write(buffer, 0, read)
                                    digest.update(buffer, 0, read)
                                    downloaded += read
                                    if (total > 0L) {
                                        val percent = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                        if (percent != lastPercent) {
                                            lastPercent = percent
                                            onProgress(percent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val actualSha256 = digest.digest().joinToString(separator = "") { "%02x".format(it) }
                    if (!verifyDownloadedZip(outFile, asset.sha256, actualSha256)) {
                        FileLogger.e(TAG, "Driver archive verification failed for ${asset.name}")
                        outFile.delete()
                        return@withContext null
                    }
                    outFile
                } catch (e: CancellationException) {
                    outFile.delete()
                    throw e
                } catch (e: Exception) {
                    FileLogger.e(TAG, "Driver archive download failed", e)
                    outFile.delete()
                    null
                }
            }

        suspend fun copyCachedToUri(
            fileName: String,
            targetUri: Uri,
        ): Boolean =
            withContext(Dispatchers.IO) {
                val source = resolveCachedFile(fileName) ?: return@withContext false
                try {
                    context.contentResolver.openOutputStream(targetUri)?.use { output ->
                        source.inputStream().use { input ->
                            input.copyTo(output, BUFFER_SIZE)
                        }
                    } ?: return@withContext false
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    FileLogger.e(TAG, "Failed saving driver archive to URI", e)
                    false
                }
            }

        fun openWithManager(
            fileName: String,
            chooserTitle: String,
        ): Boolean {
            val file = resolveCachedFile(fileName) ?: return false
            return runCatching {
                val uri =
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                val viewIntent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/zip")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                val chooser =
                    Intent.createChooser(viewIntent, chooserTitle).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(chooser)
            }.onFailure { error ->
                FileLogger.e(TAG, "Failed launching external opener for driver zip", error)
            }.isSuccess
        }

        private fun resolveCachedFile(fileName: String): File? {
            val safeName = sanitizeAssetFileName(fileName)
            val file = File(File(context.cacheDir, DRIVER_CACHE_DIR), safeName)
            return file.takeIf { it.isFile && it.length() > 4L }
        }
    }
