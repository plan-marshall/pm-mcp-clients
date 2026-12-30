envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:54:44Z

# Addendum to TC-4 and TC-7 (claude-terminal-review-004, -007): corrections from the review of PR #847

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` as merged (the review of pull request #847).

**TC-4, the overview.**
- The need groups hold the 13 values of `NeedsOperatorKind`; `completion_review` and `overdue` are not kinds of the
  contract and were removed from the groups and the act table. `overdue` joins _Unblock_ (verb _Check_ / _Nachsehen_) only
  when the contract gains it (TE-131, shared root R4, in TC-6).
- What `Enter` runs on a need is the command `OverviewFormatting.needsItemCommand` already derives
  (`04-console.adoc#pushed`), with its fallbacks for an item that names no plan, no epic or no link; the act table of the
  document states it per kind. Deliverable 2's key tests assert that command.
- **Open, not decided by the operator: a band longer than the screen** (for example twenty running plans at 80×24): the
  row limit per band, a `N more` row, the heading and count kept visible, and how the rest is reached. The plan asks the
  operator before it builds the bands (Deliverable 1).

**TC-7, the decision.** For a decision that cannot be undone the recommendation stays hidden as today: the prompt offers
`?r` (named in the prompt, TE-155), and the marker, the reason and the argument against it appear only after `?r`.
