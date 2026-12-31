package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class RadioTextRulesTest {
    @Test fun aRadioThatIsOnTurnsOffThenComesBack() {
        assertEquals(
            SleepEffect.CHANGED_THEN_BACK,
            RadioTextRules.effect(managed = true, on = true, onDuringSleep = false)
        )
    }

    @Test fun aRadioThatIsAlreadyOffIsNeverPromisedToComeBack() {
        assertEquals(
            SleepEffect.ALREADY_THERE,
            RadioTextRules.effect(managed = true, on = false, onDuringSleep = false)
        )
    }

    @Test fun batterySaverFollowsTheOppositeRule() {
        assertEquals(
            SleepEffect.CHANGED_THEN_BACK,
            RadioTextRules.effect(managed = true, on = false, onDuringSleep = true)
        )
        assertEquals(
            SleepEffect.ALREADY_THERE,
            RadioTextRules.effect(managed = true, on = true, onDuringSleep = true)
        )
    }

    @Test fun anUnknownStateIsNotGuessed() {
        assertEquals(
            SleepEffect.CHANGED_STATE_UNKNOWN,
            RadioTextRules.effect(managed = true, on = null, onDuringSleep = false)
        )
    }

    @Test fun anOptionThatIsOffChangesNothing() {
        listOf(true, false, null).forEach { on ->
            assertEquals(
                SleepEffect.LEFT_ALONE,
                RadioTextRules.effect(managed = false, on = on, onDuringSleep = false)
            )
        }
    }
}
