package com.med.sleepmanager.device

import org.junit.Assert.assertEquals
import org.junit.Test

class BatterySaverSetupTest {
    @Test
    fun theScriptOnlyGivesTheBatterySaverPermission() {
        assertEquals(
            listOf(
                "pm grant com.med.sleepmanager android.permission.WRITE_SECURE_SETTINGS 2>&1 | cat > /dev/null"
            ),
            BatterySaverSetup.script("com.med.sleepmanager").trim().lines()
        )
    }
}
