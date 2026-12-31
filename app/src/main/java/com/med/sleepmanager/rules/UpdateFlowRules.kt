package com.med.sleepmanager.rules

enum class UpdateTarget { HELPER, APP }

enum class InstallerOutcome { INSTALLED, NOT_ALLOWED, NOT_INSTALLED }

/** What an update installs, in which order, and what the Android installer did. */
object UpdateFlowRules {
    /** The Helper goes first: Android closes SleepManager while it is being updated. */
    fun order(app: Boolean, helper: Boolean): List<UpdateTarget> =
        listOfNotNull(
            UpdateTarget.HELPER.takeIf { helper },
            UpdateTarget.APP.takeIf { app }
        )

    fun outcome(stillNeeded: Boolean, installsAllowed: Boolean): InstallerOutcome =
        when {
            !stillNeeded -> InstallerOutcome.INSTALLED
            !installsAllowed -> InstallerOutcome.NOT_ALLOWED
            else -> InstallerOutcome.NOT_INSTALLED
        }

    /**
     * Whether opening SleepManager should show the updates in About. Android gives the
     * notification's request again when it restores the app or reopens it from recent apps:
     * it was already answered then.
     */
    fun opensUpdates(requested: Boolean, restored: Boolean, fromRecentApps: Boolean): Boolean =
        requested && !restored && !fromRecentApps

    /** Null when the server does not say how large the file is. */
    fun percent(received: Long, total: Long): Int? =
        if (total <= 0L) null else (received * 100 / total).toInt().coerceIn(0, 100)
}

enum class CheckAge { JUST_NOW, MINUTES, HOURS, DAYS }

/** "Checked 5 min ago": how old the last update check is. */
object CheckAgeRules {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    fun age(checkedAt: Long, now: Long): Pair<CheckAge, Int> {
        // A clock set back since then must not give a negative age.
        val elapsed = (now - checkedAt).coerceAtLeast(0L)
        return when {
            elapsed < MINUTE -> CheckAge.JUST_NOW to 0
            elapsed < HOUR -> CheckAge.MINUTES to (elapsed / MINUTE).toInt()
            elapsed < DAY -> CheckAge.HOURS to (elapsed / HOUR).toInt()
            else -> CheckAge.DAYS to (elapsed / DAY).toInt()
        }
    }
}
