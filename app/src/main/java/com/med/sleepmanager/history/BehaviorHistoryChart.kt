package com.med.sleepmanager.history

import com.med.sleepmanager.rules.PowerStateRules

/** Time window shown by the Stats history card. */
enum class HistoryRange(val durationMs: Long) {
    DAY(24L * 60 * 60 * 1000),
    WEEK(7L * 24 * 60 * 60 * 1000)
}

data class HistorySpan(val startMs: Long, val endMs: Long) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0)
    operator fun contains(timeMs: Long): Boolean = timeMs in startMs until endMs
}

data class HistoryActivitySpan(
    val span: HistorySpan,
    val session: BehaviorSession
)

data class HistoryBatteryPoint(val timeMs: Long, val percent: Double)

/**
 * Everything the history chart draws, already clipped to [fromMs, toMs].
 * Built off the main thread from [BehaviorTimeline] sessions; no Android types.
 */
data class BehaviorHistoryChart(
    val fromMs: Long,
    val toMs: Long,
    val activity: List<HistoryActivitySpan>,
    /** Holes in recording after history began (service stopped, process killed…). */
    val gaps: List<HistorySpan>,
    /** Battery line, broken wherever recording was interrupted. */
    val batteryLines: List<List<HistoryBatteryPoint>>,
    val externalPower: List<HistorySpan>,
    /** The part of [externalPower] during which the battery was really charging. */
    val charging: List<HistorySpan>,
    val lidClosed: List<HistorySpan>,
    val externalDisplay: List<HistorySpan>,
    val hasLidData: Boolean,
    val hasDisplayData: Boolean,
    val protectedWakes: List<Long>,
    val awakeMs: Long,
    /** Recorded standby time inside the window. */
    val standbyMs: Long,
    /**
     * Battery used per hour of on-battery standby, weighted by duration, over
     * standby periods of at least 10 minutes. Null when there is none.
     */
    val averageStandbyDrainPerHour: Double?
) {
    val isEmpty: Boolean get() = activity.isEmpty()
    val protectedWakeCount: Int get() = protectedWakes.size

    fun activityAt(timeMs: Long): HistoryActivitySpan? =
        activity.lastOrNull { timeMs in it.span } ?: activity.lastOrNull {
            timeMs == it.span.endMs
        }

    fun powerDuring(span: HistorySpan): PowerSummary {
        if (coverage(externalPower, span) == Coverage.NONE) return PowerSummary.ON_BATTERY
        return when (coverage(charging, span)) {
            Coverage.NONE -> PowerSummary.PLUGGED_IN_NOT_CHARGING
            Coverage.WHOLE -> PowerSummary.CHARGING
            Coverage.PART -> PowerSummary.PARTLY_CHARGING
        }
    }

    fun lidClosedDuring(span: HistorySpan): Coverage = coverage(lidClosed, span)

    fun externalDisplayDuring(span: HistorySpan): Coverage = coverage(externalDisplay, span)

    private fun coverage(spans: List<HistorySpan>, during: HistorySpan): Coverage {
        val overlap = spans.sumOf { overlapMs(it, during) }
        return when {
            overlap <= 0L -> Coverage.NONE
            overlap >= during.durationMs -> Coverage.WHOLE
            else -> Coverage.PART
        }
    }

    enum class Coverage { NONE, PART, WHOLE }

    enum class PowerSummary { ON_BATTERY, CHARGING, PARTLY_CHARGING, PLUGGED_IN_NOT_CHARGING }
}

object BehaviorHistoryChartBuilder {
    /** Recording points closer than this are treated as one continuous line. */
    private const val CONTINUITY_MS = 2_000L

    /**
     * Android reports "not charging" for a moment each time a cable is connected, and now
     * and then around a full battery. Only a longer time means that it does not charge.
     */
    private const val NOT_CHARGING_NOTICED_MS = 60_000L

    fun build(
        sessions: List<BehaviorSession>,
        fromMs: Long,
        toMs: Long
    ): BehaviorHistoryChart {
        val window = HistorySpan(fromMs, toMs)
        val visible = joinUnnoticedRestarts(sessions)
            .filter { it.endedAt > fromMs && it.startedAt < toMs && it.endedAt >= it.startedAt }
            .sortedBy { it.startedAt }

        val activity = visible.mapNotNull { session ->
            clip(HistorySpan(session.startedAt, session.endedAt), window)
                ?.let { HistoryActivitySpan(it, session) }
        }

        val power = mutableListOf<HistorySpan>()
        val notCharging = mutableListOf<HistorySpan>()
        val lid = mutableListOf<HistorySpan>()
        val display = mutableListOf<HistorySpan>()
        var hasLid = false
        var hasDisplay = false
        visible.forEach { session ->
            val observations = session.observations.sortedBy { it.sequence }
            var status: BatteryChargeStatus? = null
            observations.forEachIndexed { index, observation ->
                status = observation.battery?.status ?: status
                val end = observations.getOrNull(index + 1)?.wallTimeMs ?: session.endedAt
                val span = clip(HistorySpan(observation.wallTimeMs, end), window)
                    ?: return@forEachIndexed
                val context = observation.context
                if (context.externalPowerConnected == true) {
                    power += span
                    if (PowerStateRules.isNotCharging(status)) notCharging += span
                }
                if (context.lidClosed != null) hasLid = true
                if (context.lidClosed == true) lid += span
                if (context.externalDisplayConnected != null) hasDisplay = true
                if (context.externalDisplayConnected == true) display += span
            }
        }

        val mergedPower = merge(power)
        return BehaviorHistoryChart(
            fromMs = fromMs,
            toMs = toMs,
            activity = activity,
            gaps = gaps(visible, window),
            batteryLines = batteryLines(visible),
            externalPower = mergedPower,
            charging = subtract(
                mergedPower,
                merge(notCharging).filter { it.durationMs > NOT_CHARGING_NOTICED_MS }
            ),
            lidClosed = merge(lid),
            externalDisplay = merge(display),
            hasLidData = hasLid,
            hasDisplayData = hasDisplay && display.isNotEmpty(),
            protectedWakes = visible
                .flatMap { it.observations }
                .filter { it.event == BehaviorEvent.PROTECTED_WAKE }
                .map { it.wallTimeMs }
                .filter { it in fromMs..toMs }
                .sorted(),
            awakeMs = activity
                .filter { it.session.state == BehaviorState.AWAKE }
                .sumOf { it.span.durationMs },
            standbyMs = activity
                .filter { it.session.state == BehaviorState.STANDBY }
                .sumOf { it.span.durationMs },
            averageStandbyDrainPerHour = averageStandbyDrain(activity)
        )
    }

    /** A longer stop could hide a sleep that did not cost one percent. */
    private const val MAX_RESTART_MS = 60L * 60 * 1000

    /**
     * Android can restart the app while the device is in use. When it was awake
     * before and after, in the same boot, at the same level and on the same
     * power, nothing happened in between: one period, not two and a hole.
     */
    private fun joinUnnoticedRestarts(sessions: List<BehaviorSession>): List<BehaviorSession> {
        val joined = mutableListOf<BehaviorSession>()
        sessions.sortedBy { it.startedAt }.forEach { next ->
            val previous = joined.lastOrNull()
            if (previous != null && isUnnoticedRestart(previous, next)) {
                joined[joined.lastIndex] = previous.copy(
                    endedAt = next.endedAt,
                    durationMs = next.endedAt - previous.startedAt,
                    end = next.end,
                    endBattery = next.endBattery,
                    onBatteryThroughout = previous.onBatteryThroughout && next.onBatteryThroughout,
                    protectedWakeCount = previous.protectedWakeCount + next.protectedWakeCount,
                    observations = previous.observations + next.observations
                )
            } else {
                joined += next
            }
        }
        return joined
    }

    private fun isUnnoticedRestart(previous: BehaviorSession, next: BehaviorSession): Boolean {
        // Stopped by the user: recording really was off.
        if (previous.end != BehaviorSessionEnd.LAST_OBSERVATION) return false
        if (previous.state != BehaviorState.AWAKE || next.state != BehaviorState.AWAKE) return false
        if (next.startedAt - previous.endedAt !in 0..MAX_RESTART_MS) return false
        val before = previous.observations.lastOrNull() ?: return false
        val after = next.observations.firstOrNull() ?: return false
        val percent = before.battery?.percent
        val power = before.context.externalPowerConnected
        return before.bootCount != null && before.bootCount == after.bootCount &&
            percent != null && percent == after.battery?.percent &&
            power != null && power == after.context.externalPowerConnected
    }

    private const val MIN_DRAIN_PERIOD_MS = 10L * 60 * 1000

    /**
     * Whole-session drain, so power is judged on the whole session too: the
     * power track is clipped to the window and would miss charging before it.
     * Unknown power never counts as on battery.
     */
    private fun averageStandbyDrain(activity: List<HistoryActivitySpan>): Double? {
        var dropped = 0.0
        var hours = 0.0
        activity.forEach { item ->
            val session = item.session
            if (session.state != BehaviorState.STANDBY) return@forEach
            val duration = session.endedAt - session.startedAt
            if (duration < MIN_DRAIN_PERIOD_MS) return@forEach
            if (!session.onBatteryThroughout) return@forEach
            // Compatible counters only; mixed precise/whole readings fall back.
            val change = session.batteryChangePercent ?: return@forEach
            dropped += (-change).coerceAtLeast(0.0)
            hours += duration / 3_600_000.0
        }
        return if (hours > 0) dropped / hours else null
    }

    /** Only holes between recorded sessions; time before history began is not a gap. */
    private fun gaps(sessions: List<BehaviorSession>, window: HistorySpan): List<HistorySpan> =
        sessions.zipWithNext().mapNotNull { (previous, next) ->
            if (next.startedAt - previous.endedAt <= CONTINUITY_MS) {
                null
            } else {
                clip(HistorySpan(previous.endedAt, next.startedAt), window)
            }
        }

    private fun batteryLines(sessions: List<BehaviorSession>): List<List<HistoryBatteryPoint>> {
        val lines = mutableListOf<MutableList<HistoryBatteryPoint>>()
        var previousEnd: Long? = null
        sessions.forEach { session ->
            val continuous =
                previousEnd?.let { session.startedAt - it <= CONTINUITY_MS } == true
            if (!continuous || lines.isEmpty()) lines += mutableListOf<HistoryBatteryPoint>()
            val line = lines.last()
            session.observations.sortedBy { it.sequence }.forEach { observation ->
                observation.battery?.displayPercent()?.let {
                    line.addPoint(HistoryBatteryPoint(observation.wallTimeMs, it))
                }
            }
            val end =
                if (session.end == BehaviorSessionEnd.ONGOING) {
                    // Every change of level is recorded, so the last one still holds.
                    line.lastOrNull()?.percent
                } else {
                    session.endBattery?.displayPercent()
                }
            end?.let { line.addPoint(HistoryBatteryPoint(session.endedAt, it)) }
            previousEnd = session.endedAt
        }
        return lines.filter { it.isNotEmpty() }
    }

    private fun MutableList<HistoryBatteryPoint>.addPoint(point: HistoryBatteryPoint) {
        val last = lastOrNull()
        if (last != null && last.timeMs == point.timeMs) {
            this[lastIndex] = point
        } else if (last == null || point.timeMs > last.timeMs) {
            add(point)
        }
    }

    private fun BehaviorBattery.displayPercent(): Double? =
        precisePercent ?: percent?.toDouble()

    private fun clip(span: HistorySpan, window: HistorySpan): HistorySpan? {
        val start = maxOf(span.startMs, window.startMs)
        val end = minOf(span.endMs, window.endMs)
        return if (end > start) HistorySpan(start, end) else null
    }

    /** What is left of [spans] without [removed]; both are merged, so in order and apart. */
    private fun subtract(spans: List<HistorySpan>, removed: List<HistorySpan>): List<HistorySpan> =
        spans.flatMap { span ->
            val left = mutableListOf<HistorySpan>()
            var from = span.startMs
            removed.filter { overlapMs(it, span) > 0 }.forEach { hole ->
                if (hole.startMs > from) left += HistorySpan(from, hole.startMs)
                from = maxOf(from, hole.endMs)
            }
            if (from < span.endMs) left += HistorySpan(from, span.endMs)
            left
        }

    private fun merge(spans: List<HistorySpan>): List<HistorySpan> {
        val merged = mutableListOf<HistorySpan>()
        spans.sortedBy { it.startMs }.forEach { span ->
            val last = merged.lastOrNull()
            if (last != null && span.startMs <= last.endMs + CONTINUITY_MS) {
                merged[merged.lastIndex] = HistorySpan(last.startMs, maxOf(last.endMs, span.endMs))
            } else {
                merged += span
            }
        }
        return merged
    }
}

private fun overlapMs(a: HistorySpan, b: HistorySpan): Long =
    (minOf(a.endMs, b.endMs) - maxOf(a.startMs, b.startMs)).coerceAtLeast(0)
