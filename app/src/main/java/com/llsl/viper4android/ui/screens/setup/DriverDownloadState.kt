package com.llsl.viper4android.ui.screens.setup

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.utils.DriverAsset
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.HalProbeSource
import com.llsl.viper4android.utils.ReleaseVersion

@Immutable
data class DriverDownloadState(
    val dialogOpen: Boolean = false,
    val fetching: Boolean = false,
    val release: DriverReleaseInfo? = null,
    val selectedAssetUrl: String? = null,
    val recommendedAssetUrl: String? = null,
    val aidlRecommended: Boolean = false,
    val halProbeSource: HalProbeSource = HalProbeSource.ApiBaseline,
    val downloading: Boolean = false,
    val downloadProgress: Int? = null,
    val downloadedAsset: DriverAsset? = null,
    val downloadedFileName: String? = null,
    val error: String? = null,
) {
    val selectedAsset: DriverAsset?
        get() =
            release?.assets?.firstOrNull { it.downloadUrl == selectedAssetUrl }
                ?: release?.assets?.firstOrNull { it.downloadUrl == recommendedAssetUrl }
                ?: release?.assets?.firstOrNull()

    fun isUpdateFor(
        installed: Boolean,
        installedVersionName: String,
    ): Boolean {
        val tag = release?.tagName ?: return false
        return installed && ReleaseVersion.isNewer(installedVersionName, tag)
    }

    fun requiresNewerApp(currentAppVersion: String): Boolean {
        val minApp = release?.minAppVersion ?: return false
        return ReleaseVersion.isNewer(currentAppVersion, minApp)
    }
}
