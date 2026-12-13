envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:09Z

# Finding cluster CL-2: Missing, empty and stopped places

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-07, VA-08, VA-11 (major, lead), VA-09, VA-10, VA-12, VA-54 (minor).

**What a person sees.** `/decomposition` without an epic is a blank body. A link to a decision that does not exist
(`/decisions/Q-999`) silently shows the list. `/overview?project=plan-marshall` says "Nothing matches the filter." with no
filter on screen and offers "Start the plan" while the project's setup is open. A plan that does not exist offers
"Retry". `/start` with no project is drawn as an error with its act outside the card. With no project, two brand-filled
"Add a project" acts stand on one screen. With the runtime stopped, System shows two brand primaries and still offers
the upgrade.

**Proposed deliverables (one plan, six deliverables).**
1. `/decomposition` without an epic — Done when: a component test asserts an empty state with a way to the epics, or the
   route redirects (test-first).
2. Unknown decision — Done when: a `DecisionView` test asserts the not-found block in the detail place for an unknown id
   (test-first).
3. The project filter of Running work — Done when: an `OverviewView` test asserts the project's own empty sentence and a
   disabled start while setup is open, as the Projects lens does (test-first).
4. Not-found and the start without a project — Done when: tests assert no retry on a `not_found` plan (a way on
   instead) and a neutral empty state with its act inside on `/start` (test-first; `components.adoc:461`).
5. One primary per screen on empty Projects and stopped System — Done when: tests assert one brand act each, the filter
   and sort hidden on an empty list, and no upgrade offer while stopped (test-first; `components.adoc:28`).
6. Browser check — Done when: the landing report names each state at 1440/1024/390, `en`/`de`, light/dark, and what was
   seen (none).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- `pm-web-app/src/lib/views/AppRouter.svelte`
- `pm-web-app/src/lib/views/DecisionView.svelte`
- `pm-web-app/src/lib/templates/TriagePage.svelte`
- `pm-web-app/src/lib/views/OverviewView.svelte`
- `pm-web-app/src/lib/views/PlanView.svelte`
- `pm-web-app/src/lib/components/ErrorState.svelte`
- `pm-web-app/src/lib/views/StartView.svelte`
- `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- `pm-web-app/src/lib/views/SystemView.svelte`

**Register.** `UX-P-08` (`project_not_found`) appears met in the browser (`err-project__1440__en__light.png`); VA-08
asks the same of a decision.

**Evidence:** `decomposition__1440__en__dark.png`, `err-decision__1440__en__dark.png`,
`overview-project__1440__en__dark.png`, `err-plan__1440__de__light.png`, `start__1440__en__dark.png`,
`st-projects-empty__390__de__dark.png`, `st-system-stopped__1440__de__dark.png`.
