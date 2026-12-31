# Advanced Sleep Conditions

SleepManager can apply conditions before running the configured sleep actions. They are in **Sleep → Delay & conditions**.

All enabled conditions use **AND logic**: every enabled condition must be true for the sleep automation to run.

- **Delay before sleep** — wait before sleep actions start, from 5 seconds to 1 hour. See [Sleep Behavior](https://github.com/Baggio94/SleepManager/wiki/Sleep-Behavior).
- **Only below a battery level** — run sleep actions only when the battery is below the selected level.
- **Only when unplugged** — run sleep actions only when the device is not charging. If you unplug it while it sleeps, they start then.
- **Only at certain hours** — restrict sleep actions to a selected time window.
- **Android Battery Saver** — run sleep actions only when Android Battery Saver is on or off, or ignore its state.

If one enabled condition is not met, SleepManager skips the sleep actions for that sleep cycle.
