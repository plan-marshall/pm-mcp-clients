envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:11Z

# Finding cluster CL-5: Row anatomy — slots, repeats and the menu

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-25, VA-26 (major, lead), VA-24, VA-27, VA-28 (minor).

**What a person sees.** At 1024 px the running work rows reflow to three or four lines and the row menu "⋯" lands in a
different place on each row. With 18 waits the inbox repeats each row's own title at the right, names decisions by bare
id ("decision Q-009"), and three rows "Drop the legacy endpoints" look identical. The state dots of Running work, Projects
and the epic's workstreams do not stand in one column. The decisions list cuts its triage facts with "…". Cleanup repeats a
group's name in its head and cuts its primary's label.

**Proposed deliverables (one plan, five deliverables).**
1. The menu in the last slot — Done when: a `RowLink`/view test asserts "⋯" is the row's last element at every container
   width (`components-tags.adoc:292`) (test-first).
2. The inbox's right slot — Done when: an `InboxView` test asserts the right slot names the act the row asks for and a
   decision row carries its title (test-first).
3. The fixed state slot — Done when: tests assert `StatusLabel` `fixed` in the three lists (`components-tags.adoc:102`)
   (test-first).
4. Decisions facts and cleanup heads — Done when: tests assert the facts wrap (no ellipsis), a group head names its group
   once, and the primary's label is whole (test-first).
5. Browser check — Done when: the five views at 1440/1024/390, `en`/`de`, light/dark are named in the landing report (none).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/views/OverviewView.svelte`
- `pm-web-app/src/lib/components/RowLink.svelte`
- `pm-web-app/src/lib/views/InboxView.svelte`
- `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- `pm-web-app/src/lib/views/EpicView.svelte`
- `pm-web-app/src/lib/templates/TriagePage.svelte`
- `pm-web-app/src/lib/views/DecisionView.svelte`
- `pm-web-app/src/lib/views/CleanupView.svelte`

**Order with staged plans.** PLAN-5 owns the separators of these lists (named, not repeated); this cluster is the rows'
anatomy, not their separation. Run after PLAN-5 Deliverable 3, which changes `RowLink`.

**Evidence:** `overview__1024__en__light.png`, `st-inbox-running__1440__en__dark.png`, `overview__1440__en__dark.png`,
`projects__1440__en__dark.png`, `epic__1440__en__dark.png`, `decision__1024__en__dark.png`, `cleanup__1440__en__dark.png`.
