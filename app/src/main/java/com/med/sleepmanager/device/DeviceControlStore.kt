package com.med.sleepmanager.device

import android.content.Context

object DeviceControlStore {
    private const val PREFS = "device_control_state"

    private const val KEY_BATTERY_SAVER_OWNED = "battery_saver_owned"
    private const val KEY_BATTERY_SAVER_PREVIOUS = "battery_saver_previous"
    private const val KEY_BATTERY_SAVER_DEFERRED_FOR_POWER =
        "battery_saver_deferred_for_external_power"
    private const val KEY_BATTERY_SAVER_CONSTANTS_OWNED = "battery_saver_constants_owned"
    private const val KEY_BATTERY_SAVER_CONSTANTS_PREVIOUS = "battery_saver_constants_previous"
    private const val KEY_CHARGING_SEPARATION_OWNED = "charging_separation_owned"
    private const val KEY_CHARGING_SEPARATION_PREVIOUS = "charging_separation_previous"
    private const val KEY_PAUSED_GAMES = "paused_games"
    private const val KEY_GUARDED_APPS = "apps_guarded_from_cleaning"
    private const val KEY_OPEN_APP = "open_app_at_sleep"
    private const val KEY_OPEN_APP_SINCE = "open_app_at_sleep_since"
    private const val KEY_LAST_SERVICE_RECOVERY = "last_service_recovery"

    data class OwnedState(
        val owned: Boolean,
        val previous: Boolean
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun batterySaver(context: Context): OwnedState =
        OwnedState(
            owned = prefs(context).getBoolean(KEY_BATTERY_SAVER_OWNED, false),
            previous = prefs(context).getBoolean(KEY_BATTERY_SAVER_PREVIOUS, false)
        )

    /** False when the claim could not be written to disk. */
    fun takeBatterySaverOwnership(context: Context, previous: Boolean): Boolean =
        prefs(context).edit()
            .putBoolean(KEY_BATTERY_SAVER_OWNED, true)
            .putBoolean(KEY_BATTERY_SAVER_PREVIOUS, previous)
            .commit()

    fun clearBatterySaverOwnership(context: Context) {
        prefs(context).edit()
            .remove(KEY_BATTERY_SAVER_OWNED)
            .remove(KEY_BATTERY_SAVER_PREVIOUS)
            .commit()
    }

    /** The original `battery_saver_constants`, if SleepManager changed it. */
    data class OwnedConstants(val previous: String?)

    fun batterySaverConstants(context: Context): OwnedConstants? =
        if (prefs(context).getBoolean(KEY_BATTERY_SAVER_CONSTANTS_OWNED, false)) {
            OwnedConstants(prefs(context).getString(KEY_BATTERY_SAVER_CONSTANTS_PREVIOUS, null))
        } else {
            null
        }

    /** False when the claim could not be written to disk. */
    fun takeBatterySaverConstantsOwnership(context: Context, previous: String?): Boolean =
        prefs(context).edit()
            .putBoolean(KEY_BATTERY_SAVER_CONSTANTS_OWNED, true)
            .apply {
                if (previous == null) {
                    remove(KEY_BATTERY_SAVER_CONSTANTS_PREVIOUS)
                } else {
                    putString(KEY_BATTERY_SAVER_CONSTANTS_PREVIOUS, previous)
                }
            }
            .commit()

    fun clearBatterySaverConstantsOwnership(context: Context) {
        prefs(context).edit()
            .remove(KEY_BATTERY_SAVER_CONSTANTS_OWNED)
            .remove(KEY_BATTERY_SAVER_CONSTANTS_PREVIOUS)
            .commit()
    }

    fun batterySaverDeferredForExternalPower(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BATTERY_SAVER_DEFERRED_FOR_POWER, false)

    fun setBatterySaverDeferredForExternalPower(
        context: Context,
        deferred: Boolean
    ) {
        prefs(context).edit()
            .apply {
                if (deferred) {
                    putBoolean(KEY_BATTERY_SAVER_DEFERRED_FOR_POWER, true)
                } else {
                    remove(KEY_BATTERY_SAVER_DEFERRED_FOR_POWER)
                }
            }
            .commit()
    }

    fun chargingSeparation(context: Context): OwnedState =
        OwnedState(
            owned = prefs(context).getBoolean(KEY_CHARGING_SEPARATION_OWNED, false),
            previous = prefs(context).getBoolean(KEY_CHARGING_SEPARATION_PREVIOUS, false)
        )

    fun takeChargingSeparationOwnership(context: Context, previous: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_CHARGING_SEPARATION_OWNED, true)
            .putBoolean(KEY_CHARGING_SEPARATION_PREVIOUS, previous)
            .commit()
    }

    fun clearChargingSeparationOwnership(context: Context) {
        prefs(context).edit()
            .remove(KEY_CHARGING_SEPARATION_OWNED)
            .remove(KEY_CHARGING_SEPARATION_PREVIOUS)
            .commit()
    }

    /** Apps SleepManager paused for sleep and still has to resume. */
    fun pausedGames(context: Context): List<PausedGame> =
        prefs(context).getStringSet(KEY_PAUSED_GAMES, null)
            .orEmpty()
            .mapNotNull(PausedGame::decode)

    fun addPausedGame(context: Context, game: PausedGame) =
        savePausedGames(context, pausedGames(context) + game)

    fun removePausedGame(context: Context, game: PausedGame) =
        savePausedGames(context, pausedGames(context) - game)

    private fun savePausedGames(context: Context, games: List<PausedGame>) {
        prefs(context).edit()
            .putStringSet(KEY_PAUSED_GAMES, games.map(PausedGame::encode).toSet())
            .commit()
    }

    /** Apps SleepManager added to the firmware's ignore list for this sleep. */
    fun guardedApps(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_GUARDED_APPS, null).orEmpty().toSet()

    fun setGuardedApps(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_GUARDED_APPS, packages).commit()
    }

    data class OpenApp(val packageName: String, val sleepStartedAt: Long)

    fun openAppAtSleep(context: Context): OpenApp? =
        prefs(context).getString(KEY_OPEN_APP, null)
            ?.let { OpenApp(it, prefs(context).getLong(KEY_OPEN_APP_SINCE, 0L)) }

    fun setOpenAppAtSleep(context: Context, app: OpenApp?) {
        prefs(context).edit()
            .apply {
                if (app == null) {
                    remove(KEY_OPEN_APP).remove(KEY_OPEN_APP_SINCE)
                } else {
                    putString(KEY_OPEN_APP, app.packageName)
                    putLong(KEY_OPEN_APP_SINCE, app.sleepStartedAt)
                }
            }
            .commit()
    }

    fun recordServiceRecovery(context: Context, message: String) {
        prefs(context).edit()
            .putString(KEY_LAST_SERVICE_RECOVERY, message)
            .commit()
    }

    fun lastServiceRecovery(context: Context): String? =
        prefs(context).getString(KEY_LAST_SERVICE_RECOVERY, null)
}
