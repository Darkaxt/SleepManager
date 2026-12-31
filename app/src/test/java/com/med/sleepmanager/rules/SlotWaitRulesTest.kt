package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotWaitRulesTest {
    private val minute = 60_000L

    @Test
    fun aSaveAboutToStartIsNotMissed() {
        assertEquals(SlotWaitDecision.Settle(3_000L), decide(idle(), waited = 0L))
        assertEquals(SlotWaitDecision.Settle(1_000L), decide(idle(), waited = 2_000L, idle = 2_000L))
        assertEquals(SlotWaitDecision.Ready, decide(idle(), waited = 3_000L, idle = 3_000L))
        assertEquals(
            SlotWaitDecision.Wait(minute - 3_000L, keepAwake = true),
            decide(busy(SlotWork.SAVE), waited = 3_000L)
        )
    }

    @Test
    fun noAnswerNeverHoldsTheSleep() {
        assertEquals(SlotWaitDecision.Ready, decide(null, waited = 0L))
        assertEquals(SlotWaitDecision.Ready, decide(null, waited = 10 * minute))
    }

    @Test
    fun eachKindOfWorkHasItsLimit() {
        val limits = mapOf(
            SlotWork.SAVE to 1L,
            SlotWork.ACHIEVEMENTS to 1L,
            SlotWork.CACHE to 5L,
            SlotWork.DOWNLOAD to 30L,
            SlotWork.OTHER to 1L
        )
        assertEquals(SlotWork.entries.toSet(), limits.keys)
        limits.forEach { (work, minutes) ->
            assertEquals(
                SlotWaitDecision.Wait(1L, keepAwake = work != SlotWork.DOWNLOAD),
                decide(busy(work), waited = minutes * minute - 1L)
            )
            assertEquals(SlotWaitDecision.TooLong, decide(busy(work), waited = minutes * minute))
        }
    }

    @Test
    fun theLongestWaitWins() {
        assertEquals(
            SlotWaitDecision.Wait(28 * minute, keepAwake = false),
            decide(busy(SlotWork.SAVE, SlotWork.DOWNLOAD), waited = 2 * minute)
        )
        // The download ended first: the save has had its minute.
        assertEquals(SlotWaitDecision.TooLong, decide(busy(SlotWork.SAVE), waited = 2 * minute))
    }

    @Test
    fun onlyADownloadGoesOnWhilePluggedIn() {
        assertEquals(
            SlotWaitDecision.Wait(30 * minute, keepAwake = false),
            decide(busy(SlotWork.DOWNLOAD), waited = 45 * minute, plugged = true)
        )
        assertEquals(
            SlotWaitDecision.Wait(10 * minute, keepAwake = false),
            decide(busy(SlotWork.DOWNLOAD), waited = 350 * minute, plugged = true)
        )
        assertEquals(
            SlotWaitDecision.TooLong,
            decide(busy(SlotWork.DOWNLOAD), waited = 360 * minute, plugged = true)
        )
        // Unplugged after more than 30 minutes.
        assertEquals(SlotWaitDecision.TooLong, decide(busy(SlotWork.DOWNLOAD), waited = 45 * minute))
        assertEquals(
            SlotWaitDecision.TooLong,
            decide(busy(SlotWork.CACHE), waited = 5 * minute, plugged = true)
        )
    }

    @Test
    fun thereIsNoWaitWhenTheNetworkStays() {
        fun wait(
            enabled: Boolean = true,
            available: Boolean = true,
            wifi: Boolean = false,
            vpn: Boolean = false,
            saver: Boolean = false
        ) = SlotWaitRules.shouldWait(enabled, available, wifi, vpn, saver)

        assertFalse(wait())
        assertTrue(wait(wifi = true))
        assertTrue(wait(vpn = true))
        assertTrue(wait(saver = true))
        assertFalse(wait(enabled = false, wifi = true))
        assertFalse(wait(available = false, wifi = true))
    }

    @Test
    fun durations() {
        assertEquals("1 s", SlotWaitRules.duration(200L))
        assertEquals("45 s", SlotWaitRules.duration(45_900L))
        assertEquals("1 min", SlotWaitRules.duration(minute))
        assertEquals("30 min", SlotWaitRules.duration(30 * minute + 900L))
    }

    private fun idle() = SlotStatus(emptySet())
    private fun busy(vararg work: SlotWork) = SlotStatus(work.toSet())
    private fun decide(
        status: SlotStatus?,
        waited: Long,
        idle: Long? = null,
        plugged: Boolean = false
    ) = SlotWaitRules.decide(status, waited, idle, plugged)
}
