envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:54Z

# Finding cluster TC-4: The overview as agreed, and the plan view's information

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (42):** TE-58 (major), TE-59 (major), TE-60 (major), TE-61 (major), TE-62 (major), TE-63 (major), TE-64 (major), TE-65 (major), TE-66 (major), TE-67 (major), TE-68 (major); minor and polish: TE-69, TE-70, TE-71, TE-72, TE-73, TE-74, TE-75, TE-76, TE-77, TE-78, TE-79, TE-80, TE-81, TE-82, TE-83, TE-84, TE-85, TE-86, TE-87, TE-88, TE-89, TE-90, TE-91, TE-92, TE-93, TE-94, TE-95, TE-96, TE-97, TE-98, TE-99.

**What a person sees.** The overview is titled _Running work_ but shows no running work; its first screen is the needs list, where the command to type is the part that is cut (15 of 17 rows at 80, 7 of 18 at 120) while the title pads. A waiting plan never says what it waits for; a held plan reads `running`. The printed `needs` rows are 89–120 cells and wrap at 80; the printed epic counts `needs you: 3` and names none.

**The agreed design.** The agreed design, sections _The Full-Screen Frame_ and _The Overview_ (decisions 2, 3, 11, 12, 14, 15): four bands (Needs you, Runs now, Waits, Ended today); below 120 the needs fold into four group rows (Decide, Review, Unblock, This machine) that unfold in place; from 120 numbered rows; `Enter` runs the row's act, `o` opens the object; the top row with the breadcrumb cut from the left and `!18 ▶3 ⏸2`, no live indicator, `✗ reconnecting` only while lost; the act verbs and the texts of _Texts_. Colour per TC-9.

**Proposed deliverables (one plan, 6 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. The bands and the groups. Done when: capture lines of the overview at 80/120/200 `en`/`de` show the four bands on one screen at 80 with the needs folded, a group unfolded by `Enter` and folded by `Esc`; an overview test asserts the grouping of every `NeedsOperatorKind` (TE-58, TE-59, TE-95, TE-96).
2. Enter acts, o opens. Done when: a key test per act of the table _The acts of a need_ asserts what `Enter` runs; `o` opens the object; `1`–`9` act from 120 (TE-60).
3. The top row. Done when: a layout test asserts the breadcrumb cut from the left by segments, the counts only when they fit, nothing while connected and `✗ reconnecting` while lost (TE-90); `operator.overview.connected` removed.
4. The plan view's information. Done when: the plan line names what a waiting plan waits for and a held plan's hold (shared root R6: TE-64, TE-65, TE-99), the selection on the current phase (TE-91), the activity's columns (TE-97).
5. The printed forms. Done when: `needs`, `status` and the printed epic fit 80 columns without wrapping and name every item with its command (TE-62, TE-63, TE-66, TE-92, TE-93), capture lines at 80 and 60.
6. The explorer and the empty states. Done when: setup rows open the setup, `ready` agrees with the overview, every empty state names its act (TE-60, TE-67, TE-68, TE-94).

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `doc/design/terminal-client/15-overview.adoc`
- `doc/design/terminal-client/16-plan-view.adoc`
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-api/src/main/resources/messages/overview.de.properties`
- `pm-api/src/main/resources/messages/overview.en.properties`
- `pm-api/src/main/resources/messages/plan_view.de.properties`
- `pm-api/src/main/resources/messages/plan_view.en.properties`
- `pm-api/src/main/resources/messages/projects.de.properties`
- `pm-api/src/main/resources/messages/projects.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreen.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`

**Order.** After TC-9's colour rule or with it. TE-59 relates to PLAN-7 D3 (the running count): whichever lands second reconciles. The needs' acts and groups are shared with TC-6; the first to run builds them.

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.
