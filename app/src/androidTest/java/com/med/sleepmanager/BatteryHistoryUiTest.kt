package com.med.sleepmanager

import android.content.Intent
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.history.BatteryChargeStatus
import com.med.sleepmanager.history.BehaviorBattery
import com.med.sleepmanager.history.BehaviorContext
import com.med.sleepmanager.history.BehaviorEvent
import com.med.sleepmanager.history.BehaviorHistoryStore
import com.med.sleepmanager.history.BehaviorObservation
import com.med.sleepmanager.history.BehaviorState
import com.med.sleepmanager.service.SleepManagerService
import java.io.File
import java.io.FileInputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Seeds a realistic week of behavior history, then checks the Stats history
 * card: it renders, the range selector works and tapping the chart selects a
 * period. Screenshots land in the app's files/history-screenshots directory
 * and are collected by scripts/test_emulator_regression.sh.
 */
@RunWith(AndroidJUnit4::class)
class BatteryHistoryUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    @Before
    fun setUp() {
        AppPreferences.setEnabled(context, false)
        context.stopService(Intent(context, SleepManagerService::class.java))
        BehaviorHistoryStore.clear(context)
        seedWeek()
        shell("wm size 1920x1080")
        shell("wm density 360")
        composeRule.activityRule.scenario.awaitDisplay(densityDpi = 360)
        AppPreferences.setSetupComplete(context, true)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
    }

    @After
    fun tearDown() {
        BehaviorHistoryStore.clear(context)
        shell("wm size reset")
        shell("wm density reset")
    }

    @Test
    fun historyCard_rendersRangesAndSelectsATappedPeriod() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("nav_stats")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_stats").performClick()
        composeRule.waitForIdle()

        val list = composeRule.onNodeWithTag("main_list")
        waitForChart()
        list.performScrollToNode(hasTestTag("history_selection"))
        composeRule.onNodeWithTag("history_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("history_range_day").assertIsSelected()
        saveScreenshot("history-24h.png")

        // The chart and details sit below the range buttons; bring them back
        // into view so the click is not swallowed by the top bar.
        list.performScrollToNode(hasTestTag("history_range_week"))
        composeRule.onNodeWithTag("history_range_week").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_range_week").assertIsSelected()
        waitForChart()
        list.performScrollToNode(hasTestTag("history_selection"))
        saveScreenshot("history-7d.png")

        // Tap the middle of the plot; the details must describe a period.
        list.performScrollToNode(hasTestTag("history_chart"))
        composeRule.onNodeWithTag("history_chart").performTouchInput {
            click(center.copy(y = height * 0.3f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_selection").assertIsDisplayed()
        saveScreenshot("history-7d-selected.png")
    }

    /** With a few hours recorded, 24 hours and 7 days show the very same chart. */
    @Test
    fun historyChart_stillSelectsAfterChangingRange_withAShortHistory() {
        BehaviorHistoryStore.clear(context)
        seedToday()
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("nav_stats")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_stats").performClick()
        waitForChart()

        listOf("history_range_week", "history_range_day").forEach { range ->
            composeRule.onNodeWithTag(range).performScrollTo().performClick()
            composeRule.waitForIdle()
            val latest = selectionText()

            composeRule.onNodeWithTag("history_chart").performScrollTo().performTouchInput {
                click(Offset(width * 0.3f, height * 0.3f))
            }
            composeRule.waitForIdle()
            val tapped = selectionText()
            assertNotEquals("$range: a tap selects another period", latest, tapped)

            composeRule.onNodeWithTag("history_chart").performTouchInput {
                swipe(Offset(width * 0.3f, height * 0.3f), Offset(width * 0.95f, height * 0.3f))
            }
            composeRule.waitForIdle()
            assertEquals("$range: a finger slides back to the last period", latest, selectionText())
        }
    }

    /** A wake or a charge shows at once, not at the next refresh a minute later. */
    @Test
    fun historyChart_followsTheJournalWhileOpen() {
        BehaviorHistoryStore.clear(context)
        seedToday()
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("nav_stats")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_stats").performClick()
        waitForChart()
        val before = selectionText()

        BehaviorHistoryStore.append(
            context,
            BehaviorObservation(
                sequence = 6L,
                runId = "today",
                wallTimeMs = System.currentTimeMillis() - 60_000L,
                elapsedTimeMs = 300 * 60_000L,
                bootCount = 1,
                event = BehaviorEvent.STATE_CHANGE,
                state = BehaviorState.AWAKE,
                context = BehaviorContext(
                    lidClosed = false,
                    externalDisplayConnected = false,
                    externalDisplayActive = false,
                    externalPowerConnected = false
                ),
                battery = BehaviorBattery(
                    percent = 60,
                    chargeUah = 60 * 50_000L,
                    capacityUah = 5_000_000L,
                    source = "RAW_COUNTER",
                    status = BatteryChargeStatus.DISCHARGING
                )
            )
        )
        composeRule.waitUntil(timeoutMillis = 10_000) { selectionText() != before }
    }

    @Test
    fun historyChart_isExploredWithAController() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("nav_stats")).fetchSemanticsNodes().isNotEmpty()
        }
        press(KeyEvent.KEYCODE_BUTTON_R1)
        press(KeyEvent.KEYCODE_BUTTON_R1)
        composeRule.onNodeWithTag("top_app_title").assertTextEquals("Stats")
        waitForChart()

        composeRule.onNodeWithTag("history_chart").requestFocus()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_chart").assertIsFocused()

        press(KeyEvent.KEYCODE_BUTTON_A)
        composeRule.onNodeWithText("Leave the chart").assertIsDisplayed()
        repeat(3) { press(KeyEvent.KEYCODE_DPAD_LEFT) }
        composeRule.onNodeWithTag("history_chart").assertIsFocused()
        saveScreenshot("history-controller.png")

        // B leaves the chart first, and only then the page.
        press(KeyEvent.KEYCODE_BUTTON_B)
        composeRule.onNodeWithText("Leave the chart").assertDoesNotExist()
        composeRule.onNodeWithTag("top_app_title").assertTextEquals("Stats")
        press(KeyEvent.KEYCODE_BUTTON_B)
        composeRule.onNodeWithTag("quick_options").assertExists()
    }

    private fun press(keyCode: Int) {
        // Keys go to the focused window, which takes a moment after a resize.
        composeRule.waitUntil(timeoutMillis = 10_000) { composeRule.activity.hasWindowFocus() }
        instrumentation.sendKeyDownUpSync(keyCode)
        composeRule.waitForIdle()
    }

    private fun waitForChart() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("history_chart"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun saveScreenshot(name: String) {
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val directory = File(context.filesDir, "history-screenshots").apply { mkdirs() }
        File(directory, name).outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    /**
     * One continuous recording run per stretch, with a gap on the third day
     * (service stopped), docked charging sessions and blocked false wakes.
     */
    private fun selectionText(): String =
        composeRule.onNodeWithTag("history_selection").fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString()

    private fun seedToday() {
        val minute = 60_000L
        val now = System.currentTimeMillis()
        listOf(
            Triple(300L, BehaviorState.STANDBY, BehaviorEvent.START),
            Triple(200L, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE),
            Triple(100L, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE),
            Triple(2L, BehaviorState.STANDBY, BehaviorEvent.BATTERY)
        ).forEachIndexed { index, (minutesAgo, state, event) ->
            BehaviorHistoryStore.append(
                context,
                BehaviorObservation(
                    sequence = index + 1L,
                    runId = "today",
                    wallTimeMs = now - minutesAgo * minute,
                    elapsedTimeMs = (301 - minutesAgo) * minute,
                    bootCount = 1,
                    event = event,
                    state = state,
                    context = BehaviorContext(
                        lidClosed = false,
                        externalDisplayConnected = false,
                        externalDisplayActive = false,
                        externalPowerConnected = false
                    ),
                    battery = BehaviorBattery(
                        percent = 90 - index,
                        chargeUah = (90 - index) * 50_000L,
                        capacityUah = 5_000_000L,
                        source = "RAW_COUNTER",
                        status = BatteryChargeStatus.DISCHARGING
                    )
                )
            )
        }
    }

    private fun seedWeek() {
        val minute = 60_000L
        val now = System.currentTimeMillis()
        val start = now - 7L * 24 * 60 * minute + 30 * minute
        var sequence = 0L
        var run = "seed-1"
        var percent = 96.0

        fun add(
            atMs: Long,
            state: BehaviorState,
            event: BehaviorEvent,
            power: Boolean = false,
            lid: Boolean = state == BehaviorState.STANDBY,
            display: Boolean = false
        ) {
            if (atMs > now - minute) return
            sequence++
            val pct = percent.coerceIn(3.0, 100.0)
            BehaviorHistoryStore.append(
                context,
                BehaviorObservation(
                    sequence = sequence,
                    runId = run,
                    wallTimeMs = atMs,
                    // Synthetic clock in step with wall time, independent of the
                    // emulator's real uptime, so each run stays continuous.
                    elapsedTimeMs = atMs - start + 1_000L,
                    bootCount = 1,
                    event = event,
                    state = state,
                    context = BehaviorContext(
                        lidClosed = lid,
                        externalDisplayConnected = display,
                        externalDisplayActive = display,
                        externalPowerConnected = power
                    ),
                    battery = BehaviorBattery(
                        percent = pct.toInt(),
                        chargeUah = (pct * 50_000).toLong(),
                        capacityUah = 5_000_000L,
                        source = "RAW_COUNTER",
                        status = if (power) BatteryChargeStatus.CHARGING else BatteryChargeStatus.DISCHARGING
                    )
                )
            )
        }

        var t = start
        add(t, BehaviorState.STANDBY, BehaviorEvent.START)
        for (day in 0 until 7) {
            // Night standby with slow drain and one blocked false wake.
            repeat(4) {
                t += 110 * minute
                percent -= 0.6
                add(t, BehaviorState.STANDBY, BehaviorEvent.BATTERY)
            }
            add(t + 5 * minute, BehaviorState.STANDBY, BehaviorEvent.PROTECTED_WAKE)
            t += 30 * minute

            // Morning use.
            add(t, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE)
            t += (25 + day * 4) * minute
            percent -= 6.0
            add(t, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE)

            if (day == 2) {
                // Service stopped for a while: a hole in the recording.
                t += 60 * minute
                add(t, BehaviorState.STANDBY, BehaviorEvent.STOP)
                t += 4 * 60 * minute
                run = "seed-2"
                add(t, BehaviorState.STANDBY, BehaviorEvent.START)
            } else {
                t += (180 + day * 10) * minute
                percent -= 1.0
                add(t, BehaviorState.STANDBY, BehaviorEvent.BATTERY)
            }

            // A short check, then docked play while charging.
            add(t, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, lid = false)
            t += 2 * minute
            add(t, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE)
            t += 90 * minute
            add(t, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, lid = false)
            t += 40 * minute
            percent -= 9.0
            add(t, BehaviorState.AWAKE, BehaviorEvent.CONTEXT, power = true, lid = true, display = true)
            t += 100 * minute
            percent = minOf(100.0, percent + 35.0)
            add(t, BehaviorState.AWAKE, BehaviorEvent.CONTEXT, power = false, lid = false)

            // Evening session, then back to standby.
            t += 60 * minute
            percent -= 10.0
            add(t, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE)
            val nextMorning = start + (day + 1) * 24 * 60 * minute
            t = maxOf(t + 30 * minute, nextMorning - 60 * minute)
            if (t >= now - 10 * minute) break
            add(t, BehaviorState.STANDBY, BehaviorEvent.BATTERY)
        }
        add(minOf(t + 5 * minute, now - minute), BehaviorState.STANDBY, BehaviorEvent.BATTERY)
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
