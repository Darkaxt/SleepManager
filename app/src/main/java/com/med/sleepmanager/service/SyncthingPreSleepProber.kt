package com.med.sleepmanager.service

import android.os.Handler
import android.util.Log
import com.med.sleepmanager.integration.connector.SyncthingConnector
import java.util.concurrent.Executor

/**
 * Asks Syncthing-Fork for its state just before sleep, off the main thread,
 * and hands the result back on [handler]. A wake or cancel calls
 * [invalidate] so a late answer cannot continue a stale sleep transition.
 * If the probe cannot even be scheduled, the result is reported as UNKNOWN
 * right away so sleep still proceeds.
 *
 * Moved verbatim from SleepManagerService.
 */
internal class SyncthingPreSleepProber(
    private val handler: Handler,
    private val executor: Executor,
    private val acquireWakeLock: (Long) -> Unit,
    private val releaseWakeLock: () -> Unit,
    private val extraWakeLockMs: Long
) {
    private val state = SyncthingPreSleepState()

    fun invalidate() = state.invalidate()

    fun probe(
        packageName: String,
        shouldContinue: () -> Boolean,
        onResult: (SyncthingConnector.PreSleepProbe) -> Unit
    ) {
        val generation = state.nextProbeGeneration()

        acquireWakeLock(PROBE_TIMEOUT_MS + extraWakeLockMs)

        val scheduled =
            runCatching {
                executor.execute {
                    val probe =
                        runCatching {
                            SyncthingConnector.probeBeforeSleep(packageName)
                        }.getOrElse { error ->
                            Log.w(
                                TAG,
                                "Syncthing pre-sleep probe failed for $packageName",
                                error
                            )
                            SyncthingConnector.PreSleepProbe(
                                packageName = packageName,
                                state = SyncthingConnector.PreSleepState.UNKNOWN
                            )
                        }

                    handler.post {
                        if (!state.isCurrent(generation)) {
                            return@post
                        }

                        if (!shouldContinue()) {
                            releaseWakeLock()
                            return@post
                        }

                        releaseWakeLock()
                        onResult(probe)
                    }
                }
                true
            }.getOrElse { error ->
                Log.e(TAG, "Unable to schedule Syncthing pre-sleep probe", error)
                false
            }

        if (!scheduled) {
            releaseWakeLock()
            onResult(
                SyncthingConnector.PreSleepProbe(
                    packageName = packageName,
                    state = SyncthingConnector.PreSleepState.UNKNOWN
                )
            )
        }
    }

    private companion object {
        const val TAG = "SleepManager"
        const val PROBE_TIMEOUT_MS = 1_500L
    }
}
