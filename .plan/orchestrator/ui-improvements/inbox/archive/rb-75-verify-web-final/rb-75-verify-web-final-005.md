envelope_version=1
sender_type=plan
sender_id=rb-75-verify-web-final
epic=ui-improvements
kind=landing
created=2026-12-11T14:56:01Z

```landing-facts
schema=landing-facts/1
plan_id=rb-75-verify-web-final
epic=ui-improvements
pr=#818
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

# PLAN-75 — Verify the Web App as a Product

PR #818 merged as `be4fc46009d2c2706a5c9ed00d7a658f87416170`; branch and worktree removed, `main` pulled to the merge
commit. Verified at `d22ce1524e1eb580ba1bcf3d18d473efd265f80e`.

## Deliverables

The record is `doc/claude_review/verification-results/verify-web-final.adoc`.

### D1 — Run the checks (all eight Done-whens met; order `none` on every row)

- **`CC-V-01 (failing mode)` — `fail`.** No `text-guard-baseline.json` exists and the guard holds no baseline
  comparison; the `theme-readability` project read all 24 declared views in `de` and `en` with `0 - none` each (197
  tests, `BUILD SUCCESS`, `.plan/temp/e2e-theme-readability.log`). Report mode cannot list `CC-F-05`: the rule set is
  `raw-enum, state-id, placeholder, iso-time, emoji, foreign-word`.
- **`VD-V-06` — `fail`.** Walk of 13 of the 24 declared views, `en`-light at 1440: the work-list column title is styled
  uppercase on the plan and epic pages; the shell and several views draw `button` elements outside
  `Button`/`IconButton`; `/system` draws two visible primaries ("Upgrade…", "Review…"). Danger background at rest:
  none. Screenshots `vd-v-06-system-en-light-1440.png`, `vd-v-07-plan-en-light-1440.png`,
  `vd-v-07-inbox-en-light-1440.png`.
- **`VD-V-07` — `not verified`.** `pm-web-e2e/tests/visual.spec.js` is absent and no baseline exists; the Standing
  Constraints forbid a test change. By-eye captures were taken instead.
- **`VD-V-08` — `fail`.** 70 page-width measurements (14 routes × 320/390/768/1280/1920): `/designer` at 768 px
  overflows by 16 px (`scrollWidth` 769, `clientWidth` 753; `button.segmented-control__option`).
  `vd-v-08-designer-en-light-768.png`.
- **`VD-V-09` — `pass`.** `src/styles/stylelint.test.ts` (33 tests in the gate): raw hex in a component style block
  (`fixture.svelte`, `color-no-hex`) and a v1 token name; the one ignore is `src/styles/tokens.css`.
- **`VD-V-10` — `not verified`.** The operator answered "Yes — I would pay" on all four screens; no second person and
  no reasons, the two clauses the check names. Captures under `.plan/temp/screens/verified/`.
- **`UX-V-13` — `fail`.** 6 of the 12 UX proposals are `open` (UX-P-03/04/06/07/08/10); the `doc-review` clause is
  `not verified` (replaced by the AsciiDoc validator only on the operator's word).
- **`UX targets T1-T5` — `not verified`.** No second person was available; no task was re-measured.

### D2 — Record the result (met)

The file exists, lists the eight checks with verdict, evidence and note, the commit, the date and the environment; it
passes the AsciiDoc validator (compliant, 0 errors, 0 warnings;
`.plan/temp/rb-75-verify-web-final/asciidoc-record-validate.log`). Two matrix claims moved where a check proves a change:
the cross-cutting text-guard cause and the visual-design danger-at-rest row.

### D3 — Route what failed (met)

Four `finding` messages filed to the `ui-improvements` inbox, one per `fail` verdict:
`rb-75-verify-web-final-001` (`CC-V-01`), `-002` (`VD-V-06`), `-003` (`VD-V-08`), `-004` (`UX-V-13`); 4 = 4. `-001`,
`-002` and `-004` carry amendments (revision 1/2/2) correcting a stale note, the proposal ids and the PLAN-74 history.

## Personas and skills

- D1 and D3: `plan-marshall:persona-auditor`. D2: `plan-marshall:persona-documenter` with
  `pm-documents:ref-asciidoc`. `persona-code-reviewer` for the three self-review rounds and the PR-comment triage. No
  domain skill was added; no skill the spec named was dropped.

## Hypotheses

No `HYPOTHESIS` line stands in the spec. The `OBSERVED` claim (the checks are stated in the verification documents) is
**corroborated** at `cross-cutting/verification.adoc:12`, `visual-design/verification.adoc:47-74` and
`ux/verification.adoc:131`. The verify-first claim is **confirmed**: PLAN-72 (#759), PLAN-73 (#757), PLAN-74 (#797),
PLAN-76 and PLAN-226 (#764) all landed.

## Findings

- **Self-review round 1** (11): F1 refuted as a false positive — the four findings were filed in the ledger worktree's
  inbox, outside the tree the reviewer searched; F2 fixed (the cross-cutting note no longer claims a `pass` for a
  `fail`); F3 fixed (`VD-V-10` regraded `not verified` for the missing second person and reasons); F4–F10 fixed (the
  6178/219 s attribution, the gate at the head, "three" clauses, screenshot arm/names, all eleven unreached views, all 68
  validator errors, the UX history); F11 kept (VD-V-09's pass rests on the file-agnostic rule, stated in the row).
- **Self-review round 2**: the proposal ids corrected (`CC-P-09` for the text guard, `CC-P-07` for the uppercase
  clause) in the record and in `-001`/`-002`; the eye-review screen set stated one way; the PLAN-74 history corrected;
  cited-evidence nits fixed.
- **Self-review round 3 (the limit)**: nothing blocking. Three prose items stay open in the merged record (see
  Residue); the progress line and the validator logs were fixed inside the run. `self-review: budget-exhausted`.
- **CodeRabbit** (2 inline, both fixed in `dd90877a`, threads replied and resolved): the text guard fails on the
  violations it reports (chip/badge exclusions named); the lint's one ignore is `src/styles/tokens.css`.
- **Sourcery**: clean, twice.

## Reviewers

| Reviewer | Required | Outcome | Head reviewed | History |
|---|---|---|---|---|
| coderabbit | yes (quota-limited, `review_complete_after_handling`) | reviewed, 2 minor inline findings, both handled | `969eca4a` (marker `kind=reviewed` names it) | triggered 13:59Z; reviewed 14:03Z; findings fixed in `dd90877a` (14:08Z); both threads replied and resolved; quota exhausted (`0 included reviews remain`), so no re-trigger on the documentation-only later head |
| sourcery | no | reviewed clean | `969eca4a` | triggered 13:59Z, reviewed 13:59Z and 13:59Z; "changes look great" |

`review-gate` on the merge head: `unresolved_review_threads: 0`, `review_body_findings_total: 0`,
`review_body_findings_handled: 0`, `merge_allowed: true`, `all_handled`.

## Operator questions

1. "Shall I guide you through VD-V-10 and T1–T5 now?" — options run now / defer. **Selected: "Run them now
   (Recommended)".**
2. "Is a second person available for T1–T5?" — options yes / no / operator alone. **Selected: "No second person".**
3. VD-V-10 screens 1–3 (one call): **"Yes — I would pay"** on each; no free-text reasons.
4. VD-V-10 screen 4 (pairing): **"Yes — I would pay"**; no reasons.
5. "The gate job at 969eca4a is hung … how should I proceed?" — options merge on the previous head's green gate / stop
   and re-run once / keep waiting / stop unmerged. **Selected: "Merge on the previous head's green gate".**
6. "The Sonar read is undecidable … how should I proceed?" — options merge with the read undecidable / stop unmerged.
   **Selected: "Merge with the Sonar read undecidable".**

## Rule check

- `guard: none on this harness (unenforced)` — no guard log exists; nothing was enforced and nothing is claimed as kept.
- The spec read: `spec_source: ledger_worktree`, no `spec_differ` marker. `executor-skew`: `match` (0.1.2266 both).
- Shell file operations the run issued (self-reported; the guard recorded nothing): `ls`, `grep`, `tail`, `wc`, `head`
  over plans, landings, source files and logs; `mkdir` for `.plan/temp/rb-75-verify-web-final` and
  `.plan/temp/screens/verified`; `mv` of the screenshots into `verified/`; `date`, `ps`, `lsof`; and redirects that
  wrote the e2e log, the two validator logs and the build log. The `ls`/`grep`/`tail`/`wc`/`head` uses break the Shell
  rule (files read and searched with the shell instead of the file tools).
- No restart of the run, no killed sub-agent; one immediate retry of a `subagent` call whose `agent` argument was
  missing (no work was lost).
- Sessions: three self-review sub-agents, each report-only; the review gate ran in-process on the merge head.

## Build server

- Setup preflight: `ready`.
- Every build was routed: `mechanism=daemon_longpoll` for the gate runs at `a323da75` (219 s), `d0643e16` (152 s) and
  the split re-run at the final head (153 s); `in_process` 0.
- The bound expiry and the hang: the first gate job at the final head returned `timeout` at 1198 s (2777 surefire tests
  green at the kill); the next one hung in the pm-mock-runtime surefire fork after its last test class (no output for
  21 minutes, still `running` at 1255 s). The operator selected to proceed on the `d0643e16` green gate; the
  documentation-only delta since then was stated. The gate green at `d0643e16`: `status: success`, `exit_code: 0`, 6178
  tests by the seam, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-11-130405.log` (`BUILD
  SUCCESS`, `Test Files 206 passed (206)`, `Tests 4271 passed (4271)`, `stylelint.test.ts (33 tests)`).
- No `runtime_stamp_reason`; `plugin_version` resolves as `unknown`.

## Residue

- **Self-review round 3, open in the merged record (prose, no verdict touched):** (1) the `VD-V-08` note says
  `mobile.spec.js` covers 320 and 375 px only — it also sweeps the routes at 390 px, so the uncovered widths are 768,
  1280 and 1920; (2) the builds note still says "the PR body names the run at the final head", while the green run is
  at `d0643e16` and the later heads carry the operator's decision; (3) the chip exclusion says "chip or badge" where
  `textGuard.js:91` also skips a `tag`. A small document fix owns them.
- **The gate on the exact merge head.** `d0643e16` is green; `969eca4a` hung and `dd90877a` (documentation only) has no
  gate run. The operator selected to proceed on the previous head's green gate.
- **Sonar.** The read is `undecidable` (`analysis_revision_unavailable`): CI skips `sonar-build` for a
  documentation-only change, so no PR analysis exists. The operator selected to merge with the read undecidable;
  `sonar_open_new_issues=unknown`, never 0.
- **The build-server hang** (pm-mock-runtime surefire fork not exiting after `ChatReplyEvents`, twice, at the daemon)
  belongs to the build-server owner.
- **`VD-V-06` measured 13 of 24 declared views.** The verdict does not depend on the other eleven; a later plan that
  writes the e2e guard the check names would cover them.
- **The four findings** are queued for the epic drain: `CC-V-01`, `VD-V-06`, `VD-V-08`, `UX-V-13`.
