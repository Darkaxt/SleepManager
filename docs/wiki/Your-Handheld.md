# Your Handheld

SleepManager supports Android 9 (API 28) or newer. Hardware support and firmware behavior determine which controls are available.

## AYN

Recent compatible AYN devices can control Wi-Fi and Bluetooth directly, without the Helper. On the AYN Thor, **Force SELinux** may block access to the lid sensor. If Closed-Lid Protection is unavailable, check that setting and restart SleepManager after changing it. Clamshell and Charging Separation controls are offered only when the required hardware and system controls are detected.

## Retroid

Recent compatible Retroid devices can use direct Wi-Fi and Bluetooth control. On clamshell devices such as Pocket Duo and Pocket Flip, lid-related options depend on the detected sensor and supported controls.

## AYANEO / KONKR

> [!IMPORTANT]
> If your device has DuraSpeed, disable it in Android Settings. Setting battery usage to Unrestricted is not enough.

DuraSpeed can restrict SleepManager, its Helper and sync apps during long standby. Disabling it resolved overnight restoration failures on a KONKR Pocket Advance. Follow the in-app Helper and background reliability prompts if required.

## ANBERNIC and other Android devices

Use SleepManager's setup prompts to determine whether the Compatibility Helper is needed. Firmware support varies; check the Activity log and background reliability settings if radio restoration fails.

## Compatibility reference

- Android **9 / API 28 or newer**
- Recent compatible **AYN and Retroid** devices use direct Wi-Fi/Bluetooth control automatically and do **not** require the Helper
- Other devices use the **SleepManager Compatibility Helper** for Wi-Fi and Bluetooth control
- RAOfflineProxy **v2.0.0-alpha1 or newer** for SleepManager integration
- Key Mapper **4.7.0 or newer** for optional state-aware mapping pause/resume
- Main package: `com.med.sleepmanager`
- Helper package: `com.med.sleepmanager.helper`
- Clamshell-specific controls appear only when a compatible lid sensor and the required hardware support are detected

See [Clamshell Options](https://github.com/Baggio94/SleepManager/wiki/Clamshell-Options) and [Compatibility Helper](https://github.com/Baggio94/SleepManager/wiki/Compatibility-Helper).
