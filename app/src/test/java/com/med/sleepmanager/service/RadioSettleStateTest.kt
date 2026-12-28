package com.med.sleepmanager.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RadioSettleStateTest {
    private val state = RadioSettleState()

    @Test
    fun nothingRestored_neverWaitsOrReadsRadios() {
        val read = { fail("radio must not be read"); null }
        assertFalse(state.shouldWait(1L, read, read))

        state.onRestored(now = 1L, wifi = false, bluetooth = false)
        assertFalse(state.shouldWait(2L, read, read))
    }

    @Test
    fun restoredRadios_areWaitedForUntilBothAreOn() {
        state.onRestored(now = 1_000L, wifi = true, bluetooth = true)

        assertTrue(state.shouldWait(1_100L, { false }, { false }))
        assertTrue(state.shouldWait(1_400L, { true }, { null }))
        assertFalse(state.shouldWait(1_700L, { true }, { true }))
    }

    @Test
    fun radioSeenOnOnce_isNotWaitedForAgain() {
        state.onRestored(now = 1_000L, wifi = true, bluetooth = false)

        assertFalse(state.shouldWait(1_100L, { true }, { false }))
        assertFalse(state.shouldWait(1_200L, { false }, { false }))
    }

    @Test
    fun radioThatStaysOff_onlyDelaysUntilTheDeadline() {
        state.onRestored(now = 1_000L, wifi = true, bluetooth = true)
        val deadline = 1_000L + RadioSettleState.TIMEOUT_MS

        assertTrue(state.shouldWait(deadline - 1L, { false }, { false }))
        assertFalse(state.shouldWait(deadline, { false }, { false }))
    }
}
