# Sync Then Stop

- **Sync Then Stop on Sleep & Wake** — runs a sync before sleep and again after wake. Once each sync completes, SleepManager stops the sync app to reduce unnecessary background activity. For example, when the device wakes, SleepManager starts the sync client, syncs your latest saves and states, waits for completion, then stops the client again to save battery while you play. When you're done playing and put the device back to sleep, SleepManager starts the client again, syncs the changes from your gaming session, waits for completion, stops the client, and then runs your configured sleep automation cycle.

Requires BasicSync 3.19+ with **Allow remote control** enabled. Syncthing-Fork completion-aware support is not available yet. See [Advanced Sync Behavior](https://github.com/Baggio94/SleepManager/wiki/Advanced-Sync-Behavior).
