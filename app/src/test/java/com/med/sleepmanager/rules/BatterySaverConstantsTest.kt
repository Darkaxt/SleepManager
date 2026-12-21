package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySaverConstantsTest {
    @Test fun emptyOrMissingSettingOnlyDisablesNightMode() {
        assertEquals("enable_night_mode=false", BatterySaverConstants.withNightModeDisabled(null))
        assertEquals("enable_night_mode=false", BatterySaverConstants.withNightModeDisabled(""))
    }

    @Test fun otherKeysAreKept() {
        assertEquals(
            "vibration_disabled=true,animation_disabled=false,enable_night_mode=false",
            BatterySaverConstants.withNightModeDisabled(
                "vibration_disabled=true,animation_disabled=false"
            )
        )
    }

    @Test fun existingNightModeValueIsReplaced() {
        assertEquals(
            "aod_disabled=true,enable_night_mode=false",
            BatterySaverConstants.withNightModeDisabled("enable_night_mode=true,aod_disabled=true")
        )
    }

    @Test fun unusualValuesAreLeftAlone() {
        assertNull(BatterySaverConstants.withNightModeDisabled("a=1, b=2 ;rm"))
        assertNull(BatterySaverConstants.withNightModeDisabled("key=\"quoted\""))
    }

    @Test fun detectsWhenNightModeIsAlreadyDisabled() {
        assertTrue(BatterySaverConstants.isNightModeDisabled("x=1,enable_night_mode=false"))
        assertTrue(BatterySaverConstants.isNightModeDisabled("enable_night_mode=FALSE"))
        assertFalse(BatterySaverConstants.isNightModeDisabled("enable_night_mode=true"))
        assertFalse(BatterySaverConstants.isNightModeDisabled(null))
    }
}
