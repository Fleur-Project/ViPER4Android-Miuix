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
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return@withContext DriverHalInfo(useAidl = false, source = HalProbeSource.ApiBaseline)
            }
            if (ViperRepository.hasAidlEffectFactoryService()) {
                return@withContext DriverHalInfo(useAidl = true, source = HalProbeSource.ServiceManager)
            }
            if (rootAvailable == true) {
                val rootDetected = checkWithRoot()
                if (rootDetected) {
                    return@withContext DriverHalInfo(useAidl = true, source = HalProbeSource.RootShell)
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    return@withContext DriverHalInfo(useAidl = false, source = HalProbeSource.RootShell)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                DriverHalInfo(useAidl = true, source = HalProbeSource.ApiBaseline)
            } else {
                DriverHalInfo(useAidl = false, source = HalProbeSource.ServiceManager)
            }
        }

    private fun checkWithRoot(): Boolean =
        runCatching {
            val serviceOut =
                RootShell
                    .exec("service list | grep -i IFactory", timeoutSec = 5L)
                    .inputStream
                    .bufferedReader()
                    .readText()
            if (serviceOut.contains("IFactory", ignoreCase = true)) {
                return@runCatching true
            }
            val psOut =
                RootShell
                    .exec("ps -A | grep 'audio.*aidl'", timeoutSec = 5L)
                    .inputStream
                    .bufferedReader()
                    .readText()
            psOut.contains("aidl", ignoreCase = true)
        }.getOrDefault(false)
}
