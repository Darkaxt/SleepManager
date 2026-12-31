package com.med.sleepmanager.data

import com.med.sleepmanager.FakeContext
import com.med.sleepmanager.integration.TailscaleTargetPolicy
import com.med.sleepmanager.integration.TailscaleTransactionToken
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.connector.TailscaleConnector
import com.med.sleepmanager.rules.HelperResultCorrelation
import com.med.sleepmanager.rules.HelperResultPolicy
import com.med.sleepmanager.rules.SleepWakePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A new sleep begins while the previous wake still restores. */
class SleepCycleStoreTest {
    private val context = FakeContext()
    private val tailDnsToken =
        TailscaleTransactionToken.restore(TailscaleTargetPolicy.TAILDNS_PACKAGE)
    private val officialToken =
        TailscaleTransactionToken.restore(TailscaleTargetPolicy.OFFICIAL_PACKAGE)
    private val syncthingToken = "confirmed:com.github.catfriend1.syncthingfork"

    private fun begin(helper: Boolean = true) =
        SleepCycleStore.begin(
            context = context,
            helperExpected = helper,
            wifiManaged = true,
            bluetoothManaged = true
        )

    private fun current() = SleepCycleStore.current(context)

    private fun token(connectorId: String) =
        SleepCycleStore.connectorChange(context, connectorId)?.restoreToken

    private fun correlate(resultCycleId: Long, restore: Boolean) =
        current().let {
            HelperResultPolicy.correlate(resultCycleId, it.active, it.helperAnswerCycleId(restore))
        }

    /** A sleep the Helper took part in, then a wake that asked it to restore. */
    private fun sleepAndWakeWithoutAnswer(): SleepCycleStore.Snapshot {
        val first = begin()
        SleepCycleStore.markHelperSleepRequested(context)
        SleepCycleStore.markWakeStarted(context)
        SleepCycleStore.setHelperRestoreOutstanding(context, true)
        return first
    }

    @Test
    fun aNewSleepKeepsEveryRestoreTokenAsItWas() {
        listOf(tailDnsToken, officialToken).forEach { tailscaleToken ->
            begin()
            SleepCycleStore.recordConnectorChange(context, SyncthingConnector.id, syncthingToken)
            SleepCycleStore.recordConnectorChange(context, TailscaleConnector.id, tailscaleToken)
            SleepCycleStore.markWakeStarted(context)
            SleepCycleStore.markHelperRestored(context)
            assertFalse(SleepCycleStore.completeIfRestored(context))

            val second = begin()

            assertFalse(second.wakeStarted)
            assertFalse(second.helperSleepRequested)
            assertEquals(syncthingToken, token(SyncthingConnector.id))
            assertEquals(tailscaleToken, token(TailscaleConnector.id))
        }
    }

    @Test
    fun anAppRestoredBeforeTheNewSleepIsNotCarriedOver() {
        begin()
        SleepCycleStore.recordConnectorChange(context, SyncthingConnector.id, syncthingToken)
        SleepCycleStore.recordConnectorChange(context, TailscaleConnector.id, tailDnsToken)
        SleepCycleStore.clearConnectorChange(context, TailscaleConnector.id)

        begin()

        assertEquals(syncthingToken, token(SyncthingConnector.id))
        assertNull(token(TailscaleConnector.id))
    }

    @Test
    fun everySleepHasAHigherId() {
        val ids = (1..3).map { begin().cycleId }.toMutableList()
        SleepCycleStore.clear(context)
        ids += begin().cycleId
        assertEquals(ids.sorted().distinct(), ids)
    }

    @Test
    fun aClockSetBackStillGivesAHigherId() {
        val before = current().copy(cycleId = 5_000L, helperCycleId = 7_000L)
        assertEquals(7_001L, SleepCycleStore.nextCycleId(1_000L, before, 0L))
        assertEquals(9_001L, SleepCycleStore.nextCycleId(1_000L, before, 9_000L))
        assertEquals(20_000L, SleepCycleStore.nextCycleId(20_000L, before, 9_000L))
    }

    @Test
    fun radiosTheHelperStillOwesAreWhatTheNextWakeRestores() {
        val first = sleepAndWakeWithoutAnswer()
        assertTrue(current().helperRestoreOutstanding)

        val second = begin()

        assertEquals(first.cycleId, second.owedHelperCycleId)
        assertFalse(second.helperRestoreOutstanding)
        assertTrue(second.helperRestoreNeeded)
        assertEquals(first.cycleId, second.helperRestoreCycleId)

        // Asking for the new sleep makes the Helper settle the old one.
        SleepCycleStore.markHelperSleepRequested(context)
        assertEquals(second.cycleId, current().helperRestoreCycleId)
    }

    @Test
    fun aSleepWithoutRadiosStillRestoresWhatTheHelperOwes() {
        val first = sleepAndWakeWithoutAnswer()
        val second = begin(helper = false)

        assertTrue(second.helperRestoreNeeded)
        assertEquals(first.cycleId, second.helperRestoreCycleId)
        SleepCycleStore.markWakeStarted(context)
        assertFalse(SleepCycleStore.completeIfRestored(context))
        SleepCycleStore.markHelperRestored(context)
        assertTrue(SleepCycleStore.completeIfRestored(context))
    }

    @Test
    fun aRefusedSleepRequestFallsBackToTheOwedRestore() {
        val first = sleepAndWakeWithoutAnswer()
        val second = begin()
        SleepCycleStore.markHelperSleepRequested(context)
        SleepCycleStore.markHelperSleepRefused(context)
        assertEquals(first.cycleId, current().helperRestoreCycleId)

        SleepCycleStore.markHelperSleepRequested(context)
        SleepCycleStore.clearOwedHelperRestore(context)
        SleepCycleStore.markHelperSleepRefused(context)
        assertEquals(second.cycleId, current().helperRestoreCycleId)
        assertTrue(current().helperSleepRequested)
    }

    @Test
    fun aLateAnswerOfTheOlderSleepIsNotTakenForTheNewOne() {
        val first = sleepAndWakeWithoutAnswer()
        val second = begin()
        SleepCycleStore.markHelperSleepRequested(context)

        assertEquals(HelperResultCorrelation.STALE, correlate(first.cycleId, restore = true))
        assertEquals(HelperResultCorrelation.STALE, correlate(first.cycleId, restore = false))
        assertEquals(HelperResultCorrelation.CURRENT, correlate(second.cycleId, restore = true))
        assertEquals(HelperResultCorrelation.CURRENT, correlate(second.cycleId, restore = false))
    }

    @Test
    fun whileARestoreIsOwed_theNewSleepsAnswerIsStillRecognised() {
        val first = sleepAndWakeWithoutAnswer()
        val second = begin()

        assertEquals(HelperResultCorrelation.CURRENT, correlate(second.cycleId, restore = false))
        assertEquals(HelperResultCorrelation.CURRENT, correlate(first.cycleId, restore = true))
        assertEquals(HelperResultCorrelation.STALE, correlate(first.cycleId, restore = false))
    }

    @Test
    fun anAnsweredRestoreEndsTheOwedOne() {
        sleepAndWakeWithoutAnswer()
        begin()
        SleepCycleStore.markHelperRestored(context)

        assertEquals(0L, current().owedHelperCycleId)
        assertFalse(current().helperRestoreNeeded)
    }

    @Test
    fun aHelperThatWasNeverAskedOwesNothing() {
        begin()
        assertTrue(current().helperNeverUsed)
        val second = begin()
        assertEquals(0L, second.owedHelperCycleId)
        assertFalse(second.helperRestoreNeeded)
    }

    /** The preferences exactly as 0.9.1.3 writes them. */
    private fun savedBy0913(woken: Boolean, helperCycleId: Long, outstanding: Boolean) {
        context.getSharedPreferences("sleep_cycle_state", 0).edit()
            .putBoolean("active", true)
            .putLong("cycle_id", 1_000L)
            .putLong("started_at", 1_000L)
            .putBoolean("helper_expected", true)
            .putBoolean("helper_sleep_requested", true)
            .putBoolean("helper_restored", false)
            .putLong("helper_cycle_id", helperCycleId)
            .putBoolean("helper_restore_outstanding", outstanding)
            .putBoolean("woken", woken)
            .putBoolean("wifi_managed", true)
            .putBoolean("bluetooth_managed", true)
            .putBoolean("connector.tailscale.changed", true)
            .putString("connector.tailscale.token", officialToken)
            .commit()
    }

    @Test
    fun anOpenSleepSavedBy0913IsContinuedAndRestoredByTheIdTheHelperKnows() {
        savedBy0913(woken = false, helperCycleId = 2_000L, outstanding = false)
        val cycle = current()

        assertTrue(cycle.active)
        assertFalse(cycle.wakeStarted)
        assertTrue(cycle.helperRestoreNeeded)
        assertEquals(2_000L, cycle.helperRestoreCycleId)
        assertEquals(HelperResultCorrelation.CURRENT, correlate(2_000L, restore = true))
        assertEquals(officialToken, token(TailscaleConnector.id))
        assertFalse(startsNewSleep(cycle))
    }

    @Test
    fun aWakeSavedBy0913LetsTheNextSleepStartAndLosesNothing() {
        savedBy0913(woken = true, helperCycleId = 2_000L, outstanding = true)
        assertTrue(current().wakeStarted)
        assertTrue(current().helperRestoreOutstanding)
        assertTrue(startsNewSleep(current(), helperUsedAgain = true))

        val next = begin()

        assertTrue(next.cycleId > 2_000L)
        assertEquals(2_000L, next.helperRestoreCycleId)
        assertEquals(officialToken, token(TailscaleConnector.id))
        assertFalse(next.wakeStarted)
    }

    private fun startsNewSleep(
        cycle: SleepCycleStore.Snapshot,
        helperUsedAgain: Boolean = false
    ) = SleepWakePolicy.startsNewSleep(
        cycleActive = cycle.active,
        wakeStarted = cycle.wakeStarted,
        directRadiosPending = false,
        helperRestorePending = cycle.helperRestoreNeeded,
        helperUsedAgain = helperUsedAgain
    )
}
