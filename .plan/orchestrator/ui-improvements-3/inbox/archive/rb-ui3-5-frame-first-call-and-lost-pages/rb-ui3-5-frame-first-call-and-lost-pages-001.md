envelope_version=1
sender_type=plan
sender_id=rb-ui3-5-frame-first-call-and-lost-pages
epic=ui-improvements-3
kind=landing
created=2026-12-29T11:39:04Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-5-frame-first-call-and-lost-pages
epic=ui-improvements-3
pr=#1034
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-opus-5-6,claude-fable-5-2
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
```

# Landing: PLAN-UI3-5, the frame, the first call and the lost pages

The plan landed in four parts and one repair. The figures of the block are those of the last part, #1034.

## Deliverables

| Part | Pull request | Merge commit | Holds |
|---|---|---|---|
| 1 | #1020 | a23589b94 | deliverable 1, the frame |
| 2 | #1021 | a022eee9f | deliverables 2 and 3, pairing, an ended pairing and the first call |
| repair | #1026 | a42d00a70 | the text guard of the theme audit reads the languages from the list the app keeps them in |
| 3 | #1032 | f14b7b9e4 | deliverable 4, an address that leads nowhere and a runtime that is gone |
| 4 | #1034 | 848b3730a | deliverable 5, the findings of the code audit |
| documents | plan-marshall-documentation#300 | bfbb0cadb | the web app asks each browser for its own language |

All five deliverables are met. The findings of deliverable 5 that were not repaired, each with its reason, are under Residue.

Verification of #1034 at its last head 70572fcaf:

- `verify -Ppre-commit` green, nothing rewritten; 6,363 unit tests of the web app.
- Browser suite 437 passed, 75 skipped.
- Theme audit 223 passed at 1be6bd793, one commit before the head; that last commit changes the find panel's stored choice and a comment.
- Runs on `main` at fea1e09e3, the first commit with runs after the merge (848b3730a was merged in one queue group with #1036): Maven Build, Integration Tests, Native Image, Theme Readability Audit and Scorecard all green.
- Checks green, Sonar 0 open findings (analysis of the head), quality gate passed.
- Review gate `all_handled`: 0 open threads; 7 inline findings and 1 nit in the review body, all repaired, each inline one verified by CodeRabbit in its thread.

## Hypotheses

- **Seven audit findings were taken for settled by earlier parts.** Read at the code: WC-006, 050, 051 and 144 are repaired on `main`; WC-068 too (`forgetRefusedAnswer` in `lib/api/client.ts`). WC-032, WC-154 and WC-155 were not; they are repaired in #1034.
- **WC-256, the gap strip's layer:** not true. `components.adoc` puts the strip on the bar's layer.
- **WC-258:** the only shortcut that leads to an element passes a reason for its disabled state, so the button keeps the focus. Nothing to repair.
- **WC-073 says thirteen dead methods and lists fourteen.** Fourteen are removed.

## Findings

- **The new history levels broke the work list twice.** The audit's repair for WC-001 made a change between an epic and a plan without an epic push and move the focus, although both stand in one column. The first fix then replaced on a task page too, where Back must return to the task. The reviewing agent found both. Now a row replaces only beside an open plan or epic.
- **An empty success answer reached callers that expect a record.** The repair for WC-067 handed `undefined` to every caller; a pairing then said "keeps no site data". Now only calls without a body take it; the others raise `invalid_response`.
- **A plain Alt key counted as a third level.** The repair for WC-002 fired the bracket shortcuts with Alt alone on Windows and Linux. Now only Option on a Mac and AltGr elsewhere count.
- **CodeRabbit found seven narrow cases in the new code,** among them an end notice after a subscriber left, a step of the onboarding address too large for a number, and a stale choice in the find panel. All repaired.
- **A second answer of the pairing page was false as well:** an answer without a pairing record said "A code works once". It now says that the answer could not be read.

## Decisions taken without asking

- **No attribution line in commits and pull request bodies,** by the session's instruction; this replaces the trailer of `CLAUDE.md` for this run.
- **#1026 waited behind PLAN-40's #1027.** The browser suite on `main` was red between PLAN-40's parts 1 and 2 (19 failures: the mock refused the old broadcast bodies). I did not merge with a red suite.
- **Only 403, 404 and 410 end an entry's stream.** The start page then reads its entry once, asks for the stream once more, and after a second refusal shows the offline line with _Try again_. A refused shared stream goes on at the slow pace, as the design says.
- **A browser without site data** gets the new text `web.pair.page.no_site_data`; where the code was already redeemed, the sentence about a fresh code follows. `web.offline.reconnecting` is removed; the button reads `common.action.retry`.
- **A heading the app focuses keeps a transparent outline** instead of none: the vocabulary lint forbids removing an outline outside `lib/components/`, and a forced-colours mode still draws it.
- **A step in the address that is no whole number opens no step** (`?step=2.5`, `?step=3rd`); before, `parseInt` opened step 2 and 3.
- **The deadline of _Try again_ rests on `fetch` rejecting on abort** (#1032); CodeRabbit named it, the code stays.
- **Commits no reviewer saw as a whole:**
  - #1034: 1be6bd793 and 70572fcaf (CodeRabbit verified each thread by inspection; its account limit of one review an hour was used up).
  - #1032: 92a2022b8 and the merge 8f4f17bb8.
  - #1026: 4ebec4e5b.
  - #1021: 6c2725585 and b6043d80e.
  - #1020: 45e092380.
- Decisions of parts 1 to 3 as recorded in their pull requests: the page of an ended pairing is the pairing page; the stopped page names neither who nor when and asks again every 15 seconds; the clipboard fallback is removed.

## Questions asked

None.

## Residue

Not repaired from deliverable 5, with the reason:

- **WC-056, the rest:** the task segment of the trail stays an id, because a task has no title on the wire; the overview's own project rows are not in the store.
- **WC-058, TriagePage:** its two effects that clear a peek stay; without them a resize brings the peek back.
- **WC-060 and WC-061, the rest:** repaired at the named places only. Open: selectors by test id in `openedHeading.ts`, `StartView.svelte` and several views; about 130 literal font weights in 47 files; three weights of 700 without a token; the 44 px and 36 px heights of the bottom bar and the rail.
- **WC-072** goes with PLAN-UI3-4; **WC-077** is a view not built yet.
- **An empty 200 without a length header** is still read as a failed connection.
- **A 400 or 405 on an entry's stream** is asked again every two seconds, as before.
- **`hasNoBody` reads `res.headers?.get`** for the sake of 63 test doubles without headers.

Other residue:

- **The guard for heading rings** does not see a class set by `class={…}` or `class:`, a rule of another component or a global sheet, and a class inside `:is()` or `:where()`.
- **Two identical navigation announcements in a row are silent** (`quietNavigationNotice`, `goneNotice`); no finding names it.
- **The offline line can stand twice** on the start page when the shared stream is offline too.
- **`Button` sets the native `disabled` while loading,** which loses the focus app-wide; only the stream notice is repaired.
- **Unstable under load:** `row-menu.spec.js:31` and `chrome.spec.js:522` (its pairing setup waits 20 s) each failed once beside another build and passed alone; `mobile.spec.js:226` timed out once in PLAN-40's run.
- **Asks to the real runtime, nothing filed:** `revoked_at` as an instant; the label of the revoking device; `stream.closed` must not be replayed after a reconnect.
- **For the runbook:**
  - The theme audit runs on `main` only; run it in full before a merge that moves sources a test reads as text.
  - `inbox read` takes `--plan-id`, not `--sender-id`.
  - A merge queue that merges two pull requests together starts the workflows of `main` for the later commit only; the runs of this plan's merge are those of fea1e09e3.
