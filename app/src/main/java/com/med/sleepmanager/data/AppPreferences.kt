package com.med.sleepmanager.data

import android.content.Context
import com.med.sleepmanager.api.SleepManagerStatusProvider

object AppPreferences {
    private const val PREFS = "sleep_manager"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_WIFI = "wifi"
    private const val KEY_BLUETOOTH = "bluetooth"
    private const val KEY_BATTERY_SAVER_ACTION = "battery_saver_action"
    private const val KEY_PAUSE_GAME = "pause_game_during_sleep"
    private const val KEY_HIDE_FROM_RECENTS = "hide_from_recents"
    private const val KEY_CLOSE_APPS = "close_apps_during_sleep"
    private const val KEY_WARN_BLOCKED = "warn_when_sleep_is_blocked"
    private const val KEY_ALLOWED_BLOCKERS = "apps_allowed_to_block_sleep"
    private const val KEY_PROTECT_OPEN_APP = "protect_open_app_from_cleaning"
    private const val KEY_RESTORE_FULL_SCREEN = "restore_full_screen_on_wake"
    private const val KEY_CHARGING_SEPARATION_LID = "charging_separation_lid"
    private const val KEY_SYNCTHING = "syncthing"
    private const val KEY_TAILSCALE = "tailscale"
    private const val KEY_RA_OFFLINE_PROXY = "raofflineproxy"
    private const val KEY_WAIT_FOR_SLOT = "wait_for_slot"
    // Keep the original persisted key names so existing 0.6.x installs retain
    // their clamshell settings after the code-level generic naming cleanup.
    private const val KEY_LEGACY_THOR_PROTECTION = "thor_protection"
    private const val KEY_LEGACY_THOR_DOCK_DISCONNECT_SLEEP = "thor_dock_disconnect_sleep"
    private const val KEY_LEGACY_THOR_CLOSED_POWER_SLEEP = "thor_closed_power_sleep"
    private const val KEY_SLEEP_GRACE_MS = "sleep_grace_ms"
    private const val KEY_CUSTOM_DELAY_ENABLED = "custom_delay_enabled"
    private const val KEY_CUSTOM_DELAY_MS = "custom_delay_ms"
    private const val KEY_BATTERY_CONDITION_ENABLED = "battery_condition_enabled"
    private const val KEY_BATTERY_BELOW_PERCENT = "battery_below_percent"
    private const val KEY_NOT_CHARGING_ONLY = "not_charging_only"
    private const val KEY_BATTERY_SAVER_MODE = "battery_saver_mode"
    private const val KEY_SCHEDULE_ENABLED = "schedule_enabled"
    private const val KEY_SCHEDULE_START_MINUTES = "schedule_start_minutes"
    private const val KEY_SCHEDULE_END_MINUTES = "schedule_end_minutes"
    private const val KEY_SETUP_COMPLETE = "setup_complete"
    private const val KEY_SELECTED_SYNCTHING = "selected_syncthing"
    private const val KEY_AUTOMATIC_UPDATE_CHECKS = "automatic_update_checks"
    private const val KEY_USE_SYSTEM_COLORS = "use_system_colors"
    private const val KEY_ADVANCED_DIAGNOSTICS = "advanced_diagnostics"
    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = prefs(context).getBoolean(KEY_ENABLED, false)
    fun setEnabled(context: Context, value: Boolean) {
        val preferences = prefs(context)
        if (preferences.getBoolean(KEY_ENABLED, false) == value) return
        preferences.edit().putBoolean(KEY_ENABLED, value).apply()
        SleepManagerStatusProvider.notifyChanged(context)
    }

    fun manageWifi(context: Context) = prefs(context).getBoolean(KEY_WIFI, false)
    fun setManageWifi(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_WIFI, value).apply()

    fun manageBluetooth(context: Context) = prefs(context).getBoolean(KEY_BLUETOOTH, false)
    fun setManageBluetooth(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_BLUETOOTH, value).apply()

    fun manageBatterySaver(context: Context) =
        prefs(context).getBoolean(KEY_BATTERY_SAVER_ACTION, false)

    fun setManageBatterySaver(context: Context, value: Boolean) {
        val editor = prefs(context).edit()
            .putBoolean(KEY_BATTERY_SAVER_ACTION, value)
        if (value) {
            editor.putString(KEY_BATTERY_SAVER_MODE, BATTERY_SAVER_IGNORE)
        }
        editor.apply()
    }

    fun pauseGameDuringSleep(context: Context) =
        prefs(context).getBoolean(KEY_PAUSE_GAME, false)

    fun setPauseGameDuringSleep(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_PAUSE_GAME, value).apply()

    fun restoreFullScreenOnWake(context: Context) =
        prefs(context).getBoolean(KEY_RESTORE_FULL_SCREEN, false)

    fun setRestoreFullScreenOnWake(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_RESTORE_FULL_SCREEN, value).apply()

    /** Apps the user chose to close each time the device sleeps. */
    fun closeAppsDuringSleep(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_CLOSE_APPS, null).orEmpty().toSet()

    fun setCloseAppDuringSleep(context: Context, packageName: String, close: Boolean) {
        val apps = closeAppsDuringSleep(context)
        prefs(context).edit()
            .putStringSet(KEY_CLOSE_APPS, if (close) apps + packageName else apps - packageName)
            .apply()
    }

    fun warnWhenSleepIsBlocked(context: Context) =
        prefs(context).getBoolean(KEY_WARN_BLOCKED, true)

    fun setWarnWhenSleepIsBlocked(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_WARN_BLOCKED, value).apply()

    /** Apps the user prefers to keep open although they keep the device awake. */
    fun appsAllowedToBlockSleep(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_ALLOWED_BLOCKERS, null).orEmpty().toSet()

    fun allowAppToBlockSleep(context: Context, packageName: String) =
        prefs(context).edit()
            .putStringSet(KEY_ALLOWED_BLOCKERS, appsAllowedToBlockSleep(context) + packageName)
            .apply()

    fun protectOpenAppFromCleaning(context: Context) =
        prefs(context).getBoolean(KEY_PROTECT_OPEN_APP, true)

    fun setProtectOpenAppFromCleaning(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_PROTECT_OPEN_APP, value).apply()

    /** For handhelds that stop SleepManager when it is swiped away. */
    fun hideFromRecents(context: Context) =
        prefs(context).getBoolean(KEY_HIDE_FROM_RECENTS, false)

    fun setHideFromRecents(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_HIDE_FROM_RECENTS, value).apply()

    fun manageChargingSeparationWithLid(context: Context) =
        prefs(context).getBoolean(KEY_CHARGING_SEPARATION_LID, false)

    fun setManageChargingSeparationWithLid(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_CHARGING_SEPARATION_LID, value).apply()

    fun manageSyncthing(context: Context) = prefs(context).getBoolean(KEY_SYNCTHING, false)
    fun setManageSyncthing(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_SYNCTHING, value).apply()

    fun manageTailscale(context: Context) =
        prefs(context).getBoolean(KEY_TAILSCALE, false)

    fun setManageTailscale(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_TAILSCALE, value).apply()

    fun manageRaOfflineProxy(context: Context) =
        prefs(context).getBoolean(KEY_RA_OFFLINE_PROXY, false)

    fun setManageRaOfflineProxy(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_RA_OFFLINE_PROXY, value).apply()

    /** On from the start: it only matters once slot. can say that it is busy. */
    fun waitForSlot(context: Context) =
        prefs(context).getBoolean(KEY_WAIT_FOR_SLOT, true)

    fun setWaitForSlot(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_WAIT_FOR_SLOT, value).apply()

    fun manageClosedLidProtection(context: Context) =
        prefs(context).getBoolean(KEY_LEGACY_THOR_PROTECTION, false)

    fun setManageClosedLidProtection(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_LEGACY_THOR_PROTECTION, value).apply()

    fun dockDisconnectSleeps(context: Context) =
        prefs(context).getBoolean(KEY_LEGACY_THOR_DOCK_DISCONNECT_SLEEP, false)

    fun setDockDisconnectSleeps(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_LEGACY_THOR_DOCK_DISCONNECT_SLEEP, value).apply()

    fun closedLidPowerSleeps(context: Context) =
        prefs(context).getBoolean(KEY_LEGACY_THOR_CLOSED_POWER_SLEEP, false)

    fun setClosedLidPowerSleeps(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_LEGACY_THOR_CLOSED_POWER_SLEEP, value).apply()

    fun sleepGraceMs(context: Context): Long {
        val value = prefs(context).getLong(KEY_SLEEP_GRACE_MS, 0L)
        return if (value in setOf(0L, 3000L, 5000L, 10000L)) value else 0L
    }

    fun setSleepGraceMs(context: Context, value: Long) {
        val safeValue = if (value in setOf(0L, 3000L, 5000L, 10000L)) value else 0L
        prefs(context).edit().putLong(KEY_SLEEP_GRACE_MS, safeValue).apply()
    }

    fun customDelayEnabled(context: Context) =
        prefs(context).getBoolean(KEY_CUSTOM_DELAY_ENABLED, false)

    fun setCustomDelayEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_CUSTOM_DELAY_ENABLED, value).apply()

    fun customDelayMs(context: Context): Long {
        val value = prefs(context).getLong(KEY_CUSTOM_DELAY_MS, 60_000L)
        return if (value in CUSTOM_DELAY_VALUES) value else 60_000L
    }

    fun setCustomDelayMs(context: Context, value: Long) {
        val safeValue = if (value in CUSTOM_DELAY_VALUES) value else 60_000L
        prefs(context).edit().putLong(KEY_CUSTOM_DELAY_MS, safeValue).apply()
    }

    fun effectiveSleepDelayMs(context: Context): Long =
        if (customDelayEnabled(context)) customDelayMs(context) else sleepGraceMs(context)

    fun batteryConditionEnabled(context: Context) =
        prefs(context).getBoolean(KEY_BATTERY_CONDITION_ENABLED, false)

    fun setBatteryConditionEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_BATTERY_CONDITION_ENABLED, value).apply()

    fun batteryBelowPercent(context: Context): Int =
        prefs(context).getInt(KEY_BATTERY_BELOW_PERCENT, 30).coerceIn(5, 95)

    fun setBatteryBelowPercent(context: Context, value: Int) =
        prefs(context).edit().putInt(KEY_BATTERY_BELOW_PERCENT, value.coerceIn(5, 95)).apply()

    fun notChargingOnly(context: Context) =
        prefs(context).getBoolean(KEY_NOT_CHARGING_ONLY, false)

    fun setNotChargingOnly(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_NOT_CHARGING_ONLY, value).apply()

    fun batterySaverMode(context: Context): String {
        val value = prefs(context).getString(KEY_BATTERY_SAVER_MODE, BATTERY_SAVER_IGNORE)
        return if (value in BATTERY_SAVER_MODES) value!! else BATTERY_SAVER_IGNORE
    }

    fun setBatterySaverMode(context: Context, value: String) {
        val safeValue = if (value in BATTERY_SAVER_MODES) value else BATTERY_SAVER_IGNORE
        val editor =
            prefs(context).edit()
                .putString(KEY_BATTERY_SAVER_MODE, safeValue)
        if (safeValue != BATTERY_SAVER_IGNORE) {
            editor.putBoolean(KEY_BATTERY_SAVER_ACTION, false)
        }
        editor.apply()
    }

    fun scheduleEnabled(context: Context) =
        prefs(context).getBoolean(KEY_SCHEDULE_ENABLED, false)

    fun setScheduleEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_SCHEDULE_ENABLED, value).apply()

    fun scheduleStartMinutes(context: Context): Int =
        prefs(context).getInt(KEY_SCHEDULE_START_MINUTES, 23 * 60).coerceIn(0, 1439)

    fun setScheduleStartMinutes(context: Context, value: Int) =
        prefs(context).edit().putInt(KEY_SCHEDULE_START_MINUTES, value.coerceIn(0, 1439)).apply()

    fun scheduleEndMinutes(context: Context): Int =
        prefs(context).getInt(KEY_SCHEDULE_END_MINUTES, 7 * 60).coerceIn(0, 1439)

    fun setScheduleEndMinutes(context: Context, value: Int) =
        prefs(context).edit().putInt(KEY_SCHEDULE_END_MINUTES, value.coerceIn(0, 1439)).apply()

    const val BATTERY_SAVER_IGNORE = "ignore"
    const val BATTERY_SAVER_ON = "on"
    const val BATTERY_SAVER_OFF = "off"

    private val CUSTOM_DELAY_VALUES =
        setOf(60_000L, 120_000L, 180_000L, 300_000L, 600_000L, 900_000L, 1_800_000L, 3_600_000L)
    private val BATTERY_SAVER_MODES =
        setOf(BATTERY_SAVER_IGNORE, BATTERY_SAVER_ON, BATTERY_SAVER_OFF)

    fun isSetupComplete(context: Context) =
        prefs(context).getBoolean(KEY_SETUP_COMPLETE, false)

    fun setSetupComplete(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_SETUP_COMPLETE, value).apply()

    fun getSelectedSyncthing(context: Context): String? =
        prefs(context).getString(KEY_SELECTED_SYNCTHING, null)

    fun setSelectedSyncthing(context: Context, packageName: String?) {
        val editor = prefs(context).edit()
        if (packageName.isNullOrBlank()) editor.remove(KEY_SELECTED_SYNCTHING)
        else editor.putString(KEY_SELECTED_SYNCTHING, packageName)
        editor.apply()
    }

    fun automaticUpdateChecks(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTOMATIC_UPDATE_CHECKS, true)

    fun setAutomaticUpdateChecks(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_AUTOMATIC_UPDATE_CHECKS, value).apply()

    fun useSystemColors(context: Context): Boolean =
        prefs(context).getBoolean(KEY_USE_SYSTEM_COLORS, false)

    fun setUseSystemColors(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_USE_SYSTEM_COLORS, value).apply()

    fun advancedDiagnosticsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ADVANCED_DIAGNOSTICS, false)

    fun setAdvancedDiagnosticsEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_ADVANCED_DIAGNOSTICS, value).apply()

}
