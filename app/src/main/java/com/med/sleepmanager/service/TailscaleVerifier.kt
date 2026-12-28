package com.med.sleepmanager.service

import android.content.Context
import android.os.Handler
import android.util.Log
import com.med.sleepmanager.integration.connector.TailscaleConnector
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.TailscaleController
import com.med.sleepmanager.integration.TailscaleTransactionToken

/**
 * Confirms that Tailscale really disconnected before sleep and reconnected
 * after wake, retrying on [handler] and recording the outcome in the sleep
 * cycle. What happens next (continuing sleep actions, finishing a disable)
 * stays with SleepManagerService through the callbacks.
 *
 * Moved from SleepManagerService. Darkaxt fork: the restore token names the
 * client package (TailscaleTransactionToken), a sleep DISCONNECT that leaves
 * the VPN up moves on to the next installed client, and CONNECT goes only to
 * the client whose disconnect was verified.
 */
internal class TailscaleVerifier(
    private val context: Context,
    private val handler: Handler,
    private val acquireWakeLock: (Long) -> Unit,
    private val releaseWakeLock: () -> Unit,
    private val isDisableRestoreRequested: () -> Boolean,
    private val isRealWake: () -> Boolean,
    private val onSleepVerificationFinished: () -> Unit,
    private val onWakeReconnectVerified: () -> Unit,
    private val onWakeRetriesExhausted: () -> Unit
) {
    private val state = TailscaleVerificationRuntimeState()

    private val sleepVerifyRunnable = Runnable { verifySleepDisconnect() }
    private val wakeVerifyRunnable = Runnable { verifyWakeReconnect() }

    fun isSleepVerificationPending(): Boolean =
        TailscaleTransactionToken.disconnectTarget(
            SleepCycleStore.connectorChange(context, TailscaleConnector.id)?.restoreToken
        ) != null

    fun prepareForWake() {
        if (!isSleepVerificationPending()) return

        state.markWakeRestoreNeeded()
        scheduleSleepVerification(resetAttempts = true)
        Log.i(TAG, "Tailscale disconnect verification continuing during wake")
    }

    fun scheduleSleepVerification(resetAttempts: Boolean) {
        handler.removeCallbacks(sleepVerifyRunnable)
        if (resetAttempts) {
            state.resetSleepAttempts()
        }

        acquireWakeLock(
            VERIFY_INTERVAL_MS *
                (VERIFY_MAX_ATTEMPTS + 2)
        )
        handler.postDelayed(
            sleepVerifyRunnable,
            VERIFY_INTERVAL_MS
        )
    }

    fun scheduleWakeVerification() {
        handler.removeCallbacks(wakeVerifyRunnable)
        state.resetWakeAttempts()
        handler.postDelayed(
            wakeVerifyRunnable,
            VERIFY_INTERVAL_MS
        )
    }

    /** Whether a wake arrived while the sleep disconnect was being verified. */
    fun consumeWakeRestoreNeeded(): Boolean = state.consumeWakeRestoreNeeded()

    /**
     * The device sleeps again before the disconnect was settled: the wake that
     * asked for a reconnect is over. The verification then continues the new
     * sleep, and its restore token waits for the next real wake.
     */
    fun abandonWakeRestore() {
        state.consumeWakeRestoreNeeded()
    }

    fun cancel() {
        handler.removeCallbacks(sleepVerifyRunnable)
        handler.removeCallbacks(wakeVerifyRunnable)
        state.reset()
    }

    private fun verifySleepDisconnect() {
        val change =
            SleepCycleStore.connectorChange(context, TailscaleConnector.id)
                ?: return releaseWakeLock()

        val targetPackage =
            TailscaleTransactionToken.disconnectTarget(change.restoreToken)
        if (targetPackage == null) {
            releaseWakeLock()
            return
        }

        if (!TailscaleController.isConnected(context)) {
            SleepCycleStore.recordConnectorChange(
                context,
                TailscaleConnector.id,
                TailscaleTransactionToken.restore(targetPackage)
            )
            Log.i(TAG, "Tailscale disconnect verified")
            DiagnosticsStateStore.recordEvent(
                context,
                "Sleep → Tailscale disconnected"
            )
            finishSleepVerification()
            return
        }

        val sleepVerifyAttempts = state.incrementSleepAttempts()
        if (sleepVerifyAttempts < VERIFY_MAX_ATTEMPTS) {
            handler.postDelayed(
                sleepVerifyRunnable,
                VERIFY_INTERVAL_MS
            )
            return
        }

        if (tryNextDisconnectCandidate(targetPackage)) return

        SleepCycleStore.clearConnectorChange(context, TailscaleConnector.id)
        Log.i(
            TAG,
            "Tailscale disconnect not verified; no restore will be scheduled"
        )
        DiagnosticsStateStore.recordEvent(
            context,
            "Sleep → Tailscale unchanged"
        )
        finishSleepVerification()
    }

    /**
     * The Tailscale VPN owner cannot be read on Android, so a DISCONNECT that
     * did not remove the VPN means [attemptedPackage] was not the owner. During
     * a sleep transition, try the next installed client. Ownership (and the
     * later CONNECT) is attributed only to the client whose DISCONNECT is
     * verified. On wake or disable no further client is disconnected.
     */
    private fun tryNextDisconnectCandidate(attemptedPackage: String): Boolean {
        if (
            state.needsWakeRestore ||
            isDisableRestoreRequested() ||
            isRealWake()
        ) {
            return false
        }

        val nextPackage =
            TailscaleController.nextDisconnectCandidate(context, attemptedPackage)
                ?: return false
        if (!TailscaleController.sendDisconnect(context, nextPackage)) return false

        SleepCycleStore.recordConnectorChange(
            context,
            TailscaleConnector.id,
            TailscaleTransactionToken.disconnectVerification(nextPackage)
        )
        Log.i(
            TAG,
            "Tailscale VPN still up after DISCONNECT to $attemptedPackage; trying $nextPackage"
        )
        scheduleSleepVerification(resetAttempts = true)
        return true
    }

    private fun finishSleepVerification() {
        handler.removeCallbacks(sleepVerifyRunnable)
        state.resetSleepAttempts()
        releaseWakeLock()
        onSleepVerificationFinished()
    }

    private fun verifyWakeReconnect() {
        val change =
            SleepCycleStore.connectorChange(context, TailscaleConnector.id)
                ?: return

        val targetPackage = TailscaleTransactionToken.restoreTarget(change.restoreToken)
            ?: return

        if (!isRealWake() && !isDisableRestoreRequested()) {
            // A new sleep has taken over the cycle: neither reconnect nor
            // complete it now; the token stays for the next wake.
            Log.i(TAG, "Tailscale reconnect check ended by a new sleep; restore remains pending")
            return
        }

        // Only the verified owner received CONNECT, so any Tailscale VPN
        // coming back up is that client's reconnect.
        if (TailscaleController.isConnected(context)) {
            SleepCycleStore.clearConnectorChange(context, TailscaleConnector.id)
            Log.i(TAG, "Tailscale reconnect verified")

            if (!isDisableRestoreRequested()) {
                DiagnosticsStateStore.recordEvent(
                    context,
                    "Wake → Tailscale restored"
                )
            }

            onWakeReconnectVerified()
            return
        }

        val wakeVerifyAttempts = state.incrementWakeAttempts()

        if (wakeVerifyAttempts == WAKE_RETRY_AT_ATTEMPT) {
            val retrySent = TailscaleController.sendConnect(context, targetPackage)
            Log.i(
                TAG,
                "Tailscale reconnect still pending -> CONNECT retry sent=$retrySent"
            )
        }

        if (wakeVerifyAttempts < WAKE_MAX_ATTEMPTS) {
            handler.postDelayed(
                wakeVerifyRunnable,
                VERIFY_INTERVAL_MS
            )
            return
        }

        Log.w(TAG, "Tailscale reconnect not verified; restore remains pending")
        DiagnosticsStateStore.recordEvent(
            context,
            if (isDisableRestoreRequested()) {
                "Disable → Tailscale restore pending · retries exhausted"
            } else {
                "Wake → Tailscale restore pending · retries exhausted"
            }
        )
        onWakeRetriesExhausted()
    }

    private companion object {
        const val TAG = "SleepManager"
        const val VERIFY_INTERVAL_MS = 500L
        const val VERIFY_MAX_ATTEMPTS = 8
        const val WAKE_RETRY_AT_ATTEMPT = 4
        const val WAKE_MAX_ATTEMPTS = 12
    }
}
