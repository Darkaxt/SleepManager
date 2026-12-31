package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullScreenRulesTest {
    private val eden =
        "mFocusedApp=ActivityRecord{1bbf129 u0 dev.eden.eden_emulator.nightly/" +
            "org.yuzu.yuzu_emu.activities.EmulationActivity t39 "
    private val hidden = "type=statusBars frame=[0,0][1920,55] visible=false "

    @Test fun readsTheFrontAppAndItsStatusBar() {
        assertEquals(
            FrontWindow("dev.eden.eden_emulator.nightly", statusBarHidden = true),
            FullScreenRules.frontWindow(hidden + eden)
        )
        // Android 13 format; only the first answer describes the display.
        assertEquals(
            FrontWindow("dev.eden.eden_emulator.nightly", statusBarHidden = false),
            FullScreenRules.frontWindow(
                "type=ITYPE_STATUS_BAR frame=[0,0][1080,63] visible=true $eden$hidden"
            )
        )
    }

    @Test fun anUnclearAnswerMeansNoRestore() {
        listOf(null, "", eden, hidden, "mFocusedApp=null $hidden").forEach {
            assertNull(it, FullScreenRules.frontWindow(it))
        }
    }

    @Test fun onlyRestoresOtherAppsInFullScreen() {
        val own = "com.med.sleepmanager"
        assertTrue(FullScreenRules.shouldRestore(FrontWindow("a.b", true), own))
        assertFalse(FullScreenRules.shouldRestore(FrontWindow("a.b", false), own))
        assertFalse(FullScreenRules.shouldRestore(FrontWindow(own, true), own))
    }

    @Test fun onlyTheOdin3IsAffected() {
        listOf("Odin3", "AYN Odin 3").forEach { assertTrue(it, FullScreenRules.isAffectedModel(it)) }
        listOf("Odin2", "AYN Thor", "Pixel 6").forEach {
            assertFalse(it, FullScreenRules.isAffectedModel(it))
        }
    }
}
