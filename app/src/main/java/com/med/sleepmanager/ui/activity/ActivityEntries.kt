package com.med.sleepmanager.ui.activity

internal enum class ActivityEntryKind { SLEEP, WAKE, OTHER }

/** One line of the Activity page: a whole sleep with its wake, or something else. */
internal data class ActivityEntry(
    val kind: ActivityEntryKind,
    val startedAt: Long,
    /** Null while the device sleeps, or when its wake was not recorded. */
    val endedAt: Long?,
    val summary: String,
    val problem: Boolean,
    val steps: List<ActivityTimelineStep>
)

/** Joins what happened between falling asleep and waking up into one entry. */
internal object ActivityEntries {
    /** Late results, such as Syncthing coming back, still belong to the last wake. */
    private const val AFTER_WAKE_MS = 5L * 60L * 1000L

    private class Sleep(val startedAt: Long) {
        val before = mutableListOf<ActivityTimelineStep>()
        val after = mutableListOf<ActivityTimelineStep>()
        var wokeAt: Long? = null
        var lastAt = startedAt
        var lastKind = ActivityTimelineKind.SLEEP
    }

    /** Takes the groups of [ActivityTimelineBuilder], newest first, and keeps that order. */
    fun from(groups: List<ActivityTimelineGroup>): List<ActivityEntry> {
        val entries = mutableListOf<Any>()
        var sleep: Sleep? = null

        groups.asReversed().forEach { group ->
            val current = sleep
            val asleep = current != null && current.wokeAt == null
            val justWoke =
                current?.wokeAt != null && group.startedAt - current.lastAt <= AFTER_WAKE_MS

            when (group.kind) {
                ActivityTimelineKind.SLEEP -> {
                    val sameSleep =
                        asleep && current?.lastKind in
                            setOf(
                                ActivityTimelineKind.PROTECTION,
                                ActivityTimelineKind.POWER,
                                ActivityTimelineKind.MAINTENANCE,
                                ActivityTimelineKind.RECOVERY
                            )
                    val target =
                        if (sameSleep && current != null) {
                            current
                        } else {
                            Sleep(group.startedAt).also {
                                entries += it
                                sleep = it.takeUnless { group.skippedSleep }
                            }
                        }
                    target.before += group.steps
                    target.lastAt = group.endedAt
                    target.lastKind = group.kind
                }

                ActivityTimelineKind.WAKE ->
                    if (current != null && (asleep || justWoke)) {
                        if (asleep) current.wokeAt = group.startedAt
                        current.after += group.steps
                        current.lastAt = group.endedAt
                        current.lastKind = group.kind
                    } else {
                        entries += single(ActivityEntryKind.WAKE, group.startedAt, group.steps)
                    }

                ActivityTimelineKind.SYSTEM ->
                    group.steps.forEach {
                        entries += single(ActivityEntryKind.OTHER, it.timestamp, listOf(it))
                    }

                else ->
                    if (current != null && (asleep || justWoke)) {
                        (if (asleep) current.before else current.after) += group.steps
                        current.lastAt = group.endedAt
                        current.lastKind = group.kind
                    } else {
                        entries += single(ActivityEntryKind.OTHER, group.startedAt, group.steps)
                    }
            }
        }

        return entries
            .map { if (it is Sleep) entry(it) else it as ActivityEntry }
            .asReversed()
    }

    fun isProblem(text: String): Boolean {
        val value = text.lowercase()
        return PROBLEMS.any(value::contains)
    }

    private fun single(
        kind: ActivityEntryKind,
        at: Long,
        steps: List<ActivityTimelineStep>
    ): ActivityEntry {
        val problem = steps.firstOrNull { isProblem(it.text) }
        return ActivityEntry(
            kind = kind,
            startedAt = at,
            endedAt = null,
            summary = (problem ?: steps.first()).text,
            problem = problem != null,
            steps = steps
        )
    }

    private fun entry(sleep: Sleep): ActivityEntry {
        val steps = sleep.before + sleep.after
        val problem = steps.firstOrNull { isProblem(it.text) }
        return ActivityEntry(
            kind = ActivityEntryKind.SLEEP,
            startedAt = sleep.startedAt,
            endedAt = sleep.wokeAt,
            summary = problem?.text ?: summary(sleep),
            problem = problem != null,
            steps = steps
        )
    }

    /** "Wi-Fi and Bluetooth turned off, restored on wake" rather than a list of actions. */
    private fun summary(sleep: Sleep): String {
        fun named(steps: List<ActivityTimelineStep>, suffix: String) =
            listOf("Wi-Fi", "Bluetooth").filter { name -> steps.any { it.text == name + suffix } }

        val off = named(sleep.before, ActivityTimelineBuilder.TURNED_OFF)
        if (off.isEmpty()) {
            return sleep.before.first().text
        }

        val back =
            if (sleep.after.any { it.text == ActivityTimelineBuilder.RADIOS_RESTORED }) {
                off
            } else {
                named(sleep.after, ActivityTimelineBuilder.BACK_ON)
            }
        val turnedOff = off.joinToString(" and ") + ActivityTimelineBuilder.TURNED_OFF
        return when {
            back.containsAll(off) -> "$turnedOff, restored on wake"
            else -> turnedOff
        }
    }

    private val PROBLEMS =
        listOf(
            "could not",
            "failed",
            "timed out",
            "unavailable",
            "not compatible",
            "not confirmed",
            "did not",
            "no network",
            "with some errors",
            "low on memory",
            "may still be off",
            "setup was not finished",
            "was closed during sleep",
            "kept awake by",
            "still keeping the device awake",
            "still pending",
            "was left running",
            "took too long"
        )
}
