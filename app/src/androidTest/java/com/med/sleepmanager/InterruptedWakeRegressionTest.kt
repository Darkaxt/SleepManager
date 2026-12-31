package com.med.sleepmanager

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.med.sleepmanager.data.SleepCycleStore
import com.med.sleepmanager.integration.TailscaleTargetPolicy
import com.med.sleepmanager.integration.TailscaleTransactionToken
import com.med.sleepmanager.integration.connector.SyncthingConnector
import com.med.sleepmanager.integration.connector.TailscaleConnector
import com.med.sleepmanager.service.UninstalledAppRestores
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The device goes back to sleep before every app is restored. */
@RunWith(AndroidJUnit4::class)
class InterruptedWakeRegressionTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val restoreToken =
        TailscaleTransactionToken.restore(TailscaleTargetPolicy.TAILDNS_PACKAGE)

    @Before
    @After
    fun resetState() = SleepCycleStore.clear(context)

    private fun begin() =
        SleepCycleStore.begin(
            context = context,
            helperExpected = true,
            wifiManaged = true,
            bluetoothManaged = true
        )

    @Test
    fun nextSleep_isNewButKeepsTheAppsStillToRestore() {
        val first = begin()
        SleepCycleStore.markHelperSleepRequested(context)
        SleepCycleStore.recordConnectorChange(
            context, TailscaleConnector.id, restoreToken
        )
        assertFalse(SleepCycleStore.current(context).wakeStarted)

        SleepCycleStore.markWakeStarted(context)
        SleepCycleStore.markHelperRestored(context)
        SleepCycleStore.markRestoreProblem(context, "Tailscale")
        assertTrue(SleepCycleStore.current(context).wakeStarted)
        assertFalse(SleepCycleStore.completeIfRestored(context))

        Thread.sleep(5)
        val second = begin()
        assertTrue(second.cycleId > first.cycleId)
        assertFalse(second.wakeStarted)
        assertFalse(second.helperSleepRequested)
        assertFalse(second.helperRestored)
        assertEquals(null, SleepCycleStore.restoreProblem(context))
        assertEquals(
            restoreToken,
            SleepCycleStore.connectorChange(context, TailscaleConnector.id)?.restoreToken
        )
    }

    @Test
    fun wakeWithoutSleep_leavesNothingBehind() {
        SleepCycleStore.markWakeStarted(context)
        assertFalse(SleepCycleStore.current(context).wakeStarted)
    }

    @Test
    fun uninstalledApps_areNotWaitedFor() {
        begin()
        SleepCycleStore.markHelperRestored(context)
        SleepCycleStore.recordConnectorChange(
            context, SyncthingConnector.id, "confirmed:com.example.absent.app"
        )
        UninstalledAppRestores.forget(context, "Wake")
        assertFalse(SleepCycleStore.hasConnectorChange(context, SyncthingConnector.id))

        // An installed package stays on the list.
        SleepCycleStore.recordConnectorChange(
            context, SyncthingConnector.id, "confirmed:${context.packageName}"
        )
        UninstalledAppRestores.forget(context, "Wake")
        assertTrue(SleepCycleStore.hasConnectorChange(context, SyncthingConnector.id))
    }
}
