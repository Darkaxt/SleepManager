package com.med.sleepmanager.rules

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleRulesTest {
    private fun format(pattern: String, zone: String = "Europe/Paris") =
        SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone(zone) }

    @Test fun followsTheFormatOfTheDevice() {
        assertEquals("22:30", ScheduleRules.timeOfDay(1350, format("HH:mm")))
        assertEquals("10:30 PM", ScheduleRules.timeOfDay(1350, format("h:mm a")))
    }

    @Test fun midnightAndOutOfRangeValuesStayWithinTheDay() {
        assertEquals("00:00", ScheduleRules.timeOfDay(0, format("HH:mm")))
        assertEquals("00:00", ScheduleRules.timeOfDay(-5, format("HH:mm")))
        assertEquals("23:59", ScheduleRules.timeOfDay(5_000, format("HH:mm")))
    }

    @Test fun theTimeZoneChangesNothingAndIsKept() {
        val format = format("HH:mm", "Asia/Tokyo")
        assertEquals("02:30", ScheduleRules.timeOfDay(150, format))
        assertEquals("Asia/Tokyo", format.timeZone.id)
    }
}
