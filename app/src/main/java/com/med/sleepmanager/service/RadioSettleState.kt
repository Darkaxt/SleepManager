package com.med.sleepmanager.service

/**
 * Radios that were just switched back on. The request returns before the radio
 * is on; a sleep that starts in between would record it as "was off" and leave
 * it alone, and it would then come on during the sleep. A new sleep therefore
 * waits, for a limited time, until the restored radios report on.
 */
internal class RadioSettleState {
    private var wifiExpected = false
    private var bluetoothExpected = false
    private var deadline = 0L

    fun onRestored(now: Long, wifi: Boolean, bluetooth: Boolean) {
        wifiExpected = wifi
        bluetoothExpected = bluetooth
        deadline = now + TIMEOUT_MS
    }

    /** The readers are only called while a restored radio is still expected. */
    fun shouldWait(
        now: Long,
        wifiOn: () -> Boolean?,
        bluetoothOn: () -> Boolean?
    ): Boolean {
        if (now >= deadline) {
            wifiExpected = false
            bluetoothExpected = false
        }
        if (wifiExpected && wifiOn() == true) wifiExpected = false
        if (bluetoothExpected && bluetoothOn() == true) bluetoothExpected = false
        return wifiExpected || bluetoothExpected
    }

    companion object {
        const val TIMEOUT_MS = 8_000L
        const val POLL_MS = 250L
    }
}
