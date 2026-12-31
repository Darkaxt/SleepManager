package com.med.sleepmanager.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepChargingRulesTest {
    private val night = 8 * 60 * 60_000L

    private fun charged(
        started: Boolean = false,
        pluggedInForMs: Long? = null,
        durationMs: Long = night,
        atEnd: Boolean = true,
        gained: Boolean = false
    ) = SleepChargingRules.chargedDuringSleep(started, pluggedInForMs, durationMs, atEnd, gained)

    @Test
    fun pluggingInToWakeTheDeviceIsNotCharging() {
        assertFalse(charged(pluggedInForMs = 20L))
        assertFalse(charged(pluggedInForMs = 45_000L))
        // The wake can be handled before Android announces the charger.
        assertFalse(charged(pluggedInForMs = null))
    }

    @Test
    fun aRealChargeStillCounts() {
        assertTrue(charged(started = true, atEnd = false))
        assertTrue(charged(pluggedInForMs = 10 * 60_000L))
        // Plugged in, then unplugged before the wake.
        assertTrue(charged(pluggedInForMs = 60 * 60_000L, atEnd = false))
    }

    @Test
    fun mostOfAShortSleepOnTheChargerCounts() {
        assertTrue(charged(pluggedInForMs = 30_000L, durationMs = 40_000L))
        assertFalse(charged(pluggedInForMs = 20L, durationMs = 40_000L))
    }

    @Test
    fun aChargeThatWasMissedShowsInTheBattery() {
        assertTrue(charged(gained = true))
        assertFalse(charged(atEnd = false, gained = true))
    }

    @Test
    fun aRestartedClockIsNotTrusted() {
        assertTrue(charged(pluggedInForMs = -1L))
    }

    @Test
    fun aSleepOnBatteryIsNotCharging() {
        assertFalse(charged(atEnd = false))
    }
}
