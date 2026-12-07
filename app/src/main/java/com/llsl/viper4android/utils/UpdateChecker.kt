package com.llsl.viper4android.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val apkUrl: String?,
    val apkName: String?,
)

sealed interface UpdateResult {
    data class Available(
        val release: ReleaseInfo,
    ) : UpdateResult

    data class UpToDate(
        val release: ReleaseInfo,
    ) : UpdateResult

    data class Error(
        val message: String,
    ) : UpdateResult
}

@Singleton
class UpdateChecker
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val client: OkHttpClient,
    ) {
        companion object {
            private const val TAG = "UpdateChecker"
            private const val OWNER = "Fleur-Project"
            private const val REPO = "ViPER4Android-Miuix"
            private const val RELEASES_URL =
                "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=100"
            private val RC_PATTERN = Regex("(?i)rc[.\\-_]?(\\d+)")
        }

        private data class GitHubRelease(
            val info: ReleaseInfo,
            val draft: Boolean,
            val prerelease: Boolean,
        )

        private data class ParsedVersion(
            val numbers: List<Int>,
            val rc: Int?,
        )

        suspend fun check(
            currentVersion: String,
            includePrerelease: Boolean,
        ): UpdateResult =
            withContext(Dispatchers.IO) {
                try {
                    val release =
                        fetchReleases()
                            .filter { !it.draft && it.info.tagName.isNotBlank() }
                            .filter { includePrerelease || !it.prerelease }
                            .maxWithOrNull { a, b ->
                                compareVersions(
                                    parseVersion(a.info.tagName),
                                    parseVersion(b.info.tagName),
                                )
                            }?.info
                            ?: return@withContext UpdateResult.Error("No matching releases found")
                    if (isNewer(currentVersion, release.tagName)) {
                        UpdateResult.Available(release)
                    } else {
                        UpdateResult.UpToDate(release)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    FileLogger.e(TAG, "Update check failed", e)
                    UpdateResult.Error(e.message ?: "unknown error")
                }
            }

        private fun fetchReleases(): List<GitHubRelease> {
            val request =
                Request
                    .Builder()
                    .url(RELEASES_URL)
                    .header("Accept", "application/vnd.github+json")
                    .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}")
                }
                val array = JSONArray(response.body.string())
                return buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        add(
                            GitHubRelease(
                                info = parseRelease(obj),
                                draft = obj.optBoolean("draft", false),
                                prerelease = obj.optBoolean("prerelease", false),
                            ),
                        )
                    }
                }
            }
        }

        private fun parseRelease(obj: JSONObject): ReleaseInfo {
            val assets = obj.optJSONArray("assets")
            var apkUrl: String? = null
            var apkName: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        apkName = name
                        break
                    }
                }
            }
            return ReleaseInfo(
                tagName = obj.optString("tag_name"),
                name = obj.optString("name").ifBlank { obj.optString("tag_name") },
                body = obj.optString("body"),
                htmlUrl = obj.optString("html_url"),
                apkUrl = apkUrl,
                apkName = apkName,
            )
        }

        internal fun isNewer(
            current: String,
            latest: String,
        ): Boolean = compareVersions(parseVersion(current), parseVersion(latest)) < 0

        private fun compareVersions(
            a: ParsedVersion,
            b: ParsedVersion,
        ): Int {
            val size = maxOf(a.numbers.size, b.numbers.size)
            for (i in 0 until size) {
                val diff = a.numbers.getOrElse(i) { 0 } - b.numbers.getOrElse(i) { 0 }
                if (diff != 0) return diff
            }
            // A stable release outranks RCs of the same version.
            return when {
                a.rc == null && b.rc == null -> 0
                a.rc == null -> 1
                b.rc == null -> -1
                else -> a.rc.compareTo(b.rc)
            }
        }

        private fun parseVersion(v: String): ParsedVersion {
            val cleaned = v.trim().removePrefix("v").removePrefix("V")
            val numbers =
                cleaned
                    .substringBefore('-')
                    .split(".")
                    .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
            val suffix = cleaned.substringAfter('-', missingDelimiterValue = "")
            val rc =
                if (suffix.isEmpty()) {
                    null
                } else {
                    RC_PATTERN
                        .find(suffix)
                        ?.groupValues
                        ?.getOrNull(1)
                        ?.toIntOrNull()
                        ?: 0
                }
            return ParsedVersion(numbers, rc)
        }

        suspend fun download(
            release: ReleaseInfo,
            onProgress: (Int) -> Unit,
        ): File? =
            withContext(Dispatchers.IO) {
                val url = release.apkUrl ?: return@withContext null
                val dir = File(context.cacheDir, "update").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val outFile = File(dir, release.apkName ?: "update.apk")
                try {
                    val request = Request.Builder().url(url).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("HTTP ${response.code}")
                        }
                        val body = response.body
                        val total = body.contentLength()
                        body.byteStream().use { input ->
                            outFile.outputStream().use { output ->
                                val buffer = ByteArray(8192)
                                var downloaded = 0L
                                var read: Int
                                while (input.read(buffer).also { read = it } != -1) {
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    if (total > 0) {
                                        onProgress(((downloaded * 100) / total).toInt())
                                    }
                                }
                            }
                        }
                    }
                    outFile
                } catch (e: CancellationException) {
                    outFile.delete()
                    throw e
                } catch (e: Exception) {
                    FileLogger.e(TAG, "APK download failed", e)
                    outFile.delete()
                    null
                }
            }

        fun install(apk: File) {
            val uri: Uri =
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apk,
                )
            val intent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }
    }
