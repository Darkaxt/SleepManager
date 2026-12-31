package com.med.sleepmanager.rules

/** What slot. says it still needs the network for, and how long sleep may wait for it. */
enum class SlotWork(val id: String, val longestWaitMs: Long) {
    SAVE("save", 60_000L),
    ACHIEVEMENTS("achievements", 60_000L),
    CACHE("cache", 5L * 60_000L),
    DOWNLOAD("download", 30L * 60_000L),

    /** Added to slot. after this version. */
    OTHER("", 60_000L);

    companion object {
        fun of(id: String): SlotWork =
            entries.firstOrNull { it != OTHER && it.id == id } ?: OTHER
    }
}

/** Empty when slot. needs nothing. */
data class SlotStatus(val work: Set<SlotWork>) {
    val busy: Boolean get() = work.isNotEmpty()
}

sealed interface SlotWaitDecision {
    /** Not busy, but a save may be about to start: ask again after [askAgainMs]. */
    data class Settle(val askAgainMs: Long) : SlotWaitDecision

    /** [keepAwake] is false when slot. keeps the processor awake itself. */
    data class Wait(val atMostMs: Long, val keepAwake: Boolean) : SlotWaitDecision

    data object Ready : SlotWaitDecision
    data object TooLong : SlotWaitDecision
}

object SlotWaitRules {
    /** slot. writes the game's save after the screen turned off, then sends it. */
    const val SETTLE_MS = 3_000L

    /** slot. is not waited for when it does not answer. */
    const val ANSWER_TIMEOUT_MS = 5_000L

    /** Plugged in, a download may finish: the battery loses nothing. */
    const val LONGEST_DOWNLOAD_PLUGGED_IN_MS = 6L * 60L * 60_000L

    /**
     * [idleMs] is null when slot. was busy or not asked yet. A null [status]
     * means that slot. did not answer, or not in a way this version understands.
     */
    fun decide(
        status: SlotStatus?,
        waitedMs: Long,
        idleMs: Long?,
        pluggedIn: Boolean
    ): SlotWaitDecision {
        if (status == null) return SlotWaitDecision.Ready
        if (!status.busy) {
            val idle = idleMs ?: 0L
            return if (idle >= SETTLE_MS) {
                SlotWaitDecision.Ready
            } else {
                SlotWaitDecision.Settle(SETTLE_MS - idle)
            }
        }

        val onBattery = status.work.maxOf { it.longestWaitMs }
        val downloading = SlotWork.DOWNLOAD in status.work
        val longest =
            if (downloading && pluggedIn) LONGEST_DOWNLOAD_PLUGGED_IN_MS else onBattery
        val left = longest - waitedMs
        if (left <= 0L) return SlotWaitDecision.TooLong
        return SlotWaitDecision.Wait(
            // Asking again at least this often notices an unplugged charger.
            atMostMs = minOf(left, onBattery),
            keepAwake = !downloading
        )
    }

    /** Waiting only helps when sleep would take the network away from slot. */
    fun shouldWait(
        enabled: Boolean,
        available: Boolean,
        turnsWifiOff: Boolean,
        disconnectsVpn: Boolean,
        turnsBatterySaverOn: Boolean
    ): Boolean =
        enabled && available && (turnsWifiOff || disconnectsVpn || turnsBatterySaverOn)

    /** "45 s", then "4 min". */
    fun duration(ms: Long): String =
        if (ms < 60_000L) "${(ms / 1_000L).coerceAtLeast(1L)} s" else "${ms / 60_000L} min"
}
