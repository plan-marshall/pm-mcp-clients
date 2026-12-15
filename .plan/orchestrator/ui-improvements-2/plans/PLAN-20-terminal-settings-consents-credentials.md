# PLAN-20: Settings, consents, credentials and devices

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-3 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-003`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): `--project .` defined (the enrolled project containing the directory by git top level, else `project_not_enrolled`) and `--plan ?` (TE-23) built in Deliverable 1; `web devices` stays a plain list ending with `act on one: web devices revoke <n>` (Deliverable 5); `SecretReader` is PLAN-19's, here only a regression guard (Deliverable 3); the colour allowlist of this plan's screens owned by PLAN-26; the Traceability rows updated by this plan; PLAN-26 runs after this plan.

## Objective

**Findings (34):** TE-09 (major), TE-10 (major), TE-13 (major), TE-14 (major), TE-15 (major), TE-16 (major), TE-17 (major), TE-18 (major), TE-19 (major), TE-20 (major); minor and polish: TE-23, TE-32, TE-33, TE-34, TE-35, TE-36, TE-37, TE-38, TE-39, TE-40, TE-41, TE-42, TE-43, TE-44, TE-45, TE-46, TE-47, TE-48, TE-49, TE-50, TE-51, TE-52, TE-53, TE-56.

**What a person sees.** No `config <aspect>` takes `--project`; `--project .` means every project for `status`, `system`, `reports` and `cleanup`, the opposite of the design. `config plan-defaults`, `roles` and `providers` show no current value. At the `credentials rotate|set` confirmation every answer but `b` stores the token; `credentials remove` says `stored`. A consent withdrawal asks the opposite question and never says that it is machine-wide: the wire is `consent:<kind>` and carries no project, so the withdrawal applies to every project; `web devices revoke 3` sends `3` as the id.

**The agreed design.** No part of the agreed design. The refusal texts follow the three-text rule of TC-6.

## Deliverables

1. **`--project` on the aspects, `.` as this project**
   - What: `--project` on the aspects, `.` as this project. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: option tests on every aspect and on `status`, `system`, `reports`, `cleanup`; `--project .` is the enrolled project that contains the working directory, found by the directory's git top level, and a directory that is in no enrolled project is refused with `project_not_enrolled` (a test with a directory outside every enrolled project asserts the refusal key); `--plan ?` offers the live plans as a list in the way `--project ?` does, and a test drives it (TE-09, TE-10, TE-23) (evidence order: `test-first`).
2. **Current values and the non-interactive runs**
   - What: Current values and the non-interactive runs. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: each aspect prints its effective values and their source; `--no-input` and `--yes` runs print what changed (TE-13 to TE-15, TE-39) (evidence order: `test-first`).
3. **Credentials**
   - What: Credentials. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built. The assessment's TE-16 is corrected: the end-of-input answer stores nothing today (`NO_INPUT`), and a test pins it so. At the head `n`, `q`, `?` and an empty answer do store the token; that is the defect this deliverable fixes. The required behaviour is that only `y` stores, and `n`, `q`, `?` and an empty answer store nothing.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the confirmation stores only on yes; `remove` says removed; the header framed; no length echo; the kind asked (TE-16, TE-20, TE-43 to TE-46, TE-50). `SecretReader` itself (echo off, no length shown, end of input, `Ctrl+C`) is built and tested in PLAN-19; this deliverable asserts the credentials path (`credentials rotate|set` reads the secret through it) as a regression guard only and marks the test as such in the landing report where it passes at the head the plan starts from (evidence order: `test-first`).
4. **Consents**
   - What: Consents. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built. The terminal ships the truthful behaviour now: the withdrawal is machine-wide, the text says so and names the consequence, and the wire stays `consent:<kind>`. This plan does NOT send `consent:<kind>:<project>` and builds no project selection for consents. The project-scoped consent listing is a leftover, filed by the orchestrator to the shared leftover plan: it is not built here and not unblocked mid-run (a lane never builds half a contract).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the withdrawal asks what it does, says it is machine-wide (it applies to every project) and names the consequence (the consent is asked again, in the step it belongs to, in every project); it sends `consent:<kind>` as today and a test asserts the request key carries no project; the conflict text names the current value (TE-17, TE-18, TE-33, TE-42; TE-18 is built as the machine-wide text only; the project-scoped consent listing is a leftover, not built) (evidence order: `test-first`).
5. **Web devices**
   - What: Web devices. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the list shows each device's id; in `web devices revoke <n>` the `n` is the position in the printed list, an id is accepted in full form only, the command echoes the device name and the consequence before it acts, and a bare number matching no listed position is refused with the usage text; `web devices` stays a plain list that ends with the line `act on one: web devices revoke <n>` (catalogue text, `en` and `de`) and has no `-i` option (TE-19, TE-34, TE-35, TE-47 to TE-49) (evidence order: `test-first`).
6. **The `config` screens and texts**
   - What: The `config` screens and texts. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: confirmation steps, catalogue words, the return to the list (TE-32, TE-36 to TE-38, TE-40, TE-41, TE-51 to TE-53, TE-56), transcript tests (evidence order: `test-first`).

## Standing Constraints

- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text stays the runtime's and is labelled); cited by name, not repeated here.
- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table.** One row per finding of this plan (the 34 listed under _Findings_): the finding with its test name, or its `no longer holds` record. A finding with neither blocks the merge.
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20200`, app `20201` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **The colour allowlist and the traceability.** The screens of this plan carry allowlist entries of the colour check (`colour-rule-allowlist.txt`) that PLAN-26 owns and fixes (its Deliverable 1, line format `screen | owner-plan | justification`; the owner of this plan's screens is PLAN-26); this plan does not edit the allowlist. This plan updates its own rows of `doc/Traceability.adoc` (the `traced-implementation` skill requires it); PLAN-27 re-reads them at its head.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: terminal-assessment-2026-12.adoc exists at HEAD (merged in PR #847 as 5d42fb7c); commits 65b6a045 and 5391324c exist; adoc:22 walked at 65b6a045, written on 5391324c; adoc:46-48 captures stay on the operator's machine
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment adoc:263,301 give 245 design sections; adoc:652,678 give 293 findings (1/62/184/46); the 'about 22 of 25 re-read held' figure is not checkable by reading
- CORRECTION of the assessment (TE-16, the orchestrator's re-read at `65b6a045`): at the `credentials rotate|set` confirmation an end of input does NOT store: `confirm` returns `NO_INPUT` on `EndOfFileException` (`CredentialsCommand.java:358-359`), the caller prints `store_stopped` and returns `EXIT_MISSING_INPUT` (`:213-219`). `n`, `q`, `?`, an empty answer and a `null` line do store at that head (`:350-355`); that is the defect. Deliverable 3's tests assert the required behaviour for each of these answers (only `y` stores; every other answer stores nothing), and the end-of-input case is pinned as already right
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: re-read: CredentialsCommand.java confirm() :348-363 returns STORE for a null line and for any answer but b, BACK only on b, NO_INPUT on EndOfFileException (:360-361, the claim's :358-359 drifted by two lines): the defect holds
- OBSERVED (read at `pm-api/src/main/java/de/planmarshall/api/onboarding/MachineSettingsUpdateRequest.java`): the record carries `key`, `value` and `revision` and no project; `withdrawConsent` sends `consent:<kind>`; the mock removes a consent by kind alone. The `consent:<kind>:<project>` wire form is not supported today
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: re-read: MachineSettingsUpdateRequest.java:45 sends consent: + kind.wireValue() with no project; the mock's applyConsentWithdrawal removes consents by kind alone; no consent:<kind>:<project> form in pm-api or the mock main sources
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorUrlUtil.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-19
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- PLAN-19 builds the state dialogue's value, toggle and secret fields that the `config <aspect>` runs of this plan reuse (cluster TC-3: "After TC-2"), and owns `SecretReader` completely.
- PLAN-26 follows this plan and PLAN-19 (it fixes the colour allowlist entries of their screens).
- Cluster order, as filed: After TC-2 (it reuses the state dialogue for the aspects).
- Order (run order of the terminal plans, the operator): PLAN-18 alone and first, then PLAN-19, then this plan, then PLAN-11 (web), PLAN-26, PLAN-21, then PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last. This plan runs before PLAN-21: the two share `StatusCommand` and the message catalogues.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-7 (1 code file(s): `StatusCommand.java`), PLAN-19 (4 code file(s): `ConfigAspectRun.java`, `SecretReader.java`, `AspectRunSource.java`, `StateDialogue.java`; 4 message catalogue(s)), PLAN-21 (1 code file(s): `StatusCommand.java`; 2 message catalogue(s)), PLAN-22 (2 message catalogue(s)), PLAN-23 (2 code file(s): `ProjectSelector.java`, `WebCommand.java`; 2 message catalogue(s)), PLAN-24 (3 code file(s): `ConfigCommand.java`, `StartDialogue.java`, `StateDialogue.java`; 2 message catalogue(s)), PLAN-25 (3 code file(s): `CleanupCommand.java`, `StatusCommand.java`, `SystemCommand.java`; 2 message catalogue(s)), PLAN-26 (2 code file(s): `StatusCommand.java`, `StateDialogue.java`; 4 message catalogue(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-20-terminal-settings-consents-credentials.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
