package com.med.sleepmanager

import android.content.Intent
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders the real Stats > Battery history card for review: a fresh install
 * with under an hour of history, a realistic day and a realistic week, in the
 * dark theme (as on AYN Thor) plus one light capture. Images are written to
 * files/history-screenshots and collected by test_emulator_regression.sh.
 */
@RunWith(AndroidJUnit4::class)
class BatteryHistoryScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private var previousNightMode = "no"

    private val minute = 60_000L
    private val hour = 60 * minute

    @Before
    fun setUp() {
        AppPreferences.setEnabled(context, false)
        context.stopService(Intent(context, SleepManagerService::class.java))
        previousNightMode =
            Regex("Night mode: (\\w+)").find(shell("cmd uimode night"))?.groupValues?.get(1) ?: "no"
        shell("wm size 1600x2200")
        shell("wm density 320")
        composeRule.activityRule.scenario.awaitDisplay(densityDpi = 320)
    }

    @After
    fun tearDown() {
        BehaviorHistoryStore.clear(context)
        shell("cmd uimode night $previousNightMode")
        shell("wm size reset")
        shell("wm density reset")
    }

    @Test
    fun captureHistoryCard() {
        // 1. Fresh install: 45 minutes of history.
        seed { now ->
            listOf(
                Step(now - 45 * minute, BehaviorState.AWAKE, BehaviorEvent.START, 64.0),
                Step(now - 38 * minute, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE, 63.0, lid = true),
                Step(now - 12 * minute, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, 62.8),
                Step(now - 2 * minute, BehaviorState.AWAKE, BehaviorEvent.BATTERY, 62.0)
            )
        }
        open(dark = true)
        capture("history-fresh-dark.png")

        // 2. A realistic week; 24-hour view with last night selected.
        seed { now -> week(now) }
        open(dark = true)
        tapChartAt(nowMinus = 18 * hour)
        capture("history-day-night-selected-dark.png")

        // 2b. Finger sliding across the chart: cursor + live details.
        val chart = composeRule.onNodeWithTag("history_chart")
        chart.performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.35f, height * 0.3f))
            moveTo(androidx.compose.ui.geometry.Offset(width * 0.5f, height * 0.3f))
            moveTo(androidx.compose.ui.geometry.Offset(width * 0.62f, height * 0.3f))
        }
        composeRule.waitForIdle()
        capture("history-scrubbing-dark.png")
        chart.performTouchInput { up() }
        composeRule.waitForIdle()

        // 3. The same week in the 7-day view.
        list().performScrollToNode(hasTestTag("history_range_week"))
        composeRule.onNodeWithTag("history_range_week").performClick()
        waitForChart()
        capture("history-week-dark.png")

        // 4. Light theme, 24-hour view.
        open(dark = false)
        list().performScrollToNode(hasTestTag("history_range_day"))
        composeRule.onNodeWithTag("history_range_day").performClick()
        waitForChart()
        tapChartAt(nowMinus = 18 * hour)
        capture("history-day-light.png")
    }

    // --- Scenario helpers -------------------------------------------------

    private data class Step(
        val atMs: Long,
        val state: BehaviorState,
        val event: BehaviorEvent,
        val percent: Double,
        val power: Boolean = false,
        val lid: Boolean = false,
        val display: Boolean = false,
        val run: String = "shot"
    )

    /** One day pattern per day, ending now: night standby, play, docked charging. */
    private fun week(now: Long): List<Step> {
        val steps = mutableListOf<Step>()
        val start = now - 7 * 24 * hour + 2 * hour
        var percent = 92.0
        for (day in 0 until 7) {
            val base = start + day * 24 * hour
            // Night: standby with the lid closed, slow drain, one blocked false wake.
            steps += Step(base, BehaviorState.STANDBY, if (day == 0) BehaviorEvent.START else BehaviorEvent.STATE_CHANGE, percent, lid = true, run = if (day >= 3) "shot-2" else "shot")
            percent -= 0.7
            steps += Step(base + 3 * hour, BehaviorState.STANDBY, BehaviorEvent.PROTECTED_WAKE, percent, lid = true, run = if (day >= 3) "shot-2" else "shot")
            percent -= 0.9
            steps += Step(base + 7 * hour, BehaviorState.STANDBY, BehaviorEvent.BATTERY, percent, lid = true, run = if (day >= 3) "shot-2" else "shot")
            // Morning session.
            steps += Step(base + 8 * hour, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, percent, run = if (day >= 3) "shot-2" else "shot")
            percent -= 7.0 + day
            steps += Step(base + 8 * hour + 40 * minute, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE, percent, lid = true, run = if (day >= 3) "shot-2" else "shot")
            if (day == 2) {
                // App stopped for a while: a gap in the recording.
                steps += Step(base + 10 * hour, BehaviorState.STANDBY, BehaviorEvent.STOP, percent - 0.2, lid = true)
                percent -= 3.0
                steps += Step(base + 13 * hour, BehaviorState.STANDBY, BehaviorEvent.START, percent, lid = true, run = "shot-2")
            }
            // Afternoon: docked play while charging.
            steps += Step(base + 14 * hour, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, percent, run = "shot-2".takeIf { day >= 2 } ?: "shot")
            steps += Step(base + 14 * hour + 20 * minute, BehaviorState.AWAKE, BehaviorEvent.CONTEXT, percent - 2, power = true, lid = true, display = true, run = "shot-2".takeIf { day >= 2 } ?: "shot")
            percent = minOf(100.0, percent + 30)
            steps += Step(base + 16 * hour, BehaviorState.AWAKE, BehaviorEvent.CONTEXT, percent, run = "shot-2".takeIf { day >= 2 } ?: "shot")
            // Evening session on battery.
            percent -= 12.0
            steps += Step(base + 17 * hour + 30 * minute, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE, percent, lid = true, run = "shot-2".takeIf { day >= 2 } ?: "shot")
            percent -= 0.4
            steps += Step(base + 22 * hour, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, percent, run = "shot-2".takeIf { day >= 2 } ?: "shot")
            percent -= 4.0
            steps += Step(base + 23 * hour, BehaviorState.STANDBY, BehaviorEvent.STATE_CHANGE, percent, lid = true, run = "shot-2".takeIf { day >= 2 } ?: "shot")
        }
        steps += Step(now - minute, BehaviorState.AWAKE, BehaviorEvent.STATE_CHANGE, percent - 0.3, run = "shot-2")
        return steps.filter { it.atMs < now }
    }

    private fun seed(build: (Long) -> List<Step>) {
        BehaviorHistoryStore.clear(context)
        val now = System.currentTimeMillis()
        val steps = build(now)
        val origin = steps.first().atMs
        steps.forEachIndexed { index, step ->
            BehaviorHistoryStore.append(
                context,
                BehaviorObservation(
                    sequence = index + 1L,
                    runId = step.run,
                    wallTimeMs = step.atMs,
                    elapsedTimeMs = step.atMs - origin + 1_000L,
                    bootCount = 1,
                    event = step.event,
                    state = step.state,
                    context = BehaviorContext(
                        lidClosed = step.lid,
                        externalDisplayConnected = step.display,
                        externalDisplayActive = step.display,
                        externalPowerConnected = step.power
                    ),
                    battery = BehaviorBattery(
                        percent = step.percent.toInt(),
                        chargeUah = (step.percent * 60_680).toLong(),
                        capacityUah = 6_068_000L,
                        source = "RAW_COUNTER",
                        status = if (step.power) BatteryChargeStatus.CHARGING else BatteryChargeStatus.DISCHARGING
                    )
                )
            )
        }
    }

    private fun open(dark: Boolean) {
        shell("cmd uimode night ${if (dark) "yes" else "no"}")
        AppPreferences.setSetupComplete(context, true)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("nav_stats")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_stats").performClick()
        composeRule.waitForIdle()
        waitForChart()
        list().performScrollToNode(hasTestTag("history_card"))
        composeRule.waitForIdle()
    }

    private fun list() = composeRule.onNodeWithTag("main_list")

    private fun waitForChart() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("history_chart")).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasTestTag("history_selection")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    /** Taps the chart at a time within the visible 24-hour window. */
    private fun tapChartAt(nowMinus: Long) {
        val chart = composeRule.onNodeWithTag("history_chart")
        chart.performTouchInput {
            val gutter = 56.dp.toPx()
            val fraction = 1f - nowMinus.toFloat() / (24 * hour).toFloat()
            click(androidx.compose.ui.geometry.Offset(gutter + (width - gutter) * fraction, height * 0.3f))
        }
        composeRule.waitForIdle()
        list().performScrollToNode(hasTestTag("history_card"))
        composeRule.waitForIdle()
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val bitmap = composeRule.onNodeWithTag("history_card").captureToImage().asAndroidBitmap()
        val directory = File(context.filesDir, "history-screenshots").apply { mkdirs() }
        File(directory, name).outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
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
