package com.med.sleepmanager.ui.screens

import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.PendingRestoreState
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.HelperController
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.integration.TailscaleController
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyQueueState
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyStatus
import com.med.sleepmanager.service.SleepManagerService
import com.med.sleepmanager.ui.components.BehaviorCard
import com.med.sleepmanager.ui.components.ClamshellOptionsCard
import com.med.sleepmanager.ui.components.CompactIntegrationRow
import com.med.sleepmanager.ui.components.CompactSupportedAppRow
import com.med.sleepmanager.ui.components.OnboardingCard
import com.med.sleepmanager.ui.components.SectionTitle
import com.med.sleepmanager.ui.components.SettingRow
import com.med.sleepmanager.ui.components.SettingsCard
import com.med.sleepmanager.ui.components.StatusCard
import com.med.sleepmanager.ui.components.UpdateAvailableCard
import com.med.sleepmanager.ui.feedbackClick
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.SleepManagerUiState

/**
 * Home section content. Each card is its own composable with narrow
 * parameters so that a battery tick only recomposes the battery card, and a
 * Syncthing state change only recomposes the integrations card.
 *
 * Nothing here performs I/O: device and package facts come from
 * [HomeEnvironment], which is read on the live-refresh worker.
 */
@Composable
internal fun HomeContent(
    uiState: SleepManagerUiState,
    environment: HomeEnvironment,
    dashboard: BatterySleepStore.Dashboard,
    stats: BatterySleepStore.Stats,
    batterySaverControlSupported: Boolean,
    chargingSeparationSupported: Boolean,
    context: Context,
    onRefreshRequested: () -> Unit,
    onServiceRefreshRequested: () -> Unit,
    onManagerEnabledChange: (Boolean) -> Unit,
    onManageWifiChange: (Boolean) -> Unit,
    onManageBluetoothChange: (Boolean) -> Unit,
    onManageBatterySaverChange: (Boolean) -> Unit,
    onBatterySaverModeChange: (String) -> Unit,
    onChargingSeparationWithLidChange: (Boolean) -> Unit,
    onManageSyncthingChange: (Boolean) -> Unit,
    onManageTailscaleChange: (Boolean) -> Unit,
    onManageRaOfflineProxyChange: (Boolean) -> Unit,
    onSleepGraceChange: (Long) -> Unit,
    onCustomDelayEnabledChange: (Boolean) -> Unit,
    onCustomDelayChange: (Long) -> Unit,
    onCanScheduleExactAlarmsRequested: () -> Boolean,
    onRequestExactAlarmAccessRequested: () -> Unit,
    onClosedLidProtectionChangeRequested: (Boolean) -> Unit,
    onDockDisconnectSleepsChange: (Boolean) -> Unit,
    onClosedLidPowerSleepsChange: (Boolean) -> Unit,
    onOpenExternalUrlRequested: (String) -> Unit,
    onOpenHelperBatteryOptimizationRequested: () -> Unit,
    onOpenHelperWifiControlSettingsRequested: () -> Unit,
    onOpenRaOfflineProxySettingsRequested: () -> Unit,
    onRequestRaOfflineProxyControlPermissionRequested: () -> Unit,
    onRestoreSyncthingRequested: () -> Unit,
    onShowSyncthingTargetDialog: () -> Unit,
    onNavigateToAbout: (AboutScrollTarget) -> Unit,
    onFinishSetupRequested: () -> Unit,
    onFinishAppRequested: () -> Unit
) {
    val managerEnabled = uiState.managerEnabled
    val setupComplete = environment.setupComplete
    val directRadio = environment.directRadioAvailable
    val helperInstalled = environment.helperInstalled
    val closedLidAdminActive = environment.closedLidAdminActive
    val availableUpdate = environment.availableUpdate
    val availableHelperUpdate = environment.availableHelperUpdate

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StatusCard(
            enabled = managerEnabled,
            running = SleepManagerService.running,
            onToggle = {
                onManagerEnabledChange(!managerEnabled)
                onRefreshRequested()
            }
        )

        if (availableUpdate != null || availableHelperUpdate != null) {
            UpdateAvailableCard(
                update = availableUpdate,
                helperUpdate = availableHelperUpdate,
                onUpdate = { onNavigateToAbout(AboutScrollTarget.UPDATES) },
                onReleaseNotes =
                    (availableUpdate?.releaseUrl ?: availableHelperUpdate?.releaseUrl)
                        ?.let { url -> { onOpenExternalUrlRequested(url) } }
            )
        }

        if (!setupComplete) {
            OnboardingCard(
                syncthingTarget = environment.selectedSyncthingTarget,
                tailscaleInstalled = environment.tailscaleInstalled,
                raOfflineProxyInstalled = environment.raOfflineProxyInstalled
            )
        }

        SectionTitle(
            title = stringResource(R.string.stats_battery),
            subtitle = stringResource(R.string.home_battery_description)
        )

        BatteryDashboardCard(dashboard = dashboard, stats = stats)

        environment.restoreProblem?.let { problem ->
            PendingRestoreCard(
                problem = problem,
                onForget = {
                    PendingRestoreState.forgetSleepCycle(context)
                    DiagnosticsStateStore.recordEvent(
                        context,
                        "Recovery → pending restore forgotten"
                    )
                    onRefreshRequested()
                }
            )
        }

        SectionTitle(
            title = stringResource(R.string.home_system_controls),
            subtitle = stringResource(R.string.home_system_controls_description)
        )

        HomeSystemControlsCard(
            wifiControlReady = environment.wifiControlReady,
            bluetoothControlReady = environment.bluetoothControlReady,
            radioBackendAvailable = environment.radioBackendAvailable,
            currentWifiState = uiState.currentWifiState,
            currentBluetoothState = uiState.currentBluetoothState,
            manageWifi = uiState.manageWifiEnabled,
            manageBluetooth = uiState.manageBluetoothEnabled,
            batterySaverControlSupported = batterySaverControlSupported,
            currentBatterySaverState = uiState.currentBatterySaverState,
            manageBatterySaver = uiState.manageBatterySaverEnabled,
            onManageWifiChange = onManageWifiChange,
            onManageBluetoothChange = onManageBluetoothChange,
            onManageBatterySaverChange = { enabled ->
                onManageBatterySaverChange(enabled)
                if (enabled) {
                    onBatterySaverModeChange(AppPreferences.BATTERY_SAVER_IGNORE)
                }
                onServiceRefreshRequested()
            }
        )

        // Render only the warning that exists.
        if (!directRadio && !helperInstalled) {
            InfoCard(
                title = stringResource(R.string.home_helper_not_installed_title),
                text = stringResource(R.string.home_helper_not_installed_description),
                actionLabel = stringResource(R.string.install_helper),
                onAction = { onNavigateToAbout(AboutScrollTarget.HELPER) }
            )
        }

        if (!directRadio && helperInstalled && !environment.helperBatteryUnrestricted) {
            InfoCard(
                title = stringResource(R.string.home_helper_background_title),
                text = stringResource(R.string.home_helper_background_description),
                actionLabel = stringResource(R.string.home_helper_background_action),
                onAction = onOpenHelperBatteryOptimizationRequested
            )
        }

        if (!directRadio &&
            helperInstalled &&
            environment.helperBatteryUnrestricted &&
            environment.helperWifiControlAccess?.effectivelyAllowed == false
        ) {
            InfoCard(
                title = stringResource(R.string.home_helper_wifi_control_title),
                text = stringResource(R.string.home_helper_wifi_control_description),
                actionLabel = stringResource(R.string.home_helper_wifi_control_action),
                onAction = onOpenHelperWifiControlSettingsRequested
            )
        }

        SectionTitle(
            title = stringResource(R.string.home_sleep_behavior),
            subtitle = stringResource(R.string.home_sleep_behavior_description)
        )

        val customDelayEnabled = uiState.customDelayEnabled
        SettingsCard {
            SleepGraceSelector(
                valueMs = uiState.sleepGraceMs,
                customDelayEnabled = customDelayEnabled,
                customDelayMs = uiState.customDelayMs,
                onChange = { value ->
                    if (customDelayEnabled) onCustomDelayEnabledChange(false)
                    onSleepGraceChange(value)
                },
                onCustomDelaySelected = { duration ->
                    onCustomDelayChange(duration)
                    if (!onCanScheduleExactAlarmsRequested()) {
                        onRequestExactAlarmAccessRequested()
                    } else {
                        onCustomDelayEnabledChange(true)
                        onSleepGraceChange(0L)
                    }
                }
            )
        }

        if (environment.closedLidProtectionSupported) {
            SectionTitle(
                title = stringResource(R.string.home_clamshell_options),
                subtitle = stringResource(R.string.home_clamshell_options_description)
            )

            ClamshellOptionsCard(
                closedLidProtectionEnabled =
                    uiState.closedLidProtectionEnabled && closedLidAdminActive,
                chargingSeparationSupported = chargingSeparationSupported,
                chargingSeparationEnabled = uiState.chargingSeparationWithLidEnabled,
                sleepOnExternalDisplayDisconnect = uiState.dockDisconnectSleeps,
                powerButtonSleepSupported = environment.closedLidPowerSupported,
                powerButtonSleepsWithLidClosed = uiState.closedLidPowerSleeps,
                onClosedLidProtectionChange = { enabled ->
                    onClosedLidProtectionChangeRequested(enabled)
                    onRefreshRequested()
                },
                onChargingSeparationChange = {
                    onChargingSeparationWithLidChange(it)
                    onServiceRefreshRequested()
                },
                onSleepOnExternalDisplayDisconnectChange = onDockDisconnectSleepsChange,
                onPowerButtonSleepsWithLidClosedChange = onClosedLidPowerSleepsChange
            )
        } else if (isExpectedThorClamshell) {
            SectionTitle(
                title = stringResource(R.string.home_clamshell_options),
                subtitle = stringResource(R.string.home_clamshell_options_description)
            )
            LidSensorUnavailableCard()
        }

        SectionTitle(
            title = stringResource(R.string.home_app_integrations),
            subtitle = stringResource(R.string.home_app_integrations_description)
        )

        HomeIntegrationsCard(
            environment = environment,
            managerEnabled = managerEnabled,
            manageSyncthing = uiState.manageSyncthingEnabled,
            manageTailscale = uiState.manageTailscaleEnabled,
            manageRaOfflineProxy = uiState.manageRaOfflineProxyEnabled,
            syncthingState = uiState.currentSyncthingState,
            tailscaleConnected = uiState.currentTailscaleConnected,
            raOfflineProxyStatus = uiState.currentRaOfflineProxyStatus,
            raOfflineProxyStatusProbeComplete = uiState.raOfflineProxyStatusProbeComplete,
            context = context,
            onServiceRefreshRequested = onServiceRefreshRequested,
            onManageSyncthingChange = onManageSyncthingChange,
            onManageTailscaleChange = onManageTailscaleChange,
            onManageRaOfflineProxyChange = onManageRaOfflineProxyChange,
            onOpenRaOfflineProxySettingsRequested = onOpenRaOfflineProxySettingsRequested,
            onRequestRaOfflineProxyControlPermissionRequested =
                onRequestRaOfflineProxyControlPermissionRequested,
            onRestoreSyncthingRequested = onRestoreSyncthingRequested,
            onShowSyncthingTargetDialog = onShowSyncthingTargetDialog
        )

        HomeBehaviorSummary(
            uiState = uiState,
            environment = environment,
            batterySaverControlSupported = batterySaverControlSupported,
            chargingSeparationSupported = chargingSeparationSupported
        )

        if (managerEnabled && !setupComplete) {
            Button(
                onClick = feedbackClick { onFinishSetupRequested() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.finish_setup))
            }
        } else if (setupComplete) {
            Button(
                onClick = feedbackClick { onFinishAppRequested() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.done))
            }
        }
    }
}

private val isExpectedThorClamshell: Boolean by lazy {
    Build.MODEL.contains("thor", ignoreCase = true) ||
        (
            Build.MANUFACTURER.contains("ayn", ignoreCase = true) &&
                Build.DEVICE.contains("thor", ignoreCase = true)
            )
}

@Composable
private fun LidSensorUnavailableCard() {
    SettingsCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.clamshell_lid_sensor_unavailable),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.clamshell_lid_sensor_unavailable_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun onOffStatus(state: Boolean?): String =
    when (state) {
        true -> stringResource(R.string.home_current_state_on)
        false -> stringResource(R.string.home_current_state_off)
        null -> stringResource(R.string.home_current_state_checking)
    }

@Composable
private fun HomeSystemControlsCard(
    wifiControlReady: Boolean,
    bluetoothControlReady: Boolean,
    radioBackendAvailable: Boolean,
    currentWifiState: Boolean?,
    currentBluetoothState: Boolean?,
    manageWifi: Boolean,
    manageBluetooth: Boolean,
    batterySaverControlSupported: Boolean,
    currentBatterySaverState: Boolean,
    manageBatterySaver: Boolean,
    onManageWifiChange: (Boolean) -> Unit,
    onManageBluetoothChange: (Boolean) -> Unit,
    onManageBatterySaverChange: (Boolean) -> Unit
) {
    fun radioSubtitle(ready: Boolean): Int =
        when {
            ready -> R.string.home_radio_sleep_description
            !radioBackendAvailable -> R.string.home_helper_required
            else -> R.string.home_helper_setup_required
        }

    SettingsCard(modifier = Modifier.testTag("system_controls_card")) {
        SettingRow(
            icon = R.drawable.ic_wifi,
            title = stringResource(R.string.wifi),
            subtitle = stringResource(radioSubtitle(wifiControlReady)),
            status = if (wifiControlReady) onOffStatus(currentWifiState) else null,
            checked = manageWifi,
            enabled = wifiControlReady,
            onCheckedChange = onManageWifiChange
        )

        HorizontalDivider(
            modifier = Modifier.padding(start = 56.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        SettingRow(
            icon = R.drawable.ic_bluetooth,
            title = stringResource(R.string.bluetooth),
            subtitle = stringResource(radioSubtitle(bluetoothControlReady)),
            status = if (bluetoothControlReady) onOffStatus(currentBluetoothState) else null,
            checked = manageBluetooth,
            enabled = bluetoothControlReady,
            onCheckedChange = onManageBluetoothChange
        )

        if (batterySaverControlSupported) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 56.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            SettingRow(
                icon = R.drawable.ic_battery,
                title = stringResource(R.string.battery_saver),
                subtitle = stringResource(R.string.home_battery_saver_description),
                status = onOffStatus(currentBatterySaverState),
                checked = manageBatterySaver,
                enabled = true,
                onCheckedChange = onManageBatterySaverChange
            )
        }
    }
}

private class IntegrationUiRow(
    val installed: Boolean,
    val icon: Int,
    val title: String,
    val preserveIconColors: Boolean = false,
    val content: @Composable () -> Unit
)

@Composable
private fun HomeIntegrationsCard(
    environment: HomeEnvironment,
    managerEnabled: Boolean,
    manageSyncthing: Boolean,
    manageTailscale: Boolean,
    manageRaOfflineProxy: Boolean,
    syncthingState: SyncthingController.RuntimeState?,
    tailscaleConnected: Boolean?,
    raOfflineProxyStatus: RaOfflineProxyStatus?,
    raOfflineProxyStatusProbeComplete: Boolean,
    context: Context,
    onServiceRefreshRequested: () -> Unit,
    onManageSyncthingChange: (Boolean) -> Unit,
    onManageTailscaleChange: (Boolean) -> Unit,
    onManageRaOfflineProxyChange: (Boolean) -> Unit,
    onOpenRaOfflineProxySettingsRequested: () -> Unit,
    onRequestRaOfflineProxyControlPermissionRequested: () -> Unit,
    onRestoreSyncthingRequested: () -> Unit,
    onShowSyncthingTargetDialog: () -> Unit
) {
    val env = environment
    val selectedTarget = env.selectedSyncthingTarget
    val targets = env.syncthingTargets
    val raReady = env.raOfflineProxyReady(raOfflineProxyStatus)
    val raApiCompatible =
        RaOfflineProxyController.isSupportedApiVersion(raOfflineProxyStatus?.version)

    SettingsCard(modifier = Modifier.testTag("app_integrations_card")) {
        val syncthingBroadcastReminder =
            stringResource(R.string.home_syncthing_broadcast_reminder)
        val raOfflineProxyStatusText =
            when {
                !env.raOfflineProxyInstalled -> null
                !env.raOfflineProxyProviderAvailable ->
                    stringResource(R.string.raofflineproxy_api_unavailable)
                !env.raOfflineProxyControlPermission ->
                    stringResource(
                        if (env.raOfflineProxyRuntimePermissionSupported) {
                            R.string.raofflineproxy_permission_grant_needed
                        } else {
                            R.string.raofflineproxy_permission_missing
                        }
                    )
                !env.raOfflineProxyBatteryUnrestricted ->
                    stringResource(R.string.raofflineproxy_needs_unrestricted)
                raOfflineProxyStatus == null ->
                    stringResource(
                        if (raOfflineProxyStatusProbeComplete) {
                            R.string.raofflineproxy_api_unavailable
                        } else {
                            R.string.checking
                        }
                    )
                !raApiCompatible ->
                    stringResource(
                        R.string.raofflineproxy_api_unsupported,
                        raOfflineProxyStatus.version
                    )
                else -> {
                    val runtime = stringResource(
                        if (raOfflineProxyStatus.running || raOfflineProxyStatus.shouldBeRunning) {
                            R.string.running
                        } else {
                            R.string.stopped
                        }
                    )
                    when (raOfflineProxyStatus.queue.state) {
                        RaOfflineProxyQueueState.CACHING ->
                            runtime + " · " + stringResource(
                                R.string.raofflineproxy_queue_caching,
                                raOfflineProxyStatus.queue.count
                            )
                        RaOfflineProxyQueueState.WAITING ->
                            runtime + " · " + stringResource(
                                R.string.raofflineproxy_queue_waiting,
                                raOfflineProxyStatus.queue.count
                            )
                        RaOfflineProxyQueueState.BLOCKED ->
                            runtime + " · " +
                                stringResource(R.string.raofflineproxy_queue_blocked)
                        RaOfflineProxyQueueState.IDLE -> runtime
                        RaOfflineProxyQueueState.UNKNOWN ->
                            runtime + " · " + stringResource(R.string.unknown)
                    }
                }
            }

        val integrationRows = listOf(
            IntegrationUiRow(
                installed = selectedTarget != null,
                icon = R.drawable.ic_syncthing,
                title = stringResource(R.string.home_syncthing_fork)
            ) {
                CompactIntegrationRow(
                    icon = R.drawable.ic_syncthing,
                    title = stringResource(R.string.home_syncthing_fork),
                    version = selectedTarget?.displayName
                        ?.substringAfter("•")
                        ?.trim()
                        ?: stringResource(R.string.installed),
                    status = stringResource(
                        when (syncthingState) {
                            SyncthingController.RuntimeState.RUNNING -> R.string.running
                            SyncthingController.RuntimeState.STOPPED -> R.string.stopped
                            SyncthingController.RuntimeState.UNKNOWN -> R.string.unknown
                            null -> R.string.checking
                        }
                    ),
                    checked = manageSyncthing,
                    enabled = true,
                    onCheckedChange = {
                        onManageSyncthingChange(it)
                        if (it) {
                            Toast.makeText(
                                context,
                                syncthingBroadcastReminder,
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (managerEnabled) {
                            onRestoreSyncthingRequested()
                            SleepCycleStore.completeIfRestored(context)
                        }
                    },
                    onOpen = { SyncthingController.open(context) },
                    secondaryActionLabel =
                        if (targets.size > 1) stringResource(R.string.change_target) else null,
                    onSecondaryAction =
                        if (targets.size > 1) onShowSyncthingTargetDialog else null
                )
            },
            IntegrationUiRow(
                installed = env.tailscaleInstalled,
                icon = R.drawable.ic_tailscale,
                title = stringResource(R.string.integration_tailscale)
            ) {
                CompactIntegrationRow(
                    icon = R.drawable.ic_tailscale,
                    title = stringResource(R.string.integration_tailscale),
                    version = env.tailscaleVersion?.substringBefore("-")
                        ?: stringResource(R.string.installed),
                    status = tailscaleConnected?.let {
                        stringResource(if (it) R.string.connected else R.string.disconnected)
                    } ?: stringResource(R.string.checking),
                    checked = manageTailscale,
                    enabled = true,
                    onCheckedChange = onManageTailscaleChange,
                    onOpen = { TailscaleController.open(context) }
                )
            },
            IntegrationUiRow(
                installed = env.raOfflineProxyInstalled,
                icon = R.drawable.ic_raofflineproxy_mono,
                title = stringResource(R.string.integration_raofflineproxy)
            ) {
                val openBatteryUsageSettings: () -> Unit = {
                    Toast.makeText(
                        context,
                        context.getString(R.string.raofflineproxy_unrestricted_hint),
                        Toast.LENGTH_LONG
                    ).show()
                    onOpenRaOfflineProxySettingsRequested()
                }
                val secondaryAction: (() -> Unit)? =
                    when {
                        env.raOfflineProxyRuntimePermissionSupported ->
                            onRequestRaOfflineProxyControlPermissionRequested
                        !env.raOfflineProxyBatteryUnrestricted -> openBatteryUsageSettings
                        else -> null
                    }
                CompactIntegrationRow(
                    icon = R.drawable.ic_raofflineproxy_mono,
                    title = stringResource(R.string.integration_raofflineproxy),
                    version = env.raOfflineProxyVersion ?: stringResource(R.string.installed),
                    status = raOfflineProxyStatusText,
                    checked = manageRaOfflineProxy && raReady,
                    enabled = raReady,
                    onCheckedChange = {
                        onManageRaOfflineProxyChange(it)
                        if (it && managerEnabled) {
                            onServiceRefreshRequested()
                        }
                    },
                    onOpen = { RaOfflineProxyController.open(context) },
                    secondaryActionLabel =
                        if (secondaryAction != null) {
                            stringResource(R.string.raofflineproxy_app_settings)
                        } else {
                            null
                        },
                    onSecondaryAction = secondaryAction
                )
            }
        )

        val installedRows = integrationRows.filter { it.installed }
        val supportedRows = integrationRows.filterNot { it.installed }

        installedRows.forEachIndexed { index, row ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 64.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
            row.content()
        }

        if (supportedRows.isNotEmpty()) {
            if (installedRows.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            Text(
                text = stringResource(
                    if (installedRows.isEmpty()) {
                        R.string.home_supported_apps
                    } else {
                        R.string.home_also_supported
                    }
                ),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            supportedRows.forEachIndexed { index, row ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 64.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                CompactSupportedAppRow(
                    icon = row.icon,
                    title = row.title,
                    version = stringResource(R.string.not_installed),
                    preserveIconColors = row.preserveIconColors
                )
            }
        }
    }
}

@Composable
private fun HomeBehaviorSummary(
    uiState: SleepManagerUiState,
    environment: HomeEnvironment,
    batterySaverControlSupported: Boolean,
    chargingSeparationSupported: Boolean
) {
    val batteryBelowCondition =
        stringResource(R.string.home_condition_battery_below, uiState.batteryBelowPercent)
    val notChargingCondition = stringResource(R.string.home_condition_not_charging)
    val batterySaverOnCondition = stringResource(R.string.home_condition_battery_saver_on)
    val batterySaverOffCondition = stringResource(R.string.home_condition_battery_saver_off)
    val scheduleCondition =
        stringResource(
            R.string.home_condition_schedule,
            formatTime(uiState.scheduleStartMinutes),
            formatTime(uiState.scheduleEndMinutes)
        )
    val env = environment

    BehaviorCard(
        wifi = uiState.manageWifiEnabled && env.wifiControlReady,
        bluetooth = uiState.manageBluetoothEnabled && env.bluetoothControlReady,
        batterySaver = uiState.manageBatterySaverEnabled && batterySaverControlSupported,
        syncthing = uiState.manageSyncthingEnabled && env.selectedSyncthingTarget != null,
        tailscale = uiState.manageTailscaleEnabled && env.tailscaleInstalled,
        raOfflineProxy =
            uiState.manageRaOfflineProxyEnabled &&
                env.raOfflineProxyReady(uiState.currentRaOfflineProxyStatus),
        closedLidProtection =
            uiState.closedLidProtectionEnabled && env.closedLidAdminActive,
        chargingSeparationWithLid =
            uiState.chargingSeparationWithLidEnabled && chargingSeparationSupported,
        sleepOnExternalDisplayDisconnect =
            env.closedLidProtectionSupported && uiState.dockDisconnectSleeps,
        powerButtonSleepsWithLidClosed =
            env.closedLidPowerSupported && uiState.closedLidPowerSleeps,
        sleepGraceMs =
            if (uiState.customDelayEnabled) uiState.customDelayMs else uiState.sleepGraceMs,
        advancedConditions = buildList {
            if (uiState.batteryConditionEnabled) add(batteryBelowCondition)
            if (uiState.notChargingOnly) add(notChargingCondition)
            when (uiState.batterySaverMode) {
                AppPreferences.BATTERY_SAVER_ON -> add(batterySaverOnCondition)
                AppPreferences.BATTERY_SAVER_OFF -> add(batterySaverOffCondition)
            }
            if (uiState.scheduleEnabled) add(scheduleCondition)
        }
    )
}

/** Same readiness rule the Home row and the behavior summary always shared. */
internal fun HomeEnvironment.raOfflineProxyReady(status: RaOfflineProxyStatus?): Boolean =
    raOfflineProxyInstalled &&
        raOfflineProxyProviderAvailable &&
        raOfflineProxyControlPermission &&
        raOfflineProxyBatteryUnrestricted &&
        RaOfflineProxyController.isSupportedApiVersion(status?.version)
