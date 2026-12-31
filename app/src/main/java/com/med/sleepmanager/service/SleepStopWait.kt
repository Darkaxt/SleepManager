package com.med.sleepmanager.service

import android.content.Context
import android.util.Log
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.connector.SyncthingConnector
import java.util.concurrent.Executor

/**
 * Holds the radios and other disruptive sleep actions back until Syncthing
 * has stopped, for a limited time. [onReady] then goes on with them.
 *
 * Moved from SleepManagerService. A new sleep comes in through [begin], one
 * that an earlier start of the service left unfinished through [resume].
 */
internal class SleepStopWait(
    private val context: Context,
    private val executor: Executor,
    private val schedule: (Runnable, delayMs: Long) -> Unit,
    private val unschedule: (Runnable) -> Unit,
    private val acquireWakeLock: (Long) -> Unit,
    private val releaseWakeLock: () -> Unit,
    private val extraWakeLockMs: Long,
    private val elapsedRealtime: () -> Long,
    private val verifyStop: (restoreToken: String?) -> Boolean?,
    private val onReady: (wifi: Boolean, bluetooth: Boolean) -> Unit
) {
    private val state = SleepStopWaitState()
    private val checkRunnable = Runnable { check() }

    /** Sleep actions are still being held back. */
    val isPending: Boolean
        get() = state.pendingPostStopActions

    /**
     * @param restoreCarried the previous wake had not restored Syncthing yet,
     * so its record stays whatever becomes of this STOP.
     */
    fun begin(
        wifi: Boolean,
        bluetooth: Boolean,
        syncthing: Boolean,
        restoreCarried: Boolean
    ) = start(wifi, bluetooth, syncthing, keepRecord = restoreCarried, elapsedMs = 0L)

    /**
     * Too late to tell whether STOP worked, so the saved record always stays:
     * restoring once too often is harmless, never restoring is not.
     *
     * @param elapsedMs how long ago the sleep began.
     */
    fun resume(
        wifi: Boolean,
        bluetooth: Boolean,
        syncthing: Boolean,
        elapsedMs: Long
    ) = start(wifi, bluetooth, syncthing, keepRecord = true, elapsedMs = elapsedMs)

    private fun start(
        wifi: Boolean,
        bluetooth: Boolean,
        syncthing: Boolean,
        keepRecord: Boolean,
        elapsedMs: Long
    ) {
        state.pendingPostStopActions = true
        state.pendingWifi = wifi
        state.pendingBluetooth = bluetooth
        state.pendingSyncthing = syncthing
        state.keepSyncthingRecord = keepRecord
        state.begin(
            nowElapsed = elapsedRealtime(),
            elapsedBeforeRecoveryMs = elapsedMs,
            timeoutMs = TIMEOUT_MS
        )

        acquireWakeLock(TIMEOUT_MS + extraWakeLockMs)

        Log.i(
            TAG,
            "Waiting before disruptive sleep actions: Syncthing=$syncthing " +
                "timeout=${TIMEOUT_MS}ms"
        )
    }

    fun scheduleCheck(delayMs: Long = POLL_INTERVAL_MS) {
        unscheduleCheck()
        schedule(checkRunnable, delayMs.coerceAtLeast(0L))
    }

    fun unscheduleCheck() = unschedule(checkRunnable)

    /** The device woke up: nothing is held back any more. */
    fun dropPendingActions() = state.clearPendingActions()

    /** Ends the wait; a probe that is still running is ignored. */
    fun clear() {
        unscheduleCheck()
        state.clear()
    }

    private fun check() {
        if (!state.pendingPostStopActions) {
            releaseWakeLock()
            return
        }

        val now = elapsedRealtime()
        if (state.startedAtElapsed == 0L) {
            state.startedAtElapsed = now
        }
        val elapsed = now - state.startedAtElapsed

        if (
            state.pendingSyncthing &&
            !state.syncthingConfirmed &&
            elapsed < TIMEOUT_MS
        ) {
            if (elapsed < STOP_GRACE_MS) {
                scheduleCheck((STOP_GRACE_MS - elapsed).coerceAtMost(POLL_INTERVAL_MS))
            } else if (!state.syncthingProbeInFlight) {
                probe()
            }
            return
        }

        finish()
    }

    private fun probe() {
        state.syncthingProbeInFlight = true
        val generation = state.generation
        val restoreToken =
            SleepCycleStore.connectorChange(context, SyncthingConnector.id)?.restoreToken

        executor.execute {
            val verification =
                runCatching {
                    verifyStop(restoreToken)
                }.getOrElse { error ->
                    Log.w(TAG, "Syncthing STOP verification failed", error)
                    null
                }

            schedule(
                Runnable {
                    if (generation == state.generation) onProbed(verification)
                },
                0L
            )
        }
    }

    private fun onProbed(verification: Boolean?) {
        state.syncthingProbeInFlight = false
        if (!state.pendingSyncthing || !SleepCycleStore.isActive(context)) return

        val elapsed = elapsedRealtime() - state.startedAtElapsed
        when (verification) {
            true -> {
                state.syncthingConfirmed = true
                Log.i(TAG, "Syncthing STOP confirmed before disruptive sleep actions")
                DiagnosticsStateStore.recordEvent(
                    context,
                    "Sleep → Syncthing STOP confirmed"
                )
            }

            false ->
                Log.i(
                    TAG,
                    "Syncthing still running; delaying disruptive sleep actions while STOP completes"
                )

            null ->
                if (elapsed >= UNVERIFIED_STOP_GRACE_MS) {
                    // No supported state API exists for this target. Keep a
                    // conservative fixed grace instead of treating an
                    // unreachable local health endpoint as proof that STOP
                    // finished.
                    state.syncthingConfirmed = true
                    Log.i(
                        TAG,
                        "Syncthing STOP state unavailable; fallback grace elapsed before disruptive sleep actions"
                    )
                    DiagnosticsStateStore.recordEvent(
                        context,
                        "Sleep → Syncthing STOP sent · state unverified"
                    )
                }
        }

        scheduleCheck(
            if (verification == null && !state.syncthingConfirmed) {
                UNVERIFIED_STOP_GRACE_MS - elapsed
            } else {
                0L
            }
        )
    }

    private fun finish() {
        if (state.pendingSyncthing && !state.syncthingConfirmed) {
            if (
                !state.keepSyncthingRecord &&
                SleepCycleStore.hasConnectorChange(context, SyncthingConnector.id)
            ) {
                SleepCycleStore.clearConnectorChange(context, SyncthingConnector.id)
            }
            Log.w(
                TAG,
                "Syncthing STOP not confirmed before disruptive sleep actions timeout"
            )
            DiagnosticsStateStore.recordEvent(
                context,
                "Sleep → Syncthing STOP not confirmed before disruptive sleep actions"
            )
        }

        val wifi = state.pendingWifi
        val bluetooth = state.pendingBluetooth

        clear()

        Log.i(
            TAG,
            "Sync STOP gate complete -> applying sleep device controls and radios"
        )
        onReady(wifi, bluetooth)
    }

    private companion object {
        const val TAG = "SleepManager"
        const val STOP_GRACE_MS = 1_000L
        const val UNVERIFIED_STOP_GRACE_MS = 2_500L
        const val POLL_INTERVAL_MS = 250L
        const val TIMEOUT_MS = 5_000L
    }
}
