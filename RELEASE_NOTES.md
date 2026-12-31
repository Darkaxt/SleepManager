# SleepManager 1.0.0.1 / Helper 1.1.8.1

SleepManager has a **new interface**, full **controller support**, a **sleep report** after each long sleep, and options that let a device sleep deeply **with a game open**. This Darkaxt fork release brings all of that together with its Tailscale / TailDNS support.

> [!WARNING]
> **AYANEO / KONKR devices with DuraSpeed:** disable **DuraSpeed** in Android Settings. Battery usage set to Unrestricted does not override DuraSpeed's background restrictions.

## What's New

- **New interface.** Home shows how well the device last slept. Every option is on the Sleep page, sorted by subject, and only what works on your device is shown.
- **Setup in one press.** First launch offers a recommended setup, and Device check lists what still needs attention, with a button for each item.
- **Controller support.** Every action works with a controller as well as with a finger, on wide, 4:3, square and vertical screens.
- **Sleep report.** After a sleep of at least 10 minutes, see how much of it was deep sleep, how much battery was used and which app kept the device awake.
- **Pause game sound.** Many emulators keep a silent sound output open, which stops the device from sleeping deeply. SleepManager pauses it during sleep and restarts it on wake. Games that play sound through AAudio cannot be paused this way.
- **Close apps during sleep.** Choose the apps to close each time the device sleeps. None is chosen by default.
- **Protect the open game** from the firmware's "Clean process when standby", and **Fix status bar on wake** on the Odin 3.
- **Wait for slot.** SleepManager can let a download in slot. finish before it turns Wi-Fi off.
- **Battery Saver on more devices.** ANBERNIC devices with "Run Shell" and AYANEO and KONKR devices with "Root Script" can use it after a one-time setup, without a computer.
- **New icon** for SleepManager, the Helper and the Quick Settings tile, with themed icon support.

The game and app options need direct system control, which recent compatible AYN and Retroid devices have.

## What's Fixed

- Wi-Fi no longer stays on for the whole sleep when RAOfflineProxy cannot be controlled, is busy or does not answer.
- Wi-Fi and Bluetooth no longer stay on when the device goes back to sleep right after a wake, also when an app or the Helper is still finishing the previous wake. With the Helper, Bluetooth no longer stays on after a very short wake.
- If the system restarts SleepManager during such a second sleep, Wi-Fi still waits for the VPN to disconnect, and Syncthing-Fork is still resumed on the next wake.
- An app uninstalled during sleep no longer blocks the next sleeps.
- With **Only when unplugged**, unplugging the device while it sleeps now starts the sleep actions.

## In this fork

- TailDNS and the official Tailscale app both work in the new pages, under **Sleep → App integrations**. Only the app that SleepManager disconnected is reconnected, also when the device goes back to sleep before the reconnect is done.
- Battery Saver is checked after every change, on every device. If the change cannot be confirmed, SleepManager remembers it and tries to restore it again.

## Compatibility

- SleepManager **1.0.0.1 / versionCode 590**
- SleepManager Helper **1.1.8.1 / versionCode 1124**
- Android **9 / API 28 or newer**
- Existing SleepManager settings are kept when updating this fork
- No root, Shizuku or ADB is required for normal use

## Installation and Updating

Install **SleepManager-1.0.0.1.apk** over your existing Darkaxt fork version, or use **About → Updates**. If your device uses the Helper, update it to 1.1.8.1 as well.

On a first install, open SleepManager and use the recommended setup, or choose the options yourself. **About → Device check** says whether your device needs the Helper.

> [!NOTE]
> SleepManager now appears in recent apps. If swiping it away stops it on your device, turn on **About → Settings → Hide from recent apps**.

## Maintained fork compatibility

This release is based on upstream 485438aaeac4d7cf332b3d06f99c41d3c2382ef2 (1.0.0).
Both APKs use the existing permanent fork certificate and signature-protected Helper
contract. Updates come only from Darkaxt/SleepManager; fork settings/data remain
compatible. No device installation or validation is claimed.

Audited by Astra at 5bf360b141c3bf032ced2737be6e1637769586ce: AUTHORIZE (7 findings fixed, 0 declined), deferred #28, #30, #31, #32, #35, #37.
