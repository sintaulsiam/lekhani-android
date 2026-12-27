#!/usr/bin/env bash
# scripts/audit_permissions.sh
# Permission & Analytics SDK Audit
#
# Verifies that:
#   1. Every <uses-permission> declared in any AndroidManifest.xml is in the
#      explicit allowlist (per AGENTS.md: INTERNET is strictly limited to
#      static offline asset downloads, update checks, and opt-in community
#      dictionary suggestions).
#   2. No forbidden analytics or crash-reporting SDK permissions/components
#      (e.g. Firebase, Crashlytics, AD_ID) are present.
#
# Usage:
#   ./scripts/audit_permissions.sh [path/to/manifest...]
#   ./scripts/audit_permissions.sh                        # scans entire project
#
# Exit codes:
#   0 — audit passed
#   1 — audit FAILED
set -euo pipefail

ALLOWLIST=(
    "android.permission.INTERNET"
    "android.permission.VIBRATE"
    "android.permission.RECORD_AUDIO"
    "android.permission.READ_USER_DICTIONARY"
    "android.permission.REQUEST_INSTALL_PACKAGES"
)

BLOCKLIST_PATTERNS=(
    "com\.google\.firebase"
    "firebase"
    "crashlytics"
    "com\.google\.android\.gms\.measurement"
    "com\.google\.android\.gms\.permission\.AD_ID"
    "android\.permission\.ACCESS_ADSERVICES"
    "io\.sentry"
    "com\.appsflyer"
    "com\.mixpanel"
    "com\.amplitude"
    "com\.flurry"
)

PASS=0
FAIL=1

is_allowed() {
    local perm="$1"
    for allowed in "${ALLOWLIST[@]}"; do
        if [ "$perm" = "$allowed" ]; then
            return 0
        fi
    done
    return 1
}

# ── Determine which files to scan ─────────────────────────────────────────────
if [ "$#" -gt 0 ]; then
    MANIFEST_FILES=("$@")
else
    mapfile -t MANIFEST_FILES < <(
        find . \
          -name "AndroidManifest.xml" \
          -not -path "*/build/*" \
          -not -path "*/target/*" \
          -not -path "*/.git/*"
    )
fi

if [ "${#MANIFEST_FILES[@]}" -eq 0 ]; then
    echo "No AndroidManifest.xml files found — nothing to audit."
    exit $PASS
fi

echo "Scanning ${#MANIFEST_FILES[@]} manifest(s) against permission allowlist and analytics blocklist..."
echo ""

FOUND_ANY=false
for manifest in "${MANIFEST_FILES[@]}"; do
    MANIFEST_FAILED=false

    # Check all declared uses-permission names against allowlist
    while IFS= read -r perm; do
        [ -z "$perm" ] && continue
        if ! is_allowed "$perm"; then
            echo "VIOLATION (unlisted permission): $manifest -> $perm"
            MANIFEST_FAILED=true
            FOUND_ANY=true
        fi
    done < <(
        grep -oE 'uses-permission[^>]*android:name="[^"]+"' "$manifest" 2>/dev/null \
            | sed -E 's/.*android:name="([^"]+)".*/\1/' || true
    )

    # Check against analytics / crash-reporting SDK blocklist
    for pattern in "${BLOCKLIST_PATTERNS[@]}"; do
        if grep -iqE "$pattern" "$manifest" 2>/dev/null; then
            echo "VIOLATION (blocked analytics/telemetry SDK pattern '$pattern'): $manifest"
            grep -inE "$pattern" "$manifest" | sed 's/^/    /'
            MANIFEST_FAILED=true
            FOUND_ANY=true
        fi
    done

    if [ "$MANIFEST_FAILED" = false ]; then
        echo "CLEAN: $manifest"
    fi
done

echo ""
if [ "$FOUND_ANY" = true ]; then
    echo "══════════════════════════════════════════════════════════════════════"
    echo "  AUDIT FAILED: Unexpected permission or blocked analytics SDK found."
    echo "  Allowed permissions: ${ALLOWLIST[*]}"
    echo "══════════════════════════════════════════════════════════════════════"
    exit $FAIL
else
    echo "══════════════════════════════════════════════════════════════════════"
    echo "  AUDIT PASSED: All manifests comply with allowlist and SDK policy."
    echo "══════════════════════════════════════════════════════════════════════"
    exit $PASS
fi
