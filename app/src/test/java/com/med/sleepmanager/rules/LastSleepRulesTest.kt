package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastSleepRulesTest {
    private data class Sleep(val endedAt: Long, val minutes: Long, val charged: Boolean = false)

    private fun pick(vararg sleeps: Sleep) =
        LastSleepRules.toShow(
            sleeps.toList(),
            { it.endedAt },
            { it.minutes * 60_000L },
            { it.charged }
        )

    @Test
    fun aShortSleepDoesNotHideTheNight() {
        val night = Sleep(endedAt = 1, minutes = 480)
        assertEquals(night, pick(night, Sleep(2, 0, charged = true), Sleep(3, 2)))
    }

    @Test
    fun aLongSleepOnTheChargerCounts() {
        val charging = Sleep(endedAt = 2, minutes = 480, charged = true)
        assertEquals(charging, pick(Sleep(1, 480), charging))
    }

    @Test
    fun aFirstShortTestIsShown() {
        val test = Sleep(endedAt = 1, minutes = 2)
        assertEquals(test, pick(test, Sleep(2, 0, charged = true)))
    }

    @Test
    fun nothingUsefulYet() {
        assertNull(pick(Sleep(1, 0, charged = true)))
        assertNull(pick())
    }
}
