package com.med.sleepmanager.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BehaviorHistoryChartTest {
    private val base = 1_000_000L
    private val minute = 60_000L

    private fun observation(
        sequence: Long,
        minutes: Long,
        state: BehaviorState = BehaviorState.STANDBY,
        event: BehaviorEvent = BehaviorEvent.STATE_CHANGE,
        percent: Int? = 90,
        run: String = "run-1",
        power: Boolean = false,
        lid: Boolean? = null,
        status: BatteryChargeStatus =
            if (power) BatteryChargeStatus.CHARGING else BatteryChargeStatus.DISCHARGING
    ) = BehaviorObservation(
        sequence = sequence,
        runId = run,
        wallTimeMs = base + minutes * minute,
        elapsedTimeMs = minutes * minute,
        bootCount = 1,
        event = event,
        state = state,
        context = BehaviorContext(externalPowerConnected = power, lidClosed = lid),
        battery = BehaviorBattery(
            percent,
            status = status
        )
    )

    private fun chart(
        observations: List<BehaviorObservation>,
        fromMinutes: Long = 0,
        toMinutes: Long = 1_000
    ) = BehaviorHistoryChartBuilder.build(
        BehaviorTimeline.build(observations),
        fromMs = base + fromMinutes * minute,
        toMs = base + toMinutes * minute
    )

    @Test fun contiguousSessionsFormOneLineWithoutGaps() {
        val result = chart(listOf(
            observation(1, 0, event = BehaviorEvent.START, percent = 95),
            observation(2, 100, BehaviorState.AWAKE, percent = 93),
            observation(3, 130, percent = 90),
            observation(4, 400, BehaviorState.AWAKE, percent = 88)
        ))

        // The final awake observation has no length yet, so it draws nothing.
        assertEquals(
            listOf(BehaviorState.STANDBY, BehaviorState.AWAKE, BehaviorState.STANDBY),
            result.activity.map { it.session.state }
        )
        assertTrue(result.gaps.isEmpty())
        assertEquals(1, result.batteryLines.size)
        assertEquals(listOf(95.0, 93.0, 90.0, 88.0), result.batteryLines.single().map { it.percent })
        assertEquals(30 * minute, result.awakeMs)
    }

    @Test fun interruptedRecordingBecomesAGapAndBreaksTheLine() {
        val result = chart(listOf(
            observation(1, 0, event = BehaviorEvent.START, percent = 80),
            observation(2, 60, BehaviorState.AWAKE, percent = 78),
            observation(3, 90, event = BehaviorEvent.STOP, percent = 77),
            observation(4, 200, event = BehaviorEvent.START, percent = 70, run = "run-2"),
            observation(5, 260, BehaviorState.AWAKE, percent = 69, run = "run-2")
        ))

        assertEquals(listOf(HistorySpan(base + 90 * minute, base + 200 * minute)), result.gaps)
        assertEquals(2, result.batteryLines.size)
    }

    @Test fun timeBeforeTheFirstRecordingIsNotAGap() {
        val result = chart(
            listOf(
                observation(1, 500, event = BehaviorEvent.START),
                observation(2, 600, BehaviorState.AWAKE)
            ),
            fromMinutes = 0
        )
        assertTrue(result.gaps.isEmpty())
    }

    @Test fun spansAreClippedToTheVisibleWindow() {
        val result = chart(
            listOf(
                observation(1, 0, event = BehaviorEvent.START),
                observation(2, 300, BehaviorState.AWAKE),
                observation(3, 400)
            ),
            fromMinutes = 200,
            toMinutes = 350
        )
        assertEquals(base + 200 * minute, result.activity.first().span.startMs)
        assertEquals(base + 350 * minute, result.activity.last().span.endMs)
        assertEquals(50 * minute, result.awakeMs)
    }

    @Test fun powerAndLidContextBecomeMergedSpans() {
        val result = chart(listOf(
            observation(1, 0, event = BehaviorEvent.START, lid = false),
            observation(2, 10, event = BehaviorEvent.CONTEXT, power = true, lid = true),
            observation(3, 20, event = BehaviorEvent.BATTERY, power = true, lid = true),
            observation(4, 40, event = BehaviorEvent.CONTEXT, power = false, lid = false),
            observation(5, 50, BehaviorState.AWAKE, lid = false)
        ))

        assertEquals(listOf(HistorySpan(base + 10 * minute, base + 40 * minute)), result.externalPower)
        assertEquals(listOf(HistorySpan(base + 10 * minute, base + 40 * minute)), result.lidClosed)
        assertTrue(result.hasLidData)
        assertFalse(result.hasDisplayData)

        val standby = result.activity.first().span
        assertEquals(BehaviorHistoryChart.PowerSummary.PARTLY_CHARGING, result.powerDuring(standby))
        assertEquals(
            BehaviorHistoryChart.PowerSummary.CHARGING,
            result.powerDuring(HistorySpan(base + 15 * minute, base + 30 * minute))
        )
        assertEquals(
            BehaviorHistoryChart.PowerSummary.ON_BATTERY,
            result.powerDuring(HistorySpan(base + 41 * minute, base + 49 * minute))
        )
        assertEquals(BehaviorHistoryChart.Coverage.PART, result.lidClosedDuring(standby))
        assertEquals(
            BehaviorHistoryChart.Coverage.WHOLE,
            result.lidClosedDuring(HistorySpan(base + 15 * minute, base + 30 * minute))
        )
        assertEquals(BehaviorHistoryChart.Coverage.NONE, result.externalDisplayDuring(standby))
    }

    @Test fun blockedFalseWakesAreCountedInsideTheWindow() {
        val result = chart(listOf(
            observation(1, 0, event = BehaviorEvent.START),
            observation(2, 10, event = BehaviorEvent.PROTECTED_WAKE),
            observation(3, 10, event = BehaviorEvent.RESLEEP),
            observation(4, 30, event = BehaviorEvent.PROTECTED_WAKE),
            observation(5, 60, BehaviorState.AWAKE)
        ))
        assertEquals(2, result.protectedWakeCount)
        assertEquals(listOf(base + 10 * minute, base + 30 * minute), result.protectedWakes)
    }

    @Test fun tappingATimeFindsItsSession() {
        val result = chart(listOf(
            observation(1, 0, event = BehaviorEvent.START),
            observation(2, 100, BehaviorState.AWAKE),
            observation(3, 130)
        ))
        assertEquals(BehaviorState.AWAKE, result.activityAt(base + 115 * minute)?.session?.state)
        assertEquals(BehaviorState.STANDBY, result.activityAt(base + 50 * minute)?.session?.state)
        assertNull(result.activityAt(base + 900 * minute))
    }

    @Test fun summaryCountsStandbyAndAveragesOnBatteryDrain() {
        val result = chart(listOf(
            // 4 h on battery: 90 -> 88 (0.5 %/h).
            observation(1, 0, event = BehaviorEvent.START, percent = 90),
            observation(2, 240, BehaviorState.AWAKE, percent = 88),
            // 5 min standby: too short to count toward the average.
            observation(3, 300, percent = 80),
            observation(4, 305, BehaviorState.AWAKE, percent = 79),
            // 2 h standby while charging: excluded from the average.
            observation(5, 360, power = true, percent = 70),
            observation(6, 480, BehaviorState.AWAKE, power = false, percent = 95),
            // 1 h on battery: 95 -> 94 (1 %/h).
            observation(7, 500, percent = 95),
            observation(8, 560, BehaviorState.AWAKE, percent = 94)
        ))

        assertEquals((240 + 5 + 120 + 60) * minute, result.standbyMs)
        // (2 + 1) % over (4 + 1) h.
        assertEquals(0.6, result.averageStandbyDrainPerHour!!, 1e-9)
    }

    @Test fun aCableThatDoesNotChargeIsNotShownAsCharging() {
        val result = chart(listOf(
            observation(1, 0, BehaviorState.AWAKE, BehaviorEvent.START, power = true, percent = 60),
            // The cable stays, but the battery drains for half an hour.
            observation(2, 60, power = true, percent = 80, status = BatteryChargeStatus.DISCHARGING),
            observation(3, 90, BehaviorState.AWAKE, power = true, percent = 79),
            observation(4, 120, power = true, percent = 85)
        ))
        val (charging, draining, chargingAgain) = result.activity.map { result.powerDuring(it.span) }

        assertEquals(BehaviorHistoryChart.PowerSummary.CHARGING, charging)
        assertEquals(BehaviorHistoryChart.PowerSummary.PLUGGED_IN_NOT_CHARGING, draining)
        assertEquals(BehaviorHistoryChart.PowerSummary.CHARGING, chargingAgain)
        assertEquals(
            listOf(
                HistorySpan(base, base + 60 * minute),
                HistorySpan(base + 90 * minute, base + 120 * minute)
            ),
            result.charging
        )
        // On external power all the same: it does not count as standby on battery.
        assertNull(result.averageStandbyDrainPerHour)
    }

    @Test fun theMomentBeforeChargingStartsIsStillCharging() {
        val result = chart(listOf(
            observation(
                1, 0, BehaviorState.AWAKE, BehaviorEvent.START,
                power = true, status = BatteryChargeStatus.DISCHARGING
            ),
            observation(2, 1, BehaviorState.AWAKE, BehaviorEvent.BATTERY, power = true),
            observation(3, 60, power = true)
        ))
        assertEquals(
            BehaviorHistoryChart.PowerSummary.CHARGING,
            result.powerDuring(result.activity.first().span)
        )
        assertEquals(result.externalPower, result.charging)
    }

    @Test fun noOnBatteryStandbyMeansNoAverage() {
        val result = chart(listOf(
            observation(1, 0, event = BehaviorEvent.START, power = true),
            observation(2, 120, BehaviorState.AWAKE, power = true)
        ))
        assertNull(result.averageStandbyDrainPerHour)
    }

    @Test fun standbyChargingBeforeTheWindowIsNotAveraged() {
        // Charging 0-60, then on battery until wake at 240. The window starts
        // at 120, so its power track shows no charging, but the session's
        // endpoints span the charge and give no real drain rate.
        val result = chart(
            listOf(
                observation(1, 0, event = BehaviorEvent.START, power = true, percent = 80),
                observation(2, 60, event = BehaviorEvent.CONTEXT, percent = 95),
                observation(3, 240, BehaviorState.AWAKE, percent = 90)
            ),
            fromMinutes = 120
        )
        assertTrue(result.externalPower.isEmpty())
        assertNull(result.averageStandbyDrainPerHour)
    }

    @Test fun noRecordingsMeansAnEmptyChart() {
        assertTrue(chart(emptyList()).isEmpty)
    }

    @Test fun theOngoingPeriodKeepsItsLastLevelUntilNow() {
        val sessions = BehaviorTimeline.build(
            listOf(
                observation(1, 0, BehaviorState.AWAKE, BehaviorEvent.START, percent = 80),
                observation(2, 20, BehaviorState.AWAKE, BehaviorEvent.BATTERY, percent = 79)
            ),
            activeRunId = "run-1",
            nowWallTimeMs = base + 90 * minute,
            nowElapsedTimeMs = 90 * minute
        )
        val result = BehaviorHistoryChartBuilder.build(sessions, base, base + 90 * minute)

        assertEquals(
            HistoryBatteryPoint(base + 90 * minute, 79.0),
            result.batteryLines.single().last()
        )
    }

    private fun restart(
        before: BehaviorState = BehaviorState.AWAKE,
        after: BehaviorState = BehaviorState.AWAKE,
        percentAfter: Int = 100,
        powerAfter: Boolean = true,
        minutes: Long = 30
    ) = chart(listOf(
        observation(1, 0, before, BehaviorEvent.START, percent = 99, power = true),
        observation(2, 10, before, BehaviorEvent.BATTERY, percent = 100, power = true),
        observation(3, 10 + minutes, after, BehaviorEvent.START, percentAfter, "run-2", powerAfter),
        observation(4, 100 + minutes, after, BehaviorEvent.BATTERY, 90, "run-2", powerAfter)
    ))

    @Test fun aRestartWhileNothingChangedIsOnePeriod() {
        val result = restart()

        assertTrue(result.gaps.isEmpty())
        assertEquals(1, result.activity.size)
        assertEquals(1, result.batteryLines.size)
        assertEquals(130 * minute, result.awakeMs)
    }

    @Test fun aRestartThatMayHideSomethingStaysAGap() {
        val doubtful = listOf(
            restart(percentAfter = 98),
            restart(powerAfter = false),
            restart(minutes = 61),
            restart(before = BehaviorState.STANDBY, after = BehaviorState.STANDBY),
            restart(before = BehaviorState.STANDBY)
        )
        doubtful.forEach { assertEquals(1, it.gaps.size) }
    }
}
