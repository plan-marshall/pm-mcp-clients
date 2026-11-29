#!/usr/bin/env bash
# Runs the modern-web-guidance legacy scan on a copy of pm-web-app/src outside every git checkout, so the scanner can
# never leave a .mwgrc in a repository. Writes $OUT/legacy-scan.json (and .err); removes the copy.
# Usage: legacy-scan.sh [session.env]   (default: $OUT/session.env of the sourced session)
set -euo pipefail
# shellcheck source=session-file.sh
source "$(dirname "$0")/session-file.sh"

ENV_FILE="$(resolve_session_file "${1:-}")"
# shellcheck disable=SC1090
source "$ENV_FILE"

SCAN_DIR="$(mktemp -d "${TMPDIR:-/tmp}/ui-audit-scan.XXXXXX")"
trap 'rm -rf "$SCAN_DIR"' EXIT
if git -C "$SCAN_DIR" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    echo "BLOCKED: $SCAN_DIR is inside a git checkout; the scan would write there." >&2
    exit 1
fi

cp -R "$WT/pm-web-app/src" "$SCAN_DIR/scan-src"
status=0
(cd "$SCAN_DIR" && DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest legacy-scan scan-src --json) \
    > "$OUT/legacy-scan.json" 2> "$OUT/legacy-scan.err" || status=$?

# A scan with findings may exit non-zero; what counts is a readable result with its total.
if ! node -e 'const r = JSON.parse(require("fs").readFileSync(process.argv[1], "utf8")); if (typeof r.totalFindings !== "number") process.exit(1);' \
    "$OUT/legacy-scan.json" 2>/dev/null; then
    echo "FAILED: no scanner result (exit $status); see $OUT/legacy-scan.err" >&2
    exit 1
fi

if [ -e "$SCAN_DIR/.mwgrc" ]; then
    echo "note: the scanner wrote a .mwgrc into the scratch copy; it is removed with it."
fi
echo "legacy-scan: $OUT/legacy-scan.json (exit $status); stderr in $OUT/legacy-scan.err"
