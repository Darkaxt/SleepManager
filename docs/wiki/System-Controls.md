# System Controls

SleepManager can manage several Android system features during sleep.

- **Wi-Fi** — turns Wi-Fi off during sleep and restores it on wake only if SleepManager changed it. SleepManager uses direct radio control automatically on supported recent AYN and Retroid devices; other devices use the Compatibility Helper.
- **Bluetooth** — uses the same state-aware behavior as Wi-Fi and the same automatic direct-control / Compatibility Helper fallback.
- **Battery Saver** — enables Android Battery Saver during sleep on supported devices and restores the previous state on wake.

SleepManager tracks ownership of these changes so it does not overwrite a state that was already set by the user before sleep.
