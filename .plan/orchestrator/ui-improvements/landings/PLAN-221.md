# Landing Analysis: PLAN-221 — The Intent Panels' Residue

epic: ui-improvements
workstream: WS-03
pr: #722 (merge commit `ba3b8b66`)

> Landing record for PLAN-221 `web-intent-residue`, a runbook-lane plan (sender `rb-221-web-intent-residue`, message `…-001.md`, `deliverables_done=2` of 4, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; no build was run.
> **The headline: by behaviour all 4 deliverables are met in the merged tree. The lane's 2 of 4 grades D2 and D3 down for one evidence-order clause each (the no-builder-check test and the `idPrefix` test could not be test-first because the lane folded the guard and the prefix into D1's fix commit `0f9fda1e`; the operator ruled "grade as not met as written"). That is a lane process matter, not a code gap: both tests fail on a revert by reading. No blocker, no major, no false claim, no test that cannot fail; by rule R22 nothing becomes a deliverable.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — one reader, one notice | met | test-first, proven by order: the red commit `69406313` before the fix `0f9fda1e` (which edited its own red test by two lines, a `mockClear` before the retry); the out-of-order test is mutation-after, as the spec says | `getPlanIntent` and `getPlanOutline` are called only in `PlanView.svelte:622,644` (`loadIntent` `:611-662`) and the dev fixture (`+page.svelte:296,305`); both panels lost `onMount`, `subscribeEvents`, wait states and refresh-failed lines; the sequence guard `request !== intentRequest` at `:623,635,646,653`; the tab draws one `plan-intent-refresh-failed` with one retry (`:2489-2506`, `refreshError` `:589`), a failed first intent read draws the tab `ErrorState` (`:2474-2481`), a failed first outline read draws `ErrorState announce={false}` in the outline's place (`:2521-2523`); `plan-intent-changed` appears once (`:2507-2511`, `changedRevision`); no `{#key}`, the open reason survives (`PlanIntentPanel.test.ts:364`); `plan-view-interaction.adoc` extended; the six Done-when cases exist (`PlanView.test.ts:~3479` and the panel tests, microtask flushes, no timer) |
| D2 — names and states | met in behaviour; one clause's evidence order unmet | test-first for the toggle name, `no_questions` and the Epic heading (`a8c71bee` before `4e614f90`); the no-builder-check clause was green on arrival (the guard was already in `0f9fda1e`) | `PlanIntentPanel.svelte:197` carries the `aria-label` from `intent.criteria.reason_toggle` (`aria-expanded` and `aria-controls` stay; test `PlanIntentPanel.test.ts:376`); `PlanView.svelte:2518` renders `BuilderCheckList` only if `intentCheck !== null` (tab test `~:3539`); `BuilderCheckList.svelte:64-65` says "no question yet" and, with a question, still "questions wait" (tests `:149,157`); `EpicIntentPanel.svelte:60,177-183` (both cases tested); two keys in en and de, `intent-and-outline.adoc` extended |
| D3 — dead tests and fixture ids | met in behaviour; one clause's evidence order unmet | the fixture-id test is test-first (`6a62dd6f` then `4fe1ceac`); the `PlanIntentPanel.test.ts:391` `aria-controls` clause was green on arrival (`idPrefix` shipped in `0f9fda1e`) | no `/vote/i` left in `PlanIntentPanel.test.ts` (the reason is in the header, lines 14-15, and commit `a15849e0`); no `.status-label*` absence assertions in `BuilderCheckList.test.ts`; `idPrefix` on both panels (`PlanIntentPanel.svelte:43,183,204,225`, `OutlinePanel.svelte:28,84`), the fixture passes the theme (`+page.svelte:860,868`) and its hrefs are theme-scoped (`:328-336`) |
| D4 — e2e and browser check | met | mutation-after, as the spec requires; the mutation logs sit on the lane's build server and were not read | `intent.spec.js:~88-104` live-refresh: a foreign event, then `waitForRequest` on the own intent read, then `expect(reads).toHaveLength(1)` after a barrier; the one-notice 503 case (`~108-146`) and the `relay-auth-v2` no-builder case (`~172`); 80 files `.plan/temp/playwright-mcp/221-web-intent-residue-*` (32 before, 32 after, 16 yml), spot checks match (de "erfüllt: der Grund zu AC-001"; relay-auth-v2 two "builder" hits before and none after; the Epic "Completion review" heading) |

## Three-Layer Analysis

### Layer 1 — Specified
Behaviour 4 of 4; the lane's 2 of 4 is its own grade for the two evidence-order clauses and stands as its record.

### Layer 2 — Implemented
- Surface: all 18 listed files touched; `intentEvents.ts` comments only. Outside it: `NodeNarrative.svelte` and its test (the sanctioned fold: `.child-task__id{white-space:nowrap}` with a source-rule test), `StateDefinitionTest.java` (one blank line from the pre-commit import-order recipe, `fb4d2f4f`), `EpicIntentPanel.svelte` (a `done_when.length>0` guard from review, `0b95c879`; the reading and the `refreshing` branch untouched, as required).
- Nothing weakened: no `.skip`, `.todo`, `NOSONAR`, `eslint-disable`, `setTimeout`, `waitForTimeout`, `innerHTML` or `{@html}`; the removed tests are the panel read and refresh cases (moved to the tab), the `BuilderCheckList` null case (the prop is non-null now), `/vote/i` and the status-label absence lines, all as the spec asks; the panel rendering cases were rewritten as sync tests with the same coverage; lost without a replacement: the assertion that the changed notice is `role="status"` (info).
- Rules and baselines: no baseline file changed; PLAN-211's 767 breakpoint intact (`PlanView.svelte:3325`); no merge damage (`git diff -w` shows only intended hunks, `client.ts` untouched). The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>`; no generator footer; all 14 branch commits carry the trailer.
- The Prettier fold (`72f1e088`, authorised by the operator decision of 2026-12-03 folding PLAN-208's `format:check` fix): its own commit, 811 changed lines of which about 49 non-whitespace in `PlanView.svelte` and about 30 in `PlanView.test.ts`; re-wraps and re-indents only. The plain PR diff of `PlanView.svelte` is 890 lines of which about 166 are logic: review it with `-w`. Other `pm-web-app` files stay `format:check` dirty and no CI gate exists for it. The risk is conflict churn in this hot file for PLAN-209, 236, 72, 226.
- Evidence order: the lane's "red at the parent of `a8c71bee`" and "of `6a62dd6f`" is imprecise (those parents hold no new tests; the red run can only be of the test commit's own tree). "Could not be test-first" is accurate as a consequence, not as a necessity: nothing forced the guard and the prefix into `0f9fda1e`.

### Layer 3 — Correct
- L3-1 (minor, a11y): no retry on a failed first outline read: `PlanView.svelte:2521-2523` draws `ErrorState announce={false}` with no action, `refreshError` (`:589-596`) excludes this case, so recovery is the next runtime event or reopening the tab; assistive technology is not told, and the error carries no "Outline" heading. Spec-faithful (the reviewer's request for a retry was declined).
- L3-2 (minor): "the record changed" fires on a tab reopen: the intent state lives in `PlanView` now, `first = untrack(() => !intentSettled)` (`:620`) is false on every reopen, so a revision that landed while the tab was closed is announced on reopen (and on a manual retry); the `changedRevision` comment (`intentEvents.ts:~97`) says only a reload on a runtime event announces.
- L3-3 (minor, PLAN-211 L3-3 still open): the tab spinner label is the bare noun `intent.tab.title` ("Intent", `:2482-2485`); under reduced motion `Spinner.svelte:80-93` shows it as visible text that does not read as a wait. The panels' own noun-label spinners are gone: one left, not three; no duplicate spinner or notice remains.
- L3-4 (nit): `PlanIntentPanel.svelte:27,47` destructures `planId`, unused (the spec says keep it). L3-5 (nit): with the outline in an error state `deliverables` is `[]`, so the criteria read "no deliverable yet" (`:2514`; the case existed before). L3-6 (nit): no browser target covers a child-task row, so `white-space: nowrap` on long ids at 390 px is unchecked. L3-7 (nit): the first PlanView case counts notices by a `data-testid` regex and relies on `Promise.resolve()` twice plus `tick()` (no timer, no rule broken). L3-8 (info): the live regions are still inserted with their text (`PlanView.svelte:2489,2508`), the L3-5 problem of N12.
- Checked and fine: no second reader of the same data; no stale state on a plan switch (reset at `~:100-107`); the outline catch sets `outlineError` (not swallowed); both catalogue keys exist in en and de; the toggle's accessible name starts with its visible verdict word; `idPrefix` defaults to `''`, so the plan view's ids are unchanged and no id is duplicated; PLAN-207's Dialog untouched.

### Conformance to the Project's Own Rules
- The standing constraint "commit each red test before its fix" was not followed for two clauses (above); the rest self-reported.

## Declaration Currency

- `PlanView.svelte` line shifts of this PR: about −2 to 0 before `:560`; +24 to +27 across `:560-2470`; +40 after the Intent block (from about `:2530`): `ObjectPage side=` `2162`→`2188`; `revisionChatHref` `455`→`453`; tool-name `2030`→`2057`; `.node-item--waiting` `2807`→`2847`; the 0.15 s transition `2945`→`2985`; the 767 media query `3285`→`3325`; UpLink sites `1947/2114/2126`→`1971/2140/2152`.
- PLAN-236 (`:24`, `:92`: `PlanView.svelte:2161`→`:2188`; `:19`, `:92`: `:454-480`→`:453-479`; `:147`: drop PLAN-221 from the overlaps). PLAN-209 (`PlanView.svelte` anchors, lines 18, 36-39, 85-88, were drifted at base and are unrepaired: re-ground at emit). PLAN-72 (`:230`: the attention border `PlanView.svelte:2600` is now the `.node-item--waiting` border at `:2847`). PLAN-226 (`:18`, `:100`, `:216`: `PlanView:2835` and `:2730`→`:2985`; `:267`: drop 221 from the "1 each" overlap; `NodeNarrative.svelte:353` holds). PLAN-73 (`:136`, `:149`: `PlanView.svelte:1869-1871`→`:2057`). PLAN-41 (`:138`, `:269`) holds. PLAN-85, 215, 219, 140, 74, 44, 48, 50, 63, 234: nothing stale.
- Running, not edited: PLAN-204 (`EpicIntentPanel.svelte:61`→`:72`; `EpicIntentPanel.test.ts:252-277`→`:282-307`; its "PLAN-221 one" overlap is a landed change it must merge around).

## Metrics and Anomalies

- `sonar_open_new_issues=0`, `unresolved_review_threads=0`; `total_tokens` unknown. One operator question was put by the lane (the grading of the two clauses).

## Routing and Merge Behavior

Merged through the queue as #722 at `ba3b8b66`.

## Reconciliation Actions

- [x] queue `PLAN-221` → shipped, row stamped (`pr` 722, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: one entry (L3-1 to L3-8), no plan staged (R22)
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

None staged (R22: the two evidence-order clauses are a lane process matter, behaviour is covered; the rest are minors, nits and info). Optional, on the operator's word: accept mutation-after for the two clauses, or run the two mutations on the merged tree (revert `{#if intentCheck !== null}` at `PlanView.svelte:2518`; revert the `${idPrefix}` prefix at `PlanIntentPanel.svelte:204,225`); the outline retry and heading (L3-1); the bare-noun spinner label (L3-3, with PLAN-211's L3-3).
