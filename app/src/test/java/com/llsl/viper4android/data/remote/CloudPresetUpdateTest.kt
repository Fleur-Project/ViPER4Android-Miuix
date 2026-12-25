package com.llsl.viper4android.data.remote

import com.llsl.viper4android.data.model.CloudPresetSource
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.serializeEffectPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudPresetUpdateTest {
    private val baseState = EffectState()
    private val baseJson = serializeEffectPrefs(baseState).toString()
    private val editedJson =
        serializeEffectPrefs(baseState.copy(eq = baseState.eq.copy(enable = true))).toString()

    private fun repoItem(
        path: String = "Preset/Sony.json",
        displayName: String = "Sony",
        sha: String = "rev2222222",
    ) = CloudRepoItem(
        path = path,
        fileName = "Sony.json",
        displayName = displayName,
        kind = CloudResourceKind.PRESET,
        sizeBytes = 128L,
        sha = sha,
    )

    @Test
    fun classifiesAllSyncStatesAccurately() {
        assertEquals(
            CloudPresetSyncStatus.NotInstalled,
            classifyCloudPresetUpdate("rev2", localPreset = null, source = null),
        )

        val local = Preset(id = 1L, name = "Sony", settingsJson = baseJson, isFavorite = true)
        val sameSource = CloudPresetSource(1L, "Preset/Sony.json", "rev1", baseJson)
        assertEquals(
            CloudPresetSyncStatus.UpToDate,
            classifyCloudPresetUpdate("rev1", local, sameSource),
        )
        assertEquals(
            CloudPresetSyncStatus.UpdateAvailable,
            classifyCloudPresetUpdate("rev2", local, sameSource),
        )
        assertEquals(
            CloudPresetSyncStatus.UpdateAvailable,
            classifyCloudPresetUpdate("rev2", local, source = null),
        )

        val editedLocal = local.copy(settingsJson = editedJson)
        assertEquals(
            CloudPresetSyncStatus.LocalModified,
            classifyCloudPresetUpdate("rev1", editedLocal, sameSource),
        )
        assertEquals(
            CloudPresetSyncStatus.Conflict,
            classifyCloudPresetUpdate("rev2", editedLocal, sameSource),
        )
    }

    @Test
    fun findBestLocalMatchSurvivesRenameAndPrefersOriginalFavorite() {
        val original = Preset(id = 1L, name = "My Renamed Sony", settingsJson = editedJson, createdAt = 10L, isFavorite = true)
        val duplicate = Preset(id = 2L, name = "Sony", settingsJson = baseJson, createdAt = 20L, isFavorite = false)
        val source1 = CloudPresetSource(1L, "Preset/Sony.json", "rev1", baseJson)

        val (matched, matchedSource) =
            findBestLocalMatch(
                item = repoItem(sha = "rev2"),
                presets = listOf(original, duplicate),
                sources = listOf(source1),
            )
        assertEquals(1L, matched?.id)
        assertEquals(1L, matchedSource?.presetId)

        val source2 = CloudPresetSource(2L, "Preset/Sony.json", "rev2", baseJson)
        val (upToDateMatch, upToDateSource) =
            findBestLocalMatch(
                item = repoItem(sha = "rev2"),
                presets = listOf(original, duplicate),
                sources = listOf(source1, source2),
            )
        assertEquals(2L, upToDateMatch?.id)
        assertEquals("rev2", upToDateSource?.sourceRevision)
    }

    @Test
    fun uniqueSeparatePresetNameAvoidsCaseInsensitiveCollisions() {
        assertEquals("Sony (Updated)", uniqueSeparatePresetName("Sony", listOf("Sony")))
        assertEquals(
            "Sony (Updated 2)",
            uniqueSeparatePresetName("Sony", listOf("sony", "sony (updated)")),
        )
        assertEquals(
            "Sony (Updated 3)",
            uniqueSeparatePresetName("Sony", listOf("Sony", "Sony (Updated)", "SONY (UPDATED 2)")),
        )
    }

    @Test
    fun hasPresetTuningChangedIgnoresMetadataOnlyDifferences() {
        val withMeta = serializeEffectPrefs(baseState, name = "Different", createdAt = 999L).toString()
        assertFalse(hasPresetTuningChanged(baseJson, withMeta))
        assertTrue(hasPresetTuningChanged(baseJson, editedJson))
        assertTrue(hasPresetTuningChanged(baseJson, "invalid-json"))
    }

    @Test
    fun shortRevisionTruncatesAndHandlesBlank() {
        assertEquals("unknown", shortRevision("  "))
        assertEquals("abcdef1", shortRevision("abcdef1234567890"))
    }
}
