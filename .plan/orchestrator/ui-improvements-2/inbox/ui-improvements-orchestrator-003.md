envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-orchestrator
epic=ui-improvements-2
kind=finding
created=2026-12-13T13:22:10Z

# Finding cluster: two record leftovers of PLAN-261

Source: landing analysis of PLAN-261 (#827, `41ae8ba3`) of the closing epic `ui-improvements`, `landings/PLAN-261.md` there. Both points are leads, read by one read-only leaf.

**Findings.**
1. **Stale "baseline" text (info, lead).** `doc/claude_review/cross-cutting/plan.adoc:17-20,53-55` still names `text-guard-baseline.json` and "the baseline", a file that does not exist. The spec's phrase "no sentence says baseline for a file that does not exist" holds for the files D1.3 named, not repo-wide.
2. **The plan-level footer is defined twice (info, lead).** The registry (`TuiKeyRegistry.java:660-669`, no HELP cell at the plan level) and `PlanViewLevel.java:221` (adds `? help`) each define the plan level's footer; `doc/design/terminal-client/15-overview.adoc:363-375` documents both, correctly and densely. One definition would remove the paragraph.

**Proposed handling.** Neither is a plan of its own: fold the first into the next documentation plan that touches `doc/claude_review/cross-cutting/`, and the second into the next plan that changes the terminal's footer.

**Expected surface** (read at `41ae8ba3`):
- `doc/claude_review/cross-cutting/plan.adoc`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- `doc/design/terminal-client/15-overview.adoc`

**Decision owner.** None.
