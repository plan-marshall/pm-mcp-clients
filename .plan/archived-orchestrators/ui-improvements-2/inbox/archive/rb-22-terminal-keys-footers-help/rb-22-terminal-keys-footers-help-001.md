envelope_version=1
sender_type=plan
sender_id=rb-22-terminal-keys-footers-help
epic=ui-improvements-2
kind=landing
created=2026-12-20T17:25:53Z

# PLAN-22 landing — keys, footers and the help overlay

```landing-facts
schema=landing-facts/1
plan_id=rb-22-terminal-keys-footers-help
epic=ui-improvements-2
pr=#902
merge_state=merged
cleanup_owed=false
deliverables_total=7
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

PR #902 merged into `main` as `809ff2d88f21e8618b699274737f24b7cf1baa48`; branch `fix/22-terminal-keys-footers-help` pruned locally and remotely, worktree `22-terminal-keys-footers-help` removed cleanly, main checkout updated to `809ff2d8`.

## 1. Deliverables

Test evidence for every row below is also in the PR body's **Test evidence** section (the place a later reader checks the order once the branch is gone).

1. **Back is back — met.**
   - Done-when: key test per level `←`, `h`, `Esc` go one level back and never close or fold; overview `←`/`h` do nothing and `plans` root `←` changes nothing while the overlay does not list `Esc ← h` there; no footer says close (TE-100, TE-101, TE-109, TE-116, epic §E item 2); overview `Esc`/`q` and fold tests are regression guards.
   - Test: `BackKeyContractTest` (8 tests). Order: `test-first`. Failing run at `07f4f02d`, output `21a549227eb740229c4cd9b93af400e9`; green at `fe70df80`.
2. **Footers from the registry — met.**
   - Done-when: hand-built plan/epic footers removed; every footer from `TuiKeyRegistry`; literal design footer strings at 80/120/200 en/de; overview 80 keeps `R 7 reports / filter`; German plan 80 keeps `q verlasse`; registry guard itself is PLAN-27's.
   - Test: `FooterDesignTest` (2 tests). Order: `test-first`. Failing run at `fe70df80`, output `335621c165af4f6fac6fa93181fb292a`; green at `f6a05698`.
3. **No silent mnemonic drop — met.**
   - Done-when: a test fails on any menu whose mnemonics collide in en or de (TE-102, TE-106).
   - Test: `MnemonicCollisionTest` (3 tests). Order: `test-first`. Failing run at `f6a05698`, output `451d6f912db54ff08c4b1b51a0ff3488`; green at `0458a220`.
4. **The help overlay — met.**
   - Done-when: `?` on every level shows each key with its act; `E/S/R` under views; selected row named in full below 100 columns with no empty rows below the box; draws over the list without the selection's inverse cell standing; each capture or layout test (TE-103, TE-111, TE-112, TE-119).
   - Test: `HelpOverlayTest` (5 tests). Order: `test-first`. Failing run at `0458a220`, output `7072139068bd4a348f5c5d18d0f0875c`; green at `520978c2`. Captures in `PLAN-22.txt`, run green at `13e168bf` log `c41b8730e1ee41eb9888bd9bcb818364` (and earlier at `b40855a1` log `e13a201ad8d8470383fae9ebc4861265`).
5. **Keys on every level, open never toggles — not met as written.**
   - Done-when: `E`/`R`/`S`/`r` on explorer and epic; `→`/`l`/`Enter` open and never toggle on every level; `Esc`/`←`/`h` never fold (TE-104, TE-108); activity `Enter` on an entry opens it and the footer offers it only then, and a question is readable in full (TE-115); plan actions menu opens below the selected row without joining it to the next row as one inverse block (TE-120).
   - Test: `KeysOnEveryLevelTest` (6 tests) and `PlanActionsMenuLayoutTest` (2 tests). Order: `test-first`. Failing run at `520978c2`, output `754632c5488b49229b9121d0f76b2058`; green at `4bc9740a`.
   - **Not met as written:** the TE-120 wording "below the selected row" is not met; the assessment/agreed design place the plan-view actions menu below the header, pinned above the tree without a joined inverse block. Operator selected "Follow the design (Recommended)" (see §6). Every other clause is met; the fold tests are regression guards that pass at the head the plan started from.
6. **`/` inside the view, `Ctrl+Z` — met.**
   - Done-when: filter field drawn in the view with `Esc` cancelling; `fg` redraws after `Ctrl+Z` (TE-105, TE-107); `Ctrl+C` one way in the view, at a dialogue and with the actions menu open (TE-113); `Alt+letter` one key and does not pop a level (TE-117); PgUp/PgDn move a screen page (TE-118).
   - Test: `TuiInputTest` (8 tests), with `TuiScreenDriverTest` (25 tests) covering filter/resize/escape/suspend paths. Order: `test-first`. Failing run at `4bc9740a`, output `11206ab7fce84bd48596fab9f7bdd474`; green at `06ac7a40`.
7. **Two links of one state never share a key, in any language — not met as written.**
   - Done-when: every state in every language has unique link keys and a test fails when two links of a state share a letter (mutation-after restoring one of the five duplicates); prompt shows each key once; second link reachable by its own key; consent line and Keys help show the leave key; German letters as design names; typed `y` accepted where design says; German letter set written into `03-dialogues.adoc` and read from there by the test.
   - Test: `OnboardingKeySetTest` (5 tests). Order: `mutation-after`. First failing run at `06ac7a40`, output `26a6b543b50740c6ad434f41982dbc6e`; green at `cc052836`.
   - Mutation-after detail: restored the German duplicate **`edit=b` / `keep=b`** (both `b`) at `69515460`; `OnboardingKeySetTest.designLetterSetMatchesCatalogue` went red, output `4710632e3bcd4224bc6ba2af13925c9b` ("de edit is b in the catalogue but 'i'"); restored `edit=i`, green output `6615fd69fa9b4bc49d3eda57f30b3aca`.
   - **Not met as written (two clauses):** (a) the design-page-read clause is not met — operator selected "Keep ADR 002 (Recommended)", so the test carries the literal design letters instead of reading `doc/design/terminal-client/03-dialogues.adoc` (ADR 002/`TestSourceRulesTest` forbids tests reading `doc/`); (b) the recorded mutation restores German `edit=b`/`keep=b`, which does not turn `everyStateOffersUniqueKeysInEveryLanguage` red because no mock scenario state offers both `edit` and `keep`; the red test is `designLetterSetMatchesCatalogue` (evidence gap recorded as F3).

Per-head test runs:
- `module-tests` (`package`): `b40855a1` green log `3e1182986566497caf87cd3179a17887` (6487 tests); `13e168bf` green log `53a66260fe9f4a9e870e1c02917027d9` (246 s; successful retry after a pm-mock-runtime hang timeout `5666e884e8394bc98c838db4a764c06e`, 900 s).
- `test-compile` (`package -DskipTests`): `b40855a1` green log `e5baab1e3b57460f945c85a5a9068d21`; `13e168bf` green log `47dd9cf90879435086245a63a3a6af8c` (21 s).
- Gate builds at `13e168bf`: `verify` green log `dc03d0a0987c4ec7a722089da539731a` (351 s); `verify -Ppre-commit` green log `a020b05e8aa74d0081dd5ad86b484895` (454 s; clean variant at `f083bef0` log `396ac73f68ff407aaeee75e8334bb6ee`, 532 s); `verify -Pcoverage -pl pm-operator -am` at `f083bef0` green log `396b1593490543a9965bd13c471341d9` (6387 tests); `ScreenCaptureIT` PLAN-22 + `AttributeColourCheckIT` at `13e168bf` green log `c41b8730e1ee41eb9888bd9bcb818364` (8 tests, 328 s).

### TE table (TE-100 … TE-120)

| Finding | Disposition |
|---|---|
| TE-100 physical `←` pops/leaves while footer says close | `BackKeyContractTest` (BACK on every level, never close/fold) |
| TE-101 epic footer advertises unbound `← close` | `BackKeyContractTest` + `FooterDesignTest` |
| TE-102 mnemonic collisions silently drop menu entries | `MnemonicCollisionTest` |
| TE-103 overlay lists bare keys with no act | `HelpOverlayTest` + `ScreenCaptureIT` PLAN-22 help captures |
| TE-104 `S`/`R` unbound on explorer root and epic; `r` unbound on explorer | `KeysOnEveryLevelTest` |
| TE-105 `Ctrl+Z` leaves alternate screen/hidden cursor and `fg` does not redraw | `TuiInputTest` + `TuiScreenDriverTest.filterCtrlZSuspendsAndClearsTheFilter` |
| TE-106 released explorer menu binds `a`, breaking menu close | `MnemonicCollisionTest` |
| TE-107 `/` leaves alternate screen and `Esc` does not cancel | `TuiScreenDriverTest.filterStaysInsideTheView` + `TuiInputTest` |
| TE-108 `→`/`Enter` toggle in plan view | `KeysOnEveryLevelTest` + `PlanViewLevelTest.openRowChangesNothing` |
| TE-109 `Esc` on a plan opened by name leaves the whole view | `BackKeyContractTest` |
| TE-110 overview 80 footer drops `R 7 reports` / `/ filter` | `FooterDesignTest` + capture `PLAN-22-overview-80x24-en.txt` |
| TE-111 overlay files `E/S/R` under actions and lists `Esc ← h` on root | `HelpOverlayTest` + `ScreenCaptureIT` PLAN-22 overview help captures |
| TE-112 overlay cuts selected row and leaves empty rows below box | `HelpOverlayTest` + `ScreenCaptureIT` PLAN-22 help 80 captures |
| TE-113 `Ctrl+C` inconsistent in view/dialogue/actions menu | `TuiInputTest` + `ViewDialogueInterruptIT` |
| TE-114 German plan footer 80 drops `q verlasse` | `FooterDesignTest` + capture `PLAN-22-plan-80x24-de.txt` |
| TE-115 activity `Enter` on entry does nothing and question cut at 80 | `KeysOnEveryLevelTest` + `WorkerActivityLevelTest` + capture `PLAN-22-activity-entry-80x24-en.after.txt` |
| TE-116 `←` on `plans` root changes nothing while overlay lists `Esc ← h` | `BackKeyContractTest` |
| TE-117 `Alt+letter` arrives as Esc+letter and pops a level | `TuiInputTest` + `TuiScreenDriverTest.filterConsumesEscapeSequencesAndLoneEscCancels` |
| TE-118 PgUp/PgDn move fixed 10 rows | `TuiInputTest` + `TuiLayoutTest` |
| TE-119 overlay blanks list and leaves selection inverse cell standing | `HelpOverlayTest` + `AttributeColourCheckIT` + PLAN-22 help attr captures |
| TE-120 plan actions menu joins selected row as one inverse block | `PlanActionsMenuLayoutTest` + capture `PLAN-22-plan-actions-80x24-en.after.txt` (design placement below header; wording "below selected row" not met as written, operator selected design) |

## 2. Personas and skills

- Implementation (D1–D7): `plan-marshall:persona-implementer` applied to every deliverable; D1–D6 skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc`; D7 skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`. Skills added for surface drift: none.
- Self-review: `plan-marshall:persona-code-reviewer` lenses applied directly in three rounds; no sub-agent was dispatched.
- Build/CI/review handling: no additional persona; spec Standing Constraints applied directly.

## 3. Hypotheses

- The spec records no numbered hypotheses. Verify-first check: the TE-100…TE-120 assessment rows were re-read at the start head; every finding held as a lead and was built, except the TE-120 wording conflict with the agreed design, which was put to the operator (selected design placement below header).
- One runtime hypothesis was confirmed during CI handling: `NativeTranscriptIT.statusMatchesRecordedTranscript` fails when the display duration is short enough that `StatusCommand.renderPlanRow` fits ` · <duration>` into the 80-column row (`pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:644-666`, `pm-operator/src/test/java/de/planmarshall/operator/transcript/NativeTranscriptIT.java:59-68`); the transcript has no duration on that row. It failed in the hour before the elapsed hours component reached 1 and passed after; retried without a code change (pre-existing time-of-day flake, recorded in residue).

## 4. Findings

### Self-review
- Round 1 F1: TE-120 wording vs design placement — operator selected "Follow the design"; D5/TE-120 record the clause as not met as written.
- F2: open bindings per level — fixed in `c09198a1`.
- F3: D7 mutation evidence gap (`everyStateOffersUniqueKeysInEveryLanguage` not red for `edit=b`/`keep=b`) — recorded; open in residue.
- F4: unconditional typed-y branch — fixed in `c09198a1`.
- F5: system help by role — fixed in `c09198a1`/`b40855a1`.
- F6: banner-aware `pageRows` + tests — fixed in `c09198a1`.
- F7: astral backspace — fixed in `c09198a1`.
- F8/F9: recorded in the self-review as non-blocking surplus notes; open in residue.
- Round 3: nothing blocking; low-severity surplus retained as tested model API/design-listed key: `PlanViewLevel.closeRow`/`EpicViewLevel.closeRow` and `operator.plan.keys.details`.

### CI and PR comments
- CodeRabbit first review (15 inline threads on `b40855a1`): 12 auto-resolved after `2636b172`; remaining 3 handled and resolved (details below).
- CodeRabbit second review (5 new inline threads on `141341b6`): all fixed in `84797306` and resolved; two older heavy-lift findings answered with stated reason and resolved.
- All 20 inline threads resolved (0 unresolved); review-body findings parsed: 0 (`review-gate`).
- Sonar: 14 findings cleared in `8fa23fee`; final 5 code smells (`buildScreen` complexity, `scopeProjectIdOf` complexity, `TuiLayout.appendMenu` nullable, `readFilterTurn` complexity, test `assertTrue(==)`) fixed in `13e168bf`; final read at `13e168bf` confirmed 0 open issues, quality gate OK, new-code coverage 84.8%.
- CI flake fixes: `ReportsFullScreenTest.showsTheReportDetails` wait fixed in `f2931aaf`; `TuiCapabilityIT` overview BACK guard fixed in `8fa23fee`; `StartScriptTest` TempDir race and `NativeTranscriptIT` time-of-day flake were pre-existing flakes retried (native-image run rerun and passed on `13e168bf`).
- Thread dispositions (progress-file `finding:` lines):
  - `PRRT_kwDOVBOtss7Gr7-W` fixed `8fa23fee`/`2636b172` (completion/activity/changes/reports scope), `PRRT_kwDOVBOtss7Gr7-a` fixed `2636b172` (activity expansion identity), `PRRT_kwDOVBOtss7Gr7-c` reason (detail scrolling follow-up), `PRRT_kwDOVBOtss7Gr7-f` fixed `2636b172` (reports E scope), `PRRT_kwDOVBOtss7Gr7-i` reason (rendered-height paging follow-up), `PRRT_kwDOVBOtss7Gr7-j` fixed `2636b172` (pinned plan menu), `PRRT_kwDOVBOtss7Gr7-k` fixed `2636b172` (activity details below 80), `PRRT_kwDOVBOtss7Gr7-n` fixed `2636b172` (PlanCommand INTERRUPTED), `PRRT_kwDOVBOtss7Gr7-r` fixed `2636b172` (Alt in filter), `PRRT_kwDOVBOtss7Gr7-s` fixed `2636b172` (filter editing), `PRRT_kwDOVBOtss7Gr7-u` fixed `2636b172` (all scenario states), `PRRT_kwDOVBOtss7Gr7-x` fixed `2636b172` (catalogue relation coverage), `PRRT_kwDOVBOtss7Gr7-1` fixed `2636b172` (selection-change wait), `PRRT_kwDOVBOtss7Gr7-5` fixed `2636b172` (filter check after join), `PRRT_kwDOVBOtss7Gr7-9` fixed `2636b172` (German ASCII locale), `PRRT_kwDOVBOtss7Gsoxq` fixed `84797306` (held plan scope first), `PRRT_kwDOVBOtss7Gsoxu` fixed `84797306` (release trimmed expansion), `PRRT_kwDOVBOtss7Gsoxv` fixed `84797306` (equal occurrences distinct), `PRRT_kwDOVBOtss7Gsoxx` fixed `84797306` (rewrap on resize), `PRRT_kwDOVBOtss7Gsox0` fixed `84797306` (SS3 sequences).

## 5. Reviewers

| Reviewer | Disposition | Head reviewed | Trigger / wait history |
|---|---|---|---|
| coderabbit (required, quota_limited=true, review_complete_after_handling=true) | reviewed | `141341b6` (formal review 2026-12-20T13:44:57Z + summary marker `kind=reviewed`) | triggered with `@coderabbitai review` at 13:34:17Z; second review 14:56:18Z on `141341b6`; later rate-limit notice at `f083bef0`; no re-trigger required by standing authorization |
| sourcery (optional, quota_limited=true, review_complete_after_handling=false) | refused | — | triggered with `@sourcery-ai review` at 13:34:31Z; refused at 13:34:08Z/13:34:35Z: 2,926 lines over the 2,500-line Open Source limit; no qualifying review |

Standing review authorization for `coderabbit`: head reviewed `141341b6`; current head at merge `13e168bf`; every finding handled — 20/20 inline threads resolved, review-body findings 0; `review-gate --required-reviewer coderabbit` reports `merge_allowed: true`, `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `review_body_findings_handled_complete: true`.

## 6. Operator questions

1. Question: `D7 test reads doc/design/terminal-client/03-dialogues.adoc vs ADR 002/TestSourceRulesTest forbids tests reading doc/`
   Options: `Keep ADR 002 (Recommended)`, `Exempt this test from guard`, `Open question / other`.
   Selected: **`Keep ADR 002 (Recommended)`**.
2. Question: `D5 actions menu placement: spec below selected row vs design below header`
   Options: `Follow the design (Recommended)`, `Follow the spec wording`.
   Selected: **`Follow the design (Recommended)`**.

No free-text operator messages were sent.

## 7. Rule check

- **Guard:** `guard: none on this harness (unenforced)`. Rule check below is the run's own count; no guard-log lines were available or claimed.
- **Own actions not kept:** multiple read-class shell file operations were issued (`grep`, `sed`, `tail`, `find`, `ps`, `jstack`, and python reads of command output/source) instead of the dedicated Read/Glob/Grep tools; all writes/edits used the write/edit tools. One `git worktree remove` was run directly per section 7 after a clean porcelain check; `git fetch`/merge/commit/push were run in the worktree per lane procedure. No `gh`, no direct `javac`, no `cat`/shell writes for file edits, and no files were edited in the main checkout during implementation.
- **Build records:** all routed builds used the default routing with `mechanism=daemon_longpoll`; `in_process_fallback=0`; degraded/fallback entries: none. Routed failures/timeouts recorded: quality-gate `0ff7010c` timeout 1800 s (old action-menu key test fixture), fixed and rerun; quality-gate job `55e9b578f8b8473291a19243d089fb5e` timeout 1500 s (pm-mock-runtime hang in `PlanViewScenarioTest.emptyActivityDoesNotSeed`), retried; module-tests job `5666e884e8394bc98c838db4a764c06e` timeout 900 s (same pm-mock-runtime hang), retried green as `53a66260fe9f4a9e870e1c02917027d9`; no job was killed or blind-retried.
- **Spec read:** setup resolve read `ledger_worktree` and carried `spec_differ: true`; landing-time resolve read `ledger_worktree` and carried no `spec_differ` marker (copies had converged). Executor-skew: `match` (executor `0.1.2304`, lane `0.1.2304`).
- **Restarts/re-dispatches/killed sub-agents:** none; no sub-agents were dispatched; operator messages: only the two question-tool selections above.
- **Runtime stamp:** `harness=opencode`, `model=deepseek-v4.1-flash/high`, `effort=high`, `plugin_version=unknown`, `executor_version=0.1.2304`; resolve carried no `runtime_stamp_reason`.

## 8. Build server

- Setup preflight: `ready`. Per-mechanism counts: `daemon_longpoll` = all routed builds in this run; `in_process_fallback` = 0. Fallbacks: none. Timeout/retry entries: the two pm-mock-runtime hangs above and the earlier quality-gate test timeout; all retried with the default routing. No `killed` job. `runtime_stamp_reason`: none.

## 9. Residue

- D5 and D7 are **not met as written** (operator decisions above; D7 mutation evidence gap F3). Deliverables done: 5/7.
- Open self-review surplus: F3 evidence gap, F8/F9 non-blocking notes, retained `PlanViewLevel.closeRow`/`EpicViewLevel.closeRow` and `operator.plan.keys.details`.
- CodeRabbit heavy-lift follow-ups left open with stated reasons: detail scrolling inside an opened activity entry that exceeds the viewport (`PRRT_kwDOVBOtss7Gr7-c`), rendered-row-height paging (`PRRT_kwDOVBOtss7Gr7-i`).
- Pre-existing time-of-day flake: `NativeTranscriptIT.statusMatchesRecordedTranscript` depends on the clock because `StatusCommand.renderPlanRow` fits/drops the duration at 80 columns; retried without code change (not in this plan's scope).
- Optional reviewer Sourcery refused the PR line limit; no qualifying Sourcery review exists.
- Cleanup complete: worktree removed, branch pruned locally and remotely, main checkout pulled to `809ff2d8`; `cleanup_owed=false`.

## Captured lines (read from `.plan/temp/plan22-captures`, run `c41b8730e1ee41eb9888bd9bcb818364`)

- `PLAN-22-overview-80x24-en.after.txt` (overview help, 80×24 en):
  `│ views    Tab next band   E ended work   S system   R reports   ? help`
  `│ leave    q leave`
  `Esc close`
- `PLAN-22-overview-help-80x24-ascii-de.after.txt` (ASCII German help):
  `| bewege     ^ k v j bewege   PgUp PgDn Seite   g erste   G letzte`
  `| Ansichten  Tab naechstes Band   E beendete Arbeit   S System   R Berichte`
  `| verlasse   q verlasse`
- `PLAN-22-overview-80x24-en.txt` (overview footer 80 en, TE-110):
  `↑↓ move   Enter open   ? help   q leave   E ended work   R 7 reports   / filter`
- `PLAN-22-plan-80x24-de.txt` (German plan footer 80, TE-114/TE-100):
  `↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   q verlasse   ? mehr`
- `PLAN-22-plan-actions-80x24-en.after.txt` (menu below header, TE-120):
  `      p  Pause…`
  `      x  Cancel…`
  `      h  Chat…`
  `      o  Plan settings…`
- `PLAN-22-activity-entry-80x24-en.after.txt` (TE-115):
  `▶   14:03:41  asked     Should we retain backwards compatibility with v1 token…`
  `      14:03:41  asked     Should we retain backwards compatibility with v1`
  `    token format?`
  `↑↓ move   Enter open   Esc back   a actions   ? help   q leave`
- `PLAN-22-overview-filter-80x24-en.after.txt` (filter inside view, TE-107):
  `/ fix`
  `↑↓ move   Enter open   ? help   q leave   E ended work   R 7 reports   / filter`
- `PLAN-22-consent-80x24-de.after.txt` (German consent letters, D7):
  `j) Ja   m) Ja, und nicht mehr fragen   n) Nicht jetzt   v) verlassen   ?  ›`
- `PLAN-22-consent-80x24-en.after.txt`:
  `y) Yes   r) Yes, and don't ask again   n) Not now   q) leave   ?  ›`
- `PLAN-22-overview-dumb-80x24-en.txt` (TERM=dumb degradation): no ANSI escapes; first rows are the printed tree (`17 Set up project  plan-marshall                65 d … project setup plan-marshall`).
- `PLAN-22-system-80x24-en.after.txt` (system help):
  `│ views    E ended work   S system   R reports   ? help`
  `Esc close`
