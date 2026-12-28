envelope_version=1
sender_type=plan
sender_id=rb-ui3-6-columns-and-shared-controls
epic=ui-improvements-3
kind=landing
created=2026-12-28T16:47:24Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-6-columns-and-shared-controls
epic=ui-improvements-3
pr=#1019
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
```

# PLAN-UI3-6 Narrow windows and the controls every page uses: landed

## Deliverables

The plan changed 134 files, above the limit of 90 for one pull request, so it landed in two parts, and a repair followed.

- #1016 (part 1, merged as `516f0cba5`): the shared controls, their styles and texts, and the views that only adopt them (projects, decisions, start, project setup, settings, the two decomposition views).
- #1017 (part 2, merged as `09e6b7ab8`): the frame, the column window, focus after opening, the search and the filters, and the views on the column engine.
- #1019 (repair, merged as `649f464e9`): one file, `theme-readability.spec.js`. After #1017 the Theme Readability Audit on `main` was cancelled at its time limit on each push: three of its tests still expected plans on the bare `/overview` at 375 and 320 px, where the list of Running work now stands alone. They choose a project first, and the list alone is audited too.

Each finding is repaired as its "Done when" asks. Two deliverables are still not counted as fully met, because one sentence of their "What" is not true in the app:

1. Columns: WR2-001, 054, 077, 087, 135, 268, 264, 032, 294, 339 repaired. **Not fully met:** "the object keeps at least 480 px" holds for the columns of the engine and not for an object opened in place beside a plan (`PlanView.svelte:3738`, `min(560px, 45vw)`, about 460 px at 1024), which also squeezes the plan. It is in the staged PLAN-UI3-7. The body of #1017 says "never below 480 px" without that exception, which is wrong.
2. Rows and paths: WR2-035, 149, 079, 283, 094, 006, 160, 104, 342, 335, 361, 347, 337. Met.
3. Buttons, menus, tabs: WR2-116, 348, 005, 166, 048, 070, 322, 265, 380, 288 repaired. **Not fully met:** "no ring on a heading the app focuses itself" was not built and was missed in this run; `openedHeading.ts` sets the focus, and no style takes the ring off the heading. It is in PLAN-UI3-5.
4. A grey act says why: WR2-004, 111, 112, 138, 161, 173. Met.
5. Search and filters: WR2-050, 051, 052, 061, 300, 301, 065. Met.
6. One table of tones: WR2-064, 069, 151. Met.

The record `landings/PLAN-UI3-6.md` calls WR2-077, 265, 337 and 347 met in part. For 265 the missing part is the ring above. For the other three this run knows no open part of the finding's own text; the record's view stands beside this one.

Each finding has a test that failed before its repair, with these exceptions, one line each:

- WR2-301 (a decision without the project's tile in the find panel): not true any more, it was repaired before this plan; proof tests were added.
- WR2-348 (a two-line label keeps the button's height): held by a stylesheet test; no state of the mock has a label that long.
- WR2-347 (one line above the dictation and above the acts): held by a stylesheet test; the mock has no state with a role above the dictation and none for the summary of the setup.
- WR2-173 (the grey "+ Local changes" says why): unit tests only; the scenario that refuses the kind is not reachable in the browser suite.
- WR2-265 after a delete: unit test only.
- WR2-032 for the start page's docked chat: stylesheet test (the wrapper fills the side column and may shrink, a major review finding of #1017); the mock's start entry has no transcript long enough for a browser test, and the plan's chat is measured in the browser.

Copied parts that changed: `Button` (WR2-116, 348, 111, 112), `StatusLabel` (WR2-288), the tokens (`--view-band-block-size` removed: WR2-264, 087).

Evidence at the final heads: #1017: unit tests of `pm-web-app` 5917 passed, browser suite 419 passed, 0 failed, 75 skipped. #1019: browser suite 426 passed, 0 failed, 75 skipped, theme audit 199 passed locally. `verify -Ppre-commit` green with nothing rewritten and Sonar 0 open findings, quality gate passed, on all three pull requests.

`main` at `649f464e9`: Maven Build with the snapshot deploy, Integration Tests, Native Image, Scorecard and the Theme Readability Audit are green. At `09e6b7ab8` (#1017) the audit was cancelled and the other four were green.

## Hypotheses

The located lines of the findings were leads; each was read in the code before its repair. One premise was false: WR2-301 (see above).

## Findings

- The plan view now stands on the column engine, whose columns slide in at a lower opacity when the window shifts. An accessibility audit that runs right after a change of the width reads a paler text: four audits of `voice.spec.js` failed with `color-contrast` on `.chat__voice-hint`. That is not the sound service of the machine. The audit now runs under reduced motion.
- The computed style of the browser's own cross in a search field cannot be read from a page; the browser test of WR2-050 reads the loaded stylesheet rule that applies to the very field instead.

## Decisions taken without asking

- No attribution line in commits and pull requests (instruction of the session).
- The split into two pull requests, along what stands on main's frame and what needs the new one. Part 1 carried small hunks so that it stood alone (`showReason={false}` in the overview and the reports, no frame-height rules in the lens roots).
- The frame is bounded to the window and `main#main-content` is the one scroller; `--view-band-block-size` is removed.
- The engine got `ownUp` (a column whose own head carries Up) and `onMeasure` (the container's width, for a view that fills a level itself).
- Running work in one column shows the list alone unless a project is chosen or named in the address.
- The heading takes the focus on every change that goes a level deeper; on a change that replaces the object only once the focus is on nothing; a dialog the operator opened meanwhile keeps it.
- The bracket keys start at the object when the focus is on nothing.
- A file name is never cut: it breaks onto a further line where it is longer than its box.
- The list column of Running work draws no ground and no rule of its own (a plain list column of the engine).
- The action bar keeps its last act and the overflow together when it wraps.
- The wizard page is bounded only while its chat is docked.
- Two callers pass `showReason={false}` without a sentence of their own, and the design now names them: the send act of a compose field and _Add a plan_ of a project row (CodeRabbit asked for a visible sentence in both and withdrew after the design said so).
- The texts `epic.views.wait.*` lose `{plan}` in both languages: the row names its plan itself.
- The browser test of the speech role was cut to what it can measure.
- Commits no reviewer saw: `bd1b51f40` of #1016 (the fixes of CodeRabbit's review). Of #1017: `d7772f7f9` and `33074779e` (the fixes of its review) and the merge of `main` `a2c21558f`; CodeRabbit resolved the threads after the replies and confirmed `33074779e` by reading it, and its one review, of `5c751331b`, is on record.
- CodeRabbit's review of #1017 opened ten threads; all ten were fixed, none answered away. Its one body finding (take `WR-2` in `IdentityMarkScenarioTest` from a generator) was kept and answered: the value is the id of the scenario's decision, the expectation and not input. `review-gate` counted it too (total 1), and it carries a disposition.
- The act runner of the overview's row menu stands outside the columns now, so that an open dialog stays when the window narrows to the list (a review finding first declined as outside the surface, then fixed because it was one moved block).
- A task's level in the plan view is keyed by its task id.
- `main` moved once during the review of #1017 (#1015) and twice during #1019 (#1020; #1022 with #1023); it was merged each time and the gates passed again at the merged head. The theme audit was not repeated after the last merge, which brought documents only.
- CodeRabbit reviewed #1019 at `c47f41872` without a finding; the later commits are merges of `main`.
- Three sessions of this repository held their merges on request while #1019 passed its last gates.
- The model of the session changed from `claude-fable-5-2` to `claude-opus-5-6` during the gates of #1019.

## Questions asked

None.

## Asks to core and the daemon (nothing was filed)

- The epic resource serves no title: the find panel and the rows show an epic by its id (WR2-051).
- A refused act carries its reason as text of the runtime, in English; a reason key would let the client write the words.

## Open design questions for the operator

- Whether a project row that is not ready should print the reason of the grey _Add a plan_ after all.
- The name of the landing in the refusal of local changes ("Files in the checkout") and the place of the settings link at the end of the add menu.
- WR2-005: at 768 px the menu can lie over the navigation.
- `plan-view.adoc` says "A binary file shows only its row"; the client now names an opened binary file as a text file is named.
- The fades at the edges of a scroller are not mirrored for right-to-left.
- "aborted" is neutral; `landing` and `waiting` are in the code's table of tones and not in the design's table.
- An ended row of a project without an id is a link that leads nowhere; hiding the row seemed worse.

## Residue

- A mock state with a role above the dictation, then a browser assertion on the last role's line (WR2-347; CodeRabbit kept this open).
- The console line "ResizeObserver loop completed with undelivered notifications" appears in browser runs, also on views this plan did not touch. A candidate cause is a missing `scrollbar-gutter: stable` on `.triage-page__column` and `.app-body`; unproven.
- The same patterns were left where they are outside the surface: `AutoResultScreen`, `OutlinePanel`.
- The re-measuring of the plan's column after the engine puts it back (`PlanView`) has no test of its own.
- WR2-268 on the cleanup page: the page is not on the column engine.
- Sourcery refused #1016 and #1017 for their size and skipped #1019 (optional reviewer).
- `chat.spec.js:83` failed once in the first suite run of #1019, waiting 20 s for the app's header after the pairing on a loaded machine; the repeat at the same commit passed. PLAN-UI3-5 saw failures of the same step under load.
- The Theme Readability Audit runs on `main` only, so a change of `pm-web-app` can break it with every gate of its pull request green.
- The spec was archived before this message was sent, so `resolve` refused its path; the version stamp is the one of `executor-skew`.
- The test of the dialog that stays when the overview narrows checks the dialog, not a typed reason (the reviewer noted it).
- `row-menu.spec.js` (the menu at the bottom of a phone window) failed once in a direct run and passed on its retry, in six repeats and in the full suite; this plan does not touch it.
- Formatting is not enforced by the build in the two web modules: untouched files on main are unformatted, so no formatting pass was made.
- What the runbook could say: see the lessons told to the operator.
