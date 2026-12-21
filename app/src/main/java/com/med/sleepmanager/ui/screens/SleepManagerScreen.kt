package com.med.sleepmanager.ui.screens

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.R
import com.med.sleepmanager.ui.AppSection
import com.med.sleepmanager.ui.components.CompactSideRail
import com.med.sleepmanager.ui.components.SyncthingTargetDialog
import com.med.sleepmanager.ui.feedbackClick
import com.med.sleepmanager.ui.iconRes
import com.med.sleepmanager.ui.labelRes
import com.med.sleepmanager.ui.subtitleRes
import com.med.sleepmanager.ui.titleRes
import com.med.sleepmanager.update.UpdateChecker
import com.med.sleepmanager.update.UpdateCheckScheduler

import kotlinx.coroutines.launch
import com.med.sleepmanager.ui.feedbackChange
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.SleepManagerUiState

@OptIn(ExperimentalMaterial3Api::class)
    @Composable
    internal fun SleepManagerScreen(
        uiState: SleepManagerUiState,
        context: Context,
        openUpdatesOnLaunch: Boolean,
        useSystemColors: Boolean,
        onRefreshRequested: () -> Unit,
        onServiceRefreshRequested: () -> Unit,
        onManagerEnabledChange: (Boolean) -> Unit,
        onManageWifiChange: (Boolean) -> Unit,
        onManageBluetoothChange: (Boolean) -> Unit,
        onManageBatterySaverChange: (Boolean) -> Unit,
        onChargingSeparationWithLidChange: (Boolean) -> Unit,
        onManageSyncthingChange: (Boolean) -> Unit,
        onManageTailscaleChange: (Boolean) -> Unit,
        onManageRaOfflineProxyChange: (Boolean) -> Unit,
        onSleepGraceChange: (Long) -> Unit,
        onCustomDelayEnabledChange: (Boolean) -> Unit,
        onCustomDelayChange: (Long) -> Unit,
        onBatteryConditionEnabledChange: (Boolean) -> Unit,
        onBatteryBelowPercentChange: (Int) -> Unit,
        onNotChargingOnlyChange: (Boolean) -> Unit,
        onBatterySaverModeChange: (String) -> Unit,
        onScheduleEnabledChange: (Boolean) -> Unit,
        onScheduleStartMinutesChange: (Int) -> Unit,
        onScheduleEndMinutesChange: (Int) -> Unit,
        onAutomaticUpdateChecksChange: (Boolean) -> Unit,
        onFinishSetupRequested: () -> Unit,
        onFinishAppRequested: () -> Unit,
        onClosedLidProtectionChangeRequested: (Boolean) -> Unit,
        onDockDisconnectSleepsChange: (Boolean) -> Unit,
        onClosedLidPowerSleepsChange: (Boolean) -> Unit,
        onCopyDiagnosticsRequested: () -> Unit,
        onOpenExternalUrlRequested: (String) -> Unit,
        onOpenAppInfoRequested: () -> Unit,
        onOpenBatteryOptimizationRequested: () -> Unit,
        onOpenHelperBatteryOptimizationRequested: () -> Unit,
        onOpenHelperWifiControlSettingsRequested: () -> Unit,
        onOpenRaOfflineProxySettingsRequested: () -> Unit,
        onRequestRaOfflineProxyControlPermissionRequested: () -> Unit,
        onOpenUnusedAppRestrictionsRequested: () -> Unit,
        onRequestUpdateNotificationPermissionRequested: () -> Unit,
        onInstallVerifiedUpdateRequested: (String) -> Unit,
        onCanScheduleExactAlarmsRequested: () -> Boolean,
        onRequestExactAlarmAccessRequested: () -> Unit,
        onShowTimePickerRequested: (Int, (Int) -> Unit) -> Unit,
        onRestoreSyncthingRequested: () -> Unit,
        onUseSystemColorsChanged: (Boolean) -> Unit
    ) {
        var showTargetDialog by remember { mutableStateOf(false) }
        var currentSection by rememberSaveable {
            mutableStateOf(
                if (openUpdatesOnLaunch) AppSection.ABOUT else AppSection.HOME
            )
        }
        var aboutScrollTarget by remember {
            mutableStateOf(
                if (openUpdatesOnLaunch) {
                    AboutScrollTarget.UPDATES
                } else {
                    null
                }
            )
        }
        var aboutScrollRequestId by remember {
            mutableStateOf(if (openUpdatesOnLaunch) 1 else 0)
        }
        // Small, fixed sections: a plain scrolling Column composes once and
        // then only moves pixels while scrolling. The previous LazyColumn
        // disposed and recomposed whole cards each time they re-entered the
        // viewport, which showed up as hitches when swiping Home.
        val homeScrollState = rememberScrollState()
        val advancedScrollState = rememberScrollState()
        val statsScrollState = rememberScrollState()
        val activityScrollState = rememberScrollState()
        val aboutScrollState = rememberScrollState()
        val currentScrollState = when (currentSection) {
            AppSection.HOME -> homeScrollState
            AppSection.ADVANCED -> advancedScrollState
            AppSection.STATS -> statsScrollState
            AppSection.ACTIVITY_LOG -> activityScrollState
            AppSection.ABOUT -> aboutScrollState
        }
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val drawerScope = rememberCoroutineScope()

        fun navigateToAbout(target: AboutScrollTarget) {
            aboutScrollTarget = target
            aboutScrollRequestId++
            currentSection = AppSection.ABOUT
        }

        val compactLayout = LocalConfiguration.current.screenWidthDp < 600

        // While a finger or fling is moving the page, keep showing the values
        // from when the gesture started; the 3-second live poll is applied as
        // soon as scrolling settles, so no card recomposes mid-swipe.
        val liveState = rememberHeldWhile(
            value = uiState,
            hold = currentScrollState.isScrollInProgress
        )
        val refreshToken = liveState.activityRefreshToken

        // Normally provided by the live-refresh worker. The synchronous read
        // only covers the very first frame, before that worker has answered.
        val environment = liveState.homeEnvironment
            ?: remember { HomeEnvironment.read(context) }
        val batteryDashboard = liveState.liveBatteryDashboard
            ?: remember { BatterySleepStore.dashboard(context) }
        val batteryStats = liveState.liveBatteryStats
            ?: remember { BatterySleepStore.stats(context) }

        val managerEnabled = liveState.managerEnabled
        val syncthingEnabled = liveState.manageSyncthingEnabled
        val targets = environment.syncthingTargets
        val selectedTarget = environment.selectedSyncthingTarget
        val directRadioControlAvailable = environment.directRadioAvailable
        val deviceControlCapabilities = liveState.currentDeviceControlCapabilities
        val batterySaverControlSupported =
            deviceControlCapabilities?.batterySaverControl == true
        val chargingSeparationSupported =
            environment.closedLidProtectionSupported &&
                deviceControlCapabilities?.chargingSeparationControl == true

        if (showTargetDialog) {
            SyncthingTargetDialog(
                targets = targets,
                selected = selectedTarget?.packageName,
                onDismiss = { showTargetDialog = false },
                onSelect = { target ->
                    val previous = SyncthingController.selectedTarget(context)?.packageName

                    if (
                        managerEnabled &&
                        syncthingEnabled &&
                        previous != null &&
                        previous != target.packageName
                    ) {
                        val change = SleepCycleStore.connectorChange(
                            context,
                            SyncthingConnector.id
                        )
                        if (
                            SyncthingConnector.restoreTargetPackage(
                                change?.restoreToken
                            ) == previous
                        ) {
                            onRestoreSyncthingRequested()
                            SleepCycleStore.completeIfRestored(context)
                        }
                    }

                    SyncthingController.select(context, target.packageName)
                    showTargetDialog = false
                    onRefreshRequested()
                }
            )
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            // Open with the menu button; swipe only to close. Letting a
            // closed drawer track horizontal drags from anywhere made it
            // grab slightly diagonal swipes that were meant to scroll Home.
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 12.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.section_home_subtitle),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AppSection.entries.forEach { section ->
                            NavigationDrawerItem(
                                modifier = Modifier.height(48.dp),
                                icon = {
                                    Icon(
                                        painter = painterResource(section.iconRes),
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(section.labelRes)) },
                                selected = currentSection == section,
                                onClick = feedbackClick {
                                    currentSection = section
                                    drawerScope.launch { drawerState.close() }
                                }
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            ),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 16.dp,
                                    end = 8.dp,
                                    top = 4.dp,
                                    bottom = 4.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.use_system_colors),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    stringResource(
                                        if (Build.VERSION.SDK_INT >= 31) {
                                            R.string.material_you
                                        } else {
                                            R.string.requires_android_12
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Switch(
                                checked = useSystemColors,
                                onCheckedChange = feedbackChange(
                                    onUseSystemColorsChanged
                                ),
                                enabled = Build.VERSION.SDK_INT >= 31
                            )
                        }
                    }
                }
            }
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (!compactLayout) {
                    CompactSideRail(
                        currentSection = currentSection,
                        onSectionSelected = { currentSection = it },
                        onMenuClick = {
                            drawerScope.launch { drawerState.open() }
                        }
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            if (compactLayout) {
                                IconButton(
                                    onClick = feedbackClick {
                                        drawerScope.launch { drawerState.open() }
                                    },
                                    modifier = Modifier
                                        .offset(y = (-4).dp)
                                        .focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_menu),
                                        contentDescription = stringResource(R.string.open_navigation)
                                    )
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    stringResource(currentSection.titleRes),
                                    modifier = Modifier.testTag("top_app_title"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    stringResource(currentSection.subtitleRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            if (currentSection == AppSection.ACTIVITY_LOG) {
                                OutlinedButton(
                                    onClick = feedbackClick {
                                        onCopyDiagnosticsRequested()
                                    },
                                    modifier = Modifier.padding(end = 12.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.activity_copy_log)
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .testTag("main_list")
                    .verticalScroll(currentScrollState)
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentSection) {
                    AppSection.HOME -> HomeContent(
                        uiState = liveState,
                        environment = environment,
                        dashboard = batteryDashboard,
                        stats = batteryStats,
                        batterySaverControlSupported = batterySaverControlSupported,
                        chargingSeparationSupported = chargingSeparationSupported,
                        context = context,
                        onRefreshRequested = onRefreshRequested,
                        onServiceRefreshRequested = onServiceRefreshRequested,
                        onManagerEnabledChange = onManagerEnabledChange,
                        onManageWifiChange = onManageWifiChange,
                        onManageBluetoothChange = onManageBluetoothChange,
                        onManageBatterySaverChange = onManageBatterySaverChange,
                        onBatterySaverModeChange = onBatterySaverModeChange,
                        onChargingSeparationWithLidChange = onChargingSeparationWithLidChange,
                        onManageSyncthingChange = onManageSyncthingChange,
                        onManageTailscaleChange = onManageTailscaleChange,
                        onManageRaOfflineProxyChange = onManageRaOfflineProxyChange,
                        onSleepGraceChange = onSleepGraceChange,
                        onCustomDelayEnabledChange = onCustomDelayEnabledChange,
                        onCustomDelayChange = onCustomDelayChange,
                        onCanScheduleExactAlarmsRequested = onCanScheduleExactAlarmsRequested,
                        onRequestExactAlarmAccessRequested = onRequestExactAlarmAccessRequested,
                        onClosedLidProtectionChangeRequested = onClosedLidProtectionChangeRequested,
                        onDockDisconnectSleepsChange = onDockDisconnectSleepsChange,
                        onClosedLidPowerSleepsChange = onClosedLidPowerSleepsChange,
                        onOpenExternalUrlRequested = onOpenExternalUrlRequested,
                        onOpenHelperBatteryOptimizationRequested =
                            onOpenHelperBatteryOptimizationRequested,
                        onOpenHelperWifiControlSettingsRequested =
                            onOpenHelperWifiControlSettingsRequested,
                        onOpenRaOfflineProxySettingsRequested =
                            onOpenRaOfflineProxySettingsRequested,
                        onRequestRaOfflineProxyControlPermissionRequested =
                            onRequestRaOfflineProxyControlPermissionRequested,
                        onRestoreSyncthingRequested = onRestoreSyncthingRequested,
                        onShowSyncthingTargetDialog = { showTargetDialog = true },
                        onNavigateToAbout = { target -> navigateToAbout(target) },
                        onFinishSetupRequested = onFinishSetupRequested,
                        onFinishAppRequested = onFinishAppRequested
                    )

                    AppSection.ADVANCED -> AdvancedSettingsPage(
                        batteryConditionEnabled = liveState.batteryConditionEnabled,
                        batteryBelowPercent = liveState.batteryBelowPercent,
                        notChargingOnly = liveState.notChargingOnly,
                        batterySaverMode = liveState.batterySaverMode,
                        scheduleEnabled = liveState.scheduleEnabled,
                        scheduleStartMinutes = liveState.scheduleStartMinutes,
                        scheduleEndMinutes = liveState.scheduleEndMinutes,
                        onBatteryConditionEnabledChange = onBatteryConditionEnabledChange,
                        onBatteryBelowPercentChange = onBatteryBelowPercentChange,
                        onNotChargingOnlyChange = onNotChargingOnlyChange,
                        onBatterySaverModeChange = {
                            onBatterySaverModeChange(it)
                            if (it != AppPreferences.BATTERY_SAVER_IGNORE) {
                                onManageBatterySaverChange(false)
                            }
                        },
                        onScheduleEnabledChange = onScheduleEnabledChange,
                        onPickScheduleStart = {
                            onShowTimePickerRequested(liveState.scheduleStartMinutes) { value ->
                                onScheduleStartMinutesChange(value)
                            }
                        },
                        onPickScheduleEnd = {
                            onShowTimePickerRequested(liveState.scheduleEndMinutes) { value ->
                                onScheduleEndMinutesChange(value)
                            }
                        }
                    )

                    AppSection.STATS -> BatteryStatsPage(stats = batteryStats)

                    AppSection.ACTIVITY_LOG -> ActivityLogPage(
                        context = context,
                        refreshToken = refreshToken + liveState.activityLogRefreshToken
                    )

                    AppSection.ABOUT -> AboutPage(
                        context = context,
                        backgroundReliability = liveState.currentBackgroundReliability,
                        automaticUpdateChecks = liveState.automaticUpdateChecks,
                        notificationsAllowed = environment.updateNotificationsAllowed,
                        onAutomaticUpdateChecksChange = { enabled ->
                            onAutomaticUpdateChecksChange(enabled)
                            UpdateCheckScheduler.sync(context)
                            if (enabled) {
                                UpdateChecker.checkOnForegroundAsync(context, notify = true)
                            }
                            onRefreshRequested()
                        },
                        onRequestNotificationPermission =
                            onRequestUpdateNotificationPermissionRequested,
                        onOpenExternalUrl = onOpenExternalUrlRequested,
                        onOpenAppInfo = onOpenAppInfoRequested,
                        onOpenBatteryOptimization = onOpenBatteryOptimizationRequested,
                        onOpenUnusedAppRestrictions = onOpenUnusedAppRestrictionsRequested,
                        onInstallVerifiedUpdate = onInstallVerifiedUpdateRequested,
                        installerReturnToken = liveState.installerReturnToken,
                        onUpdateStateChanged = onRefreshRequested,
                        showCompatibilityHelper = !directRadioControlAvailable,
                        scrollTarget = aboutScrollTarget,
                        scrollRequestId = aboutScrollRequestId,
                        onScrollTargetConsumed = { aboutScrollTarget = null }
                    )
                }
            }
                }
            }
        }
    }

/**
 * Returns [value], except while [hold] is true, when it keeps returning the
 * value observed when the hold began. Used to defer live-poll updates until
 * a scroll gesture settles.
 */
@Composable
private fun <T> rememberHeldWhile(value: T, hold: Boolean): T {
    val held = remember { arrayOfNulls<Any?>(1).also { it[0] = value } }
    if (!hold) held[0] = value
    @Suppress("UNCHECKED_CAST")
    return held[0] as T
}
