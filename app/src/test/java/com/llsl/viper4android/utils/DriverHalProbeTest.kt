package com.llsl.viper4android.utils

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriverHalProbeTest {
    @Test
    fun upgradedAndroid15LegacyDeviceWithoutIFactoryStaysLegacy() {
        val result =
            DriverHalProbe.evaluate(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                serviceManagerHasIFactory = false,
                rootHasIFactory = false,
            )
        assertFalse(result.useAidl)
        assertEquals(HalProbeSource.RootShell, result.source)
    }

    @Test
    fun android15WithServiceManagerIFactoryUsesAidl() {
        val result =
            DriverHalProbe.evaluate(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                serviceManagerHasIFactory = true,
                rootHasIFactory = null,
            )
        assertTrue(result.useAidl)
        assertEquals(HalProbeSource.ServiceManager, result.source)
    }

    @Test
    fun android15WithRootVerifiedIFactoryUsesAidl() {
        val result =
            DriverHalProbe.evaluate(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                serviceManagerHasIFactory = false,
                rootHasIFactory = true,
            )
        assertTrue(result.useAidl)
        assertEquals(HalProbeSource.RootShell, result.source)
    }

    @Test
    fun android14DeviceRemainsLegacy() {
        val result =
            DriverHalProbe.evaluate(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                serviceManagerHasIFactory = false,
                rootHasIFactory = false,
            )
        assertFalse(result.useAidl)
    }
}
