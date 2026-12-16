# Clamshell Options

On compatible clamshell handhelds, SleepManager can use the device lid sensor to add extra sleep and dock behavior.

- **Closed-Lid Protection** — if the device wakes while the lid is still closed, SleepManager returns it to sleep instead of running the normal wake sequence. An active external display is treated as intentional docked use.
- **Sleep When External Display Disconnects** — with the lid closed, put the device to sleep when an external display is disconnected.
- **Power Button Sleeps With Lid Closed** — when the device is awake with the lid closed, pressing Power puts it back to sleep, including while docked or after disconnecting an external display.
- **Disable Charging Separation With Lid Closed** — on supported devices, temporarily disables Charging Separation while the lid is closed so the battery can charge normally, then restores the previous setting when appropriate.

These options are shown only when SleepManager detects the required hardware support.

Compatible clamshell devices may include handhelds such as **AYN Thor**, **Retroid Pocket Duo** and **Retroid Pocket Flip** when they expose a supported lid sensor and the required system controls.
