envelope_version=1
sender_type=plan
sender_id=rb-75-verify-web-final
epic=ui-improvements
kind=finding
created=2026-12-11T12:19:55Z
revision=2
amended=2026-12-11T13:28:43Z

# Finding: UX-V-13 — six UX proposals stay open

- Check: `UX-V-13` of `doc/claude_review/ux/verification.adoc` (PLAN-75, deliverable 1)
- Verified at: `d22ce1524e1eb580ba1bcf3d18d473efd265f80e`, 2026-12-11
- Verdict: `fail`

## Evidence

The check asks that every proposal of the UX folder be marked done or dropped with a reason. `doc/claude_review/ux/proposals.adoc`
holds 12 proposals: 6 `done` (UX-P-01, UX-P-02, UX-P-05, UX-P-09, UX-P-11, UX-P-12) and 6 `open`:

| Proposal | Title | Its own status reason |
|---|---|---|
| UX-P-03 | Four Page Templates | `OverviewView` and `OnboardingView` still import no template |
| UX-P-04 | One Primary Act per State | `UX-V-05` `not verified` (its danger-at-rest clause had no guard) |
| UX-P-06 | Decisions as Triage | `UX-V-08` `fail`: no digit shortcut |
| UX-P-07 | Start as a Wizard | `UX-V-10` `not verified`: Back on step 2 |
| UX-P-08 | One Error Pattern, One Loading Pattern | `UX-V-06` `fail`: `project_not_found` |
| UX-P-10 | Epic, Projects, Reports, Designer | `UX-V-11` `not verified`: the designer's jump to a finding's line |

An `open` proposal is neither done nor dropped, so the clause is contradicted and the check fails as written. The
2026-12-09 landing of PLAN-74 predicted exactly this verdict ("will read … and fail; that is a correct verdict, not a
defect of PLAN-75"). That landing listed two UX proposals open (UX-P-06, UX-P-08) among the twelve open across the four
folders; #807 (`69824b16`, 2026-12-10) flipped UX-P-03, UX-P-04, UX-P-07 and UX-P-10 from `done` to `open` when it
reconciled the proposal statuses with the verification records, so the UX file now carries six. The six above are the
ones open at this head.

The first clause (`The changed designs pass doc-review`) is `not verified`, not contradicted: `doc-review` lives in
`plan-marshall/plan-marshall-documentation`, and the cleanup of 2026-12-03 replaced it with validators only on the
operator's word. The AsciiDoc validator (`pm-documents:ref-asciidoc:asciidoc validate`) over `doc/design/web-app` reports
68 errors in 19 of 26 files; all 68 are the validator's page-header rules (`:toclevels:`, `:toc-title:`,
`:sectnums:`, `:source-highlighter:`), which the design documents do not carry by their own convention; it is not a
statement about the design text's quality. The contradicted proposal clause decides the verdict.

The full record is in `doc/claude_review/verification-results/verify-web-final.adoc` § The Checks (`UX-V-13`).

## Plans concerned

- UX-P-03: PLAN-43 (`web-page-templates`).
- UX-P-04: PLAN-47 (`web-actions-by-state`).
- UX-P-06: the decisions lens (PLAN-51 built it; the proposal names no plan of its own).
- UX-P-07: PLAN-53 (`web-start-wizard`).
- UX-P-08: PLAN-45 (`web-error-loading-pattern`).
- UX-P-10: PLAN-58 (epic), PLAN-59 (projects), PLAN-54 (reports) and PLAN-88 (designer).

PLAN-74 (`web-design-docs-closure`) landed with two of these open (UX-P-06, UX-P-08); #807 opened the other four.

Nothing was fixed here.
