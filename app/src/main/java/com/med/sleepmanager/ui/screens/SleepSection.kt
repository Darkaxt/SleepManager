package com.med.sleepmanager.ui.screens

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.med.sleepmanager.R
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.ui.components.AttentionCard
import com.med.sleepmanager.ui.components.ClamshellOptionsCard
import com.med.sleepmanager.ui.components.QuietButton
import com.med.sleepmanager.ui.components.fadingEdges
import com.med.sleepmanager.ui.controller.FocusMemory
import com.med.sleepmanager.ui.controller.controllerScroll
import com.med.sleepmanager.ui.controller.onFocusEnter
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.SleepManagerUiState

/** On a wide screen, the Sleep page shows its list and the open category together. */
internal class SleepPanes {
    var sideBySide = false
    var shown: SleepCategory? = null
    var inOptions = false
    var visits = 0
}

internal class SleepSectionConfig(
    val batterySaverSupported: Boolean,
    val batterySaverNeedsSetup: Boolean,
    val chargingSeparationSupported: Boolean,
    val statusBarFixSupported: Boolean,
    val lidExpected: Boolean,
    val recommendedOn: Boolean
) {
    val batterySaverShown: Boolean
        get() = batterySaverSupported || batterySaverNeedsSetup
}

internal class SleepSectionCallbacks(
    val onOpenCategory: (SleepCategory) -> Unit,
    val onCloseCategory: () -> Unit,
    val onOpenSubPage: (SubPage) -> Unit,
    val onApplyRecommended: () -> Unit,
    val onRefreshRequested: () -> Unit,
    val onServiceRefreshRequested: () -> Unit,
    val onLocalRevisionChanged: () -> Unit,
    val onManageWifiChange: (Boolean) -> Unit,
    val onManageBluetoothChange: (Boolean) -> Unit,
    val onManageBatterySaverChange: (Boolean) -> Unit,
    val onChangeBatterySaver: (Boolean) -> Unit,
    val onPauseGameChange: (Boolean) -> Unit,
    val onRestoreFullScreenChange: (Boolean) -> Unit,
    val onManageSyncthingChange: (Boolean) -> Unit,
    val onManageTailscaleChange: (Boolean) -> Unit,
    val onManageRaOfflineProxyChange: (Boolean) -> Unit,
    val onWaitForSlotChange: (Boolean) -> Unit,
    val onOpenRaOfflineProxySettingsRequested: () -> Unit,
    val onRequestRaOfflineProxyControlPermissionRequested: () -> Unit,
    val onRestoreSyncthingRequested: () -> Unit,
    val onSelectSyncthing: (SyncthingController.Target) -> Unit,
    val onClosedLidProtectionChangeRequested: (Boolean) -> Unit,
    val onChargingSeparationWithLidChange: (Boolean) -> Unit,
    val onDockDisconnectSleepsChange: (Boolean) -> Unit,
    val onClosedLidPowerSleepsChange: (Boolean) -> Unit,
    val onOpenSystemSettingsRequested: () -> Unit,
    val onSleepGraceChange: (Long) -> Unit,
    val onCustomDelayEnabledChange: (Boolean) -> Unit,
    val onCustomDelayChange: (Long) -> Unit,
    val onCanScheduleExactAlarmsRequested: () -> Boolean,
    val onRequestExactAlarmAccessRequested: () -> Unit,
    val onBatteryConditionEnabledChange: (Boolean) -> Unit,
    val onBatteryBelowPercentChange: (Int) -> Unit,
    val onNotChargingOnlyChange: (Boolean) -> Unit,
    val onBatterySaverModeChange: (String) -> Unit,
    val onScheduleEnabledChange: (Boolean) -> Unit,
    val onScheduleStartMinutesChange: (Int) -> Unit,
    val onScheduleEndMinutesChange: (Int) -> Unit
)

@Composable
internal fun ColumnScope.SleepSection(
    context: Context,
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    batteryDashboard: BatterySleepStore.Dashboard,
    config: SleepSectionConfig,
    openCategory: SleepCategory?,
    localRevision: Int,
    pageWidth: Dp,
    panes: SleepPanes,
    focusMemory: FocusMemory,
    categoryScroll: ScrollState,
    currentScrollState: ScrollState,
    optionsFocus: FocusRequester,
    callbacks: SleepSectionCallbacks
) {
    val categories = SleepCategory.available(environment, config.lidExpected)
    val opened = openCategory?.takeIf { it in categories }
    val twoPanes = pageWidth >= 620.dp
    SideEffect {
        panes.sideBySide = twoPanes
        panes.shown = opened ?: categories.first()
    }
    SleepSectionHeader(
        twoPanes = twoPanes,
        opened = opened,
        pageWidth = pageWidth,
        config = config,
        onApplyRecommended = callbacks.onApplyRecommended,
        onBackToCategories = callbacks.onCloseCategory
    )
    if (twoPanes) {
        val shown = opened ?: categories.first()
        SleepTwoPaneLayout(
            categories = categories,
            shown = shown,
            liveState = liveState,
            environment = environment,
            batterySaverShown = config.batterySaverShown,
            panes = panes,
            focusMemory = focusMemory,
            categoryScroll = categoryScroll,
            currentScrollState = currentScrollState,
            optionsFocus = optionsFocus,
            onSelectCategory = callbacks.onOpenCategory
        ) {
            SleepCategoryContent(
                category = shown,
                categories = categories,
                context = context,
                liveState = liveState,
                environment = environment,
                batteryDashboard = batteryDashboard,
                config = config,
                localRevision = localRevision,
                callbacks = callbacks
            )
        }
    } else {
        ScrollPage(currentScrollState) {
            if (opened == null) {
                SleepCategoryList(
                    categories = categories,
                    selected = null,
                    uiState = liveState,
                    environment = environment,
                    batterySaverShown = config.batterySaverShown,
                    onSelect = callbacks.onOpenCategory
                )
            } else {
                SleepCategoryContent(
                    category = opened,
                    categories = categories,
                    context = context,
                    liveState = liveState,
                    environment = environment,
                    batteryDashboard = batteryDashboard,
                    config = config,
                    localRevision = localRevision,
                    callbacks = callbacks
                )
            }
        }
    }
}

@Composable
private fun SleepSectionHeader(
    twoPanes: Boolean,
    opened: SleepCategory?,
    pageWidth: Dp,
    config: SleepSectionConfig,
    onApplyRecommended: () -> Unit,
    onBackToCategories: () -> Unit
) {
    PageHeader(
        if (!twoPanes && opened != null) {
            opened.title(config.batterySaverShown)
        } else {
            stringResource(R.string.sleep_page_title)
        }
    ) {
        if (twoPanes || opened == null) {
            QuietButton(
                stringResource(
                    when {
                        config.recommendedOn -> R.string.setup_recommended_on
                        pageWidth >= 480.dp -> R.string.setup_use_recommended
                        else -> R.string.setup_use_recommended_short
                    }
                ),
                onClick = onApplyRecommended,
                modifier = Modifier.testTag("sleep_use_recommended")
            )
        } else {
            QuietButton(
                stringResource(R.string.back_to_list),
                onClick = onBackToCategories,
                modifier = Modifier.testTag("back_to_categories")
            )
        }
    }
}

@Composable
private fun ColumnScope.SleepTwoPaneLayout(
    categories: List<SleepCategory>,
    shown: SleepCategory,
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    batterySaverShown: Boolean,
    panes: SleepPanes,
    focusMemory: FocusMemory,
    categoryScroll: ScrollState,
    currentScrollState: ScrollState,
    optionsFocus: FocusRequester,
    onSelectCategory: (SleepCategory) -> Unit,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            Modifier
                // From the options, back to the open category.
                .onFocusEnter(setOf(FocusDirection.Left)) {
                    focusMemory.request(shown.name)
                }
                .width(232.dp)
                .controllerScroll(categoryScroll)
                .fadingEdges(categoryScroll)
                .verticalScroll(categoryScroll)
                .padding(bottom = 12.dp)
        ) {
            SleepCategoryList(
                categories = categories,
                selected = shown,
                uiState = liveState,
                environment = environment,
                batterySaverShown = batterySaverShown,
                onSelect = onSelectCategory
            )
        }
        Column(
            Modifier
                .weight(1f)
                .testTag("main_list")
                .focusRequester(optionsFocus)
                .onFocusChanged { panes.inOptions = it.hasFocus }
                .focusGroup()
                .controllerScroll(currentScrollState)
                .fadingEdges(currentScrollState)
                .verticalScroll(currentScrollState)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SleepCategoryContent(
    category: SleepCategory,
    categories: List<SleepCategory>,
    context: Context,
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    batteryDashboard: BatterySleepStore.Dashboard,
    config: SleepSectionConfig,
    localRevision: Int,
    callbacks: SleepSectionCallbacks
) {
    // Reading the revision redraws options kept only in preferences.
    key(localRevision) {
        when (category) {
            SleepCategory.WIRELESS -> SleepWirelessCategory(liveState, environment, config, callbacks)
            SleepCategory.RUNNING_GAME ->
                SleepRunningGameCategory(context, liveState, environment, config, callbacks)
            SleepCategory.SAVE_SYNC, SleepCategory.INTEGRATIONS ->
                SleepIntegrationsCategory(category, categories, context, liveState, environment, callbacks)
            SleepCategory.LID -> SleepLidCategory(liveState, environment, config, callbacks)
            SleepCategory.CONDITIONS ->
                SleepConditionsCategory(liveState, batteryDashboard, callbacks)
        }
    }
}

@Composable
private fun SleepWirelessCategory(
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    config: SleepSectionConfig,
    callbacks: SleepSectionCallbacks
) {
    WirelessOptions(
        wifiReady = environment.wifiControlReady,
        bluetoothReady = environment.bluetoothControlReady,
        manageWifi = liveState.manageWifiEnabled,
        manageBluetooth = liveState.manageBluetoothEnabled,
        batterySaverSupported = config.batterySaverSupported,
        batterySaverNeedsSetup = config.batterySaverNeedsSetup,
        manageBatterySaver = liveState.manageBatterySaverEnabled,
        wifiOn = liveState.currentWifiState,
        bluetoothOn = liveState.currentBluetoothState,
        batterySaverOn = liveState.currentBatterySaverState,
        onWifiChange = callbacks.onManageWifiChange,
        onBluetoothChange = callbacks.onManageBluetoothChange,
        onBatterySaverChange = callbacks.onChangeBatterySaver,
        onSetUpBatterySaver = { callbacks.onOpenSubPage(SubPage.BATTERY_SAVER_SETUP) },
        onOpenDeviceCheck = { callbacks.onOpenSubPage(SubPage.DEVICE_CHECK) }
    )
}

@Composable
private fun SleepRunningGameCategory(
    context: Context,
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    config: SleepSectionConfig,
    callbacks: SleepSectionCallbacks
) {
    val cleaning = environment.backgroundCleaning
    RunningGameOptions(
        pauseSound = liveState.pauseGameEnabled,
        statusBarFixSupported = config.statusBarFixSupported,
        statusBarFix = liveState.restoreFullScreenEnabled,
        warnWhenBlocked = AppPreferences.warnWhenSleepIsBlocked(context),
        cleanerActive = cleaning?.enabled == true && !cleaning.closesOpenApp,
        protectFromCleaner = AppPreferences.protectOpenAppFromCleaning(context),
        appsToClose =
            (
                AppPreferences.closeAppsDuringSleep(context) -
                    environment.missingAppsToClose
                ).size,
        onPauseSoundChange = callbacks.onPauseGameChange,
        onStatusBarFixChange = callbacks.onRestoreFullScreenChange,
        onWarnWhenBlockedChange = {
            AppPreferences.setWarnWhenSleepIsBlocked(context, it)
            callbacks.onLocalRevisionChanged()
        },
        onProtectFromCleanerChange = {
            AppPreferences.setProtectOpenAppFromCleaning(context, it)
            callbacks.onLocalRevisionChanged()
        },
        onChooseApps = { callbacks.onOpenSubPage(SubPage.CLOSE_APPS) }
    )
}

@Composable
private fun SleepIntegrationsCategory(
    category: SleepCategory,
    categories: List<SleepCategory>,
    context: Context,
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    callbacks: SleepSectionCallbacks
) {
    val syncShown = SleepCategory.SAVE_SYNC in categories
    IntegrationsCard(
        kinds =
            when {
                category == SleepCategory.SAVE_SYNC -> setOf(IntegrationKind.SAVE_SYNC)
                syncShown -> setOf(IntegrationKind.OTHER)
                else -> IntegrationKind.entries.toSet()
            },
        environment = environment,
        managerEnabled = liveState.managerEnabled,
        manageSyncthing = liveState.manageSyncthingEnabled,
        manageTailscale = liveState.manageTailscaleEnabled,
        manageRaOfflineProxy = liveState.manageRaOfflineProxyEnabled,
        waitForSlot = liveState.waitForSlotEnabled,
        syncthingState = liveState.currentSyncthingState,
        tailscaleConnected = liveState.currentTailscaleConnected,
        raOfflineProxyStatus = liveState.currentRaOfflineProxyStatus,
        raOfflineProxyStatusProbeComplete = liveState.raOfflineProxyStatusProbeComplete,
        context = context,
        onServiceRefreshRequested = callbacks.onServiceRefreshRequested,
        onManageSyncthingChange = callbacks.onManageSyncthingChange,
        onManageTailscaleChange = callbacks.onManageTailscaleChange,
        onManageRaOfflineProxyChange = callbacks.onManageRaOfflineProxyChange,
        onWaitForSlotChange = callbacks.onWaitForSlotChange,
        onOpenRaOfflineProxySettingsRequested = callbacks.onOpenRaOfflineProxySettingsRequested,
        onRequestRaOfflineProxyControlPermissionRequested =
            callbacks.onRequestRaOfflineProxyControlPermissionRequested,
        onRestoreSyncthingRequested = callbacks.onRestoreSyncthingRequested,
        onSelectSyncthing = callbacks.onSelectSyncthing
    )
}

@Composable
private fun SleepLidCategory(
    liveState: SleepManagerUiState,
    environment: HomeEnvironment,
    config: SleepSectionConfig,
    callbacks: SleepSectionCallbacks
) {
    if (environment.closedLidProtectionSupported) {
        ClamshellOptionsCard(
            closedLidProtectionEnabled =
                liveState.closedLidProtectionEnabled && environment.closedLidAdminActive,
            chargingSeparationSupported = config.chargingSeparationSupported,
            chargingSeparationEnabled = liveState.chargingSeparationWithLidEnabled,
            sleepOnExternalDisplayDisconnect = liveState.dockDisconnectSleeps,
            powerButtonSleepSupported = environment.closedLidPowerSupported,
            powerButtonSleepsWithLidClosed = liveState.closedLidPowerSleeps,
            onClosedLidProtectionChange = {
                callbacks.onClosedLidProtectionChangeRequested(it)
                callbacks.onRefreshRequested()
            },
            onChargingSeparationChange = {
                callbacks.onChargingSeparationWithLidChange(it)
                callbacks.onServiceRefreshRequested()
            },
            onSleepOnExternalDisplayDisconnectChange = callbacks.onDockDisconnectSleepsChange,
            onPowerButtonSleepsWithLidClosedChange = callbacks.onClosedLidPowerSleepsChange
        )
    } else {
        AttentionCard(
            title = stringResource(R.string.clamshell_lid_sensor_unavailable),
            text = stringResource(R.string.check_lid_problem),
            onClick = callbacks.onOpenSystemSettingsRequested
        )
    }
}

@Composable
private fun SleepConditionsCategory(
    liveState: SleepManagerUiState,
    batteryDashboard: BatterySleepStore.Dashboard,
    callbacks: SleepSectionCallbacks
) {
    ConditionOptions(
        delayMs = liveState.sleepDelayMs,
        batteryConditionEnabled = liveState.batteryConditionEnabled,
        batteryBelowPercent = liveState.batteryBelowPercent,
        notChargingOnly = liveState.notChargingOnly,
        batterySaverMode = liveState.batterySaverMode,
        scheduleEnabled = liveState.scheduleEnabled,
        scheduleStartMinutes = liveState.scheduleStartMinutes,
        scheduleEndMinutes = liveState.scheduleEndMinutes,
        batteryPercent = batteryDashboard.currentPercent,
        power = batteryDashboard.currentPower,
        batterySaverOn = liveState.currentBatterySaverState,
        onDelayChange = { delay ->
            if (delay < SleepDelays.FIRST_ALARM_DELAY_MS) {
                callbacks.onCustomDelayEnabledChange(false)
                callbacks.onSleepGraceChange(delay)
            } else {
                callbacks.onCustomDelayChange(delay)
                if (callbacks.onCanScheduleExactAlarmsRequested()) {
                    callbacks.onCustomDelayEnabledChange(true)
                    callbacks.onSleepGraceChange(0L)
                } else {
                    callbacks.onRequestExactAlarmAccessRequested()
                }
            }
        },
        onBatteryConditionEnabledChange = callbacks.onBatteryConditionEnabledChange,
        onBatteryBelowPercentChange = callbacks.onBatteryBelowPercentChange,
        onNotChargingOnlyChange = callbacks.onNotChargingOnlyChange,
        onBatterySaverModeChange = {
            callbacks.onBatterySaverModeChange(it)
            if (it != AppPreferences.BATTERY_SAVER_IGNORE) {
                callbacks.onManageBatterySaverChange(false)
            }
        },
        onScheduleEnabledChange = callbacks.onScheduleEnabledChange,
        onScheduleStartChange = callbacks.onScheduleStartMinutesChange,
        onScheduleEndChange = callbacks.onScheduleEndMinutesChange
    )
}
