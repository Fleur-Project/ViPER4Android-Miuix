package com.llsl.viper4android.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.llsl.viper4android.R
import com.llsl.viper4android.audio.AudioOutputDetector
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.widget.ViperWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PresetCycleTileService : TileService() {
    @Inject
    lateinit var repository: ViperRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val device = AudioOutputDetector.detectActiveDevice(this@PresetCycleTileService)
            val favorites = repository.getOrderedFavoritePresetsList(device.id)
            val currentId = repository.getStringPreference(ViperRepository.PREF_LAST_PRESET_ID).first().toLongOrNull()
            val activeName = favorites.firstOrNull { it.id == currentId }?.name
            render(hasFavorites = favorites.isNotEmpty(), activeName = activeName)
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val device = AudioOutputDetector.detectActiveDevice(this@PresetCycleTileService)
            val favorites = repository.getOrderedFavoritePresetsList(device.id)
            if (favorites.isEmpty()) {
                render(hasFavorites = false, activeName = null)
                return@launch
            }
            val currentId = repository.getStringPreference(ViperRepository.PREF_LAST_PRESET_ID).first().toLongOrNull()
            val next = FavoriteRotation.nextPreset(favorites, currentId) ?: return@launch
            repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_ID, next.id.toString())
            repository.setStringPreference(ViperRepository.PREF_LAST_PRESET_NAME, next.name)
            val existing = repository.getDeviceSettings(device)
            repository.saveDeviceSettings(
                DeviceSettings(
                    deviceId = device.id,
                    deviceName = existing?.deviceName ?: device.name,
                    isHeadphone = existing?.isHeadphone ?: device.isHeadphone,
                    settingsJson = next.settingsJson,
                ),
            )
            ViperWidgetUpdater.requestUpdate(this@PresetCycleTileService)
            ViperService.loadPresetById(this@PresetCycleTileService, next.id)
            render(hasFavorites = true, activeName = next.name)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render(
        hasFavorites: Boolean,
        activeName: String?,
    ) {
        val tile = qsTile ?: return
        tile.state = if (hasFavorites) Tile.STATE_ACTIVE else Tile.STATE_UNAVAILABLE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle =
                if (!hasFavorites) {
                    getString(R.string.qs_tile_preset_cycle_empty)
                } else {
                    activeName ?: getString(R.string.qs_tile_preset_cycle_ready)
                }
        }
        tile.updateTile()
    }
}
