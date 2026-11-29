#!/usr/bin/env bash
# Prepares one UI audit: an own detached worktree at origin/main, a free port block of the audit range,
# and the session file every later step sources. Read-only towards everything that exists.
set -euo pipefail

MAIN="$(cd "$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")" && pwd)"
DATE="$(date +%F)"
WT="$MAIN/.plan/local/worktrees/ui-audit-$DATE"
OUT="$MAIN/.plan/temp/ui-audit/$DATE"

if [ -e "$WT" ]; then
    echo "BLOCKED: $WT exists; never reuse or remove a worktree this run did not create." >&2
    exit 1
fi

port_free() { [ -z "$(lsof -nP -iTCP:"$1" -sTCP:LISTEN -t 2>/dev/null || true)" ]; }

MOCK_PORT=""
for base in $(seq 29900 10 29990); do
    if port_free "$base" && port_free "$((base + 1))"; then
        MOCK_PORT="$base"
        break
    fi
done
if [ -z "$MOCK_PORT" ]; then
    echo "BLOCKED: no free port block in 29900..29991; the browser pass cannot run (static audit only: browser=off)." >&2
    exit 1
fi
APP_PORT="$((MOCK_PORT + 1))"

git -C "$MAIN" fetch -q origin
git -C "$MAIN" worktree add -q --detach "$WT" origin/main
COMMIT="$(git -C "$WT" rev-parse --short HEAD)"

mkdir -p "$OUT/shots"
cat > "$OUT/session.env" <<ENV
export MAIN='$MAIN'
export WT='$WT'
export OUT='$OUT'
export COMMIT='$COMMIT'
export PM_MOCK_WEB_PORT='$MOCK_PORT'
export PM_WEB_PORT='$APP_PORT'
export DISABLE_TELEMETRY=1
ENV

echo "worktree: $WT ($COMMIT)"
echo "ports: mock $MOCK_PORT, app $APP_PORT"
echo "session: source '$OUT/session.env'"
