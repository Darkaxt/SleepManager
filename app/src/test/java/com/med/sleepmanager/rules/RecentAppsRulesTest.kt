package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentAppsRulesTest {
    private val android15 =
        """
          * Recent #0: Task{ee353a6 #118 type=home I=com.example.home/.HomeActivity}
            mActivityComponent=com.example.home/.HomeActivity
          * Recent #1: Task{9a92566 #119 type=standard A=1000:custom.affinity}
            mActivityComponent=org.example.emulator/.MainActivity
          * Recent #2: Task{49bc112 #117 type=undefined A=10209:org.example.emulator}
            mActivityComponent=org.example.emulator/.GameActivity
          * Recent #3: Task{110e0e3 #116 type=standard A=10208:org.example.emulator.nightly}
            mActivityComponent=org.example.emulator.nightly/org.example.emulator.MainActivity
        """.trimIndent()

    @Test fun findsEveryCardOfTheAppAndNoOther() {
        assertEquals(listOf(119, 117), RecentAppsRules.taskIds(android15, "org.example.emulator"))
        assertEquals(listOf(116), RecentAppsRules.taskIds(android15, "org.example.emulator.nightly"))
        assertEquals(emptyList<Int>(), RecentAppsRules.taskIds(android15, "org.example"))
    }

    @Test fun readsAnAnswerOnOneLine() {
        val output = android15.lines().joinToString(" ") { it.trim() }
        assertEquals(listOf(119, 117), RecentAppsRules.taskIds(output, "org.example.emulator"))
    }

    @Test fun readsTheLongerAndroid12Lines() {
        val output =
            "  * Recent #1: Task{c1623c4 #174 type=standard A=1000:org.example.emulator U=0 " +
                "visible=false mode=fullscreen translucent=true sz=0}\n" +
                "    mActivityComponent=org.example.emulator/.MainActivity"
        assertEquals(listOf(174), RecentAppsRules.taskIds(output, "org.example.emulator"))
    }

    @Test fun neverTouchesTheHomeScreenOrAnUnreadableAnswer() {
        assertEquals(emptyList<Int>(), RecentAppsRules.taskIds(android15, "com.example.home"))
        listOf(null, "", "Recent #", "Recent #0: Task{ee353a6 #12 type=standard}").forEach {
            assertEquals(emptyList<Int>(), RecentAppsRules.taskIds(it, "org.example.emulator"))
        }
    }

    @Test fun onlyFromAndroid12() {
        assertFalse(RecentAppsRules.canRemove(30))
        assertTrue(RecentAppsRules.canRemove(31))
    }
}
