package com.med.sleepmanager.rules

import java.text.SimpleDateFormat
import java.util.Locale

/** Why Android ended an app, from `dumpsys activity exit-info`. */
object AppExitRules {
    enum class Cause { LOW_MEMORY, CRASHED, NOT_RESPONDING, CLOSED_BY_SYSTEM, UNKNOWN }

    private val TIME = Regex("timestamp=(\\d{4}-\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d)")
    private val REASON = Regex("reason=\\d+ \\(([A-Z_ ]+)")

    /** One line, because some privileged shells only return the first one. */
    fun command(packageName: String): String =
        "dumpsys activity exit-info $packageName | " +
            "grep -oE 'timestamp=[0-9: .-]+|reason=[0-9]+ [(][A-Z_ ]+' | " +
            "head -n 2 | tr '\\n' ';'"

    /** The most recent exit comes first; an exit from before the sleep is not the cause. */
    fun cause(output: String?, sleepStartedAt: Long): Cause {
        val text = output.orEmpty()
        val endedAt =
            TIME.find(text)?.groupValues?.get(1)?.let { time ->
                runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(time)?.time }
                    .getOrNull()
            } ?: return Cause.UNKNOWN
        if (endedAt < sleepStartedAt - 1_000L) return Cause.UNKNOWN
        val reason =
            REASON.find(text)?.groupValues?.get(1)?.replace('_', ' ') ?: return Cause.UNKNOWN
        return when {
            reason.startsWith("LOW MEMORY") -> Cause.LOW_MEMORY
            reason.startsWith("APP CRASH") || reason.startsWith("CRASH") -> Cause.CRASHED
            reason.startsWith("ANR") -> Cause.NOT_RESPONDING
            reason.startsWith("USER") ||
                reason.startsWith("OTHER KILLS") ||
                reason.startsWith("SIGNALED") ||
                reason.startsWith("EXCESSIVE") ||
                reason.startsWith("FREEZER") -> Cause.CLOSED_BY_SYSTEM
            else -> Cause.UNKNOWN
        }
    }

    fun describe(cause: Cause): String =
        when (cause) {
            Cause.LOW_MEMORY -> "Android needed the memory"
            Cause.CRASHED -> "it crashed"
            Cause.NOT_RESPONDING -> "it stopped responding"
            Cause.CLOSED_BY_SYSTEM -> "the system or another app closed it"
            Cause.UNKNOWN -> "unknown reason"
        }
}
