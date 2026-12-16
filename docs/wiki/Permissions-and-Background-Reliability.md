# Permissions & Background Reliability

SleepManager requests only the permissions needed for the features you choose to use.

- **Notifications** — used for SleepManager's foreground-service and update notifications. On Android 13+, Android may ask you to allow notifications.
- **Install Unknown Apps** — required only when installing SleepManager or Helper updates directly from inside the app. SleepManager verifies downloaded update packages before opening Android's installer.
- **Exact Alarms** — required when using a **Custom Delay** so SleepManager can apply the configured delay reliably while the device is sleeping.
- **Device Admin** — required only for **Closed-Lid Protection**. It allows SleepManager to immediately return a compatible clamshell device to sleep after an accidental closed-lid wake.

SleepManager also checks Android's **Battery Optimization** and **Unused App Restrictions** under **About → Background Reliability**. These are not required for every device, but restrictive Android background settings can prevent SleepManager from running reliably during long sleep periods.

On devices that need it, the **SleepManager Compatibility Helper** handles Wi-Fi and Bluetooth control. Grant its battery-optimization exemption when requested. If SleepManager reports that Wi-Fi control access is required, enable **Settings → Apps → Special app access → Wi-Fi control → SleepManager Helper**. The Helper has no launcher icon or separate interface and communicates only with the signed SleepManager app.

See also [Compatibility Helper](https://github.com/Baggio94/SleepManager/wiki/Compatibility-Helper) and [Your Handheld](https://github.com/Baggio94/SleepManager/wiki/Your-Handheld).
