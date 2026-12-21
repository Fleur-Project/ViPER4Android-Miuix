package com.llsl.viper4android.ui.screens.preset

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.ui.screens.home.QuickControlsCatalog
import com.llsl.viper4android.ui.screens.main.TuneCategory
import org.json.JSONObject
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import kotlin.math.abs

@Immutable
enum class PresetAssetKind {
    DDC,
    KERNEL,
}

@Immutable
data class PresetRequiredAsset(
    val kind: PresetAssetKind,
    val name: String,
    val enabled: Boolean,
    val installed: Boolean,
)

@Immutable
data class PresetEffectEntry(
    val key: String,
    val category: TuneCategory,
    @param:StringRes val titleRes: Int,
    val symbol: VariableSymbol,
)

@Immutable
data class PresetInspection(
    val state: EffectState = EffectState(),
    val schemaLabel: String? = null,
    val eqBands: List<Float> = emptyList(),
    val eqEnabled: Boolean = false,
    val requiredAssets: List<PresetRequiredAsset> = emptyList(),
    val activeEntries: List<PresetEffectEntry> = emptyList(),
    val activeEffectCount: Int = 0,
    val parseFailed: Boolean = false,
)

private const val KEY_SCHEMA_VERSION = "schemaVersion"
private const val FLOAT_EPSILON = 0.005f

fun inspectPreset(
    preset: Preset,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
): PresetInspection =
    inspectSettingsJson(
        settingsJson = preset.settingsJson,
        installedVdcFiles = installedVdcFiles,
        installedKernelFiles = installedKernelFiles,
    )

fun inspectSettingsJson(
    settingsJson: String,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
): PresetInspection {
    val root =
        runCatching { JSONObject(settingsJson) }.getOrNull()
            ?: return PresetInspection(parseFailed = true)

    val schemaLabel = parseSchemaLabel(root.optDouble(KEY_SCHEMA_VERSION, 0.0))
    val state = deserializeEffectPrefs(root, EffectState())
    return buildPresetInspection(
        state = state,
        schemaLabel = schemaLabel,
        installedVdcFiles = installedVdcFiles,
        installedKernelFiles = installedKernelFiles,
    )
}

internal fun parseSchemaLabel(schemaVersion: Double): String? =
    when {
        schemaVersion <= 0.0 || schemaVersion.isNaN() -> null
        schemaVersion == schemaVersion.toInt().toDouble() -> "v${schemaVersion.toInt()}"
        else -> "v$schemaVersion"
    }

internal fun normalizeVdcKey(name: String): String = name.trim().lowercase().removeSuffix(".vdc")

internal fun buildPresetInspection(
    state: EffectState,
    schemaLabel: String?,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
): PresetInspection {
    val eqBands =
        state.eq.bands
            .take(state.eq.bandCount.coerceAtLeast(0))
            .map { it.toFloat() }

    val vdcSet = installedVdcFiles.mapTo(HashSet(installedVdcFiles.size)) { normalizeVdcKey(it) }
    val kernelSet = installedKernelFiles.mapTo(HashSet(installedKernelFiles.size)) { it.trim().lowercase() }
    val requiredAssets =
        buildList {
            if (state.ddc.device.isNotBlank()) {
                add(
                    PresetRequiredAsset(
                        kind = PresetAssetKind.DDC,
                        name = state.ddc.device,
                        enabled = state.ddc.enable,
                        installed = normalizeVdcKey(state.ddc.device) in vdcSet,
                    ),
                )
            }
            if (state.convolver.kernelFile.isNotBlank()) {
                add(
                    PresetRequiredAsset(
                        kind = PresetAssetKind.KERNEL,
                        name = state.convolver.kernelFile,
                        enabled = state.convolver.enable,
                        installed =
                            state.convolver.kernelFile
                                .trim()
                                .lowercase() in kernelSet,
                    ),
                )
            }
        }

    val enabledEffects =
        QuickControlsCatalog.all
            .filter { it.isEnabled(state) }
            .map { item ->
                PresetEffectEntry(
                    key = item.key,
                    category = item.category,
                    titleRes = item.labelRes,
                    symbol = item.symbol,
                )
            }

    val hasCustomOutput =
        abs(state.out.volume - 1.0f) > FLOAT_EPSILON ||
            abs(state.out.channelPan) > FLOAT_EPSILON ||
            abs(state.out.limiter - 1.0f) > FLOAT_EPSILON

    val activeEntries =
        if (hasCustomOutput) {
            enabledEffects +
                PresetEffectEntry(
                    key = Effects.masterLimiter.effectKey,
                    category = TuneCategory.Output,
                    titleRes = R.string.section_master_limiter,
                    symbol = MiuixIcons.Symbol.Tune,
                )
        } else {
            enabledEffects
        }

    return PresetInspection(
        state = state,
        schemaLabel = schemaLabel,
        eqBands = eqBands,
        eqEnabled = state.eq.enable,
        requiredAssets = requiredAssets,
        activeEntries = activeEntries,
        activeEffectCount = enabledEffects.size,
        parseFailed = false,
    )
}
