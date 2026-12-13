package com.llsl.viper4android.utils

import android.os.Build
import com.llsl.viper4android.data.repository.ViperRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class HalProbeSource {
    ServiceManager,
    RootShell,
    ApiBaseline,
}

data class DriverHalInfo(
    val useAidl: Boolean = false,
    val source: HalProbeSource = HalProbeSource.ApiBaseline,
)

/** Probes whether the device uses the AIDL or Legacy audio effect HAL per ViPERFX_RE guidance. */
internal object DriverHalProbe {
    suspend fun probe(rootAvailable: Boolean?): DriverHalInfo =
        withContext(Dispatchers.IO) {
            val sdkInt = Build.VERSION.SDK_INT
            if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
                return@withContext DriverHalInfo(useAidl = false, source = HalProbeSource.ApiBaseline)
            }
            val serviceManagerHasIFactory = ViperRepository.hasAidlEffectFactoryService()
            val rootHasIFactory =
                if (!serviceManagerHasIFactory && rootAvailable == true) {
                    checkEffectFactoryWithRoot()
                } else {
                    null
                }
            evaluate(
                sdkInt = sdkInt,
                serviceManagerHasIFactory = serviceManagerHasIFactory,
                rootHasIFactory = rootHasIFactory,
            )
        }

    internal fun evaluate(
        sdkInt: Int,
        serviceManagerHasIFactory: Boolean,
        rootHasIFactory: Boolean?,
    ): DriverHalInfo {
        if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
            return DriverHalInfo(useAidl = false, source = HalProbeSource.ApiBaseline)
        }
        // Devices upgraded from Android 13/14 keep Legacy/HIDL without registering IFactory/default.
        if (sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return when {
                serviceManagerHasIFactory -> DriverHalInfo(useAidl = true, source = HalProbeSource.ServiceManager)
                rootHasIFactory == true -> DriverHalInfo(useAidl = true, source = HalProbeSource.RootShell)
                rootHasIFactory == false -> DriverHalInfo(useAidl = false, source = HalProbeSource.RootShell)
                else -> DriverHalInfo(useAidl = false, source = HalProbeSource.ServiceManager)
            }
        }
        // Android 13-14 runtime transport stays Legacy/HIDL, so keep recommendations matched.
        return if (rootHasIFactory != null) {
            DriverHalInfo(useAidl = false, source = HalProbeSource.RootShell)
        } else {
            DriverHalInfo(useAidl = false, source = HalProbeSource.ServiceManager)
        }
    }

    private fun checkEffectFactoryWithRoot(): Boolean =
        runCatching {
            val serviceOut =
                RootShell
                    .exec("service list | grep -i IFactory", timeoutSec = 5L)
                    .inputStream
                    .bufferedReader()
                    .readText()
            serviceOut.contains(ViperRepository.AIDL_EFFECT_FACTORY_SERVICE, ignoreCase = true)
        }.getOrDefault(false)
}
