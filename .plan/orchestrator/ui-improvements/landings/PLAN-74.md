# Landing Analysis: PLAN-74 — web-design-docs-closure (shipped with residue; D2 met, D1/D3/D4 moot or met earlier; 1 moderate, 3 minors)

epic: ui-improvements
workstream: WS-03
pr: #797 (merged 2026-12-09, merge commit `df86238a`; #792 closed unmerged after CodeRabbit quota refusals, same branch)

> Landing record of the lane run `rb-74-web-design-docs-closure` (message `rb-74-web-design-docs-closure-001.md`, created 2026-12-09T23:51:24Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Facts: `deliverables_done=3` of 4, `self-review:clear` after three rounds (round 1: 11 findings, all fixed), CodeRabbit reviewed once (24 findings, all handled in `4461d95c` and `64cd7c89`), Sourcery clean each time, `unresolved_review_threads=0`, `sonar_open_new_issues=unknown` (every changed file is under `doc/`; CI skipped `build` and `sonar-build`: the one non-blocking `undecidable` the spec names, never recorded as 0), `cleanup_owed=false`. One read-only leaf read the merge diff and the files on main (no build: "met" is by reading); the report is a lead and was re-read.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 web-app design | not applicable (the spec's 2026-11-06 amendment drops it) | `doc/design/web-app/README.adoc` links `components.adoc`, `view-density-and-filtering.adoc`, `interaction-affordances.adoc` |
| D2 proposal status | met on the proposals; partly on the document statuses | the four `proposals.adoc` hold 43 `[#..-P-nn]` anchors and exactly 43 `Status::` lines (31 `done`, 12 `open`: UX-P-06, UX-P-08, VD-P-05, CC-P-01/03/07/08/09, UC-P-01/03/04/06; two further `Status:: DRAFT` lines at `use-cases/proposals.adoc:207,241` sit inside quoted source blocks); 25 FINAL and 26 AGREED design documents hold, every AGREED file is named in `web-app/README.adoc:507`; `harness-icons.adoc` has no `Status:` line (pre-existing) |
| D3 design leftovers (PLAN-102) | met on main by PLAN-108 (#362) | `components.adoc` holds no `PLAN-` at all; verified |
| D4 shared ages | met on main by PLAN-108 | the age rows are at `texts-and-languages.adoc:227,252`; the grep hits (`paired-devices.adoc:24`, `project-explorer.adoc:76`) are rule forms |

No overlap with the running PLAN-251 or PLAN-63 (nothing outside `doc/design/{shared,web-app}` and the four `proposals.adoc`).

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | minor | `web-app/README.adoc` closure section, PR body | says "Eighteen more keep AGREED"; the list names 19 (11 shared, 8 web-app); with the seven known the 26 AGREED hold |
| D-2 | moderate | `web-app/onboarding-steps-4-7.adoc:80-107`, `onboarding-texts.adoc:80-83`, `machine-settings.adoc:73-77` | three FINAL documents describe the speech role (`transcribe_browser` consent kinds, "the D4 voice package adds them", speech consent withdrawal linking `consents.adoc#speech`) that nothing implements (no `roles.speech` key in `onboarding.en.properties`); CodeRabbit's correction reached only `shared/consents.adoc`; set the three back to AGREED or name the dependency in the closure text |
| D-3 | minor | `web-app/README.adoc:507` | links `../README.adoc#conventions`; `design/README.adoc:14` is `== Conventions` without an explicit anchor, the default id is `_conventions`; the fragment does not resolve |
| D-4 | residue | `navigation.adoc:393-411`, `components-chat`, `chat`, `machine-settings`, `interaction-affordances`, `needs-and-find`, `plan-view-interaction`, `brand-mark-mascot`, one terminal-client transcript | eight design files plus one transcript still carry `PLAN-nn` ids, against the design README's no-plan-ids rule; the PR removed only the two on the `/settings` row |

Report claims that did not hold or were understated: "eighteen" is nineteen (D-1); the `|Key |English |German` residue is not nine documents but those nine plus fifteen `shared/` and about ten `terminal-client/` documents (ADR 002 bounds the conversion); "25 FINAL" is accurate but not all 25 are complete (D-2). Confirmed as stated: `components.adoc:161` (IconButton label "from 768 px up (and that goes)", `IconButton.svelte` has no such label) and `:194` (`RowMenu` "today skips a disabled entry"; it now delegates to `ActMenu` with `disabled`/`disabledReason`) are stale; `verify-web-work-views.adoc:224,393` still record UX-V-04 as `fail` at `b818009e` while the new `Status::` lines of UX-P-03 and VD-P-04 cite PLAN-249's green page-width guard; `review-gate` counted 0 body findings in a review that carried 24 (it does not read CodeRabbit's `<details>` counts); the seven-phase gap (UC-V-06, CC-V-02), `needs-and-find`, `VoiceInput` and the vocabulary lint stay open.

Process: the run asked three operator questions (all answered through the tool); shell `ls`/`wc`/`test` use is a rule break the run admits; the routed gate hit the daemon's bounded wait and six builds ran in-process; CodeRabbit was quota-refused five times and the PR was reopened as #797 by the quota policy.

## Routing

- D-1, D-3 and the stale `components.adoc` sentences: one small documents fix. D-2: the same fix (set the three documents to AGREED) or the voice package. D-4 and the `Key/English/German` conversion: residue, no owner. UX-V-04: a re-run by PLAN-75 (it runs `UX-V-13`, which fails on the 12 `open` proposals by design).
- **PLAN-75 impact:** its dependency on PLAN-74 is met. `UX-V-13` ("every proposal done or dropped") will read the 12 `open` lines and fail; that is a correct verdict, not a defect of PLAN-75.

## Reconciliation actions

- Queue row PLAN-74 `shipped` (#797), landing set, pair and message archived. `epic.md`: Decisions entry; Open Defect 25 (PLAN-74 residue, no owner).

## Follow-Ups

None staged (the operator words every staging). Candidate: one documents-only plan for D-1, D-2, D-3, the stale `components.adoc` sentences and the nine-plus plan ids of D-4.
