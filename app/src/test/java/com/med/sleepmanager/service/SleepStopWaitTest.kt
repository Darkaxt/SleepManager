package com.med.sleepmanager.service

import com.med.sleepmanager.FakeContext
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.connector.SyncthingConnector
import java.util.concurrent.Executor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepStopWaitTest {
    private val context = FakeContext()
    private val scheduled = mutableListOf<Pair<Runnable, Long>>()
    private val probes = ArrayDeque<Runnable>()
    private val ready = mutableListOf<Pair<Boolean, Boolean>>()
    private var now = 100_000L
    private var stopped: Boolean? = false
    private var awakeHeld = false

    private var wait = newWait()

    private fun newWait() =
        SleepStopWait(
            context = context,
            executor = Executor { probes.addLast(it) },
            schedule = { task, delayMs -> scheduled += task to now + delayMs },
            unschedule = { task -> scheduled.removeAll { it.first === task } },
            acquireWakeLock = { awakeHeld = true },
            releaseWakeLock = { awakeHeld = false },
            extraWakeLockMs = 8_000L,
            elapsedRealtime = { now },
            verifyStop = { stopped },
            onReady = { wifi, bluetooth -> ready += wifi to bluetooth }
        )

    private fun runAll() {
        while (true) {
            probes.removeFirstOrNull()?.run()
            val next = scheduled.minByOrNull { it.second } ?: return
            scheduled.remove(next)
            now = maxOf(now, next.second)
            next.first.run()
        }
    }

    private fun sleepWithStopSent() {
        SleepCycleStore.begin(
            context = context,
            helperExpected = false,
            wifiManaged = true,
            bluetoothManaged = false
        )
        SleepCycleStore.recordConnectorChange(context, SyncthingConnector.id, TOKEN)
    }

    private fun beginWait(restoreCarried: Boolean = false) {
        wait.begin(
            wifi = true,
            bluetooth = false,
            syncthing = true,
            restoreCarried = restoreCarried
        )
        wait.scheduleCheck()
    }

    private fun restoreTarget() =
        SyncthingConnector.restoreTargetPackage(
            SleepCycleStore.connectorChange(context, SyncthingConnector.id)?.restoreToken
        )

    @Test
    fun aConfirmedStop_goesOnAfterTheGraceAndKeepsTheRecord() {
        sleepWithStopSent()
        stopped = true
        beginWait()
        assertTrue(wait.isPending)
        assertTrue(awakeHeld)

        runAll()

        assertEquals(101_000L, now)
        assertEquals(listOf(true to false), ready)
        assertFalse(wait.isPending)
        assertEquals(APP, restoreTarget())
    }

    @Test
    fun aStopThatCannotBeChecked_goesOnAfterTheLongerGrace() {
        sleepWithStopSent()
        stopped = null
        beginWait()
        runAll()

        assertEquals(102_500L, now)
        assertEquals(listOf(true to false), ready)
        assertEquals(APP, restoreTarget())
    }

    @Test
    fun aFreshStopThatIsNeverConfirmed_dropsItsRecord() {
        sleepWithStopSent()
        beginWaitWithSlowProbes()

        assertEquals(listOf(true to false), ready)
        assertNull(restoreTarget())
    }

    @Test
    fun aRecordCarriedFromThePreviousWake_survivesAnUnconfirmedStop() {
        sleepWithStopSent()
        beginWaitWithSlowProbes(restoreCarried = true)

        assertEquals(listOf(true to false), ready)
        assertEquals(APP, restoreTarget())
    }

    @Test
    fun aRestartAfterTheTimeout_keepsTheRecordForTheNextWake() {
        sleepWithStopSent()
        beginWait()

        // The process dies; much later the next one finds the saved sleep.
        scheduled.clear()
        now += 60_000L
        wait = newWait()
        wait.resume(wifi = true, bluetooth = false, syncthing = true, elapsedMs = 60_000L)
        wait.scheduleCheck(0L)
        runAll()

        assertEquals(listOf(true to false), ready)
        assertEquals(APP, restoreTarget())
        assertFalse(SleepCycleStore.completeIfRestored(context))
    }

    @Test
    fun aProbeOfAnEarlierWait_isIgnored() {
        sleepWithStopSent()
        stopped = true
        beginWait()
        while (probes.isEmpty()) runNext()
        val late = probes.removeFirst()

        wait.clear()
        beginWait()
        late.run()
        repeat(2) { runNext() }

        assertTrue(ready.isEmpty())
        assertTrue(wait.isPending)
    }

    @Test
    fun aWakeDuringTheWait_appliesNothing() {
        sleepWithStopSent()
        beginWait()
        wait.dropPendingActions()
        runAll()

        assertTrue(ready.isEmpty())
        assertFalse(awakeHeld)
        assertEquals(APP, restoreTarget())
    }

    /** Syncthing keeps running, and each check of it takes a while. */
    private fun beginWaitWithSlowProbes(restoreCarried: Boolean = false) {
        stopped = false
        beginWait(restoreCarried)
        while (scheduled.isNotEmpty() || probes.isNotEmpty()) {
            probes.removeFirstOrNull()?.let {
                now += 500L
                it.run()
            }
            runNext()
        }
        assertEquals(105_000L, now)
    }

    private fun runNext() {
        val next = scheduled.minByOrNull { it.second } ?: return
        scheduled.remove(next)
        now = maxOf(now, next.second)
        next.first.run()
    }

    private companion object {
        const val APP = "com.github.catfriend1.syncthingfork"
        const val TOKEN = "confirmed:$APP"
    }
}
