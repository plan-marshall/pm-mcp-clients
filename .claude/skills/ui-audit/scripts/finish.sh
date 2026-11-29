#!/usr/bin/env bash
# Stops the app and the mock started from the audit worktree, checks the audit's port block is free, and (unless
# --stop-only) removes the worktree without forcing. Acts only on a recorded PID whose process runs from $WT.
# Usage: finish.sh [--stop-only] [session.env]   (default: $OUT/session.env of the sourced session)
set -euo pipefail
# shellcheck source=session-file.sh
source "$(dirname "$0")/session-file.sh"

STOP_ONLY=false
ARG_FILE=""
for arg in "$@"; do
    case "$arg" in
        --stop-only) STOP_ONLY=true ;;
        *) ARG_FILE="$arg" ;;
    esac
done
ENV_FILE="$(resolve_session_file "$ARG_FILE")"
# shellcheck disable=SC1090
source "$ENV_FILE"

# True when the PID in the file is alive and its command line or working directory lies inside $WT.
owned_by_audit() {
    local pid_file="$1" pid
    [ -f "$pid_file" ] || return 1
    pid="$(tr -dc '0-9' < "$pid_file")"
    [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null || return 1
    case "$(ps -o command= -p "$pid" 2>/dev/null)" in *"$WT"*) return 0 ;; esac
    case "$(lsof -a -p "$pid" -d cwd -Fn 2>/dev/null | sed -n 's/^n//p')" in "$WT"*) return 0 ;; esac
    return 1
}

stop_module() {
    local module="$1" pid_file="$2"
    if owned_by_audit "$WT/$module/target/$pid_file"; then
        (cd "$WT" && "./$module/stop.sh" >/dev/null 2>&1 || true)
    elif [ -f "$WT/$module/target/$pid_file" ]; then
        echo "note: $module's PID file names no process of this audit; not stopped." >&2
    fi
}

if [ -d "$WT" ]; then
    stop_module pm-web-app pm-web-app.pid
    stop_module pm-mock-runtime pm-mock-runtime.pid
fi

if [ "${UI_AUDIT_BROWSER:-true}" = true ]; then
    require_lsof
    busy=""
    for port in "$PM_MOCK_WEB_PORT" "$PM_WEB_PORT"; do
        port_free "$port" || busy="$busy $port"
    done
    if [ -n "$busy" ]; then
        echo "WARNING: still listening:$busy. Check with lsof whose process it is; never stop another's." >&2
    fi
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
