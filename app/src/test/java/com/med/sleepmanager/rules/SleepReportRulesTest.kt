package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepReportRulesTest {
    private val hour = 3_600_000L
    private val audio =
        "  PARTIAL_WAKE_LOCK                 'AudioMix' ACQ=-1h4m43s883ms LONG (uid=1041 ws=WorkSource{10114})"

    @Test fun readsTheAppBehindALock() {
        assertEquals(
            listOf(HeldWakeLock("AudioMix", hour + 4 * 60_000L + 43_883L, 10114)),
            SleepReportRules.heldLocks(audio)
        )
        assertTrue(SleepReportRules.heldLocks(audio).single().isAudio)
    }

    @Test fun readsSeveralLocksOnOneLineAndSkipsDisabledOnes() {
        val output =
            audio + ";  PARTIAL_WAKE_LOCK 'sync' ON_AFTER_RELEASE ACQ=-2d3s1ms (uid=10200 pid=4321)" +
                ";  PARTIAL_WAKE_LOCK 'off' DISABLED ACQ=-5h (uid=10201 pid=1);"
        assertEquals(
            listOf("AudioMix" to 10114, "sync" to 10200),
            SleepReportRules.heldLocks(output).map { it.tag to it.uid }
        )
        assertEquals(48 * hour + 3_001L, SleepReportRules.heldLocks(output)[1].heldMs)
    }

    @Test fun unreadableOutputHasNoLocks() {
        listOf(null, "", "error", "PARTIAL_WAKE_LOCK 'x' (uid=1)").forEach {
            assertTrue(SleepReportRules.heldLocks(it).isEmpty())
        }
    }

    @Test fun blamesOnlyALockThatExplainsTheTimeAwake() {
        val app = HeldWakeLock("AudioMix", hour, 10114)
        val system = HeldWakeLock("Connectivity", 2 * hour, 1000)
        val own = HeldWakeLock("own", 2 * hour, 10118)
        assertEquals(app, SleepReportRules.mainBlocker(listOf(system, app, own), 2 * hour, 10118))
        assertEquals(system, SleepReportRules.mainBlocker(listOf(system, own), 2 * hour, 10118))
        assertNull(SleepReportRules.mainBlocker(listOf(app), 3 * hour, 10118))
        assertNull(SleepReportRules.mainBlocker(listOf(app), 0L, 10118))
    }

    @Test fun summaryNeverRoundsDeepSleepUp() {
        val night = 805 * 60_000L
        assertEquals(
            "deep sleep 99% of 13h 25m, 1.3% battery used",
            SleepReportRules.summary(night, 99.7, BatteryPercentRules.Used("1.3", false))
        )
        assertEquals(
            "deep sleep 40% of 25m, less than 1% battery used",
            SleepReportRules.summary(25 * 60_000L, 40.0, BatteryPercentRules.Used("1", true))
        )
        assertEquals("deep sleep 0% of 1h 0m", SleepReportRules.summary(hour, 0.0, null))
    }

    @Test fun shortOrUnmeasuredSleepsAreNotReported() {
        assertFalse(SleepReportRules.shouldReport(9 * 60_000L, 100.0))
        assertFalse(SleepReportRules.shouldReport(hour, null))
        assertTrue(SleepReportRules.shouldReport(hour, 0.0))
    }
}
