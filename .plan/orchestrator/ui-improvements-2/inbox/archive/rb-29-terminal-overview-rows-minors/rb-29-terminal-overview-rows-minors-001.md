envelope_version=1
sender_type=plan
sender_id=rb-29-terminal-overview-rows-minors
epic=ui-improvements-2
kind=landing
created=2026-12-21T01:47:11Z

```landing-facts
schema=landing-facts/1
plan_id=rb-29-terminal-overview-rows-minors
epic=ui-improvements-2
pr=#905
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-29 landing — overview rows minors

Merged PR #905 at `685ef660b3d202b2795b0d4e34d28544fb9dffac`; branch `fix/29-terminal-overview-rows-minors`; worktree removed, branch pruned locally and remotely, main pulled via `git-workflow switch-and-pull` (pre `883a518b`, post `685ef660`). Base worktree removed earlier (`git worktree remove`, clean).

## 1. Deliverables (all 5 fully met)

Test evidence order is `test-first` for every deliverable; the same evidence is in the PR body's **Test evidence** section.

- **D1 — Refusals stay in view (TE-61): met.** Test `OverviewStatusRowTest.refusalStaysInTheViewport` (60-plan list longer than the body at 80×24, 120×40, 200×50; selections 0/30/59) and `nextKeyClearsTheNote`; order `test-first`; failing run at `8b1ab34b`, `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-20-164141.log`; passing at `8b78bebe`, strengthened in `5367b260`; capture at `9f064c70` `.plan/temp/plan29-captures/refused-key-80x24-en.after.txt` (`This entry does not exist No plan, epic, decision, report or entry carries t…` above the footer rule, with `3 more below` above it).
- **D2 — Short kind word in the need cell (TE-72): met.** `ShortNeedKindTest.shortKindFitsTheNeedCellForEveryKindAndLanguage` (all `NeedsOperatorKind` values, en/de, ≤12 cells, no cut); order `test-first`; failing run at `8b78bebe`, `.plan/local/worktrees/29-terminal-overview-rows-minors/.plan/local/marshalld/job-logs/e3360a65c30747058f61752caced71fb.log`; passing at `d0ce54d5`; captures at `9f064c70` `.plan/temp/plan29-captures/need-cell-{120x40,200x50}-{en,de}.txt` — `! Entscheid ! wartet` (de), `! Abschluss` (de), `! decision ! waiting` (en), no `…` in the need cell.
- **D3 — German columns in the printed forms (TE-73): met as written with the verify-first label rename.** The finding's `Landen fehlgeschlagen` is `Abschluss fehlgeschlagen` in the catalogue at HEAD (PLAN-26); the overflow held under the current long German labels. Tests `PrintedColumnsTest.needsRowsAlignAt80Columns`, `statusRowsAlignAt80Columns`, `statusRowsAlignAt120Columns` and `PrintedWideColumnsTest.needsRowsAlignAt120Columns`; order `test-first`; failing run on base worktree `8b1ab34b`, `.plan/local/worktrees/29-terminal-overview-rows-minors-base/.plan/local/marshalld/job-logs/b32b3ad46d66462fbca59679a304c9b8.log`; passing at `99b65e11` (`! Entscheidung` assertion `5367b260`; 120-column status test `3f5988e8`); captures at `9f064c70` `.plan/temp/plan29-captures/needs-{80x24,120x40}-de.txt`, `status-{80x24,120x40}-de.txt` (e.g. `1 Prüfen`, `8 Waiver`, `10 Entscheiden Q-009`, then aligned Plan/subject/age/command columns; status `! Entscheidung Plan  Drop the legacy endpoints`, `! Abschluss fehlgeschlagen Abschluss CI-Fehler`, `braucht eine Korrektur` aligned).
- **D4 — The selection marker is not the running glyph (TE-74): met.** `SelectionMarkerTest.selectionMarkerIsNoStateGlyph` and `selectedRunningRowReadsTwoDifferentGlyphs`; order `test-first`; failing run at `99b65e11`, `.plan/local/worktrees/29-terminal-overview-rows-minors/.plan/local/marshalld/job-logs/84af7830cc224b4ba61034f5d1b46d70.log`; passing at `267161df`; captures at `9f064c70` `.plan/temp/plan29-captures/selected-running-120x40-en.after.txt` (`› ▶ running`) and `selected-running-ascii-120x40-en.after.txt` (`> | running`); selection marker `›`/ASCII `>` stated in `15-overview.adoc`, `03-dialogues.adoc` and the design mockups.
- **D5 — Scroll indicators with a direction (TE-76): met.** `ScrollIndicatorTest.indicatorsNameDirectionAndCount` and `narrowIndicatorsUseArrows`; order `test-first`; failing run at `267161df`, `.plan/local/worktrees/29-terminal-overview-rows-minors/.plan/local/marshalld/job-logs/a203e935b5494754b3dbf849e5550fab.log`; passing at `3256097f`; captures at `9f064c70` `.plan/temp/plan29-captures/scroll-middle-80x24-{en,de}.after.txt` (`3 more above`...`10 more below`, `3 weitere oben`...`10 weitere unten`) and `scroll-middle-60x24-{en,de}.after.txt`.
- Per-head test runs: `quality-gate`/`verify`/`test-compile`/`module-tests` were green at `04bd62ee`, `3f5988e8`, `25b92c8a`, `4b36d1a9`, `874fd1cd`, `f8ccad67`, `9f064c70` (final: quality-gate 6699 tests, verify 6699 tests, test-compile, module-tests after one retry, AttributeColourCheckIT 7 tests; `AttributeColourCheckIT` also green at earlier heads); `5367b260` quality-gate/verify/test-compile/module-tests; `3179654c` quality-gate/verify; `9f064c70` captures `ScreenCaptureIT -Dpm.screens=PLAN-29`.
- Auto-generated transcript snapshots (`status.transcript`, `control-epic.transcript`) were updated for the D3-aligned columns.

TE table (every finding has a test or record): TE-61 → `OverviewStatusRowTest` + `refused-key-80x24-en.after.txt`; TE-72 → `ShortNeedKindTest` + `need-cell-*`; TE-73 → `PrintedColumnsTest`/`PrintedWideColumnsTest` + `needs-*`/`status-*`; TE-74 → `SelectionMarkerTest` + `selected-running-*`; TE-76 → `ScrollIndicatorTest` + `scroll-middle-*`.

## 2. Personas and skills

- Persona per deliverable: `plan-marshall:persona-implementer`; testing work applied `persona-module-tester` lenses as well.
- Domain skills named by all five deliverables: `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc`. Repo-required `traced-implementation` pointer read and followed; `skills added: none for surface drift` (the repo-mandated persona/skill set aside).
- No model/effort switch: `deepseek-v4.1-flash/high` throughout. `skills: none named` does not apply; all five deliverables name the same four skills.
- Runtime stamp at landing resolve: harness `opencode`, model `deepseek-v4.1-flash/high`, effort `high`, plugin_version `unknown`, executor_version `0.1.2304`; `executor_in_worktree=absent (worktree_not_created)` only because the worktree was removed before the landing resolve (it was `present` before removal).

## 3. Hypotheses (verify-first at HEAD)

- TE-61 confirmed at `8b1ab34b`: `OverviewFullScreenApp.buildScreen` appended `statusMessage` as a `TuiRow.leaf(STATUS_ROW_ID, ...)`, hidden below the viewport on long lists.
- TE-72 confirmed at `8b78bebe`: `OverviewFormatting.shortNeedsItemKind` used the short key only for `landing_failed`; `overview.needs.short.waiver` and `.stalled` were missing in en/de; `needText` used the short lookup.
- TE-73 confirmed at `d0ce54d5`: German status kind labels overflowed the marker column and printed needs rows did not size the act column across rows; finding literal `Landen fehlgeschlagen` is `Abschluss fehlgeschlagen` after PLAN-26 (rename recorded).
- TE-74 confirmed at `99b65e11`: `TuiLayout.CURSOR` used `Glyphs.RUNNING` (`▶`/`|`), so a selected running row read `▶ ▶ running` / `| | running`; selection now `Glyphs.SELECTION` (`›`/`>`).
- TE-76 confirmed at `267161df`: `operator.overview.more_above` and `more_below` both read `{count} more` / `{count} weitere` with no direction; now directional words with arrow/ASCII fallback below the fitting width; `TuiLayout.MIN_COLUMNS=60` means the word form fits at all supported widths and the arrow branch is tested at synthetic width 12.

## 4. Findings and dispositions

- Self-review round 1 (`04bd62ee`): found stale branch against `origin/main` (fixed by merge `77a2a138`), D1 test list shorter than body at 120/200 (60 plans/selections fixed in `5367b260`), D3 status-at-120 test gap and label rename (test added `3f5988e8`; rename recorded), stale selection docs/mockups/Javadoc (fixed `5367b260`), D5 arrow-only-below-MIN_COLUMNS (refuted as a defect: spec says below fitting width; arrow branch reachable/tested). Round 2 (`f785cb15`): only a leading-space mockup column misalignment (`15-overview.adoc:33,720`) fixed in `3179654c`. Round 3 (`3179654c`): only D3 120-column status test gap, fixed in `3f5988e8` with `StatusCommand.renderPlanRows(width)` and `PrintedColumnsTest.statusRowsAlignAt120Columns`. Self-review: clear.
- CodeRabbit inline finding 1 (`OverviewFormatting` number column width) — fixed `11395f01`; `PrintedWideColumnsTest.needsRowsMeasureTheNumberColumn` added. Thread resolved with commit.
- CodeRabbit review-body items 1–4 — fixed/answered in `11395f01`: next-key clearing wording narrowed in doc; `VirtualScreenTerminal` try-with-resources; shared `stateGlyphPhases()` map; `StatusCommand:631` unverified finding answered no defect identified (loop after `detail == null` guard, covered by 80/120-column tests). Dispositions posted on PR comment 7895352342.
- CodeRabbit inline finding 2 (empty subject cell adds a separator for a 70-char plan-id condition command) — fixed `6a97ffc6`; `longCommandOmitsTheEmptySubjectCell` added. Review-body item (literal fixture values in `PrintedColumnsTest`/`PrintedWideColumnsTest`) — fixed `6a97ffc6` with `Generators`; decision id reused in assertions. Thread resolved with commit.
- CodeRabbit inline finding 3 (over-budget prefix with 100 numbered rows and a 70-char plan id wraps 81 cells) — fixed `f8ccad67` by omitting the act cell when number+command leave no room; `overBudgetPrefixOmitsTheActCell` added; Javadoc documents unavoidable overflow when number+command alone exceed width. Thread replied/resolved. CodeRabbit auto-review on `f8ccad67`/`9f064c70` was rate-limited (notice at `00:28:53Z`); no new findings; handled under `review_complete_after_handling`.
- CI failures/flakes: Sonar new-code findings at `3f5988e8` (S8786 regex x2, S1192 literals x2, S2583 null check) fixed `25b92c8a`; S3457 format concatenation at `4b36d1a9` fixed `2ee9f2c8`; S3776 cognitive complexity in `printedNeedsColumns` at `f8ccad67` fixed by splitting measurement/fitting helpers in `9f064c70`; all Sonar reads on final head confirm 0 open. CI test flakes: `ChoicePromptTest.workingWaitInterruptAttributes` (`build (25)` at `f8ccad67`) and `native-image` Maven wrapper download failure; both workflow reruns (50701085045, 50701084532) succeeded. `ProjectsFullScreenTest.filtersGroups` flaked in local `module-tests` twice and passed on retry; `TuiCapabilityIT.rolesReachTheViews` native run failed once with header `✗ reconnecting` and passed on rerun. None introduced by this branch.
- Docs: `03-dialogues.adoc` Expected Surface marked read-only/PLAN-26 amends it, but D4/D5 required the selection marker and arrow fallback rows; edit recorded as a deliberate surface deviation. `15-overview.adoc` now states the accurate status-row clearing rule and list/scroll texts; mockups updated.
- Final review-gate at merge head `9f064c70`: `merge_allowed: true`, reason `all_handled`, unresolved_review_threads `0`, review_body_findings_total `0`, handled `0`. Final Sonar read: `confirmed`, 0 open issues/hotspots; quality gate `OK`; sonar-gate `merge_allowed: true` (`no_open_issues`).

## 5. Reviewers

- `coderabbit` (required, quota_limited, review_complete_after_handling): triggered `@coderabbitai review` at `20:13:42Z`; refused rate limit `20:13:38Z` (next included 16 min; policy requires 90 min, next trigger allowed `21:43:38Z`). Waited with `ci pr wait-for-comments` calls; re-triggered `21:44:21Z`; reviewed 25b92c8a (`21:54:32Z`), 2ee9f2c8 (`22:56:01Z`), 874fd1cd (`23:59:34Z`); qualifying review marker `sourceCommitId/coveredCommitId=874fd1cdfbcfeebcbe16ab3603eff5abd9a2c514`, kind=reviewed. Current merge head `9f064c70` (later heads changed logic only to handle findings). Every finding handled (inline 7f4e fixed `f8ccad67`; earlier findings fixed; no open threads). Standing review authorization satisfied via `review_complete_after_handling`; `review-gate --required-reviewer coderabbit` allowed. Rate-limit notice on later push `00:28:53Z` (24 min); no new review requested because the qualifying review and finding handling cover later heads.
- `sourcery` (optional, quota_limited): triggered `@sourcery-ai review` `20:13:52Z`; refused on quota `20:14:00Z` (10,000 free OSS reviewed lines used for month; wait until 1 January 2027); not required, not re-triggered.

## 6. Operator questions

None asked. No free-text operator messages beyond harness instructions.

## 7. Rule check

- guard: none on this harness (unenforced); guard_log `.plan/temp/guard.log` has no enforced guard for this session.
- Deviations recorded by the run: (a) `build-routing` was run after the first routed build (earlier flow), (b) one quality-gate call used an explicit `--timeout 330` which caused a bound expiry (later canonical calls used the learned bound), (c) shell diagnostics included `grep`, `head` and `tail` commands on logs/command output (not file edits; all edits via file tools) — recorded honestly; no workarounds after a guard refusal; all edits via Edit/Write; no temp-directory writes except `.plan/temp/` artifacts; stayed inside repository root.
- Spec read source: `spec_source=ledger_worktree`; `spec_differ` not present (none carried). `executor-skew` verdict: `match` (executor 0.1.2304 at setup and at landing resolve). `spec_source`/`executor-skew` read at resolve time.

## 8. Build server

- Setup preflight state: `ready`. Mechanisms: `daemon_longpoll` for every routed build except one `in_process_fallback`; `in_process_fallback`: `test-compile` at `04bd62ee` (`degraded`, reason `unreachable`), log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-20-183031.log`.
- Fallbacks/retries: same `degraded/unreachable` test-compile fallback; bound expiries: quality-gate explicit `330s` (earlier), quality-gate learned `1050s` (earlier), quality-gate learned `753s` at 874fd1cd (retried, success), module-tests learned `1103s` at 3f5988e8 (retried, success); no killed jobs. No `launch-fault-retry` or `executor_absent_from_worktree` build fallback occurred.
- Helper commands (`install -pl pm-api,pm-mock-runtime -DskipTests`, targeted tests, `ScreenCaptureIT`, `AttributeColourCheckIT`) also routed through the build server (`daemon_longpoll`).

## 9. Residue

- Pre-existing flaky tests observed and passed on retry: `ProjectsFullScreenTest.filtersGroups` (local module-tests), `ChoicePromptTest.workingWaitInterruptAttributes` (CI build 25), native-image Maven wrapper download (infrastructure), and native `TuiCapabilityIT.rolesReachTheViews` (reconnecting header race); none caused by this change and all green at final head/rerun.
- `03-dialogues.adoc` edited despite Expected Surface read-only annotation (selection marker + arrow fallback rows required by D4/D5).
- TE-73 finding literal `Landen fehlgeschlagen` no longer exists (renamed `Abschluss fehlgeschlagen` by PLAN-26); alignment verified with current catalogue label.
- CodeRabbit had no review on the final head after `874fd1cd` (quota rate limit), but review-gate and standing authorization conditions hold; no open findings. All worktrees removed; branch local/remote refs pruned; main at `685ef660`; cleanup_owed=false.
