package com.med.sleepmanager.rules

/** A wake lock that is still held when the device wakes. */
data class HeldWakeLock(
    val tag: String,
    val heldMs: Long,
    /** The app the work is done for, or the app that holds the lock. */
    val uid: Int
) {
    val isAudio: Boolean get() = tag == "AudioMix"
}

/** Turns one sleep session into a short report shown after wake. */
object SleepReportRules {
    /** Short sleeps say little: starting and ending sleep takes most of the time. */
    const val MIN_REPORT_MS = 10L * 60L * 1000L
    private const val GOOD_DEEP_SLEEP_PERCENT = 80.0
    private const val FIRST_APP_UID = 10_000

    private val LOCK =
        Regex(
            "PARTIAL_WAKE_LOCK\\s+'([^']*)'(.*?)ACQ=-(\\S+).*?" +
                "\\(uid=(\\d+)[^)]*?(?:WorkSource\\{(\\d+)[^}]*\\}[^)]*)?\\)"
        )
    private val TIME_PART = Regex("(\\d+)(ms|[dhms])")

    fun shouldReport(durationMs: Long, deepSleepPercent: Double?): Boolean =
        deepSleepPercent != null && durationMs >= MIN_REPORT_MS

    fun sleptBadly(deepSleepPercent: Double): Boolean =
        deepSleepPercent < GOOD_DEEP_SLEEP_PERCENT

    /** [used] is null when the battery was charged during the sleep. */
    fun summary(durationMs: Long, deepSleepPercent: Double, used: BatteryPercentRules.Used?): String {
        val battery =
            when {
                used == null -> ""
                used.lessThan -> ", less than ${used.value}% battery used"
                else -> ", ${used.value}% battery used"
            }
        return "deep sleep ${deepSleepPercent.toInt()}% of ${duration(durationMs)}$battery"
    }

    /** Reads `dumpsys power`. Locks that Android disabled do not count. */
    fun heldLocks(output: String?): List<HeldWakeLock> =
        output.orEmpty().split('\n', ';').mapNotNull { line ->
            val (tag, flags, held, owner, worker) =
                LOCK.find(line)?.destructured ?: return@mapNotNull null
            if ("DISABLED" in flags) return@mapNotNull null
            HeldWakeLock(tag, parseDuration(held), (worker.ifEmpty { owner }).toInt())
        }

    /**
     * The lock that explains most of the time spent awake. Android measures
     * how long a lock was held without counting deep sleep, so it is compared
     * with the time awake. An app is preferred over the system.
     */
    fun mainBlocker(locks: List<HeldWakeLock>, awakeMs: Long, ownUid: Int): HeldWakeLock? =
        locks
            .filter { it.uid != ownUid && awakeMs > 0L && it.heldMs >= awakeMs / 2 }
            .maxWithOrNull(compareBy({ it.uid >= FIRST_APP_UID }, { it.heldMs }))

    private fun duration(ms: Long): String {
        val minutes = ms / 60_000L
        return if (minutes >= 60L) "${minutes / 60L}h ${minutes % 60L}m" else "${minutes}m"
    }

    private fun parseDuration(value: String): Long =
        TIME_PART.findAll(value).sumOf { part ->
            part.groupValues[1].toLong() *
                when (part.groupValues[2]) {
                    "d" -> 86_400_000L
                    "h" -> 3_600_000L
                    "m" -> 60_000L
                    "s" -> 1_000L
                    else -> 1L
                }
        }
}
