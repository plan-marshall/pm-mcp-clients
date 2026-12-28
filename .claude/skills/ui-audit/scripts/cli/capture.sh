#!/usr/bin/env bash
# Runs one capture set through the project's own harness (ScreenCaptureIT, on a real pseudo-terminal against the
# mock) and holds its results against the set: a line that was not written or failed is named, never passed over.
# The operator gate stays closed: this harness is the only way the audit drives pm-operator.
# Usage: capture.sh <set> [--native] [--workers N] [--resume]      needs the sourced session and $OUT/sets/<set>.txt
#   default: the JVM (-Dpm.it.jvm=true), because a native binary left in target/ would otherwise be used silently
#   --native: the native binary; the build must have made it (-Pnative), the script does not, and the run fails
#             without one instead of falling back to the JVM
# Output: $OUT/screens/<set>/ with <name>.txt, .attrs.txt, .stdout.txt, the step files and results.tsv
set -euo pipefail
[ -n "${OUT:-}" ] && [ -n "${WT:-}" ] && [ -n "${MAIN:-}" ] || { echo "BLOCKED: source the session.env that prepare.sh wrote." >&2; exit 1; }
SET="${1:?usage: capture.sh <set> [--native] [--workers N] [--resume]}"
shift
JVM="-Dpm.it.jvm=true"
BINARY="JVM"
RESUME=""
EXTRA=""
while [ $# -gt 0 ]; do
    case "$1" in
        --native) JVM="-Dpm.it.native.required=true"; BINARY="native" ;;
        --workers) EXTRA="$EXTRA -Dpm.screens.workers=${2:?--workers needs a number}"; shift ;;
        --resume) EXTRA="$EXTRA -Dpm.screens.resume=true"; RESUME=1 ;;
        *) echo "unknown option: $1" >&2; exit 2 ;;
    esac
    shift
done
SET_FILE="$OUT/sets/$SET.txt"
[ -f "$SET_FILE" ] || { echo "BLOCKED: no set $SET_FILE; write it with cli/sets.mjs." >&2; exit 1; }
# The files of a capture are <name>.<something>: a capture named like another one with a dot and more would write
# into the other's files (`a` with a second step and `a.02`), so such a set is not run. Nor is one with a name of
# other characters than the harness takes: it strips white space this check would not see.
CLASH="$(grep -Ev '^[[:space:]]*(#|$)' "$SET_FILE" | awk -F '|' '{ gsub(/^[ \t]+|[ \t]+$/, "", $1); names[NR] = $1; if ($1 !~ /^[A-Za-z0-9_-][A-Za-z0-9._-]*$/) { print "a name with other characters than letters, digits, . _ - in line " NR; exit } } END { for (i = 1; i <= NR; i++) for (j = 1; j <= NR; j++) if (i != j && index(names[j], names[i] ".") == 1) { print names[i] " and " names[j]; exit } }')"
[ -z "$CLASH" ] || { echo "BLOCKED: the capture names of $SET_FILE: $CLASH. Two names must not share their files (one being the other with a dot and more)." >&2; exit 1; }
SCREENS="$OUT/screens/$SET"
mkdir -p "$SCREENS"
case "$OUT" in *[[:space:]]*) echo "BLOCKED: the run folder has a space in its path, which the build arguments cannot carry: $OUT" >&2; exit 1 ;; esac
# A run that is not resumed starts with an empty folder: neither the results nor a screen or picture of an earlier
# run of this set can pass as this one's.
[ -n "$RESUME" ] || find "$SCREENS" -maxdepth 1 -type f -delete
# With --resume the earlier results stay, for the harness to read; it writes the file anew at its end, so one that
# is not newer than this mark is the earlier run's, and the build ended before the harness.
MARK="$SCREENS/.started"
# What an earlier run wrote is taken up only for the same lines, the same kind of binary and the same tree: its
# commit, the content of what is changed in it and of its files git does not know. A native binary is not built
# here, so one rebuilt from the same tree is not seen: after a rebuild, run without --resume.
KEY="$(cksum < "$SET_FILE") $BINARY $(git -C "$WT" rev-parse HEAD) $( { git -C "$WT" diff HEAD; cd "$WT" && git ls-files --others --exclude-standard -z | xargs -0 cksum; } 2>/dev/null | cksum)"
if [ -n "$RESUME" ] && [ -f "$SCREENS/results.tsv" ] && [ "$(cat "$SCREENS/.key" 2>/dev/null)" != "$KEY" ]; then
    echo "BLOCKED: --resume, but $SCREENS was written for another set file or binary; run without --resume." >&2
    exit 1
fi
printf '%s\n' "$KEY" > "$SCREENS/.key"
# A resumed run takes a capture again that was not written: what its earlier try left (a step's screen, a picture)
# goes first, so that nothing of a try that failed stands beside the new one.
if [ -n "$RESUME" ] && [ -f "$SCREENS/results.tsv" ]; then
    awk -F '\t' '$2 != "OK" { print $1 }' "$SCREENS/results.tsv" | while IFS= read -r NAME; do
        [ -n "$NAME" ] || continue
        # A file belongs to the capture with the longest name it begins with: `a.b.txt` is `a.b`'s, not `a`'s.
        find "$SCREENS" -maxdepth 1 -type f -name "$NAME.*" | while IFS= read -r FILE; do
            OWNER="$(awk -F '\t' -v file="$(basename "$FILE")" 'index(file, $1 ".") == 1 && length($1) > length(owner) { owner = $1 } END { print owner }' "$SCREENS/results.tsv")"
            if [ "$OWNER" = "$NAME" ]; then rm -f "$FILE"; fi
        done
    done
fi
: > "$MARK"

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
    # A long build answers "running" or "queued" with its job; wait for it in bounded steps. An answer that names
    # neither a running job nor an end means the build server lost it: stop instead of asking for ever.
    WAITS=0
    while [ -n "$JOB" ] && grep -Eq '^job_status: *(running|queued)' "$LOG"; do
        WAITS=$((WAITS + 1))
        [ "$WAITS" -le 60 ] || { echo "FAILED: job $JOB still not done after $WAITS waits; log: $LOG" >&2; exit 1; }
        python3 .plan/execute-script.py plan-marshall:build-server-client:build_server wait \
            --job-id "$JOB" --bound 540 > "$LOG" 2>&1 || true
    done
else
    (cd "$WT" && ./mvnw $GOALS > "$LOG" 2>&1) || true
fi

RESULTS="$SCREENS/results.tsv"
if [ ! -f "$RESULTS" ] || [ ! "$RESULTS" -nt "$MARK" ]; then
    echo "FAILED: the harness wrote no results; its log: $LOG" >&2
    tail -n 12 "$LOG" >&2
    exit 1
fi
WANTED="$(grep -Ev '^[[:space:]]*(#|$)' "$SET_FILE" | wc -l | tr -d ' ')"
EXPECT="$OUT/sets/$SET.expect.tsv"
[ -f "$EXPECT" ] || EXPECT=/dev/null
# A call that is meant to end with another exit code, and did, is a capture like any other: its screen is the
# refusal the row is there to show, and one that ended with 0 instead has failed. A row the list marks open is
# counted apart while it fails; when it is written after all, the mark is stale and said so.
SUMMARY="$(awk -F '\t' -v wanted="$WANTED" '
    FILENAME == ARGV[1] { kind[$1] = $2; what[$1] = $3; next }
    $2 == "OK" && kind[$1] == "refusal" { failed++; print "failed: " $1 ": a wrong call ended with 0" > "/dev/stderr"; next }
    kind[$1] == "refusal" && $4 ~ /exited with [1-9]/ { written++; refused++; next }
    $2 == "OK" && kind[$1] == "exit" { failed++; print "failed: " $1 ": ended with 0, its row expects " what[$1] > "/dev/stderr"; next }
    $2 == "OK" && kind[$1] == "open" { stale++; print "no longer open, take the mark out of the row list: " $1 > "/dev/stderr"; next }
    $2 == "OK" { written++; next }
    kind[$1] == "exit" && $4 ~ ("exited with " what[$1] " ") { written++; refused++; next }
    kind[$1] == "open" { open++; print "open in the row list: " $1 ": " $4 > "/dev/stderr"; next }
    { failed++; print "failed: " $1 ": " $4 > "/dev/stderr" }
    END { printf "%d of %d captures written (%d of them refusals with the exit code their row expects), %d open in the row list, %d written although marked open, %d failed", written, wanted, refused, open, stale, failed; exit (failed > 0 || stale > 0 || written + open != wanted) }
' "$EXPECT" "$RESULTS")" && RC=0 || RC=1
echo "$SET: $SUMMARY; in $SCREENS; binary: $BINARY"
# A piped call has no expectation in the set: how each one ended is shown, to be read against what the call should do.
if ls "$SCREENS"/*.exit.txt > /dev/null 2>&1; then
    echo "$SET: exit codes of the piped calls, not held against the row list (code: calls): $(cat "$SCREENS"/*.exit.txt | sort -n | uniq -c | awk '{ printf "%s%s: %s", sep, $2, $1; sep = ", " }')"
fi
exit "$RC"
