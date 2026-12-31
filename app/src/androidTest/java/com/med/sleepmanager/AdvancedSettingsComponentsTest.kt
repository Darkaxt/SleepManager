package com.med.sleepmanager

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.rules.FirmwareScriptPage
import com.med.sleepmanager.rules.PowerState
import com.med.sleepmanager.ui.screens.BatterySaverSetupPage
import com.med.sleepmanager.ui.screens.ConditionOptions
import com.med.sleepmanager.ui.screens.WirelessOptions
import com.med.sleepmanager.ui.theme.SleepManagerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdvancedSettingsComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyConditionControl_invokesItsExpectedCallback() {
        var delay by mutableStateOf(0L)
        var batteryCondition by mutableStateOf(false)
        var batteryBelow by mutableStateOf(80)
        var notCharging by mutableStateOf(false)
        var batterySaverMode by mutableStateOf(AppPreferences.BATTERY_SAVER_IGNORE)
        var schedule by mutableStateOf(false)
        var start by mutableStateOf(23 * 60 + 10)
        var end by mutableStateOf(0)

        composeRule.setContent {
            SleepManagerTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ConditionOptions(
                        delayMs = delay,
                        batteryConditionEnabled = batteryCondition,
                        batteryBelowPercent = batteryBelow,
                        notChargingOnly = notCharging,
                        batterySaverMode = batterySaverMode,
                        scheduleEnabled = schedule,
                        scheduleStartMinutes = start,
                        scheduleEndMinutes = end,
                        batteryPercent = 69,
                        power = PowerState.ON_BATTERY,
                        batterySaverOn = false,
                        onDelayChange = { delay = it },
                        onBatteryConditionEnabledChange = { batteryCondition = it },
                        onBatteryBelowPercentChange = { batteryBelow = it },
                        onNotChargingOnlyChange = { notCharging = it },
                        onBatterySaverModeChange = { batterySaverMode = it },
                        onScheduleEnabledChange = { schedule = it },
                        onScheduleStartChange = { start = it },
                        onScheduleEndChange = { end = it }
                    )
                }
            }
        }

        tap("delay_increase", 3)
        assertEquals(60_000L, delay)
        tap("delay_decrease", 1)
        assertEquals(10_000L, delay)

        toggle("Only below a battery level")
        assertTrue(batteryCondition)
        tap("battery_threshold_increase", 3)
        assertEquals(90, batteryBelow)

        toggle("Only when unplugged")
        assertTrue(notCharging)

        toggle("Only at certain hours")
        assertTrue(schedule)
        // A time picked in an older version moves to the nearest half hour.
        tap("schedule_from_increase", 1)
        assertEquals(23 * 60 + 30, start)
        tap("schedule_from_increase", 1)
        assertEquals(0, start)
        tap("schedule_to_decrease", 1)
        assertEquals(23 * 60 + 30, end)

        tap("battery_saver_mode_on", 1)
        assertEquals(AppPreferences.BATTERY_SAVER_ON, batterySaverMode)
    }

    private fun toggle(title: String) {
        composeRule.onNodeWithContentDescription("$title toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun tap(tag: String, times: Int) {
        repeat(times) {
            composeRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun batterySaverWithoutItsPermission_opensTheSetupInsteadOfASwitch() {
        var needsSetup by mutableStateOf(true)
        var opened = 0

        composeRule.setContent {
            SleepManagerTheme {
                WirelessOptions(
                    wifiReady = true,
                    bluetoothReady = true,
                    manageWifi = true,
                    manageBluetooth = true,
                    batterySaverSupported = !needsSetup,
                    batterySaverNeedsSetup = needsSetup,
                    manageBatterySaver = false,
                    wifiOn = true,
                    bluetoothOn = true,
                    batterySaverOn = false,
                    onWifiChange = {},
                    onBluetoothChange = {},
                    onBatterySaverChange = {},
                    onSetUpBatterySaver = { opened++ },
                    onOpenDeviceCheck = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription("Battery Saver toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("set_up_battery_saver").performClick()
        assertEquals(1, opened)

        composeRule.runOnUiThread { needsSetup = false }
        composeRule.onNodeWithTag("set_up_battery_saver").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Battery Saver toggle").assertExists()
    }

    @Test
    fun batterySaverSetup_followsThePageOfEachMaker() {
        var page by mutableStateOf(FirmwareScriptPage.ROOT_SCRIPT)

        composeRule.setContent {
            SleepManagerTheme {
                Column {
                    BatterySaverSetupPage(
                        page = page,
                        scroll = rememberScrollState(),
                        onOpenFirmwarePage = {},
                        onReady = {},
                        onLater = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Open Handheld Settings").assertExists()
        composeRule.onNodeWithText("Open Device, then Root Script").assertExists()
        composeRule.onNodeWithText("Press Run, then go back").assertExists()

        page = FirmwareScriptPage.RUN_SHELL
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Open Run Shell").assertExists()
        composeRule.onNodeWithText("Open Device, then Root Script").assertDoesNotExist()
        composeRule.onNodeWithText("Press RUN, then go back").assertExists()
    }
}
