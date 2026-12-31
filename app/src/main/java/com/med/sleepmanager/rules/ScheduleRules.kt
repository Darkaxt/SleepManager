package com.med.sleepmanager.rules

import java.text.DateFormat
import java.util.Date
import java.util.TimeZone

object ScheduleRules {
    private const val LAST_MINUTE = 1439

    /**
     * A time of day in the given format, which follows the 12 or 24-hour
     * choice made in the Android settings. Computed in UTC, so that it never
     * falls in the hour skipped by daylight saving time.
     */
    fun timeOfDay(minutes: Int, format: DateFormat): String {
        val utc = format.clone() as DateFormat
        utc.timeZone = TimeZone.getTimeZone("UTC")
        return utc.format(Date(minutes.coerceIn(0, LAST_MINUTE) * 60_000L))
    }
}
