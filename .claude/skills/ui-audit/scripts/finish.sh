#!/usr/bin/env bash
# Stops the app and the mock started from the audit worktree, checks the audit's port block is free, and (unless
# --stop-only) removes the worktree without forcing. Acts only on the PIDs under $WT/*/target/.
set -euo pipefail

STOP_ONLY=false
ENV_FILE=""
for arg in "$@"; do
    case "$arg" in
        --stop-only) STOP_ONLY=true ;;
        *) ENV_FILE="$arg" ;;
    esac
done
if [ -z "$ENV_FILE" ]; then
    MAIN="$(cd "$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")" && pwd)"
    ENV_FILE="$(ls -1d "$MAIN"/.plan/temp/ui-audit/*/session.env 2>/dev/null | sort | tail -1)"
fi
# shellcheck disable=SC1090
source "$ENV_FILE"

if [ -d "$WT" ]; then
    (cd "$WT" && ./pm-web-app/stop.sh >/dev/null 2>&1 || true)
    (cd "$WT" && ./pm-mock-runtime/stop.sh >/dev/null 2>&1 || true)
fi

busy=""
for port in "$PM_MOCK_WEB_PORT" "$PM_WEB_PORT"; do
    if [ -n "$(lsof -nP -iTCP:"$port" -sTCP:LISTEN -t 2>/dev/null || true)" ]; then
        busy="$busy $port"
    fi
done
if [ -n "$busy" ]; then
    echo "WARNING: still listening:$busy. Check with lsof whether it is this audit's process; never stop another's." >&2
fi

if [ "$STOP_ONLY" = true ]; then
    echo "stopped; worktree kept: $WT"
    exit 0
fi

if [ -d "$WT" ]; then
    if git -C "$MAIN" worktree remove "$WT"; then
        echo "worktree removed: $WT"
    else
        echo "NOT REMOVED: $WT has local changes, so the audit wrote into it by mistake. Report it; never force." >&2
        exit 1
    fi
fi
