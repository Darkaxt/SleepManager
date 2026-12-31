package com.med.sleepmanager.rules

/** Tells a sleep on the charger from one that ended because the charger was plugged in. */
object SleepChargingRules {
    private const val JUST_PLUGGED_IN_MS = 60_000L

    /**
     * Many devices wake up when they are plugged in: the sleep before it was still on
     * battery. A short sleep allows less, so that charging never makes up most of it.
     *
     * [pluggedInForMs] is null when no charger was seen during the sleep. If one is
     * connected at the end all the same, it either comes with the wake or was missed;
     * only the second can have filled the battery.
     */
    fun chargedDuringSleep(
        startedCharging: Boolean,
        pluggedInForMs: Long?,
        durationMs: Long,
        chargingAtEnd: Boolean,
        batteryGained: Boolean
    ): Boolean =
        when {
            startedCharging -> true
            pluggedInForMs != null ->
                pluggedInForMs < 0L || pluggedInForMs > minOf(JUST_PLUGGED_IN_MS, durationMs / 10)
            else -> chargingAtEnd && batteryGained
        }
}
