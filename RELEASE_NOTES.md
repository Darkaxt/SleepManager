# SleepManager 0.9.1.2 / Helper 1.1.7.2

This Darkaxt fork release completes the fix for Battery Saver staying on after wake.

> **Note**
>
> **Recent compatible AYN and Retroid devices:** Wi-Fi and Bluetooth can be controlled directly, without the Compatibility Helper.
>
> **Other devices:** the optional **SleepManager Helper 1.1.7.2** remains available for Wi-Fi/Bluetooth control. If prompted, exempt the Helper from battery optimization and allow Wi-Fi control access in Android settings.

> [!WARNING]
> **AYANEO / KONKR devices with DuraSpeed:** disable **DuraSpeed** in Android Settings. Battery usage set to Unrestricted does not override DuraSpeed's background restrictions.

## What's Fixed

- Battery Saver could still come back after sleep if Android did not accept SleepManager's request to forget it while the charger was connected. SleepManager now checks that the request worked, and keeps trying until it has.
- If that takes more than one try, Battery Saver still turns on again when you unplug during sleep.

> [!NOTE]
> If Battery Saver is already stuck on, turn it off once in Quick Settings after updating.

## Fork changes in this release

- Both build scripts now insist on the same Gradle version as the release build. Tailscale / TailDNS / TailD handling and the Helper are unchanged.

## Compatibility

- SleepManager **0.9.1.2 / versionCode 588**
- SleepManager Helper **1.1.7.2 / versionCode 1123** (unchanged)
- Android **9 / API 28 or newer**
- Existing SleepManager settings are retained when updating an official signed build
- No root, Shizuku or ADB is required for normal use

## Installation and Updating

Install **SleepManager-0.9.1.2.apk** over your existing Darkaxt fork version, or use **About → Updates** to install the new stable release. No Helper update is required if you already have 1.1.7.2.

On a first install, open SleepManager, select the actions and integrations you want, enable SleepManager, then tap **Finish setup**. Install the optional Helper only when your device requires it.

## Maintained fork compatibility

This release is based on upstream 7dc7bf2572c9eca8f491ebc83cc37f860129a43e (0.9.1).
Both APKs use the existing permanent fork certificate and signature-protected Helper
contract. Updates come only from Darkaxt/SleepManager; fork settings/data remain
compatible. No device installation or validation is claimed.
