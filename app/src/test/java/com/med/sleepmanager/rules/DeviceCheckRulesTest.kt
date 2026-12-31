package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCheckRulesTest {
    private val ready =
        DeviceCheckFacts(
            directAccess = true,
            helperInstalled = false,
            helperUnrestricted = false,
            helperWifiAllowed = false,
            batteryUnrestricted = true,
            notificationsAllowed = true,
            unusedAppRestrictionsOff = true,
            exactAlarmsAllowed = null,
            cleanerProtected = null,
            cleanerActive = true,
            duraSpeedOff = null,
            duraSpeedPresent = false,
            lidSensorReadable = null
        )

    private fun ids(facts: DeviceCheckFacts) = DeviceCheckRules.items(facts).map { it.id }

    @Test
    fun directAccessNeverAsksForTheHelper() {
        val items = DeviceCheckRules.items(ready)
        assertEquals(0, DeviceCheckRules.problems(items))
        assertTrue(items.none { it.id.name.startsWith("HELPER") })
    }

    @Test
    fun helperStepsAppearOneAfterTheOther() {
        val none = ready.copy(directAccess = false)
        assertTrue(DeviceCheckId.HELPER in ids(none))
        assertTrue(DeviceCheckId.HELPER_WIFI !in ids(none))
        assertTrue(DeviceCheckId.HELPER_WIFI in ids(none.copy(helperInstalled = true)))
    }

    @Test
    fun problemsComeFirst() {
        val items = DeviceCheckRules.items(ready.copy(notificationsAllowed = false, cleanerProtected = false))
        assertEquals(DeviceCheckId.NOTIFICATIONS, items.first().id)
        assertEquals(
            DeviceCheckId.CLEANER,
            items.first { it.id.group == DeviceCheckGroup.FIRMWARE }.id
        )
        assertEquals(2, DeviceCheckRules.problems(items))
    }

    @Test
    fun aCleanerThatIsTurnedOffIsNotAProblem() {
        val off = ready.copy(cleanerProtected = false, cleanerActive = false)
        assertTrue(DeviceCheckId.CLEANER !in ids(off))
        assertEquals(1, DeviceCheckRules.problems(DeviceCheckRules.items(off.copy(cleanerActive = true))))
        assertTrue(DeviceCheckId.CLEANER in ids(off.copy(cleanerProtected = true)))
    }

    @Test
    fun aFixedProblemLeadsToTheNextOne() {
        fun next(facts: DeviceCheckFacts, focused: String?) =
            DeviceCheckRules.nextAfterFix(DeviceCheckRules.items(facts), focused)

        val left = ready.copy(cleanerProtected = false)
        assertEquals(DeviceCheckId.CLEANER, next(left, "UNUSED_APP_RESTRICTIONS"))
        assertEquals(null, next(left, "CLEANER"))
        assertEquals(null, next(left, "WIRELESS"))
        assertEquals(null, next(left, null))
        assertEquals(null, next(ready, "UNUSED_APP_RESTRICTIONS"))
    }

    @Test
    fun unknownDuraSpeedIsNotCountedAsAProblem() {
        val items = DeviceCheckRules.items(ready.copy(duraSpeedPresent = true))
        assertEquals(DeviceCheckStatus.CHECK, items.first { it.id == DeviceCheckId.DURASPEED }.status)
        assertEquals(0, DeviceCheckRules.problems(items))
        assertEquals(
            1,
            DeviceCheckRules.problems(
                DeviceCheckRules.items(ready.copy(duraSpeedPresent = true, duraSpeedOff = false))
            )
        )
    }

    @Test fun thePageOpensOnTheFirstProblem() {
        val items = listOf(
            DeviceCheckItem(DeviceCheckId.BATTERY, DeviceCheckStatus.OK),
            DeviceCheckItem(DeviceCheckId.DURASPEED, DeviceCheckStatus.CHECK),
            DeviceCheckItem(DeviceCheckId.HELPER, DeviceCheckStatus.FIX)
        )
        assertEquals(DeviceCheckId.HELPER, DeviceCheckRules.firstProblem(items))
        assertEquals(null, DeviceCheckRules.firstProblem(items.take(2)))
    }
}
