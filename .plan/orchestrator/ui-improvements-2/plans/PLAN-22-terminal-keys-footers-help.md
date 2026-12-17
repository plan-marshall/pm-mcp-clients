# PLAN-22: Keys, footers and the help overlay

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-5 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-005`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): every finding of the cluster now has a deliverable (TE-110 and TE-114 to Deliverable 2, TE-111, TE-112 and TE-119 to Deliverable 4, TE-113, TE-117 and TE-118 to Deliverable 6, TE-116 to Deliverable 1, TE-115 and TE-120 to Deliverable 5); the key split with PLAN-21 is by key and level (PLAN-21 owns `Esc` and `q` on the overview and the fold; this plan owns `←`, `h` and the other levels); `16-plan-view.adoc` is amended to the rule `←` = one level back; the footer test asserts literal strings from the design; the colour allowlist clause and the Traceability rows are added to the Standing Constraints.

## Objective

**Findings (21):** TE-100 (major), TE-101 (major), TE-102 (major), TE-103 (major); minor and polish: TE-104, TE-105, TE-106, TE-107, TE-108, TE-109, TE-110, TE-111, TE-112, TE-113, TE-114, TE-115, TE-116, TE-117, TE-118, TE-119, TE-120.

**What a person sees.** In the plan view the physical `←` pops the level, or leaves the view, while the footer says `close`; the epic view advertises `← close` and binds none (shared root R3: "`←` is bound to BACK by the `key_left` capability and by `navigation`, while hand-built footers advertise `← close`; the registry guard's test cannot fail."). Mnemonic collisions silently drop menu entries. The help overlay lists bare keys with no act. `S` and `R` are unbound on the explorer and the epic level; `/` leaves the alternate screen and `Esc` does not cancel it.

**The split with PLAN-21 (decided, 2026-12-15).** By key and level: PLAN-21 owns `Esc` and `q` on the overview and the fold (`Space`, and `Enter`/`→` that only unfold); this plan owns `←`, `h` and the keys of every other level. This plan's fold tests use PLAN-21's work and are marked regression guards in the landing report where they pass at the head the plan starts from.

**The agreed design.** The agreed design, section _The Other Levels_ and the overview's keys: `Esc` `←` `h` are always one level back and never _close_ or fold; `→` `l` `Enter` open and never toggle; folding a group is `Space` (PLAN-21; `Space` is the only fold toggle, and `Enter` and `→` on a group row only unfold); on the overview, which has no level above it, `←` `h` and `Esc` do nothing and `q` leaves; `E` `R` `S` on every level; footers from the registry only; the help overlay names each key with its act; `/` inside the view.

## Deliverables

1. **Back is back**
   - What: Back is back. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a key test per level asserts `←`, `h` and `Esc` go one level back and never close or fold; on the overview `←` and `h` do nothing (the overview's `Esc` and `q` are PLAN-21's and are asserted there; here they are a regression guard) and on the `plans` root `←` changes nothing while the overlay does not list `Esc ← h` there; no footer says _close_ (TE-100, TE-101, TE-109, TE-116, and the epic's §E item 2) (evidence order: `test-first`).
2. **Footers from the registry**
   - What: Footers from the registry. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the plan and epic levels' hand-built footers removed; every footer is built from the registry; the footer test asserts the literal expected strings of the design (`15-overview.adoc`, the footers per width at 80, 120 and 200 columns, `en` and `de`), not the registry's own output, so a footer that deviates from the design fails it even when the registry and the footer agree; the overview's footer keeps `R 7 reports` and `/ filter` at 80 columns by the priority of the design (TE-110) and the German plan-view footer at 80 columns keeps `q verlasse` (TE-114). The registry guard made able to fail (TE-269) is PLAN-27's, not asserted here (TE-110, TE-114) (evidence order: `test-first`).
3. **No silent mnemonic drop**
   - What: No silent mnemonic drop. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test fails on any menu whose mnemonics collide in `en` or `de` (TE-102, TE-106) (evidence order: `test-first`).
4. **The help overlay**
   - What: The help overlay. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a capture of `?` on every level shows each key with its act (TE-103); the overlay files `E`, `S` and `R` under _views_ (TE-111), names the selected row in full before its command below 100 columns with no empty rows below the box (TE-112) and draws over the list without leaving the selection's inverse cell standing (TE-119), each a capture or layout test (evidence order: `test-first`).
5. **Keys on every level, open never toggles**
   - What: Keys on every level, open never toggles. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: tests for `E`/`R`/`S`/`r` on the explorer and the epic level; tests that `→`, `l` and `Enter` open and never toggle, on every level (the group fold on `Space` is delivered and asserted by PLAN-21; these tests use it and do not re-assert it); and that `Esc`, `←` and `h` never fold (TE-104, TE-108); the fold tests are regression guards where they pass at the head the plan starts from; on the worker's activity `Enter` on an entry opens it and the footer offers it only then, and a question the worker asked is readable in full (TE-115); the plan view's actions menu opens below the selected row without joining it to the next row as one inverse block (TE-120) (evidence order: `test-first`).
6. **`/` inside the view, `Ctrl+Z`**
   - What: `/` inside the view, `Ctrl+Z`. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the filter field drawn in the view with `Esc` cancelling; `fg` redraws after `Ctrl+Z` (TE-105, TE-107); `Ctrl+C` behaves one way in the full-screen view, at a dialogue opened from it and while the actions menu is open (TE-113); `Alt+letter` is read as one key and does not pop a level first (TE-117); `PgUp` and `PgDn` move a screen page, not a fixed 10 rows (TE-118) (evidence order: `test-first`).
7. Two links of one state never share a key, in any language
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-19, PR #876 merged as 279de317, findings L2-7, L3-7 and L1-4 of landings/PLAN-19.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: the catalogue's duplicates are German a (auto, choose_another, choose_again, decline), German b (edit, keep), German w (leave_out, answer, waive), English d (set_default, reset_default) and English k (continue_without, keep, no_advice), and stateChoiceFor and consentChoiceFor at :1044-1056 return the first match; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) For every state of the onboarding catalogue in every language the key of each link is unique within the state, as 03-dialogues.adoc:41 requires, and a test over every state in every language fails when two links of one state get one letter (evidence order: mutation-after, one of the five duplicates above restored). The prompt shows each key once, the second link is reachable by its own key and not only by number, the consent line and the Keys help show the leave key, and the German consent letters are the ones the design names, a typed y being accepted where the design says so. The German letter set is written into the design page the keys come from (doc/design/terminal-client/03-dialogues.adoc) and the test reads it from there. The landing report names the duplicate that was restored and the test that went red.

## Standing Constraints

- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text stays the runtime's and is labelled); cited by name, not repeated here.
- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table.** One row per finding of this plan (TE-100 to TE-120): the finding with its test name, or its `no longer holds` record. A finding with neither blocks the merge.
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20220`, app `20221` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **The colour allowlist.** This plan removes the `colour-rule-allowlist.txt` entries of the screens it fixes (the help overlay, the footers, the levels it rebuilds) in its own commit, and `AttributeColourCheckIT` stays green with those entries gone; PLAN-26 fixes the entries no later plan rebuilds.
- **Traceability.** This plan updates its own rows of `doc/Traceability.adoc` (the `traced-implementation` skill requires it); PLAN-27 re-reads them at its head.
- **The design is amended with the rule.** `doc/design/terminal-client/16-plan-view.adoc` says that `←` (`h`) closes a node (`:49`, the key table at `:122` and `:131-132`) and shows `← close` in the 120-column footer example (`:46`); both are rewritten to the agreed rule: `←` (`h`) is one level back, folding is `Space`, `→` (`l`) and `Enter` open and never toggle. `15-overview.adoc` (the epic's `← close` at about `:378`) is brought to the same rule.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: terminal-assessment-2026-12.adoc exists at HEAD (merged in PR #847 as 5d42fb7c); commits 65b6a045 and 5391324c exist; adoc:22 walked at 65b6a045, written on 5391324c; adoc:46-48 captures stay on the operator's machine
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment adoc:263,301 give 245 design sections; adoc:652,678 give 293 findings (1/62/184/46); the 'about 22 of 25 re-read held' figure is not checkable by reading
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/design/terminal-client/02-levels.adoc`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/ActionsCatalogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiScreenDriverTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/OnboardingCatalogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java`
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-21, PLAN-26
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Order (cluster TC-5): after PLAN-21 (the overview's new keys and the group fold on `Space`) and after PLAN-26 (the colour rule built first); the plans share code files. Run order of the terminal plans (the operator): PLAN-18 alone and first, then PLAN-19, PLAN-20, PLAN-11 (web), PLAN-26, PLAN-21, then this plan and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last.
- Cluster order, as filed: After TC-4 (the overview's new keys).
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-6 (1 document(s)), PLAN-19 (2 message catalogue(s)), PLAN-20 (2 message catalogue(s)), PLAN-21 (6 code file(s): `OverviewFullScreenApp.java`, `PlanViewLevel.java`, `WorkerActivityLevel.java`, `TuiKeyRegistry.java`, `TuiLayout.java`, `TuiViewStack.java`; 2 message catalogue(s); 1 document(s)), PLAN-23 (2 message catalogue(s)), PLAN-24 (2 message catalogue(s)), PLAN-25 (1 code file(s): `OverviewFullScreenApp.java`; 2 message catalogue(s)), PLAN-26 (2 code file(s): `TuiLayout.java`, `TuiScreenDriver.java`; 2 message catalogue(s)), PLAN-29 (1 code file: `TuiLayout.java`; Deliverable 1's fixed status row sits above the footer, so the plan that runs second re-reads the other's merge), PLAN-27 (2 code file(s): `TuiKeyRegistry.java`, `TuiKeyRegistryTest.java`; TE-269, the registry guard, is PLAN-27's: this plan touches the registry and its test only as far as its footer tests need, and PLAN-27 runs last and re-reads this merge). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-22-terminal-keys-footers-help.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
