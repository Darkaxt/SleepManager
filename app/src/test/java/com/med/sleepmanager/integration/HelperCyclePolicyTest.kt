package com.med.sleepmanager.integration

import com.med.sleepmanager.protocol.HelperCyclePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class HelperCyclePolicyTest {
    @Test
    fun freshSleep_startsNewCycle() {
        assertEquals(
            HelperCyclePolicy.SleepDecision.START_NEW,
            HelperCyclePolicy.sleepDecision(false, 0L, 42L)
        )
    }

    @Test
    fun duplicateSleepForSameCycle_reportsAlreadySleeping() {
        assertEquals(
            HelperCyclePolicy.SleepDecision.ALREADY_SLEEPING,
            HelperCyclePolicy.sleepDecision(true, 42L, 42L)
        )
    }

    @Test
    fun legacySleepWithoutCycleId_keepsExistingCycleCompatible() {
        assertEquals(
            HelperCyclePolicy.SleepDecision.ALREADY_SLEEPING,
            HelperCyclePolicy.sleepDecision(true, 42L, 0L)
        )
    }

    @Test
    fun newerSleep_reconcilesStaleActiveCycle() {
        assertEquals(
            HelperCyclePolicy.SleepDecision.RECONCILE_STALE_ACTIVE,
            HelperCyclePolicy.sleepDecision(true, 42L, 43L)
        )
    }

    @Test
    fun olderSleep_isRejectedAgainstNewerActiveCycle() {
        assertEquals(
            HelperCyclePolicy.SleepDecision.CYCLE_MISMATCH,
            HelperCyclePolicy.sleepDecision(true, 43L, 42L)
        )
    }

    @Test
    fun activeMatchingRestore_restoresCurrentCycle() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.RESTORE_ACTIVE,
            HelperCyclePolicy.restoreDecision(true, 42L, 0L, 42L)
        )
    }

    @Test
    fun legacyRestoreWithoutCycleId_restoresActiveCycle() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.RESTORE_ACTIVE,
            HelperCyclePolicy.restoreDecision(true, 42L, 0L, 0L)
        )
    }

    @Test
    fun newerRestore_reconcilesStaleActiveCycle() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.RECONCILE_STALE_ACTIVE,
            HelperCyclePolicy.restoreDecision(true, 42L, 0L, 43L)
        )
    }

    @Test
    fun olderRestore_isRejectedAgainstNewerActiveCycle() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.CYCLE_MISMATCH,
            HelperCyclePolicy.restoreDecision(true, 43L, 0L, 42L)
        )
    }

    @Test
    fun duplicateRestoreForCompletedCycle_isIdempotent() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.ALREADY_RESTORED,
            HelperCyclePolicy.restoreDecision(false, 0L, 42L, 42L)
        )
    }

    @Test
    fun restoreWithoutMatchingCompletedCycle_reportsNoActiveCycle() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.NO_ACTIVE_CYCLE,
            HelperCyclePolicy.restoreDecision(false, 0L, 41L, 42L)
        )
    }

    @Test
    fun legacyRestoreWithNoActiveCycle_reportsNoActiveCycle() {
        assertEquals(
            HelperCyclePolicy.RestoreDecision.NO_ACTIVE_CYCLE,
            HelperCyclePolicy.restoreDecision(false, 0L, 42L, 0L)
        )
    }

    @Test
    fun bluetoothStillTurningOnAfterAWake_countsAsOn() {
        assertEquals(true, HelperCyclePolicy.bluetoothOnBeforeSleep(false, true, false, false))
        assertEquals(true, HelperCyclePolicy.bluetoothOnBeforeSleep(false, false, true, false))
        assertEquals(true, HelperCyclePolicy.bluetoothOnBeforeSleep(true, true, false, false))
    }

    @Test
    fun bluetoothTurnedOffByTheUserOrByAirplaneMode_staysOff() {
        assertEquals(false, HelperCyclePolicy.bluetoothOnBeforeSleep(false, false, false, false))
        assertEquals(false, HelperCyclePolicy.bluetoothOnBeforeSleep(false, true, true, true))
        assertEquals(true, HelperCyclePolicy.bluetoothOnBeforeSleep(true, true, false, true))
    }

    @Test
    fun bluetoothJustTurnedOn_lastsOnlyAFewSeconds() {
        assertEquals(true, HelperCyclePolicy.bluetoothJustTurnedOn(10_000L, 10_400L))
        assertEquals(false, HelperCyclePolicy.bluetoothJustTurnedOn(10_000L, 13_000L))
        assertEquals(false, HelperCyclePolicy.bluetoothJustTurnedOn(0L, 400L))
    }

    @Test
    fun wifiStillTurningOnAfterAWake_countsAsOn() {
        assertEquals(true, HelperCyclePolicy.wifiOnBeforeSleep(false, true, false, false))
        // Accepted, but Android still reports it as off.
        assertEquals(true, HelperCyclePolicy.wifiOnBeforeSleep(false, false, true, false))
        assertEquals(true, HelperCyclePolicy.wifiOnBeforeSleep(true, false, false, false))
    }

    @Test
    fun wifiRestoredFirst_isStillJustTurnedOnAfterTheRetryForBluetooth() {
        val first = HelperCyclePolicy.turnedOnAt(true, 0L, 10_000L)
        val afterRetry = HelperCyclePolicy.turnedOnAt(false, first, 11_000L)

        assertEquals(10_000L, afterRetry)
        assertEquals(true, HelperCyclePolicy.wifiJustTurnedOn(afterRetry, 12_999L))
        assertEquals(false, HelperCyclePolicy.wifiJustTurnedOn(afterRetry, 13_000L))
        // Bluetooth, which only the retry turned on, counts from the retry.
        val bluetooth =
            HelperCyclePolicy.turnedOnAt(
                true,
                HelperCyclePolicy.turnedOnAt(false, 0L, 10_000L),
                11_000L
            )
        assertEquals(true, HelperCyclePolicy.bluetoothJustTurnedOn(bluetooth, 13_999L))
    }

    @Test
    fun bluetoothRestoredFirst_isStillJustTurnedOnAfterTheRetryForWifi() {
        val first = HelperCyclePolicy.turnedOnAt(true, 0L, 10_000L)
        val afterRetry = HelperCyclePolicy.turnedOnAt(false, first, 11_000L)

        assertEquals(10_000L, afterRetry)
        assertEquals(true, HelperCyclePolicy.bluetoothJustTurnedOn(afterRetry, 12_999L))
        assertEquals(false, HelperCyclePolicy.bluetoothJustTurnedOn(afterRetry, 13_000L))
        val wifi =
            HelperCyclePolicy.turnedOnAt(
                true,
                HelperCyclePolicy.turnedOnAt(false, 0L, 10_000L),
                11_000L
            )
        assertEquals(true, HelperCyclePolicy.wifiJustTurnedOn(wifi, 13_999L))
    }

    @Test
    fun aRadioThatWasOffBeforeTheFirstSleep_isNeverJustTurnedOn() {
        val saved =
            HelperCyclePolicy.turnedOnAt(
                false,
                HelperCyclePolicy.turnedOnAt(false, 0L, 1_000L),
                2_000L
            )

        assertEquals(0L, saved)
        assertEquals(false, HelperCyclePolicy.wifiJustTurnedOn(saved, 2_100L))
        assertEquals(false, HelperCyclePolicy.bluetoothJustTurnedOn(saved, 2_100L))
    }

    @Test
    fun wifiThatWasOffBeforeTheFirstSleep_staysOff() {
        assertEquals(false, HelperCyclePolicy.wifiJustTurnedOn(0L, 400L))
        assertEquals(false, HelperCyclePolicy.wifiOnBeforeSleep(false, false, false, false))
    }

    @Test
    fun wifiInAirplaneMode_countsOnlyAsReported() {
        assertEquals(false, HelperCyclePolicy.wifiOnBeforeSleep(false, false, true, true))
        assertEquals(true, HelperCyclePolicy.wifiOnBeforeSleep(false, true, false, true))
        assertEquals(true, HelperCyclePolicy.wifiOnBeforeSleep(true, false, false, true))
    }

    @Test
    fun wifiJustTurnedOn_lastsOnlyAFewSeconds() {
        assertEquals(true, HelperCyclePolicy.wifiJustTurnedOn(10_000L, 10_000L))
        assertEquals(true, HelperCyclePolicy.wifiJustTurnedOn(10_000L, 12_999L))
        assertEquals(false, HelperCyclePolicy.wifiJustTurnedOn(10_000L, 13_000L))
        assertEquals(false, HelperCyclePolicy.wifiJustTurnedOn(900_000L, 5_000L))
    }

    @Test
    fun bluetoothTurnedOnBeforeARestartOfTheDevice_doesNotCount() {
        assertEquals(false, HelperCyclePolicy.bluetoothJustTurnedOn(900_000L, 5_000L))
    }
}
