package com.med.sleepmanager.rules

enum class SleepEffect {
    /** Changed for the sleep, then put back. */
    CHANGED_THEN_BACK,

    /** Already in the state sleep would give it, so nothing changes. */
    ALREADY_THERE,

    /** Changed for the sleep, but its state now is not known. */
    CHANGED_STATE_UNKNOWN,

    /** The option is off. */
    LEFT_ALONE
}

/** What sleep will really do to a radio or to Battery Saver, given its state now. */
object RadioTextRules {
    fun effect(managed: Boolean, on: Boolean?, onDuringSleep: Boolean): SleepEffect =
        when {
            !managed -> SleepEffect.LEFT_ALONE
            on == null -> SleepEffect.CHANGED_STATE_UNKNOWN
            on == onDuringSleep -> SleepEffect.ALREADY_THERE
            else -> SleepEffect.CHANGED_THEN_BACK
        }
}
