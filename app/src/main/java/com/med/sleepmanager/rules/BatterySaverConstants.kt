package com.med.sleepmanager.rules

/**
 * Android's Battery Saver policy is read from the global setting
 * `battery_saver_constants` ("key=value,key=value"). On Android 10+ its
 * default policy forces the dark theme. When SleepManager turns Battery Saver
 * on for sleep and off on wake, that flips the system theme at the exact
 * moment apps resume, which can crash Quickstep behind a third-party home
 * app (for example Cocoon on AYN Thor).
 *
 * These helpers add `enable_night_mode=false` while keeping every other key.
 */
object BatterySaverConstants {
    const val NIGHT_MODE_KEY = "enable_night_mode"

    // Plain key=value lists only, so the value never needs shell quoting.
    private val SAFE_VALUE = Regex("[A-Za-z0-9_.,=-]*")

    fun isNightModeDisabled(value: String?): Boolean =
        entries(value).any { (key, setting) ->
            key == NIGHT_MODE_KEY && setting.equals("false", ignoreCase = true)
        }

    /**
     * Returns [original] with night mode disabled, or null when the current
     * value is not a plain key=value list and should be left untouched.
     */
    fun withNightModeDisabled(original: String?): String? {
        val current = original?.trim().orEmpty()
        if (!SAFE_VALUE.matches(current)) return null
        val kept = entries(current)
            .filterNot { (key, _) -> key == NIGHT_MODE_KEY }
            .map { (key, setting) -> "$key=$setting" }
        return (kept + "$NIGHT_MODE_KEY=false").joinToString(",")
    }

    private fun entries(value: String?): List<Pair<String, String>> =
        value.orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() && '=' in it }
            .map { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
}
