package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateFlowRulesTest {
    @Test fun theHelperIsInstalledBeforeTheAppThatClosesItself() {
        assertEquals(
            listOf(UpdateTarget.HELPER, UpdateTarget.APP),
            UpdateFlowRules.order(app = true, helper = true)
        )
        assertEquals(listOf(UpdateTarget.APP), UpdateFlowRules.order(app = true, helper = false))
        assertEquals(listOf(UpdateTarget.HELPER), UpdateFlowRules.order(app = false, helper = true))
    }

    @Test fun anUpdateNotificationIsAnsweredOnlyOnce() {
        assertTrue(UpdateFlowRules.opensUpdates(requested = true, restored = false, fromRecentApps = false))
        assertFalse(UpdateFlowRules.opensUpdates(requested = true, restored = true, fromRecentApps = false))
        assertFalse(UpdateFlowRules.opensUpdates(requested = true, restored = false, fromRecentApps = true))
        assertFalse(UpdateFlowRules.opensUpdates(requested = false, restored = false, fromRecentApps = false))
    }

    @Test fun leavingTheInstallerSaysWhy() {
        assertEquals(
            InstallerOutcome.INSTALLED,
            UpdateFlowRules.outcome(stillNeeded = false, installsAllowed = true)
        )
        assertEquals(
            InstallerOutcome.NOT_ALLOWED,
            UpdateFlowRules.outcome(stillNeeded = true, installsAllowed = false)
        )
        assertEquals(
            InstallerOutcome.NOT_INSTALLED,
            UpdateFlowRules.outcome(stillNeeded = true, installsAllowed = true)
        )
    }

    @Test fun theProgressIsOnlyShownWhenTheSizeIsKnown() {
        assertEquals(43, UpdateFlowRules.percent(received = 430, total = 1_000))
        assertEquals(100, UpdateFlowRules.percent(received = 1_200, total = 1_000))
        assertNull(UpdateFlowRules.percent(received = 430, total = -1))
        assertNull(UpdateFlowRules.percent(received = 430, total = 0))
    }

    @Test fun theLastCheckHasAReadableAge() {
        val now = 10_000_000_000L
        val minute = 60_000L
        assertEquals(CheckAge.JUST_NOW to 0, CheckAgeRules.age(now - 59_000, now))
        assertEquals(CheckAge.MINUTES to 5, CheckAgeRules.age(now - 5 * minute, now))
        assertEquals(CheckAge.HOURS to 23, CheckAgeRules.age(now - 23 * 60 * minute, now))
        assertEquals(CheckAge.DAYS to 2, CheckAgeRules.age(now - 50 * 60 * minute, now))
        // The clock went back since the check.
        assertEquals(CheckAge.JUST_NOW to 0, CheckAgeRules.age(now + minute, now))
    }
}
