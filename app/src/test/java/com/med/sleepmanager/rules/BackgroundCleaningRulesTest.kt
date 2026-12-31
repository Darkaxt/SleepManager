package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackgroundCleaningRulesTest {
    @Test
    fun readsTheFirmwareList() {
        assertEquals(emptyList<String>(), BackgroundCleaningRules.parse(null))
        assertEquals(emptyList<String>(), BackgroundCleaningRules.parse("null"))
        assertEquals(listOf("a.b", "c.d"), BackgroundCleaningRules.parse(" a.b, c.d ,"))
    }

    @Test
    fun neverWritesUnexpectedContent() {
        assertEquals("a.b,c.d", BackgroundCleaningRules.format(listOf("a.b", "c.d")))
        assertEquals("", BackgroundCleaningRules.format(emptyList()))
        assertNull(BackgroundCleaningRules.format(listOf("a.b", "x; reboot")))
    }
}
