envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-orchestrator
epic=ui-improvements-2
kind=finding
created=2026-12-13T13:22:08Z

# Finding cluster: the epic head count has one rule but not one source, and its rule is not decided

Source: landing analysis of PLAN-261 (#827, `41ae8ba3`) of the closing epic `ui-improvements`, `landings/PLAN-261.md` there (read by one read-only leaf, the points marked checked re-read at `origin/main`). Sonar gate OK, 0 issues; review gate 0 threads.

**What PLAN-261 shipped.** `runningPlanCount` (`pm-web-app/src/lib/display/projectCounts.ts`) is the one rule of the three places that name an epic's running plans: the overview's epic head, the project explorer's epic row and the work column's epic row. It counts every plan that is not `paused`, `staged` or `ended`. The spec's fallback (`running` only) was not taken, because the spec's own D2.3 forbade it (the overview test counts running plus pausing as 2). The lane offered the rule for overrule.

**Findings.**
1. **The rule is not decided (minor, checked).** The head counts `pausing`, `waiting_for_you` and `held` as running; the epic page's own breakdown (`EpicView.svelte:655-664`, `countsText`) counts `running` strictly and the others by name, so one epic reads "2 running" on the overview and "1 running · 1 pausing" on its page. The design (`doc/design/shared/plan-overview.adoc:77,78,101`) names the figure and is silent on the counting sentence. The helper's comment says the rule is "taken from the design's words" and cites `:77`, which only lists the states.
2. **The rule is a denylist on an open string (minor, checked).** `NOT_RUNNING_STATES` (`projectCounts.ts:9`) is three states; `phase_state` is an open string (`client.ts:295`), and `waiting`, `stalled`, `failed`, `aborted`, `done`, `merged`, `completed` (`OverviewView.svelte:1038-1049`) and the epic view's `shipped`, `cancelled`, `abandoned`, `handed_back` all count as running, as does any unknown state. The test's title claims "every state of the plan vocabulary" and covers seven.
3. **Two row sources (minor, lead).** The overview counts the project's top-level `plans` matched by `epic_id` or title (`OverviewView.svelte:1055-1068`); the explorer and the work column count the nested `epic.plans` (`ProjectExplorerView.svelte:1368`, `WorkListColumn.svelte:148,168`). In `fully-onboarded.json` the paused `relay-metrics` sits only in the top-level list, so both give 1 by coincidence. Where nested `plans` is absent but the served count is above 0, the explorer and the work column now show neutral or 0. Whether the real daemon populates nested `plans` completely is unverified.
4. **The terminal reads the served field (minor, lead).** `ProjectWorkLevel.java:194` and `StatusCommand.java:623` read the server's `runningPlansCount`; the server's rule is unspecified, so the two clients can differ for a pausing, held or waiting plan. `ActiveEpicSummary.java:30-32` (a `pm-api` Javadoc) now describes the web's behaviour, which is out of place there. `staged_plans_count` is still the served field, so the head mixes a derived and a served figure (info).

**What a person sees.** An epic with one running and one pausing plan reads "2 running" in the overview and "1 running · 1 pausing" on its page; the terminal may read a third number.

**Proposed deliverables (one plan, four deliverables).**
1. Decide the counting sentence and state it in the design — Done when: `plan-overview.adoc:78` carries one sentence stating which states count as running in an epic's head, the operator's decision recorded in the plan (none).
2. One row source and an allowlist — Done when: the three sites read one row source (a test fails when the nested list is absent and the top-level rows exist), and `runningPlanCount` is an allowlist or is tested against the full state vocabulary the app knows (test-first).
3. The terminal agrees — Done when: the terminal's epic running count is derived by the same rule or the server's rule is specified, and the divergence note leaves the `pm-api` Javadoc (test-first).
4. The comment tells the truth — Done when: the helper's comment and the overview's "the one rule all three epic rows share" name what the design states and what the app decided (none).

**Expected surface** (read at `41ae8ba3`):
- `pm-web-app/src/lib/display/projectCounts.ts`
- `pm-web-app/src/lib/display/projectCounts.test.ts`
- `pm-web-app/src/lib/views/OverviewView.svelte`
- `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- `pm-web-app/src/lib/components/WorkListColumn.svelte`
- `pm-web-app/src/lib/views/EpicView.svelte`
- `doc/design/shared/plan-overview.adoc`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java`

**Decision owner.** Deliverable 1 is the operator's. Until it is decided the lane's rule stands (everything but `paused`, `staged`, `ended` runs).
