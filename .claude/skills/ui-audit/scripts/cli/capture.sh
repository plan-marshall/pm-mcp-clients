#!/usr/bin/env bash
# Runs one capture set through the project's own harness (ScreenCaptureIT, on a real pseudo-terminal against the
# mock) and holds its results against the set: a line that was not written or failed is named, never passed over.
# The operator gate stays closed: this harness is the only way the audit drives pm-operator.
# Usage: capture.sh <set> [--native] [--workers N] [--resume]      needs the sourced session and $OUT/sets/<set>.txt
#   default: the JVM (-Dpm.it.jvm=true), because a native binary left in target/ would otherwise be used silently
#   --native: the native binary; the build must have made it (-Pnative), the script does not
# Output: $OUT/screens/<set>/ with <name>.txt, .attrs.txt, .stdout.txt, the step files and results.tsv
set -euo pipefail
[ -n "${OUT:-}" ] && [ -n "${WT:-}" ] && [ -n "${MAIN:-}" ] || { echo "BLOCKED: source the session.env that prepare.sh wrote." >&2; exit 1; }
SET="${1:?usage: capture.sh <set> [--native] [--workers N] [--resume]}"
shift
JVM="-Dpm.it.jvm=true"
EXTRA=""
while [ $# -gt 0 ]; do
    case "$1" in
        --native) JVM="" ;;
        --workers) EXTRA="$EXTRA -Dpm.screens.workers=$2"; shift ;;
        --resume) EXTRA="$EXTRA -Dpm.screens.resume=true" ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
    shift
done
SET_FILE="$OUT/sets/$SET.txt"
[ -f "$SET_FILE" ] || { echo "BLOCKED: no set $SET_FILE; write it with cli/sets.mjs." >&2; exit 1; }
SCREENS="$OUT/screens/$SET"
mkdir -p "$SCREENS"

GOALS="verify -pl pm-operator -am -Pintegration-tests -Dsurefire.failIfNoSpecifiedTests=false -Dtest=NoSuchTest"
GOALS="$GOALS -Dfailsafe.failIfNoSpecifiedTests=false -Dit.test=ScreenCaptureIT -Djacoco.skip=true $JVM"
GOALS="$GOALS -Dpm.screens=$SET -Dpm.screens.dir=$OUT/sets -Dpm.screens.out=$SCREENS -Dpm.screens.keepGoing=true$EXTRA"

LOG="$OUT/capture-$SET.log"
if [ -f "$MAIN/.plan/execute-script.py" ]; then
    # The machine's build server orders every build; a build started beside it takes no part in that order.
    cd "$MAIN"
    python3 .plan/execute-script.py plan-marshall:build-maven:maven run \
        --command-args "$GOALS" --project-dir "$WT" --timeout 3600 > "$LOG" 2>&1 || true
    JOB="$(sed -n 's/^job_id: *//p' "$LOG" | head -n1)"
    while [ -n "$JOB" ] && ! grep -Eq '^job_status: *(success|failure|timeout|killed|error)' "$LOG"; do
        python3 .plan/execute-script.py plan-marshall:build-server-client:build_server wait \
            --job-id "$JOB" --bound 540 > "$LOG" 2>&1 || true
    done
else
    (cd "$WT" && ./mvnw $GOALS > "$LOG" 2>&1) || true
fi

RESULTS="$SCREENS/results.tsv"
if [ ! -f "$RESULTS" ]; then
    echo "FAILED: the harness wrote no results; its log: $LOG" >&2
    tail -n 12 "$LOG" >&2
    exit 1
fi
WANTED="$(grep -Ev '^[[:space:]]*(#|$)' "$SET_FILE" | wc -l | tr -d ' ')"
WRITTEN="$(awk -F '\t' '$2 == "OK"' "$RESULTS" | wc -l | tr -d ' ')"
awk -F '\t' '$2 != "OK" { print "failed: " $1 ": " $4 }' "$RESULTS"
echo "$SET: $WRITTEN of $WANTED captures written to $SCREENS; binary: $([ -n "$JVM" ] && echo JVM || echo native)"
[ "$WRITTEN" = "$WANTED" ]
