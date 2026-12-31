package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamePauseRulesTest {
    private fun app(
        name: String = "org.example.emulator",
        system: Boolean = false,
        home: Boolean = false,
        category: Int = -1
    ) = OpenAppTraits(name, system, home, category)

    @Test fun readsTheFocusedAppOnEveryDisplay() {
        val output =
            "mFocusedApp=ActivityRecord{7a22148 u0 dev.eden.eden_emulator/org.yuzu.Emu t8 " +
                "mFocusedApp=ActivityRecord{3c7f832 u0 org.example.second/.Main mFocusedApp=null "
        assertEquals(
            listOf("dev.eden.eden_emulator", "org.example.second"),
            GamePauseRules.focusedPackages(output)
        )
        assertEquals(emptyList<String>(), GamePauseRules.focusedPackages(null))
        assertEquals(emptyList<String>(), GamePauseRules.focusedPackages("mFocusedApp=null"))
    }

    @Test fun onlyPlainPackageNamesAreAccepted() {
        assertTrue(GamePauseRules.isSafePackageName("com.retroarch.aarch64"))
        listOf("", "single", "a.b;reboot", "a.b c", "a.\$(x)", "../a.b").forEach {
            assertFalse(it, GamePauseRules.isSafePackageName(it))
        }
    }

    @Test fun emulatorsWithoutACategoryAndGamesArePaused() {
        assertTrue(GamePauseRules.canPause(app(), emptySet()))
        assertTrue(GamePauseRules.canPause(app(category = 0), emptySet()))
        assertTrue(GamePauseRules.canPause(app(system = true, category = 0), emptySet()))
    }

    @Test fun appsThatMustKeepRunningAreLeftAlone() {
        assertFalse(GamePauseRules.canPause(app(home = true), emptySet()))
        assertFalse(GamePauseRules.canPause(app(system = true), emptySet()))
        listOf(1, 2, 6).forEach {
            assertFalse(GamePauseRules.canPause(app(category = it), emptySet()))
        }
        assertFalse(GamePauseRules.canPause(app(), setOf("org.example.emulator")))
    }

    @Test fun onlyAppsTheUserInstalledAreReportedAsLeftRunning() {
        assertTrue(GamePauseRules.worthReportingWhenLeftRunning(app(category = 1)))
        assertFalse(GamePauseRules.worthReportingWhenLeftRunning(app(home = true)))
        assertFalse(GamePauseRules.worthReportingWhenLeftRunning(app(system = true)))
        assertFalse(GamePauseRules.worthReportingWhenLeftRunning(app(system = true, home = true)))
    }
}
