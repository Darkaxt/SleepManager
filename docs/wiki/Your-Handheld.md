# Your Handheld

SleepManager supports Android 9 (API 28) or newer. Hardware support and firmware behavior determine which controls are available.

## AYN

Recent compatible AYN devices can control Wi-Fi, Bluetooth and Battery Saver directly, without the Helper, and offer the [Games & Apps](https://github.com/Baggio94/SleepManager/wiki/Games-and-Apps) options. On the AYN Thor, **Force SELinux** may block access to the lid sensor. If Closed-lid protection is unavailable, check that setting and reopen SleepManager after changing it. Clamshell and Charging Separation controls are offered only when the required hardware and system controls are detected.

## Retroid

Recent compatible Retroid devices can control Wi-Fi, Bluetooth and Battery Saver directly, without the Helper, and offer the [Games & Apps](https://github.com/Baggio94/SleepManager/wiki/Games-and-Apps) options. If "Clean process when standby" is on, turn on **Protect the open game**. On clamshell devices such as Pocket Duo and Pocket Flip, lid-related options depend on the detected sensor and supported controls.

## AYANEO / KONKR

> [!IMPORTANT]
> If your device has DuraSpeed, disable it in Android Settings. Setting battery usage to Unrestricted is not enough.

DuraSpeed can restrict SleepManager, its Helper and sync apps during long standby. Disabling it resolved overnight restoration failures on a KONKR Pocket Advance. These devices use the Helper for Wi-Fi and Bluetooth.

Devices with **Root Script** in their Handheld Settings, such as the KONKR Pocket Advance, can also use Battery Saver during sleep after a one-time setup, explained in **Sleep → Wireless & battery**.

In the Handheld Settings, leave **Turn off Wi-Fi when screen is off** on **Never**, so that only SleepManager controls Wi-Fi.

## ANBERNIC and other Android devices

Use **About → Device check** to see whether the Compatibility Helper is needed. Firmware support varies: if Wi-Fi or Bluetooth does not come back, check **Activity** and **Device check**.

ANBERNIC devices with a **Run Shell** page, such as the RG Rotate, can also use Battery Saver during sleep after a one-time setup, explained in **Sleep → Wireless & battery**.

## Compatibility reference

- Android **9 / API 28 or newer**
- Recent compatible **AYN and Retroid** devices use direct Wi-Fi/Bluetooth control automatically and do **not** require the Helper
- Other devices use the **SleepManager Compatibility Helper** for Wi-Fi and Bluetooth control
- RAOfflineProxy **v2.0.0-alpha1 or newer** for SleepManager integration
- Main package: `com.med.sleepmanager`
- Helper package: `com.med.sleepmanager.helper`
- Clamshell-specific controls appear only when a compatible lid sensor and the required hardware support are detected

See [Clamshell Options](https://github.com/Baggio94/SleepManager/wiki/Clamshell-Options) and [Compatibility Helper](https://github.com/Baggio94/SleepManager/wiki/Compatibility-Helper).
