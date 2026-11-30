# Design session brief: ui-improvements (2026-11-30)

**Ground truth used for this brief.** `pm-mcp-clients` `origin/main` `ae80c281`, `pm-mcp-core` `origin/main` `340cfc04`, `plan-marshall-documentation` `origin/main` `5367da2`. Ledger paths are relative to `.plan/local/worktrees/_orchestrator/.plan/orchestrator/ui-improvements/`. Unless a line names another repository, every `doc/…` and code line was read on clients `origin/main` with `git show origin/main:<path>`.

**Mandate.** The operator made two calls on 2026-11-29: Q-32 ("1. but make it a separate claude code session, after we handled all open questions and analyzed the current landings"; epic.md:296) and Q-25 ("2, but same as before: A separate claude code session"; epic.md:297, decision.log:642-643). Together they send these items to one direct design session.

**How the session runs.** It follows the precedent of the D1–D6 sessions (epic.md:258-263; PLAN-141):
- Documents only. One pull request in `pm-mcp-clients`. Changed documents go to `Status: DRAFT`. The operator sets `AGREED` as the last commit and gives the merge word. No auto-merge.
- The session asks the operator one question at a time.
- A text key the design names but no catalogue carries goes into the document's *Texts to add* table (ADR 002, `doc/adr/002-tests-read-no-documentation.adoc:43-46`).
- No code. The session writes nothing under `.plan/orchestrator/` except its own inbox message.

## Agenda at a glance

| # | Item | Already decided on main? | Waiting plans |
|---|---|---|---|
| 1 | `sanity-check` phase icon row | No | § 2 seven-phase plan (not staged); PLAN-65 (parked) |
| 2 | Sanity-check question | No (no client design) | § 3 client plans (not staged; engine Milestone 10); PLAN-44 roles note |
| 3 | Protected-path decision (#578) | Spec yes (#578 merged); client design no | § 3 client plans (engine Milestone 7); PLAN-44 roles note |
| 4 | PLAN-44's five decisions | No | PLAN-44 (split 44a/44b), PLAN-50, PLAN-63 |
| 5 | Q-4: web without browser storage | No | None staged (follow-up of PLAN-203 D3) |
| 6 | Q-26: PLAN-48 `--json` | Partly (`15-overview.adoc:20`) | PLAN-48 |
| 7 | Q-27: PLAN-85 toggle and dictation owner | Placement of dictation yes (PLAN-141 Q7); owner no | PLAN-85 |
| 8 | Q-28: PLAN-73 `state-id` rule | Partly, for the designer's unit ids (`texts-and-languages.adoc:194-196`) | PLAN-73 (parked) |
| 9 | `--color-border-strong`'s look | Value is in the design; the look is not | None |
| 10 | `22-texts-actions.adoc` as a catalogue link | No | PLAN-140, follow-up doc PR |
| 11 | Setup step's side column (PLAN-193 D1) | **Largely yes**, see below | PLAN-193 D1 (parked), then D4 |
| A | **Extra:** column window (PLAN-190 L3-5) | Design says container-measured; code deviates | Excluded from PLAN-208, needs an owner |
| B | **Candidate, not routed:** PLAN-50 grid widths | No | PLAN-50 |

---

## 1. The `sanity-check` phase icon row

- **(a) Question.** Which icon (metaphor) stands for the phase `sanity-check`, and do its rows go into the visual language now?
- **(b) Context.**
  - `doc/design/web-app/workflow-visual-language.adoc:51` lists the Phases family with six phases plus `flow.land`. There is no `phase.sanity-check`.
  - The catalogue rows are at :197/:203 (execute, finalize). The mapping rows are at :454-459 and :484-489.
  - Assets: only six `pm-web-app/src/lib/icons/workflows/phase-*.svg` exist.
  - The design already names seven phases: `shared/plan-view.adoc:29,45`, `shared/texts-and-languages.adoc:156`, `web-app/process-designer.adoc:24`.
  - Code still has six: `common.en.properties:425-430`, and `PhaseLabel.svelte` uses the neutral icon for the sanity-check root (`processNode.ts:15`, `PlanView.test.ts:1424`).
  - Request: `inbox/archive/doc-review-2026-11-24/doc-review-2026-11-24-001.md:49-57`.
  - **Stale claim:** that message (:57) says `workflowIcons.test.ts` parses the table. On main it reads only SVG files (`workflowIcons.test.ts:80`), per ADR 002. The row is a design gate only.
  - Metaphors already taken: lens = `phase.refine`, eye = `remediation.review`, shield = `remediation.qgate`, checklist = `phase.plan`.
- **(c) Options.**
  - Nobody has proposed a metaphor. The doc-review session (operator-decided round) only asks for "a design row first".
  - The session also decides whether it delivers `workflows/phase-sanity-check.svg` itself or leaves the asset to the § 2 plan.
- **(d) Waiting.**
  - The § 2 "seven phases" client plan is staged only after this session (epic.md:296).
  - PLAN-65 (parked verify) UC-V-06 waits on the seven-phase package (`plans/PLAN-65-*.md:95,105-106`).
- **(e) Write to.** `doc/design/web-app/workflow-visual-language.adoc`: `#families` :51, `#catalogue`, and `#mapping` (both `phase-sanity-check` and `sanity-check`).
- **(f) Record.** DS-1.

## 2. The sanity-check question

- **(a) Question.** How do both clients show the one sanity-check question per run? It lists items grouped by step with evidence, each answered `accept`, `accept_kind` (after a confirmation that states the consequence) or `fix`.
- **(b) Context.**
  - Engine: pm-mcp-core `doc/specification/phase-workflows/09-sanity-check.adoc:45-53` (`#sanity-check-question`, operator wait `sanity.question`, answers changeable until the wait closes, no time limit).
  - Storage and reading: :56-62, including the PR-body `## Sanity Check` section. A `credential_shaped` item's value is never shown (:40, :50).
  - The client design has nothing yet: no hit for `accept_kind`, `sanity.question` or `footprint_violation` under `doc/design`, `pm-api`, `pm-web-app` or `pm-operator`.
  - Request: doc-review-2026-11-24-001.md:59-61, 70 ("Plan section 3 as design packages first"). It serves roadmap Milestone 10.
  - Natural hooks: `shared/decisions.adoc` `#parts` :99 (decisions in parts) and `#waiver` :156 (a pattern for a special decision).
- **(c) Options.**
  - The doc-review session (2026-11-24) proposed designing it in one pass with item 3, as "operator questions on the actual change".
  - No layout option is on record.
- **(d) Waiting.**
  - The § 3 client plans (not staged). They also wait on engine Milestone 10 (epic.md:296).
  - PLAN-44 must apply the colour roles to these dialogues once they are designed (`plans/PLAN-44-*.md`, Re-Grounding 2026-11-25, last bullet).
- **(e) Write to.**
  - `doc/design/shared/decisions.adoc`, a new section (or `#parts`), with keys in `shared/decisions-texts.adoc` *Texts to add*.
  - The terminal form in `terminal-client/14-transcripts-decisions.adoc`.
  - The phase row in `shared/plan-view.adoc` if needed.
- **(f) Record.** DS-2.

## 3. The protected-path decision (clients #578)

- **(a) Question.** How do both clients show the hold on a commit that touches a protected path? It shows the diff of exactly those paths, answered `accept` (covers exactly that diff) or `refuse` (a bounded fix task reverts it).
- **(b) Context.**
  - #578 is MERGED (2026-11-25, `359c1bbd`). It changed one line, `doc/specification/harness-integration/01-harness-detection.adoc:70`, to: "A plan's change to them waits for the operator's decision on the actual diff".
  - Engine:
    - pm-mcp-core `phase-workflows/03-q-gate-and-execute.adoc:153` (`#protected-paths`: four families; condition `footprint_violation` of kind `protected_path`, whose facts carry the diff; only the operator ends the hold; `accept`/`refuse` semantics);
    - `state-catalogue/01-conventions-generic-conditions.adoc:241`;
    - `05-git-commit-and-push.adoc:86`.
  - No client design exists.
  - Request: doc-review-2026-11-24-001.md:61. It serves Milestone 7.
  - It is a *hold* ended by an operator act, so `shared/work-actions.adoc#holds` (:277) fits as well as `decisions.adoc`.
- **(c) Options.**
  - Same pass as item 2 (doc-review session).
  - Where it lives: `work-actions.adoc#holds` or `decisions.adoc`. Not proposed by anyone yet; the session picks.
- **(d) Waiting.** The § 3 client plans (engine Milestone 7) and the PLAN-44 roles note.
- **(e) Write to.**
  - `doc/design/shared/work-actions.adoc#holds` or `shared/decisions.adoc`.
  - The terminal side in `terminal-client/19-actions.adoc` (`#holds`) or `14-transcripts-decisions.adoc`.
  - Keys go to *Texts to add*.
- **(f) Record.** DS-3.

## 4. PLAN-44's five design decisions

- **(a) Question.** Settle five conflicts between the terminal design and PLAN-44 so it can be split into 44a (Style, Glyphs, guard) and 44b (roles, brand line, styled-segment rows).
- **(b) Context**, re-read on main:
  1. **ASCII of ✓.** `ok` in `terminal-client/03-dialogues.adoc:349`, but `+` in `shared/plan-view.adoc:74` and in `pm-api` `NodeState.java:18` (`DONE("done","✓","+")`).
  2. **`LANG=C`.** The design says "if the locale is not UTF-8 … ASCII only. Line drawing keeps the terminal's line set" (03-dialogues:322). PLAN-44's Done-whens say "no byte above 0x7F" (D1/D2). The German catalogue (umlauts) under `LANG=C` is unaddressed.
  3. **Kind tints against roles.** Plan = cyan and epic = magenta (`shared/plan-overview.adoc:119,124`), but the five colour roles plus two weights make cyan = `running` and have no magenta (03-dialogues:282-315).
     - Glyph collisions on main: `◇` is the decision node (03-dialogues glyph table, :322-349) but the epic kind (plan-overview:122); `▸` is the collapsed node but the plan kind (plan-overview:117).
  4. **Greeting.** `plan-marshall <version> · runtime running` (`15-overview.adoc:54`) against `✓ Runtime running (pm-mcpd 0.9.0)` (`05-transcripts-entry.adoc:46,62`; `operator.en.properties:137`).
  5. **`console.colour`.** Named only at 03-dialogues:320. pm-mcp-core `340cfc04` has **no `console.*` key at all**, not even `console.full_screen`, although `15-overview.adoc:521` links that key to `12-machine-stores.adoc`. `TuiScreenDriver.java:214` reads `console.full_screen` itself.
  - Also open in the spec: a styled-segment row model (`TuiRow` is one plain string), which PLAN-50 needs. Glyph-table gaps: `‖`, `◆`, `▪`, `–`, `—`, `•`, box drawing.
  - Source: `plans/PLAN-44-*.md` (Re-grounding 2026-11-10 "OPEN DESIGN DECISIONS"; 2026-11-25).
- **(c) Options.** All listed by the orchestrator's cleanups of 2026-11-10 and 2026-11-25, with no recommendation recorded:
  1. `ok` or `+`.
  2. Keep the terminal's line set, or ASCII-only line drawing; and decide German under `LANG=C`.
  3. Tints as extra roles, or five roles only.
  4. Either greeting wording.
  5. Define `console.colour` (in `machine-config.json`, which is an engine schema change via `briefs/engine-contract-questions.md`), or drop it and rely on `NO_COLOR` / `TERM=dumb` / no TTY.
- **(d) Waiting.**
  - PLAN-44, amended and split after the answers. It still runs after PLAN-42/42a (epic.md:297).
  - PLAN-50 holds for PLAN-44 (`plans/PLAN-50-*.md:80,104-106,126`).
  - PLAN-63 (verify) depends on PLAN-44 and PLAN-50 (`plans/PLAN-63-*.md:77`).
- **(e) Write to.**
  - `terminal-client/03-dialogues.adoc` (:282-349).
  - `shared/plan-view.adoc` (:70-76).
  - `shared/plan-overview.adoc` (:110-124).
  - `terminal-client/15-overview.adoc` (:54).
  - `terminal-client/05-transcripts-entry.adoc`.
  - An engine line, if `console.colour` stays.
- **(f) Record.** DS-4.1 to DS-4.5.

## 5. Q-4: the web app without browser storage

- **(a) Question.** What does the web app show when the browser blocks site storage (`localStorage` throws `SecurityError`), so a pairing cannot be kept?
- **(b) Context.**
  - The spec keeps the device secret in `localStorage` so pairing survives restarts (`doc/specification/cli-and-security/03-web-app.adoc:19`).
  - The design mentions only "a cleared storage" (`web-app/entry.adoc:21`), and for the theme "no readable storage" means `system` (`web-app/README.adoc:432`).
  - Code: `client.ts:3099-3112` (`getSecret` / `isPaired`, unguarded).
  - PLAN-203 D3 builds only the guard (the shell lands on pairing) and names the missing state as a design question (`plans/PLAN-203-*.md:94-95,148,164`).
  - Origin: UA-048 (`inbox/archive/ui-audit-2026-11-29/ui-audit-2026-11-29-001.md:105`).
- **(c) Options.**
  1. A "storage unavailable" state on the pairing page. Proposed by the UI audit (UA-048 fix column).
  2. The guard only, with no state. This is PLAN-203 as staged (orchestrator).
  3. Researcher's note, not proposed: a tab-only, in-memory pairing would contradict `03-web-app.adoc:19` and would need a specification change.
- **(d) Waiting.** No staged plan waits. A small follow-up plan after PLAN-203 lands would build the chosen state.
- **(e) Write to.** `doc/design/web-app/entry.adoc` (pairing page), plus *Texts to add*. Also `README.adoc:432` if the theme sentence changes.
- **(f) Record.** DS-5.

## 6. Q-26: PLAN-48 `--json`

- **(a) Question.** Does `--json` pass the runtime's response body through unchanged, or print a documented client envelope? And:
  - is `find --json` in;
  - what do `--watch --json` do;
  - what JSON does a verb print when the runtime is not running?
- **(b) Context.**
  - Today it is a pass-through: `NeedsCommand.java:69-73` prints the raw body.
  - The design contradicts itself:
    - `03-dialogues.adoc:276` says "There is no machine-readable output";
    - `15-overview.adoc:20` says `status --json` (and `plans --json`) give "one JSON document with stable field names";
    - `01-commands.adoc:85,127` declare the options.
  - PLAN-42's D3 (the JSON table) moved to PLAN-48 (epic.md:1555).
  - Schemas must link the enumerations, not copy them (`plans/PLAN-48-*.md:151`, :165).
- **(c) Options.**
  - Pass-through, "decided de facto" in cleanup 2026-11-25 (`plans/PLAN-48-*.md:150`).
  - A client envelope with a hand-written schema test (cleanup 2026-11-10, :117-118).
  - 2026-11-28 re-asked the operator, so it is not settled (:157-159).
- **(d) Waiting.** PLAN-48, which also waits on PLAN-42/42a.
- **(e) Write to.** `terminal-client/03-dialogues.adoc:276`, `15-overview.adoc:20`, `01-commands.adoc`.
- **(f) Record.** DS-6.

## 7. Q-27: PLAN-85's duplicate `BottomBar` toggle and the dictation owner

> **DECIDED 2026-11-30 by the operator (open item 4, option 1) — confirm only, do not re-open.** Both phone toggles go (the More sheet's to Settings → *This browser*; the frame bar's replaced by the pairing and revoked pages' own controls); the tab ships theme and language only, and `web.voice.browser_choice` goes into the voice design's *Texts to add* table. Written into `plans/PLAN-85-*.md` (`## Re-Grounding 2026-11-30`). What remains open for this session is item C below.

- **(a) Question.** Two questions:
  1. Which duplicate language toggle of `BottomBar` goes: the More sheet's (`BottomBar.svelte:202`, `sheet-language-toggle`) or the frame bar's (`:245`, `frame-language-toggle`)?
  2. Who builds this browser's dictation choice, `web.voice.browser_choice`?
- **(b) Context.**
  - Both toggles are asserted in `pm-web-e2e/tests/mobile.spec.js:159,240`.
  - `web-app/README.adoc:432` says "A browser before pairing has no rail", yet the frame bar carries the toggle before pairing.
  - The dictation choice's *placement* is decided: PLAN-141 Q7 says _This browser_ holds theme, language and dictation (`inbox/archive/plan-141/plan-141-001.md`), and `README.adoc:493`, `machine-settings.adoc:78`, `chat.adoc:319` name it.
  - The key is in no catalogue and no web code. The D4 voice package is not staged (epic.md:967).
- **(c) Options.**
  - Toggle: keep the More sheet, make the frame bar the documented pre-pairing place, and fix README's "no rail" sentence. Proposed by the orchestrator, cleanup 2026-11-25 (`plans/PLAN-85-*.md:167,178`). The alternative is to keep the frame bar's only.
  - Dictation: either PLAN-85 builds it, or the voice package owns it, the tab ships theme and language only, and the key goes to *Texts to add* (:179, :195).
- **(d) Waiting.** PLAN-85 (:205). It never runs with PLAN-209 (5 shared code files, `plans/PLAN-209-*.md:183,199`).
- **(e) Write to.** `web-app/README.adoc` (:280, :432, :493), `web-app/machine-settings.adoc:78`, `web-app/chat.adoc:319`.
- **(f) Record.** DS-7a, DS-7b.

## 8. Q-28: PLAN-73's `state-id` rule

- **(a) Question.** Narrow the text guard's `state-id` rule, or allow named exceptions, for host-shaped ids and the designer's unit ids?
- **(b) Context.**
  - The rule is `/\b[a-z]+\.[a-z][a-z-]+\b/g` with `skipInChip: true` (`pm-web-e2e/tests/helpers/textGuard.js:77`); `code`/`pre`/`kbd`/`samp` are skipped (:73-74).
  - The baseline has `ProjectExplorerView` with `github.com` and `de.cuioss`, and `ProcessDesigner` with ids such as `git.stage-and-commit`, `landing.pull-request` and `axis.landing` (`text-guard-baseline.json:44-136`).
  - **Partly decided on main:** `shared/texts-and-languages.adoc:194-196` says a unit id renders its `unit.<id>` title, with the id as a chip where needed. Chips are skipped by the guard, so the designer part may be a code defect, not a design question.
- **(c) Options.**
  - Narrow the rule, or allow them by a named allowlist. Both from the orchestrator cleanups 2026-11-22/25 (`plans/PLAN-73-*.md:33-34,124,131`).
  - Researcher's note: rendering per :194-196 (chip / `<code>`) would remove both without changing the guard.
- **(d) Waiting.** PLAN-73 (parked; its D2 also needs the e2e suite green, :141).
- **(e) Write to.** `doc/design/shared/texts-and-languages.adoc` `#Titles and Ids` (:186-196). The guard itself is PLAN-73's code.
- **(f) Record.** DS-8.

## 9. `--color-border-strong`'s look (PLAN-70 L3-7)

- **(a) Question.** Should every user of `--color-border-strong` keep the heavier 3:1 border that PLAN-70 tuned for inputs, in dark especially?
- **(b) Context.**
  - Tokens: `pm-web-app/src/styles/tokens.css:90,211` (light `#888880`) and :170,255 (dark `#65718b`). `--control-border: var(--color-border-strong)` (:62, :243, :287).
  - Other users: `Button.svelte:150` (secondary), `Compose.svelte:272`, `DataTable.svelte:173` (head), `Link.svelte:186`, `BottomBar.svelte:340`, `CommandPalette.svelte:556`, `NavRail.svelte:443`, `OnboardingView.svelte:395`.
  - Design: `web-app/theme-readability.adoc:43,72`; `README.adoc:248-249,355`.
  - Landing: `landings/PLAN-70.md:24,61` (only one dark screenshot was taken). Routed here at epic.md:1611.
- **(c) Options.** Nobody has proposed any; L3-7 asks for "a deliberate design look". Researcher's candidates:
  - accept as is;
  - give `--control-border` its own value and lighten `--color-border-strong` for non-input uses;
  - move the decorative users (table head, rail, bottom bar, palette) to `--color-border`.
- **(d) Waiting.** No plan waits. Any change needs a new small plan, or a fold into the deferred N14.
- **(e) Write to.** `doc/design/web-app/theme-readability.adoc` (:43, :72) and the token table of `README.adoc` (:248-249, :355).
- **(f) Record.** DS-9.

## 10. `22-texts-actions.adoc` as a catalogue link (ADR 002)

- **(a) Question.** Should the key tables of `terminal-client/22-texts-actions.adoc` be replaced by links to the `operator.{en,de}.properties` packs? And is the scope that one document, or every text document that still restates keys?
- **(b) Context.**
  - The document has 517 lines and 119 restated `operator.*` key rows (`#actions-texts` :20, `#actions-keys` :358). It has no catalogue link.
  - PLAN-138 (#612) added 13 rows, and later changes added more (epic.md:1675).
  - The handle-open routed the 13 rows to the trivial doc PR (epic.md:1676). That was CORRECTED as not trivial, because the section restates about 106 more keys, and sent here (epic.md:1677). #646 (open) does not touch the file.
  - ADR 002 limits its own change to "the 10 documents the tests read" (:49) but binds later changes to "link, not restate" (:87).
  - Still restating on main:
    - terminal `20-texts-projects` (55 rows), `21-texts-starting` (85), `23-texts-settings` (54);
    - shared `cleanup-texts` (68), `starting-work-texts` (99), `starting-work-sources-texts` (60), `system-texts` (131), `work-actions-review-texts` (60);
    - web `process-designer-texts` (127), `onboarding-texts` (59).
  - Pattern to copy: `shared/decisions-texts.adoc:18-19`.
  - Keep the mnemonic rules prose at :360 (no `a`, unique per menu) even if the table goes.
- **(c) Options.**
  - Remove only the 13 rows (the first routing, epic.md:1676).
  - Turn the section into a catalogue link (orchestrator correction, epic.md:1677).
  - Researcher's scope option: apply the same to all the documents listed above, or record in ADR 002 that it applies document by document.
- **(d) Waiting.** PLAN-140 already says "add no restated key rows … link the packs" (`plans/PLAN-140-*.md:69,237`). Otherwise a follow-up doc PR.
- **(e) Write to.** `doc/design/terminal-client/22-texts-actions.adoc`, plus the other documents above if the scope widens; an ADR 002 note if the scope rule changes.
- **(f) Record.** DS-10.

## 11. The setup step's side column for the project setup's chat (PLAN-193 D1)

> **Ledger note 2026-11-30:** the operator split UA-002 out of PLAN-193 on 2026-11-30 (open item 6): the interim fix is the small plan `web-onboarding-chat-dialog` (PLAN-223), which uses the existing `Dialog`. epic.md records it in Decisions 2026-11-30.

- **(a) Question.** Where does the project setup's chat stand now that the onboarding drawer goes?
- **(b) Context. Largely decided on main.**
  - `web-app/chat.adoc:34` places "a question of a project's setup (its decision chat)" beside "the setup step".
  - `chat.adoc:36` says "What goes: the drawer of the project onboarding".
  - `chat.adoc:40` and `navigation.adoc:279` dock the chat right of "a `WizardPage`'s content … (a question of the project's setup step)".
  - Still unstated: that the project onboarding sits on `WizardPage` at all. `view-density-and-filtering.adoc:31` gives `WizardPage` as 720 px, and `navigation.adoc:272` lists the onboarding without a template.
  - Code: `ProjectOnboardingView.svelte` uses no template and has a hand-built `role="dialog" aria-modal` drawer (:937-952; sends via `applyStep('chat')` :584).
  - UA-002 (MAJOR) is this drawer.
  - PLAN-193 D1 is blocked on "no template on the setup step" (`plans/PLAN-193-*.md:14,20-26,109`).
- **(c) Options.** None recorded beyond the design text. What is left to confirm:
  1. The setup step moves onto `WizardPage` with its side column, which is implied by the design.
  2. The interim UA-002 fix. The orchestrator routes it to a Dialog plan. **That routing is not on disk:** epic.md:1129 still says "UA-002 (PLAN-193) … stay in their parked plans". The plan would be `web-dialog-native` (epic.md:525) or N4.
- **(d) Waiting.** PLAN-193 D1 (parked), and with it D4 (`ChatPanel` removal).
- **(e) Write to.** `web-app/navigation.adoc` (:272), `view-density-and-filtering.adoc#templates`, and `shared/project-onboarding.adoc` if the template is to be named.
- **(f) Record.** DS-11.

## A. Extra item routed to "the design session": the column window (PLAN-190 L3-5)

- **(a) Question.** Keep the design's container-measured window, so the code is fixed, or accept the code's viewport switch with a fixed 280 px list column, so the design is changed?
- **(b) Context.**
  - Design: `web-app/navigation.adoc:84-96` (`#window`: computed from the container; list columns 220-320 px, shared out).
  - Code: `$narrowLayout` (`utils/narrowLayout.ts:17`) and a fixed `flex: 0 0 280px`. `templates/columnWindow.ts` is used by the templates but not by `PlanView`.
  - `landings/PLAN-190.md:17,42,76`; epic.md:1106.
- **(c) Options.** Proposed by the PLAN-190 landing analysis (:76): send it to N7 / PLAN-208, or to the design session "if the 280 px trade-off is to be kept".
- **(d) Waiting.** PLAN-208 excludes it explicitly: "goes to the design session or a plan of its own" (`plans/PLAN-208-*.md:263`). There is no owner.
- **(e) Write to.** `web-app/navigation.adoc#window`, only if the trade-off is kept.
- **(f) Record.** DS-A.

## B. Candidate, not routed by the ledger: PLAN-50's grid widths

- **(a) Question.** Fix the overview grid's need and state column widths (need 14, cut to 12; state 12), since the state words are longer.
- **(b) Context.**
  - `terminal-client/15-overview.adoc:61-90` (need 14 / state 12).
  - The state words run up to 22 characters, the German `Landen fehlgeschlagen` is 21, and 80-column behaviour is undefined.
  - `plans/PLAN-50-*.md:98-101,118,126` says "Design amendment first".
- **(c) Options.** None proposed.
- **(d) Waiting.** PLAN-50, which also waits on PLAN-44.
- **(e) Write to.** `15-overview.adoc#full-screen-grid`.
- **(f) Record.** DS-B. Only if the orchestrator adds it to the agenda.

## Decision record the session returns (proposed)

The proposal is both outputs, as the D1–D6 sessions did (precedent: `inbox/archive/plan-141/plan-141-001.md`).

1. **One pull request of design text** in `pm-mcp-clients`.
   - Branch `docs/design-session-2026-11-30`; ideally one commit per decision.
   - Documents at `Status: DRAFT`; the operator sets `AGREED` as the last commit; no auto-merge; merge on the operator's word.
   - Keys go only into *Texts to add* tables.
   - **The gate for every waiting plan is this PR's merge, not the message** (epic.md:260-261).
2. **One inbox message to the epic.**
   - Envelope: `envelope_version=1`, `sender_type=plan`, `sender_id=design-session-2026-11-30`, `epic=ui-improvements`, `kind=finding`, `created=…`.
   - Write it through the plan-orchestrator inbox write. Lesson `2026-11-29-22-002` applies: a message once landed in the main checkout instead of the ledger.
   - Body: one row per DS-id with:
     - the question;
     - the operator's verbatim answer, and who decided;
     - the document and anchor changed, with PR number and head SHA;
     - the plans it unblocks and the amendment it implies (for example "PLAN-44 split 44a/44b; PLAN-85 D2 drops dictation");
     - follow-ups: engine lines for `briefs/engine-contract-questions.md` (such as `console.*` in `machine-config.json`), and new plans to stage.
   - Items the operator defers are listed as "open" with the reason.

## Orchestrator additions (2026-11-30, after the re-groundings)

### C. The phone's onboarding and listener-off pages after PLAN-85 (from PLAN-85's re-grounding)

- **(a) Question.** Under the operator's 4a, the frame bar goes. It also served the phone's onboarding and `ListenerOffView` (`canNavigate` false there too); `onboarding.adoc:41` promises "the phone's bar carries the language and the theme". Where do those controls go on a phone?
- **(c) Options.** Proposed by the re-grounding: the onboarding's own phone head (which carries the brand) carries the pair, `onboarding.adoc:41` says so, and `ListenerOffView` gets none. Alternative: the onboarding keeps a minimal bar.
- **(d) Waiting.** PLAN-85 (its emit verdict is "hold" until this is settled); touches `OnboardingView.svelte`, which PLAN-206 also holds.
- **(e) Write to.** `doc/design/web-app/onboarding.adoc:41`, `web-app/README.adoc:432`.
- **(f) Record.** DS-C.

### D. _held_ in German: "aufgehalten" or "zurückgehalten" (from PLAN-204's re-grounding, PLAN-191 L3-2)

- **(a) Question.** Which German word does _held_ take, as a state and as a wait reason, for a plan and for an epic?
- **(b) Context.** `shared/texts-and-languages.adoc:131` rules _held_ is "aufgehalten" wherever it stands; `state.plan.held=aufgehalten` (`common.de.properties:319`) and `OverviewFormattingTest.java:169` follow it. But `epic-view.adoc:93,129,133,159-161`, `overview.de.properties:125-142`, `operator.de.properties:423` and `state.epic.held=zurückgehalten` (`common.de.properties:326`) use "zurückgehalten"; the web's `epic.views.wait.held` reads `wartet: aufgehalten` (`epic_view.de.properties:59`).
- **(c) Options.** One word everywhere (either), or one per subject (plan "aufgehalten", epic "zurückgehalten") with the rule at `texts-and-languages.adoc:131` rewritten.
- **(d) Waiting.** PLAN-204 D0 (PLAN-191 L3-2; cut from PLAN-204 if not settled before its emit).
- **(e) Write to.** `shared/texts-and-languages.adoc:131`, `shared/epic-view.adoc` Texts rows.
- **(f) Record.** DS-D.

### E. From PLAN-224's drafting (PLAN-42 D2 cut to the design)

- **(a) Questions.** (1) Should every subcommand have `--help` (the old stub `operator.console.help.for` promised one; `01-commands.adoc:147` says "as every picocli command does")? PLAN-224 removes the stub and adds no option. (2) `quit` at the console: PLAN-224 removes it because the design names only `exit` and Ctrl+D (`01-commands.adoc:141`); keeping it is one design line instead.
- **(d) Waiting.** PLAN-224 deliverable 5 (c) and (a).
- **(e) Write to.** `terminal-client/01-commands.adoc:141,147`.
- **(f) Record.** DS-E1, DS-E2.
