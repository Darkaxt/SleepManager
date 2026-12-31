package com.med.sleepmanager

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.AppPreferences
import com.med.sleepmanager.ui.state.HomeEnvironment
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppsToCloseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var chosenBefore = emptySet<String>()

    @Before
    fun setUp() {
        chosenBefore = AppPreferences.closeAppsDuringSleep(context)
        choose(emptySet())
    }

    @After
    fun tearDown() = choose(chosenBefore)

    /** Not counted, but still chosen in case the app is installed again. */
    @Test
    fun uninstalledAppIsMissingAndStaysChosen() {
        val gone = "com.example.uninstalled"
        choose(setOf(gone, context.packageName))

        assertEquals(setOf(gone), HomeEnvironment.read(context).missingAppsToClose)
        assertEquals(setOf(gone, context.packageName), AppPreferences.closeAppsDuringSleep(context))
    }

    private fun choose(packages: Set<String>) {
        (AppPreferences.closeAppsDuringSleep(context) + packages).forEach {
            AppPreferences.setCloseAppDuringSleep(context, it, it in packages)
        }
    }
}
