package com.llsl.viper4android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.llsl.viper4android.R
import com.llsl.viper4android.audio.AudioOutputDetector
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.service.ViperService
import com.llsl.viper4android.ui.MainActivity
import com.llsl.viper4android.utils.FileLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ViperWidgetProvider : AppWidgetProvider() {
    @Inject
    lateinit var repository: ViperRepository

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action !in WIDGET_ACTIONS) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleAction(context.applicationContext, action)
                renderAllWidgets(context.applicationContext)
            } catch (e: Exception) {
                FileLogger.e("Widget", "Failed handling action=$action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                renderWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
            } catch (e: Exception) {
                FileLogger.e("Widget", "Failed updating widgets", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAction(
        context: Context,
        action: String,
    ) {
        when (action) {
            ACTION_TOGGLE_MASTER -> {
                val next = !repository.getBooleanPreference(ViperRepository.PREF_MASTER_ENABLE).first()
                repository.setBooleanPreference(ViperRepository.PREF_MASTER_ENABLE, next)
                runCatching { ViperService.toggleMaster(context, next) }
                    .onFailure { FileLogger.e("Widget", "toggleMaster failed", it) }
            }

            ACTION_TOGGLE_BYPASS -> {
                val masterOn = repository.getBooleanPreference(ViperRepository.PREF_MASTER_ENABLE).first()
                if (!masterOn) return
                val next = !repository.getBooleanPreference(ViperRepository.PREF_BYPASS).first()
                repository.setBooleanPreference(ViperRepository.PREF_BYPASS, next)
                runCatching { ViperService.setBypass(context, next) }
                    .onFailure { FileLogger.e("Widget", "setBypass failed", it) }
            }

            ACTION_NEXT_PRESET -> {
                val device = AudioOutputDetector.detectActiveDevice(context)
                val favorites = repository.getOrderedFavoritePresetsList(device.id)
                if (favorites.isEmpty()) return
                val currentId = repository.getStringPreference(ViperRepository.PREF_LAST_PRESET_ID).first().toLongOrNull()
                val next = FavoriteRotation.nextPreset(favorites, currentId) ?: return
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
                runCatching { ViperService.loadPresetById(context, next.id) }
                    .onFailure { FileLogger.e("Widget", "loadPresetById failed", it) }
            }
        }
    }

    private suspend fun renderAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ViperWidgetProvider::class.java))
        if (ids.isEmpty()) return
        renderWidgets(context, manager, ids)
    }

    private suspend fun renderWidgets(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray,
    ) {
        val device = AudioOutputDetector.detectActiveDevice(context)
        val savedDevice = repository.getDeviceSettings(device)
        val deviceName = savedDevice?.deviceName?.ifBlank { null } ?: device.name
        val favorites = repository.getOrderedFavoritePresetsList(device.id)
        val masterOn = repository.getBooleanPreference(ViperRepository.PREF_MASTER_ENABLE).first()
        val bypassed = repository.getBooleanPreference(ViperRepository.PREF_BYPASS).first()
        val currentId = repository.getStringPreference(ViperRepository.PREF_LAST_PRESET_ID).first().toLongOrNull()
        val lastPresetName =
            repository
                .getStringPreference(ViperRepository.PREF_LAST_PRESET_NAME)
                .first()
                .ifBlank { null }

        val state =
            buildWidgetState(
                deviceName = deviceName,
                masterOn = masterOn,
                bypassed = bypassed,
                orderedFavorites = favorites,
                currentPresetId = currentId,
            )
        val displayPresetName = state.activePresetName ?: lastPresetName ?: context.getString(R.string.home_none_loaded)
        val views = buildRemoteViews(context, state, displayPresetName)
        manager.updateAppWidget(widgetIds, views)
    }

    private fun buildRemoteViews(
        context: Context,
        state: ViperWidgetState,
        displayPresetName: String,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_viper)
        val openAppIntent =
            PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_preset_container, openAppIntent)

        val accentColor = ContextCompat.getColor(context, R.color.widget_accent)
        val onAccentColor = ContextCompat.getColor(context, R.color.widget_on_accent)
        val primaryTextColor = ContextCompat.getColor(context, R.color.widget_text_primary)
        val secondaryTextColor = ContextCompat.getColor(context, R.color.widget_text_secondary)
        val bypassActiveColor = ContextCompat.getColor(context, R.color.widget_bypass_active)
        val disabledTextColor = ContextCompat.getColor(context, R.color.widget_disabled_text)

        views.setTextViewText(R.id.widget_device_name, state.deviceName)
        views.setInt(
            R.id.widget_icon,
            "setColorFilter",
            when {
                !state.masterOn -> disabledTextColor
                state.bypassed -> bypassActiveColor
                else -> accentColor
            },
        )
        val statusText =
            context.getString(
                when {
                    !state.masterOn -> R.string.qs_tile_bypass_master_off
                    state.bypassed -> R.string.qs_tile_bypass_on
                    else -> R.string.qs_tile_bypass_off
                },
            )
        views.setTextViewText(R.id.widget_status, statusText)
        views.setTextColor(
            R.id.widget_status,
            when {
                !state.masterOn -> secondaryTextColor
                state.bypassed -> bypassActiveColor
                else -> accentColor
            },
        )

        views.setTextViewText(R.id.widget_active_preset, displayPresetName)
        val nextText =
            if (state.nextPresetName != null) {
                context.getString(R.string.widget_next_preset_value, state.nextPresetName)
            } else {
                context.getString(R.string.widget_no_favorites)
            }
        views.setTextViewText(R.id.widget_next_preset_label, nextText)

        views.setTextViewText(
            R.id.widget_btn_master,
            context.getString(if (state.masterOn) R.string.widget_master_on else R.string.widget_master_off),
        )
        views.setInt(
            R.id.widget_btn_master,
            "setBackgroundResource",
            if (state.masterOn) R.drawable.widget_button_active else R.drawable.widget_button_inactive,
        )
        views.setTextColor(R.id.widget_btn_master, if (state.masterOn) onAccentColor else primaryTextColor)
        views.setOnClickPendingIntent(
            R.id.widget_btn_master,
            actionPendingIntent(context, ACTION_TOGGLE_MASTER, REQ_TOGGLE_MASTER),
        )

        views.setTextViewText(
            R.id.widget_btn_bypass,
            context.getString(if (state.bypassed) R.string.widget_bypass_on else R.string.widget_bypass_off),
        )
        views.setInt(
            R.id.widget_btn_bypass,
            "setBackgroundResource",
            when {
                !state.canToggleBypass -> R.drawable.widget_button_disabled
                state.bypassed -> R.drawable.widget_button_warning
                else -> R.drawable.widget_button_inactive
            },
        )
        views.setTextColor(
            R.id.widget_btn_bypass,
            when {
                !state.canToggleBypass -> disabledTextColor
                state.bypassed -> onAccentColor
                else -> primaryTextColor
            },
        )
        views.setBoolean(R.id.widget_btn_bypass, "setEnabled", state.canToggleBypass)
        views.setOnClickPendingIntent(
            R.id.widget_btn_bypass,
            if (state.canToggleBypass) {
                actionPendingIntent(context, ACTION_TOGGLE_BYPASS, REQ_TOGGLE_BYPASS)
            } else {
                null
            },
        )

        views.setTextViewText(R.id.widget_btn_next, context.getString(R.string.widget_next_preset))
        views.setInt(
            R.id.widget_btn_next,
            "setBackgroundResource",
            if (state.canCyclePreset) R.drawable.widget_button_inactive else R.drawable.widget_button_disabled,
        )
        views.setTextColor(
            R.id.widget_btn_next,
            if (state.canCyclePreset) primaryTextColor else disabledTextColor,
        )
        views.setBoolean(R.id.widget_btn_next, "setEnabled", state.canCyclePreset)
        views.setOnClickPendingIntent(
            R.id.widget_btn_next,
            if (state.canCyclePreset) {
                actionPendingIntent(context, ACTION_NEXT_PRESET, REQ_NEXT_PRESET)
            } else {
                null
            },
        )

        return views
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ViperWidgetProvider::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    companion object {
        const val ACTION_TOGGLE_MASTER = "com.llsl.viper4android.widget.TOGGLE_MASTER"
        const val ACTION_TOGGLE_BYPASS = "com.llsl.viper4android.widget.TOGGLE_BYPASS"
        const val ACTION_NEXT_PRESET = "com.llsl.viper4android.widget.NEXT_PRESET"

        private val WIDGET_ACTIONS = setOf(ACTION_TOGGLE_MASTER, ACTION_TOGGLE_BYPASS, ACTION_NEXT_PRESET)

        private const val REQ_OPEN_APP = 1000
        private const val REQ_TOGGLE_MASTER = 1001
        private const val REQ_TOGGLE_BYPASS = 1002
        private const val REQ_NEXT_PRESET = 1003
    }
}
