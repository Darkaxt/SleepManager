package com.med.sleepmanager.device

import android.util.Log
import com.med.sleepmanager.rules.BatterySaverPolicy

/** Outcome of a `battery_saver_constants` write, judged by reading it back. */
enum class PolicyWriteResult { APPLIED, NOT_APPLIED, UNKNOWN }

/**
 * One way to change Battery Saver. [DeviceControlController] picks it. An
 * accepted write is no proof that it landed on either route, so every write is
 * confirmed by reading the value back.
 */
internal interface BatterySaverRoute {
    /** True only when Battery Saver was read back in the requested state. */
    fun setEnabled(enabled: Boolean): Boolean

    /** Writes a global setting, or deletes it for null. True when it was accepted. */
    fun writeSetting(key: String, value: String?): Boolean

    /** The value, or null when unset. No usable answer is a failure, never "unset". */
    fun readSetting(key: String): Result<String?>

    /**
     * Android marks a manually enabled Battery Saver as "sticky": it pauses
     * while charging, then comes back by itself when the charger is removed.
     * Clearing the flag keeps a sleep-only Battery Saver from coming back.
     */
    fun clearSticky(): Boolean {
        writeSetting(LOW_POWER_STICKY, "0")
        val actual = readSetting(LOW_POWER_STICKY).map { it ?: "null" }.getOrNull()
        val cleared = BatterySaverPolicy.isStickyCleared(actual)
        if (!cleared) {
            Log.w(TAG, "Battery Saver sticky flag not confirmed clear actual=$actual")
        }
        return cleared
    }

    fun constants(): Result<String?> = readSetting(CONSTANTS)

    /**
     * A failed read is UNKNOWN, never "applied" or "not applied", so callers
     * keep their ownership.
     */
    fun setConstants(value: String?): PolicyWriteResult {
        val written = writeSetting(CONSTANTS, value)
        if (!written) Log.e(TAG, "Battery Saver policy write failed value=$value")

        val actual = constants().getOrElse {
            Log.w(TAG, "Battery Saver policy unreadable after write", it)
            return PolicyWriteResult.UNKNOWN
        }
        if (actual == value) return PolicyWriteResult.APPLIED
        if (written) {
            Log.w(TAG, "Battery Saver policy verification failed expected=$value actual=$actual")
        }
        return PolicyWriteResult.NOT_APPLIED
    }

    companion object {
        const val LOW_POWER = "low_power"
        const val LOW_POWER_STICKY = "low_power_sticky"
        const val CONSTANTS = "battery_saver_constants"
        private const val TAG = "SleepManagerDeviceControl"
    }
}

/** Battery Saver through commands that the firmware runs for SleepManager. */
internal class BatterySaverCommands(
    /** Runs a command; its output keeps a literal "null", which means unset. */
    private val execute: (command: String) -> Result<String?>
) : BatterySaverRoute {
    override fun setEnabled(enabled: Boolean): Boolean {
        val result = execute("cmd power set-mode ${if (enabled) 1 else 0}")
        if (result.isFailure) {
            Log.e(
                TAG,
                "Battery Saver privileged write failed enabled=$enabled",
                result.exceptionOrNull()
            )
            return false
        }
        val actual = readSetting(BatterySaverRoute.LOW_POWER).getOrNull()
        if (actual != (if (enabled) "1" else "0")) {
            Log.w(TAG, "Battery Saver verification failed expected=$enabled actual=$actual")
            return false
        }
        return true
    }

    /** Only "0" and plain key=value lists reach here (see BatterySaverConstants): no quoting. */
    override fun writeSetting(key: String, value: String?): Boolean =
        execute(
            if (value == null) "settings delete global $key" else "settings put global $key $value"
        ).isSuccess

    /** `settings` prints "null" for an unset value; a lost answer is blank or missing. */
    override fun readSetting(key: String): Result<String?> =
        execute("settings get global $key").mapCatching { output ->
            when (val value = output?.trim()) {
                null, "" -> error("No output for $key")
                "null" -> null
                else -> value
            }
        }

    private companion object {
        const val TAG = "SleepManagerDeviceControl"
    }
}
