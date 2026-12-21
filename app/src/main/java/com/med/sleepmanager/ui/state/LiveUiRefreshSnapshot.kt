package com.med.sleepmanager.ui.state

import android.content.Context
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.data.EventHistoryStore
import com.med.sleepmanager.device.RadioController
import com.med.sleepmanager.integration.TailscaleController

/**
 * Immutable results of a single 3-second UI refresh. read() is intentionally
 * executed on a worker thread, never from a Compose frame or the Activity's
 * main-thread Handler.
 *
 * Equality compares the value of each derived UI datum, not just the
 * presence of a poll. A complete environment scan preserves external changes
 * such as a newly installed helper, revoked permission or app update, and the
 * scanned values themselves are handed to Compose (see [HomeEnvironment]).
 */
internal data class LiveUiRefreshSnapshot(
    val environment: HomeEnvironment,
    val dashboard: BatterySleepStore.Dashboard,
    val stats: BatterySleepStore.Stats,
    val events: List<EventHistoryStore.Event>,
    val wifiEnabled: Boolean?,
    val bluetoothEnabled: Boolean?,
    val tailscaleConnected: Boolean?
) {
    val directRadioAvailable: Boolean
        get() = environment.directRadioAvailable

    fun signature(): UiRefreshSignature =
        UiRefreshSignature(environment, dashboard, stats, events)

    companion object {
        fun read(context: Context): LiveUiRefreshSnapshot {
            val environment = HomeEnvironment.read(context)
            val directRadio = environment.directRadioAvailable
            return LiveUiRefreshSnapshot(
                environment = environment,
                dashboard = BatterySleepStore.dashboard(context),
                stats = BatterySleepStore.stats(context),
                events = EventHistoryStore.recent(context),
                wifiEnabled = if (directRadio) RadioController.currentWifiEnabled(context) else null,
                bluetoothEnabled = if (directRadio) RadioController.currentBluetoothEnabled(context) else null,
                tailscaleConnected = if (environment.tailscaleInstalled) {
                    TailscaleController.isConnected(context)
                } else null
            )
        }
    }
}

/** Pure decision model, independently unit-testable without Android. */
internal data class UiRefreshSignature(
    val metadata: Any?,
    val dashboard: Any?,
    val stats: Any?,
    val events: Any?
) {
    fun changesSince(previous: UiRefreshSignature?): UiRefreshChanges =
        UiRefreshChanges(
            metadataChanged = previous == null || previous.metadata != metadata,
            dashboardChanged = previous == null || previous.dashboard != dashboard,
            statsChanged = previous == null || previous.stats != stats,
            eventsChanged = previous == null || previous.events != events
        )
}

internal data class UiRefreshChanges(
    val metadataChanged: Boolean,
    val dashboardChanged: Boolean,
    val statsChanged: Boolean,
    val eventsChanged: Boolean
)
