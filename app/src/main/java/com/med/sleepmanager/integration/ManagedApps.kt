package com.med.sleepmanager.integration

import android.content.Context

/** SleepManager itself and the apps it already controls in its own way. */
object ManagedApps {
    /** SleepManager waits for slot. and must never close it. */
    internal fun closable(chosen: Set<String>, managed: Set<String>): Set<String> =
        chosen - managed - SlotController.ALL_PACKAGES

    fun packages(context: Context): Set<String> =
        setOf(
            context.packageName,
            HelperController.PACKAGE,
            RaOfflineProxyController.PACKAGE
        ) + TailscaleTargetPolicy.supportedPackages + SyncthingController.installedTargets(context).map { it.packageName }
}
