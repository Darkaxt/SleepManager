package com.med.sleepmanager

import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.data.EventHistoryStore
import java.io.FileInputStream
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** What opens, closes or makes room must move frame after frame, never at once. */
@RunWith(AndroidJUnit4::class)
class SmoothChangesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val targetContext
        get() = instrumentation.targetContext

    @Before
    fun prepare() {
        AppPreferences.setSetupComplete(targetContext, true)
        EventHistoryStore.clear(targetContext)
        val hour = 3_600_000L
        val start = System.currentTimeMillis() - 12 * hour
        repeat(6) { night ->
            val slept = start + night * 2 * hour
            listOf(
                0L to "Sleep → Wi-Fi off · Bluetooth off · radio=PServer",
                1_000L to "Sleep power disconnected → Battery Saver enabled",
                hour to "Wake → PServer radios restored",
                hour + 1_000L to "Wake → Tailscale restored"
            ).forEach { (after, message) ->
                EventHistoryStore.record(targetContext, message, slept + after)
            }
        }
        applyDisplay()
    }

    @After
    fun cleanUp() {
        composeRule.mainClock.autoAdvance = true
        EventHistoryStore.clear(targetContext)
        AppPreferences.setSetupComplete(targetContext, false)
        shell("wm size reset")
        shell("wm density reset")
    }

    @Test
    fun details_openInViewAndCloseSmoothly() {
        composeRule.onNodeWithTag("nav_stats").performClick()
        composeRule.onNodeWithTag("stats_details").performScrollTo()

        val opening = record({ top("stats_details") }) {
            composeRule.onNodeWithTag("stats_details").performClick()
        }
        assertSmooth("opening", opening)
        assertInView("stats_details_content")

        val closing = record({ top("stats_details") }) {
            composeRule.onNodeWithTag("stats_details").performClick()
        }
        assertTrue("the page did not move: $closing", closing.last() - closing.first() > 20f)
        assertSmooth("closing", closing)
        assertTrue(composeRule.onAllNodesWithTag("stats_details_content").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun activity_opensEachSleepInView() {
        composeRule.onNodeWithTag("nav_activity_log").performClick()
        val count = composeRule.onAllNodesWithTag("activity_entry").fetchSemanticsNodes().size
        assertTrue("$count sleeps", count >= 5)

        // Each one closes the one before it, which is above.
        repeat(count) { index ->
            composeRule.onAllNodesWithTag("activity_entry")[index].performScrollTo()
            val moves = record({ entries()[index].positionInRoot.y }) {
                composeRule.onAllNodesWithTag("activity_entry")[index].performClick()
            }
            assertSmooth("sleep $index", moves)
            assertInView("activity_steps")
            val entry = entries()[index]
            val page = page()
            assertTrue("the title of sleep $index left the page", entry.positionInRoot.y >= page.positionInRoot.y - 1f)
        }

        // The last one, at the very end of the page.
        val closing = record({ entries().last().positionInRoot.y }) {
            composeRule.onAllNodesWithTag("activity_entry")[count - 1].performClick()
        }
        assertSmooth("closing", closing)
    }

    @Test
    fun controllerButtons_makeRoomSmoothlyOnHome() {
        val height = { composeRule.onNodeWithTag("last_sleep").fetchSemanticsNode().size.height.toFloat() }
        val before = height()

        val shrinking = record(height) { sendKey(KeyEvent.KEYCODE_DPAD_DOWN) }
        assertTrue("the tile kept its height: $shrinking", before - shrinking.last() > 20f)
        assertSmooth("buttons", listOf(before) + shrinking)
    }

    /** The value on each frame, from the one before [action] until everything rests. */
    private fun record(value: () -> Float, action: () -> Unit): List<Float> {
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        val values = mutableListOf(value())
        action()
        repeat(45) {
            composeRule.mainClock.advanceTimeByFrame()
            values += value()
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        values += value()
        return values
    }

    private fun assertSmooth(what: String, values: List<Float>) {
        val whole = values.max() - values.min()
        val step = values.zipWithNext { a, b -> abs(b - a) }.max()
        // On this screen, 24 px is less than a line of text.
        assertTrue("$what jumps by $step of $whole px: $values", step <= maxOf(24f, whole * 0.25f))
    }

    private fun assertInView(tag: String) {
        val content = composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val page = page()
        val bottom = content.positionInRoot.y + content.size.height
        val pageBottom = page.positionInRoot.y + page.size.height
        assertTrue("$tag ends at $bottom, the page at $pageBottom", bottom <= pageBottom + 1f)
    }

    private fun top(tag: String): Float =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y

    private fun entries(): List<SemanticsNode> =
        composeRule.onAllNodesWithTag("activity_entry").fetchSemanticsNodes()

    private fun page(): SemanticsNode = composeRule.onNodeWithTag("main_list").fetchSemanticsNode()

    private fun sendKey(keyCode: Int) {
        composeRule.waitUntil(timeoutMillis = 10_000) { composeRule.activity.hasWindowFocus() }
        instrumentation.sendKeyDownUpSync(keyCode)
    }

    private fun applyDisplay() {
        shell("wm size 1920x1080")
        shell("wm density 370")
        composeRule.activityRule.scenario.awaitDisplay(370)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("side_navigation").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun shell(command: String): String {
        val descriptor: ParcelFileDescriptor =
            instrumentation.uiAutomation.executeShellCommand(command)
        return FileInputStream(descriptor.fileDescriptor).bufferedReader().use { it.readText() }
    }
}
