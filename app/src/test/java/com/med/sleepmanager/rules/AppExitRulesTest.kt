package com.med.sleepmanager.rules

import com.med.sleepmanager.rules.AppExitRules.Cause
import java.text.SimpleDateFormat
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppExitRulesTest {
    private val sleep =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse("2026-12-24 01:16:00")!!.time

    private fun output(time: String, reason: String) =
        "timestamp=$time.123 ;reason=$reason;"

    @Test
    fun namesTheCauseOfAnExitDuringSleep() {
        val during = "2026-12-24 03:00:00"
        assertEquals(Cause.LOW_MEMORY, AppExitRules.cause(output(during, "3 (LOW_MEMORY)"), sleep))
        assertEquals(Cause.LOW_MEMORY, AppExitRules.cause(output(during, "3 (LOW MEMORY)"), sleep))
        assertEquals(Cause.CRASHED, AppExitRules.cause(output(during, "4 (APP CRASH(EXCEPTION))"), sleep))
        assertEquals(Cause.CRASHED, AppExitRules.cause(output(during, "5 (CRASH_NATIVE)"), sleep))
        assertEquals(Cause.CLOSED_BY_SYSTEM, AppExitRules.cause(output(during, "10 (USER REQUESTED)"), sleep))
    }

    @Test
    fun anOlderExitIsNotTheCause() {
        assertEquals(
            Cause.UNKNOWN,
            AppExitRules.cause(output("2026-12-23 20:00:00", "3 (LOW_MEMORY)"), sleep)
        )
        assertEquals(Cause.UNKNOWN, AppExitRules.cause(null, sleep))
    }
}
