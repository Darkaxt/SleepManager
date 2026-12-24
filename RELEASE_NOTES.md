# SleepManager 0.9.1.1 / Helper 1.1.7.2

This Darkaxt fork release merges upstream **SleepManager 0.9.1**, which fixes Battery Saver staying on after wake.

> **Note**
>
> **Recent compatible AYN and Retroid devices:** Wi-Fi and Bluetooth can be controlled directly, without the Compatibility Helper.
>
> **Other devices:** the optional **SleepManager Helper 1.1.7.2** remains available for Wi-Fi/Bluetooth control. If prompted, exempt the Helper from battery optimization and allow Wi-Fi control access in Android settings.

> [!WARNING]
> **AYANEO / KONKR devices with DuraSpeed:** disable **DuraSpeed** in Android Settings. Battery usage set to Unrestricted does not override DuraSpeed's background restrictions.

## What's Fixed (upstream 0.9.1)

- Battery Saver no longer stays on after wake when the charger was connected and then removed during sleep. Android was turning it back on by itself after charging.
- Restarting the service during sleep re-applies Battery Saver with the same protection.

> [!NOTE]
> If Battery Saver is already stuck on, turn it off once in Quick Settings after updating.

## Fork changes in this release

- None beyond the upstream merge. Tailscale / TailDNS / TailD handling and the Helper are unchanged, and BasicSync, Key Mapper and JamesDSP stay removed.

## Compatibility

- SleepManager **0.9.1.1 / versionCode 587**
- SleepManager Helper **1.1.7.2 / versionCode 1123** (unchanged)
- Android **9 / API 28 or newer**
- Existing SleepManager settings are retained when updating an official signed build
- No root, Shizuku or ADB is required for normal use

## Installation and Updating

Install **SleepManager-0.9.1.1.apk** over your existing Darkaxt fork version, or use **About → Updates** to install the new stable release. No Helper update is required if you already have 1.1.7.2.

On a first install, open SleepManager, select the actions and integrations you want, enable SleepManager, then tap **Finish setup**. Install the optional Helper only when your device requires it.

## Maintained fork compatibility

This release merges exact upstream 7dc7bf2572c9eca8f491ebc83cc37f860129a43e (0.9.1).
Both APKs use the existing permanent fork certificate and signature-protected Helper
contract. Updates come only from Darkaxt/SleepManager; fork settings/data remain
compatible. No device installation or validation is claimed.
