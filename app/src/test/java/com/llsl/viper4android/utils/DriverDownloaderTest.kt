package com.llsl.viper4android.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest

class DriverDownloaderTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parseAndSelectLatestDriverReleasePicksNewerVersionOverOlder() {
        val sampleJson =
            """
            [
              {
                "tag_name": "v2.1.2",
                "name": "2.1.2",
                "html_url": "https://github.com/likelikeslike/ViPERFX_RE/releases/tag/v2.1.2",
                "draft": false,
                "prerelease": false,
                "body": "### App Requirements:\r\n\r\n2.1.1+",
                "assets": [
                  {
                    "name": "ViPER4Android-RE-AIDL-v2.1.2.zip",
                    "browser_download_url": "https://example.com/aidl-2.1.2.zip",
                    "size": 938331,
                    "digest": "sha256:2f3393663894b58b8f9e6d8895922eb9c2607745541588546ce0354317020a35"
                  },
                  {
                    "name": "ViPER4Android-RE-v2.1.2.zip",
                    "browser_download_url": "https://example.com/legacy-2.1.2.zip",
                    "size": 618428,
                    "digest": "sha256:16155702c772c4ba68b2dd0bd8c0b3cc5c0d2811b8e9bf4fca99ebd1343342f3"
                  }
                ]
              },
              {
                "tag_name": "v2.1.3",
                "name": "2.1.3",
                "html_url": "https://github.com/likelikeslike/ViPERFX_RE/releases/tag/v2.1.3",
                "draft": false,
                "prerelease": false,
                "body": "## 2.1.3\n\nApp Requirements: 2.1.2+",
                "assets": [
                  {
                    "name": "ViPER4Android-RE-AIDL-v2.1.3.zip",
                    "browser_download_url": "https://example.com/aidl-2.1.3.zip",
                    "size": 940000
                  },
                  {
                    "name": "ViPER4Android-RE-v2.1.3.zip",
                    "browser_download_url": "https://example.com/legacy-2.1.3.zip",
                    "size": 620000
                  }
                ]
              },
              {
                "tag_name": "v2.1.4-rc1",
                "name": "2.1.4 RC1",
                "draft": false,
                "prerelease": true,
                "assets": [
                  {
                    "name": "ViPER4Android-RE-AIDL-v2.1.4-rc1.zip",
                    "browser_download_url": "https://example.com/aidl-2.1.4-rc1.zip",
                    "size": 940001
                  }
                ]
              }
            ]
            """.trimIndent()

        val parsed = DriverDownloader.parseDriverReleasesJson(sampleJson)
        val stable = DriverDownloader.selectLatestDriverRelease(parsed, includePrerelease = false)!!
        assertEquals("v2.1.3", stable.tagName)
        assertEquals("2.1.2", stable.minAppVersion)
        assertEquals(DriverVariant.AIDL, stable.preferredAsset(aidlPreferred = true)?.variant)
        assertEquals("https://example.com/aidl-2.1.3.zip", stable.preferredAsset(aidlPreferred = true)?.downloadUrl)
        assertEquals(DriverVariant.NON_AIDL, stable.preferredAsset(aidlPreferred = false)?.variant)
        assertEquals("https://example.com/legacy-2.1.3.zip", stable.preferredAsset(aidlPreferred = false)?.downloadUrl)

        val withRc = DriverDownloader.selectLatestDriverRelease(parsed, includePrerelease = true)!!
        assertEquals("v2.1.4-rc1", withRc.tagName)
    }

    @Test
    fun parseReleaseRespectsSha256DigestAndIgnoresNonZipAssets() {
        val sampleJson =
            """
            [
              {
                "tag_name": "v2.1.2",
                "name": "2.1.2",
                "body": "### App Requirements:\r\n\r\n2.1.1+",
                "assets": [
                  {
                    "name": "notes.txt",
                    "browser_download_url": "https://example.com/notes.txt",
                    "size": 120
                  },
                  {
                    "name": "ViPER4Android-RE-AIDL-v2.1.2.zip",
                    "browser_download_url": "https://example.com/aidl.zip",
                    "size": 938331,
                    "digest": "sha256:2f3393663894b58b8f9e6d8895922eb9c2607745541588546ce0354317020a35"
                  }
                ]
              }
            ]
            """.trimIndent()

        val release =
            DriverDownloader.selectLatestDriverRelease(
                DriverDownloader.parseDriverReleasesJson(sampleJson),
                includePrerelease = false,
            )!!
        assertEquals(1, release.assets.size)
        assertEquals("2f3393663894b58b8f9e6d8895922eb9c2607745541588546ce0354317020a35", release.assets[0].sha256)
        assertEquals("2.1.1", release.minAppVersion)
        assertNull(DriverDownloader.parseMinAppVersion("No requirements mentioned"))
    }

    @Test
    fun verifyDownloadedZipChecksMagicHeaderAndSha256() {
        val validZip = tempFolder.newFile("valid.zip")
        val payload = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)
        validZip.writeBytes(payload)
        val expectedSha =
            MessageDigest
                .getInstance("SHA-256")
                .digest(payload)
                .joinToString("") { "%02x".format(it) }

        assertTrue(DriverDownloader.verifyDownloadedZip(validZip, expectedSha, expectedSha))
        assertFalse(DriverDownloader.verifyDownloadedZip(validZip, "0".repeat(64), expectedSha))

        val invalidFile = tempFolder.newFile("html.zip")
        invalidFile.writeText("<html>not a zip</html>")
        assertFalse(DriverDownloader.verifyDownloadedZip(invalidFile, null, expectedSha))
    }

    @Test
    fun releaseVersionAvoidsComparingUnparseableDriverStrings() {
        assertTrue(ReleaseVersion.isNewer("v2.1.2", "v2.1.3"))
        assertFalse(ReleaseVersion.isNewer("v2.1.3", "v2.1.3"))
        assertFalse(ReleaseVersion.isNewer("-", "v2.1.3"))
        assertFalse(ReleaseVersion.isNewer("unknown", "v2.1.3"))
    }
}
