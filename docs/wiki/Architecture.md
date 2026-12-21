# Architecture

SleepManager uses a state-aware sleep/wake cycle: it applies configured controls when the screen turns off, and restores changes it owns on wake. App integrations retain responsibility for their own work and use their supported control interfaces.

- [System Controls](https://github.com/Baggio94/SleepManager/wiki/System-Controls) explains direct radio control and the Helper fallback.
- [Advanced Sync Behavior](https://github.com/Baggio94/SleepManager/wiki/Advanced-Sync-Behavior) describes completion-aware synchronization.
- The [App Integrations](https://github.com/Baggio94/SleepManager/wiki#app-integrations) pages document each integration, including the limitations of legacy control interfaces.
- [Activity & Diagnostics](https://github.com/Baggio94/SleepManager/wiki/Activity-and-Diagnostics) explains transaction and restore diagnostics.
- The [Status API contract](https://github.com/Baggio94/SleepManager/blob/main/docs/status-api.md) and [Key Mapper integration contract](https://github.com/Baggio94/SleepManager/blob/main/docs/keymapper-integration.md) remain versioned alongside the implementation.

Browse the [application source](https://github.com/Baggio94/SleepManager/tree/main/app/src/main/java/com/med/sleepmanager) and [Helper source](https://github.com/Baggio94/SleepManager/tree/main/helper).
