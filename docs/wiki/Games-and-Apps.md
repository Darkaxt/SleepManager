# Games & Apps

These options are in **Sleep → Game & apps**. They need direct system control, which recent compatible AYN and Retroid devices have. They are not shown on other devices.

- **Pause game sound** — pauses the sound of the open game during sleep and restarts it first on wake. Many emulators keep a silent sound output open, which stops the device from sleeping deeply. The game itself keeps running. Games that play sound through AAudio cannot be paused this way.
- **Close apps during sleep** — closes the apps you choose each time the device sleeps, and removes them from recent apps on Android 12 and newer. None is chosen by default.
- **Protect the open game** — stops the firmware's "Clean process when standby" from closing the open game during sleep. Shown only when that cleaner is on.
- **Warn when an app blocks sleep** — after wake, names the app that kept the device awake and offers to pause its sound or to close it at every sleep. SleepManager never closes an app without being asked.
- **Fix status bar on wake** — hides the status bar that the system can leave over full-screen games. Shown on the Odin 3 only.

> [!WARNING]
> Anything you have not saved in a game or app is lost when it closes. Save your game before a long sleep: Android can also close it when memory runs low.

After wake, **Home** says whether the open game stayed open, or was closed and why.
