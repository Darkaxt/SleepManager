package com.med.sleepmanager.service

import android.app.AlarmManager
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.integration.SlotAnswer
import com.med.sleepmanager.integration.SlotController
import com.med.sleepmanager.rules.SlotWaitDecision
import com.med.sleepmanager.rules.SlotWaitRules
import java.util.concurrent.Executors

/**
 * Lets slot. finish what needs the network before the sleep actions start.
 *
 * Nothing is changed yet at that point, so a wake only has to [cancel] the wait
 * and a restarted service starts it again. slot. tells when it is done, and Android
 * tells when slot. stops running; a single alarm, cancelled with the wait, ends one
 * that lasts too long.
 *
 * Everything runs on [handler], except the question to slot., which can block.
 */
internal class SlotWaitController(
    context: Context,
    private val handler: Handler,
    private val canContinue: () -> Boolean,
    private val pluggedIn: () -> Boolean,
    private val keepAwake: (timeoutMs: Long) -> Unit,
    private val letSleep: () -> Unit
) {
    private companion object {
        const val TAG = "SlotWait"
        const val AWAKE_MARGIN_MS = 10_000L
    }

    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val alarmManager =
        appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    private var onReady: (() -> Unit)? = null
    private var observer: ContentObserver? = null
    private var startedAt = 0L
    private var idleSince: Long? = null
    private var wasBusy = false
    private var closedWhileBusy = false
    private var processes: SlotProcesses? = null
    private var question = 0

    private val askAgain = Runnable { ask() }
    private val noAnswer = Runnable { onAnswer(question, null) }
    private val limitAlarm = AlarmManager.OnAlarmListener {
        stayAwake()
        ask()
    }

    fun start(onReady: () -> Unit) {
        cancel()
        this.onReady = onReady
        startedAt = SystemClock.elapsedRealtime()
        idleSince = null
        wasBusy = false
        closedWhileBusy = false
        stayAwake()
        observer = SlotController.registerObserver(appContext, handler) {
            stayAwake()
            ask()
        }
        ask()
    }

    fun cancel() {
        if (onReady == null) return
        stop()
        letSleep()
    }

    fun shutdown() {
        cancel()
        executor.shutdownNow()
    }

    private fun stop() {
        onReady = null
        question++
        handler.removeCallbacks(askAgain)
        handler.removeCallbacks(noAnswer)
        alarmManager?.cancel(limitAlarm)
        watchProcesses(emptyList())
        observer?.let { appContext.contentResolver.unregisterContentObserver(it) }
        observer = null
    }

    private fun stayAwake() {
        if (onReady != null) {
            keepAwake(SlotWaitRules.ANSWER_TIMEOUT_MS + SlotWaitRules.SETTLE_MS + AWAKE_MARGIN_MS)
        }
    }

    private fun ask() {
        if (onReady == null) return
        handler.removeCallbacks(askAgain)
        handler.removeCallbacks(noAnswer)
        val asked = ++question
        handler.postDelayed(noAnswer, SlotWaitRules.ANSWER_TIMEOUT_MS)
        executor.execute {
            val answer = SlotController.ask(appContext)
            handler.post { onAnswer(asked, answer) }
        }
    }

    private fun onAnswer(asked: Int, answer: SlotAnswer?) {
        if (onReady == null || asked != question) return
        handler.removeCallbacks(noAnswer)
        if (!canContinue()) {
            cancel()
            return
        }

        val status = answer?.status
        val now = SystemClock.elapsedRealtime()
        val waited = now - startedAt
        val decision = SlotWaitRules.decide(
            status = status,
            waitedMs = waited,
            idleMs = idleSince?.let { now - it },
            pluggedIn = pluggedIn()
        )
        Log.i(TAG, "waited=${waited}ms work=${status?.work} -> $decision")

        when (decision) {
            is SlotWaitDecision.Settle -> {
                if (idleSince == null) idleSince = now
                handler.postDelayed(askAgain, decision.askAgainMs)
            }

            is SlotWaitDecision.Wait -> {
                idleSince = null
                closedWhileBusy = false
                if (!wasBusy) {
                    wasBusy = true
                    record("waiting for slot.", status?.work.orEmpty().joinToString { it.id })
                }
                setAlarm(now + decision.atMostMs)
                watchProcesses(answer?.processes.orEmpty())
                if (decision.keepAwake) {
                    keepAwake(decision.atMostMs + AWAKE_MARGIN_MS)
                } else {
                    letSleep()
                }
            }

            SlotWaitDecision.Ready -> {
                if (wasBusy) {
                    if (status == null || closedWhileBusy) {
                        record("slot. stopped answering", SlotWaitRules.duration(waited))
                    } else {
                        record(
                            "slot. finished",
                            SlotWaitRules.duration((idleSince ?: now) - startedAt)
                        )
                    }
                }
                finish()
            }

            SlotWaitDecision.TooLong -> {
                record("slot. still busy", SlotWaitRules.duration(waited))
                finish()
            }
        }
    }

    private fun watchProcesses(alive: List<IBinder>) {
        processes?.forget()
        processes = if (alive.isEmpty()) null else SlotProcesses(alive).also { it.watch() }
    }

    /** Keeps the binders: Android forgets who to tell once nothing holds them. */
    private inner class SlotProcesses(private val alive: List<IBinder>) : IBinder.DeathRecipient {
        fun watch() {
            alive.forEach { binder ->
                runCatching { binder.linkToDeath(this, 0) }.onFailure { binderDied() }
            }
        }

        fun forget() {
            alive.forEach { binder -> runCatching { binder.unlinkToDeath(this, 0) } }
        }

        override fun binderDied() {
            handler.post {
                if (onReady == null || processes !== this) return@post
                watchProcesses(emptyList())
                closedWhileBusy = true
                stayAwake()
                ask()
            }
        }
    }

    private fun finish() {
        val ready = onReady ?: return
        stop()
        // The wait can end minutes after the screen turned off.
        keepAwake(AWAKE_MARGIN_MS)
        ready()
    }

    private fun record(what: String, detail: String) {
        DiagnosticsStateStore.recordEvent(appContext, "Sleep → $what · $detail")
    }

    private fun setAlarm(at: Long) {
        val alarms = alarmManager ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (exact) {
            alarms.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, TAG, limitAlarm, handler)
        } else {
            alarms.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, TAG, limitAlarm, handler)
        }
    }
}
