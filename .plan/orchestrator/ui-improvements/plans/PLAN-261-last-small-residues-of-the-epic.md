# PLAN-261: The last small residues of the epic: the guard's missing rule, one head count, the test and terminal residue, the records

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. The ONE follow-up plan of the epic's finalization, staged on the operator's word of 2026-12-12 ("We can do one more cleanup / follow-up plan for cleaning up. After that I want this orchestrator closed"). It closes what is small, local, has no owner and needs no decision of the operator; everything else of the epic's Open Defects goes to the new epic `ui-improvements-2` as a register. Five deliverables, three trees of one repository (web, terminal client, documents) and no change outside it.
> **Left out on purpose, and NOT built here:** the 22 raw elements (PLAN-259), the chat of ended work (PLAN-260), the held chat places (PLAN-193, now in `ui-improvements-2`); the operator's decisions (F5a/F5d, the page-header convention, L3-12's 380 literals, the refused-line behaviour of `PmOperator` `parsedHelp`/`requestedHelp`, `UX-P-03/06/08`); the mock-limited checks (`UX-P-04/07/10`); a "title repeated as body" detector for CC-F-05 (a different mechanism, see deliverable 1). A change that needs one of them is a finding in the inbox, never a reason to widen the plan.
> **Read before the first edit:** `doc/claude_review/cross-cutting/findings.adoc` (CC-F-05), `doc/claude_review/cross-cutting/proposals.adoc` (CC-P-09), `doc/claude_review/verification-results/verify-web-work-views.adoc` and `landings/PLAN-258.md` of the ledger's epic tree (its L1 to L3 and M-1 to M-10 are the source of most claims). Every anchor below was read at `main` `8db5a475` on 2026-12-12 by a read-only leaf; **several candidate residues were already fixed there and are NOT in this plan** (the keep-place test's `textContent`, the two-blank-lines nit, the `announceCarried` reset test, the stale "baseline" comments in `textGuard.js`). The plan re-reads each anchor at its head, confirms or refutes it and records it. A claim in a landing message is a lead, not a fact.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

The epic's verification plans and their residue plans left a tail of small defects in three places. The web text guard (`pm-web-e2e/tests/helpers/textGuard.js`) has no rule for the design finding CC-F-05 ("Broken and repeated strings": `r) entfernen`, `ended ended 12 Sep`), so the proposal CC-P-09 and the check `CC-V-01` stay open. The head count of running plans is computed by three different rules: `OverviewView` excludes only `paused`, `ProjectExplorerView` and `WorkListColumn` read the server's `running_plans_count`, the epic page counts `running` strictly, and the `fully-onboarded` fixture says 3 against one running plan drawn. A few tests and comments overstate what they prove, the terminal client keeps a dead guard, a test that cannot show it ran its branch and four footer lines of the design that do not say what the registry does, and the verification records still carry five stale lines. Each of these is closed here or refuted with evidence; none needs a decision of the operator.

## Deliverables

Specification: `pm-web-e2e/tests/helpers/textGuard.js` and `pm-web-e2e/tests/text-guard.spec.js`; `pm-web-app/src/lib/{display,views,components}` as named; `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`; `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java` (Javadoc only); `pm-operator/src/{main,test}/java/de/planmarshall/operator/` as named; `doc/claude_review/` and `doc/design/terminal-client/` as named.

1. **The text guard names CC-F-05: a seventh rule**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: add a rule `repeated-text` to `TEXT_GUARD_RULES` and `FIXED_RULES` (`textGuard.js:36-44`, `:193-199`) in the way the six others are declared: a regex entry with the `u` flag, `skipInChip: false`. It covers three shapes: an immediately repeated word (`ended ended`), an immediately repeated phrase or sentence inside one text, and a dangling fragment (a single letter followed by `)` at the start of a word, as in `r) entfernen`; a legitimate list marker such as `a)` followed by text must stay silent, so the lane decides the exact shape against the product's real strings and states it). The inline-run scan (`scanContainerInlineRuns`, `:248-287`) already calls `scan()`, so a repeat split over sibling spans is caught. Update `text-guard.spec.js`: the fixture `ONE_VIOLATION_PER_RULE` gains one `<p>` per shape, the `arrayContaining` list gains the word, and one case shows that a legitimate non-repeat (`a) first` is NOT in it; a heading followed by a different body; `1 of 1`) stays silent. Update the wording that counts the rules ("six classes", "the other four rules", `text-guard.spec.js:3-5`), the status of CC-P-09 (`doc/claude_review/cross-cutting/proposals.adoc:121`, and the rule list at `:121-130`) and the stale "baseline is empty" sentence in `doc/claude_review/cross-cutting/verification.adoc:14-15`. **Then run the guard in report mode over the product's real views** (the journeys of `theme-readability.spec.js` at about `:1030-1046`, both locales) and read what the new rule finds: a real broken or repeated string it reports is fixed in the string's own file if it is a one-line text fix, and listed in the progress record if it is not; the rule must not turn the audit on `main` red.
 - Order: `test-first` for the rule (the spec case is red without the rule: the fixture's set of found rules differs from `TEXT_GUARD_RULES`); `none` for the wording.
 - Done when:
   - the guard's own spec is red at `8db5a475` for each of the three shapes and green after, and the non-repeat case stays silent (evidence order: `test-first`).
   - the report-mode run over the real journeys in `en` and `de` is quoted in the progress record with the number of findings per rule, and the audit's failing mode is green on the branch (evidence order: `none`).
   - the rule count in the header, the spec comment, `proposals.adoc` and `verification.adoc` agree with seven and no sentence says "baseline" for a file that does not exist (evidence order: `none`).
   - the limit is written where the guard documents itself: a text repeated as a title and again as a body is two elements and a per-text rule cannot see it; the plan does not claim to cover that part of CC-F-05 (evidence order: `none`).

2. **One head count: three sites, one rule, one fixture**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-java:java-core, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: add one small pure function for "how many plans of this epic count as running" in `pm-web-app/src/lib/display/` beside `projectCounts.ts` (name it for what it counts, with its test), over the nested `epic.plans` (`ActivePlanSummary[]`, `api/client.ts:311-319`), and call it from the three sites that need the number: `OverviewView.svelte` (`getEpicRunningCount`, `:1071-1080`, called at `:1594`), `ProjectExplorerView.svelte` (`:1366`, today the server field) and `WorkListColumn.svelte` (`epicTone` `:147` and `toEpicItem` `:165`, today the server field used for zero or non-zero). **First decide the rule, from the design and not from the code**: read `doc/design/web-app` for what the overview's and the explorer's head count say and how `EpicView.countsText` (`:654-664`, which counts strictly `running`) words its own figure; the overview excludes only `paused` today (`:1079`), so `pausing`, `waiting_for_you` and `held` count as running there. If the design names the rule, follow it. If it does not, adopt `running` only (the word the figure carries and the epic page's rule), and say so in the progress record with the design lines read. Replace the false comment at `:1075-1078` (it says the rule equals `ActiveEpicSummary.running_plans_count`, and `ActiveEpicSummary.java:30` states no such rule: its Javadoc says only "number of actively running plans"): reword the Javadoc to say what the server's field is and that the web app derives the figure from the rows. Make the `fully-onboarded` fixture agree: `relay-hardening` says `running_plans_count: 3` at `fully-onboarded.json:153` and `:216` while one running and one paused plan are drawn (`:175`, `:193`); set the field to what the rows give, and add `fully-onboarded` to the consistency check if `FixtureConsistencyTest` (`:198`, which covers only the running-work scenario) can take it without a new scenario file.
 - Order: `test-first` for the helper and for the two sites that read the server field today (red at `8db5a475`: the fixture shows 3 where one plan runs); `mutation-after` for the overview (the behaviour pre-exists, name the mutated line).
 - Done when:
   - the helper's test covers every plan state of the `PlanState` vocabulary the code knows and is red at `8db5a475` where the rule differs (evidence order: `test-first`).
   - a `ProjectExplorerView` test and a `WorkListColumn` test show the count from the rows with the `fully-onboarded` shape (one running, one paused), red at `8db5a475` (evidence order: `test-first`).
   - the overview's existing head-count test is unchanged in outcome, and the line whose change turns it red is named (evidence order: `mutation-after`).
   - `fully-onboarded.json` says what its rows give at both places, and the progress record names the design lines that fixed the rule (evidence order: `none`).
   - no sentence in `OverviewView.svelte` or `ActiveEpicSummary.java` claims a rule the other does not state (evidence order: `none`).

3. **The web tests and comments say only what they prove**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: (a) `WorkListColumn.test.ts:156-191`: the keep-place test reaches its path through `rerender()` with the same props, which a real parent passing equal values does not do (the component re-runs its effect only when `projectId`, the resolved open id or `$narrowLayout` changes, `WorkListColumn.svelte:74-80`, `:247-268`); make the test change what a real change changes, or reword the test and its comment to say what it shows, and say which in the progress record. (b) `:274-279`, the restoring `matchMedia` case passes alone only because it compares the original with itself: move the assertion into the stub case or the `afterEach` (`:65-68`) so that it cannot pass by order. (c) Reword the two overstating comments: `WorkListColumn.svelte:232-241` ("must keep a reader's place" on any parent re-render: a parent re-render with equal values does not re-run the effect), and `ExternalLink.svelte`: read its documentation comments (`:25-27` "refused wherever it stands" while trailing C0 whitespace is tolerated by `trimEnd`; `:94` "every look is a target of at least 24 px" while the running-text look is exempt, `:122-127`; the leaf could not establish which one landing note L2-8 meant) and fix the ones that are false. (d) `pm-web-e2e/tests/designer.spec.js:286-290`: the code comment is accurate (the loop runs 768, 1280 and 1920; red only at 768): change nothing there, and write in the progress record that the "red at 80/768/1280/1920" of PLAN-258's narrative is wrong.
 - Order: `none` (tests and comments; the matchMedia assertion is `test-first`: it is red when run after the stub case in a shuffled order and green after).
 - Done when:
   - the keep-place test fails when the effect's guard (`lastScrollKey`) is removed and passes with it, or its comment no longer claims more than it shows; the choice and the mutated line are in the progress record (evidence order: `mutation-after`).
   - the `matchMedia` restoring check is green in any order of the file's cases (run the file with `--sequence.shuffle` or equivalent; the command is quoted) (evidence order: `none`).
   - each comment named above is read at the head and either corrected or recorded as not false (evidence order: `none`).

4. **The terminal client: a dead guard, a test that cannot show its branch, four footer lines**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: (a) `TuiKeyRegistryTest.java:182-219`: the test has two `continue`s (`:201-203`, `:207-209`) and no counter, so it can pass without reaching `fit`'s branch (`:213`): count the widths that reach it and assert the count is above zero; add the English case (the test covers German only). (b) `TuiKeyRegistry.java:346`: `(\`? more\`)` is Markdown inside a plain Javadoc: write `{@code ? more}`. The leaf could not construct the claimed window where `fit` drops a cell that would fit (landing L3-1, `keepCells` `:406-421` is a prefix scan): try once with the German footer widths; if no window exists, write that in the progress record and change nothing. (c) `AnswerCommand.java:1149-1151`: `if (envelope.isWaiver()) { return null; }` is dead (waivers are routed to `runInteractiveWaiver` at `:651-654` before `runInteractiveDecision` is reached, and `AnswerChatTest.waiverOffersNoChat` passes without it): delete the guard; the test stays and must stay green. (d) `RowLayoutTest.java`: a case for the `keep > 0` branch of `cut` (`RowLayout.java:518-543`, with the `index == 0` fallback at `:535-537`), which today only an explorer test reaches (`ProjectsExplorerLevelTest.java:186`); `cut` is private, so the case goes through the public method that calls it. (e) The footer lines of the design: `16-plan-view.adoc:42` and `15-overview.adoc:359` do not say that the plan view declares no `? help` cell (the registry's plan level has none, `TuiKeyRegistry.java:660-669`), and `16-plan-view.adoc:42`, `24-reports.adoc:105`, `25-system.adoc:114` do not say that `? more` replaces `? help` whenever a key is dropped: state both once, where the design states the footer rule, and keep the four lines' own cells as they are (they match the registry). The refused-line behaviour of `PmOperator` (`parsedHelp` `:242-259` and `namesAHelpToken` `:265-276`: `system --json --by -h --bogus` is refused by picocli and the token scan then reads the `-h` as a help request) is a decision about what is intended and is NOT in this plan.
 - Order: `test-first` for the counter and the `keep` case; `none` for the Javadoc, the deletion and the documents.
 - Done when:
   - the counter assertion is red when the test's widths are changed so that no width reaches the branch, and green at the real widths, in `de` and `en` (evidence order: `test-first`).
   - the `cut` keep-path case is red against a mutated `index == 0` fallback and green after; the mutated line is named (evidence order: `test-first`).
   - `AnswerCommand` has no `isWaiver()` return in `submitAnswers`/`submitChoice` path, `AnswerChatTest` and the module's tests are green, and a grep for `isWaiver` shows the remaining callers (evidence order: `none`).
   - the footer rule is stated in the design with the two facts above, and the four lines are unchanged (evidence order: `none`).

5. **The verification records say what the code now says**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation, plan-marshall:ref-code-quality
 - Persona: documenter
 - What: after deliverable 2 (the figure it describes must be the one on `main`): (a) `doc/claude_review/verification-results/verify-web-work-views.adoc:181` cites the head count's call site as `OverviewView.svelte:1590` (it is at the head's line after deliverable 2; give the symbol, not a line) and `:386-388` repeats "the rule the server's `running_plans_count` states", which is false: reword both to the rule deliverable 2 settled. (b) `doc/claude_review/use-cases/analysis.adoc:244`: `UC-PLN-4` stays `partial` because "the epic head's count is contradicted — it counts a paused plan as running": the count is fixed (PLAN-258 D2, and the rule of deliverable 2); say that `partial` rests on the ended-work clause alone, and do not re-grade without a run. (c) The check `VD-V-06`: `doc/claude_review/visual-design/verification.adoc:47-51` already reads "no raw `button` outside `src/lib/components`"; tighten it to "outside the vocabulary components" (the directory holds 93 files, more than the vocabulary: say which components are the vocabulary by pointing at `doc/design/web-app/components.adoc`), correct `visual-design/analysis.adoc:71` ("now reads …") to quote it, and mark in `verification-results/verify-web-final.adoc:114-120` and `:211` that the five internal buttons (`segmented-control__option` `SegmentedControl.svelte:86`, `chip` `Chip.svelte:84`, `tabs__tab` `Tabs.svelte:131`, `toggle` `Toggle.svelte:54`, `palette__name` `BlockPalette.svelte:90`) are not findings under the tightened check; the record is history, so the correction is a dated note under the finding, not a rewrite of it. (d) `doc/claude_review/verification-results/verify-cli-presentation.adoc`: `CLI-UX-V-01` is `pass` (`:216-217`) while its `S` clause was measured against the refusal and not the view (`:226-227`, `:532-535`): by the record's own strict rule (`:40-42`) that clause is `not verified`; re-grade it and fix the tally the record states. `CLI-VD-V-04` is `pass` (`:162-163`) while its German non-UTF-8 `--json --help` read "was not run" (`:166-174`, `:537-541`): apply the same rule and say what the record decides. `CLI-UX-V-04`: the leaf found no unverified clause in its row (`:270-278`); read it once and leave it, or say what the clause is.
 - Order: `none`
 - Done when:
   - no verification record names `OverviewView.svelte:1590` or a server rule it does not state (evidence order: `none`).
   - `UC-PLN-4`'s sentence names only the ended-work clause (evidence order: `none`).
   - the check `VD-V-06` and the two records that quote it agree, and `verify-web-final.adoc` carries a dated note and keeps its original text (evidence order: `none`).
   - the two CLI rows are re-graded by the record's rule and its tally is recomputed (state the old and the new numbers); `doc-review` of `pm-documents` or the project's `doc-review` skill is run over the changed documents and its result quoted (evidence order: `none`).

## Standing Constraints

- **svelte-core-bestpractices:** load `svelte-core-bestpractices` before any `.svelte` or `.svelte.ts` edit and apply it (runes, `$effect` cleanup, event handling, styling); a Standing Constraint, not a `Skills:` line.
- **modern-web-guidance:** load `modern-web-guidance` before any CSS edit and run its search and retrieve for the technique used; apply what it returns. (This plan edits no CSS unless a text fix of deliverable 1 needs it.)
- **Web Standards** of `CLAUDE.md`: no `{@html}`, no timer wait in a test (wait on the condition), flat ESLint, the npm scripts stay.
- **Java standards of `CLAUDE.md`:** no Mockito, test input from `Generators` with `@EnableGeneratorController`, `CuiLogger`, no generic catch.
- **No contract is invented.** `ActiveEpicSummary.java` gets Javadoc and nothing else: the JSON key `running_plans_count` and the record's components stay; `pm-api` has no behavioural change. A change that needs one is a finding in the inbox.
- **Records are history.** A verification record is corrected by a dated note under what it got wrong, except the lines this spec names; no record's verdict is flipped without the run or the rule that justifies it, stated next to it.
- **Files this plan must not touch:** everything PLAN-259 (the 22 raw elements: `BottomBar`, `CommandPalette`, `NavRail`, `GapStrip`, `PlanView`, `ProjectExplorerView` lines of the raw elements, `SettingsView`, `ProcessDesigner`, `vocabulary-baseline.json`) and PLAN-260 (`chat/store.ts`, `WorkControlPanel`, `EpicView` ended branch, `chat.spec.js`) own. `ProjectExplorerView.svelte` is edited here at the head count (`:1366`) only. This plan starts after both have landed (see Dependencies) and merges `main`.
- **No change outside this repository.** The sibling repositories are read-only and read at `origin/main`.
- **Ports of this plan:** mock web port `22610`, app port `22611` (`AGENTS.md` § Ports); pass them to every mock, app and e2e start; other plans run at the same time, so stop only what you started, and an assigned port that is in use is a blocker, never a reason to take another.
- **Test-change exception:** the unit and spec tests named above change in this plan; `text-guard.spec.js` changes; no other e2e spec changes.
- **Order of evidence:** as stated per deliverable.
- **ZERO Sonar findings:** the pull request carries 0 open new-code issues and the hotspots to review are read; state both numbers in the landing message.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the rule decided for the head count with the design lines, the number of findings per rule of the guard's report-mode run, the mutated line per test and every unmet Done-when; `deliverables_done` counts only fully met deliverables. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the guard's rule set is six names in a frozen array and the same six regex or special cases in `FIXED_RULES`/`scan()` — read at `pm-web-e2e/tests/helpers/textGuard.js:36-44,193-223`
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `text-guard.spec.js:39-58` asserts that the set of rules found on `ONE_VIOLATION_PER_RULE` equals `TEXT_GUARD_RULES`, so a seventh rule fails it until the fixture has a case
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `OverviewView.svelte:1079` counts every plan whose state is not `paused`; `ProjectExplorerView.svelte:1366` and `WorkListColumn.svelte:147,165` read the server field; `EpicView.svelte:654-664` counts strictly `running`
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `ActiveEpicSummary.java:30` says only "number of actively running plans"; the comment at `OverviewView.svelte:1075-1078` claims a rule it does not state
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `fully-onboarded.json:153` and `:216` say `running_plans_count: 3` while one running and one paused plan are drawn
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `AnswerCommand.java:1149-1151` returns `null` for a waiver and is unreachable (waivers go to `runInteractiveWaiver` at `:651-654`); `AnswerChatTest.waiverOffersNoChat` passes without it
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `TuiKeyRegistryTest.java:182-219` has two `continue`s and no counter, and covers German only
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- OBSERVED: `WorkListColumn.test.ts:274-279` passes alone because it compares the original `matchMedia` with itself
  - verdict: corroborated | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: re-read at 9bdd56e9 on 2026-12-13 by the orchestrator after PLAN-259 and PLAN-260 landed: the claim's anchors are unchanged by the two merges (fixture lines 153 and 216 still say running_plans_count 3; ProjectExplorerView head-count read moved from line 1366 to 1367; WorkListColumn 147 and 165 and OverviewView 1076 unchanged); the earlier evidence stands
- HYPOTHESIS: the report-mode run of the new rule over the product's real views finds the strings of CC-F-05 (`r) entfernen`, `ended ended 12 Sep`) and not many more; if it finds many, the extra ones are listed and not fixed here (verify-at-outline)
- HYPOTHESIS: `fit` (`TuiKeyRegistry.java:365-387`) drops a body cell that would fit in a window a German footer can reach (L3-1); the leaf could not construct one (verify-at-outline)
- HYPOTHESIS: the design names the rule of the head count; if it does not, `running` only is adopted (verify-at-outline)
- Verify-first clause: line numbers drift; PLAN-259 and PLAN-260 edit nearby files and have landed before this plan starts; re-read every anchor at the head before scoping.
  - verdict: unverifiable | checked_at: 9bdd56e9 | by: ui-improvements/analyze | rescoped: n/a | evidence: procedural verify-first clause; re-stated at 9bdd56e9, still procedural

## Expected Surface

- OBSERVED: `pm-web-e2e/tests/helpers/textGuard.js`
- OBSERVED: `pm-web-e2e/tests/text-guard.spec.js`
- OBSERVED: `doc/claude_review/cross-cutting/proposals.adoc`
- OBSERVED: `doc/claude_review/cross-cutting/verification.adoc`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/ExternalLink.svelte`
- OBSERVED: `pm-web-app/src/lib/display/projectCounts.ts` [append]
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- OBSERVED: `doc/design/terminal-client/24-reports.adoc`
- OBSERVED: `doc/design/terminal-client/25-system.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-web-work-views.adoc`
- OBSERVED: `doc/claude_review/use-cases/analysis.adoc`
- OBSERVED: `doc/claude_review/visual-design/verification.adoc`
- OBSERVED: `doc/claude_review/visual-design/analysis.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-web-final.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-cli-presentation.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-259, PLAN-260
- Why: PLAN-259 edits `ProjectExplorerView.svelte` and the vocabulary components, PLAN-260 edits the chat and the ended panel; this plan reads the head count at `ProjectExplorerView` and the records of what both leave. Starting after both have landed also keeps the plan's anchors true; an emit before then is refused by the dependency admission.
- Overlaps with (`corpus cross-check` at emit): none expected beyond `ProjectExplorerView.svelte` with PLAN-259, which has landed by then.
- Sequencing inside the plan: deliverable 1 and 4 are independent; deliverable 2 before 5; 3 anywhere.
- Adjacent to: the new epic `ui-improvements-2` (its register lists what this plan did not take); PLAN-253 and PLAN-255 (the records this plan corrects further).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-261-last-small-residues-of-the-epic.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.
