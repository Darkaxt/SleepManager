# SleepManager

**Less battery drain. More time playing.**

SleepManager helps Android handhelds, phones and tablets save battery during sleep by managing Wi-Fi, Bluetooth and background apps, then restoring what it changed on wake.

This maintained fork adds state-aware [TailDNS](https://github.com/Darkaxt/TailDNS)
support alongside the official Tailscale client and publishes updates from the
[Darkaxt repository](https://github.com/Darkaxt/SleepManager). Upstream project
history and attribution remain with [Baggio94/SleepManager](https://github.com/Baggio94/SleepManager).

**No root, Shizuku or ADB required for normal use.**

**[Download the latest version](https://github.com/Darkaxt/SleepManager/releases/latest)** · **[Read the Wiki](https://github.com/Baggio94/SleepManager/wiki)** · **[Website](https://baggio94.github.io/SleepManager/)**

<p align="center">
  <a href="https://github.com/Baggio94/SleepManager/stargazers"><img alt="GitHub stars" src="https://img.shields.io/github/stars/Baggio94/SleepManager?style=for-the-badge&amp;label=Stars&amp;labelColor=1A1B20&amp;color=2A4174" height="26"></a>
  <a href="https://github.com/Baggio94/SleepManager/releases"><img alt="Downloads of SleepManager APK across all releases" src="https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FBaggio94%2FSleepManager%2Fmain%2F.github%2Fbadges%2Fapk-downloads.json&amp;style=for-the-badge&amp;label=DOWNLOADS&amp;labelColor=1A1B20&amp;cacheSeconds=300&amp;v=55554" height="26"></a>
  <a href="https://baggio94.github.io/SleepManager/"><img alt="SleepManager website" src="https://img.shields.io/badge/Website-SleepManager-2A4174?style=for-the-badge&amp;labelColor=1A1B20" height="26"></a>
  <a href="LICENSE"><img alt="GPL-3.0 license" src="https://img.shields.io/badge/License-GPL--3.0-2A4174?style=for-the-badge&amp;labelColor=1A1B20" height="26"></a>
</p>

## Highlights

- **System controls.** Automatically manage Wi-Fi, Bluetooth and Battery Saver during sleep.
- **State-aware automation.** Restore what SleepManager changed, without unnecessarily overriding your preferences.
- **App integrations.** Syncthing-Fork, BasicSync, RAOfflineProxy, Tailscale / TailDNS, JamesDSP and Key Mapper.
- **Save synchronization.** Sync saves and save states before sleep, after wake or periodically while sleeping with supported providers.
- **Clamshell protection.** Prevent accidental closed-lid wakes and manage dock and charging behavior on compatible devices.
- **Battery statistics.** Track standby drain, deep sleep, battery health and estimated standby time, with a 7-day battery and activity history.
- **Advanced conditions.** Customize sleep behavior with delays, battery thresholds and schedules.
- **Activity and diagnostics.** See what happened during sleep and wake, and copy logs for troubleshooting.
- **Built-in updates.** Download and install verified SleepManager and Helper updates.

## Getting Started

1. Download and install the latest SleepManager APK (Android 9 or later).
2. Choose the system controls and app integrations you want to manage.
3. Install the Compatibility Helper if SleepManager requests it.
4. Enable SleepManager and finish setup.

Recent compatible AYN and Retroid handhelds do not require the Helper.

> [!IMPORTANT]
> **AYANEO / KONKR devices:** If your device has DuraSpeed, make sure to disable it in Android Settings. Setting battery usage to Unrestricted is not enough.
> See the [device-specific guide](https://github.com/Baggio94/SleepManager/wiki/Your-Handheld) for more details.

## Documentation

The [Wiki](https://github.com/Baggio94/SleepManager/wiki) covers installation, device-specific recommendations, system controls, integrations, advanced settings and troubleshooting.

- [Quick Start](https://github.com/Baggio94/SleepManager/wiki/Quick-Start) · [Your Handheld](https://github.com/Baggio94/SleepManager/wiki/Your-Handheld)
- [App Integrations](https://github.com/Baggio94/SleepManager/wiki#app-integrations) · [Advanced Sync Behavior](https://github.com/Baggio94/SleepManager/wiki/Advanced-Sync-Behavior)
- [Troubleshooting & FAQ](https://github.com/Baggio94/SleepManager/wiki/Troubleshooting-and-FAQ) · [Reporting an Issue](https://github.com/Baggio94/SleepManager/wiki/Reporting-an-Issue)
- [Changelog](CHANGELOG.md) · [Release Notes](RELEASE_NOTES.md)

## License

SleepManager is distributed under the [GNU GPL-3.0](LICENSE).
