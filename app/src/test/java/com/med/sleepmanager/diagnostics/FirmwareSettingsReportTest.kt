package com.med.sleepmanager.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareSettingsReportTest {
    @Test
    fun knownVendorSettingsAreListed() {
        listOf(
            "auto_clean_processes",
            "auto_clean_ignored_packages",
            "app_whiteList",
            "setting.duraspeed.enabled",
            "is_charging_separation"
        ).forEach { assertTrue(it, FirmwareSettingsReport.matches(it)) }
    }

    @Test
    fun unrelatedSettingsAreLeftOut() {
        listOf("screen_brightness", "android_id", "bluetooth_address", "default_input_method")
            .forEach { assertFalse(it, FirmwareSettingsReport.matches(it)) }
    }

    @Test
    fun valuesStayOnOneShortLine() {
        assertEquals("a = one two", FirmwareSettingsReport.format("a", " one\n two "))
        assertEquals("a = (empty)", FirmwareSettingsReport.format("a", null))
        assertEquals(165, FirmwareSettingsReport.format("a", "x".repeat(500)).length)
    }
}
