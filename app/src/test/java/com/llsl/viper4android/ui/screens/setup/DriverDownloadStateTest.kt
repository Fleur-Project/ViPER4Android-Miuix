package com.llsl.viper4android.ui.screens.setup

import com.llsl.viper4android.utils.DriverAsset
import com.llsl.viper4android.utils.DriverReleaseInfo
import com.llsl.viper4android.utils.DriverVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriverDownloadStateTest {
    private val sampleRelease =
        DriverReleaseInfo(
            tagName = "v2.1.3",
            name = "2.1.3",
            body = "App Requirements: 2.2.0+",
            htmlUrl = "https://github.com/likelikeslike/ViPERFX_RE/releases/tag/v2.1.3",
            minAppVersion = "2.2.0",
            prerelease = false,
            assets =
                listOf(
                    DriverAsset(
                        name = "ViPER4Android-RE-AIDL-v2.1.3.zip",
                        downloadUrl = "https://example.com/aidl.zip",
                        sizeBytes = 940000L,
                        sha256 = null,
                        variant = DriverVariant.AIDL,
                    ),
                    DriverAsset(
                        name = "ViPER4Android-RE-v2.1.3.zip",
                        downloadUrl = "https://example.com/legacy.zip",
                        sizeBytes = 620000L,
                        sha256 = null,
                        variant = DriverVariant.NON_AIDL,
                    ),
                ),
        )

    @Test
    fun selectedAssetFallsBackToRecommendedThenFirst() {
        val withRecommended =
            DriverDownloadState(
                release = sampleRelease,
                recommendedAssetUrl = "https://example.com/legacy.zip",
            )
        assertEquals("ViPER4Android-RE-v2.1.3.zip", withRecommended.selectedAsset?.name)

        val withExplicit =
            withRecommended.copy(selectedAssetUrl = "https://example.com/aidl.zip")
        assertEquals("ViPER4Android-RE-AIDL-v2.1.3.zip", withExplicit.selectedAsset?.name)
    }

    @Test
    fun isUpdateForChecksInstalledStateAndVersionSafely() {
        val state = DriverDownloadState(release = sampleRelease)
        assertFalse(state.isUpdateFor(installed = false, installedVersionName = "v2.1.2"))
        assertTrue(state.isUpdateFor(installed = true, installedVersionName = "2.1.2"))
        assertFalse(state.isUpdateFor(installed = true, installedVersionName = "2.1.3"))
        assertFalse(state.isUpdateFor(installed = true, installedVersionName = "-"))
    }

    @Test
    fun requiresNewerAppFlagsIncompatibleCurrentAppVersion() {
        val state = DriverDownloadState(release = sampleRelease)
        assertTrue(state.requiresNewerApp("2.1.5"))
        assertFalse(state.requiresNewerApp("2.2.0"))
        assertFalse(state.requiresNewerApp("2.3.0"))
    }
}
