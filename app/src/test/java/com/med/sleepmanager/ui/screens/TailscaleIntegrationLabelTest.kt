package com.med.sleepmanager.ui.screens

import com.med.sleepmanager.integration.TailscaleTargetPolicy
import com.med.sleepmanager.ui.state.HomeEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TailscaleIntegrationLabelTest {
    private val sharedFallback = "Tailscale / TailDNS"

    private fun environmentWithTailscale(
        installed: Boolean,
        displayName: String?
    ) = HomeEnvironment(
        setupComplete = true,
        directRadioAvailable = false,
        helperInstalled = false,
        helperBatteryUnrestricted = true,
        helperWifiControlAccess = null,
        helperVersion = null,
        syncthingTargets = emptyList(),
        selectedSyncthingTarget = null,
        tailscaleInstalled = installed,
        tailscaleDisplayName = displayName,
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

    private fun selectedDisplayName(
        installedPackages: Set<String>,
        labels: Map<String, String?>
    ): String? {
        val openTarget = TailscaleTargetPolicy.selectPreferredInstalledPackage(installedPackages)
            ?: return null
        return TailscaleTargetPolicy.displayName(openTarget, labels[openTarget])
    }

    @Test
    fun officialClientOnly_showsOfficialLabel() {
        val installed = setOf(TailscaleTargetPolicy.OFFICIAL_PACKAGE)
        val labels = mapOf(TailscaleTargetPolicy.OFFICIAL_PACKAGE to "Tailscale")
        val displayName = selectedDisplayName(installed, labels)
        val env = environmentWithTailscale(installed = true, displayName = displayName)

        assertEquals("Tailscale", tailscaleIntegrationLabel(env, sharedFallback))
    }

    @Test
    fun tailDOnly_showsTailDLabel() {
        val installed = setOf(TailscaleTargetPolicy.TAILDNS_PACKAGE)
        val labels = mapOf(TailscaleTargetPolicy.TAILDNS_PACKAGE to "TailD")
        val displayName = selectedDisplayName(installed, labels)
        val env = environmentWithTailscale(installed = true, displayName = displayName)

        assertEquals("TailD", tailscaleIntegrationLabel(env, sharedFallback))
    }

    @Test
    fun bothInstalled_showsLabelOfOpenTarget() {
        val installed = setOf(
            TailscaleTargetPolicy.OFFICIAL_PACKAGE,
            TailscaleTargetPolicy.TAILDNS_PACKAGE
        )
        val labels = mapOf(
            TailscaleTargetPolicy.OFFICIAL_PACKAGE to "Tailscale",
            TailscaleTargetPolicy.TAILDNS_PACKAGE to "TailD"
        )
        val openTarget = TailscaleTargetPolicy.selectPreferredInstalledPackage(installed)
        val displayName = selectedDisplayName(installed, labels)
        val env = environmentWithTailscale(installed = true, displayName = displayName)

        assertEquals(TailscaleTargetPolicy.TAILDNS_PACKAGE, openTarget)
        assertEquals("TailD", tailscaleIntegrationLabel(env, sharedFallback))
    }

    @Test
    fun supportCaption_showsNextToAnInstalledNameOnly() {
        assertEquals(sharedFallback, supportCaption("Tailscale", sharedFallback))
        assertEquals(sharedFallback, supportCaption("TailD", sharedFallback))
        assertNull(supportCaption(sharedFallback, sharedFallback))
    }

    @Test
    fun missingOrBlankDisplayName_fallsBackToSharedSupportWording() {
        val nullEnv = environmentWithTailscale(installed = true, displayName = null)
        val blankEnv = environmentWithTailscale(installed = true, displayName = "   ")

        assertEquals(sharedFallback, tailscaleIntegrationLabel(nullEnv, sharedFallback))
        assertEquals(sharedFallback, tailscaleIntegrationLabel(blankEnv, sharedFallback))
    }
}
