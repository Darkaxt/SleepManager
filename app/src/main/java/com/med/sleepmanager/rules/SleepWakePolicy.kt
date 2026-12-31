package com.med.sleepmanager.rules

object SleepWakePolicy {
    /**
     * A cycle can stay open after a real wake, while an app is still being
     * restored. The next sleep must then start afresh, or nothing would be
     * turned off. Radios that are still off keep their cycle, unless the
     * Helper gets a new request: it settles the previous one first.
     */
    fun startsNewSleep(
        cycleActive: Boolean,
        wakeStarted: Boolean,
        directRadiosPending: Boolean,
        helperRestorePending: Boolean,
        helperUsedAgain: Boolean
    ): Boolean =
        !cycleActive ||
            (
                wakeStarted &&
                    !directRadiosPending &&
                    (!helperRestorePending || helperUsedAgain)
            )

    data class WakeDecision(
        val suppressWake: Boolean,
        val cancelSleepDelay: Boolean,
        val restoreNormalWake: Boolean,
        val requestClosedLidLock: Boolean
    )

    fun onScreenOn(
        closedLidProtectionEnabled: Boolean,
        lidClosed: Boolean,
        sleepDelayPending: Boolean
    ): WakeDecision {
        val suppress = closedLidProtectionEnabled && lidClosed
        return WakeDecision(
            suppressWake = suppress,
            cancelSleepDelay = !suppress && sleepDelayPending,
            restoreNormalWake = !suppress,
            requestClosedLidLock = suppress
        )
    }

    fun isSuppressedClosedLidFalseWake(
        interactive: Boolean,
        closedLidProtectionEnabled: Boolean,
        lidClosed: Boolean,
        bypassClosedLidProtection: Boolean
    ): Boolean =
        interactive &&
            closedLidProtectionEnabled &&
            lidClosed &&
            !bypassClosedLidProtection

    fun isEffectivelySleeping(
        interactive: Boolean,
        closedLidProtectionEnabled: Boolean,
        lidClosed: Boolean,
        bypassClosedLidProtection: Boolean
    ): Boolean =
        !interactive ||
            isSuppressedClosedLidFalseWake(
                interactive = interactive,
                closedLidProtectionEnabled = closedLidProtectionEnabled,
                lidClosed = lidClosed,
                bypassClosedLidProtection = bypassClosedLidProtection
            )

    fun isRealWake(
        interactive: Boolean,
        closedLidProtectionEnabled: Boolean,
        lidClosed: Boolean,
        bypassClosedLidProtection: Boolean
    ): Boolean =
        interactive &&
            !isSuppressedClosedLidFalseWake(
                interactive = interactive,
                closedLidProtectionEnabled = closedLidProtectionEnabled,
                lidClosed = lidClosed,
                bypassClosedLidProtection = bypassClosedLidProtection
            )

    /**
     * A suppressed closed-lid false wake must not restart or recover an
     * already-running sleep transaction when the forced re-sleep produces a
     * second SCREEN_OFF. Preserve the original ownership until a real wake.
     */
    fun shouldPreserveSleepTransactionOnFalseWake(
        suppressWake: Boolean,
        sleepDelayPending: Boolean,
        cycleActive: Boolean,
        actionsApplied: Boolean,
        stopWaitPending: Boolean
    ): Boolean =
        suppressWake &&
            (
                sleepDelayPending ||
                    cycleActive ||
                    actionsApplied ||
                    stopWaitPending
            )

    /**
     * STOP-capable integrations must settle before SleepManager applies an
     * action that can make their runtime state harder to verify.
     *
     * Wi-Fi only counts when a radio backend is available to actually turn it
     * off. Battery Saver counts independently because it can change app run
     * conditions even when SleepManager leaves Wi-Fi untouched.
     */
    fun shouldWaitForManagedStopsBeforeDisruptiveSleepAction(
        wifiManaged: Boolean,
        radioControlAvailable: Boolean,
        batterySaverWillEnable: Boolean,
        syncthingStopRequested: Boolean
    ): Boolean {
        val disruptiveActionPending =
            (wifiManaged && radioControlAvailable) || batterySaverWillEnable

        return disruptiveActionPending && syncthingStopRequested
    }

    /**
     * Preserve radio-control ordering for Tailscale, while also making Battery
     * Saver wait for a pending VPN disconnect verification.
     */
    fun shouldWaitForTailscaleBeforeDisruptiveSleepAction(
        radioControlAvailable: Boolean,
        batterySaverWillEnable: Boolean,
        tailscaleVerificationPending: Boolean
    ): Boolean =
        tailscaleVerificationPending &&
            (radioControlAvailable || batterySaverWillEnable)

    /**
     * A newly-created sleep transaction must stay alive while STOP/Tailscale
     * gates still have disruptive sleep work to run. This matters for direct
     * PServer radios because their ownership is created only when the gate
     * finally applies the sleep radio state.
     */
    fun shouldCompleteSleepCycleAfterFreshActions(
        postStopActionsPending: Boolean
    ): Boolean =
        !postStopActionsPending

    /**
     * A wake has just put the radios back. When the screen already went off
     * again after that wake, the sleep it asked for still has to run; without
     * this the radios stay on until the next wake.
     */
    fun shouldResumeSleep(
        screenOffSinceWake: Boolean,
        effectivelySleeping: Boolean,
        enabled: Boolean,
        disableRestoreRequested: Boolean
    ): Boolean =
        screenOffSinceWake &&
            effectivelySleeping &&
            enabled &&
            !disableRestoreRequested
}
