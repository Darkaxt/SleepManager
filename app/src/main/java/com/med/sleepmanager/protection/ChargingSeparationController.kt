package com.med.sleepmanager.protection

import android.content.Context
import android.util.Log
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.device.DeviceControlController
import com.med.sleepmanager.device.DeviceControlStore
import com.med.sleepmanager.rules.ChargingSeparationOwnedApplyDecision
import com.med.sleepmanager.rules.ChargingSeparationPolicy
import com.med.sleepmanager.rules.ChargingSeparationRestoreDecision

/**
 * Turns Charging Separation off while the lid is closed (unless docked to an
 * external display) and restores the user's previous setting afterwards.
 * Ownership is persisted in DeviceControlStore so a restart can restore it.
 *
 * Moved verbatim from SleepManagerService; the service supplies the live lid
 * and display state.
 */
internal class ChargingSeparationController(
    private val context: Context,
    private val isLidClosed: () -> Boolean,
    private val isExternalDisplayConnected: () -> Boolean
) {
    fun applyForClosedLid(reason: String) {
        val manageChargingSeparation =
            AppPreferences.manageChargingSeparationWithLid(context)
        val lidSupported = LidMonitor.isSupported()
        val chargingControlSupported =
            DeviceControlController.supportsChargingSeparationControl(context)
        val dockBypass =
            manageChargingSeparation &&
                lidSupported &&
                chargingControlSupported &&
                isLidClosed() &&
                isExternalDisplayConnected()

        if (dockBypass) {
            DiagnosticsStateStore.recordEvent(
                context,
                "Lid closed dock → Charging Separation unchanged"
            )
        }

        if (
            !manageChargingSeparation ||
            !lidSupported ||
            !chargingControlSupported ||
            !isLidClosed() ||
            dockBypass
        ) {
            restoreOwned(reason)
            return
        }

        val existingOwnership =
            DeviceControlStore.chargingSeparation(context)
        if (existingOwnership.owned) {
            val current =
                DeviceControlController.chargingSeparationState(context)
            when (
                ChargingSeparationPolicy.ownedApplyDecision(
                    previous = existingOwnership.previous,
                    current = current
                )
            ) {
                ChargingSeparationOwnedApplyDecision.ALREADY_DISABLED ->
                    return

                ChargingSeparationOwnedApplyDecision.REAPPLY_DISABLED -> {
                    if (
                        DeviceControlController
                            .setChargingSeparationEnabled(false)
                    ) {
                        Log.i(
                            TAG,
                            "Charging Separation sleep state re-applied ($reason)"
                        )
                    } else {
                        Log.w(
                            TAG,
                            "Charging Separation ownership exists but OFF state could not be confirmed ($reason)"
                        )
                    }
                }

                ChargingSeparationOwnedApplyDecision.CANNOT_CONFIRM_DISABLED -> {
                    Log.w(
                        TAG,
                        "Charging Separation ownership exists but OFF state could not be confirmed ($reason)"
                    )
                }
            }
            return
        }

        val previous =
            DeviceControlController.chargingSeparationState(context)
        if (
            !ChargingSeparationPolicy.shouldTakeOwnershipAndDisable(
                current = previous
            )
        ) {
            return
        }

        DeviceControlStore.takeChargingSeparationOwnership(
            context,
            previous = true
        )

        if (DeviceControlController.setChargingSeparationEnabled(false)) {
            Log.i(
                TAG,
                "Charging Separation disabled while lid is closed ($reason)"
            )
            DiagnosticsStateStore.recordEvent(
                context,
                "Lid closed → Charging Separation disabled"
            )
        } else {
            DeviceControlStore.clearChargingSeparationOwnership(context)
            Log.w(TAG, "Unable to disable Charging Separation")
            DiagnosticsStateStore.recordEvent(
                context,
                "Lid closed → Charging Separation disable failed"
            )
        }
    }

    fun restoreOwned(reason: String): Boolean {
        val owned = DeviceControlStore.chargingSeparation(context)
        if (!owned.owned) return true

        val current =
            DeviceControlController.chargingSeparationState(context)
        when (
            ChargingSeparationPolicy.restoreDecision(
                owned = true,
                previous = owned.previous,
                current = current
            )
        ) {
            ChargingSeparationRestoreDecision.NOTHING_TO_RESTORE ->
                return true

            ChargingSeparationRestoreDecision.CLEAR_OWNERSHIP -> {
                DeviceControlStore.clearChargingSeparationOwnership(context)
                return true
            }

            ChargingSeparationRestoreDecision.RESTORE_PREVIOUS -> Unit
        }

        val restored =
            DeviceControlController.setChargingSeparationEnabled(
                owned.previous
            )
        if (restored) {
            DeviceControlStore.clearChargingSeparationOwnership(context)
            Log.i(TAG, "Charging Separation restored ($reason)")
            DiagnosticsStateStore.recordEvent(
                context,
                "$reason → Charging Separation restored"
            )
        } else {
            Log.w(TAG, "Charging Separation restore failed ($reason)")
            DiagnosticsStateStore.recordEvent(
                context,
                "$reason → Charging Separation restore failed"
            )
        }
        return restored
    }

    private companion object {
        const val TAG = "SleepManager"
    }
}
