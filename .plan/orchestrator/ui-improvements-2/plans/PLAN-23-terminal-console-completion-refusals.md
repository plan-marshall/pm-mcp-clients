# PLAN-23: The console: prompt, status block, numbered needs, completion, refusal texts

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-6 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-006`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): the completion script is a static printed script and no install artefact of this repository (D4); the hold kinds are added unconditionally (D6); the last list, the held-notice policy, `needed(view)` and the console-completer pin test are defined; the unnamed findings are named; a PR-size stop number of 90 files; the web hold-kind rename and PLAN-11 are preconditions.
>
> Sixth pass (2026-12-15): Expected Surface names the `tui/*` and system-view files that `needed(view)` touches and the `pm-mock-runtime` scenario files of the renamed-kind fixtures; TE-160 is PLAN-24's (consumed here only through the hold-notice contract); Deliverable 4 carries TE-127 itself, not only its second half.

## Objective

**Findings (35):** TE-121 (major), TE-129 (major), TE-130 (major), TE-131 (major), TE-132 (major), TE-133 (major), TE-134 (major), TE-135 (major), TE-136 (major); minor and polish: TE-122, TE-123, TE-124, TE-125, TE-126, TE-127, TE-128, TE-137, TE-138, TE-139, TE-140, TE-141, TE-142, TE-143, TE-144, TE-145, TE-146, TE-147, TE-148, TE-149, TE-150, TE-151, TE-152, TE-153, TE-292, TE-293.

**What a person sees.** `Tab` offers the same 27 verbs at every position and nothing after `answer Q-`; JLine's typo menu shows English headings in magenta, even under `NO_COLOR`. The prompt badge takes 64 cells. A mistyped verb at the console is told to run `pm-operator --help`; a shell usage error is told to run `help`, which exists only in the console. Pushed notices are OSC 9 on every terminal and print into nested dialogues. Refusals do not name the id.

**The agreed design.** The agreed design, section _The Console_ (decisions 6, 7, 8, 9, 13): the greeting's two-line status block, the prompt `pm !18 ›`, one-line notices, `Enter` on an empty prompt reprints the block; `needs` numbered, `answer <n>` valid for the last list with the stale-list refusal; completion from picocli's model with descriptions and live ids, waiting first, headings in the product's language; a bash and zsh completion script printed at run time by `pm-operator completion <shell>` (picocli's `AutoComplete`, in the core `picocli` jar that `pm-operator/pom.xml` already declares). The command prints a static script; this plan does not install it (the installer is not in this repository: the install artefact is recorded in the landing report and handed to the installer's owner (not a leftover plan item), decided 2026-12-15).

## Deliverables

1. **The prompt, the status block, the notices**
   - What: The prompt, the status block, the notices. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: capture lines of the greeting, a pushed notice and an empty `Enter` at 80/120 `en`/`de` (TE-134 the lifecycle in the prompt, TE-136 the recommendation in the question notice, TE-146 the badge prompt fitted to the width); the question notice prints the catalogue's scope word, not the wire word (TE-138, shared root R8 of the assessment: the wire scope word is printed instead of a catalogue word); the waiver notice has its reason line and the stalled notice its command line (TE-144); the event stream reconnects with `Last-Event-ID` and a back-off (TE-139); the window title carries the badges that fit and is never cut mid-word (TE-151) (evidence order: `test-first`).
2. **Numbered needs and the stale list**
   - What: Numbered needs and the stale list. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: tests: `answer 6` acts on line 6 of the last list, which is the most recent printed `needs` page in this console session (a `needs` printed again replaces it; a list from an earlier session is none); a changed list is refused with the three texts and printed again; ids always work. The numbers belong to the decisions design (decision 7) and carry no TE of their own; the printed form of the needs (TE-62) is PLAN-21's Deliverable 5, which prints the number as reserved width and keeps its 80-column test (evidence order: `test-first`).
3. **Completion**
   - What: Completion. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a completer test per position (after a verb, an option, `answer `, `plan `, `--project `) asserts the candidates, their descriptions and the waiting-first order; the typo menu's headings come from the catalogue and carry no colour (TE-121 wrong candidates offered, TE-122 dialogue answers kept out of the history, TE-123 no verb completer in dialogue reads, TE-125 the typo menu's headings, TE-128 the reverse-search label). The pin test of `PmConsole.java:171` (`OperatorVerbsTest.consoleCompleterMatchesOperatorVerbs`, which asserts the installed completer is the registered registry) is rewritten, not deleted, for the picocli-model `ConsoleCompleter`: the installed completer is the `ConsoleCompleter` built from the picocli model and its candidates at the empty position equal the registered verbs (evidence order: `test-first`).
4. **The shell completion script**
   - What: The shell completion script. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: TE-127 (the completion script itself, which the console and the shell lack today) is built as follows: a runtime command `pm-operator completion bash|zsh` (`CompletionCommand`, new) prints a static script from picocli's model with `picocli.AutoComplete`, which is in the core `picocli` jar that `pm-operator/pom.xml` already declares: no build step, no plugin, no new dependency; the zsh script is the bash script plus a `bashcompinit` preamble; a test runs the command and syntax-checks the bash output with what exists on the machine, and for zsh checks the preamble and the script's syntax with what exists (a skipped syntax check where no zsh is installed is recorded in the landing report, the preamble check is not skipped); the command works in the native binary; nothing is installed by the installer and there is no installer test: the install artefact (TE-127's second half) is recorded in the landing report and handed to the installer's owner (not a leftover plan item), and the specification's installer section names the command only (evidence order: `test-first`).
5. **Usage hints and refusals per context**
   - What: Usage hints and refusals per context. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the console says `help`, the shell `pm-operator --help` (shared root R5 of the assessment: the usage hints are chosen without knowing whether the console or the shell runs the verb; TE-133, TE-135, TE-153); refusals name the id and a listing verb; `config set` and the too-narrow fallback written to the three-text rule, this plan owning the too-narrow text (TE-293), which PLAN-25 consumes (PLAN-25 follows PLAN-23 and only uses what lands; PLAN-25's TE-224 is dropped as covered by TE-293): this deliverable defines `needed(view)`, the width API that returns the narrowest width a view's layout needs, in cells, and the text prints that number and the actual width, for every full-screen view including `system`; the test `TooNarrowTextTest` (new) asserts the text for each view at a width one cell below `needed(view)` in `en` and `de` (TE-147, TE-148, TE-292, TE-293); `pm-operator --help` says that the program without a verb opens the console (TE-149); `help exit` and `help tui` answer instead of refusing (TE-150); the console `help` prose is wrapped to the width (TE-152); `web` without a sub-verb prints the ways in again (TE-140); a verb before the onboarding is refused with the web app as the second way (TE-142) (evidence order: `test-first`).
6. **Notices on any terminal, never inside a dialogue**
   - What: Notices on any terminal, never inside a dialogue. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: OSC 9 is sent only when the shared terminal-capability decision that PLAN-26 builds passes (the existing dumb rule: `TERM` `dumb` or `dumb-color`, or no tty, means no notice) and `TERM_PROGRAM` is on the allowlist `iTerm.app`, `WezTerm`, `ghostty`, which is all this plan adds on top of that decision; everywhere else no notice and no bell (TE-129); `console.notify=false` is honoured, which `PmConsole.notifyOperator` ignores today (TE-129); a notice never prints while a dialogue reads: it is held, then released when the dialogue ends (TE-130); this plan owns the hold-notice contract, shared root R4 of the assessment (TE-131 is this plan's; TE-160, the hold kinds shown in the terminal, is PLAN-24's finding and is consumed by PLAN-24 TE-160 through this contract, not a finding of this plan), and the specification is the authority for the hold kinds: `runtime-model/01-processes-and-transport.adoc:381` of `plan-marshall-documentation` names `integrity_hold`, `stalled`, `overdue`, `condition`, `held`, `landing_failed`, `waiver_request` and `operator_wait`. The terminal kinds are added unconditionally and without a shim: in `HoldKind` and `NeedsOperatorKind` of `pm-api` (today `integrity_pause` in both, no `overdue`) `integrity_pause` becomes `integrity_hold`, `overdue` is added, `EventKind`, the catalogue keys, the fixtures and the tests carry the new names, and `overdue` joins PLAN-21's _Unblock_ group (verb _Check_ / _Nachsehen_); the lane does not look for a sibling checkout and does not wait for a daemon confirmation. The web side of the same rename (`integrity_pause` to `integrity_hold`, `waiver` to `waiver_request`, `waits_for_you` to `operator_wait`, `overdue` and `bundle_drift` added in `pm-web-app`) is not part of this plan: it is the web hold-kind rename (run directly, skip-bot-review), a precondition. A notice about an item the dialogue itself answered is dropped when the dialogue ends; the other held notices are released in order, at most N = 5, and any beyond that collapse into one catalogue line naming how many were held. The contract is built here with a test per kind, including the held-notice policy above, and PLAN-24's Deliverable 3 consumes exactly that; `web copy` prints what it copies (TE-132); `exit` warns like `Ctrl+D` (TE-124); one `Ctrl+C`, one reader (TE-126); the `web` verbs' findings: `web qr` shows the real expiry (TE-137), the console's `web pair` honours `--label` and prints the QR code, and shell `web qr` does not kill a code in use (TE-141), `web enable --lan` asks first and prints the LAN pairing URL (TE-143), a device paired through a loopback forward does not count as a browser of this machine (TE-145); each deliverable removes the allowlist entries of the screens it fixes (the console and its notices) in its own commit; the colour check (`AttributeColourCheckIT`) is green with those entries gone (evidence order: `test-first`).
7. The designer mock's malformed-override test can fail, and every reseed path validates first
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-16 from the landing analysis of PLAN-7, PR #871 merged as 9ff95f7b; read by the orchestrator's leaf, re-read at that merge, and re-read again at this plan's head before the test is written.) goToStateRejectsMalformedDesignerOverridesIntact of MockRuntimeEngineTest claims that a refused goto leaves state and registry untouched, yet it stays green when the DesignerRegistry.validateSeed call is removed from goToState, because DesignerRegistry.init builds its seed before it clears and the catch of IllegalStateException restores the fixture state; the test also asserts nothing about the decision and device stores or about decision.closed events, which are what the validation protects. The test is made able to fail: after a refused goto the other stores and the event stream are asserted unchanged, and it fails when validateSeed is removed (evidence order: mutation-after). setScenario and reset validate the designer seed before they replace the active scenario or clear any store, so that a malformed override of a start state leaves the active scenario untouched, as the comment at the start of setScenario states; a test per path fails first against the unvalidated path.

## Standing Constraints

- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text stays the runtime's and is labelled); cited by name, not repeated here.
- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table:** every finding of this plan with its test name or its "no longer holds" record. A finding without one blocks the merge.
- **Either/or items do not stop the lane.** An item left either/or to the lane, or "reported, not decided", takes the stated default; the lane records the choice in the landing report and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). Stopping stays for design questions that change behaviour.
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20230`, app `20231` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **PR-size stop: 90 files.** When the changed files of this plan near 90 (the stop number of PLAN-5), the lane finishes the deliverable under way, splits the last deliverable (6) off into a second pull request or leaves it, and reports that under `## Left for a second plan` in the landing report; it does not build past 90. The orchestrator stages the rest.
- **Traceability.** The plan updates the rows of `doc/Traceability.adoc` that its built behaviour changes, in the same pull request (the `traced-implementation` skill requires it).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: terminal-assessment-2026-12.adoc exists at HEAD (merged in PR #847 as 5d42fb7c); commits 65b6a045 and 5391324c exist; adoc:22 walked at 65b6a045, written on 5391324c; adoc:46-48 captures stay on the operator's machine
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment adoc:263,301 give 245 design sections; adoc:652,678 give 293 findings (1/62/184/46); the 'about 22 of 25 re-read held' figure is not checkable by reading
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/design/terminal-client/01-commands.adoc`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `doc/specification/cli-and-security/01-cli-and-installer.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/HoldKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java`
- OBSERVED: `pm-api/src/main/resources/messages/error.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/error.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java` (new)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java` (new)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerbs.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/QrCodeRenderer.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalNotifier.java` (new)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java` (Deliverable 5: the overview's too-narrow print, `:349`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java` (Deliverable 5: the system view's too-narrow print, `:178`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java` (Deliverable 5: `MIN_COLUMNS`, where `needed(view)` is defined)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java` (Deliverable 5: the width check and the too-narrow print, `:269`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/FullScreenAvailability.java` (Deliverable 5: `operator.tui.unavailable.too_narrow`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`, `SystemLevel.java` and `SystemFormatting.java` (Deliverable 5: the `system` view's own minimum width)
- OBSERVED: `pm-api/src/main/resources/messages/system.de.properties` and `system.en.properties` (`operator.system.too_narrow`), `overview.de.properties` and `overview.en.properties` (`operator.overview.too_narrow`, and the hold-kind keys of Deliverable 6), `control.de.properties` and `control.en.properties` (the hold-kind keys of Deliverable 6)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json` and `running-work.json` (the `integrity_pause` and `waits_for_you` kinds of the fixtures, Deliverable 6)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (`:6829`, the `integrity_pause` comparison) and its tests `ControlScenarioTest.java` and `NeedsAndFindScenarioTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorVerbsTest.java` (the pin test of `PmConsole.java:171`, rewritten)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/TooNarrowTextTest.java` (new)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/DesignerRegistry.java`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-21, PLAN-26
- Precondition outside the plans: the web hold-kind rename (run directly, skip-bot-review) lands before this plan (and before PLAN-21 and PLAN-24); this plan renames the terminal kinds to the specification's names (Deliverable 6) and the web app must read the same names.
  **Status 2026-12-15: landed in part.** The integrity hold is renamed everywhere as `integrity_hold` (PR #860, `144405f9`: `pm-api`'s `HoldKind`, `NeedsOperatorKind` and `EventKind` read `integrity_pause` as the new name and write only the new one, the catalogue keys and texts, the operator, the mock runtime, the web app and the end-to-end tests), which makes the terminal part of that rename in PLAN-23 Deliverable 6 done. Not done, on purpose: `waiver` and `waits_for_you` keep their names (the design `needs-and-find.adoc#reasons` states them and `pm-api` normalises the specification's two spellings), and `overdue` and `bundle_drift` are not added (new kinds with new German texts: `overdue` stays PLAN-23 Deliverable 6, `bundle_drift` has no owner yet). The precondition of this plan is met for the integrity hold; the remaining difference to the specification's names is an open question of the operator, recorded in `epic.md`.
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- PLAN-21 first: the needs' acts and groups, and the overview rows, are PLAN-21's; this plan builds none of them and numbers the needs PLAN-21 builds (Deliverable 2).
- PLAN-26 first: the colour rule and the dumb and pipe rule are built once there, with the one shared terminal-capability decision; this plan's typo menu, notices and prompt use them, and Deliverable 6 only adds the `TERM_PROGRAM` allowlist for OSC 9 on top of that decision. PLAN-26 creates `colour-rule-allowlist.txt`; this plan removes the entries of the screens it fixes (Deliverable 6).
- The terminal run order is PLAN-18 alone first, then PLAN-19 and PLAN-20, then PLAN-11 (a web plan that runs before PLAN-26), PLAN-26, PLAN-21, then PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last. The edges that are declared: PLAN-26 follows PLAN-18, PLAN-19, PLAN-20 and PLAN-11; PLAN-21 and this plan depend on PLAN-26.
- Ownership: this plan owns the console, the too-narrow fallback text (TE-293; PLAN-25 follows this plan and consumes what lands) and the hold-notice contract (R4: whatever the daemon wire settles, TE-131; Deliverable 6), which PLAN-24's Deliverable 3 consumes for its TE-160. The completion script is printed at run time and is not installed by anything in this repository (the install artefact is recorded in the landing report and handed to the installer's owner (not a leftover plan item)).
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-19 (2 code file(s): `EntryFlow.java`, `ChoicePrompt.java`; 2 message catalogue(s)), PLAN-20 (2 code file(s): `ProjectSelector.java`, `WebCommand.java`; 2 message catalogue(s)), PLAN-21 (2 code file(s): `NeedsCommand.java`, `RefusalRenderer.java`; 2 message catalogue(s)), PLAN-22 (2 message catalogue(s)), PLAN-24 (7 code file(s): `AnswerCommand.java`, `ConsoleNotice.java`, `EntryFlow.java`, `PmOperator.java`, `StartPrompt.java`, `WorkChatDialogue.java`, `ChoicePrompt.java`; 2 message catalogue(s)), PLAN-25 (1 code file(s): `PmOperator.java`; 2 message catalogue(s)), PLAN-26 (5 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PmConsole.java`, `PmOperator.java`, `TerminalTitle.java`; 2 message catalogue(s); 1 document(s)), PLAN-29 (1 code file: `NeedsCommand.java`), PLAN-27 (2 document(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-23-terminal-console-completion-refusals.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
