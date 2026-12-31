package com.med.sleepmanager.rules

import com.med.sleepmanager.history.BatteryChargeStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PowerStateRulesTest {
    private fun state(plugged: Boolean, status: BatteryChargeStatus) =
        PowerStateRules.state(plugged, status)

    @Test
    fun aCableThatDoesNotChargeIsNotCharging() {
        val expected = PowerState.PLUGGED_IN_NOT_CHARGING
        assertEquals(expected, state(true, BatteryChargeStatus.DISCHARGING))
        assertEquals(expected, state(true, BatteryChargeStatus.NOT_CHARGING))
    }

    @Test
    fun aChargerThatWorksOrSaysNothingIsCharging() {
        listOf(BatteryChargeStatus.CHARGING, BatteryChargeStatus.FULL, BatteryChargeStatus.UNKNOWN)
            .forEach { assertEquals(PowerState.CHARGING, state(true, it)) }
    }

    @Test
    fun withoutACableTheDeviceIsOnBattery() {
        listOf(
            BatteryChargeStatus.DISCHARGING,
            BatteryChargeStatus.NOT_CHARGING,
            BatteryChargeStatus.UNKNOWN
        ).forEach { assertEquals(PowerState.ON_BATTERY, state(false, it)) }
    }
}
