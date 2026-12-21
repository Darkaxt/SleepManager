# SleepManager 0.9.0.1 / Helper 1.1.7.2

This Darkaxt fork release merges upstream **SleepManager 0.9.0** (battery history, smoother UI, Battery Saver dark-theme fix) on top of the fork's integration removals and sleep/wake engine fixes.

> **Note**
>
> **Recent compatible AYN and Retroid devices:** Wi-Fi and Bluetooth can be controlled directly, without the Compatibility Helper.
>
> **Other devices:** the optional **SleepManager Helper 1.1.7.2** remains available for Wi-Fi/Bluetooth control. If prompted, exempt the Helper from battery optimization and allow Wi-Fi control access in Android settings.

> [!WARNING]
> **AYANEO / KONKR devices with DuraSpeed:** disable **DuraSpeed** in Android Settings. Battery usage set to Unrestricted does not override DuraSpeed's background restrictions.

## What's New (upstream 0.9.0)

- **Battery history** in Stats: battery level over the last 24 hours or 7 days, with awake, charging, lid closed and external display shown as simple tracks. Slide your finger across the chart to inspect any moment: battery change, drain per hour and false wakes. The summary shows total standby time, average standby drain and false wakes blocked. History stays on your device.

## What's Improved (upstream 0.9.0)

- Smoother Home scrolling: device and app checks no longer run while the screen is drawing, and live updates wait until a swipe has settled.
- The navigation drawer now opens from the menu button only, so diagonal swipes on Home always scroll.
- Faster, smaller release build.
- More robust background service on stop and when closed-lid monitoring starts.

## What's Fixed (upstream 0.9.0)

- Battery Saver during sleep no longer switches a light or automatic system theme to dark and back on wake. That switch could make the home screen crash ("Quickstep has stopped") behind a third-party launcher such as Cocoon.

## Fork changes in this release

- **Tailscale / TailDNS / TailD handling is unchanged.** Upstream moved Tailscale verification into its own class; the fork's behaviour moved with it: when several clients are installed, SleepManager disconnects them in order and reconnects only the one whose disconnect actually brought the tunnel down.
- **Each sleep step keeps its own wake lock**, including the Syncthing check and Tailscale verification in their new classes.
- **The Battery Saver theme setting is retried after you disable SleepManager**, like the rest of Battery Saver, if it could not be put back at that moment.
- **Closed-lid restarts stay asleep:** after the service restarts with the lid closed, SleepManager reads the lid switch before deciding whether this is a real wake.
- **Disable is final:** a lid check still running when you disable SleepManager no longer changes Charging Separation afterwards, and enabling SleepManager again during a pending restore keeps it running.
- **Battery history drain** ignores standby sessions that were partly charging, even when the charging part is outside the visible range.
- BasicSync, Key Mapper and JamesDSP stay removed (since 0.8.0.14).

## Contributors

- @gildor: behavior and battery history recording (upstream #57)

## Compatibility

- SleepManager **0.9.0.1 / versionCode 586**
- SleepManager Helper **1.1.7.2 / versionCode 1123** (unchanged)
- Android **9 / API 28 or newer**
- Existing SleepManager settings are retained when updating an official signed build
- No root, Shizuku or ADB is required for normal use

## Installation and Updating

Install **SleepManager-0.9.0.1.apk** over your existing Darkaxt fork version, or use **About → Updates** to install the new stable release. No Helper update is required if you already have 1.1.7.2.

On a first install, open SleepManager, select the actions and integrations you want, enable SleepManager, then tap **Finish setup**. Install the optional Helper only when your device requires it.

## Maintained fork compatibility

This release merges exact upstream 6b1d3687d983f44485a99ccbc5fafbdd92829d5a (0.9.0).
Both APKs use the existing permanent fork certificate and signature-protected Helper
contract. Updates come only from Darkaxt/SleepManager; fork settings/data remain
compatible. No device installation or validation is claimed.
