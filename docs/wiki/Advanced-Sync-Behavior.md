# Advanced Sync Behavior

SleepManager can automate synchronization around sleep and wake transitions with supported completion-aware sync providers.

- **Periodic Sync While Sleeping** — while the device remains asleep, SleepManager can run a sync every 24 hours, wait for it to complete, then stop the sync app and restore the previous sleep state.
- **Sync Then Stop on Sleep & Wake** — runs a sync before sleep and again after wake. Once each sync completes, SleepManager stops the sync app to reduce unnecessary background activity. For example, when the device wakes, SleepManager starts the sync client, syncs your latest saves and states, waits for completion, then stops the client again to save battery while you play. When you're done playing and put the device back to sleep, SleepManager starts the client again, syncs the changes from your gaming session, waits for completion, stops the client, and then runs your configured sleep automation cycle.

These features currently require **BasicSync 3.19+** with **Allow remote control** enabled.

**Syncthing-Fork** continues to support normal STOP/FOLLOW sleep and wake control. Completion-aware Advanced Sync support for Syncthing-Fork is currently **pending / in progress**.

- [Periodic Sync](https://github.com/Baggio94/SleepManager/wiki/Periodic-Sync)
- [Sync Then Stop](https://github.com/Baggio94/SleepManager/wiki/Sync-Then-Stop)
