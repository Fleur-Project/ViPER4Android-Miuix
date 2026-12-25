package com.llsl.viper4android.widget

import com.llsl.viper4android.data.model.Preset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViperWidgetStateTest {
    private fun preset(
        id: Long,
        name: String,
    ) = Preset(id = id, name = name, settingsJson = "{}", isFavorite = true)

    @Test
    fun emptyRotationDisablesCycling() {
        val state =
            buildWidgetState(
                deviceName = "Speaker",
                masterOn = true,
                bypassed = false,
                orderedFavorites = emptyList(),
                currentPresetId = 1L,
            )

        assertFalse(state.canCyclePreset)
        assertNull(state.activePresetName)
        assertNull(state.nextPresetName)
        assertNull(state.nextPresetId)
        assertTrue(state.canToggleBypass)
    }

    @Test
    fun masterOffDisablesBypassAndHidesActiveBypassFlag() {
        val favorites = listOf(preset(1L, "Daily"), preset(2L, "Bass"))
        val state =
            buildWidgetState(
                deviceName = "Bluetooth",
                masterOn = false,
                bypassed = true,
                orderedFavorites = favorites,
                currentPresetId = 1L,
            )

        assertFalse(state.canToggleBypass)
        assertFalse(state.bypassed)
        assertTrue(state.canCyclePreset)
        assertEquals("Daily", state.activePresetName)
        assertEquals("Bass", state.nextPresetName)
        assertEquals(2L, state.nextPresetId)
    }

    @Test
    fun nextPresetWrapsAndHandlesDeletedActiveId() {
        val favorites = listOf(preset(10L, "Warm"), preset(20L, "Bright"))

        val wrapped =
            buildWidgetState(
                deviceName = "Speaker",
                masterOn = true,
                bypassed = true,
                orderedFavorites = favorites,
                currentPresetId = 20L,
            )
        assertTrue(wrapped.bypassed)
        assertEquals("Bright", wrapped.activePresetName)
        assertEquals("Warm", wrapped.nextPresetName)
        assertEquals(10L, wrapped.nextPresetId)

        val deleted =
            buildWidgetState(
                deviceName = "Speaker",
                masterOn = true,
                bypassed = false,
                orderedFavorites = favorites,
                currentPresetId = 99L,
            )
        assertNull(deleted.activePresetName)
        assertEquals("Warm", deleted.nextPresetName)
        assertEquals(10L, deleted.nextPresetId)
    }
}
