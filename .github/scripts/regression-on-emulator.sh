#!/usr/bin/env bash
# Copyright (c) 2026 shyakdas
#
# Runs on the booted emulator in the Regression workflow (.github/workflows/regression.yml), against
# the regression build: the release build type, shrunk by R8, signed with the debug key.
#   1. Start: the app opens, stays open and nothing crashes (1.0.0 crashed here, only after R8).
#   2. Background work: WorkManager starts, opens its database and runs a job.
#   3. Journeys: the Maestro flows in .maestro/ (FLOW_ARGS picks them).
#   4. No crash of the app anywhere in the run, also after the last Maestro step.
# Every check runs even when one before it failed, and each writes a line to $REPORT_DIR/summary.md.
#
# Usage: regression-on-emulator.sh <apk>
# Environment: REPORT_DIR, FLOW_ARGS, E2E_TEST_PHONE, E2E_TEST_CODE (the last three may be empty).
set -uo pipefail

APK="$1"
PKG="io.github.shyakdas.bageecha"
OUT="${REPORT_DIR:?}"
STARTUP_SECONDS=20
WORK_TIMEOUT_SECONDS=90
mkdir -p "$OUT/maestro"
SUMMARY="$OUT/summary.md"
: > "$SUMMARY"
failures=0

pass() { echo "- ✅ **$1**: $2" >> "$SUMMARY"; echo "PASS $1: $2"; }
fail() {
  echo "- ❌ **$1**: $2" >> "$SUMMARY"
  echo "::error title=Regression: $1::$2"
  failures=$((failures + 1))
}
# What is on screen now, as text, so a failed check can be read from the log alone.
dump_screen() {
  echo "Screen now (text and labels from the UI hierarchy):"
  adb shell uiautomator dump /sdcard/regression-ui.xml > /dev/null 2>&1 || true
  adb shell cat /sdcard/regression-ui.xml 2> /dev/null | tee "$OUT/screen-$1.xml" \
    | grep -o -E '(text|content-desc)="[^"]+"' | sed 's/^/  /' | head -n 60 || true
}
# The crash buffer, kept to this app's crashes (other apps on the emulator may crash too).
app_crashes() { adb logcat -b crash -d | grep -A 40 "Process: $PKG" || true; }

adb shell settings put global hide_error_dialogs 1
if ! adb install -r "$APK"; then
  fail "Install" "The regression APK did not install."
  exit 1
fi
adb logcat -c || true
adb logcat -b crash -c || true
adb logcat -v time > "$OUT/logcat.txt" 2>&1 &
logcat_pid=$!

# 1. Start ----------------------------------------------------------------------------------------
activity=$(adb shell cmd package resolve-activity --brief -c android.intent.category.LAUNCHER "$PKG" | tr -d '\r' | tail -n 1)
echo "Launching $activity"
adb shell am start -W -n "$activity" | tee "$OUT/start.txt"
sleep "$STARTUP_SECONDS"
app_pid=$(adb shell pidof "$PKG" | tr -d '\r')
resumed=$(adb shell dumpsys activity activities | grep -E "topResumedActivity|mResumedActivity" | tr -d '\r')
crashes=$(app_crashes)
if [ -n "$crashes" ]; then
  echo "$crashes" > "$OUT/startup-crash.txt"
  fail "App start" "the app crashed while starting. First line: $(echo "$crashes" | grep -m 1 -E "Exception|Error" | sed 's/^.*AndroidRuntime: //')"
  echo "$crashes"
elif [ -z "$app_pid" ]; then
  fail "App start" "the app's process was gone ${STARTUP_SECONDS} s after launch."
elif ! echo "$resumed" | grep -q "$PKG"; then
  fail "App start" "the app was running but not on screen ${STARTUP_SECONDS} s after launch ($resumed)."
else
  pass "App start" "opened and still on screen after ${STARTUP_SECONDS} s."
fi
dump_screen after-start

# 2. Background work ------------------------------------------------------------------------------
# WorkManager's own diagnostics receiver (open to the shell, which holds DUMP) queues a small job that
# logs as WM-DiagnosticsWrkr. That line only comes when WorkManager started, its Room database opened
# (what crashed 1.0.0) and a worker ran.
if [ -n "$app_pid" ]; then
  adb shell am broadcast -a androidx.work.diagnostics.REQUEST_DIAGNOSTICS -p "$PKG" > /dev/null
  waited=0
  until grep -q "WM-DiagnosticsWrkr" "$OUT/logcat.txt" || [ "$waited" -ge "$WORK_TIMEOUT_SECONDS" ]; do
    sleep 5
    waited=$((waited + 5))
  done
  if grep -q "WM-DiagnosticsWrkr" "$OUT/logcat.txt"; then
    pass "Background work" "WorkManager started, opened its database and ran a job in ${waited} s."
  else
    fail "Background work" "WorkManager ran no job within ${WORK_TIMEOUT_SECONDS} s. See logcat.txt (tags WM-*)."
    grep -E " WM-" "$OUT/logcat.txt" | tail -n 40 || true
  fi
else
  fail "Background work" "not checked: the app was not running."
fi

# 3. Journeys -------------------------------------------------------------------------------------
echo "Maestro $(maestro --version 2> /dev/null | tail -n 1)"
# FLOW_ARGS is a word list on purpose (for example "--exclude-tags signed-in").
# shellcheck disable=SC2086
maestro test .maestro ${FLOW_ARGS:-} \
  -e TEST_PHONE="${E2E_TEST_PHONE:-}" -e TEST_CODE="${E2E_TEST_CODE:-}" \
  --format junit --output "$OUT/maestro/report.xml" --test-output-dir "$OUT/maestro"
maestro_status=$?
flows=$(grep -o 'tests="[0-9]*"' "$OUT/maestro/report.xml" 2>/dev/null | head -n 1 | grep -o '[0-9]*' || echo "?")
if [ "$maestro_status" -eq 0 ]; then
  pass "Maestro journeys" "${flows} flows passed${FLOW_ARGS:+ ($FLOW_ARGS)}."
else
  fail "Maestro journeys" "a flow failed (exit $maestro_status). See the maestro folder of the regression-results artifact."
  dump_screen after-maestro
fi

# 4. No crash in the whole run --------------------------------------------------------------------
crashes=$(app_crashes)
if [ -n "$crashes" ]; then
  echo "$crashes" > "$OUT/crash.txt"
  fail "No crashes" "the app crashed during the run. See crash.txt. First line: $(echo "$crashes" | grep -m 1 -E "Exception|Error" | sed 's/^.*AndroidRuntime: //')"
  echo "$crashes"
else
  pass "No crashes" "the crash log has nothing from the app."
fi

kill "$logcat_pid" 2> /dev/null || true
echo
cat "$SUMMARY"
[ "$failures" -eq 0 ]
