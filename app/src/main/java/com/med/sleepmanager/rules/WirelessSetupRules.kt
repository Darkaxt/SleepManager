package com.med.sleepmanager.rules

/** Wi-Fi and Bluetooth the user wants managed, but that this device cannot control yet. */
object WirelessSetupRules {
    const val EVENT_PREFIX = "Sleep → wireless setup incomplete"

    fun setupNeeded(
        wifiWanted: Boolean,
        wifiReady: Boolean,
        bluetoothWanted: Boolean,
        bluetoothReady: Boolean
    ): Boolean =
        (wifiWanted && !wifiReady) || (bluetoothWanted && !bluetoothReady)

    /** What to write in the history when a sleep leaves them alone, or null. */
    fun skippedEvent(
        wifiWanted: Boolean,
        wifiReady: Boolean,
        bluetoothWanted: Boolean,
        bluetoothReady: Boolean
    ): String? {
        val skipped =
            listOfNotNull(
                "Wi-Fi".takeIf { wifiWanted && !wifiReady },
                "Bluetooth".takeIf { bluetoothWanted && !bluetoothReady }
            )
        return if (skipped.isEmpty()) null else "$EVENT_PREFIX · ${skipped.joinToString(" and ")}"
    }
}
