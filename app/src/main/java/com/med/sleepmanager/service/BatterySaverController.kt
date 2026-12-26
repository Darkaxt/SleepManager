package com.med.sleepmanager.service

import android.app.UiModeManager
import android.content.Context
import android.util.Log
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.rules.BatterySaverConstants
import com.med.sleepmanager.rules.BatterySaverPolicy
import com.med.sleepmanager.rules.BatterySaverPowerEventDecision
import com.med.sleepmanager.device.DeviceControlController
import com.med.sleepmanager.device.DeviceControlStore
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore

/**
 * Battery Saver during sleep: turn it on for sleep, defer it while external
 * power is connected and restore the user's previous state on wake.
 * Ownership is persisted in DeviceControlStore so a restart can still restore
 * it.
 *
 * Moved from SleepManagerService; the service supplies its sleep state.
 * Darkaxt fork: upstream's periodic-sync lift/re-apply helpers are dropped
 * with periodic sync (removed in 0.8.0.14).
 */
internal class BatterySaverController(
    private val context: Context,
    private val isEffectivelySleeping: () -> Boolean
) {
    fun willEnableForSleep(): Boolean {
        val manageEnabled = AppPreferences.manageBatterySaver(context)
        if (!manageEnabled) return false

        val controlSupported =
            DeviceControlController.supportsBatterySaverControl(context)
        if (!controlSupported) return false

        val owned = DeviceControlStore.batterySaver(context)
        val current = DeviceControlController.batterySaverEnabled(context)
        if (
            owned.owned &&
            !BatterySaverPolicy.isPausedClaim(owned.owned, owned.previous, current)
        ) {
            return false
        }

        return BatterySaverPolicy.shouldEnableForSleep(
            manageEnabled = manageEnabled,
            controlSupported = controlSupported,
            owned = false,
            currentlyEnabled = current,
            externalPowerConnected =
                DeviceControlController.externalPowerConnected(context)
        )
    }

    fun applyForSleep() {
        val manageEnabled = AppPreferences.manageBatterySaver(context)
        if (!manageEnabled) {
            DeviceControlStore.setBatterySaverDeferredForExternalPower(
                context,
                deferred = false
            )
            return
        }

        val controlSupported =
            DeviceControlController.supportsBatterySaverControl(context)
        if (!controlSupported) {
            DeviceControlStore.setBatterySaverDeferredForExternalPower(
                context,
                deferred = false
            )
            return
        }

        val owned = DeviceControlStore.batterySaver(context)
        val previous = DeviceControlController.batterySaverEnabled(context)
        if (
            owned.owned &&
            !BatterySaverPolicy.isPausedClaim(owned.owned, owned.previous, previous)
        ) {
            return
        }

        val externalPowerConnected =
            DeviceControlController.externalPowerConnected(context)
        if (
            !BatterySaverPolicy.shouldEnableForSleep(
                manageEnabled = manageEnabled,
                controlSupported = controlSupported,
                owned = false,
                currentlyEnabled = previous,
                externalPowerConnected = externalPowerConnected
            )
        ) {
            if (externalPowerConnected && !previous) {
                DeviceControlStore.setBatterySaverDeferredForExternalPower(
                    context,
                    deferred = true
                )
                Log.i(
                    TAG,
                    "Battery Saver skipped for sleep: external power connected"
                )
                DiagnosticsStateStore.recordEvent(
                    context,
                    "Sleep → Battery Saver deferred · external power"
                )
            } else {
                DeviceControlStore.setBatterySaverDeferredForExternalPower(
                    context,
                    deferred = false
                )
            }
            return
        }

        DeviceControlStore.setBatterySaverDeferredForExternalPower(
            context,
            deferred = false
        )

        // Persist ownership before the privileged call. If the process dies
        // immediately after the toggle, wake recovery still knows what to undo.
        if (
            !owned.owned &&
            !DeviceControlStore.takeBatterySaverOwnership(context, previous = false)
        ) {
            DeviceControlStore.clearBatterySaverOwnership(context)
            Log.w(TAG, "Battery Saver ownership could not be saved; left unchanged")
            return
        }

        if (enableForSleepOnly()) {
            Log.i(TAG, "Battery Saver enabled for sleep")
            DiagnosticsStateStore.recordEvent(
                context,
                "Sleep → Battery Saver enabled"
            )
        } else {
            // Unconfirmed, not proven unchanged: the switch may be on. Keep
            // ownership; restore clears it when the state is still previous.
            Log.w(TAG, "Unable to enable Battery Saver for sleep")
            DiagnosticsStateStore.recordEvent(
                context,
                "Sleep → Battery Saver enable failed"
            )
        }
    }

    fun onExternalPowerChanged(connected: Boolean) {
        val effectivelySleeping = isEffectivelySleeping()
        val manageEnabled = AppPreferences.manageBatterySaver(context)
        val controlSupported =
            DeviceControlController.supportsBatterySaverControl(context)
        val deferred =
            DeviceControlStore.batterySaverDeferredForExternalPower(context)
        val owned = DeviceControlStore.batterySaver(context)
        val current = DeviceControlController.batterySaverEnabled(context)

        if (!effectivelySleeping) {
            DeviceControlStore.setBatterySaverDeferredForExternalPower(
                context,
                deferred = false
            )
            // A restore that could not be confirmed on wake gets another try
            // here: unplugging is when Android would bring the mode back.
            if (owned.owned) restoreOwned("Power change")
            return
        }

        when (
            BatterySaverPolicy.powerEventDecision(
                manageEnabled = manageEnabled,
                controlSupported = controlSupported,
                effectivelySleeping = true,
                externalPowerConnected = connected,
                deferredForExternalPower = deferred,
                owned = owned.owned,
                previous = owned.previous,
                currentlyEnabled = current
            )
        ) {
            BatterySaverPowerEventDecision.NOTHING -> {
                if (!manageEnabled && deferred) {
                    DeviceControlStore.setBatterySaverDeferredForExternalPower(
                        context,
                        deferred = false
                    )
                }
            }

            BatterySaverPowerEventDecision.ENABLE_SLEEP_STATE -> {
                if (
                    !owned.owned &&
                    !DeviceControlStore.takeBatterySaverOwnership(context, previous = current)
                ) {
                    DeviceControlStore.clearBatterySaverOwnership(context)
                    Log.w(TAG, "Battery Saver ownership could not be saved; left unchanged")
                    return
                }
                if (enableForSleepOnly()) {
                    DeviceControlStore.setBatterySaverDeferredForExternalPower(
                        context,
                        deferred = false
                    )
                    Log.i(
                        TAG,
                        "External power disconnected during sleep -> Battery Saver enabled"
                    )
                    DiagnosticsStateStore.recordEvent(
                        context,
                        "Sleep power disconnected → Battery Saver enabled"
                    )
                } else {
                    // Kept for restore to reconcile, as in applyForSleep.
                    Log.w(
                        TAG,
                        "Unable to enable Battery Saver after external power disconnect"
                    )
                    DiagnosticsStateStore.recordEvent(
                        context,
                        "Sleep power disconnected → Battery Saver enable failed"
                    )
                }
            }

            BatterySaverPowerEventDecision.RESTORE_PREVIOUS -> {
                val restored =
                    restoreOwned("External power connected")
                // Off with the claim still pending is paused too: unplugging
                // must still continue the sleep state.
                if (
                    (restored || !DeviceControlController.batterySaverEnabled(context)) &&
                    manageEnabled &&
                    owned.owned &&
                    !owned.previous
                ) {
                    DeviceControlStore.setBatterySaverDeferredForExternalPower(
                        context,
                        deferred = true
                    )
                    DiagnosticsStateStore.recordEvent(
                        context,
                        "Sleep power connected → Battery Saver deferred"
                    )
                }
            }
        }
    }

    /**
     * Restores Battery Saver, then its policy. The policy is only put back
     * once Battery Saver is back to the user's state, so the theme never
     * flips while the screen is on; either one still pending fails the
     * restore so the caller keeps retrying.
     */
    fun restoreOwned(reason: String): Boolean {
        if (!restoreOwnedBatterySaver(reason)) return false
        return restoreDarkThemeSetting(reason)
    }

    private fun restoreOwnedBatterySaver(reason: String): Boolean {
        val owned = DeviceControlStore.batterySaver(context)
        if (!owned.owned) return true

        val restored =
            BatterySaverPolicy.restore(
                previous = owned.previous,
                clearSticky = DeviceControlController::clearBatterySaverSticky,
                isEnabled = { DeviceControlController.batterySaverEnabled(context) },
                setEnabled = DeviceControlController::setBatterySaverEnabled
            )
        if (restored) {
            DeviceControlStore.clearBatterySaverOwnership(context)
            Log.i(TAG, "Battery Saver restored after $reason")
            DiagnosticsStateStore.recordEvent(
                context,
                "$reason → Battery Saver restored"
            )
        } else {
            Log.w(TAG, "Battery Saver restore failed after $reason")
            SleepCycleStore.markRestoreProblem(
                context,
                "Battery Saver restore is still pending."
            )
            DiagnosticsStateStore.recordEvent(
                context,
                "$reason → Battery Saver restore failed"
            )
        }
        return restored
    }

    /**
     * Completes the owned sleep state after the service was restarted: turns
     * it back on, or only clears the sticky flag when it is still on.
     */
    fun reapplyAfterRecovery() {
        if (DeviceControlController.batterySaverEnabled(context)) {
            DeviceControlController.clearBatterySaverSticky()
        } else if (enableForSleepOnly()) {
            Log.i(TAG, "Recovery -> Battery Saver sleep state re-applied")
        }
    }

    /**
     * Turns Battery Saver on for this sleep only, so Android does not bring it
     * back by itself after charging, and without forcing the dark theme.
     * Otherwise, on a light or automatic system theme, turning it off on wake
     * switches the theme at the moment apps resume, which can crash the
     * stock launcher (Quickstep) running behind a third-party home app.
     */
    private fun enableForSleepOnly(): Boolean {
        suppressBatterySaverDarkTheme()
        val enabled = DeviceControlController.setBatterySaverEnabled(true)
        // Also when unconfirmed: the switch may be on. If this fails, the
        // claim stays and restore confirms the flag before releasing it.
        DeviceControlController.clearBatterySaverSticky()
        return enabled
    }

    private fun suppressBatterySaverDarkTheme() {
        if (systemDarkThemeAlwaysOn()) return

        val current = DeviceControlController.batterySaverConstants().getOrElse {
            Log.w(TAG, "Battery Saver policy unreadable; dark theme left to Android", it)
            return
        }
        val owned = DeviceControlStore.batterySaverConstants(context)
        val original = if (owned != null) owned.previous else current
        if (owned == null && BatterySaverConstants.isNightModeDisabled(original)) return
        val updated = BatterySaverConstants.withNightModeDisabled(original)
        if (updated == null) {
            Log.w(TAG, "Battery Saver policy has an unusual value; left untouched")
            return
        }
        if (current == updated) return
        if (owned != null && current != original) {
            // Another app changed the policy since SleepManager recorded it;
            // that value is now the user's, so stop owning it.
            DeviceControlStore.clearBatterySaverConstantsOwnership(context)
            Log.i(TAG, "Battery Saver policy changed by another app; ownership released")
            return
        }

        // Persist the original first, so a crash can still restore it. No
        // durable record, no write.
        if (
            owned == null &&
            !DeviceControlStore.takeBatterySaverConstantsOwnership(context, original)
        ) {
            DeviceControlStore.clearBatterySaverConstantsOwnership(context)
            Log.w(TAG, "Battery Saver policy original could not be saved; left untouched")
            return
        }
        when (DeviceControlController.setBatterySaverConstants(updated)) {
            DeviceControlController.PolicyWriteResult.APPLIED -> {
                Log.i(TAG, "Battery Saver dark theme disabled for sleep")
                DiagnosticsStateStore.recordEvent(
                    context,
                    "Sleep → Battery Saver dark theme disabled"
                )
            }

            DeviceControlController.PolicyWriteResult.NOT_APPLIED -> {
                DeviceControlStore.clearBatterySaverConstantsOwnership(context)
                DiagnosticsStateStore.recordEvent(
                    context,
                    "Sleep → Battery Saver dark theme unchanged"
                )
            }

            // The write may have landed: keep the original so restore can
            // still put it back.
            DeviceControlController.PolicyWriteResult.UNKNOWN ->
                Log.w(TAG, "Battery Saver policy write unverified; original kept for restore")
        }
    }

    /**
     * Puts back the user's original Battery Saver policy, if SleepManager
     * changed it. True when nothing is left to restore.
     */
    fun restoreDarkThemeSetting(reason: String): Boolean {
        val owned = DeviceControlStore.batterySaverConstants(context) ?: return true
        val current = DeviceControlController.batterySaverConstants().getOrElse {
            Log.w(TAG, "Battery Saver policy unreadable after $reason", it)
            markPolicyRestorePending(reason)
            return false
        }
        if (current != BatterySaverConstants.withNightModeDisabled(owned.previous)) {
            // Already the original, or changed by another app since: either
            // way it is no longer SleepManager's value to put back.
            DeviceControlStore.clearBatterySaverConstantsOwnership(context)
            return true
        }
        if (
            DeviceControlController.setBatterySaverConstants(owned.previous) ==
            DeviceControlController.PolicyWriteResult.APPLIED
        ) {
            DeviceControlStore.clearBatterySaverConstantsOwnership(context)
            Log.i(TAG, "Battery Saver policy restored after $reason")
            return true
        }
        markPolicyRestorePending(reason)
        return false
    }

    private fun markPolicyRestorePending(reason: String) {
        Log.w(TAG, "Battery Saver policy restore failed after $reason")
        SleepCycleStore.markRestoreProblem(
            context,
            "Battery Saver theme setting restore is still pending."
        )
        DiagnosticsStateStore.recordEvent(
            context,
            "$reason → Battery Saver policy restore pending"
        )
    }

    private fun systemDarkThemeAlwaysOn(): Boolean =
        context.getSystemService(UiModeManager::class.java)?.nightMode ==
            UiModeManager.MODE_NIGHT_YES

    private companion object {
        const val TAG = "SleepManager"
    }
}
