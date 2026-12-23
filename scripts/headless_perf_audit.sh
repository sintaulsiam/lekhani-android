#!/usr/bin/env bash
# Headless emulator regression, cold-boot, RAM leak, jank & ART-limit audit
# for Lekhani Android.
#
# Usage:
#   ./scripts/headless_perf_audit.sh [package_name]
# Default package_name: com.lekhani.android.debug

set -euo pipefail

PKG="${1:-com.lekhani.android.debug}"
IME_COMPONENT="${PKG}/com.lekhani.android.ime.LekhaniInputMethodService"
SETTINGS_COMPONENT="${PKG}/com.lekhani.android.ui.LekhaniSettingsActivity"

if ! command -v adb >/dev/null 2>&1; then
    echo "ERROR: adb not found in PATH" >&2
    exit 1
fi

DEVICE="$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')"
if [[ -z "${DEVICE}" ]]; then
    echo "ERROR: No connected Android device/emulator found." >&2
    echo "Start one headless with: emulator -avd Lekhani_API35 -no-window -no-audio -no-boot-anim" >&2
    exit 1
fi

echo "==> Target device : ${DEVICE}"
echo "==> Package       : ${PKG}"

# Ensure package is installed and enabled
if ! adb shell pm list packages "${PKG}" | grep -q "package:${PKG}"; then
    echo "ERROR: ${PKG} is not installed on ${DEVICE}" >&2
    exit 1
fi

adb shell ime enable "${IME_COMPONENT}" >/dev/null 2>&1 || true
adb shell ime set "${IME_COMPONENT}" >/dev/null 2>&1 || true

print_mem_row() {
    local label="$1"
    local raw
    raw="$(adb shell dumpsys meminfo "${PKG}" 2>/dev/null || true)"
    local pss priv_dirty swap_pss rss
    pss="$(echo "${raw}" | awk '/^        TOTAL / {print $2; exit}')"
    priv_dirty="$(echo "${raw}" | awk '/^        TOTAL / {print $3; exit}')"
    swap_pss="$(echo "${raw}" | awk '/^        TOTAL / {print $5; exit}')"
    rss="$(echo "${raw}" | awk '/^        TOTAL / {print $6; exit}')"
    printf "%-26s | PSS: %7s KB | PrivDirty: %7s KB | SwapPss: %7s KB | RSS: %7s KB\n" \
        "${label}" "${pss:-N/A}" "${priv_dirty:-N/A}" "${swap_pss:-N/A}" "${rss:-N/A}"
}

echo ""
echo "── 1. Cold Boot & Logcat Baseline ─────────────────────────────────────────"
adb logcat -c
adb shell am force-stop "${PKG}"
adb shell input keyevent KEYCODE_HOME
sleep 1
START_MS=$(date +%s%3N)
adb shell am start -W -n "${SETTINGS_COMPONENT}" >/dev/null 2>&1 || true
END_MS=$(date +%s%3N)
echo "Settings Activity am start -W elapsed: $((END_MS - START_MS)) ms"
sleep 1
print_mem_row "After Settings launch"

# Return to a search/input surface to wake the IME process
adb shell am start -a android.intent.action.WEB_SEARCH >/dev/null 2>&1 || true
sleep 2
print_mem_row "IME Idle (initial)"

echo ""
echo "── 2. Active Typing Burst (gfxinfo reset + 60 key events) ─────────────────"
adb shell dumpsys gfxinfo "${PKG}" reset >/dev/null 2>&1 || true
for i in $(seq 1 12); do
    adb shell input text "amar" >/dev/null 2>&1 || true
    adb shell input keyevent KEYCODE_SPACE >/dev/null 2>&1 || true
done
sleep 1
print_mem_row "After typing burst"

echo ""
echo "── 3. Memory & Leak Probe (Settings open/close + trim-memory) ─────────────"
for i in $(seq 1 5); do
    adb shell am start -n "${SETTINGS_COMPONENT}" >/dev/null 2>&1 || true
    sleep 0.4
    adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
    sleep 0.3
done
adb shell am send-trim-memory "${PKG}" RUNNING_LOW >/dev/null 2>&1 || true
sleep 2
print_mem_row "Post-churn + TRIM"

echo ""
echo "── 4. gfxinfo Frame Stats ─────────────────────────────────────────────────"
adb shell dumpsys gfxinfo "${PKG}" 2>/dev/null | grep -E "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile" || echo "(No gfxinfo frames reported for ${PKG})"

echo ""
echo "── 5. Logcat Health Scan (ART limit / Crashes / ANR / StrictMode) ─────────"
LOG_DUMP="$(adb logcat -d 2>/dev/null || true)"
for pattern in \
    "Method exceeds compiler instruction limit" \
    "FATAL EXCEPTION" \
    "ANR in ${PKG}" \
    "OutOfMemoryError" \
    "StrictMode"
do
    count="$(echo "${LOG_DUMP}" | grep -c "${pattern}" || true)"
    printf "%-42s : %d\n" "${pattern}" "${count}"
done

echo ""
echo "── 6. Asset Hygiene Check (no duplicate dictionary.json) ──────────────────"
DUP_JSON="$(adb shell run-as "${PKG}" find files -name 'dictionary.json' 2>/dev/null || true)"
if [[ -n "${DUP_JSON}" ]]; then
    echo "WARNING: Found duplicate dictionary.json: ${DUP_JSON}"
else
    echo "OK: No duplicate dictionary.json in app filesDir"
fi

echo ""
echo "Audit complete."
