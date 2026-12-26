package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySaverPolicyTest {
    @Test
    fun sleepEnable_requiresManagedSupportedUnownedAndCurrentlyOff() {
        assertTrue(
            BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = true,
                controlSupported = true,
                owned = false,
                currentlyEnabled = false,
                externalPowerConnected = false
            )
        )
        assertFalse(
            BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = false,
                controlSupported = true,
                owned = false,
                currentlyEnabled = false
            )
        )
        assertFalse(
            BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = true,
                controlSupported = false,
                owned = false,
                currentlyEnabled = false
            )
        )
        assertFalse(
            BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = true,
                controlSupported = true,
                owned = true,
                currentlyEnabled = false
            )
        )
        assertFalse(
            BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = true,
                controlSupported = true,
                owned = false,
                currentlyEnabled = true
            )
        )
    }


    @Test
    fun sleepEnable_isSkippedWhileExternalPowerIsConnected() {
        assertFalse(
            BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = true,
                controlSupported = true,
                owned = false,
                currentlyEnabled = false,
                externalPowerConnected = true
            )
        )
    }

    @Test
    fun powerDisconnectDuringSleep_enablesManagedBatterySaver() {
        assertEquals(
            BatterySaverPowerEventDecision.ENABLE_SLEEP_STATE,
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = true,
                externalPowerConnected = false,
                deferredForExternalPower = true,
                owned = false,
                previous = false,
                currentlyEnabled = false
            )
        )
    }


    @Test
    fun transientDisconnectThatStillReportsExternalPower_doesNothing() {
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = true,
                externalPowerConnected = true,
                deferredForExternalPower = true,
                owned = false,
                previous = false,
                currentlyEnabled = false
            )
        )
    }

    @Test
    fun unplugWithoutDeferredSleepAction_doesNothing() {
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = true,
                externalPowerConnected = false,
                deferredForExternalPower = false,
                owned = false,
                previous = false,
                currentlyEnabled = false
            )
        )
    }

    @Test
    fun powerReconnectDuringSleep_restoresOwnedBatterySaver() {
        assertEquals(
            BatterySaverPowerEventDecision.RESTORE_PREVIOUS,
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = true,
                externalPowerConnected = true,
                deferredForExternalPower = false,
                owned = true,
                previous = false,
                currentlyEnabled = true
            )
        )
        assertEquals(
            BatterySaverPowerEventDecision.RESTORE_PREVIOUS,
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = true,
                externalPowerConnected = true,
                deferredForExternalPower = false,
                owned = true,
                previous = false,
                currentlyEnabled = false
            )
        )
    }

    @Test
    fun powerChangesWhileAwake_doNotChangeBatterySaver() {
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = false,
                externalPowerConnected = false,
                deferredForExternalPower = true,
                owned = false,
                previous = false,
                currentlyEnabled = false
            )
        )
    }

    @Test
    fun restoreDecision_preservesOwnershipSemantics() {
        assertEquals(
            BatterySaverRestoreDecision.NOTHING_TO_RESTORE,
            BatterySaverPolicy.restoreDecision(
                owned = false,
                previous = false,
                current = true
            )
        )
        assertEquals(
            BatterySaverRestoreDecision.CLEAR_OWNERSHIP,
            BatterySaverPolicy.restoreDecision(
                owned = true,
                previous = false,
                current = false
            )
        )
        assertEquals(
            BatterySaverRestoreDecision.RESTORE_PREVIOUS,
            BatterySaverPolicy.restoreDecision(
                owned = true,
                previous = false,
                current = true
            )
        )
    }

    @Test
    fun recoveryDecision_restoresOnRealWakeBeforeSleepStateChecks() {
        assertEquals(
            BatterySaverRecoveryDecision.RESTORE_PREVIOUS,
            BatterySaverPolicy.recoveryDecision(
                owned = true,
                realWake = true,
                effectivelySleeping = null,
                previous = false,
                manageEnabled = null,
                currentlyEnabled = null
            )
        )
    }

    @Test
    fun recoveryDecision_reappliesOnlyForManagedOwnedSleepingState() {
        assertEquals(
            BatterySaverRecoveryDecision.REAPPLY_SLEEP_STATE,
            BatterySaverPolicy.recoveryDecision(
                owned = true,
                realWake = false,
                effectivelySleeping = true,
                previous = false,
                manageEnabled = true,
                currentlyEnabled = false
            )
        )

        assertEquals(
            BatterySaverRecoveryDecision.REAPPLY_SLEEP_STATE,
            BatterySaverPolicy.recoveryDecision(
                owned = true,
                realWake = false,
                effectivelySleeping = true,
                previous = false,
                manageEnabled = true,
                currentlyEnabled = true
            )
        )

        assertEquals(
            BatterySaverRecoveryDecision.NOTHING,
            BatterySaverPolicy.recoveryDecision(
                owned = true,
                realWake = false,
                effectivelySleeping = false,
                previous = false,
                manageEnabled = null,
                currentlyEnabled = null
            )
        )
    }

    /** Android's part: a paused sticky Battery Saver returns on unplug. */
    private class FakeDevice(
        var enabled: Boolean,
        var sticky: Boolean,
        var stickyWritable: Boolean = true,
        var modeWritable: Boolean = true
    ) {
        var plugged = false

        fun plug() {
            plugged = true
            enabled = false
        }

        fun unplug() {
            plugged = false
            if (sticky) enabled = true
        }

        fun restore(previous: Boolean = false): Boolean =
            BatterySaverPolicy.restore(
                previous = previous,
                clearSticky = {
                    if (stickyWritable) sticky = false
                    BatterySaverPolicy.isStickyCleared(if (sticky) "1" else "0")
                },
                isEnabled = { enabled },
                setEnabled = {
                    if (modeWritable) enabled = it
                    enabled == it
                }
            )
    }

    @Test
    fun restore_keepsClaimWhilePausedModeCouldReturn_unplugAfterWake() {
        val device = FakeDevice(enabled = true, sticky = true, stickyWritable = false)
        device.plug()
        assertFalse(device.restore())

        device.unplug()
        assertTrue(device.enabled)
        device.stickyWritable = true
        assertTrue(device.restore())
        assertFalse(device.enabled)
        assertFalse(device.sticky)
    }

    @Test
    fun restore_keepsClaimWhilePausedModeCouldReturn_unplugBeforeWake() {
        val device = FakeDevice(enabled = true, sticky = true, stickyWritable = false)
        device.plug()
        assertFalse(device.restore())
        device.unplug()

        // Wake: the mode is turned off although the flag still fails.
        assertFalse(device.restore())
        assertFalse(device.enabled)

        device.stickyWritable = true
        assertTrue(device.restore())
        device.plug()
        device.unplug()
        assertFalse(device.enabled)
    }

    @Test
    fun restore_releasesPausedModeOnceFlagIsConfirmedClear() {
        val device = FakeDevice(enabled = true, sticky = true)
        device.plug()
        assertTrue(device.restore())
        device.unplug()
        assertFalse(device.enabled)
    }

    @Test
    fun restore_failsWhenModeStaysOn() {
        assertFalse(
            FakeDevice(enabled = true, sticky = false, modeWritable = false).restore()
        )
    }

    @Test
    fun restore_leavesStickyFlagAloneWhenUserHadBatterySaverOn() {
        val device = FakeDevice(enabled = true, sticky = true)
        assertTrue(device.restore(previous = true))
        assertTrue(device.enabled)
        assertTrue(device.sticky)
    }

    @Test
    fun stickyFlag_isClearedOnlyWhenReadBackSaysSo() {
        assertTrue(BatterySaverPolicy.isStickyCleared("0\n"))
        assertTrue(BatterySaverPolicy.isStickyCleared("null"))
        assertFalse(BatterySaverPolicy.isStickyCleared("1"))
        assertFalse(BatterySaverPolicy.isStickyCleared(""))
        assertFalse(BatterySaverPolicy.isStickyCleared(null))
        assertFalse(BatterySaverPolicy.isStickyCleared("Permission denied"))
    }

    @Test
    fun powerDisconnectDuringSleep_continuesPausedClaim() {
        assertPausedClaimContinues(deferred = true)
    }

    @Test
    fun powerDisconnectDuringSleep_continuesPausedClaimAfterCapabilityMissOnPlug() {
        fun decide(plugged: Boolean, supported: Boolean, manage: Boolean = true) =
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = manage,
                controlSupported = supported,
                effectivelySleeping = true,
                externalPowerConnected = plugged,
                deferredForExternalPower = false,
                owned = true,
                previous = false,
                currentlyEnabled = false
            )
        // The plug-in event could not read the capability: nothing is recorded.
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            decide(plugged = true, supported = false)
        )
        assertEquals(
            BatterySaverPowerEventDecision.ENABLE_SLEEP_STATE,
            decide(plugged = false, supported = true)
        )
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            decide(plugged = false, supported = false)
        )
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            decide(plugged = false, supported = true, manage = false)
        )
        assertPausedClaimContinues(deferred = false)
    }

    private fun assertPausedClaimContinues(deferred: Boolean) {
        fun decide(previous: Boolean, currentlyEnabled: Boolean) =
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = true,
                controlSupported = true,
                effectivelySleeping = true,
                externalPowerConnected = false,
                deferredForExternalPower = deferred,
                owned = true,
                previous = previous,
                currentlyEnabled = currentlyEnabled
            )
        assertEquals(
            BatterySaverPowerEventDecision.ENABLE_SLEEP_STATE,
            decide(previous = false, currentlyEnabled = false)
        )
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            decide(previous = false, currentlyEnabled = true)
        )
        assertEquals(
            BatterySaverPowerEventDecision.NOTHING,
            decide(previous = true, currentlyEnabled = false)
        )
    }
}
