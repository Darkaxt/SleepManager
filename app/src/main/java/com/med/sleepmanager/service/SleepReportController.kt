package com.med.sleepmanager.service

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.device.DeviceControlController
import com.med.sleepmanager.integration.ManagedApps
import com.med.sleepmanager.rules.BatteryPercentRules
import com.med.sleepmanager.rules.HeldWakeLock
import com.med.sleepmanager.rules.SleepReportRules
import java.util.concurrent.Executors

/**
 * Says after wake how well the device slept, and what kept it awake.
 *
 * Costs nothing during sleep: Android still lists the responsible wake lock
 * at wake, with the time it has been held.
 */
internal class SleepReportController(private val context: Context) {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun report(session: BatterySleepStore.SleepSession?) {
        val deepSleep = session?.deepSleepPercent ?: return
        if (!SleepReportRules.shouldReport(session.durationMs, deepSleep)) return
        record(
            SleepReportRules.summary(
                durationMs = session.durationMs,
                deepSleepPercent = deepSleep,
                used =
                    BatteryPercentRules.used(session.drainPercent, session.preciseDrainPercent)
                        .takeUnless { session.chargedDuringSleep }
            )
        )
        if (!SleepReportRules.sleptBadly(deepSleep)) return
        runCatching { executor.execute { runCatching { explain(session) } } }
    }

    fun shutdown() {
        executor.shutdown()
    }

    private fun explain(session: BatterySleepStore.SleepSession) {
        val awakeMs = session.durationMs - (session.deepSleepMs ?: 0L)
        val locks =
            if (DeviceControlController.supportsDirectRadioControl()) {
                SleepReportRules.heldLocks(
                    DeviceControlController.executePrivileged(HELD_LOCKS_COMMAND).getOrNull()
                )
            } else {
                emptyList()
            }
        val blocker = SleepReportRules.mainBlocker(locks, awakeMs, Process.myUid())
        Log.i(TAG, "Sleep report: awakeMs=$awakeMs blocker=$blocker locks=$locks")
        if (blocker == null) {
            if (session.chargedDuringSleep) mainHandler.post { record("charging can prevent deep sleep") }
            return
        }
        val app = closableApp(blocker)
        val name = name(blocker)
        mainHandler.post {
            BatterySleepStore.setKeptAwakeBy(context, session.startedAt, name, app)
            record("kept awake by $name")
            if (
                app != null &&
                AppPreferences.warnWhenSleepIsBlocked(context) &&
                app !in AppPreferences.appsAllowedToBlockSleep(context) &&
                app !in AppPreferences.closeAppsDuringSleep(context)
            ) {
                SleepBlockedNotifier.notify(context, label(app) ?: name)
            }
        }
    }

    /** A regular app the user could choose to close; never part of the system. */
    private fun closableApp(lock: HeldWakeLock): String? =
        context.packageManager.getPackagesForUid(lock.uid)
            ?.singleOrNull()
            ?.takeIf { it !in ManagedApps.packages(context) }
            ?.takeIf { packageName ->
                runCatching { context.packageManager.getApplicationInfo(packageName, 0) }
                    .getOrNull()
                    ?.let { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 } == true
            }

    private fun label(packageName: String): String? =
        runCatching {
            val packages = context.packageManager
            packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
        }.getOrNull()

    private fun name(lock: HeldWakeLock): String {
        val app = context.packageManager.getPackagesForUid(lock.uid)?.firstOrNull()?.let(::label)
        return when {
            app != null && lock.isAudio -> "$app sound"
            app != null -> app
            lock.isAudio -> "an app playing sound"
            else -> lock.tag
        }
    }

    private fun record(message: String) {
        DiagnosticsStateStore.recordEvent(context, "Wake → $message")
    }

    private companion object {
        const val TAG = "SleepManager"
        const val HELD_LOCKS_COMMAND =
            "dumpsys power | grep 'PARTIAL_WAKE_LOCK.*ACQ=' | tr '\\n' ';'"
    }
}
