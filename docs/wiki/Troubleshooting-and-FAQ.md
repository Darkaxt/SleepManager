# Troubleshooting & FAQ

## Wi-Fi or Bluetooth Does Not Change

On **AYANEO / KONKR devices that have DuraSpeed**, switch **DuraSpeed OFF** in Android Settings first. DuraSpeed may interfere with background sleep/wake restoration even when the app's Android battery setting says **Unrestricted**.

SleepManager uses direct radio control automatically on supported recent AYN and Retroid devices.

If your device requires the **Compatibility Helper**, make sure it is installed, up to date and exempt from battery optimization. If SleepManager reports that Wi-Fi control access is required, enable **Settings → Apps → Special app access → Wi-Fi control → SleepManager Helper**.

Open **About → Device check** first: it lists what is missing. Then check **Activity** for the latest sleep and wake actions and use **Copy log** if you need more details.

## Wi-Fi Takes a Long Time to Come Back After Wake

If Wi-Fi returns after 10 to 20 seconds, or connects and drops several times, the cause can be the network rather than SleepManager. Some handhelds have trouble with Wi-Fi 7 routers and mesh systems that use one name for the 2.4, 5 and 6 GHz bands.

To check, turn Wi-Fi off and on in Android's settings with the screen on. If it is just as slow, SleepManager is not the cause.

1. Install the latest firmware for your device.
2. If it is still slow, connect the handheld to a network without 6 GHz. Many routers can create a second network with its own name, often called **IoT**. Use 2.4 and 5 GHz with **WPA2** security.
3. On the handheld, turn off **Auto-connect** for the first network, so that it does not switch back.

On a Retroid Pocket Nova with a Wi-Fi 7 mesh, this brought Wi-Fi back in 2 seconds instead of 9 to 17.

A guest network can also work, but it often blocks access to your other devices, which stops local sync and streaming.

## Android Refuses to Install the Helper

Android can warn that the Helper was made for an older version. This is normal: only such an app can control Wi-Fi. Press **More details**, then **Install anyway**. See [Compatibility Helper](https://github.com/Baggio94/SleepManager/wiki/Compatibility-Helper).

## Deep Sleep Is Low With a Game Open

Many emulators keep a silent sound output open, which stops the device from sleeping deeply. On devices with direct system control, turn on **Pause game sound** in **Sleep → Game & apps**. If the game plays sound through AAudio, it cannot be paused this way: choose another sound output in the emulator when there is one, or close the game before a long sleep.

**Home** names the app that kept the device awake.

## The Open Game Was Closed During Sleep

Android can close a game when memory runs low, so save before a long sleep. On Retroid devices, "Clean process when standby" can also close it: turn on **Protect the open game** in **Sleep → Game & apps**.

## Battery Saver Does Not Turn On

Android does not turn Battery Saver on while the device is charging. Some devices also need a one-time setup, explained in **Sleep → Wireless & battery**. See [System Controls](https://github.com/Baggio94/SleepManager/wiki/System-Controls).

## Syncthing-Fork Does Not Stop or Resume

Make sure this option is enabled in Syncthing-Fork:

**Settings → Behaviour → Service Control by Broadcast**

Then confirm **Syncthing-Fork** is enabled in SleepManager.

## RAOfflineProxy Does Not Start on Wake

Confirm that RAOfflineProxy **v2.0.0-alpha1 or newer** is installed and that its Android battery usage is set to **Unrestricted** under **Settings → Apps → RAOfflineProxy → App battery usage**.

If SleepManager says **Reinstall SleepManager to control it**, install/update RAOfflineProxy first and then reinstall/update SleepManager so Android can grant RAOfflineProxy's control permission.

Use **Activity → Copy log** to check the proxy state, queue state, pending ownership and any background-start error.

## Tailscale Does Not Reconnect

Open the official Tailscale Android app and confirm that you are signed in and that Tailscale can connect normally.

SleepManager reconnects Tailscale only when it performed the sleep disconnect.

## Closed-lid Protection Does Not Work

Make sure SleepManager detects a compatible lid sensor and that **Closed-lid protection** is enabled in **Sleep → Lid & dock**. If Device check says that the lid sensor can't be read on an AYN device, turn off **Force SELinux**, then reopen SleepManager.

If Android asks for **Device Admin** permission, it must be granted for SleepManager to return the device to sleep after a closed-lid false wake.

## The Delay Before Sleep Is Not Respected

A delay of one minute or more needs Android's **Exact alarms** permission. **About → Device check** shows whether it is allowed.

## SleepManager Unexpectedly Stops or Does Not Run Reliably in the Background

Open:

**About → Device check**

Check **Unrestricted battery use** and **Unused app limits**.

On Android 11+, you can also use **Activity → Copy log** to include recent Android process-exit information when available.

## Android Says That SleepManager Is Still Active

Android 13 and newer can show this when an app runs for a long time without a visible notification. SleepManager has to keep running to notice sleep and wake, so the message does not mean that something is wrong.

Allow SleepManager's notifications to give Android the visible notification it expects: **About → Device check**, or **Settings → Apps → SleepManager → Notifications**. Do not press **Stop**: SleepManager would no longer act on sleep and wake.

## Still having an issue?

[Reporting an Issue](https://github.com/Baggio94/SleepManager/wiki/Reporting-an-Issue)
