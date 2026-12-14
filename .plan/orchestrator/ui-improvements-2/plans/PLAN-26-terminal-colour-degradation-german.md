# PLAN-26: Colour, degradation and the German texts

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-9 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-009`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.

## Objective

**Findings (41):** TE-227 (major), TE-228 (major), TE-229 (major); minor and polish: TE-230, TE-231, TE-232, TE-233, TE-234, TE-235, TE-236, TE-237, TE-238, TE-239, TE-240, TE-241, TE-242, TE-243, TE-244, TE-245, TE-246, TE-247, TE-248, TE-249, TE-250, TE-251, TE-252, TE-253, TE-254, TE-255, TE-256, TE-257, TE-258, TE-259, TE-260, TE-261, TE-262, TE-263, TE-264, TE-265, TE-266, TE-267.

**What a person sees.** Yellow and cyan text measure 1.70:1 and 1.98:1 on xterm light; a selected row turns white text onto a role colour; faint text fails 4.5:1 on five of six assumed palettes. On `TERM=dumb` the scrollback tree names 2 of 18 needs, and the console still writes OSC titles, bells and colour in `--help`. Off UTF-8 every umlaut prints as `?`; the ASCII fallback merges `▶`, `▸` and `›`. German texts keep wire words and English summaries.

**The agreed design.** The agreed design, sections _Colours and Faint_, _Glyphs and Their Fallbacks_ and _Degradation_ (decisions 5 and 16): colour only on a one- or two-cell glyph; every text run in the default foreground at full strength; no faint text but the rule `─`; the selection plain reverse video; the dumb and piped forms without OSC or SGR and with every need.

## Deliverables

1. **Colour on the glyph only, no faint text**
   - What: Colour on the glyph only, no faint text. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test reads every capture's attribute lines and fails on a text cell with a role colour or faint (TE-228, TE-229, TE-236, TE-226) (evidence order: `test-first`).
2. **The dumb terminal and the pipe**
   - What: The dumb terminal and the pipe. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: no OSC title, bell, OSC 9 or SGR (TE-231 to TE-235, TE-237), capture lines with `TERM=dumb` and `> file` (evidence order: `test-first`).
3. **The text form names every need**
   - What: The text form names every need. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the scrollback tree lists every need with its command (TE-227) (evidence order: `test-first`).
4. **ASCII and the locale**
   - What: ASCII and the locale. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: distinct fallbacks for `▶`, `▸`, `›`; transliterated umlauts; one-cell `←` fallback column-safe (TE-230, TE-239, TE-241) (evidence order: `test-first`).
5. **German texts**
   - What: German texts. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: catalogue words for wire words and summaries (shared roots R7, R8, R11 and area 10); the English placeholder `--help` descriptions of TE-265 (the German option texts of OD 30 are held there) (evidence order: `test-first`).
6. **The stale Javadoc**
   - What: The stale Javadoc. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: TE-240 and the area's polish (evidence order: `test-first`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20260`, app `20261` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
- OBSERVED (the assessment, scorecard): the figures of the contrast table were recomputed by the orchestrator's analysis with the WCAG relative-luminance formula and match to two decimals (23 of 54 pairs fail 4.5:1; faint fails on five of six assumed palettes)
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.

## Expected Surface

- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `doc/design/terminal-client/22-texts-actions.adoc`
- OBSERVED: `doc/design/terminal-client/23-texts-settings.adoc`
- OBSERVED: `doc/design/terminal-client/25-system.adoc`
- OBSERVED: `doc/design/terminal-client/README.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReportItem.java`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decisions.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/system.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/system.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorStyle.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`

## Dependencies and Sequencing

- Depends on: PLAN-18
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Order (cluster TC-9): before PLAN-21, PLAN-22 and PLAN-23, or inside each: the same code draws the colour and faint rule (`TuiLayout`, `OperatorStyle`, `Style`). PLAN-21 and PLAN-25 depend on this plan.
- Cluster order, as filed: Before TC-4, TC-5 and TC-6, or inside each: the same code draws the colour and faint rule (`TuiLayout`, `OperatorStyle`, `Style`).
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-3 (2 message catalogue(s)), PLAN-4 (1 message catalogue(s)), PLAN-6 (1 message catalogue(s)), PLAN-7 (1 code file(s): `StatusCommand.java`), PLAN-11 (6 message catalogue(s)), PLAN-13 (2 message catalogue(s)), PLAN-16 (1 message catalogue(s)), PLAN-19 (2 code file(s): `EntryFlow.java`, `StateDialogue.java`; 4 message catalogue(s)), PLAN-20 (2 code file(s): `StatusCommand.java`, `StateDialogue.java`; 4 message catalogue(s)), PLAN-21 (8 code file(s): `PlanCommand.java`, `StatusCommand.java`, `EpicViewFormatting.java`, `OverviewFormatting.java`, `PlanViewFormatting.java`, `Glyphs.java`, `RowLayout.java`, `TuiLayout.java`; 6 message catalogue(s)), PLAN-22 (2 code file(s): `TuiLayout.java`, `TuiScreenDriver.java`; 2 message catalogue(s)), PLAN-23 (5 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PmConsole.java`, `PmOperator.java`, `TerminalTitle.java`; 2 message catalogue(s); 1 document(s)), PLAN-24 (6 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`, `StateDialogue.java`; 6 message catalogue(s); 1 document(s)), PLAN-25 (7 code file(s): `PlanCommand.java`, `PmOperator.java`, `ReportsCommand.java`, `RuntimeActDialogue.java`, `RuntimeCommand.java`, `StatusCommand.java`, `ReportsLevel.java`; 2 message catalogue(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-26-terminal-colour-degradation-german.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
