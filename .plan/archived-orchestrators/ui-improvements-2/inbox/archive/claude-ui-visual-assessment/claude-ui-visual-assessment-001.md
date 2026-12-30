envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:08Z

# Finding cluster CL-1: Where am I — the shell

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-01 (major, leads), VA-02, VA-03, VA-04, VA-05, VA-06 (minor).

**What a person sees.** The breadcrumb never names the open object: a project page reads "Work / Projects", an open
decision "Work / Decisions", a completion report "Records / Reports"; one epic has two different trails by place, and an
onboarding run shows the id "Set up ent-cui". At 390 px the top bar takes 91–117 px over a ~75 px bottom bar; at 1024 px
a long trail wraps the header and the actions jump left. The machine chip is a span, not the copy button. On long plan
and task pages the list column's ground stops at the window height. The palette lists an epic twice (title and id) with
no kind marks.

**Proposed deliverables (one plan, five deliverables).**
1. The trail names the object — Done when: a `Breadcrumb` test per object route (project, decision, report, epic,
   decomposition, onboarding run, plan, task) asserts lens › project › epic › object with titles; the epic and its
   decomposition give the same trail (test-first).
2. The top bar at 1024 and 390 px — Done when: at 390 px the bar keeps one trail line with the actions on it and at 1024
   px a wrapped actions row keeps its right edge; a browser check at 1440/1024/390, `en`/`de`, light/dark is in the
   landing report (none).
3. The machine chip is a `Chip` — Done when: a `TopBar` test finds a button named "Copy {machine}" that copies
   (test-first; design `components-tags.adoc:140,142`).
4. The bounded list column fills its band — Done when: on `/plans/fix-relay` at 1440 px the column's ground reaches the
   page's end or the page keeps the band height (`navigation.adoc:113`); a component test asserts the bound (test-first).
5. The palette's results — Done when: a `CommandPalette` test asserts one entry per object with its `KindMark` (test-first).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/components/Breadcrumb.svelte`
- `pm-web-app/src/lib/shell/TopBar.svelte`
- `pm-web-app/src/lib/routes.ts`
- `pm-web-app/src/lib/templates/ObjectPage.svelte`
- `pm-web-app/src/lib/components/WorkListColumn.svelte`
- `pm-web-app/src/lib/shell/CommandPalette.svelte`

**Order with staged plans.** After PLAN-4 (which removes `LiveIndicator` from `TopBar.svelte`); PLAN-2 also touches
`CommandPalette.svelte`. Register: `CC-V-04` (tab titles show ids) is the sibling of VA-01, cross-referenced, not refiled.

**Evidence** (`.plan/temp/ui-visual-assessment/` of the PLAN-1 worktree): `project__1440__en__dark.png`,
`decision__1440__en__dark.png`, `report-completion__1440__de__light.png`, `epic-decomposition__1440__en__dark.png`,
`project-onboarding-run__1440__en__dark.png`, `badge-plan__390__en__dark.png`, `badge-plan__1024__en__dark.png`,
`plan__1440__en__dark.png`, `task__1440__en__light.png`, `kb-palette-results__1024__en__dark.jpg`.
