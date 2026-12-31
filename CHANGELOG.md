# Changelog

## 1.0.0.1 — 2026-12-31

- Merge upstream 1.0.0 (`485438aaeac4`) with history intact: the new interface, controller support,
  sleep report, game sound, closing apps, Battery Saver on more devices and the fixes listed below
  under 1.0.0. The new pages use this fork's Tailscale / TailDNS support and its update source.
- A second sleep while the previous wake is still restoring now starts as a sleep of its own, and
  what was not restored yet comes back on the next wake. Tailscale or TailDNS that had already
  reconnected is disconnected again, and never swapped for the other app.
- Wi-Fi and Bluetooth that the Helper had not restored yet are remembered through the next sleep, and
  a late Helper answer cannot be taken for the new sleep's.
- An app uninstalled during sleep is recognised by the exact app that was stopped: TailDNS and the
  official Tailscale app are told apart.
- Battery Saver is confirmed by reading it back on every device, also where it uses Android's own
  settings instead of direct control.
- A sleep that was open while updating from 0.9.1.3 is still restored.
- Wi-Fi or Bluetooth that the Helper has only just turned on again counts as on for the next sleep, also
  when the other of the two could not be restored at first.
- After a restart during a second sleep, Wi-Fi still waits for the VPN to disconnect, and
  Syncthing-Fork is still resumed on the next wake.
- App integrations shows the name of the installed VPN app that Open starts, and that Tailscale and
  TailDNS are both supported.
- Main 1.0.0.1/code 590; Helper 1.1.8.1/code 1124; fork signing identity unchanged.

## 1.0.0 — 2026-12-31

### New interface
- **App integrations** and **Sync apps** show one card per installed app, with its current state and what happens to it during sleep. A missing permission or an outdated app stands out, with a button to fix it when there is one.
- **Home** shows how well the device last slept and the few options most people change. Everything else is on the **Sleep** page, sorted into Wireless & battery, Game & apps, Sync apps, App integrations, Lid & dock, and Delay & conditions. Sections a device cannot use are not shown, and descriptions only name what works on it.
- After a sleep on the charger, Home shows how much the battery gained.
- **First launch** offers a recommended setup for the device in one press. Both choices show without scrolling, and the text grows to fill the screen, from small square consoles to phones.
- **Device check** gathers the permissions and device settings SleepManager needs, with a button for each one that needs attention.
- First launch and Device check name the device as its maker does, such as "RG 405M" or "Odin 3".
- **Install the Helper** has its own page, opened from Device check. It explains what Android will ask, why the "older app" warning is normal, and what to do if the install was refused.
- **Stats** starts with the battery level, the standby time left and three key figures, then the history. Everything else is under Details.
- **Battery history** has a new chart: charging is shown in green, a single band shows when the device was awake or asleep, and the details of a period say whether the lid was closed or an external display was connected.
- **Activity** shows one card per sleep, with how long it lasted and what was turned off and back on. Press A or tap for each step. Problems stand out and say what to check.
- **About** shows the version, updates, Device check and links. Options about the app are in **About → Settings**.
- **Updates** install the Helper first, then SleepManager, from a single button. The download shows its progress, and a refused or cancelled install says what to do next.
- Each sleep option has its own card. Wi-Fi, Bluetooth, Battery Saver and the conditions show their current state, and what is already off is described as staying off.
- When both versions of Syncthing-Fork are installed, **Sync apps** lets you choose which one to stop. Otherwise the installed one is used.
- Messages appear inside the app, in the same style, and say what to do when something fails.
- Cards that open on the spot, in Stats and Activity, open and close smoothly, and the page moves to show them.
- Pages adapt to wide, 4:3, square and vertical screens.
- Text is slightly larger on the Retroid Pocket Classic, whose screen is small and very sharp.
- Existing settings are kept.

### New icon
- SleepManager has a new icon, a crescent and a star, also used in the status bar, in notifications and for the Quick Settings tile. It follows themed icons on Android 13 and later.
- The Quick Settings tile always says On or Off below its name.
- The Helper has its own icon, the same drawing in reversed colors, so that it is easy to recognize in Android settings and during installation. Helper **1.1.8 / versionCode 1122**.

### Controller support
- Every action works with a controller as well as with a finger: D-pad to move, A to select, B to go back, L1 and R1 to change page. A clear frame shows what is selected, and button hints appear only while a controller is used.
- B returns to the item you came from.
- The frame follows the same rules on every page: a section opens on its first option, left returns to the open section, up and down enter a row on its first item, and leaving the menu returns to where you were.
- Battery history can be explored with A, left and right, with the details of each period above the chart. Times and delays use − and + instead of a clock dial.

### Games and emulators during sleep
On devices with direct system control:
- **Pause game sound** pauses the sound of the open game during sleep and restarts it first on wake. Many emulators keep a silent sound output open, which stops the device from sleeping deeply. The game itself keeps running. Games that play sound through AAudio cannot be paused this way.
- **Close apps during sleep** closes the apps you choose each time the device sleeps, and removes them from recent apps on Android 12 and newer. None is chosen by default.
- **Protect the open game** stops the firmware's "Clean process when standby" from closing the open game during sleep, when that cleaner is on.
- After wake, Home says whether the open game stayed open, or was closed and why.
- **Fix status bar on wake** (Odin 3) hides the status bar the system can leave over full-screen games.

### Battery Saver on more devices
- On ANBERNIC devices with a "Run Shell" page, such as the RG Rotate, SleepManager can now turn Battery Saver on during sleep. **Sleep → Wireless & battery** explains the one-time setup, which needs no computer.
- AYANEO and KONKR devices with **Root Script** in their Handheld Settings, such as the KONKR Pocket Advance, can do the same.
- Other devices without direct control can allow it from a computer.

### Sleep report
- After a sleep of at least 10 minutes, Home and Activity show how much of it was deep sleep and how much battery was used.
- The battery level in Stats and the battery used by a sleep have one decimal, when the device measures it finely enough.
- When an app kept the device awake, SleepManager names it on Home and in a notification, and offers to pause its sound or close it during sleep. It never closes anything without being asked.

### RAOfflineProxy
- Wi-Fi no longer stays on for the whole sleep when SleepManager is not allowed to control RAOfflineProxy, which could empty the battery within days. RAOfflineProxy is left running and Wi-Fi turns off as chosen.
- When RAOfflineProxy is busy or does not answer, SleepManager waits 5 minutes at most, then turns Wi-Fi off.
- Activity says why RAOfflineProxy was left running and what to do.

### Sleep and wake
- Wi-Fi and Bluetooth no longer stay on for a whole sleep when the device goes back to sleep before an app, such as Tailscale or RAOfflineProxy, is restored. With the Helper, nothing was turned off in that case.
- With the Helper, Bluetooth no longer stays on when the device goes back to sleep within a second of waking.
- An app uninstalled during sleep no longer blocks the next sleeps.
- SleepManager keeps running when it is turned off and on again right after a wake.
- With **Only when unplugged**, unplugging the device while it sleeps now starts the sleep actions.
- Direct system control is found even when it becomes available after SleepManager has started.
- After turning off **Force SELinux**, reopening SleepManager is enough to detect the lid sensor.

### Recent apps
- SleepManager now appears in recent apps like any other app and reopens where you left it.
- **About → Settings → Hide from recent apps** brings the previous behavior back for devices that stop SleepManager when it is swiped away.

### Other changes
- SleepManager can be turned on before the Helper is installed; Device check shows what Wi-Fi and Bluetooth still need. Until then, Home says that setup is not finished and Activity says that they were left unchanged.
- Activity keeps more history, and **Advanced diagnostics** is now in **About → Settings**.
- Times in Battery history and in **Delay & conditions** follow the 12 or 24-hour setting of the device.
- Stats, Battery history and **Delay & conditions** say when the device is plugged in but not charging, instead of "Charging".
- Battery history shows a wake or a charge at once instead of up to a minute later, and percentages are written the same way in every language.
- **Allow** opens the notification settings when Android no longer shows its question.
- Activity no longer says that the home screen or a system app was left running: they always are.
- The SleepManager notification appears as soon as notifications are allowed. On a first installation, it stayed missing until the service restarted.
- A sleep that ends because the device was plugged in shows its deep sleep and counts in the averages. It was shown as a sleep on the charger.
- Plugging the device in during sleep no longer splits that sleep in two in Activity.
- The update notification opens **About** even when SleepManager is already open. Reopening SleepManager from recent apps no longer goes back there.
- Activity tells an app update from a device restart, and no longer shows a Wake entry when the service starts without a sleep before it.
- Copied logs list the firmware settings that can affect sleep or close background apps.

### Compatibility
- Main app: **1.0.0 / versionCode 577**.

## 0.9.1.3 — 2026-12-28

- Turning the screen off right after a wake, before the Helper had answered it, no longer
  leaves Wi-Fi and Bluetooth on for that whole sleep: the new sleep runs as soon as the
  Helper has restored the radios, with the normal delay and conditions.
- Turning the screen off while Syncthing or Tailscale is still being restored asks for the radio
  sleep again. Before, the radios stayed on, or were turned off without being restored on the next wake.
- The new sleep waits (at most 8 s) until the restored radios report on, so one that is still
  starting is not mistaken for one that was off. This needs the read-only Wi-Fi state permission
  (and Bluetooth on Android 11 and older).
- A Helper answer lost while the app restarted is asked for again. Answers to an earlier radio
  sleep of the same cycle are ignored.
- Waking during the Tailscale disconnect check and sleeping again no longer drops the radio sleep,
  and Tailscale is no longer reconnected during a sleep.
- A second sleep that continues an open cycle checks the sleep conditions again, also with direct
  radio control.
- The emulator sleep/wake script checks this, and saves the app, service and broadcast state when a check fails.
- Main 0.9.1.3/code 589; Helper unchanged 1.1.7.2/code 1123; fork signing identity unchanged.

## 0.9.1.2 — 2026-12-27

- Battery Saver turned on for sleep is only treated as restored once Android's
  `low_power_sticky` flag reads back as cleared. Before, a clear that did not land while a
  charger had paused the mode released SleepManager's claim, and Battery Saver could come
  back on unplug. The claim now stays and is retried on power changes, wake, recovery and disable.
- A paused claim no longer keeps Battery Saver off for the rest of the sleep or the next one,
  also when the control could not be read at the moment of plugging in,
  and recovery clears the flag when a restart interrupted turning Battery Saver on.
- `bootstrap_and_build.sh` refreshes a wrapper left by an older checkout, and the emulator
  regression script refuses any Gradle other than the pinned 9.9.4. All builds use Gradle 9.9.4.
- Versions 0.5.3 and older moved to [docs/CHANGELOG-ARCHIVE.md](docs/CHANGELOG-ARCHIVE.md).
- Main 0.9.1.2/code 588; Helper unchanged 1.1.7.2/code 1123; fork signing identity unchanged.

## 0.9.1.1 — 2026-12-24

- Merge upstream 0.9.1 (`7dc7bf2572c9`) with history intact: Battery Saver no longer comes
  back after wake when a charger was connected and removed during sleep. Android's
  `low_power_sticky` flag is cleared after SleepManager enables Battery Saver and again when
  it restores an owned state; service recovery uses the same path.
- Fork behaviour kept: durable ownership before each privileged change, the read-back policy
  writes and the policy restore order. Upstream's periodic-sync helpers stay removed.
- Main 0.9.1.1/code 587; Helper unchanged 1.1.7.2/code 1123; fork signing identity unchanged.

## 0.9.0.1 — 2026-12-21

- Merge upstream 0.9.0 (`6b1d3687d983`) with history intact: Stats → Battery history, smoother
  Home (HomeEnvironment read on the refresh worker, HomeScreen split, drawer opens from the
  menu button), R8 release builds with baseline profiles, the Battery Saver dark-theme fix,
  late-callback guards and the service split into dedicated classes.
- Fork logic ported into the new classes: TailscaleVerifier keeps package-aware disconnect
  candidates and reconnects only the verified owner; the Syncthing probe and Tailscale
  verification keep their own sleep-transition wake locks. Upstream's BasicSyncWakeRestorer
  and the BasicSync/Key Mapper/JamesDSP Home fields are dropped (removed in 0.8.0.14).
- The Battery Saver restore participant stays pending while the sleep-time Battery Saver
  policy change is not yet put back, so the disable retry also retries that restore.
- Helper compatibility matrix follows upstream: Helper 1.1.1 is no longer tested.
- Pre-release audit fixes: the Battery Saver policy write is judged by reading it back, and an
  unreadable result keeps ownership so the original can still be restored; the policy is only
  restored after Battery Saver itself and either one pending keeps the restore pending;
  recovery re-applies Battery Saver without the forced dark theme; enabled recovery and the
  first screen replay wait for the off-main lid probe, so a closed-lid restart is not taken as
  a real wake; a late lid probe or closed-lid callback no longer acts after disable; a
  re-enable during a disable restore keeps the service running and a stale retry alarm no
  longer starts a restore-only round; battery history drain uses whole-session power.
- Main 0.9.0.1/code 586; Helper unchanged 1.1.7.2/code 1123; fork signing identity unchanged.

## 0.8.1.1 — 2026-11-28

- Merge upstream 0.8.1 (`cc83e5f9fd69`) with history intact: RAOfflineProxy Automation
  API v3 support (RAOfflineProxy 3.1.0-alpha1) while retaining API v1/v2; unknown future
  versions remain rejected. Fork removals, restore registry and Helper changes retained.
- Main 0.8.1.1/code 585; Helper unchanged 1.1.7.2/code 1123; fork signing identity unchanged.

## 0.8.0.14 — 2026-11-23

- Removed the BasicSync, Key Mapper and JamesDSP integrations, including BasicSync-only
  periodic sync and sync-then-stop maintenance. Restore records left by 0.8.0.13 for these
  connectors are ignored and dropped (`RestoreParticipants.RETIRED_CONNECTOR_IDS`).
  Syncthing-Fork, Tailscale/TailDNS/TailD, RAOfflineProxy, radios, Battery Saver and
  charging separation are unchanged.
- Main 0.8.0.14/code 584; Helper unchanged 1.1.7.2/code 1123.

## 0.8.0.13 — 2026-11-23

- Service recovery (onCreate, onStartCommand, screen-state replay, onDestroy) declared per
  participant in `RestoreParticipants` and run by `ServiceRecoveryCoordinator`; behaviour
  pinned by characterization tests. JamesDSP/BasicSync/Key Mapper verification limits
  documented with the required upstream changes.
- Main 0.8.0.13/code 583; Helper unchanged 1.1.7.2/code 1123.

## 0.8.0.12 — 2026-11-23

- Audit follow-ups: strict BasicSync/Key Mapper state validation with API 34+ sender
  attribution checks (`BroadcastSenderPolicy`); `RestoreTransaction` participant registry
  and `RestoreCoordinator` for wake/disable immediate restores, Forget and completion.
  Syncthing unchanged (stop already verified; FOLLOW has no reliable success signal).
- Main 0.8.0.12/code 582; Helper unchanged 1.1.7.2/code 1123.

## 0.8.0.11 — 2026-11-23

- Design-audit fixes: disabled-state restore retry with bounded backoff; verified-disconnect
  Tailscale owner attribution (Android redacts the VPN owner UID); installed-label client name;
  Forget clears all cycle-keyed restore stores; per-step sleep-transition wake locks; Helper
  accepts V1 commands only while a same-signer package owns the V1 control permission;
  untracked committed `.pyc` files.
- Main 0.8.0.11/code 581; Helper 1.1.7.2/code 1123, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.10 — 2026-11-21

- Merge the exact upstream download-badge refresh `74d3bf5b9182` with history intact.
- Upstream base remains 0.8.0; no new runtime feature or Helper change.
- Main 0.8.0.10/code 580; Helper 1.1.7.1/code 1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.9 — 2026-11-20

- Merge the exact upstream download-badge refresh `f410a2dd83bc` with history intact.
- Upstream base remains 0.8.0; no new runtime feature or Helper change.
- Main 0.8.0.9/code 579; Helper 1.1.7.1/code 1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.8 — 2026-11-19

- Merge the exact upstream download-badge refresh `65f3baebb49f` with history intact.
- Upstream base remains 0.8.0; no new runtime feature or Helper change.
- Main 0.8.0.8/code 578; Helper 1.1.7.1/code 1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.7 — 2026-11-18

- Merge the exact upstream download-badge refresh `1ccfe82ae465` with history intact.
- Upstream base remains 0.8.0; no new runtime feature or Helper change.
- Main 0.8.0.7/code 577; Helper 1.1.7.1/code 1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.6 — 2026-11-17

- Merge the exact upstream download-badge refresh `fb2cc3a4c228` with history intact.
- Upstream base remains0.8.0; no new runtime feature or Helper change.
- Main0.8.0.6/code576; Helper1.1.7.1/code1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.5 — 2026-11-16

- Merge the exact upstream download-badge refresh `7d11974a1852` with history intact.
- Upstream base remains0.8.0; no new runtime feature or Helper change.
- Main0.8.0.5/code575; Helper1.1.7.1/code1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.4 — 2026-11-14

- Merge the exact two upstream download-badge refresh commits `77cf237ffd4f` with history intact.
- Upstream base remains0.8.0; no new runtime feature or Helper change.
- Main0.8.0.4/code574; Helper1.1.7.1/code1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.3 — 2026-11-13

- Merge the exact upstream download-badge refresh `650e04b8bc52` with history intact.
- Upstream base remains0.8.0; no new runtime feature or Helper change.
- Main0.8.0.3/code573; Helper1.1.7.1/code1122, existing package IDs, settings,
  signature-protected pairing, permanent common certificate and fork update origin.

## 0.8.0.2 — 2026-11-12

- Merge all three upstream badge/documentation commits through `1be00c5680d7`.
- Preserve upstream base0.8.0 and existing Main/Helper behavior; no new runtime feature.
- Main0.8.0.2/code572; unchanged Helper1.1.7.1/code1122, package IDs, permanent
  common signer, signature-protected pairing, retained settings and fork update origin.

## 0.8.0.1 — 2026-11-11

- Incorporate upstream 0.8.0 through `76d1f0ca689a`: optional Key Mapper 4.7+
  mappings control and background Home refresh with change-based invalidation.
- Preserve official Tailscale/TailDNS active-VPN ownership, exact restore tokens,
  retained settings, Darkaxt-only updates and the permanent common signing pin.
- Main 0.8.0.1/code571; unchanged Helper1.1.7.1/code1122. No device actions.
## 0.9.0 — 2026-12-20

### Battery history
- New **Stats → Battery history** card over the last 24 hours or 7 days, headed by total standby time, average standby drain (%/h) and blocked false wakes.
- One yes/no track each for **Awake**, **Charging**, **Lid closed** and **Ext. display**; lid and display tracks only appear on devices that report them.
- Dots mark blocked false wakes and hatching marks periods that were not recorded.
- Tap or slide a finger across the chart to inspect a period: duration, battery level, standby drain (% and %/h), power state and false wakes, on two lines.
- While history is still young, the chart zooms onto the recorded period and shows since when it has been recording.
- History is recorded by the service while SleepManager is enabled, kept for 7 days on the device only, with no polling, alarms or extra wake locks.
- Recording contributed by @gildor (#57).

### Smoother UI
- Home no longer reads packages, system files or device policy while drawing; those checks run on the background refresh.
- Home is split into independent cards, renders as a single scroll surface, and defers live updates until a swipe settles.
- The navigation drawer opens from the menu button only, so diagonal swipes always scroll.
- Release builds now install AndroidX/Compose baseline profiles and are optimized with R8 (app code unchanged), roughly a third of the previous APK size.

### Reliability
- Battery Saver during sleep no longer forces Android's dark theme. On a light or automatic system theme, turning it off on wake switched the theme just as apps resumed, which could make the stock launcher crash ("Quickstep has stopped") behind a third-party home app such as Cocoon. SleepManager now sets Battery Saver's `enable_night_mode=false` for the sleep and restores the original policy on wake, on disable and after a restart.
- The service ignores late callbacks after it is stopped.
- The closed-lid state is read off the main thread when monitoring starts.
- Explicit refresh requests are coalesced, and a failed background refresh no longer retries in a loop.
- Charging Separation, external-display detection, Tailscale verification, Battery Saver, BasicSync wake restore and the Syncthing pre-sleep check moved out of the main service into dedicated classes, with no behavior change.
- Helper 1.1.1 is no longer part of the compatibility matrix.

### Compatibility
- Main app: **0.9.0 / versionCode 572**.
- Helper remains **1.1.7 / versionCode 1121**.
- Existing signing identity and Android 9+ minimum remain unchanged.
- Validated on AYN Thor: update over 0.8.1 keeps settings, sleep/wake cycles with Wi-Fi, Bluetooth and Syncthing-Fork, and the new Stats card.

---

## 0.8.1 — 2026-11-27

### RAOfflineProxy compatibility
- Added support for Automation API v3, including RAOfflineProxy 3.1.0-alpha1, while retaining API v1/v2 compatibility.
- The additional `host` status field does not change sleep/wake control, queue protection or pending-award handling.
- Unified the supported API version check used by the UI and sleep policy; unknown future versions remain rejected.
- Added regression tests for API v3 status parsing, queue protection, stop ownership and wake restoration.

### Compatibility
- Upstream main app: **0.8.1 / versionCode 571**; upstream Helper **1.1.7 / versionCode 1121**.

---

## 0.8.0 — 2026-11-10

### Key Mapper integration
- Added optional **Key Mapper 4.7.0+** state-aware mappings control, off by default.
- Pauses mappings only when they were observed active before the sleep transaction.
- Resumes only mappings that SleepManager requested to pause; respects manually paused mappings.
- Unknown initial state is left unchanged; does not stop Key Mapper or its accessibility service.
- Added mapping status and restore ownership to App Integrations / diagnostics.

### Home UI responsiveness
- Moved periodic Home live-status reads and change comparison off the UI thread.
- Invalidates only affected Compose state for metadata, dashboard, stats and Activity log.
- Retains the 3-second foreground cadence, immediate action refresh and lifecycle safeguards.
- Added JVM tests for the change-detection policy and Key Mapper behavior.

### Compatibility and validation
- Main app: **0.8.0 / versionCode 570**.
- Helper remains **1.1.7 / versionCode 1121**.
- Key Mapper **4.7.0+** is required for the new integration.
- Normal mappings pause/resume and Syncthing-Fork STOP/FOLLOW were observed on AYN Thor.
- Existing signing identity and Android 9+ minimum remain unchanged.

---

## 0.7.3.1 — 2026-10-20

- Incorporate upstream 0.7.3 through 851a1bd: touch controls, expanded Custom
  durations, RAOfflineProxy 2.2 permission support and read-only Status API v1.
- Retain official Tailscale/TailDNS ownership, exact restore targets, existing
  settings and Darkaxt-only updates with the permanent paired signer.
- Main 0.7.3.1/code 568; unchanged Helper 1.1.7.1/code 1122. No device deployment.

## 0.7.3

### Touch-first interface
- Removed the legacy custom gamepad focus/navigation layer in favor of standard Android touch interaction.
- Reworked Home Grace Period into a 2×2 selector with Immediate, 5s, 10s and Custom.
- Added Custom choices of 1, 2, 3, 5, 10, 15 and 30 minutes, plus 1 hour; selection is saved only on Done and the selected label displays clearly.
- Moved Custom Delay out of Advanced to avoid a duplicate setting.
- Replaced the Advanced battery threshold control with a −/+ stepper (20–60% in 10% increments).
- Removed unnecessary hidden Home placeholders and added stable keys to main list cards.

### RAOfflineProxy compatibility
- Added the native Android runtime permission prompt for RAOfflineProxy v2.2 builds that declare CONTROL_PROXY as a dangerous permission.
- Preserved the existing guidance for earlier install-time permission behavior and existing sleep/wake integration semantics.

### Read-only launcher Status API
- Added versioned ContentProvider `content://com.med.sleepmanager.status` with `enabled` and `serviceRunning` fields and state change notifications.
- Added provider instrumentation tests and `docs/status-api.md` for third-party launcher integration.
- The API does not expose controls or private diagnostics and does not start SleepManager's service.

### Compatibility
- Main app: **0.7.3 / versionCode 567**.
- Helper: **1.1.7 / versionCode 1121**, unchanged.
- Android **9 / API 28 or newer**; upgrades retain existing settings when signatures match.
- Existing sleep/wake automation, restore ownership and sync integrations are unchanged.
- The separate 0.7.4 background UI refresh optimization is not included.

---

Release notes are organized by version and focus on user-visible behavior first.

## 0.7.2.1 — 2026-10-10

- Incorporated the complete upstream 0.7.2 history, including direct radio
  control, Helper v2 recovery, RAOfflineProxy v2 and diagnostics improvements.
- Preserved TailDNS and official Tailscale package-bound transactions, fork-only
  updates, settings identities and the permanent paired signing certificate.
- Main: **0.7.2.1 / versionCode 561**. Helper: **1.1.7.1 / 1122**.

## 0.7.2 — 2026-10-07

### Direct radio control and Compatibility Helper

- SleepManager now uses direct Wi-Fi/Bluetooth control automatically when compatible system radio control is available.
- Supported recent AYN and Retroid devices no longer require the Compatibility Helper.
- On other devices, the Compatibility Helper remains the fallback for Wi-Fi/Bluetooth control.
- Helper battery-optimization exemption is required on Helper-based devices; Wi-Fi control special access is requested only when Android explicitly reports it as denied.
- Direct-radio devices no longer surface unnecessary Helper installation or update prompts.
- Radio ownership and restoration remain state-aware so SleepManager restores only what it changed.

### Sleep/wake reliability

- Strengthened recovery after interrupted sleep/wake cycles and process restarts.
- Improved closed-lid false-wake preservation so pending ownership survives until a real wake.
- Hardened Syncthing STOP ordering before disruptive radio changes.
- Added a short external-power disconnect recheck to avoid false Battery Saver failures caused by transient Charging Separation power events.
- Improved structured diagnostics for direct PServer radio restoration.

### Diagnostics 2.0

- Expanded multi-cycle history with per-cycle sleep/wake timing and false-wake tracking.
- Added optional system and memory snapshots for diagnostic cycles.
- Added Android ApplicationExitInfo/process-exit context when available.
- Improved Activity chronology and transition reporting.

### RAOfflineProxy

- Added Automation API v2 pending-award handling so SleepManager keeps RAOfflineProxy and network access available until cached work and pending RetroAchievements awards are safe.
- Restored the reliable App info path for setting **Battery usage → Unrestricted**.
- SleepManager re-checks the prerequisite after returning from Android settings.

### BasicSync and integration readiness

- BasicSync readiness distinguishes Android package STOPPED state from unavailable remote control.
- Returning from BasicSync triggers a fresh REQUEST_STATE / STATE_CHANGED readiness probe.
- Existing completion-aware Advanced Sync behavior remains unchanged.

### Compatibility

- Main app: **0.7.2 / versionCode 560**.
- Helper: **1.1.7 / versionCode 1121**.
- Android **9 / API 28 or newer**.
- Existing settings are preserved during update.
- No root, Shizuku or ADB is required for normal use.

---

## 0.7.1.1 — 2026-10-06

- Incorporated the complete upstream 0.7.1 history and its RAOfflineProxy,
  battery-health, diagnostics and UI changes.
- Preserved TailDNS and official Tailscale package-bound transactions, fork-only
  updates, settings identities and the permanent paired signing certificate.
- Main: **0.7.1.1 / versionCode 553**. Unchanged Helper: **1.1.2.1 / 1116**.

## 0.7.1 — 2026-10-04

### RAOfflineProxy integration

- Added optional **RAOfflineProxy** sleep/wake management using its official Automation API v1.
- SleepManager checks the proxy's real state before changing it and restores it only when SleepManager performed the stop.
- When RAOfflineProxy is **caching** or **waiting** for its next cache window, SleepManager leaves the proxy and Wi-Fi available while the device can remain asleep.
- Once the queue reaches a safe state, SleepManager stops the proxy, confirms that it is no longer running, and only then allows managed Wi-Fi to turn off.
- Queue waiting is event-driven through RAOfflineProxy's ContentProvider notifications; there is no permanent polling or long wake lock.
- Real wake restores network first and then restarts RAOfflineProxy only when SleepManager owns that restore. Closed-lid false wakes never restart it.
- Process/service recovery preserves the pending queue/stop transaction and restore ownership.
- Android 12+ background restoration requires RAOfflineProxy battery usage to be set to **Unrestricted**; SleepManager checks and surfaces this prerequisite before enabling the integration.
- Added RAOfflineProxy status, queue, ownership and failure information to Diagnostics 2.0.

### UI polish

- Quick Setup is now a compact amber first-run guide with a softer dark-mode treatment, clearer **Finish setup** guidance, and RAOfflineProxy when detected.
- App integrations now keep installed apps first; when none are installed, compatible integrations are listed under **Supported apps**, and once at least one is installed the remaining ones move to **Also supported**.
- RAOfflineProxy now uses a simplified monochrome shield mark in App integrations for a consistent icon style.
- Home **Update** and **Install Helper** shortcuts now land directly on their relevant **About → Updates** controls instead of stopping just above them.

### Battery precision

- When a device reports an implausibly high full-charge capacity but its charge counter follows the same scale, SleepManager now normalizes the counter against the trusted design capacity instead of falling back to Android's integer battery percentage.
- This preserves sub-percent battery movement so long sleep sessions can still report measured mAh and precise drain even when the Android percentage does not change.
- Stats now shows **Battery health** from reported full-charge capacity versus design capacity; it shows **Unavailable** when the reported full-charge value is detected as suspect.

### Compatibility

- Main app: **0.7.1 / versionCode 552**.
- Helper remains **1.1.2 / versionCode 1115**.
- RAOfflineProxy automation requires a build exposing **Automation API v1** (first released in **v2.0.0-alpha1**).

---
## 0.7.0.1 — 2026-10-03

- Merged the complete upstream 0.7.0 history, including the sleep/wake engine,
  opt-in diagnostics, false-wake protection and cycle-aware Helper protocol.
- Preserved active VPN ownership and exact package-bound TailDNS/Tailscale
  disconnect/restore transactions, permanent paired signing identity and
  Darkaxt-only updates.
- Main app: **0.7.0.1 / versionCode 551**.
- Helper: **1.1.2.1 / versionCode 1116**.
- Stable publication promotes only the checked build's immutable paired artifact.

## 0.6.1.1 — 2026-09-29

### Upstream synchronization

- Merged the complete upstream SleepManager 0.6.1 history, including Battery
  Saver ownership, broader clamshell support, background-reliability checks,
  replay-safe Helper restoration, and the split UI architecture.
- Retained state-aware TailDNS support alongside official Tailscale, including
  active-VPN package selection and exact package-bound disconnect/restore
  tokens.
- Retained the Darkaxt update origin and permanent paired Main/Helper signing
  identity.

### Compatibility

- Main app: **0.6.1.1 / versionCode 546**.
- Helper: **1.1.1.1 / versionCode 1113**.

## 0.7.0 — 2026-10-03

### Reliability and cleanup

- Refactored a large part of the sleep/wake engine into smaller, more focused components.
- Improved closed-lid false-wake handling so the original sleep cycle and pending restores are preserved until a real wake.
- Hardened Main ↔ Helper communication so delayed or stale responses cannot affect a newer sleep cycle.
- Improved service-restart and restore handling across sleep/wake transitions.

### Battery Saver

- Battery Saver is now aware of external power.
- SleepManager no longer tries to enable Battery Saver unnecessarily when the device enters sleep while plugged in.
- If external power is removed while the device remains asleep, Battery Saver can still be enabled and the previous state is restored on wake.

### Bug fixes

- Fixed **#29**: unrealistic battery-capacity values are now detected and a safer fallback is used for displayed stats.
- Improved handling for **#30** on AYN Thor: when SELinux prevents access to the lid sensor, SleepManager now shows a clear warning instead of silently hiding the clamshell options.

### Diagnostics 2.0

- Added more useful multi-cycle troubleshooting information.
- Advanced diagnostics are opt-in and remain off by default so normal operation stays lightweight.

### Helper 1.1.2

- More reliable Wi-Fi and Bluetooth restore.
- Added cycle-aware communication with SleepManager.
- Added protection against delayed or mismatched restore requests.

---

## 0.6.1 — 2026-09-28

### New

- Added optional **Battery Saver during sleep** on supported devices with state-aware restoration on wake.
- Added **Disable Charging Separation with lid closed** on compatible clamshell devices.
- Added generic standard **SW_LID** detection while retaining the AYN Thor-specific lid path.
- Added **About → Background Reliability** checks for Battery Optimization and Unused App Restrictions.
- Added direct **Release Notes** access from the updater.

### Improved

- Closed-lid false wakes now preserve active sleep, sync and maintenance work instead of interrupting the cycle.
- Managed sync clients are allowed to stop before disruptive sleep actions such as Battery Saver or radio changes.
- BasicSync can finish an already-running sync before SleepManager stops it for sleep.
- BasicSync 3.19 completion-aware Advanced Sync works independently when Syncthing-Fork is also enabled.
- Foreground-service recovery and Main ↔ Helper restoration are more robust after Android process restarts.
- Home controls are organized into **System Controls**, **Sleep Behavior**, **Clamshell Options** and **App Integrations**.
- Diagnostics include more system-control, clamshell, restore and capability information.
- Background Reliability correctly recognizes the Device Admin exemption from unused-app restrictions.
- UI code was split into focused screen and component files without intentionally changing feature behavior.

### Helper 1.1.1

- Improved Wi-Fi and Bluetooth restore reliability.
- Added cycle-aware, replay-safe restore handling.
- Updated Bluetooth access for better compatibility with current Android handheld firmware.

### Compatibility

- Main app: **0.6.1 / versionCode 545**.
- Helper: **1.1.1 / versionCode 1112**.
- Android **9 / API 28 or newer**.
- BasicSync **3.18+** for state-aware normal sleep/wake control.
- BasicSync **3.19+** for completion-aware Advanced Sync.
- Syncthing-Fork STOP/FOLLOW sleep/wake control remains supported.
- **No root, Shizuku or ADB is required for normal use.**

---

## 0.6.1-beta4 — 2026-09-27 — Preview

### UI code refactor

- Split the oversized `MainActivity.kt` into focused UI screen and component files.
- Kept lifecycle, Android settings/permission flows and service coordination in `MainActivity`.
- Moved the main Compose screen to a `MainActivity` extension so its existing callbacks and state ownership remain unchanged.
- Separated Stats, Advanced, Activity and About UI from shared Home/settings/behavior components.
- This is intentionally a structure-only refactor: no feature behavior is meant to change.
- Main app: **0.6.1-beta4 / versionCode 543**.
- Helper remains **1.1.1 / versionCode 1110**.

---

## 0.6.1-beta3 — 2026-09-27 — Preview

### Beta3 UI and reliability

- Moved Battery optimization and unused-app restrictions from the Home warning card to **About → Background reliability**.
- Added direct Android settings actions for both reliability settings.
- Re-checks reliability settings automatically when returning to SleepManager.
- Fixed the periodic Home UI flash caused by resetting asynchronous reliability state to an empty value every three seconds.
- Device-control capability checks now run off the UI thread and retain their last known value while refreshing.
- Asynchronous UI status keeps its last known value while background checks complete instead of temporarily reverting to an empty/loading state.
- Main app: **0.6.1-beta3 / versionCode 542**.
- Helper remains **1.1.1 / versionCode 1110**.

---

## 0.6.1-beta2 — 2026-09-26 — Preview

### Beta2 hardening

- Re-checks fresh BasicSync state before the normal sleep path can STOP it, closing the race where a sync started just before sleep.
- Reconciles persisted Charging Separation ownership after a service/process restart and re-applies the intended closed-lid state when needed.
- Retries Battery Saver / Charging Separation restoration for a bounded period when SleepManager is disabled before giving up and preserving a restore warning.
- Prevents the disable flow from finishing while owned system-state restoration is still being initialized or retried.
- Shows **Power button sleeps with lid closed** only when the compatible power-key input is actually detected.
- Clears a stale Battery Saver condition when the privileged control service is definitively unavailable.

### Included from beta1


### New

- Added optional **Battery Saver during sleep** on devices where SleepManager can actually control it.
- Added **Charging Separation with lid closed** on compatible clamshells, with lid/dock-aware ownership restoration.
- Added generic standard **SW_LID** detection while keeping the existing Thor `hall_switch` path first.
- Added passive background-reliability checks for battery optimization and unused-app restrictions.
- Added **Release notes** links to update UI.

### Fixed and improved

- Foreground-service restarts after Android memory pressure preserve and resume active sleep transactions more clearly.
- Main ↔ Helper restore requests are cycle-aware and replay-safe, preventing a completed Helper restore from becoming a false pending-restore warning after a process restart.
- BasicSync advanced sync no longer becomes unavailable just because Syncthing-Fork is also managed.
- Syncthing-Fork keeps its normal STOP/FOLLOW ownership while BasicSync uses completion-aware advanced sync.
- In normal BasicSync mode, an already-running sync can finish before SleepManager sends STOP and removes managed Wi-Fi; the wait is bounded.
- Battery Saver and Charging Separation changes are ownership-aware and survive process recovery.
- Battery Saver action and Battery Saver condition are mutually exclusive.
- Unsupported system controls stay hidden.
- Home sleep controls are reorganized into **System controls**, **Sleep behavior** and **App integrations**.
- Changed the unplugged condition wording to **Only start sleep actions when unplugged**.
- Expanded diagnostics with lid detection, privileged-control capability and recovery state.

### Compatibility

- Main app: **0.6.1-beta2 / versionCode 541**.
- Helper: **1.1.1 / versionCode 1110**.
- No root, Shizuku or ADB is required for normal use.

---

## 0.6.0.2 — 2026-09-26

### Maintenance

- Synchronized the fork with the latest upstream SleepManager issue templates
  while retaining TailDNS support, fork updates, and the permanent signing
  identity.

## 0.6.0.1 — 2026-09-26

### Improved

- Added state-aware TailDNS support alongside official Tailscale. SleepManager
  now disconnects the active supported client, records that exact package, and
  reconnects only the client it changed.
- Pointed the built-in updater and public project links at the Darkaxt fork and
  pinned its permanent release certificate for future in-place updates.

## 0.6.0 — 2026-09-25

### New

- Added **Periodic sync while sleeping** for completion-aware sync providers.
- Added **Sync then stop on sleep & wake**.
- Added BasicSync 3.19 completion tracking using its official folder/device counters.
- Added Helper 1.1 temporary Wi-Fi control for sleep-maintenance syncs.
- Added Android 11+ process-exit information to copyable diagnostics.

### Improved

- BasicSync completion is accepted only after a stable completed state.
- BasicSync's previous Auto / Manual ownership is preserved and restored only while SleepManager still owns the change.
- Managed sync clients are stopped before SleepManager removes managed Wi-Fi.
- Syncthing-Fork FOLLOW is now sent immediately after managed radio restoration instead of waiting up to 15 seconds for Android internet validation.
- Advanced battery, charging, Battery Saver and schedule conditions also apply to maintenance syncs.
- AYN Thor closed-lid false wakes no longer interrupt active pre-sleep or periodic sync maintenance.
- Advanced sync and BasicSync runtime/completion status are clearer in the UI.

### Battery and diagnostics

- Sleep sessions can use charge-counter data for more precise battery-change measurements.
- **Last sleep** shows two decimal places when a precise measured value is available.
- 7-day drain, Best/Worst drain and standby estimates prefer measured precision when available.
- Recent historical sessions with measured mAh can be re-evaluated using the current capacity estimate without clearing history.
- Ambiguous legacy 0%-change sessions no longer create false best-drain records.
- Diagnostics can now report recent Android process exits, including system reason, process importance and sampled memory information when Android provides it.

### Reliability and battery use

- Periodic maintenance uses a one-shot 24-hour alarm rather than permanent background polling.
- Network readiness uses Android callbacks.
- Synchronization polling runs only during an active maintenance session.
- Partial wake locks are bounded to active transitions / maintenance.

### Compatibility

- Main app: **0.6.0 / versionCode 531**.
- Helper: **1.1.0 / versionCode 1100**.
- BasicSync 3.19+ supports completion-aware maintenance.
- BasicSync 3.18+ remains supported for state-aware normal sleep/wake control.
- Syncthing-Fork STOP/FOLLOW sleep/wake control remains supported; completion-aware maintenance remains unavailable until a supported completion API exists.
- **No root, Shizuku or ADB is required for normal use.**

### Validation

0.6.0 was validated on emulator and real AYN Thor hardware, including BasicSync maintenance, ownership restoration, real periodic transfer behavior, Syncthing-Fork sleep/wake restoration, Thor closed-lid behavior, foreground-service recovery and short-session precise battery/deep-sleep measurement.

---

## 0.5.5 — 2026-09-23

### Highlights

- Added a fresh **Main + Helper update check whenever SleepManager enters the foreground**, in addition to the existing daily background job.
- Foreground checks are deduplicated, wait briefly for validated connectivity without polling or wake locks, and do not repeat on simple Activity recreation such as rotation/resizing.
- Failed background checks no longer suppress the next foreground check for 24 hours.
- Existing short in-app state refreshes remain unchanged for a snappy, live UI.
- Includes all updater, Helper-versioning, BasicSync compatibility, setup, UI and battery-statistics improvements from **0.5.4**.

### Notes

- Main app version code is **530**.
- Helper remains **1.0.0 / versionCode 1000**.
- Package IDs and the permanent signing certificate remain unchanged.
- Existing settings are preserved when updating an official signed build.


---

## 0.5.4 — 2026-09-23

### Highlights

- Added a complete **independent Helper update flow**: SleepManager can detect, download, verify, install and update the optional Helper separately from the main app.
- The Helper now has its own release version and versionCode. It is bumped only when the Helper itself changes; SleepManager 0.5.4 ships the unchanged **Helper 1.0.0 / versionCode 1000**.
- Main and Helper updates are combined into one Home card/notification when both are available, while Helper-only and Main-only updates remain independent.
- Fresh Helper installation is available directly from **About → Updates**. An absent Helper is offered as an install, not incorrectly reported as an outdated update.
- Helper APK verification checks the trusted GitHub release URL, SHA-256, package identity, version metadata and permanent signing certificate before Android's installer opens.
- BasicSync 3.18+ state-API compatibility now uses Android's **versionCode** instead of parsing the display version string, making detection reliable across version-name formats.
- Added BasicSync detection/version information to **Quick setup**.
- Added a Syncthing-Fork activation reminder for **Settings → Behaviour → Service control by broadcast**.
- Quick setup now explicitly tells new users to enable SleepManager and then tap **Finish setup**.
- Active option/integration icons now follow the active switch/theme primary color, including Material You themes.
- Battery-statistics UI now consistently uses the same **3-hour minimum** as the statistics engine for long-term averages and standby estimates.
- Fixed stale updater status text after returning from Android's package installer.

### Notes

- Main app version code is **529**.
- Helper remains **1.0.0 / versionCode 1000** because the Helper code did not change in this release.
- Package IDs and the permanent signing certificate remain unchanged.
- Existing settings are preserved when updating an official signed build.
- No root, Shizuku or ADB is required for normal use.


---

Older versions (0.5.3 and earlier): [docs/CHANGELOG-ARCHIVE.md](docs/CHANGELOG-ARCHIVE.md)
