package com.llsl.viper4android.ui.screens.setup

import com.llsl.viper4android.ui.screens.main.DriverStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSetupStateTest {
    @Test
    fun perAppAccessRequiresSystemPrivilegeOrRoot() {
        assertFalse(AppSetupState(isSystemPrivileged = false, rootAvailable = false).hasPerAppAccess)
        assertFalse(AppSetupState(isSystemPrivileged = false, rootAvailable = null).hasPerAppAccess)
        assertTrue(AppSetupState(isSystemPrivileged = true, rootAvailable = false).hasPerAppAccess)
        assertTrue(AppSetupState(isSystemPrivileged = false, rootAvailable = true).hasPerAppAccess)
    }

    @Test
    fun processingModeReadyWhenGlobalOrPrivileged() {
        assertTrue(AppSetupState(globalModeEnabled = true, rootAvailable = false).processingModeReady)
        assertTrue(AppSetupState(globalModeEnabled = false, rootAvailable = true).processingModeReady)
        assertFalse(AppSetupState(globalModeEnabled = false, rootAvailable = false).processingModeReady)
    }

    @Test
    fun missingPrerequisiteFlagsDriverAndUnprivilegedPerAppMode() {
        assertFalse(
            AppSetupState(
                driverStatus = DriverStatus(installed = false, probed = false),
                globalModeEnabled = true,
            ).hasMissingPrerequisite,
        )
        assertTrue(
            AppSetupState(
                driverStatus = DriverStatus(installed = false, probed = true),
                globalModeEnabled = true,
            ).hasMissingPrerequisite,
        )
        assertFalse(
            AppSetupState(
                driverStatus = DriverStatus(installed = true),
                globalModeEnabled = false,
                checkingRoot = true,
                rootAvailable = null,
            ).hasMissingPrerequisite,
        )
        assertTrue(
            AppSetupState(
                driverStatus = DriverStatus(installed = true),
                globalModeEnabled = false,
                checkingRoot = false,
                rootAvailable = false,
            ).hasMissingPrerequisite,
        )
        assertFalse(
            AppSetupState(
                driverStatus = DriverStatus(installed = true),
                globalModeEnabled = true,
                checkingRoot = false,
                rootAvailable = false,
            ).hasMissingPrerequisite,
        )
    }
}
