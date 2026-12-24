# Changelog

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

## 0.5.3 — 2026-09-22

### Highlights

- Added **BasicSync** integration using its official Android remote-control API.
- With **BasicSync 3.18+**, SleepManager observes the live mode/run state before sleep, stops BasicSync only when it is actually active, and restores the exact previous mode on wake.
- Added live BasicSync status in the Integrations UI, including Auto/Manual mode and Running/Stopped/Paused/Starting/Stopping states.
- Older BasicSync versions remain supported with the legacy **STOP during sleep → AUTO mode on wake** policy.
- Improved battery reporting with a precise current percentage when charge-counter/full-charge data is available and better capacity estimation using learned full-charge capacity before design/fallback values.
- Added an optional **Use system colors** setting for Material You dynamic colors on Android 12+, while keeping SleepManager's fixed palette as the default.
- Refined the fixed light/dark palettes and unified active integration status colors so Running, Starting and Connected states use the same highlighted treatment.
- Updated Syncthing/BasicSync integration icons and related UI polish.

### Notes

- Stable version code is **528**.
- BasicSync state-aware control requires **BasicSync 3.18+** and **Allow remote control** enabled in BasicSync.
- Package IDs and the permanent signing certificate remain unchanged.
- Existing settings are preserved when updating an official signed build.
- No root, Shizuku or ADB is required for normal use.


---

## 0.5.2 — 2026-09-21

### Highlights

- Added dock-aware AYN Thor closed-lid protection so an active external display is treated as intentional docked use instead of a false wake.
- Added **Sleep when external display disconnects** for an optional normal sleep cycle when a docked display is unplugged while the lid remains closed.
- Added **Power button sleeps with lid closed** for an optional normal sleep cycle while the Thor is awake with the lid closed.
- Improved external-display handling so a connected display entering OFF state during sleep is not mistaken for a physical disconnect.
- Battery statistics now use only eligible sleep sessions of **3 hours or longer** for long-term drain and standby estimates; shorter sleeps remain visible in Last sleep/history.
- Improved Wi-Fi diagnostics to distinguish an unchanged state from a failed toggle attempt and report Airplane-mode state when relevant.
- Copyable diagnostics now include the attempted Wi-Fi action, result and Airplane-mode state.

### Notes

- Stable version code is **525**.
- Package IDs and the permanent signing certificate remain unchanged.
- Existing settings are preserved when updating an official signed build.
- No root, Shizuku or ADB is required for normal use.


---

## 0.5.1 — 2026-09-21

### Highlights

- Added a built-in secure updater with automatic/manual checks, update notifications and direct APK download.
- Direct updates verify SHA-256, package name, version metadata and the permanent SleepManager signing certificate before opening Android's official installer.
- Added stable-release `update.json` metadata while keeping a GitHub-release fallback when direct install is unavailable.
- Fixed app-initiated external navigation so permission screens, App info and GitHub links no longer remove the SleepManager task.
- Restored hidden-from-Recents behavior after confirming on the AYN Thor that swiping the task can terminate the foreground service.
- Added a dedicated monochrome SleepManager status-bar/notification icon.
- Expanded the battery gauge to cycle through capacity, standby estimate, sleep drain rate and deep-sleep percentage.
- Includes all major 0.5.0 additions: JamesDSP sleep/wake control, sleep battery statistics, stronger Thor recovery, more durable sleep/wake transactions, improved Syncthing-Fork verification and responsive UI refinements.

### Notes

- Stable version code is **522**.
- Package IDs and the permanent signing certificate remain unchanged.
- Existing settings are preserved when updating an official signed build.
- No root, Shizuku or ADB is required for normal use.


---

## 0.5.0 — 2026-09-20

### Highlights

- Added sleep battery statistics with last-session drain, duration, drain rate, 7-day averages and measured mAh when available.
- Added JamesDSP sleep/wake control for O2P JamesDSP Manager and RootlessJamesDSP.
- JamesDSP management is explicitly **OFF during sleep / ON while awake** because JamesDSP does not expose a reliable public power-state query.
- Strengthened AYN Thor Hall-state startup and closed-lid recovery.
- Hardened service startup, Helper idempotency and persistent restore transactions.
- Added pending-restore recovery and clearer diagnostics.
- Improved Syncthing-Fork STOP verification when its running state can be confirmed.
- Added responsive UI regression coverage and multiple handheld/phone layout refinements.

### Notes

- Stable version code is **501**, allowing direct updates from the 0.5.0 beta.
- Package IDs and the permanent signing certificate remain unchanged.
- No root, Shizuku or ADB is required on the device.


---

## 0.5.0-beta1 — 2026-09-19 — Preview

### Highlights

- New Home battery dashboard with current level, last-sleep drain, duration, drain rate and 7-day average.
- Sleep battery sessions survive AYN Thor closed-lid false wakes and exclude charging sessions from averages.
- Current Thor Hall-switch state is queried when closed-lid protection starts, with persisted fallback state for service recovery.
- Service startup ordering is hardened so screen state is applied only after the start request has been validated.
- Main ↔ Helper sleep/restore protocol is now idempotent and critical Helper state is persisted synchronously.
- Pending restore failures can be surfaced to the user and manually forgotten when recovery is impossible.
- Syncthing STOP is verified when its pre-sleep running state can be confirmed.
- Visible status polling is reduced and Helper setup has a direct download shortcut.
- Initial automated regression tests cover closed-lid false wakes during Grace period.

### Notes

- This is a beta build intended for real-device validation before stable 0.5.x.
- Package IDs and the permanent release signing identity are unchanged, so updates preserve existing app data.


---

## 0.4.1 — 2026-09-19

### UI polish

- Compact App integrations layout while keeping the same functionality.
- Integration icons match the Wi-Fi/Bluetooth action icon sizing.
- Restored the outlined Open action style.
- AYN Thor closed-lid protection is shown above Grace period.
- Settings cards now consistently use the full available width.
- Minor wording cleanup around Grace period and About.

The 0.4.0 release notes otherwise remain unchanged.

---

## 0.4.0 — 2026-09-19

### Highlights

- New modern UI with permanent side navigation, clearer states, Activity log and expanded About page.
- Advanced sleep rules: grace period, custom delay, battery, charging, Battery Saver and schedule conditions.
- Tailscale integration with state-aware disconnect/reconnect.
- Improved Syncthing-Fork state detection and network-ready restore.
- Persistent sleep/wake transactions that restore only what SleepManager actually changed.
- Quick Settings tile for enabling or disabling SleepManager.
- Standard Android haptic and click feedback throughout the UI.
- AYN Thor closed-lid protection: if the Thor wakes while the lid is still closed, SleepManager puts it back to sleep instead of running the normal wake sequence.

### Notes

- Fresh installs default to **Immediate** grace period, **Custom delay OFF**, sleep actions OFF and Advanced conditions OFF.
- Advanced conditions use **AND logic**.
- SleepManager does not require root, Shizuku or ADB on the device.


---

## 0.4.0-dev1 — 2026-09-18 — Preview

### Highlights

- New modern UI with permanent side navigation, clearer states, Activity log and expanded About page.
- Advanced sleep rules: grace period, custom delay, battery, charging, Battery Saver and schedule conditions.
- Tailscale integration with state-aware disconnect/reconnect.
- Syncthing-Fork current state detection and network-ready restore.
- Persistent sleep/wake transactions that restore only what SleepManager actually changed.
- Quick Settings tile.
- Standard Android haptic and click feedback throughout the UI.
- AYN Thor closed-lid protection remains active: if the Thor wakes while the lid is still closed, SleepManager puts it back to sleep instead of running the normal wake sequence.

### Notes

- Fresh installs default to **Immediate** grace period, **Custom delay OFF**, sleep actions OFF and Advanced conditions OFF.
- Advanced conditions use **AND logic**.
- This is a development preview. Final regression testing on emulator and AYN Thor is still in progress before stable 0.4.0.


---

## 0.3.2 — 2026-09-18

### Highlights

- More reliable Syncthing shutdown before managed radios are disabled.
- AYN Thor closed-lid false wakes remain blocked without restoring connectivity.
- Wi-Fi and Bluetooth restore only the state SleepManager actually changed.
- Complete Android launcher icon support, including Android 13+ themed icons and legacy fallbacks.
- Stable build identity and signing guidance for seamless APK updates.
- README and release notes reorganized for clarity.

### Fixed

#### Syncthing sleep sequence

SleepManager now sends Syncthing `STOP` before disabling managed radios.

When Syncthing `STOP` is sent and Wi-Fi or Bluetooth also needs to be disabled:

1. `STOP` is sent immediately.
2. SleepManager waits **1 second**.
3. The Helper applies the Wi-Fi/Bluetooth sleep action.

A temporary one-shot partial wake lock keeps the CPU alive during this short transition and has a safety timeout. It is released as soon as the Helper completes the sleep action, when the transition is cancelled by a real wake, or when the service stops.

This prevents the network from being removed so quickly that Syncthing cannot complete its remote disconnect cleanly.

#### AYN Thor false wakes

If Android reports `SCREEN_ON` while the Thor Hall sensor still reports `SW_LID = CLOSED`:

- Wi-Fi/Bluetooth are not restored.
- Syncthing `FOLLOW` is not scheduled or sent.
- SleepManager calls `lockNow()`.
- The resulting duplicate `SCREEN_OFF` does not run the sleep actions a second time.

Repeated closed-lid false wakes remain protected.

### Connectivity behavior

Wi-Fi and Bluetooth remain state-aware.

SleepManager records whether each radio was already on and whether SleepManager actually changed it. On wake, it restores only the radios it changed.

Validated cases include:

- Wi-Fi ON / Bluetooth ON -> both are restored.
- Wi-Fi ON / Bluetooth OFF -> only Wi-Fi is restored.
- Wi-Fi OFF / Bluetooth ON -> only Bluetooth is restored.
- Radios that were already off are never treated as app-managed changes.

### Syncthing wake behavior

On a normal wake, managed connectivity is restored first and Syncthing `FOLLOW` is currently scheduled **2.5 seconds** later.

### Launcher icon

The 0.3.2 icon setup includes:

- adaptive icon foreground/background
- Android 13+ monochrome/themed icon
- round icon support
- legacy `mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, and `xxxhdpi` launcher fallbacks
- separate store icon source

### Build and update consistency

The project keeps stable Android application IDs:

- `com.med.sleepmanager`
- `com.med.sleepmanager.helper`

Version metadata is centralized so the main app and Helper cannot drift accidentally.

The build documentation now makes the Android update requirements explicit:

- same application ID
- same signing certificate
- compatible/increasing `versionCode`

The main app and Helper must use the same signer because the Helper control permission is signature-protected.

### Documentation

- README reorganized into features, installation, setup, architecture, update identity, troubleshooting, and roadmap.
- Syncthing requirements are easier to find.
- AYN Thor behavior is documented separately.
- Build signing and update compatibility are documented explicitly.

### Known limitation

Syncthing wake currently uses a fixed **2.5-second** delay before `FOLLOW`.

A future release may replace this with a network-ready check so `FOLLOW` is sent when connectivity is actually usable rather than after a fixed timer.

---

## 0.3.1

### Highlights

- Event-driven foreground sleep/wake service.
- Wi-Fi and Bluetooth sleep/wake management through the compatibility Helper.
- Syncthing-Fork `STOP` / `FOLLOW` integration.
- AYN Thor Hall-sensor closed-lid protection.
- Duplicate sleep-event protection.
- State-aware radio restoration.
- Device Admin used only for Thor `lockNow()` protection.

### Notes

0.3.1 is the baseline from which the 0.3.2 reliability and polish work was developed.
