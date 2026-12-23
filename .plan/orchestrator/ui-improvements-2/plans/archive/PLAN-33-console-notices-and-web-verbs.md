# PLAN-33: Console notices, the overdue hold and the web verbs

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-22 by the orchestrator on the operator's word ("stage it"). It is the Deliverable 6 that PLAN-23 did not ship: PR #903 (`25c2cd8f`) merged without it (`landings/PLAN-23.md`, Open Defects G14 item 1). The clauses of that deliverable are carried here, split into six deliverables and re-grounded at `23666a1d`. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.

## Objective

**Findings (10)** of `doc/claude_review/ux/terminal-assessment-2026-12.adoc`: TE-129 (major), TE-130 (major), TE-131 (major), TE-132 (major); minor: TE-124, TE-126, TE-137, TE-141, TE-143, TE-145.

**What a person sees today.** Every terminal gets the OSC 9 notification sequence, whether it shows one or not, and `console.notify=false` does not switch it off. A notice that arrives while a dialogue reads is printed into the dialogue's prompt line. An overdue plan reads "another reason" and opens `plans` instead of its hold. `web copy ssh` says "the text is above" and printed nothing. `web qr` shows an old code as valid for another ten minutes. `web enable --lan` opens the network listener without a question.

**What this plan ships.** The notices and the web verbs behave as decided, and the client contract knows the hold `overdue` with what it awaits. PLAN-24 Deliverable 3 (TE-160, the overdue hold's acts) consumes that contract and waits for this plan.

## Deliverables

1. **The hold `overdue` in the contract, the mock and the needs (TE-131)**
   - What: `overdue` is added to `HoldKind`, `NeedsOperatorKind` and `EventKind` beside `stalled`, with its catalogue keys in `en` and `de`: the notice, the badge, the hold's title and kind word, the short need word and the act word (_Check_ / _Nachsehen_, the group _Unblock_). `HoldRecord` gains the two members of the core specification's hold record that it lacks and that PLAN-24 needs: `since`, and `awaited` with `kind`, `id`, `since`, `duration` and `last_change`, the last two absent where none is known. The mock serves one overdue hold with `awaited` and the acts `observe_now`, `cancel_run` and `end_plan`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: `HoldKind.fromValue("overdue")` and `NeedsOperatorKind.fromValue("overdue")` answer the new constant, and the event `hold.opened` of kind `overdue` raises the overdue notice with the command `plan <id>` (`epic <id>` for an epic's); each fails at `23666a1d`; the Javadoc of `HoldKind` names six kinds; a parameterized test covers every `HoldKind`: its notice, badge, short word, act word and command exist in `en` and `de` and none falls to `another reason`; a `HoldRecord` with and without `since` and `awaited` survives the JSON round trip, and a record without them still reads; the mock's overdue hold is a scenario state of its own, so that the need counts other tests, captures and the web suite read from `running-work` stay as they are; `observe_now` keeps the hold or releases it as the state scripts it, and `cancel_run` releases it; the terminal's texts and keys for these two acts are PLAN-24's and are not built here (evidence order: `test-first`).
2. **Desktop notifications only where the terminal shows them (TE-129)**
   - What: OSC 9 is sent only when the shared decision `TerminalCapability` allows it and `TERM_PROGRAM` is `iTerm.app`, `WezTerm` or `ghostty`; everywhere else neither a notification nor a bell. `console.notify` is read from the machine configuration; `false` sends nothing.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a parameterized test sends one notification for each of the three terminals, and no byte for `tmux`, `vscode`, `Apple_Terminal`, a missing `TERM_PROGRAM`, `TERM=dumb`, `TERM=dumb-color` and a pipe; with `console.notify=false` nothing is sent on an allowed terminal; a missing or malformed configuration keeps the default `true`; the test goes through the console's event handling and not only through the helper, and it fails at `23666a1d`; the section _Notifications_ of `04-console.adoc` states this rule in the same pull request (see _The design follows the decision_ below) (evidence order: `test-first`).
3. **No notice inside a dialogue (TE-130)**
   - What: While a line dialogue of the console reads, whatever the event stream would print is held. When the dialogue ends, a notice about an item that this dialogue answered is dropped, the others are printed in the order they arrived, at most five, and the rest becomes one catalogue line that names how many more were held.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: during the dialogue the terminal receives no byte of the held line, and after it the notice stands above the prompt; the test fails at `23666a1d`; it covers every read the console starts (the entry, the onboarding, a project's setup, an operator verb with a dialogue such as `answer`, the project selector and the find field) and every line the event thread writes: the needs notices, the pairing line, the fresh code and the two connection lines; with seven held notices five are printed and one line names two more; a held notice is dropped only when the dialogue itself sent the answer for that item, matched by scope and id (`fix-relay/Q-007` answered leaves `other-plan/Q-007` standing, and an answer from another console or the web app drops nothing); nothing is lost or printed twice when a notice arrives while the dialogue ends; an exception and `Ctrl+C` out of the dialogue release the held notices too; the hold of the full-screen view (`ConsoleNoticeBuffer`) keeps its behaviour; the desktop notification of Deliverable 2 is sent once, when the item arrives, and not again at the release; the allowlist entries `console-80x24-en` and `cleanup-80x24-en` are removed from `colour-rule-allowlist.txt` and `AttributeColourCheckIT` is green without them (evidence order: `test-first`).
4. **Leaving the console, and one `Ctrl+C` for one reader (TE-124, TE-126)**
   - What: `exit` warns about open questions as `Ctrl+D` does, and the warning counts anew after the person went on working. One `Ctrl+C` is handled by one reader.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: with an open question the first `exit` prints `operator.console.exit_open` and stays, the second leaves, `exit` and `Ctrl+D` count together, and a command run in between starts the count again; without an open question `exit` leaves at once; the exit code stays `0`; for TE-126 the cause is found first: a test on a pseudo-terminal shows one `Ctrl+C` in a decision chat leave the chat and stay at the held decision prompt, and one in the onboarding return to the console's prompt without the line `exit or Ctrl+D leaves the console`; the fix sits where the cause is, and a pending interrupt is cleared nowhere without a test that needs it; if the double handling cannot be reproduced at the head, the attempts are recorded in the landing as "no longer holds" and nothing is built for it (evidence order: `test-first`).
5. **`web copy`, `web qr` and `web pair` say what is true (TE-132, TE-137, TE-141)**
   - What: `web copy` copies the open pairing URL and `web copy ssh` the ssh command, and both print the text on every terminal. The validity shown is the runtime's. The console's `web pair` takes `--label` and prints the QR code. No verb of the shell replaces an open code by surprise.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: `web copy` and `web copy ssh` print the copied text above `operator.console.copy_done`, with OSC 52 where `TerminalCapability` allows it and without a claim to have copied where it does not; `web qr`, `web pair`, the entry's ways in and the fresh code after a pairing show the time that follows from `expires_in_seconds` at the moment the code was issued, so a code issued nine minutes ago shows the same time as at the start (a test with a fixed clock moves it between the two displays), and an expired code is not shown as valid; the console's `web pair --label "My phone"` and `--label=…` send the label, quoted words included, and print the QR code; the shell verb `web qr` sends no `POST /api/v1/web/pairings` any more: the runtime keeps only the code's digest, so the shell cannot show the open code, and `01-commands.adoc` lists the verb for the console only; the shell answers it with the three texts that name `web pair` and the console; `operator.web.ways_in` and `help` stay true; each test fails at `23666a1d` (evidence order: `test-first`).
6. **The network listener asks first, and "this machine" means this machine (TE-143, TE-145)**
   - What: `web enable --lan` asks before it opens the listener, with _no_ as the answer of `Enter`, and then shows the LAN pairing URL with its QR code and the certificate fingerprint. The desktop entry and `web open` count a device as a browser of this machine only when it is `paired_by: open`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-security, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: `web enable --lan` prints what `05-transcripts-entry.adoc#t-entry-other` shows (what it serves, the certificate, what it means, how to undo it) and asks; `Enter`, `n`, `Ctrl+C`, `Ctrl+D` and a run without a terminal send no request and say that nothing was opened; `--yes` answers the question, as `web devices revoke` has it, and is documented in `01-commands.adoc`; after a yes the output has the LAN URL with the code, its QR code, the validity and the fingerprint; when the listener does not open, the three texts name the cause and `pm-operator config set web.lan_port <port>`, and no code is issued; when the listener opened and no code was issued, the reason is printed and not swallowed; `web enable` without `--lan` asks nothing, as today; `EntryFlow.findPairedBrowser` answers no device for `paired_from: loopback` with `paired_by: pair` or `entry`, and the device for `paired_by: open`; the tests fail at `23666a1d`, except those for `web enable` without `--lan` and for the device `paired_by: open`, which hold there (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing" in this text is that run's landing file.
- **One pull request.** The estimate is 65 to 80 files. If it nears 90, Deliverables 5 and 6 are part 2 of a split as the skill runs it (_Setup_ 1).
- **The old branch is a reference, not a base.** The local branch `rescue/plan-23-d6` holds the first build: commit `62cae2fc` (53 files, base `07f4f02d`). Read it with `git show 62cae2fc -- <path>`. Do not merge or cherry-pick it: 30 of its 53 files changed on `main` since. Never delete or push the branch. Known faults in it, which this spec's Done-when rules out: held notices are matched by the bare id, and an answer event with the channel `cli` or none counts as the dialogue's own; the fresh code and the connection lines are not held; `Thread.interrupted()` is added in about ten places without a reproduced cause; a failed LAN pairing is swallowed; the overdue item was added to the shared `running-work` needs, which moved the counts of other tests.
- **The design follows the decision.** `doc/design/terminal-client/04-console.adoc` (_Notifications_) names OSC 9, 777 and 99 and the bell for every other terminal. The operator decided otherwise on 2026-12-14 ("all as proposed": the three terminals, no bell). Deliverable 2 builds the decision and rewrites that section and its table. _A Question During a Dialogue_ in the same document and its transcript in `05-transcripts-entry.adoc` describe one line at the next state and the key `!`. The decided policy holds the notices until the dialogue ends; the two places state that, and `!` inside a dialogue is kept there as an open item, not built.
- **The assessment is the yardstick (the operator, 2026-12-14).** Before each deliverable, re-read the cited lines of its findings at the head; a finding is a lead, and one that no longer holds is recorded, not built. A design question that changes behaviour and that neither this spec nor the documents answer is the operator's: pause and ask. An either/or item takes the default this spec states, and the choice goes into the landing.
- **The landing carries a TE table:** one row for each of the ten findings with its test name or its "no longer holds" record. A finding without a row blocks the merge.
- **German.** A new `de` string follows the one German rule set of PLAN-11 (du-imperative; the glossary Task = Aufgabe, Finding = Befund, Role = Rolle; runtime text stays the runtime's and is labelled). Texts follow the three-text rule (what happened, why, what to do) and live in the catalogue in `en` and `de`.
- **Proved by captures.** Screens are proved with `ScreenCaptureIT` (goals `-pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb`: a released notice, the "more were held" line, the overdue notice, `web copy`, `web pair` and the LAN question. The new set is `console-notices.txt`; `PLAN-33.txt` exists and belongs to an older plan. The captured lines are read and quoted in the landing.
- Build goals, run as the skill says (_Builds_, never `./mvnw`): `verify -pl pm-operator -am` while working, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20330`, app `20331`; an end-to-end build passes them as `-Dpm.mock.webPort=20330 -Dpm.web.port=20331`, because the build server drops environment variables. `pm-web-app` and `pm-web-e2e` are not changed here.
- **Traceability.** The rows of `doc/Traceability.adoc` whose built behaviour changes, and the implementation watch where it names it, are updated in the same pull request (the skill `traced-implementation`).
- **No new dependency or plugin.** The code and test standards of `CLAUDE.md` apply as they stand. Pre-1.0: no shim, so a changed record constructor changes its callers.
- ZERO Sonar findings on the new code; state `sonar_open_new_issues=N` in the landing (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the skill (_Gates_ 3 to 6).
- Write-set discipline: the main checkout is never edited. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: `HoldKind` has five kinds and `NeedsOperatorKind` twelve plus `OTHER`, none of them `overdue`; the catalogue has only `overview.needs.overdue` — read at `23666a1d` in `pm-api/src/main/java/de/planmarshall/api/control/HoldKind.java`, `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java` and `pm-api/src/main/resources/messages/overview.en.properties:19`
- OBSERVED: `HoldRecord` has neither `since` nor `awaited`, while the core specification's hold record names both — read at `23666a1d` in `pm-api/src/main/java/de/planmarshall/api/control/HoldRecord.java:42-57` and in `pm-mcp-core` `doc/specification/state-catalogue/01-conventions-generic-conditions.adoc:282`
- OBSERVED: `PmConsole.notify` is initialised to `true` at `PmConsole.java:177` and set nowhere else; `notifyOperator` (`:1775`) writes OSC 9 wherever `oscEnabled()` holds and rings no bell — read at `23666a1d`
- OBSERVED: `printNotices` and `printAboveIfOpen` print whether or not a dialogue reads; only an open full-screen view holds a notice (`ConsoleNoticeBuffer`) — read at `23666a1d` in `PmConsole.java:1335-1345` and `:1460-1470`
- OBSERVED: `exit` breaks out of the loop without the check that `handleControlD` makes, and `controlDCounter` is only ever incremented — read at `23666a1d` in `PmConsole.java:370-376` and `:424-432`
- HYPOTHESIS: one `Ctrl+C` handled by two readers comes from a pending second interrupt — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` and `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`, at every `catch (UserInterruptException …)` (verify-at-outline)
- OBSERVED: `copySshCommand` prints the text only where OSC is off; `printWebQr` shows now plus ten minutes; `WebCommand.QrCommand` issues a new code — read at `23666a1d` in `PmConsole.java:1050-1090` and `WebCommand.java:274-300`
- OBSERVED: the runtime answers `expires_in_seconds` with an issued code — read at `23666a1d` in `pm-api/src/main/java/de/planmarshall/api/entry/PairingResource.java:38`
- OBSERVED: `EnableCommand.call` sends the request for `--lan` without a question, and `findPairedBrowser` accepts `paired_from: loopback` — read at `23666a1d` in `WebCommand.java:139-146` and `EntryFlow.java:767-785`
- HYPOTHESIS: the runtime can tell a code issued by the entry or `web open` from one issued by `web pair`, so that a device ever becomes `paired_by: open`; the client sends `{}` or a label and names no verb — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java` § `issuePairingCode` against `plan-marshall-documentation` `doc/specification/cli-and-security/03-web-server.adoc` (_Issue_, _Redeem_). If the contract has no way to say it, build TE-145 as specified, name in the landing that the desktop entry then issues a code at every start until the daemon records the verb, and file the gap with the landing; do not invent a wire field (verify-at-outline)
- Verify-first clause: read every line cited above again at the head the plan starts from; PLAN-28 may have landed in between and moves `MockRuntimeEngine.java` and `OverviewFormatting.java`.

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/HoldKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/HoldRecord.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/AwaitedRecord.java` (new; the name is the lane's)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java`
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` [append]
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties` [append]
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties` [append]
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties` [append]
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/control/ControlRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/event/EventKindTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/overview/NeedsAndFindContractTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json` [append]
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNoticeHold.java` (new)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalNotifier.java` (new)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewGroup.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeHoldTest.java` (new)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/TerminalNotifierTest.java` (new)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNeedsNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleBehaviourTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleEventsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputPromptsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/EntryFlowTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateScopeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorVerbsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/ActionMenusTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/ActionsCatalogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/MnemonicCollisionTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/InterruptDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/WebPairDialogueTranscriptTest.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/colour-rule-allowlist.txt`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/console-notices.txt` (new)
- OBSERVED: `doc/design/terminal-client/01-commands.adoc`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `doc/design/terminal-client/05-transcripts-entry.adoc`
- OBSERVED: `doc/Traceability.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-23, PLAN-26
- PLAN-24 follows this plan: its Deliverable 3 consumes the hold kind, `since` and `awaited` of Deliverable 1. PLAN-27 follows all terminal plans.
- Overlap: PLAN-28 (running) shares the mock engine, the scenario `running-work.json` and the overview's formatting; whichever merges second merges `origin/main` and re-reads the other's change there.
- Adjacent to: PLAN-32 (the web identity marks) changes no file of this plan; the web app already reads `overdue` (`pm-web-app/src/lib/stores/attention.ts`) and stays untouched; `bundle_drift` has no owner and is not added.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-33-console-notices-and-web-verbs.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
