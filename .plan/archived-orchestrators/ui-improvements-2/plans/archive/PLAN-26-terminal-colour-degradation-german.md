# PLAN-26: Colour, degradation and the German texts

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-9 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-009`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 5 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): this plan follows PLAN-19, PLAN-20 and PLAN-11 as well; it fixes every allowlist entry whose screen no later plan rebuilds and defines the line format; the SGR matrix, the background-colour and glyph-width cases of the colour check and the ASCII fallbacks are written into the deliverables; TE-248 moves to PLAN-27 and TE-240, TE-258 and TE-262 are marked `evidence none`; a PR-size stop number of 90 files; German texts cite PLAN-11's shared rule set; PLAN-26 updates its own Traceability rows.
>
> Sixth pass (2026-12-15): the allowlist owner and obligation lists add PLAN-29's screens and PLAN-21's explorer; the glyph-fallback amendment is placed in `03-dialogues.adoc:322`; the Dependencies state the coupling to the web chain.
> Seventh pass (2026-12-15, the operator's word at `handle-open`): the edge to PLAN-11 is lifted. The German rule set is stated here in full (section German), so this plan needs no web plan and the terminal chain no longer waits for the web chain or for PLAN-6's release; the two plans share message catalogues, which the overlap gate and the plan that runs second handle.

## Objective

**Findings (40):** TE-228 (major), TE-229 (major); minor and polish: TE-226, TE-230, TE-231, TE-232, TE-233, TE-234, TE-235, TE-236, TE-237, TE-238, TE-239, TE-240, TE-241, TE-242, TE-243, TE-244, TE-245, TE-246, TE-247, TE-249, TE-250, TE-251, TE-252, TE-253, TE-254, TE-255, TE-256, TE-257, TE-258, TE-259, TE-260, TE-261, TE-262, TE-263, TE-264, TE-265, TE-266, TE-267.

**What a person sees.** Yellow and cyan text measure 1.70:1 and 1.98:1 on xterm light; a selected row turns white text onto a role colour; faint text fails 4.5:1 on five of six assumed palettes. On `TERM=dumb` the console still writes OSC titles, bells and colour in `--help`. Off UTF-8 every umlaut prints as `?`; the ASCII fallback merges `▶`, `▸` and `›`. German texts keep wire words and English summaries.

**The agreed design.** The agreed design, sections _Colours and Faint_, _Glyphs and Their Fallbacks_ and _Degradation_ (decisions 5 and 16): colour only on a one- or two-cell glyph; every text run in the default foreground at full strength; no faint text but the rule `─`; the selection plain reverse video; the dumb and piped forms without OSC or SGR (their text form with every need, TE-227, is PLAN-21's Deliverable 5).

## Deliverables

1. **Colour on the glyph only, no faint text**
   - What: Colour on the glyph only, no faint text. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a colour check (`AttributeColourCheckIT`, new) reads the attribute lines of captures generated inside the test run, never the operator's machine files, and fails on a text cell with a role colour or faint (TE-228, TE-229, TE-236, TE-226, and TE-238: the facts a person decides on are not drawn dim). The check also fails on a background colour on a selected row (the selection is plain reverse video, never a role colour) and on a coloured run that is not one glyph of one or two cells; the glyph width rule is: a coloured run is one glyph, one cell for a code point of East Asian Width Narrow, Neutral or Ambiguous, two cells for Wide or Fullwidth, and a coloured run of any other width is a text run and fails. Screens that later plans still have to fix are an explicit allowlist, `pm-operator/src/test/resources/screen-captures/colour-rule-allowlist.txt` (new), one line per capture-set screen in the format `screen | owner-plan | justification`; this plan owns the file and writes its first state from the first run's failures. The owner of an entry is the plan that rebuilds the screen: overview, plan view, epic view and the projects explorer: PLAN-21; the overview's refusal row, need cell, selection marker and scroll indicators (the screens PLAN-29 rebuilds): PLAN-29; keys, footers and help: PLAN-22; the console and its notices: PLAN-23; decision, hold, review, start and chat screens: PLAN-24; reports, system, cleanup and runtime screens: PLAN-25; each of those plans removes its entries in its own pull request. This plan fixes every entry whose screen no later plan rebuilds, so the screens of PLAN-19 and PLAN-20 (the onboarding states, consents, settings and credentials) have PLAN-26 as owner and no entry of them is left when it lands; every entry that remains carries a non-empty justification. PLAN-27 later makes the check fail against a planted defect (evidence order: `test-first`).
2. **The dumb terminal and the pipe**
   - What: The dumb terminal and the pipe. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: no OSC title, bell, OSC 9 or SGR on dumb and piped output, every output path asking the one shared terminal-capability decision, which this plan builds itself, being first (the existing dumb rule: `TERM` `dumb` or `dumb-color`, or no tty); PLAN-23 only adds the `TERM_PROGRAM` allowlist for OSC 9 on top of it (TE-231 to TE-235, TE-237), capture lines with `TERM=dumb` and `> file`. The SGR matrix, which the one decision implements and a test per row asserts: with colour, role colour on a glyph only, bold, reverse (the selection), faint on the rule `─` only; under `NO_COLOR`, no colour, bold and reverse allowed, faint on the rule only; on `TERM=dumb`, `dumb-color`, no terminal or a pipe, no SGR of any kind and no OSC title, OSC 9 or bell; in a non-UTF-8 locale the SGR sequences stay unchanged (`03-dialogues.adoc:322`) (evidence order: `test-first`).
3. **ASCII and the locale**
   - What: ASCII and the locale. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: distinct fallbacks for `▶`, `▸`, `›`; transliterated umlauts; one-cell `←` fallback column-safe (TE-230, TE-239, TE-241). The ASCII fallbacks of the arrow glyphs are the design's table _Glyphs and Their Fallbacks_ (`terminal-assessment-2026-12.adoc`, section `agreed-glyphs`), which this deliverable quotes in its test (the table that carries the glyph rules in the design is the one under _Characters and the ASCII fallback_ in `doc/design/terminal-client/03-dialogues.adoc` from `:322`; the amendment of the chosen fallbacks is made there, and that file is on the Expected Surface for it): `←` is `<-` (and the column after a marked option does not shift: the layout pads the one cell, TE-241), `›` is `>`, `▶` is `>` in the table; because the table's own `▶` and `›` fallbacks are the same `>` (the merge TE-239 names), the deliverable gives the three glyphs `▶`, `▸` and `›` three different fallbacks and amends the design table in `03-dialogues.adoc` to the chosen ones; the other arrows keep `Glyphs.java`'s `->`, `^` and `v`. The trigger of the transliteration and of every fallback is `Glyphs.asciiMode` alone: the locale is not UTF-8 (`LC_ALL`, `LC_CTYPE`, `LANG`); the ASCII arm of the captures sets `LANG=C`, and the lane adds no other flag (evidence order: `test-first`).
4. **German texts**
   - What: German texts. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: catalogue words for wire words and summaries: shared root R7 of the assessment (no single German term for the landing axis; TE-243, TE-250), R8 (the wire scope word, `plan` or `epic`, is printed instead of a catalogue word; TE-267 here, TE-138 is PLAN-23's) and R11 (report subjects and ages are printed from wire strings, not the catalogue; TE-249, TE-253); the English placeholder `--help` descriptions of TE-265 (the German option texts are held there as OD 30 of the epic's open defects: the priority and the split of L3-12, about 380 literals whose German subcommand option texts are English) (evidence order: `test-first`).
5. **The stale Javadoc**
   - What: The stale Javadoc. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: TE-240, the stale Javadoc that says the full-screen view uses no colour (`TuiScreenDriver.java:168-170`), is corrected (evidence order: `none`; the named document is that Javadoc); and the area's remaining polish and text findings (evidence order: `test-first`, except the items marked `evidence none` below); one line item per finding, with its expected result:
     - TE-242: English badge texts have singular and plural forms (`1 new finding`, `3 need a fix`).
     - TE-244: the keys the design names exist in `en` and `de` (`onboard.auto.consent.detail.<kind>`, `.remembered`, `.tokens`, `onboard.defaults.validate.main_per_project`, `operator.config.harnesses.default_locked`, `operator.cleanup.left_out`, `.kept_hint`, `.ignored_hint`). TE-248 (the 72 unreferenced design keys) is PLAN-27's.
     - TE-245: the consent and state titles match the transcripts, and the store-unavailable state has its own title.
     - TE-246: German names the integrity hold with one word, `Integritätssperre`, as the terminal and web designs do.
     - TE-247: `operator.system.not_answering` follows the design and is fully German in `de`.
     - TE-251: German byte sizes use the decimal comma (`1,9 GB`).
     - TE-252: German short outcomes equal the long ones (`zusammengeführt`, `abgebrochen`) and `aborted` is no lowercase noun.
     - TE-254: German reads `1 wartet auf dich`, and `von dir angehalten` does not touch the plan id.
     - TE-255: the German overview header reads `Laufende Arbeit · Projekte`.
     - TE-256: the catalogue follows the text table of `04-console.adoc` (`connection.back` with counts, no free `{detail}` in two notices, a `removal` variant, three keys for the three designed notification lines).
     - TE-257: device and consent results follow the design table: no `✓ `, no leading blanks, no `unknown` branch.
     - TE-258 (evidence none; the named document is `doc/design/terminal-client/25-system.adoc:311`): the design reads `pro Rolle`.
     - TE-259: `operator.cleanup.ask_days` is lower case in English and `operator.system.timing_conflict` names no undocumented `--drain`.
     - TE-260: `operator.cleanup.leave_out` exists once.
     - TE-261: German `system.runtime.memory_resident` is translated and `start.cause.rate_limited_epoch` shows no wire word `resets_at`.
     - TE-262 (evidence none; the named document is `doc/design/terminal-client/22-texts-actions.adoc` with its index `README.adoc`): the design README's size rule holds: `22-texts-actions.adoc` is split below the limit `README.adoc:69` states (500 lines).
     - TE-263: English `ended · aborted` names the cause as German does.
     - TE-264: one word per concept: `off track:` in status, plan view and print, no raw signal behind German `abseits`, one German word for keeping for good, one for the last cleanup.
     - TE-266: the German leaving line is rephrased idiomatically (it reads `Während die Übersicht offen war: nichts kam.` today).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- **A finding is dropped only by name.** A lane may drop a finding only by naming it and the reason in the landing report; a finding the code no longer shows is recorded the same way.
- **The landing report carries a TE table:** every finding of this plan with its test name or its "no longer holds" record. A finding without one blocks the merge.
- **Either/or items do not stop the lane.** An item left either/or to the lane, or "reported, not decided", takes the stated default; the lane records the choice in the landing report and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). Stopping stays for design questions that change behaviour.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20260`, app `20261` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **PR-size stop: 90 files.** When the changed files of this plan near 90 (the stop number of PLAN-5), the lane finishes the deliverable under way, splits the last deliverable (5, the stale Javadoc and the remaining text findings) off, and reports it under `## Left for a second plan` in the landing report; it does not build past 90. The orchestrator stages the rest.
- **German.** New `de` strings follow this rule set, stated here so that the plan needs no web plan: the du-imperative for sentences and instructions; the catalogue-wide glossary Task = Aufgabe, Finding = Befund, Role = Rolle; runtime text labelled as the runtime's. The web catalogue states the same set in the Standing Constraints of PLAN-11; the lane reads that text if PLAN-11 has landed and names any difference in its landing report, and it does not wait for it.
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
- OBSERVED (the assessment, scorecard): the figures of the contrast table were recomputed by the orchestrator's analysis with the WCAG relative-luminance formula and match to two decimals (23 of 54 pairs fail 4.5:1; faint fails on five of six assumed palettes)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: adoc:1229-1282 table: 23 rows read FAIL in the 4.5:1 column (54 rows), faint fails on 5 of 6 palettes (only Terminal.app Pro dark passes, 4.82), adoc:1285-1286 states both; 7 sample pairs recomputed with the WCAG formula match to two decimals
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc` (the glyph and ASCII-fallback table at `:322`, Deliverable 3)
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
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/AttributeColourCheckIT.java` (new)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptAssert.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/colour-rule-allowlist.txt` (new)

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-19, PLAN-20
- Coupling: none to the web chain. The edge to PLAN-11 was lifted on the operator's word (2026-12-15), so the terminal chain (PLAN-21, 22, 23, 24, 25, 27 and 29) no longer waits for PLAN-6's release.
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Order: the terminal run order is PLAN-18 alone first, then PLAN-19 and PLAN-20, PLAN-26, PLAN-21, then PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last. This plan runs before PLAN-21, PLAN-22, PLAN-23, PLAN-24 and PLAN-25, which depend on it: the same code draws the colour and faint rule (`TuiLayout`, `OperatorStyle`, `Style`), and colour is built once, here. It runs after PLAN-19 and PLAN-20 (declared edges), not beside them: they build the screens whose allowlist entries this plan fixes. PLAN-11 is not an edge: it shares six message catalogues with this plan, so the overlap gate decides whether they run at once, and the plan that runs second re-reads the other's merge.
- Ownership: this plan owns TE-226 (PLAN-25 does not) and the dumb and pipe rule (no OSC title, bell, OSC 9 or SGR on dumb and piped output) through the one shared terminal-capability decision, which it builds itself (Deliverable 2); PLAN-23 only adds the `TERM_PROGRAM` allowlist for OSC 9 on top of it. The text form of the scrollback needs list (TE-227) is not here: it is PLAN-21's Deliverable 5, which builds it on the same decision. It also builds the colour check and its allowlist (Deliverable 1); PLAN-27 makes the check fail against a planted defect.
- Allowlist obligation: PLAN-21 (with its explorer), PLAN-29 (its screens: the overview rows with the refusal row, the need cell, the selection marker and the scroll indicators), PLAN-22, PLAN-23, PLAN-24 and PLAN-25 each add to their Done-when "removes the allowlist entries of the screens it fixes; the colour check is green with those entries gone", and none lands with an entry of a screen it rebuilt still in `colour-rule-allowlist.txt`. The screens of PLAN-19 and PLAN-20 are this plan's, and PLAN-27 stays read-only on the file: its assertion is that the file is empty or every entry has a justification in the format `screen | owner-plan | justification`.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-3 (2 message catalogue(s)), PLAN-4 (1 message catalogue(s)), PLAN-6 (1 message catalogue(s)), PLAN-7 (1 code file(s): `StatusCommand.java`), PLAN-11 (6 message catalogue(s)), PLAN-13 (2 message catalogue(s)), PLAN-16 (1 message catalogue(s)), PLAN-19 (2 code file(s): `EntryFlow.java`, `StateDialogue.java`; 4 message catalogue(s)), PLAN-20 (2 code file(s): `StatusCommand.java`, `StateDialogue.java`; 4 message catalogue(s)), PLAN-21 (8 code file(s): `PlanCommand.java`, `StatusCommand.java`, `EpicViewFormatting.java`, `OverviewFormatting.java`, `PlanViewFormatting.java`, `Glyphs.java`, `RowLayout.java`, `TuiLayout.java`; 6 message catalogue(s)), PLAN-22 (2 code file(s): `TuiLayout.java`, `TuiScreenDriver.java`; 2 message catalogue(s)), PLAN-23 (5 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PmConsole.java`, `PmOperator.java`, `TerminalTitle.java`; 2 message catalogue(s); 1 document(s)), PLAN-24 (6 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`, `StateDialogue.java`; 6 message catalogue(s); 1 document(s)), PLAN-25 (7 code file(s): `PlanCommand.java`, `PmOperator.java`, `ReportsCommand.java`, `RuntimeActDialogue.java`, `RuntimeCommand.java`, `StatusCommand.java`, `ReportsLevel.java`; 2 message catalogue(s)), PLAN-29 (3 code file(s): `OverviewFormatting.java`, `Glyphs.java`, `RowLayout.java`). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-26-terminal-colour-degradation-german.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
