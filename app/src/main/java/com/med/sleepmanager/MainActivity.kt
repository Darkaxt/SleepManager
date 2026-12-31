package com.med.sleepmanager

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.device.BackgroundReliability
import com.med.sleepmanager.device.BatterySaverSetup
import com.med.sleepmanager.device.DeviceControlController
import com.med.sleepmanager.device.RadioController
import com.med.sleepmanager.device.SysfsAccessCache
import com.med.sleepmanager.diagnostics.DiagnosticsBuilder
import com.med.sleepmanager.integration.HelperController
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.raofflineproxy.RaOfflineProxyStatus
import com.med.sleepmanager.protection.ClosedLidAdmin
import com.med.sleepmanager.protection.LidMonitor
import com.med.sleepmanager.qs.SleepManagerTileService
import com.med.sleepmanager.rules.NotificationAnswer
import com.med.sleepmanager.rules.NotificationRequestRules
import com.med.sleepmanager.rules.UpdateFlowRules
import com.med.sleepmanager.service.SleepManagerService
import com.med.sleepmanager.ui.components.AppMessages
import com.med.sleepmanager.ui.components.LocalAppMessages
import com.med.sleepmanager.ui.components.rememberClearOfEdges
import com.med.sleepmanager.ui.controller.ControllerState
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.screens.SleepManagerScreen
import com.med.sleepmanager.ui.state.LiveUiRefreshSnapshot
import com.med.sleepmanager.ui.state.SleepManagerUiState
import com.med.sleepmanager.ui.state.SleepManagerViewModel
import com.med.sleepmanager.ui.theme.SleepManagerTheme
import com.med.sleepmanager.update.UpdateCheckScheduler
import com.med.sleepmanager.update.UpdateInstaller
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val uiViewModel: SleepManagerViewModel by viewModels()

    internal val uiState: SleepManagerUiState
        get() = uiViewModel.uiState

    // Compatibility delegates keep the current Activity/screen call sites
    // unchanged while Step 6 moves ownership behind an explicit UiState.
    internal var activityRefreshToken: Int
        get() = uiState.activityRefreshToken
        set(value) {
            uiViewModel.update { it.copy(activityRefreshToken = value) }
            // Compose no longer re-reads PackageManager/sysfs when this token
            // changes; an explicit refresh request now rescans on the worker.
            requestLiveUiRefresh()
        }

    internal var managerEnabledState: Boolean
        get() = uiState.managerEnabled
        set(value) {
            uiViewModel.update { it.copy(managerEnabled = value) }
        }

    internal var manageWifiEnabledState: Boolean
        get() = uiState.manageWifiEnabled
        set(value) {
            uiViewModel.update { it.copy(manageWifiEnabled = value) }
        }

    internal var manageBluetoothEnabledState: Boolean
        get() = uiState.manageBluetoothEnabled
        set(value) {
            uiViewModel.update { it.copy(manageBluetoothEnabled = value) }
        }

    internal var manageBatterySaverEnabledState: Boolean
        get() = uiState.manageBatterySaverEnabled
        set(value) {
            uiViewModel.update { it.copy(manageBatterySaverEnabled = value) }
        }

    internal var pauseGameEnabledState: Boolean
        get() = uiState.pauseGameEnabled
        set(value) {
            uiViewModel.update { it.copy(pauseGameEnabled = value) }
        }

    internal var restoreFullScreenEnabledState: Boolean
        get() = uiState.restoreFullScreenEnabled
        set(value) {
            uiViewModel.update { it.copy(restoreFullScreenEnabled = value) }
        }

    internal var chargingSeparationWithLidEnabledState: Boolean
        get() = uiState.chargingSeparationWithLidEnabled
        set(value) {
            uiViewModel.update { it.copy(chargingSeparationWithLidEnabled = value) }
        }

    internal var manageSyncthingEnabledState: Boolean
        get() = uiState.manageSyncthingEnabled
        set(value) {
            uiViewModel.update { it.copy(manageSyncthingEnabled = value) }
        }

    internal var manageTailscaleEnabledState: Boolean
        get() = uiState.manageTailscaleEnabled
        set(value) {
            uiViewModel.update { it.copy(manageTailscaleEnabled = value) }
        }

    internal var manageRaOfflineProxyEnabledState: Boolean
        get() = uiState.manageRaOfflineProxyEnabled
        set(value) {
            uiViewModel.update {
                it.copy(manageRaOfflineProxyEnabled = value)
            }
        }

    internal var waitForSlotEnabledState: Boolean
        get() = uiState.waitForSlotEnabled
        set(value) {
            uiViewModel.update { it.copy(waitForSlotEnabled = value) }
        }

    internal var closedLidProtectionEnabledState: Boolean
        get() = uiState.closedLidProtectionEnabled
        set(value) {
            uiViewModel.update { it.copy(closedLidProtectionEnabled = value) }
        }

    internal var dockDisconnectSleepsState: Boolean
        get() = uiState.dockDisconnectSleeps
        set(value) {
            uiViewModel.update { it.copy(dockDisconnectSleeps = value) }
        }

    internal var closedLidPowerSleepsState: Boolean
        get() = uiState.closedLidPowerSleeps
        set(value) {
            uiViewModel.update { it.copy(closedLidPowerSleeps = value) }
        }

    internal var sleepGraceMsState: Long
        get() = uiState.sleepGraceMs
        set(value) {
            uiViewModel.update { it.copy(sleepGraceMs = value) }
        }

    internal var customDelayEnabledState: Boolean
        get() = uiState.customDelayEnabled
        set(value) {
            uiViewModel.update { it.copy(customDelayEnabled = value) }
        }

    internal var customDelayMsState: Long
        get() = uiState.customDelayMs
        set(value) {
            uiViewModel.update { it.copy(customDelayMs = value) }
        }

    internal var batteryConditionEnabledState: Boolean
        get() = uiState.batteryConditionEnabled
        set(value) {
            uiViewModel.update { it.copy(batteryConditionEnabled = value) }
        }

    internal var batteryBelowPercentState: Int
        get() = uiState.batteryBelowPercent
        set(value) {
            uiViewModel.update { it.copy(batteryBelowPercent = value) }
        }

    internal var notChargingOnlyState: Boolean
        get() = uiState.notChargingOnly
        set(value) {
            uiViewModel.update { it.copy(notChargingOnly = value) }
        }

    internal var batterySaverModeState: String
        get() = uiState.batterySaverMode
        set(value) {
            uiViewModel.update { it.copy(batterySaverMode = value) }
        }

    internal var scheduleEnabledState: Boolean
        get() = uiState.scheduleEnabled
        set(value) {
            uiViewModel.update { it.copy(scheduleEnabled = value) }
        }

    internal var scheduleStartMinutesState: Int
        get() = uiState.scheduleStartMinutes
        set(value) {
            uiViewModel.update { it.copy(scheduleStartMinutes = value) }
        }

    internal var scheduleEndMinutesState: Int
        get() = uiState.scheduleEndMinutes
        set(value) {
            uiViewModel.update { it.copy(scheduleEndMinutes = value) }
        }

    internal var automaticUpdateChecksState: Boolean
        get() = uiState.automaticUpdateChecks
        set(value) {
            uiViewModel.update { it.copy(automaticUpdateChecks = value) }
        }

    internal var currentWifiState: Boolean?
        get() = uiState.currentWifiState
        set(value) {
            uiViewModel.update { it.copy(currentWifiState = value) }
        }

    internal var currentBluetoothState: Boolean?
        get() = uiState.currentBluetoothState
        set(value) {
            uiViewModel.update { it.copy(currentBluetoothState = value) }
        }

    internal var currentSyncthingState: SyncthingController.RuntimeState?
        get() = uiState.currentSyncthingState
        set(value) {
            uiViewModel.update { it.copy(currentSyncthingState = value) }
        }

    internal var currentTailscaleConnected: Boolean?
        get() = uiState.currentTailscaleConnected
        set(value) {
            uiViewModel.update { it.copy(currentTailscaleConnected = value) }
        }

    internal var currentRaOfflineProxyStatus: RaOfflineProxyStatus?
        get() = uiState.currentRaOfflineProxyStatus
        set(value) {
            uiViewModel.update {
                it.copy(currentRaOfflineProxyStatus = value)
            }
        }

    internal var raOfflineProxyStatusProbeComplete: Boolean
        get() = uiState.raOfflineProxyStatusProbeComplete
        set(value) {
            uiViewModel.update {
                it.copy(raOfflineProxyStatusProbeComplete = value)
            }
        }

    internal var currentBackgroundReliability: BackgroundReliability.Snapshot?
        get() = uiState.currentBackgroundReliability
        set(value) {
            uiViewModel.update { it.copy(currentBackgroundReliability = value) }
        }

    internal var currentDeviceControlCapabilities: DeviceControlController.ControlCapabilities?
        get() = uiState.currentDeviceControlCapabilities
        set(value) {
            uiViewModel.update { it.copy(currentDeviceControlCapabilities = value) }
        }

    internal var currentBatterySaverState: Boolean
        get() = uiState.currentBatterySaverState
        set(value) {
            uiViewModel.update { it.copy(currentBatterySaverState = value) }
        }

    @Volatile
    private var syncthingStateProbeRunning = false
    @Volatile
    private var raOfflineProxyStateProbeRunning = false
    @Volatile
    private var backgroundReliabilityProbeRunning = false
    @Volatile
    private var deviceCapabilitiesProbeRunning = false
    private var helperStateReceiverRegistered = false
    private var batterySaverStateReceiverRegistered = false
    private var pendingClosedLidAdminEnable = false
    private var pendingExactAlarmEnable = false
    private var pendingExternalNavigation = false
    private var pendingUpdateInstallPath: String? = null
    private var pendingPackageInstallerReturn = false
    internal var installerReturnToken: Int
        get() = uiState.installerReturnToken
        set(value) {
            uiViewModel.update { it.copy(installerReturnToken = value) }
        }
    /** Goes up each time an update notification asks to see the updates. */
    internal var openUpdatesRequest by mutableIntStateOf(0)
    private val controller = ControllerState()
    private val messages = AppMessages()

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { allowed ->
            pendingExternalNavigation = false
            activityRefreshToken++
            val answer =
                NotificationAnswer(
                    allowed = allowed,
                    refusedOnceBefore = notificationsRefusedOnce,
                    refusedOnceAfter = notificationsRefusedOnce(),
                    answeredInMs = SystemClock.elapsedRealtime() - notificationsAskedAt
                )
            if (NotificationRequestRules.needsSettings(answer)) {
                // Once resumed, or leaving would look like the Home button.
                window.decorView.post { openNotificationSettings() }
            }
        }
    private var notificationsRefusedOnce = false
    private var notificationsAskedAt = 0L

    private val raOfflineProxyControlPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) {
            pendingExternalNavigation = false
            activityRefreshToken++
        }

    private val unusedAppRestrictionsLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            pendingExternalNavigation = false
            refreshBackgroundReliabilityAsync()
        }

    private val statusRefreshHandler = Handler(Looper.getMainLooper())
    private val uiRefreshExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "SleepManagerLiveUiRefresh").apply { isDaemon = true }
    }
    // All flags below are only accessed by the main thread. A single worker
    // skips overlapping polls when an app/provider responds slowly.
    private var uiRefreshInFlight = false
    private var uiRefreshQueued = false
    private var uiRefreshActive = false
    private var uiRefreshGeneration = 0L
    private var previousUiSnapshot: LiveUiRefreshSnapshot? = null

    private fun requestLiveUiRefresh() {
        if (!uiRefreshActive || isFinishing || isDestroyed) return
        if (uiRefreshInFlight) {
            // Coalesce: one more scan runs as soon as the current one lands,
            // so an action taken mid-poll is never reflected 3 s late.
            uiRefreshQueued = true
            return
        }
        uiRefreshQueued = false
        uiRefreshInFlight = true
        val generation = uiRefreshGeneration
        val appContext = applicationContext

        uiRefreshExecutor.execute {
            val result = runCatching { LiveUiRefreshSnapshot.read(appContext) }
            statusRefreshHandler.post {
                uiRefreshInFlight = false
                if (uiRefreshQueued) {
                    // Publish this result, then rescan once for the request
                    // that arrived while the worker was busy.
                    statusRefreshHandler.post { requestLiveUiRefresh() }
                }
                if (!uiRefreshActive || uiRefreshGeneration != generation ||
                    isFinishing || isDestroyed
                ) return@post

                result.onSuccess { snapshot ->
                    val changes = snapshot.signature()
                        .changesSince(previousUiSnapshot?.signature())
                    previousUiSnapshot = snapshot

                    uiViewModel.update { state ->
                        state.copy(
                            homeEnvironment =
                                if (changes.metadataChanged || state.homeEnvironment == null) {
                                    snapshot.environment
                                } else {
                                    state.homeEnvironment
                                },
                            activityLogRefreshToken = state.activityLogRefreshToken +
                                if (changes.eventsChanged) 1 else 0,
                            liveBatteryDashboard = if (changes.dashboardChanged) {
                                snapshot.dashboard
                            } else {
                                state.liveBatteryDashboard
                            },
                            liveBatteryStats = if (changes.statsChanged) {
                                snapshot.stats
                            } else {
                                state.liveBatteryStats
                            },
                            currentWifiState = if (snapshot.directRadioAvailable) {
                                snapshot.wifiEnabled
                            } else {
                                state.currentWifiState
                            },
                            currentBluetoothState = if (snapshot.directRadioAvailable) {
                                snapshot.bluetoothEnabled
                            } else {
                                state.currentBluetoothState
                            },
                            currentTailscaleConnected = snapshot.tailscaleConnected
                        )
                    }
                }.onFailure { error ->
                    // Keep the last good values; the next 3-second poll
                    // retries. (Bumping activityRefreshToken here would now
                    // request another scan immediately and spin on errors.)
                    Log.w("SleepManager", "Background UI poll failed", error)
                }
            }
        }
    }
    private val statusRefreshRunnable = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                // Direct PServer devices read radio state locally. Only the
                // fallback backend needs the Compatibility Helper query.
                if (!RadioController.directAvailable()) {
                    HelperController.requestState(this@MainActivity)
                }
                refreshIntegrationRuntimeStates()
                refreshManagerEnabledState()
                refreshManagedRadioSettingsState()
                refreshManagedDeviceActionSettingsState()
                refreshManagedIntegrationSettingsState()
                refreshManagedClamshellSettingsState()
                refreshSleepDelaySettingsState()
                refreshAdvancedBatteryConditionSettingsState()
                refreshScheduleSettingsState()
                refreshUpdateSettingsState()

                // Keep the 3-second poll; only invalidate Compose caches
                // when a real difference arrives from the background worker.
                requestLiveUiRefresh()

                statusRefreshHandler.postDelayed(this, STATUS_REFRESH_INTERVAL_MS)
            }
        }
    }

    private fun refreshIntegrationRuntimeStates() {
        // Use the worker's last scan instead of PackageManager calls on the
        // UI thread every 3 seconds. Before the first scan, fall back to a
        // direct read exactly as before.
        val environment = uiState.homeEnvironment
        val raOfflineProxyInstalled =
            environment?.raOfflineProxyInstalled
                ?: RaOfflineProxyController.isInstalled(this)
        val syncthingSelected =
            environment?.let { it.selectedSyncthingTarget != null }
                ?: (SyncthingController.selectedTarget(this) != null)

        if (!raOfflineProxyInstalled) {
            currentRaOfflineProxyStatus = null
            raOfflineProxyStatusProbeComplete = true
        } else if (!raOfflineProxyStateProbeRunning) {
            raOfflineProxyStateProbeRunning = true
            val appContext = applicationContext
            Thread {
                val status =
                    if (
                        RaOfflineProxyController
                            .providerAvailable(appContext)
                    ) {
                        RaOfflineProxyController.status(appContext)
                    } else {
                        null
                    }
                runOnUiThread {
                    currentRaOfflineProxyStatus = status
                    raOfflineProxyStatusProbeComplete = true
                    raOfflineProxyStateProbeRunning = false
                }
            }.apply {
                name = "SleepManagerRAOfflineProxy"
                isDaemon = true
                start()
            }
        }

        if (!syncthingSelected) {
            currentSyncthingState = null
            return
        }

        if (syncthingStateProbeRunning) return
        syncthingStateProbeRunning = true

        Thread {
            val state = SyncthingController.runtimeState(this)
            runOnUiThread {
                currentSyncthingState = state
                syncthingStateProbeRunning = false
            }
        }.start()
    }

    private fun refreshBackgroundReliabilityAsync() {
        if (backgroundReliabilityProbeRunning) return
        backgroundReliabilityProbeRunning = true
        val appContext = applicationContext

        Thread {
            val snapshot = BackgroundReliability.snapshot(appContext)
            runOnUiThread {
                currentBackgroundReliability = snapshot
                backgroundReliabilityProbeRunning = false
            }
        }.apply {
            name = "SleepManagerReliability"
            isDaemon = true
            start()
        }
    }

    private fun refreshDeviceCapabilitiesAsync() {
        if (deviceCapabilitiesProbeRunning) return
        deviceCapabilitiesProbeRunning = true
        val appContext = applicationContext

        Thread {
            val capabilities =
                DeviceControlController.capabilities(appContext)
            runOnUiThread {
                currentDeviceControlCapabilities = capabilities
                deviceCapabilitiesProbeRunning = false

                // Battery Saver conditions only read PowerManager state and
                // stay valid on every Android device. Privileged capability
                // detection gates only the Home Battery Saver sleep action.
            }
        }.apply {
            name = "SleepManagerCapabilities"
            isDaemon = true
            start()
        }
    }

    /** Says something inside the app; Android toasts are only for Android screens. */
    private fun showMessage(@StringRes text: Int) = messages.show(getString(text))

    private fun handleHelperState(intent: Intent?) {
        if (
            intent?.action != HelperController.ACTION_STATE &&
            intent?.action != HelperController.ACTION_STATE_V2
        ) {
            return
        }

        currentWifiState = intent.getBooleanExtra(
            HelperController.EXTRA_WIFI_STATE,
            false
        )
        currentBluetoothState = intent.getBooleanExtra(
            HelperController.EXTRA_BLUETOOTH_STATE,
            false
        )
    }

    private val helperStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            handleHelperState(intent)
        }
    }

    private val helperStateReceiverV2 = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            handleHelperState(intent)
        }
    }

    private val batterySaverStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) return
            refreshBatterySaverState()
        }
    }

    private fun refreshBatterySaverState() {
        currentBatterySaverState =
            DeviceControlController.batterySaverEnabled(this)
    }

    private fun refreshManagerEnabledState() {
        managerEnabledState = AppPreferences.isEnabled(this)
    }

    private fun refreshManagedRadioSettingsState() {
        manageWifiEnabledState = AppPreferences.manageWifi(this)
        manageBluetoothEnabledState = AppPreferences.manageBluetooth(this)
    }

    private fun refreshManagedDeviceActionSettingsState() {
        manageBatterySaverEnabledState = AppPreferences.manageBatterySaver(this)
        pauseGameEnabledState = AppPreferences.pauseGameDuringSleep(this)
        restoreFullScreenEnabledState = AppPreferences.restoreFullScreenOnWake(this)
        chargingSeparationWithLidEnabledState =
            AppPreferences.manageChargingSeparationWithLid(this)
    }

    private fun refreshManagedIntegrationSettingsState() {
        manageSyncthingEnabledState = AppPreferences.manageSyncthing(this)
        manageTailscaleEnabledState = AppPreferences.manageTailscale(this)
        manageRaOfflineProxyEnabledState =
            AppPreferences.manageRaOfflineProxy(this)
        waitForSlotEnabledState = AppPreferences.waitForSlot(this)
    }

    private fun refreshManagedClamshellSettingsState() {
        closedLidProtectionEnabledState =
            AppPreferences.manageClosedLidProtection(this)
        dockDisconnectSleepsState = AppPreferences.dockDisconnectSleeps(this)
        closedLidPowerSleepsState = AppPreferences.closedLidPowerSleeps(this)
    }

    private fun refreshSleepDelaySettingsState() {
        sleepGraceMsState = AppPreferences.sleepGraceMs(this)
        customDelayEnabledState = AppPreferences.customDelayEnabled(this)
        customDelayMsState = AppPreferences.customDelayMs(this)
    }

    private fun refreshAdvancedBatteryConditionSettingsState() {
        batteryConditionEnabledState =
            AppPreferences.batteryConditionEnabled(this)
        batteryBelowPercentState = AppPreferences.batteryBelowPercent(this)
        notChargingOnlyState = AppPreferences.notChargingOnly(this)
        batterySaverModeState = AppPreferences.batterySaverMode(this)
    }

    private fun refreshScheduleSettingsState() {
        scheduleEnabledState = AppPreferences.scheduleEnabled(this)
        scheduleStartMinutesState = AppPreferences.scheduleStartMinutes(this)
        scheduleEndMinutesState = AppPreferences.scheduleEndMinutes(this)
    }

    private fun refreshUpdateSettingsState() {
        automaticUpdateChecksState =
            AppPreferences.automaticUpdateChecks(this)
    }

    /** The update notification, while SleepManager is already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (opensUpdates(intent, restored = false)) openUpdatesRequest++
    }

    private fun opensUpdates(intent: Intent?, restored: Boolean): Boolean =
        intent != null &&
            UpdateFlowRules.opensUpdates(
                requested = intent.getBooleanExtra(EXTRA_OPEN_UPDATES, false),
                restored = restored,
                fromRecentApps = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
            )

    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyRecentsVisibility()
        if (opensUpdates(intent, restored = savedInstanceState != null)) openUpdatesRequest++
        UpdateCheckScheduler.sync(this)
        refreshBatterySaverState()
        refreshManagerEnabledState()
        refreshManagedRadioSettingsState()
        refreshManagedDeviceActionSettingsState()
        refreshManagedIntegrationSettingsState()
        refreshManagedClamshellSettingsState()
        refreshSleepDelaySettingsState()
        refreshAdvancedBatteryConditionSettingsState()
        refreshScheduleSettingsState()
        refreshUpdateSettingsState()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            var useSystemColors by rememberSaveable {
                mutableStateOf(
                    AppPreferences.useSystemColors(this@MainActivity)
                )
            }

            CompositionLocalProvider(
                LocalController provides controller,
                LocalAppMessages provides messages,
                LocalBringIntoViewSpec provides rememberClearOfEdges()
            ) {
            SleepManagerTheme(
                useSystemColors = useSystemColors
            ) {
                SleepManagerScreen(
                    uiState = uiState,
                    context = this@MainActivity,
                    openUpdatesRequest = openUpdatesRequest,
                    useSystemColors = useSystemColors,
                    onRefreshRequested = {
                        activityRefreshToken++
                    },
                    onServiceRefreshRequested = {
                        refreshRunningService()
                    },
                    onManagerEnabledChange = { enabled ->
                        setManagerEnabled(enabled)
                    },
                    onManageWifiChange = { enabled ->
                        AppPreferences.setManageWifi(this@MainActivity, enabled)
                        manageWifiEnabledState = enabled
                    },
                    onManageBluetoothChange = { enabled ->
                        AppPreferences.setManageBluetooth(this@MainActivity, enabled)
                        manageBluetoothEnabledState = enabled
                    },
                    onManageBatterySaverChange = { enabled ->
                        AppPreferences.setManageBatterySaver(this@MainActivity, enabled)
                        manageBatterySaverEnabledState = enabled
                    },
                    onPauseGameChange = { enabled ->
                        AppPreferences.setPauseGameDuringSleep(this@MainActivity, enabled)
                        pauseGameEnabledState = enabled
                    },
                    onRestoreFullScreenChange = { enabled ->
                        AppPreferences.setRestoreFullScreenOnWake(this@MainActivity, enabled)
                        restoreFullScreenEnabledState = enabled
                    },
                    onChargingSeparationWithLidChange = { enabled ->
                        AppPreferences.setManageChargingSeparationWithLid(
                            this@MainActivity,
                            enabled
                        )
                        chargingSeparationWithLidEnabledState = enabled
                    },
                    onManageSyncthingChange = { enabled ->
                        AppPreferences.setManageSyncthing(this@MainActivity, enabled)
                        manageSyncthingEnabledState = enabled
                    },
                    onManageTailscaleChange = { enabled ->
                        AppPreferences.setManageTailscale(this@MainActivity, enabled)
                        manageTailscaleEnabledState = enabled
                    },
                    onManageRaOfflineProxyChange = { enabled ->
                        AppPreferences.setManageRaOfflineProxy(
                            this@MainActivity,
                            enabled
                        )
                        manageRaOfflineProxyEnabledState = enabled
                        if (managerEnabledState) {
                            refreshRunningService()
                        }
                    },
                    onWaitForSlotChange = { enabled ->
                        AppPreferences.setWaitForSlot(this@MainActivity, enabled)
                        waitForSlotEnabledState = enabled
                    },
                    onSleepGraceChange = { value ->
                        AppPreferences.setSleepGraceMs(this@MainActivity, value)
                        sleepGraceMsState = value
                    },
                    onCustomDelayEnabledChange = { enabled ->
                        AppPreferences.setCustomDelayEnabled(this@MainActivity, enabled)
                        customDelayEnabledState = enabled
                    },
                    onCustomDelayChange = { value ->
                        AppPreferences.setCustomDelayMs(this@MainActivity, value)
                        customDelayMsState = value
                    },
                    onBatteryConditionEnabledChange = { enabled ->
                        AppPreferences.setBatteryConditionEnabled(
                            this@MainActivity,
                            enabled
                        )
                        batteryConditionEnabledState = enabled
                    },
                    onBatteryBelowPercentChange = { value ->
                        AppPreferences.setBatteryBelowPercent(
                            this@MainActivity,
                            value
                        )
                        batteryBelowPercentState = value.coerceIn(5, 95)
                    },
                    onNotChargingOnlyChange = { enabled ->
                        AppPreferences.setNotChargingOnly(
                            this@MainActivity,
                            enabled
                        )
                        notChargingOnlyState = enabled
                    },
                    onBatterySaverModeChange = { mode ->
                        AppPreferences.setBatterySaverMode(
                            this@MainActivity,
                            mode
                        )
                        batterySaverModeState =
                            AppPreferences.batterySaverMode(this@MainActivity)
                    },
                    onScheduleEnabledChange = { enabled ->
                        AppPreferences.setScheduleEnabled(
                            this@MainActivity,
                            enabled
                        )
                        scheduleEnabledState = enabled
                    },
                    onScheduleStartMinutesChange = { value ->
                        AppPreferences.setScheduleStartMinutes(
                            this@MainActivity,
                            value
                        )
                        scheduleStartMinutesState = value.coerceIn(0, 1439)
                    },
                    onScheduleEndMinutesChange = { value ->
                        AppPreferences.setScheduleEndMinutes(
                            this@MainActivity,
                            value
                        )
                        scheduleEndMinutesState = value.coerceIn(0, 1439)
                    },
                    onAutomaticUpdateChecksChange = { enabled ->
                        AppPreferences.setAutomaticUpdateChecks(
                            this@MainActivity,
                            enabled
                        )
                        automaticUpdateChecksState = enabled
                    },
                    onSetupFinished = {
                        AppPreferences.setSetupComplete(this@MainActivity, true)
                        DiagnosticsStateStore.recordEvent(
                            this@MainActivity,
                            "Setup finished • background automation active"
                        )
                        activityRefreshToken++
                    },
                    onClosedLidProtectionChangeRequested = { enabled ->
                        setClosedLidProtectionEnabled(enabled)
                        closedLidProtectionEnabledState =
                            AppPreferences.manageClosedLidProtection(this@MainActivity)
                    },
                    onDockDisconnectSleepsChange = { enabled ->
                        AppPreferences.setDockDisconnectSleeps(this@MainActivity, enabled)
                        dockDisconnectSleepsState = enabled
                    },
                    onClosedLidPowerSleepsChange = { enabled ->
                        AppPreferences.setClosedLidPowerSleeps(this@MainActivity, enabled)
                        closedLidPowerSleepsState = enabled
                    },
                    onCopyDiagnosticsRequested = {
                        copyDiagnostics()
                    },
                    onOpenExternalUrlRequested = { url ->
                        openReleaseUrl(url)
                    },
                    onOpenAppInfoRequested = {
                        openAppInfo()
                    },
                    onOpenBatteryOptimizationRequested = {
                        openBatteryOptimizationSettings()
                    },
                    onOpenSystemSettingsRequested = {
                        launchExternalActivity(
                            intent = Intent(Settings.ACTION_SETTINGS)
                        )
                    },
                    onOpenBatterySaverSetupRequested = { page ->
                        launchExternalActivity(intent = BatterySaverSetup.pageIntent(page))
                    },
                    onHideFromRecentsChange = { hidden ->
                        AppPreferences.setHideFromRecents(this@MainActivity, hidden)
                        applyRecentsVisibility()
                    },
                    onOpenHelperBatteryOptimizationRequested = {
                        openHelperBatteryOptimizationSettings()
                    },
                    onOpenHelperWifiControlSettingsRequested = {
                        openHelperWifiControlSettings()
                    },
                    onRequestRaOfflineProxyControlPermissionRequested = {
                        if (
                            RaOfflineProxyController.canRequestControlPermission(
                                this@MainActivity
                            ) &&
                            !RaOfflineProxyController.hasControlPermission(
                                this@MainActivity
                            )
                        ) {
                            pendingExternalNavigation = true
                            raOfflineProxyControlPermissionLauncher.launch(
                                RaOfflineProxyController.CONTROL_PERMISSION
                            )
                        }
                    },
                    onOpenRaOfflineProxySettingsRequested = {
                        pendingExternalNavigation = true
                        if (
                            !RaOfflineProxyController
                                .openBatteryOptimizationSettings(this@MainActivity)
                        ) {
                            pendingExternalNavigation = false
                            showMessage(R.string.message_settings_not_opened)
                        }
                    },
                    onOpenUnusedAppRestrictionsRequested = {
                        openUnusedAppRestrictionsSettings()
                    },
                    onRequestUpdateNotificationPermissionRequested = {
                        requestUpdateNotificationPermission()
                    },
                    onInstallVerifiedUpdateRequested = { apkPath ->
                        installVerifiedUpdate(apkPath)
                    },
                    onCanScheduleExactAlarmsRequested = {
                        canScheduleExactAlarms()
                    },
                    onRequestExactAlarmAccessRequested = {
                        requestExactAlarmAccess()
                    },
                    onRestoreSyncthingRequested = {
                        restoreSyncthingTransactionNow()
                    },
                    onUseSystemColorsChanged = { value ->
                        AppPreferences.setUseSystemColors(
                            this@MainActivity,
                            value
                        )
                        useSystemColors = value
                    }
                )
            }
            }
        }
    }

    /**
     * Button names mean the same on every page: A presses, B goes back, L1
     * and R1 change page. The D-pad is handled by Compose itself.
     */
    // Public in Activity; lint only sees the restricted AndroidX override.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (ControllerState.isController(event)) controller.active = true
        val pressed = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        return when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> {
                super.dispatchKeyEvent(
                    KeyEvent(
                        event.downTime,
                        event.eventTime,
                        event.action,
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        event.repeatCount
                    )
                )
                true
            }
            KeyEvent.KEYCODE_BUTTON_B -> {
                if (event.action == KeyEvent.ACTION_UP) onBackPressedDispatcher.onBackPressed()
                true
            }
            KeyEvent.KEYCODE_BUTTON_L1 -> {
                if (pressed) controller.onPageShift?.invoke(-1)
                true
            }
            KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (pressed) controller.onPageShift?.invoke(1)
                true
            }
            in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT -> {
                controller.movingFocus = true
                // Android can still move the focus itself just after this returns.
                window.decorView.post { controller.movingFocus = false }
                super.dispatchKeyEvent(event)
            }
            else -> super.dispatchKeyEvent(event)
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) controller.active = false
        return super.dispatchTouchEvent(event)
    }

    override fun onStart() {
        super.onStart()
        SysfsAccessCache.retryInputAccess()
        if (!RadioController.directAvailable()) {
            registerHelperStateReceiver()
            HelperController.requestState(this)
        }
        registerBatterySaverStateReceiver()
        refreshBatterySaverState()
    }

    override fun onResume() {
        super.onResume()

        pendingExternalNavigation = false
        showDroppedServiceNotification()
        if (pendingPackageInstallerReturn) {
            pendingPackageInstallerReturn = false
            installerReturnToken++
        }

        pendingUpdateInstallPath?.let { apkPath ->
            pendingUpdateInstallPath = null
            if (UpdateInstaller.canRequestPackageInstalls(this)) {
                launchVerifiedUpdateInstaller(apkPath)
            } else {
                // The page that asked for it says what to do next.
                installerReturnToken++
            }
        }

        if (pendingClosedLidAdminEnable) {
            pendingClosedLidAdminEnable = false
            val granted = isClosedLidAdminActive()
            AppPreferences.setManageClosedLidProtection(this, granted)
            if (!granted) {
                showMessage(R.string.message_lid_not_allowed)
            }
            activityRefreshToken++
        }

        if (
            AppPreferences.manageClosedLidProtection(this) &&
            !isClosedLidAdminActive()
        ) {
            AppPreferences.setManageClosedLidProtection(this, false)
            activityRefreshToken++
        }

        if (pendingExactAlarmEnable) {
            pendingExactAlarmEnable = false
            val granted = canScheduleExactAlarms()
            if (granted) {
                AppPreferences.setCustomDelayEnabled(this, true)
                customDelayEnabledState = true
                AppPreferences.setSleepGraceMs(this, 0L)
                sleepGraceMsState = 0L
            } else {
                showMessage(R.string.message_alarms_not_allowed)
            }
            activityRefreshToken++
        }

        ensureServiceRunning()
        refreshRunningService()
        refreshBackgroundReliabilityAsync()
        refreshDeviceCapabilitiesAsync()

        uiRefreshActive = true
        uiRefreshGeneration++
        previousUiSnapshot = null
        statusRefreshHandler.removeCallbacks(statusRefreshRunnable)
        statusRefreshRunnable.run()
    }

    override fun onPause() {
        uiRefreshActive = false
        uiRefreshGeneration++
        statusRefreshHandler.removeCallbacks(statusRefreshRunnable)
        super.onPause()
    }

    override fun onDestroy() {
        uiRefreshActive = false
        uiRefreshGeneration++
        statusRefreshHandler.removeCallbacks(statusRefreshRunnable)
        uiRefreshExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onStop() {
        uiRefreshActive = false
        uiRefreshGeneration++
        statusRefreshHandler.removeCallbacks(statusRefreshRunnable)

        if (helperStateReceiverRegistered) {
            try {
                unregisterReceiver(helperStateReceiver)
            } catch (_: IllegalArgumentException) {
            }
            try {
                unregisterReceiver(helperStateReceiverV2)
            } catch (_: IllegalArgumentException) {
            }
            helperStateReceiverRegistered = false
        }

        if (batterySaverStateReceiverRegistered) {
            try {
                unregisterReceiver(batterySaverStateReceiver)
            } catch (_: IllegalArgumentException) {
            }
            batterySaverStateReceiverRegistered = false
        }
        super.onStop()
    }

    private fun registerBatterySaverStateReceiver() {
        if (batterySaverStateReceiverRegistered) return

        ContextCompat.registerReceiver(
            this,
            batterySaverStateReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        batterySaverStateReceiverRegistered = true
    }

    private fun registerHelperStateReceiver() {
        if (helperStateReceiverRegistered) return

        ContextCompat.registerReceiver(
            this,
            helperStateReceiver,
            IntentFilter(HelperController.ACTION_STATE),
            HelperController.PERMISSION,
            null,
            ContextCompat.RECEIVER_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            helperStateReceiverV2,
            IntentFilter(HelperController.ACTION_STATE_V2),
            HelperController.PERMISSION_V2,
            null,
            ContextCompat.RECEIVER_EXPORTED
        )
        helperStateReceiverRegistered = true
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()

        // Opening Android's Device Admin confirmation also causes the Activity
        // to lose focus. Do not treat that internal permission flow like the
        // user pressing Home, otherwise the SleepManager task is removed before
        // the confirmation screen can be shown.
        if (
            pendingClosedLidAdminEnable ||
            pendingExactAlarmEnable ||
            pendingExternalNavigation
        ) {
            return
        }

        // SleepManager's foreground service is independent from the Activity.
        // When the user genuinely leaves via Home / gesture navigation while
        // the app is hidden from recent apps, remove only the UI task. The
        // automation service keeps running in background.
        if (AppPreferences.isEnabled(this) && AppPreferences.hideFromRecents(this)) {
            finishAndRemoveTask()
        }
    }

    private fun applyRecentsVisibility() {
        val hidden = AppPreferences.hideFromRecents(this)
        runCatching {
            getSystemService(ActivityManager::class.java)
                ?.appTasks
                ?.firstOrNull { it.taskInfo?.id == taskId }
                ?.setExcludeFromRecents(hidden)
        }.onFailure { Log.w("SleepManager", "Recent apps visibility unchanged", it) }
    }

    private fun closedLidAdminComponent(): ComponentName =
        ClosedLidAdmin.component(this)

    internal fun isClosedLidAdminActive(): Boolean {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(closedLidAdminComponent())
    }

    private fun refreshBackgroundReliabilityAfterClosedLidAdminRemoval(
        attempt: Int = 0
    ) {
        val adminStillActive = isClosedLidAdminActive()

        if (!adminStillActive || attempt >= 5) {
            refreshBackgroundReliabilityAsync()
            activityRefreshToken++
            return
        }

        statusRefreshHandler.postDelayed(
            {
                refreshBackgroundReliabilityAfterClosedLidAdminRemoval(
                    attempt = attempt + 1
                )
            },
            250L
        )
    }

    private fun requestClosedLidAdmin() {
        pendingClosedLidAdminEnable = true
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, closedLidAdminComponent())
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Allows SleepManager to immediately return the device to sleep if it wakes while the lid is still closed."
            )
        }
        startActivity(intent)
    }

    internal fun setClosedLidProtectionEnabled(enabled: Boolean) {
        if (!enabled) {
            AppPreferences.setManageClosedLidProtection(this, false)
            refreshRunningService()

            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            if (dpm.isAdminActive(closedLidAdminComponent())) {
                runCatching { dpm.removeActiveAdmin(closedLidAdminComponent()) }
                refreshBackgroundReliabilityAfterClosedLidAdminRemoval()
            } else {
                refreshBackgroundReliabilityAsync()
            }
            return
        }

        if (!LidMonitor.isSupported()) {
            showMessage(R.string.message_lid_sensor_missing)
            return
        }

        if (!isClosedLidAdminActive()) {
            requestClosedLidAdmin()
            return
        }

        AppPreferences.setManageClosedLidProtection(this, true)
        refreshRunningService()
    }

    internal fun refreshRunningService() {
        if (!AppPreferences.isEnabled(this)) return

        try {
            val service = Intent(this, SleepManagerService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service)
            else startService(service)
        } catch (t: Throwable) {
            Log.e("SleepManager", "Unable to refresh running service", t)
        }
    }

    /** The first launch starts the service before anyone can allow notifications. */
    private fun showDroppedServiceNotification() {
        if (
            SleepManagerService.running &&
            SleepManagerService.notificationDropped &&
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        ) {
            refreshRunningService()
        }
    }

    internal fun setManagerEnabled(enabled: Boolean) {
        if (!enabled) {
            AppPreferences.setEnabled(this, false)
            managerEnabledState = false

            val service = Intent(this, SleepManagerService::class.java)
                .setAction(SleepManagerService.ACTION_DISABLE_AND_RESTORE)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service)
            else startService(service)

            SleepManagerTileService.requestRefresh(this)
            return
        }

        // A missing Helper no longer blocks the switch: Device check explains
        // what Wi-Fi and Bluetooth still need, and everything else works.
        if (
            AppPreferences.manageClosedLidProtection(this) &&
            (!LidMonitor.isSupported() || !isClosedLidAdminActive())
        ) {
            showMessage(R.string.message_lid_not_allowed)
            return
        }

        AppPreferences.setEnabled(this, true)
        managerEnabledState = true

        try {
            val service = Intent(this, SleepManagerService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service)
            else startService(service)

            DiagnosticsStateStore.recordEvent(this, "SleepManager enabled")
            SleepManagerTileService.requestRefresh(this)
        } catch (t: Throwable) {
            Log.e("SleepManager", "Unable to start the service", t)
            AppPreferences.setEnabled(this, false)
            managerEnabledState = false
            SleepManagerTileService.requestRefresh(this)
            showMessage(R.string.message_not_started)
        }
    }

    internal fun restoreSyncthingTransactionNow() {
        val change =
            SleepCycleStore.connectorChange(this, SyncthingConnector.id)
                ?: return

        val result = SyncthingConnector.wake(this, change.restoreToken)

        if (result.success) {
            SleepCycleStore.clearConnectorChange(this, SyncthingConnector.id)
        } else {
            DiagnosticsStateStore.recordEvent(this, "Syncthing restore pending")
        }
    }

    private fun launchExternalActivity(
        intent: Intent,
        @StringRes failureMessage: Int = R.string.message_settings_not_opened
    ) {
        pendingExternalNavigation = true
        runCatching {
            startActivity(intent)
        }.onFailure {
            pendingExternalNavigation = false
            showMessage(failureMessage)
        }
    }

    internal fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true
        }

        val alarmManager =
            getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return false

        return alarmManager.canScheduleExactAlarms()
    }

    internal fun requestExactAlarmAccess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return
        }

        pendingExactAlarmEnable = true

        val intent =
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:$packageName")
            )

        runCatching {
            startActivity(intent)
        }.onFailure {
            pendingExactAlarmEnable = false
            showMessage(R.string.message_alarms_not_allowed)
        }
    }

    internal fun openReleaseUrl(url: String) {
        launchExternalActivity(
            intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)),
            failureMessage = R.string.message_no_browser
        )
    }

    internal fun openAppInfo() {
        launchExternalActivity(
            intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
        )
    }

    internal fun openBatteryOptimizationSettings() {
        val powerManager =
            getSystemService(Context.POWER_SERVICE) as? PowerManager
        val alreadyExempt =
            powerManager?.isIgnoringBatteryOptimizations(packageName) == true

        val intent =
            if (alreadyExempt) {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            } else {
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
            }

        launchExternalActivity(
            intent = intent
        )
    }

    internal fun openHelperBatteryOptimizationSettings() {
        if (!HelperController.isInstalled(this)) {
            showMessage(R.string.message_install_helper_first)
            return
        }

        val intent =
            if (HelperController.isBatteryUnrestricted(this)) {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            } else {
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${HelperController.PACKAGE}")
                )
            }

        launchExternalActivity(
            intent = intent
        )
    }

    private fun openHelperWifiControlSettings() {
        pendingExternalNavigation = true

        val specialAccess =
            Intent("android.settings.MANAGE_SPECIAL_APP_ACCESSES")
        runCatching {
            startActivity(specialAccess)
        }.onSuccess {
            // Shown over the Android settings, where an in-app message cannot be.
            Toast.makeText(
                this,
                getString(R.string.toast_allow_helper_wifi),
                Toast.LENGTH_LONG
            ).show()
        }.onFailure {
            val fallback =
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse(
                        "package:${HelperController.PACKAGE}"
                    )
                )
            runCatching {
                startActivity(fallback)
            }.onFailure {
                pendingExternalNavigation = false
                showMessage(R.string.message_helper_wifi)
            }
        }
    }

    internal fun openUnusedAppRestrictionsSettings() {
        val intent =
            runCatching {
                IntentCompat.createManageUnusedAppRestrictionsIntent(
                    this,
                    packageName
                )
            }.getOrNull()

        if (intent == null) {
            openAppInfo()
            return
        }

        pendingExternalNavigation = true
        runCatching {
            unusedAppRestrictionsLauncher.launch(intent)
        }.onFailure {
            pendingExternalNavigation = false
            openAppInfo()
        }
    }

    internal fun installVerifiedUpdate(apkPath: String) {
        val apk = File(apkPath)
        if (!apk.isFile) {
            showMessage(R.string.message_update_gone)
            return
        }

        if (!UpdateInstaller.canRequestPackageInstalls(this)) {
            pendingUpdateInstallPath = apkPath
            launchExternalActivity(
                intent = UpdateInstaller.unknownSourcesIntent(this)
            )
            return
        }

        launchVerifiedUpdateInstaller(apkPath)
    }

    private fun isHelperApk(apkPath: String): Boolean =
        File(apkPath).name.startsWith("SleepManager-Helper-")

    private fun launchVerifiedUpdateInstaller(apkPath: String) {
        val apk = File(apkPath)
        if (!apk.isFile) {
            showMessage(R.string.message_update_gone)
            return
        }

        pendingPackageInstallerReturn = true
        if (isHelperApk(apkPath)) {
            // Shown over the Android installer.
            Toast.makeText(
                this,
                getString(R.string.toast_older_app_warning),
                Toast.LENGTH_LONG
            ).show()
        }
        launchExternalActivity(
            intent = UpdateInstaller.installIntent(this, apk),
            failureMessage = R.string.message_installer_not_opened
        )
    }

    internal fun requestUpdateNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            pendingExternalNavigation = true
            notificationsRefusedOnce = notificationsRefusedOnce()
            notificationsAskedAt = SystemClock.elapsedRealtime()
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    private fun notificationsRefusedOnce(): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

    private fun openNotificationSettings() {
        launchExternalActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        )
    }

    internal fun copyDiagnostics() {
        val diagnostics = DiagnosticsBuilder.build(
            context = this,
            wifiState = currentWifiState,
            bluetoothState = currentBluetoothState,
            syncthingState = currentSyncthingState,
            tailscaleConnected = currentTailscaleConnected
        )
        val clipboard =
            getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newPlainText("SleepManager log", diagnostics)
        )
        showMessage(R.string.message_log_copied)
    }

    private fun ensureServiceRunning() {
        val enabled = AppPreferences.isEnabled(this)
        val running = SleepManagerService.running

        if (!enabled || running) {
            Log.d(
                "SleepManager",
                "ensureServiceRunning skipped: enabled=$enabled running=$running"
            )
            return
        }

        try {
            val service = Intent(this, SleepManagerService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service)
            else startService(service)
            Log.i("SleepManager", "ensureServiceRunning requested service start")
        } catch (error: Throwable) {
            Log.e("SleepManager", "ensureServiceRunning failed", error)
        }
    }


    companion object {
        const val EXTRA_OPEN_UPDATES = "com.med.sleepmanager.extra.OPEN_UPDATES"
        private const val STATUS_REFRESH_INTERVAL_MS = 3000L
    }
}
