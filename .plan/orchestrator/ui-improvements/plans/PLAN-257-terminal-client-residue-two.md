# PLAN-257: The terminal client's other footers, its arrival line, its help scan and its decision chat paths are proven, and the footer design says what the code does

epic: ui-improvements
workstream: WS-05
 
> Staged plan spec, runbook lane. `pm-operator` code and tests, one design page, one repository. It carries the residue of the merged PLAN-254 (PR #806, `51b2fe3b`; `landings/PLAN-254.md` Layer 3 D-1, D-2, D-4 to D-7 and D-9, `epic.md` Open Defect 30), found by a read-only analysis of 2026-12-10 and re-read by the orchestrator at `origin/main`. Staged 2026-12-10 on the standing rule "emit after a landing". Five deliverables.
> **Left out on purpose, each waits for the operator and is NOT built here:** the waiver `chatTarget` guard (said to be unreachable: delete it or test it is the operator's call), the annotation guard's scope and the roughly 380 description, header and footer literals plus the German subcommand option texts (L3-12: large, priority and split are the operator's), F5a (what an activity link event shows), F5d (plan by title or by id), L3-4 (a mock chat with an `answer` proposal) and L3-6, the archived `PLAN-174/*` captures and the ISO instants in `doc/claude_review/cli/resources/screens/*.txt` (records of what was read).
> **Read before the first edit:** `landings/PLAN-254.md`. Every anchor below was read at `main` `51b2fe3b` by a read-only leaf on 2026-12-10; the plan re-reads each at its own head, confirms or refutes it, drops one that no longer holds and records each in its progress record. A claim in a landing message is a lead, not a fact.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

PLAN-254 merged with four of six deliverables met. What it left is bounded: the 80-column footer rule was fixed and proven for three levels only while the design page still states the old rule, an absent arrival time prints a dangling "since ", the help scan treats an option value as a help request, five of six decision-chat paths and carriers have no test, and a production rule for the paused plan was added without a check against the runtime. This plan proves the rest, fixes what the proof shows, and makes the page say what the footer does.

## Deliverables

Specification: `pm-operator/src/main/java/de/planmarshall/operator/{tui/TuiKeyRegistry,EntryFlow,PmOperator,ChatRevisionText}.java`, `pm-operator/src/test/java/de/planmarshall/operator/` (`tui/TuiLayoutTest`, `tui/TuiKeyRegistryTest`, `EntryFlowTest`, `PmOperatorTest` or the test that holds the help scan, `AnswerChatTest`, `StartChatDativeTest`, `ChatRevisionTextTest`, `planview/PlanViewLevelTest`, `overview/ProjectWorkLevelTest`, `overview/NeedColumnsTest`), `pm-api/src/main/resources/messages/` (`report.arrival.*`), `doc/design/terminal-client/15-overview.adoc`, `doc/design/terminal-client/16-plan-view.adoc`.

1. **Every level's 80-column footer is proven, and the design page says what the footer does (D-4, D-6)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: PLAN-254 fixed `TuiKeyRegistry.fit`/`keepCells` and proved the overview, the plan view and the activity footers at 80 columns. The reports (`24-reports.adoc:105`), the system (`25-system.adoc:114`), the epic, the explorer and the ended-work footers were not checked. For each of them, in English and German, at 80 and 120 columns: assert that every key the design names as kept stays (`q leave` first among them), that the line ends with `? more` only when a key was left out and never carries `? help` beside it, and that no cell is cut in the middle. Where one fails, fix it in `TuiKeyRegistry` or in the level's key declaration, red-first. Then rewrite `15-overview.adoc:42-43` and `:359-366`: they say `? help` and `q leave` are kept before the level's remaining keys and the line ends with `? more`; the code keeps `q leave`, shows `? help` when every cell fits, and otherwise lets `? more` stand for the `?` key. State that, name the exceptions the proof found, and check `16-plan-view.adoc`, `24-reports.adoc` and `25-system.adoc` footer lines against the same rule. Commit the plan's capture definition (`PLAN-257.txt`) with its rendered 80-column footers of the five levels as the durable evidence (the run's `.plan/temp/` files are not).
 - Order: `test-first` for any footer the proof shows broken; `mutation-after` for the levels that already hold (name the mutated line per test).
 - Done when:
   - one parameterized test covers the five levels in two languages and two widths; for each failing arm a red run exists before its fix (evidence order: `test-first`).
   - `grep -n "? help" doc/design/terminal-client/15-overview.adoc` shows no sentence that keeps `? help` and `? more` together (evidence order: `none`).
   - the three design pages named pass `asciidoc validate` and `verify-links` (evidence order: `none`).
   - the committed capture set shows the five footers (evidence order: `none`).

2. **An absent arrival time and an option value do not break the output (D-5, D-7)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - `EntryFlow:447` prints "since {time}"; an unread entry without a time still prints a dangling "since ". The catalogue has `report.arrival.line_now` in both languages and no Java reads it. Read the design (`24-reports.adoc#arrival`), then use the key where the time is absent, or drop the unused key if the design says the line never occurs without a time. Test both in English and German.
   - `PmOperator.helpOrVersionRequested` (`:227`) scans tokens, so an option VALUE of `-h` or `-V` in a `--json` run (for example a project named `-h`) switches off the JSON pass-through and glyph-converts the output. Make the scan skip option values (use the parsed command line, or the spec of each option), and test a `--json` run with a value `-h`.
 - Order: `test-first` for both.
 - Done when:
   - an `EntryFlowTest` case with no time asserts no dangling "since " in en and de, red before (evidence order: `test-first`).
   - a test with an option value `-h` under `--json` asserts the JSON stays intact, red before (evidence order: `test-first`).
   - `grep -rn "line_now" pm-operator/src/main pm-api/src/main` shows either a reader or no key (evidence order: `none`).

3. **The decision chat's other paths are proven (D-1, first half)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `AnswerChatTest` proves only the reject. Add the three paths PLAN-254 could not drive deterministically: the answered-elsewhere notice (`decision.chat.answered`), the release of a hold, and Ctrl+C in the chat. PLAN-254's attempt used an SSE `chat.ended` push that raced the prompt's next read and was dropped as flaky. Give the fixture a deterministic way to end the chat at a named point (a fixture hook that delivers the end event after the prompt has read, a latch, or a scripted stream with the event positioned before the read), never a timer. Do NOT test or delete the waiver `chatTarget` guard (left out above).
 - Order: `mutation-after` (the behaviour pre-exists); name the mutated production line per test and show the failing run.
 - Done when:
   - three tests exist, one per path, each with a named mutated line and a run that fails with the mutation and passes restored (evidence order: `mutation-after`).
   - `grep -n "sleep\|Thread.sleep" pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java` finds nothing new (evidence order: `none`).
   - the tests run twenty times in a row without a failure (the run ids in the progress record) (evidence order: `none`).

4. **The carriers and the removal are proven (D-1 second half, D-9)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `StartChatDativeTest.dialogueCarriesTheDative` proves one of the six carrier lines. Prove the other five (one case per line, German with the dative and English), each failing when the dative is replaced by the nominative in that line. The two "queued revision removed" tests (`PlanViewLevelTest`, `ProjectWorkLevelTest`) assert only that a null revision prints no line; make them exercise a transition (a revision present, then removed by the event or the reload the level handles), so they fail when the removal is not applied. Drop the redundant `assertNotEquals` beside the blank-subject assertion in `NeedColumnsTest`.
 - Order: `mutation-after`.
 - Done when:
   - six dative cases exist, each with a named mutated line that fails it (evidence order: `mutation-after`).
   - each removal test fails when the removal is skipped (the mutated line named) (evidence order: `mutation-after`).

5. **The paused-plan rule is checked against the runtime and the mock (D-2)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: PLAN-254 added `ChatRevisionText.line(..., planPaused)` (`:37-47`): a paused plan forces the on-start text. It is right against `doc/design/shared/plan-view.adoc:261-264`, but the spec said the behaviour pre-existed, and nobody read what the runtime sends. Read, read-only and without editing, in the sibling repositories' checkouts at their `origin/main` (`/Users/oliver/git/pm-mcp-core`, `/Users/oliver/git/plan-marshall-documentation`; the first has local changes: read a fresh `git show origin/main:` of each file, never its working tree) and in this repository's `pm-mock-runtime` (`ChatRegistry`), what `applies` the runtime names for a revision queued on a paused plan. Record the answer with file and line. If the runtime already names the on-start timing for a paused plan, remove the client override and its tests' dependence on it. If the runtime names a task boundary, keep the override, say so in `ChatRevisionText`'s Javadoc and in the design page, and file a finding to the inbox naming the runtime file and line. Also decide the other states ("pausing", "held", "waiting"): read which states the runtime can send and handle exactly those, with a test per state.
 - Order: `test-first` for any behaviour that changes; the record is `none`.
 - Done when:
   - the progress record names the runtime file and line that fixes the `applies` of a revision on a paused plan, read at `origin/main` (evidence order: `none`).
   - every plan state the runtime can send has a test in `ChatRevisionTextTest` (evidence order: `test-first` where the behaviour changed).
   - **Sonar:** the pull request carries 0 open new-code issues; state the number read at the merge head.

## Standing Constraints

- **Code Standards** of `CLAUDE.md`: Java 25, no generic exceptions, no `System.out`, JUnit 5 only, input data from `Generators` with `@EnableGeneratorController`, the expected value of a contract literal; no new dependency; no change to the catalogue beyond the keys deliverable 2 names.
- **No change outside `pm-operator`, `pm-api`'s catalogue keys named above and the three design pages.** The sibling repositories are read-only and read at `origin/main`; a defect found there is a finding in the inbox, never an edit.
- **Spec read by the owner:** PLAN-253 (running) edits `doc/design/terminal-client/04-console.adoc`, `14-transcripts-decisions.adoc` and the CLI verification checks; PLAN-255 (running) edits `verify-cli-presentation.adoc` and `cli/ux/verification.adoc`. Whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Ports of this plan:** mock web port `22570`, app port `22571` (`AGENTS.md` § Ports); stop only what you started. The plan runs the terminal tests through the build seam; no timer wait in a test.
- **ZERO Sonar findings:** the pull request carries 0 open new-code issues; state the number read at the merge head.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more; Sourcery is out of quota to 2026-12-21.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the mutated line PER TEST, the runtime file and line of deliverable 5, and every unmet Done-when; `deliverables_done` counts only fully met deliverables. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: `15-overview.adoc:42-43` and `:359-366` say `? help` and `q leave` are kept before the level's remaining keys and the line ends with `? more`, which the new `TuiKeyRegistry.fit` no longer does — read at `doc/design/terminal-client/15-overview.adoc:42-43,359-366`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
  - verdict: corroborated | checked_at: 51b2fe3b | by: ui-improvements/staging | rescoped: n/a | evidence: the design lines re-read by the orchestrator at origin/main and the fit behaviour by a read-only leaf (landings/PLAN-254.md D-4)
- OBSERVED: `ChatRevisionText.line(..., planPaused)` forces on-start text for a paused plan; the spec of PLAN-254 said the behaviour pre-existed — read at `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java:37-47`
  - verdict: corroborated | checked_at: 51b2fe3b | by: ui-improvements/staging | rescoped: n/a | evidence: `git show origin/main:` read by the orchestrator (`:37`, `:41`, `:45-47`)
- OBSERVED: `PmOperator.helpOrVersionRequested` exists at `:227` and is token-based — read at `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:180,227`
  - verdict: corroborated | checked_at: 51b2fe3b | by: ui-improvements/staging | rescoped: n/a | evidence: `git show origin/main:` grep by the orchestrator shows the call at `:180` and the definition at `:227`; the token-based reading is the leaf's (re-read by the plan)
- OBSERVED: `AnswerChatTest` holds `rejectDropsTheProposal` only; the answered-elsewhere, hold-release and Ctrl+C paths have no test, and `StartChatDativeTest.dialogueCarriesTheDative` proves one of six carrier lines — read at `pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java`, `StartChatDativeTest.java`
  - verdict: corroborated | checked_at: 51b2fe3b | by: ui-improvements/staging | rescoped: n/a | evidence: the run's own landing message admits the first and a read-only leaf read both tests
- HYPOTHESIS: the reports, system, epic, explorer and ended footers at 80 columns keep `q leave` and never carry `? help` beside `? more` — confirm or refute by the proof of deliverable 1 (verify-at-outline)
- HYPOTHESIS: the runtime names the on-start timing for a revision queued on a paused plan — confirm or refute by reading the runtime at `origin/main` (deliverable 5)
- Verify-first clause: line numbers were read at `51b2fe3b` and drift; re-read every anchor at the head before scoping.
  - verdict: unverifiable | checked_at: 51b2fe3b | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/EntryFlowTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartChatDativeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ChatRevisionTextTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/NeedColumnsTest.java`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): the running PLAN-253 and PLAN-255 touch neighbouring documents (documents only, never a block); every other hit is an archived plan.
- Adjacent to: the web final verification PLAN-75 (reads the web records only).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-257-terminal-client-residue-two.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.
