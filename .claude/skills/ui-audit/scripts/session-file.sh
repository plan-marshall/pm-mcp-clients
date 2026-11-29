# Sourced by legacy-scan.sh and finish.sh: resolves the session file of THIS audit, never a guessed one.
# Order: the argument, else $OUT/session.env of the sourced session. No argument and no session is an error.
resolve_session_file() {
    local candidate="${1:-}"
    if [ -z "$candidate" ] && [ -n "${OUT:-}" ]; then
        candidate="$OUT/session.env"
    fi
    if [ -z "$candidate" ] || [ ! -f "$candidate" ]; then
        echo "BLOCKED: name the session file (argument, or source it first so \$OUT is set); never guessed." >&2
        return 1
    fi
    printf '%s' "$candidate"
}

require_lsof() {
    if ! command -v lsof >/dev/null 2>&1; then
        echo "BLOCKED: lsof is not available, so a port cannot be checked; never assume it is free." >&2
        exit 1
    fi
}

# Exit 0 when nothing listens on the port. lsof exits 1 for "no match", which is the free case.
port_free() {
    local out
    out="$(lsof -nP -iTCP:"$1" -sTCP:LISTEN -t 2>/dev/null)" || true
    [ -z "$out" ]
}
