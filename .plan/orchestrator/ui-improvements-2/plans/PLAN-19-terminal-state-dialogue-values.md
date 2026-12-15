# PLAN-19: The state dialogue takes values: onboarding, project setup, the aspects

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-2 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-002`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.

## Objective

**Findings (21):** TE-03 (major), TE-04 (major), TE-05 (major), TE-06 (major), TE-07 (major), TE-08 (major), TE-11 (major), TE-12 (major); minor and polish: TE-21, TE-22, TE-24, TE-25, TE-26, TE-27, TE-28, TE-29, TE-30, TE-31, TE-54, TE-55, TE-57.

**What a person sees.** No choice of the guided onboarding, the project setup or an interactive `config <aspect>` can be made: every state is a numbered list that sends only the link id (`Record this choice`, `Accept`), so a value, a toggle or a secret cannot be entered (shared root R1). `Enter` grants every consent at once, the automatic run's paid headless calls included (R2). A token a provider needs is never asked for. The automatic run's result offers seven links called `Change`; a working state shows no progress and gives up after 60 s.

**Shared roots used here** (assessment, section _Shared Roots_). R1: "the state dialogue answers with the link id only (`OnboardingSource.choose`, `AspectRunSource.send`), so no value, toggle or secret can be entered." R2: "`StateDialogue` draws every state, consents included, as a numbered `ChoicePrompt` with the runtime's preselection as the `Enter` default."

**The agreed design.** No part of the agreed design; the onboarding transcripts (`05`–`08`) are the yardstick. The decision dialogue's wrapping rule (decision 4: between keys, never inside one) applies to every state prompt.

## Deliverables

1. **Values, toggles and secrets in a state**
   - What: Values, toggles and secrets in a state. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: `StateDialogueTest` drives a state with a value field, a toggle and a secret through a scripted terminal and asserts the request carries the typed value (secret echo off, no length shown); TE-03 to TE-05 pass as transcripts (evidence order: `test-first`).
2. **Consents one by one**
   - What: Consents one by one. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: on a consent prompt `Enter` re-prompts and never grants; a consent has no default answer; the prompt names `y`/`n`/`r`, and each paid or networked consent is asked on its own; a transcript test asserts the re-prompt on `Enter` (TE-08, TE-24, TE-27) (evidence order: `test-first`).
3. **Links named by their step, a progress line**
   - What: Links named by their step, a progress line. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the automatic run's result names each link's step (TE-11); a working state rewrites one progress line in place and waits past 60 s until the runtime ends it (TE-12, TE-25) (evidence order: `test-first`).
4. **The frame's texts**
   - What: The frame's texts. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the primary link asked as `{action}? [Enter]`, the keep key from the catalogue (`b`), `?` answered, the language switched at once, no double intro, no `Chosen:` echo, no `[1/1]` (TE-21, TE-22, TE-26, TE-29 to TE-31, TE-54, TE-55, TE-57), each a transcript test (evidence order: `test-first`).
5. **The speech role and the steward's proposal**
   - What: The speech role and the steward's proposal. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: both states render and send their values (TE-06), transcript tests (evidence order: `test-first`).
6. **The web app after the onboarding**
   - What: The web app after the onboarding. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test asserts the entry connects the web app and prints its line after the last step (TE-28) (evidence order: `test-first`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table.** One row per finding of this plan (TE-03 to TE-08, TE-11, TE-12, TE-21 and the others listed under _Findings_): the finding with its test name, or its `no longer holds` record. A finding with neither blocks the merge.
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20190`, app `20191` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.

## Expected Surface

- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`

## Dependencies and Sequencing

- Depends on: PLAN-18
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Cluster order, as filed: Independent of the other clusters; before TC-3, which reuses the dialogue for `config <aspect>`.
- Order (run order of the terminal plans, the operator): PLAN-18 alone and first, then this plan, then PLAN-20, PLAN-26, PLAN-21, then PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last. PLAN-20 follows this plan, because PLAN-20's `config <aspect>` runs reuse the value, toggle and secret fields built here.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-20 (4 code file(s): `ConfigAspectRun.java`, `SecretReader.java`, `AspectRunSource.java`, `StateDialogue.java`; 4 message catalogue(s)), PLAN-21 (2 message catalogue(s)), PLAN-22 (2 message catalogue(s)), PLAN-23 (2 code file(s): `EntryFlow.java`, `ChoicePrompt.java`; 2 message catalogue(s)), PLAN-24 (3 code file(s): `EntryFlow.java`, `ChoicePrompt.java`, `StateDialogue.java`; 2 message catalogue(s)), PLAN-25 (2 message catalogue(s)), PLAN-26 (2 code file(s): `EntryFlow.java`, `StateDialogue.java`; 4 message catalogue(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-19-terminal-state-dialogue-values.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
