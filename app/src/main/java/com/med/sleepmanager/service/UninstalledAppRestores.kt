package com.med.sleepmanager.service

import android.content.Context
import android.util.Log
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.TailscaleTargetPolicy
import com.med.sleepmanager.integration.TailscaleTransactionToken
import com.med.sleepmanager.integration.connector.RaOfflineProxyConnector
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.connector.TailscaleConnector

/** An app removed during sleep cannot be restored: waiting for it would never end. */
internal object UninstalledAppRestores {
    private class App(
        val connectorId: String,
        val name: (packageName: String) -> String,
        /**
         * The package to restore, from the token saved when the app was
         * stopped. Null when the token cannot be read; the record then stays.
         */
        val packageName: (String?) -> String?
    )

    private val APPS =
        listOf(
            App(SyncthingConnector.id, { "Syncthing" }, SyncthingConnector::restoreTargetPackage),
            // An uninstalled app has no label any more, so the static name is used.
            App(TailscaleConnector.id, TailscaleTargetPolicy::fallbackDisplayName) { token ->
                TailscaleTransactionToken.restoreTarget(token)
                    ?: TailscaleTransactionToken.disconnectTarget(token)
            },
            App(RaOfflineProxyConnector.id, { "RAOfflineProxy" }) { RaOfflineProxyController.PACKAGE }
        )

    fun forget(
        context: Context,
        reason: String,
        isInstalled: (packageName: String) -> Boolean = { installed(context, it) }
    ) {
        APPS.forEach { app ->
            val change =
                SleepCycleStore.connectorChange(context, app.connectorId) ?: return@forEach
            val packageName = app.packageName(change.restoreToken) ?: return@forEach
            if (isInstalled(packageName)) return@forEach

            SleepCycleStore.clearConnectorChange(context, app.connectorId)
            Log.i(TAG, "$packageName is no longer installed; nothing left to restore")
            DiagnosticsStateStore.recordEvent(
                context,
                "$reason → ${app.name(packageName)} is no longer installed"
            )
        }
    }

    private fun installed(context: Context, packageName: String): Boolean =
        runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess

    private const val TAG = "SleepManager"
}
