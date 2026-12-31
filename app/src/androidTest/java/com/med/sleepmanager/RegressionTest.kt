package com.med.sleepmanager

import android.content.Intent
import android.os.ParcelFileDescriptor
import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.integration.HelperController
import com.med.sleepmanager.integration.RaOfflineProxyController
import com.med.sleepmanager.integration.TailscaleController
import com.med.sleepmanager.protection.LidMonitor
import com.med.sleepmanager.rules.ScheduleRules
import com.med.sleepmanager.service.SleepManagerService
import com.med.sleepmanager.ui.AppSection
import java.io.FileInputStream
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val targetContext
        get() = instrumentation.targetContext

    @Before
    fun resetState() {
        resetDisplay()
        composeRule.activityRule.scenario.awaitDisplay()
        resetPreferences()
        targetContext.stopService(
            Intent(targetContext, SleepManagerService::class.java)
        )
        composeRule.runOnUiThread {
            composeRule.activity.activityRefreshToken++
        }
        waitForPages()
    }

    @After
    fun cleanUp() {
        resetPreferences()
        targetContext.stopService(
            Intent(targetContext, SleepManagerService::class.java)
        )
        resetDisplay()
    }

    @Test
    fun sleepPage_hidesSectionsThisDeviceCannotUse() {
        applyDisplay(widthPx = 1200, heightPx = 1920, densityDpi = 320)
        openSection("sleep", "Sleep options")

        composeRule.onNodeWithTag("category_wireless").assertIsDisplayed()
        composeRule.onNodeWithTag("category_conditions").assertIsDisplayed()

        assertFalse(
            "Pixel emulator unexpectedly exposes a compatible lid sensor",
            LidMonitor.isSupported()
        )
        // No lid and no direct system access on the emulator.
        composeRule.onNodeWithTag("category_lid").assertDoesNotExist()
        composeRule.onNodeWithTag("category_running_game").assertDoesNotExist()
    }

    @Test
    fun delay_persistsAcrossActivityRecreation() {
        applyDisplay(widthPx = 1200, heightPx = 1920, densityDpi = 320)
        openCategory("conditions")

        composeRule.onNodeWithTag("delay_increase").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.sleepGraceMs(targetContext) == 5_000L
        }

        recreate()

        composeRule.onNodeWithTag("delay_value").performScrollTo().assertTextEquals("5 s")
    }

    @Test
    fun wirelessAndIntegrations_writeExpectedPreferences() {
        applyDisplay(widthPx = 1440, heightPx = 2600, densityDpi = 320)
        assertTrue(
            "Regression runner must install the Helper before Home tests",
            HelperController.isInstalled(targetContext)
        )

        openCategory("wireless")
        composeRule.onNodeWithContentDescription("Wi‑Fi toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.manageWifi(targetContext)
        }
        composeRule.onNodeWithContentDescription("Bluetooth toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.manageBluetooth(targetContext)
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.currentDeviceControlCapabilities != null
        }
        assertFalse(
            "Normal emulator must not report privileged Battery Saver control",
            composeRule.activity.currentDeviceControlCapabilities
                ?.batterySaverControl == true
        )
        composeRule.onNodeWithContentDescription("Battery Saver toggle").assertDoesNotExist()

        composeRule.onNodeWithTag("category_integrations").performScrollTo().performClick()
        composeRule.onNodeWithTag("app_integrations_card").assertIsDisplayed()
        val tailscaleName =
            TailscaleController.selectedPackage(targetContext)
                ?.let { TailscaleController.displayName(targetContext, it) }
                ?: "Tailscale / TailDNS"
        assertIntegrationToggleMatchesAvailability(
            contentDescription = "$tailscaleName toggle",
            available = TailscaleController.isInstalled(targetContext)
        )
        assertTailscaleSupportCaption(tailscaleName)
        assertIntegrationToggleMatchesAvailability(
            contentDescription = "RAOfflineProxy toggle",
            available =
                RaOfflineProxyController.isInstalled(targetContext) &&
                    RaOfflineProxyController.providerAvailable(targetContext) &&
                    RaOfflineProxyController.hasControlPermission(targetContext) &&
                    RaOfflineProxyController.isBatteryUnrestricted(targetContext) &&
                    RaOfflineProxyController.isSupportedApiVersion(
                        composeRule.activity.currentRaOfflineProxyStatus?.version
                    )
        )

        recreate()
        assertTrue(AppPreferences.manageWifi(targetContext))
        assertTrue(AppPreferences.manageBluetooth(targetContext))
    }

    @Test
    fun homeWirelessOption_changesWifiAndBluetoothTogether() {
        applyDisplay(widthPx = 1660, heightPx = 934, densityDpi = 320)

        composeRule.onNodeWithContentDescription("Wi‑Fi and Bluetooth off toggle")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.manageWifi(targetContext) &&
                AppPreferences.manageBluetooth(targetContext)
        }

        composeRule.onNodeWithTag("all_sleep_options").performScrollTo().performClick()
        composeRule.onNodeWithTag("top_app_title").assertTextEquals("Sleep options")
    }

    @Test
    fun firstLaunch_recommendedSetupTurnsTheAppOnAndOpensDeviceCheck() {
        AppPreferences.setSetupComplete(targetContext, false)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("use_recommended").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Use recommended setup").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("check_permissions").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(AppPreferences.isEnabled(targetContext))
        assertTrue(AppPreferences.isSetupComplete(targetContext))
        assertTrue(AppPreferences.manageWifi(targetContext))
        assertTrue(AppPreferences.manageBluetooth(targetContext))

        composeRule.onNodeWithTag("device_check_done").performClick()
        composeRule.onNodeWithTag("quick_options").assertExists()
    }

    @Test
    fun controller_reachesPagesAndOptionsWithoutTouch() {
        applyDisplay(widthPx = 1660, heightPx = 934, densityDpi = 320)

        press(KeyEvent.KEYCODE_BUTTON_R1)
        composeRule.onNodeWithTag("top_app_title").assertTextEquals("Sleep options")
        composeRule.onNodeWithTag("controller_hints").assertIsDisplayed()

        press(KeyEvent.KEYCODE_BUTTON_L1)
        composeRule.onNodeWithTag("quick_options").assertExists()

        composeRule.onNodeWithTag("master_switch").requestFocus()
        composeRule.waitForIdle()
        press(KeyEvent.KEYCODE_BUTTON_A)
        composeRule.waitUntil(timeoutMillis = 5_000) { AppPreferences.isEnabled(targetContext) }

        press(KeyEvent.KEYCODE_BUTTON_R1)
        press(KeyEvent.KEYCODE_BUTTON_B)
        composeRule.onNodeWithTag("quick_options").assertExists()
    }

    @Test
    fun menu_isReachedFromEveryPageWithAController() {
        applyDisplay(widthPx = 960, heightPx = 640, densityDpi = 240)
        AppSection.entries.map { it.name.lowercase() }.forEachIndexed { index, section ->
            if (index > 0) press(KeyEvent.KEYCODE_BUTTON_R1)
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            // Tiles side by side are crossed one by one.
            var presses = 0
            while (presses < 4 && focusedTags().none { it.startsWith("nav_") }) {
                press(KeyEvent.KEYCODE_DPAD_LEFT)
                presses++
            }
            // Long enough for the page to take the focus back, which it must not do.
            Thread.sleep(300)
            composeRule.waitForIdle()
            val focused = focusedTags()
            assertTrue("$section: the focus is on $focused", "nav_$section" in focused)
        }
    }

    @Test
    fun conditions_writeExpectedPreferencesAndPersist() {
        applyDisplay(widthPx = 1440, heightPx = 3200, densityDpi = 320)
        assertTrue(
            "Regression setup should grant exact-alarm access on the emulator",
            composeRule.activity.canScheduleExactAlarms()
        )
        openCategory("conditions")

        // 5 s, 10 s, 1 min, 2 min, 3 min, 5 min: one list for every delay.
        repeat(6) { composeRule.onNodeWithTag("delay_increase").performClick() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.customDelayEnabled(targetContext) &&
                AppPreferences.customDelayMs(targetContext) == 300_000L
        }
        assertTrue(AppPreferences.sleepGraceMs(targetContext) == 0L)

        composeRule.onNodeWithContentDescription("Only below a battery level toggle").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.batteryConditionEnabled(targetContext)
        }
        // The reset baseline is 30%; two taps select 50%.
        repeat(2) { composeRule.onNodeWithTag("battery_threshold_increase").performScrollTo().performClick() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.batteryBelowPercent(targetContext) == 50
        }

        composeRule.onNodeWithContentDescription("Only when unplugged toggle").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.notChargingOnly(targetContext)
        }

        composeRule.onNodeWithContentDescription("Only at certain hours toggle").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.scheduleEnabled(targetContext)
        }
        composeRule.onNodeWithTag("schedule_from_decrease").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.scheduleStartMinutes(targetContext) == 22 * 60 + 30
        }

        composeRule.onNodeWithTag("battery_saver_mode_on").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.batterySaverMode(targetContext) ==
                AppPreferences.BATTERY_SAVER_ON
        }

        recreate()
        assertTrue(AppPreferences.customDelayEnabled(targetContext))
        assertTrue(AppPreferences.customDelayMs(targetContext) == 300_000L)
        composeRule.onNodeWithTag("delay_value").performScrollTo().assertTextEquals("5 min")
        composeRule.onNodeWithTag("battery_threshold_value").performScrollTo().assertTextEquals("50%")
        // Written the way the device writes times: 22:30 or 10:30 PM.
        val start = ScheduleRules.timeOfDay(22 * 60 + 30, DateFormat.getTimeFormat(targetContext))
        composeRule.onNodeWithTag("schedule_from_value").performScrollTo().assertTextEquals(start)
    }

    @Test
    fun batterySaverActionAndConditionRemainMutuallyExclusive() {
        applyDisplay(widthPx = 1440, heightPx = 3200, densityDpi = 320)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.currentDeviceControlCapabilities != null
        }
        composeRule.runOnUiThread {
            composeRule.activity.currentDeviceControlCapabilities =
                com.med.sleepmanager.device.DeviceControlController
                    .ControlCapabilities(
                        pServerAvailable = true,
                        batterySaverControl = true,
                        chargingSeparationControl = false
                    )
        }
        composeRule.waitForIdle()

        openCategory("wireless")
        composeRule.onNodeWithContentDescription("Battery Saver toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.manageBatterySaver(targetContext)
        }

        composeRule.onNodeWithTag("category_conditions").performClick()
        composeRule.onNodeWithTag("battery_saver_mode_on").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.batterySaverMode(targetContext) ==
                AppPreferences.BATTERY_SAVER_ON
        }
        assertFalse(
            "Choosing a Battery Saver condition must disable the sleep action",
            AppPreferences.manageBatterySaver(targetContext)
        )

        composeRule.onNodeWithTag("category_wireless").performClick()
        composeRule.onNodeWithContentDescription("Battery Saver toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.manageBatterySaver(targetContext)
        }
        assertTrue(
            "Re-enabling the Battery Saver action must reset the condition",
            AppPreferences.batterySaverMode(targetContext) ==
                AppPreferences.BATTERY_SAVER_IGNORE
        )
    }

    @Test
    fun helper_stateBroadcastStillReachesMainActivity() {
        assertTrue(
            "Regression runner must install the Helper before instrumentation",
            HelperController.isInstalled(targetContext)
        )

        composeRule.runOnUiThread {
            HelperController.requestState(composeRule.activity)
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.currentWifiState != null &&
                composeRule.activity.currentBluetoothState != null
        }

        assertNotNull(composeRule.activity.currentWifiState)
        assertNotNull(composeRule.activity.currentBluetoothState)
    }

    @Test
    fun manager_enableDisableStillControlsForegroundService() {
        composeRule.onNodeWithTag("master_switch").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            AppPreferences.isEnabled(targetContext)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            SleepManagerService.running
        }

        assertTrue(AppPreferences.isEnabled(targetContext))
        assertTrue(SleepManagerService.running)

        composeRule.onNodeWithTag("master_switch").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            !AppPreferences.isEnabled(targetContext)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            !SleepManagerService.running
        }

        assertFalse(AppPreferences.isEnabled(targetContext))
        assertFalse(SleepManagerService.running)
    }

    @Test
    fun primarySections_openAndCurrentSectionSurvivesRecreation() {
        applyDisplay(widthPx = 1440, heightPx = 1920, densityDpi = 320)

        openSection("sleep", "Sleep options")
        openSection("stats", "Stats")
        openSection("activity_log", "Activity")
        openSection("about", "About")
        composeRule.onNodeWithTag("main_list")
            .performScrollToNode(hasTestTag("open_settings"))
        composeRule.onNodeWithTag("open_settings")
            .assertIsDisplayed()

        recreate()
        composeRule.onNodeWithTag("top_app_title")
            .assertTextEquals("About")
    }

    @Test
    fun backgroundReliabilityState_survivesPeriodicActivityRefresh() {
        applyDisplay(
            widthPx = 1440,
            heightPx = 1920,
            densityDpi = 320
        )

        openSection("about", "About")
        composeRule.onNodeWithTag("open_settings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_app_title").assertTextEquals("Settings")

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.currentBackgroundReliability != null
        }

        val beforeRefresh =
            composeRule.activity.currentBackgroundReliability
        assertNotNull(beforeRefresh)

        // MainActivity refreshes visible runtime state every 3 seconds.
        // The previous beta briefly reset async values to null on each pass.
        Thread.sleep(3_500)
        composeRule.waitForIdle()

        assertNotNull(
            "Background reliability must keep its last known value during refresh",
            composeRule.activity.currentBackgroundReliability
        )

        // Permissions have one name and one place: Device check.
        composeRule.onNodeWithTag("settings_done").performClick()
        composeRule.onNodeWithTag("open_device_check").performScrollTo().performClick()
        composeRule.onNodeWithTag("device_check_done").assertIsDisplayed()
    }

    private fun openSection(section: String, expectedTitle: String) {
        composeRule.onNodeWithTag("nav_$section").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_app_title")
            .assertTextEquals(expectedTitle)
    }

    private fun openCategory(category: String) {
        openSection("sleep", "Sleep options")
        composeRule.onNodeWithTag("category_$category").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun focusedTags(): List<String> =
        composeRule.onAllNodes(isFocused()).fetchSemanticsNodes().map {
            it.config.getOrNull(SemanticsProperties.TestTag).orEmpty()
        }

    private fun press(keyCode: Int) {
        // Keys go to the focused window, which takes a moment after a resize.
        composeRule.waitUntil(timeoutMillis = 10_000) { composeRule.activity.hasWindowFocus() }
        instrumentation.sendKeyDownUpSync(keyCode)
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        waitForPages()
    }

    /** The first launch screen gives way once the worker has read the settings. */
    private fun waitForPages() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("top_app_title").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun resetPreferences() {
        AppPreferences.setEnabled(targetContext, false)
        AppPreferences.setSetupComplete(targetContext, true)
        AppPreferences.setManageWifi(targetContext, false)
        AppPreferences.setManageBluetooth(targetContext, false)
        AppPreferences.setManageBatterySaver(targetContext, false)
        AppPreferences.setManageSyncthing(targetContext, false)
        AppPreferences.setManageTailscale(targetContext, false)
        AppPreferences.setManageRaOfflineProxy(targetContext, false)
        AppPreferences.setManageClosedLidProtection(targetContext, false)
        AppPreferences.setDockDisconnectSleeps(targetContext, false)
        AppPreferences.setClosedLidPowerSleeps(targetContext, false)
        AppPreferences.setManageChargingSeparationWithLid(
            targetContext,
            false
        )
        AppPreferences.setCustomDelayEnabled(targetContext, false)
        AppPreferences.setCustomDelayMs(targetContext, 60_000L)
        AppPreferences.setSleepGraceMs(targetContext, 0L)
        AppPreferences.setBatteryConditionEnabled(targetContext, false)
        AppPreferences.setBatteryBelowPercent(targetContext, 30)
        AppPreferences.setNotChargingOnly(targetContext, false)
        AppPreferences.setBatterySaverMode(
            targetContext,
            AppPreferences.BATTERY_SAVER_IGNORE
        )
        AppPreferences.setScheduleEnabled(targetContext, false)
        AppPreferences.setScheduleStartMinutes(targetContext, 23 * 60)
        AppPreferences.setScheduleEndMinutes(targetContext, 7 * 60)
    }

    /** The card names the installed client and, below it, every supported one. */
    private fun assertTailscaleSupportCaption(installedName: String) {
        val supported = targetContext.getString(R.string.integration_tailscale)
        val caption =
            composeRule.onNodeWithTag("integration_supported_apps", useUnmergedTree = true)
        if (TailscaleController.isInstalled(targetContext) && installedName != supported) {
            composeRule
                .onNodeWithTag("integration_title_$installedName", useUnmergedTree = true)
                .performScrollTo()
                .assertIsDisplayed()
                .assertTextEquals(installedName)
            caption.performScrollTo().assertIsDisplayed().assertTextEquals(supported)
        } else {
            caption.assertDoesNotExist()
        }
    }

    private fun assertIntegrationToggleMatchesAvailability(
        contentDescription: String,
        available: Boolean
    ) {
        val node = composeRule.onNodeWithContentDescription(contentDescription)
        if (available) {
            node.assertIsEnabled()
        } else {
            assertTrue(
                "Unavailable integration must not expose an active toggle: $contentDescription",
                composeRule.onAllNodesWithContentDescription(contentDescription)
                    .fetchSemanticsNodes()
                    .isEmpty()
            )
        }
    }

    private fun applyDisplay(
        widthPx: Int,
        heightPx: Int,
        densityDpi: Int
    ) {
        shell("wm size ${widthPx}x${heightPx}")
        shell("wm density $densityDpi")
        composeRule.activityRule.scenario.awaitDisplay(densityDpi)

        recreate()
    }

    private fun resetDisplay() {
        shell("wm size reset")
        shell("wm density reset")
    }

    private fun shell(command: String): String {
        val descriptor: ParcelFileDescriptor =
            instrumentation.uiAutomation.executeShellCommand(command)

        return FileInputStream(descriptor.fileDescriptor)
            .bufferedReader()
            .use { it.readText() }
            .also { descriptor.close() }
    }
}
