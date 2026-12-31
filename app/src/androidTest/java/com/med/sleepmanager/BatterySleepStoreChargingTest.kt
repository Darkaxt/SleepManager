package com.med.sleepmanager

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.BatterySleepStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** A sleep that ends because the device is plugged in was still on battery. */
@RunWith(AndroidJUnit4::class)
class BatterySleepStoreChargingTest {
    private val hour = 3_600_000L
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()
    private val prefs
        get() = instrumentation.targetContext
            .getSharedPreferences("battery_sleep_stats", Context.MODE_PRIVATE)

    @Before
    fun fallAsleepOnBattery() {
        prefs.edit().clear().commit()
        battery("unplug")
        // "unplug" leaves the status on charging.
        battery("set status 3")
        battery("set level 80")
        waitFor { !it.charging && it.percent == 80 }
        BatterySleepStore.beginSession(instrumentation.targetContext)
        moveBack("start_time", 8 * hour)
    }

    @After
    fun cleanUp() {
        battery("reset")
        prefs.edit().clear().commit()
    }

    @Test
    fun pluggedInAtTheWake() {
        plugInAt(level = 77)
        BatterySleepStore.noteCharging(instrumentation.targetContext)
        battery("set level 78")
        waitFor { it.percent == 78 }

        val session = finish()
        assertFalse(session.chargedDuringSleep)
        // What the charger gave back before the wake is left out.
        assertEquals(77, session.endPercent)
        assertEquals(3, session.drainPercent)
    }

    @Test
    fun wokenBeforeTheChargerIsAnnounced() {
        plugInAt(level = 77)

        val session = finish()
        assertFalse(session.chargedDuringSleep)
        assertEquals(3, session.drainPercent)
    }

    @Test
    fun pluggedInDuringTheSleep() {
        plugInAt(level = 77)
        BatterySleepStore.noteCharging(instrumentation.targetContext)
        moveBack("plugged_in_elapsed_ms", 10 * 60_000L)
        battery("set level 95")
        waitFor { it.percent == 95 }

        val session = finish()
        assertTrue(session.chargedDuringSleep)
        assertEquals(95, session.endPercent)
    }

    private fun plugInAt(level: Int) {
        battery("set level $level")
        battery("set usb 1")
        waitFor { it.charging && it.percent == level }
    }

    private fun finish() =
        checkNotNull(BatterySleepStore.finishSession(instrumentation.targetContext))

    private fun moveBack(key: String, byMs: Long) {
        prefs.edit().putLong(key, prefs.getLong(key, 0L) - byMs).commit()
    }

    private fun waitFor(ready: (BatterySleepStore.BatterySnapshot) -> Boolean) {
        repeat(50) {
            if (ready(BatterySleepStore.currentSnapshot(instrumentation.targetContext))) return
            Thread.sleep(100)
        }
        error("the battery did not change")
    }

    private fun battery(command: String) {
        ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand("dumpsys battery $command")
        ).use { it.readBytes() }
    }
}
