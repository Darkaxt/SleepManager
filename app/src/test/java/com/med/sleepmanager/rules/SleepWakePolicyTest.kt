package com.med.sleepmanager.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepWakePolicyTest {
    @Test
    fun closedLidFalseWake_doesNotCancelGraceOrRestore() {
        val decision =
            SleepWakePolicy.onScreenOn(
                closedLidProtectionEnabled = true,
                lidClosed = true,
                sleepDelayPending = true
            )

        assertTrue(decision.suppressWake)
        assertTrue(decision.requestClosedLidLock)
        assertFalse(decision.cancelSleepDelay)
        assertFalse(decision.restoreNormalWake)
    }

    @Test
    fun realWakeWithOpenLid_cancelsGraceAndRestores() {
        val decision =
            SleepWakePolicy.onScreenOn(
                closedLidProtectionEnabled = true,
                lidClosed = false,
                sleepDelayPending = true
            )

        assertFalse(decision.suppressWake)
        assertFalse(decision.requestClosedLidLock)
        assertTrue(decision.cancelSleepDelay)
        assertTrue(decision.restoreNormalWake)
    }

    @Test
    fun closedLidFalseWake_isSuppressedEvenWithoutGrace() {
        val decision =
            SleepWakePolicy.onScreenOn(
                closedLidProtectionEnabled = true,
                lidClosed = true,
                sleepDelayPending = false
            )

        assertTrue(decision.suppressWake)
        assertFalse(decision.cancelSleepDelay)
        assertFalse(decision.restoreNormalWake)
    }


    @Test
    fun falseWakeWithExistingCycle_preservesSleepTransactionForResleep() {
        assertTrue(
            SleepWakePolicy.shouldPreserveSleepTransactionOnFalseWake(
                suppressWake = true,
                sleepDelayPending = false,
                cycleActive = true,
                actionsApplied = true,
                stopWaitPending = false
            )
        )
    }

    @Test
    fun falseWakeDuringGrace_preservesPendingSleepWorkForResleep() {
        assertTrue(
            SleepWakePolicy.shouldPreserveSleepTransactionOnFalseWake(
                suppressWake = true,
                sleepDelayPending = true,
                cycleActive = false,
                actionsApplied = false,
                stopWaitPending = false
            )
        )
    }

    @Test
    fun suppressedWakeWithoutSleepWork_doesNotSkipFutureFreshSleep() {
        assertFalse(
            SleepWakePolicy.shouldPreserveSleepTransactionOnFalseWake(
                suppressWake = true,
                sleepDelayPending = false,
                cycleActive = false,
                actionsApplied = false,
                stopWaitPending = false
            )
        )
    }

    @Test
    fun batterySaverAlone_waitsForSyncthingStop() {
        assertTrue(
            SleepWakePolicy.shouldWaitForManagedStopsBeforeDisruptiveSleepAction(
                wifiManaged = false,
                radioControlAvailable = false,
                batterySaverWillEnable = true,
                syncthingStopRequested = true
            )
        )
    }

    @Test
    fun batterySaverWithoutManagedStop_doesNotWait() {
        assertFalse(
            SleepWakePolicy.shouldWaitForManagedStopsBeforeDisruptiveSleepAction(
                wifiManaged = true,
                radioControlAvailable = true,
                batterySaverWillEnable = true,
                syncthingStopRequested = false
            )
        )
    }

    @Test
    fun wifiWithRadioControl_keepsExistingStopGate() {
        assertTrue(
            SleepWakePolicy.shouldWaitForManagedStopsBeforeDisruptiveSleepAction(
                wifiManaged = true,
                radioControlAvailable = true,
                batterySaverWillEnable = false,
                syncthingStopRequested = true
            )
        )
    }

    @Test
    fun wifiWithoutRadioControl_doesNotPretendItCanDisruptNetworking() {
        assertFalse(
            SleepWakePolicy.shouldWaitForManagedStopsBeforeDisruptiveSleepAction(
                wifiManaged = true,
                radioControlAvailable = false,
                batterySaverWillEnable = false,
                syncthingStopRequested = true
            )
        )
    }

    @Test
    fun bluetoothOnly_doesNotCreateSyncStopGate() {
        assertFalse(
            SleepWakePolicy.shouldWaitForManagedStopsBeforeDisruptiveSleepAction(
                wifiManaged = false,
                radioControlAvailable = true,
                batterySaverWillEnable = false,
                syncthingStopRequested = true
            )
        )
    }

    @Test
    fun pendingPostStopActions_preserveFreshSleepTransaction() {
        assertFalse(
            SleepWakePolicy.shouldCompleteSleepCycleAfterFreshActions(
                postStopActionsPending = true
            )
        )
        assertTrue(
            SleepWakePolicy.shouldCompleteSleepCycleAfterFreshActions(
                postStopActionsPending = false
            )
        )
    }

    @Test
    fun batterySaver_waitsForPendingTailscaleDisconnectVerification() {
        assertTrue(
            SleepWakePolicy.shouldWaitForTailscaleBeforeDisruptiveSleepAction(
                radioControlAvailable = false,
                batterySaverWillEnable = true,
                tailscaleVerificationPending = true
            )
        )
    }

    @Test
    fun closedLidFalseWake_isStillEffectivelySleeping() {
        assertTrue(
            SleepWakePolicy.isSuppressedClosedLidFalseWake(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = true,
                bypassClosedLidProtection = false
            )
        )
        assertTrue(
            SleepWakePolicy.isEffectivelySleeping(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = true,
                bypassClosedLidProtection = false
            )
        )
        assertFalse(
            SleepWakePolicy.isRealWake(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = true,
                bypassClosedLidProtection = false
            )
        )
    }

    @Test
    fun dockedClosedLidWake_isARealWake() {
        assertFalse(
            SleepWakePolicy.isSuppressedClosedLidFalseWake(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = true,
                bypassClosedLidProtection = true
            )
        )
        assertFalse(
            SleepWakePolicy.isEffectivelySleeping(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = true,
                bypassClosedLidProtection = true
            )
        )
        assertTrue(
            SleepWakePolicy.isRealWake(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = true,
                bypassClosedLidProtection = true
            )
        )
    }

    @Test
    fun openLidInteractiveState_isARealWake() {
        assertTrue(
            SleepWakePolicy.isRealWake(
                interactive = true,
                closedLidProtectionEnabled = true,
                lidClosed = false,
                bypassClosedLidProtection = false
            )
        )
    }

    @Test
    fun helperRestoreAfterNewScreenOff_resumesSleep() {
        assertTrue(resume())
        assertFalse(resume(screenOffSinceWake = false))
        assertFalse(resume(effectivelySleeping = false))
        assertFalse(resume(enabled = false))
        assertFalse(resume(disableRestoreRequested = true))
    }

    private fun resume(
        screenOffSinceWake: Boolean = true,
        effectivelySleeping: Boolean = true,
        enabled: Boolean = true,
        disableRestoreRequested: Boolean = false
    ) = SleepWakePolicy.shouldResumeSleep(
        screenOffSinceWake = screenOffSinceWake,
        effectivelySleeping = effectivelySleeping,
        enabled = enabled,
        disableRestoreRequested = disableRestoreRequested
    )

    private fun startsNewSleep(
        cycleActive: Boolean = true,
        wakeStarted: Boolean = true,
        directRadiosPending: Boolean = false,
        helperRestorePending: Boolean = false,
        helperUsedAgain: Boolean = false
    ) = SleepWakePolicy.startsNewSleep(
        cycleActive = cycleActive,
        wakeStarted = wakeStarted,
        directRadiosPending = directRadiosPending,
        helperRestorePending = helperRestorePending,
        helperUsedAgain = helperUsedAgain
    )

    @Test
    fun appStillBeingRestored_doesNotPreventTheNextSleep() {
        assertTrue(startsNewSleep())
        assertTrue(startsNewSleep(cycleActive = false, wakeStarted = false))
    }

    @Test
    fun serviceRestartedDuringSleep_keepsItsCycle() {
        assertFalse(startsNewSleep(wakeStarted = false))
        assertFalse(startsNewSleep(wakeStarted = false, helperUsedAgain = true))
    }

    @Test
    fun radiosStillOff_keepTheCycleThatKnowsTheirPreviousState() {
        assertFalse(startsNewSleep(directRadiosPending = true))
        assertFalse(startsNewSleep(helperRestorePending = true))
        assertTrue(startsNewSleep(helperRestorePending = true, helperUsedAgain = true))
    }
}
