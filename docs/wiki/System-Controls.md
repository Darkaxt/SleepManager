# System Controls

SleepManager can manage several Android system features during sleep.

- **Wi-Fi** — turns Wi-Fi off during sleep and restores it on wake only if SleepManager changed it. SleepManager uses direct radio control automatically on supported recent AYN and Retroid devices; other devices use the Compatibility Helper.
- **Bluetooth** — uses the same state-aware behavior as Wi-Fi and the same automatic direct-control / Compatibility Helper fallback.
- **Battery Saver** — enables Android Battery Saver during sleep on supported devices and restores the previous state on wake. Recent AYN and Retroid devices need nothing. ANBERNIC devices with a "Run Shell" page, and AYANEO and KONKR devices with "Root Script" in their Handheld Settings, need a one-time setup, explained in **Sleep → Wireless & battery**. On any other device, it can be allowed once from a computer: `adb shell pm grant com.med.sleepmanager android.permission.WRITE_SECURE_SETTINGS`. Android does not turn Battery Saver on while the device is charging.

SleepManager tracks ownership of these changes so it does not overwrite a state that was already set by the user before sleep.
