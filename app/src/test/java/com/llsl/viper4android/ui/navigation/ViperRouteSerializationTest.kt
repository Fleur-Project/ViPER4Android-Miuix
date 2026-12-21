package com.llsl.viper4android.ui.navigation

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ViperRouteSerializationTest {
    private val json = Json

    @Test
    fun allViperRoutesRoundTripCleanly() {
        val routes =
            listOf(
                ViperRoute.Home,
                ViperRoute.DeviceDetail(deviceId = "bt:AA:BB:CC"),
                ViperRoute.PresetDetail(presetId = 42L),
                ViperRoute.PresetCompare(presetId = 42L),
                ViperRoute.PresetImportReview,
                ViperRoute.CloudPresets,
                ViperRoute.AudioAssets,
                ViperRoute.AppFilter,
                ViperRoute.About,
                ViperRoute.DebugLog,
                ViperRoute.EqEditor(bandCount = 15),
                ViperRoute.FirstRunSetup,
                ViperRoute.Setup,
            )

        routes.forEach { route ->
            val encoded = json.encodeToString(ViperRoute.serializer(), route)
            val decoded = json.decodeFromString(ViperRoute.serializer(), encoded)
            assertEquals(route, decoded)
        }
    }
}
