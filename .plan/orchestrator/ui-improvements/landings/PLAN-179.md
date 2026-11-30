# PLAN-179 landing analysis: `web-intent-panels-and-epic-residue` (PR #644, merge `788039b6`)

Analysed 2026-11-30 by a read-only sub-agent in three layers (by reading, never building), from the message `rb-179-web-intent-panels-and-epic-residue-001`, the spec with its re-groundings of 11-25, 11-28 and 11-29 and the Amendment of 11-28, `git diff dc751661 788039b6` (43 files, +1511/−277), PR #644 with its 8 threads, the local build logs under `.plan/local/plans/NO_PLAN/build-results/`, and the screenshots under `.plan/temp/browser-check/179-*`. Harness `opencode`, `deepseek-v4.1-flash/high`. The orchestrator confirmed the red push build of `main` (run 46336665156, `WorkChatDialogueTest.noticeWithoutCursorControl` 5.136 s, 1 of 3001) and started a re-run of its failed job.

**Verdict.** By reading, D1, D2 and D5 are built as the re-grounded spec asks, D3 is void, and D4 is partly met. There is no blocker and no code MAJOR; 5 MINORs, one of them a regression of this PR and two unanswered bot follow-ups. Two evidence claims of the landing do not hold:
- **D2 "test-first":** the cited run `pm-web-app/maven-2026-11-29-101442.log` shows `PlanIntentPanel`, `OutlinePanel`, `EpicIntentPanel` and `intentEvents` all green (it started 10:14Z, before `dda53fa6` at 10:20Z). No PLAN-179 log shows a D2 test red. The real evidence order is `none`.
- **"Full `-Pe2e` at the head":** the 480-pass run (`pm-web-e2e/maven-2026-11-29-142132.log`) ran at about `6ac40789`/`0f1997b7`. After it came `a33b75fa`, `bcd60347`, the merge of `main` with PLAN-190 (`0de65e9f`) and `7b8c3373`, all changing code. The merged tree has had no Playwright run.

- **CI:** the PR checks and the merge-group run 46335456498 were green. **The push build of `main` at `788039b6` is red** (run 46336665156): `build / sonar-build` failed on `WorkChatDialogueTest.noticeWithoutCursorControl`, a 5 s deadline test from PLAN-139 (#624). This PR changed one unrelated `equals` line in that file. A flake by appearance; re-run started 2026-11-30.
- **Sonar:** the PR comment: gate passed, 0 new issues, 0 hotspots, 93.1 % coverage on new code. `read_open_issues --pr 644` answers `head_revision_unavailable`. `main` reads the same 3 known keys.
- **Review:** 8 of 8 threads resolved; CodeRabbit reviewed `520cfcf4` (5 findings) and `b6c5ee76` (3). Sourcery refused on budget.
- **Bot acceptance:** two CodeRabbit follow-ups at 01:05Z were not accepted, and the PR merged at 01:44Z without a reply: `EpicView.svelte:318` ("I'm not marking the finding as addressed yet", L3-1) and `intentEvents.ts:70` (the test does not exercise `refreshing`, L3-2). "8/8 handled" is overstated; the same pattern as PLAN-190 (lesson `2026-11-29-22-004`).

## Layer 1: specified

| Claim | Verdict |
|---|---|
| D1: the epic view follows its epic (re-grounded: reload and guard already on `main`; a regression test welcome) | Built. `{#key epicId}` around `EpicIntentPanel` (`EpicView.svelte:870`); the reload effect (`:46-61`) unchanged |
| D1: the stale-banner retry is busy; a failed first read is not blanked by a refresh | Built. `resourceLoading` (`:321`); skeleton only for the first unsettled read (`:725`); `ErrorState` gained `busy` (`ErrorState.svelte:24-25,46`) |
| D1: the compact form draws the banner and the error | Built. `ObjectPage` `notice` prop and slot in both layouts (`ObjectPage.svelte:21-26,52-56,85-89`); `EpicView` fills it (`:1000-1025`) |
| D1: "Next plan" not drawn from a stale resource | Built. `scopeKnown`/`nextPlan` gated on `resourceErrorCode` (`:790-793`), the head line too (`:775`) |
| D1: tab `id`s and `aria-labelledby` | Built. `Tabs.svelte:16-17,132`, all 5 panels; coverage `EpicView.test.ts:900` (`Tabs.test.ts` untouched) |
| D1: plain `<button>`s become `Button` | Built, 6 sites; `vocabulary-baseline.json` drops EpicView's `"button": 6` |
| D1: `FindingsReviewModal` effect resets the draft | Built. `select()`/`resetDraft()` (`FindingsReviewModal.svelte:78-96`); `{#key selected.item_id}` around both `Compose`s |
| D2: filter on the payload subject; the epic panel refetches on `epic.row_changed` | Built. `intentEvents.ts:43-88`; `plan.revision_queued` by membership (`:70`) |
| D2: a held record survives a failed refresh, with a retry | Built in all three panels and the PlanView Intent tab (`PlanView.svelte:2237,2251-2268`) |
| D2 residue: live region, `aria-controls`, not-reviewed count, catalogue texts, unused import | Built. `role="status"`; `aria-controls` only while expanded (`PlanIntentPanel.svelte:287-289,308`); new keys `intent.outline.none`, `intent.record.read_failed`, `intent.non_goals.none`, `common.error.invalid_response.*` |
| D3 | Void, as the re-groundings say |
| D5: `[]` accepted, an absent member refused, in both readers; epic minimum kept; design line; mock light-lane record | Built. `IntentJson.requireObjects` (`IntentJson.java:281-296`) at `PlanIntentResource.java:605`; `client.ts:2791`; `intent-and-outline.adoc:104`; mock `MockRuntimeEngine.java:7281-7297,7326-7348` |
| Amendment: `designer.spec.js:264/272` | Fixed in the expectation (`:272-273`) |
| Amendment: `chrome.spec.js:31` — reproduce on `main`, find the cause, name it | **Not met.** Not reproduced, no cause (hypothesis: stale mock classes); green in the 14:21Z run |
| New keys in the design texts tables | Not added; consistent with ADR 002 (INFO) |

## Layer 2: implemented (at `788039b6`)

| Done-when | Verdict |
|---|---|
| D1 unit (switch A→B, overlapping loads, busy retry, Next plan disabled, named panels), `test-first` | **Met.** `EpicView.test.ts:767,804,838,866,900,914,938,948,999`; red in `092816.log` (5 EpicView tests and the modal test ×), mutation red in `140149.log`. Switch and overlap are regressions of `main`'s code (agreed in the re-grounding) |
| D1 e2e: in-place switch through the palette, `test-first` | **Met as `mutation-after`:** red `pm-web-e2e/…-120338.log`, green `142132.log` (`epic-view.spec.js:63`). Needed a mock `find` change (outside the surface) |
| D2 unit, `test-first` | **Behaviour met; evidence not.** Tests `intentEvents.test.ts:85-139`, `EpicIntentPanel.test.ts:233,252,279,310`, `PlanIntentPanel.test.ts:384,416,435`, `OutlinePanel.test.ts:255,288,307`, `PlanView.test.ts:3324`, `BuilderCheckList.test.ts:168`. Only `PlanView.test.ts:3324` is shown red (`140149.log`). Real order `none` |
| D4a: every rewritten/added test fails with its line reverted; full `-Pe2e` at the head green | **Partly met.** Red runs exist for EpicView, PlanView and D5 only. None for the unsubscribe (`PlanIntentPanel.test.ts:472`), expanded reason (`:450`), non-404 rethrow (`client.test.ts:2923`), live regions, `aria-controls` (`:435`). The two out-of-order tests (`OutlinePanel.test.ts:315`, `PlanIntentPanel.test.ts:487`) and `/vote/i` (`:282-286`) cannot fail and stay (reported). **`BuilderCheckList.test.ts` absence assertions are neither reworked nor mentioned.** The e2e run is not at the head |
| D4b: browser check after the last visual commit | **Not met.** All 9 files 11:55–11:56Z on 11-29; the last visual commits are `6ac40789` (14:08Z), `a33b75fa` (23:35Z), `7b8c3373` (01:03Z), and the mock `find` change `f9890f6e` (12:30Z) came after. `179-intent-refresh-before.png` and `-after.png` are **byte-identical**. `…-no-non-goals-de-dark-phone.png` does not show the "keine genannt" line. Matrix partial |
| D4: one id per theme in the dev fixture | **Partly met.** Wrappers unique; inner `id`s (`criterion-…`, `criterion-reason-…`) still repeat per theme (PLAN-145 L3-8 half done) |
| D5: `IntentContractTest`, `client.test.ts`, `PlanIntentPanel.test.ts`, each fails reverted | **Met, `mutation-after`.** `IntentContractTest.java:733`; `client.test.ts:2944`; `PlanIntentPanel.test.ts:229`; red `pm-api/…-113242.log`, `pm-web-app/…-114440.log` |
| `-Ppre-commit` at the head | **Overstated.** Last run `default/maven-2026-11-30-001358.log` on `0de65e9f` (rewrites in `b6c5ee76`); `7b8c3373` got a plain verify only. `ErrorState.svelte:37` ends `…length > 0;</script>` on one line |
| `-Pcoverage` at the head | Not evidenced locally; CI Sonar 93.1 % on new code |

**Outside the Expected Surface (10 files):** `MockRuntimeEngine.java` (+test: control epic in `find`, dedupe by id, per-plan intent routes, non-2xx bodies passed through); `FindCommandTest.java` (`"2"`→`"3"`); `ChatStreamFollower.java`, `WorkChatDialogueTest.java` (pre-commit rewrites after the merge); `ErrorState.svelte`, `theme.test.ts`, `vocabulary-baseline.json`, `common.{en,de}.properties`. The landing lists only the mock `find` change as drift. In the surface but untouched: `IntentJsonTest.java`, `Tabs.test.ts`, `chrome.spec.js`, `designer.{en,de}.properties`, `intent-and-outline-texts.adoc`.

## Layer 3: correct

| ID | Sev | Finding |
|---|---|---|
| **L3-1** | MINOR (regression; unanswered bot follow-up) | `EpicView.svelte:46-61` clears `epic`/`resource` on an epic switch but not `errorCode`; `loadEpic` no longer clears it (`:318-321`), and the skeleton needs `errorCode === null` (`:725`). After A's first read fails, a switch to B shows **A's error with a busy retry** until B answers (before: the skeleton). Untested. Fix: reset `errorCode`/`resourceErrorCode` in the switch branch, with the bot's test |
| L3-2 | MINOR (unanswered bot follow-up) | `EpicIntentPanel.test.ts:252-277` takes `record === null`, never `refreshing` (`EpicIntentPanel.svelte:61`); its last assertion runs right after `releaseFirst()` and cannot fail |
| L3-3 | MINOR | The Plan view Intent tab during one outage: `PlanView.svelte:2252`, `PlanIntentPanel.svelte:231`, `OutlinePanel.svelte:146` each draw "The record could not be read …" with its own retry and `role="status"` — up to three banners and announcements, possibly disagreeing |
| L3-4 | MINOR | `intent.spec.js:95` `expect.poll(() => reads.length).toBe(2)`: with the filter reverted, the foreign `phase.changed` alone reaches 2, so the negative half can pass on a mutant |
| L3-5 | MINOR (a11y) | Every new `role="status"` is inserted together with its text inside `{#if}` (`EpicIntentPanel.svelte:142`, `EpicView.svelte:1002`, `PlanView.svelte:2252`); many screen readers announce only changes in an existing region. Tests check the attribute only |
| L3-6 | NIT | The resource `ErrorState` in the notice slot (`EpicView.svelte:1016-1022`) retries without `busy` |
| L3-7 | NIT | `intent.record.read_failed` puts a capitalised error title mid-sentence (en, de) |
| L3-8 | NIT | `ErrorState.svelte:37` `</script>` slip; `ChatStreamFollower.java:131` reindented to column 4 |
| L3-9 | NIT | `theme.test.ts:238` weakened to "not empty"; RowMenu suffix loosened to `'Light theme)'` (`+page.test.ts:52-53`) |
| L3-10 | NIT | `BuilderCheckList.test.ts:168` greps the source |
| L3-11..14 | INFO | Mock control-epic `find` uses the id as title, `ended` from `controlEpicStates` under `controlLock` (tested); `IntentJson.requireObjects` correct, `EpicIntent.java:45` (0–30) an engine finding; rule scan clean, en/de parity, no PLAN-190-style `$effect` trap; the epic crumb shows the project name (PLAN-204's known defect) |

## Items of earlier plans checked

| Item | Status after this merge |
|---|---|
| PLAN-58 L3-1, L3-3 | Closed (on `main` before; regression tests added, `EpicView.test.ts:999`) |
| PLAN-58 L3-4..L3-7, L3-9, L3-10 | Closed in code; L3-4 has the side effect L3-1 |
| PLAN-58 L3-8 | Already closed |
| PLAN-145 L3-1, L3-3, L3-5, L3-9 | Closed |
| PLAN-145 L3-2 (`{#key planId}`) | Open (PLAN-55/62) |
| PLAN-145 L3-4 | Live region and `aria-controls` closed; **the toggle's name is the verdict word only — open** |
| PLAN-145 L3-6 | `outline.none`, `invalid_response` closed; **the builder check's no-record title and "pending with zero questions" — open** |
| PLAN-145 L3-8 | Half closed (wrappers only) |
| PLAN-146 L3-1, L3-2, L3-4; L3-6 (wrappers) | Closed |
| PLAN-146 L3-3, L3-5, L3-7, L3-8, L3-10 | Void (over-size removed) |
| PLAN-146 L3-9 | Open |
| UA-027, UA-052, UA-063 | Closed for those sites |
| Open Defect "e2e red on `main`" (owner PLAN-179 D4) | **Cannot close as written:** `designer.spec.js` fixed; `chrome.spec.js:31` green at 14:21Z with no cause; no `-Pe2e` on the merged tree (which includes PLAN-190) |

## Overlap with plans not yet merged

| Plan / PR | Shared files |
|---|---|
| PLAN-192 | 3: `ObjectPage.svelte` (new `notice` slot), `EpicView.svelte`, `PlanView.svelte` |
| PLAN-204 | 2: `EpicView.svelte`(+test); its lines (`:51,293,318,343`) moved; its title clearing sits on L3-1's effect. Re-ground |
| PLAN-209 | 4: `EpicView.svelte`(+test), `PlanView.svelte`(+test) |
| PLAN-214 | 3: `MockRuntimeEngine.java`, `running-work.json`, `client.ts` |
| PLAN-203 (launched) | 2: `client.ts`(+test) |
| PLAN-205 (launched) | 2: `PlanView.svelte`, `vocabulary-baseline.json` |
| PLAN-208 | 2: `PlanView.svelte`(+test) |
| PLAN-212 | 2: `MockRuntimeEngine.java`(+test); `find`'s `ended` now reads `controlEpicStates` |
| PLAN-210, 211, 213, 215, 216, 219 | 1 each |
| PLAN-202, 206, 207, 217, 218; PR #646 | none |
| PR #647 | Closed 2026-11-30 as superseded by this merge (the operator's word) |

## Residue

- **L3-1 (regression) and L3-2:** one small fix; candidates PLAN-204 D0 (same effect) or a small lane plan.
- **L3-3, L3-5:** the triple banner and the inserted live regions; to PLAN-211 or a later intent residue.
- **D4 gaps:** a `-Pe2e` run on `main` at or after `788039b6` (it also decides the Open Defect); mutation evidence for the D2/D4 characterisation tests; the `BuilderCheckList.test.ts` absence assertions; the two out-of-order tests and `/vote/i` (rewrite or delete); browser shots at the head. Recorded, not re-done unless the operator says so.
- **`chrome.spec.js:31`:** cause unknown.
- **PLAN-145 L3-4 and L3-6 remainders, PLAN-146 L3-9, PLAN-145 L3-8 inner ids:** still open.
- **`main` push build red:** `WorkChatDialogueTest.noticeWithoutCursorControl`, a timing flake in PLAN-139's test; re-run started.

## Lesson candidates

1. A landing must cite a red run that shows the named tests failing; check the cited log's `×` lines, not the job id.
2. "At the head" for `-Pe2e`, `-Ppre-commit` and screenshots means after the last code commit and after any merge of `main`.
3. Repeat of `2026-11-29-22-004`: "not marking as addressed" keeps the finding open.
4. Removing a reset to keep a failure visible must be paired with a reset on the change of subject.
5. Byte-identical before/after shots show nothing.

## Unchecked

- Nothing was built or run; mutation behaviour is taken from logs and PR replies.
- Screen-reader behaviour of the inserted `role="status"` regions.
- `epic.row_changed` volume.
- Whether `IntentJson.readObjects` refuses a present `null`.
- Sonar per-issue data beyond the PR comment.
- Whether the `main` failure reproduces on the re-run.
