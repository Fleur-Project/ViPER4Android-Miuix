package com.llsl.viper4android.ui.screens.setup

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.service.MasterTileService
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import com.llsl.viper4android.ui.theme.ViperThemeMode

@Immutable
data class AppSetupState(
    val driverStatus: DriverStatus = DriverStatus(),
    val aidlModeEnabled: Boolean = false,
    val globalModeEnabled: Boolean = false,
    val isSystemPrivileged: Boolean = false,
    val rootAvailable: Boolean? = null,
    val checkingRoot: Boolean = false,
    val notificationsGranted: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = true,
    val autoStartEnabled: Boolean = false,
    val themeMode: ViperThemeMode = ViperThemeMode.System,
    val dynamicColorEnabled: Boolean = false,
    val glassStyle: ViperGlassStyle = ViperGlassStyle.Standard,
    val appFilterMode: String = ViperRepository.FILTER_MODE_EXCLUDE,
    val excludedAppsCount: Int = 0,
    val includedAppsCount: Int = 0,
    val masterEnabled: Boolean = false,
    val presetsCount: Int = 0,
    val autoCheckUpdates: Boolean = false,
    val includeRcUpdates: Boolean = false,
) {
    val hasPerAppAccess: Boolean
        get() = isSystemPrivileged || rootAvailable == true

    val processingModeReady: Boolean
        get() = globalModeEnabled || hasPerAppAccess

    val hasMissingPrerequisite: Boolean
        get() =
            (driverStatus.probed && !driverStatus.installed) ||
                (!processingModeReady && !checkingRoot && rootAvailable != null)
}

enum class TilePinOutcome {
    ADDED,
    ALREADY_ADDED,
    DISMISSED,
    UNAVAILABLE,
}

internal fun requestAddQuickSettingsTile(
    context: Context,
    label: String,
    onResult: (TilePinOutcome) -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        onResult(TilePinOutcome.UNAVAILABLE)
        return
    }
    val statusBarManager = context.getSystemService(StatusBarManager::class.java)
    if (statusBarManager == null) {
        onResult(TilePinOutcome.UNAVAILABLE)
        return
    }
    val launched =
        runCatching {
            statusBarManager.requestAddTileService(
                ComponentName(context, MasterTileService::class.java),
                label,
                Icon.createWithResource(context, R.drawable.ic_qs_master),
                ContextCompat.getMainExecutor(context),
            ) { code ->
                val outcome =
                    when (code) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> TilePinOutcome.ADDED
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> TilePinOutcome.ALREADY_ADDED
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> TilePinOutcome.DISMISSED
                        else -> TilePinOutcome.UNAVAILABLE
                    }
                onResult(outcome)
            }
        }.isSuccess
    if (!launched) {
        onResult(TilePinOutcome.UNAVAILABLE)
    }
}

internal fun isNotificationPermissionGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

internal fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) ?: true

internal fun isModifyAudioRoutingGranted(context: Context): Boolean =
    context.checkSelfPermission("android.permission.MODIFY_AUDIO_ROUTING") == PackageManager.PERMISSION_GRANTED

internal fun openNotificationSettings(context: Context): Boolean {
    val appSettings =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    return launchSettingsIntent(context, appSettings) || openAppDetailsSettings(context)
}

internal fun openBatteryOptimizationSettings(context: Context): Boolean {
    val batterySettings = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    return launchSettingsIntent(context, batterySettings) || openAppDetailsSettings(context)
}

private fun openAppDetailsSettings(context: Context): Boolean {
    val detailsIntent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    return launchSettingsIntent(context, detailsIntent)
}

private fun launchSettingsIntent(
    context: Context,
    intent: Intent,
): Boolean = runCatching { context.startActivity(intent) }.isSuccess
