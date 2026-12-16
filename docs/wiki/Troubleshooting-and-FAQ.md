# Troubleshooting & FAQ

## Wi-Fi or Bluetooth Does Not Change

On **AYANEO / KONKR devices that have DuraSpeed**, switch **DuraSpeed OFF** in Android Settings first. DuraSpeed may interfere with background sleep/wake restoration even when the app's Android battery setting says **Unrestricted**.

SleepManager uses direct radio control automatically on supported recent AYN and Retroid devices.

If your device requires the **Compatibility Helper**, make sure it is installed, up to date and exempt from battery optimization. If SleepManager reports that Wi-Fi control access is required, enable **Settings → Apps → Special app access → Wi-Fi control → SleepManager Helper**.

Then check **Activity** for the latest sleep/wake actions and use **Copy log** if you need more details.

## Syncthing-Fork Does Not Stop or Resume

Make sure this option is enabled in Syncthing-Fork:

**Settings → Behaviour → Service Control by Broadcast**

Then confirm **Syncthing-Fork** is enabled in SleepManager.

## BasicSync Does Not Respond

Make sure **Allow remote control** is enabled in BasicSync.

For state-aware sleep/wake control, use **BasicSync 3.18+**. Advanced completion-aware sync features require **BasicSync 3.19+**.

## RAOfflineProxy Does Not Start on Wake

Confirm that RAOfflineProxy **v2.0.0-alpha1 or newer** is installed and that its Android battery usage is set to **Unrestricted** under **Settings → Apps → RAOfflineProxy → App battery usage**.

If SleepManager shows **Control permission missing**, install/update RAOfflineProxy first and then reinstall/update SleepManager so Android can grant RAOfflineProxy's control permission.

Use **Activity → Copy log** to check the proxy state, queue state, pending ownership and any background-start error.

## Tailscale Does Not Reconnect

Open the official Tailscale Android app and confirm that you are signed in and that Tailscale can connect normally.

SleepManager reconnects Tailscale only when it performed the sleep disconnect.

## JamesDSP Does Not Switch State

Make sure a supported **JamesDSP Manager** or **RootlessJamesDSP** build is installed and that the JamesDSP integration is enabled in SleepManager.

## Key Mapper Does Not Pause or Resume Mappings

Confirm that **Key Mapper 4.7.0+** is installed, its accessibility service is enabled, and the **Key Mapper** switch is enabled under SleepManager's App Integrations.

Open Key Mapper once if SleepManager shows the mapping state as **Unknown**. SleepManager deliberately avoids pausing mappings until Key Mapper has reported their state. Look for **Key Mapper pause requested** and **Key Mapper state restored** events in SleepManager's Activity log. These messages confirm the commands were requested; check Key Mapper's own **Running / Paused** status to verify that they took effect.

## Closed-Lid Protection Does Not Work

Make sure SleepManager detects a compatible lid sensor and that **Closed-Lid Protection** is enabled.

If Android asks for **Device Admin** permission, it must be granted for SleepManager to return the device to sleep after a closed-lid false wake.

## Custom Delay Does Not Trigger Correctly

Make sure Android has granted the required **Exact Alarm** permission.

## SleepManager Unexpectedly Stops or Does Not Run Reliably in the Background

Open:

**About → Background Reliability**

Check **Battery Optimization** and **Unused App Restrictions**.

On Android 11+, you can also use **Activity → Copy log** to include recent Android process-exit information when available.



## Still having an issue?

[Reporting an Issue](https://github.com/Baggio94/SleepManager/wiki/Reporting-an-Issue)
