package com.med.sleepmanager.rules

/** Chooses which sleep Home talks about. */
object LastSleepRules {
    /**
     * The latest sleep long enough to say something. A few seconds with the
     * screen off must not hide the result of the night. Without a long sleep,
     * a short one is still better than nothing, except while charging, when
     * its deep sleep means nothing either.
     */
    fun <T> toShow(
        sessions: List<T>,
        endedAt: (T) -> Long,
        durationMs: (T) -> Long,
        charged: (T) -> Boolean
    ): T? {
        val latestFirst = sessions.sortedByDescending(endedAt)
        return latestFirst.firstOrNull { durationMs(it) >= SleepReportRules.MIN_REPORT_MS }
            ?: latestFirst.firstOrNull { !charged(it) }
    }
}
