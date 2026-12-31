package com.med.sleepmanager.ui.state

import android.app.AlarmManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.device.BackgroundCleaning
import com.med.sleepmanager.device.DuraSpeed
import com.med.sleepmanager.device.RadioController
import com.med.sleepmanager.integration.HelperController
import com.med.sleepmanager.integration.HelperWifiControlAccess
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.SlotController
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.integration.TailscaleController
import com.med.sleepmanager.protection.ClosedLidAdmin
import com.med.sleepmanager.protection.LidMonitor
import com.med.sleepmanager.protection.PmicPowerButtonMonitor
import com.med.sleepmanager.update.HelperUpdateInfo
import com.med.sleepmanager.update.UpdateChecker
import com.med.sleepmanager.update.UpdateInfo
import com.med.sleepmanager.update.UpdateNotifier

/**
 * Everything the Home screen needs from PackageManager, sysfs, the device
 * policy service and preference-backed caches.
 *
 * These reads used to run inside `remember` blocks during composition, i.e.
 * on the UI thread, every time a refresh token changed. They are now read
 * once per poll on the live-refresh worker and handed to Compose as plain
 * values, so a scroll frame never waits on a binder call or a file read.
 */
@Immutable
internal data class HomeEnvironment(
    val setupComplete: Boolean,
    val directRadioAvailable: Boolean,
    val helperInstalled: Boolean,
    val helperBatteryUnrestricted: Boolean,
    val helperWifiControlAccess: HelperWifiControlAccess?,
    val helperVersion: String?,
    val syncthingTargets: List<SyncthingController.Target>,
    val selectedSyncthingTarget: SyncthingController.Target?,
    val tailscaleInstalled: Boolean,
    val tailscaleDisplayName: String? = null,
    val tailscaleVersion: String?,
    val raOfflineProxyInstalled: Boolean,
    val raOfflineProxyVersion: String?,
    val raOfflineProxyProviderAvailable: Boolean,
    val raOfflineProxyControlPermission: Boolean,
    val raOfflineProxyRuntimePermissionSupported: Boolean,
    val raOfflineProxyBatteryUnrestricted: Boolean,
    /** slot. is installed and can say whether it is busy. */
    val slotAvailable: Boolean = false,
    val closedLidProtectionSupported: Boolean,
    val closedLidPowerSupported: Boolean,
    val closedLidAdminActive: Boolean,
    val restoreProblem: String?,
    val availableUpdate: UpdateInfo?,
    val cachedHelperUpdate: HelperUpdateInfo?,
    val updateNotificationsAllowed: Boolean,
    val backgroundCleaning: BackgroundCleaning.State? = null,
    val duraSpeed: DuraSpeed.State = DuraSpeed.State.ABSENT,
    val exactAlarmsAllowed: Boolean = true,
    /** Chosen to be closed, then uninstalled: kept in case they come back. */
    val missingAppsToClose: Set<String> = emptySet()
) {
    val radioBackendAvailable: Boolean
        get() = directRadioAvailable || helperInstalled

    private val helperRadioReady: Boolean
        get() = helperInstalled && helperBatteryUnrestricted

    val wifiControlReady: Boolean
        get() = directRadioAvailable ||
            (helperRadioReady && helperWifiControlAccess?.effectivelyAllowed != false)

    val bluetoothControlReady: Boolean
        get() = directRadioAvailable || helperRadioReady

    val availableHelperUpdate: HelperUpdateInfo?
        get() = cachedHelperUpdate.takeUnless { directRadioAvailable }

    companion object {
        /** Performs I/O and binder calls: never call from a Compose frame. */
        fun read(context: Context): HomeEnvironment {
            val directRadio = RadioController.directAvailable()
            val helperInstalled = HelperController.isInstalled(context)
            val helperNeedsChecks = helperInstalled && !directRadio
            val tailscalePackage = TailscaleController.selectedPackage(context)
            val tailscaleInstalled = tailscalePackage != null
            val raInstalled = RaOfflineProxyController.isInstalled(context)
            val raControlPermission =
                raInstalled && RaOfflineProxyController.hasControlPermission(context)

            return HomeEnvironment(
                setupComplete = AppPreferences.isSetupComplete(context),
                directRadioAvailable = directRadio,
                helperInstalled = helperInstalled,
                helperBatteryUnrestricted =
                    if (helperNeedsChecks) {
                        HelperController.isBatteryUnrestricted(context)
                    } else {
                        true
                    },
                helperWifiControlAccess =
                    if (helperNeedsChecks) {
                        HelperController.wifiControlAccess(context)
                    } else {
                        null
                    },
                helperVersion = runCatching {
                    context.packageManager
                        .getPackageInfo(HelperController.PACKAGE, 0)
                        .versionName
                }.getOrNull(),
                syncthingTargets = SyncthingController.installedTargets(context),
                selectedSyncthingTarget = SyncthingController.selectedTarget(context),
                tailscaleInstalled = tailscaleInstalled,
                tailscaleDisplayName =
                    tailscalePackage?.let { TailscaleController.displayName(context, it) },
                tailscaleVersion =
                    tailscalePackage?.let { TailscaleController.versionName(context) },
                raOfflineProxyInstalled = raInstalled,
                raOfflineProxyVersion =
                    if (raInstalled) RaOfflineProxyController.versionName(context) else null,
                raOfflineProxyProviderAvailable =
                    raInstalled && RaOfflineProxyController.providerAvailable(context),
                raOfflineProxyControlPermission = raControlPermission,
                raOfflineProxyRuntimePermissionSupported =
                    raInstalled &&
                        !raControlPermission &&
                        RaOfflineProxyController.canRequestControlPermission(context),
                raOfflineProxyBatteryUnrestricted =
                    raInstalled && RaOfflineProxyController.isBatteryUnrestricted(context),
                slotAvailable = SlotController.available(context),
                closedLidProtectionSupported = LidMonitor.isSupported(),
                closedLidPowerSupported = PmicPowerButtonMonitor.isSupported(),
                closedLidAdminActive = isClosedLidAdminActive(context),
                restoreProblem = SleepCycleStore.restoreProblem(context),
                availableUpdate = UpdateChecker.cachedUpdate(context),
                cachedHelperUpdate = UpdateChecker.cachedHelperUpdate(context),
                updateNotificationsAllowed = UpdateNotifier.notificationsAllowed(context),
                backgroundCleaning = BackgroundCleaning.state(context),
                duraSpeed = DuraSpeed.state(context),
                exactAlarmsAllowed =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        context.getSystemService(AlarmManager::class.java)
                            ?.canScheduleExactAlarms() == true,
                missingAppsToClose =
                    AppPreferences.closeAppsDuringSleep(context).filterTo(mutableSetOf()) {
                        context.packageManager.getLaunchIntentForPackage(it) == null
                    }
            )
        }

        private fun isClosedLidAdminActive(context: Context): Boolean =
            runCatching {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE)
                    as DevicePolicyManager
                dpm.isAdminActive(ClosedLidAdmin.component(context))
            }.getOrDefault(false)
    }
}
