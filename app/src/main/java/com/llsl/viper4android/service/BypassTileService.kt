package com.llsl.viper4android.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.llsl.viper4android.R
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
class BypassTileService : TileService() {
    @Inject
    lateinit var repository: ViperRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val masterOn = repository.getBooleanPreference(ViperRepository.PREF_MASTER_ENABLE).first()
            val bypassed = repository.getBooleanPreference(ViperRepository.PREF_BYPASS).first()
            render(masterOn = masterOn, bypassed = bypassed)
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val masterOn = repository.getBooleanPreference(ViperRepository.PREF_MASTER_ENABLE).first()
            if (!masterOn) {
                render(masterOn = false, bypassed = false)
                return@launch
            }
            val next = !repository.getBooleanPreference(ViperRepository.PREF_BYPASS).first()
            render(masterOn = true, bypassed = next)
            repository.setBooleanPreference(ViperRepository.PREF_BYPASS, next)
            ViperWidgetUpdater.requestUpdate(this@BypassTileService)
            ViperService.setBypass(this@BypassTileService, next)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render(
        masterOn: Boolean,
        bypassed: Boolean,
    ) {
        val tile = qsTile ?: return
        tile.state =
            when {
                !masterOn -> Tile.STATE_UNAVAILABLE
                bypassed -> Tile.STATE_ACTIVE
                else -> Tile.STATE_INACTIVE
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle =
                getString(
                    when {
                        !masterOn -> R.string.qs_tile_bypass_master_off
                        bypassed -> R.string.qs_tile_bypass_on
                        else -> R.string.qs_tile_bypass_off
                    },
                )
        }
        tile.updateTile()
    }
}
