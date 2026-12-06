# PLAN-219: Documents Written by Others at the Start, Part 2: The Mark in Both Clients

epic: ui-improvements
workstream: WS-04

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-29 (handle-open, the operator: "1") that staged the work package `doc/plans/start-documents-by-others.adoc` (index row `doc/plans/README.adoc:432-436`, `open`, its dependencies `start-contract`, `cli-start`, `web-start` all `done`) with the StartView residue as its D0. **Split:** that D0 is PLAN-218 (part 1, which runs first); this is the package itself (218b). Engine anchor: pm-mcp-core #667 `c9a2bdd1` ("documents written by others: the pick's `by_others`, the manifest trust `third_party`"). Grounded at `origin/main` `0dad9a66` (pm-mcp-clients) and `3315b8a7` (pm-mcp-core). Workstream WS-04: the contract, mock and terminal parts outweigh the web part.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Its contract change is the package's: one enum value and one link argument from the engine's specification. Line numbers are at `0dad9a66`.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; NOT emittable until the CARRIER of the mark is settled (the operator and an engine-brief item). The three sides disagree: the engine spec puts `by_others` on the `pick` link of `source-documents.pick` (`09-bootstrap-and-lessons.adoc:183`; `add_documents` takes no arguments `:47`); the web sends `act('add_documents', {documents: paths})` (`StartView.svelte:549`); the terminal sends the body key `path` (`StartDialogue.java:511`); the mock ignores both (`StartRegistry.java:860-877`). No engine implementation of `by_others`, `third_party`, `files_omitted`, `lines_omitted`, `plan_changes_files` exists: the clients build against the specification and the mock; `pm-e2e` in `plan-marshall-mcp` covers the real daemon. Open for the operator: follow the engine's two-step `pick`, or have the engine adopt `add_documents`? Where does the terminal key for `o) written by others` come from (it is missing from `21-texts-starting.adoc`)? Split the web half (D3) off (optional)?
> - Refresh: `PlanCommand.java:889`, `EpicCommand:431`, `RecipeCommand:81`; `client.ts:1624` (`SourceTrust`), `StartRegistry.defaultTrust :1308-1312` (was `:1301`); `SourceTrust.java:24-30` has TRUSTED and UNTRUSTED only; the three catalogue keys exist only in the design (`starting-work-sources-texts.adoc:57-65`).
> - "After PLAN-218" is soft (disjoint regions). Never beside PLAN-140 (5 shared code files). 218 + 219 would be 7 deliverables: no merge; the client split lives inside this plan (D1 contract and mock first, then D2 terminal and D3 web). About 19-21 code files (over the drafting rule's 15). Overlap with the running PLAN-213: `client.ts` only (`:118,:1200,:3946` vs `:1624`).

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): the CARRIER of the `by_others` mark follows the engine's specification: the `pick` link of `source-documents.pick` (`09-bootstrap-and-lessons.adoc:183`); the clients and the mock move to it (the web's `add_documents` argument and the terminal's body key `path` are replaced); the engine brief gets the one question that `add_documents` takes no arguments. The terminal key for `o) written by others` is a catalogue decision of D2.

> **Landing note 2026-12-04:** PLAN-218 (#709 `0e07b7b3`) landed: "depends on PLAN-218" is met; the fields it reworked are untouched by this plan as stated; `StartView.svelte:547-557` (`addDocuments`) shifted; re-ground at emit.

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `client.ts:1623/1624` is `:1633/1634` (lines 12, 34, 138, 139).

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): no further operator word is needed to emit: the carrier is decided (the engine's `pick` link of `source-documents.pick`, 2026-12-03) and the engine spec holds it (`pm-mcp-core` `state-catalogue/09-bootstrap-and-lessons.adoc:183`). It waits only for a free slot and never beside PLAN-140; it shares `StartView.svelte` and its test with the running PLAN-236 (2 files, under the five-file rule). Re-ground the `client.ts` (+10 after `:553`) and `StartView` (`:547-557`) anchors at emit. The engine question that `add_documents` takes no `by_others` argument is now question 14 of `briefs/engine-contract-questions.md`.

> **Emit note 2026-12-05** (the operator: "analyze, land and emit", chose PLAN-219 for the free slot after the overlap question; re-grounded read-only at `main` `27b85c2b` by a level-3 leaf; gates at emit: surface declarative, `spec-skills` `emit_allowed`, 0 Done-when findings, no blocking verdict row, dependencies admitted; overlap with the running plans: PLAN-236 2 files (`StartView.svelte`, `StartView.test.ts`) and PLAN-44 3 files (`EpicCommand.java`, `PlanCommand.java`, `StartRenderer.java`), both under the five-file rule): nothing this plan builds is on `main` (no `by_others`, `third_party` or `pick` link in any code) and no premise is refuted. For the lane:
>
> - **The carrier does not exist in code.** The `source-documents.pick` link is in the engine spec and `doc/design/shared/starting-work.adoc:73` only; the contract and the mock have `add_documents`, a plain POST to `start.sources` (`projects-and-start.json:1112,1167-1169`). The mock's `addDocuments(entry)` reads no body (it writes `DEFAULT_DOCUMENT`, `StartRegistry.java:866,874,876`), and the two clients already disagree: the terminal sends `path` (`StartDialogue.java:506-511`), the web sends `documents` (`StartView.svelte:583`, asserted at `StartView.scenarios.test.ts:230`). D1 therefore adds the pick link or renames `add_documents`, makes the mock read the paths and `by_others`, and edits the scenario JSON; the "same paths" Done-when of `StartRegistryTest` needs that read. `SourceTrust` has two values only (`SourceTrust.java:24`).
> - **Anchors moved; re-read at start:** `StartView` `addDocuments` is `:581-591` (not `:547-557`); `client.ts` `SourceTrust` type is `:1636` (the `Source.trust` field `:1662`), not `:1623`; `PlanCommand --document` is `:889`; `StartRegistry.defaultTrust` is `:1308-1312`; the `starting-work.adoc` `by_others` bullet is `:73`.
> - **The surface is understated; add:** `pm-web-app/src/lib/views/StartView.scenarios.test.ts`, `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartContractTest.java` and `StartScenarioTest.java` (both exercise `add_documents`; the mock has a second class named `StartContractTest` beside the pm-api one) and `pm-mock-runtime/src/main/resources/scenarios/projects-and-start.json` (about 20 `add_documents` links, 3000+ lines). The size flag stands (more than the 19-21 files).
> - **Sequence inside the plan:** D2 (terminal) after PLAN-44a lands, or rebase onto it: PLAN-44a rewrites the glyph literals in `StartRenderer`, `EpicCommand` and `PlanCommand`. D3 (web) after PLAN-236 lands, or rebase: it shares `StartView.svelte` and its test. The terminal `o) written by others` catalogue key is a D2 decision reported in the PR (no key exists). `StartAnswers.documents` is a plain `List<String>` (`:36`), so the mark needs a new field.

## Objective

The operator can mark picked documents as written by others: a list a capture tool made from a screen and a voice recording, or a colleague's notes. They are then read as third-party content, not as the operator's own words.
- **The engine** (pm-mcp-core `3315b8a7`):
- The `pick` link of `source-documents` takes `by_others`, a boolean, `false` by default (`doc/specification/state-catalogue/09-bootstrap-and-lessons.adoc:183`).
- Marked documents are recorded with the trust `third_party` (`:171`, anchor `documents-by-others`).
- The manifest's `trust` is `trusted`, `third_party` or `untrusted` (`:184`).
- The specification also covers the source directory (`filesystem-layout/03-project-store.adoc#source-directory`) and third-party content on this machine (`model-work/07-untrusted-text-screening.adoc#third-party-content`).
- **The design:**
- The web app shows a check under the picked files, off by default (`start.documents.by_others`, hint `start.documents.by_others_hint`). The source's line then says `written by others` (`start.state.by_others`) (`doc/design/shared/starting-work.adoc:74`).
- The texts are in en and de (`doc/design/shared/starting-work-sources-texts.adoc:57-67`).
- The terminal offers `--by-others` and `o) written by others` after the pick, and the line ends with `written by others` (`doc/design/terminal-client/18-starting.adoc:27,108`).
- **Today nothing of it exists:**
- `git grep` finds no `by_others` or `third_party` in `pm-api`, `pm-mock-runtime`, `pm-operator` or `pm-web-app`.
- `SourceTrust` has `TRUSTED` and `UNTRUSTED` only (`pm-api/src/main/java/de/planmarshall/api/start/SourceTrust.java:24-30`).
- The web client types trust the same way (`pm-web-app/src/lib/api/client.ts:1623`).
- The web app adds documents through the link `add_documents` with `{ documents }` (`StartView.svelte:547-557`).
- The terminal draws only `untrusted` (`pm-operator/.../StartRenderer.java:295-296`).
- The mock defaults the trust per kind (`pm-mock-runtime/.../StartRegistry.java:956,1301`).

## Deliverables

1. **The contract and the mock carry the mark (package task 1)**
 - What:
 - **`pm-api`:**
   - `SourceTrust` gains `THIRD_PARTY("third_party")`, documented as the engine documents it (`09-…:171,184`).
   - The documents act of the start contract carries `by_others`, `false` when absent. This covers the link argument of `add_documents` and, for the terminal's one-shot `plan add` / `epic add` / `recipe run`, `StartPlanRequest` (`StartPlanRequest.java:32-76`). The outline settles which carrier is the contract's (verify-at-outline).
   - `SourceResource` reads and writes the new trust.
 - **Catalogue:** the keys `start.documents.by_others`, `start.documents.by_others_hint` and `start.state.by_others` come in en and de with the design's words (`starting-work-sources-texts.adoc:57-67`).
 - **The mock:** `StartRegistry` records documents added with `by_others: true` with the trust `third_party`, and without it as `trusted` (`:956`, `:1301`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `StartContractTest` (or the start codec test): `third_party` round-trips through `SourceTrust` and `SourceResource`, and a documents request with and without `by_others` writes and reads it. It fails on a revert (evidence order: `test-first`).
 - `StartRegistryTest`: documents added with `by_others: true` are listed with trust `third_party`, and without it with `trusted`, in both cases with the same paths and state. It fails on a revert (evidence order: `test-first`).
2. **The terminal offers the mark and shows it (package task 2, terminal half)**
 - What:
 - `--by-others` on `plan add`, `epic add` and `recipe run`, beside `--document` (`PlanCommand.java:797`, `EpicCommand.java:431`, `RecipeCommand.java:81`; `18-starting.adoc:27`). Without `--document` it is refused with a catalogue line.
 - In the dialogue, after the documents are picked, `o) written by others` marks them (`StartDialogue.java`, `StartAnswers.java`; `18-starting.adoc:108`).
 - A source with trust `third_party` ends its line with `written by others` (`StartRenderer.java:295-296`), never with `untrusted`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `StartDialogueTest` (and the command tests), against the mock runtime: a run with `--by-others` and one with `o` add marked documents whose line ends with `written by others`. A run without them adds unmarked documents with no mark. It fails on a revert (evidence order: `test-first`).
 - Terminal check through the screen capture harness (`doc/design/terminal-client/27-tui-testing.adoc`), saved as `pm-operator/src/test/resources/screen-captures/PLAN-219.txt`, in `en` and `de` (evidence order: `mutation-after`).
3. **The web app offers the check and shows the mark (package task 2, web half)**
 - What:
 - Under the picked files, a check _Written by others_ (`start.documents.by_others`), off by default, with its hint. Where the files are picked (`ConfinedFilePicker.svelte:180-195`), it is a `CheckField`.
 - The add posts `by_others` with the documents (`StartView.svelte:547-557`).
 - `client.ts`'s `SourceTrust` (`:1623`) gains `third_party`.
 - `SourceList.svelte` shows `written by others` (`start.state.by_others`) on a `third_party` source's line, and never `untrusted` for it (`:86-90`, `:130-133`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `StartView.test.ts` (or `ConfinedFilePicker.test.ts`): picking with the check posts `by_others: true`, and without it posts no `true`. A `third_party` source's line reads "written by others" and a `trusted` one shows no mark. It fails on a revert (evidence order: `test-first`).
 - Browser check (Playwright MCP), scenario `projects-and-start`:
   - Pick documents once with the check and once without.
   - The list shows `written by others` only on the marked source.
   - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify`, and the same with `-Pintegration-tests`;
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=22190 PM_WEB_PORT=22191 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22190`, app port `22191` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario projects-and-start --web-port 22190`; not a bare `exec:java`), then the app (`PM_MOCK_WEB_PORT=22190 ./pm-web-app/start.sh -p 22191`).
2. Pair afresh each session (`POST http://127.0.0.1:22190/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **Code standards of `CLAUDE.md`:**
- Java 25. No generic `Exception`/`RuntimeException` in production code. `CuiLogger` through `LogMessages`. Package-private over public. No `System.out`/`System.err` except the CLI's own output.
- JUnit 5 only (no Mockito, PowerMock or Hamcrest). Input test data from `Generators` with `@EnableGeneratorController`. The expected value of a contract (a wire name such as `third_party`, a catalogue text) stays literal.
- Every new text is in the catalogue in English and German. `LiteralTextGuardTest` stays green.
- Output safety: control sequences are removed from every runtime string the terminal prints.
- **No new dependency or plugin.** The only contract change is the engine's `by_others` and `third_party`, nothing else. Pre-1.0: no compatibility shim. Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. A test is fed with the values the wire sends, never with a pair the contract does not define.
- **A finding that needs an engine or design decision** (the terminal's key for `o) written by others`, which `21-texts-starting.adoc` does not list) is reported in the pull request and the landing message, never decided silently.
- **Keep the change minimal:**
- Change the files of the Expected Surface only.
- These stay untouched: the sources step's fields that PLAN-218 reworked, and the decomposition block of `StartView.svelte` (PLAN-215's).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **The package's index row:** `doc/plans/README.adoc:432-436` moves to `done` in the same pull request when every task's proof holds, as `project-setup.adoc` (_Planning the Work_) says.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: the engine's `pick` takes `by_others`, and marked documents get the trust `third_party` — read at pm-mcp-core `3315b8a7` `doc/specification/state-catalogue/09-bootstrap-and-lessons.adoc:171,183,184` (from #667 `c9a2bdd1`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-mcp-core 09-bootstrap-and-lessons.adoc:171 documents-by-others sets trust third_party; :183 the pick link has by_others (boolean, false by default). The engine commit c9a2bdd1 (#667) exists.
- OBSERVED: the package, its tasks and proofs, and its index row — read at `doc/plans/start-documents-by-others.adoc:12-19`, `doc/plans/README.adoc:432-436` (dependencies `done` at `:234-250`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: start-documents-by-others.adoc:12-19 holds the two tasks and proofs. README.adoc:432-436 is the index row (open, depends on start-contract, cli-start, web-start); those three are done at :234-250.
- OBSERVED: the web design, the texts and the terminal design — read at `doc/design/shared/starting-work.adoc:74`, `doc/design/shared/starting-work-sources-texts.adoc:57-67`, `doc/design/terminal-client/18-starting.adoc:27,108`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: starting-work.adoc:74 (by_others check); starting-work-sources-texts.adoc:57-67 holds start.state.by_others, start.documents.by_others and its hint; 18-starting.adoc:27 (--by-others) and :108 (o) written by others).
- OBSERVED: no `by_others` or `third_party` in the code — `git grep` over `pm-api`, `pm-mock-runtime`, `pm-operator`, `pm-web-app/src` at `0dad9a66`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git grep for by_others|third_party|byOthers over pm-api, pm-mock-runtime, pm-operator and pm-web-app/src at 46c6977d returns no hits.
- OBSERVED: `SourceTrust` has two values; the web types the same — read at `pm-api/src/main/java/de/planmarshall/api/start/SourceTrust.java:24-30`, `pm-web-app/src/lib/api/client.ts:1623`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: SourceTrust.java:24-30 has TRUSTED and UNTRUSTED only. client.ts:1623 is export type SourceTrust = 'trusted' | 'untrusted'.
- OBSERVED: the web adds documents by `add_documents` with `documents` — read at `pm-web-app/src/lib/views/StartView.svelte:547-557`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:547-557 addDocuments calls act('add_documents', { documents: paths }) and then opens the copy/move mode.
- OBSERVED: the mock's trust default and the terminal's `untrusted` line — read at `pm-mock-runtime/.../StartRegistry.java:956,1301`, `pm-operator/.../StartRenderer.java:295-296`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartRegistry.java:956 uses source.kind().external() ? TRUSTED : source.trust(); defaultTrust at :1308-1312 (drifted from :1301). StartRenderer.java:295-296 appends start.state.untrusted for UNTRUSTED.
- OBSERVED: the `--document` options — read at `PlanCommand.java:797`, `EpicCommand.java:431`, `RecipeCommand.java:81`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: --document options with description Input documents at PlanCommand.java:797, EpicCommand.java:431, RecipeCommand.java:81.
- HYPOTHESIS: `by_others` travels as an argument of the client's `add_documents` link and of `StartPlanRequest`, not as a separate `pick` act — confirm/refute at the start contract (verify-at-outline); follow the contract the mock serves
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis, verify-at-outline against the start contract the mock serves; engine spec :183 puts by_others on the pick link, so the client's add_documents link would need a design decision.
- HYPOTHESIS: the check sits in `ConfinedFilePicker`'s footer under the selected files, so it stands even when copy or move is not asked — confirm at outline against `starting-work.adoc:74`
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis to confirm at outline against ConfinedFilePicker; needs a design decision (starting-work.adoc:74 says only a check under the picked files).
- HYPOTHESIS: the terminal's `o) written by others` needs a catalogue key the design does not list — confirm at outline; report it if so
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 21-texts-starting.adoc has no key for the by-others mark (no by_others or by-others hit); 18-starting.adoc:108 names o) written by others. So the terminal catalogue lists no key for it.

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/SourceTrust.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/SourceResource.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/StartPlanRequest.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties` — present at `0dad9a66`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/StartContractTest.java` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/StartRegistryTest.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartAnswers.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/SourceList.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts` — present at `0dad9a66`
- OBSERVED: `doc/plans/README.adoc` — present at `0dad9a66`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/projects-and-start.json` — present at `0dad9a66`, touched only if the scenario must offer a marked source
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/PLAN-219.txt` — new

## Dependencies and Sequencing

- Depends on: PLAN-218
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): PLAN-218 (part 1). It runs after PLAN-218 lands, because both change the sources step of `StartView.svelte`.
- **The package's dependencies** (`start-contract`, `cli-start`, `web-start`) are `done` (`doc/plans/README.adoc:234-250`).
- **Size:** about 19 code files, above the 15 the drafting rule prefers. If the outline counts more, the web half (deliverable 3) may go to a part 3 on the operator's word. The contract and the terminal stay together.
- **Overlaps** (code files; none reaches 5):
- PLAN-140 (staged): 3, `StartDialogue.java`, `start.en.properties` and `start.de.properties`, in other entries (the chat place against the documents' mark).
- PLAN-215 (staged with this run): 1, `StartView.svelte`, in the decomposition block.
- PLAN-207 (staged): 0. It moves no start component.
- PLAN-179 (running, #644): 0.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-219-start-documents-by-others-mark.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
