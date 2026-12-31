package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySaverAccessTest {
    @Test
    fun directControlIsAlwaysPreferred() {
        assertEquals(
            BatterySaverAccess.DIRECT,
            BatterySaverAccess.of(directControl = true, permissionGranted = true, setupPageAvailable = true)
        )
    }

    @Test
    fun thePermissionIsEnoughOnAnyDevice() {
        assertEquals(
            BatterySaverAccess.PERMISSION,
            BatterySaverAccess.of(directControl = false, permissionGranted = true, setupPageAvailable = false)
        )
    }

    @Test
    fun setupIsOnlyOfferedWhereItCanBeDone() {
        assertEquals(
            BatterySaverAccess.NEEDS_SETUP,
            BatterySaverAccess.of(directControl = false, permissionGranted = false, setupPageAvailable = true)
        )
        assertEquals(
            BatterySaverAccess.NONE,
            BatterySaverAccess.of(directControl = false, permissionGranted = false, setupPageAvailable = false)
        )
    }

    @Test
    fun batterySaverIsNotReadyBeforeItsSetup() {
        assertTrue(BatterySaverAccess.DIRECT.ready)
        assertTrue(BatterySaverAccess.PERMISSION.ready)
        assertFalse(BatterySaverAccess.NEEDS_SETUP.ready)
        assertFalse(BatterySaverAccess.NONE.ready)
    }
}
