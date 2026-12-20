package com.llsl.viper4android.ui.navigation

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.MainActivity

object LauncherShortcuts {
    const val EXTRA_SHORTCUT_ROUTE = "shortcut_route"
    const val EXTRA_SHORTCUT_PRESET_ID = "shortcut_preset_id"

    const val ROUTE_EQ_EDITOR = "eq_editor"
    const val ROUTE_CLOUD_PRESETS = "cloud_presets"
    const val ROUTE_PRESET_DETAIL = "preset_detail"

    fun updateDynamicShortcuts(
        context: Context,
        favoritePresets: List<Preset>,
    ) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val maxSlots = manager.maxShortcutCountPerActivity.coerceAtMost(4)
        val shortcuts = mutableListOf<ShortcutInfo>()

        shortcuts +=
            ShortcutInfo
                .Builder(context, "shortcut_eq_editor")
                .setShortLabel(context.getString(R.string.section_equalizer))
                .setIcon(Icon.createWithResource(context, R.drawable.ic_qs_master))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        putExtra(EXTRA_SHORTCUT_ROUTE, ROUTE_EQ_EDITOR)
                    },
                ).build()

        shortcuts +=
            ShortcutInfo
                .Builder(context, "shortcut_cloud_presets")
                .setShortLabel(context.getString(R.string.cloud_presets_title))
                .setIcon(Icon.createWithResource(context, R.drawable.ic_qs_master))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        putExtra(EXTRA_SHORTCUT_ROUTE, ROUTE_CLOUD_PRESETS)
                    },
                ).build()

        val remaining = (maxSlots - shortcuts.size).coerceAtLeast(0)
        favoritePresets.take(remaining).forEach { preset ->
            shortcuts +=
                ShortcutInfo
                    .Builder(context, "shortcut_preset_${preset.id}")
                    .setShortLabel(preset.name.take(25))
                    .setIcon(Icon.createWithResource(context, R.drawable.ic_qs_master))
                    .setIntent(
                        Intent(context, MainActivity::class.java).apply {
                            action = Intent.ACTION_VIEW
                            putExtra(EXTRA_SHORTCUT_ROUTE, ROUTE_PRESET_DETAIL)
                            putExtra(EXTRA_SHORTCUT_PRESET_ID, preset.id)
                        },
                    ).build()
        }

        try {
            manager.dynamicShortcuts = shortcuts
        } catch (_: Exception) {
        }
    }
}
