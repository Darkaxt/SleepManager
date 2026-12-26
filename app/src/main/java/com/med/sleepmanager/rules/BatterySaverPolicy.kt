package com.med.sleepmanager.rules

enum class BatterySaverRestoreDecision {
    NOTHING_TO_RESTORE,
    CLEAR_OWNERSHIP,
    RESTORE_PREVIOUS
}

enum class BatterySaverRecoveryDecision {
    NOTHING,
    RESTORE_PREVIOUS,
    REAPPLY_SLEEP_STATE
}

enum class BatterySaverPowerEventDecision {
    NOTHING,
    ENABLE_SLEEP_STATE,
    RESTORE_PREVIOUS
}

object BatterySaverPolicy {
    /**
     * Whether a `settings get global low_power_sticky` answer proves the flag
     * is off. Android treats an unset flag ("null") as off; no output or
     * anything unexpected proves nothing.
     */
    fun isStickyCleared(output: String?): Boolean =
        when (output?.trim()) {
            "0", "null" -> true
            else -> false
        }

    /**
     * Puts Battery Saver back to [previous]. True only when SleepManager's
     * claim may be released.
     *
     * A sleep-only Battery Saver that a charger paused reads as off, yet
     * Android turns it on again on unplug while the sticky flag is set. Off is
     * therefore only a restored state once [clearSticky] has confirmed the
     * flag is gone. A mode that is still on is turned off either way.
     */
    fun restore(
        previous: Boolean,
        clearSticky: () -> Boolean,
        isEnabled: () -> Boolean,
        setEnabled: (Boolean) -> Boolean
    ): Boolean {
        // Before reading the mode: this also cancels a pending return.
        val clearedFirst = previous || clearSticky()
        if (
            restoreDecision(owned = true, previous = previous, current = isEnabled()) ==
            BatterySaverRestoreDecision.CLEAR_OWNERSHIP
        ) {
            return clearedFirst
        }
        val modeRestored = setEnabled(previous)
        // Turning the mode off can rewrite the flag, so confirm it again.
        val clearedLast = previous || clearSticky()
        return modeRestored && clearedLast
    }

    /**
     * True when an earlier restore left its claim behind with Battery Saver
     * already off: the claim must not keep sleep from turning it on again.
     */
    fun isPausedClaim(owned: Boolean, previous: Boolean, currentlyEnabled: Boolean): Boolean =
        owned && !previous && !currentlyEnabled

    fun shouldEnableForSleep(
        manageEnabled: Boolean,
        controlSupported: Boolean,
        owned: Boolean,
        currentlyEnabled: Boolean,
        externalPowerConnected: Boolean = false
    ): Boolean =
        manageEnabled &&
            controlSupported &&
            !owned &&
            !currentlyEnabled &&
            !externalPowerConnected

    fun restoreDecision(
        owned: Boolean,
        previous: Boolean,
        current: Boolean
    ): BatterySaverRestoreDecision =
        when {
            !owned -> BatterySaverRestoreDecision.NOTHING_TO_RESTORE
            current == previous -> BatterySaverRestoreDecision.CLEAR_OWNERSHIP
            else -> BatterySaverRestoreDecision.RESTORE_PREVIOUS
        }

    fun recoveryDecision(
        owned: Boolean,
        realWake: Boolean,
        effectivelySleeping: Boolean?,
        previous: Boolean,
        manageEnabled: Boolean?,
        currentlyEnabled: Boolean?,
        externalPowerConnected: Boolean? = null
    ): BatterySaverRecoveryDecision =
        when {
            !owned ->
                BatterySaverRecoveryDecision.NOTHING
            realWake ->
                BatterySaverRecoveryDecision.RESTORE_PREVIOUS
            effectivelySleeping != true ->
                BatterySaverRecoveryDecision.NOTHING
            externalPowerConnected == true ->
                BatterySaverRecoveryDecision.RESTORE_PREVIOUS
            previous ->
                BatterySaverRecoveryDecision.NOTHING
            manageEnabled != true ->
                BatterySaverRecoveryDecision.NOTHING
            // Also when it is on: the restart may have interrupted the step
            // that clears the sticky flag.
            currentlyEnabled != null ->
                BatterySaverRecoveryDecision.REAPPLY_SLEEP_STATE
            else ->
                BatterySaverRecoveryDecision.NOTHING
        }

    fun powerEventDecision(
        manageEnabled: Boolean,
        controlSupported: Boolean,
        effectivelySleeping: Boolean,
        externalPowerConnected: Boolean,
        deferredForExternalPower: Boolean,
        owned: Boolean,
        previous: Boolean,
        currentlyEnabled: Boolean
    ): BatterySaverPowerEventDecision =
        when {
            !controlSupported || !effectivelySleeping ->
                BatterySaverPowerEventDecision.NOTHING
            externalPowerConnected && owned ->
                BatterySaverPowerEventDecision.RESTORE_PREVIOUS
            externalPowerConnected ->
                BatterySaverPowerEventDecision.NOTHING
            // A paused claim continues without the deferral mark: the plug-in
            // event may have been missed or its capability read failed.
            !deferredForExternalPower &&
                !isPausedClaim(owned, previous, currentlyEnabled) ->
                BatterySaverPowerEventDecision.NOTHING
            shouldEnableForSleep(
                manageEnabled = manageEnabled,
                controlSupported = true,
                owned = owned && !isPausedClaim(owned, previous, currentlyEnabled),
                currentlyEnabled = currentlyEnabled,
                externalPowerConnected = false
            ) ->
                BatterySaverPowerEventDecision.ENABLE_SLEEP_STATE
            else ->
                BatterySaverPowerEventDecision.NOTHING
        }
}
