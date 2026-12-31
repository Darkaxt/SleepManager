# Permissions & Background Reliability

SleepManager requests only the permissions needed for the features you choose to use. **About → Device check** lists them, with a button for each one that needs attention.

- **Notifications** — used for updates and to name an app that kept the device awake. On Android 13+, Android may ask you to allow notifications.
- **Install Unknown Apps** — required only when installing SleepManager or Helper updates directly from inside the app. SleepManager verifies downloaded update packages before opening Android's installer.
- **Exact alarms** — required only for a **Delay before sleep** of one minute or more, so SleepManager can apply the configured delay reliably while the device is sleeping.
- **Device Admin** — required only for **Closed-lid protection**. It allows SleepManager to immediately return a compatible clamshell device to sleep after an accidental closed-lid wake.

Device check also covers Android's battery restrictions and unused app limits, as **Unrestricted battery use** and **Unused app limits**. These are not required for every device, but restrictive Android background settings can prevent SleepManager from running reliably during long sleep periods.

On devices that need it, the **SleepManager Compatibility Helper** handles Wi-Fi and Bluetooth control. Grant its battery-optimization exemption when requested. If SleepManager reports that Wi-Fi control access is required, enable **Settings → Apps → Special app access → Wi-Fi control → SleepManager Helper**. The Helper has no launcher icon or separate interface and communicates only with the signed SleepManager app.

See also [Compatibility Helper](https://github.com/Baggio94/SleepManager/wiki/Compatibility-Helper) and [Your Handheld](https://github.com/Baggio94/SleepManager/wiki/Your-Handheld).
