envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T06:01:49Z

# Finding: `CLI-UX-V-02` fails its 80-column key clause in the plan view

**Check:** `CLI-UX-V-02` of `doc/claude_review/cli/ux/verification.adoc` — `?` shows a box with every binding of the
level and the row details and `Esc` closes it; the footer shows the keys by priority and `? more` when cut, cutting no
key in the middle; at 80 columns `a`, `Enter`, `Esc`, `?`, `q` stay.

**Verdict:** `fail` (the box, the close and the priority cut pass; the 80-column key clause does not).

**Evidence:** `TuiCapabilityIT.helpOverlayShowsAllKeys` passes for the overview, the plan view and the activity at 80
columns (every registry binding of the level, `Esc close`, the first `Esc` leaving no border), and
`footerHasNoResidue` and `TuiLayoutTest.footersAtEightyColumns` pass. `? more` appears exactly where a footer is cut
and never otherwise.

The 80-column key clause does not hold in the plan view: its footer leaves `q leave` out and ends `? more   ? help`,

```text
↑↓ move   Enter details   → open   Esc back   a actions   ? more   ? help
```

in `pm-operator/target/screens/15-cli-footer-and-help-overlay/plan-80-en.txt`, and the same line stands in
`PLAN-50/plan-view-80x24-en.txt` and `PLAN-246/plan-view-80x24-en.txt` (commit `d0823513`). `a`, `Enter`, `Esc` and
`?` stay; `q` does not.

**Why it is a defect and not a preference:** the design's footer priority puts `? help` and `q leave` in the same tier
before the level's jumps (`doc/design/terminal-client/15-overview.adoc:358-362`), so the width should drop `q` only
after `? help`, and the check names `q` among the keys that must stay.

**What the check does prove:** the overlay lists every binding of the level and the selected row's details, the first
`Esc` closes it without residue, and `? more` appears exactly when the footer is cut.

**Plan concerned:** PLAN-15 (`cli-footer-and-help-overlay`), which owns the footer and the help overlay.

**Nothing was fixed:** this plan verifies only.
