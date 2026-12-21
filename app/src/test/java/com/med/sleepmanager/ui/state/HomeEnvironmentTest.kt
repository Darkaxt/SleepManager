package com.med.sleepmanager.ui.state

import com.med.sleepmanager.integration.HelperWifiControlAccess
import com.med.sleepmanager.update.HelperUpdateInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The radio readiness rules used to be computed inline in the Home
 * composable. They now live on [HomeEnvironment]; these tests pin the exact
 * same truth table.
 */
class HomeEnvironmentTest {
    private val base = HomeEnvironment(
        setupComplete = true,
        directRadioAvailable = false,
        helperInstalled = false,
        helperBatteryUnrestricted = true,
        helperWifiControlAccess = null,
        helperVersion = null,
        syncthingTargets = emptyList(),
        selectedSyncthingTarget = null,
        tailscaleInstalled = false,
        tailscaleVersion = null,
        raOfflineProxyInstalled = false,
        raOfflineProxyVersion = null,
        raOfflineProxyProviderAvailable = false,
        raOfflineProxyControlPermission = false,
        raOfflineProxyRuntimePermissionSupported = false,
        raOfflineProxyBatteryUnrestricted = false,
        closedLidProtectionSupported = false,
        closedLidPowerSupported = false,
        closedLidAdminActive = false,
        restoreProblem = null,
        availableUpdate = null,
        cachedHelperUpdate = null,
        updateNotificationsAllowed = true
    )

    private fun wifiAccess(allowed: Boolean?) =
        HelperWifiControlAccess(
            permissionGranted = allowed == true,
            appOpMode = null,
            appOpModeName = "test",
            effectivelyAllowed = allowed
        )

    @Test fun directRadioControlMakesBothRadiosReady() {
        val env = base.copy(directRadioAvailable = true)
        assertTrue(env.radioBackendAvailable)
        assertTrue(env.wifiControlReady)
        assertTrue(env.bluetoothControlReady)
    }

    @Test fun noBackendMeansNothingIsReady() {
        assertFalse(base.radioBackendAvailable)
        assertFalse(base.wifiControlReady)
        assertFalse(base.bluetoothControlReady)
    }

    @Test fun helperNeedsUnrestrictedBatteryForBothRadios() {
        val env = base.copy(helperInstalled = true, helperBatteryUnrestricted = false)
        assertTrue(env.radioBackendAvailable)
        assertFalse(env.wifiControlReady)
        assertFalse(env.bluetoothControlReady)
    }

    @Test fun helperWifiNeedsTheWifiControlAppOpUnlessUnknown() {
        val ready = base.copy(helperInstalled = true, helperBatteryUnrestricted = true)

        assertTrue(ready.copy(helperWifiControlAccess = null).wifiControlReady)
        assertTrue(ready.copy(helperWifiControlAccess = wifiAccess(null)).wifiControlReady)
        assertTrue(ready.copy(helperWifiControlAccess = wifiAccess(true)).wifiControlReady)

        val denied = ready.copy(helperWifiControlAccess = wifiAccess(false))
        assertFalse(denied.wifiControlReady)
        // Bluetooth does not depend on the Wi-Fi app-op.
        assertTrue(denied.bluetoothControlReady)
    }

    @Test fun helperUpdateIsHiddenWhenDirectControlIsAvailable() {
        val update = HelperUpdateInfo(
            versionName = "1.1.8",
            versionCode = 1122,
            releaseUrl = "https://example.invalid/release",
            apkUrl = null,
            sha256 = null
        )
        assertSame(update, base.copy(cachedHelperUpdate = update).availableHelperUpdate)
        assertNull(
            base.copy(cachedHelperUpdate = update, directRadioAvailable = true)
                .availableHelperUpdate
        )
    }

    @Test fun equalScansCompareEqualSoComposeCanSkip() {
        assertEquals(base, base.copy())
        assertNotEquals(base, base.copy(helperInstalled = true))
    }
}
