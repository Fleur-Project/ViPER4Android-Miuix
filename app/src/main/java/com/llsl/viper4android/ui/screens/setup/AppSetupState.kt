package com.llsl.viper4android.ui.screens.setup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperThemeMode

internal const val VIPER_DRIVER_RELEASES_URL = "https://github.com/likelikeslike/ViPERFX_RE/releases"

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
    val themeMode: ViperThemeMode = ViperThemeMode.MonetSystem,
    val blurEnabled: Boolean = true,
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
