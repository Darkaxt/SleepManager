package com.med.sleepmanager.ui.activity

import com.med.sleepmanager.data.EventHistoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityEntriesTest {
    private val minute = 60_000L

    private fun entries(vararg events: Pair<Long, String>): List<ActivityEntry> =
        ActivityEntries.from(
            ActivityTimelineBuilder.build(
                events.map { (at, message) -> EventHistoryStore.Event(at * minute, message) }
            )
        )

    @Test
    fun aSleepAndItsWakeAreOneEntry() {
        val entry =
            entries(
                10L to "Sleep → Wi-Fi off · Bluetooth unchanged",
                90L to "Wake → Wi-Fi restored to previous state · Bluetooth unchanged"
            ).single()

        assertEquals(ActivityEntryKind.SLEEP, entry.kind)
        assertEquals(10L * minute, entry.startedAt)
        assertEquals(90L * minute, entry.endedAt)
        assertEquals("Wi-Fi turned off, restored on wake", entry.summary)
        assertFalse(entry.problem)
        assertEquals(
            listOf("Wi-Fi turned off", "Bluetooth was already off", "Wi-Fi back on"),
            entry.steps.map { it.text }
        )
    }

    @Test
    fun directAccessRestoresBothRadiosInOneEvent() {
        val entry =
            entries(
                10L to "Sleep → Wi-Fi off · Bluetooth off · radio=PServer",
                90L to "Wake → PServer radios restored"
            ).single()

        assertEquals("Wi-Fi and Bluetooth turned off, restored on wake", entry.summary)
    }

    @Test
    fun sleepManagerOnScreenIsNotMentioned() {
        val alone = entries(10L to "Sleep → SleepManager left running", 11L to "Wake").single()
        assertEquals("Nothing to turn off", alone.summary)

        val game = entries(10L to "Sleep → Eden left running", 11L to "Wake").single()
        assertEquals("Eden left running", game.summary)
    }

    @Test
    fun aProblemReplacesTheSummary() {
        val entry =
            entries(
                10L to "Sleep → Wi-Fi off",
                45L to "Helper reconciliation → no acknowledgement after 3 attempts"
            ).single()

        assertTrue(entry.problem)
        assertEquals(
            "Wi-Fi or Bluetooth may still be off, check Android settings",
            entry.summary
        )
    }

    @Test
    fun aFailedRestoreStillEndsTheSleep() {
        val result =
            entries(
                10L to "Sleep → Wi-Fi off",
                45L to "Helper reconciliation → no acknowledgement after 3 attempts",
                120L to "Sleep → Wi-Fi off",
                200L to "Wake → Wi-Fi restored to previous state"
            )

        assertEquals(listOf(200L * minute, 45L * minute), result.map { it.endedAt })
        assertEquals(listOf(false, true), result.map { it.problem })
    }

    @Test
    fun aSleepThatIsStillGoingOnHasNoEnd() {
        val entry = entries(10L to "Sleep → Wi-Fi off").single()

        assertNull(entry.endedAt)
        assertEquals("Wi-Fi turned off", entry.summary)
    }

    @Test
    fun twoSleepsStayApartNewestFirst() {
        val result =
            entries(
                1L to "Sleep",
                2L to "Wake",
                3L to "Sleep → Wi-Fi off",
                4L to "Wake → Wi-Fi restored to previous state"
            )

        assertEquals(listOf(3L * minute, 1L * minute), result.map { it.startedAt })
        assertEquals("Nothing to turn off", result.last().summary)
    }

    @Test
    fun aFalseWakeDoesNotCutTheSleepInTwo() {
        val entry =
            entries(
                10L to "Sleep → Wi-Fi off",
                30L to "Closed-lid false wake suppressed",
                50L to "Sleep power disconnected → Battery Saver enabled",
                90L to "Wake → Wi-Fi restored to previous state"
            ).single()

        assertEquals(90L * minute, entry.endedAt)
    }

    /** Plugging the device in wakes it, right away or hours after it fell asleep. */
    @Test
    fun pluggingInDoesNotCutTheSleepInTwo() {
        listOf(12L, 500L).forEach { plugged ->
            val entry =
                entries(
                    10L to "Sleep → Battery Saver enabled",
                    10L to "Sleep → Wi-Fi off · Bluetooth off",
                    plugged to "External power connected → Battery Saver restored",
                    plugged to "Sleep power connected → Battery Saver deferred",
                    plugged to "Wake → Wi-Fi restored to previous state · Bluetooth restored to previous state"
                ).single()

            assertEquals(10L * minute, entry.startedAt)
            assertEquals(plugged * minute, entry.endedAt)
            assertEquals("Wi-Fi and Bluetooth turned off, restored on wake", entry.summary)
            assertEquals(
                listOf(
                    "Battery Saver turned on",
                    "Wi-Fi turned off",
                    "Bluetooth turned off",
                    "Battery Saver turned off when charging started",
                    "Wi-Fi back on",
                    "Bluetooth back on"
                ),
                entry.steps.map { it.text }
            )
        }
    }

    @Test
    fun aBatterySaverProblemWhenPluggedInIsShown() {
        val entry =
            entries(
                10L to "Sleep → Wi-Fi off",
                50L to "External power connected → Battery Saver restore failed",
                90L to "Wake → Wi-Fi restored to previous state"
            ).single()

        assertTrue(entry.problem)
        assertEquals("Battery Saver could not be restored", entry.summary)
    }

    @Test
    fun aLateResultJoinsTheLastWake() {
        val entry =
            entries(
                10L to "Sleep → Wi-Fi off",
                90L to "Wake → Wi-Fi restored to previous state",
                91L to "Helper reconciliation → replay could not be sent",
                92L to "Wake → Tailscale restored"
            ).single()

        assertEquals(90L * minute, entry.endedAt)
        assertEquals("Tailscale reconnected", entry.steps.last().text)
    }

    @Test
    fun otherEventsStandOnTheirOwn() {
        val result =
            entries(
                1L to "SleepManager enabled",
                2L to "Started after android.intent.action.MY_PACKAGE_REPLACED",
                200L to "Wake → Tailscale restored"
            )

        assertEquals(
            listOf(ActivityEntryKind.WAKE, ActivityEntryKind.OTHER, ActivityEntryKind.OTHER),
            result.map { it.kind }
        )
        assertEquals("SleepManager was updated", result[1].summary)
    }

    @Test
    fun aSkippedSleepSaysWhy() {
        val entry = entries(10L to "Sleep skipped → device is charging").single()

        assertEquals("Nothing changed: device is charging", entry.summary)
        assertFalse(entry.problem)
    }

    @Test
    fun aSkippedSleepIsNotJoinedToTheNextOne() {
        val result =
            entries(
                10L to "Sleep skipped → device is charging",
                12L to "Sleep skipped → device is charging",
                14L to "Sleep → Wi-Fi off",
                15L to "Wake → Wi-Fi restored to previous state"
            )

        assertEquals(listOf(14L, 12L, 10L).map { it * minute }, result.map { it.startedAt })
        assertEquals(listOf(15L * minute, null, null), result.map { it.endedAt })
        assertEquals("Wi-Fi turned off, restored on wake", result.first().summary)
    }

    @Test
    fun aSkippedSleepIsNotEndedByALaterWake() {
        val result =
            entries(
                10L to "Sleep skipped → device is charging",
                40L to "Wake → Tailscale restored"
            )

        assertEquals(listOf(ActivityEntryKind.WAKE, ActivityEntryKind.SLEEP), result.map { it.kind })
        assertNull(result.last().endedAt)
    }
}
