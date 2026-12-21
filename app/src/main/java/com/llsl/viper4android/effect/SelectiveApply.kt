package com.llsl.viper4android.effect

import com.llsl.viper4android.ui.screens.preset.DiffKind
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import com.llsl.viper4android.ui.screens.preset.PresetDiffResult
import com.llsl.viper4android.ui.screens.preset.PresetRequiredAsset

/**
 * Effect groups that must never be auto-selected by default or by "Select changed",
 * requiring an explicit opt-in from the listener because they alter output level, pan, or limiting.
 */
val EXPLICIT_OPT_IN_GROUP_KEYS: Set<String> =
    setOf(Effects.masterLimiter.effectKey)

/**
 * Returns the set of effect group keys blocked because the target effect is enabled
 * while its required DDC or Convolver asset file is missing locally.
 */
fun blockedGroupKeysForAssets(requiredAssets: List<PresetRequiredAsset>): Set<String> =
    buildSet {
        for (asset in requiredAssets) {
            if (!asset.enabled || asset.installed) continue
            when (asset.kind) {
                PresetAssetKind.KERNEL -> add(Effects.convolver.effectKey)
                PresetAssetKind.DDC -> add(Effects.ddc.effectKey)
            }
        }
    }

/**
 * Computes default preselected group keys from a comparison diff:
 * changed and unblocked groups are selected, while unchanged groups, blocked groups,
 * and [EXPLICIT_OPT_IN_GROUP_KEYS] stay unselected.
 */
fun defaultSelectedGroupKeys(
    diff: PresetDiffResult,
    blockedKeys: Set<String>,
): Set<String> =
    diff.entries
        .asSequence()
        .filter { entry ->
            entry.kind != DiffKind.Unchanged &&
                entry.key !in EXPLICIT_OPT_IN_GROUP_KEYS &&
                entry.key !in blockedKeys
        }.mapTo(LinkedHashSet()) { it.key }

/**
 * Applies only the selected, non-blocked whole groups from [EFFECT_GROUPS] onto [base].
 * Keeps master power, bypass, active device identity, and preset libraries untouched.
 * When `equalizer` is applied, `bandCount`, `bands`, `presetId`, and `bandsMap` update together.
 */
fun applySelectedEffectGroups(
    base: EffectState,
    target: EffectState,
    selectedKeys: Set<String>,
    blockedKeys: Set<String> = emptySet(),
): EffectState {
    val effectiveKeys = selectedKeys - blockedKeys
    if (effectiveKeys.isEmpty()) return base

    var result = base
    for (group in EFFECT_GROUPS) {
        if (group.effectKey !in effectiveKeys) continue
        for (pref in group.prefs) {
            result = result.copyPrefFrom(pref, target)
        }
        if (group.effectKey == Effects.equalizer.effectKey) {
            val activeBandCount = target.eq.bandCount.coerceAtLeast(0)
            val activeBands = target.eq.bands.take(activeBandCount)
            result =
                result.copy(
                    eq =
                        result.eq.copy(
                            bandsMap = result.eq.bandsMap + (target.eq.bandCount to activeBands),
                        ),
                )
        }
    }
    return result
}

private fun <T> EffectState.copyPrefFrom(
    pref: EffectPref<T>,
    target: EffectState,
): EffectState = pref.set(this, pref.get(target))
