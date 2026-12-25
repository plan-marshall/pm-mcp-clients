# PLAN-38: Nothing typed is lost, a secret is never echoed, and the seventh phase has a name

epic: ui-improvements-2
workstream: WS-06

> Staged plan spec, one shippable unit. Staged 2026-12-24 at the `analyze` of PLAN-35. It is the ONE shared leftover plan of the leftover rule for what no staged plan could take: one sentence of a design document that is not true (`landings/PLAN-35.md`, L3-2), typed text the terminal loses (found the same day while the unstable tests were read), the parameter type `secret` (`epic.md` § Open Defects G24), the unstable tests of `pm-operator` (§ Open Defects G25) and the seventh phase (`CC-V-02`, `UC-V-06`, decided by the operator on 2026-12-15). PLAN-27 is at its cap of eight, PLAN-37 is the web microphone, PLAN-3 is parked. A later leftover fills this plan while it is staged.
>
> What is NOT here, and why: the held prompt that is printed again once a reply ends (decided 2026-12-15) sits in `AnswerCommand`, which PLAN-24 is changing, so it is read again after PLAN-24; the minors of PLAN-35 stay in its landing record.

## Objective

Five leftovers. (1) When a reply of a chat ends while the operator types, the half-typed line is gone, although the console's design says that nothing typed is lost. (2) Core marks a secret parameter by its type since `86d246ef0`; the terminal knows secrets by their names only, so a secret with another name would be echoed and kept in the history. (3) The highlight of the terminal's activity level moves to another entry when the journal gave up older ones, although its document says it stays. (4) Tests of `pm-operator` fail now and then and cost lanes a run, a queue slot and once the build of `main`. (5) Core's lifecycle has the phase `sanity-check`; both clients show it as unknown.

## Deliverables

1. **A half-typed line survives the end of a reply**
   - What: While the role writes, `ChatStreamFollower` reads lines on a thread of its own. When the reply ends, `joinInputThread` (`:418`) raises an interrupt to end that read, and `readWritingLine` (`:447-463`) drops the text typed so far, because it ignores the exception's partial line; `PmConsole.java:410-421` shows how it is kept. The text typed so far goes into the next first line, where the operator goes on typing; it is never sent and never becomes an answer. Lines already entered keep today's rule (held in order, offered as the next first line) and stand before it. A `Ctrl+C` of the operator keeps today's meaning. `19-actions.adoc:448` says what happens to a line that is not entered yet.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test types a part of a line, lets the reply end and finds that part in the next first line with nothing sent, and fails at c2b1d23e; the same with an entered line before it, both in order; a test shows that `Ctrl+C` while the role writes does what it did before (evidence order: `test-first`).
2. **A parameter of the type `secret` is read as a secret**
   - What: The rules are core's (`doc/specification/hypermedia-format/02-link-grammar.adoc#secret-parameters` in `plan-marshall/pm-mcp-core`): `secret` with the optional length range of `text`, no `list<secret>`, masked entry, no history, no log, no draft, the value in the one request only, and a client that does not know a type refuses the link instead of asking for a text. `StateDialogue.ParamType.parse` (`:1044-1068`) keeps any scalar, and `askScalar` (`:750`) reads it with echo unless the parameter's NAME looks like a secret (`:769`). The type `secret` goes to `askSecret`; a value outside its length range is refused at the prompt without repeating it; a scalar the grammar does not name, and `list<secret>`, refuse the link with a text of the catalogue before anything is asked. The check of the name stays as a second guard. No operator act declares a `secret` today, so the tests bring their own link.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-security, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test answers a link with `value: secret[8..200]` and finds the value in the request and neither on the screen nor in the history, and fails at c2b1d23e; a value that is too short is refused and not shown; a link with an unknown scalar and one with `list<secret>` are refused before a question, and fail at c2b1d23e; the refusal has a literal line in `en` and `de` (evidence order: `test-first`).
3. **The highlight of the activity level stays on its entry**
   - What: `WorkerActivityLevel.rows` names a row by the entry's index in the list (`:42,333`), and `TuiViewStack` keeps the selected name. When a new read answers a journal that gave up its oldest entries, the same index is a later entry. The row is named by what identifies the entry (the key by which `openedEntries` already knows an opened one), so that the highlight stays on the entry; when that entry is gone, it goes to the nearest one left. The rule for the last row (it follows the newest entry) stays. `16-plan-view.adoc:123` is then true as written.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test selects an entry, answers a new read without the first entries and finds the same entry selected, and fails at c2b1d23e; an entry that is gone leaves the nearest one selected; an entry without a position is still opened and selected as today (evidence order: `test-first`).
4. **The unstable tests of `pm-operator` have a cause and a cure**
   - What: Each of these failed at least once in CI in December and passed when repeated: `InterruptKeyTest.takesOneKey` (the build of `main` at `c2b1d23e`: `take` looks 20 ms for a key the virtual terminal may hand on later), `ConsoleWebVerbsTest.anExpiredCodeIsNotShownAsValid`, `WorkChatDialogueTest.heldLinesAreKeptInOrder` (`[alpha, beta]` without `gamma`; perhaps Deliverable 1's fault, because a prompt drawn again counts as a line that was read), and the removal of a directory that is not empty at the end of a test of `WorkChatDialogueTest`. For each one the lane finds the cause by reading and by a test that provokes it, then removes it: a fault of the product is fixed in the product, a fault of the test in the test. No repeated run, no longer time limit in place of a cause, and no wait that only passes time. Where no cause is found, the landing report says what was tried, and the test stays as it is.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:persona-module-tester
   - Persona: plan-marshall:persona-module-tester
   - Done when: the landing report has one row for each of the four with its cause, the proof (the change that makes it fail every time) and the cure, or what was tried; each cured test waits on the condition it needs (evidence order: `tests-after`).
5. **The phase `sanity-check` has its name in both clients**
   - What: `doc/design/shared/texts-and-languages.adoc:160` names seven phases with `phase.name.sanity-check`, and core's lifecycle has that phase between `execute` and `finalize`. The catalogue holds six (`common.{en,de}.properties:427-432`), `PhaseLabel.svelte:7-14` draws six, and the terminal falls back to its word for unknown (`AnswerCommand.decisionPhase`). The key comes in both languages (the word is the same), `PhaseLabel` knows seven in the workflow's order, and a plan of the mock stands in that phase, so that both clients can be seen with it. The phase keeps the neutral workflow icon: a new drawing is a design decision and not part of this plan. Two places name the phases of the window in which a chat may change a plan, `WorkChatDialogue.proposalMayCome` (`:1127`) and the mock (`MockRuntimeEngine.java:1418`); the lane reads in core whether `sanity-check` belongs to it and lets both say the same.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `MessageCatalogueTest` holds the seventh word in `en` and `de`, and fails at c2b1d23e; `PhaseLabel.test.ts` draws `sanity-check` by its word, and fails at c2b1d23e; a scenario test finds the mock's plan in that phase; a terminal test prints the word for a decision asked in it, and fails at c2b1d23e; the report quotes the sentence of core that settles the window (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **A secret in a test is made up.** It comes from `Generators`, and no failure text of a test prints it.
- **German.** A new `de` string follows the German rule set of the catalogue (du-imperative, the glossary); the phase words stay as they are in both languages.
- Order: Deliverable 1 before 4; the others are independent.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20380 -Dpm.web.port=20381`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20380`, app `20381` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1).
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `readWritingLine` catches `UserInterruptException _` and returns `null`, and `joinInputThread` raises the interrupt when a reply ends (`ChatStreamFollower.java:418-463`) — read at `c2b1d23e`
- OBSERVED: `askParam` asks for a secret by the parameter's name only, and `ParamType.parse` keeps any scalar (`StateDialogue.java:718-732,769-778,1044-1068`) — read at `c2b1d23e`
- OBSERVED: the row's name carries the entry's index (`WorkerActivityLevel.java:42,333`), and `TuiViewStack.applyFilter` keeps the selected name when a row has it (`:68-87`) — read at `c2b1d23e`
- OBSERVED: `InterruptKey.take` looks 20 ms (`WAIT_MILLIS`), and the test calls it right after typing — read at `c2b1d23e`
- OBSERVED: `phase.name.*` has six keys in both languages and `PhaseLabel.svelte` six phases — read at `c2b1d23e`
- HYPOTHESIS: `heldLinesAreKeptInOrder` lost `gamma` because the prompt was drawn again and counted as a line that was read, so the reply ended while `gamma` was half typed — confirm or refute in Deliverable 4
- HYPOTHESIS: `anExpiredCodeIsNotShownAsValid` fails because `ConsoleSession.awaitPrompt` (`:174`) accepts a prompt that was already on the screen — confirm or refute in Deliverable 4

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` (the next first line; the window of a chat's change)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/InterruptKey.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ChatStreamFollowerTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueSecretTest.java` (new, beside `StateDialogueRolesTest`)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/InterruptKeyTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleWebVerbsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleSession.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/WorkerActivityLevelTest.java`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/MessageCatalogueTest.java`
- OBSERVED: `pm-web-app/src/lib/components/PhaseLabel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PhaseLabel.test.ts`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- OBSERVED: `doc/design/terminal-client/19-actions.adoc`

## Dependencies and Sequencing

- Depends on: none
- PLAN-24 changes `WorkChatDialogue.java`, its test, the mock and `running-work.json`; PLAN-36 changes `StateDialogue.java`, the mock and the two catalogues. The places are others; whichever merges second re-reads the other's merge.
- PLAN-27 runs after PLAN-24 and re-reads the captures.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-38-terminal-input-secret-and-sanity-check.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
