package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WirelessSetupRulesTest {
    @Test
    fun nothingIsMissingWhenEverythingWantedIsReady() {
        assertFalse(WirelessSetupRules.setupNeeded(true, true, true, true))
        assertNull(WirelessSetupRules.skippedEvent(true, true, true, true))
    }

    @Test
    fun whatTheUserDidNotAskForIsNotMissing() {
        assertFalse(WirelessSetupRules.setupNeeded(false, false, false, false))
        assertNull(WirelessSetupRules.skippedEvent(false, false, false, false))
    }

    @Test
    fun namesOnlyWhatWasSkipped() {
        assertTrue(WirelessSetupRules.setupNeeded(true, false, true, true))
        assertEquals(
            "Sleep → wireless setup incomplete · Wi-Fi",
            WirelessSetupRules.skippedEvent(true, false, true, true)
        )
        assertEquals(
            "Sleep → wireless setup incomplete · Bluetooth",
            WirelessSetupRules.skippedEvent(false, false, true, false)
        )
        assertEquals(
            "Sleep → wireless setup incomplete · Wi-Fi and Bluetooth",
            WirelessSetupRules.skippedEvent(true, false, true, false)
        )
    }
}
