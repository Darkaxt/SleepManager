package com.med.sleepmanager.service

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.med.sleepmanager.FullScreenRestoreActivity
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.device.DeviceControlController
import com.med.sleepmanager.rules.FullScreenRules
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Clears the status bar that can stay over a full-screen app after wake.
 *
 * Runs once per wake. The activity is started by the privileged shell because
 * Android does not let a background service open one over another app.
 */
internal class FullScreenRestoreController(private val context: Context) {
    private val executor = Executors.newSingleThreadScheduledExecutor()
    private var slept = !isInteractive()

    /** Changes on every sleep and wake, so work from an earlier wake is dropped. */
    private val cycle = AtomicInteger()

    fun onSleep() {
        slept = true
        cycle.incrementAndGet()
    }

    fun onWake() {
        val current = cycle.incrementAndGet()
        if (!slept) return
        slept = false
        if (!AppPreferences.restoreFullScreenOnWake(context)) return
        if (
            !FullScreenRules.isAffectedModel(Build.MODEL) ||
            !DeviceControlController.supportsDirectRadioControl()
        ) return
        submit(WAKE_DELAY_MS) { restore(current, UNLOCK_CHECKS) }
    }

    fun shutdown() {
        cycle.incrementAndGet()
        executor.shutdown()
    }

    private fun restore(wake: Int, checksLeft: Int) {
        if (wake != cycle.get() || !isInteractive()) return
        if (context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) {
            if (checksLeft > 0) submit(UNLOCK_CHECK_MS) { restore(wake, checksLeft - 1) }
            return
        }

        val front = FullScreenRules.frontWindow(run(FRONT_WINDOW_COMMAND))
        Log.i(TAG, "Front window after wake: $front")
        if (front == null || !FullScreenRules.shouldRestore(front, context.packageName)) return
        if (wake != cycle.get()) return
        val name = FullScreenRestoreActivity::class.java.name
        Log.i(
            TAG,
            "Full screen restore started: " +
                run("am start --activity-no-animation -n ${context.packageName}/$name 2>&1")
        )
    }

    private fun isInteractive(): Boolean =
        context.getSystemService(PowerManager::class.java)?.isInteractive == true

    private fun run(command: String): String? =
        DeviceControlController.executePrivileged(command)
            .onFailure { Log.w(TAG, "Full screen restore command failed", it) }
            .getOrNull()

    private fun submit(delayMs: Long, block: () -> Unit) {
        runCatching {
            executor.schedule(
                {
                    runCatching(block).onFailure { Log.e(TAG, "Full screen restore failed", it) }
                },
                delayMs,
                TimeUnit.MILLISECONDS
            )
        }
    }

    companion object {
        private const val TAG = "SleepManager"

        /** The bars must be back on screen before they can be rebuilt. */
        private const val WAKE_DELAY_MS = 600L
        private const val UNLOCK_CHECK_MS = 1_000L
        private const val UNLOCK_CHECKS = 30

        internal const val FRONT_WINDOW_COMMAND =
            "dumpsys window displays | grep -oE 'mFocusedApp=[^}]*|" +
                "type=(statusBars|ITYPE_STATUS_BAR) frame=[^ ]* visible=[a-z]*' | tr '\\n' ' '"
    }
}
