package com.llsl.viper4android.ui.screens.home

import com.llsl.viper4android.effect.ENABLE_PREF_BY_EFFECT_KEY
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickControlsCatalogTest {
    @Test
    fun catalogCoversAllToggleableEffectGroupsWithoutDuplicates() {
        val keys = QuickControlsCatalog.all.map { it.key }
        assertEquals(23, keys.size)
        assertEquals(keys.size, keys.distinct().size)
        assertEquals(ENABLE_PREF_BY_EFFECT_KEY.keys, keys.toSet())
    }

    @Test
    fun defaultKeysAreValid() {
        assertEquals(
            listOf(
                Effects.equalizer.effectKey,
                Effects.bass.effectKey,
                Effects.clarity.effectKey,
                Effects.spectrumExtension.effectKey,
            ),
            QuickControlsCatalog.DEFAULT_KEYS,
        )
        assertEquals(QuickControlsCatalog.DEFAULT_KEYS, QuickControlsCatalog.resolveItems(QuickControlsCatalog.DEFAULT_KEYS).map { it.key })
    }

    @Test
    fun sanitizeDropsUnknownAndDuplicatesAndFallsBackOnEmpty() {
        val cleaned =
            QuickControlsCatalog.sanitizeKeys(
                listOf("convolver", "unknown_effect", "convolver", "  reverb ", ""),
            )
        assertEquals(listOf("convolver", "reverb"), cleaned)

        assertEquals(QuickControlsCatalog.DEFAULT_KEYS, QuickControlsCatalog.sanitizeKeys(emptyList()))
        assertEquals(QuickControlsCatalog.DEFAULT_KEYS, QuickControlsCatalog.sanitizeKeys(listOf("invalid")))
    }

    @Test
    fun serializeDeserializeRoundTripPreservesOrder() {
        val custom =
            listOf(
                Effects.cure.effectKey,
                Effects.convolver.effectKey,
                Effects.fetCompressor.effectKey,
            )
        val encoded = QuickControlsCatalog.serializeKeys(custom)
        assertEquals(custom, QuickControlsCatalog.deserializeKeys(encoded))
        assertEquals(QuickControlsCatalog.DEFAULT_KEYS, QuickControlsCatalog.deserializeKeys(""))
    }

    @Test
    fun eachItemReadsMatchingEffectEnableFlag() {
        val defaultState = EffectState()
        for (item in QuickControlsCatalog.all) {
            val enablePref = requireNotNull(ENABLE_PREF_BY_EFFECT_KEY[item.key])
            assertFalse("${item.key} should default to disabled", item.isEnabled(defaultState))
            val enabledState = enablePref.set(defaultState, true)
            assertTrue("${item.key} should reflect enabled state", item.isEnabled(enabledState))
        }
    }
}
