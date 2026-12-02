envelope_version=1
sender_type=plan
sender_id=rb-224-cli-verb-modes-42a
epic=ui-improvements
kind=landing
created=2026-12-02T16:30:56Z

# PLAN-224 landing

```landing-facts
schema=landing-facts/1
plan_id=rb-224-cli-verb-modes-42a
epic=ui-improvements
pr=#676
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2210
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## Deliverables

The spec lists five deliverables; its "Re-Scoped 2026-11-30" section voids deliverables 3 and 4 (they move to PLAN-228), so this plan kept three and `deliverables_total=3`.

**D1 — the parked branch merged and re-proven at the merged head (`ca2d32c0`) — MET**

| Done-when | Order | Verdict | Test | Failing run |
|---|---|---|---|---|
| `treeIsGerman` fails per helper | mutation-after | met | `PlanCommandTest$InGerman#treeIsGerman` | `e141908b7403456588186b1cae59121c`, `634952cff6fa41f3a1f8cb40e8a28a0e`, `46835d70ee594ae79584c0c70b861ad6` |
| `--changes` round trip fails with `abbreviatedPath` | mutation-after | met | `PlanCommandTest$Changes#printedPathFeedsTheFile` | `0f5e8c443da04c55854fb4e441d3d79f` |
| `system.confirm.what` singular fails with `one`→`other` | mutation-after | met | `RuntimeActDialogueTest#runningNowSingularAndZero` | `e56e79c7c5b141ca8ead7472830b967f` |
| no `#texts` row; four searches; both test counts | none | met | `git diff origin/main -- doc/design/shared/plan-view.adoc` is empty; `decision-log`/`credentials migrate`/`shim`/`Seatbelt` have 0 hits in `pm-operator`/`pm-exec` source and `doc/Traceability.adoc` no longer names them | — |

Test counts: `pm-operator` **3001 at origin/main `ae80c281` → 3012 at the merged head**; `pm-api` 1522 and `pm-mock-runtime` 1025 at both (logs `maven-2026-12-01-174935.log` and `maven-2026-12-01-144653.log`).

How the baseline was measured, stated because the base-tree rule applies: a detached base tree at `ae80c281` answered `executor_in_worktree: absent` twice ("generation exited 0 but wrote nothing"; copy-from-main disabled), so it was removed as §1 requires and was not used. The count was then measured in a plan worktree created at `ae80c281` (`worktree-create --plan-id 224-cli-verb-modes-42a-baseline --branch chore/224-baseline-count --base ae80c281`, `executor_in_worktree: present`), running `package -pl pm-operator -am`; the worktree was removed and its branch pruned.

**D2 — what the checkpoint left open (`99e07e47`, `104c619d`, `bf468f7e`+`eb0c3653`, `3f5f2515`+`01a53a30`, `ed214f85`, `c388fdb9`, `be44fd65`, `4d026242`) — MET**

| Done-when | Order | Verdict | Test | Failing run |
|---|---|---|---|---|
| (b) key-path test fails with `changes.answer()` at apply | mutation-after | met | `OverviewChangesKeysTest$Live#aCaptureOvertakesTheFileRead` | `a5ca074e19f34ba8855741454afd2aba`; re-run at the restructured code `f3510c68789246468007c18dc967a3b8` |
| (c) flag pairs | mutation-after | met | `PlanCommandTest$Changes#refusesConflictingModes` (now also `--file` with `--tokens`) | `531984bf78364a28b660d16fd13b6a7b` |
| (d) exit-code rows | mutation-after | met | `ExitCodesTest$Success#successExitsZero` | `73f2bc010bda447faed975599fc5b2c1` |
| (e) `--no-input` order | mutation-after | met | `ConfigCommandTest#configSetConflictWithNoInputLeavesWithThree` | `1651f6840f554803b0797a875ad170be` |
| (f) list titles | mutation-after | met | `PlanCommandTest$InGerman#listTitlesAreGerman` | `9b440159a7ed43448a22ca70b99dd81c` |
| (g) kind words | test-first | met | `PlanCommandTest$KindWords` | `357b160a349541f0877839c15ed8f8f8` (before `eb0c3653`) |
| (h) printed path | test-first | met | `PlanCommandTest$Changes#printedPathKeepsASpacedPathWhole` | `b486e84aabc64878bafdd7a904dcdf83` (before `01a53a30`) |
| (i) reports 404 with a body | mutation-after | met | `ReportsCommandTest#reportsOpenNotFoundWithBody`, `#reportsReadNotFoundWithBody`, `#reportsOpenNotFoundWithMessageOnly`, `#reportsReadNotFoundWithMessageOnly` | `75fc2d8ccf78490e9eb1a07207b1ef74`, `e7431e99e0d1454b96366acf0bd2d204` |
| design lines | none | met | 0 hits for "take the terminal's colours" and "feeds `patch`" in `16-plan-view.adoc` and `shared/plan-view.adoc` | — |
| asciidoc validate / verify-links | none | met | `16-plan-view.adoc` validate clean; `shared/plan-view.adoc` carries the same 3 errors + 2 warnings at `origin/main`; the broken links reported are cross-repository targets the checker resolves inside the worktree, none on a changed line | — |
| (j) Generators | none | met | every added test draws input from `Generators`; every touched test class carries `@EnableGeneratorController` | — |

The (b) fix changed shape twice during the run: the `volatile` field (Sonar S3077) became an `AtomicReference`, and the review showed the guard could not fire on the production path because the key handler held the application monitor across the read; `changesOpenSelected` now runs the read outside the monitor, and a capture that overtakes it is read again (bounded) with `plan.changes.overtaken` when every attempt is overtaken.

**D5 — help as the design says (tests `e59ba960`, code `c76037fd`, `be44fd65`) — NOT MET AS WRITTEN**

| Done-when | Order | Verdict | Test | Failing run |
|---|---|---|---|---|
| (a)-(b) console help | test-first | met | `PmConsoleTest#helpFollowsTheDesign`, `#helpFollowsTheDesignInGerman` | `0dc302d3e787483f9916a36292de8131` (against the stub) |
| (c) `quit` leaves the set | mutation-after | met | `OperatorVerbsTest#completerCoversRegisteredAndConsoleCommands` | `e1362b390a3c4103b87ba366fa57478c` |
| (d) `pm-operator help` is no verb | mutation-after | met | `PmOperatorTest$CommandTree#foldedVerbIsUnknown` (`help`) | `a4f1b433a699406f9e39459bf1e63ccf` |
| terminal check, incl. "no English on the German screen" | none | **not met as written** | capture set `pm-operator/src/test/resources/screen-captures/PLAN-224.txt`, 12 screens at 120×30 and 80×24 in en and de | — |

The terminal check ran before and after (`31ef926c4f5c4a988482284a1b25d71b`, `6c7af3dbce924d0985d7fb5d5e6ef53f`); the copies are in `.plan/temp/terminal/PLAN-224/{before,after}/`. The console `help` screens are fully German, no raw key, no line cut mid-word at 80 columns. The German `help plan` screen shows German options and parameter (`--all` … `--watch`, `[<planId>]`) but its `Befehle:` list still carries the nested verbs' English one-line descriptions; this picocli has no `descriptionKey` on `@Command` (a compile error) and the catalogue-key forms tested (`add.description`, `plan.add.description`) have no effect on those lines, so closing the gap needs a help factory or a picocli bump over every verb — outside this plan. The terminal Done-when is therefore not met as written and D5 is not fully met.

## Personas and skills

- Persona `plan-marshall:persona-implementer` for the implementation (D1, D2, D5), `plan-marshall:persona-code-reviewer` for the self-review round and for triaging every PR comment.
- D1: `pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc` — loaded.
- D2: `pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc` — loaded.
- D5: `pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc` — loaded.
- `skills added`: none; no surface drift beyond the declared modules.

## Hypotheses

- `ConfigCleanupCommand`/`RolesCommand` L1-4 sites — not read as a deliverable: they belong to deliverable 3, void here.
- `ScreenCaptureIT` can open the console with no verb and type `help` — **confirmed** (`ScreenCaptureIT.java:139-151`, `:170-183`), with one correction the captures forced: the command field must be left EMPTY, because the set parser adds `-` as an argument (`ScreenCaptureIT.parse`, `fields[3]` split) and the console then refuses `- is not an option`. The capture set therefore uses a blank command field for the console rows.
- The spec's procedural "verify-first" clause — applied: every named file was re-read at the head before its deliverable.

## Findings

Self-review round 1 (persona-code-reviewer, adversarial lenses), all dispositions recorded:
- F1 "feeds `patch`" comments in `ChangesLevel` — fixed (`e2994d4b`).
- F2 the wrap javadoc overstated the width — fixed.
- F3/F4 `fileRowOf`/`openFileRows` had no production caller — removed, and their test re-pointed at `openFilePrintableRows`.
- F5 duplicate kind keys — the branch's `operator.plan.tree.kind.*` replaced by the pack's `plan.node.kind.*`.
- F6 `conflictingChangesFlag` returns a discarded value — reported as residue (branch code, harmless).
- F7 an empty capture's text is not described in the design — residue.
- F8 English on the German usage screens — reported; the required reviewer then asked for the catalogue-backed options, which are now in place for `plan` and the root `--tui`; the nested command list stays English (D5's not-met clause).
- F9 the `.plan/temp/terminal` copies — present (the self-review looked before they were written).
- F10/F11 the 80×24 usage head and the help body's `status` row — the row was added.
- No pre-existing assertion was removed without a replacement; the changed assertions are justified by the deliverables (the changes list's paths and marks, the refusal streams, `--no-input` on stdout).

Sonar rounds: 8 findings at the first analysed head (S1612 ×2, S8491, S3077, S1192 ×2, S1117, S2637) — fixed in `159641b4`; 1 more (S4449) at `c388fdb9` — fixed in `196fb061`; 1 more (S1117) at `4d026242` — fixed in `d4ea244c`. Final read at the merge head: 0 open new-code issues, 0 hotspots, quality gate passed (92-93% coverage on new code, 0% duplication).

PR review rounds (CodeRabbit): at `159641b4` five findings (all fixed in `c388fdb9`: the monitor-held read, `--file` conflicts, the binary unplanned mark, the 404 message, the mark list); at `2ae08ae3` three more (the overtaken read now reads again, `printOneFile`'s parameter dropped, the German options catalogue-backed, the nested list answered with a reason) — all threads replied to with a commit or a reason and resolved. CI flake: `WorkChatDialogueTest.unreadableOlderPageKeepsTheChat` failed once under load and passed on re-run (`ce83e04c7cfb4b3faabbea984f9086e7`); `pm-web-app` timed out twice in local full verifies under a load average of 39-47 and passed later.

## Reviewers

| Reviewer | Required | Outcome | Heads | History |
|---|---|---|---|---|
| coderabbit | yes | reviewed | `159641b4` (5 findings), `2ae08ae3` (3 findings), and automatic runs on the later heads | Triggered 21:26Z; refused on quota 8 times (21:26, 00:20, 05:32, escalated 05:33, 07:15, 08:56, 10:39, 12:11) with the 90-minute policy and its escalated trigger; reviewed at 13:06 and again at 14:38. `review_complete_after_handling` on record, every finding handled; `review-gate` at the merge head `d4ea244c`: `merge_allowed: true`, 0 unresolved threads, 0 body findings. |
| sourcery | no | refused | — | Quota refusal ("review budget of 250,000 diff characters for the last 7 days"); optional, so it does not gate. |

## Operator questions

None asked. No question-tool call was made in the run.

Free-text operator messages: none.

The mailbox read command failed on every one of the three reads — `orchestrator inbox read --slug ui-improvements --plan-id 224-cli-verb-modes-42a` answers `error: invalid_target_plan` ("Must match ^[a-z][a-z0-9-]*$"), because the plan id begins with a digit. The mailbox was therefore not readable: no delivered item was seen, and none could be given a disposition. `.plan/orchestrator/ui-improvements/inbox/to/` holds no directory for this plan.

## Rule check

guard: none on this harness (unenforced).

The run's own deviations, counted by the run and not by any log:
- Shell file listings with `ls` were used four times early in the run (the plan-list, inbox and build-results directories) where the file tools were required; `git ... | head` was used once (a pipe). Everything after that used the read/grep tools.
- `mkdir -p` and `cp -R` were used to place the capture evidence at `.plan/temp/terminal/PLAN-224/{before,after}/`, as the spec's terminal Done-when instructs.
- Builds: every build went through the `build` map; the daemon answered `ready` at setup and every build was routed (`daemon_longpoll`) except the full `verify` at `159641b4`, which fell back in-process with `reason=unreachable` (`in_process_fallback`). No build was backgrounded; no `killed` job occurred; one gate job hit the daemon's bound at 2747 s while the queue held it 1566 s and was re-run with the split-free canonical.
- Restarts: the server restarted once (00:40) while waiting for the CodeRabbit review; the lane text was re-read in full, recorded in the progress file, and the run resumed at the review wait. No sub-agent was killed; one self-review sub-agent ran to completion.
- The spec read: `spec_source: ledger_worktree` at resolve time and again at landing time; no `spec_differ` marker.
- `executor-skew`: `match`, executor 0.1.2210, lane 0.1.2210.

## Build server

Setup preflight: `ready` (registered as `plan-mcp-clients`). Mechanism counts: `daemon_longpoll` for every build but one; `in_process_fallback` once (the full `verify` at `159641b4`, `reason=unreachable`). Fallbacks/retries: that one degraded run, reason `unreachable`; no launch-fault retry. One gate submission at 2748 s came back `timeout` with `timeout_used_seconds: 2747` `timeout_source: explicit` after 1566 s of queue wait; it was not re-submitted (its pm-operator run had already failed on the flaky `WorkChatDialogueTest`, which passed on re-run). `runtime_stamp_reason`: none carried; `plugin_version` is `unknown` as resolve reports it.

## Residue

- The German usage surface: `plan`'s options and parameter and the root `--tui` are catalogue-backed; the nested verbs' one-line descriptions and every other verb's usage remain English — a help-factory (or picocli bump) change of its own, the reason D5's terminal clause is not met as written.
- The changes level prints `plan.changes.none` for an empty capture; the design's *The list* and *Absent* bullets do not describe an empty capture (the key is named by the spec's D1).
- `operator.plan.tree.sub_workflow` is orphaned in `main` and kept alive by `PlanViewCatalogueTest`.
- The two hunk renderers (`appendHunkRows` and `appendPrintableHunkRows`) still differ; the review's nitpick was answered by unifying the count renderer, which was the source of the drift.
- The PR body was last edited before the final commits and still names the `volatile` field and the wider German gap; the progress file and this landing carry the final state.
