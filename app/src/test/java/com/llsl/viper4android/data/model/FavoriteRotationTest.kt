package com.llsl.viper4android.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteRotationTest {
    private fun preset(
        id: Long,
        name: String,
        favorite: Boolean = true,
    ) = Preset(id = id, name = name, settingsJson = "{}", isFavorite = favorite)

    @Test
    fun encodeAndDecodeRoundTripAndSanitize() {
        val encoded = FavoriteRotation.encodeIds(listOf(3L, 1L, 3L, -2L, 0L, 7L))
        assertEquals("[3,1,7]", encoded)
        assertEquals(listOf(3L, 1L, 7L), FavoriteRotation.decodeIds(encoded))
        assertTrue(FavoriteRotation.decodeIds("").isEmpty())
        assertTrue(FavoriteRotation.decodeIds("not-json").isEmpty())
        assertEquals(listOf(5L, 2L), FavoriteRotation.decodeIds("[5, 0, -1, 2, 5]"))
    }

    @Test
    fun resolveFallsBackToAlphabeticalWhenOrderIsEmpty() {
        val favorites =
            listOf(
                preset(1L, "Warm"),
                preset(2L, "acoustic"),
                preset(3L, "Bass"),
                preset(4L, "Unstarred", favorite = false),
            )
        val resolved = FavoriteRotation.resolve(favorites, emptyList())
        assertEquals(listOf(2L, 3L, 1L), resolved.map { it.id })
    }

    @Test
    fun resolveIgnoresMissingAndUnfavoritedAndAppendsNewAlphabetically() {
        val favorites =
            listOf(
                preset(1L, "Delta"),
                preset(2L, "Beta"),
                preset(3L, "Alpha"),
                preset(4L, "Gamma"),
                preset(5L, "Unfavorited", favorite = false),
            )
        val savedOrder = listOf(4L, 999L, 5L, 1L, 4L)
        val resolved = FavoriteRotation.resolve(favorites, savedOrder)
        assertEquals(listOf(4L, 1L, 3L, 2L), resolved.map { it.id })
    }

    @Test
    fun differentOrdersForOutputsSurviveRenameAndDelete() {
        val initial =
            listOf(
                preset(1L, "Alpha"),
                preset(2L, "Beta"),
                preset(3L, "Gamma"),
            )
        val btOrder = listOf(3L, 1L, 2L)
        val speakerOrder = listOf(2L, 3L, 1L)

        // Rename preset 3 ("Gamma" -> "Zeta") and delete preset 1 ("Alpha").
        val afterEdit =
            listOf(
                preset(2L, "Beta"),
                preset(3L, "Zeta"),
            )
        val btResolved = FavoriteRotation.resolve(afterEdit, FavoriteRotation.removePresetId(btOrder, 1L))
        val speakerResolved = FavoriteRotation.resolve(afterEdit, FavoriteRotation.removePresetId(speakerOrder, 1L))

        assertEquals(listOf("Zeta", "Beta"), btResolved.map { it.name })
        assertEquals(listOf("Beta", "Zeta"), speakerResolved.map { it.name })
        assertEquals(3L, FavoriteRotation.nextPreset(btResolved, 2L)?.id)
        assertEquals(2L, FavoriteRotation.nextPreset(btResolved, 3L)?.id)
        assertEquals(3L, FavoriteRotation.nextPreset(speakerResolved, 2L)?.id)
        // Deleting the active preset (id=1) restarts at each output's first preset.
        assertEquals(3L, FavoriteRotation.nextPreset(btResolved, 1L)?.id)
        assertEquals(2L, FavoriteRotation.nextPreset(speakerResolved, 1L)?.id)
        // Sanity check initial order was distinct.
        assertEquals(
            listOf(3L, 1L, 2L),
            FavoriteRotation.resolve(initial, btOrder).map { it.id },
        )
    }

    @Test
    fun nextPresetHandlesEmptyAndUnknownCurrentId() {
        assertNull(FavoriteRotation.nextPreset(emptyList(), 1L))
        val items = listOf(preset(10L, "One"), preset(20L, "Two"))
        assertEquals(10L, FavoriteRotation.nextPreset(items, null)?.id)
        assertEquals(10L, FavoriteRotation.nextPreset(items, 999L)?.id)
        assertEquals(20L, FavoriteRotation.nextPreset(items, 10L)?.id)
        assertEquals(10L, FavoriteRotation.nextPreset(items, 20L)?.id)
    }

    @Test
    fun remapIdsDropsUnmappedAndDeduplicates() {
        val remapped =
            FavoriteRotation.remapIds(
                backupIds = listOf(10L, 99L, 20L, 10L, 30L),
                idMap = mapOf(10L to 101L, 20L to 202L, 30L to 101L),
            )
        assertEquals(listOf(101L, 202L), remapped)
    }
}
