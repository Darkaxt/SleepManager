package com.med.sleepmanager.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRequestRulesTest {
    private fun answer(
        allowed: Boolean = false,
        before: Boolean = false,
        after: Boolean = false,
        ms: Long = 200L
    ) = NotificationAnswer(allowed, before, after, ms)

    @Test fun settingsOpenWhenAndroidNoLongerAsks() {
        assertTrue(NotificationRequestRules.needsSettings(answer()))
    }

    @Test fun nothingMoreIsAskedOnceAllowed() {
        assertFalse(NotificationRequestRules.needsSettings(answer(allowed = true)))
    }

    @Test fun someoneWhoJustRefusedIsLeftAlone() {
        // First refusal, then the second and last one.
        assertFalse(NotificationRequestRules.needsSettings(answer(after = true)))
        assertFalse(NotificationRequestRules.needsSettings(answer(before = true)))
    }

    @Test fun closingTheQuestionIsNotAnAutomaticRefusal() {
        assertFalse(NotificationRequestRules.needsSettings(answer(ms = 1_500L)))
    }
}
