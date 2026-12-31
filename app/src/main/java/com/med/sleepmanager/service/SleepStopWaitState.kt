package com.med.sleepmanager.service

/**
 * Mutable state for the STOP-confirmation gate that runs before disruptive
 * sleep actions. SleepStopWait does the work; this class only keeps
 * the pending options, timing and async verification generation together.
 */
internal class SleepStopWaitState {
    var pendingWifi = false
    var pendingBluetooth = false
    var pendingSyncthing = false
    var pendingPostStopActions = false

    /** What a wake has to restore survives a STOP that is never confirmed. */
    var keepSyncthingRecord = false

    var startedAtElapsed = 0L
    var syncthingProbeInFlight = false
    var syncthingConfirmed = false
    var generation = 0L

    fun begin(
        nowElapsed: Long,
        elapsedBeforeRecoveryMs: Long,
        timeoutMs: Long
    ) {
        val recoveredElapsed = elapsedBeforeRecoveryMs.coerceIn(0L, timeoutMs)
        generation++
        startedAtElapsed = nowElapsed - recoveredElapsed
        syncthingProbeInFlight = false
        syncthingConfirmed = !pendingSyncthing
    }

    fun clearPendingActions() {
        pendingWifi = false
        pendingBluetooth = false
        pendingSyncthing = false
        keepSyncthingRecord = false
        pendingPostStopActions = false
    }

    fun clear() {
        generation++
        clearPendingActions()
        startedAtElapsed = 0L
        syncthingProbeInFlight = false
        syncthingConfirmed = false
    }
}
