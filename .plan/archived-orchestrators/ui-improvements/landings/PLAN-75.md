# Landing Analysis: PLAN-75 — verify the web app as a product

epic: ui-improvements
workstream: WS-03
pr: #818 (merge commit `be4fc46009d2c2706a5c9ed00d7a658f87416170`, on `main`)

> Landing record for one shipped verification plan. Written by the `analyze` verb from the lane's inbox messages
> `rb-75-verify-web-final-005.md` (the landing) and `-001` to `-004` (one finding per `fail` verdict), all leads, not
> facts, corroborated against git, the pull request read through the CI abstraction and a read-only three-layer leaf.
> Read 2026-12-11. No build, no test run, no browser, no validator run: what only a run could show is `not shown by reading`.
> The plan fixes nothing by design; its product is a record of eight verdicts.

## Deliverable Fidelity vs Spec

Documents only, 3 deliverables, evidence order `none` throughout. `git show --stat be4fc460` lists **3 files, 268
insertions, 1 deletion**, all under `doc/claude_review/` (PR #818: 3 files, +268 −1; the same): the new record
`verification-results/verify-web-final.adoc` (259 lines) and edits to `cross-cutting/analysis.adoc` and
`visual-design/analysis.adoc`. The facts block says `deliverables_done=3` of 3.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 run the checks (eight Done-whens: a verdict with evidence each) | shipped-as-specified in letter, two verdicts rest on a narrowed or inferred run | the record holds eight rows: one `pass` (`VD-V-09`), four `fail` (`CC-V-01`, `VD-V-06`, `VD-V-08`, `UX-V-13`), three `not verified` (`VD-V-07`, `VD-V-10`, `UX targets T1-T5`), under a stated counting rule (`:19-23`): a check is `pass` only when every clause is verified. "All eight met" holds only in the sense that each row carries a verdict and evidence; two of the eight say the evidence was not available. |
| D2 record the result | shipped-as-specified, three prose residues open | the record exists with the commit verified (`d22ce152`), the date and the environment; its header carries the attributes the validator asks for (`:toc: left`, `:toclevels: 3`, `:toc-title:`, `:sectnums:`, `:source-highlighter:`); two matrix claims moved. The validator result (compliant, 0 errors, 0 warnings) is `not shown by reading`. |
| D3 route what failed | shipped-as-specified | four `finding` messages for four `fail` verdicts (4 = 4), `-001` to `-004`; each amended (revisions 1, 2, 2) to correct a note, proposal ids and the PLAN-74 history. |

The unmet parts are the operator's, as the spec's Standing Constraints say they may be: `VD-V-10` (the eye review: one
operator, four screens, "Yes — I would pay" each, no second person, no reasons), the UX targets `T1`-`T5` (no second
person) and `VD-V-07` (no `visual.spec.js`, and the same constraints forbid creating one).

## Three-Layer Analysis

Read by one read-only leaf (`execution-context-level-3`, resolved on the `orchestrator.analyze` surface, 31 findings, 7
conformance rows). This landing's layer 3 asks whether each `fail` verdict is true of the product, so the orchestrator
re-read those points in the code at `be4fc460` (equal to `d22ce152` for every non-document path): `textGuard.js:34-44,
89-92,174-188`, the `WorkListColumn.svelte` title rule (`:352-362`), `SystemView.svelte:756-760,783-792,930-950`,
`NavRail.svelte:111-115`, `SegmentedControl.svelte:80-118`, the `<button>` lines of `Chip.svelte`, `Tabs.svelte`,
`Toggle.svelte`, `BottomBar.svelte`, `PlanView.svelte` and `ProcessDesigner.svelte`, `components.adoc:26,45`, the record
(`:1-8,17-24,84-88,114-118,139-156,191-195`), the diff of the two analysis files, `mobile.spec.js:12-15,129-132,178-181`,
`ux/proposals.adoc` (the six `open` status lines), the absence of a template import in `OverviewView`/`OnboardingView`, the
absence of any digit key in `DecisionView`, the `:sectnums:` count over `doc/design/web-app` (9 of 26 files) and the 3-file
diff. Every one held. Not re-read, kept as the leaf's reading: `stylelint.config.js` and `stylelint.test.ts` (the `pass`),
`CodeField.svelte:179`, the `ProcessDesigner` intake layout, the `mobile.spec.js` `390 px` loop beyond its title, the
seven sibling records' headers.

- **Dispatch:** one read-only leaf per landing — reason: every full ship is read on three layers by its own leaf, so one
  landing's read shares no context with another's.
- **Verdict:** layer 1 findings — 1 info confirmation of the checks, 4 minor, none persisted; layer 2 findings — 7 minor
  (none major, none blocker); layer 3 findings — 1 major (a check-wording fault), 6 minor, 2 info; 4 verdicts confirmed true
  of the product, 1 confirmed in substance only (`VD-V-08`, plausible by reading).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | the eight checks exist in the verification documents and ask what the spec lists | checked | confirms | `cross-cutting/verification.adoc:12`, `visual-design/verification.adoc:47,53,59,64,69`, `ux/verification.adoc:8-50,131` (the spec's anchors 41/47/53/58/63 are stale by 0 to 6 lines, which the spec itself says) |
| L1-2 | Standing Constraint "no change to tests" beside `visual.spec.js` created and `mobile.spec.js` extended | checked | refutes | spec `:62` against Expected Surface `:80-81` and the checks' `How` columns (`VD-V-07` `visual-design/verification.adoc:53-57`, `VD-V-08` `:59-63`): `VD-V-07`'s mechanical arm is unmeetable by design, `VD-V-08` meetable only by a browser measurement; the spec's own cleanup note names the conflict (`:24`) and the body never settles it |
| L1-3 | `VD-V-10` and `T1-T5`: the 2026-12-05 decision says the lane "records each answer as the check's result" against a check that names the operator and a second person, with reasons | checked | refutes | spec `:19` against `visual-design/verification.adoc:69-74` and Standing Constraint `:64`; the record resolved it toward the check text (`not verified`) |
| L1-4 | "run as written" in both locales, both themes, 1440 and 390 px, never narrowed (`:31`, `:63`) against `VD-V-06` walked in `en` light at 1440 over 13 of 24 views | checked | refutes | record `:116,219-224`; a narrowed run can support a `fail` (one contradicted clause decides) and can never support a `pass` |
| L1-5 | `CC-V-01` premises: "the baseline holds 21 entries", report mode, "-Pintegration-tests" | checked | refutes | no baseline file exists at `d22ce152` so the "baseline is empty" clause is vacuous, `textGuard.js` has no report-mode switch (it always collects and the spec asserts), and the check's `How` still names `-Pintegration-tests` |
| L1-6 | verify-first: PLAN-72, 73, 74, 76 and 226 landed | checked | confirms | `#759`, `#757`, `#797`, `#243`, `#764` are all in the history of `d22ce152` |

Also: the spec's `## Hand-Off Command` names the plan lifecycle (`/plan-marshall task=…`) while the row's `lane` is
`runbook` and the emit used the runbook form, as `next` does for a runbook row; no harm, the spec text is stale.

No finding names a labelled claim of the spec's `## Claim Labels` section that carries a verdict: the `OBSERVED` claim
(the checks are stated in the verification documents) is confirmed by L1-1 and is already `corroborated`; the second claim
is already `contradicted` and rescoped; the verify-first clause is `unverifiable` and L1-6 confirms its content. **No
verdict is persisted** by `corpus set-verdict` (a settled `corroborated` is not re-stamped, and the spec leaves the live
queue with this landing).

**Layer 1 verdict:** findings — 4 minor (spec authoring faults, none changes what was built), 2 confirmations

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | the eight rows of `verify-web-final.adoc` § The Checks | not applicable (a verification plan changes no test); the cited runs live under `.plan/` and are `not shown by reading` | `VD-V-06` narrowed to 13 of 24 views | checked |
| D2 | the record, `cross-cutting/analysis.adoc`, `visual-design/analysis.adoc` | the validator, not run | the three prose residues the narrative admits are all still open | checked |
| D3 | the four messages | `4 = 4` | none | checked |

- **L2-1 (minor)** residue (1) is still open in the merged record: the `VD-V-08` note (`verify-web-final.adoc:141`) says
  `mobile.spec.js` covers "320 and 375 px only"; `mobile.spec.js:12-15` has those two phones but `:129-132,178-181` also
  sweeps every route at 390 px, so the uncovered widths are 768, 1280 and 1920. Finding `-003` repeats it; the verdict is
  untouched.
- **L2-2 (minor)** residue (2) is still open (`:86`): "The PR body names the run at the final head" sends a reader to text
  outside the record, and the record's own gate run is at `a323da75`, not green on the merge head. The delta since the gated
  head is documents only (`d0643e16..969eca4a..be4fc460` touch the record and `cross-cutting/analysis.adoc`), so the sentence
  overstates what the record shows, not what is true.
- **L2-3 (minor)** residue (3) is still open and sits twice, in the record (`:193`) and in `cross-cutting/analysis.adoc`:
  "raw enums and state ids inside a chip or badge are skipped"; `textGuard.js:91` (`CHIP_CLASS = /^(badge|chip|tag)(-|--|$)/`)
  also skips a `tag`, and `isChipOrCode` (`:176-187`) skips `code`, `pre`, `kbd`, `samp` and `data-dsl-token` ancestors and
  any container whose class matches (a `tag-list` or `chip-row` silences a whole subtree). The sentence "fails on any
  violation it reports" is true; the exclusion list is incomplete.
- **L2-4 (minor)** the `visual-design/analysis.adoc` edit says the danger background at rest "is gone on the thirteen of the
  24 declared views the walk reached", but the row it answers names the devices page and the project onboarding; the devices
  list sits behind the `access` tab of `SettingsView` (six tabs), and the walk reached `/settings` (the first tab) and
  `/settings?tab=browser` only. The claim is stronger than the walk; by reading, the revoke acts are behind the overflow
  menu, so it is probably true and was not shown. The same bounding gap sits in the `VD-V-06` row's "none on any of the
  thirteen views".
- **L2-5 (minor)** `VD-V-09 pass` rests on one inferred clause: the check says "a raw hex or an old token in a `.svelte`
  file"; the hex fixture is a `.svelte` file and the v1-token fixtures are `.css`; the pair is inferred from the rules being
  file-agnostic (`postcss-html` only changes the syntax). The record says so (`:151`) and the inference is sound; under its
  own counting rule it is the weakest `pass`.
- **L2-6 (minor)** finding `-002` labels `segmented-control__option`, `chip`, `tabs__tab`, `toggle` and `palette__name` as
  "view-local raw buttons"; they are the internal buttons of vocabulary components under `src/lib/components` (see L3-3).
- **L2-7 (minor)** finding `-004` and the record say the design documents "do not carry by their own convention" the
  page-header attributes the validator asks for; there is no single convention (see L3-9). The record's conclusion ("not a
  statement about the design text") stands, its reason does not.

The Done-when "passes `doc-review`" was read as the AsciiDoc validator on the operator's word of 2026-11-28/12-03; the
three changed files carry the same header as the seven sibling records. `Raw evidence` (197 theme-readability tests in 5.0
minutes, 24 views x 2 locales `0 - none`, the 6178 and 4271 test counts, 70 width measurements with 69 zeros, the screenshots,
the operator's four answers) lives under `.plan/` and cannot be re-read: `not shown by reading`.

**Layer 2 verdict:** findings — 7 minor (none major, none blocker); not shown by reading — 2

### Layer 3 — Correct

Whether each `fail` verdict is TRUE of the product at `d22ce152`:

| Check | Verdict | File:line | Reading |
|-------|---------|-----------|---------|
| `CC-V-01` fail | true | `textGuard.js:36-43` (rules `raw-enum`, `state-id`, `placeholder`, `iso-time`, `emoji`, `foreign-word`); `findings.adoc:53-82` | no rule targets repeated or broken strings (`CC-F-05`), so report mode cannot list it; the header comment at `:29` is about the theme glyphs. The failing mode is met (no baseline file; `assertNoGuardViolations` fails on any violation, `theme-readability.spec.js:48-59`). It is a missing rule and a repeat of the open proposal `CC-P-09` (`cross-cutting/proposals.adoc:121`), not a new defect |
| `VD-V-06` uppercase | true | `WorkListColumn.svelte:283,354-361` | `h2.work-list-column__title` is `text-transform: uppercase`, drawn by `PlanView.svelte:2207` and `EpicView.svelte:898`; a further instance sits outside the walk at `CodeField.svelte:179` (the pairing view). Owned by `CC-P-07` |
| `VD-V-06` one primary | true in code | `SystemView.svelte:758,785-791,932-950` | the upgrade panel's `Button variant="primary"` (shown while an upgrade is offered, idle and not draining) and the cleanup banner's `Button variant="primary"` (shown while anything is due) have independent conditions with no mutual exclusion; that the `running-work` mock triggers both is `not shown by reading` |
| `VD-V-06` raw buttons | split | see L3-3 and L3-4 | true of the shell and of views; overbroad as worded for the vocabulary components |
| `VD-V-08` fail | plausible by reading | `SegmentedControl.svelte:96-117`, `ProcessDesigner.svelte:1122,1152,1802-1809` | the intake is shown from 768 px (the phone rule is `max-width: 767px`), the rail takes 232 px, the segmented control is `inline-flex` with `white-space: nowrap` options and no wrap rule, and four English labels are long; the 16 px figure and the offender are `not shown by reading` |
| `VD-V-09` pass | true of config and test | `stylelint.config.js:40,52-81`; `stylelint.test.ts` (33 tests) | `ignoreFiles` is exactly `src/styles/tokens.css`; the rules are file-agnostic |
| `UX-V-13` fail | true | `ux/proposals.adoc:147,185,282,299,331,360` | 12 proposals, 6 `done` and 6 `open`; an `open` one is neither done nor dropped, so the clause is contradicted. Code facts hold: `OverviewView`/`OnboardingView` import no template, `DecisionView` has no digit key. `UX-P-04`, `-07` and `-10` are open because a check is `not verified` against the mock, not because a defect was seen |

- **L3-1 (info)** the `CC-V-01` failure is a missing rule on a proposal already open: `-001` is a repeat, not a new defect.
- **L3-2 (minor)** `VD-V-06` uppercase and one-primary are product defects against the check (`CC-P-07`, the one-primary
  rule of `components.adoc`/README).
- **L3-3 (major — check wording)** the clause "no `button` without the `Button` or `IconButton` class" is overbroad as worded
  and finding `-002` mislabels a part of it: `segmented-control__option` (`SegmentedControl.svelte:81-92`), `chip`
  (`Chip.svelte:82-84`), `tabs__tab` (`Tabs.svelte:128-131`), `toggle` (`Toggle.svelte:51-54`) and `palette__name`
  (`BlockPalette.svelte:88-91`) are the internal buttons of the project's own vocabulary components, under
  `src/lib/components`, which the design lists as the vocabulary (`components.adoc:45`) and the vocabulary lint exempts.
  The `fail` is right (three clauses hold); sending the epic after those five would chase non-defects. `VD-V-06` needs
  rewording ("no raw `<button>` outside the vocabulary components") before it is a usable guard.
- **L3-4 (minor)** the raw buttons that are a true gap against `components.adoc:26` ("a view is built from the components of the
  vocabulary only. No raw `<button>`…") sit in views and the shell: `NavRail.svelte:112-114` (`nav-rail__brand`), `:177-179`
  (`nav-rail__foot-control`), `BottomBar.svelte:137-140` (`bottom-bar__item`), `PlanView.svelte:1878-1881` (`toggle-btn`),
  `:1904` (`node-info`), `ProcessDesigner.svelte:1236` (`designer__unit-open`) and `:1293-1296` (`gutter-line`). The rule's
  text says "a view"; whether the shell is a view is the design's to say.
- **L3-5 (minor)** blind spot behind "`0 - none` on all 24 views": a chip, badge, tag or code ancestor silences its subtree
  (`textGuard.js:91,176-187`), and the stale word "baseline" survives in comments (`:35,67,86`).
- **L3-6 (minor)** `VD-V-08`'s 16 px overflow of `/designer` at 768 px is plausible by reading and `not shown`; PLAN-210's
  residue is not in the repository (only `ProcessDesigner.test.ts:1780` names it).
- **L3-7 (info)** `VD-V-09 pass` holds of the config and the test.
- **L3-8 (minor)** `UX-V-13`: three of the six open proposals are open on a `not verified` check, not on a seen defect, so
  routing them to PLAN-47, 53 and 58/59/54/88 as defects overstates.
- **L3-9 (minor)** page-header attributes: all 29 files of `doc/design/terminal-client` and 9 of 26 of `doc/design/web-app`
  (README, chat, components, components-brand, components-chat, components-fields, components-tags, navigation,
  theme-readability) carry `:toclevels: 3`, `:toc-title:`, `:sectnums:` and `:source-highlighter:`; `doc/design/README.adoc`
  and the other 17 web-app files carry `:toc: left`, `:toclevels: 2` and `:nofooter:` only. PLAN-256 added the full set to
  `web-app/README.adoc`, so the README matches the terminal folder and eight web siblings and is the odd one only against
  the 17 minimal ones; the 68 validator errors are those 17 files times four attributes.

**Layer 3 not shown by reading:** the `VD-V-08` measurement, whether the mock triggers both primaries, and every run the lane
cites.

**Layer 3 verdict:** findings — 1 major (the `VD-V-06` clause wording), 6 minor, 2 info (none blocker); not shown by reading — 3

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| spec Standing Constraints | verification only: no change to production code, tests or design documents; a check that cannot run is `not verified`, never `pass` | conforms | the 3-file diff is under `doc/claude_review/`; `VD-V-07`, `VD-V-10` and `T1-T5` are `not verified`; the one `pass` is stated as inferred on one clause |
| spec Standing Constraints | run every check, never narrowed | deviates | `VD-V-06` walked in `en` light at 1440 over 13 of 24 views; declared as residue; cannot flip the `fail` |
| CLAUDE.md Git Workflow | commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>` | conforms | the squash message carries it |
| CLAUDE.md Git Workflow | a run merges its own PR once the build and Sonar are green | deviates | the gate job at `969eca4a` hung, `dd90877a` had no gate run, Sonar was `undecidable` (`sonar-build` skipped for a documents-only change); merged on the operator's recorded choice, the delta since the green gate (`d0643e16`) being documents only |
| CLAUDE.md Tool Usage | edit through Edit/Read/Write, not shell | deviates | self-reported: `ls`, `grep`, `tail`, `wc`, `head` over plans, sources and logs |
| CLAUDE.md Temporary Files | `.plan/temp/` for temporary files | conforms | evidence under `.plan/temp/` and the build seam; no temp file in the diff |
| CLAUDE.md Code/Web Standards, zero Sonar | not engaged (no code changed) | not_shown_by_reading | the Sonar read is `undecidable` |

## Minors kept here (no deliverable)

Which severities stay in this record is the epic's profile's decision: the `default` plan profile
(`standards/plan-profiles/default.md`, Handling leftovers) keeps minors and infos in the landing record and chases none
separately; a layer-3 defect is reported to the operator at once and never fixed inline. The four findings of the lane
are absorbed into Open Defects 35 to 38 and the landing's own residue into Open Defect 39.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-2 to L1-5 spec authoring faults | minor | spec only; the spec is archived with the plan |
| L2-1, L2-2, L2-3 three prose residues | minor | `verify-web-final.adoc:141,86,193`; `cross-cutting/analysis.adoc` |
| L2-4 danger-at-rest claim stronger than the walk | minor | `visual-design/analysis.adoc`; `verify-web-final.adoc:116` |
| L2-5 `VD-V-09` inferred clause, L2-6, L2-7 wording of the findings | minor | `verify-web-final.adoc:144`; findings `-002`, `-004` |
| L3-4 raw buttons in the shell and views | minor | `NavRail.svelte:112`, `BottomBar.svelte:137`, `PlanView.svelte:1878,1904`, `ProcessDesigner.svelte:1236,1293` |
| L3-5 guard blind spot, L3-8 overstated routing, L3-9 header convention | minor | `textGuard.js:91`; finding `-004` |

## Metrics and Anomalies

- Tokens: `unknown` (no phase measured; recorded as unobserved, not as 0). `plugin_version` `unknown`; harness `opencode`,
  model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2266`.
- Duration: the findings were filed 2026-12-11T12:19Z, the PR merged 14:38Z, the landing message 14:56Z.
- Anomalies: **the build server hung twice** in the `pm-mock-runtime` surefire fork after the last test class (the first
  gate job at the final head returned `timeout` at 1198 s with 2777 tests green, the next ran 21 minutes without output);
  the operator chose to merge on the green gate at `d0643e16` and to merge with the Sonar read undecidable. `self-review`
  ran three rounds and ended `budget-exhausted` with three prose items left open (L2-1 to L2-3). The operator was asked six
  questions and answered all six (the four `VD-V-10` screens, no second person, the gate, the Sonar read).

## Routing and Merge Behavior

- Review: CodeRabbit required, `quota_limited`, reviewed `969eca4a` (two inline findings, both handled in `dd90877a`); no
  re-trigger on the documents-only later head (quota exhausted); Sourcery optional, clean twice.
  **Re-read at 2026-12-11** with `runbook_lane review-gate --pr-number 818`: `unresolved_review_threads` 0 (the landing says
  0: the same), `review_body_findings_total` 0 (the same), `review_body_findings_handled` 0 (the same; `merge_allowed: true`,
  `all_handled`).
- CI/merge: squash merge as `be4fc460` at 2026-12-11T14:38:16Z. `cleanup_owed=false` holds: no remote branch
  `chore/75-*` (`git ls-remote --heads origin` empty), no worktree of the plan.
- Sonar: `sonar_open_new_issues` `unknown` — documents only, CI skips `sonar-build`; the read is `undecidable` and the answer
  is `unknown`, never `0`. Not re-read.
- Collisions: none observed.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-75 --status shipped`
- [x] row `pr` stamped — `#818`
- [x] row `landing` stamped — `landings/PLAN-75.md`
- [x] row `plan_marshall_plan_id` stamped — `rb-75-verify-web-final` (the sender; the row carried none)
- [x] epic.md narrative reconciled: the decision entry, the new Open Defects 35 to 39
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

Routed by the `default` plan profile (`standards/plan-profiles/default.md`, Handling leftovers and Creating plans):
nothing becomes a plan without the operator's word.

- **Layer-3 product defects, reported to the operator in the same turn** (Open Defects 35 to 38): the missing text-guard
  rule for `CC-F-05` (already `CC-P-09`), the uppercase work-list title and the two primaries on `/system`, the raw buttons
  of the shell and of views, the designer's 768 px overflow, six open UX proposals. Not fixed here.
- **L3-3 (major, check wording)** `VD-V-06`'s raw-button clause needs rewording before it can guard anything; a one-line
  correction of `visual-design/verification.adoc`, owned by whoever stages the next web plan.
- **The residue of the record** (L2-1 to L2-4, L3-9): a small document fix; Open Defect 39.
- **`VD-V-07`, `VD-V-10`, `T1-T5`** stay `not verified` until a second person and a `visual.spec.js` (a spec exception) exist;
  the operator's, not a plan's.
- **The build-server hang** belongs to the build-server owner; recorded in Open Defect 39.
- **The incomplete landing** — `total_tokens`, `plugin_version` and `sonar_open_new_issues` `unknown` (`complete: false`).
