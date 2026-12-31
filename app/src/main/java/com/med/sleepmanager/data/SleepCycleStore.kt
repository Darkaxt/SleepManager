package com.med.sleepmanager.data

import android.content.Context
import android.util.Log

object SleepCycleStore {
    private const val PREFS = "sleep_cycle_state"

    private const val KEY_ACTIVE = "active"
    private const val KEY_CYCLE_ID = "cycle_id"
    private const val KEY_STARTED_AT = "started_at"
    private const val KEY_HELPER_EXPECTED = "helper_expected"
    private const val KEY_HELPER_SLEEP_REQUESTED = "helper_sleep_requested"
    private const val KEY_HELPER_RESTORED = "helper_restored"
    private const val KEY_HELPER_CYCLE_ID = "helper_cycle_id"
    private const val KEY_HELPER_RESTORE_OUTSTANDING = "helper_restore_outstanding"
    private const val KEY_OWED_HELPER_CYCLE_ID = "owed_helper_cycle_id"
    private const val KEY_LAST_CYCLE_ID = "last_cycle_id"
    private const val KEY_WOKEN_0_9_1_3 = "woken"
    private const val KEY_WIFI_MANAGED = "wifi_managed"
    private const val KEY_BLUETOOTH_MANAGED = "bluetooth_managed"
    private const val KEY_WAKE_STARTED = "wake_started"
    private const val KEY_RESTORE_PROBLEM = "restore_problem"
    private const val CONNECTOR_PREFIX = "connector."
    private const val CONNECTOR_CHANGED_SUFFIX = ".changed"

    data class ConnectorChange(
        val connectorId: String,
        val restoreToken: String?
    )

    data class Snapshot(
        val active: Boolean,
        val cycleId: Long,
        val startedAt: Long,
        val helperExpected: Boolean,
        val helperSleepRequested: Boolean,
        val helperRestored: Boolean,
        val wifiManaged: Boolean,
        val bluetoothManaged: Boolean,
        /**
         * The id the Helper knows this radio sleep by: the cycle id, except in
         * a cycle saved by 0.9.1.3, which could give a second radio sleep of
         * the same cycle an id of its own.
         */
        val helperCycleId: Long = cycleId,
        /** The Helper was asked to restore the radios and has not answered. */
        val helperRestoreOutstanding: Boolean = false,
        /** The device really woke up since; only restores are left. */
        val wakeStarted: Boolean = false,
        /**
         * An earlier radio sleep that the Helper has not confirmed as restored,
         * 0 when there is none. The Helper settles it when it accepts this
         * cycle's sleep request; until then it is what a wake has to restore.
         */
        val owedHelperCycleId: Long = 0L
    ) {
        val helperRestoreNeeded: Boolean
            get() =
                active && helperExpected && !helperRestored &&
                    (helperSleepRequested || owedHelperCycleId != 0L)

        /** The radio sleep that a wake asks the Helper to restore. */
        val helperRestoreCycleId: Long
            get() =
                if (!helperSleepRequested && owedHelperCycleId != 0L) {
                    owedHelperCycleId
                } else {
                    helperCycleId
                }

        /**
         * The id a Helper answer must carry. While an earlier restore is owed,
         * a wake answer is about that one, a sleep answer about this cycle.
         */
        fun helperAnswerCycleId(restore: Boolean): Long =
            if (restore) helperRestoreCycleId else helperCycleId

        /** The device woke before the Helper was asked to change anything. */
        val helperNeverUsed: Boolean
            get() =
                active && helperExpected && !helperRestored && !helperRestoreNeeded
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * Apps that the previous sleep still has to restore stay on the list, with
     * the state they had before it: the next wake restores them. The same goes
     * for radios the Helper still owes. The cycle id is always higher than any
     * earlier one, so a late Helper answer is recognised as stale.
     */
    fun begin(
        context: Context,
        helperExpected: Boolean,
        wifiManaged: Boolean,
        bluetoothManaged: Boolean
    ): Snapshot {
        val now = System.currentTimeMillis()
        val before = current(context)
        val owedHelperCycleId =
            if (before.helperRestoreNeeded) before.helperRestoreCycleId else 0L
        val helperInvolved = helperExpected || owedHelperCycleId != 0L
        val cycleId = nextCycleId(now, before, prefs(context).getLong(KEY_LAST_CYCLE_ID, 0L))
        val stillToRestore =
            prefs(context).all.filterKeys { it.startsWith(CONNECTOR_PREFIX) }
        prefs(context).edit()
            .clear()
            .apply {
                stillToRestore.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> putBoolean(key, value)
                        is String -> putString(key, value)
                    }
                }
            }
            .putBoolean(KEY_ACTIVE, true)
            .putLong(KEY_CYCLE_ID, cycleId)
            .putLong(KEY_LAST_CYCLE_ID, cycleId)
            .putLong(KEY_STARTED_AT, now)
            .putBoolean(KEY_HELPER_EXPECTED, helperInvolved)
            .putBoolean(KEY_HELPER_SLEEP_REQUESTED, false)
            .putBoolean(KEY_HELPER_RESTORED, !helperInvolved)
            .putLong(KEY_HELPER_CYCLE_ID, cycleId)
            .putLong(KEY_OWED_HELPER_CYCLE_ID, owedHelperCycleId)
            .putBoolean(KEY_HELPER_RESTORE_OUTSTANDING, false)
            .putBoolean(KEY_WIFI_MANAGED, wifiManaged)
            .putBoolean(KEY_BLUETOOTH_MANAGED, bluetoothManaged)
            .commit()

        val snapshot = current(context)
        DiagnosticsCycleStore.attachTransaction(context, snapshot)
        return snapshot
    }

    internal fun nextCycleId(now: Long, before: Snapshot, lastCycleId: Long): Long =
        maxOf(now, lastCycleId + 1, before.cycleId + 1, before.helperCycleId + 1)

    fun current(context: Context): Snapshot {
        val p = prefs(context)
        val cycleId = p.getLong(KEY_CYCLE_ID, 0L)
        return Snapshot(
            active = p.getBoolean(KEY_ACTIVE, false),
            cycleId = cycleId,
            startedAt = p.getLong(KEY_STARTED_AT, 0L),
            helperExpected = p.getBoolean(KEY_HELPER_EXPECTED, false),
            helperSleepRequested = p.getBoolean(KEY_HELPER_SLEEP_REQUESTED, false),
            helperRestored = p.getBoolean(KEY_HELPER_RESTORED, true),
            wifiManaged = p.getBoolean(KEY_WIFI_MANAGED, false),
            bluetoothManaged = p.getBoolean(KEY_BLUETOOTH_MANAGED, false),
            helperCycleId = p.getLong(KEY_HELPER_CYCLE_ID, cycleId),
            helperRestoreOutstanding =
                p.getBoolean(KEY_HELPER_RESTORE_OUTSTANDING, false),
            // 0.9.1.3 saved the same fact under its own name.
            wakeStarted =
                p.getBoolean(KEY_WAKE_STARTED, p.getBoolean(KEY_WOKEN_0_9_1_3, false)),
            owedHelperCycleId = p.getLong(KEY_OWED_HELPER_CYCLE_ID, 0L)
        )
    }

    fun isActive(context: Context): Boolean = current(context).active

    /** From here on, the cycle only waits for what is not restored yet. */
    fun markWakeStarted(context: Context) {
        if (!isActive(context)) return
        prefs(context).edit().putBoolean(KEY_WAKE_STARTED, true).commit()
    }

    fun markHelperSleepRequested(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_HELPER_SLEEP_REQUESTED, true)
            .commit()
        DiagnosticsCycleStore.markHelperSleepRequested(context)
    }

    fun markHelperRestored(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_HELPER_RESTORED, true)
            .putBoolean(KEY_HELPER_RESTORE_OUTSTANDING, false)
            .remove(KEY_OWED_HELPER_CYCLE_ID)
            .commit()
        DiagnosticsCycleStore.markHelperRestored(context)
    }

    /** The Helper settled an earlier radio sleep; this cycle's own one goes on. */
    fun clearOwedHelperRestore(context: Context) {
        prefs(context).edit().remove(KEY_OWED_HELPER_CYCLE_ID).commit()
    }

    /**
     * The Helper refused this cycle's sleep request because it could not settle
     * the earlier one first: that one is again what a wake has to restore.
     */
    fun markHelperSleepRefused(context: Context) {
        if (current(context).owedHelperCycleId == 0L) return
        prefs(context).edit().putBoolean(KEY_HELPER_SLEEP_REQUESTED, false).commit()
    }

    fun setHelperRestoreOutstanding(context: Context, outstanding: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_HELPER_RESTORE_OUTSTANDING, outstanding)
            .commit()
    }

    fun recordConnectorChange(
        context: Context,
        connectorId: String,
        restoreToken: String?
    ) {
        if (!RestoreParticipants.isRegisteredConnector(connectorId)) {
            // Still recorded and still blocks completion; register it in
            // RestoreParticipants so wake, disable and Forget handle it.
            Log.w("SleepManager", "Connector change for unregistered restore participant: $connectorId")
        }
        prefs(context).edit()
            .putBoolean(connectorChangedKey(connectorId), true)
            .apply {
                if (restoreToken == null) remove(connectorTokenKey(connectorId))
                else putString(connectorTokenKey(connectorId), restoreToken)
            }
            .commit()
        DiagnosticsCycleStore.recordConnectorOwnership(
            context = context,
            connectorId = connectorId,
            restoreTokenPresent = restoreToken != null
        )
    }

    fun connectorChange(context: Context, connectorId: String): ConnectorChange? {
        val p = prefs(context)
        if (!p.getBoolean(connectorChangedKey(connectorId), false)) return null
        return ConnectorChange(
            connectorId = connectorId,
            restoreToken = p.getString(connectorTokenKey(connectorId), null)
        )
    }

    fun clearConnectorChange(context: Context, connectorId: String) {
        prefs(context).edit()
            .remove(connectorChangedKey(connectorId))
            .remove(connectorTokenKey(connectorId))
            .commit()
        DiagnosticsCycleStore.clearConnectorOwnership(context, connectorId)
    }

    fun hasConnectorChange(context: Context, connectorId: String): Boolean =
        prefs(context).getBoolean(connectorChangedKey(connectorId), false)

    fun hasPendingConnectorChanges(context: Context): Boolean =
        pendingConnectorIds(prefs(context).all).isNotEmpty()

    /**
     * Connector ids with a recorded change in a persisted [entries] snapshot.
     * Ids in [RestoreParticipants.RETIRED_CONNECTOR_IDS] are ignored: an
     * upgrade from 0.8.0.13 can leave them behind, and nothing restores them
     * any more, so they must not keep the cycle from completing.
     */
    internal fun pendingConnectorIds(entries: Map<String, *>): Set<String> =
        entries.mapNotNullTo(linkedSetOf()) { (key, value) ->
            if (
                value == true &&
                key.startsWith(CONNECTOR_PREFIX) &&
                key.endsWith(CONNECTOR_CHANGED_SUFFIX)
            ) {
                key.removePrefix(CONNECTOR_PREFIX)
                    .removeSuffix(CONNECTOR_CHANGED_SUFFIX)
                    .takeUnless { it in RestoreParticipants.RETIRED_CONNECTOR_IDS }
            } else {
                null
            }
        }

    /** Persisted keys that belong to retired connectors (changed flag and token). */
    internal fun retiredConnectorKeys(keys: Set<String>): Set<String> =
        keys.filterTo(linkedSetOf()) { key ->
            RestoreParticipants.RETIRED_CONNECTOR_IDS.any { id ->
                key.startsWith("$CONNECTOR_PREFIX$id.")
            }
        }

    /**
     * Drops ownership records of retired connectors left by 0.8.0.13. Safe to
     * call repeatedly; returns true if anything was removed.
     */
    fun dropRetiredConnectorChanges(context: Context): Boolean {
        val stale = retiredConnectorKeys(prefs(context).all.keys)
        if (stale.isEmpty()) return false
        prefs(context).edit()
            .apply { stale.forEach(::remove) }
            .commit()
        Log.i("SleepManager", "Dropped retired connector records: $stale")
        return true
    }

    fun markRestoreProblem(context: Context, message: String) {
        prefs(context).edit()
            .putString(KEY_RESTORE_PROBLEM, message)
            .commit()
        DiagnosticsCycleStore.markRestoreProblem(context, message)
    }

    fun restoreProblem(context: Context): String? =
        prefs(context).getString(KEY_RESTORE_PROBLEM, null)

    fun clearRestoreProblem(context: Context) {
        prefs(context).edit().remove(KEY_RESTORE_PROBLEM).commit()
        DiagnosticsCycleStore.clearRestoreProblem(context)
    }

    fun completeIfRestored(context: Context): Boolean {
        val snapshot = current(context)
        if (!snapshot.active) return true

        // Helper, every connector and direct radios: see RestoreParticipants.
        if (RestoreTransaction.cycleRestored(context, snapshot)) {
            DiagnosticsCycleStore.markRestorationComplete(
                context = context,
                transactionCycleId = snapshot.cycleId
            )
            clear(context)
            return true
        }
        return false
    }

    fun clear(context: Context) {
        // The last id stays, so a later cycle never repeats one the Helper knows.
        val lastCycleId =
            maxOf(prefs(context).getLong(KEY_LAST_CYCLE_ID, 0L), current(context).helperCycleId)
        prefs(context).edit()
            .clear()
            .putLong(KEY_LAST_CYCLE_ID, lastCycleId)
            .commit()
    }

    private fun connectorChangedKey(id: String) =
        "$CONNECTOR_PREFIX$id$CONNECTOR_CHANGED_SUFFIX"

    private fun connectorTokenKey(id: String) = "$CONNECTOR_PREFIX$id.token"
}
