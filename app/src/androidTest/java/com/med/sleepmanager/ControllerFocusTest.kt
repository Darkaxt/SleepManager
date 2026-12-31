package com.med.sleepmanager

import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.ui.AppSection
import java.io.FileInputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Where the frame goes with a controller must never depend on what is closest. */
@RunWith(AndroidJUnit4::class)
class ControllerFocusTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val targetContext
        get() = instrumentation.targetContext

    @Before
    fun prepare() {
        AppPreferences.setSetupComplete(targetContext, true)
        resetOptions()
    }

    @After
    fun cleanUp() {
        resetOptions()
        AppPreferences.setSetupComplete(targetContext, false)
        shell("wm size reset")
        shell("wm density reset")
    }

    @Test
    fun categories_openOnTheirFirstOption_wide() = categoriesOpenOnTheirFirstOption(1920, 1080, 370)

    @Test
    fun categories_openOnTheirFirstOption_4by3() = categoriesOpenOnTheirFirstOption(1280, 960, 270)

    private fun categoriesOpenOnTheirFirstOption(widthPx: Int, heightPx: Int, densityDpi: Int) {
        applyDisplay(widthPx, heightPx, densityDpi)
        openSection(AppSection.SLEEP)
        val categories = categoryTags()
        assertTrue("$categories", categories.size >= 3)

        // Twice, because the second visit used to stay on the list.
        repeat(2) {
            categories.forEach { category ->
                listOf(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_RIGHT).forEach { key ->
                    focus(category)
                    press(key)
                    assertOnFirstOption(category)

                    // From the last option, left leads to the open category.
                    repeat(8) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
                    leaveOptions()
                    assertEquals(category, focusedTag())
                }
            }
        }
    }

    @Test
    fun b_leadsBackToTheOpenCategory() {
        applyDisplay(1920, 1080, 370)
        openSection(AppSection.SLEEP)
        categoryTags().forEach { category ->
            focus(category)
            press(KeyEvent.KEYCODE_BUTTON_A)
            repeat(3) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            press(KeyEvent.KEYCODE_BUTTON_B)
            assertEquals(category, focusedTag())
        }
    }

    @Test
    fun narrowScreen_bLeadsBackToTheCategory() {
        applyDisplay(1080, 1920, 420)
        openSection(AppSection.SLEEP)
        categoryTags().forEach { category ->
            focus(category)
            press(KeyEvent.KEYCODE_BUTTON_A)
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            press(KeyEvent.KEYCODE_BUTTON_B)
            assertEquals(category, focusedTag())
        }
    }

    @Test
    fun choices_areEnteredOnTheFirstOne() {
        applyDisplay(1920, 1080, 370)
        openSection(AppSection.SLEEP)
        focus("category_conditions")
        press(KeyEvent.KEYCODE_BUTTON_A)
        val first = "battery_saver_mode_${AppPreferences.BATTERY_SAVER_IGNORE}"
        var presses = 0
        while (presses++ < 8 && !focusedTag().startsWith("battery_saver_mode_")) {
            press(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        assertEquals(first, focusedTag())
    }

    @Test
    fun stats_tilesAreEnteredOnTheFirstOne() {
        applyDisplay(1920, 1080, 370)
        openSection(AppSection.STATS)
        focus("stats_battery")
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("stats_figure_0", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("stats_figure_1", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("history_range_day", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_UP)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("history_range_day", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("stats_figure_0", focusedTag())
    }

    @Test
    fun home_optionsAreEnteredOnTheFirstOne() {
        applyDisplay(1920, 1080, 370)
        openSection(AppSection.HOME)
        focus("problems_banner")
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("last_sleep", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("home_wireless", focusedTag())
        // Never up to the switch in the header.
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("home_wireless", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals("last_sleep", focusedTag())
    }

    @Test
    fun sideMenu_leadsBackToWhereTheFocusWas() {
        applyDisplay(1920, 1080, 370)
        AppSection.entries.forEach { section ->
            openSection(section)
            repeat(2) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            var before = focused()
            var presses = 0
            while (presses++ < 5 && !focusedTag().startsWith("nav_")) {
                before = focused()
                press(KeyEvent.KEYCODE_DPAD_LEFT)
            }
            assertEquals("nav_${section.name.lowercase()}", focusedTag())
            press(KeyEvent.KEYCODE_DPAD_RIGHT)
            assertEquals("$section", before.id, focused().id)
        }
    }

    @Test
    fun header_leadsBackToWhereTheFocusWas() {
        applyDisplay(1920, 1080, 370)
        openSection(AppSection.SLEEP)
        focus(categoryTags().first())
        press(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("sleep_use_recommended", focusedTag())
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(categoryTags().first(), focusedTag())
    }

    @Test
    fun deviceCheck_upAndDownStayInTheirColumn() {
        applyDisplay(1920, 1080, 370)
        openSection(AppSection.ABOUT)
        focus("open_device_check")
        press(KeyEvent.KEYCODE_BUTTON_A)
        listOf("check_permissions", "check_firmware").forEach { column ->
            if (composeRule.onAllNodesWithTag(column).fetchSemanticsNodes().isEmpty()) return@forEach
            focus(column)
            press(KeyEvent.KEYCODE_DPAD_UP)
            assertEquals("device_check_done", focusedTag())
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            repeat(12) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            assertTrue("$column: the focus is on ${focusedTag()}", isIn(column))
        }
    }

    private fun isIn(tag: String): Boolean =
        generateSequence(focused()) { it.parent }.any { tag(it) == tag }

    private fun assertOnFirstOption(category: String) {
        val options =
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Focused) and
                    hasAnyAncestor(hasTestTag("main_list"))
            ).fetchSemanticsNodes()
        val focused = options.singleOrNull { it.config.getOrNull(SemanticsProperties.Focused) == true }
        assertTrue("$category: the focus is on ${focusedTag()}", focused != null)
        assertEquals(category, options.minOf { it.positionInRoot.y }, focused!!.positionInRoot.y, 1f)
    }

    /** Left also moves between choices side by side, and lowers a delay to its end. */
    private fun leaveOptions() {
        var presses = 0
        while (presses++ < 4 && !focusedTag().startsWith("category_")) {
            press(KeyEvent.KEYCODE_DPAD_LEFT)
        }
    }

    private fun categoryTags(): List<String> =
        composeRule.onAllNodes(
            SemanticsMatcher("is a category") { tag(it).startsWith("category_") }
        ).fetchSemanticsNodes().sortedBy { it.positionInRoot.y }.map(::tag)

    private fun openSection(section: AppSection) {
        // Any button shows the frame; a page button never moves it on the page.
        press(KeyEvent.KEYCODE_BUTTON_R1)
        press(KeyEvent.KEYCODE_BUTTON_L1)
        val shown = AppSection.entries.first { isSelected(it) }
        repeat(Math.floorMod(section.ordinal - shown.ordinal, AppSection.entries.size)) {
            press(KeyEvent.KEYCODE_BUTTON_R1)
        }
        assertTrue("$section", isSelected(section))
    }

    private fun isSelected(section: AppSection): Boolean =
        composeRule.onNodeWithTag("nav_${section.name.lowercase()}").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Selected) == true

    private fun focus(tag: String) {
        // Some tags are on the card around the element that takes the focus.
        composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.RequestFocus) and
                (hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag)))
        ).onFirst().requestFocus()
        composeRule.waitForIdle()
    }

    private fun focused(): SemanticsNode = composeRule.onNode(isFocused()).fetchSemanticsNode()

    private fun focusedTag(): String =
        generateSequence(focused()) { it.parent }.map(::tag).firstOrNull { it.isNotEmpty() }.orEmpty()

    private fun tag(node: SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.TestTag).orEmpty()

    private fun press(keyCode: Int) {
        composeRule.waitUntil(timeoutMillis = 10_000) { composeRule.activity.hasWindowFocus() }
        instrumentation.sendKeyDownUpSync(keyCode)
        composeRule.waitForIdle()
    }

    private fun resetOptions() {
        AppPreferences.setManageWifi(targetContext, false)
        AppPreferences.setManageBluetooth(targetContext, false)
        AppPreferences.setCustomDelayEnabled(targetContext, false)
        AppPreferences.setSleepGraceMs(targetContext, 0L)
        AppPreferences.setBatteryConditionEnabled(targetContext, false)
        AppPreferences.setNotChargingOnly(targetContext, false)
        AppPreferences.setScheduleEnabled(targetContext, false)
        AppPreferences.setBatterySaverMode(targetContext, AppPreferences.BATTERY_SAVER_IGNORE)
    }

    private fun applyDisplay(widthPx: Int, heightPx: Int, densityDpi: Int) {
        shell("wm size ${widthPx}x${heightPx}")
        shell("wm density $densityDpi")
        composeRule.activityRule.scenario.awaitDisplay(densityDpi)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("top_app_title").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun shell(command: String): String {
        val descriptor: ParcelFileDescriptor =
            instrumentation.uiAutomation.executeShellCommand(command)
        return FileInputStream(descriptor.fileDescriptor).bufferedReader().use { it.readText() }
    }
}
