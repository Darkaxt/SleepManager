package com.med.sleepmanager.rules

import com.med.sleepmanager.rules.BatteryPercentRules.Used
import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryPercentRulesTest {
    @Test
    fun level_hasOneDecimalBelowFull() {
        assertEquals("99.4", BatteryPercentRules.level(99, 99.44))
        assertEquals("98.7", BatteryPercentRules.level(99, 98.7))
    }

    @Test
    fun level_isWholeWhenFull() {
        assertEquals("100", BatteryPercentRules.level(100, 99.4))
        assertEquals("100", BatteryPercentRules.level(100, null))
    }

    @Test
    fun level_neverSaysFullBeforeAndroidDoes() {
        assertEquals("99.9", BatteryPercentRules.level(99, 99.98))
    }

    @Test
    fun level_followsAndroidWhenTheGaugeDisagreesOrIsMissing() {
        assertEquals("62", BatteryPercentRules.level(62, 66.0))
        assertEquals("62", BatteryPercentRules.level(62, null))
        assertEquals("62", BatteryPercentRules.level(62, 62.0))
    }

    @Test
    fun used_isMeasuredInsteadOfCountingWholeSteps() {
        // From 100% to 99% in the status bar, but 23 mAh of 7915.
        assertEquals(Used("0.3", false), BatteryPercentRules.used(1, 0.29))
        assertEquals(Used("0.4", false), BatteryPercentRules.used(0, 0.42))
        assertEquals(Used("12.5", false), BatteryPercentRules.used(12, 12.46))
    }

    @Test
    fun used_saysLessThanForAlmostNothing() {
        assertEquals(Used("0.1", true), BatteryPercentRules.used(0, 0.04))
        assertEquals(Used("1", true), BatteryPercentRules.used(0, null))
    }

    @Test
    fun used_followsAndroidWhenTheGaugeDisagreesOrIsMissing() {
        assertEquals(Used("8", false), BatteryPercentRules.used(8, 3.0))
        assertEquals(Used("8", false), BatteryPercentRules.used(8, null))
        assertEquals(Used("2", false), BatteryPercentRules.used(2, 2.0))
    }
}
