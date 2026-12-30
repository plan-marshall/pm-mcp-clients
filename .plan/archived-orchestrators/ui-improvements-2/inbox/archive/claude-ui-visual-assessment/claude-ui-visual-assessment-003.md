envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:09Z

# Finding cluster CL-3: Plan and report at every width

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-13, VA-14, VA-16, VA-17 (major, lead), VA-19, VA-22 (minor).

**What a person sees.** "Tasks in this part" packs nine values into one row: at 1440 px units break from their numbers
("4 / min", "25 / k"), at 390 px the row runs past the edge and its values are cut. At 390 px the plan's id and PR chips
grow into 60 px boxes and the act bar breaks into three rows. On a completion report the list head "3 unread reports"
runs into the report's path ("3 unread reportspm-mcp-clients ›"), and at 1024 px the token tables cut values at the card
edge and wrap inside a figure. The task page's tree column is too narrow (nodes break, five-line task cards). At 390 px a
report's path wraps per segment.

**Proposed deliverables (one plan, five deliverables).**
1. Child tasks as rows — Done when: a `NodeNarrative` test asserts the row slots and that the facts wrap to a second line
   in a narrow container; no unit is separated from its number (`view-layouts.adoc:66`) (test-first).
2. The plan head at 390 px — Done when: a test asserts one-line chips and an act bar of primary plus overflow at the
   phone width (test-first).
3. The report's two heads and token tables — Done when: tests assert the list head and the object head in separate
   columns and the token tables wrapping by cell (test-first).
4. The task page's tree column and the reports' path line — Done when: the tree column's width keeps a node on one line
   at 1440 px and the path wraps as text; component tests assert the classes (test-first).
5. Browser check — Done when: plan, task, report and reports at 1440/1024/390, `en`/`de`, light/dark are named in the
   landing report with what was seen (none).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/components/NodeNarrative.svelte`
- `pm-web-app/src/lib/views/PlanView.svelte`
- `pm-web-app/src/lib/views/ReportsView.svelte`
- `pm-web-app/src/lib/views/CompletionReportView.svelte`

**Order with staged plans.** PLAN-5 Deliverable 4 touches `ReportsView.svelte` and `CompletionReportView.svelte`
(separators); run after it or fold together.

**Evidence:** `plan__1440__en__dark.png`, `plan__390__en__dark.png`, `report-completion__1024__en__dark.png`,
`report-completion__1440__de__light.png`, `task__1440__en__light.png`, `reports__390__de__dark.png`.
