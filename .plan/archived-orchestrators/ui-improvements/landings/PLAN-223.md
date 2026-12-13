# Landing Analysis: PLAN-223 — The Setup Chat Opens in Dialog

epic: ui-improvements
workstream: WS-03
pr: #673 (merge commit `f3f83a8d`, parent `16b9b1cc`)

> Landing record for PLAN-223 `web-onboarding-chat-dialog`, a runbook-lane plan (sender
> `rb-223-web-onboarding-chat-dialog`, message `…-001.md`, created 2026-12-02T07:33:55Z). Written after the message was
> checked against git and the merged tree (the message is a lead, never a fact). 8 files, +396/−100. A level-3
> read-only leaf read the diff in three layers; the orchestrator re-read the one contested point (`Dialog.svelte:238-244`,
> `:282-286`, `ProjectOnboardingView.svelte:1345`) and it holds.
> **The headline: the lane's `deliverables_done=3` is right: every Done-when is met in the merged tree and the tests
> would fail on a revert. One usability regression the lane dismissed as a preference: the chat's turns no longer scroll
> inside the dialog, so a long chat pushes the field, Send and Close out of the viewport.**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1a — focus in; `role`, `aria-modal`, name | met | `ProjectOnboardingView.test.ts:321-334`; the old drawer never moved focus, so it fails on a revert |
| D1b — Tab and Shift-Tab wrap, never the opener | met | `test.ts:336-359`, keydown on `window`, both directions |
| D1c — Escape and Close return the focus to the opener | met | `test.ts:361-376`, `:378-391` (Close clicks without focusing the opener, so it exercises `chatReturnFocus`, `svelte:87-92`, `:584-594`) |
| D1d — a backdrop click leaves the chat open | met | `test.ts:393-408` clicks `dialog.parentElement`; the old drawer closed on exactly that click |
| D1e — allowlist drops the view; the scan fails on `z-index: 100` | met | the entry is gone from `tokens.test.ts`; the new test at `:883-887` is near-tautological (a constant lacks a key), the existing scan is the real guard |
| D1f — turns and the untrusted mark still found | met | the old test untouched; the mark kept |
| D2 — labelled field, no placeholder, Send calls `chat` | met | `test.ts:410-430`; `Field.svelte:58` renders a visible `<label for>`; en `project.chat.question=Your question`, de `Deine Frage`; `project.chat.placeholder` removed in both |
| D3a — keyboard e2e fails with the drawer restored | met in code, red run unverified | `projects.spec.js` (about `:96-125`): focus opener, Enter, eight Tabs, focus stays inside, Escape returns to the opener |
| D3b — layout in 8 combinations, 16 screenshots | met in code; fit only | `projects.spec.js` (about `:128-215`): dialog box inside the viewport, no sideways scroll, locale title and label; 16 PNGs exist under the main checkout's `.plan/temp/playwright-mcp/` (gitignored, not in the repo) |

Test-first order is plausible from the branch history, still reachable locally: `32f39195` (tests only) before `77f5fe0e` (the fix) before `f0235168` (e2e) and `f072d763` (review fix). The red outcomes and the `maven-*.log` files are not in the repository and cannot be confirmed; `-Pe2e` 484 and 483 passed and `sonar_open_new_issues=0` are the lane's word.

## Three-Layer Analysis

### Layer 1 — Specified
As in the table: nothing unmet.

### Layer 2 — Implemented
- Files: the seven declared plus the hypothesised `vocabulary-baseline.json` (`ProjectOnboardingView` `input` 2 → 1, as the spec's Re-Grounding expects; a raw input remains at `.field-input`, `svelte:1228`). No dependency added; no test deleted or relaxed.
- Drift: `components.adoc:233` lost both the onboarding and the project-explorer clause; the spec authorised only the onboarding part. The explorer clause is stale in fact (PLAN-226 says `ProjectExplorerView` declares no z-index, yet it is still in `ALLOWLISTED_Z_INDEX_FILES`); defensible.
- Side effect: the committed e2e writes PNGs into the repo's `.plan/temp/` on every `-Pe2e` run and reads `PM_E2E_CHAT_DIALOG_STAGE`; the new describe block sits above the file's header JSDoc.
- Reachability: `OnboardingView.svelte:333` mounts `ProjectOnboardingView` when `isProjectOnboarding`; the only production import. The operator reaches it.

### Layer 3 — Correct
- **L3-1 (usability regression, borderline MAJOR, re-read, untested):** `.chat-drawer__turns{flex:1;overflow-y:auto}` (`ProjectOnboardingView.svelte:1345`) sits in `.dialog__body` (`Dialog.svelte:282-286`, a flex column with no bounded height); only `.dialog{overflow:auto;max-block-size:100%}` (`:238-244`) bounds it. A long chat therefore scrolls the whole dialog: title, compose row and the Close footer leave the viewport. The old drawer pinned the compose row and scrolled the turns. The e2e fit checks cannot catch it (the box stays inside the viewport) and no test uses a long chat. The two rules on `__turns` are effectively dead CSS. The lane dismissed it as its F6 ("a preference"); the spec kept `Dialog` untouched, so the fix is a decision: bound the turns inside the dialog, or accept the whole-dialog scroll.
- L3-2 (minor): the opener may be recreated or detached while the dialog is open (an `isLoading` or `loadError` swap of the card, `svelte:682-695`); the focus return then goes to a stale node and drops to the body. Untested; a normal send keeps the node.
- L3-3 (nit): `Dialog` focuses the panel, not the field; the first Tab lands on the field.
- L3-4 (nit): `chat-drawer__*` class names and the testid `project-chat-drawer` are stale names kept for the tests.
- 320 px is untested (the e2e used 1440 and 390); expected to fit (INFER).
- Verified fine: Escape, the Tab trap, `aria-labelledby` and `aria-modal` all come from `Dialog.svelte:120-166`, `:197-198`; a backdrop click is inert; Send is disabled while the draft is empty or there is no project id and `sendChat` guards on `isChatting` (no double submit); `{turn.text}` is a text sink; the z-index is gone; en/de key parity; PLAN-205's focus-ring guard is not regressed.
- `Dialog` sets no `inert` (DQ-01 deferred by the spec), so pointer and screen-reader reach to the page behind remains, as specified.

### Conformance to the Project's Own Rules
- The declared domain skills and the two web skills (`svelte-core-bestpractices`, `modern-web-guidance`, guides `dialog` and `forms`) are claimed loaded ("operator standing rule 2026-11-29"); nothing in the diff proves it. The claim names the guides, as the spec required.
- Shell file operations beyond the file tools: `cp` of the 16 screenshots, `lsof`/`ps`/`kill` for the lane's own vite server on `22231`. Mutation runs reverted and restored `ProjectOnboardingView.svelte` and the catalogues (clean at every commit).
- `f072d763` changes tests and docs in one commit (a small deviation from "commit each red test before its fix").
- The resolve-emitted `inbox read` for a digit-leading plan id is refused (`invalid_target_plan`); the third lane to report it.
- CodeRabbit: its `unchanged_files_carry_forward` marker after a base merge is not credited by `review-gate`; the lane's escalated `@coderabbitai full review` was the working path (worth a tooling fix upstream).

## Declaration Currency

Staged specs naming a file changed by `f3f83a8d` (informational; each re-grounded at emission):
- PLAN-193 (parked): names the drawer (`~:946`, `:937-1000`); its D1 now lands on a `Dialog`; re-ground at unpark.
- PLAN-207: names `components.adoc:233` and `tokens.test.ts`; the sentence at `:233` changed; its line numbers and list wording need re-grounding.
- PLAN-226: names the `ProjectOnboardingView` z-index at `:1347` (gone) and the allowlist at `:46-48` (shifted by 1).
- PLAN-227: `:157` expects the `input` 2 → 1 drop; now landed.
- PLAN-137, 192, 208, 209, 211, 216, 221, 41, 65, 72, 74 matched on file or name patterns only; not read in depth.

## Metrics and Anomalies

`complete: false` on `total_tokens` and `plugin_version` (`opencode`, `deepseek-v4.1-flash/high`, a harness fact). `sonar_open_new_issues=0` (the lane's word). Base-branch flakes the lane lists (not this change): the `/dev/components` 20 s timeouts, `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort` (seeds `-7307878515141808826`, `-8719960794940319007`; the third PR it has dequeued or failed), `onboarding.spec.js` "a fresh browser opens in German…" and `pairing.spec.js` "hides the hero…" once each. One full `verify` degraded to in-process (`reason=unreachable`); one hit the daemon's 1217 s bound.

## Routing and Merge Behavior

Merged through the queue as #673 at `f3f83a8d` (merge-group run `46831194979` green). CodeRabbit refused on quota first, then reviewed `5d8317b8` and `85a5ea10`; Sourcery refused (optional).

## Reconciliation Actions

- [x] queue `PLAN-223` → shipped, row stamped (`pr` 673, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the dialog's whole-body scroll (L3-1) and the minors
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. L3-1: bound the turns inside the dialog (a height on `.dialog__body`, or a scroll container in the view), with an e2e that sends a long chat and asserts the field and Close stay in the viewport; or accept the whole-dialog scroll. A small web plan, best with the 320 px screenshot and the stale-opener case (L3-2).
2. `PLAN-207`, `226` and `227` re-ground at their emission (declaration currency).
3. The `pm-api` seed flake `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort` has now hit #660 and #673: a generated-data defect on `main` worth a plan of its own (or PLAN-229's D4 audit may meet it).
