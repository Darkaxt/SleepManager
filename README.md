# SleepManager

**Quiet on sleep. Ready on wake.**

SleepManager helps Android handhelds, phones and tablets save battery during sleep by managing Wi-Fi, Bluetooth and background apps, then restoring what it changed on wake.

This maintained fork adds state-aware [TailDNS](https://github.com/Darkaxt/TailDNS)
support alongside the official Tailscale client and publishes updates from the
[Darkaxt repository](https://github.com/Darkaxt/SleepManager). Upstream project
history and attribution remain with [Baggio94/SleepManager](https://github.com/Baggio94/SleepManager).

**No root, Shizuku or ADB required for normal use.**

**[Download the latest version](https://github.com/Darkaxt/SleepManager/releases/latest)** · **[Read the Wiki](https://github.com/Baggio94/SleepManager/wiki)** · **[Website](https://baggio94.github.io/SleepManager/)**

<p align="center">
  <a href="https://github.com/Baggio94/SleepManager/stargazers"><img alt="GitHub stars" src="https://img.shields.io/github/stars/Baggio94/SleepManager?style=for-the-badge&amp;label=Stars&amp;labelColor=1A1B20&amp;color=2A4174" height="26"></a>
  <a href="https://github.com/Baggio94/SleepManager/releases"><img alt="Downloads of SleepManager APK across all releases" src="https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FBaggio94%2FSleepManager%2Fmain%2F.github%2Fbadges%2Fapk-downloads.json&amp;style=for-the-badge&amp;label=DOWNLOADS&amp;labelColor=1A1B20&amp;cacheSeconds=300&amp;v=70167" height="26"></a>
  <a href="https://baggio94.github.io/SleepManager/"><img alt="SleepManager website" src="https://img.shields.io/badge/Website-SleepManager-2A4174?style=for-the-badge&amp;labelColor=1A1B20" height="26"></a>
  <a href="LICENSE"><img alt="GPL-3.0 license" src="https://img.shields.io/badge/License-GPL--3.0-2A4174?style=for-the-badge&amp;labelColor=1A1B20" height="26"></a>
</p>

## Highlights

- **System controls.** Turn off Wi-Fi and Bluetooth and turn on Battery Saver during sleep. Only what SleepManager changed comes back on wake.
- **Games and apps.** Pause the sound of the open game so that the device can sleep deeply, and close the apps you choose. For devices with direct system control, such as recent AYN and Retroid handhelds.
- **Sleep report.** See how much of a sleep was deep sleep, how much battery it used and which app kept the device awake.
- **App integrations.** Syncthing-Fork, RAOfflineProxy and Tailscale / TailDNS.
- **Clamshell protection.** Prevent accidental closed-lid wakes and manage dock and charging behavior on compatible devices.
- **Battery statistics.** Track sleep drain, battery health and standby time, with a 7-day battery and activity history.
- **Delay and conditions.** Choose when sleep actions run: after a delay, below a battery level, when unplugged or at certain hours.
- **Touch and controller.** Every page works with a finger or a controller, on wide, 4:3, square and vertical screens.
- **Activity and diagnostics.** See what happened during each sleep, and copy logs for troubleshooting.
- **Built-in updates.** Download and install verified SleepManager and Helper updates.

## Getting Started

1. Download and install the latest SleepManager APK (Android 9 or later).
2. Open it and use the recommended setup for your device, or choose the options yourself.
3. Follow **Device check**. It lists the permissions and settings your device needs, and the Compatibility Helper if it is required.
4. Put your device to sleep as usual. **Home** shows the result when you wake it.

Recent compatible AYN and Retroid handhelds do not require the Helper.

> [!IMPORTANT]
> **AYANEO / KONKR devices:** If your device has DuraSpeed, make sure to disable it in Android Settings. Setting battery usage to Unrestricted is not enough.
> See the [device-specific guide](https://github.com/Baggio94/SleepManager/wiki/Your-Handheld) for more details.

## Documentation

The [Wiki](https://github.com/Baggio94/SleepManager/wiki) covers installation, device-specific recommendations, system controls, integrations, advanced settings and troubleshooting.

- [Quick Start](https://github.com/Baggio94/SleepManager/wiki/Quick-Start) · [Your Handheld](https://github.com/Baggio94/SleepManager/wiki/Your-Handheld)
- [Games & Apps](https://github.com/Baggio94/SleepManager/wiki/Games-and-Apps) · [App Integrations](https://github.com/Baggio94/SleepManager/wiki#app-integrations)
- [Troubleshooting & FAQ](https://github.com/Baggio94/SleepManager/wiki/Troubleshooting-and-FAQ) · [Reporting an Issue](https://github.com/Baggio94/SleepManager/wiki/Reporting-an-Issue)
- [Changelog](CHANGELOG.md) · [Release Notes](RELEASE_NOTES.md)

## License

SleepManager is distributed under the [GNU GPL-3.0](LICENSE).
