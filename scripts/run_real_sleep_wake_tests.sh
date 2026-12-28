#!/usr/bin/env bash
set -Eeuo pipefail

SERIAL="${1:-${ADB_SERIAL:-emulator-5554}}"
START_AT="${2:-${E2E_START_AT:-core}}"
ONLY_SECTION="${E2E_ONLY_SECTION:-}"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
ADB_BIN="${ADB:-$SDK_ROOT/platform-tools/adb}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPORT_DIR="$SCRIPT_DIR/real-e2e-report"

MAIN_PACKAGE="com.med.sleepmanager"
HELPER_PACKAGE="com.med.sleepmanager.helper"
TEST_PACKAGE="com.med.sleepmanager.test"
TEST_RUNNER="$TEST_PACKAGE/androidx.test.runner.AndroidJUnitRunner"
CONTROL_TEST="com.med.sleepmanager.LocalE2EControlTest#applyConfiguration"

SYNCTHING_PACKAGES=(
  "com.github.catfriend1.syncthingfork"
  "com.github.catfriend1.syncthingfork.debug"
  "com.github.catfriend1.syncthingandroid"
  "com.github.catfriend1.syncthingandroid.debug"
)
TAILSCALE_PACKAGE="com.tailscale.ipn"

PASS_COUNT=0
WARN_COUNT=0
BT_TESTABLE=0
SYNCTHING_FORWARD_PORT=""
SYNCTHING_PACKAGE=""

mkdir -p "$REPORT_DIR"
rm -rf "$REPORT_DIR/failure-state" "$REPORT_DIR/earlier-logcat.txt"

adb_target() {
  "$ADB_BIN" -s "$SERIAL" "$@"
}

pass() {
  PASS_COUNT=$((PASS_COUNT + 1))
  printf '✓ %s\n' "$*"
}

warn() {
  WARN_COUNT=$((WARN_COUNT + 1))
  printf '⚠ %s\n' "$*"
}

# What a missed screen change needs: whether the app and its service were alive, and
# which receiver, if any, the system was still waiting for.
save_device_state() {
  local dir="$REPORT_DIR/failure-state"
  mkdir -p "$dir"
  adb_target shell dumpsys activity broadcasts > "$dir/broadcasts.txt" 2>&1 || true
  adb_target shell dumpsys activity services "$MAIN_PACKAGE" > "$dir/services.txt" 2>&1 || true
  adb_target shell dumpsys activity processes "$MAIN_PACKAGE" > "$dir/processes.txt" 2>&1 || true
  adb_target shell dumpsys power > "$dir/power.txt" 2>&1 || true
  adb_target shell 'pidof com.med.sleepmanager; getprop ro.hw_timeout_multiplier; cat /proc/loadavg' \
    > "$dir/process-and-load.txt" 2>&1 || true
}

# Keeps what a check is about to clear, so a failure can be traced past the last check.
clear_log() {
  adb_target logcat -d >> "$REPORT_DIR/earlier-logcat.txt" 2>/dev/null || true
  adb_target logcat -c
}

fail() {
  printf '\n✗ %s\n' "$*" >&2
  save_device_state
  adb_target logcat -d > "$REPORT_DIR/logcat-failure.txt" 2>/dev/null || true
  printf '%s\n' '--- Recent SleepManager / Helper logcat ---' >&2
  adb_target logcat -d 2>/dev/null \
    | grep -E 'SleepManager|SleepManagerHelper|HelperController' \
    | tail -n 120 >&2 || true
  exit 1
}

package_installed() {
  adb_target shell pm path "$1" 2>/dev/null | grep -q '^package:'
}

power_is_awake() {
  adb_target shell dumpsys power 2>/dev/null \
    | grep -Eq 'mWakefulness=(Awake|Dreaming)'
}

power_is_asleep() {
  adb_target shell dumpsys power 2>/dev/null \
    | grep -Eq 'mWakefulness=Asleep'
}

wait_power_state() {
  local wanted="$1"
  local timeout="${2:-8}"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    if [ "$wanted" = "awake" ] && power_is_awake; then
      return 0
    fi
    if [ "$wanted" = "asleep" ] && power_is_asleep; then
      return 0
    fi
    sleep 1
  done

  return 1
}

wake_screen() {
  adb_target shell input keyevent 224 >/dev/null 2>&1 || true
  wait_power_state awake 8 || sleep 1
}

sleep_screen() {
  adb_target shell input keyevent 223 >/dev/null 2>&1 || true
  wait_power_state asleep 8 || sleep 1
}

wifi_is_on() {
  [ "$(adb_target shell settings get global wifi_on 2>/dev/null | tr -d '\r')" = "1" ]
}

bluetooth_is_on() {
  [ "$(adb_target shell settings get global bluetooth_on 2>/dev/null | tr -d '\r')" = "1" ]
}

ensure_wifi_on() {
  if wifi_is_on; then
    return 0
  fi

  adb_target shell svc wifi enable >/dev/null 2>&1 || true
  for _ in $(seq 1 12); do
    wifi_is_on && return 0
    sleep 1
  done
  return 1
}

ensure_bluetooth_on() {
  if bluetooth_is_on; then
    BT_TESTABLE=1
    return 0
  fi

  adb_target shell cmd bluetooth_manager enable >/dev/null 2>&1 || true
  adb_target shell svc bluetooth enable >/dev/null 2>&1 || true

  for _ in $(seq 1 12); do
    if bluetooth_is_on; then
      BT_TESTABLE=1
      return 0
    fi
    sleep 1
  done

  BT_TESTABLE=0
  return 1
}

cycle_active() {
  adb_target shell run-as "$MAIN_PACKAGE"     cat shared_prefs/sleep_cycle_state.xml 2>/dev/null     | grep -q 'boolean name="active" value="true"'
}

wait_cycle_active() {
  local timeout="${1:-12}"
  local deadline=$((SECONDS + timeout))
  while (( SECONDS < deadline )); do
    cycle_active && return 0
    sleep 1
  done
  return 1
}

wait_cycle_inactive() {
  local timeout="${1:-20}"
  local deadline=$((SECONDS + timeout))
  while (( SECONDS < deadline )); do
    if ! cycle_active; then
      return 0
    fi
    sleep 1
  done
  return 1
}

wait_wifi_state() {
  local wanted="$1"
  local timeout="${2:-12}"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    if [ "$wanted" = "on" ] && wifi_is_on; then
      return 0
    fi
    if [ "$wanted" = "off" ] && ! wifi_is_on; then
      return 0
    fi
    sleep 1
  done
  return 1
}

wait_bluetooth_state() {
  local wanted="$1"
  local timeout="${2:-12}"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    if [ "$wanted" = "on" ] && bluetooth_is_on; then
      return 0
    fi
    if [ "$wanted" = "off" ] && ! bluetooth_is_on; then
      return 0
    fi
    sleep 1
  done
  return 1
}

log_has() {
  adb_target logcat -d 2>/dev/null | grep -E "$1" >/dev/null
}

wait_log() {
  local pattern="$1"
  local timeout="${2:-15}"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    log_has "$pattern" && return 0
    sleep 1
  done
  return 1
}

run_config() {
  local mode="$1"
  local output

  set +e
  output="$(adb_target shell am instrument -w -r     -e class "$CONTROL_TEST"     -e mode "$mode"     "$TEST_RUNNER" 2>&1)"
  local status=$?
  set -e

  printf '%s\n' "$output" > "$REPORT_DIR/config-$mode.txt"

  if [ "$status" -ne 0 ]; then
    printf '%s\n' "$output" >&2
    fail "Configuration '$mode' instrumentation failed"
  fi

  if ! printf '%s\n' "$output" | grep -Eq '^OK \([0-9]+ tests?\)'; then
    printf '%s\n' "$output" >&2
    fail "Configuration '$mode' did not report OK"
  fi
}

service_in_foreground() {
  adb_target shell dumpsys activity services "$MAIN_PACKAGE" 2>/dev/null \
    | grep -q 'isForeground=true'
}

wait_service_foreground() {
  local deadline=$((SECONDS + ${1:-10}))
  while (( SECONDS < deadline )); do
    service_in_foreground && return 0
    sleep 1
  done
  return 1
}

start_manager() {
  local output
  local status

  set +e
  output="$(adb_target shell am start -W -n "$MAIN_PACKAGE/.MainActivity" 2>&1)"
  status=$?
  set -e

  printf '%s\n' "$output" > "$REPORT_DIR/start-manager-last.txt"

  if [ "$status" -ne 0 ]; then
    printf '%s\n' "$output" >&2
    fail "Unable to launch SleepManager"
  fi

  sleep 2
  if ! adb_target shell pidof "$MAIN_PACKAGE" >/dev/null 2>&1; then
    printf '%s\n' "$output" >&2
    fail "SleepManager process did not stay alive after launch"
  fi
  # A live process alone does not handle screen changes; the service does.
  wait_service_foreground 10 || fail "SleepManager's service is not running in the foreground"

  adb_target shell input keyevent 3 >/dev/null 2>&1 || true
  sleep 1
}

wait_main_process_state() {
  local wanted="$1"
  local timeout="${2:-8}"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    if adb_target shell pidof "$MAIN_PACKAGE" >/dev/null 2>&1; then
      [ "$wanted" = "running" ] && return 0
    else
      [ "$wanted" = "stopped" ] && return 0
    fi
    sleep 1
  done

  return 1
}

force_stop_main() {
  adb_target shell am force-stop "$MAIN_PACKAGE" >/dev/null 2>&1 || return 1
  wait_main_process_state stopped 8
}

restart_manager_service() {
  local output
  local status

  # After `am force-stop`, Android marks the package stopped. Starting the
  # foreground service through `run-as ... am start-foreground-service` is
  # rejected on the emulator because the command crosses from the app UID back
  # into the shell ActivityManager user context. A real app relaunch clears the
  # stopped state and lets MainActivity restart the enabled foreground service,
  # which is also the recovery path we want to exercise.
  set +e
  output="$(adb_target shell am start -W --user 0 \
    -n "$MAIN_PACKAGE/.MainActivity" 2>&1)"
  status=$?
  set -e

  printf '%s\n' "$output" > "$REPORT_DIR/recovery-service-start-last.txt"

  [ "$status" -eq 0 ] || return 1
  printf '%s\n' "$output" | grep -q 'Status: ok' || return 1
  wait_main_process_state running 10 && wait_service_foreground 10
}

current_cycle_id() {
  adb_target shell run-as "$MAIN_PACKAGE" \
    cat shared_prefs/sleep_cycle_state.xml 2>/dev/null \
    | sed -n 's/.*<long name="cycle_id" value="\([0-9][0-9]*\)".*/\1/p' \
    | head -n 1
}

prepare_scenario() {
  local mode="$1"
  wake_screen
  ensure_wifi_on || fail "Unable to enable Wi-Fi before '$mode' scenario"
  clear_log
  run_config "$mode"
  start_manager
}

restore_after_allowed_cycle() {
  wake_screen
  wait_cycle_inactive 25 || fail "Sleep transaction did not finish restoring on wake"
  wait_wifi_state on 15 || fail "Wi-Fi was not restored after wake"
}

assert_blocked_sleep() {
  local label="$1"
  sleep_screen

  wait_log 'Sleep actions skipped ->' 8     || fail "$label: no Advanced-condition skip was observed"

  if cycle_active; then
    fail "$label: a sleep transaction started even though the condition should block it"
  fi

  wifi_is_on || fail "$label: Wi-Fi changed even though sleep actions were blocked"
  pass "$label blocks sleep actions"
  wake_screen
  sleep 1
}

battery_unplug_level() {
  local level="$1"
  adb_target shell dumpsys battery unplug >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set ac 0 >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set usb 0 >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set wireless 0 >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set status 3 >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set level "$level" >/dev/null 2>&1 || true
  sleep 1
}

battery_charging() {
  local level="$1"
  adb_target shell dumpsys battery set level "$level" >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set ac 1 >/dev/null 2>&1 || true
  adb_target shell dumpsys battery set status 2 >/dev/null 2>&1 || true
  sleep 1
}

battery_reports_ac_powered() {
  adb_target shell dumpsys battery 2>/dev/null     | grep -q 'AC powered: true'
}

power_saver_is_on() {
  [ "$(adb_target shell settings get global low_power 2>/dev/null | tr -d '\r')" = "1" ]
}

tailscale_connected() {
  adb_target shell ip addr show 2>/dev/null     | grep -Eiq '100\.(6[4-9]|[78][0-9]|9[0-9]|1[01][0-9]|12[0-7])\.|fd7a:115c:a1e0'
}

setup_syncthing_forward() {
  [ -n "$SYNCTHING_PACKAGE" ] || return 1
  command -v curl >/dev/null 2>&1 || return 1

  SYNCTHING_FORWARD_PORT="$(adb_target forward tcp:0 tcp:8384 2>/dev/null | tr -d '\r')"
  [ -n "$SYNCTHING_FORWARD_PORT" ]
}

syncthing_running() {
  [ -n "$SYNCTHING_FORWARD_PORT" ] || return 1

  curl -fsS --max-time 1     "http://127.0.0.1:$SYNCTHING_FORWARD_PORT/rest/noauth/health"     >/dev/null 2>&1     || curl -kfsS --max-time 1       "https://127.0.0.1:$SYNCTHING_FORWARD_PORT/rest/noauth/health"       >/dev/null 2>&1
}

wait_syncthing_state() {
  local wanted="$1"
  local timeout="${2:-15}"
  local deadline=$((SECONDS + timeout))

  while (( SECONDS < deadline )); do
    if [ "$wanted" = "running" ] && syncthing_running; then
      return 0
    fi
    if [ "$wanted" = "stopped" ] && ! syncthing_running; then
      return 0
    fi
    sleep 1
  done
  return 1
}

fire_custom_delay_now() {
  local output
  local status

  set +e
  output="$(adb_target shell run-as "$MAIN_PACKAGE" /system/bin/am broadcast \
    -a com.med.sleepmanager.action.SLEEP_DELAY_ELAPSED \
    -n "$MAIN_PACKAGE/.service.SleepDelayReceiver" 2>&1)"
  status=$?
  set -e

  printf '%s\n' "$output" > "$REPORT_DIR/custom-delay-trigger.txt"

  if [ "$status" -eq 0 ]; then
    return 0
  fi

  warn "Custom-delay receiver trigger failed on emulator; falling back to the same service action"
  set +e
  output="$(adb_target shell run-as "$MAIN_PACKAGE" /system/bin/am start-foreground-service \
    -a com.med.sleepmanager.action.SLEEP_DELAY_ELAPSED \
    -n "$MAIN_PACKAGE/.service.SleepManagerService" 2>&1)"
  status=$?
  set -e

  printf '%s\n' "$output" >> "$REPORT_DIR/custom-delay-trigger.txt"
  return "$status"
}

section_rank() {
  case "$1" in
    core) printf '0' ;;
    recovery) printf '1' ;;
    grace) printf '2' ;;
    custom) printf '3' ;;
    conditions) printf '4' ;;
    *) return 1 ;;
  esac
}

should_run() {
  local section="$1"

  if [ -n "$ONLY_SECTION" ]; then
    [ "$section" = "$ONLY_SECTION" ]
    return
  fi

  local requested_rank section_rank_value
  requested_rank="$(section_rank "$START_AT")" || return 1
  section_rank_value="$(section_rank "$section")" || return 1
  [ "$section_rank_value" -ge "$requested_rank" ]
}

install_bundle_apks() {
  local main_apk="$SCRIPT_DIR/SleepManager-debug.apk"
  local helper_apk="$SCRIPT_DIR/SleepManager-Helper-debug.apk"
  local test_apk="$SCRIPT_DIR/SleepManager-tests.apk"

  [ -f "$main_apk" ] || fail "Bundled Main APK is missing"
  [ -f "$helper_apk" ] || fail "Bundled Helper APK is missing"
  [ -f "$test_apk" ] || fail "Bundled instrumentation APK is missing"

  printf '%s\n' '--- Sync local E2E test harness ---'

  if [ "${E2E_REINSTALL_APP:-0}" = "1" ]; then
    printf '%s\n' 'Full candidate reinstall requested; SleepManager app data will be reset.'
    adb_target uninstall "$TEST_PACKAGE" >/dev/null 2>&1 || true
    adb_target uninstall "$MAIN_PACKAGE" >/dev/null 2>&1 || true
    adb_target uninstall "$HELPER_PACKAGE" >/dev/null 2>&1 || true
    adb_target install "$main_apk" >/dev/null || fail "Unable to install bundled Main APK"
    adb_target install "$helper_apk" >/dev/null || fail "Unable to install bundled Helper APK"
    adb_target shell pm grant "$MAIN_PACKAGE" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
    adb_target shell cmd appops set "$MAIN_PACKAGE" SCHEDULE_EXACT_ALARM allow >/dev/null 2>&1 || true
  else
    if ! package_installed "$MAIN_PACKAGE"; then
      adb_target install "$main_apk" >/dev/null || fail "Unable to install bundled Main APK"
    fi
    if ! package_installed "$HELPER_PACKAGE"; then
      adb_target install "$helper_apk" >/dev/null || fail "Unable to install bundled Helper APK"
    fi
  fi

  # CI debug APKs can be signed with a different ephemeral debug key on each
  # runner. The instrumentation package is disposable, so replace it cleanly
  # instead of using install -r and leave the already validated Main/Helper
  # untouched during harness-only iterations.
  # The real app gates Helper usage on Unrestricted battery access. The
  # emulator must grant the equivalent allowlist before exercising Android 12+
  # background sleep/wake transitions.
  adb_target shell dumpsys deviceidle whitelist +"$HELPER_PACKAGE" \
    >/dev/null 2>&1 || true

  adb_target uninstall "$TEST_PACKAGE" >/dev/null 2>&1 || true
  adb_target install -t "$test_apk" >/dev/null || fail "Unable to install bundled instrumentation APK"

  local preflight_output
  local preflight_status
  set +e
  preflight_output="$(adb_target shell am instrument -w -r -e class "$CONTROL_TEST" "$TEST_RUNNER" 2>&1)"
  preflight_status=$?
  set -e

  if [ "$preflight_status" -ne 0 ] || ! printf '%s\n' "$preflight_output" | grep -Eq '^OK \([0-9]+ tests?\)'; then
    printf '%s\n' "$preflight_output" >&2
    if printf '%s\n' "$preflight_output" | grep -q 'does not have a signature matching the target'; then
      fail "Instrumentation signature mismatch. Re-run once with E2E_REINSTALL_APP=1 to align the emulator with this bundle."
    fi
    fail "Instrumentation preflight failed"
  fi

  pass "Instrumentation APK synced and signature-compatible with Main"
}

ORIGINAL_WIFI="$(adb_target shell settings get global wifi_on 2>/dev/null | tr -d '\r')"
ORIGINAL_BT="$(adb_target shell settings get global bluetooth_on 2>/dev/null | tr -d '\r')"
ORIGINAL_LOW_POWER="$(adb_target shell settings get global low_power 2>/dev/null | tr -d '\r')"

cleanup() {
  set +e

  wake_screen
  sleep 3

  adb_target shell dumpsys battery reset >/dev/null 2>&1 || true

  if [ "$ORIGINAL_LOW_POWER" = "1" ]; then
    adb_target shell cmd power set-mode 1 >/dev/null 2>&1 || true
  elif [ "$ORIGINAL_LOW_POWER" = "0" ]; then
    adb_target shell cmd power set-mode 0 >/dev/null 2>&1 || true
  fi

  if [ "$ORIGINAL_WIFI" = "1" ]; then
    adb_target shell svc wifi enable >/dev/null 2>&1 || true
  elif [ "$ORIGINAL_WIFI" = "0" ]; then
    adb_target shell svc wifi disable >/dev/null 2>&1 || true
  fi

  if [ "$ORIGINAL_BT" = "1" ]; then
    adb_target shell cmd bluetooth_manager enable >/dev/null 2>&1 || true
  elif [ "$ORIGINAL_BT" = "0" ]; then
    adb_target shell cmd bluetooth_manager disable >/dev/null 2>&1 || true
  fi

  if [ -n "$SYNCTHING_FORWARD_PORT" ]; then
    adb_target forward --remove "tcp:$SYNCTHING_FORWARD_PORT" >/dev/null 2>&1 || true
  fi

  adb_target logcat -d > "$REPORT_DIR/final-logcat.txt" 2>/dev/null || true
}
trap cleanup EXIT

if [[ "$SERIAL" != emulator-* ]]; then
  fail "Real end-to-end suite is intentionally limited to an Android emulator"
fi

if ! section_rank "$START_AT" >/dev/null; then
  fail "Unknown start section '$START_AT' (use: core, recovery, grace, custom, conditions)"
fi

install_bundle_apks

for packageName in "${SYNCTHING_PACKAGES[@]}"; do
  if package_installed "$packageName"; then
    SYNCTHING_PACKAGE="$packageName"
    break
  fi
done

printf '\n========================================\n'
printf 'SleepManager REAL sleep/wake E2E suite\n'
printf 'Target: %s\n' "$SERIAL"
printf 'Start at: %s\n' "$START_AT"
if [ -n "$ONLY_SECTION" ]; then
  printf 'Only section: %s\n' "$ONLY_SECTION"
fi
printf '========================================\n\n'

if should_run core; then
printf '%s\n' '--- Real Home sleep/wake cycle ---'
wake_screen
ensure_wifi_on || fail "Wi-Fi cannot be enabled on this emulator"
if ensure_bluetooth_on; then
  pass "Bluetooth precondition available"
else
  warn "Bluetooth adapter cannot be enabled by this emulator; Bluetooth ON→OFF→ON will be skipped"
fi

prepare_scenario core

SYNCTHING_INITIAL="unavailable"
if [ -n "$SYNCTHING_PACKAGE" ] && setup_syncthing_forward; then
  if syncthing_running; then
    SYNCTHING_INITIAL="running"
  else
    SYNCTHING_INITIAL="stopped"
  fi
fi

TAILSCALE_INITIAL="unavailable"
if package_installed "$TAILSCALE_PACKAGE"; then
  if tailscale_connected; then
    TAILSCALE_INITIAL="connected"
  else
    TAILSCALE_INITIAL="disconnected"
  fi
fi

clear_log
sleep_screen

wait_cycle_active 12 || fail "Core cycle: SleepManager did not create a sleep transaction"
pass "Core cycle starts on real SCREEN_OFF"

wait_wifi_state off 12 || fail "Core cycle: Wi-Fi did not turn OFF"
pass "Wi-Fi ON → OFF during sleep"

if [ "$BT_TESTABLE" = "1" ]; then
  wait_bluetooth_state off 12 || fail "Core cycle: Bluetooth did not turn OFF"
  pass "Bluetooth ON → OFF during sleep"
fi

if [ "$SYNCTHING_INITIAL" = "running" ]; then
  wait_syncthing_state stopped 15 || fail "Syncthing-Fork did not stop during sleep"
  pass "Syncthing-Fork Running → Stopped"
elif [ "$SYNCTHING_INITIAL" = "stopped" ]; then
  pass "Syncthing-Fork initial stopped state preserved"
else
  warn "Syncthing-Fork health probe unavailable; command path only"
fi

if [ "$TAILSCALE_INITIAL" = "connected" ]; then
  local_deadline=$((SECONDS + 15))
  while (( SECONDS < local_deadline )) && tailscale_connected; do sleep 1; done
  tailscale_connected && fail "Tailscale remained connected during sleep"
  pass "Tailscale Connected → Disconnected"
elif [ "$TAILSCALE_INITIAL" = "disconnected" ]; then
  tailscale_connected && fail "Tailscale connected even though it started disconnected"
  pass "Tailscale initial disconnected state preserved"
else
  warn "Tailscale not installed; real transition skipped"
fi

wake_screen
wait_cycle_inactive 25 || fail "Core cycle: restore transaction did not complete"
wait_wifi_state on 15 || fail "Core cycle: Wi-Fi did not return ON"
pass "Wi-Fi OFF → ON on wake"

if [ "$BT_TESTABLE" = "1" ]; then
  wait_bluetooth_state on 15 || fail "Core cycle: Bluetooth did not return ON"
  pass "Bluetooth OFF → ON on wake"
fi

if [ "$SYNCTHING_INITIAL" = "running" ]; then
  wait_syncthing_state running 20 || fail "Syncthing-Fork did not return to running"
  pass "Syncthing-Fork stopped → running on wake"
fi

if [ "$TAILSCALE_INITIAL" = "connected" ]; then
  local_deadline=$((SECONDS + 20))
  until tailscale_connected; do
    (( SECONDS >= local_deadline )) && fail "Tailscale did not reconnect on wake"
    sleep 1
  done
  pass "Tailscale reconnects on wake"
elif [ "$TAILSCALE_INITIAL" = "disconnected" ]; then
  tailscale_connected && fail "Tailscale did not preserve initial disconnected state on wake"
fi

# Screen off again before the Helper has answered the wake. The gaps differ so
# that some land before the answer and some after it.
for gap in 0 0.1 0.2 0.3 0.5 0.8; do
  sleep_screen
  wait_wifi_state off 15 || fail "Quick re-sleep ${gap}s: Wi-Fi did not turn OFF"
  clear_log
  adb_target shell "input keyevent 224; sleep $gap; input keyevent 223" >/dev/null 2>&1 || true
  wait_power_state asleep 8 || fail "Quick re-sleep ${gap}s: the screen did not turn off"
  wait_log 'Screen ON -> restoring cycle' 15 || fail "Quick re-sleep ${gap}s: the wake was not handled"
  sleep 4
  wait_wifi_state off 20 || fail "Quick re-sleep ${gap}s: Wi-Fi stayed ON while the screen was off"
  sleep 3
  wifi_is_on && fail "Quick re-sleep ${gap}s: Wi-Fi came back while the screen was off"
  if [ "$BT_TESTABLE" = "1" ]; then
    bluetooth_is_on && fail "Quick re-sleep ${gap}s: Bluetooth was ON while the screen was off"
  fi
  restore_after_allowed_cycle
  if [ "$BT_TESTABLE" = "1" ]; then
    wait_bluetooth_state on 15 || fail "Quick re-sleep ${gap}s: Bluetooth was not restored after wake"
  fi
done
pass "Power off right after a wake still turns the radios OFF, and the next wake restores them"

fi

if should_run recovery; then
printf '\n%s\n' '--- Process / service recovery ---'

# Awake restart: a clean service restart must not invent a sleep transaction.
prepare_scenario core
wake_screen
wait_cycle_inactive 5 || fail "Recovery awake: unexpected active sleep transaction before restart"
clear_log
force_stop_main || fail "Recovery awake: unable to force-stop Main"
restart_manager_service || fail "Recovery awake: unable to restart foreground service"
power_is_awake || fail "Recovery awake: emulator was no longer awake after service restart"
cycle_active && fail "Recovery awake: restart created an unexpected sleep transaction"
pass "Service/process restart while awake preserves an inactive sleep transaction"

# Sleeping restart: persistent ownership and the original cycle must survive
# Main process death while Helper keeps the radio sleep state.
prepare_scenario core
clear_log
sleep_screen
wait_cycle_active 12 || fail "Recovery sleep: initial sleep transaction did not start"
wait_wifi_state off 15 || fail "Recovery sleep: Wi-Fi did not enter sleep state"
sleep_cycle_before="$(current_cycle_id)"
[ -n "$sleep_cycle_before" ] || fail "Recovery sleep: unable to read original cycle id"

force_stop_main || fail "Recovery sleep: unable to force-stop Main"
cycle_active || fail "Recovery sleep: persistent transaction disappeared after process death"
wifi_is_on && fail "Recovery sleep: Wi-Fi restored while Main was stopped"

restart_manager_service || fail "Recovery sleep: unable to restart foreground service"
wait_cycle_active 8 || fail "Recovery sleep: active transaction was not resumed"
sleep_cycle_after="$(current_cycle_id)"
[ "$sleep_cycle_after" = "$sleep_cycle_before" ] \
  || fail "Recovery sleep: restart replaced the original transaction"
wifi_is_on && fail "Recovery sleep: Wi-Fi was restored before a real wake"
pass "Sleeping process restart preserves the original transaction and radio sleep state"

wake_screen
wait_cycle_inactive 25 || fail "Recovery sleep: transaction did not restore on real wake"
wait_wifi_state on 15 || fail "Recovery sleep: Wi-Fi did not restore on real wake"
pass "Sleeping process restart restores normally on real wake"

# Lost Helper answer: Main died after it had asked the Helper to restore and the
# screen is off again. Main must ask again and then run the sleep it owes.
prepare_scenario core
sleep_screen
wait_cycle_active 12 || fail "Recovery lost answer: initial transaction did not start"
wait_wifi_state off 15 || fail "Recovery lost answer: Wi-Fi did not enter sleep state"
lost_cycle_before="$(current_cycle_id)"
force_stop_main || fail "Recovery lost answer: unable to force-stop Main"
adb_target shell "run-as $MAIN_PACKAGE sed -i 's/name=\"helper_restore_outstanding\" value=\"false\"/name=\"helper_restore_outstanding\" value=\"true\"/' shared_prefs/sleep_cycle_state.xml"
adb_target shell run-as "$MAIN_PACKAGE" cat shared_prefs/sleep_cycle_state.xml \
  | grep -q 'name="helper_restore_outstanding" value="true"' \
  || fail "Recovery lost answer: unable to prepare the state"
clear_log
restart_manager_service || fail "Recovery lost answer: unable to restart foreground service"
sleep_screen
wait_log 'Previous wake settled after a new Screen OFF' 25 \
  || fail "Recovery lost answer: the held sleep did not resume"
wait_cycle_active 12 || fail "Recovery lost answer: no new sleep transaction"
wait_wifi_state off 15 || fail "Recovery lost answer: Wi-Fi stayed ON while the screen was off"
sleep 3
wifi_is_on && fail "Recovery lost answer: Wi-Fi came back while the screen was off"
[ "$(current_cycle_id)" != "$lost_cycle_before" ] \
  || fail "Recovery lost answer: the finished cycle was kept"
restore_after_allowed_cycle
pass "A Helper answer lost during a restart is asked for again and the sleep still runs"

# Pending wake recovery: wake while Main is dead, then restart Main. The startup
# screen-state reconciliation must perform the missed Helper wake restore.
prepare_scenario core
clear_log
sleep_screen
wait_cycle_active 12 || fail "Recovery pending wake: initial transaction did not start"
wait_wifi_state off 15 || fail "Recovery pending wake: Wi-Fi did not enter sleep state"
pending_cycle_before="$(current_cycle_id)"
[ -n "$pending_cycle_before" ] || fail "Recovery pending wake: unable to read original cycle id"

force_stop_main || fail "Recovery pending wake: unable to force-stop Main"
wake_screen
sleep 1
cycle_active || fail "Recovery pending wake: persistent transaction disappeared while Main was dead"
pending_cycle_after_wake="$(current_cycle_id)"
[ "$pending_cycle_after_wake" = "$pending_cycle_before" ] \
  || fail "Recovery pending wake: cycle changed while Main was dead"
wifi_is_on && fail "Recovery pending wake: Helper restored Wi-Fi without Main wake handling"

restart_manager_service || fail "Recovery pending wake: unable to restart foreground service"
wait_wifi_state on 15 || fail "Recovery pending wake: startup reconciliation did not restore Wi-Fi"
wait_cycle_inactive 25 || fail "Recovery pending wake: startup reconciliation left transaction active"
pass "Restart while already awake resumes the pending Helper restore exactly once"

fi

if should_run grace; then
  printf '\n%s\n' '--- Grace period ---'
prepare_scenario grace5
clear_log
sleep_screen
sleep 2
cycle_active && fail "5 s grace: actions ran before the grace period elapsed"
wifi_is_on || fail "5 s grace: Wi-Fi changed before expiry"
pass "5 s grace suppresses early sleep actions"

wake_screen
sleep 1
cycle_active && fail "5 s grace: early wake left an active transaction"
pass "Wake before 5 s cancels pending sleep actions"

clear_log
sleep_screen
wait_cycle_active 8 || fail "5 s grace: actions did not run after expiry"
wait_wifi_state off 15 || fail "5 s grace: Wi-Fi did not turn OFF after expiry"
pass "Real 5 s grace expires and applies actions"
restore_after_allowed_cycle

fi

if should_run custom; then
  printf '\n%s\n' '--- Custom delay ---'
  if [ "${E2E_SKIP_CUSTOM:-0}" = "1" ]; then
    warn "Custom delay skipped in emulator CI; validate the real 60 s alarm on physical Thor"
  else
    prepare_scenario custom60
    clear_log
    sleep_screen
    sleep 2
    cycle_active && fail "Custom delay: actions ran before the 60 s delay expired"
    wifi_is_on || fail "Custom delay: Wi-Fi changed before expiry"
    pass "60 s Custom delay is really pending"

    fire_custom_delay_now || fail "Unable to trigger Custom delay expiry"
    wait_cycle_active 12 || fail "Custom delay: triggered expiry did not start sleep actions"
    wait_wifi_state off 15 || fail "Custom delay: Wi-Fi did not turn OFF after triggered expiry"
    pass "Custom delay expiry trigger applies actions without restarting Main"
    restore_after_allowed_cycle
  fi
fi

if should_run conditions; then
printf '\n%s\n' '--- Advanced sleep conditions ---'
battery_unplug_level 20
prepare_scenario battery50
clear_log
sleep_screen
wait_cycle_active 8 || fail "Battery <50% should allow sleep actions at 20%"
pass "Battery level condition allows sleep below threshold"
restore_after_allowed_cycle

battery_unplug_level 80
prepare_scenario battery50
clear_log
assert_blocked_sleep "Battery level >= threshold"

battery_unplug_level 50
prepare_scenario not_charging
clear_log
sleep_screen
wait_cycle_active 8 || fail "Not charging should allow sleep while unplugged"
pass "Not charging condition allows sleep while unplugged"
restore_after_allowed_cycle

battery_charging 50
if battery_reports_ac_powered; then
  prepare_scenario not_charging
  clear_log
  assert_blocked_sleep "Charging state"
else
  warn "Emulator did not expose simulated AC charging; charging-block test skipped"
fi

battery_unplug_level 50
adb_target shell cmd power set-mode 1 >/dev/null 2>&1 || true
sleep 1
if power_saver_is_on; then
  prepare_scenario battery_saver_on
  clear_log
  sleep_screen
  wait_cycle_active 8 || fail "Battery Saver ON condition should allow sleep while saver is ON"
  pass "Battery Saver ON condition allows sleep"
  restore_after_allowed_cycle

  adb_target shell cmd power set-mode 0 >/dev/null 2>&1 || true
  sleep 1
  prepare_scenario battery_saver_on
  clear_log
  assert_blocked_sleep "Battery Saver OFF"
else
  warn "Emulator cannot toggle Battery Saver; Battery Saver condition E2E skipped"
fi

battery_unplug_level 50
prepare_scenario schedule_inside
clear_log
sleep_screen
wait_cycle_active 8 || fail "Inside schedule should allow sleep actions"
pass "Schedule allows actions inside configured window"
restore_after_allowed_cycle

prepare_scenario schedule_outside
clear_log
assert_blocked_sleep "Outside schedule"

if adb_target shell cmd power set-mode 1 >/dev/null 2>&1 && power_saver_is_on; then
  battery_unplug_level 20
  prepare_scenario combined
  clear_log
  sleep_screen
  wait_cycle_active 8 || fail "Combined conditions should allow sleep when all are satisfied"
  pass "Combined Advanced conditions use AND semantics (all satisfied)"
  restore_after_allowed_cycle

  battery_unplug_level 80
  prepare_scenario combined
  clear_log
  assert_blocked_sleep "Combined conditions with one failed condition"
else
  warn "Combined condition E2E skipped because Battery Saver cannot be simulated"
fi

fi

adb_target shell dumpsys battery reset >/dev/null 2>&1 || true

printf '\n========================================\n'
printf 'REAL E2E PASS\n'
printf 'Passed checks: %d\n' "$PASS_COUNT"
printf 'Warnings/skips: %d\n' "$WARN_COUNT"
printf 'Hardware-only functions intentionally not tested here:\n'
printf '  - lid sensor / closed-lid protection\n'
printf '  - external-display dock disconnect\n'
printf '  - clamshell Power button\n'
printf '  - Charging Separation / PServerBinder\n'
printf '========================================\n'
