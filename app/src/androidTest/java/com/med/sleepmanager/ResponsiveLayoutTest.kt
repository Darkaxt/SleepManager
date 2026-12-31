package com.med.sleepmanager

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.AppPreferences
import java.io.FileInputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The same pages on every screen shape SleepManager is used on. */
@RunWith(AndroidJUnit4::class)
class ResponsiveLayoutTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    @Before
    fun finishSetup() {
        AppPreferences.setSetupComplete(instrumentation.targetContext, true)
    }

    @After
    fun resetDisplay() {
        shell("wm size reset")
        shell("wm density reset")
        AppPreferences.setSetupComplete(instrumentation.targetContext, false)
    }

    @Test
    fun phone360dp_portrait() = verify(945, 2100, 420, sideMenu = false)

    @Test
    fun phone411dp_portrait() = verify(1080, 2400, 420, sideMenu = false)

    @Test
    fun tablet600dp_portrait() = verify(1200, 1920, 320, sideMenu = true)

    @Test
    fun handheld16by9() = verify(1920, 1080, 370, sideMenu = true)

    @Test
    fun handheld4by3() = verify(1280, 960, 320, sideMenu = true)

    @Test
    fun handheldSquare() = verify(960, 960, 320, sideMenu = false)

    @Test
    fun handheldSmall4by3() = verify(960, 720, 320, sideMenu = false)

    private fun verify(widthPx: Int, heightPx: Int, densityDpi: Int, sideMenu: Boolean) {
        applyDisplay(widthPx, heightPx, densityDpi)

        composeRule.onNodeWithTag("top_app_title").assertIsDisplayed()
        composeRule.onNodeWithTag("last_sleep").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_options").performScrollTo().assertIsDisplayed()
        val shown = if (sideMenu) "side_navigation" else "bottom_navigation"
        val hidden = if (sideMenu) "bottom_navigation" else "side_navigation"
        composeRule.onNodeWithTag(shown).assertIsDisplayed()
        composeRule.onNodeWithTag(hidden).assertDoesNotExist()

        listOf("about", "activity_log", "stats", "sleep", "home").forEach { page ->
            // Only the side menu scrolls, on very low screens.
            val item = composeRule.onNodeWithTag("nav_$page")
            if (sideMenu) item.performScrollTo()
            item.assertIsDisplayed()
        }
        val widths =
            listOf("home", "sleep", "stats", "activity_log", "about").map { page ->
                composeRule.onNodeWithTag("nav_$page").fetchSemanticsNode().boundsInRoot.width
            }
        assertEquals("Every page has the same room in the menu", widths.max(), widths.min(), 2f)

        composeRule.onNodeWithTag("nav_sleep").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_conditions").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delay_increase").performScrollTo().assertIsDisplayed()
        val value = composeRule.onNodeWithTag("delay_value").fetchSemanticsNode().boundsInRoot
        assertTrue("The delay wraps into a narrow column: $value", value.width > value.height)
    }

    private fun applyDisplay(widthPx: Int, heightPx: Int, densityDpi: Int) {
        shell("wm size ${widthPx}x$heightPx")
        shell("wm density $densityDpi")
        composeRule.activityRule.scenario.awaitDisplay(densityDpi)

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("quick_options").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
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
