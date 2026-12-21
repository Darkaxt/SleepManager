package com.med.sleepmanager.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class HelperResultPolicyTest {
    @Test
    fun matchingCycle_isCurrent() {
        assertEquals(
            HelperResultCorrelation.CURRENT,
            HelperResultPolicy.correlate(
                resultCycleId = 42L,
                cycleActive = true,
                currentCycleId = 42L
            )
        )
    }

    @Test
    fun resultWithoutCycleId_isAcceptedOnlyDuringActiveCycle() {
        assertEquals(
            HelperResultCorrelation.UNCORRELATED,
            HelperResultPolicy.correlate(
                resultCycleId = 0L,
                cycleActive = true,
                currentCycleId = 42L
            )
        )
    }

    @Test
    fun delayedUncorrelatedResultAfterCycleCompletion_isStale() {
        assertEquals(
            HelperResultCorrelation.STALE,
            HelperResultPolicy.correlate(
                resultCycleId = 0L,
                cycleActive = false,
                currentCycleId = 0L
            )
        )
    }

    @Test
    fun mismatchedCycle_isStale() {
        assertEquals(
            HelperResultCorrelation.STALE,
            HelperResultPolicy.correlate(
                resultCycleId = 41L,
                cycleActive = true,
                currentCycleId = 42L
            )
        )
    }

    @Test
    fun correlatedResultWithoutActiveCycle_isStale() {
        assertEquals(
            HelperResultCorrelation.STALE,
            HelperResultPolicy.correlate(
                resultCycleId = 42L,
                cycleActive = false,
                currentCycleId = 0L
            )
        )
    }
}
