envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T06:02:00Z

# Finding: `CLI-CC-V-08` fails (expected) — PLAN-24 deliverable 4 has not landed

**Check:** `CLI-CC-V-08` of `doc/claude_review/cli/cross-cutting/verification.adoc`, as PLAN-24 rewrote it — ADR 003
exists, records the operator's decision ("sandbox first, no local proof of presence"), and `PM-SEC-3` and `L-1` state
it.

**Verdict:** `fail` — the expected fail the spec's Note of 2026-12-09 declares, not a defect of the plan's subject.

**Evidence:** the first clause holds. `doc/adr/003-operator-channel-sandbox-first.adoc` exists, is `Accepted`, dated
2026-12-09, and records the decision: the harness OS-level sandbox confines the operator channel where it is on and
configured, and no operator passphrase, session or proof of presence is planned.

The `PM-SEC-3` and `L-1` clause does not hold. Both documents live in `plan-marshall-documentation`, deliverable 4 of
PLAN-24, and `landings/PLAN-24.md` records that deliverable 4 is **NOT met** (its defect M1): `PM-SEC-3` still says a
user proof "is deferred (L-1)" and `L-1` still lists the passphrase and OS user presence as open items. The spec's Note
of 2026-12-09 states the same and requires this verdict.

**Plan concerned:** PLAN-24 (`cli-proof-of-presence-decision`), deliverable 4. Routed to Open Defect 21 of the epic and
re-run when deliverable 4 lands.

**Nothing was fixed:** this plan verifies only.
