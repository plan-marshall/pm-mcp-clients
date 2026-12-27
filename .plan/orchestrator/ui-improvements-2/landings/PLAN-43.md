# Landing Analysis: PLAN-43 — Design review: where the time goes, a real plan run, and the first call

epic: ui-improvements-2
workstream: WS-09
pr: #995 (merge commit `1d9cec723`, 74 files, +21195 −753), merged through the merge queue 2026-12-27

> Landing record, analysed 2026-12-27 (the operator: "analyze, cleanup, condense, land") from the pull request, the message `rb-43-design-review-time-complex-runs-first-call-001` and three read-only leaves (test data and mock; time and route; controls, bear, boards). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at clients `a91271843` and core `85f4eab1b`.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — a typical run in the test data | shipped-as-specified | 14 states; sums of plans, phases and reports recomputed from the JSON in all of them; 45 tasks, ten rounds, 31 h 54 min |
| D2 — both clients seen with it | shipped-as-specified | 1,132 pictures, 42 findings with unique ids; the figure of 221 terminal captures could not be reproduced |
| D3 — the design of the time | shipped, with gaps against the engine | every place has its row; L3-1 to L3-3 |
| D4 — the design of a large process | shipped-as-specified | three alternatives in six states; B, the route, is written down |
| D5 — one place for each control, first call | shipped-as-specified | 25 ways, every case of the first call has its board |
| D6 — the marshal bear | shipped; the table is not exhaustive | 146 rows, 37 with a bear; the eight texts equal `bear-texts.txt` |
| D7 — boards, answers, documents, plans | shipped-as-specified | ten answers, seven plans A to G, every finding placed |

**Verdict:** the design can be planned from. No blocker, five majors: four are open points of the design that plans C, D, F and G meet, one is in the test data. "Can start" of the message holds against the mock only.

## Majors

- **L3-1 (CHECKED): several waits side by side are drawn, the engine tells one.** `time.adoc` and `plan-route.adoc` draw CI, the analysis and each reviewer on lines of their own. The engine's `PlanTimeReading.standing()` gives at most one wait of the state, beside the pause and the integrity hold, and `CatalogueWaits` maps `finalize.concurrent-wait` to `ci` alone. The mock serves several. `time-places.adoc#served` does not list it. Plans C5, D3 and F3 would pass on the mock and show one line on a real plan.
- **L3-2 (CHECKED for the texts, the engine's side is the leaf's): time of builds that no record holds has no words.** `common.time.unrecorded.*` knows CI, reviewers, the merge queue, another plan and a provider, not a build and not a hold. By core's landing record the builds inside composite states stay `unmeasured`, in the archived run 10,140 of 12,840 build seconds. Plan G.
- **L3-3 (CHECKED): which wait speaks on a held plan.** `time.adoc` lets the wait speak whose part counts now, and says that a held plan reads "held, waits for you". The engine puts such a hold behind every other wait and gives it the group of the first one, so a row's `wait` can be `ci` on a held plan. No rule names the source of "held" for a row, nor whose `since` it shows. Plan F.
- **L3-4 (CHECKED): the timeline is not designed far enough to build.** One terminal drawing without the day line, the folded steps and the choice of a part; no layout and no address for the web app; no option of `plan timeline` for a moment, although the report leads to one; no texts beyond the title. Plan G, deliverables 4 and 5.
- **L3-5 (CHECKED): the mock answers with a completion report where a state says there is none.** `handleCompletionRoute` now falls through to a route the scenario declares at its top level. `reports-and-system.json` declares four; its states `reports.empty` and `reports.completion-*` leave out some or all of those plans on purpose, and answer `200` there since #995, `404` before. No test covers it and the message does not say it. Limit the fall-through to the routes of the state.

## Minors

1. `typical_run.py`: an epic's token figures have an empty `plans` beside a total; both clients draw that list. Correct it before a plan draws the epic from this run.
2. `last_change` of two CI waits equals `as_of`, because a later change is cut to the present; the exact time in which an epic waited for the operator is held by a literal and bounds only; nothing checks that the JSON is the generator's.
3. `15-overview.adoc:108`: 29 columns for the state below 100, while `! aufgehalten, wartet auf dich` has 30 and must not give way.
4. The epic's row in the web app: `time-places.adoc:94-98` draws the bar and the duration, `epic-view.adoc:31-51` the phase and neither.
5. `plan-view-interaction.adoc:100` against `:107`: whether a left-out part can be selected.
6. `plan.node.state.short.*` still says `planned` and `not taken`.
7. The link to the designer on a plan: `components.adoc:361` and `plan-view.adoc:59` put it last among the acts, `process-designer.adoc:51` and `navigation-ways-in.adoc` into the head.
8. German: "zusammengeführt" in `overview.ended.outcome`, "gemergt" in the new texts.
9. Two sentences and one text of the replaced controls are left: `interaction-affordances.adoc:63`, `components.adoc:265`, `designer.machine.design`.
10. The way from _What waits_ to a machine's credential carries no entry and none exists for a bundle (`attention.ts:244`); plan A does not name it.
11. The first call says nothing of a browser that keeps one of its two values; the app stores them apart.
12. The table of the bear's places lacks `SourceList.svelte:103,145`, `DecompositionReviewView.svelte:94-108` and `SystemView.svelte:492`, all without a bear.
13. The bust: `brand-mark-mascot.adoc` cuts "below the shoulders", the texts and the recipe "below the chest"; the texts hold.

## Claims of the message

- Of the sixteen points in `#served`, core has answered two (CHECKED): which open wait is first, and the part of an open hold. The contract does not say either yet. A third is answered by half: core lists the kinds of a `subject`.
- The report of a closed decision: confirmed for the decision of a project and of the machine in the web app, and for a plan's and an epic's in the terminal.
- Confirmed by reading: the title of the terminal's window is written without the reader's lock; `reports open` marks a report without a detail as read; both clients print the word `cli` of the wire.
- Not checked: the runs seen red, and the pictures' content.

## Metrics and Anomalies

- Tokens: `unknown`. Model `claude-opus-5-6`. A question written as text waited 8.5 hours; `main` moved five times between two gates, a round of about an hour each.
- The merge commit's own Maven build failed in two unstable tests of `pm-operator`; #1006 and #1008 repaired them, and `a91271843` is green in every workflow (CHECKED).

## Routing and Merge Behavior

- 26 review threads, none open (CHECKED). Sonar: 0 issues (CHECKED). The last three commits had no outside review; CodeRabbit's hourly limit was used up. Sourcery refused the size.
- One change outside the surface, three lines in `scenarioMockFetch.ts`, with the operator's word.

## Follow-Ups

- Everything goes to `ui-improvements-3` (the operator, 2026-12-26): its section _From the landing of PLAN-43_. The seven proposed plans stand in full in the archived message, `inbox/archive/`.
- Questions to core and to the contract's owner: `requests/REQ-10-open-points-of-the-time-design.md`, a draft, not filed.
