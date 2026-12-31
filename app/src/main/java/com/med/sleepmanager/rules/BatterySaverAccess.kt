package com.med.sleepmanager.rules

/** How SleepManager can turn Battery Saver on and off on this device. */
enum class BatterySaverAccess {
    /** The firmware runs the command for SleepManager. */
    DIRECT,

    /** Android lets SleepManager change the setting itself. */
    PERMISSION,

    /** Not yet, but a firmware page can give that permission once. */
    NEEDS_SETUP,

    NONE;

    val ready: Boolean
        get() = this == DIRECT || this == PERMISSION

    companion object {
        fun of(
            directControl: Boolean,
            permissionGranted: Boolean,
            setupPageAvailable: Boolean
        ): BatterySaverAccess =
            when {
                directControl -> DIRECT
                permissionGranted -> PERMISSION
                setupPageAvailable -> NEEDS_SETUP
                else -> NONE
            }
    }
}
