# Advanced Sleep Conditions

SleepManager can apply additional conditions before running the configured sleep actions.

All enabled conditions use **AND logic**: every enabled condition must be true for the sleep automation to run.

- **Grace Period Custom** — configure a longer Home delay before sleep actions start (1, 2, 3, 5, 10, 15, 30 minutes or 1 hour).
- **Battery Level** — run sleep actions only when the battery is below the selected threshold.
- **Not Charging** — run sleep actions only when the device is unplugged.
- **Battery Saver** — run sleep actions only when Android Battery Saver is ON or OFF, or ignore its state.
- **Schedule** — restrict sleep actions to a selected time window.

If one enabled condition is not met, SleepManager skips the sleep actions for that sleep cycle.
