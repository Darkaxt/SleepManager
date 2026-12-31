package com.med.sleepmanager.ui.screens

import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.med.sleepmanager.R
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.BatterySleepStore
import com.med.sleepmanager.data.DiagnosticsStateStore
import com.med.sleepmanager.data.PendingRestoreState
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.device.BackgroundCleaning
import com.med.sleepmanager.device.BatterySaverSetup
import com.med.sleepmanager.integration.HelperController
import com.med.sleepmanager.integration.SyncthingController
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.rules.DeviceCheckId
import com.med.sleepmanager.rules.DeviceCheckRules
import com.med.sleepmanager.rules.FirmwareScriptPage
import com.med.sleepmanager.rules.FullScreenRules
import com.med.sleepmanager.rules.SleepReportRules
import com.med.sleepmanager.ui.AppSection
import com.med.sleepmanager.ui.components.AppMessageHost
import com.med.sleepmanager.ui.components.AttentionCard
import com.med.sleepmanager.ui.components.BottomNavigation
import com.med.sleepmanager.ui.components.ClamshellOptionsCard
import com.med.sleepmanager.ui.components.ControllerHints
import com.med.sleepmanager.ui.components.LocalPageScroll
import com.med.sleepmanager.ui.components.PageScroll
import com.med.sleepmanager.ui.components.LocalAppMessages
import com.med.sleepmanager.ui.components.QuietButton
import com.med.sleepmanager.ui.components.SideNavigation
import com.med.sleepmanager.ui.components.sideNavigationWidth
import com.med.sleepmanager.ui.components.fadingEdges
import com.med.sleepmanager.ui.controller.ControllerHint
import com.med.sleepmanager.ui.controller.FocusMemory
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.controller.LocalFocusMemory
import com.med.sleepmanager.ui.controller.LocalFocusSettled
import com.med.sleepmanager.ui.controller.LocalOnPage
import com.med.sleepmanager.ui.controller.controllerScroll
import com.med.sleepmanager.ui.controller.focusRing
import com.med.sleepmanager.ui.controller.hintWhileFocused
import com.med.sleepmanager.ui.controller.notEnteredSideways
import com.med.sleepmanager.ui.controller.onFocusEnter
import com.med.sleepmanager.ui.controller.returnsToPage
import com.med.sleepmanager.ui.feedbackChange
import com.med.sleepmanager.ui.state.HomeEnvironment
import com.med.sleepmanager.ui.state.SleepManagerUiState
import com.med.sleepmanager.ui.state.UpdateFlow
import com.med.sleepmanager.ui.titleRes
import com.med.sleepmanager.update.UpdateCheckScheduler
import com.med.sleepmanager.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** On a wide screen, the Sleep page shows its list and the open category together. */
private class SleepPanes {
    var sideBySide = false
    var shown: SleepCategory? = null
    var inOptions = false
    var visits = 0
}

/** Pages opened from another page; B or Back returns to it. */
internal enum class SubPage { DEVICE_CHECK, INSTALL_HELPER, BATTERY_SAVER_SETUP, CLOSE_APPS, SETTINGS }

private val isExpectedThorClamshell: Boolean by lazy {
    Build.MODEL.contains("thor", ignoreCase = true) ||
        (
            Build.MANUFACTURER.contains("ayn", ignoreCase = true) &&
                Build.DEVICE.contains("thor", ignoreCase = true)
            )
}

@Composable
internal fun SleepManagerScreen(
    uiState: SleepManagerUiState,
    context: Context,
    openUpdatesRequest: Int,
    useSystemColors: Boolean,
    onRefreshRequested: () -> Unit,
    onServiceRefreshRequested: () -> Unit,
    onManagerEnabledChange: (Boolean) -> Unit,
    onManageWifiChange: (Boolean) -> Unit,
    onManageBluetoothChange: (Boolean) -> Unit,
    onManageBatterySaverChange: (Boolean) -> Unit,
    onPauseGameChange: (Boolean) -> Unit,
    onRestoreFullScreenChange: (Boolean) -> Unit,
    onChargingSeparationWithLidChange: (Boolean) -> Unit,
    onManageSyncthingChange: (Boolean) -> Unit,
    onManageTailscaleChange: (Boolean) -> Unit,
    onManageRaOfflineProxyChange: (Boolean) -> Unit,
    onWaitForSlotChange: (Boolean) -> Unit,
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
    onSetupFinished: () -> Unit,
    onClosedLidProtectionChangeRequested: (Boolean) -> Unit,
    onDockDisconnectSleepsChange: (Boolean) -> Unit,
    onClosedLidPowerSleepsChange: (Boolean) -> Unit,
    onCopyDiagnosticsRequested: () -> Unit,
    onOpenExternalUrlRequested: (String) -> Unit,
    onOpenAppInfoRequested: () -> Unit,
    onOpenBatteryOptimizationRequested: () -> Unit,
    onOpenSystemSettingsRequested: () -> Unit,
    onOpenBatterySaverSetupRequested: (FirmwareScriptPage) -> Unit,
    onHideFromRecentsChange: (Boolean) -> Unit,
    onOpenHelperBatteryOptimizationRequested: () -> Unit,
    onOpenHelperWifiControlSettingsRequested: () -> Unit,
    onOpenRaOfflineProxySettingsRequested: () -> Unit,
    onRequestRaOfflineProxyControlPermissionRequested: () -> Unit,
    onOpenUnusedAppRestrictionsRequested: () -> Unit,
    onRequestUpdateNotificationPermissionRequested: () -> Unit,
    onInstallVerifiedUpdateRequested: (String) -> Unit,
    onCanScheduleExactAlarmsRequested: () -> Boolean,
    onRequestExactAlarmAccessRequested: () -> Unit,
    onRestoreSyncthingRequested: () -> Unit,
    onUseSystemColorsChanged: (Boolean) -> Unit
) {
    val controller = LocalController.current
    val messages = LocalAppMessages.current
    var currentSection by rememberSaveable {
        mutableStateOf(if (openUpdatesRequest > 0) AppSection.ABOUT else AppSection.HOME)
    }
    var subPage by rememberSaveable { mutableStateOf<SubPage?>(null) }
    var openCategory by rememberSaveable { mutableStateOf<SleepCategory?>(null) }
    var scrollToUpdates by remember { mutableStateOf(openUpdatesRequest > 0) }
    var answeredUpdatesRequest by remember { mutableIntStateOf(openUpdatesRequest) }
    // Options that are only read here and by the service.
    var localRevision by remember { mutableIntStateOf(0) }

    val scrollStates = AppSection.entries.associateWith { rememberScrollState() }
    val categoryScroll = rememberScrollState()
    // Every category opens at its top, and the list stays where it was.
    val optionsScroll = rememberSaveable(openCategory, saver = ScrollState.Saver) { ScrollState(0) }
    // Every inner page opens at its top.
    val subPageScroll = rememberSaveable(subPage, saver = ScrollState.Saver) { ScrollState(0) }
    val currentScrollState =
        if (currentSection == AppSection.SLEEP && openCategory != null) {
            optionsScroll
        } else {
            scrollStates.getValue(currentSection)
        }

    // While a finger or fling is moving the page, keep showing the values
    // from when the gesture started; the 3-second live poll is applied as
    // soon as scrolling settles, so no card recomposes mid-swipe.
    val liveState = rememberHeldWhile(
        value = uiState,
        hold = currentScrollState.isScrollInProgress
    )

    // Normally provided by the live-refresh worker. The synchronous read
    // only covers the very first frame, before that worker has answered.
    val environment = liveState.homeEnvironment
        ?: remember { HomeEnvironment.read(context) }
    val batteryDashboard = liveState.liveBatteryDashboard
        ?: remember { BatterySleepStore.dashboard(context) }
    val batteryStats = liveState.liveBatteryStats
        ?: remember { BatterySleepStore.stats(context) }

    val managerEnabled = liveState.managerEnabled
    val capabilities = liveState.currentDeviceControlCapabilities
    val batterySaverSupported = capabilities?.batterySaverControl == true
    val batterySaverNeedsSetup = capabilities?.batterySaverNeedsSetup == true
    val batterySaverShown = batterySaverSupported || batterySaverNeedsSetup
    val chargingSeparationSupported =
        environment.closedLidProtectionSupported && capabilities?.chargingSeparationControl == true
    val statusBarFixSupported =
        environment.directRadioAvailable && FullScreenRules.isAffectedModel(Build.MODEL)
    val checkItems =
        deviceCheckItems(
            environment = environment,
            reliability = liveState.currentBackgroundReliability,
            usesExactAlarms = liveState.customDelayEnabled,
            lidExpected = isExpectedThorClamshell
        )

    val focusMemory = remember { FocusMemory() }
    val panes = remember { SleepPanes() }
    var paneVisits by remember { mutableIntStateOf(0) }

    fun here(): Any = Triple(currentSection, subPage, openCategory)

    fun goTo(section: AppSection) {
        subPage = null
        openCategory = null
        currentSection = section
    }

    /** From the menu: B then leads to the top of Home, not to an older link. */
    fun showSection(section: AppSection) {
        focusMemory.forgetAll()
        goTo(section)
    }

    LaunchedEffect(openUpdatesRequest) {
        if (openUpdatesRequest != answeredUpdatesRequest) {
            answeredUpdatesRequest = openUpdatesRequest
            showSection(AppSection.ABOUT)
            scrollToUpdates = true
        }
    }

    /** From a link on a page: B leads back to that link. */
    fun followTo(section: AppSection) {
        focusMemory.leave(here())
        goTo(section)
    }

    fun open(page: SubPage) {
        focusMemory.leave(here())
        subPage = page
    }

    fun open(category: SleepCategory) {
        // Next to its options, the list is reached with left. A place kept for
        // later would bring the focus back to the list when the category opens.
        if (!panes.sideBySide) focusMemory.leave(here())
        openCategory = category
        paneVisits++
    }

    val installUpdate by rememberUpdatedState(onInstallVerifiedUpdateRequested)
    val refresh by rememberUpdatedState(onRefreshRequested)
    val updateScope = rememberCoroutineScope()
    val updateFlow = remember {
        UpdateFlow(
            context = context,
            scope = updateScope,
            onInstall = { installUpdate(it) },
            onInstalled = messages::show,
            onChanged = { refresh() }
        )
    }
    val firstInstallerReturn = remember { liveState.installerReturnToken }
    LaunchedEffect(liveState.installerReturnToken) {
        if (liveState.installerReturnToken != firstInstallerReturn) updateFlow.onInstallerReturn()
    }

    fun changeAutomaticUpdateChecks(enabled: Boolean) {
        onAutomaticUpdateChecksChange(enabled)
        UpdateCheckScheduler.sync(context)
        if (enabled) UpdateChecker.checkOnForegroundAsync(context, notify = true)
        onRefreshRequested()
    }

    fun changeBatterySaver(enabled: Boolean) {
        onManageBatterySaverChange(enabled)
        if (enabled) onBatterySaverModeChange(AppPreferences.BATTERY_SAVER_IGNORE)
        onServiceRefreshRequested()
    }

    fun applyRecommended() {
        onManageWifiChange(true)
        onManageBluetoothChange(true)
        if (batterySaverSupported) changeBatterySaver(true)
        if (environment.directRadioAvailable) onPauseGameChange(true)
        if (statusBarFixSupported) onRestoreFullScreenChange(true)
    }

    val recommendedOn =
        liveState.manageWifiEnabled &&
            liveState.manageBluetoothEnabled &&
            (!batterySaverSupported || liveState.manageBatterySaverEnabled) &&
            (!environment.directRadioAvailable || liveState.pauseGameEnabled) &&
            (!statusBarFixSupported || liveState.restoreFullScreenEnabled)

    fun fix(id: DeviceCheckId) {
        when (id) {
            DeviceCheckId.BATTERY -> onOpenBatteryOptimizationRequested()
            DeviceCheckId.NOTIFICATIONS -> onRequestUpdateNotificationPermissionRequested()
            DeviceCheckId.EXACT_ALARMS -> onRequestExactAlarmAccessRequested()
            DeviceCheckId.UNUSED_APP_RESTRICTIONS -> onOpenUnusedAppRestrictionsRequested()
            DeviceCheckId.HELPER -> open(SubPage.INSTALL_HELPER)
            DeviceCheckId.HELPER_BACKGROUND -> onOpenHelperBatteryOptimizationRequested()
            DeviceCheckId.HELPER_WIFI -> onOpenHelperWifiControlSettingsRequested()
            DeviceCheckId.CLEANER -> {
                val done = BackgroundCleaning.protectSelf(context)
                messages.show(
                    context.getString(if (done) R.string.check_cleaner_done else R.string.check_cleaner_failed)
                )
                onRefreshRequested()
            }
            DeviceCheckId.DURASPEED, DeviceCheckId.LID_SENSOR -> onOpenSystemSettingsRequested()
            DeviceCheckId.SYSTEM_ACCESS -> Unit
        }
    }

    fun selectSyncthing(target: SyncthingController.Target) {
        val previous = SyncthingController.selectedTarget(context)?.packageName
        if (previous == target.packageName) return

        // The version that is no longer managed must not stay stopped.
        if (managerEnabled && liveState.manageSyncthingEnabled && previous != null) {
            val change = SleepCycleStore.connectorChange(context, SyncthingConnector.id)
            if (SyncthingConnector.restoreTargetPackage(change?.restoreToken) == previous) {
                onRestoreSyncthingRequested()
                SleepCycleStore.completeIfRestored(context)
            }
        }
        SyncthingController.select(context, target.packageName)
        onRefreshRequested()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
    Box(Modifier.fillMaxSize()) {
        val wideWindow = LocalConfiguration.current.screenWidthDp >= 600
        AppMessageHost(
            Modifier
                .align(Alignment.BottomCenter)
                .zIndex(1f)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                // Centered on the page, above the controller hints or the bottom menu.
                .padding(
                    start = if (wideWindow && environment.setupComplete) sideNavigationWidth() else 0.dp,
                    bottom = if (wideWindow) 40.dp else 72.dp
                )
        )
        if (!environment.setupComplete) {
            SetupScreen(
                options = recommendedOptions(environment, batterySaverSupported, statusBarFixSupported),
                onUseRecommended = {
                    applyRecommended()
                    onManagerEnabledChange(true)
                    subPage = SubPage.DEVICE_CHECK
                    onSetupFinished()
                },
                onChooseMyself = {
                    onManagerEnabledChange(true)
                    currentSection = AppSection.SLEEP
                    onSetupFinished()
                }
            )
            return@Box
        }

        BackHandler(enabled = subPage != null || openCategory != null || currentSection != AppSection.HOME) {
            when {
                subPage == SubPage.INSTALL_HELPER -> subPage = SubPage.DEVICE_CHECK
                subPage != null -> subPage = null
                // Next to its list, a category is left before the page is.
                currentSection == AppSection.SLEEP && controller.active && panes.inOptions &&
                    focusMemory.request(panes.shown?.name) -> Unit
                openCategory != null && !panes.sideBySide -> openCategory = null
                else -> goTo(AppSection.HOME)
            }
        }

        DisposableEffect(controller) {
            controller.onPageShift = { shift ->
                val sections = AppSection.entries
                showSection(
                    sections[Math.floorMod(sections.indexOf(currentSection) + shift, sections.size)]
                )
            }
            onDispose { controller.onPageShift = null }
        }

        val pageFocus = remember { FocusRequester() }
        val optionsFocus = remember { FocusRequester() }
        val inputMode = LocalInputModeManager.current
        // When a page leaves, Android gives its focus to the first element it
        // finds. The menu stays out of that until the new page has the focus.
        val place = Triple(here(), paneVisits, controller.active)
        var focusedPlace by remember { mutableStateOf<Any?>(null) }
        val focusSettled = focusedPlace == place
        LaunchedEffect(place) {
            val opener = focusMemory.openerIn(here())
            val entersOptions = panes.sideBySide && panes.visits != paneVisits
            panes.visits = paneVisits
            if (controller.active) {
                awaitFrame()
                inputMode.requestInputMode(InputMode.Keyboard)
                focusMemory.recording = true
                if (entersOptions && currentScrollState.value > 0) {
                    currentScrollState.scrollTo(0)
                    awaitFrame()
                }
                // Device check opens on what has to be fixed.
                val start =
                    opener ?: when (subPage) {
                        SubPage.DEVICE_CHECK -> DeviceCheckRules.firstProblem(checkItems)?.name
                        SubPage.INSTALL_HELPER, SubPage.BATTERY_SAVER_SETUP -> STEPS_ACTION
                        else -> null
                    }
                if (!focusMemory.request(start)) {
                    focusMemory.current = null
                    runCatching { (if (entersOptions) optionsFocus else pageFocus).requestFocus() }
                }
            }
            focusedPlace = place
        }
        SideEffect { focusMemory.recording = focusSettled }

        // A button that goes away takes the focus with it. The page takes it
        // back, or the next press would start from the menu.
        val focusScope = rememberCoroutineScope()
        val anyFocus = remember { booleanArrayOf(false) }
        val settled by rememberUpdatedState(focusSettled)
        fun keepFocusOnPage(onlyIfLost: Boolean = true) {
            focusScope.launch {
                awaitFrame()
                if (!controller.active || !settled) return@launch
                // On its way from the page to the menu, the focus is nowhere for
                // a moment. By now it has arrived, and stays where it is.
                if (onlyIfLost && anyFocus[0]) return@launch
                inputMode.requestInputMode(InputMode.Keyboard)
                if (!controller.returnToPage() && !focusMemory.request(focusMemory.current)) {
                    runCatching { pageFocus.requestFocus() }
                }
            }
        }
        DisposableEffect(controller) {
            controller.onStrayFocus = { keepFocusOnPage(onlyIfLost = false) }
            onDispose { controller.onStrayFocus = null }
        }
        val enterPage = { runCatching { pageFocus.requestFocus() }.getOrDefault(false) }
        val windowFocused = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(windowFocused) {
            awaitFrame()
            if (windowFocused && !anyFocus[0]) keepFocusOnPage()
        }

        // The Helper page has done its job once the Helper is there.
        LaunchedEffect(environment.helperInstalled) {
            if (environment.helperInstalled && subPage == SubPage.INSTALL_HELPER) {
                subPage = SubPage.DEVICE_CHECK
            }
        }

        // However the setup page is left, its file does not stay in Downloads.
        var settingUpBatterySaver by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(subPage) {
            val settingUp = subPage == SubPage.BATTERY_SAVER_SETUP
            if (settingUpBatterySaver && !settingUp) {
                withContext(Dispatchers.IO) { BatterySaverSetup.deleteScript(context) }
            }
            settingUpBatterySaver = settingUp
        }

        CompositionLocalProvider(
            LocalFocusSettled provides focusSettled,
            LocalFocusMemory provides focusMemory
        ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .onFocusChanged {
                    val lost = anyFocus[0] && !it.hasFocus
                    anyFocus[0] = it.hasFocus
                    if (lost) keepFocusOnPage()
                }
        ) {
            // The page backgrounds go behind the system bars, the content does not.
            val insets = WindowInsets.safeDrawing.asPaddingValues()
            val direction = LocalLayoutDirection.current
            val safeWidth =
                maxWidth - insets.calculateStartPadding(direction) - insets.calculateEndPadding(direction)
            val sideMenu = safeWidth >= 600.dp
            val pageWidth = if (sideMenu) safeWidth - sideNavigationWidth() else safeWidth
            val screenHeight =
                maxHeight - insets.calculateTopPadding() - insets.calculateBottomPadding()
            val pageInsets =
                WindowInsets.safeDrawing.only(
                    if (sideMenu) {
                        WindowInsetsSides.End + WindowInsetsSides.Vertical
                    } else {
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                    }
                )

            val page: @Composable (Modifier) -> Unit = { modifier ->
                Column(
                    modifier = modifier
                        .windowInsetsPadding(pageInsets)
                        .padding(horizontal = if (sideMenu) 20.dp else 14.dp)
                        .focusRequester(pageFocus)
                        .focusGroup()
                ) {
                    val lastSession = batteryStats.sessionToShow
                    val blocker =
                        remember(
                            lastSession,
                            localRevision,
                            liveState.pauseGameEnabled,
                            environment.directRadioAvailable
                        ) {
                            blockerOf(context, lastSession, liveState.pauseGameEnabled, environment)
                        }
                    when (subPage) {
                        SubPage.DEVICE_CHECK -> {
                            val doneFocus = remember { FocusRequester() }
                            // The button that was just used is gone: on to the next one.
                            LaunchedEffect(checkItems) {
                                val next =
                                    DeviceCheckRules.nextAfterFix(checkItems, focusMemory.current)
                                if (controller.active && next != null) {
                                    repeat(2) { awaitFrame() }
                                    inputMode.requestInputMode(InputMode.Keyboard)
                                    focusMemory.request(next.name)
                                }
                            }
                            PageHeader(deviceCheckTitle(checkItems)) {
                                QuietButton(
                                    stringResource(R.string.done),
                                    onClick = { subPage = null },
                                    modifier = Modifier.focusRequester(doneFocus).testTag("device_check_done")
                                )
                            }
                            ScrollPage(subPageScroll) {
                                DeviceCheckPage(
                                    items = checkItems,
                                    sideBySide = pageWidth >= 680.dp,
                                    header = doneFocus,
                                    onFix = ::fix
                                )
                            }
                        }

                        SubPage.INSTALL_HELPER -> {
                            PageHeader(stringResource(R.string.helper_install_title)) {}
                            HelperInstallPage(
                                scroll = subPageScroll,
                                installerReturnToken = liveState.installerReturnToken,
                                onLater = { open(SubPage.DEVICE_CHECK) },
                                onInstallVerified = onInstallVerifiedUpdateRequested,
                                onStateChanged = onRefreshRequested
                            )
                        }

                        SubPage.BATTERY_SAVER_SETUP -> {
                            PageHeader(stringResource(R.string.battery_saver_setup_title)) {}
                            capabilities?.batterySaverSetupPage?.let { firmwarePage ->
                                BatterySaverSetupPage(
                                    page = firmwarePage,
                                    scroll = subPageScroll,
                                    onOpenFirmwarePage = { onOpenBatterySaverSetupRequested(firmwarePage) },
                                    onReady = {
                                        changeBatterySaver(true)
                                        messages.show(context.getString(R.string.battery_saver_setup_done))
                                        subPage = null
                                    },
                                    onLater = { subPage = null }
                                )
                            }
                        }

                        SubPage.SETTINGS -> {
                            PageHeader(stringResource(R.string.settings)) {
                                QuietButton(
                                    stringResource(R.string.done),
                                    onClick = { subPage = null },
                                    modifier = Modifier.testTag("settings_done")
                                )
                            }
                            ScrollPage(subPageScroll) {
                                SettingsPage(
                                    context = context,
                                    automaticUpdateChecks = liveState.automaticUpdateChecks,
                                    useSystemColors = useSystemColors,
                                    onAutomaticUpdateChecksChange = ::changeAutomaticUpdateChecks,
                                    onUseSystemColorsChange = onUseSystemColorsChanged,
                                    onHideFromRecentsChange = onHideFromRecentsChange,
                                    onOpenAppInfo = onOpenAppInfoRequested
                                )
                            }
                        }

                        SubPage.CLOSE_APPS -> {
                            PageHeader(stringResource(R.string.close_apps)) {
                                QuietButton(
                                    stringResource(R.string.done),
                                    onClick = { subPage = null }
                                )
                            }
                            CloseAppsPage(
                                context = context,
                                onChanged = { localRevision++ },
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }

                        null -> when (currentSection) {
                            AppSection.HOME -> {
                                PageHeader(homeTitle(liveState, blocker, environment)) {
                                    MasterSwitch(managerEnabled, pageWidth >= 560.dp) {
                                        onManagerEnabledChange(it)
                                        onRefreshRequested()
                                    }
                                }
                                ScrollPage(currentScrollState) { height ->
                                    HomePage(
                                        uiState = liveState,
                                        environment = environment,
                                        lastSession = lastSession,
                                        blocker = blocker,
                                        batterySaverSupported = batterySaverSupported,
                                        problems = DeviceCheckRules.problems(checkItems),
                                        layout =
                                            when {
                                                pageWidth >= 640.dp -> HomeLayout.WIDE
                                                screenHeight >= 700.dp -> HomeLayout.TALL
                                                else -> HomeLayout.SHORT
                                            },
                                        availableHeight = height,
                                        onWirelessChange = {
                                            onManageWifiChange(it)
                                            onManageBluetoothChange(it)
                                        },
                                        onBatterySaverChange = ::changeBatterySaver,
                                        onPauseGameChange = onPauseGameChange,
                                        onOpenSleepOptions = { followTo(AppSection.SLEEP) },
                                        onOpenStats = { followTo(AppSection.STATS) },
                                        onOpenDeviceCheck = { open(SubPage.DEVICE_CHECK) },
                                        updateFlow = updateFlow,
                                        onOpenUrl = onOpenExternalUrlRequested,
                                        onForgetPendingRestore = {
                                            HelperController.forgetPendingState(context)
                                            PendingRestoreState.forgetSleepCycle(context)
                                            DiagnosticsStateStore.recordEvent(
                                                context,
                                                "Recovery → pending restore forgotten"
                                            )
                                            onRefreshRequested()
                                        },
                                        onCloseBlocker = {
                                            blocker?.let {
                                                if (it.pausingMayHelp) {
                                                    onPauseGameChange(true)
                                                } else {
                                                    AppPreferences.setCloseAppDuringSleep(
                                                        context,
                                                        it.packageName,
                                                        true
                                                    )
                                                }
                                            }
                                            localRevision++
                                        },
                                        onKeepBlocker = {
                                            blocker?.let {
                                                AppPreferences.allowAppToBlockSleep(context, it.packageName)
                                            }
                                            localRevision++
                                        }
                                    )
                                }
                            }

                            AppSection.SLEEP -> {
                                val categories =
                                    SleepCategory.available(environment, isExpectedThorClamshell)
                                val content: @Composable (SleepCategory) -> Unit = { category ->
                                    // Reading the revision redraws options kept only in preferences.
                                    key(localRevision) {
                                    when (category) {
                                        SleepCategory.WIRELESS -> WirelessOptions(
                                            wifiReady = environment.wifiControlReady,
                                            bluetoothReady = environment.bluetoothControlReady,
                                            manageWifi = liveState.manageWifiEnabled,
                                            manageBluetooth = liveState.manageBluetoothEnabled,
                                            batterySaverSupported = batterySaverSupported,
                                            batterySaverNeedsSetup = batterySaverNeedsSetup,
                                            manageBatterySaver = liveState.manageBatterySaverEnabled,
                                            wifiOn = liveState.currentWifiState,
                                            bluetoothOn = liveState.currentBluetoothState,
                                            batterySaverOn = liveState.currentBatterySaverState,
                                            onWifiChange = onManageWifiChange,
                                            onBluetoothChange = onManageBluetoothChange,
                                            onBatterySaverChange = ::changeBatterySaver,
                                            onSetUpBatterySaver = { open(SubPage.BATTERY_SAVER_SETUP) },
                                            onOpenDeviceCheck = { open(SubPage.DEVICE_CHECK) }
                                        )

                                        SleepCategory.RUNNING_GAME -> {
                                            val cleaning = environment.backgroundCleaning
                                            RunningGameOptions(
                                                pauseSound = liveState.pauseGameEnabled,
                                                statusBarFixSupported = statusBarFixSupported,
                                                statusBarFix = liveState.restoreFullScreenEnabled,
                                                warnWhenBlocked = AppPreferences.warnWhenSleepIsBlocked(context),
                                                cleanerActive =
                                                    cleaning?.enabled == true && !cleaning.closesOpenApp,
                                                protectFromCleaner =
                                                    AppPreferences.protectOpenAppFromCleaning(context),
                                                appsToClose =
                                                    (
                                                        AppPreferences.closeAppsDuringSleep(context) -
                                                            environment.missingAppsToClose
                                                    ).size,
                                                onPauseSoundChange = onPauseGameChange,
                                                onStatusBarFixChange = onRestoreFullScreenChange,
                                                onWarnWhenBlockedChange = {
                                                    AppPreferences.setWarnWhenSleepIsBlocked(context, it)
                                                    localRevision++
                                                },
                                                onProtectFromCleanerChange = {
                                                    AppPreferences.setProtectOpenAppFromCleaning(context, it)
                                                    localRevision++
                                                },
                                                onChooseApps = { open(SubPage.CLOSE_APPS) }
                                            )
                                        }

                                        SleepCategory.SAVE_SYNC, SleepCategory.INTEGRATIONS -> {
                                            val syncShown = SleepCategory.SAVE_SYNC in categories
                                            IntegrationsCard(
                                                kinds =
                                                    when {
                                                        category == SleepCategory.SAVE_SYNC ->
                                                            setOf(IntegrationKind.SAVE_SYNC)
                                                        syncShown -> setOf(IntegrationKind.OTHER)
                                                        else -> IntegrationKind.entries.toSet()
                                                    },
                                                environment = environment,
                                                managerEnabled = managerEnabled,
                                                manageSyncthing = liveState.manageSyncthingEnabled,
                                                manageTailscale = liveState.manageTailscaleEnabled,
                                                manageRaOfflineProxy = liveState.manageRaOfflineProxyEnabled,
                                                waitForSlot = liveState.waitForSlotEnabled,
                                                syncthingState = liveState.currentSyncthingState,
                                                tailscaleConnected = liveState.currentTailscaleConnected,
                                                raOfflineProxyStatus = liveState.currentRaOfflineProxyStatus,
                                                raOfflineProxyStatusProbeComplete =
                                                    liveState.raOfflineProxyStatusProbeComplete,
                                                context = context,
                                                onServiceRefreshRequested = onServiceRefreshRequested,
                                                onManageSyncthingChange = onManageSyncthingChange,
                                                onManageTailscaleChange = onManageTailscaleChange,
                                                onManageRaOfflineProxyChange = onManageRaOfflineProxyChange,
                                                onWaitForSlotChange = onWaitForSlotChange,
                                                onOpenRaOfflineProxySettingsRequested =
                                                    onOpenRaOfflineProxySettingsRequested,
                                                onRequestRaOfflineProxyControlPermissionRequested =
                                                    onRequestRaOfflineProxyControlPermissionRequested,
                                                onRestoreSyncthingRequested = onRestoreSyncthingRequested,
                                                onSelectSyncthing = ::selectSyncthing
                                            )
                                        }

                                        SleepCategory.LID ->
                                            if (environment.closedLidProtectionSupported) {
                                                ClamshellOptionsCard(
                                                    closedLidProtectionEnabled =
                                                        liveState.closedLidProtectionEnabled &&
                                                            environment.closedLidAdminActive,
                                                    chargingSeparationSupported = chargingSeparationSupported,
                                                    chargingSeparationEnabled =
                                                        liveState.chargingSeparationWithLidEnabled,
                                                    sleepOnExternalDisplayDisconnect =
                                                        liveState.dockDisconnectSleeps,
                                                    powerButtonSleepSupported =
                                                        environment.closedLidPowerSupported,
                                                    powerButtonSleepsWithLidClosed =
                                                        liveState.closedLidPowerSleeps,
                                                    onClosedLidProtectionChange = {
                                                        onClosedLidProtectionChangeRequested(it)
                                                        onRefreshRequested()
                                                    },
                                                    onChargingSeparationChange = {
                                                        onChargingSeparationWithLidChange(it)
                                                        onServiceRefreshRequested()
                                                    },
                                                    onSleepOnExternalDisplayDisconnectChange =
                                                        onDockDisconnectSleepsChange,
                                                    onPowerButtonSleepsWithLidClosedChange =
                                                        onClosedLidPowerSleepsChange
                                                )
                                            } else {
                                                AttentionCard(
                                                    title = stringResource(R.string.clamshell_lid_sensor_unavailable),
                                                    text = stringResource(R.string.check_lid_problem),
                                                    onClick = onOpenSystemSettingsRequested
                                                )
                                            }

                                        SleepCategory.CONDITIONS -> ConditionOptions(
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
                                                    onCustomDelayEnabledChange(false)
                                                    onSleepGraceChange(delay)
                                                } else {
                                                    onCustomDelayChange(delay)
                                                    if (onCanScheduleExactAlarmsRequested()) {
                                                        onCustomDelayEnabledChange(true)
                                                        onSleepGraceChange(0L)
                                                    } else {
                                                        onRequestExactAlarmAccessRequested()
                                                    }
                                                }
                                            },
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
                                            onScheduleStartChange = onScheduleStartMinutesChange,
                                            onScheduleEndChange = onScheduleEndMinutesChange
                                        )
                                    }
                                    }
                                }

                                val opened = openCategory?.takeIf { it in categories }
                                val twoPanes = pageWidth >= 620.dp
                                SideEffect {
                                    panes.sideBySide = twoPanes
                                    panes.shown = opened ?: categories.first()
                                }
                                PageHeader(
                                    if (!twoPanes && opened != null) {
                                        opened.title(batterySaverShown)
                                    } else {
                                        stringResource(R.string.sleep_page_title)
                                    }
                                ) {
                                    if (twoPanes || opened == null) {
                                        QuietButton(
                                            stringResource(
                                                when {
                                                    recommendedOn -> R.string.setup_recommended_on
                                                    pageWidth >= 480.dp -> R.string.setup_use_recommended
                                                    else -> R.string.setup_use_recommended_short
                                                }
                                            ),
                                            onClick = ::applyRecommended,
                                            modifier = Modifier.testTag("sleep_use_recommended")
                                        )
                                    } else {
                                        QuietButton(
                                            stringResource(R.string.back_to_list),
                                            onClick = { openCategory = null },
                                            modifier = Modifier.testTag("back_to_categories")
                                        )
                                    }
                                }
                                if (twoPanes) {
                                    val shown = opened ?: categories.first()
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
                                                categories,
                                                shown,
                                                liveState,
                                                environment,
                                                batterySaverShown
                                            ) { open(it) }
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
                                            content(shown)
                                        }
                                    }
                                } else {
                                    ScrollPage(currentScrollState) {
                                        if (opened == null) {
                                            SleepCategoryList(
                                                categories,
                                                null,
                                                liveState,
                                                environment,
                                                batterySaverShown
                                            ) { open(it) }
                                        } else {
                                            content(opened)
                                        }
                                    }
                                }
                            }

                            AppSection.STATS -> {
                                PageHeader(stringResource(currentSection.titleRes))
                                ScrollPage(currentScrollState) {
                                    BatteryStatsPage(
                                        dashboard = batteryDashboard,
                                        stats = batteryStats,
                                        width = pageWidth
                                    )
                                }
                            }

                            AppSection.ACTIVITY_LOG -> {
                                PageHeader(stringResource(currentSection.titleRes)) {
                                    QuietButton(
                                        stringResource(R.string.activity_copy_log),
                                        onClick = onCopyDiagnosticsRequested
                                    )
                                }
                                ScrollPage(currentScrollState) {
                                    ActivityLogPage(
                                        context = context,
                                        refreshToken =
                                            liveState.activityRefreshToken +
                                                liveState.activityLogRefreshToken,
                                        wide = pageWidth >= 560.dp
                                    )
                                }
                            }

                            AppSection.ABOUT -> {
                                PageHeader(stringResource(currentSection.titleRes))
                                ScrollPage(currentScrollState) {
                                    AboutPage(
                                        context = context,
                                        environment = environment,
                                        problems = DeviceCheckRules.problems(checkItems),
                                        updateFlow = updateFlow,
                                        onOpenSettings = { open(SubPage.SETTINGS) },
                                        onOpenDeviceCheck = { open(SubPage.DEVICE_CHECK) },
                                        onOpenExternalUrl = onOpenExternalUrlRequested,
                                        onUpdateStateChanged = onRefreshRequested,
                                        scrollToUpdates = scrollToUpdates,
                                        onScrolledToUpdates = { scrollToUpdates = false }
                                    )
                                }
                            }
                        }
                    }
                    if (sideMenu) ControllerHints(showPages = true)
                }
            }

            if (sideMenu) {
                Row(Modifier.fillMaxSize()) {
                    SideNavigation(currentSection, focusable = focusSettled, ::showSection, enterPage)
                    page(Modifier.weight(1f))
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    page(Modifier.weight(1f))
                    BottomNavigation(currentSection, focusable = focusSettled, ::showSection, enterPage)
                }
            }
        }
        }
    }
    }
}

@Composable
private fun homeTitle(
    uiState: SleepManagerUiState,
    blocker: SleepBlocker?,
    environment: HomeEnvironment
): String =
    when {
        !uiState.managerEnabled -> stringResource(R.string.status_off_title)
        wirelessSetupNeeded(uiState, environment) -> stringResource(R.string.home_setup_not_finished)
        blocker != null -> stringResource(R.string.blocked_title, blocker.name)
        else -> stringResource(R.string.home_ready)
    }

/** Only an app the user has not decided about yet is worth a card. */
private fun blockerOf(
    context: Context,
    session: BatterySleepStore.SleepSession?,
    pauseEnabled: Boolean,
    environment: HomeEnvironment
): SleepBlocker? {
    val packageName = session?.keptAwakePackage ?: return null
    val keptAwakeBy = session.keptAwakeBy ?: return null
    val deepSleep = session.deepSleepPercent ?: return null
    if (
        !SleepReportRules.sleptBadly(deepSleep) ||
        !AppPreferences.warnWhenSleepIsBlocked(context) ||
        packageName in AppPreferences.appsAllowedToBlockSleep(context) ||
        packageName in AppPreferences.closeAppsDuringSleep(context)
    ) {
        return null
    }
    val isSound = keptAwakeBy.endsWith(SOUND_SUFFIX)
    return SleepBlocker(
        packageName = packageName,
        name = keptAwakeBy.removeSuffix(SOUND_SUFFIX),
        isSound = isSound,
        pausingMayHelp = isSound && !pauseEnabled && environment.directRadioAvailable,
        canClose = environment.directRadioAvailable
    )
}

/** Added by the sleep report when the app only kept its sound open. */
private const val SOUND_SUFFIX = " sound"

@Composable
private fun PageHeader(title: String, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier
            .notEnteredSideways()
            .returnsToPage(Key.DirectionDown)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f).testTag("top_app_title"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        CompositionLocalProvider(LocalOnPage provides false, content = action)
    }
}

@Composable
internal fun ColumnScope.ScrollPage(
    state: ScrollState,
    content: @Composable ColumnScope.(Dp) -> Unit
) {
    val page = remember(state) { PageScroll(state) }
    BoxWithConstraints(Modifier.weight(1f)) {
        val height = maxHeight - 12.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("main_list")
                .onGloballyPositioned { page.viewport = it }
                .controllerScroll(state)
                .fadingEdges(state)
                .verticalScroll(state)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompositionLocalProvider(LocalPageScroll provides page) { content(height) }
        }
    }
}

@Composable
private fun MasterSwitch(enabled: Boolean, showLabel: Boolean, onChange: (Boolean) -> Unit) {
    val description = stringResource(R.string.master_switch)
    Row(
        modifier = Modifier
            .focusRing(CircleShape)
            .hintWhileFocused(if (enabled) ControllerHint.TURN_OFF else ControllerHint.TURN_ON)
            .clip(CircleShape)
            .toggleable(
                value = enabled,
                role = Role.Switch,
                onValueChange = feedbackChange(onChange)
            )
            .testTag("master_switch")
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(
                when {
                    // The page title already says it when it is off.
                    showLabel && enabled -> R.string.master_on
                    enabled -> R.string.master_on_short
                    else -> R.string.master_off_short
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Switch(
            checked = enabled,
            onCheckedChange = null,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}

/**
 * Returns [value], except while [hold] is true, when it keeps returning the
 * value observed when the hold began. Used to defer live-poll updates until
 * a scroll gesture settles.
 */
@Composable
private fun <T> rememberHeldWhile(value: T, hold: Boolean): T {
    val holder = remember { arrayOf<Any?>(value) }
    if (!hold) holder[0] = value
    @Suppress("UNCHECKED_CAST")
    return holder[0] as T
}
