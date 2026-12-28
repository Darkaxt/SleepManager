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
    private const val KEY_WOKEN = "woken"
    private const val KEY_WIFI_MANAGED = "wifi_managed"
    private const val KEY_BLUETOOTH_MANAGED = "bluetooth_managed"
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
         * The id the Helper knows this radio sleep by. The cycle id at first;
         * [reopenSleep] replaces it, so answers to an earlier radio sleep
         * of the same cycle are recognised as stale.
         */
        val helperCycleId: Long = cycleId,
        /** The Helper was asked to restore the radios and has not answered. */
        val helperRestoreOutstanding: Boolean = false,
        /** A real wake has started restoring this cycle since its last sleep. */
        val woken: Boolean = false
    ) {
        val helperRestoreNeeded: Boolean
            get() = active && helperExpected && helperSleepRequested && !helperRestored
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun begin(
        context: Context,
        helperExpected: Boolean,
        wifiManaged: Boolean,
        bluetoothManaged: Boolean
    ): Snapshot {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .clear()
            .putBoolean(KEY_ACTIVE, true)
            .putLong(KEY_CYCLE_ID, now)
            .putLong(KEY_STARTED_AT, now)
            .putBoolean(KEY_HELPER_EXPECTED, helperExpected)
            .putBoolean(KEY_HELPER_SLEEP_REQUESTED, false)
            .putBoolean(KEY_HELPER_RESTORED, !helperExpected)
            .putLong(KEY_HELPER_CYCLE_ID, now)
            .putBoolean(KEY_HELPER_RESTORE_OUTSTANDING, false)
            .putBoolean(KEY_WIFI_MANAGED, wifiManaged)
            .putBoolean(KEY_BLUETOOTH_MANAGED, bluetoothManaged)
            .commit()

        val snapshot = current(context)
        DiagnosticsCycleStore.attachTransaction(context, snapshot)
        return snapshot
    }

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
            woken = p.getBoolean(KEY_WOKEN, false)
        )
    }

    fun isActive(context: Context): Boolean = current(context).active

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
            .commit()
        DiagnosticsCycleStore.markHelperRestored(context)
    }

    fun markWoken(context: Context) {
        if (!isActive(context)) return
        prefs(context).edit().putBoolean(KEY_WOKEN, true).commit()
    }

    fun setHelperRestoreOutstanding(context: Context, outstanding: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_HELPER_RESTORE_OUTSTANDING, outstanding)
            .commit()
    }

    /**
     * The radios are back but a connector restore still keeps this cycle open,
     * and the device sleeps again. Reopens the radio part of the same cycle, so
     * the radio sleep is requested again and the next wake restores it. The
     * connector records stay: they still describe the state before the first sleep.
     */
    fun reopenSleep(context: Context): Snapshot {
        val now = System.currentTimeMillis()
        val before = current(context)
        prefs(context).edit()
            .putLong(KEY_STARTED_AT, now)
            .putBoolean(KEY_WOKEN, false)
            .apply {
                if (before.helperExpected) {
                    putLong(KEY_HELPER_CYCLE_ID, maxOf(now, before.helperCycleId + 1))
                    putBoolean(KEY_HELPER_RESTORE_OUTSTANDING, false)
                    putBoolean(KEY_HELPER_SLEEP_REQUESTED, false)
                    putBoolean(KEY_HELPER_RESTORED, false)
                }
            }
            .commit()

        val snapshot = current(context)
        DiagnosticsCycleStore.attachTransaction(context, snapshot)
        return snapshot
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
        prefs(context).edit().clear().commit()
    }

    private fun connectorChangedKey(id: String) =
        "$CONNECTOR_PREFIX$id$CONNECTOR_CHANGED_SUFFIX"

    private fun connectorTokenKey(id: String) = "$CONNECTOR_PREFIX$id.token"
}
