#!/usr/bin/env bash
# Prepares one run: an own detached worktree at origin/main, a free port block of the audit range when the run starts
# the web app, and the session file every later step sources. Read-only towards everything that exists.
# Usage: prepare.sh <web|cli> <visual|code> <normal|full>     an audit; output .plan/temp/ui-audit/<date>-<client>-<kind>-<mode>
#        prepare.sh --design <subject>                        a ui-design run; output .plan/temp/ui-design/<date>-<subject>
# Environment, for a trial of the skill itself only: UI_AUDIT_REF (the commit to look at, default origin/main) and
# UI_AUDIT_PORT_BASE (an assigned port block instead of a free one of the audit range; taken means blocked).
set -euo pipefail
# shellcheck source=session-file.sh
source "$(dirname "$0")/session-file.sh"

usage() {
    echo "usage: prepare.sh <web|cli> <visual|code> <normal|full> | prepare.sh --design <subject>" >&2
    exit 2
}

DATE="$(date +%F)"
if [ "${1:-}" = "--design" ]; then
    [ $# -eq 2 ] || usage
    case "$2" in *[!a-z0-9-]* | "") echo "a subject is lower case letters, digits and hyphens: $2" >&2; exit 2 ;; esac
    CLIENT=web KIND=design MODE="$2"
    NAME="ui-design-$DATE-$2"
    OUT_DIR="ui-design/$DATE-$2"
    BROWSER=true
else
    [ $# -eq 3 ] || usage
    CLIENT="$1" KIND="$2" MODE="$3"
    case "$CLIENT" in web | cli) ;; *) usage ;; esac
    case "$KIND" in visual | code) ;; *) usage ;; esac
    case "$MODE" in normal | full) ;; *) usage ;; esac
    NAME="ui-audit-$DATE-$CLIENT-$KIND"
    OUT_DIR="ui-audit/$DATE-$CLIENT-$KIND-$MODE"
    BROWSER=false
    if [ "$CLIENT" = web ] && [ "$KIND" = visual ]; then BROWSER=true; fi
fi

MAIN="$(cd "$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")" && pwd)"
WT="$MAIN/.plan/local/worktrees/$NAME"
OUT="$MAIN/.plan/temp/$OUT_DIR"

# A second run of the same call on one day gets a number of its own: nothing of an earlier run is reused or written
# into, and no worktree this run did not create is touched.
taken() { [ -e "$MAIN/.plan/local/worktrees/$1" ] || { [ -e "$MAIN/.plan/temp/$2" ] && [ -n "$(ls -A "$MAIN/.plan/temp/$2")" ]; }; }
if taken "$NAME" "$OUT_DIR"; then
    for n in 2 3 4 5 6 7 8 9; do
        if ! taken "$NAME-$n" "$OUT_DIR-$n"; then
            NAME="$NAME-$n" OUT_DIR="$OUT_DIR-$n"
            break
        fi
    done
    if taken "$NAME" "$OUT_DIR"; then
        echo "BLOCKED: nine runs of this call exist today below $MAIN/.plan/temp; move the finished ones away." >&2
        exit 1
    fi
    WT="$MAIN/.plan/local/worktrees/$NAME"
    OUT="$MAIN/.plan/temp/$OUT_DIR"
fi

MOCK_PORT=""
APP_PORT=""
if [ "$BROWSER" = true ]; then
    require_lsof
    for base in ${UI_AUDIT_PORT_BASE:-$(seq 29900 10 29990)}; do
        if port_free "$base" && port_free "$((base + 1))"; then
            MOCK_PORT="$base"
            break
        fi
    done
    if [ -z "$MOCK_PORT" ]; then
        echo "BLOCKED: no free port block (${UI_AUDIT_PORT_BASE:-29900..29991}); a run that shows the web app cannot start." >&2
        exit 1
    fi
    APP_PORT="$((MOCK_PORT + 1))"
fi

git -C "$MAIN" fetch -q origin
git -C "$MAIN" worktree add -q --detach "$WT" "${UI_AUDIT_REF:-origin/main}"
# From here on a failure removes this attempt's worktree, so the next attempt is not blocked by a half-made one.
trap 'git -C "$MAIN" worktree remove --force "$WT" >/dev/null 2>&1 || true; echo "prepare failed; its worktree removed" >&2' ERR

# Playwright and axe are the locked ones of pm-web-e2e. The main checkout's are used when its lock file is the
# worktree's; otherwise the worktree installs its own. Nothing is added to a package file.
NODE_MODULES=""
if [ "$BROWSER" = true ] || { [ "$CLIENT" = cli ] && [ "$KIND" = visual ]; }; then
    if [ -d "$MAIN/pm-web-e2e/node_modules/playwright" ] \
        && cmp -s "$MAIN/pm-web-e2e/package-lock.json" "$WT/pm-web-e2e/package-lock.json"; then
        NODE_MODULES="$MAIN/pm-web-e2e/node_modules"
    else
        (cd "$WT/pm-web-e2e" && npm ci --no-audit --no-fund >/dev/null)
        NODE_MODULES="$WT/pm-web-e2e/node_modules"
    fi
fi

# Where the checkout builds through the machine's build server, the worktree gets the same entry (two generated,
# git-ignored files), so that a build of this run takes its place in the machine's order.
if [ -f "$MAIN/.plan/execute-script.py" ]; then
    mkdir -p "$WT/.plan"
    cp "$MAIN/.plan/execute-script.py" "$WT/.plan/execute-script.py"
    if [ -f "$MAIN/.plan/marshal.json" ] && [ ! -f "$WT/.plan/marshal.json" ]; then
        cp "$MAIN/.plan/marshal.json" "$WT/.plan/marshal.json"
    fi
fi

COMMIT="$(git -C "$WT" rev-parse --short HEAD)"
mkdir -p "$OUT"
cat > "$OUT/session.env" <<ENV
export MAIN='$MAIN'
export WT='$WT'
export OUT='$OUT'
export COMMIT='$COMMIT'
export UI_AUDIT_CLIENT='$CLIENT'
export UI_AUDIT_KIND='$KIND'
export UI_AUDIT_MODE='$MODE'
export UI_AUDIT_BROWSER='$BROWSER'
export UI_AUDIT_NODE_MODULES='$NODE_MODULES'
export PM_MOCK_WEB_PORT='$MOCK_PORT'
export PM_WEB_PORT='$APP_PORT'
export DISABLE_TELEMETRY=1
ENV
trap - ERR

echo "worktree: $WT ($COMMIT)"
if [ "$BROWSER" = true ]; then
    echo "ports: mock $MOCK_PORT, app $APP_PORT"
else
    echo "ports: none (this run starts no web app)"
fi
echo "session: source '$OUT/session.env'"
