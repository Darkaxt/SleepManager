package com.med.sleepmanager.protocol;

/**
 * Pure cycle-correlation rules used by the compatibility Helper.
 *
 * Keeping these decisions independent from Android state makes duplicate,
 * legacy and stale-cycle behavior explicit and regression-testable.
 */
public final class HelperCyclePolicy {
    private HelperCyclePolicy() {}

    public enum SleepDecision {
        START_NEW,
        ALREADY_SLEEPING,
        RECONCILE_STALE_ACTIVE,
        CYCLE_MISMATCH
    }

    public enum RestoreDecision {
        RESTORE_ACTIVE,
        ALREADY_RESTORED,
        NO_ACTIVE_CYCLE,
        RECONCILE_STALE_ACTIVE,
        CYCLE_MISMATCH
    }

    public static SleepDecision sleepDecision(
            boolean cycleActive,
            long activeCycleId,
            long requestedCycleId
    ) {
        if (!cycleActive) {
            return SleepDecision.START_NEW;
        }

        if (
                requestedCycleId != 0L &&
                activeCycleId != 0L &&
                requestedCycleId != activeCycleId
        ) {
            return requestedCycleId > activeCycleId
                    ? SleepDecision.RECONCILE_STALE_ACTIVE
                    : SleepDecision.CYCLE_MISMATCH;
        }

        return SleepDecision.ALREADY_SLEEPING;
    }

    public static RestoreDecision restoreDecision(
            boolean cycleActive,
            long activeCycleId,
            long lastRestoredCycleId,
            long requestedCycleId
    ) {
        if (!cycleActive) {
            if (
                    requestedCycleId != 0L &&
                    lastRestoredCycleId == requestedCycleId
            ) {
                return RestoreDecision.ALREADY_RESTORED;
            }
            return RestoreDecision.NO_ACTIVE_CYCLE;
        }

        if (
                requestedCycleId != 0L &&
                activeCycleId != 0L &&
                requestedCycleId != activeCycleId
        ) {
            return requestedCycleId > activeCycleId
                    ? RestoreDecision.RECONCILE_STALE_ACTIVE
                    : RestoreDecision.CYCLE_MISMATCH;
        }

        return RestoreDecision.RESTORE_ACTIVE;
    }

    /**
     * Longer than the half second Android needs to record that Bluetooth is on,
     * and too short for someone to wake the device and turn Bluetooth off.
     */
    private static final long BLUETOOTH_REQUEST_FRESH_MS = 3_000L;

    /** The same for Wi-Fi, which is not even reported as turning on at first. */
    private static final long WIFI_REQUEST_FRESH_MS = 3_000L;

    /**
     * Right after a wake, Bluetooth is still turning on: Android reports it as
     * off, and its setting only follows about half a second later. Until then,
     * only the Helper knows that it has just asked for it. In airplane mode the
     * setting can stay on while Bluetooth is off, so only the real state counts
     * there.
     */
    public static boolean bluetoothOnBeforeSleep(
            boolean enabled,
            boolean settingOn,
            boolean justTurnedOn,
            boolean airplaneModeOn
    ) {
        return enabled || ((settingOn || justTurnedOn) && !airplaneModeOn);
    }

    /** Both times count from the last start of the device; 0 means never. */
    public static boolean bluetoothJustTurnedOn(long requestedAt, long now) {
        return justRequested(requestedAt, now, BLUETOOTH_REQUEST_FRESH_MS);
    }

    /**
     * Wi-Fi that is still turning on would come on during the sleep, so it
     * counts as on and gets switched off. In airplane mode an accepted request
     * proves nothing: there, only what Android reports counts.
     */
    public static boolean wifiOnBeforeSleep(
            boolean enabled,
            boolean enabling,
            boolean justTurnedOn,
            boolean airplaneModeOn
    ) {
        return enabled || enabling || (justTurnedOn && !airplaneModeOn);
    }

    /** Both times count from the last start of the device; 0 means never. */
    public static boolean wifiJustTurnedOn(long requestedAt, long now) {
        return justRequested(requestedAt, now, WIFI_REQUEST_FRESH_MS);
    }

    /**
     * When the Helper last turned a radio on, as saved after each attempt to
     * restore. An attempt that did not turn it on, such as a retry for the
     * other radio, leaves the time as it was.
     */
    public static long turnedOnAt(boolean acceptedNow, long savedAt, long now) {
        return acceptedNow ? now : savedAt;
    }

    private static boolean justRequested(long requestedAt, long now, long freshMs) {
        return requestedAt > 0L
                && now >= requestedAt
                && now - requestedAt < freshMs;
    }
}
