#!/usr/bin/env bash
# Prepares one UI audit: an own detached worktree at origin/main, a free port block of the audit range (unless
# --no-browser), and the session file every later step sources. Read-only towards everything that exists.
set -euo pipefail
# shellcheck source=session-file.sh
source "$(dirname "$0")/session-file.sh"

BROWSER=true
for arg in "$@"; do
    case "$arg" in
        --no-browser) BROWSER=false ;;
        *) echo "unknown argument: $arg" >&2; exit 2 ;;
    esac
done

MAIN="$(cd "$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")" && pwd)"
DATE="$(date +%F)"
WT="$MAIN/.plan/local/worktrees/ui-audit-$DATE"
OUT="$MAIN/.plan/temp/ui-audit/$DATE"

if [ -e "$WT" ]; then
    echo "BLOCKED: $WT exists; never reuse or remove a worktree this run did not create." >&2
    exit 1
fi

MOCK_PORT=""
APP_PORT=""
if [ "$BROWSER" = true ]; then
    require_lsof
    for base in $(seq 29900 10 29990); do
        if port_free "$base" && port_free "$((base + 1))"; then
            MOCK_PORT="$base"
            break
        fi
    done
    if [ -z "$MOCK_PORT" ]; then
        echo "BLOCKED: no free port block in 29900..29991; run the static audit only (--no-browser, browser=off)." >&2
        exit 1
    fi
    APP_PORT="$((MOCK_PORT + 1))"
fi

git -C "$MAIN" fetch -q origin
git -C "$MAIN" worktree add -q --detach "$WT" origin/main
# From here on a failure removes this attempt's worktree, so the next attempt is not blocked by a half-made one.
trap 'git -C "$MAIN" worktree remove "$WT" >/dev/null 2>&1 || true; echo "prepare failed; its worktree removed" >&2' ERR

COMMIT="$(git -C "$WT" rev-parse --short HEAD)"
mkdir -p "$OUT/shots"
cat > "$OUT/session.env" <<ENV
export MAIN='$MAIN'
export WT='$WT'
export OUT='$OUT'
export COMMIT='$COMMIT'
export UI_AUDIT_BROWSER='$BROWSER'
export PM_MOCK_WEB_PORT='$MOCK_PORT'
export PM_WEB_PORT='$APP_PORT'
export DISABLE_TELEMETRY=1
ENV
trap - ERR

echo "worktree: $WT ($COMMIT)"
if [ "$BROWSER" = true ]; then
    echo "ports: mock $MOCK_PORT, app $APP_PORT"
else
    echo "ports: none (static audit only)"
fi
echo "session: source '$OUT/session.env'"
