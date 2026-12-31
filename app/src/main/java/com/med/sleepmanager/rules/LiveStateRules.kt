package com.med.sleepmanager.rules

import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyStatus

/** What an app or a radio is doing right now, next to what sleep will do to it. */
internal enum class LiveState(val active: Boolean) {
    CONNECTED(true),
    NOT_CONNECTED(false),
    RUNNING(true),
    STOPPED(false),
    ON(true),
    OFF(false),
    ON_BATTERY(true),
    CHARGING(false),
    NOT_CHARGING(true)
}

/** Null means "not known": the screen then shows nothing rather than a guess. */
internal object LiveStateRules {
    fun tailscale(connected: Boolean?): LiveState? =
        connected?.let { if (it) LiveState.CONNECTED else LiveState.NOT_CONNECTED }

    fun syncthing(state: SyncthingController.RuntimeState?): LiveState? =
        when (state) {
            SyncthingController.RuntimeState.RUNNING -> LiveState.RUNNING
            SyncthingController.RuntimeState.STOPPED -> LiveState.STOPPED
            SyncthingController.RuntimeState.UNKNOWN, null -> null
        }

    fun raOfflineProxy(status: RaOfflineProxyStatus?): LiveState? =
        status?.let { if (it.running) LiveState.RUNNING else LiveState.STOPPED }

    fun onOff(on: Boolean?): LiveState? = on?.let { if (it) LiveState.ON else LiveState.OFF }

    /** "Only when unplugged" follows the battery, so a cable that does not charge is no obstacle. */
    fun power(power: PowerState): LiveState =
        when (power) {
            PowerState.ON_BATTERY -> LiveState.ON_BATTERY
            PowerState.CHARGING -> LiveState.CHARGING
            PowerState.PLUGGED_IN_NOT_CHARGING -> LiveState.NOT_CHARGING
        }
}
