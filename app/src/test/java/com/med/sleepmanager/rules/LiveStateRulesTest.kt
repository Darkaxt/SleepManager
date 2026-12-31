package com.med.sleepmanager.rules

import com.med.sleepmanager.integration.SyncthingController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveStateRulesTest {
    @Test
    fun nothingIsShownWhileAStateIsUnknown() {
        assertNull(LiveStateRules.tailscale(null))
        assertNull(LiveStateRules.syncthing(null))
        assertNull(LiveStateRules.syncthing(SyncthingController.RuntimeState.UNKNOWN))
        assertNull(LiveStateRules.raOfflineProxy(null))
        assertNull(LiveStateRules.onOff(null))
    }

    @Test
    fun syncthingSaysWhetherItRuns() {
        assertEquals(
            LiveState.RUNNING,
            LiveStateRules.syncthing(SyncthingController.RuntimeState.RUNNING)
        )
        assertEquals(
            LiveState.STOPPED,
            LiveStateRules.syncthing(SyncthingController.RuntimeState.STOPPED)
        )
    }

    @Test
    fun radiosAndPower() {
        assertEquals(LiveState.ON, LiveStateRules.onOff(true))
        assertEquals(LiveState.OFF, LiveStateRules.onOff(false))
        assertEquals(LiveState.CHARGING, LiveStateRules.power(PowerState.CHARGING))
        assertEquals(LiveState.ON_BATTERY, LiveStateRules.power(PowerState.ON_BATTERY))
        assertEquals(LiveState.NOT_CHARGING, LiveStateRules.power(PowerState.PLUGGED_IN_NOT_CHARGING))
    }
}
