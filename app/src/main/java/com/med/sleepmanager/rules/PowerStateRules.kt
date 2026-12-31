package com.med.sleepmanager.rules

import com.med.sleepmanager.history.BatteryChargeStatus

/** Where the device takes its power from, as the screens describe it. */
enum class PowerState { ON_BATTERY, CHARGING, PLUGGED_IN_NOT_CHARGING }

object PowerStateRules {
    /**
     * A cable is not enough to charge: a weak charger, a computer or a charge limit can
     * leave the battery as it is, or even let it drain. Only Android's own answer says so;
     * when it gives none, a connected charger is taken to be charging.
     */
    fun state(plugged: Boolean, status: BatteryChargeStatus): PowerState =
        when {
            status == BatteryChargeStatus.CHARGING || status == BatteryChargeStatus.FULL ->
                PowerState.CHARGING
            !plugged -> PowerState.ON_BATTERY
            isNotCharging(status) -> PowerState.PLUGGED_IN_NOT_CHARGING
            else -> PowerState.CHARGING
        }

    fun isNotCharging(status: BatteryChargeStatus?): Boolean =
        status == BatteryChargeStatus.DISCHARGING || status == BatteryChargeStatus.NOT_CHARGING
}
