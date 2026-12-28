# SleepManager 0.9.1.3 / Helper 1.1.7.2

This Darkaxt fork release fixes Wi-Fi staying on when you press power off right after waking the device.

> **Note**
>
> **Recent compatible AYN and Retroid devices:** Wi-Fi and Bluetooth can be controlled directly, without the Compatibility Helper.
>
> **Other devices:** the optional **SleepManager Helper 1.1.7.2** remains available for Wi-Fi/Bluetooth control. If prompted, exempt the Helper from battery optimization and allow Wi-Fi control access in Android settings.

> [!WARNING]
> **AYANEO / KONKR devices with DuraSpeed:** disable **DuraSpeed** in Android Settings. Battery usage set to Unrestricted does not override DuraSpeed's background restrictions.

## What's Fixed

- Turning the screen off right after a wake could be missed on devices that use the Helper, so Wi-Fi and Bluetooth stayed on until the next wake. SleepManager now goes to sleep as soon as the radios are back, with your usual delay and conditions.
- Turning the screen off while Syncthing or Tailscale was still being restored could also leave Wi-Fi and Bluetooth on, or leave them off after the next wake. Both now work normally, with your sleep conditions checked again.

## Fork changes in this release

- The emulator sleep/wake test repeats this quick press and saves more details when it fails. The Helper and the commands sent to Tailscale / TailDNS / TailD are unchanged.
- SleepManager now reads the Wi-Fi and Bluetooth state itself, to know when they are back on. Android grants the read-only permission for this without asking.

## Compatibility

- SleepManager **0.9.1.3 / versionCode 589**
- SleepManager Helper **1.1.7.2 / versionCode 1123** (unchanged)
- Android **9 / API 28 or newer**
- Existing SleepManager settings are retained when updating an official signed build
- No root, Shizuku or ADB is required for normal use

## Installation and Updating

Install **SleepManager-0.9.1.3.apk** over your existing Darkaxt fork version, or use **About → Updates** to install the new stable release. No Helper update is required if you already have 1.1.7.2.

On a first install, open SleepManager, select the actions and integrations you want, enable SleepManager, then tap **Finish setup**. Install the optional Helper only when your device requires it.

## Maintained fork compatibility

This release is based on upstream 7dc7bf2572c9eca8f491ebc83cc37f860129a43e (0.9.1).
Both APKs use the existing permanent fork certificate and signature-protected Helper
contract. Updates come only from Darkaxt/SleepManager; fork settings/data remain
compatible. No device installation or validation is claimed.

Audited by Astra 6.3 at 7b10e4b: AUTHORIZE (7 findings fixed, 0 declined)
