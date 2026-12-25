package com.llsl.viper4android.widget

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset

@Immutable
data class ViperWidgetState(
    val deviceName: String,
    val masterOn: Boolean,
    val bypassed: Boolean,
    val activePresetName: String?,
    val nextPresetName: String?,
    val nextPresetId: Long?,
    val canToggleBypass: Boolean,
    val canCyclePreset: Boolean,
)

fun buildWidgetState(
    deviceName: String,
    masterOn: Boolean,
    bypassed: Boolean,
    orderedFavorites: List<Preset>,
    currentPresetId: Long?,
): ViperWidgetState {
    val activePresetName = orderedFavorites.firstOrNull { it.id == currentPresetId }?.name
    val nextPreset = FavoriteRotation.nextPreset(orderedFavorites, currentPresetId)
    return ViperWidgetState(
        deviceName = deviceName,
        masterOn = masterOn,
        bypassed = masterOn && bypassed,
        activePresetName = activePresetName,
        nextPresetName = nextPreset?.name,
        nextPresetId = nextPreset?.id,
        canToggleBypass = masterOn,
        canCyclePreset = nextPreset != null,
    )
}
