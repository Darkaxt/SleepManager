# Sleep Behavior

SleepManager can delay sleep actions after the screen turns off, which helps avoid unnecessary state changes during very short screen-off periods.

- **Delay before sleep** — in **Sleep → Delay & conditions**, use − and + to choose how long SleepManager waits before the configured sleep actions: none, a few seconds, or up to 1 hour.
- Delays of one minute or more need Android's permission for precise alarms; SleepManager asks for it.

If the device wakes before the delay finishes, the pending sleep actions are cancelled.
