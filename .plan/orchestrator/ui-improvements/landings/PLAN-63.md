# Landing Analysis: PLAN-63 — verify-cli-presentation (SHIPPED 3 of 3, PR #805 merged `c9ddfcf6`; verification only, docs only)

epic: ui-improvements
workstream: WS-05
pr: #805 (merged 2026-12-10, `c9ddfcf665fb9ad1f494ea4791404b71b33d4a06`; 1 file, +498: `doc/claude_review/verification-results/verify-cli-presentation.adoc`)

> Landing record of `rb-63-verify-cli-presentation` (message `-008`, created 2026-12-10T08:43:49Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Seven `finding` messages (`-001` … `-007`) were filed to this inbox during the run and are archived. Facts: `deliverables_done=3`, self-review four rounds (13, 8, 4, 0), CodeRabbit one review at `ea650694` with three minor findings fixed, Sourcery nothing, `unresolved_review_threads=0`, `sonar_open_new_issues=unknown` (docs only: CI skips `sonar-build`, the plan-less read is `undecidable`, the quality-gate read is a 404; the operator selected the merge on that record; the ledger keeps `unknown`, never `0`). One read-only leaf read the merge diff and the evidence; the captures under `pm-operator/target/screens/` are not committed, so tests, capture-set rows, code and design lines were checked, not capture contents. Every claim was checked against the document and the code at `main`.

## Layer 1 — Specified

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 run the checks | met as written | 21 rows (VD-01..07, UX-01..07, CC-01..05, 07, 08); 10 `pass`, 7 `fail`, 4 `not verified` match the table; all 16 dependency landing records exist; the 13 capture sets and every cited test class exist |
| D2 record the result | met (the spec's cleanup note redefines `doc-review` as `docs review`, `validate`, `verify-links`) | the three analysis matrices carry no verdict column, as the document says; linked from no index |
| D3 route what failed | met: 7 findings = 7 `fail` | `-001` … `-007`; VD-01 is routed to PLAN-07 (landed), its real owner is PLAN-253 D4 |

The strict rule (a check is `pass` only when every clause is verified) applied to the ten `pass` verdicts: eight hold, two do not.

## Layer 2 — Implemented (the seven fails, read at `main`)

VD-01 confirmed (`04-console.adoc:27` → `15-overview.adoc#overview`, no such anchor); VD-02 confirmed (`TuiKeyRegistry.java:124-125`, `RawEscapeGuardTest.java:63`); VD-05 confirmed for the credential and cleanup rows (`OverviewFormatting.java:485-499`); UX-02 confirmed (`TuiKeyRegistry.fit()` `:358`, `keepCells()` `:392` keep help plus a reserved `? more`, `q` drops; `TuiLayoutTest.java:402-419` asserts `q leave` for the activity screen only); CC-01 confirmed (`PmOperator.java:44`; `PicocliLanguageTest.helpInGerman` passes because its forbidden-phrase list lacks the three English picocli phrases); CC-02 confirmed (`EntryFlow.java:440-451` raw instant, `OverviewFullScreenApp.openEndedLevel :3254` raw URI as the scope); CC-08 is the expected fail until PLAN-24 D4 and D5 land.

## Layer 3 — Correct (defects in the result document)

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | major | `verify-cli-presentation.adoc:201-212` (`CLI-UX-V-03` `pass`) | the check asks the three-line pattern for four commands; `bogus` prints one line (`unknownVerbExitsTwo` asserts exit 2 and that line only); the document itself says the own-line rows "do not prove the three-line pattern", and cites `PLAN-168.txt:8-24` for four commands that range does not hold (`bogus` is `PLAN-30.txt:14-17`, `config show` `PLAN-33.txt:43-46`); the strictness is inconsistent with CC-03 (`not verified` for a similar gap); by the strict rule the verdict is `not verified` (or `fail` on the clause) |
| D-2 | major | `:226-237` (`CLI-UX-V-05` `pass`) | the `plan --help` clause has no cited evidence (no test runs `plan --help`); the amendment covers the `epic` clause only; `ux/verification.adoc:75-76` still carries the contradicted text ("`plan --help` show the plan verbs", "`epic <id>` opens full screen"); neither PLAN-253 nor PLAN-254 owns that wording |
| D-3 | minor | `:115-117` against `:450-459` | VD-03 says the system view's dim details line is read in `running-work`; the residue says the system view FAILS in `running-work` (no `GET /api/v1/system` route); the dim-details arm is asserted under `reports-and-system` (`TuiCapabilityIT.java:579-593`) |
| D-4 | minor | `:146-148`, `:370-372`, message §9 | lists `new findi… … · epic findings re…` as a repeated fact; the orchestrator's read (Open Defect 26) refuted it (the subject is the place title); the verdict stands on the credential and cleanup rows |
| D-5 | minor | `:398-401` | calls `-007` "queued"; it is archived at landing |
| D-6 | minor | finding `-005` | still carries the two wrong line cites; the document has the corrected ones (`PLAN-84 console-find:3`, `:6`); the message is archived, so the correction lives in the document |
| D-7 | minor | evidence | captures, `.plan/temp/*.json` validator reports and job logs are uncommitted and not reproducible from the PR; the document says so only for `target/` |
| D-8 | minor | stale capture sets | `PLAN-33` `config-show` expects exit 1 but the verb exits 0; `22-…` `onboard-dialogue` runs a removed verb; `15-cli-footer-and-help-overlay` row 69 (`plans`, `q`) does not settle: not proven a fixture defect, `q` after Enter on a needs row may be a client defect (unverified); default build skips them, `-Dpm.screens` goes red |
| D-9 | note | `InterruptDialogueIT` | two interrupt ITs failed once on their exit-code assertion and passed on the re-run: a watch item |

The message is consistent with the document (13 sets, 21 rows, 10/7/4, seven findings); "every evidence claim has an artifact" holds only for the uncommitted artifacts (D-7).

## Routing

| Finding | Owner |
|---|---|
| VD-01 anchor, VD-02 wording | PLAN-253 D4 (staged, running) |
| VD-05, CC-01 (incl. the `PicocliLanguageTest` list), CC-02 ISO instant and raw URI, UX-02 | PLAN-254 (staged, running; PR #806 open) |
| UX-V-03 and UX-V-05 regrade, the check-text amendment, D-3 … D-7 | PLAN-255 (staged and emitted 2026-12-10) |
| CC-02 activity link `submit:TASK-003` (F5a), title/id rule (F5d) | operator (design lines) |
| CC-08 (`PM-SEC-3`, `L-1`) | PLAN-24 D4 and D5 (briefs) |
| VD-07, UX-07, CC-07 | operator (a person, two terminals); CC-03 needs a same-age run |
| stale capture sets and row 69 | no owner; operator words any staging (Open Defect 28) |
| the system view has no route in `running-work` | mock-fixture limit, recorded |

## Reconciliation actions

Queue row PLAN-63 `shipped`, `pr` #805, landing recorded; `-008` archived; `epic.md` Decisions entry; Open Defect 26 keep-lines updated; Open Defect 28 opened.

## Follow-Ups

PLAN-255 staged and emitted.
