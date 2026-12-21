package com.med.sleepmanager.rules

enum class HelperResultCorrelation {
    CURRENT,
    UNCORRELATED,
    STALE
}

object HelperResultPolicy {
    /**
     * Results that echo a cycleId must match the active SleepCycleStore
     * transaction. A cycleId of 0 is still sent by the current Helper when it
     * has no stored cycle (state queries, maintenance Wi-Fi), so it is
     * accepted, but only while a cycle is active.
     */
    fun correlate(
        resultCycleId: Long,
        cycleActive: Boolean,
        currentCycleId: Long
    ): HelperResultCorrelation {
        if (!cycleActive || currentCycleId == 0L) {
            return HelperResultCorrelation.STALE
        }

        if (resultCycleId == 0L) {
            return HelperResultCorrelation.UNCORRELATED
        }

        return if (resultCycleId == currentCycleId) {
            HelperResultCorrelation.CURRENT
        } else {
            HelperResultCorrelation.STALE
        }
    }
}
