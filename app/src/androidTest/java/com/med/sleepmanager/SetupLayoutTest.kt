package com.med.sleepmanager

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.ui.controller.ControllerState
import com.med.sleepmanager.ui.controller.LocalController
import com.med.sleepmanager.ui.screens.RecommendedOption
import com.med.sleepmanager.ui.screens.SetupScreen
import com.med.sleepmanager.ui.theme.SleepManagerTheme
import java.io.File
import java.io.FileInputStream
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** On first launch, both buttons show without scrolling on every console. */
@RunWith(AndroidJUnit4::class)
class SetupLayoutTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val wireless =
        RecommendedOption(R.string.home_wireless, R.string.setup_wireless_helper_description)
    private val batterySaver =
        RecommendedOption(R.string.battery_saver, R.string.setup_battery_saver_description)
    private val pauseSound =
        RecommendedOption(R.string.pause_game, R.string.setup_pause_description)
    private val statusBar =
        RecommendedOption(R.string.restore_full_screen, R.string.setup_status_bar_description)

    @After
    fun resetDisplay() {
        shell("wm size reset")
        shell("wm density reset")
    }

    @Test
    fun square360dp() =
        verify("square360", 720, 720, 320, "RG Rotate", wireless, batterySaver, named = false)

    @Test
    fun square411dp() = verify("square411", 720, 720, 280, "RG Rotate", wireless, named = false)

    @Test
    fun square480dp() = verify("square480", 720, 720, 240, "RG Rotate", wireless)

    @Test
    fun nearlySquareWithThreeOptions() =
        verify("nearlySquare", 1240, 1080, 320, "Pocket Classic", wireless, batterySaver, pauseSound)

    @Test
    fun wide3by2() = verify("wide3by2", 960, 640, 240, "KONKR Pocket Advance", wireless, batterySaver)

    /** Before the Helper and Battery Saver are set up, there is only one option. */
    @Test
    fun wide3by2WithOneOption() = verify("wide3by2one", 960, 640, 240, "KONKR Pocket Advance", wireless)

    @Test
    fun wide3by2WithButtonHints() =
        verify("wide3by2hints", 960, 640, 240, "KONKR Pocket Advance", wireless, batterySaver, controllerInUse = true)

    @Test
    fun wide16by9WithEveryOption() =
        verify("wide16by9", 1920, 1080, 369, "Odin 3", wireless, batterySaver, pauseSound, statusBar)

    /** The button hints take room at the bottom once a button is pressed. */
    @Test
    fun square411dpWithButtonHints() =
        verify("square411hints", 720, 720, 280, "RG Rotate", wireless, controllerInUse = true, named = false)

    @Test
    fun nearlySquareWithButtonHints() =
        verify(
            "nearlySquareHints", 1240, 1080, 320, "Pocket Classic", wireless, batterySaver, pauseSound,
            controllerInUse = true
        )

    @Test
    fun wide4by3() =
        verify("wide4by3", 1280, 960, 320, "Pocket", wireless, batterySaver, pauseSound, controllerInUse = true)

    /** Just tall enough for the larger text, with every option. */
    @Test
    fun largerTextWithEveryOption() =
        verify(
            "largerText", 1920, 1112, 320, "Odin 3", wireless, batterySaver, pauseSound, statusBar,
            controllerInUse = true
        )

    /** As narrow as side by side gets, with the larger text. */
    @Test
    fun narrowLargerText() =
        verify(
            "narrowLargerText", 1280, 1168, 320, "KONKR Pocket Advance", wireless, batterySaver, pauseSound,
            statusBar, controllerInUse = true
        )

    @Test
    fun squareWithButtonHints() =
        verify("square480hints", 720, 720, 240, "RG Rotate", wireless, batterySaver, controllerInUse = true)

    @Test
    fun phone() = verify("phone", 1080, 2400, 420, "phone", wireless, batterySaver, pauseSound)

    @Test
    fun wide16by9WithLargeFont() =
        verify(
            "wide16by9font", 1920, 1080, 369, "Odin 3", wireless, batterySaver, pauseSound, statusBar,
            fontScale = 1.3f
        )

    @Test
    fun squareWithLargeFont() =
        verify("square480font", 720, 720, 240, "RG Rotate", wireless, batterySaver, fontScale = 1.3f, named = false)

    /** Low or unusual screens, with the button hints: the most there is to show. */
    @Test
    fun otherFormats() {
        listOf(
            Triple(640, 480, 240),
            Triple(640, 480, 200),
            Triple(854, 480, 240),
            Triple(960, 720, 320),
            Triple(1280, 720, 320),
            Triple(1280, 800, 240),
            Triple(1920, 1080, 480),
            Triple(2400, 1080, 420),
            Triple(1080, 1080, 480),
            Triple(1080, 1240, 400),
            Triple(480, 640, 240)
        ).forEach { (width, height, density) ->
            verify(
                "${width}x$height-$density", width, height, density, "Pocket", wireless, batterySaver, pauseSound,
                controllerInUse = true, named = false
            )
        }
    }

    private fun verify(
        name: String,
        widthPx: Int,
        heightPx: Int,
        densityDpi: Int,
        device: String,
        vararg options: RecommendedOption,
        controllerInUse: Boolean = false,
        fontScale: Float = 1f,
        named: Boolean = true
    ) {
        applyDisplay(widthPx, heightPx, densityDpi)
        // Android can restart the activity a little after the display changes: show the page again then.
        for (attempt in 1..3) {
            var shownBy: MainActivity? = null
            var current: MainActivity? = null
            composeRule.activityRule.scenario.onActivity { activity ->
                shownBy = activity
                activity.setContent { Page(options.toList(), device, controllerInUse, fontScale) }
            }
            composeRule.activityRule.scenario.awaitDisplay(densityDpi)
            composeRule.activityRule.scenario.onActivity { current = it }
            if (current === shownBy) break
        }
        composeRule.waitForIdle()
        save(name)
        val hidden =
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .fetchSemanticsNodes()
                .maxOf { it.config[SemanticsProperties.VerticalScrollAxisRange].maxValue() }
        // Rounding can leave one pixel.
        assertTrue("$name: $hidden pixels to scroll", hidden <= 1f)
        composeRule.onNodeWithTag("use_recommended").assertIsDisplayed()
        composeRule.onNodeWithTag("choose_myself").assertIsDisplayed()
        if (controllerInUse) {
            composeRule.onNode(isFocused() and hasAnyAncestor(hasTestTag("use_recommended"))).assertIsDisplayed()
        }
        if (named) composeRule.onNodeWithTag("setup_name").assertIsDisplayed()
    }

    @Composable
    private fun Page(options: List<RecommendedOption>, device: String, controllerInUse: Boolean, fontScale: Float) {
        CompositionLocalProvider(
            LocalController provides remember { ControllerState() }.apply { active = controllerInUse },
            LocalDensity provides Density(LocalDensity.current.density, fontScale)
        ) {
            SleepManagerTheme(useSystemColors = false, largerText = device == "Pocket Classic") {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SetupScreen(options, onUseRecommended = {}, onChooseMyself = {}, device = device)
                }
            }
        }
    }

    private fun applyDisplay(widthPx: Int, heightPx: Int, densityDpi: Int) {
        shell("wm size ${widthPx}x$heightPx")
        shell("wm density $densityDpi")
        composeRule.activityRule.scenario.awaitDisplay(densityDpi)
    }

    private fun shell(command: String): String {
        val descriptor =
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return FileInputStream(descriptor.fileDescriptor)
            .bufferedReader()
            .use { it.readText() }
            .also { descriptor.close() }
    }

    private fun save(name: String) {
        val directory =
            File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "setup-screenshots")
                .apply { mkdirs() }
        val image = composeRule.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
