# Landing Analysis: PLAN-254 — terminal-client-verification-defects (SHIPPED 4 of 6 honestly, PR #806 merged `51b2fe3b`; D1, D3, D4, D5 met, D2 and D6 partly)

epic: ui-improvements
workstream: WS-05
pr: #806 (merged 2026-12-10T11:36Z, `51b2fe3b2d3cd625ca0d0911907437ae578aff2d`, head `6878c5b1`)

> Landing record of `rb-254-terminal-client-verification-defects` (message `-001`, created 2026-12-10T11:42:50Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Facts: the message says `deliverables_done=5` and `sonar_open_new_issues=0` (rules `none`, gate `ok`); `gh` confirms the merge, green CI and a green SonarCloud check at the head; CodeRabbit six minors handled (five fixed in `83171053`, one answered), Sourcery quota-refused. One read-only leaf read the merged tree (`git show 51b2fe3b:`); the build logs and test counts quoted by the message are gone and are NOT verified; the orchestrator re-read the stale design lines and the `ChatRevisionText` rule at `origin/main`.

## Layer 1 — Specified

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 machine rows name the kind once | met | `OverviewFormatting.formatNeedsItemSubject` (`:488-497`) returns `""` for CREDENTIAL and CLEANUP_DUE; `NeedColumnsTest.machineRowNamesTheKindOnce` (en/de × 120/80) asserts the blank subject, red against the old one; `overview.needs.subject.cleanup` kept (the web `attention.ts:283` still reads it); the evidence captures under `.plan/temp/` are not committed |
| D2 German `-h`, guard, non-UTF-8 `--json --help` | partly | D2.1 met (`GermanHelpTest`, root and `status`; the literal is gone, keys `pm-operator.usage.description`, `mixinStandardHelpOptions.*`); D2.3 met (`AsciiOutputPromptsTest.jsonHelpIsAsciiUnderGermanNonUtf8`, can be red: the German `--tui` text carries Ü); **D2.2 not as written**: `LiteralTextGuardTest.annotationTexts` looks at `PmOperator.java` only, the spec said anywhere in `pm-operator/src/main` (about 380 description, header and footer literals remain; disclosed as L3-12) |
| D3 arrival line | met | `EntryFlow:447` calls `Display.time(locale, ts, SHORT, clock)`; `EntryFlowTest.reportsArrivalNoticeNamesTheAge` (en/de, fixed clock) asserts no ISO instant. The line prints a moment ("13 Oct, 10:00"), not a relative age; it matches `24-reports.adoc#arrival` |
| D4 `E` on a needs row | met | `scopeProjectIdOf`/`overviewScopeProjectId` map the row to the item's project; `OverviewReturnLevelsTest` two tests (ENDED level with the project id and no `%3A`; a placeless row stays on the overview) |
| D5 80-column footer | met | `TuiKeyRegistry.fit` tries every cell plus `? help` first, otherwise keeps cells beside `? more` and drops one more if all fit; `TuiLayoutTest` and `TuiKeyRegistryTest` assert `q leave` kept and `? more` last; `TuiCapabilityIT.footerHasNoResidue` relaxation is not a weakening (cut implies `? more`, not cut implies none, the help key once) |
| D6 decision-chat tests | partly (the run says so) | `AnswerChatTest.rejectDropsTheProposal` only: answered-elsewhere, hold release, Ctrl+C and the waiver `chatTarget` guard are NOT covered; the dative carrier is proven for one of six lines; the two queued-revision "removal" tests assert only that a null revision prints no line, no transition |

`deliverables_done=5` is overstated: D2 (D2.2) and D6 are partly; the honest figure is 4 of 6 (D1, D3, D4, D5).

## Layer 2 — Implemented (read at the merged tree)

D1 to D5 are correct as read. D6: the run ADDED a production rule, `ChatRevisionText.line(..., planPaused)` (`:37-47`): a paused plan forces the on-start text. It is right against `shared/plan-view.adoc:261-264` and the run disclosed it, but the spec said the behaviour pre-exists and D6 was tests only, and the client now overrides the point the runtime names without a check against the runtime or the mock contract (CodeRabbit raised it; the run answered that `pm-mcp-core` and `pm-mock-runtime` are outside its boundary). Only the exact state `paused` is handled. No `System.out`, generic exception or forbidden test library; input data from `Generators`; `StartChatDativeTest` gained `@EnabledOnOs(MAC, LINUX)`.

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | major (process) | D6 | four of five chat paths untested and the dative proven for one of six carriers; "D6.2 met" overstates; the waiver `chatTarget` guard is said to be unreachable (answering a waiver never calls it): dead code or a missing test, an operator decision |
| D-2 | major (process) | `ChatRevisionText.java:41-47` | unauthorised scope: a client-side override of the runtime's `applies` for a paused plan, unverified against `pm-mcp-core` and the mock; only the exact state `paused` |
| D-3 | minor | `LiteralTextGuardTest.annotationTexts` | keyed on the file name `PmOperator.java`; about 380 literals remain; German subcommand option texts (`--project`, `--by`) stay English (L3-12) |
| D-4 | minor | `doc/design/terminal-client/15-overview.adoc:42-43` and `:359-366` | still say `? help` and `q leave` are kept before the level's remaining keys and the line ends `? more`; after the change `? more` replaces `?` once cells are left out: the statement of the footer is stale (the spec gave this file to PLAN-254; the PR changed no document). `16-plan-view.adoc:42` and `shared/needs-and-find.adoc:26-45` agree with the code |
| D-5 | minor | `PmOperator.helpOrVersionRequested` (`:227`) | token-based: an option VALUE of `-h` or `-V` in a `--json` run switches off the JSON pass-through (unlikely) |
| D-6 | minor | landing message | lists the overview, plan view and activity footers as changed; the reports, system, epic, explorer and ended footers at 80 columns were not checked (`24-reports.adoc:105`, `25-system.adoc:114` show long footers) and no capture was regenerated |
| D-7 | minor | the arrival line | an absent time still prints a dangling "since "; `report.arrival.line_now` exists in both catalogues and no Java reads it |
| D-8 | minor | evidence | D1.2 and D4.2 captures under `.plan/temp/terminal/254/` are uncommitted; the mutated lines are named per group, not per test, as the spec required; `total_tokens` and `plugin_version` are `unknown` |
| D-9 | nit | tests | `NeedColumnsTest` `assertNotEquals` is redundant beside the blank-subject assertion; the D3 `2 ` token match is weak |

The landing is otherwise candid (it discloses D6, the `perl -0pi` shell edit, the dropped flaky attempt). One CI flake (`StartScriptTest.backgroundRunWritesPidFile`) passed on the re-run: a watch item.

## Routing

| Residue | Owner |
|---|---|
| D-4, D-5, D-6, D-7, D-1 (the four uncovered chat paths and five carriers), D-2 (check against `pm-mcp-core` and the mock) | PLAN-257 (staged and emitted 2026-12-10) |
| the waiver `chatTarget` guard: delete the dead guard or test it | operator (Open Defect 30) |
| D-3 (about 380 literals, German subcommand options) | operator: priority and split (Open Defect 30; large) |
| PLAN-174 archived captures and `doc/claude_review/cli/resources/screens/*.txt` with ISO instants | records, left as they are |
| F5a, F5d, L3-4, L3-6 | operator (left out of PLAN-254 on purpose) |

## Reconciliation actions

Queue row PLAN-254 `shipped`, `pr` #806, landing recorded; `-001` archived; `epic.md` Decisions entry; Open Defect 30; keep-lines of Open Defects 22, 24 and 26 updated.

## Follow-Ups

PLAN-257 staged and emitted.
