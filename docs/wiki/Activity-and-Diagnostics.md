# Activity and Diagnostics

The **Activity** page shows recent SleepManager actions with timestamps, making it easier to see what happened during sleep and wake transitions.

Optional **Advanced diagnostics** adds deeper multi-cycle troubleshooting while keeping normal operation lightweight. When enabled, SleepManager can retain per-cycle system and memory snapshots, false-wake counts, sleep/wake timings and Android process-exit information when available.

Use **Copy log** to generate a detailed diagnostic report that includes:

- SleepManager version, enabled state and service status
- Device model, Android version and supported hardware capabilities
- Enabled system controls, clamshell options and app integrations
- Current Wi-Fi, Bluetooth, Battery Saver and integration states
- Active sleep/wake transaction and pending restore information
- Multi-cycle sleep/wake history and false-wake information
- System and memory snapshots captured for diagnostic cycles
- BasicSync runtime state and sync counters when available
- Key Mapper integration setting, observed mapping state and owned restoration status when available
- RAOfflineProxy runtime, queue, pending-award and restore state when available
- Recent SleepManager activity
- Recent Android process-exit information on Android 11+ when available

The diagnostic report is designed to make troubleshooting and bug reports easier without requiring ADB.
