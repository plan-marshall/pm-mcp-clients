# Landing Analysis: PLAN-250 — cli-landing-residue (shipped, 5 of 5 deliverables met by reading; 4 minors, 5 nits, the landing message omits things)

epic: ui-improvements
workstream: WS-05
pr: #796 (merged 2026-12-09, merge commit `a92c6772`)

> Landing record of the lane run `rb-250-cli-landing-residue` (message `rb-250-cli-landing-residue-001.md`, created 2026-12-09T19:53:54Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Facts: `deliverables_done=5` of 5, `self-review:clear` after two rounds (round 1: 1 major, 5 minor, all fixed), `unresolved_review_threads=0`, `sonar_open_new_issues=0` (gate `ok`; the hotspot count is not shown by the gate), `cleanup_owed=false`, `total_tokens` and `plugin_version` `unknown`. One read-only leaf read the merge diff and the spec (no build, no run: "met" is by reading); the orchestrator re-read the D-3 lead at the merge (`PmConsole.java:400` reads "Never starts the runtime" while `04-console.adoc:182` ties the console's reconnect to on-demand start).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 explorer row keeps need words | met | `RowLayout.titleRoom` (room minus the facts reserve, long arithmetic, floored at 0; no off-by-one at 60 columns: room 59, title 47, facts 12) and `cut` (a suffix wider than the room is dropped, the 88a7ff27 fix); `ProjectsExplorerLevelTest.longIdKeepsTheNeedWords` (en and de, 80 and 60) fails at base; `RowLayoutRolesTest.Explorer.needNamedInWords` ATTENTION on `needs you: 2` alone, MUTED counts and age (its ATTENTION assertion alone would pass at base; its `DONE` assertion for `ready` fails); `RowLayout.java:34-37` accurate |
| D2 ReportRolesTest and refusal text | met | `ReportRoles.endedRole` falls back to `endedTail` (`ist beendet: abgebrochen` → DANGER); the test is non-vacuous under mutation (the spec's `test-first` was impossible since `ReportRoles` is unchanged: the PLAN-48 L1-1 flaw again, the spec's error); `HarnessEnrolmentResource.missingMembers` names only the missing members, test over four members fails at base |
| D3 `--json` verbs | met; the `--help` lead only partly refuted | `StatusCommand.call` answers `{"running":false}`, exit 0, nothing printed before the second read succeeds; `refuseOrThrow` gone, both sites call `refuse(...)`; `operator.json.option.<verb>` on all nine `--json` verbs (epic, needs, plan, plans, projects, questions, reports, status, system), en and de, `MachineReadableOptionTextTest` walks the command tree and fails at base for five verbs; `RefusalJsonDocumentTest` generated input |
| D4 design text and snapshots | met by reading | the greps are clean; `01-commands.adoc:218` matches the code; `04-console.adoc:182` only partly accurate (D-3); the explorer wireframe carries the 64-character test row, so it is not equal to `PLAN-248.txt` as the spec asked |
| D5 web report-menu names | met by reading | `ReportsView.svelte` `rowMenuLabel`/`bodyToggleLabel` use `fromLabel(report)`: `<action>: <origin>: <subject>`; the new test (two same-outcome reports, different names) fails at base; three fixtures updated; Playwright evidence claimed, not checkable |

Not a conflict: PLAN-249 and PLAN-140 were merged in at `8a7966d3`; no shared file with the running PLAN-251 and PLAN-74. Scope beyond the Expected Surface: pm-mock-runtime `running-work.json` (new additive state `explorer.long-id`), `IntentScenarioTest` (42 to 43 states) and `ScenarioStateContractTest` (`explorer.` through `declaredRoute`); justified by the spec's own long-id terminal capture, but the landing buries it under "skills added" and does not list it under Residue. `StartRegistry` untouched as the spec asked.

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | minor | landing message | omits: which snapshots were regenerated and which hand-edited (`cleanup-console.txt:70,72` hand-edited, columns not realigned), the dated November snapshots, the guide ids of `modern-web-guidance`, the mock drift under Residue; reports the spec's D3.2 claim as "wrong in the other direction" when the leaf found the spec right (the branch was dead as specified) and the sentence contradicts itself |
| D-2 | minor (65%, not run) | `PmOperator.java:203-219` (`machineReadable`), `AsciiOutputPromptsTest.jsonHelpIsAsciiUnderLangC` | the lead is refuted for `status` (no `--help`; a usage error converted through `AsciiOutput.text`), but the root `pm-operator --json --help` writes usage unconverted and the test pins en under `LANG=C` only; a German non-UTF-8 locale would print umlauts unconverted |
| D-3 | minor (medium) | `04-console.adoc:182`, `PmConsole.java:399-401,737` (re-read) | the new sentence ties the console's reconnect to the verbs' on-demand start; the refresh and event stream use `runtime(false)` with the comment "Never starts the runtime" |
| D-4 | minor | `RowLayout.cut` (88a7ff27) | global change (suffix dropped when the room is narrower than the suffix, every row in every view); only explorer tests pin it; reviewed by no bot (after `35f6ad85`), CI and the gate green |
| D-5 | nit | `ReportsView.svelte` labels | the origin repeats a subject that already names it (`fix-relay: fix-relay started...`): screen-reader verbosity |
| D-6 | nit | `ReportRolesTest`, `MachineReadableOptionTextTest` | `@EnableGeneratorController` present, nothing drawn (`rep-1`, `plan-1` literals as input); the bounds test loops, en only, no CJK case; roles of `SETUP_NEEDS` and `RELEASED` unpinned |
| D-7 | nit | `RowLayout` javadoc, `15-overview.adoc` | `truncate` (3 args) is a pure wrapper of `cut`; "declines to reserve nothing"; the reserve sentence sits under "below 100 columns" but also applies in grid mode; capture-dependent ages in the wireframe |
| D-8 | nit | `HarnessEnrolmentResource` | "Missing required fields ... : client" plural for one field |
| D-9 | nit | `MachineReadableRulesTest` D3.1 case | relies on `fixture.stop()` inside the handler; green in CI |

Process: `self-review:clear` is consistent with its list (round 2 verified all six), and clear is not defect-free: Sonar then found five smells and CodeRabbit a real overflow in `cut`. The review on `35f6ad85` is the one CodeRabbit review; unreviewed since: `88a7ff27` (the `cut` change, the listener order, a new bounds test, `PLAN-250.txt`) and the main merge `8a7966d3` (merge rule met). The run admits shell file operations (`diff`, `sed`, `grep`, `ls`, `find`, `cat`, `tail`, `head`), a rule break.

## Routing

- D-1: this record. D-2: a PLAN-63 check (`CLI-VD-V-04` in `de` and a non-UTF-8 locale, a note is in its spec), else a follow-up fix. D-3: a documents fix (not PLAN-251: ADR 003 only; not PLAN-74: web design). D-4: PLAN-63 reads the grid, else a row-layout test follow-up. D-5: PLAN-75 or a follow-up. D-6 to D-9: one optional bundled follow-up.
- **PLAN-63 impact:** nothing found makes a `CLI-*` check fail; `CLI-VD-V-04` is at risk only if it runs the German non-UTF-8 root help; `CLI-CC-V-01` and `CLI-UX-V-06` improve with the new `--json` option keys.

## Reconciliation actions

- Queue row PLAN-250 `shipped` (#796), landing set, pair and message archived. `epic.md`: Decisions entry; Open Defect 24 (D-1 to D-9, no owner). Open Defects 15 and 17 that named PLAN-250 as owner: PLAN-250 closed their items (its Done-whens met); what stays open is Open Defect 24.

## Follow-Ups

None staged (the operator words every staging). Candidates: a documents fix for D-3; a root-help locale test for D-2; the optional bundle D-4 to D-9.
