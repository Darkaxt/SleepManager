package com.med.sleepmanager.service

import android.content.Context
import android.os.Handler
import android.util.Log
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.HelperController

/**
 * Sends the Helper restore of a sleep cycle and repeats it until it is
 * answered. SleepCycleStore remembers that an answer is outstanding, so one
 * that was lost while this process was dead is asked for again.
 *
 * Moved from SleepManagerService. What follows an answer stays there.
 */
internal class HelperRestoreRequester(
    private val context: Context,
    private val handler: Handler,
    private val isDisableRestoreRequested: () -> Boolean,
    private val onGivenUp: () -> Unit
) {
    private val state = HelperRestoreRetryState()
    private val retryRunnable = Runnable { retry() }

    /** Asks the Helper to restore the radios of [cycle]; false if it could not be asked. */
    fun request(cycle: SleepCycleStore.Snapshot): Boolean {
        // Recorded first: the Helper may act and answer before the next line runs.
        SleepCycleStore.setHelperRestoreOutstanding(context, true)
        val sent = send(cycle.helperRestoreCycleId)
        if (!sent) SleepCycleStore.setHelperRestoreOutstanding(context, false)

        handler.removeCallbacks(retryRunnable)
        state.begin(cycleId = cycle.helperRestoreCycleId, requestSent = sent)
        if (state.pending) handler.postDelayed(retryRunnable, RETRY_DELAY_MS)
        return sent
    }

    /**
     * True while an answer for [cycle] is still coming. After a process restart
     * nothing repeats the request any more, so it is sent again here.
     */
    fun isAwaitingAnswer(cycle: SleepCycleStore.Snapshot): Boolean =
        cycle.active &&
            cycle.helperRestoreOutstanding &&
            (state.pending || request(cycle))

    /**
     * Stops repeating the request. The outstanding mark stays until the caller
     * records the outcome, so a process death in between asks again.
     */
    fun acknowledge(resultCycleId: Long) {
        state.acknowledge(resultCycleId)
        if (!state.pending) handler.removeCallbacks(retryRunnable)
    }

    fun cancel() {
        handler.removeCallbacks(retryRunnable)
        state.clear()
    }

    private fun send(helperCycleId: Long): Boolean =
        if (isDisableRestoreRequested()) {
            HelperController.restoreNow(context, helperCycleId)
        } else {
            HelperController.sendWake(context, helperCycleId)
        }

    private fun retry() {
        val cycle = SleepCycleStore.current(context)
        when (
            state.decision(
                activeCycleId = cycle.helperRestoreCycleId,
                stillNeedsRestore = cycle.helperRestoreNeeded,
                maxAttempts = MAX_ATTEMPTS
            )
        ) {
            HelperRestoreRetryDecision.STALE -> state.clear()

            HelperRestoreRetryDecision.EXHAUSTED -> {
                val attempts = state.attempts
                Log.w(
                    TAG,
                    "Helper restore acknowledgement retries exhausted for cycle=${cycle.cycleId}"
                )
                giveUp(
                    problem = "Compatibility Helper restore acknowledgement is still pending.",
                    event = "Helper reconciliation → no acknowledgement after $attempts attempts"
                )
            }

            HelperRestoreRetryDecision.RETRY -> {
                if (!send(cycle.helperRestoreCycleId)) {
                    giveUp(
                        problem =
                            "Compatibility Helper is unavailable, so Wi-Fi / Bluetooth restore is still pending.",
                        event = "Helper reconciliation → replay could not be sent"
                    )
                    return
                }
                state.recordRetrySent()
                DiagnosticsStateStore.recordEvent(
                    context,
                    "Helper reconciliation → replayed cycle ${cycle.cycleId} " +
                        "attempt ${state.attempts}"
                )
                handler.postDelayed(retryRunnable, RETRY_DELAY_MS)
            }
        }
    }

    private fun giveUp(problem: String, event: String) {
        state.clear()
        SleepCycleStore.markRestoreProblem(context, problem)
        DiagnosticsStateStore.recordEvent(context, event)
        onGivenUp()
    }

    private companion object {
        const val TAG = "SleepManager"
        const val RETRY_DELAY_MS = 2_000L
        const val MAX_ATTEMPTS = 3
    }
}
