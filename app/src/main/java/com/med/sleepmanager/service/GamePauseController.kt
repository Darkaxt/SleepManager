package com.med.sleepmanager.service

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.device.BackgroundCleaning
import com.med.sleepmanager.device.DeviceControlController
import com.med.sleepmanager.device.DeviceControlStore
import com.med.sleepmanager.device.GameAudio
import com.med.sleepmanager.device.GameResumeResult
import com.med.sleepmanager.device.PausedGame
import com.med.sleepmanager.integration.ManagedApps
import com.med.sleepmanager.integration.SlotController
import com.med.sleepmanager.rules.AppExitRules
import com.med.sleepmanager.rules.GamePauseRules
import com.med.sleepmanager.rules.OpenAppTraits
import com.med.sleepmanager.rules.RecentAppsRules
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Looks after the apps that are open when the device sleeps: closes the ones
 * the user chose, shields the others from the firmware's cleaner, and pauses
 * the audio of the open game or emulator until wake.
 *
 * Many emulators keep a silent audio output open while paused. Android then
 * holds a wake lock for it, and the device never reaches deep sleep.
 *
 * All work runs on one thread, so a resume always follows a pause that is
 * still in progress. Paused apps are saved before they are touched, so a
 * restarted service can still resume them.
 */
internal class GamePauseController(private val context: Context) {
    private val audio =
        GameAudio(context.applicationInfo.sourceDir, DeviceControlController::executePrivileged)
    private val executor = Executors.newSingleThreadScheduledExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    /** True from sleep until the next real wake. */
    @Volatile
    private var sleeping = false

    fun pauseForSleep() {
        // Without system access only the audio option has something to report.
        if (
            !DeviceControlController.supportsDirectRadioControl() &&
            !AppPreferences.pauseGameDuringSleep(context)
        ) {
            return
        }
        sleeping = true

        val wakeLock =
            context.getSystemService(PowerManager::class.java)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "${context.packageName}:game-pause")
                ?.apply {
                    setReferenceCounted(false)
                    acquire(WAKE_LOCK_TIMEOUT_MS)
                }

        // Gives the game time to handle the screen turning off, for example
        // to pause itself and write its save file.
        submit(PAUSE_DELAY_MS) {
            if (sleeping) prepareOpenApps()
            // Android closes an idle audio output after about three seconds,
            // so checking right after the pause would always report it as open.
            submit(AUDIO_CHECK_DELAY_MS) {
                try {
                    if (sleeping && AppPreferences.pauseGameDuringSleep(context)) reportActiveAudio()
                } finally {
                    runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                }
            }
        }
    }

    fun resume(reason: String) {
        sleeping = false
        submit {
            resumeAll(reason, attempt = 1)
            stopGuarding()
        }
    }

    /** Says whether the game that was open is still there. Runs after [resume]. */
    fun reportOpenApp(session: BatterySleepStore.SleepSession?) {
        submit {
            val open = DeviceControlStore.openAppAtSleep(context) ?: return@submit
            DeviceControlStore.setOpenAppAtSleep(context, null)
            if (session == null) return@submit
            val process = DeviceControlController.executePrivileged("pidof -s ${open.packageName}")
            if (process.isFailure) return@submit
            val name = label(open.packageName)
            val closedBecause =
                if (process.getOrNull()?.trim()?.toIntOrNull() != null) {
                    null
                } else {
                    AppExitRules.describe(
                        AppExitRules.cause(
                            DeviceControlController
                                .executePrivileged(AppExitRules.command(open.packageName))
                                .getOrNull(),
                            open.sleepStartedAt
                        )
                    )
                }
            mainHandler.post {
                BatterySleepStore.setOpenApp(context, session.startedAt, name, closedBecause)
                if (closedBecause != null) {
                    DiagnosticsStateStore.recordEvent(
                        context,
                        "Wake → $name was closed during sleep: $closedBecause"
                    )
                }
            }
        }
    }

    /** Called when the service starts, possibly after it was killed during sleep. */
    fun recover(awake: Boolean) {
        if (awake) {
            resume("Recovery")
        } else {
            sleeping = true
        }
    }

    fun shutdown() {
        resume("Service stopped")
        executor.shutdown()
    }

    private fun prepareOpenApps() {
        if (!DeviceControlController.supportsDirectRadioControl()) {
            record("Sleep → game not paused · system access unavailable")
            return
        }
        val managed = managedApps()
        val chosen = ManagedApps.closable(AppPreferences.closeAppsDuringSleep(context), managed)
        closeApps(chosen)
        val open = audio.focusedPackages() - chosen
        Log.i(TAG, "Open apps at sleep: $open")
        val homeApps = homeApps()
        val games =
            open.filter { packageName ->
                traits(packageName, homeApps)?.let { GamePauseRules.canPause(it, managed) } == true
            }
        rememberOpenApp(games.firstOrNull())
        guard(games)
        // Closing the app in front leaves nothing open, which is not a problem.
        val nothingLeft = open.isEmpty() && chosen.isNotEmpty()
        if (AppPreferences.pauseGameDuringSleep(context) && !nothingLeft) {
            pauseAudio(open, homeApps, managed)
        }
    }

    /** Force-stopping an app that is not running does nothing, so only running ones are reported. */
    private fun closeApps(packages: Set<String>) {
        packages.filter(GamePauseRules::isSafePackageName).forEach { packageName ->
            val running =
                DeviceControlController.executePrivileged("pidof -s $packageName")
                    .getOrNull()?.trim()?.toIntOrNull() != null
            if (!running || !sleeping) return@forEach
            val closed =
                DeviceControlController.executePrivileged("am force-stop $packageName").isSuccess
            if (closed) removeFromRecentApps(packageName)
            record(
                if (closed) {
                    "Sleep → ${label(packageName)} closed"
                } else {
                    "Sleep → ${label(packageName)} could not be closed"
                }
            )
        }
    }

    /** A closed app keeps its card, which looks as if it were still open. */
    private fun removeFromRecentApps(packageName: String) {
        if (!RecentAppsRules.canRemove(Build.VERSION.SDK_INT)) return
        val output =
            DeviceControlController.executePrivileged(RecentAppsRules.LIST_COMMAND).getOrNull()
        RecentAppsRules.taskIds(output, packageName).forEach { taskId ->
            // After a wake the user may already be opening the app again.
            if (!sleeping) return
            DeviceControlController.executePrivileged(RecentAppsRules.removeCommand(taskId))
        }
    }

    private fun rememberOpenApp(packageName: String?) {
        // A second pass in the same sleep must keep the first start time.
        if (DeviceControlStore.openAppAtSleep(context)?.packageName == packageName) return
        DeviceControlStore.setOpenAppAtSleep(
            context,
            packageName?.let { DeviceControlStore.OpenApp(it, System.currentTimeMillis()) }
        )
    }

    /** Keeps the firmware's standby cleaner away from the open game until wake. */
    private fun guard(packages: List<String>) {
        if (packages.isEmpty() || !AppPreferences.protectOpenAppFromCleaning(context)) return
        val cleaning = BackgroundCleaning.state(context) ?: return
        if (!cleaning.enabled || cleaning.closesOpenApp) return
        val added = BackgroundCleaning.ignore(packages)
        when {
            added == null -> record("Sleep → background cleaning list could not be changed")
            added.isNotEmpty() -> {
                DeviceControlStore.setGuardedApps(
                    context,
                    DeviceControlStore.guardedApps(context) + added
                )
                record("Sleep → ${added.joinToString(", ", transform = ::label)} protected from background cleaning")
            }
        }
    }

    private fun stopGuarding() {
        val guarded = DeviceControlStore.guardedApps(context)
        if (guarded.isEmpty() || sleeping) return
        if (BackgroundCleaning.stopIgnoring(guarded)) {
            DeviceControlStore.setGuardedApps(context, emptySet())
        }
    }

    private fun pauseAudio(open: List<String>, homeApps: Set<String>, neverPause: Set<String>) {
        if (open.isEmpty()) {
            record("Sleep → game not paused · open app unknown")
            return
        }
        open.forEach { packageName ->
            if (sleeping) pause(packageName, homeApps, neverPause)
        }
        if (!sleeping) resumeAll("Wake", attempt = 1)
    }

    private fun pause(
        packageName: String,
        homeApps: Set<String>,
        neverPause: Set<String>
    ) {
        val name = label(packageName)
        val info = appInfo(packageName)
        val traits = traits(packageName, homeApps)
        if (info == null || traits == null) {
            record("Sleep → $name not paused · app details unavailable")
            return
        }
        if (!GamePauseRules.canPause(traits, neverPause)) {
            Log.i(TAG, "Open app is not pausable: $traits")
            // slot. pauses its own sound, and sleep already waits for it.
            if (
                packageName !in SlotController.ALL_PACKAGES &&
                GamePauseRules.worthReportingWhenLeftRunning(traits)
            ) {
                record("Sleep → $name left running")
            }
            return
        }
        if (DeviceControlStore.pausedGames(context).any { it.packageName == packageName }) return

        val players = audio.playing(info.uid)
        Log.i(TAG, "Audio players at sleep: $packageName $players")
        when {
            players == null -> record("Sleep → $name audio could not be paused")
            players.ids.isNotEmpty() -> {
                val game = PausedGame(packageName, info.uid, players.ids)
                DeviceControlStore.addPausedGame(context, game)
                if (audio.pause(game)) {
                    record("Sleep → $name audio paused")
                } else {
                    // Kept in the store: a pause without an answer may still have worked.
                    Log.w(TAG, "Audio pause was not confirmed: $game")
                    record("Sleep → $name audio could not be paused")
                }
            }
            players.fixed > 0 -> record("Sleep → $name audio does not support pausing")
            else -> record("Sleep → $name was not playing audio")
        }
    }

    private fun reportActiveAudio() {
        val active = audio.audioKeepsDeviceAwake() ?: return
        Log.i(TAG, "Audio keeps the device awake after the pause: $active")
        if (active) record("Sleep → audio still active")
    }

    private fun resumeAll(reason: String, attempt: Int) {
        val paused = DeviceControlStore.pausedGames(context)
        if (paused.isEmpty()) return

        // Restart everything first; logging can wait until the sound is back.
        val results = paused.associateWith(audio::resume)
        results.forEach { (game, result) ->
            val name = label(game.packageName)
            when (result) {
                GameResumeResult.RESUMED -> {
                    DeviceControlStore.removePausedGame(context, game)
                    record("$reason → $name audio resumed")
                }
                GameResumeResult.CLOSED_DURING_SLEEP -> {
                    // reportOpenApp() tells the user, with the reason.
                    DeviceControlStore.removePausedGame(context, game)
                    Log.i(TAG, "$reason: ${game.packageName} was closed during sleep")
                }
                GameResumeResult.FAILED -> {
                    Log.w(TAG, "Game resume failed attempt=$attempt: $game")
                    if (attempt == RESUME_ATTEMPTS) record("$reason → $name audio could not be resumed")
                }
            }
        }
        if (results.containsValue(GameResumeResult.FAILED) && attempt < RESUME_ATTEMPTS) {
            submit(RESUME_RETRY_MS) { if (!sleeping) resumeAll(reason, attempt + 1) }
        }
    }

    private fun appInfo(packageName: String): ApplicationInfo? =
        runCatching { context.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()

    private fun traits(packageName: String, homeApps: Set<String>): OpenAppTraits? =
        appInfo(packageName)?.let { info ->
            OpenAppTraits(
                packageName = packageName,
                isSystemApp = info.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                isHomeApp = packageName in homeApps,
                category = info.category
            )
        }

    private fun homeApps(): Set<String> =
        context.packageManager
            .queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                0
            )
            .map { it.activityInfo.packageName }
            .toSet()

    private fun managedApps(): Set<String> = ManagedApps.packages(context)

    private fun label(packageName: String): String =
        runCatching {
            val packages = context.packageManager
            packages.getApplicationInfo(packageName, 0).loadLabel(packages).toString()
        }.getOrDefault(packageName)

    /** The event stores are only written from the main thread. */
    private fun record(message: String) {
        mainHandler.post { DiagnosticsStateStore.recordEvent(context, message) }
    }

    private fun submit(delayMs: Long = 0L, block: () -> Unit) {
        runCatching {
            executor.schedule(
                { runCatching(block).onFailure { Log.e(TAG, "Game pause task failed", it) } },
                delayMs,
                TimeUnit.MILLISECONDS
            )
        }
    }

    private companion object {
        const val TAG = "SleepManager"
        const val PAUSE_DELAY_MS = 3_000L
        const val AUDIO_CHECK_DELAY_MS = 6_000L
        const val WAKE_LOCK_TIMEOUT_MS = 30_000L
        const val RESUME_ATTEMPTS = 5
        const val RESUME_RETRY_MS = 500L
    }
}
