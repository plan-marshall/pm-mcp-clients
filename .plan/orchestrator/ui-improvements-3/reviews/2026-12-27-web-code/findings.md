# Findings of the web code audit, 2026-12-27 (pin fbf90c2ef)

The head, the coverage, the clusters and the other sections are in `report.md`.

The form is the one of `references/common.md` with these differences for a code audit, which that file does not spell out: `Area` (the lens of `references/web-code.md` the reader named, with the area report and the claim it came from) stands for `Dimension`, and `What the code does` for `What a person sees`; `Reachable`, `Count`, `Note`, `Merged in` and `Corrected by the second look` are added lines. Where a `Corrected by the second look` line gives other lines or another criterion than `Evidence` or `Why`, the correction counts; the reader's lines were kept as written. Thirteen findings titled "leftovers" or "small ..." bundle several details of one file group as their reader filed them and were not split, and some `Expected` lines of such bundles name more than one thing.

### WC-001 · major · Opening a plan from its epic replaces the history entry, so Back skips the epic
- Area: Platform (area report 1, claim 1-1)
- Where: `intentFor` / `levelOf` in `lib/navigation/history.ts`, reached through `pushRoute` (`lib/stores/runtime.ts`) from `EpicView` (a plan row of an epic) and from the command palette
- Evidence: `pm-web-app/src/lib/navigation/history.ts:144-160`, `pm-web-app/src/lib/navigation/history.ts:207-213`, `pm-web-app/src/lib/stores/runtime.ts:2151-2155`, `pm-web-app/src/lib/stores/runtime.ts:2657-2673`, `pm-web-app/src/lib/views/EpicView.svelte:551-553`
- What the code does: `levelOf` gives `plan` and `epic` the same level 2 and `lensOf` gives both `running`, so `intentFor(epic, plan)` falls through to `return 'replace'`. `openPlanView` goes through `pushRoute`, which writes with exactly that intent. `history.test.ts:91-125` covers overview→plan and plan→task but has no epic→plan case.
- Expected: opening a plan from its epic pushes an entry, so the browser's Back returns to the epic.
- Why: `doc/design/web-app/navigation.adoc:219` ("Push only for a change of depth — opening a child, Up, a breadcrumb segment") with the chain `lens list › project › epic › plan › task` (`navigation.adoc:65`); a plan is the child of its epic.
- Reachable: `/epics/{id}`, tab Plans, click a plan, press the browser's Back: the entry of the epic was replaced, so Back lands on whatever stood before the epic. The reverse (an epic opened from a plan through the palette's `openEpicView`, `runtime.ts:2721-2724`) replaces too. Up and the breadcrumb are not affected: they call `openAddress`, which pushes explicitly (`runtime.ts:843-845`).
- Status: new
- Old id: none
- Second look: reproduced. `levelOf` returns 2 for both `epic` and `plan`, and `lensOf` returns `running` for both. So `intentFor(/epics/{id}, /plans/{id})` passes all three push tests and returns `replace`; `pushRoute` writes with that intent and no caller overrides it. navigation.adoc:219 demands a push for "opening a child", and :65 makes the plan the child of its epic. history.test.ts has no epic-to-plan case, and neither the design nor the ledger wants or plans this.
- Cluster: C1

### WC-002 · major · `[` and `]` cannot fire on keyboards that type them with Option or AltGr
- Area: Platform (area report 3b, claim 3b-6)
- Where: `shortcuts.ts` `modifiersMatch`; bindings `triage.column_prev.bracket` / `triage.column_next.bracket` of `TriagePage`
- Evidence: `pm-web-app/src/lib/components/shortcuts.ts:515-517`, `pm-web-app/src/lib/components/shortcuts.ts:508-514`, `pm-web-app/src/lib/templates/TriagePage.svelte:501-523`
- What the code does: a binding without `Alt` is refused when `event.altKey` is set (`step.alt !== event.altKey`). On a German Mac `[` is Option+5, on German Windows AltGr+8 (reported as Ctrl+Alt), so the event never matches the bare `[`/`]` binding.
- Expected: the single-key alternative for column focus works on the layouts the app is offered in (en and de).
- Why: `doc/design/web-app/keyboard.adoc:94-99` (brackets are bound because macOS takes `Ctrl+←/→`); the same document names "on a German Mac… `Option+5` is `[`" at `:33`.
- Reachable: any lens on the triage template with a German (or other Option/AltGr-bracket) layout; on macOS the `Ctrl+←/→` pair is taken by Spaces, so no column key is left.
- Status: new
- Old id: none
- Second look: reproduced. for a binding without Alt, `step.alt !== event.altKey` refuses the event. `[` on a German Mac is Option+5 (altKey set) and on German Windows AltGr+8 (Ctrl+Alt), so neither bracket binding can ever match there. keyboard.adoc:94-99 binds the brackets because macOS takes `Ctrl+←/→`, and the same document names the German Mac's Option+5 at :33; on a German Mac both column-focus shortcuts are therefore dead and only Tab or the row arrows remain.
- Corrected by the second look: modifiersMatch is shortcuts.ts:508-524; the refusing line is 514 (the block 509-513 is the `Mod` branch), not 515-517.
- Cluster: C1

### WC-003 · major · The second arrival of a decision or a report is not announced in the live region
- Area: Accessibility in markup (area report 6b, claim 6b-1)
- Where: `handleDecisionEvent` and `handleReportEvent` in `stores/runtime.ts`, rendered by the polite live region of `routes/+layout.svelte`
- Evidence: `pm-web-app/src/lib/stores/runtime.ts:1447-1459`, `pm-web-app/src/lib/stores/runtime.ts:1214-1223`, `pm-web-app/src/routes/+layout.svelte:421-423`, `pm-api/src/main/java/de/planmarshall/api/decision/DecisionOpenedEvent.java:25`, `pm-api/src/main/java/de/planmarshall/api/decision/DecisionOpenedEvent.java:41`
- What the code does: the notice is a plain string that is set on arrival and never cleared (the only writes are `runtime.ts:265,268,1220,1458`). The decision handler reads `dec.title || dec.question` at the top level of the payload, but the event nests the envelope under `decision`, so on the catalogued wire the text is always the generic `decision.arrival.quiet`. An identical string leaves the text node unchanged, so nothing is announced. The same holds for two reports with the same or no subject.
- Expected: every arrival produces an announcement, as the departure notice beside it already does with `leftSeq` (`+layout.svelte:427`).
- Why: WCAG 2.2 SC 4.1.3 Status Messages; `doc/design/web-app/README.adoc:109` ("a new report as a quiet notice in the frame (a polite live region…)") and `:194`.
- Reachable: any paired session where two `decision.opened` events arrive (or two `report.sent` with the same or no subject); the first is announced, later ones are silent.
- Status: new
- Old id: none
- Second look: reproduced. Both notices are plain strings that are set on arrival and never cleared or sequenced. The decision handler reads `title`/`question` at the top level, while the record nests everything under `decision` (the function directly above it, `announcedDecisionOf`, does unwrap it), and the envelope has `subject`, not `title`/`question`. So the decision text is always the generic `decision.arrival.quiet`, and a second arrival leaves the text node unchanged. For reports it holds only for two reports with the same or no subject. The browser notification is no substitute: `flush` shows none while the tab is visible or permission is not granted. No guard, test or other live region covers it; the departure notice beside it uses `leftSeq` for exactly this.
- Cluster: C1

### WC-004 · major · A moment of an earlier year is shown without its year
- Area: Platform (area report 6b, claim 6b-2)
- Where: `shortText` and `formatDay` in `display/format.ts`; every caller of `formatTime(…, 'short', …)` and `formatDay`
- Evidence: `pm-web-app/src/lib/display/format.ts:146-152`, `pm-web-app/src/lib/display/format.ts:72-77`, `pm-web-app/src/lib/display/format.ts:220-225`
- What the code does: every moment older than seven days is rendered as `${dayMonthText(date, locale)}, ${time}` (or the bare day and month in `formatDay`). `dayMonthText` asks `Intl.DateTimeFormat` for `day` and `month` only, and no branch compares the year.
- Expected: a moment outside the current year carries its year (`12 Sep 2025`, `12. Sep. 2025`).
- Why: `doc/design/shared/texts-and-languages.adoc:225-227` (row "Moment outside the current year") and `:259` (the `short` style renders that row); `.claude/skills/ui-audit/references/web-code.md:92` ("a moment of an earlier year shows its year").
- Reachable: `pm-web-app/src/lib/views/SettingsView.svelte:1610` (a consent granted in an earlier year), `pm-web-app/src/lib/views/ReportsView.svelte:1210` (day headers of reports), `pm-web-app/src/lib/components/ChatTranscript.svelte:332`. From 1 January every December moment is affected.
- Status: new
- Old id: none
- Second look: reproduced. `shortText` and `formatDay` fall through to `dayMonthText` for everything older than 7 days, which asks Intl for day and month only; no branch compares the year. The design row "Moment outside the current year" (`12 Sep 2025`) and the settled list ("a moment of an earlier year shows its year") require it, and the `short` style is named as rendering that row. Nothing in the design or the ledger marks it as planned or wanted, and no staged plan carries it.
- Corrected by the second look: line ranges are off by one: `shortText` is format.ts:145-151, `dayMonthText` :70-76, `formatDay` :215-225.
- Cluster: C1

### WC-005 · major · Opening a start replaces the history entry of the view it was opened from
- Area: Platform (area report 6b, claim 6b-3)
- Where: `openStartWork` and `openStartEntry` in `stores/start.ts`, called from the overview and the project explorer
- Evidence: `pm-web-app/src/lib/stores/start.ts:12-20`, `pm-web-app/src/lib/stores/start.ts:28-35`, `pm-web-app/src/routes/+layout.svelte:255-270`
- What the code does: both functions set `currentRoute: 'start'` directly in the store, without `pushRoute` or `applyRoute`. The only address write that follows is the layout's `syncPath`, which always calls `writeAddress(address, 'replace')`. The entry of `/overview` or `/projects/{id}` is therefore overwritten by `/projects/{id}/start`. They also skip the `navigationEpoch` increment and the clearing of `objectTab`/`openObject` that `applyRoute` does (`runtime.ts:2046-2060`).
- Expected: leaving a lens for the start pushes an entry, so the browser's Back returns to the view the start was opened from.
- Why: `doc/design/web-app/navigation.adoc:219` ("Push only for a change of depth … or of lens"); `doc/design/web-app/README.adoc:499`.
- Reachable: `pm-web-app/src/lib/views/OverviewView.svelte:1518,1528,1536` and `pm-web-app/src/lib/views/ProjectExplorerView.svelte:796,799`: click "Start plan", then the browser's Back.
- Status: new
- Old id: none
- Second look: reproduced. Both functions set `currentRoute: 'start'` with a bare `runtimeStore.update`. The only address write that follows is the layout's `syncPath`, which always calls `writeAddress(address, 'replace')`, and that does `history.replaceState`. The entry of the overview or the project is overwritten, so Back from the start leaves to whatever was before it (possibly out of the app). The start view's own exits push (`navigateTo('projects')`), so they do not restore the entry either. `navigationEpoch` and the clearing of `objectTab`/`openObject` are skipped, as claimed. navigation.adoc:219 requires a push for opening a child or changing lens, and the replace list in :220 does not cover this; start.test.ts checks the store fields only.
- Cluster: C1

### WC-006 · major · A malformed pairing fragment leaves the app on the spinner for good
- Area: Text sinks and script rules (area report 6b, claim 6b-4)
- Where: `redeemCodeOfAddress`, `checkUrlHashForCode`, `initRuntime` in `stores/runtime.ts`; the root layout awaits `initRuntime()`
- Evidence: `pm-web-app/src/lib/stores/runtime.ts:605-609`, `pm-web-app/src/lib/stores/runtime.ts:959`, `pm-web-app/src/lib/stores/runtime.ts:908-910`, `pm-web-app/src/routes/+layout.svelte:249`, `pm-web-app/src/routes/+layout.svelte:339-342`
- What the code does: `decodeURIComponent(match[1])` stands outside every `try`, so a fragment such as `#code=%` or a cut-off `%E0%A4` throws `URIError`. The rejection passes through `checkUrlHashForCode` and out of `initRuntime` before `isInitialized` is set, and nobody catches it in the layout's `onMount`. The shell stays on `app-loading`, and no recovery timer starts because that is only started in the later `catch`. The `hashchange` listener voids the same promise.
- Expected: an unreadable code is a refused code: the pairing page with `pairingFailed`, never a spinner without an end.
- Why: `pm-dev-frontend:javascript` Review Rules, first rule (a promise neither awaited, returned nor given a `.catch`); `.claude/skills/ui-audit/references/web-code.md:63`.
- Reachable: open the app with `/#code=%` (a pairing link cut or mangled in transit).
- Status: new
- Old id: none
- Second look: reproduced. `decodeURIComponent(match[1])` at runtime.ts:609 is outside the function's only `try` (:624), so `#code=%` or a cut-off escape rejects with `URIError`. `checkUrlHashForCode` has `try/finally` without a catch, `initRuntime` awaits it at :959 outside any try and before any `isInitialized: true`, and the layout's `onMount` awaits `initRuntime()` at :249 without a catch. The shell stays on `app-loading` for good, a reload repeats it because the fragment is kept, and the `hashchange` listener (:908-910) voids the same rejecting promise. Not raised: it needs a malformed fragment and a corrected address recovers, so no work is lost.
- Cluster: C1

### WC-007 · major · The act bar of a plan or an epic is read once and never again while the page stays open
- Area: Svelte (area report 3b, claim 3b-1)
- Where: `WorkControlPanel`, rendered by `PlanView` (plan head and compact list-column head) and `EpicView`
- Evidence: `pm-web-app/src/lib/components/WorkControlPanel.svelte:562-591`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:597-648`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:181-200`, `pm-web-app/src/lib/views/PlanView.svelte:1019-1033`, `pm-web-app/src/lib/views/PlanView.svelte:2776-2787`
- What the code does: `load()` (the read of `getPlanActions`/`getEpicActions`, the holds and the archive check) runs only when `subjectKind:subjectId:ended` changes, after one of the panel's own acts, from `runAct` while `actions === null`, and from the archive dialog's retry. The panel subscribes to no event and has no `{#key}` around it; `PlanView` re-reads its process on stream events (`loadPlanProcess(false)`) but that does not reach the panel. `actState`, `actSpecs` and `holds` all derive from that one read.
- Expected: the acts offered and the hold button follow the state the runtime reports while the page is open.
- Why: `doc/design/web-app/README.adoc:106` (actions "by the state of the plan or the epic"); `doc/design/web-app/README.adoc:40` ("The screen is the state"); common.md "Lack of bugs: a stale view".
- Reachable: `/plans/{id}` open while the plan moves by itself (running to waiting, to held) or is paused from another device: the head shows the new state, the bar still offers the acts of the old one, and `open-hold` (line 1063) does not appear for a hold that arrived after the read.
- Status: new
- Old id: none
- Second look: reproduced. load() runs only on a change of `subjectKind:subjectId:ended`, after the panel's own act, from runAct while `actions === null`, and from the archive dialog's retry. The panel subscribes to nothing; PlanView's stream handler calls loadPlanProcess(false), which changes the panel only through `ended`. So a plan the runtime moves from running to held, paused or waiting keeps the old bar (`actState` comes from `actions.state`), and the _Resolve the hold_ button (`holds`) does not appear, while the StatusLabel beside it already shows the new state. No design text, ledger decision or staged plan covers it.
- Corrected by the second look: README.adoc:40 is worded for the onboarding ("one state of the onboarding workflow"); the rule that carries the claim is README.adoc:106 with common.md:56 ("a stale view"). Paths and lines are right.
- Cluster: C2

### WC-008 · major · A failed read of the acts leaves "…" standing, with no way to try again
- Area: Svelte (area report 3b, claim 3b-2)
- Where: `WorkControlPanel`, in `PlanView` and `EpicView`
- Evidence: `pm-web-app/src/lib/components/WorkControlPanel.svelte:631-640`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1048-1054`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1060-1062`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1264-1272`
- What the code does: when `getPlanActions`/`getEpicActions` rejects, `failure` is set and `actions` stays `null`, so the bar branch draws `<p class="control-actions__empty">…</p>` for good, beside the alert. The only retry control is inside the archive dialog, which cannot be opened without a bar. The "…" is a literal, not a catalogue text, not a `Skeleton` or `Spinner`, and is not announced; line 1275 does the same in the archive dialog.
- Expected: a failed read says that it failed and offers the retry, as the error pattern does; a running read is drawn by the loading components.
- Why: `doc/design/web-app/README.adoc:44` ("Every check reports back… a ✗ carries what failed… and the fix"); `doc/design/web-app/README.adoc:405-407` (in progress is a spinner and a line that names the act); the panel's own rule at line 43 ("so the bar says the true thing instead of 'still being read'").
- Reachable: `/plans/{id}` or `/epics/{id}` when the first actions read fails; no act of the object can be reached until the page is left or reloaded.
- Status: new
- Old id: none
- Second look: reproduced. on a rejected getPlanActions/getEpicActions `failure` is set and `actions` stays null, so the `{:else}` at 1052-1054 draws the literal "…" for good; nothing in the panel reads again except a change of subject or the retry inside the archive dialog, which needs a bar to open. The alert does say something failed, but with the act's text ("The action did not go through: {reason}") for a read nobody started, and without a retry. Until a reload or leaving and coming back, the plan or epic has no acts at all (no pause, no cancel, no hold resolution).
- Corrected by the second look: the rule that fits is doc/design/web-app/components.adoc:531 (first read draws the Skeleton shapes; a failed read shows the `ErrorState` whose act repeats the read). README.adoc:44 is about onboarding checks and README.adoc:405-407 about the states table; both are weak for this. The code lines are right.
- Cluster: C2

### WC-009 · major · The work list column draws plan states with other dots than the design and the overview
- Area: Tokens and styles (area report 3b, claim 3b-3)
- Where: `WorkListColumn.planTone`, the list column left of a plan or an epic (`PlanView`, `EpicView`)
- Evidence: `pm-web-app/src/lib/components/WorkListColumn.svelte:148-160`, `pm-web-app/src/lib/views/OverviewView.svelte:1144-1163`
- What the code does: `paused`, `pausing` and `waiting` return `attention`; everything else but `running` returns `neutral`, so `held`, `stalled`, `failed` and `waiting_for_you` get the neutral dot. `OverviewView.planStateTone` maps the same states differently (`pausing` running, `held`/`stalled`/`waiting_for_you` attention, `failed` danger, `paused` neutral).
- Expected: one mapping of a plan's state to its dot, the one of the states table.
- Why: `doc/design/web-app/README.adoc:402-403` (neutral: `staged`, `paused`), `:417-423` (failed is the danger dot; held, stalled is the attention dot), `:375-377` (`--color-neutral`: planned, paused or staged work).
- Reachable: `/plans/{id}` or `/epics/{id}` at 1024 px or wider with a sibling plan that is paused, held or failed.
- Status: new
- Old id: none
- Second look: reproduced. planTone gives `paused`, `pausing` and `waiting` the attention dot and everything else but `running` the neutral one. Against the states table: `paused` is neutral (README:402-403), `waiting for you` attention (:413-415), `failed` danger (:417-419), `held`/`stalled` attention (:421-423). The served value is `waiting_for_you`, not `waiting`, so a plan that waits for the operator gets the neutral dot and a paused one the attention dot: the signal is the wrong way round, and differs from OverviewView for the same plan. The word beside the dot is right.
- Cluster: C2

### WC-010 · major · The work list column never refreshes its rows
- Area: Svelte (area report 3b, claim 3b-4)
- Where: `WorkListColumn`, in `PlanView` and `EpicView`
- Evidence: `pm-web-app/src/lib/components/WorkListColumn.svelte:77-97`, `pm-web-app/src/lib/components/WorkListColumn.svelte:250-254`, `pm-web-app/src/lib/views/PlanView.svelte:2682-2688`, `pm-web-app/src/lib/views/EpicView.svelte:1001-1003`
- What the code does: `loadDetail()` runs when `projectId` changes and when `identityMarkChanges` counts up, and on nothing else. The column stays mounted while the operator moves between plans of one project. The comment at 250-254 speaks of "a live refresh that redraws a row's text or status", but no such refresh exists in the file.
- Expected: the rows, their state words and the `done/total` figure follow the runtime while the column is shown.
- Why: `doc/design/web-app/README.adoc:40` ("The screen is the state"); common.md "a stale view".
- Reachable: a plan page left open while a sibling plan starts, ends or changes state, or a new plan is staged: the column keeps the list of its first read.
- Status: new
- Old id: none
- Second look: reproduced. loadDetail() has two triggers only: `projectId` (77-84) and `identityMarkChanges` (90-97); the retry of the ErrorState is the third call, on a failed first read. No stream event of a plan or epic reaches it, and the column is not keyed, so it stays mounted with its first answer while the operator moves between plans of one project. State words, dots and `done/total` therefore stand still while the head beside the column follows the stream, including for the open plan's own row. The comment at 250-254 describes a live refresh the file does not have.
- Corrected by the second look: README.adoc:40 is worded for the onboarding; common.md:56 ("a stale view") is the criterion that holds. Lines are right.
- Cluster: C2

### WC-011 · major · The common-files dialog sends an empty or negative number with Save enabled, and the control dialogs draw raw inputs whose hints are not tied to them
- Area: Tokens and styles (area report 3b, claim 3b-5)
- Where: `WorkControlPanel` (pause, end, common-files and cancel-epic dialogs), `SourceList` (accept form in `StartView`)
- Evidence: `pm-web-app/src/lib/components/WorkControlPanel.svelte:1079-1085`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1128`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1134-1139`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1195`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1318`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1322`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1328`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1495-1502`, `pm-web-app/src/lib/components/SourceList.svelte:213-217`
- What the code does: seven raw `<input>` elements (radio, checkbox, text, number) in `WorkControlPanel` with a field style of their own (`--radius-sm`, `--color-bg-surface`, `min-height: 44px` at every width), and one unstyled `<input type="text">` in `SourceList`. Consequences in the code: the hint "Give a reason first." (1141-1143, 1330-1332) is not tied to its input by `aria-describedby`; the same sentence is also the input's `placeholder` (1138); the number input accepts an empty or negative value and Save is not disabled for it (1195, 1201-1209).
- Expected: every input is one of the field components, drawn from the control tokens.
- Why: `doc/design/web-app/components-fields.adoc:22` ("No view draws a raw `<input>`, `<textarea>` or `<select>`"); `doc/design/web-app/README.adoc:223-243` (control tokens); `doc/design/web-app/README.adoc:332` and `TextField.svelte:44-45` (placeholder is an example, never the hint); web-code.md "Forms: Submit disabled with its reason"; WCAG 1.3.1 for the unlinked hint.
- Reachable: plan head › Pause…, Cancel…/Abandon…; epic › common files, Cancel…; `/start` › a flagged or unscreened source › Use it anyway.
- Status: new
- Old id: none
- Second look: reproduced. the seven raw inputs are there as listed (1079 radio per point, 1128 checkbox, 1134 text, 1195 number, 1318 and 1322 radio, 1328 text) plus SourceList:213, with a field style of their own (`--radius-sm` against `--control-radius` = `--radius-md`, fixed 44 px against `--control-height`). components-fields.adoc:22 is AGREED and flat ("No view draws a raw `<input>` …"); the components exist (TextField, NumberField, RadioGroup, CheckField), and neither the design nor the ledger lists these dialogs as an exception or carries them in a staged plan. The effects are real: the placeholder at 1138 is the hint sentence, the hints at 1141-1143 and 1330-1332 are not tied to their inputs, and confirmOverlap (556-559) sends whatever the number input holds, also empty or negative, with Save enabled.
- Cluster: C2

### WC-012 · major · A failed read of a task's activity is shown as "No activity entries yet."
- Area: Svelte (area report 4c, claim 4c-1)
- Where: `PlanView.svelte`, task column; route `/plans/{id}/tasks/{task}` (AppRouter renders `PlanView` for routes `plan` and `task`)
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:1665-1671`, `pm-web-app/src/lib/views/PlanView.svelte:2653-2656`, `pm-web-app/src/lib/views/PlanView.svelte:949`
- What the code does: the catch of `loadTaskActivity` sets `taskActivity = null` and `activityReadFailed = true`; the template's `{:else}` branch for `taskActivity === null` prints `$t('plan.activity.empty')` ("No activity entries yet."). `activityReadFailed` is never read by the template, and there is no retry act; the read is only repeated on the next accepted plan read.
- Expected: a failed activity read says that it failed (and offers the read again), distinct from an empty feed.
- Why: `doc/design/web-app/plan-view-interaction.adoc:131-133` gives "No activity entries yet." to the situation "An open task has no activity entries" only; the same file's own Intent tab does it right ("A failed read is not 'refine wrote nothing'", `PlanView.svelte:711`). Severity scale of `common.md`: a person is misled.
- Reachable: open any task of a plan while `GET` of the task activity rejects (runtime error, network loss); the plan's own read has succeeded, so the column is drawn with the empty sentence.
- Status: new
- Old id: none
- Second look: reproduced. The catch of `loadTaskActivity` sets `taskActivity = null` and `activityReadFailed = true`; the template has only loading / `taskActivity` / `{:else}` with `plan.activity.empty`, and `activityReadFailed` is read by script only (1175), never by the template. The only retry is automatic, on the next accepted plan read (1172-1178); no act for the person. The design gives the sentence to "An open task has no activity entries" only and calls its three states "distinct on purpose"; it names no failure state, and no ledger decision or staged plan covers it. A test pins the behaviour (a throwing `getTaskActivity` expects "No activity entries yet."), so a repair must change that test.
- Cluster: C2

### WC-013 · major · Token breakdown: a failed read says "not reported yet", and the answer is not bound to the plan it was asked for
- Area: Svelte (area report 4c, claim 4c-3)
- Where: `PlanView.svelte`, head, _Tokens_ disclosure of an ended plan; route `/plans/{id}`
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:2092-2102`, `pm-web-app/src/lib/views/PlanView.svelte:2925-2928`, `pm-web-app/src/lib/views/PlanView.svelte:120-123`, `pm-web-app/src/lib/views/PlanView.svelte:913-925`
- What the code does: the catch of `toggleTokenBreakdown` sets both breakdowns to `[]`, and the template then prints `plan.view.tokens_detail_waiting` ("The breakdown by phase and role is not reported yet.") for a read that failed. The `await apiClient.getPlanCompletion(planId)` has no generation or plan-id guard (every other read of the file has one): after a switch to another plan the effect at 110 nulls the breakdowns, and the late answer of the previous plan writes them again, where `tokenBreakdown` falls back to them for the new plan.
- Expected: a failed read is named as a failure; an answer for a plan that is no longer shown is dropped.
- Why: `pm-dev-frontend:javascript` async rule (stale answers), and the file's own pattern (`request !== decisionRequest`, `gen !== processLoadGeneration`); `common.md`: a false statement on screen.
- Reachable: (a) ended plan, open the disclosure while `getPlanCompletion` rejects; (b) ended plan A, open the disclosure, switch to plan B in the work list column before the answer, open B's disclosure when B's process carries no `by_phase`/`by_role`. (b) is a narrow window; (a) needs only a failing read.
- Status: new
- Old id: none
- Second look: reproduced. Both halves hold. The catch sets both breakdowns to `[]`, and the template then prints `plan.view.tokens_detail_waiting` ("…is not reported yet.") for a failed read of an ended plan; a second click returns early at 2089-2093 only for running plans, so re-opening does retry, but nothing says it failed. After `await apiClient.getPlanCompletion(planId)` there is no plan or generation check; `PlanView` is not keyed in AppRouter, the effect at 110-131 nulls the breakdowns on an in-place plan change, and a late answer writes the earlier plan's figures back, which `tokenBreakdown` (913-925) uses for the new plan when its process resource carries no breakdown; `toggleTokenBreakdown` then returns early at 2081-2086 and shows them. No design text and no ledger entry covers either. The stale half needs a narrow sequence (plan change while the read is open, new plan without its own breakdown); the false sentence needs only a failed read.
- Cluster: C2

### WC-014 · major · Adopt sends the field's current text, not the pull request that was observed and accepted
- Area: Text sinks and script rules (area report 3a, claim 3a-1)
- Where: `PrAdoptPanel`, rendered by `GitSourceIntakeModal` (tab `pr`), which `routes/+layout.svelte` mounts
- Evidence: `pm-web-app/src/lib/components/PrAdoptPanel.svelte:32`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:70-78`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:89-94`
- What the code does: `canAdopt` depends only on `observation`, `blocked`, `flagged` and `accepted`. Nothing clears `observation` or `accepted` when the bound `reference` changes. `adopt()` posts `pr_url: reference.trim()` and, when the observed pull request was flagged and accepted, `screening_bypass_reason` with it.
- Expected: Adopt acts on the pull request the card shows, or the observation and its acceptance are dropped once the reference is edited.
- Why: `doc/design/shared/starting-work.adoc:123-126` (a pull request is checked and screened, and a flagged one is used only after the operator accepts it); pm-dev-frontend:javascript review spine (the act does not do what its state says).
- Reachable: git source dialogue, tab pull request: observe #A, change the field to #B without observing again, press Adopt. The card still shows #A; the request names #B, with A's acceptance as the bypass reason if A was flagged. Whether the runtime screens again on adopt was not checked; `PrAdoptPanel.test.ts` has no case for an edited reference.
- Status: new
- Old id: none
- Second look: reproduced. `observation` and `accepted` are cleared only inside `observe()` (:59-60); no reactive statement depends on `reference` except `observeReason`, and the field stays editable after an observation. `canAdopt` (:32) ignores `reference`, and `adopt()` posts `pr_url: reference.trim()` (:76) with `screening_bypass_reason` when the observed pull request was flagged and accepted (:77). So the card can show one pull request while Adopt sends another that was never observed, with an acceptance given for the first. No listed test edits the field after an observation. Not raised to blocker: it needs an edit after observing, and whether the runtime checks the adopted pull request again cannot be read in this repository.
- Corrected by the second look: the pull-request rules are starting-work.adoc:119-126 (the section starts at :119; "flagged … use it anyway" is :126), not :123-126.
- Cluster: C3

### WC-015 · major · The decomposition page listens for two event names the runtime cannot send
- Area: Svelte (area report 4a, claim 4a-1)
- Where: `EpicDecompositionView`, rendered by `AppRouter` for route `decomposition` (`/epics/{id}/decomposition`)
- Evidence: `pm-web-app/src/lib/views/EpicDecompositionView.svelte:64-70`, `pm-api/src/main/java/de/planmarshall/api/event/EventName.java:257`, `pm-web-app/src/lib/views/epicEvents.ts:24`, `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:702-703`
- What the code does: it reloads only on `'epic.decomposition_updated'` and `'epic.launchable'`. The closed catalogue has `epic.decomposition_changed` only; `epic.launchable` is a `ReportKind`, not an event. Only the mock runtime emits the two names, so the view's tests pass.
- Expected: the view reloads on the catalogue's event, as `epicEvents.ts` and `intentEvents.ts` do.
- Why: `decisionEvents.ts:4-5` and `epicEvents.ts:9-10` state that every name must be a member of `pm-api`'s closed `EventName` catalogue; this view has its names inline and escapes that test.
- Reachable: open `/epics/{id}/decomposition` against the real runtime and change the cut from another client, or close a read-back (`discardReadBack`, line 331-333, keeps the old `cut` although the hint says the change is already on the server). The page then shows the old cut until a reload.
- Note: Already carried by the staged PLAN-40 ("event names and payloads follow the catalogue"); it is listed in C3 for its files only and is not work for the plan of C3.
- Status: new
- Old id: none
- Second look: reproduced. The view reloads only on `epic.decomposition_updated` and `epic.launchable`, both inline strings. Neither is in the closed `EventName` catalogue, which has `epic.decomposition_changed`; `epic.launchable` exists only as a `ReportKind`. Only the mock sends the two names, and the view's tests deliver them by hand, so against a runtime that follows the catalogue the page never reloads on a changed draft. The staged PLAN-40 already carries exactly this (Deliverable text at :30: "`EpicDecompositionView.svelte` follows two of them and follows `epic.decomposition_changed` instead"; the same file is also under `ui-improvements-3/plans/`), so it needs no new plan, but the code at this commit is still wrong.
- Cluster: C3

### WC-016 · major · The decomposition's read-back changes to another plan when another _Edit_ is pressed
- Area: Svelte (area report 4a, claim 4a-4)
- Where: `EpicDecompositionView`, route `decomposition`
- Evidence: `pm-web-app/src/lib/views/EpicDecompositionView.svelte:365-375`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:271-277`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:512-520`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:529-531`
- What the code does: `readBackPlan` derives from the live `instructPlanId`, which `openInstruct` overwrites. While a read-back stands, the _Edit_ buttons are enabled (`disabled={busy}` only), so pressing _Edit_ on plan B retitles the read-back to plan B and shows "none" as its change, also after the dialog is closed again.
- Expected: a read-back names the plan its instruction changed until it is accepted or closed.
- Why: state read once it was answered must be captured with the answer, not derived from a field another act writes (svelte-core-bestpractices, `$derived`: the dependency is the wrong one); a false statement on the page.
- Reachable: instruct plan A, wait for the read-back, press _Edit_ on plan B, close the dialog.
- Status: new
- Old id: none
- Second look: reproduced. `readBackPlan` derives from the live `instructPlanId`, and `readBack` stores only `{ before, after }`, not the plan. The read-back is drawn in the page, not in a dialog, and the _Edit_ buttons are disabled by `busy` only, which is false once the instruct answer has arrived. Pressing _Edit_ on plan B sets `instructPlanId = B`: the heading becomes "B: old against new" and, since B is unchanged, the rows are empty and "none" is shown. Closing the dialog (`onClose` and _Discard_ set only `instructOpen = false`) leaves `instructPlanId` at B, so the false read-back stays. _Add a plan_ and _Draft again_ (`openInstruct(null, …)`, not disabled at all) also switch it, to the `changedPlan` diff. No test covers a second _Edit_ while a read-back stands.
- Cluster: C3

### WC-017 · major · Ended work: the pagination disappears when the filter matches nothing on the page
- Area: Platform (area report 4b, claim 4b-1)
- Where: `OverviewView`, route `/overview?project={id}&mode=ended`
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1351-1482`
- What the code does: `{#if filteredEndedItems.length === 0}` renders only the `common.filter.empty` line; the table and the `ended-pagination` block (1462-1481) both sit in its `{:else}`. With a query that matches nothing on the loaded page, Newer and Older are not rendered.
- Expected: the empty state replaces the rows only, and the pagination stays.
- Why: `doc/design/web-app/view-density-and-filtering.adoc:70` ("A view with no match shows its own empty state …; pagination chrome stays visible."), status FINAL.
- Reachable: Ended work of a project with more than one page; type a filter that matches nothing on the current page. Only `Alt+PageUp/PageDown` (registered at 974-1002) still pages.
- Status: new
- Old id: none
- Second look: reproduced. The `ended-pagination` block (1462-1481) sits inside the `{:else}` of `{#if filteredEndedItems.length === 0}` (1351), so a query that matches nothing on the loaded page removes Newer and Older together with the table. The design line 70 says literally "pagination chrome stays visible", status FINAL, and line 53 makes the filter "loaded data only", so paging on with the query kept is exactly the task. One thing the claim missed: `Alt+PageUp`/`Alt+PageDown` (975-1001) still page, because their `when` does not look at the filter; that is a keyboard-only way, a pointer or touch user has to clear the query first. No decision or staged plan carries it; the existing test asserts only the empty line.
- Cluster: C3

### WC-018 · major · By epic: the filter's count says "No matches" while plans without an epic are listed
- Area: Accessibility in markup (area report 4b, claim 4b-2)
- Where: `OverviewView`, route `/overview?project={id}&group=epic`
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1685`, `pm-web-app/src/lib/views/OverviewView.svelte:1710`, `pm-web-app/src/lib/views/OverviewView.svelte:1782-1790`
- What the code does: `resultCount={viewMode === 'plan' ? filteredPlans.length : filteredEpics.length}`. In epic mode the list also draws the matching plans of the group "without epic" (1782-1790), but the count is the epics only. A query that matches only a plan without an epic gives `resultCount` 0, which `FilterInput` writes as `common.filter.results` ("No matches") into its `aria-live` region, above a visible row.
- Expected: the count is the number of items the filter leaves visible.
- Why: `doc/design/web-app/view-density-and-filtering.adoc:41` ("the view owns its items, its matches and its result count") and `:67`; WCAG 4.1.3 (a status message that is false).
- Reachable: a project with an epic and a plan outside every epic, view By epic, a query that matches only that plan.
- Note: Related, not the same: WR2-065 of the second UI review.
- Status: new
- Old id: none
- Second look: reproduced. In epic mode `resultCount` is `filteredEpics.length` only, while the list also renders every `filteredPlans` entry that belongs to no matching epic. An epic's haystack holds only its own child plans (185-191), so a query that matches only a plan without an epic gives 0 epics and 1 plan: the branch at 1710 is false, the row is drawn under "without epic", and `FilterInput` writes `common.filter.results` with count 0 ("No matches") into its `aria-live` region above it. That is a false status message against lines 41/67 (the view owns its matches and its count; line 144 binds a view to the result-count behaviour). WR2-065 (minor, second UI review) is a different defect on the same control (count shown with an empty query; it notes "1 match" above one epic and three plans) and is not staged in any plan.
- Cluster: C3

### WC-019 · major · The epic's plan rows never show the staged plan's detail or the files in common, yet the filter matches on them
- Area: Svelte (area report 4b, claim 4b-5)
- Where: `EpicView`, snippet `plans`, tab Plans of `/epics/{id}`
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:405-409`, `pm-web-app/src/lib/views/EpicView.svelte:1384-1438`
- What the code does: `row.objective`, `deliverables`, `surface`, `dependencies` and `overlap_files` go into the filter haystack (405-409) and are rendered nowhere in the row (1384-1438). `overlap_files` is used in no other production file of `pm-web-app/src` except `api/client.ts`. A row can therefore match a query with no visible reason, and every row's one act is `openPlan`.
- Expected: a staged row opens to its objective, deliverables, surface and dependencies, and a row waiting for an overlap names the files in common.
- Why: `doc/design/shared/epic-view.adoc:51` ("A staged plan opens to its objective, deliverables, surface, and dependencies"), `:79` ("the row's detail in the web app names the files in common"); `view-density-and-filtering.adoc:99` (the fields a view renders take part). No entry for it was found in `doc/ImplementationWatch.adoc` or `doc/implementation-watch/`.
- Reachable: an epic with a staged plan whose `wait_reason` is `overlap`; filter by a file name of `overlap_files`.
- Status: new
- Old id: none
- Second look: reproduced. The row renders title, plan id chip, wait sentence with its time, pull request and status only; `objective`, `deliverables`, `surface`, `dependencies` and `overlap_files` of `EpicWorkRow` are read in the haystack (405-409) and nowhere else in production code (`overlap_files` only in client.ts:928 and EpicView:409). The overlap wait names the other plan (`epic.views.wait.overlap`) but never the files, and every row's single act is `openPlanView`, also for a staged row, although epic-view.adoc:51 separates "A staged plan opens to its objective, deliverables, surface, and dependencies" from "a plan that exists opens its plan view" and :79 puts the files in common into "the row's detail in the web app". So served facts the operator needs to judge a staged or overlap-waiting plan are shown nowhere, and the filter matches on text nobody can see (against :99, "every field a view can render"). Nothing in the design, the implementation watch or the ledger marks it as planned or wanted.
- Corrected by the second look: the row template is `pm-web-app/src/lib/views/EpicView.svelte:1379-1438` inside the workstream block 1361-1442 (the cited 1384-1438 is within it); `row.change` (:404) is likewise in the haystack and not rendered.
- Cluster: C3

### WC-020 · major · After the decomposition is agreed the line always says the manual case and names the epic as "the plans"
- Area: Text sinks and script rules (area report 4f, claim 4f-5)
- Where: `StartView`, step `decomposition`, routes `/projects/{id}/start` and `/entries/{id}` of an epic
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:1190-1201`, `pm-web-app/src/lib/views/StartView.svelte:1515-1525`
- What the code does: `commitDecomposition` discards the answer of `apiClient.commitDecomposition` (it carries `launchable_plan_count`), and the committed panel renders `start.decomposition.then` with the literals `mode: 'manual'`, `running: 0` and `plans: createdTitle` (the epic's title). The catalogue text for `manual` is "can start now: {plans}; it starts none by itself" (`pm-api/src/main/resources/messages/start.en.properties:120`). An epic with automatic start on (`ready.epic_auto_start`) reads the same sentence.
- Expected: the line names the plans that started or can start, by the epic's mode.
- Why: `doc/design/shared/starting-work.adoc:227` (automatic: `started: relay-reconnect-backoff (1 of 1 at once)`; manual: `can start now: relay-reconnect-backoff, relay-cursor-order; it starts none by itself`).
- Reachable: start an epic -> started step -> Decomposition (`started-decompose`, line 1495-1502) -> Agree.
- Status: new
- Old id: none
- Second look: reproduced. `commitDecomposition` awaits the call and drops its `DecompositionCommitResult`. The committed panel renders `start.decomposition.then` with the literals `mode: 'manual'` and `running: 0`, and `plans: createdTitle`, which is the epic's title, not a plan. With automatic start on, the sentence "it starts none by itself" is false; with manual start it names the epic where the design names the plans that can start. The design at :227 prescribes both sentences by the epic's mode. No decision or staged plan in `.plan/orchestrator/` covers it.
- Cluster: C3

### WC-021 · major · Confirming own words and "none fits" can be sent twice, and the own answer is then told as answered elsewhere
- Area: Text sinks and script rules (area report 4a, claim 4a-3)
- Where: `DecisionView`, routes `decisions`/`decision` and in place from `PlanView.svelte:3159`
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:2506-2514`, `pm-web-app/src/lib/views/DecisionView.svelte:1485-1487`, `pm-web-app/src/lib/views/DecisionView.svelte:975-981`, `pm-web-app/src/lib/views/DecisionView.svelte:1573-1575`, `pm-web-app/src/lib/views/DecisionView.svelte:1352-1354`, `pm-web-app/src/lib/views/DecisionView.svelte:2606-2609`
- What the code does: the read-back's _Confirm_ is disabled by `answersHeld(dec)` only, not while its own request runs. A second click sets a new request id in `ownRequests`, so the `decision.answered` of the first request no longer matches and `isOwnAnswer` returns false: the neutral "answered elsewhere" line stands for the person's own answer. `submitWithdraw` sets `isSubmitting[decisionKey]`, but `isSubmittingDecision` looks only at the part keys, so neither _None fits_ nor _Decide_ nor Enter is held while a withdraw runs.
- Expected: an act that is in flight cannot be started a second time, and the own answer is told as the own answer.
- Why: pattern that produces a reachable defect; the design's outcome rule (`doc/design/shared/decisions.adoc`, outcomes) tells own answers and answers from elsewhere apart.
- Reachable: a single-part decision with own words: read back, then press _Confirm_ twice before the first answer returns.
- Status: new
- Old id: none
- Second look: reproduced. The read-back's _Confirm_ is disabled by `answersHeld(dec)` alone, and `submitOwnWordsAnswer` has no early return while `isSubmitting[key]` is set. A second click therefore posts a second answer and overwrites `ownRequests` for the decision with the new id. `isOwnAnswer` then compares the first request's `decision.answered` id with the second id and returns false, so the neutral "answered elsewhere" line is shown for the person's own answer. `submitWithdraw` sets `isSubmitting[decisionKey]`, while `isSubmittingDecision` reads only the part keys `${decisionKey}:${part}`, so _None fits_, _Decide_ and the Enter paths (:1926, :1950, :1990) stay open while a withdraw runs. It needs a second click inside one request's round trip, so it sits at the low end of major: the scale's "pattern that will produce one".
- Cluster: C4

### WC-022 · major · The network listener modal says "closed" when the state was not read
- Area: Text sinks and script rules (area report 2b, claim 2b-1)
- Where: `LanListenerModal`, opened from `SettingsView` (`/settings?tab=access`, `pm-web-app/src/lib/views/SettingsView.svelte:1475`, `:1729-1731`)
- Evidence: `pm-web-app/src/lib/components/LanListenerModal.svelte:34-41`, `pm-web-app/src/lib/components/LanListenerModal.svelte:65-69`
- What the code does: `status` starts as `null` and a failed read sets it to `null` again; the state line is `status?.lan_enabled ? state_on : state_off`, so both "still reading" and "read failed" draw `Network access: closed` (`entry.lan.state_off`). There is no error and no retry for the failed read.
- Expected: an unread or unreadable state is said as unknown, never as on or off.
- Why: `doc/design/shared/paired-devices.adoc:58` ("When the status cannot be read … the line says `Network listener: unknown` and offers no act: an unknown state is never drawn as `on`"); `common.md` blocker/major scale, a false statement.
- Reachable: Settings, tab Access, open the listener dialogue while `getConnectionStatus` fails or has not answered yet.
- Status: new
- Old id: none
- Second look: reproduced. `status` is `null` before the read answers and after a failed read (the `catch` at :38-40 sets it to `null` again), and :67 then draws `Network access: closed`. There is no unknown text (the `entry.lan.*` keys have only `state_on` and `state_off`), no error and no retry. The settings line beside it does it right for the same case (`devices.list.listener_unknown`, SettingsView.svelte:1468), so the modal can say "closed" while the list says "unknown". No test covers a rejected `getConnectionStatus`.
- Corrected by the second look: paired-devices.adoc:58 speaks of the list's line and says an unknown state is never drawn as `on`; the modal draws it as off, so the rule fits by its first half ("the line says unknown") and by the false-statement scale, not by its wording on `on`.
- Cluster: C5

### WC-023 · major · The cleanup states a next check, a reminder date and a number of days that are literals of the source
- Area: Text sinks and script rules (area report 4a, claim 4a-2)
- Where: `CleanupView`, route `cleanup` (`/system/cleanup`)
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:537`, `pm-web-app/src/lib/views/CleanupView.svelte:312`, `pm-web-app/src/lib/views/CleanupView.svelte:679`, `pm-web-app/src/lib/api/client.ts:1746-1763`
- What the code does: `$t('system.cleanup.none', { time: 'tomorrow 03:00' })`, `$t('system.cleanup.reminded', { date: 'in 3 days' })` and `$t('system.cleanup.action.remind', { days: 3 })`. `CleanupJob.durations.remind_days` is read by nobody in the view. In German the sentences carry the English words.
- Expected: the time of the next check and the reminder's days come from the runtime's answer, in the language of the interface.
- Why: `doc/design/shared/cleanup.adoc:154` ("The button names the setting's days"), `:243` (the resource carries "none with the time of the next check"); `:172` gives `tomorrow 03:00` as an example, and the code copied the example. It is a false statement whenever the setting is not 3 or the check is not at 03:00 tomorrow.
- Reachable: `/system/cleanup` with no job open (line 537), or with a job and `cleanup.remind_after_days` other than 3 (line 679, then 312 after the click).
- Status: new
- Old id: none
- Second look: reproduced. All three arguments are source literals: `{ time: 'tomorrow 03:00' }`, `{ date: 'in 3 days' }`, `{ days: 3 }`. `durations.remind_days` is normalised in the client but read by no view (grep over `pm-web-app/src`). The reminder interval is a setting the operator can change in SettingsView, so the button and the success line state a wrong number whenever it is not 3. The German pack yields "Die nächste Prüfung ist tomorrow 03:00." and "… kommen in 3 days wieder." The design at :154 says the button names the setting's days and at :243 that the resource carries the time of the next check; :172 is the example text the code copied. No ledger decision or staged plan covers it.
- Cluster: C5

### WC-024 · major · Focus falls to the page when the cleanup preview opens or closes and when a decision is left
- Area: Accessibility in markup (area report 4a, claim 4a-5)
- Where: `CleanupView` (`/system/cleanup`), `DecisionView` (`/decisions/{id}`)
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:126-135`, `pm-web-app/src/lib/views/CleanupView.svelte:577-602`, `pm-web-app/src/lib/views/DecisionView.svelte:1867-1879`, `pm-web-app/src/lib/views/DecisionView.svelte:1676-1679`, `pm-web-app/src/lib/templates/TriagePage.svelte:196-206`
- What the code does: `openPreview` replaces the details section, which holds the pressed _Open_ button, by the preview; `closePreview` removes the _Back_ button. Neither moves the focus. In `DecisionView`, `selectDecision(null)` returns before the code that focuses a heading, so _Later_, the last answered decision and the not-found _Back_ remove the column that holds the focus; `TriagePage` moves focus only for a peek and for the chat's takeover.
- Expected: the focus goes to the heading of what is now shown, or back to the control that opened it.
- Why: WCAG 2.4.3 Focus Order; `doc/design/web-app/navigation.adoc:266` ("The focus never falls to the page").
- Reachable: keyboard: Enter on an item's _Open_ in the cleanup, then _Back_; in Decisions, _Later_ on an open decision. Judged by reading; no test asserts the focus there (`DecisionView.test.ts:3428-3443` checks only that the detail is gone).
- Status: new
- Old id: none
- Second look: reproduced. In `CleanupView` the `{#if previewItem}` branch replaces the details section that holds the pressed _Open_ button, and `closePreview` removes the card that holds _Back_; the file contains no focus call, so focus drops to `body` both ways. In `DecisionView`, `selectDecision(null, …)` returns at the `id === null` branch before the `tick().then(heading.focus())`, so _Later_ (`closeDetail`), the last decision answered (`removeDecision` with no successor) and the not-found Back remove the object column that holds the focus. `TriagePage` refocuses on a chain change only when `peek !== null` (:197), and otherwise only for the chat's takeover. `navigation.adoc:266` fits the decision case literally (a column that holds the focus leaves). For the cleanup card, which is not a column, the criterion is WCAG 2.4.3 alone.
- Corrected by the second look: DecisionView.svelte:1867-1879 → the function is 1859-1897; the early return is 1868-1881 and the heading focus 1893-1896.
- Cluster: C5

### WC-025 · major · An item of the cleanup does not open as the design says: no column, no address, three facts
- Area: Platform (area report 4a, claim 4a-6)
- Where: `CleanupView`, `/system/cleanup`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:126-135`, `pm-web-app/src/lib/views/CleanupView.svelte:219-239`, `pm-web-app/src/lib/views/CleanupView.svelte:577-601`, `pm-web-app/src/lib/stores/runtime.ts:176`
- What the code does: _Open_ sets `cleanupPreviewItemId` in the store and draws a card with "ended", "detail" and "size" in place of the details. Nothing is written to the address, so the browser's Back leaves the cleanup and a reload loses the preview.
- Expected: a plan or an epic opens read-only as ended work, as a column beside the job at `?open=plan:{id}`, and _Back to the job_ is the history's back.
- Why: `doc/design/shared/cleanup.adoc:139`, `doc/design/web-app/README.adoc:488`.
- Reachable: `/system/cleanup` with a job, _Open_ on a plan, then the browser's Back.
- Status: new
- Old id: none
- Second look: reproduced. _Open_ sets only `previewItemId` and `cleanupPreviewItemId` in the store and draws a card with at most three facts ("ended", "detail", "size") in place of the details list. No address is written, so the browser's Back leaves the cleanup and a reload loses the preview. The design asks for the plan or epic to open read-only as ended work, as a column beside the job at `?open=plan:{id}`, with _Back to the job_ as the history's back; `navigation.adoc:51` and `:207` name the cleanup as one of the three in-place cases with `/system/cleanup?open=plan:fix-relay` as the example. The design does not mark it as planned or "not used yet", and I found no ledger decision or staged plan for it (grep over both epics' `epic.md` and `plans/`). The operator decides an irreversible delete without being able to see the plan from the job.
- Cluster: C5

### WC-026 · major · A failed read of the machine settings is shown as "No aspect is recorded yet", with no retry
- Area: Svelte (area report 4e, claim 4e-1)
- Where: SettingsView, tabs Setup, Credentials, Consents and Retention; `/settings` via `pm-web-app/src/lib/views/AppRouter.svelte:56`
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:654-659`, `pm-web-app/src/lib/views/SettingsView.svelte:1217-1220`, `pm-web-app/src/lib/views/SettingsView.svelte:1512-1515`, `pm-web-app/src/lib/views/SettingsView.svelte:1595-1598`, `pm-web-app/src/lib/views/SettingsView.svelte:1656-1659`, `pm-web-app/src/lib/stores/runtime.ts:2500-2513`
- What the code does: `loadMachineSettings()` catches every failure and returns `null`; `loadSettings` then leaves `settings` empty, and each of the four panels renders `{:else if !settings} <p class="empty-text">{$t('web.settings.aspects.empty')}</p>` (English: "No aspect is recorded yet."). There is no error branch and no retry, while the devices and the workflow units of the same view have `ErrorState` with Retry (`:1306-1313`, `:1385-1392`).
- Expected: a failed read says that it failed and offers the retry, as the two other reads of the view do.
- Why: common.md, Severities ("a false statement that leads to a wrong act"); the view's own pattern at `SettingsView.svelte:1385-1392`.
- Reachable: open `/settings` while `GET` of the machine settings fails (timeout, 5xx, offline); every settings tab but Access and This browser then states that nothing is recorded.
- Status: still open
- Old id: WR2-021
- Second look: reproduced. `loadMachineSettings` returns `null` for every failure, `loadSettings` has no error state, and all four panels print `web.settings.aspects.empty` when `settings` (`$runtimeStore.machineSettings`) is empty; the devices and the workflow units of the same view use `ErrorState` with Retry. This is WR2-021 of the second UI review (major, reproduced twice, cluster 2), still in the code and in no staged plan. One addition: when the store already holds a record from an earlier read, a failed read leaves the old record on screen without a word, so the false "No aspect" sentence needs a first read that fails.
- Cluster: C5

### WC-027 · major · Withdrawing a remembered consent runs on one click, without the agreed "Keep it / Withdraw" step
- Area: Platform (area report 4e, claim 4e-2)
- Where: SettingsView, tab Consents (`/settings?tab=consents`)
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:1622-1628`, `pm-web-app/src/lib/views/SettingsView.svelte:1031-1053`, `doc/design/shared/consents.adoc:207`
- What the code does: the row button calls `withdraw(consent)`, which calls `withdrawConsent(consent.kind, readRevision)` at once. The texts `common.consent.withdraw.title`, `.asked_again`, `.keep`, `.action` exist in `pm-api/src/main/resources/messages/common.en.properties:210-213` and are used nowhere in `pm-web-app/src`.
- Expected: _Withdraw_ opens the confirmation that names the consent and where it is asked again, with _Keep it_ and _Withdraw_.
- Why: `doc/design/shared/consents.adoc:207` ("*Withdraw* opens `settings.withdraw`: the consent by its title, and where it will be asked again …, with _Keep it_ (`keep`, back to the list) and _Withdraw_"); the same line says a consent is never given back in this list, so the act cannot be undone there.
- Reachable: `/settings?tab=consents` with one remembered consent, one click on _Withdraw_.
- Status: new
- Old id: none
- Second look: reproduced. The row button calls `withdraw(consent)`, which sends `withdrawConsent` at once; no confirmation exists and the four `common.consent.withdraw.*` texts are used nowhere in the web app. Both design documents ask for it (consents.adoc:207 and, for the web app in particular, machine-settings.adoc:185 "opens `settings.withdraw` in place … *Keep it* or *Withdraw*"). Both are `AGREED`, but machine-settings.adoc:15 gives the reason for that status as the speech part not proven against a daemon, not this step; no ledger decision and no plan carries it. A speech consent withdrawn this way takes its method out of use at once (machine-settings.adoc:112), and the list cannot give it back. The test at scenarios.test.ts:134-148 pins the single click.
- Corrected by the second look: the stronger rule for the web app is `doc/design/web-app/machine-settings.adoc:185`; cite it beside consents.adoc:207
- Cluster: C5

### WC-028 · major · After "Withdraw the upgrade" the System view offers no runtime act until it is left
- Area: Svelte (area report 4f, claim 4f-1)
- Where: `SystemView`, route `/system` (`AppRouter.svelte:57-58`)
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:374`, `pm-web-app/src/lib/views/SystemView.svelte:413-424`, `pm-web-app/src/lib/views/SystemView.svelte:758`, `pm-web-app/src/lib/views/SystemView.svelte:843-848`, `pm-web-app/src/lib/views/SystemView.svelte:959-963`
- What the code does: a successful withdraw sets `upgradePhase = 'withdrawn'`. `runtimeState` is `'upgrading'` for every phase other than `idle`, so `showRuntimeActs` is false and the runtime card's `ActionBar` is not rendered; the "upgrade available" panel also needs `upgradePhase === 'idle'`. The `withdrawn` branch renders only a notice with no control. Nothing in the view sets the phase back to `idle` from `withdrawn` (`dismissUpgrade` is offered only in the `failed` panel); only a later `runtime.upgrading`/`upgraded`/`upgrade_failed` event changes it.
- Expected: after a withdrawn upgrade the view is the running runtime's view again, with Stop, Restart, Upgrade and Check now.
- Why: `doc/design/shared/system.adoc:317` ("it leaves 0.9.1 running as it was"); the acts of the running state are the design's `runtime.actions`. The test `pm-web-app/src/lib/views/SystemView.test.ts:647-665` stops at the notice and does not check the acts.
- Reachable: `/system` with a newer version -> Upgrade… -> confirm -> Withdraw the upgrade (offered while step < install, line 831). The acts stay away until the view is unmounted (another route and back).
- Status: new
- Old id: none
- Second look: reproduced. A successful withdraw sets `upgradePhase = 'withdrawn'` and nothing sets it back: `idle` is written only by `dismissUpgrade` (offered in the `failed` panel alone) and by the consent dialog's close. The event catalogue has no event for a withdrawn upgrade, so the view waits for a later `runtime.upgrading`/`upgraded`/`upgrade_failed`. Meanwhile `runtimeState` is `'upgrading'`, the runtime card's `ActionBar` is not rendered and the "upgrade available" panel is hidden; the `withdrawn` branch is a notice without a control. The design says the withdraw leaves the runtime "running as it was"; the test stops at the notice.
- Cluster: C5

### WC-029 · major · The runtime card says "newer version not checked" whenever no newer version is known, also right after a check
- Area: Svelte (area report 4f, claim 4f-2)
- Where: `SystemView`, runtime card, route `/system`
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:980-1002`, `pm-web-app/src/lib/views/SystemView.svelte:484-496`, `pm-web-app/src/lib/api/client.ts:1637`
- What the code does: the `{:else}` of `upgrade_available_version` always renders `system.runtime.not_checked` ("newer version not checked"). The snapshot carries `upgrade_checked_at` and the catalogue has `system.runtime.checked_at=checked {time}` (`pm-api/src/main/resources/messages/system.en.properties:8`), but no file below `pm-web-app/src` reads either. After Check now succeeds the view shows "Update check completed." above a row that says the version was not checked.
- Expected: where a check ran, the row says when it last checked; "not checked" only where none ran.
- Why: `doc/design/shared/system.adoc:274` ("the view says when it last checked (`checked today 09:00`)") and `:275` (`newer version not checked` is the state after _Not now_).
- Reachable: `/system`, runtime up to date -> Check now (primary act of state `running`, `pm-web-app/src/lib/actions/byState.ts:602-608`).
- Status: new
- Old id: none
- Second look: reproduced. The `{:else}` of `upgrade_available_version` always renders `system.runtime.not_checked`. The client normalises `upgrade_checked_at` (also from `newer_version_checked_at`), but no view reads it, and `system.runtime.checked_at` has no caller. After a successful Check now that finds nothing newer, "Update check completed." stands above "newer version not checked", which is false. The design keeps `newer version not checked` for the state after "Not now" (:275) and wants the time of the last check otherwise (:274). No staged plan or ledger decision covers it.
- Cluster: C5

### WC-030 · major · A snapshot read that fails while figures are shown is silent, and the old figures stand under the new window or project
- Area: Svelte (area report 4f, claim 4f-3)
- Where: `SystemView`, route `/system`
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:171-189`, `pm-web-app/src/lib/views/SystemView.svelte:191-201`, `pm-web-app/src/lib/views/SystemView.svelte:891-904`, `pm-web-app/src/lib/views/SystemView.svelte:1234-1238`
- What the code does: `handleWindowChange`/`handleProjectChange` set the selection first, then read. The loading branch needs `isLoading && !snapshot` and the error branch `loadError !== null && !snapshot`, so with a snapshot on screen neither a spinner nor an error is rendered. The models card labels its figures from `selectedWindow`, so a failed read (timeout, 5xx) leaves the previous window's figures under the new window's name. The refresh button behaves the same. `announce={snapshot !== null}` at line 902 is always false inside its branch.
- Expected: a failed read with figures on screen says so and does not present old figures as the newly selected window or project.
- Why: `doc/design/web-app/README.adoc:44` ("Every check reports back"); `common.md` severity `major` (a person is misled). Only `network_offline` reaches the frame (line 183-185).
- Reachable: `/system` loaded, then the window control, the project filter or Refresh while the read fails.
- Status: new
- Old id: none
- Second look: reproduced. `loadError` and `isLoading` are rendered only in branches that require `!snapshot`, so a failed read with a snapshot on screen shows no spinner and no error. `selectedWindow`/`selectedProject` are set before the read, and the models card labels its figures from `selectedWindow` (:1236), so after a failed read the old window's figures stand under the new window's name; the refresh button fails silently the same way. Only `network_offline` reaches the frame. `announce={snapshot !== null}` at :902 is always false in its branch.
- Corrected by the second look: the cited rule README.adoc:44 ("Every check reports back") is about check lines, not data reads, and carries the claim only loosely. The stronger anchor is doc/design/web-app/brand-mark-mascot-places.adoc:221-307, where a failed reload of Decisions, Plan, Projects, Reports, Epic and Running work "Stands above data that is still shown"; System is listed only with its first-load `ErrorState` (:107-108). The severity rests on the scale's "a person is misled".
- Cluster: C5

### WC-031 · major · Snapshot reads carry no order: an older read can overwrite a newer one
- Area: Svelte (area report 4f, claim 4f-4)
- Where: `SystemView.loadSnapshot`, route `/system`
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:171-178`, `pm-web-app/src/lib/views/SystemView.svelte:144-157`, `pm-web-app/src/lib/views/SystemView.svelte:224-232`
- What the code does: every caller starts `getSystemSnapshot(selectedWindow, selectedProject)` and the answer is assigned to `snapshot` unconditionally (only `isMounted` is checked). Two window clicks, the project-list correction at mount (`handleProjectChange('')` beside `loadSnapshot(true)`), and every `system.metrics` event run reads in parallel with different arguments; whichever answers last wins, whatever was asked last.
- Expected: only the answer to the newest request for the current selection is shown.
- Why: the pattern the same area already uses elsewhere (`pm-web-app/src/lib/views/StartView.svelte:645-663` `entryReadSeq`, `pm-web-app/src/lib/chat/store.ts:553-559` `readSeq`); `common.md` `major` (a pattern that will produce a defect). Second-look note: it repairs itself with the next `system.metrics` event, if one comes.
- Reachable: `/system`, two quick changes of window or project, or a stored project filter that is no longer enrolled (two reads at mount).
- Status: new
- Old id: none
- Second look: reproduced. `loadSnapshot` reads `selectedWindow`/`selectedProject` at call time and assigns the answer to `snapshot` whenever the view is mounted; there is no sequence number, no abort and no comparison with the current selection. Reads run in parallel from the window and project controls, the refresh button, Check now, `system.metrics`, `runtime.draining`, `runtime.drain_withdrawn`, `runtime.upgraded`, and at mount (`loadSnapshot(true)` with a restored project filter, then `handleProjectChange('')` when the project list answers). An older answer that arrives last is shown under the newer selection's label. A wrong display needs answers out of order, so it is the scale's "pattern that will produce a defect" and not a demonstrated one; it repairs itself with the next read. No design rule demands ordering for this view (process-designer.adoc:124 states "the last request wins" for the designer only); the basis is the scale plus the app's own pattern in StartView.
- Corrected by the second look: the range `:224-232` is `:224-231` for the `system.metrics`/drain branch; `runtime.upgraded` (:243) and Check now (:488) start unordered reads too.
- Cluster: C5

### WC-032 · major · A pairing that fails for any reason but offline or unauthorised says the code is used up, also in a browser without site data, which is refused before the code is sent
- Area: Text sinks and script rules (area report 6a, claim 6a-1)
- Where: `ApiClient.pair` and the secret accessors; reached from `/pair` (`PairingView` → `pairBrowser`, `lib/stores/runtime.ts:1913`)
- Evidence: `pm-web-app/src/lib/api/client.ts:3560-3565`, `pm-web-app/src/lib/api/client.ts:3536-3538`, `pm-web-app/src/lib/api/client.ts:3590-3592`, `pm-web-app/src/lib/views/PairingView.svelte:69-78`, `doc/design/web-app/entry.adoc:104-105`
- What the code does: with no `localStorage`, `pair` throws `new Error('storage_unavailable: this browser does not keep site data')` before sending the code, and the secret is only ever read from storage. `pairingErrorText` maps every message other than `network_offline` and `unauthorized` to `web.pair.page.invalid` ("A code works once. Get a fresh one in a terminal of the machine."). The same text appears for a `timeout`, and for a `setItem` that throws at 3590 after the code was spent.
- Expected: a browser whose storage cannot be read is paired for the visit, as the design's row for it assumes, or is told that storage is the cause.
- Why: `doc/design/web-app/entry.adoc:104-105` ("A browser whose storage cannot be read | The first call after each pairing; …") describes pairing as working there. The shown text is a false statement that sends the operator for a new code, which fails the same way.
- Reachable: Safari with "Block all cookies", or a sandboxed frame, where `browserStorage()` returns `undefined` (`lib/utils/storage.ts:12-18`); open `/pair#code=…` or type a code.
- Note: Whether such a browser should pair at all is question 4; the false sentence stands whatever the answer.
- Status: new
- Old id: none
- Second look: reproduced. `browserStorage()` returns `undefined` when the `localStorage` getter throws (site data blocked); `pair` then throws `storage_unavailable…` before sending the code, and the secret has no place but storage. `pairingErrorText` knows only `network_offline` and `unauthorized`, so this failure, a `timeout`, and a `setItem` that throws after the code was redeemed all show "A code works once. Get a fresh one in a terminal of the machine." A fresh code fails the same way. The design's row at entry.adoc:104-105 gives such a browser "the first call after each pairing", so pairing is expected to work there. The refusal is the implementer's choice (comment at :3561-3563, test at client.test.ts:3311); the archived ledger says only that the "storage unavailable" state of UA-048 "has no design" and was left as a design question, which the row at :104 now answers. No decision wants the refusal with this text, and no staged plan carries it.
- Cluster: C5

### WC-033 · major · A done step's button is named "Show step 2" while it shows "Harnesses"
- Area: Accessibility in markup (area report 3b, claim 3b-8)
- Where: `StepBar`, `/onboarding`
- Evidence: `pm-web-app/src/lib/components/StepBar.svelte:49-61`
- What the code does: the button carries `aria-label={$t('onboard.completed.show_step', { step: step.num })}` ("Show step {step}") and the visible label `{$t(step.key)}`; the accessible name does not contain the visible text.
- Expected: the name of the control contains its visible label.
- Why: WCAG 2.5.3 Label in Name (A).
- Reachable: `/onboarding` with at least one done step.
- Status: new
- Old id: none
- Second look: reproduced. a done step's button has `aria-label` "Show step 2", which replaces its content as the name; the visible text is the step's word ("Harnesses"), and the check icon is `aria-hidden`. The name does not contain the visible label, so WCAG 2.5.3 (A) fails: speech input by the visible word misses the control, and a screen reader hears no step name on any done step, while the steps not yet done keep theirs. No guard or parent changes the name.
- Cluster: C6

### WC-034 · major · Onboarding chat: the question is cleared before it is sent, and a failure is only written outside the dialog
- Area: Svelte (area report 4c, claim 4c-2)
- Where: `ProjectOnboardingView.svelte`, the chat `Dialog` opened by _Ask about this step_; route `/projects/onboarding[/{id}]` via `OnboardingView.svelte:393`
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:693-703`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:622-623`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1012-1014`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1091-1139`
- What the code does: `sendChat` sets `chatDraft = ''` before `await applyStep('chat', { text })`. `applyStep` swallows the error into `error`, which is rendered only in the step card of the page (line 1013), not inside the dialog (lines 1099-1132 hold no error line). A conflict or mark-refusal answer of the same call is likewise drawn only in the page.
- Expected: a failed send keeps the typed question and says the failure inside the dialog the person is in.
- Why: `common.md` severities (work is lost / a person cannot do the task without a detour); a11y-enforcer "Live updates: form errors use role=alert" is met only for content behind an `aria-modal` dialog.
- Reachable: a run with a project id and `chat_available !== false`, dialog open, the `chat` step rejects.
- Status: new
- Old id: none
- Second look: reproduced. `sendChat` empties `chatDraft` before `await applyStep('chat', { text })`; `applyStep` never throws, it writes `error` (or `conflict` / `markRefusal`), and those are rendered only in the step card of the page (1012-1014), while the dialog (1099-1132, `aria-modal`) has no error line. The typed question is gone and the dialog shows nothing but the end of the spinner. Note for the finding: the Dialog is recorded as an interim (PLAN-3, Deliverable 1, moves the setup chat to the shared `Chat` in a side column), but PLAN-3 is parked and its own note says the contract for D1 does not exist, so no plan repairs this today.
- Cluster: C6

### WC-035 · major · The Ready state offers one act where the design gives three
- Area: Svelte (area report 4c, claim 4c-4)
- Where: `ProjectOnboardingView.svelte`, branch `isComplete`; route `/projects/onboarding/{id}` with `run.state === 'project.completed'`
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:800-817`
- What the code does: the branch draws a check badge, the title, the summary and one button, `onboard.completed.to_projects`. It renders no _add an epic_, _add a plan_ or _running work_ act, no skipped steps with their reason, and no mascot figure.
- Expected: what the design lists for ✓ Ready.
- Why: `doc/design/shared/project-onboarding.adoc:38`: "what is ready, what was skipped with its reason, and the three actions of a project: add an epic, add a plan, its running work …; in the web app beside the mascot's `done` figure".
- Reachable: any run that reaches `project.completed` while this view is open (line 133).
- Note: Only the missing `done` figure is planned (plan B "the bear" of ui-improvements-3); the acts and the skipped reasons are in no plan.
- Status: new
- Old id: none
- Second look: reproduced. The branch draws badge, title, optional `run.summary` and one button, `onboard.completed.to_projects`, whose English text is "Add a project" and which goes to the project list. The design, status `FINAL`, names the three acts (add an epic, add a plan, its running work), the skipped steps with their reason and the `done` figure. The step line above marks a skipped step by class and a screen-reader word only, with no reason. Only the missing figure is planned work (plan B "the bear" of ui-improvements-3, after PLAN-UI3-2); the acts and the skipped reasons are in no plan. The related WR2-030 (second UI review) is a different defect (the page fell back to step 1).
- Cluster: C6

### WC-036 · major · `harness.choose` offers `add` and the screen does not draw it: the design's *Advanced* is missing
- Area: Platform (area report 5, claim 5-2)
- Where: `HarnessChooseScreen.svelte` for `harness.choose`, route `/onboarding`
- Evidence: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte:11-13`, `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte:18`, `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte:33`
- What the code does: only the `back` link reaches `ScreenActs`; the comment says "The first run's `add` action is not drawn here; it belongs behind the design's *Advanced* disclosure". No disclosure exists: `web.onboard.harness.advanced` has no use in `pm-web-app/src`, and `HarnessChoice` has no add act.
- Expected: the act the state offers is reachable, as *Advanced: add a harness that is not listed*.
- Why: `doc/design/web-app/onboarding.adoc:194` and `:203` ("*Advanced* opens in place and holds *Add a harness that is not listed*"), status AGREED.
- Reachable: guided run, `harness.choose` with at least one harness found (the mock serves `add` there). An operator with an unlisted harness has no way to it in the web app. Earlier id: WR2-014 of `.plan/archived-orchestrators/ui-improvements-2/reviews/02-second-ui-review/findings.md`, still open at this pin.
- Status: still open
- Old id: WR2-014
- Second look: reproduced. The state offers `add`, the screen passes only the `back` links to ScreenActs (:18, :33), and its own comment (:12-13) says the act is not drawn and belongs behind a disclosure that exists nowhere. The design is AGREED and states the disclosure at :194 and :203; no "still drawn by hand" or "not used yet" note covers it. On the first run the only ways into `harness.add` are `harness.none` and `harness.unknown`, so an operator who has listed harnesses and one unlisted one cannot add it in the web app. The same gap is already recorded as WR2-014 (major) of the second web review; it sits in a proposed cluster only ("Plan 8"), and no staged plan of ui-improvements-2 or -3 carries it.
- Cluster: C6

### WC-037 · major · `harness.add` is drawn read-only: no field of the designed form exists
- Area: Platform (area report 5, claim 5-3)
- Where: `HarnessAddScreen.svelte` for `harness.add` and `harness.unknown`, route `/onboarding`
- Evidence: `pm-web-app/src/lib/views/onboarding/HarnessAddScreen.svelte:18-32`, `pm-web-app/src/lib/views/onboarding/screens.ts:238-240`
- What the code does: name and executable are printed as a `<dl>`, and the state's links are plain buttons that post an empty body. `INPUT_STATES` names only `roles.speech`, so the registry test does not see `harness.add` as an input state.
- Expected: executable, name, id, "start from" and the call settings can be entered, with *Verify this harness*.
- Why: `doc/design/web-app/onboarding.adoc:305-325`.
- Reachable: `harness.none` → `add`, or `harness.unknown` → `add`. Nobody can name or correct a harness. Earlier id: WR2-016, still open.
- Status: still open
- Old id: WR2-016
- Second look: reproduced. The screen prints name and executable as a `<dl>` and nothing else; `client_id` and `start_from` are not shown, there is no input, and the two links are plain buttons that post no body. The design at :305-328 draws a form (executable, name, id, "start from", the call settings, *Verify this harness*). `INPUT_STATES` holds `roles.speech` only, so the registry test's "an input state is never drawn read-only" check cannot see this state. Already recorded as WR2-016 (major); it is in a proposed cluster, and no staged plan carries it.
- Cluster: C6

### WC-038 · major · The first keystroke in a unit's text displaces the caret by the length the stamp adds to or takes from the frontmatter
- Area: Svelte (area report 4d, claim 4d-1)
- Where: ProcessDesigner, text pane; `/designer` via `AppRouter.svelte`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:1213-1235`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2711-2717`, `pm-web-app/src/lib/components/TextArea.svelte:147`
- What the code does: on the first `input` of an untouched unit, `onTextEdited` assigns `text = touchFrontmatter(...)` (new `modified`, new `release`, signature dropped) and possibly the author. The textarea is `bind:value={text}`, so Svelte writes the changed string back into the textarea. Nothing restores the selection; `insertBlock` (1283-1285) does restore it, this path does not.
- Expected: the caret stays where the operator typed when the frontmatter is stamped.
- Why: `doc/design/web-app/process-designer.adoc:120` (the text is the unit, edited in place); plain reading: after the first keystroke the next characters land away from where the operator typed. Cause as the second look read it: Svelte's `bind:value` restores the numeric selection offsets after `touchFrontmatter` changed the length of the frontmatter above the caret.
- Reachable: desktop `/designer`, open any installed unit with a frontmatter whose `modified` is not today (or whose release differs, or that is signed), click into the body, type one character.
- Status: new
- Old id: none
- Second look: reproduced. The caret does not go to the end. Svelte's `bind_value` listener sets the typed value, awaits `tick()`, sees that `get()` now returns the stamped text, writes it into the textarea and restores `selectionStart`/`selectionEnd` as the same numeric offsets; the render effect skips a focused input in the same batch (input.js:89-101), so the browser's "caret to end" never becomes the final state. `oninput` is a delegated event, so `onTextEdited` runs after the bind listener and before the tick. The real defect: the stamp changes the length of the frontmatter above the caret (a `modified:` line is appended when absent, as in every unit of the mock scenarios = +21 characters; a `signature:` line is dropped; `release`/`author` may change length), and the numeric offset is kept, so after the first keystroke in the body the caret stands that many characters away from where the operator typed and the next characters land there. Typing at the very end of the text is unaffected (Svelte moves the caret to the new end), and so is a stamp of equal length. No work is lost and it happens once per untouched unit, so it is not a blocker; major holds as a reachable wrong behaviour. Judged by reading, not run in a browser. The title and "Why" of the finding must be rewritten: "displaced by the length the stamp adds or removes", not "moved to the end".
- Corrected by the second look: the cause is not "HTML sets the cursor to the end"; cite Svelte `bind_value` restoring numeric offsets (input.js:43-63) and `writeScalar` (frontmatter.ts:264-275). `TextArea.svelte:147` is `bind:value` — correct.
- Cluster: C7

### WC-039 · major · An opened unit shows no structure until the text is edited or Validate is pressed
- Area: Svelte (area report 4d, claim 4d-2)
- Where: ProcessDesigner, flow pane; `/designer`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:1058`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:1249`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:1880-1886`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2780-2782`
- What the code does: `openUnit`, `startFromCopy`, `openIntakeText` and the draft restore set `structure = null`. The only caller of `scheduleQuietValidation` is `afterEdit` (1249). The pane then renders `<p class="designer__structure-empty">—</p>`.
- Expected: the structure of the opened unit stands beside its text on open.
- Why: process-designer.adoc:121-124 ("a unit of up to twelve steps is drawn as the FlowRail beside the text", "opens as Flow on the desktop and as Outline at the phone width", "kept in step").
- Reachable: `/designer` (rail, or `?unit=…&level=compiled`), any unit. A read-only compiled unit and the whole phone layout cannot be edited, so only the explicit Validate ever fills the pane there.
- Status: new
- Old id: none
- Second look: reproduced. `structure` is set only from a validate answer (1926, 1964, 2094); `runValidation` has two callers, the explicit Validate and the quiet timer, and the timer is scheduled only in `afterEdit` (1249). Every open path nulls `structure`, and the pane renders "—" (2781). The design says a unit "opens as Flow/Outline" (123) and is "drawn beside the text" (121); PLAN-13 named "appears only after Validate" as the defect to remove, PLAN-15 added only the after-typing validation. No decision or staged plan carries it.
- Cluster: C7

### WC-040 · major · After a placing conflict the "new difference" and the next digest come from the units the client already holds
- Area: Text sinks and script rules (area report 4d, claim 4d-3)
- Where: ProcessDesigner, place dialog, stage `conflict`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:2004-2007`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2248-2255`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2102-2109`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3274-3278`
- What the code does: `placementUnits` returns the in-memory `units` whenever the target is the open scope ("`if ((target ?? null) === (projectId ?? null)) return units;`"). `showConflict` diffs against those, and "Compare…" in the conflict footer takes `placeDigest` from the same stale list. `units` is read again only after a successful placing (2216).
- Expected: after `conflict` the target's units are read again, so the shown difference and the digest sent are those of the unit as it now is.
- Why: process-designer.adoc:268 ("refused with `conflict`, nothing placed, and the new difference is shown to confirm again").
- Reachable: place into the scope the designer is open for (the default target, 1991) after the unit changed there from another device or landing. The dialog shows the old difference under "here is the new difference", and every retry conflicts again until the scope is reloaded.
- Status: new
- Old id: none
- Second look: reproduced. `placementUnits` returns the in-memory `units` when the target is the open scope, which is the dialog's default target (`placeTargetProject = projectId`, 1991). `units` is re-read only on scope change and after a successful placing; the designer subscribes to no event. So after `conflict` the "new difference" is the old one under the sentence "changed since the comparison: here is the new difference", and "Compare…" takes `placeDigest` from the same stale list, so the next placing conflicts again until the operator reloads or changes scope. Nothing is overwritten (the runtime refuses), so not a blocker.
- Cluster: C7

### WC-041 · major · The placing confirmation states which projects get the unit and how many keep their own copy without knowing either
- Area: Text sinks and script rules (area report 4d, claim 4d-4)
- Where: ProcessDesigner, place dialog, stage `diff`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:3187-3198`, `pm-api/src/main/resources/messages/designer.en.properties:83`
- What the code does: the text is "In force in {projects}; {others} keep their own copy." For the machine target `projects` is every enrolled project and `others` is `0`. For a project target `others` is `projects.length - 1`. No level data of any project is consulted.
- Expected: the sentence names the projects where the placing takes effect and those that hold a copy of their own, as the runtime knows them.
- Why: process-designer.adoc:263 ("the confirmation lists the projects in which it comes into force and those that keep their own copy"). It is a false statement on a confirmation.
- Reachable: Place… → On this machine → Compare…, with one project that has a project-level copy: it is listed as "in force", 0 keep their own. Place into one of three projects: "2 keep their own copy" whether or not they have one.
- Status: new
- Old id: none
- Second look: reproduced. The sentence is filled from the list of enrolled projects alone: machine target = all project names and `others: 0`; project target = that project and `projects.length - 1`. No project's levels are read, so a project with its own copy is listed as "in force" on a machine placing, and for a project target the other projects are said to "keep their own copy" whether they have one or not. The design asks for the real two lists at :263. The second UI review noted only the wording "0 keep their own copy"; no decision or staged plan covers the missing data.
- Cluster: C7

### WC-042 · major · One generation counter serves the page's re-read, the ended-work read and the settings write, so a refresh event drops their answers
- Area: Svelte (area report 4d, claim 4d-5)
- Where: ProjectExplorerView, project page; `/projects/{id}`
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:259-264`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:316`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:423-436`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:654-663`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1519-1520`
- What the code does: every `project.changed` or mark event, of any project, calls `loadProjectPage`, which does `++pageGeneration`. `loadEndedWork` and `applyProjectSetting` capture `pageGeneration` and return when it moved. `loadEndedWork` then never resets `isLoadingEnded` (436 is conditional), so the ended section stays a skeleton. `applyProjectSetting` drops the answer of a write that landed: no "saved", no conflict card, no fresh revision.
- Expected: a re-read of the same project retires neither a read of its ended work nor the answer to a write.
- Why: pm-dev-frontend:javascript review rule (the caller carries on before the work has finished, and the answer is lost); the comment at 134-135 gives the counter's purpose as "a project the operator has left", which a refresh is not.
- Reachable: project page, press "Ended work" or Save on a setting while an event of the project stream arrives. A settings save is itself a likely source of `project.changed`; whether the runtime sends it for that write was not checked.
- Status: new
- Old id: none
- Second look: reproduced. The event handler calls `loadProjectPage(requestedProjectId)` on every `project.changed`/mark event without looking at the event's project, and that does `++pageGeneration`. `loadEndedWork` and `applyProjectSetting` capture the same counter: an ended read in flight is dropped and `isLoadingEnded` stays true (the reset at 436 is conditional). On a first read, toggling the section off and on reads again; on an "Older" read `endedWork` is not null, so the skeleton stays until the project is left. A settings write that landed returns at 663 with no notice, no conflict card and the old `settings.revision`, so the next save goes against a stale revision. The counter's comment (134-136) names only "a project the operator has left".
- Cluster: C7

### WC-043 · major · Every refresh event replaces the project page's work tab with a skeleton
- Area: Svelte (area report 4d, claim 4d-6)
- Where: ProjectExplorerView, project page, tab Work
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:317`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1435-1436`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:259-264`
- What the code does: `loadProjectPage` sets `isLoadingDetail = true` on every read, and the panel renders `{#if isLoadingDetail}<Skeleton …>` before anything else. The running rows, the ended-work toggle and the ended list are unmounted and rebuilt on each event. The list column does it right (`isLoading && !explorer`, 1159).
- Expected: a refresh keeps the rows on screen and shows a quiet in-place cue.
- Why: doc/design/web-app/components.adoc:531 ("A refresh keeps what is on screen — an already-read list is not replaced by skeletons, which would take the scroll position, the focus and an open row menu with it").
- Reachable: `/projects/{id}` with focus on a work row or on "Older ended work", then any `project.changed`.
- Status: new
- Old id: none
- Second look: reproduced. `loadProjectPage` sets `isLoadingDetail = true` on every read, also the event-driven one with `detail` already held, and the Work panel tests `isLoadingDetail` first, so the running rows, the ended toggle and the ended list are unmounted for a skeleton and rebuilt. components.adoc:531 says exactly the opposite for a refresh and names the loss of scroll, focus and an open row menu. The list column in the same file does it right (`isLoading && !explorer`, 1159).
- Cluster: C7

### WC-044 · major · Saving one setup value, or keeping the other client's value, discards what was typed into the other values
- Area: Svelte (area report 4d, claim 4d-7)
- Where: ProjectExplorerView, project page, tab Setup (`?tab=setup`)
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:680-687`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:354-358`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:708-712`
- What the code does: after a successful save the whole `settingsDrafts` record is rebuilt from the refreshed values. `keepCurrentValue` calls `loadSetup`, which does the same and also swaps the panel for a skeleton.
- Expected: only the saved aspect's draft is replaced; unsaved text in other rows stays.
- Why: common.md severities ("work is lost"); each row has its own Save (1685-1692), so several open drafts are the designed case.
- Reachable: Setup tab with two or more values, type into two fields, Save the first: the second reverts.
- Status: new
- Old id: none
- Second look: reproduced. Each row has its own draft and its own Save (1663-1692), and after one save the whole `settingsDrafts` record is rebuilt from the refreshed values (680-687), so a value typed or chosen in another row is silently replaced by the stored one. `keepCurrentValue` runs `loadSetup`, which rebuilds the drafts the same way and sets `settingsLoading`. The loss is a few short values and is visible in the fields, so major, not blocker.
- Cluster: C7

### WC-045 · major · The ended work can be paged older but never newer again
- Area: Text sinks and script rules (area report 4d, claim 4d-8)
- Where: ProjectExplorerView, project page, tab Work, ended work
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1566-1578`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:429-430`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1506-1511`, `pm-web-app/src/lib/api/client.ts:841-847`
- What the code does: "Older ended work" replaces `endedWork` with the next page. `has_newer` and `total_pages` of the wire are never read. The toggle reloads only when `endedWork === null`, so page 1 comes back only by leaving the project.
- Expected: Newer and Older, and the page of pages.
- Why: doc/design/shared/plan-overview.adoc:158 ("newest first, a page at a time, with _Newer_ and _Older_") and :145 ("page 1 of 3").
- Reachable: a project with more than one page of ended work, press "Older ended work" once.
- Status: new
- Old id: none
- Second look: reproduced. The ended list offers only "Older" under `has_older`, which replaces `endedWork` by the next page; `has_newer` and `total_pages` are read nowhere in this view, and the toggle reads only while `endedWork === null`. Page 1 comes back only by leaving the project. project-explorer.adoc:107 ties the page's ended work to plan-overview's Ended Work, which states Newer and Older and "page 1 of 3". No decision or staged plan found for it.
- Cluster: C7

### WC-046 · major · A refused unenrolment shows one sentence in the same confirmation instead of the designed dialogue
- Area: Text sinks and script rules (area report 4d, claim 4d-9)
- Where: ProjectExplorerView, unenrol dialog (row menu, page overflow, Setup tab)
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:506-515`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1869-1887`
- What the code does: on `scope_active` it joins two catalogue sentences into `unenrolError` and keeps the confirmation with its "Unenrol" act and "Keep it". No running plan or epic is listed, and no "Release the project…" is offered.
- Expected: the refusal lists the running plans and epics as rows that open them, with Close and "Release the project…" in the footer.
- Why: doc/design/shared/project-explorer.adoc:135-146.
- Reachable: unenrol a project with a running plan; the operator must close the dialog and find the release elsewhere. This is the weakest of the majors: nothing false is said, a designed state is missing.
- Note: Criterion for major: the detour (close the dialogue, find Release in the menu, find the running work by hand).
- Status: new
- Old id: none
- Second look: reproduced. On `scope_active` the two catalogue sentences are joined into `unenrolError` inside the same ConfirmDialog, which keeps its "Unenrol" act and "Keep it". No running plan or epic is listed ("End them first" points at nothing), no row opens one, and "Release the project…" is not offered; the operator has to close and find Release in the menu. The design draws its own refusal dialogue with rows, Close and "Release the project…" (137-146). The sentence shown is true, so not above major.
- Cluster: C7

### WC-047 · major · An edit of the frontmatter deletes indented lines below a scalar field
- Area: Text sinks and script rules (area report 6c8, claim 6c8-1)
- Where: `lib/utils/frontmatter.ts` (`editFrontmatter`, `touchFrontmatter`), called by the Process Designer at `/designer`
- Evidence: `pm-web-app/src/lib/utils/frontmatter.ts:113-135`, `pm-web-app/src/lib/utils/frontmatter.ts:278-287`, `pm-web-app/src/lib/utils/frontmatter.ts:344-347`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:1219`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:1313`
- What the code does: `readFields` attaches an indented line only to an entry or exit, so a line indented below `description:` (or any of the eight scalar fields) is never read into the field. `writeFields` then calls `writeScalar` for every scalar field on every edit, changed or not, and `writeScalar` removes all continuation lines below the field (`while (cursor < block.length && isContinuation(block[cursor])) block.splice(cursor, 1)`).
- Expected: an edit rewrites only the lines of the field it changed, and a line the panel does not model stays in the text.
- Why: the module's own contract (`frontmatter.ts:4-6` "a comment, an unknown field, or a description the panel does not model survives an edit", `:357-358` "Only the lines of the fields the edit changed are rewritten") and `doc/design/web-app/process-designer.adoc:150` ("a field changed in the panel writes its line"). pm-dev-frontend:javascript review rule on mutating received data does not apply; this is plain wrong behaviour.
- Reachable: `/designer`, a unit whose frontmatter has an indented line directly below a scalar field (typed by the operator, or an indented comment). The first keystroke in the text (`onTextEdited` → `touchFrontmatter`, `ProcessDesigner.svelte:1219`) or any change in the About panel (`applyFrontmatterEdit`, `:1313`) deletes that line without a notice. Not checked: whether the DSL grammar allows a continuation below a scalar (the grammar lives in `pm-mcp-core`, outside the worktree). If it does not, the line is still the operator's text and the design asks for a finding at its line, not a deletion.
- Status: new
- Old id: none
- Second look: reproduced. `readFields` clears `currentInterface` at a scalar key, and `scalarKey` matches only at column 0, so an indented line below a scalar field is read into nothing. `writeFields` calls `writeScalar` for all eight scalar fields on every edit, and `writeScalar` removes every continuation line below a field that exists. Any panel edit, and the automatic `touchFrontmatter` on the first keystroke in the text, therefore deletes such lines (a wrapped description, an indented comment) without a word. That contradicts the module's own contract (:4-6, :357-358) and "a field changed in the panel writes its line". The test named "keeps … an unmodelled description" (:68) covers only an entry's description, so nothing guards it.
- Corrected by the second look: (1) The sentence "it can write what the parser then drops" is not reachable today: the panel's scalar fields are single-line `TextField`s (ProcessDesigner.svelte:2502-2507 and the others), so no value with a line break reaches `writeScalar`; the multi-line branch (:278, :284-287) is dead. (2) The side claim about `type: subworkflow` being appended is true (frontmatter.ts:65, :270-272), but it is the same mechanism the test at frontmatter.test.ts:139 wants for the required `icon`; taken alone it is minor at most and should not carry the major.
- Cluster: C7

### WC-048 · major · A streaming reply loses the focus and the selection inside it on every delta, because its lists are keyed by token objects
- Area: Svelte (area report 2a, claim 2a-2)
- Where: `ChatMarkdown.svelte`, rendered by `ChatTurn.svelte:234` for every markdown role turn of `Chat`
- Evidence: `pm-web-app/src/lib/components/ChatMarkdown.svelte:28`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:237`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:61`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:140-142`, `pm-web-app/src/lib/chat/markdown.ts:471-491`
- What the code does: `tokens = $derived(tokenizeMarkdown(text, streaming))` runs `marked.lexer` again on each text change and returns fresh objects; every `{#each … (token)}`, `(item)`, `(inner)`, `(seg)` uses that object as its key. No key survives a delta, so Svelte removes and recreates every block, including finished code blocks with their Copy button and every link.
- Expected: Blocks that did not change keep their elements while the reply streams.
- Why: svelte-core-bestpractices, Each blocks ("The key must uniquely identify the object"); WCAG 2.4.3 (focus on a Copy button or link inside the streaming reply is dropped when its element is removed). Not observed in a browser; it follows from the keys.
- Reachable: `/plans/{id}?chat=open`, a reply that streams (`turn.status === 'streaming'`), with focus or a text selection inside it.
- Status: new
- Old id: none
- Second look: reproduced. `tokens` is derived from `tokenizeMarkdown(text, streaming)`, which calls `marked.lexer` anew and returns fresh objects each time. `store.ts:634` appends each delta to `turn.text`, so every delta re-tokenises. All block and inline `{#each}` loops key on the token, item or segment object, so no key survives and Svelte destroys and recreates every block, finished code blocks with their Copy button and every link included. Besides focus, a text selection in the streaming reply is lost, and `copyFailedToken === codeToken` (line 190) stops matching, so the "copy failed" status disappears at the next delta. This follows from keyed-each semantics and was not observed in a browser.
- Cluster: C8

### WC-049 · major · A task or file chip of a chat that is not a plan's chat links to an address the app does not know
- Area: Text sinks and script rules (area report 4f, claim 4f-6)
- Where: `chat/markdown.ts` `hrefForTurnRef`, rendered by `ChatTurn.svelte:140-161` and `ChatMarkdown.svelte:101`
- Evidence: `pm-web-app/src/lib/chat/markdown.ts:139-144`, `pm-web-app/src/lib/chat/markdown.ts:146-153`, `pm-web-app/src/lib/routes.ts:404-427`, `pm-web-app/src/lib/routes.ts:162`, `pm-web-app/src/lib/chat/store.test.ts:1607`
- What the code does: for a task reference whose subject is not a plan, `taskRefHref` returns `/plans?open=task:<id>`. A bare `/plans` is neither a fixed nor a parameterised path, and `task` is no `OpenKind`. A file reference outside a plan's chat returns `/overview`, as do `hold` and `act` for an entry's or decision's chat. The unit test pins the unroutable address.
- Expected: a reference chip opens its target at the target's own address, or is not a link where no address exists.
- Why: `doc/design/web-app/chat.adoc:167` ("a task at its address"; "a target of another subject at its own address"); `doc/design/web-app/README.adoc:499` (an address outside the scheme opens the page that says so).
- Reachable: the chat of an epic, an entry or a decision whose role turn carries `refs` of kind `task` or `file` without `subject` (a decision's chat has subject kind `decision`, so a plan's decision chat takes this branch too). Second-look note: whether the runtime always sends `ref.subject` for these is not visible from the client.
- Note: How a reference without a subject should be drawn is question 9; the link to an address the app does not know stands whatever the answer.
- Status: new
- Old id: none
- Second look: reproduced. `taskRefHref` returns `/plans?open=task:<id>` whenever the target is not a plan. `/plans` matches no fixed or parameterised path and `task` is no `OpenKind`, so the chip leads to the unknown-address page; the unit test pins this address. The wire contract makes it the normal case outside a plan's chat: `TurnRef` refuses a `subject` on every kind but `act`, so a task or file reference always falls back to the chat's own subject. A file reference there returns `/overview`, and so do `hold` and `act` for an entry or a decision; that is a valid page but not the target. chat.adoc:167 demands "a task at its address" and "a target of another subject at its own address".
- Corrected by the second look: `ChatTurn.svelte` and `ChatMarkdown.svelte` are in `pm-web-app/src/lib/components/`, not in `chat/`; `markdown.ts:146-153` is `fileRefHref`, and the `hold`/`act` fallback is `subjectChatHref` at `:155-163`.
- Cluster: C8

### WC-050 · minor · `/settings/browser` has no route file, so the old address the design promises to replace renders the framework's error page
- Area: Platform (area report 1, claim 1-2)
- Where: `src/routes/` (SvelteKit file routes) with `replaceLegacyAddress` in `lib/routes.ts`, called from `routes/+layout.svelte`
- Evidence: `pm-web-app/src/routes/settings/machine/+page.svelte:1-7` (exists), no pm-web-app/src/routes/settings/browser/ (the tree holds 31 files, none there and no +error.svelte or catch-all), `pm-web-app/src/lib/routes.ts:866-871`, `pm-web-app/src/routes/+layout.svelte:219-226`, `pm-web-app/src/routes/+layout.svelte:414-416`, `pm-web-app/vite.config.ts:113`
- What the code does: the layout replaces `/settings/browser` by `/settings?tab=browser` with a raw `history.replaceState` and adopts it into the store, but what it renders is `children`, the page SvelteKit matched. For `/settings/machine` that is a page mounting `AppRouter`; for `/settings/browser` no route matches (the static fallback is `index.html`), so `children` is the framework's default error page while the rail and the address say Settings.
- Expected: `/settings/browser` opens the settings on the tab _This browser_, as `/settings/machine` opens the tab Setup.
- Why: `doc/design/web-app/README.adoc:492` ("`/settings/machine` becomes `?tab=setup`, `/settings/browser` `?tab=browser`") and `README.adoc:499`.
- Reachable: a paired, onboarded browser opening `/settings/browser` (an old bookmark). Not run here: it follows from the missing route file and from how the layout renders `children`; please reproduce.
- Status: new
- Old id: none
- Second look: lowered from major: The code is as claimed. No route matches `/settings/browser`, the layout swaps the address with a raw `history.replaceState` that SvelteKit does not follow, and `children` stays the page SvelteKit matched, which by SvelteKit's behaviour is its default error page (inferred, not run). README.adoc:492 and :499 do promise the replacement. The severity does not hold because the app never served or wrote this address: no route file ever existed, and the string entered the source only with the legacy mapping in #729, so no bookmark or link of the app leads there. Only a hand-typed address reaches it.
- Cluster: C1

### WC-051 · minor · No page of its own for an address that leads nowhere
- Area: Platform (area report 1, claim 1-3)
- Where: `src/routes/` and `AppRoute` in `lib/routes.ts`
- Evidence: `pm-web-app/src/lib/routes.ts:29-52` (no such route), `pm-web-app/src/routes/+layout.svelte:255-270`
- What the code does: there is no route, no view and no `web.nowhere.*` text in `src` for an unknown address. Such an address gets the same framework error page as above, and `syncPath` then replaces the address bar with the address of whatever route the store holds.
- Expected: the page of `entry.adoc#unknown-address`: the rail with no destination marked, one sentence and the act _What waits_, with the typed address left alone.
- Why: `doc/design/web-app/entry.adoc:219`, `doc/design/web-app/README.adoc:499` ("opens a page that says so, and never a blank one"). The design lines came with commit `1d9cec723` (PLAN-43, docs), after the code; this may be staged work.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-052 · minor · The command palette's Tab trap lives on the panel only, so a click on the backdrop lets Tab walk the page behind it
- Area: Accessibility in markup (area report 1, claim 1-5)
- Where: `CommandPalette.svelte`, rendered by `AppShell` on every onboarded page
- Evidence: `pm-web-app/src/lib/shell/CommandPalette.svelte:381-387`, `pm-web-app/src/lib/shell/CommandPalette.svelte:526-535`, `pm-web-app/src/lib/shell/CommandPalette.svelte:433-451`
- What the code does: `onkeydown` with the Tab cycle is bound to the panel `div`; the backdrop around it has no handler and the page behind is not made inert (`takeOver` only locks scrolling and moves the focus). A pointer press on the backdrop puts the focus on the body, and the next Tab is no longer the panel's.
- Expected: while the panel is open, Tab never reaches a control of the page behind it.
- Why: `doc/design/web-app/needs-and-find.adoc:59` ("so `Tab` never leaves the panel"); WCAG 2.4.3 Focus Order. That the palette is a modal drawn by hand is acknowledged (`components.adoc:232`, `:235`) and is not the finding.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-053 · minor · Enter in the find field opens the selected match during an input-method composition
- Area: Platform (area report 1, claim 1-6)
- Where: `CommandPalette.svelte` `onKeydown`
- Evidence: `pm-web-app/src/lib/shell/CommandPalette.svelte:395-404`, `pm-web-app/src/lib/utils/ime.ts:18-29`
- What the code does: `if (event.key === 'Enter' && … tagName !== 'BUTTON')` opens the selected row with no check of `event.isComposing` or key code 229. The app has the guard (`isConfirmingEnter` in `utils/ime.ts`, used by `Compose`, `NumberField`, `ModelsChoice`); the palette does not call it.
- Expected: the Enter that confirms a composition never opens a match.
- Why: guide `ime-safe-enter-submit` (it names "search and find bars … and command palettes"); web-code.md lens "Enter during composition". `isComposing` is not Baseline (no Safari), which the app's own helper already covers. Minor because both catalogue languages are Latin; an operator searching a title in Japanese, Chinese or Korean reaches it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-054 · minor · "Nothing matches" in the find panel is not a status message
- Area: Accessibility in markup (area report 1, claim 1-7)
- Where: `CommandPalette.svelte`, the status block below the listbox
- Evidence: `pm-web-app/src/lib/shell/CommandPalette.svelte:652-657`, `pm-web-app/src/lib/shell/CommandPalette.svelte:567`
- What the code does: the empty text is a plain `<p>` in a `div` without `role="status"` or `aria-live`, while the focus stays in the field; the only live region of the panel (`:567`) carries the empty-Enter notice alone.
- Expected: a screen-reader user who keeps typing hears that nothing matched.
- Why: WCAG 4.1.3 Status Messages; a11y-enforcer "Live updates". The design places the text "outside the listbox" (`needs-and-find.adoc:57`) and is silent on announcing it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-055 · minor · `WizardPage` moves the focus where its two sibling templates deliberately do not, and has no fallback when the chat hides
- Area: Svelte (area report 1, claim 1-8)
- Where: `WizardPage.svelte` `afterUpdate`; callers: starting work, the decomposition, the project setup step
- Evidence: `pm-web-app/src/lib/templates/WizardPage.svelte:84-105`, compared with `pm-web-app/src/lib/templates/ObjectPage.svelte:112-129`, `pm-web-app/src/lib/templates/ObjectPage.svelte:152-161`, `pm-web-app/src/lib/templates/TriagePage.svelte:420-424`, `pm-web-app/src/lib/templates/TriagePage.svelte:443-447`
- What the code does: when the chat takes the space, `WizardPage` always focuses the side column's first button, also when the person is already typing in the chat (the siblings check `closest('[data-testid="side-column"]')` first) and also on the first render of a page opened with `chat=open` (`ObjectPage` skips that with `settled`). On hiding it restores only a remembered control; with none, nothing is focused, where the siblings fall back to a heading.
- Expected: the same three rules in all three templates.
- Why: `doc/design/web-app/navigation.adoc:266` ("The focus never falls to the page"); the comments of the two siblings state the rule `WizardPage` omits.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-056 · minor · A plan's title is marked as an identifier in its own breadcrumb, and a scoped lens shows the project's id
- Area: Text sinks and script rules (area report 1, claim 1-9)
- Where: `buildPlanChain`, `buildTaskChain`, `buildOverviewChain` in `navigation/chain.ts`, drawn by `TopBar` through `Breadcrumb`
- Evidence: `pm-web-app/src/lib/navigation/chain.ts:185-189`, `pm-web-app/src/lib/navigation/chain.ts:132-139`, `pm-web-app/src/lib/navigation/chain.ts:142-146`, `pm-web-app/src/lib/navigation/chain.ts:236`, `pm-web-app/src/lib/shell/TopBar.svelte:63-64`, `pm-web-app/src/lib/components/Breadcrumb.svelte:72-74`
- What the code does: the last segment of a plan's chain is `id: true` unconditionally, while the same plan as a middle segment of a task's chain is `id` only without a title; `Breadcrumb` cuts an `id` label in the middle on a phone and says "copy is never cut". The task segment is always the task id (`TopBar` passes no `taskTitle`). `TopBar` passes `projectDisplayName` only on the route `project`, so `/overview?project={id}` shows the id as the project segment.
- Expected: a loaded title is treated as copy in every chain, and a segment shows a title where one is loaded.
- Why: `doc/design/web-app/navigation.adoc:180` ("titles rather than slugs"); the module's own rule at `chain.ts:136` and `shell/nav.ts:217-218`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-057 · minor · Up can name and link the project of the epic left behind
- Area: Svelte (area report 1, claim 1-10)
- Where: `TriagePage.svelte` `upParent`
- Evidence: `pm-web-app/src/lib/templates/TriagePage.svelte:98-111`, `pm-web-app/src/lib/shell/TopBar.svelte:54-57`, `pm-web-app/src/lib/navigation/chain.ts:197-201`
- What the code does: `TopBar` hands `buildChain` the epic resource only when its `epic_id` equals the selected epic; `TriagePage` hands `$runtimeStore.currentEpicResource` unchecked, and `buildEpicChain` takes the project and its address from that resource first. Between selecting another epic and its read arriving, Up carries the earlier epic's project.
- Expected: Up is built from the same guarded facts as the breadcrumb.
- Why: `chain.ts:198-199` states the invariant ("a stale selection can never label one project and link to another").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-058 · minor · State written inside effects, and one `$state` that nothing reads reactively
- Area: Svelte (area report 1, claim 1-11)
- Where: shell, templates and the layout
- Evidence: `pm-web-app/src/lib/shell/BottomBar.svelte:79-82`, `pm-web-app/src/lib/shell/LocaleSwitch.svelte:36-38`, `pm-web-app/src/lib/shell/CommandPalette.svelte:206-211`, `pm-web-app/src/lib/templates/TriagePage.svelte:122`, `pm-web-app/src/lib/templates/TriagePage.svelte:196-206`, `pm-web-app/src/lib/templates/TriagePage.svelte:211-215`, `pm-web-app/src/routes/+layout.svelte:56-61`
- What the code does: each effect assigns component state (`sheetOpen`, `chosen`, `selectedKey`, `peek`, `stopNowConfirm`). `previousChain` is `$state` but is read and written only inside the one effect, which so invalidates itself once per chain; its neighbours `slidStart` and `lastAnnouncement` are plain variables.
- Expected: a value that follows other state is derived or set where the change happens; a bookkeeping variable is not `$state`.
- Why: svelte-core-bestpractices, `$effect` ("avoid updating state inside effects") and `$state` ("Only use the `$state` rune for variables that should be reactive").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-059 · minor · Two lists keyed by their index
- Area: Svelte (area report 1, claim 1-12)
- Where: the palette's groups; the drain banner's list
- Evidence: `pm-web-app/src/lib/shell/CommandPalette.svelte:575`, `pm-web-app/src/routes/+layout.svelte:364`
- What the code does: `{#each groups as group, index (index)}` and `{#each drainItems.slice(0, 3) as item, index (index)}`.
- Expected: a key that identifies the item (the group's kind with its ended marker and first match; the drained item's name).
- Why: svelte-core-bestpractices, Each blocks ("Do not use the index as a key"); web-code.md lens "lists without a key or keyed by index".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-060 · minor · Production behaviour finds its elements by test ids
- Area: Text sinks and script rules (area report 1, claim 1-13)
- Where: shell and all three templates
- Evidence: `pm-web-app/src/lib/shell/AppShell.svelte:88-90`, `pm-web-app/src/lib/shell/CommandPalette.svelte:253-257`, `pm-web-app/src/lib/templates/ObjectPage.svelte:127-128`, `pm-web-app/src/lib/templates/TriagePage.svelte:422-423`, `pm-web-app/src/lib/templates/WizardPage.svelte:93`
- What the code does: making the shell inert on a phone, the focus after a palette navigation and the focus into the chat all select by `[data-testid="…"]`.
- Expected: a hook the production code owns (a bound element or a data attribute of its own), so a renamed test id cannot switch off inertness or focus handling.
- Why: a pattern that will produce a defect (common.md, `major`/`minor` scale); no agreed rule names it, hence minor.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-061 · minor · Literal values beside the tokens that exist for them
- Area: Tokens and styles (area report 1, claim 1-14)
- Where: shell, templates, layout
- Evidence: font weights as numbers in 13 declarations, among them `pm-web-app/src/lib/shell/NavRail.svelte:272` (700, which no token has), `pm-web-app/src/lib/shell/NavRail.svelte:311`, `pm-web-app/src/lib/shell/BottomBar.svelte:205`, `pm-web-app/src/lib/shell/CommandPalette.svelte:764`, `pm-web-app/src/lib/shell/AppShell.svelte:151`, `pm-web-app/src/routes/+layout.svelte:489`; control heights `pm-web-app/src/lib/templates/GapStrip.svelte:230`, `pm-web-app/src/lib/templates/GapStrip.svelte:256`, `pm-web-app/src/lib/shell/CommandPalette.svelte:736-745`; a third copy each of .sr-only at `pm-web-app/src/lib/shell/TopBar.svelte:245-255`, `pm-web-app/src/lib/shell/CommandPalette.svelte:855-865`, `pm-web-app/src/routes/+layout.svelte:518-528` beside the global one (`pm-web-app/src/styles/base.css:97`), which `pm-web-app/src/lib/shell/NavRail.svelte:140` already uses
- What the code does: weights are written as `400`/`500`/`600`/`700`; the gap strip's marks are `34px` with their own `44px` phone rule; the palette's field sets its own `40px` height, ground and edge on a `bare` `TextField`.
- Expected: `--weight-*`, `--control-height`, `--control-bg`, `--control-border`, and the one global `.sr-only`.
- Why: `doc/design/web-app/README.adoc:166` ("A view never invents a colour, a spacing, or a type size: it names a token"), `README.adoc:221-243` (control tokens), `README.adoc:328` (weights).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-062 · minor · `ObjectPage` draws a pill around the id slot
- Area: Tokens and styles (area report 1, claim 1-15)
- Where: `ObjectPage.svelte`; callers `EpicView.svelte:1046`, `PlanView.svelte:2493`, `PlanView.svelte:2746`
- Evidence: `pm-web-app/src/lib/templates/ObjectPage.svelte:222`, `pm-web-app/src/lib/templates/ObjectPage.svelte:378-386`
- What the code does: the span of the id slot is always rendered with a border, a subtle ground and `--radius-full`; `PlanView` puts a task's role into it (empty string when none) and a `plan-id-chip` of its own.
- Expected: the id drawn by the tag family's own component, and nothing drawn for an empty slot.
- Why: `doc/design/web-app/README.adoc:213` ("Chips … take `--radius-sm` … the two boxed tags, `CountBadge` and `ReasonBadge`, `--radius-full`. Only the tag family draws a tag"); the template's own comment at `ObjectPage.svelte:22-23` ("the template puts no second surface, border or rule around them") for the neighbouring slots.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-063 · minor · The drain banner is one `status` region that holds its buttons and an `alert`
- Area: Accessibility in markup (area report 1, claim 1-16)
- Where: `routes/+layout.svelte`, the notices snippet
- Evidence: `pm-web-app/src/routes/+layout.svelte:347`, `pm-web-app/src/routes/+layout.svelte:369-385`
- What the code does: `role="status"` wraps the line, the list, the `ActionBar` and a `role="alert"` paragraph, so a change of a button's state or of the failure text is announced by two nested live regions, and the buttons' labels are part of the status text.
- Expected: the line alone is the status; the acts and the refusal stand beside it.
- Why: a11y-enforcer, ARIA ("no ARIA is better than wrong ARIA"); WCAG 4.1.3.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-064 · minor · A cold open of `/entries/{id}` mounts StartView twice and reads the entry twice
- Area: Svelte (area report 4f, claim 4f-13)
- Where: `StartView.load` with `AppRouter`'s `{#key}`
- Evidence: `pm-web-app/src/lib/views/AppRouter.svelte:35`, `pm-web-app/src/lib/views/StartView.svelte:559-567`, `pm-web-app/src/lib/stores/runtime.ts:2061-2066`
- What the code does: the key is `startProjectId|startKind`. An entry address carries no project, so the view mounts under the old or empty project, reads the entry, then writes `startProjectId` into the store, which changes its own key; the instance is destroyed and a second one reads again.
- Expected: one instance and one read per opened entry.
- Why: svelte-core-bestpractices, `#key` block ("unmounts every element/component inside each time, so should be used sparingly").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-065 · minor · An act id is put into the path unencoded
- Area: Text sinks and script rules (area report 6a, claim 6a-3)
- Where: `ApiClient.actEntry`, called from `StartView.act`; `ApiClient.getMessages`
- Evidence: `pm-web-app/src/lib/api/client.ts:3779`, `pm-web-app/src/lib/api/client.ts:3598`, `pm-web-app/src/lib/views/StartView.svelte:799`, `pm-web-app/src/lib/views/StartView.svelte:971`, `pm-web-app/src/lib/views/StartView.svelte:1135`
- What the code does: `` `/api/v1/entries/${encodeURIComponent(entryId)}/links/${act}` `` takes `remove:${sourceId}`, `choose:${recipe.key}` and `adopt:${epicId}` as they come. An id with `/`, `?`, `#` or `%` addresses another path, and `assertRequestPath` (4703-4712) only checks the start of the path. `getMessages` does the same with `locale` and `area`.
- Expected: every id in a path is one encoded segment, as in every other method of the client.
- Why: the client's own convention (e.g. `client.ts:2773-2775`, which names the encoding `pm-api` applies); adoptable epic ids and recipe keys come from project content. No visible effect while the runtime serves plain ids.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-066 · minor · Every `409` is handed back as the answer, whatever its body, and other refusals lose their status and body
- Area: Text sinks and script rules (area report 6a, claim 6a-4)
- Where: `ApiClient.requestWithConflict`, used by `updateMachineSetting`, `stepProjectOnboarding`, `saveProjectSettings`, `updatePlanSettings`
- Evidence: `pm-web-app/src/lib/api/client.ts:5340-5368`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:601-621`
- What the code does: `if (res.status === 409 || res.ok)` returns the body as `T`. A 409 that is neither the conflict record nor the pair-in-use refusal reaches `run = result` in the onboarding view as if it were the run. The method repeats `exchange` without `assertRequestPath`, and its failure (`new Error(err.error || …)`, 5367) carries no `status`, `detail` or `body`, unlike 4883-4893.
- Expected: only a body that is the conflict record is an answer; any other refusal fails with the same failure shape as `request`.
- Why: the contract in the method's own callers' JSDoc (`client.ts:4233-4234`, "refused with `conflict`, which this call returns"); a pattern that turns an error body into state.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-067 · minor · A successful answer without a body is reported as `network_offline`
- Area: Text sinks and script rules (area report 6a, claim 6a-5)
- Where: `ApiClient.readBody`, behind every `Promise<void>` method (`revokeDevice`, `withdrawStop`, `turnOffLanListener`, `setCredential`, `markReportRead`, `abandonOnboarding`, …)
- Evidence: `pm-web-app/src/lib/api/client.ts:4794-4815`, `pm-web-app/src/lib/api/client.ts:4896-4897`, `pm-web-app/src/lib/api/client.ts:4401-4415`, `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockConfigRoutes.java:302`
- What the code does: every 2xx is parsed with `res.json()`; an empty body throws `SyntaxError`, which becomes `ClientError('network_offline')`. The contract does answer `204` on a route (the mock's config delete), though not on one the web app calls today.
- Expected: a `204` or an empty 2xx is the success it is.
- Why: `pm-dev-frontend:javascript` error handling; no visible effect while the called routes answer JSON.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-068 · minor · A failed answer drops its mark also when the outcome is unknown
- Area: Text sinks and script rules (area report 6a, claim 6a-6)
- Where: `ApiClient.answerDecision`, `withdrawDecision`; read by `lib/stores/attention.ts:553`
- Evidence: `pm-web-app/src/lib/api/client.ts:4513-4522`, `pm-web-app/src/lib/api/client.ts:4581-4586`, `pm-web-app/src/lib/api/client.ts:4785-4787`
- What the code does: the catch deletes the mark with the comment "A failed answer changed nothing", for `timeout` and `network_offline` too. The client's own D5 note says that after those the client cannot tell whether the runtime acted. If it did, the departure is announced as another client's.
- Expected: the mark stays when the failure is one whose outcome is unknown.
- Why: contradiction with the rule stated at `client.ts:4785-4787` and the purpose stated at 3397-3403.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-069 · minor · The shared stream's handle stays set after the stream stopped itself
- Area: Text sinks and script rules (area report 6a, claim 6a-7)
- Where: `ApiClient.subscribeEvents` / `subscribeStream`; subscribers are the runtime store and about a dozen views
- Evidence: `pm-web-app/src/lib/api/client.ts:5420`, `pm-web-app/src/lib/api/client.ts:5613-5621`, `pm-web-app/src/lib/api/client.ts:5648-5652`, `pm-web-app/src/lib/api/client.ts:5662-5668`, `pm-web-app/src/lib/api/client.ts:5592`
- What the code does: on a `401` or a revoking `stream.closed` the stream calls `abortAll()` (`active = false`), but `eventStreamAbort` is not cleared. `subscribeEvents` (`??=`) then opens no new stream, and `retryEventStream` does nothing because of `!active`. A connect without a secret (5592) returns without a state or a retry. It works today only because the layout unmounts every other subscriber on the revoked page and the store unsubscribes last (`lib/stores/runtime.ts:494-507`, `routes/+layout.svelte:400-402`).
- Expected: a stream that ended itself is replaced by the next subscription or retry without relying on the order of the subscribers.
- Why: a pattern that produces a dead event stream as soon as one subscriber outlives a revocation.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-070 · minor · A refused stream is retried like a dropped one, without end for an entry
- Area: Text sinks and script rules (area report 6a, claim 6a-8)
- Where: `subscribeStream`, `subscribeEntryEvents` (StartView)
- Evidence: `pm-web-app/src/lib/api/client.ts:5623-5625`, `pm-web-app/src/lib/api/client.ts:5544-5556`, `pm-web-app/src/lib/api/client.ts:5472-5479`
- What the code does: any status that is not ok (404, 410, 403) throws into the reconnect path. With `Number.POSITIVE_INFINITY` as the limit, an entry that no longer exists is asked for every 2 s as long as the view is mounted.
- Expected: a refusal that cannot heal ends the stream and tells the subscriber.
- Why: error handling; no visible effect today.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-071 · minor · The texts for an unreadable answer cannot be reached, and a daemon code is reused for another meaning
- Area: Text sinks and script rules (area report 6a, claim 6a-9)
- Where: `malformedRecord`, `getProjectSpeechMethods`, `errorCodeOf`
- Evidence: `pm-web-app/src/lib/api/client.ts:2927-2936`, `pm-web-app/src/lib/api/client.ts:3657`, `pm-web-app/src/lib/api/errors.ts:14-26`, `pm-web-app/src/lib/api/errors.ts:64`, `pm-web-app/src/lib/api/errors.ts:88`, `pm-api/src/main/resources/messages/common.en.properties:233-234`, `pm-api/src/main/resources/messages/error.en.properties:11-13`
- What the code does: the failure's message is `invalid_response: Type.field`, which `ERROR_CODE_PATTERN` rejects, and `invalid_response` is not in `CLIENT_ERROR_CODES`. The catalogue's `common.error.invalid_response.*` is therefore never shown and the unknown fallback is drawn. Line 3657 throws `invalid_answer`, the daemon's code for a refused decision answer.
- Expected: the unreadable-answer failure carries the code its catalogue texts are filed under, and a config answer of the wrong shape uses that same code.
- Why: `errors.ts:4-13` (the client's codes are a closed set read through `displayError`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-072 · minor · Wire shapes of fixtures and of the mock are part of the production reader
- Area: Dead code (area report 6a, claim 6a-10)
- Where: `StatusResponse`, `normaliseReportFrom`, `getReports`
- Evidence: `pm-web-app/src/lib/api/client.ts:51-54`, `pm-web-app/src/lib/api/client.ts:1276-1277`, `pm-web-app/src/lib/api/client.ts:4424-4434`, `pm-web-app/src/lib/api/client.ts:4444-4450`
- What the code does: the comments name the second spelling as the one "the mock and the tests write" and "older fixtures and the browser's own tests use". `getReports` accepts a bare array (and then counts every item as unread, 4430), `items` or `reports`.
- Expected: one wire shape, the contract's; fixtures follow it.
- Why: `CLAUDE.md` ("Pre-1.0: no deprecation cycles, no backward-compatibility shims"). See the question below.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-073 · minor · Thirteen public methods and three types have no production caller
- Area: Dead code (area report 6a, claim 6a-11)
- Where: `ApiClient`
- Evidence: `pm-web-app/src/lib/api/client.ts:3716`, `pm-web-app/src/lib/api/client.ts:3809`, `pm-web-app/src/lib/api/client.ts:3821`, `pm-web-app/src/lib/api/client.ts:3834`, `pm-web-app/src/lib/api/client.ts:3844`, `pm-web-app/src/lib/api/client.ts:3858`, `pm-web-app/src/lib/api/client.ts:3907`, `pm-web-app/src/lib/api/client.ts:3934`, `pm-web-app/src/lib/api/client.ts:3948`, `pm-web-app/src/lib/api/client.ts:4009`, `pm-web-app/src/lib/api/client.ts:4050`, `pm-web-app/src/lib/api/client.ts:4075`, `pm-web-app/src/lib/api/client.ts:4089`, `pm-web-app/src/lib/api/client.ts:4900`, `pm-web-app/src/lib/api/client.ts:306`, `pm-web-app/src/lib/api/client.ts:2371`, `pm-web-app/src/lib/api/client.ts:2377`
- What the code does: `getRecipes`, `openEntryChat`, `getEntryChat`, `chatTurn`, `endEntryChat`, `answerChatProposal`, `getEndedChat` (with `normaliseFollowUp`, 2245-2255), `acceptFollowUp`, `startPlan`, `startEpic`, `checkLessonPremise`, `claimLesson`, `retireLesson` and `followLink` are called by tests only (grep over `src`, tests and `lib/test` excluded). `ProjectReleaseRequest`, `SourceInput` and `IntakeDraft` are declared and unused. `getEndedChat` also turns every failure into "offers none" (3918-3920).
- Expected: the client carries what a view calls.
- Why: web-code.md, "a component nobody opens is dead code, which is a minor finding of its own".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-074 · minor · A test helper with the mock's seven scenarios lives among the production files
- Area: Dead code (area report 6a, claim 6a-12)
- Where: `lib/api/scenarioMockFetch.ts`
- Evidence: `pm-web-app/src/lib/api/scenarioMockFetch.ts:1-7`, `pm-web-app/src/lib/api/scenarioMockFetch.ts:94`, `pm-web-app/src/lib/views/startFixtures.ts:1-118`
- What the code does: it imports the scenario files of `pm-mock-runtime` and answers `fetch` from them. Its only importers are seven `*.test.ts` files; it is neither `*.test.*` nor under `src/lib/test/`.
- Expected: test support sits where web-code.md's definition of production files excludes it.
- Why: web-code.md, "What is read" (production is everything that is not `*.test.*`, `*.spec.*`, `src/lib/test/`).
- Merged in: area 4e, "`startFixtures.ts` is a test fixture counted as production source": its only importers are `lib/components/SourceList.test.ts`, `lib/views/StartView.scenarios.test.ts` and `lib/views/StartView.test.ts`; no production file imports it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-075 · minor · Byte sizes ignore the interface language
- Area: Platform (area report 6b, claim 6b-7)
- Where: `formatBytes` in `display/format.ts`; System, Cleanup and Plan views
- Evidence: `pm-web-app/src/lib/display/format.ts:379-400`
- What the code does: the function takes no locale and builds the figure with template strings and `toFixed(1)`, so German reads `1.7 GB`. The token formatter beside it uses `Intl.NumberFormat` (`format.ts:261-267`).
- Expected: the decimal separator of the interface language (`1,7 GB`).
- Why: `doc/design/shared/system-texts.adoc:15` ("Sizes, durations, and times are arguments formatted by the client in the interface language"); `doc/design/shared/texts-and-languages.adoc:246` ("the figure itself come[s] from the language's own date and number data").
- Reachable: `pm-web-app/src/lib/views/CleanupView.svelte:570,654`, `pm-web-app/src/lib/views/SystemView.svelte:525` with German chosen and a size of 1 GB to under 10 GB.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-076 · minor · Exports nobody calls
- Area: Dead code (area report 6b, claim 6b-9)
- Where: `start/sourceLabels.ts`, `i18n/index.ts`
- Evidence: `pm-web-app/src/lib/start/sourceLabels.ts:232-237` (settledLabel), `pm-web-app/src/lib/start/sourceLabels.ts:140-142` (repositoryFromRemote), `pm-web-app/src/lib/start/sourceLabels.ts:149-151` (repositoryOf), `pm-web-app/src/lib/i18n/index.ts:703-705` (adoptRecordedLocaleNow)
- What the code does: a word search over the production files (`*.svelte`, `*.ts` without `*.test.ts`) finds each name only in its own file. `settledLabel` would also return the raw wire `state`.
- Expected: no production export without a production caller.
- Why: `.claude/skills/ui-audit/references/web-code.md:68` (code nobody opens is dead code, a minor finding).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-077 · minor · The settings tab `kit` of the design is unknown to the address model
- Area: Platform (area report 6c8, claim 6c8-2)
- Where: `lib/routes.ts` `SETTINGS_TABS`, read by `SettingsView` and the store
- Evidence: `pm-web-app/src/lib/routes.ts:131-138`, `pm-web-app/src/lib/routes.ts:633-635`, `doc/design/web-app/README.adoc:492`, `doc/design/web-app/README.adoc:73`, `doc/design/web-app/machine-settings.adoc:68`
- What the code does: the list holds `setup, access, credentials, consents, retention, browser`. `tabOf` drops any other value, so `/settings?tab=kit` parses to the settings route without a tab and opens the first one.
- Expected: the address the design names for the machine's kit opens the kit, or the app says it is not there.
- Why: against the design (`README.adoc:492` lists `kit` among the tabs; `machine-settings.adoc:68` describes the tab). No view of the kit exists below `pm-web-app/src` at this pin (grep for `kit` in `lib/views` and `lib/components` finds only unrelated matches), so this is the address-side trace of a part that is not built. Kept minor because no link in the app leads there; the main run may want to raise it with the view's area.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-078 · minor · `formatAddress` writes the onboarding step, `parseAddress` never reads it
- Area: Platform (area report 6c8, claim 6c8-3)
- Where: `lib/routes.ts`, the one address model; the store reads the step from `window.location` on its own
- Evidence: `pm-web-app/src/lib/routes.ts:97-98`, `pm-web-app/src/lib/routes.ts:551-553`, `pm-web-app/src/lib/routes.ts:712-743`, `pm-web-app/src/lib/stores/runtime.ts:2982`
- What the code does: `pathForRoute('onboarding', { onboardingStep })` writes `/onboarding?step=n`, but `applyQuery` has no `step` key, so `parseAddress('/onboarding?step=3')` carries no step and `canonicalAddress` returns `/onboarding`. The store works around it with its own `URLSearchParams` read.
- Expected: a key the scheme writes is a key the scheme reads, so one address has one spelling in both directions.
- Why: the module's own statement (`routes.ts:18-20`: "`parseAddress` reads it, `formatAddress` writes it canonically, and a key or value the scheme does not know is dropped") and `doc/design/web-app/README.adoc:440` (one canonical address per view).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-079 · minor · The route `entry` carries the tab title of a start
- Area: Platform (area report 6c8, claim 6c8-4)
- Where: `lib/routes.ts` `ROUTE_TITLES`, read by `lib/shell/nav.ts:212`
- Evidence: `pm-web-app/src/lib/routes.ts:336`, `pm-web-app/src/lib/routes.ts:373`, `pm-web-app/src/lib/views/AppRouter.svelte:34-43`, `doc/design/web-app/README.adoc:446-448`
- What the code does: `entry: startTitle` gives `/entry` the keys `start.plan.title` / `start.plan.title.loading` ("Start a plan"). `AppRouter` has no branch for `entry`: unpaired it shows the pairing view, paired and onboarded it falls to the last `{:else}` and shows the overview.
- Expected: the title of `/entry` names the entry page the design lists it as.
- Why: against the design (`README.adoc:446-448`: `/pair`, `/entry`, `/onboarding` are "Entry, pairing, onboarding"). Not traced: whether the store ever keeps `currentRoute === 'entry'` after pairing; see "For the other kind".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-080 · minor · Three address writers that no caller uses stay as a compatibility path
- Area: Dead code (area report 6c8, claim 6c8-5)
- Where: `lib/routes.ts` `pathForRoute`, cases `reports`, `projects`, `decisions`
- Evidence: `pm-web-app/src/lib/routes.ts:533-541`, `pm-web-app/src/lib/routes.ts:89-96`, `pm-web-app/src/lib/stores/runtime.ts:2079`, `pm-web-app/src/lib/stores/runtime.ts:2089`
- What the code does: the cases write `/reports?plan=`, `/projects?project=` and `/decisions?decision=` from `reportPlanId`, `explorerProjectId` and `decisionId`. The comment says "No caller passes them any more"; a grep confirms that only tests pass the first two, and `formatAddress` passes `decisionId` for the `decision` route only.
- Expected: the old addresses are read and replaced once (`replaceLegacyAddress`), and nothing writes them.
- Why: `CLAUDE.md`, Dependencies and Versions: "Pre-1.0: no deprecation cycles, no backward-compatibility shims"; the design asks only for the replacement on open (`doc/design/web-app/README.adoc:499`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-081 · minor · The development page's texts ship in the product's catalogue
- Area: Dead code (area report 6c8, claim 6c8-6)
- Where: the `dev.*` and `web.dev.*` keys the dev page and `lib/dev` fixtures read through `$t`
- Evidence: `pm-web-app/src/routes/dev/components/+page.svelte:427-428`, `pm-web-app/src/lib/dev/ChatFixture.svelte:16`, `pm-api/src/main/resources/messages/common.en.properties` (152 keys starting dev. or web.dev., counted with grep; also in `pm-api/src/main/resources/messages/common.de.properties`)
- What the code does: the page is kept out of the production bundle, but its copy lives in `pm-api`'s main resources, the catalogue the runtime serves to every client.
- Expected: development-only copy does not travel in the product's catalogue, or the design says it may.
- Why: the page's own rule (`lib/dev/devRouteExclusion.ts:5-11`: neither the path nor the fixture's code reaches production; VD-P-05, VD-S-03). The design is silent on the texts, so this may be a question instead; see Questions.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-082 · minor · Empty terms in the hold's list of facts
- Area: Accessibility in markup (area report 2b, claim 2b-15)
- Where: `HoldResolutionModal` → `KeyValueList` (`WorkControlPanel`)
- Evidence: `pm-web-app/src/lib/components/HoldResolutionModal.svelte:124-131`, `pm-web-app/src/lib/components/HoldResolutionModal.svelte:135-148`, `pm-web-app/src/lib/components/KeyValueList.svelte:23-26`
- What the code does: three items are pushed with `label: ''`, so the list renders `<dt></dt>` before the attempts line and the two digest lines.
- Expected: every value has its term.
- Why: `doc/design/web-app/components.adoc:437` ("a screen reader pairs every label with its value"); WCAG 1.3.1.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-083 · minor · OutlineTree's ARIA departs from its specification
- Area: Accessibility in markup (area report 3a, claim 3a-4)
- Where: `OutlineTree`, rendered by `PlanView` (the route and all steps) and `ProcessDesigner`
- Evidence: `pm-web-app/src/lib/components/OutlineTree.svelte:314-317`, `pm-web-app/src/lib/components/OutlineTree.svelte:356-364`
- What the code does: every row gets `aria-selected` (true or false), and the selected row also gets `aria-current="true"`. No row can carry `aria-current="step"`: the row type has no field for "where the plan is". The accessible name is the label alone (`aria-labelledby` the label span); state word, second line and time are the description.
- Expected: `aria-selected` on the selected row, `aria-current="step"` on the row where the plan is, and a name made of state word, name, second line and time, in that order.
- Why: `doc/design/web-app/components.adoc:477`, `doc/design/web-app/plan-view-interaction.adoc:89`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-084 · minor · Intent sections draw a heading over an empty list
- Area: Svelte (area report 3a, claim 3a-6)
- Where: `PlanIntentPanel`, tab Intent of `PlanView`
- Evidence: `pm-web-app/src/lib/components/PlanIntentPanel.svelte:178-180`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:273-274`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:324-329`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:331-333`
- What the code does: criteria, choices, open questions and deferred items each render their `<h3>` and then an empty `<ul>` (or no group at all) when the record carries none. Only non-goals has an empty branch (`:254-257`).
- Expected: an empty section says that it is empty, or is not drawn.
- Why: `doc/design/shared/intent-and-outline.adoc:104` sets the pattern for non-goals ("the section then says so"); the design is silent for the other four (see Questions).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-085 · minor · The default address of a decided question is the old one
- Area: Text sinks and script rules (area report 3a, claim 3a-7)
- Where: `PlanIntentPanel`; `PlanView` passes no `questionHref`
- Evidence: `pm-web-app/src/lib/components/PlanIntentPanel.svelte:51`, `pm-web-app/src/lib/views/PlanView.svelte:3090-3095`
- What the code does: the link of a choice's question is `/decisions?decision={id}`. `routes.ts:533-535` says of that form "No caller passes them any more".
- Expected: the canonical `/decisions/{id}`.
- Why: `doc/design/web-app/README.adoc:499` lists `/decisions?decision={id}` as an old address that is only replaced on opening.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-086 · minor · A criterion link of the outline is a hand-built plan address that drops the lens's keys
- Area: Text sinks and script rules (area report 3a, claim 3a-8)
- Where: `OutlinePanel`, drawn in the same Intent tab as the criteria it links to; `PlanView` passes no `criterionHref`
- Evidence: `pm-web-app/src/lib/components/OutlinePanel.svelte:34-35`, `pm-web-app/src/lib/components/OutlinePanel.svelte:136`, `pm-web-app/src/lib/views/PlanView.svelte:3107`, `pm-web-app/src/lib/views/PlanView.svelte:3094`
- What the code does: the default is `/plans/{id}?tab=intent#criterion-{id}`, written by string concatenation, with no `mode=`, `open=` or `chat=`. The opposite direction on the same tab uses the fragment `#deliverable-{n}`, which `Link` follows in the page by a replace. `NodeNarrative.svelte:59-70` derives its Intent address from the store for exactly this reason.
- Expected: one way for both directions; an address from `formatAddress` where a full address is meant.
- Why: `doc/design/web-app/README.adoc:440` (one scheme; the lens's modes travel with the object, `:460`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-087 · minor · Rows that are controls have no 44 px target on the phone
- Area: Tokens and styles (area report 3a, claim 3a-10)
- Where: `PlanChanges` (tab Changes of `PlanView`), `NodeNarrative` (details of a node in `PlanView`)
- Evidence: `pm-web-app/src/lib/components/PlanChanges.svelte:527-541`, `pm-web-app/src/lib/components/NodeNarrative.svelte:368-388`
- What the code does: `.change-row__open` sets `min-block-size: 32px` with no rule below `768px`. `.child-task` and `.child-node` set no minimum at all. `RowLink`, `RadioGroup` and `OutlineTree` in the same area do carry the `max-width: 767px` rule.
- Expected: at least 44 × 44 px below `768px`.
- Why: `doc/design/web-app/components.adoc:386`, `doc/design/web-app/README.adoc:278`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-088 · minor · State and brand colours used outside their one meaning
- Area: Tokens and styles (area report 3a, claim 3a-11)
- Where: `PlanChanges` (file list), `ModelsChoice` (`ModelsScreen` of the onboarding)
- Evidence: `pm-web-app/src/lib/components/PlanChanges.svelte:583-589`, `pm-web-app/src/lib/components/ModelsChoice.svelte:463-475`
- What the code does: the `+n` and `−n` counts of a file row take `--color-success` and `--color-danger`. The recommendation box takes `--color-brand-subtle` as ground, `--color-brand` as border and as the colour of its title.
- Expected: the counts in a text colour (the diff exception covers the lines of a diff only); the box on a neutral ground.
- Why: `doc/design/web-app/README.adoc:392` (one colour one meaning; diff colours on "lines alone"), `doc/design/web-app/README.adoc:357` (brand is the primary act, the focus ring and the selected item).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-089 · minor · The settings dialogue shows "…" where it has no record
- Area: Svelte (area report 3a, claim 3a-14)
- Where: `PlanSettingsModal`, opened by `WorkControlPanel` (`:1362-1373`)
- Evidence: `pm-web-app/src/lib/components/PlanSettingsModal.svelte:299-303`
- What the code does: with `settings === null` (still loading, or the read failed, as its comment says) the body is the literal `<p class="settings-modal__empty">…</p>`: no catalogue text, no spinner with its label, and the class has no rule.
- Expected: a named loading state and a named failure, as `PlanChanges` draws them with `Spinner` and `ErrorState`.
- Why: `doc/design/web-app/README.adoc:44` ("Every check reports back"); the area's own rule that a component writes no user-facing literal.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-090 · minor · A failed read hands the exception's message to `ErrorState` as its code
- Area: Text sinks and script rules (area report 3b, claim 3b-17)
- Where: `WorkListColumn`
- Evidence: `pm-web-app/src/lib/components/WorkListColumn.svelte:69`, `pm-web-app/src/lib/components/WorkListColumn.svelte:326-331`
- What the code does: `error = err instanceof Error ? err.message : 'failed'`, then `code={error}`. Other views pass `errorCodeOf(err)`, which returns '' for a message that is no code; here a technical message becomes the "technical code" line.
- Expected: the code read by `errorCodeOf`.
- Why: `doc/design/web-app/components-fields.adoc:107` ("never a raw exception message"); `pm-web-app/src/lib/api/errors.ts:77-89`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-091 · minor · State reset and state sync done in effects
- Area: Svelte (area report 3b, claim 3b-18)
- Where: `WorkControlPanel`
- Evidence: `pm-web-app/src/lib/components/WorkControlPanel.svelte:562-591`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:654-664`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:964-969`
- What the code does: one effect writes about 25 `$state` variables and starts the read when the subject key changes; a second clears `autoValue`/`overlapValue`; a third closes the chat from a prop edge.
- Expected: state derived from props, or reset in the handler that changes the subject.
- Why: svelte-core-bestpractices, `$effect` ("avoid updating state inside effects"). No wrong behaviour seen from it today.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-092 · minor · Focus return looks up controls by test id across the whole document
- Area: Text sinks and script rules (area report 3b, claim 3b-19)
- Where: `WorkControlPanel`
- Evidence: `pm-web-app/src/lib/components/WorkControlPanel.svelte:368-370`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:534-536`
- What the code does: `document.querySelector('[data-testid="control-actions"] button:not([disabled])')` and `…('[data-testid="action-bar-overflow"]')` pick the first match of the page, not this panel's bar.
- Expected: the panel's own element.
- Why: pattern that focuses another panel's bar once two are on a page (the compact one of the list-column head and a page one); behaviour keyed on a test hook.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-093 · minor · Row links are built by hand
- Area: Platform (area report 3b, claim 3b-21)
- Where: `WorkListColumn`
- Evidence: `pm-web-app/src/lib/components/WorkListColumn.svelte:175`, `pm-web-app/src/lib/components/WorkListColumn.svelte:193`
- What the code does: `href: \`/plans/${p.plan_id}\`` and `/epics/${e.epic_id}` without the lens's modes and without encoding the id; a plain click goes through `openPlanView` and `writeAddress`, a modified click or "open in new tab" through the bare href. `UpLink` in the same column uses `formatAddress`.
- Expected: the address the scheme gives.
- Why: `doc/design/web-app/README.adoc:440`, `:460` ("the lens's modes travel with them").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-094 · minor · Untrusted titles and task labels reach text sinks without `stripControlSequences`
- Area: Text sinks and script rules (area report 4c, claim 4c-5)
- Where: `PlanView.svelte`: rail path, rail back label, flow name, outline task rows, task head, chat subject, breakdown rows, ended reason
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:1789`, `pm-web-app/src/lib/views/PlanView.svelte:1798`, `pm-web-app/src/lib/views/PlanView.svelte:1888`, `pm-web-app/src/lib/views/PlanView.svelte:1891-1896`, `pm-web-app/src/lib/views/PlanView.svelte:2407`, `pm-web-app/src/lib/views/PlanView.svelte:2493`, `pm-web-app/src/lib/views/PlanView.svelte:2503`, `pm-web-app/src/lib/views/PlanView.svelte:2666`, `pm-web-app/src/lib/views/PlanView.svelte:2883`, `pm-web-app/src/lib/views/PlanView.svelte:2946`, `pm-web-app/src/lib/views/PlanView.svelte:2974`; sink without stripping: `pm-web-app/src/lib/components/OutlineTree.svelte:362`
- What the code does: `plan.title` is stripped at 2451 and 2745 but passed raw into `railPath`, `railBack`, the `FlowRail` label and the chat subject; `task.task_id` is the outline row's label unstripped (NodeNarrative strips the same id, `NodeNarrative.svelte:193`); `role`, `harness`, `model`, `item.name`, `ended.reason` are printed as they came. All sinks are text nodes or attributes, so no markup is injected.
- Expected: every listed runtime text passes `stripControlSequences` before it is drawn.
- Why: `doc/design/web-app/plan-view-interaction.adoc:164-166`: "`title` … sub-node titles, task labels, activity content, paths and diff lines are untrusted text from the runtime. They are rendered as text after `stripControlSequences`".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-095 · minor · The route pane's widths differ from the design's
- Area: Tokens and styles (area report 4c, claim 4c-8)
- Where: `PlanView.svelte`, Process tab, side-by-side layout
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:3677-3681`
- What the code does: `flex: 0 1 420px; min-width: 320px; max-width: 480px`.
- Expected: the route `320` to `400 px` wide.
- Why: `doc/design/web-app/plan-view-interaction.adoc:52`: "the route `320` to `400 px` wide and the details taking the rest".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-096 · minor · Lists without a key, and the activity feed keyed by position
- Area: Svelte (area report 4c, claim 4c-11)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:761`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:954`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1054`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1103`; `pm-web-app/src/lib/views/PlanView.svelte:2563` with `pm-web-app/src/lib/display/activity.ts:87-90`, `pm-web-app/src/lib/display/activity.ts:32-33`, `pm-web-app/src/lib/display/activity.ts:90`, `pm-web-app/src/lib/views/PlanView.svelte:2563`, `pm-web-app/src/lib/api/client.ts:542-543`
- What the code does: four `{#each}` blocks of the onboarding view have no key (steps have `step.step`, links their id). The activity feed is keyed `(row.index)`, the entry's position in the array, which shifts when `mergeHeldEntries` sorts or a re-read replaces the list (`PlanView.svelte:1596-1598`); entries carry `seq`.
- Expected: each list keyed by what identifies the item.
- Why: `svelte-core-bestpractices`, Each blocks: "Prefer keyed each blocks… Do not use the index as a key".
- Merged in: area 6b, "An activity row is identified by its list position although each entry has a journal position": `ActivityRow.index` is the entry's index in the array passed in, and the `{#each}` is keyed by it, while `ActivityEntry.seq` is "the entry's position in the journal".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-097 · minor · Behaviour hangs on `data-testid` and on other components' private class names
- Area: Text sinks and script rules (area report 4c, claim 4c-12)
- Where: `PlanView.svelte`: column measuring, jump to the current position
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:618`, `pm-web-app/src/lib/views/PlanView.svelte:2020-2029`, `pm-web-app/src/lib/views/PlanView.svelte:1709`
- What the code does: the width that decides side-by-side is measured on `host.querySelector('[data-testid="object-page-main"]')`; the jump finds its row by `[data-testid="${targetTestId}"]`, built from a runtime node or task id without `CSS.escape`, then by `.flow-rail__node--running, .flow-rail__node--attention, .outline-tree__row--selected` and `[data-testid="task-column"]`.
- Expected: the view reaches a child's element through that child's interface (the file already has `railComponent.focusNode` and `outlineComponent.reveal`), and an id in a selector is escaped.
- Why: `pm-dev-frontend:javascript` (code quality: a test hook is no production contract); an id holding `"` or `]` makes `querySelector` throw inside the jump.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-098 · minor · A queued revision "after task" without a task id prints an open sentence
- Area: Text sinks and script rules (area report 4c, claim 4c-13)
- Where: `PlanView.svelte`, attention slot, queued revision line
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:489-496`, `pm-web-app/src/lib/views/PlanView.svelte:2838-2847`
- What the code does: the comment says an unknown point must never render "applies after "; the key `chat.applies.after_task` with no `args.task_id` still yields `applies: 'after_task'`, `taskId: null`, and the template passes `task_id: queuedRevision.taskId ?? ''` into "… applies after {task_id}".
- Expected: a task boundary without its task is drawn as the unscheduled line.
- Why: the file's own stated rule at 489-490; catalogue text `control.chat.revision_queued`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-099 · minor · Tab panels and regions: names not tied to their tab, a name used twice, a control pointing at an absent element
- Area: Accessibility in markup (area report 4c, claim 4c-16)
- Where: `PlanView.svelte`
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:3029-3033`, `pm-web-app/src/lib/views/PlanView.svelte:3046-3050`, `pm-web-app/src/lib/views/PlanView.svelte:3113-3117`, `pm-web-app/src/lib/views/PlanView.svelte:2378-2380` with `pm-web-app/src/lib/views/PlanView.svelte:2418`, `pm-web-app/src/lib/views/PlanView.svelte:2907-2908` with `pm-web-app/src/lib/views/PlanView.svelte:2919-2920`, `pm-web-app/src/lib/views/PlanView.svelte:3150`
- What the code does: the three `role="tabpanel"` elements carry `aria-label` (Intent from another key, `intent.tab.title`, than its tab's `plan.tab.intent`) instead of `aria-labelledby` its tab; the process `section` and the `OutlineTree` inside it both take `plan.view.tree_label` ("Process Tree"); the tokens toggle has `aria-controls="plan-token-breakdown"` while that element exists only when open; the in-place `aside` has no name.
- Expected: a panel named by its tab, one name per region, `aria-controls` only to an element in the document.
- Why: WCAG 4.1.2 Name, Role, Value; 1.3.1; WAI-ARIA tabs pattern (tabpanel labelled by its tab).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-100 · minor · Font weights and one colour pair bypass the tokens; physical borders beside logical ones
- Area: Tokens and styles (area report 4c, claim 4c-17)
- Where: `<style>` of both views
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:3279`, `pm-web-app/src/lib/views/PlanView.svelte:3290`, `pm-web-app/src/lib/views/PlanView.svelte:3304`, `pm-web-app/src/lib/views/PlanView.svelte:3325`, `pm-web-app/src/lib/views/PlanView.svelte:3353`, `pm-web-app/src/lib/views/PlanView.svelte:3409`, `pm-web-app/src/lib/views/PlanView.svelte:3460`, `pm-web-app/src/lib/views/PlanView.svelte:3488`, `pm-web-app/src/lib/views/PlanView.svelte:3530`; `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1253`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1304`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1356`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1407`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1454`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1490-1493`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1517`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1522`; tokens: `pm-web-app/src/styles/tokens.css:114-116`
- What the code does: `font-weight: 500 | 600 | 700 | bold` as literals where `--weight-medium` and `--weight-semibold` exist (the same file uses them at 1180 and 1201; `700` has no token at all); `.badge-success` puts `--color-on-brand` on a `--color-success` ground; `border-left: 3px solid` in files that otherwise use logical properties.
- Expected: the weight tokens, an on-colour that belongs to the ground, logical properties throughout.
- Why: `pm-dev-frontend:css` (custom properties, logical properties); web-code.md lens "a value that bypasses a token".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-101 · minor · The label of an act the table does not know fits only plans and epics
- Area: Text sinks and script rules (area report 6a, claim 6a-13)
- Where: `fallbackLabelKey` / `unknownAct` in `actsFor`
- Evidence: `pm-web-app/src/lib/actions/byState.ts:713-715`, `pm-web-app/src/lib/actions/byState.ts:741-743`, `pm-web-app/src/lib/actions/byState.ts:461`, `pm-web-app/src/lib/actions/byState.ts:567`, `pm-web-app/src/lib/actions/byState.ts:605`
- What the code does: the key is always `control.${kind}.${action}`, while the project, device and runtime tables use `project.action.*`, `devices.act.*` and `system.action.*`. The unknown act also has no advisory and no `destructive` mark.
- Expected: an unknown act gets a label that exists for its kind.
- Why: `byState.ts:14` ("every act names its catalogue label key"). No caller passes offered acts for those three kinds today (`SystemView.svelte:428`, `ProjectExplorerView.svelte:770`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-102 · minor · Results and errors that appear after an act are not announced
- Area: Accessibility in markup (area report 2b, claim 2b-5)
- Where: `LocalChangesDiffPreview` and `GitSourceIntakeModal` (mounted in `routes/+layout.svelte`), `LanListenerModal` (`SettingsView`)
- Evidence: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte:111-115`, `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte:91-101`, `pm-web-app/src/lib/components/LanListenerModal.svelte:79-81`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:109-110`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:160-164`
- What the code does: the capture's error paragraph, the "adopted / captured" result that replaces the dialogue's body (the pressed control is removed with it), and the "network access is off" notice are plain `<p>` elements without `role="status"`, `role="alert"` or a live region. The same files' siblings do it right (`LanListenerModal.svelte:83`, `HoldResolutionModal.svelte:158-162`).
- Expected: a message that appears without a change of focus is a status message.
- Why: WCAG 4.1.3 Status Messages; a11y-enforcer "Live updates: toasts, form errors and loading states use `role="status"`, `role="alert"` or `aria-live`"; `components-fields` rule embodied by `FormStatus.svelte:13-16`.
- Reachable: the git source dialogue, tab local changes, a capture that fails or succeeds; the listener dialogue after turning it off.
- Merged in: area 3a, "A failed or finished observe/adopt is not announced": the error paragraph and the observation card appear after an asynchronous act as plain elements, with no `role="status"`, `role="alert"` or live region. `ModelsChoice` and `PlanSettingsModal` in the same area do use `role="status"`/`role="alert"`.
- Note: The sibling `HoldResolutionModal.svelte:158-162`, named by the reader as doing it right, was not opened by the second look.
- Status: new
- Old id: none
- Second look: reproduced as major by the second look (All three messages are plain `<p>` without `role="status"`, `role="alert"` or `aria-live`, and `Dialog` and `Button` add none. In `GitSourceIntakeModal` the result replaces the whole body, so the pressed button is removed with it. In `LanListenerModal` the turn-off button disappears once the state is read again. The layout passes `onCompleted={() => {}}`, so no toast speaks either. components-fields.adoc:147 ("Errors are announced … the result of a form through the polite `FormStatus`") and WCAG 4.1.3 are the rules; the sibling at LanListenerModal.svelte:83 has `role="alert"`.) Lowered from major by the main run after the pre-filing read: the same pattern (a result that is not a status message, WCAG 4.1.3) is filed as minor in the other views; one severity for one pattern.
- Corrected by the second look: add `pm-web-app/src/lib/components/PrAdoptPanel.svelte:160-164` (the same unannounced error paragraph, same modal). `HoldResolutionModal.svelte:158-162` was not opened.
- Cluster: C3

### WC-103 · minor · Values that bypass the tokens
- Area: Tokens and styles (area report 2b, claim 2b-10)
- Where: several components of the area
- Evidence: `pm-web-app/src/lib/components/EpicIntentPanel.svelte:289`, `pm-web-app/src/lib/components/EpicIntentPanel.svelte:333`, `pm-web-app/src/lib/components/FilterInput.svelte:107`, `pm-web-app/src/lib/components/LanListenerModal.svelte:131`, `pm-web-app/src/lib/components/LessonPicker.svelte:96`, `pm-web-app/src/lib/components/Link.svelte:241`, `pm-web-app/src/lib/components/Link.svelte:248-249`, `pm-web-app/src/lib/components/LessonPicker.svelte:65`, `pm-web-app/src/lib/components/IconButton.svelte:98-109`, `pm-web-app/src/lib/components/FlowRail.svelte:654`, `pm-web-app/src/lib/components/FilterInput.svelte:117-125`
- What the code does: `font-weight: 600` / `500` in place of `--weight-semibold` / `--weight-medium`; `font-size: 1rem`; `min-height: 34px` and `28/34/40px` in place of `--control-height`; `gap: 2px`; the filter field draws its own frame (padding height, `--radius-md`, `--color-bg-surface`) instead of `--control-height`, `--control-radius`, `--control-bg`.
- Expected: the token of the role.
- Why: `doc/design/web-app/README.adoc:166` ("A view never invents a colour, a spacing, or a type size"), `:223-243` (control tokens), `:328` (weights).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-104 · minor · Lists keyed by index or not keyed
- Area: Svelte (area report 2b, claim 2b-17)
- Where: several
- Evidence: `pm-web-app/src/lib/components/EpicIntentPanel.svelte:185`, `pm-web-app/src/lib/components/EpicIntentPanel.svelte:193`, `pm-web-app/src/lib/components/EpicIntentPanel.svelte:211`, `pm-web-app/src/lib/components/EpicIntentPanel.svelte:224`, `pm-web-app/src/lib/components/EpicIntentPanel.svelte:241`; `pm-web-app/src/lib/components/FlowRail.svelte:333`, `pm-web-app/src/lib/components/FlowRail.svelte:373`; `pm-web-app/src/lib/components/IdentityMarkField.svelte:439`; `pm-web-app/src/lib/components/FindingsReviewModal.svelte:404`, `pm-web-app/src/lib/components/FindingsReviewModal.svelte:557`; `pm-web-app/src/lib/components/KeyValueList.svelte:23`; `pm-web-app/src/lib/components/LanguageChoice.svelte:43`, `pm-web-app/src/lib/components/LanguageChoice.svelte:76`
- What the code does: `(index)` or a key built from the index, or no key. The items are strings without an id; `LanguageChoice` could key by the language code.
- Expected: a key that identifies the item where one exists.
- Why: svelte-core-bestpractices, Each blocks ("Do not use the index as a key").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-105 · minor · State is synchronised inside effects
- Area: Svelte (area report 2b, claim 2b-18)
- Where: `EpicSettingsDialog`, `FindingsReviewModal`, `IdentityMarkChoice`, `IdentityMarkField`
- Evidence: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte:102-135`, `pm-web-app/src/lib/components/FindingsReviewModal.svelte:133-152`, `pm-web-app/src/lib/components/IdentityMarkChoice.svelte:263-273`, `pm-web-app/src/lib/components/IdentityMarkChoice.svelte:275-277`, `pm-web-app/src/lib/components/IdentityMarkField.svelte:110-118`
- What the code does: each effect compares a prop with a plain "last seen" variable and writes several `$state` values (drafts, selection, `tileKind`); `IdentityMarkChoice` pushes a derived value to its parent through a callback in an effect. No wrong behaviour found by reading.
- Expected: derived values, or the write in the handler that causes it.
- Why: svelte-core-bestpractices, `$effect` ("avoid updating state inside effects").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-106 · minor · A failed preview of the local changes has no way to read again
- Area: Svelte (area report 2b, claim 2b-20)
- Where: `LocalChangesDiffPreview` in `GitSourceIntakeModal`
- Evidence: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte:27`, `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte:42-54`, `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte:117-128`
- What the code does: `load` runs once on mount; after a failure only the disabled button's reason says so, and while reading nothing but that reason is drawn. Switching the tab remounts it.
- Expected: _Try again_ where a read failed.
- Why: `doc/design/web-app/components.adoc:371` ("_Retry_ is _Try again_ everywhere"); `ErrorState` is the block for it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-107 · minor · A refused epic mark is named "!"
- Area: Accessibility in markup (area report 2b, claim 2b-21)
- Where: `EpicMark` (`SubjectMark`, `IdentityMarkField`)
- Evidence: `pm-web-app/src/lib/components/EpicMark.svelte:68-77`
- What the code does: `role="img"` with `aria-label="!"` for a mark without two letters or outside the closed lists.
- Expected: a name that says what stands there, or no image role.
- Why: WCAG 1.1.1.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-108 · minor · The pull request panel shows a raw timestamp, sends a fixed bypass reason and names a class with no rule
- Area: Text sinks and script rules (area report 3a, claim 3a-3)
- Where: `PrAdoptPanel` in `GitSourceIntakeModal`
- Evidence: `pm-web-app/src/lib/components/PrAdoptPanel.svelte:141`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:77`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:123`, `pm-web-app/src/lib/components/PrAdoptPanel.svelte:113-117`
- What the code does: `rate_limit.reset_at` (a string of the wire) goes into `rate limited until {time}` unformatted. The bypass reason is the English literal `'accepted in the web app'`. The screening line carries `badge badge--{screening}`, and no stylesheet or component below `pm-web-app/src` defines `.badge` or `.badge--*`. The title, author and branch of the pull request are rendered without `stripControlSequences`, unlike the other untrusted texts of the area.
- Expected: the time formatted like every other moment, the operator's reason where the design asks for one, the screening word through the tag family, and outside text stripped.
- Why: web-code.md "Settled" row Durations and dates; `doc/design/shared/starting-work.adoc:126` ("each with a reason"); `doc/design/web-app/plan-view-interaction.adoc:164-166` (untrusted text after `stripControlSequences`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-109 · minor · The accept form labels its reason field with the flagged warning, also for an unscreened source
- Area: Text sinks and script rules (area report 3b, claim 3b-11)
- Where: `SourceList`, `/start`
- Evidence: `pm-web-app/src/lib/components/SourceList.svelte:209-228`
- What the code does: the label of the reason input is `start.issue.flagged.title` ("This text may contain instructions to a model") for both `flagged` and `unscreened`; the confirm button borrows `start.decomposition.accept`; the form has no way to close it without confirming.
- Expected: a label that names the value (the reason), and a way out.
- Why: `doc/design/web-app/README.adoc:332` ("A field's label names its value as a noun phrase"); `doc/design/shared/starting-work.adoc:98-99` (flagged and unscreened are two cases, each "with a reason").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-110 · minor · Two instruction panels of the start's decomposition share one text
- Area: Svelte (area report 4a, claim 4a-13)
- Where: `DecompositionReviewView`, rendered by `StartView.svelte:1528`
- Evidence: `pm-web-app/src/lib/views/DecompositionReviewView.svelte:254`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:264-265`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:291-295`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:338-341`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:231-235`
- What the code does: _Draft again_ sets `drafting` without clearing `editing`/`adding`, and _Edit_/_Add_ do not clear `drafting`, so both `Compose` fields can stand at once, bound to the same `instruction`; what is typed in one appears in the other.
- Expected: one instruction field at a time, or one text per field.
- Why: plain reading; reachable by _Add a plan_ and then _Draft again_.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-111 · minor · The decomposition page sits on no page template
- Area: Tokens and styles (area report 4a, claim 4a-21)
- Where: `EpicDecompositionView`
- Evidence: `pm-web-app/src/lib/views/EpicDecompositionView.svelte:420`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:639-647`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:666-668`
- What the code does: a bare `div` with its own padding, ground and `min-height`, at the full width; its `h1` is set at `--text-xl`. It offers no chat.
- Expected: the wizard template with the chat as its side column, and the page's `h1` at `--text-2xl`.
- Why: `doc/design/web-app/navigation.adoc:279`, `:286`; `doc/design/web-app/README.adoc:252`, `:317-320`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-112 · minor · An epic without workstreams says "Nothing matches the filter." with no filter on screen
- Area: Svelte (area report 4b, claim 4b-4)
- Where: `EpicView`, snippet `plans`, tab Plans of `/epics/{id}` and the list column beside an open plan
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1349-1360`
- What the code does: `FilterInput` is rendered only when `resource.workstreams.length > 0` (1349), but `{#if filteredWorkstreams.length === 0}` (1358) prints `common.filter.empty` whenever the list is empty, also with an empty query. `filteredWorkstreams` returns `resource.workstreams` unchanged when there are no tokens (372).
- Expected: the no-match line appears only while a query is active; an epic with no workstreams has its own empty state.
- Why: `doc/design/web-app/view-density-and-filtering.adoc:57` ("Empty query matches everything … is not a filter") and `doc/design/web-app/brand-mark-mascot-places.adoc:289` ("Epic: no match … the words typed are the reason, not the state of the work").
- Reachable: an epic whose resource serves `workstreams: []` (before its decomposition is accepted). I did not confirm that the runtime or a mock scenario serves this; the existing test at `EpicView.test.ts:1823-1834` covers only the typed-query case.
- Status: still open
- Old id: WR2-095 (VA-11)
- Second look: lowered from major: True as described: `FilterInput` needs `workstreams.length > 0` (1349), while the `common.filter.empty` line (1358) depends only on `filteredWorkstreams.length === 0`, which is the unfiltered list when no token is left (372), so an epic without workstreams prints "Nothing matches the filter." with no filter drawn. It is the already filed finding WR2-095 (old id VA-11) of the second UI review, rated minor there, seen on `/epics/platform-setup`; it is an input of ui-improvements-3 and not in a staged plan. The sentence is wrong but leads to no wrong act and blocks nothing (there is no plan to find), so minor holds, not major; PLAN-8 repaired the same sentence on the overview only.
- Cluster: C3

### WC-113 · minor · A workstream opened by the filter still says it is folded
- Area: Accessibility in markup (area report 4b, claim 4b-6)
- Where: `EpicView`, snippet `plans`
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1367`, `pm-web-app/src/lib/views/EpicView.svelte:1373`, `pm-web-app/src/lib/views/EpicView.svelte:1382`
- What the code does: the rows show when `queryTokens.length > 0 || isWorkstreamOpen(workstream)`, but `aria-expanded` and the marker (`▾`/`▸`) read `isWorkstreamOpen` alone. A folded workstream with a match shows its rows under `aria-expanded="false"` and `▸`, and the toggle changes nothing visible while the query stands.
- Expected: the toggle's state says what is shown.
- Why: WCAG 4.1.2; `view-density-and-filtering.adoc:127` ("A folded workstream opens itself while a query is active").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-114 · minor · By plan: the epic a plan belongs to is text, not a link
- Area: Tokens and styles (area report 4b, claim 4b-7)
- Where: `OverviewView`, snippet `planRow`, `/overview` By plan
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1658-1662`
- What the code does: `<span class="plan-row__meta">{$t('overview.plan.belongs_to', { epic })}</span>`.
- Expected: the epic's name opens the epic.
- Why: `doc/design/shared/plan-overview.adoc:29` ("Each plan names the epic it belongs to; in the web app the name is a link to that epic").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-115 · minor · By plan says "No active work in this project." while epics are active
- Area: Svelte (area report 4b, claim 4b-8)
- Where: `OverviewView`, `/overview?project={id}` By plan
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1679-1695`
- What the code does: with `detail.plans` empty and `detail.epics` not empty, the outer branch is entered (1679), no filter is drawn (1680), and `filteredPlans.length === 0` with an empty query prints `overview.projects.none_active`.
- Expected: the sentence appears only when the project has neither active plans nor active epics, the condition line 1674 already uses.
- Why: plain reading of `overview.projects.none_active` against the served data; `plan-overview.adoc:28` counts an active epic as running work. I did not confirm that the runtime serves an active epic with no active plan (all staged).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-116 · minor · A background refresh of Ended work can drop a page click and blanks the rows on failure
- Area: Svelte (area report 4b, claim 4b-9)
- Where: `OverviewView.loadEndedWork`, called by `refreshAll` on every overview event
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1004-1032`, `pm-web-app/src/lib/views/OverviewView.svelte:560-562`
- What the code does: the background read takes a new `endedRequestGeneration`, so a page change still in flight is discarded and the old page is read again. It also sets `endedError = null` (1007) and, on failure, `endedPage = null` (1023) although it is a background read.
- Expected: a background read neither overtakes the operator's own read nor replaces rows it could not refresh, as `loadProjectDetail(…, true)` behaves.
- Why: the file's own stated rule at `OverviewView.svelte:88-93` ("a refused refresh never blanks what the person is looking at"); pm-dev-frontend:javascript, async review rules.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-117 · minor · `ended` and `resource.state` decide the same thing differently
- Area: Svelte (area report 4b, claim 4b-10)
- Where: `EpicView`, tab Reviews and the state line
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:249-251`, `pm-web-app/src/lib/views/EpicView.svelte:1072`, `pm-web-app/src/lib/views/EpicView.svelte:1249`, `pm-web-app/src/lib/views/EpicView.svelte:1268`, `pm-web-app/src/lib/views/EpicView.svelte:299-306`
- What the code does: `ended` falls back to the process state when the resource read failed. The two review buttons and the end word test `resource.state` directly. With a stale running resource and an ended process, the buttons stay; the closing effect (299-306) runs only when `ended` changes, so a review opened afterwards stays open.
- Expected: one derived value decides what an ended epic offers.
- Why: `epic-view.adoc:57` (an ended epic is read-only, no action but Chat); svelte-core-bestpractices, `$derived` over repeated expressions.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-118 · minor · The review chat's answers are not checked against the epic on screen; a failed process re-read is silent
- Area: Svelte (area report 4b, claim 4b-11)
- Where: `EpicView`
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:942-978`, `pm-web-app/src/lib/views/EpicView.svelte:526-528`
- What the code does: `openReviewChat`, `sendReviewChat` and `answerReviewProposal` write `reviewChat` and `reviewChatOpen` after their await without the `isShown` guard every other review act uses, so a late answer opens the previous epic's chat under the next one. Separately, when a refresh's process read fails while `epic` is held, nothing is set: the title, `review_ready` and `alongside_landings` go stale with no notice, while a failed resource read gets one.
- Expected: a late answer for another epic is dropped; a failed re-read is said.
- Why: the file's own pattern (750-752, 765); pm-dev-frontend:javascript async review rules.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-119 · minor · `<main>` nested inside the shell's `<main>`
- Area: Accessibility in markup (area report 4b, claim 4b-12)
- Where: `OverviewView`, `OnboardingView`, both rendered inside `AppShell`'s `<main id="main-content">`
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1285`, `pm-web-app/src/lib/views/OnboardingView.svelte:414`, `pm-web-app/src/lib/shell/AppShell.svelte:118`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:785`, `pm-web-app/src/lib/shell/AppShell.svelte:118`
- What the code does: each view opens a second `main` element inside the frame's.
- Expected: one main landmark per page; the view's panel is a `div` or a `section`.
- Why: HTML content model of `main`; WCAG 1.3.1; `README.adoc:138` ("The view itself never draws the frame").
- Merged in: area 4c, "A second `<main>` inside the shell's `<main>`": the view opens `<main class="project-onboarding__main">` while the shell already wraps all content in `<main id="main-content">`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-120 · minor · Lists drawn as `div`s, an `aria-label` on a roleless `div`, headings out of order
- Area: Accessibility in markup (area report 4b, claim 4b-13)
- Where: `OverviewView`, `PairingView`, `EpicView`
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1226`, `pm-web-app/src/lib/views/OverviewView.svelte:1702-1706`, `pm-web-app/src/lib/views/OverviewView.svelte:1203`, `pm-web-app/src/lib/views/OverviewView.svelte:1784`, `pm-web-app/src/lib/views/OverviewView.svelte:1801`, `pm-web-app/src/lib/views/PairingView.svelte:110`, `pm-web-app/src/lib/views/EpicView.svelte:1363`
- What the code does: the project list is `<div aria-label=…>` with no role, so the name is not exposed. Projects, plans, epics and workstream rows are `div`s, where `InboxView` uses `ul/li`. The sidebar's `h2` precedes the page's `h1`; `h4` follows `h1` directly; the revoked banner's `h2` precedes the pairing `h1`; the list column's workstream `h3` has no `h2` (`plans(false)`).
- Expected: lists are lists, a name sits on an element with a role, heading levels descend.
- Why: WCAG 1.3.1, 4.1.2; a11y-enforcer ("skipped heading levels", "no ARIA is better than wrong ARIA").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-121 · minor · Row click is built a second time around `RowLink`, and the row's `href` is not the address the click writes
- Area: Svelte (area report 4b, claim 4b-14)
- Where: `OverviewView`: project rows, plan rows, epic rows, ended rows
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1246-1252`, `pm-web-app/src/lib/views/OverviewView.svelte:1391-1400`, `pm-web-app/src/lib/views/OverviewView.svelte:1586-1593`, `pm-web-app/src/lib/views/OverviewView.svelte:1724-1729`, `pm-web-app/src/lib/views/OverviewView.svelte:823-839`, `pm-web-app/src/lib/views/OverviewView.svelte:1230`, `pm-web-app/src/lib/views/OverviewView.svelte:1402-1404`
- What the code does: four wrappers with `role="presentation"`, `onclick` and a `svelte-ignore a11y_*` take the row's click, although `RowLink` already stretches its link over the row. A plain click runs a store function (`selectProject` keeps `group`, `openEndedItem` passes outcome, reason and end time), while a middle click or a copied link gets the hand-written `href` without them. `rowClickAllowed` tests `instanceof HTMLElement`, so an SVG target inside a control would count as the row.
- Expected: one target per row whose `href` is the address its click opens.
- Why: `README.adoc:440` ("one canonical address"), `:460` ("the lens's modes travel with them"); web-code.md, "a design-system component rebuilt beside the original".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-122 · minor · The ended-work table has no phone form
- Area: Platform (area report 4b, claim 4b-16)
- Where: `OverviewView`, Ended work
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:2111-2123`, `pm-web-app/src/lib/views/OverviewView.svelte:2181-2214`
- What the code does: the table keeps `min-width: 680px` in a wrapper with `overflow-x: auto` at every width. The phone block has no rule for it, and `src/styles/` has no `.data-table` rule.
- Expected: below 768 px each row is a list of labelled pairs.
- Why: `README.adoc:273` ("a table becomes a list of rows, each row a labelled pair"); guide `responsive-table` (stacked layout through `@container`; container queries are Baseline widely available).
- Note: Depends on question 6 (a table on a phone); if the scroll area is decided as the phone form, this finding falls.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-123 · minor · Values that bypass the tokens, and brand colour on a pull request
- Area: Tokens and styles (area report 4b, claim 4b-17)
- Where: the `<style>` blocks of five views
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1597`, `pm-web-app/src/lib/views/EpicView.svelte:1629`, `pm-web-app/src/lib/views/EpicView.svelte:1672`, `pm-web-app/src/lib/views/EpicView.svelte:1737-1740`, `pm-web-app/src/lib/views/EpicView.svelte:1761-1764`, `pm-web-app/src/lib/views/EpicView.svelte:1834`, `pm-web-app/src/lib/views/EpicView.svelte:1859`, `pm-web-app/src/lib/views/ListenerOffView.svelte:130`, `pm-web-app/src/lib/views/ListenerOffView.svelte:140`, `pm-web-app/src/lib/views/OverviewView.svelte:1868`, `pm-web-app/src/lib/views/OverviewView.svelte:1886`, `pm-web-app/src/lib/views/OverviewView.svelte:1975`, `pm-web-app/src/lib/views/OverviewView.svelte:2055`, `pm-web-app/src/lib/views/OverviewView.svelte:2135`, `pm-web-app/src/lib/views/PairingView.svelte:238`, `pm-web-app/src/lib/views/PairingView.svelte:270-271`, `pm-web-app/src/lib/views/PairingView.svelte:281`, `pm-web-app/src/lib/views/PairingView.svelte:308`
- What the code does: literal `font-weight: 500/600` beside `--weight-medium`/`--weight-semibold`, and `700`, which is no weight of the scale. Also `line-height: 1.5`, `letter-spacing`, `row-gap: 2px`, `var(--radius-sm, 4px)` (the token is 6px) and a sidebar of `280px`. `.pr-link` and `.landing-item__pr` set `color: var(--color-brand)` on a pull request number.
- Expected: weights, radii and gaps name tokens; a pull request is not brand-coloured.
- Why: `README.adoc:166` ("A view never invents a colour, a spacing, or a type size"), `:328` (three weights), `:357` (brand "never an id … or a link"), `:392`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-124 · minor · A chip built by hand beside `Chip`
- Area: Tokens and styles (area report 4b, claim 4b-18)
- Where: `OverviewView`, alongside landings
- Evidence: `pm-web-app/src/lib/views/OverviewView.svelte:1814-1816`, `pm-web-app/src/lib/views/OverviewView.svelte:2081-2089`
- What the code does: `<span class="chip chip--unit">` with its own border, radius and `0.35rem` paddings shows a unit id, while `Chip` is imported by the neighbouring views for exactly that.
- Expected: the design system's `Chip`.
- Why: `README.adoc:213` ("Only the tag family draws a tag"); web-code.md, "a design-system component rebuilt beside the original".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-125 · minor · Unkeyed `{#each}` over served lists
- Area: Svelte (area report 4b, claim 4b-19)
- Where: `EpicView` (sources, alongside landings, events), `OverviewView` (alongside landings)
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1169`, `pm-web-app/src/lib/views/EpicView.svelte:1222`, `pm-web-app/src/lib/views/EpicView.svelte:1292`, `pm-web-app/src/lib/views/OverviewView.svelte:1802`
- What the code does: four lists re-read on every event are iterated without a key. `endedKeyOf` (`OverviewView.svelte:145-147`) falls back to the title and carries no kind, so an epic and a plan with one id would collide.
- Expected: each list keyed by an identity of its item.
- Why: svelte-core-bestpractices, "Prefer keyed each blocks … The key must uniquely identify the object".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-126 · minor · State written inside effects where a derived value or the handler would do
- Area: Svelte (area report 4b, claim 4b-22)
- Where: `EpicView`
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:55-76`, `pm-web-app/src/lib/views/EpicView.svelte:126-135`, `pm-web-app/src/lib/views/EpicView.svelte:299-306`
- What the code does: one effect resets about ten pieces of state when `epicId` changes, one mirrors `chatStore`'s `hiddenReplies` into `$state` through a manual `subscribe`, one closes the review when `ended` turns true. The four chat effects (105-172) acquire and release a resource and are a legitimate use, though their correctness depends on declaration order.
- Expected: values that follow other state are derived; resets happen where the cause is handled.
- Why: svelte-core-bestpractices, "avoid updating state inside effects".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-127 · minor · Every parameter of an unavailable recipe is printed as "cannot run", the available ones too
- Area: Svelte (area report 4f, claim 4f-7)
- Where: `StartView`, step `recipe`
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:1393-1402`
- What the code does: where any parameter is unavailable, `{#each recipe.parameters as parameter}` renders `start.recipe.no_option` ("{parameter}: {reason}; the recipe cannot run") for all of them with no filter on `parameter.available`. An available parameter without `reason` reads "…: none the recipe can work on; the recipe cannot run". The sentences are concatenated with no separator and the each has no key.
- Expected: only the parameter without an option shows its reason.
- Why: `doc/design/shared/starting-work.adoc:195`; svelte-core-bestpractices, keyed each blocks.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-128 · minor · Enter in the issue or pull-request field submits while the submit button is disabled
- Area: Platform (area report 4f, claim 4f-11)
- Where: `StartView`, issue and PR panels
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:296-297`, `pm-web-app/src/lib/views/StartView.svelte:855-856`, `pm-web-app/src/lib/views/StartView.svelte:910-911`, `pm-web-app/src/lib/views/StartView.svelte:1636`, `pm-web-app/src/lib/views/StartView.svelte:1640-1646`, `pm-web-app/src/lib/views/StartView.svelte:1653`, `pm-web-app/src/lib/views/StartView.svelte:1667`, `pm-web-app/src/lib/views/StartView.svelte:1671-1676`, `pm-web-app/src/lib/views/StartView.svelte:1683`, `pm-web-app/src/lib/forms/index.ts:67-81`
- What the code does: the form-level `keydown` helper calls `preventDefault()` and then `submitIssue()`/`submitPullRequest()` directly, guarded only by `issueSubmitting`/`prSubmitting`. The buttons are disabled while `busy`, the text fields are not, and `act()` has no in-flight guard, so Enter during another act starts a second act; its `finally` sets `busy = false` while the first still runs.
- Expected: the key follows the same condition as the button.
- Why: the settled rule "Forms: Submit disabled with its reason" (`web-code.md`); native implicit submission does not fire with a disabled default button.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-129 · minor · State of the previous entry survives an entry change in place
- Area: Svelte (area report 4f, claim 4f-12)
- Where: `StartView`, reactive block on `entryId`
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:510-531`, `pm-web-app/src/lib/views/StartView.svelte:212-219`, `pm-web-app/src/lib/views/StartView.svelte:303-317`, `pm-web-app/src/lib/views/StartView.svelte:131-141`, `pm-web-app/src/lib/views/AppRouter.svelte:35-41`
- What the code does: the router's `{#key}` holds project and kind only, so a new `entryId` under the same key reuses the instance. The block resets the chat, `createUnknown` and `abandonOpen`, but not `showDecomposition`, `decomposition`, `decompositionCommitted`, `decompositionReadBack`, `createdId`, `lastState`, the open panels, `grantOpen`/`grantReference`, `descriptionText`, `issueReference`, `actionError`. `stepOf` returns `decomposition` before it looks at the new entry, and `grantIssue` would post entry A's reference to entry B.
- Expected: everything that belongs to an entry goes with it.
- Why: svelte-core-bestpractices ("Treat props as though they will change"); the block's own comments state the intent. Reachability not demonstrated: it needs a move from one entry to another of the same project and kind without leaving the `start` route, hence minor.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-130 · minor · Lessons and local changes are drawn by hand beside `LessonPicker` and `LocalChangesDiffPreview`, and two panels cannot be closed
- Area: Tokens and styles (area report 4f, claim 4f-14)
- Where: `StartView`, sources step
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:1723-1762`, `pm-web-app/src/lib/views/StartView.svelte:1764-1789`, `pm-web-app/src/lib/views/StartView.svelte:935-963`, `pm-web-app/src/lib/components/LessonPicker.svelte:11`, `pm-web-app/src/lib/components/LessonPicker.svelte:1-54`
- What the code does: the lesson list shows the title only (no `recorded_at`). A failed `getUnclaimedLessons` leaves `lessons` empty, so the panel says "the project has no unclaimed lessons" beside the error. A failed `previewLocalChanges` leaves an empty `<section>`. The lessons, issue and pull-request panels have no closing act, and neither read is guarded against an entry change. `{#each localPreview.changed_files as file}` has no key.
- Expected: the existing picker and preview, the lesson with when it was recorded, and a failed read that does not read as "none".
- Why: `doc/design/shared/starting-work.adoc:104` ("each with its title and when it was recorded"), `:114` (_Not now_); `web-code.md` (a design-system component rebuilt beside the original).
- Merged in: area 2b, "`LessonPicker` has no caller": no file below `pm-web-app/src` or `pm-web-e2e` imports it. What it would draw is also off the system: a raw `<button>` instead of `Button` (`:42-49`), `on:click`, token fallbacks (`:60`, `:74`), and an empty text with `{ project: '' }` (`:28`) that reads "No unclaimed lesson in ." (`lesson_source.picker.empty`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-131 · minor · Act failures of the start are not announced
- Area: Accessibility in markup (area report 4f, claim 4f-15)
- Where: `StartView`
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:1808-1812`, `pm-web-app/src/lib/views/StartView.svelte:1546-1548`, `pm-web-app/src/lib/views/StartView.svelte:1550-1552`, `pm-web-app/src/lib/views/StartView.svelte:1793-1806`
- What the code does: `start-create-refused` and `start-create-unknown` carry `role="alert"`; `start-action-error` and both `decomposition-error` blocks carry no role and no live region, so a failed Add, Remove, Continue, Back, instruction or Agree changes the page without an announcement.
- Expected: every failure of an act is a status message.
- Why: WCAG 4.1.3 Status Messages (AA); a11y-enforcer "Live updates".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-132 · minor · A dependent part shows the wire value of the earlier answer
- Area: Text sinks and script rules (area report 4a, claim 4a-9)
- Where: `DecisionView`, a decision of several parts with a dependency
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:1284-1291`, `pm-web-app/src/lib/views/DecisionView.svelte:1474-1483`, `pm-web-app/src/lib/views/DecisionView.svelte:2354-2359`
- What the code does: `dependencyAnswer` passes the stored answer to `optionLabelOf`, which falls back to the key. An earlier part answered in own words without a mapped option yields `own_words`; one that takes several answers yields the comma-joined keys (`a,b`). `ownAnswerText` (882-900) handles both cases, this function does not. After the own-words answer of such a part no control shows it either: the radio group matches nothing and the toggle is not pressed.
- Expected: the line names the answer in the words the person chose.
- Why: plain reading; `decision.part.depends_on=depends on part {n}: {answer}`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-133 · minor · Every reload of the decisions replaces the list by the skeleton
- Area: Svelte (area report 4a, claim 4a-10)
- Where: `DecisionView`, list column
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:1165-1168`, `pm-web-app/src/lib/views/DecisionView.svelte:2097-2123`, `pm-web-app/src/lib/views/DecisionView.svelte:986-988`
- What the code does: `readDecisions` sets `isLoading = true` on every read, also on the quiet ones after an own answer and after a mark event, and the template then unmounts the `FilterInput` and the rows. A person typing in the filter loses the focus when such an event arrives. `CleanupView.readMarksAgain` (138-156) shows the quiet read done right.
- Expected: a reload of a list already shown keeps the list and its filter mounted.
- Why: WCAG 2.4.3 for the lost focus; svelte-core-bestpractices (state that drives unmounting).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-134 · minor · The chat effect subscribes inside tracked reads and writes the state it reads
- Area: Svelte (area report 4a, claim 4a-11)
- Where: `DecisionView`
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:427-481`, `pm-web-app/src/lib/views/DecisionView.svelte:261-265`, `pm-web-app/src/lib/chat/store.ts:1215`
- What the code does: `store.subscribe` calls its callback synchronously inside the `$effect`, so `seededSnapshot`, `watchedProposalTurn`, `consumedProposal` and `activeDecision` become dependencies of the effect that also writes three of them; each write tears the subscription down and makes it again. By reading it converges, and no wrong answer follows today. The effect at 261-265 writes `resolved` from derived state.
- Expected: the subscription depends on the store alone.
- Why: svelte-core-bestpractices, `$effect`: "avoid updating state inside effects".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-135 · minor · The completion report draws a second path in its body
- Area: Tokens and styles (area report 4a, claim 4a-16)
- Where: `CompletionReportView`, rendered by `ReportsView.svelte:1450` and `PlanView.svelte:3163`
- Evidence: `pm-web-app/src/lib/views/CompletionReportView.svelte:331-344`
- What the code does: a `.report-breadcrumb` line `project › epic › plan` as plain text above the head.
- Expected: no path in the view; the top bar's breadcrumb is the path.
- Why: `doc/design/web-app/README.adoc:189` ("no view draws a second one in its head or its body"), `doc/design/shared/completion-report.adoc:61` ("in the web app the breadcrumb of the top bar"). `CleanupView.svelte:486` also puts a link to System above its title while the top bar reads `Machine › System › Cleanup`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-136 · minor · Values that bypass the tokens
- Area: Tokens and styles (area report 4a, claim 4a-18)
- Where: all Svelte views of the area
- Evidence: font weights as numbers: `pm-web-app/src/lib/views/DecisionView.svelte:2712`, `pm-web-app/src/lib/views/CleanupView.svelte:789`, `pm-web-app/src/lib/views/CleanupView.svelte:826`, `pm-web-app/src/lib/views/CleanupView.svelte:839`, `pm-web-app/src/lib/views/CleanupView.svelte:860`, `pm-web-app/src/lib/views/CleanupView.svelte:885`, `pm-web-app/src/lib/views/CleanupView.svelte:948`, `pm-web-app/src/lib/views/CompletionReportView.svelte:763`, `pm-web-app/src/lib/views/CompletionReportView.svelte:789`, `pm-web-app/src/lib/views/CompletionReportView.svelte:814`, `pm-web-app/src/lib/views/CompletionReportView.svelte:864`, `pm-web-app/src/lib/views/CompletionReportView.svelte:916`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:668`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:713`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:747`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:808`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:389`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:394`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:431`; other values: `pm-web-app/src/lib/views/CompletionReportView.svelte:826` (8.5rem beside --state-slot-width), `pm-web-app/src/lib/views/CompletionReportView.svelte:985` (180px 100px 1fr), `pm-web-app/src/lib/views/EpicDecompositionView.svelte:667` (var(--text-xl, 1.25rem), the token is 1.375rem), `pm-web-app/src/lib/views/EpicDecompositionView.svelte:728` (var(--radius-md, 6px), the token is 8px), `pm-web-app/src/lib/views/EpicDecompositionView.svelte:753` (1px 6px), `pm-web-app/src/lib/views/BrowserSettingsView.svelte:121`, `pm-web-app/src/lib/views/CompletionReportView.svelte:835` (line-height: 1.5)
- What the code does: weight 700 exists in no token (`tokens.css:114-116` has 400, 500, 600); the page titles of four views use it.
- Expected: `--weight-*`, `--line-height-*`, `--state-slot-width` and spacing tokens.
- Why: `doc/design/web-app/README.adoc:166`, `:328`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-137 · minor · More than one primary act can stand on the decisions page
- Area: Tokens and styles (area report 4a, claim 4a-22)
- Where: `DecisionView`
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:2045-2051`, `pm-web-app/src/lib/views/DecisionView.svelte:2506-2513`, `pm-web-app/src/lib/views/DecisionView.svelte:2573-2580`
- What the code does: _Allow notifications_ in the list column, _Confirm_ of a read-back and _Decide_ are all `variant="primary"` and can be on screen together.
- Expected: one primary act per screen, the act of the object shown.
- Why: `doc/design/web-app/README.adoc:392`. `doc/design/shared/decisions.adoc:113` makes _confirm_ the primary one of a read-back, so _Decide_ beside it and the notify banner are the ones in question.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-138 · minor · `localStorage` is written without a guard, and the DOM is found by test ids
- Area: Text sinks and script rules (area report 4a, claim 4a-23)
- Where: `DecisionView`
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:756`, `pm-web-app/src/lib/views/DecisionView.svelte:763`, `pm-web-app/src/lib/views/DecisionView.svelte:1667`, `pm-web-app/src/lib/views/DecisionView.svelte:1894`, `pm-web-app/src/lib/views/DecisionView.svelte:1928`, `pm-web-app/src/lib/views/DecisionView.svelte:1943`
- What the code does: `readNotifyPreference` guards storage with `try`, the two writes do not, so a browser that blocks storage throws in the click handler. Focus and the Enter rule find their elements with `document.querySelector('[data-testid=…]')`, one of them inside `Chat`'s own markup (`.chat__composer textarea`).
- Expected: guarded writes; element references instead of test ids and another component's class.
- Why: `doc/design/web-app/README.adoc:431` names a browser with no readable storage as a case; svelte-core-bestpractices (refs over document queries).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-139 · minor · The reason a report of the address did not open is never taken away
- Area: Svelte (area report 4e, claim 4e-14)
- Where: ReportsView, `/reports/{id}` with an id that does not resolve
- Evidence: `pm-web-app/src/lib/views/ReportsView.svelte:553-558`, `pm-web-app/src/lib/views/ReportsView.svelte:1304-1308`
- What the code does: `unresolvableReportNotice` is assigned once in `stayAtTheList` and reset nowhere, so the `role="alert"` line stays above the list while the operator opens other reports. The same reason is also announced through `announceNavigation(reason)` (`:555`), so it is spoken twice.
- Expected: the line goes when the operator opens a report or acts on the list, and is announced once.
- Why: WCAG 4.1.3 (one announcement per message); plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-140 · minor · A reload of the list drops the older reports that were shown
- Area: Svelte (area report 4e, claim 4e-15)
- Where: ReportsView
- Evidence: `pm-web-app/src/lib/views/ReportsView.svelte:667-682`, `pm-web-app/src/lib/views/ReportsView.svelte:809-819`, `pm-web-app/src/lib/views/ReportsView.svelte:946`, `pm-web-app/src/lib/views/ReportsView.svelte:596`, `pm-web-app/src/lib/views/ReportsView.svelte:611`
- What the code does: `loadReports` sets `items` to the first page plus the retained rows; rows added by `loadOlder` are gone, while `olderShown` stays `true`. A reload follows every mark-all, an event without ids and every Retry of the error line.
- Expected: what the operator had loaded stays, or the design says that a reload returns to the first page.
- Why: the code's own statement at `ReportsView.svelte:649-651` (a list on screen is not replaced, to keep the scroll position); `doc/design/shared/reports.adoc:182` names the first-page reload only for mark-all, so the other two paths are undecided (see Questions).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-141 · minor · "Mark all shown read" stays active when the filter shows nothing
- Area: Accessibility in markup (area report 4e, claim 4e-16)
- Where: ReportsView header
- Evidence: `pm-web-app/src/lib/views/ReportsView.svelte:1265-1279`, `pm-web-app/src/lib/views/ReportsView.svelte:901`
- What the code does: the button renders while `items.length > 0`; the handler returns when `matchingItems.length === 0`, with no reason shown.
- Expected: the act is held back with its reason when nothing is shown.
- Why: web-code.md, Settled, Forms ("Submit disabled with its reason").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-142 · minor · A failed "mark read" after opening a report's plan, epic or project is never shown
- Area: Text sinks and script rules (area report 4e, claim 4e-17)
- Where: ReportsView `openDetail`
- Evidence: `pm-web-app/src/lib/views/ReportsView.svelte:1085`, `pm-web-app/src/lib/views/ReportsView.svelte:1091-1113`, `pm-web-app/src/lib/views/ReportsView.svelte:872-884`
- What the code does: `void markRead(item, …)` is followed by `navigateTo(...)`, which unmounts the view; the catch then writes `actionError` and `retryAction` into the destroyed component. `markRead`, `loadOlder` and `markAllShownRead` have no `isMounted` check, unlike `readMarksAgain` (`:793`).
- Expected: a failure of the read is shown where the operator is, or the report stays unread visibly on return.
- Why: pm-dev-frontend:javascript review rules ("A promise that is neither awaited, returned …, the caller carries on before the work has finished").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-143 · minor · A departure this client caused is announced as "resolved in another client", and a page-1 re-read after "Show more" names a wrong item
- Area: Platform (area report 6b, claim 6b-5)
- Where: `leftOf`, `departureOf`, `loadAttention` in `stores/attention.ts`; announced by the layout's live region
- Evidence: `pm-web-app/src/lib/stores/attention.ts:545-557`, `pm-web-app/src/lib/stores/attention.ts:436-448`, `pm-web-app/src/lib/views/InboxView.svelte:216`, `pm-web-app/src/routes/+layout.svelte:424-427`
- What the code does: only a decision answered here is exempt (`apiClient.takeLocalAnswer`). A hold, a setup or a credential item the operator resolved in this client leaves with `overview.needs.left` ("… was resolved in another client"). Separately, `loadAttention(1)` compares the items of all loaded pages against page 1 alone once the total shrank, so with two pages open the first page-2 item is reported as having left.
- Expected: the notice is spoken only for an item another client resolved, and names that item's kind.
- Why: `doc/design/shared/needs-and-find.adoc:50` ("An item resolved elsewhere leaves the list with a quiet notice once").
- Reachable: `InboxView.svelte:216` (`onAct` calls `loadAttention()` after "Show more" was used); any non-decision item resolved in this browser followed by `needs_operator.changed`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-144 · minor · The shell and the entry pages still draw the frame from before the agreed design: theme and language in the rail and on the pairing, revoked, listener-off and onboarding pages
- Area: Tokens and styles (area report 1, claim 1-4)
- Where: `NavRail.svelte`, `AppShell.svelte`, `TopBar.svelte`, `BottomBar.svelte`; every route
- Evidence: `pm-web-app/src/lib/shell/NavRail.svelte:181-205`, `pm-web-app/src/lib/shell/NavRail.svelte:209-219`, `pm-web-app/src/lib/shell/AppShell.svelte:111`, `pm-web-app/src/lib/shell/TopBar.svelte:148`, `pm-web-app/src/lib/shell/BottomBar.svelte:20-22`, `pm-web-app/src/lib/views/PairingView.svelte:178-183`, `pm-web-app/src/lib/views/PairingView.svelte:422-426`, `pm-web-app/src/lib/views/ListenerOffView.svelte:42-46`, `pm-web-app/src/lib/views/OnboardingView.svelte:388-391`, `pm-web-app/src/lib/views/OnboardingView.svelte:406-411`, `pm-web-app/src/lib/views/RevokedView.svelte:82-86`, `pm-web-app/src/lib/views/RevokedView.svelte:144-158`
- What the code does: the rail's foot holds a language toggle, the `ThemeChoice` radio group and the collapse control (icon `act.back`, rotated). The rail is `min-block-size: 100vh` with a ruled foot, neither sticky nor fading. `AppShell` renders `NavRail` on every state, pairing, revoked and onboarding included, and an unpaired browser gets no top bar at all.
- Expected: theme and language only at the first call and in the settings' tab _This browser_; the collapse control in the rail's head (32 × 32, the window-with-left-column icon); the rail ending below its last destination; no rail on a page that leads nowhere yet, with the brand in its top bar.
- Why: `doc/design/web-app/README.adoc:431` ("These two places carry the two choices, and no other page does, at any width"), `README.adoc:145`, `README.adoc:148`, `doc/design/web-app/entry.adoc:214`. All four lines are from `1d9cec723` (PLAN-43, docs only), so the code lags an agreed design rather than breaking an older one. I rated it minor for that reason; if no staged plan carries it, it is a major by its visible reach.
- Merged in: area 4b, "Pairing, listener-off and onboarding pages carry the theme and language choices the design forbids there": each page renders `<ThemeChoice>` and `<LocaleSwitch>` below 768 px. The comments say "from 768 px up the rail foot carries them". (claimed major; second look: lowered to minor: The code is as claimed: the three pages show `ThemeChoice` and `LocaleSwitch` below 768 px (hidden from 768 px by CSS), and the cited design lines forbid them at any width. But the rule is two days old and not built yet: the operator decided it on 2026-12-25 (ui-improvements-2/epic.md:381), PLAN-43 was a design review "no client code", and the first call that is to ask for both values does not exist in `pm-web-app/src` (the rail foot still carries `ThemeChoice`, NavRail.svelte:194). The implementation is the agreed plan A "controls and first call" of ui-improvements-3 (epic.md:98-100, with "the leftovers of the old controls"), agreed in content and waiting for decompose, not yet a staged plan file. Until that plan lands these controls are the only way a phone changes theme or language before pairing, so this is known planned work, not a defect a user is misled by.)
- Merged in: area 4e, "The revoked page carries the theme and the language choice below 768 px": `<div class="entry-preferences">` renders `ThemeChoice` and `LocaleSwitch`, hidden only from `min-width: 768px`. (claimed major; second look: lowered to minor: The code is as claimed and the three design lines say what the claim needs. But those lines are the first-call design that PLAN-43 (#995, a documents-only plan, landed 2026-12-27) wrote; its own spec records the present state as observed ("theme and language stand in NavRail's foot, and on a phone on the pairing, revoked, onboarding and closed-listener pages"), `entry.adoc` is `AGREED`, not `FINAL`, and the build is plan A "controls and first call" of ui-improvements-3, agreed and not yet staged. The page is the earlier design not yet rebuilt, on one page among four plus the rail; nobody is misled and no task is blocked.)
- Note: Planned work: plan A "controls and first call" of ui-improvements-3 (agreed, not staged). The second look lowered the two major claims of the areas (pairing/listener-off/onboarding pages; revoked page) to minor for that reason; they are merged here.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-145 · minor · `CredentialEntry` removes the focus ring from the field it focuses, announces no success, and colours its notice with the brand
- Area: Accessibility in markup (area report 2a, claim 2a-7)
- Where: `CredentialEntry.svelte`, `/settings` credentials tab and the providers-failed onboarding screen, on loopback
- Evidence: `pm-web-app/src/lib/components/CredentialEntry.svelte:25-30`, `pm-web-app/src/lib/components/CredentialEntry.svelte:192-194`, `pm-web-app/src/lib/components/CredentialEntry.svelte:121-123`, `pm-web-app/src/lib/components/CredentialEntry.svelte:203`
- What the code does: On mount it focuses the password field and sets `data-focus-quiet`, whose rule is `box-shadow: none` on `:focus-visible` until a key is pressed in the field. The "stored" notice is a plain `<p>` with no `role="status"` while the error has `role="alert"`. The notice text is `--color-brand`.
- Expected: The focused field shows the ring, the success line is a status, and it takes a text or success colour.
- Why: `doc/design/web-app/README.adoc:278` ("Focus is never hidden: every interactive element carries the `--focus-ring`") and WCAG 2.4.7; WCAG 4.1.3; `README.adoc:357` (brand is the primary act, the focus ring and the selected item only). No design document mentions a quiet focus (grep).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-146 · minor · A filled danger button stands in a plain Dialog
- Area: Tokens and styles (area report 2b, claim 2b-3)
- Where: `LanListenerModal`, from `SettingsView` (tab Access)
- Evidence: `pm-web-app/src/lib/components/LanListenerModal.svelte:91`, `pm-web-app/src/lib/components/LanListenerModal.svelte:11-16`
- What the code does: the footer of the `Dialog` renders `<Button variant="danger">` for _Turn the network access off_, while the component's own comment says the act "is the secondary one … and carries no danger colour".
- Expected: the act is a secondary button; a filled danger control is the confirming button of a `ConfirmDialog` only.
- Why: `doc/design/web-app/README.adoc:392` ("A danger control is filled only as the confirming button of a `ConfirmDialog`"); `doc/design/shared/paired-devices.adoc:54` ("nothing is lost").
- Reachable: Settings, tab Access, the listener dialogue while the listener is on.
- Status: new
- Old id: none
- Second look: reproduced as major by the second look (The footer of the plain `Dialog` draws `<Button variant="danger">` (a filled `--color-danger` button, at rest) for an act the design says loses nothing. README.adoc:392 and components.adoc:354 allow a filled danger control only as the confirming button of a `ConfirmDialog`. The component's own comment (:13-15) says "secondary … carries no danger colour", and `SettingsView` draws the same act as `secondary` (:1481-1482). A test pins the wrong variant (`btn--danger`, test :94). Only this half of the claim is a defect: asking first from a network session and not on loopback (:55-61) is what paired-devices.adoc:54-55 wants.) Lowered from major by the main run after the pre-filing read: the same rule (`doc/design/web-app/README.adoc:392`) is filed as minor for `SystemView`; a filled danger button in a plain dialog misleads nobody and blocks no task.
- Corrected by the second look: the title's second half ("opens a confirmation the design does not ask for…") is no finding and should be cut; add `LanListenerModal.test.ts:80-94` as the test that fixes the wrong variant.
- Cluster: C5

### WC-147 · minor · The error after a failed turn-off is the label of the act
- Area: Text sinks and script rules (area report 2b, claim 2b-6)
- Where: `LanListenerModal`
- Evidence: `pm-web-app/src/lib/components/LanListenerModal.svelte:50-52`
- What the code does: `catch { error = $t('entry.lan.turn_off'); }` puts "Turn the network access off" into the `role="alert"` paragraph; the failure's code is discarded.
- Expected: the sentence of the error (`displayError` / `actFailureText`, as `LocalChangesDiffPreview.svelte:63` does).
- Why: `ErrorState.svelte:12-13` and README principle "Every check reports back" (`doc/design/web-app/README.adoc:44`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-148 · minor · The cleanup's _Delete_ is a visible primary button, the kept items are a tab, and _Release all_ asks nothing
- Area: Tokens and styles (area report 4a, claim 4a-7)
- Where: `CleanupView`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:687-696`, `pm-web-app/src/lib/views/CleanupView.svelte:495-504`, `pm-web-app/src/lib/views/CleanupView.svelte:714-716`, `pm-web-app/src/lib/views/CleanupView.svelte:331-344`
- What the code does: _Delete_ is `variant="primary"` in the action bar; the kept list is the second of two `Tabs`; _Release all_ calls `handleReleaseKept(true)` at once. The durations and the residue figures of `CleanupJob` are drawn nowhere in the view.
- Expected: _Delete…_ as an entry of the overflow menu in the danger text colour, the kept list below the details, a short confirmation before _Release all_, and the durations and residue figures in the view.
- Why: `doc/design/web-app/view-layouts.adoc:91-96`, `doc/design/shared/cleanup.adoc:189`, `:121`, `:172`; `doc/design/web-app/README.adoc:392`.
- Note: The placement of _Delete_ depends on question 5; the rest stands without it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-149 · minor · The cleanup does not follow the cleanup's own events
- Area: Svelte (area report 4a, claim 4a-8)
- Where: `CleanupView`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:57-63`, `pm-api/src/main/java/de/planmarshall/api/event/EventName.java:85-94`
- What the code does: the subscription acts on identity-mark events only; `cleanup.job_opened`, `cleanup.decided`, `cleanup.progress` and `cleanup.done` are ignored, so a job decided on another device stays on screen with live buttons.
- Expected: the view follows the four events.
- Why: `doc/design/shared/cleanup.adoc:247`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-150 · minor · Lists without a key, and one keyed by a text that can repeat
- Area: Svelte (area report 4a, claim 4a-12)
- Where: `CleanupView`, `CompletionReportView`, `EpicDecompositionView`, `DecompositionReviewView`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:616`, `pm-web-app/src/lib/views/CleanupView.svelte:633`, `pm-web-app/src/lib/views/CleanupView.svelte:727`; `pm-web-app/src/lib/views/CompletionReportView.svelte:411`, `pm-web-app/src/lib/views/CompletionReportView.svelte:429`, `pm-web-app/src/lib/views/CompletionReportView.svelte:447`, `pm-web-app/src/lib/views/CompletionReportView.svelte:465`, `pm-web-app/src/lib/views/CompletionReportView.svelte:547`, `pm-web-app/src/lib/views/CompletionReportView.svelte:593`, `pm-web-app/src/lib/views/CompletionReportView.svelte:617`, `pm-web-app/src/lib/views/CompletionReportView.svelte:648`; `pm-web-app/src/lib/views/EpicDecompositionView.svelte:454`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:506`; `pm-web-app/src/lib/views/DecompositionReviewView.svelte:220`
- What the code does: the cleanup's projects, items and kept items carry `CheckField` components and are reloaded after a delete or a release, without a key. `EpicDecompositionView:506` keys the conflicts of a plan by `conflict.message`; two findings with the same message on one plan are a duplicate key.
- Expected: each list keyed by the id its items have (`project_id`, `item.id`, `item_id`), and no key that can repeat.
- Why: svelte-core-bestpractices, "Each blocks".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-151 · minor · `||` where zero is a value, and a failed read told as "nothing kept"
- Area: Text sinks and script rules (area report 4a, claim 4a-14)
- Where: `CleanupView`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:337`, `pm-web-app/src/lib/views/CleanupView.svelte:172`, `pm-web-app/src/lib/views/CleanupView.svelte:721-724`
- What the code does: `res.released_count || (all ? keptItems.length : ids.length)` reports the selected number when the runtime released 0. A failed read of the kept list becomes `{ items: [] }`, and the tab then says "Nothing is kept for good" with the count 0.
- Expected: 0 stays 0, and a failed read is not shown as an empty list.
- Why: pm-dev-frontend:javascript review rule on `||` defaults; `doc/design/web-app/view-layouts.adoc:68` ("a figure that is not measured says so and never shows a zero") by analogy.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-152 · minor · A stale failure stays beside a success, and the acts stay live after the decision
- Area: Svelte (area report 4a, claim 4a-15)
- Where: `CleanupView`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:307-329`, `pm-web-app/src/lib/views/CleanupView.svelte:508-518`, `pm-web-app/src/lib/views/CleanupView.svelte:676-698`, `pm-web-app/src/lib/views/CleanupView.svelte:90-96`
- What the code does: `handleRemind` and `handleIgnore` never clear `actionError`, so a retry that succeeds shows the success and the old failure together. Neither has an in-flight guard, and during the 1.5 s before `leaveForSystem` navigates all three acts of the decided job can still be pressed.
- Expected: one message for the last act, and no act on a job that was just decided.
- Why: plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-153 · minor · Hand-made cards, notices, tags and a table beside the components that exist
- Area: Tokens and styles (area report 4a, claim 4a-20)
- Where: `CleanupView`, `EpicDecompositionView`, `DecisionView`, `CompletionReportView`
- Evidence: `pm-web-app/src/lib/views/CleanupView.svelte:794-800` (.card, while `pm-web-app/src/lib/components/Card.svelte` exists and CompletionReportView uses it), `pm-web-app/src/lib/components/Card.svelte:943-959` (.notice-alert), `pm-web-app/src/lib/components/Card.svelte:536-538` (empty state without EmptyState); `pm-web-app/src/lib/views/EpicDecompositionView.svelte:446`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:493`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:751-756` (.badge, .plan__tag); `pm-web-app/src/lib/views/DecisionView.svelte:2111-2115`, `pm-web-app/src/lib/views/DecisionView.svelte:2926-2935`; `pm-web-app/src/lib/views/CompletionReportView.svelte:545-576` (a <table> with no header cells beside two DataTables)
- What the code does: each view draws its own version. `EpicDecompositionView:446` also prints `cut.status` as the wire sends it.
- Expected: `Card`, `EmptyState`, `ErrorState`/`FormStatus`, the tag family and `DataTable`.
- Why: `doc/design/web-app/README.adoc:213` ("Only the tag family draws a tag"), `components.adoc` (closed vocabulary); WCAG 1.3.1 for the table without headers.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-154 · minor · Pairing: the focus is lost when a pairing attempt fails
- Area: Accessibility in markup (area report 4b, claim 4b-20)
- Where: `PairingView`, `/pair`
- Evidence: `pm-web-app/src/lib/views/PairingView.svelte:117-177`, `pm-web-app/src/lib/views/PairingView.svelte:146`, `pm-web-app/src/lib/views/PairingView.svelte:172`
- What the code does: while `isPairing` the whole form is unmounted for the spinner and mounted again on failure. The focused field or button is destroyed, and nothing puts the focus back, so it lands on the document. `disabled={isPairing}` (146) and `loading={isPairing}` (172) sit inside the `{:else}` of `isPairing` and can never be true.
- Expected: after a refused code the focus stands in the code field; the dead props go.
- Why: WCAG 2.4.3; a11y-enforcer, focus management; web-code.md, dead code. The error itself is announced (`FieldError` has `role="alert"`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-155 · minor · Listener-off: the button is labelled with a state and turns busy on every timer retry
- Area: Accessibility in markup (area report 4b, claim 4b-21)
- Where: `ListenerOffView`
- Evidence: `pm-web-app/src/lib/views/ListenerOffView.svelte:24-26`, `pm-web-app/src/lib/views/ListenerOffView.svelte:70-72`
- What the code does: the button's label at rest is `web.offline.reconnecting` ("Reconnecting …"). `loading={isReconnecting}` also follows the loop's own retries, so the button becomes natively disabled each time the quiet timer fires, also while it has the focus.
- Expected: an imperative label for the act, and a busy state for the operator's own click only.
- Why: `README.adoc:42` ("A button is labelled with what it does"), `:332`. The pack has no imperative key for this act (`common.en.properties:163-166`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-156 · minor · Revoking this browser writes its own revocation record, without the moment, so the page can show the unknown-reason line
- Area: Svelte (area report 4e, claim 4e-4)
- Where: SettingsView `confirmRevoke` to RevokedView
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:433-447`, `pm-web-app/src/lib/views/RevokedView.svelte:49-52`, `pm-web-app/src/lib/stores/runtime.ts:914-925`
- What the code does: after the revoke answers, the view sets `revokedInfo` to `{ reason: 'device_revoked', revoked_by: deviceLabel, details: … }` with no `revoked_at`; `resolveReason` returns `web.revoked.reason.unknown` when `!actor || !time`. The write has no `isMounted` guard, so it also replaces a record that `stream.closed` delivered first. `details` is read nowhere.
- Expected: the page shows the revocation the runtime reported.
- Why: `doc/design/web-app/entry.adoc:182` ("lands here with the revocation the runtime reported; the wire carries one actor, so the line names the actor it sends").
- Reachable: `/settings?tab=access`, _Revoke_ on the row marked "this one", confirm. Which record ends up shown depends on the order of the response and the stream event; not run, so rated minor.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-157 · minor · Results of acts in the settings are inserted as plain paragraphs, not as status messages
- Area: Accessibility in markup (area report 4e, claim 4e-5)
- Where: SettingsView: the page notice, the listener notice, the token notice
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:1184-1186`, `pm-web-app/src/lib/views/SettingsView.svelte:1498-1500`, `pm-web-app/src/lib/views/SettingsView.svelte:1577-1579`
- What the code does: `{#if notice}<p class="notice-text">{notice}</p>{/if}` and its two siblings arrive with their text and carry no `role="status"`. The saves of the two forms are covered by `FormStatus`; "Withdrawn: you will be asked again next time.", "The network listener is off …" and the stored-token line are not.
- Expected: a result that does not take the focus is announced through a live region that is already in the document, as `FormStatus` does.
- Why: WCAG 4.1.3 Status Messages; `pm-web-app/src/lib/components/FormStatus.svelte:13-16` states the app's own rule.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-158 · minor · The page's error and notice line outlives a change of tab
- Area: Svelte (area report 4e, claim 4e-6)
- Where: SettingsView
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:126-128`, `pm-web-app/src/lib/views/SettingsView.svelte:1181-1186`, `pm-web-app/src/lib/views/SettingsView.svelte:883-890`
- What the code does: `error` and `notice` are drawn above every panel and `chooseTab` clears neither, so the retention minimum sentence or "Saved" of one tab stands above another tab.
- Expected: a message stands with the form it belongs to.
- Why: components-fields rule quoted in `pm-web-app/src/lib/components/FormStatus.svelte:10-11` (the result line of a form stands with that form).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-159 · minor · Renaming a device has no Enter, no Escape, takes no focus and gives none back
- Area: Accessibility in markup (area report 4e, claim 4e-7)
- Where: SettingsView, tab Access, the device row
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:360-378`, `pm-web-app/src/lib/views/SettingsView.svelte:1409-1429`
- What the code does: `startRename` swaps the label for a `TextField` without moving the focus into it (the act button that held the focus is replaced); the field has no `onkeydown`, so Enter does nothing; Save and Cancel remove the buttons that hold the focus. An empty name makes `saveRename` return silently (`:367`) with the button enabled.
- Expected: the field takes the focus, Enter saves (not during composition), Escape cancels, the focus returns to the row's act, and an unusable Save says why.
- Why: WCAG 2.4.3 Focus Order; web-code.md "Settled for the web code", Forms ("Submit disabled with its reason"); RecipeReadyView shows the app's own pattern with `isConfirmingEnter` (`pm-web-app/src/lib/views/RecipeReadyView.svelte:36-42`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-160 · minor · Five lists of the settings are not keyed
- Area: Svelte (area report 4e, claim 4e-8)
- Where: SettingsView
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:1225`, `pm-web-app/src/lib/views/SettingsView.svelte:1406`, `pm-web-app/src/lib/views/SettingsView.svelte:1520`, `pm-web-app/src/lib/views/SettingsView.svelte:1548`, `pm-web-app/src/lib/views/SettingsView.svelte:1606`
- What the code does: `{#each devices as device}` and four more have no key. The devices list loses rows through `device.revoked` events (`:239-244`) while a row can hold the focus or an open act, so the DOM of a row is reused for another device.
- Expected: each list keyed by its id (`device_id`, `aspect`, `key`, consent kind with its project).
- Why: svelte-core-bestpractices, Each blocks ("Prefer to use keyed each blocks"); web-code.md, Lenses ("lists without a key").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-161 · minor · The section act of the devices keeps the language it was first drawn in
- Area: Svelte (area report 4e, claim 4e-9)
- Where: SettingsView, tab Access
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:530`, `pm-web-app/src/lib/views/SettingsView.svelte:510-518`, `pm-web-app/src/lib/views/SettingsView.svelte:569-570`
- What the code does: `$: sectionActs = DEVICE_ACTS.this_device.filter(…).map(barAct)` reads `$t` only inside `barAct`, so the legacy reactive statement has no dependency on the language and runs once. The view stays mounted while the tab This browser changes the language. `revokeTitleText` and `revokeConsequenceList` likewise follow only `pendingRevokeTarget`, not the device count they print. The comment at `:631-632` names this trap for another statement.
- Expected: a label follows the language, and the dialog's count follows the list.
- Why: svelte-core-bestpractices, `$derived` and "Avoid legacy features" (`$:` statements).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-162 · minor · Save, withdraw and "turn the listener off" can be sent twice
- Area: Svelte (area report 4e, claim 4e-10)
- Where: SettingsView
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:831-841`, `pm-web-app/src/lib/views/SettingsView.svelte:880-931`, `pm-web-app/src/lib/views/SettingsView.svelte:456-465`, `pm-web-app/src/lib/views/SettingsView.svelte:1031-1053`, `pm-web-app/src/lib/views/SettingsView.svelte:870-876`
- What the code does: none of these acts keeps a running flag; the buttons stay enabled while the request runs and the shortcut `sheet.save` calls the save again. `confirmRevoke` (`:403`) and `saveToken` (`:1070`) do guard. A second save aimed at the same revision ends as a conflict line against the operator's own first save.
- Expected: an act that runs refuses its repeat and shows that it runs.
- Why: pm-dev-frontend:javascript review rules (unawaited work the caller carries on past); the view's own pattern at `SettingsView.svelte:403`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-163 · minor · On the phone the devices table hides two columns instead of becoming rows of labelled pairs
- Area: Tokens and styles (area report 4e, claim 4e-11)
- Where: SettingsView, tab Access
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:2215-2225`, `pm-web-app/src/lib/views/SettingsView.svelte:1396-1460`
- What the code does: below 767 px the columns "paired" and "last used" get `display: none`. The table is drawn by hand beside `DataTable.svelte`.
- Expected: every column stays readable on the phone as a labelled pair.
- Why: `doc/design/web-app/README.adoc:272` ("a table becomes a list of rows, each row a labelled pair"); guide `responsive-table` (stacked layout with injected labels; its `@container` and sticky parts are Baseline widely available).
- Note: Depends on question 6 (a table on a phone); if the scroll area is decided as the phone form, this finding falls.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-164 · minor · Values that bypass the tokens, and one weight outside the type scale
- Area: Tokens and styles (area report 4e, claim 4e-19)
- Where: SettingsView, RevokedView, RecipeReadyView, ReportsView
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:1891`, `pm-web-app/src/lib/views/SettingsView.svelte:1942`, `pm-web-app/src/lib/views/SettingsView.svelte:1976`, `pm-web-app/src/lib/views/SettingsView.svelte:2031`, `pm-web-app/src/lib/views/SettingsView.svelte:2166`, `pm-web-app/src/lib/views/SettingsView.svelte:2200`, `pm-web-app/src/lib/views/SettingsView.svelte:2210`, `pm-web-app/src/lib/views/SettingsView.svelte:2133`, `pm-web-app/src/lib/views/RevokedView.svelte:136`, `pm-web-app/src/lib/views/RevokedView.svelte:162`, `pm-web-app/src/lib/views/RevokedView.svelte:177`, `pm-web-app/src/lib/views/RecipeReadyView.svelte:173`, `pm-web-app/src/lib/views/RecipeReadyView.svelte:202`, `pm-web-app/src/lib/views/ReportsView.svelte:1878`
- What the code does: `font-weight: 700` for the settings title (the scale ends at 600); `font-weight: 600` as a literal in three files while ReportsView uses `var(--weight-semibold)`; `line-height: 1.5` and `1.4`, `max-width: 600px`, `padding: 1px` as literals. RecipeReadyView gives some tokens a fallback (`var(--space-3, 0.75rem)`, `:144`, `:149`) and others none.
- Expected: weights, line heights and measures from the tokens.
- Why: `doc/design/web-app/README.adoc:328` (weights 400, 500, 600 as `--weight-*`, a line height per size as `--line-height-*`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-165 · minor · The Copy button of the stopped page does nothing over plain HTTP and never reports a failure
- Area: Platform (area report 4f, claim 4f-8)
- Where: `SystemView.copyCommand`, stopped panel
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:504-515`, `pm-web-app/src/lib/views/SystemView.svelte:915-919`, `pm-web-app/src/lib/chat/client.ts:164-193`
- What the code does: `if (!navigator.clipboard) return;` and a `catch { return; }` leave the button without effect or message where the page is not served securely (the LAN listener) or the write is refused. `copyToClipboard` in `chat/client.ts` and `Chip.svelte:36-46` already carry the selection fallback. The success text is cleared by an uncancelled `setTimeout` of 3000 ms that can also wipe a later `actionSuccess` and is not cleared on destroy. The shown command comes from `system.stopped.command`, the copied one from a literal.
- Expected: the one copy routine of the app, with the failure shown, and the copied text the one that is shown.
- Why: guide `copy-button` ("clipboard access can be denied: show the failure too, not only announce it"; Async Clipboard is Baseline widely available but secure-context only); svelte-core-bestpractices (a timer without its cleanup).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-166 · minor · The stopped page promises to connect again by itself, but SystemView has no retry and its button is labelled "Reconnecting …"
- Area: Svelte (area report 4f, claim 4f-9)
- Where: `SystemView`, stopped panel
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:905-926`, `pm-web-app/src/lib/views/UnreachableView.svelte:21-29`
- What the code does: the panel prints `system.stopped.how` ("This page connects again by itself once it runs.") and a primary button whose label is the progress text `web.offline.reconnecting`; the view starts no timer. `UnreachableView` uses `createReconnectLoop`, `SystemView` does not. The panel sits behind `isLoading && !snapshot` and `loadError && !snapshot`, so `/system` opened while `isStopped` and without a snapshot shows the skeleton or the error state, not the stopped page.
- Expected: the stopped page retries quietly and its button names an act.
- Why: `doc/design/shared/system.adoc:255` ("It tries again every five seconds, quietly"); `doc/design/web-app/README.adoc:332` (a button is an imperative with its object). Not checked: whether the event stream's own reconnect clears `isStopped` (see Questions).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-167 · minor · Whole panels with headings and buttons are live regions
- Area: Accessibility in markup (area report 4f, claim 4f-16)
- Where: `SystemView`, upgrade panels; `UnreachableView`
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:803`, `pm-web-app/src/lib/views/SystemView.svelte:850-853`, `pm-web-app/src/lib/views/SystemView.svelte:874`, `pm-web-app/src/lib/views/UnreachableView.svelte:32`
- What the code does: `role="status"` sits on the progress section (an `<h2>`, six steps, two buttons), so each step change re-reads the panel. `role="alert"` and `role="status"` sit on sections that hold buttons. `UnreachableView` puts `role="alert"` on the container of its `<h1>`.
- Expected: the live region holds the sentence that changed; the controls stand outside it.
- Why: a11y-enforcer ("no ARIA is better than wrong ARIA"); guide `copy-button` (keep the live region outside controls); WCAG 4.1.3.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-168 · minor · Words and figures of the System view that bypass the catalogue and the locale
- Area: Text sinks and script rules (area report 4f, claim 4f-17)
- Where: `SystemView`
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:971-973`, `pm-web-app/src/lib/views/SystemView.svelte:1026`, `pm-web-app/src/lib/views/SystemView.svelte:534`, `pm-web-app/src/lib/views/SystemView.svelte:699`, `pm-web-app/src/lib/views/SystemView.svelte:651`, `pm-web-app/src/lib/views/SystemView.svelte:913`, `pm-web-app/src/lib/views/SystemView.svelte:917`
- What the code does: the literal `· build {build_date}` with the raw date; `{cpu_percent} %` and `String(model.calls_count)` without the locale while the tokens beside them use `formatSplit(…, $currentLocale)`; the group name `'unknown'` for a model without a role; the command as a literal twice.
- Expected: every word from the catalogue, every figure and date through `display/format`.
- Why: `doc/design/web-app/README.adoc:46` (same texts from the same catalogue); `web-code.md` settled row "Durations and dates".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-169 · minor · Font weights and sizes that bypass the tokens; physical properties; viewport queries on parts
- Area: Tokens and styles (area report 4f, claim 4f-18)
- Where: `StartView`, `SystemView`, `UnreachableView` style blocks
- Evidence: `pm-web-app/src/lib/views/StartView.svelte:1939`, `pm-web-app/src/lib/views/StartView.svelte:1997`, `pm-web-app/src/lib/views/StartView.svelte:2020`, `pm-web-app/src/lib/views/StartView.svelte:2029`, `pm-web-app/src/lib/views/StartView.svelte:2113`, `pm-web-app/src/lib/views/StartView.svelte:2124`, `pm-web-app/src/lib/views/StartView.svelte:2129`, `pm-web-app/src/lib/views/SystemView.svelte:1394`, `pm-web-app/src/lib/views/SystemView.svelte:1444`, `pm-web-app/src/lib/views/SystemView.svelte:1450`, `pm-web-app/src/lib/views/SystemView.svelte:1492`, `pm-web-app/src/lib/views/SystemView.svelte:1521-1522`, `pm-web-app/src/lib/views/SystemView.svelte:1581`, `pm-web-app/src/lib/views/SystemView.svelte:1624`, `pm-web-app/src/lib/views/SystemView.svelte:1630`, `pm-web-app/src/lib/views/SystemView.svelte:1635`, `pm-web-app/src/lib/views/SystemView.svelte:1644`, `pm-web-app/src/lib/views/SystemView.svelte:1389`, `pm-web-app/src/lib/views/SystemView.svelte:1434`, `pm-web-app/src/lib/views/SystemView.svelte:1480-1481`, `pm-web-app/src/lib/views/SystemView.svelte:1555`, `pm-web-app/src/lib/views/SystemView.svelte:1628`, `pm-web-app/src/lib/views/SystemView.svelte:1642`, `pm-web-app/src/lib/views/UnreachableView.svelte:52`, `pm-web-app/src/lib/views/UnreachableView.svelte:67`
- What the code does: `font-weight: 500/600/700` as literals (700 is not in the weight scale at all); `min-width: 80px`; `var(--space-4, 1rem)` with a literal fallback; `width`, `margin-bottom`, `border-bottom`, `padding-bottom`, `min-height: 60vh`, `max-width` beside logical properties in the same blocks; `@media (max-width: 640px)` for the two choices inside the wizard's column, a width that is no breakpoint of the design. `UnreachableView` shows the agreed form (`var(--weight-semibold)`, `@container`).
- Expected: `--weight-*` tokens, logical properties, and a container query for a part inside a column.
- Why: `doc/design/web-app/README.adoc:166`, `:328` (weights 400/500/600), `:276` (a part in a column switches on its host's width); pm-dev-frontend:css.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-170 · minor · SystemView draws cards, notices and a key-value list of its own, and a filled danger button outside ConfirmDialog
- Area: Tokens and styles (area report 4f, claim 4f-19)
- Where: `SystemView`
- Evidence: `pm-web-app/src/lib/views/SystemView.svelte:1459-1468`, `pm-web-app/src/lib/views/SystemView.svelte:1503-1529`, `pm-web-app/src/lib/views/SystemView.svelte:1639-1655`, `pm-web-app/src/lib/views/SystemView.svelte:746-756`, `pm-web-app/src/lib/views/SystemView.svelte:784-790`, `pm-web-app/src/lib/views/SystemView.svelte:1266-1275`, `pm-web-app/src/lib/views/SystemView.svelte:1347-1349`
- What the code does: `.card`, `.metrics-list`/`.metric-row` and `.notice-alert` are local rebuilds although `Card.svelte` and `KeyValueList.svelte` exist (used by `CleanupView`, `CompletionReportView`). The upgrade consent is a plain `Dialog danger` with a `Button variant="danger"`. The panel's Upgrade button is disabled without `disabledReason`; the reason stands in a paragraph below.
- Expected: the vocabulary's components, and the disabled act carrying its reason.
- Why: `doc/design/web-app/README.adoc:392` ("A danger control is filled only as the confirming button of a `ConfirmDialog`"); `web-code.md` (component rebuilt beside the original; "Submit disabled with its reason"). See Questions for the consent dialog.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-171 · minor · The reload after an upgrade does not release itself when the text is sent or its field goes away
- Area: Platform (area report 6b, claim 6b-6)
- Where: `startUnsentInputTracking` in `stores/unsentInput.ts`, read by `SystemView`
- Evidence: `pm-web-app/src/lib/stores/unsentInput.ts:52-57`, `pm-web-app/src/lib/views/SystemView.svelte:277-283`
- What the code does: `hasUnsentInputStore` is recomputed only on `input` and `change` events. A field emptied by code after a send (a bound value set to `''` fires no `input` event), or removed from the DOM, leaves the store at `true`. The effect that the comment says ends the wait "once the operator sends or clears it" does not run until the next keystroke anywhere.
- Expected: the store follows what the document holds, so the held reload proceeds when the text is sent.
- Why: the behaviour the caller states at `SystemView.svelte:277-278`; the store's own contract at `unsentInput.ts:16`.
- Reachable: an upgrade finishes while a chat or answer field holds text; the operator sends it. The reload waits until "Load again" is pressed (the forced path at `SystemView.svelte:257-258`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-172 · minor · "Default" on an unticked harness is a button that does nothing, and the line that names the new default is missing
- Area: Svelte (area report 2b, claim 2b-4)
- Where: `HarnessChoice`, rendered by `HarnessChooseScreen` (machine onboarding, step harnesses; later run from the settings)
- Evidence: `pm-web-app/src/lib/components/HarnessChoice.svelte:254-262`, `pm-web-app/src/lib/components/HarnessChoice.svelte:134-139`, `pm-web-app/src/lib/components/HarnessChoice.svelte:120-125`
- What the code does: the `Default` button is drawn for every row with `canChoose`, ticked or not; `makeDefault` returns without effect unless `chosen.includes(id)`. Unticking the default silently moves it to `chosen[0]`; the catalogue key `onboard.harness.choose.new_default` (`pm-api/src/main/resources/messages/onboarding.en.properties:42`) is used nowhere in `src`.
- Expected: the default is offered among the ticked rows only, and a moved default is said under the list.
- Why: `doc/design/web-app/onboarding.adoc:200` ("*Default* is a choice among the ticked rows; unticking the default makes the first ticked row the default, and the line under the list says so"); `doc/design/web-app/components.adoc:383` (disabled always with its reason, never a control without effect).
- Reachable: onboarding step harnesses with two eligible harnesses: untick one, press its `Default`.
- Status: new
- Old id: none
- Second look: lowered from major: Both halves are true: the _Default_ button is drawn for every eligible row, ticked or not (:254-262), `makeDefault` does nothing for an unticked row (:134-139), and `onboard.harness.choose.new_default` is used nowhere in `pm-web-app/src`. The effect is small: every harness that can run workers starts ticked (:44-52), so the dead button appears only after the operator unticks a row; and the moved default is always named by the primary button (`Check 1 harness, OpenCode the default`, :179-183). Nobody is misled about the default and the task needs no detour; it costs a second look. It stays a deviation from onboarding.adoc:200 (choice among ticked rows only; the line under the list).
- Corrected by the second look: components.adoc:383 says "Disabled: always with its reason, never only greyed out"; it does not say "never a control without effect". The rule that carries the finding is onboarding.adoc:200 alone.
- Cluster: C6

### WC-173 · minor · Add and Record are disabled without their reason
- Area: Accessibility in markup (area report 3a, claim 3a-12)
- Where: `ModelsChoice` in `ModelsScreen`
- Evidence: `pm-web-app/src/lib/components/ModelsChoice.svelte:426-434`, `pm-web-app/src/lib/components/ModelsChoice.svelte:450-458`
- What the code does: both buttons pass `disabled` and no `disabledReason`, so `Button` disables them natively and they leave the tab order. `PrAdoptPanel` and `PlanSettingsModal` pass the reason.
- Expected: a disabled submit names why.
- Why: web-code.md "Settled" row Forms ("Submit disabled with its reason"); `doc/design/web-app/components-fields.adoc:89` ("Disabled is muted and says why").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-174 · minor · The step bar has seven steps; the design has eight, with ② Ecosystems
- Area: Completeness against the design (area report 3b, claim 3b-7)
- Where: `StepBar`, rendered by `OnboardingView` at `/onboarding`
- Evidence: `pm-web-app/src/lib/components/StepBar.svelte:11`, `pm-web-app/src/lib/components/StepBar.svelte:18-26`, `pm-web-app/src/lib/components/StepBar.svelte:70`, `pm-web-app/src/lib/stores/runtime.ts:315-328`
- What the code does: the bar hard-codes Language, Harnesses, Models, Roles, Credentials, Providers, Plans (1 to 7) and Done. There is no Ecosystems step, and `deriveStepFromState` maps an `ecosystems.*` state to step 1, so the bar would mark Language active there. No file of `pm-web-app/src` names `ecosystems`.
- Expected: the eight sub-workflows in the design's order, so the web bar and the terminal's `[4/8] Models` agree.
- Why: `doc/design/web-app/onboarding.adoc:45` ("the eight sub-workflows of `onboard.*`"), `:137-139` (② Ecosystems, shown "in the frame of every step"), `:56` (terminal `[4/8] Models`).
- Reachable: `/onboarding` always shows seven numbered steps. Whether the runtime already reports `ecosystems.*` states was not checked (see Questions).
- Note: The whole step is unbuilt (catalogue, terminal, mock at seven steps); it is a feature gap (UC-ONB-11) for a plan, no staged plan carries it.
- Status: new
- Old id: none
- Second look: lowered from major: true as read: the bar has seven steps and the design (AGREED) eight with ② Ecosystems. But the whole step is unbuilt in this repository, not only the bar: the catalogue has no `onboard.step.ecosystems`, the terminal prints `[n/7]` (StateDialogue.java:1298), no screen exists, and the mock serves no `ecosystems.*` state. So web and terminal agree today (seven each), and the part "Language would be marked active on `ecosystems.*`" cannot be reached against any state served here. It is a gap of the feature (UC-ONB-11, kit.adoc#ecosystems) that belongs in a plan, not a reachable defect of StepBar. No staged plan and no ledger decision carries it; that is worth saying in the finding.
- Cluster: C6

### WC-175 · minor · Touch targets of the step bar below 2.75rem on the phone
- Area: Accessibility in markup (area report 3b, claim 3b-16)
- Where: `StepBar`, `/onboarding`
- Evidence: `pm-web-app/src/lib/components/StepBar.svelte:129-144`, `pm-web-app/src/lib/components/StepBar.svelte:203-207`, `pm-web-app/src/lib/components/StepBar.svelte:221-229`
- What the code does: the done-step button and the summary's close button have no minimum size; the phone rule only shrinks the text.
- Expected: at least 2.75rem high below 768 px.
- Why: `doc/design/web-app/README.adoc:278`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-176 · minor · `ProjectOnboardingView` reads its props once: a changed `projectId`/`onboardingId` loads nothing
- Area: Svelte (area report 4c, claim 4c-6)
- Where: `ProjectOnboardingView.svelte`; rendered unkeyed by `OnboardingView.svelte:393-396` from `selectedProjectId`/`selectedOnboardingId`
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:52`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:131`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:176-181`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:167`
- What the code does: `load()` runs in `onMount` only. `activeProjectId` is derived from the prop and so follows a change at once, while `run`, `identityDraft` (its key at 167 holds no project id) and `beingAdded` stay those of the previous run; a step act would then address the new project with the old run's values.
- Expected: a changed prop reads the run it names, or the caller keys the view.
- Why: `svelte-core-bestpractices`, `$props`: "Treat props as though they will change".
- Reachable: not shown. I found no in-app way from one onboarding address directly to another (the explorer lies between), so this is a pattern, not a met defect; history Back/Forward between two onboarding addresses would do it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-177 · minor · Checkout, identity and chat fields stand in no `<form>`: Enter does nothing
- Area: Platform (area report 4c, claim 4c-10)
- Where: `ProjectOnboardingView.svelte`: checkout step, step 2, chat dialog
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:824-845`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:861-879`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1114-1129`
- What the code does: a `TextField` and a `Button` with `on:click` side by side, no form element and no key handler; the only way to send is the pointer or tabbing to the button.
- Expected: the field and its submit act are a form, so Enter submits (and composition is handled by the platform).
- Why: modern-web-guidance `forms`: "DO use the `<form>` element to wrap interactive controls for data collection", "`<button type="submit">`"; `<form>` is Baseline widely available.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-178 · minor · Step links: every link id becomes a button, with the raw id as a fallback label
- Area: Text sinks and script rules (area report 4c, claim 4c-14)
- Where: `ProjectOnboardingView.svelte`, step card acts
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:648-661`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1053-1063`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1065-1072`
- What the code does: `linkIds()` returns all keys of `run.links` and each is drawn as a button that calls `applyStep(id)` with an empty body, `set` and `chat` included where the runtime lists them beside the view's own Save and chat acts. `linkLabel` detects a missing catalogue entry by `label === key` and then prints `id.replaceAll('_', ' ')`. The _Continue_ button binds `loading={isSubmitting}`, which `continueRun` never sets.
- Expected: only the links that are acts of the step, each named from the catalogue (`hasMessage` is the app's test for a key), and a busy state on the act that is running.
- Why: `doc/design/shared/texts-and-languages.adoc` (texts come from the catalogue); `PlanView.svelte:2177` uses `hasMessage` for the same question.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-179 · minor · Measuring by window `resize` and an observer rebuilt on every plan refresh
- Area: Svelte (area report 4c, claim 4c-15)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:176-181`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:193-206`; `pm-web-app/src/lib/views/PlanView.svelte:607-624`
- What the code does: the step line's overflow is measured on `window` resize and in an effect; a width change without a window resize (the rail folding, a font load) is not seen, and the listener is added in `onMount` instead of `<svelte:window>`. In the plan view the `ResizeObserver` effect depends on `plan`, which is reassigned on every process read, so the observer is disconnected and created again on each runtime event.
- Expected: the element itself is observed, once per element.
- Why: `svelte-core-bestpractices` (Events: "Avoid using `onMount` or `$effect` for this"; effects as an escape hatch, `{@attach}` for element-bound observers); settled layout rule "a part inside a column uses `@container`".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-180 · minor · The speech form names an empty required field only after the click, and checks while typing after it
- Area: Platform (area report 5, claim 5-4)
- Where: `SpeechScreen.svelte` for `roles.speech`
- Evidence: `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:44`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:102-112`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:163`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:182`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:209`
- What the code does: the submit is never disabled; `attempted` gates every error, so an empty model file or provider member is named only after *Allow*. After the first attempt `providerError(field)` runs on every input.
- Expected: the submit disabled with its reason while a required value is empty, and format checked on leaving the field and on submit.
- Why: `doc/design/web-app/components-fields.adoc:105` ("Every form follows this; none waits for the click to say a field is empty") and `:106` ("never while typing"); web-code.md settled row "Forms". MWG `required-field-feedback` (not retrieved) asks for feedback after interaction, which the design overrides.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-181 · minor · A primary act falls back to "the last link", whatever that link is
- Area: Text sinks and script rules (area report 5, claim 5-5)
- Where: Consent, HarnessChoose, Language, Models, Providers, Defaults and Roles screens
- Evidence: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte:16-17`, `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte:29`, `pm-web-app/src/lib/views/onboarding/LanguageScreen.svelte:16`, `pm-web-app/src/lib/views/onboarding/ModelsScreen.svelte:52`, `pm-web-app/src/lib/views/onboarding/ProvidersScreen.svelte:23`, `pm-web-app/src/lib/views/onboarding/DefaultsScreen.svelte:215`, `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:403`
- What the code does: `view.linkBy('set', 'record') ?? view.links[view.links.length - 1]`. When the runtime names its affirmative link differently, the body goes to the last link. On a consent the last link in the mock's order is `no` (`harness.consent`: `yes`, `yes_remember`, `no`), so *Accept* would decline.
- Expected: a kind the state offers no link for records nothing, as `StoreScreen.svelte:22-23` and `:38-40` already do.
- Why: the area's own rule in `StoreScreen.svelte:22-23` ("the screen never falls back to another link"); a pattern that will produce a defect (common.md, major/minor boundary; no id mismatch exists today).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-182 · minor · Focus after *Change* is found through a selector built from the role's id and a test id
- Area: Text sinks and script rules (area report 5, claim 5-6)
- Where: `RolesReview.svelte`, `toggleEdit`
- Evidence: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:279`
- What the code does: ``document.querySelector(`[data-testid="role-harness-${role.role}"]`)`` with the runtime's role id unescaped, over the whole document. A role id with `"` or `\` throws after the row opened, and production focus depends on a test attribute.
- Expected: the field is reached by reference, or the lookup compares attributes.
- Why: the rule this area states itself in `pm-web-app/src/lib/forms/index.ts:27-30`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-183 · minor · The two disclosures of a role row carry no or the wrong state
- Area: Accessibility in markup (area report 5, claim 5-7)
- Where: `RolesReview.svelte`, *Change* and *Advisory*
- Evidence: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:516-526`, `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:528-538`, against `pm-web-app/src/lib/views/onboarding/ProvidersFailedScreen.svelte:64`
- What the code does: *Change* opens and closes the edit row with no `aria-expanded`; *Advisory* opens a region and reports it as `aria-pressed`. The token entry of `providers.failed` uses `aria-expanded` for the same kind of control.
- Expected: one state attribute for a control that opens content in place.
- Why: WCAG 4.1.2 Name, Role, Value; web-code.md "states styled differently for the same kind of control".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-184 · minor · State is reconciled inside an effect that writes what it reads
- Area: Svelte (area report 5, claim 5-8)
- Where: `RolesReview.svelte`
- Evidence: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:140-179`, `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:20-26`
- What the code does: the `$effect` deletes entries of `decisions`, `drafts`, `editing`, `openAdvisory` and `decidedOn` (module-level `$state`) that it also reads, so it invalidates itself until it settles.
- Expected: stale entries are ignored by derivation, or cleared where the state arrives.
- Why: svelte-core-bestpractices, `$effect`: "avoid updating state inside effects".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-185 · minor · Lists without a key, and one keyed by index
- Area: Svelte (area report 5, claim 5-9)
- Where: eight screens
- Evidence: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:96`, `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:125`, `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:158`, `pm-web-app/src/lib/views/onboarding/CompletedScreen.svelte:24`, `pm-web-app/src/lib/views/onboarding/HarnessNoneScreen.svelte:38`, `pm-web-app/src/lib/views/onboarding/ModeScreen.svelte:23`, `pm-web-app/src/lib/views/onboarding/ModeScreen.svelte:33`, `pm-web-app/src/lib/views/onboarding/ProbeFailedScreen.svelte:28`, `pm-web-app/src/lib/views/onboarding/SummaryScreen.svelte:26`, `pm-web-app/src/lib/views/onboarding/TokensScreen.svelte:26` (falls back to idx)
- What the code does: runtime lists (`results`, `known`, `checks`, `aspects`, links) are iterated unkeyed although each row has an id (`aspect`, `harness_id`, link `id`).
- Expected: each list keyed by the id of its row.
- Why: svelte-core-bestpractices, Each blocks: "Prefer keyed each blocks … Do not use the index as a key".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-186 · minor · The form module, the guard and one handler have no caller outside the dev fixtures
- Area: Dead code (area report 5, claim 5-10)
- Where: `lib/forms`
- Evidence: `pm-web-app/src/lib/forms/index.ts:106`, `pm-web-app/src/lib/forms/index.ts:214`, `pm-web-app/src/lib/forms/index.ts:402`, `pm-web-app/src/lib/forms/UnsavedChangesGuard.svelte:1-99`, `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:29`
- What the code does: `createForm`, `createUnsavedChangesGuard`, `UnsavedChangesGuard` and `handleInlineEditKeyDown` are imported only by `src/lib/dev/DemoFormFixture.svelte` and `EscapingKeyForm.svelte` (route `dev/components`). Production uses only `createFormKeyboard` and `handleTextAreaKeyDown` (`StartView.svelte:55`). `resetRoleEditSession` is exported for tests only, and a mounted `RolesReview` would keep the old objects after it (`:126-134` capture them once).
- Expected: the forms of the app use the one form shape, or the unused part goes.
- Why: web-code.md "a component nobody opens is dead code"; `doc/design/web-app/components-fields.adoc:115` ("Every form keeps its own changed state and guards its leaving") is met by no form through this module. See the first question.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-187 · minor · `controlForKey` searches the whole document for the first element with the key
- Area: Text sinks and script rules (area report 5, claim 5-11)
- Where: `forms/index.ts`, `submit()` of `createForm` (dev fixtures only today)
- Evidence: `pm-web-app/src/lib/forms/index.ts:35-47`, `pm-web-app/src/lib/forms/index.ts:345-347`
- What the code does: the first element in document order whose `name`, `id` or `data-testid` equals the field key takes the focus. A key such as `title` or `name` can match an element outside the form.
- Expected: the lookup stays inside the form that submitted.
- Why: `components-fields.adoc:106` ("on submit the focus moves to the first invalid field"); a pattern that will produce a defect once a production form uses it.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-188 · minor · Enter-to-submit is rebuilt beside the form's own implicit submission
- Area: Platform (area report 5, claim 5-12)
- Where: `createFormKeyboard`, attached to four `<form>` elements of `StartView.svelte:1599-1699` that also have `on:submit`
- Evidence: `pm-web-app/src/lib/forms/index.ts:63-89`, `pm-web-app/src/lib/forms/index.ts:72`
- What the code does: every Enter `keydown` in the form is prevented and `onSubmit` called, except on `TEXTAREA`, `BUTTON`, checkbox and radio. Enter on a link, a `<select>` or a `<summary>` inside such a form would submit in place of the element's own act.
- Expected: the native submission where a `<form>` with a submit button exists; a custom handler only where there is none.
- Why: MWG `ime-safe-enter-submit` ("Native implicit submission of a `<form>` from an `<input>` with no custom Enter handler needs no explicit handling"). `KeyboardEvent.isComposing` is listed there as limited (Safari); the code's `compositionend` mark is the fallback the guide asks for, so composition itself is handled.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-189 · minor · The confirm screen prints the default harness as its wire id
- Area: Text sinks and script rules (area report 5, claim 5-13)
- Where: `HarnessConfirmScreen.svelte` for `harness.confirm`, `harness.add-confirm`
- Evidence: `pm-web-app/src/lib/views/onboarding/HarnessConfirmScreen.svelte:18-22`
- What the code does: `<span class="mono">{view.field('default')}</span>` shows `claude`, although `view.harnessNames` holds the name. Nothing else of the design's list (path, version, SHA-256, tokens per harness) is drawn; the mock's state carries only `default`.
- Expected: the harness by its name.
- Why: `doc/design/web-app/onboarding.adoc:278-300`; `OnboardingView.svelte:95-96` ("no wire token belongs on screen").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-190 · minor · An English word and a raw catalogue key can reach the screen
- Area: Text sinks and script rules (area report 5, claim 5-14)
- Where: `WorkingScreen.svelte`, `AutoResultScreen.svelte`
- Evidence: `pm-web-app/src/lib/views/onboarding/WorkingScreen.svelte:25`, `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:97`, `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:126`, `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:167`
- What the code does: `role: view.field('role') ?? 'steward'` puts the literal "steward" into `common.model.working` ("{role} is working on …") in German too. `$t(aspectKey(result.aspect))` has no `hasMessage` guard, so an aspect the catalogue does not name prints `onboard.auto.aspect.<x>` as the row's name and inside the button's accessible name; the same file guards the reason (`:75-79`).
- Expected: catalogue text or nothing.
- Why: `AutoResultScreen.svelte:71-73` (its own rule for the reason); `OnboardingView.svelte:95-96`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-191 · minor · Weights outside the scale and raw values beside the tokens
- Area: Tokens and styles (area report 5, claim 5-15)
- Where: `screens.css` and the scoped styles of the area
- Evidence: `pm-web-app/src/lib/views/onboarding/screens.css:16` (700), `pm-web-app/src/lib/views/onboarding/screens.css:194` (bold), `pm-web-app/src/lib/views/onboarding/screens.css:98`, `pm-web-app/src/lib/views/onboarding/screens.css:117`, `pm-web-app/src/lib/views/onboarding/screens.css:150`, `pm-web-app/src/lib/views/onboarding/screens.css:174`, `pm-web-app/src/lib/views/onboarding/screens.css:247` (600), `pm-web-app/src/lib/views/onboarding/screens.css:188-193` (3rem, 1.5rem), `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:666`, `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:700`, `pm-web-app/src/lib/views/onboarding/SpeechLine.svelte:122`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:230`, `pm-web-app/src/lib/views/onboarding/HarnessNoneScreen.svelte:77`
- What the code does: the state title is set in weight 700, which the scale does not hold, and every semibold is the number in place of `--weight-semibold`.
- Expected: the weight tokens.
- Why: `doc/design/web-app/README.adoc:328` (weights `--weight-regular` 400, `--weight-medium` 500, `--weight-semibold` 600); `pm-web-app/src/styles/tokens.css:114-116`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-192 · minor · The `beforeunload` listener is attached in an effect
- Area: Svelte (area report 5, claim 5-16)
- Where: `UnsavedChangesGuard.svelte` (dev fixture only today)
- Evidence: `pm-web-app/src/lib/forms/UnsavedChangesGuard.svelte:82-85`
- What the code does: `$effect(() => { window.addEventListener('beforeunload', …); return () => … })`, attached whether the form is dirty or not.
- Expected: `<svelte:window onbeforeunload={…}>`.
- Why: svelte-core-bestpractices, Events: "Avoid using `onMount` or `$effect` for this".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-193 · minor · Lists without a key or keyed by index
- Area: Svelte (area report 2a, claim 2a-12)
- Where: several components of the area
- Evidence: `pm-web-app/src/lib/components/BlockPalette.svelte:273`, `pm-web-app/src/lib/components/BlockPalette.svelte:281`, `pm-web-app/src/lib/components/BlockPalette.svelte:289`, `pm-web-app/src/lib/components/BlockPalette.svelte:297`; `pm-web-app/src/lib/components/Breadcrumb.svelte:95`; `pm-web-app/src/lib/components/Dialog.svelte:276`; `pm-web-app/src/lib/components/ChatMarkdown.svelte:210`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:218`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:220`; `pm-web-app/src/lib/components/ChatTurn.svelte:115`, `pm-web-app/src/lib/components/ChatTurn.svelte:134`, `pm-web-app/src/lib/components/ChatTurn.svelte:204`, `pm-web-app/src/lib/components/ChatTurn.svelte:221`
- What the code does: Unkeyed `{#each}` in the first three files; `(idx)`, `(rowIdx)`, `(colIdx)`, `(refIdx)` in the last two.
- Expected: A key that identifies the item.
- Why: svelte-core-bestpractices, Each blocks ("Do not use the index as a key").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-194 · minor · A group toggle of the block palette does nothing while a search is active, and ArrowLeft then closes the group for later
- Area: Accessibility in markup (area report 2a, claim 2a-15)
- Where: `BlockPalette.svelte`, `/designer`
- Evidence: `pm-web-app/src/lib/components/BlockPalette.svelte:42`, `pm-web-app/src/lib/components/BlockPalette.svelte:67-69`, `pm-web-app/src/lib/components/BlockPalette.svelte:131-136`, `pm-web-app/src/lib/components/BlockPalette.svelte:209-217`
- What the code does: With a query, `open` is `group.items.length > 0` and ignores `closedGroups`. The toggle still shows `aria-expanded` and takes clicks that change nothing visible; ArrowLeft in a list writes `closedGroups[kind] = true`, so the group is closed once the query is cleared.
- Expected: A toggle that acts, or one that is not offered while the search decides.
- Why: WCAG 4.1.2 (the state the control reports does not follow its act); web-code.md lens "disclosure".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-195 · minor · `O` opens nothing in the process designer's rail
- Area: Accessibility in markup (area report 2b, claim 2b-7)
- Where: `FlowRail` in `ProcessDesigner`
- Evidence: `pm-web-app/src/lib/components/FlowRail.svelte:198-211`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2759-2770`
- What the code does: `O` calls `onOpenNode` for a node with `opens`; the designer passes `onOpenCall` only and its nodes carry `calls`, no `opens`, so the key has no effect there (the _Open_ button still works by Tab).
- Expected: `O` opens the unit the focused node calls.
- Why: `doc/design/web-app/components.adoc:470` ("`O` opens the unit a node calls").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-196 · minor · Inserting a block as the first change does not stamp the frontmatter or drop the signature
- Area: Text sinks and script rules (area report 4d, claim 4d-10)
- Where: ProcessDesigner, `insertBlock`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:1289`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:1214-1232`
- What the code does: `if (!touched) touched = true;` and then `afterEdit()`. The stamp that `onTextEdited` and `applyFrontmatterEdit` apply is skipped, and later typing no longer applies it because `touched` is set.
- Expected: the first change of the text, by whatever act, sets the date and the release and drops the signature.
- Why: process-designer.adoc:154.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-197 · minor · The landing lines name the wrong file for a recipe and an empty commit
- Area: Text sinks and script rules (area report 4d, claim 4d-11)
- Where: ProcessDesigner, place dialog, stage `done`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:2146-2150`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3224-3232`, `pm-web-app/src/lib/api/client.ts:1955-1965`
- What the code does: `targetPath()` is always `.marshall/config/{name}.pmwf` or `workflows/{name}.pmwf`. The step text gets `commit: ''`, so the `committed` step reads "committed " with nothing after it; `UnitPlacingResult` carries no commit.
- Expected: a recipe's line names `.marshall/recipes/<id>.pmwf` or the machine's `recipes/`, and the committed line its commit.
- Why: process-designer.adoc:264. The comment at 3203 already admits that the lines do not turn into ✓ "as they happen".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-198 · minor · The release confirmation leaves out designed lines, its disabled act gives no reason, and the landing wait is not built
- Area: Text sinks and script rules (area report 4d, claim 4d-12)
- Where: ProjectExplorerView, release dialog
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1838-1848`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:478-492`, `pm-api/src/main/resources/messages/projects.en.properties:59-60`
- What the code does: the consequences are always the plans-and-epics line (also with 0 and 0) and "what stays". Pending entries, the setup run and "Afterwards" are absent. `confirmDisabled` is set without `confirmDisabledReason`. The cancel label is `project.release.keep` ("Keep it"). `project.release.waiting` and `project.release.wait_refused` are used nowhere in `src`, so `release_landing_pending` gets the generic failure text.
- Expected: the lines of the design, each only where there is something to end; Cancel from `common.action.cancel`; the disabled act with its reason; the wait line and its refusal.
- Why: doc/design/shared/project-explorer.adoc:132-134 and :161; web-code.md Settled ("Submit disabled with its reason").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-199 · minor · A project being added carries two visible buttons and no row menu
- Area: Tokens and styles (area report 4d, claim 4d-13)
- Where: ProjectExplorerView, section "Being added"
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1262-1282`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1894`
- What the code does: Continue (secondary) and Abandon (ghost) stand as buttons in the row. The confirmation's act reuses the same label key.
- Expected: the row opens the run; Continue and "Abandon…" are in its `RowMenu`.
- Why: doc/design/shared/project-explorer.adoc:85, and :83 (one visible act per row at most).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-200 · minor · "most used" changes no order, and the filter and the sort are not remembered
- Area: Dead code (area report 4d, claim 4d-14)
- Where: ProjectExplorerView, list head
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:233-240`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:101-102`, `pm-web-app/src/lib/api/client.ts:4180-4182`
- What the code does: `sortedAllProjects` sorts only for `name`; for `most_used` it returns the runtime's order unchanged. The request carries no sort and `EnrolledProject` no usage figure. `filter` and `sortBy` are plain `$state` with no storage.
- Expected: the second choice orders by use, and the place the operator left is kept per browser.
- Why: doc/design/shared/project-explorer.adoc:40 and :156. If the runtime serves `all_projects` by use, the first half is not a finding (see Questions).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-201 · minor · A released project's disabled "Add a plan" says it is not ready because of its setup
- Area: Text sinks and script rules (area report 4d, claim 4d-15)
- Where: ProjectExplorerView, row act and page head
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:779-785`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1066-1067`
- What the code does: for every readiness other than `ready` the reason is `project.action.disabled_not_ready` with `need` = `overview.needs.setup`; `released` is included.
- Expected: a released project gives its own reason (it is released; enrol again).
- Why: doc/design/shared/project-explorer.adoc:99.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-202 · minor · Reordering favourites says nothing and does not keep the focus
- Area: Platform (area report 4d, claim 4d-16)
- Where: ProjectExplorerView, favourites
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:543-573`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:609-623`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1299-1303`
- What the code does: Alt with an arrow key reorders the array and the keyed `{#each}` moves the row's nodes. There is no live region for the new position, no `focus()` after the move, and a press while `isReordering` is dropped silently (544).
- Expected: the move is announced once and the focus stays on the moved row's title.
- Why: guide `drag-and-drop` ("announce the item and its new position in a polite live region"; a `before()` move "blurs focused descendants"); `moveBefore()` is limited availability (no Safari), below the Baseline widely available target, so the explicit focus is the fallback. WCAG 4.1.3.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-203 · minor · The project page's tabs have no tab panels, and the tablist is named like its first tab
- Area: Accessibility in markup (area report 4d, claim 4d-17)
- Where: ProjectExplorerView, project page
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1423-1434`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1584-1585`, `pm-web-app/src/lib/components/Tabs.svelte:187-192`
- What the code does: the tab items carry no `tabId` or `panelId`, so `aria-controls` is empty. The two panels are plain `<section>`s without `role="tabpanel"` or a name. `label` is `project.page.work`.
- Expected: each tab controls a named tab panel, as the designer's tabs do (ProcessDesigner 266-285, 2910-2915).
- Why: WCAG 4.1.2 and 1.3.1; a11y-enforcer ("no ARIA is better than wrong ARIA").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-204 · minor · Results the operator waits for are not status messages, or their region is created together with its text
- Area: Accessibility in markup (area report 4d, claim 4d-18)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1603-1605`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2855-2857`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2846-2865`
- What the code does: "saved" (`setup-notice`) and the placing result (`designer-placed`) are plain `<p>`. The designer's `role="status"` notes are rendered inside `{#if}` with their text.
- Expected: a status region that exists before its text changes.
- Why: WCAG 4.1.3; process-designer.adoc:216 states the rule for the band ("a live region … that exists before its text changes").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-205 · minor · State is mirrored through effects where a derived value or a plain variable is meant
- Area: Svelte (area report 4d, claim 4d-19)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:112-114`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2815`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:166`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:274-277`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:199-206`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:214-222`
- What the code does: `projectSelectValue` is set from `projectId` in an effect and again by hand in eight places, and is bound with `bind:value` beside an `onchange` callback. `pageProjectId` is `$state` that the same effect reads and writes, so the effect invalidates itself once per project. Two effects copy the page's title and mark into `runtimeStore`.
- Expected: a (writable) derived value for the select; a plain variable for the guard.
- Why: svelte-core-bestpractices, `$effect` ("avoid updating state inside effects") and `$state` ("Only use the `$state` rune for variables that should be reactive").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-206 · minor · API payloads that are only reassigned are deeply reactive state
- Area: Svelte (area report 4d, claim 4d-20)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:121-122`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:150-153`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:308`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:71`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:124-127`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:156`
- What the code does: `units` (each level with its whole text), `catalogue`, `result`, `marksResult`, `structure`, `placeDiff`, `explorer`, `detail`, `endedWork` and `processUnits` are `$state(...)` and never mutated in place.
- Expected: `$state.raw` for them.
- Why: CLAUDE.md, Web Standards ("Costly deep reactivity is fixed with `$state.raw` and store slices"); svelte-core-bestpractices, `$state`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-207 · minor · Lists without a key, window listeners in `onMount`, and two event syntaxes on one component
- Area: Svelte (area report 4d, claim 4d-21)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:2384`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3224`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:723-729`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2940`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1068`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1542`
- What the code does: the diff rows and the landing steps are `{#each}` without a key. `beforeunload` and the media query are attached in `onMount`, although the file already uses `<svelte:window>` (2787). `Button` takes `on:click` in 16 places of the explorer and one of the designer, and `onclick` everywhere else; both work, because `Button` forwards `on:click` and spreads `$$restProps`.
- Expected: keyed lists, `<svelte:window>`, one event syntax.
- Why: svelte-core-bestpractices ("Prefer … keyed each blocks", "Avoid using `onMount` or `$effect` for this", "use `onclick={...}` instead of `on:click={...}`"). The `<svelte:fragment slot="footer">` at 3238 is the settled planned migration and is not counted.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-208 · minor · Field, empty-state and alert looks are rebuilt beside the components, one through an unscoped global class
- Area: Tokens and styles (area report 4d, claim 4d-22)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:2179-2187`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1671-1683`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1199-1204`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:2242-2263`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3762-3770`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3800-3812`
- What the code does: `TextField`/`TextArea` are used with `look="bare"` and given a border, radius, padding and ground of their own; `:global(.field-input)` is a bare global selector with a generic name. The empty list is a local `.empty-state` although `EmptyState.svelte` exists. `.alert` is local.
- Expected: the field look and the empty state come from their components.
- Why: web-code.md lens "a design-system component rebuilt beside the original"; components-fields.adoc:89 ("one height … one radius, one background and one border, all control tokens"); components.adoc:363.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-209 · minor · Values that bypass a token, a focus ring of another build, and viewport queries for parts of a column
- Area: Tokens and styles (area report 4d, claim 4d-23)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:3702-3705`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3303`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3375`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3603`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1919-1926`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:2322-2333`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:3700-3705`
- What the code does: the editor's focus is `outline: 2px solid var(--color-brand); outline-offset: -2px` (its comment gives the clipping wrapper as the reason). Raw `20px`, `180px`, `240px`, `16px`, `220px`, `320px`, `200px` and weights `700` stand beside tokens. `.setting-row` and `.explorer-controls` switch on `@media (max-width: 767px)` although the list column is bounded to 320 px in a wide window.
- Expected: the agreed ring, tokens, and `@container` for a part inside a column.
- Why: web-code.md Settled ("Focus ring: a box-shadow ring with a transparent outline"; "Layout: … a part inside a column uses `@container`"). The designer's `isPhone` viewport switch is agreed (process-designer.adoc:281) and not counted.
- Merged in: area 7, "The designer's editor draws its focus as a brand outline, not the ring": `:global(.designer__editor):focus-visible { outline: 2px solid var(--color-brand); outline-offset: -2px; }`, with a comment that the wrapper clips a box-shadow.
- Note: The focus outline of the editor departs from the settled ring for a stated reason (the wrapper clips a shadow); the reader of area 7 asks to record it as the one exception or to change the wrapper.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-210 · minor · The button that loads earlier turns is labelled "Show it"
- Area: Text sinks and script rules (area report 2a, claim 2a-3)
- Where: `ChatTranscript.svelte`, inside `Chat` wherever a chat has more than one page (`hasOlder`)
- Evidence: `pm-web-app/src/lib/components/ChatTranscript.svelte:307-317`, `pm-api/src/main/resources/messages/control.en.properties:326`, `pm-web-app/src/lib/components/Chat.svelte:753-755`
- What the code does: The button above the log calls `loadOlderPreservingAnchor()` and reads `$t('control.chat.pinned.show')`, which is "Show it" / "Zeig ihn" — the pinned proposal's act, used correctly at `Chat.svelte:754`. While loading, its whole label is the literal `'…'`.
- Expected: A label that names loading the earlier turns, from a catalogue key of its own, kept while it loads.
- Why: `doc/design/web-app/README.adoc:332` ("A button is labelled with what it does, an imperative with its object"); `doc/design/web-app/components.adoc:24` (words through the catalogue); `components.adoc:154` (loading is "never a changed label").
- Reachable: any chat with `hasOlder` true; the design's own way (scrolling to the top, `chat.adoc:84`) also works, so the button is a second, mislabelled way.
- Status: new
- Old id: none
- Second look: reproduced as major by the second look (The button above the log calls `loadOlderPreservingAnchor()` and is labelled `$t('control.chat.pinned.show')`, "Show it" / "Zeig ihn". chat.adoc:149 defines that key as the pinned proposal's act, which scrolls to the card. While loading, the whole label is the literal `'…'`. That breaks README.adoc:332 (imperative with its object), components.adoc:154 and :384 (loading keeps the label), and the catalogue rule. With an open proposal, two "Show it" buttons with different effects are on screen. Nothing in the design or the ledger wants or plans it.) Lowered from major by the main run after the pre-filing read: the button is a second way to load earlier turns beside scrolling; the wrong label costs a second look, not the task.
- Corrected by the second look: "words through the catalogue" is `doc/design/web-app/components.adoc:22`, not `:24` (`:24` is "The vocabulary is closed"). The literal `'…'` also breaks `components.adoc:374` ("No glyph as a label … No literal").
- Cluster: C8

### WC-211 · minor · The `#` reference list claims `listbox`/`option` but has none of their keys
- Area: Accessibility in markup (area report 2a, claim 2a-4)
- Where: `Chat.svelte`, the composer of every chat, after typing `#`
- Evidence: `pm-web-app/src/lib/components/Chat.svelte:758-777`
- What the code does: `role="listbox"` holds a heading `div`, a "none" `div` and `<button role="option" aria-selected="false">` entries. Every option is its own Tab stop; there are no arrow keys, no selected option, and the textarea is not tied to the list.
- Expected: Either a plain list of buttons, or a listbox that owns its arrow keys and one Tab stop.
- Why: `doc/design/web-app/components.adoc:29` ("The widget owns its keyboard … keeps one stop in the tab sequence"); WCAG 4.1.2; web-code.md lens "a role without its keys".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-212 · minor · `Chat` keeps each store snapshot in deep `$state`
- Area: Svelte (area report 2a, claim 2a-10)
- Where: `Chat.svelte`
- Evidence: `pm-web-app/src/lib/components/Chat.svelte:78`, `pm-web-app/src/lib/components/Chat.svelte:130-135`
- What the code does: `let chatState = $state<ChatStoreState>(…)` is reassigned with the whole store value on every emit and never mutated, so all turns are proxied again each time.
- Expected: `$state.raw` for a value that is only reassigned.
- Why: `CLAUDE.md`, Web Standards ("Costly deep reactivity is fixed with `$state.raw` and store slices"); svelte-core-bestpractices, `$state`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-213 · minor · Effects that only set state
- Area: Svelte (area report 2a, claim 2a-11)
- Where: `Chat.svelte`, `CodeField.svelte` (pairing page)
- Evidence: `pm-web-app/src/lib/components/Chat.svelte:553-557`, `pm-web-app/src/lib/components/Chat.svelte:107-118`, `pm-web-app/src/lib/components/CodeField.svelte:113`
- What the code does: An effect resets `dismissedRefToken` when `hashToken` is null; an effect swaps `storeKey` and `ownedStore` on a subject change; `$effect(() => hold(codeOf(value)))` writes the bindable `complete` from `value`.
- Expected: Derived values, or the write in the handler that causes it.
- Why: svelte-core-bestpractices, `$effect` ("avoid updating state inside effects") and `$derived`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-214 · minor · Values that bypass the tokens
- Area: Tokens and styles (area report 2a, claim 2a-13)
- Where: `Compose`, `Button`, `Dialog`, `BlockPalette` and others
- Evidence: `pm-web-app/src/lib/components/Compose.svelte:274-278`, `pm-web-app/src/lib/components/Compose.svelte:303`, `pm-web-app/src/lib/components/Button.svelte:141-142`, `pm-web-app/src/lib/components/Dialog.svelte:316`, `pm-web-app/src/lib/components/BlockPalette.svelte:336`, `pm-web-app/src/lib/components/BlockPalette.svelte:375`, `pm-web-app/src/lib/components/BlockPalette.svelte:446`, `pm-web-app/src/lib/components/BlockPalette.svelte:458`
- What the code does: `Compose` hard-codes `34px` and `44px` and takes `--color-border-strong`, `--radius-md` and `--color-bg-surface` directly instead of the control tokens. `Button` sets its `md` label at `--text-sm` and `font-weight: 500`. `Dialog` takes `--color-bg-surface`, which differs from `--color-bg-raised` in dark (`tokens.css:299-300`). `BlockPalette` uses `font-weight: 700`, which is no weight token. Raw `600`/`500`/`400` also stand in `Chat.svelte:870`, `ChatTurn.svelte:352`, `:371`, `ConsentBox.svelte:143`, `:169`, `CredentialEntry.svelte:147`, `:167`, `ChatStatusCard.svelte:74`.
- Expected: The control tokens for a field, `--text-base` for a button's label, `--color-bg-raised` for a dialog, and the three weight tokens.
- Why: `doc/design/web-app/README.adoc:223-243` (control tokens), `:297-300` (`--text-base`: "a button's label"), `:344-345` (`--color-bg-raised`: "a popover or a dialog"), `:328` (three weights); `components.adoc:22` (tokens only).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-215 · minor · Words that do not come from the catalogue
- Area: Text sinks and script rules (area report 2a, claim 2a-14)
- Where: `Chat.svelte`, `ChatTranscript.svelte`
- Evidence: `pm-web-app/src/lib/components/Chat.svelte:619`, `pm-web-app/src/lib/components/Chat.svelte:700`, `pm-web-app/src/lib/components/ChatTranscript.svelte:315`
- What the code does: `roleName || 'planner'` puts the English word into the chat's accessible name and its empty line in both languages; `'…'` is a button's whole label.
- Expected: Both from the catalogue.
- Why: `doc/design/web-app/components.adoc:24`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-216 · minor · Scroll areas of a reply's code block and table are no keyboard stop
- Area: Accessibility in markup (area report 2a, claim 2a-17)
- Where: `ChatMarkdown.svelte`
- Evidence: `pm-web-app/src/lib/components/ChatMarkdown.svelte:202`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:206`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:311-322`
- What the code does: `<pre>` and the table wrapper scroll sideways (`overflow-x: auto`) without `tabindex`, while `DataTable.svelte:64-69` makes its scroll area a named stop for exactly this reason.
- Expected: The same treatment as `DataTable`.
- Why: WCAG 2.1.1; the rule `DataTable.svelte:65-68` states for itself.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-217 · minor · Escape hides the chat without checking for an open composition
- Area: Platform (area report 2a, claim 2a-18)
- Where: `Chat.svelte`
- Evidence: `pm-web-app/src/lib/components/Chat.svelte:495-506`
- What the code does: Any `Escape` keydown inside the section hides the chat; `event.isComposing` is not read, although `Compose` guards Enter for input methods (`Compose.svelte:169-181`).
- Expected: An Escape that cancels a composition does not hide the chat.
- Why: `doc/design/web-app/chat.adoc:175` treats a composition as owning its keys; not verified in a browser, and the draft survives in the store.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-218 · minor · An applied snapshot drops the older pages of a chat already loaded
- Area: Svelte (area report 4f, claim 4f-20)
- Where: `chat/store.ts` `applySnapshot`
- Evidence: `pm-web-app/src/lib/chat/store.ts:239-265`, `pm-web-app/src/lib/chat/store.ts:503-510`, `pm-web-app/src/lib/chat/store.ts:537-541`, `pm-web-app/src/lib/chat/store.ts:1430-1444`, `pm-web-app/src/lib/chat/store.ts:762-766`
- What the code does: `mergeServerAndPending` keeps the turns of the answer plus pending operator turns. Turns that `loadOlder` prepended are not in the answer, so Stop, Accept, Reject, End or a stream `reset` shortens the transcript to the newest page and resets the cursor.
- Expected: turns already loaded stay while the same chat is shown.
- Why: plain reading of the store's own rule (line 296, "preserves newer stream updates against slower snapshots"); not stated in the design, hence minor.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-219 · minor · `loadOlder` repeats `fetchOlderPage` with a different end rule
- Area: Dead code (area report 4f, claim 4f-21)
- Where: `chat/store.ts`
- Evidence: `pm-web-app/src/lib/chat/store.ts:833-871`, `pm-web-app/src/lib/chat/store.ts:1309-1343`
- What the code does: two copies of the page read. `fetchOlderPage` ends when the cursor does not move (`nextCursor !== cursor`); `loadOlder` does not, so a page that returns its own cursor keeps "load older" offered.
- Expected: one page read with one end rule.
- Why: plan-marshall code quality (duplication); pm-dev-frontend:javascript code quality.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-220 · minor · A second chat pipeline (`ChatPanel`, polling client methods) still serves a second chat on screen
- Area: Platform (area report 6a, claim 6a-2)
- Where: `ApiClient.getChat`, `chatWithSubject`, `answerSubjectChatProposal`, `endChat`, `sendChatTurn`, `readChatUntilReply`; rendered by `WorkControlPanel` through `ChatPanel` when the host passes no `onChat`
- Evidence: `pm-web-app/src/lib/api/client.ts:5105-5146`, `pm-web-app/src/lib/api/client.ts:5180-5184`, `pm-web-app/src/lib/api/client.ts:5234-5268`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:911`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:921`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1386-1418`, `pm-web-app/src/lib/views/OverviewView.svelte:1548`, `pm-web-app/src/lib/views/EpicView.svelte:1104`, `pm-web-app/src/lib/components/ChatPanel.svelte:97-108`, `pm-web-app/src/lib/components/ChatPanel.svelte:140-159`, `pm-web-app/src/lib/components/ChatPanel.svelte:165-184`, `pm-web-app/src/lib/components/ChatPanel.svelte:120`, `pm-web-app/src/lib/components/ChatPanel.svelte:271`
- What the code does: beside `lib/chat/client.ts` and its store (the shared `Chat`, which follows the subject's stream), the client keeps its own chat: it posts the turn, then polls `GET …/chat` every 250 ms for up to 20 s and returns the whole chat once the reply is no longer `streaming`. `WorkControlPanel` draws that one in `ChatPanel` whenever `onChat === null` and the work has not ended.
- Expected: every place that talks to a role shows the same `Chat`, which follows the `chat.*` events.
- Why: `doc/design/web-app/chat.adoc:20` ("Every place where the operator talks to a role shows the same `Chat`"), `chat.adoc:191` ("the chat opens its subject's stream before it reads the chat"), `doc/design/web-app/components-chat.adoc:24`.
- Reachable: Overview, row menu of a running plan or epic, act Chat. `handledActIds` keeps `chat` (`pm-web-app/src/lib/actions/byState.ts:702-706`, `OverviewView.svelte:712-713`), the panel is mounted without `onChat` (`OverviewView.svelte:1548`), so `requestChat` opens the panel's own chat (`WorkControlPanel.svelte:893-900`). Also the epic page in its list column (`EpicView.svelte:1104`). I did not trace `runRowAct` to `requestChat` line by line; the second look should confirm that step.
- Merged in: area 2a, "`ChatPanel` is still a second chat beside `Chat`, drawn from raw controls (tracked, still open)": Raw `<button>` and `<input type="text">` instead of `Button` and `Compose`; native `disabled` together with a reason; an unkeyed `{#each turns as turn}`; a `--color-brand` border on the proposal; turns as plain text with no markdown, stop or voice.
- Note: Planned work: the staged, parked PLAN-3 of ui-improvements-2 (deliverable 4, "the End of `ChatPanel`").
- Status: new
- Old id: none
- Second look: lowered from major: The claim is true and against chat.adoc:20: with `onChat === null` and work not ended, `WorkControlPanel` draws `ChatPanel` fed by `getChat`/`chatWithSubject`, which poll instead of following the `chat.*` events. It is already planned and decided, though: the staged plan PLAN-3 ("…and the End of `ChatPanel`"), deliverable 4, deletes `ChatPanel` and exactly these client methods, and the operator's decision of 2026-12-14 (:63-67) says the row-menu chat and the compact card's chat then open the plan's page with `chat=open`. The plan is parked on the operator's word and D4 runs last, so this is a known interim, not a new defect.
- Cluster: C8

### WC-221 · minor · The Dialog is a hand-built `div role="dialog"`, not the native `<dialog>` the design decides
- Area: Platform (area report 2a, claim 2a-1)
- Where: `Dialog.svelte`, behind every `ConfirmDialog` and modal (callers include `Chat.svelte`, `ActMenu.svelte`, `ConfinedFilePicker.svelte`, `routes/+layout.svelte`, `SystemView`, `SettingsView`)
- Evidence: `pm-web-app/src/lib/components/Dialog.svelte:258-270`, `pm-web-app/src/lib/components/Dialog.svelte:89-99`, `pm-web-app/src/lib/components/Dialog.svelte:180-210`, `pm-web-app/src/lib/components/Dialog.svelte:296-305`
- What the code does: It draws `<div class="dialog-backdrop" use:portal>` with `<div role="dialog" aria-modal="true" tabindex="-1">`, traps Tab with a window capture listener, locks scroll with `root.style.overflow = 'hidden'`, and layers with `z-index: var(--layer-dialog)`. No `<dialog>`, `showModal` or `inert` exists anywhere in `pm-web-app/src` (grep).
- Expected: A native `<dialog>` opened with `showModal()` in the top layer, with the page behind it inert.
- Why: `doc/design/web-app/components.adoc:336` ("a native `<dialog>` opened with `showModal()` … the page behind it inert") and `:232`; web-code.md, Settled, "Dialogs"; guide `dialog` ("DON'T add `role="dialog"`, `aria-modal`, a focus trap"). `<dialog>` is Baseline widely available.
- Reachable: any confirmation, e.g. a plan chat with an open proposal, then "New chat" (`Chat.svelte:815-832`); nothing behind the dialog is inert, only covered and Tab-trapped.
- Status: new
- Old id: none
- Second look: lowered from major: True and against the rule. `Dialog.svelte` is a portalled `div role="dialog" aria-modal="true"` with its own Tab trap, scroll lock and `z-index`; there is no `<dialog>` or `showModal` in `src`, and `inert` is used only for the side column. components.adoc:232 and :336 state the native element as fact, and the Settled list has the decision. Reading shows no effect a user meets today: the backdrop covers the page, Tab and Escape are held and focus returns. So on the scale it is a deviation without visible effect, not a reachable defect.
- Cluster: C9

### WC-222 · minor · Feature composites write raw inputs where the vocabulary has the field
- Area: Tokens and styles (area report 2a, claim 2a-6)
- Where: `AspectChoice` (onboarding store and providers screens), `BlockPalette` (`/designer`), `ConsentBox` (consent screen), `CredentialEntry` (`/settings`, providers-failed screen)
- Evidence: `pm-web-app/src/lib/components/AspectChoice.svelte:183-198`, `pm-web-app/src/lib/components/AspectChoice.svelte:229-236`, `pm-web-app/src/lib/components/BlockPalette.svelte:187-194`, `pm-web-app/src/lib/components/ConsentBox.svelte:88-109`, `pm-web-app/src/lib/components/CredentialEntry.svelte:103-114`
- What the code does: `AspectChoice` draws bare radios and checkboxes named by `aria-label`, with no `fieldset`/`legend` and no `<label>`, so only the small input is the target. `BlockPalette` draws its own search input with its own radius and ground. `ConsentBox` draws its own radio fieldset whose hidden legend is "Yes", the same words as its first option. `CredentialEntry` draws its own password input with no reveal.
- Expected: `RadioGroup`, `CheckGroup`, `FilterInput` and `SecretField`, which exist in `lib/components`.
- Why: `doc/design/web-app/components-fields.adoc:22` ("Every input is one of these components"), `:54` (fieldset with the question as legend, the whole row the target), `:133` (`SecretField`); `components.adoc:577` (feature composites "are built from the vocabulary").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-223 · minor · The file picker can show the listing of the directory left behind
- Area: Text sinks and script rules (area report 2a, claim 2a-8)
- Where: `ConfinedFilePicker.svelte`, opened from `StartView.svelte:1910`
- Evidence: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:45-61`, `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:63-69`, `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:78-83`, `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:134-151`, `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:162-168`
- What the code does: `load()` assigns `listing` when its request resolves and never checks that the key it started with is still current. The root buttons and the Up button stay active while a load runs, so a second load can start; the response that arrives last wins, whatever `root` and `path` now say.
- Expected: A response for a root or path that is no longer shown is dropped.
- Why: pm-dev-frontend:javascript, Review Rules (a promise whose result is used after the caller has moved on). It needs the first response to arrive after the second, so it is rare.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-224 · minor · The file picker draws two brand-filled buttons, and its root choice is two `Button`s
- Area: Tokens and styles (area report 2a, claim 2a-9)
- Where: `ConfinedFilePicker.svelte`
- Evidence: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:134-151`, `pm-web-app/src/lib/components/ConfinedFilePicker.svelte:225-232`
- What the code does: The chosen root is `variant="primary"` with `aria-pressed`, and the footer's "Add" is `variant="primary"` too.
- Expected: One primary act in the dialog; the root choice in the vocabulary's choice control.
- Why: `doc/design/web-app/components.adoc:28` and `README.adoc:392` ("`--color-brand` marks exactly one primary act per screen").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-225 · minor · Two clipboard implementations, and the copy acts confirm differently
- Area: Platform (area report 2a, claim 2a-16)
- Where: `Chip.svelte`, `ChatTurn.svelte`, `ChatMarkdown.svelte`
- Evidence: `pm-web-app/src/lib/components/Chip.svelte:43-74`, `pm-web-app/src/lib/chat/client.ts:164-189`, `pm-web-app/src/lib/components/Chip.svelte:102`, `pm-web-app/src/lib/components/ChatTurn.svelte:74-77`, `pm-web-app/src/lib/components/ChatMarkdown.svelte:51-56`
- What the code does: `Chip` carries its own copy with the selection fallback, the same logic as `copyToClipboard`. `Chip` says "copied" in a live region; the chat's Copy acts say something only when the copy fails.
- Expected: One copy helper and one way to confirm a copy.
- Why: web-code.md lens "states styled differently for the same kind of control" and "copy".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-226 · minor · A glyph literal is the label of a control; the filter's clear button has no phone target
- Area: Tokens and styles (area report 2b, claim 2b-9)
- Where: `FilterInput` (six views), `FlowRail`
- Evidence: `pm-web-app/src/lib/components/FilterInput.svelte:76-88`, `pm-web-app/src/lib/components/FilterInput.svelte:133-145`, `pm-web-app/src/lib/components/FlowRail.svelte:395`
- What the code does: the clear button's content is the literal `×` (the set has `act.cancel`); the rail's open button appends a literal `›`. The clear button is fixed at `1.75rem` with no rule below 768 px and no `:focus-visible` rule of its own.
- Expected: an icon with its name from the catalogue; 44 px below 768 px.
- Why: `doc/design/web-app/components.adoc:374` ("No glyph as a label (`↑ ↓ ↻ × +`)"), `:386` (targets), `:382` (focus ring on everything that takes the focus).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-227 · minor · `MASCOT_POSES` is a closed set of six; the design's set is eight
- Area: Dead code (area report 2b, claim 2b-11)
- Where: `mascotFiles.ts`, used by `MascotFigure`, `EmptyState`, `heldFigure.ts`
- Evidence: `pm-web-app/src/lib/assets/mascot/mascotFiles.ts:16-24`, `pm-web-app/src/lib/assets/mascot/mascotFiles.ts:53-61`
- What the code does: the union names `welcome`, `done`, `all-clear`, `start-here`, `searching`, `access-ended`; `confused` and `questioning` have files (`mascot-confused-*`, `mascot-questioning-*`) and provenance rows but no entry, so no surface can name them. The table imports 4 of the 40 files (`mascot-bust-*`, `mascot-full-*`); the 36 pose files (9 names × 4) are named by no table — that part is acknowledged ("Not used yet", `doc/design/web-app/brand-mark-mascot.adoc:92`, `:281`).
- Expected: the table's poses are the design's eight.
- Why: `doc/design/web-app/brand-mark-mascot.adoc:115`, `:267-275`. Note: `7d2a597f1` on `main` after the pin touches this directory; not looked at.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-228 · minor · `ErrorState` has no `whole`
- Area: Dead code (area report 2b, claim 2b-12)
- Where: `ErrorState` (20 importers)
- Evidence: `pm-web-app/src/lib/components/ErrorState.svelte:19-41`
- What the code does: the props are `code`, `actionLabel`, `onAct`, `busy`, `titleLevel`, `announce`, `compact`; the mark is always the `state.error` icon.
- Expected: `whole`, which draws the bust of the pose its code chooses.
- Why: `doc/design/web-app/brand-mark-mascot.adoc:285`. Possibly delivered by `7d2a597f1` after the pin; not looked at.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-229 · minor · Six UI icons are delivered and named by no view
- Area: Dead code (area report 2b, claim 2b-14)
- Where: `uiIcons.ts`
- Evidence: `pm-web-app/src/lib/icons/uiIcons.ts:76-77`, `pm-web-app/src/lib/icons/uiIcons.ts:79`, `pm-web-app/src/lib/icons/uiIcons.ts:110-111`, `pm-web-app/src/lib/icons/uiIcons.ts:114`
- What the code does: `nav.lessons`, `nav.sources`, `act.pause`, `kind.issue`, `kind.pull-request`, `kind.entity` occur in no non-test file outside the table, and no name is built from a template.
- Expected: a name in the table has a user, or the file and its entry go.
- Why: `uiIcons.ts:63-65` ("A view names one of these").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-230 · minor · Two radio groups without a programmatic name
- Area: Accessibility in markup (area report 2b, claim 2b-16)
- Where: `LanguageChoice` (`LanguageScreen`, onboarding step languages)
- Evidence: `pm-web-app/src/lib/components/LanguageChoice.svelte:40-55`, `pm-web-app/src/lib/components/LanguageChoice.svelte:63-88`
- What the code does: an `<h3>` followed by a `<div>` of radios; no `fieldset`/`legend`, no `role="radiogroup"` with `aria-labelledby`. `IdentityMarkField.svelte:307-308` and `:333-334` show the form the area uses elsewhere.
- Expected: the group carries its question as its name.
- Why: WCAG 1.3.1 (H71).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-231 · minor · Failed reads of the marks around the fields vanish
- Area: Text sinks and script rules (area report 2b, claim 2b-19)
- Where: `IdentityMarkChoice` (`StartView`, `ProjectOnboardingView`, `IdentityMarkEditor`)
- Evidence: `pm-web-app/src/lib/components/IdentityMarkChoice.svelte:298`, `pm-web-app/src/lib/components/IdentityMarkChoice.svelte:308`
- What the code does: `.catch(() => undefined)` on `getProjectDetail` / `getProjectExplorer`; for an epic `projectMark` then stays `null`, so the tones and the two hints are not drawn (`IdentityMarkField.svelte:335`, `:410`) and nothing says why.
- Expected: a read that failed is said or retried.
- Why: `doc/design/web-app/README.adoc:44`; pm-dev-frontend:javascript review rule on promises (the rejection is swallowed, the caller carries on).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-232 · minor · Lists keyed by index, not keyed, or keyed by a value of the record that may repeat
- Area: Svelte (area report 3a, claim 3a-9)
- Where: `MarkdownPreview`, `PlanChanges`, `ProposalCard`, `PremiseEvidenceView`, `PlanIntentPanel`, `OutlinePanel`
- Evidence: `pm-web-app/src/lib/components/MarkdownPreview.svelte:50`, `pm-web-app/src/lib/components/PlanChanges.svelte:432`, `pm-web-app/src/lib/components/PlanChanges.svelte:437`, `pm-web-app/src/lib/components/ProposalCard.svelte:233`, `pm-web-app/src/lib/components/ProposalCard.svelte:237`, `pm-web-app/src/lib/components/PremiseEvidenceView.svelte:23`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:326`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:240`, `pm-web-app/src/lib/components/OutlinePanel.svelte:134`
- What the code does: the first one has no key and the next six use the index. The last two key a model-written list (`satisfies`) by its own values, so a number or id named twice is a duplicate key.
- Expected: a key that identifies the item, or none where the list is replaced whole.
- Why: svelte-core-bestpractices, Each blocks ("The key must uniquely identify the object. Do not use the index as a key").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-233 · minor · Two components and one export have no production caller
- Area: Dead code (area report 3a, claim 3a-13)
- Where: `MarkdownPreview`, `PremiseEvidenceView`, `ENTRY_FIGURE_HEIGHT`
- Evidence: `pm-web-app/src/lib/components/MarkdownPreview.svelte:1`, `pm-web-app/src/lib/components/PremiseEvidenceView.svelte:1`, `pm-web-app/src/lib/components/MascotFigure.svelte:9`
- What the code does: nothing below `pm-web-app/src` imports the two components except `MarkdownPreview.test.ts` (and no dev page). `ENTRY_FIGURE_HEIGHT` is read only by `MascotFigure.test.ts:80`. `PremiseEvidenceView` also draws three raw `<button>`s with a hand-set 44 px (`:41-67`, `:105-109`) where the vocabulary has `Button`, and titles in `--color-danger`.
- Expected: removed, or wired where the design names them (`doc/design/web-app/brand-mark-mascot-places.adoc:260` still lists `PremiseEvidenceView` as a place).
- Why: web-code.md "Before a serious finding" (a component nobody opens is dead code).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-234 · minor · Marker puts the option's label into `title`
- Area: Accessibility in markup (area report 3a, claim 3a-15)
- Where: `Marker`; `ModelsChoice` passes `label`
- Evidence: `pm-web-app/src/lib/components/Marker.svelte:46-47`, `pm-web-app/src/lib/components/Marker.svelte:53`, `pm-web-app/src/lib/components/ModelsChoice.svelte:344`, `pm-web-app/src/lib/components/ModelsChoice.svelte:379`
- What the code does: the prop is documented as "The option the marker belongs to, as its accessible name" and is rendered as `title` on a `<span>` without a role. That gives no name, and a hover text that repeats the label standing beside it.
- Expected: no advisory, or the relation expressed in markup.
- Why: `doc/design/web-app/interaction-affordances.adoc:68-69` (never restate the label; no useful sentence, no tooltip).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-235 · minor · NumberField keeps derived state in two effects
- Area: Svelte (area report 3a, claim 3a-16)
- Where: `NumberField`, used by `SettingsView` and `EpicSettingsDialog`
- Evidence: `pm-web-app/src/lib/components/NumberField.svelte:100-110`, `pm-web-app/src/lib/components/NumberField.svelte:114-118`
- What the code does: one effect writes `lastNumericValue` and `isNever` from `value`; a second forces `isNever = false` while `allowNever` is off. The second is a pure function of two values.
- Expected: what follows from props is derived; an effect only where an outside write must be told apart.
- Why: svelte-core-bestpractices, `$effect` ("avoid updating state inside effects"), `$derived`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-236 · minor · `Toast` has no production caller and lacks the agreed pause
- Area: Dead code (area report 3b, claim 3b-9)
- Where: `Toast`; the only importer is `routes/dev/components/+page.svelte`
- Evidence: `pm-web-app/src/lib/components/Toast.svelte:45-56`, `pm-web-app/src/lib/components/Toast.svelte:61-66`
- What the code does: the countdown starts on opening and runs to `onDismiss`; nothing stops it while the focus or the pointer is inside. A changed `message` while open does not restart it. No view of the app renders the component.
- Expected: the four seconds pause while focus or pointer is inside; and either a view uses it or it goes.
- Why: `doc/design/web-app/components.adoc:446`; web-code.md "Toast: four seconds, paused while focus or pointer is inside"; guide `persistent-toast-notifications` ("pause dismissal until focus has left the toast"); web-code.md "a component nobody opens is dead code".
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-237 · minor · `Toggle` always shows its label as the tooltip, and an authored advisory can never show
- Area: Text sinks and script rules (area report 3b, claim 3b-10)
- Where: `Toggle` (reveal in `SecretField`, favourite star in `ProjectExplorerView`)
- Evidence: `pm-web-app/src/lib/components/Toggle.svelte:59`
- What the code does: `title={reason || label || $$restProps['title']}`; `label` is required, so the third branch is dead and the `title` is the `aria-label` again.
- Expected: an icon-only toggle can carry an advisory sentence.
- Why: `doc/design/web-app/interaction-affordances.adoc:80` (the `aria-label` is never a candidate), `:94` (icon-only controls, "the favourite star", must carry an advisory). The hidden-label exception at `:71` is written for the collapsed rail only; see Questions.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-238 · minor · `SegmentedControl` throws from a reactive statement
- Area: Svelte (area report 3b, claim 3b-20)
- Where: `SegmentedControl` (callers: `IdentityMarkField`, `SystemView`, `OverviewView`, `ProcessDesigner`, `PlanView`)
- Evidence: `pm-web-app/src/lib/components/SegmentedControl.svelte:18`, `pm-web-app/src/lib/components/SegmentedControl.svelte:23-27`
- What the code does: `options` defaults to `[]`, and fewer than two or more than five options throws during render. The callers' option lists were not checked for a path that passes fewer than two.
- Expected: a wrong option count does not take the view down.
- Why: pattern that will produce a defect (pm-dev-frontend:javascript, error handling).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-239 · minor · Literal weights and sizes where tokens exist
- Area: Tokens and styles (area report 3b, claim 3b-15)
- Where: several components
- Evidence: `pm-web-app/src/lib/components/SegmentedControl.svelte:119`, `pm-web-app/src/lib/components/SegmentedControl.svelte:136`, `pm-web-app/src/lib/components/SegmentedControl.svelte:149-155`; `pm-web-app/src/lib/components/SourceList.svelte:284`, `pm-web-app/src/lib/components/SourceList.svelte:309`, `pm-web-app/src/lib/components/SourceList.svelte:313`, `pm-web-app/src/lib/components/SourceList.svelte:355`, `pm-web-app/src/lib/components/SourceList.svelte:389`; `pm-web-app/src/lib/components/StepBar.svelte:152`, `pm-web-app/src/lib/components/StepBar.svelte:199`; `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:214`, `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:232`, `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:243`; `pm-web-app/src/lib/components/WorkControlPanel.svelte:1483`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1496`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1536`; `pm-web-app/src/lib/components/Tabs.svelte:248-250`; `pm-web-app/src/lib/components/Toggle.svelte:134-139`; `pm-web-app/src/lib/components/Skeleton.svelte:91`, `pm-web-app/src/lib/components/Skeleton.svelte:126`; `pm-web-app/src/lib/components/ShortcutHelp.svelte:129`, `pm-web-app/src/lib/components/ShortcutHelp.svelte:169`
- What the code does: `font-weight: 500/600/700` in place of `--weight-*`; `44px` under `max-width: 767px` (and at every width in `WorkControlPanel`) in place of `--control-height`; `var(--space-3, 0.75rem)` with a fallback value; `120px`, `1.6s`, `0.04em`, `1.4` as bare values.
- Expected: the token.
- Why: `doc/design/web-app/README.adoc:166` ("A view never invents a colour, a spacing, or a type size"), `:229-231`, `:328`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-240 · minor · Utility classes in markup that no stylesheet defines
- Area: Dead code (area report 7, claim 7-1)
- Where: 11 files; reached on every route of those views (e.g. `/system`, `/plans/{id}`, `/projects/{id}`, `/reports/{id}`)
- Evidence: `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1560`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1741-1742`, `pm-web-app/src/lib/views/SystemView.svelte:1066`, `pm-web-app/src/lib/views/SystemView.svelte:1182`, `pm-web-app/src/lib/views/PlanView.svelte:2654`, `pm-web-app/src/lib/components/PlanChanges.svelte:350`, `pm-web-app/src/lib/views/EpicView.svelte:1394`, `pm-web-app/src/lib/views/CleanupView.svelte:489`, `pm-web-app/src/lib/views/CleanupView.svelte:536`, `pm-web-app/src/lib/views/CleanupView.svelte:591`, `pm-web-app/src/lib/views/CleanupView.svelte:596`, `pm-web-app/src/lib/views/CleanupView.svelte:627`, `pm-web-app/src/lib/views/CleanupView.svelte:669`, `pm-web-app/src/lib/views/CleanupView.svelte:722`, `pm-web-app/src/lib/views/CleanupView.svelte:745`; `pm-web-app/src/lib/views/CompletionReportView.svelte:342`, `pm-web-app/src/lib/views/CompletionReportView.svelte:383`, `pm-web-app/src/lib/views/CompletionReportView.svelte:406`, `pm-web-app/src/lib/views/CompletionReportView.svelte:431`, `pm-web-app/src/lib/views/CompletionReportView.svelte:433`, `pm-web-app/src/lib/views/CompletionReportView.svelte:453`, `pm-web-app/src/lib/views/CompletionReportView.svelte:561`, `pm-web-app/src/lib/views/CompletionReportView.svelte:633`; `pm-web-app/src/lib/views/EpicDecompositionView.svelte:446`, `pm-web-app/src/lib/views/ReportsView.svelte:1501`, `pm-web-app/src/lib/views/ReportsView.svelte:1529`, `pm-web-app/src/lib/views/ReportsView.svelte:1550`, `pm-web-app/src/lib/views/ReportsView.svelte:1588`, `pm-web-app/src/lib/views/SettingsView.svelte:1323`, `pm-web-app/src/lib/views/SystemView.svelte:766`, `pm-web-app/src/lib/views/SystemView.svelte:793`, `pm-web-app/src/lib/views/SystemView.svelte:881`, `pm-web-app/src/lib/views/SystemView.svelte:1000`, `pm-web-app/src/lib/views/SystemView.svelte:1028`, `pm-web-app/src/lib/views/SystemView.svelte:1066`, `pm-web-app/src/lib/views/SystemView.svelte:1097`, `pm-web-app/src/lib/views/SystemView.svelte:1182`, `pm-web-app/src/lib/views/SystemView.svelte:1234`, `pm-web-app/src/lib/views/SystemView.svelte:1256`, `pm-web-app/src/lib/views/SystemView.svelte:1282`, `pm-web-app/src/lib/views/SystemView.svelte:892`, `pm-web-app/src/lib/views/SystemView.svelte:907`, `pm-web-app/src/lib/views/SystemView.svelte:912`, `pm-web-app/src/lib/views/SystemView.svelte:921`, `pm-web-app/src/lib/views/SystemView.svelte:1232`
- What the code does: Markup carries `text-muted`, `text-sm`, `text-xs`, `font-semibold`, `text-center` and `text-secondary`, e.g. `<span class="text-xs text-muted">`. No global sheet defines any of them. The only definitions are scoped: `.text-muted` in `EpicDecompositionView.svelte:849` and `.text-secondary` in `SettingsView.svelte:2039`. The muted colour, smaller size or weight the author meant is therefore not applied.
- Expected: Each of these texts takes its colour, size and weight from a token through a class that exists.
- Why: `doc/design/web-app/components.adoc:20` (Tokens only); the classes are dead.
- Count: 69 markup lines in 11 files (grep `class="[^"]*[" ](text-muted|text-sm|text-xs|font-semibold|text-center|text-secondary)[" ]` over non-test, non-dev `.svelte`). Definitions: grep `\.(name)\b` over all style blocks and CSS gives 0 for `text-sm`, `text-xs`, `font-semibold`, `text-center`. Seven lines opened (above); the rest counted by grep, not opened.
- Merged in: area 4a, "Class names that no stylesheet defines": `text-muted`, `text-sm`, `text-xs`, `text-center`, `font-semibold`, `font-medium`, `empty-state`, `empty-text` and `badge` are used, but the only global utility is `.mono` (`pm-web-app/src/styles/base.css:109`) and neither component defines them (only `EpicDecompositionView.svelte:849` defines its own `.text-muted`). The intended muted colour and small size are not applied.
- Merged in: area 4e, "The classes `text-muted` and `text-xs` are used and defined nowhere the views can reach": the markup names `text-muted` (and `text-xs`), but neither file's `<style>` nor `pm-web-app/src/styles/*.css` defines them; the only definitions are scoped inside other components (`EpicDecompositionView.svelte:849`). The classes do nothing.
- Merged in: area 4f, "Utility classes used in SystemView have no rule anywhere": `text-muted`, `text-sm`, `text-center`, `system-loading`, `stopped-title`, `stopped-desc`, `stopped-reconnect` and `models-title-row` are set as classes, but the component's `<style>` (lines 1385-1684) defines none of them and no global stylesheet does. The only `.text-muted` rule in `pm-web-app/src` is scoped to `EpicDecompositionView.svelte:849`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-241 · minor · The global onboarding sheet's unprefixed classes leak into other views
- Area: Tokens and styles (area report 7, claim 7-2)
- Where: `screens.css` is imported by `screens.ts:25`, which `OnboardingView.svelte:19` imports, which `routes/+layout.svelte:28` imports statically, so the sheet is global on every route. Affected: `/decisions/{id}` of a waiver decision, and `/projects/onboarding/{id}`.
- Evidence: `pm-web-app/src/lib/views/onboarding/screens.css:139-146`, `pm-web-app/src/lib/views/DecisionView.svelte:2248`, `pm-web-app/src/lib/views/DecisionView.svelte:2903-2908`, `pm-web-app/src/lib/views/onboarding/screens.css:14-19`, `pm-web-app/src/lib/views/onboarding/screens.css:37-42`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1354-1367`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1483-1495`
- What the code does: `DecisionView` has its own scoped `.detail-row` (grid, gap, align only). The global `.detail-row` adds `padding-block`, `border-block-end` and `font-size` that the view never wrote. `ProjectOnboardingView` scopes its own `.state-card__title`, `.state-card__text` and `.badge-success`; the global rules of the same names add `margin-bottom` to title and text. `.badge-success` exists twice, verbatim.
- Expected: A sheet that is global carries names no other view can pick by accident, or each of these views owns its whole rule.
- Why: `pm-dev-frontend:css`, css-essentials (BEM block names, low coupling); `screens.css:5-7` states the sheet is meant for the onboarding screens only.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-242 · minor · The project onboarding sets its own page width and rebuilds the wizard frame
- Area: Tokens and styles (area report 7, claim 7-3)
- Where: `ProjectOnboardingView`, rendered by `OnboardingView.svelte:393` at `/projects/onboarding/{id}`
- Evidence: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1232-1240`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1342-1348`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1510-1538`, `pm-web-app/src/lib/templates/WizardPage.svelte:176`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1224-1240`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1573-1576`; the template: `pm-web-app/src/lib/templates/WizardPage.svelte:176`
- What the code does: The view imports none of the four templates. It draws `.project-onboarding__frame { max-inline-size: 50rem; margin-inline: auto }`, its own card (`.state-card`) and its own chat turns (`.chat-turn`), while `WizardPage` is 720px.
- Expected: The view takes its width and card from a page template.
- Why: `doc/design/web-app/README.adoc:252` ("A view sets no page width of its own"), `doc/design/web-app/view-density-and-filtering.adoc:41`, `doc/design/web-app/components.adoc:24`.
- Count: grep `max-(width|inline-size):` with a length in `lib/views` and `routes` gives 10 places, all opened. This is the only page-level one. The others are a card or reading measure: `ListenerOffView:104`, `PairingView:221`, `RevokedView:136`, `UnreachableView:67`, `SpeechScreen:252`, `SettingsView:1907` and `:1928` (the design's 480px measure), `PlanView:3680` (a panel) and `ProjectExplorerView:1926` (the 320px list column bound).
- Merged in: area 4c, "The view sets its own page width, padding and height instead of sitting on the wizard template": `.project-onboarding__frame` sets `max-inline-size: 50rem` with `padding-inline: var(--space-4)` (and `--space-3` below 640 px); `.project-onboarding` sets `min-height: 100vh` inside the shell's `main`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-243 · minor · Brand colour spent on links, notices, tags and marks
- Area: Tokens and styles (area report 7, claim 7-4)
- Where: several components and views; e.g. epic page (`/epics/{id}`), settings, plan view, harness choice of the onboarding
- Evidence: `pm-web-app/src/styles/base.css:49-57`, `pm-web-app/src/styles/choice-screen.css:139-143`, `pm-web-app/src/lib/views/EpicView.svelte:1737-1738`, `pm-web-app/src/lib/views/EpicView.svelte:1761-1762`, `pm-web-app/src/lib/components/OutlineTree.svelte:463-464`, `pm-web-app/src/lib/components/FlowRail.svelte:440`, `pm-web-app/src/lib/components/FlowRail.svelte:635`, `pm-web-app/src/lib/views/SettingsView.svelte:2097`, `pm-web-app/src/lib/views/SettingsView.svelte:2127-2131`, `pm-web-app/src/lib/views/PlanView.svelte:3529-3531`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1449-1451`, `pm-web-app/src/lib/components/FlowRail.svelte:440`, `pm-web-app/src/lib/components/FlowRail.svelte:635`, `pm-web-app/src/lib/components/LanListenerModal.svelte:149`, `pm-web-app/src/lib/components/HoldResolutionModal.svelte:216`, `pm-web-app/src/lib/components/OutlineTree.svelte:463-465`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1449-1452`
- What the code does: `a { color: var(--color-brand) }` is the global link rule. A PR reference, a tree label marked as a link, two flow-rail acts, three notice texts, a "changed" mark, a tool name and the harness "default" badge all take `--color-brand` as text.
- Expected: Brand colour marks the one primary act, the focus ring and the selected item only.
- Why: `doc/design/web-app/README.adoc:392` ("a link is a link, never brand-coloured"), `doc/design/web-app/README.adoc:357`, `doc/design/web-app/components.adoc:26`.
- Count: grep `^\s*color:\s*var\(--color-brand(-hover)?\)` gives 22 lines. I named the selector of all 22 and opened the lines above. Six are a selected or current item and are right (`StepBar:151`, `BottomBar:277`, `NavRail:353`, `ProjectOnboardingView:1303`, `StartView:2019`, `:2028`). Not opened beyond the selector name: `CredentialEntry:203` (notice), `LanListenerModal:149` (notice), `ProjectExplorerView:2280` (notice), `ModelsChoice:473` (recommendation title; `theme-readability.adoc:50` allows the brand-subtle recommendation block, the text colour is open).
- Merged in: area 2b, "`--color-brand` on text acts, a notice and an edge": `color: var(--color-brand)` on the rail's secondary text buttons and on a notice text; `border-left: 3px solid var(--color-brand)` on the outcome line.
- Merged in: area 3a, "A link row of the tree is brand-coloured": `.outline-tree__label--link { color: var(--color-brand); }`.
- Merged in: area 3b, "The notice of a done act is drawn in the brand colour": `.work-control__notice` sets `background-color: var(--color-brand-subtle); color: var(--color-brand)`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-244 · minor · Layout inside column parts switches on the viewport
- Area: Tokens and styles (area report 7, claim 7-5)
- Where: parts that stand in a column of a lens or in the object column
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1923-1940`, `pm-web-app/src/lib/views/CompletionReportView.svelte:993-1006`, `pm-web-app/src/lib/views/ReportsView.svelte:1910-1922`, `pm-web-app/src/lib/components/WorkListColumn.svelte:445-449`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:2306-2320`, `pm-web-app/src/lib/components/SourceList.svelte:396-404`, `pm-web-app/src/lib/views/StartView.svelte:1997-2002`, `pm-web-app/src/lib/components/SourceList.svelte:396-404`, `pm-web-app/src/lib/components/StepBar.svelte:221-229`, `pm-web-app/src/lib/views/CompletionReportView.svelte:993-1006`, `pm-web-app/src/lib/views/DecisionView.svelte:3009-3018`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:474-478`, `pm-web-app/src/lib/views/CleanupView.svelte:965`, `pm-web-app/src/lib/views/EpicView.svelte:1923-1940`, `pm-web-app/src/lib/views/ReportsView.svelte:1910-1922`
- What the code does: These blocks change the layout with `@media (max-width: 480px | 640px | 1023px)` or `(min-width: 1024px)`: flex direction, grid columns, a table turned into blocks, a whole list column hidden. `CompletionReportView` is rendered as the object column beside the reports list (`ReportsView.svelte:1450`) and in place in a plan (`PlanView.svelte:3163`), so its table collapses by the window, not by the column it stands in. `EpicView` already uses `@container epic-plans` at line 1849 for another part.
- Expected: A part placed in a column switches on the width of its host.
- Why: `doc/design/web-app/README.adoc:276`; settled table of `web-code.md` ("a part inside a column uses `@container`"). 640px is in no breakpoint table of the design; 1024px appears only as a row of the width table (`navigation.adoc:139`).
- Count: grep `@media` gives 92; 70 are width queries (43 at `max-width: 767px` in components, 2 in the CSS files, 10 at 480px, 7 at 640px, 3 at `min-width: 768px`, 2 at 1023px, 1 at 1024px, 1 at 900px in a test fixture); `@container` gives 13, with 13 container declarations. Opened: 17 blocks. Of those, `ChatPanel:320`, `Compose:301`, `FlowRail:679`, `OutlineTree:499` and `RowLink:233` only set the 44px target or lift a height bound (frame-level, fine). `PlanView:3733`, `DecisionView:3009`, `OverviewView:2181` and `ProjectExplorerView:2322` change layout at 767px, where column and viewport coincide (no effect today). Not opened: the other 640px blocks (`CleanupView:965`, `DecompositionReviewView:474`, `ProjectOnboardingView:1573` opened, padding only) and the remaining 767px and 480px blocks, counted by grep.
- Merged in: area 3b, "Viewport media queries inside parts that stand in a column": `SourceList` switches its line layout at `@media (max-width: 640px)`, a width that is no breakpoint of the design; `StepBar` shrinks its labels on the viewport.
- Merged in: area 4a, "Parts that stand in a column switch on the viewport": `@media (max-width: 640px)` and `767px` decide the layout of parts whose width is their column's. `640px` is none of the design's breakpoints.
- Merged in: area 4b, "Parts inside a column switch on the viewport": `.epic-registers`, `.token-facts` and `.event-item` change layout under `@media (max-width: 480px)`, while the same file's plans use `@container epic-plans` (1849).
- Merged in: area 4e, "A part inside the list column switches on the viewport": `@media (max-width: 640px)` changes the paddings of the rows, although the list stands in a column whose width the template decides (`:1228-1234`), and the same file measures its container for `isNarrow` (`:316-339`).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-245 · minor · Focusable elements without the design's focus ring
- Area: Tokens and styles (area report 7, claim 7-6)
- Where: error state details (every view with an `ErrorState`), evidence fold, project onboarding
- Evidence: `pm-web-app/src/styles/base.css:80-87`, `pm-web-app/src/lib/components/ErrorState.svelte:67`, `pm-web-app/src/lib/components/EvidenceView.svelte:180`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:952`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:754-756`
- What the code does: The global ring covers `button`, `input`, `select`, `textarea` and `a`. Three `<summary>` elements and one `<nav tabindex="0">` (the scrollable step line) take the focus and have no `:focus-visible` rule, so they show the browser's default outline.
- Expected: Everything that takes the focus carries `--focus-ring` with the transparent outline.
- Why: `doc/design/web-app/README.adoc:278`, `doc/design/web-app/components.adoc:382`.
- Count: grep `:focus-visible` 36, bare `:focus` 8, `:focus-within` 2; `outline: 2px solid transparent` 36; `box-shadow: var(--focus-ring)` 34; `outline: none|0` 0. All 46 focus rules were printed with their declarations. Focusable non-native elements came from grep `tabindex=|<summary` (51 lines, all read in the grep output; the six `tabindex="0"` panels of `SettingsView` and `DataTable`'s scroll region do carry the ring).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-246 · minor · Disabled is drawn three ways for button-like controls
- Area: Tokens and styles (area report 7, claim 7-8)
- Where: `Button`, `IconButton`, `Toggle`, `ActMenu`, check and radio options
- Evidence: `pm-web-app/src/lib/components/Button.svelte:169-181`, `pm-web-app/src/lib/components/IconButton.svelte:117-121`, `pm-web-app/src/lib/components/Toggle.svelte:112-116`, `pm-web-app/src/lib/components/ActMenu.svelte:327-334`, `pm-web-app/src/lib/components/CheckGroup.svelte:178-181`, `pm-web-app/src/styles/choice-screen.css:72-74`
- What the code does: `Button` and the six fields use token colours (`--color-bg-subtle`, `--color-text-muted`, `--color-border`). `IconButton`, `Toggle` and menu entries use `opacity: 0.5`. `CheckField`, `CheckGroup`, `RadioGroup` and `IdentityMarkField` use `0.6`. The choice-screen row uses `0.65`.
- Expected: The same kind of control shows the disabled state the same way.
- Why: `web-code.md`, lens "Then tokens and styles" (states styled differently for the same kind of control). The design does not say how disabled looks; see Questions.
- Count: grep `:disabled|\[disabled\]|aria-disabled|--disabled` with the five lines after each; all rules read in the grep output (not each opened in its file). `opacity:` values by grep: 0.5 ×3, 0.6 ×8, 0.65 ×1.
- Note: The design is silent on the look (question 10); the finding is the inconsistency, not one of the three looks.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-247 · minor · Font weights bypass the weight tokens, and 700 is outside the scale
- Area: Tokens and styles (area report 7, claim 7-9)
- Where: 55 files
- Evidence: `pm-web-app/src/styles/choice-screen.css:17`, `pm-web-app/src/styles/choice-screen.css:125`, `pm-web-app/src/lib/views/onboarding/screens.css:16`, `pm-web-app/src/lib/views/onboarding/screens.css:194`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1356`, `pm-web-app/src/lib/views/PlanView.svelte:3409`
- What the code does: 156 of 212 `font-weight` declarations are literals (600 ×88, 700 ×37, 500 ×20, 400 ×5, `bold` ×5); 56 use `--weight-*`. 700 and `bold` are not a step of the scale.
- Expected: A weight is one of `--weight-regular`, `--weight-medium`, `--weight-semibold`.
- Why: `doc/design/web-app/README.adoc:328` (the three weights), `doc/design/web-app/components.adoc:20`.
- Count: grep `font-weight:` then split by `var(--weight`. Opened: the six lines above. The 700/`bold` places by file, counted by grep, not opened: `ProcessDesigner` 8, `SystemView` 5, `BlockPalette` 4, `ProjectOnboardingView` 3, and 19 more files with 1 or 2.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-248 · minor · Literal type sizes and radii, and var() fallbacks that disagree with the token
- Area: Tokens and styles (area report 7, claim 7-10)
- Where: listed places
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:3410`, `pm-web-app/src/lib/views/PlanView.svelte:3464`, `pm-web-app/src/lib/views/onboarding/screens.css:193`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1492`, `pm-web-app/src/lib/components/LessonPicker.svelte:65`, `pm-web-app/src/lib/components/NodeNarrative.svelte:278`, `pm-web-app/src/lib/views/EpicView.svelte:1834`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:667`, `pm-web-app/src/lib/components/MarkdownPreview.svelte:97`
- What the code does: Five font sizes are literals (`1.1rem`, `1.2rem`, `1.5rem` twice, `1rem`). Fallbacks carry stale values: `var(--radius-md, 6px)` (token 8px), `var(--radius-sm, 4px)` (token 6px), `var(--text-xl, 1.25rem)` (token 1.375rem), `var(--text-sm, 0.875rem)` (token 0.8125rem).
- Expected: A size names its token; a fallback is absent or equal to the token.
- Why: `doc/design/web-app/README.adoc:166` ("A view never invents a colour, a spacing, or a type size"), `doc/design/web-app/components.adoc:20`.
- Count: `font-size:` 584, of which 573 name `--text-*`; the 11 others all opened (four are right: `100%`, `0.9em` twice per `README.adoc:330`, `inherit`; two are the identity marks' computed sizes). Radius: 203 declarations; 15 non-token non-zero, all listed, `50%` ×8 and the marks' `calc()` are shapes, `Toggle.svelte:130` `1px` opened. `var(--token, literal)` fallbacks: 47 by grep `var\(--[a-z0-9-]+,\s*[^v)]`; the four stale ones opened as listed lines, the 23 `--space-*` and 10 `--font-mono, monospace` fallbacks counted by grep, not opened (their values equal the tokens).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-249 · minor · Control frames that bypass the control tokens
- Area: Tokens and styles (area report 7, claim 7-11)
- Where: `IconButton`, `Link` (button look), `Compose`, `FilterInput`, `CredentialEntry`, `WorkControlPanel`, and two bare fields in views
- Evidence: `pm-web-app/src/lib/components/IconButton.svelte:90`, `pm-web-app/src/lib/components/IconButton.svelte:102-105`, `pm-web-app/src/lib/components/Link.svelte:241-245`, `pm-web-app/src/lib/components/Compose.svelte:274-278`, `pm-web-app/src/lib/components/FilterInput.svelte:117-125`, `pm-web-app/src/lib/components/CredentialEntry.svelte:171-179`, `pm-web-app/src/lib/components/WorkControlPanel.svelte:1495-1502`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:2179-2187`, `pm-web-app/src/lib/views/SettingsView.svelte:2055-2062`
- What the code does: `Button` md uses `var(--control-height)` and `var(--control-radius)`. `IconButton` md and `Link`'s button look write `34px` and `--radius-md`. `Compose` computes from `34px`/`44px`. `FilterInput`, `CredentialEntry` (ground `--color-bg-app`, `--radius-sm`), `WorkControlPanel`'s raw `input` and the two views' `:global(.field-input)` / `:global(.rename-input)` draw a field box with padding, their own radius and `--color-bg-surface`.
- Expected: Every field and every button draws height, radius, ground and edge from the control tokens.
- Why: `doc/design/web-app/README.adoc:223` (Control Tokens), `doc/design/web-app/components-fields.adoc:89`.
- Count: `var(--control-height)` 11, `--control-radius` 11, `--control-bg` 9, `--control-border` 17 by grep; literal `28|34|40|44px` in 27 files by grep. Opened: the nine places above. Bare fields: grep `look="bare"` on field components gives 7 in production (`CommandPalette:544`, `ProjectExplorerView:1671`, `SettingsView:1411`, `ProcessDesigner:2526/2560/2600/2711`); the four designer ones and the palette were not opened.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-250 · minor · Nine time tokens of the design's token contract are not in tokens.css
- Area: Tokens and styles (area report 7, claim 7-12)
- Where: `tokens.css`; the bar of a plan's time is not built at the pin (no match for a time bar in `src`)
- Evidence: `doc/design/web-app/theme-readability.adoc:66-74`, `doc/design/web-app/README.adoc:380`, `pm-web-app/src/styles/tokens.css:165-194`
- What the code does: The contract lists `--color-time-operator`, `-build`, `-models`, `-external`, `-other-work`, `-paused`, `-asleep`, `-runtime`, `-unmeasured` with values for both themes. `tokens.css` defines none, and no file under `src` names one.
- Expected: Every token of the contract is defined in both themes.
- Why: `doc/design/web-app/README.adoc:431` ("Every token is defined in both themes").
- Count: 128 token names taken from the contract table (grep `^\|\`--`), compared with the 167 names defined in `tokens.css`; these nine are the whole difference in that direction.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-251 · minor · Tokens defined and never used
- Area: Dead code (area report 7, claim 7-13)
- Where: `tokens.css`
- Evidence: `pm-web-app/src/styles/tokens.css:111-112`, `pm-web-app/src/styles/tokens.css:127-128`, `pm-web-app/src/styles/tokens.css:152-153`, `pm-web-app/src/styles/tokens.css:202-203`
- What the code does: `--text-3xl`, `--line-height-3xl`, `--space-12`, `--space-16`, `--breakpoint-tablet`, `--breakpoint-desktop`, `--color-mascot-hat` and `--color-mascot-cream` are referenced by no `var()` in production source. The pairing code, which the design gives `--text-3xl`, uses `--text-2xl` (`CodeField.svelte:175`).
- Expected: A token has a user, or the design says why it stands unused (a custom property cannot feed `@media`, so the two breakpoint tokens can only document).
- Why: `doc/design/web-app/README.adoc:322-325` (uses of `--text-3xl`).
- Count: defined names by grep `^\s*--name:` in `tokens.css` (167); used names by grep `var\(\s*--name` over 348 production files (100). The 76 unused `--color-id-*` / `--color-on-id-*` names are composed at run time (`EpicMark.svelte:49-53`, `ProjectMark.svelte:105`, `favicon.ts:134-142`, opened) and are not findings. Used and not defined in `tokens.css`: 16 names, all component-local (`--identity-*`, `--ui-icon-*`, `--workflow-icon-*`, `--compose-lines`, `--designer-line-height`, `--side-width`, `--triage-inset`, `--wizard-inset`, `--voice-level`), each with at least one setter by grep. The seventeenth hit, `--color-primary`, is the comment in `deprecatedTokenNames.js:41`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-252 · minor · `scrollbar-width: none` without a fallback, below the browser target
- Area: Platform (area report 7, claim 7-14)
- Where: `Tabs`, every tab strip
- Evidence: `pm-web-app/src/lib/components/Tabs.svelte:215`
- What the code does: The tab list hides its scrollbar with `scrollbar-width: none` and has no `::-webkit-scrollbar` rule.
- Expected: A feature that is not yet widely available comes with a fallback, or waits.
- Why: `doc/design/web-app/README.adoc:52`; guide `customize-scrollbar-color-and-thickness` (Baseline newly available since 2024-12-11, so widely available from mid 2027). Without it the strip still works and shows a scrollbar. `scrollbar-gutter: stable` (`PlanView.svelte:3238`, `:3421`) is progressive and harmless without support; I did not confirm its Baseline date through a guide.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-253 · minor · A spinner rebuilt in the reports view beside `Button` loading
- Area: Tokens and styles (area report 7, claim 7-15)
- Where: `ReportsView`, `/reports`, the act "mark all read" while its request runs
- Evidence: `pm-web-app/src/lib/views/ReportsView.svelte:1266-1278`, `pm-web-app/src/lib/views/ReportsView.svelte:1633-1655`, `pm-web-app/src/lib/components/Button.svelte:226-233`, `pm-web-app/src/lib/views/ReportsView.svelte:1633-1655`, `pm-web-app/src/lib/views/ReportsView.svelte:1669-1679`, `pm-web-app/src/lib/views/SettingsView.svelte:1862-1872`, `pm-web-app/src/styles/base.css:97`
- What the code does: The view puts its own `.mark-all-cue` ring with its own keyframes (`0.75s`) into a `Button` and sets `aria-busy` and `aria-disabled` by hand, where `Button` has `loading`.
- Expected: Busy is `Button` `loading`.
- Why: `doc/design/web-app/components.adoc:384`.
- Count: grep `@keyframes [a-z-]*spin` gives 3 (`Button`, `Spinner` at `0.8s`, this one); all opened.
- Merged in: area 4e, "A spinner and two screen-reader-only rules are built beside the originals": `.mark-all-cue` is a spinner of its own with a literal `0.75s` beside `Spinner.svelte` and `Button`'s `btn__spinner`; `.arrival-notice` and `.visually-hidden` repeat the global `.sr-only`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-254 · minor · Tags drawn by classes outside the tag family
- Area: Tokens and styles (area report 7, claim 7-16)
- Where: harness choice of the onboarding, start view's source list, epic decomposition, running work, settings
- Evidence: `pm-web-app/src/styles/choice-screen.css:129-149`, `pm-web-app/src/lib/components/HarnessChoice.svelte:251-257`, `pm-web-app/src/lib/components/SourceList.svelte:330-336`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:751-756`, `pm-web-app/src/lib/views/OverviewView.svelte:2081-2089`, `pm-web-app/src/lib/views/SettingsView.svelte:2127-2133`, `pm-web-app/src/lib/components/SourceList.svelte:133-142`, `pm-web-app/src/lib/components/SourceList.svelte:330-336`, `pm-web-app/src/lib/components/WorkListColumn.svelte:353`
- What the code does: `.choice-screen__badge` (also put on a `<button>` at `HarnessChoice.svelte:255-257`), `.source-line__badge`, `.plan__tag`, `.chip--unit` and `.changed-mark` each draw a small boxed label with literal paddings (`1px 6px`, `0 0.35rem`).
- Expected: Only the tag family draws a tag.
- Why: `doc/design/web-app/README.adoc:213`, `doc/design/web-app/components.adoc:24`.
- Count: found through the literal-spacing grep (below), not through a search for every tag-like class; there may be more.
- Merged in: area 3b, "Hand-drawn tags beside the tag family": `.source-line__badge` draws a tinted box of its own (`padding: 1px 6px`, attention tint) for "by others" and "untrusted"; `WorkListColumn` uses the classes `badge badge--meta`, which no stylesheet or component of `src` defines.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-255 · polish · `epics/[id]/decomposition` parses the path by hand and can throw on a malformed escape
- Area: Text sinks and script rules (area report 1, claim 1-17)
- Where: `routes/epics/[id]/decomposition/+page.svelte`
- Evidence: `pm-web-app/src/routes/epics/[id]/decomposition/+page.svelte:8-12`
- What the code does: `decodeURIComponent(parts[1])` on `window.location.pathname` in `onMount`, unguarded; every other route page calls `adoptRouteFromLocation`, which goes through the one address parser.
- Expected: the one parser reads this address too.
- Why: `navigation/history.ts:1-8` ("this module is the only place that decides it").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-256 · polish · Small leftovers
- Area: Dead code (area report 1, claim 1-18)
- Where: several
- Evidence: `pm-web-app/src/lib/templates/GapStrip.svelte:288-294` (a phone rule for a strip a one-column window never renders, `pm-web-app/src/lib/templates/columnWindow.ts:193-197`); `pm-web-app/src/lib/navigation/history.ts:11` and `pm-web-app/src/lib/navigation/history.test.ts:113` (a "j/k move" the design does not bind, `doc/design/web-app/keyboard.adoc:106`); `pm-web-app/src/routes/epics/[id]/+page.svelte:6` (names /epics/decompose as a page "below"); `pm-web-app/src/lib/templates/TriagePage.svelte:217` (a doc comment without its declaration); `pm-web-app/src/lib/templates/TriagePage.svelte:39-41` (two imports of one module); `pm-web-app/src/lib/templates/GapStrip.svelte:271` (the popover on --layer-bar, where README.adoc:245-247 has --layer-menu); `pm-web-app/src/lib/templates/GapStrip.svelte:193` (an aria-label equal to the visible text, which drops the kind's hidden word); `pm-web-app/src/lib/templates/DashboardPage.svelte:84` and `pm-web-app/src/lib/templates/columnWindow.ts:68` (max-width: 480px against < 480: at exactly 480 the block and inline insets disagree)
- What the code does: as listed.
- Expected: removed or aligned.
- Why: dead code and stale comments; no effect a user meets today.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-257 · polish · A pending `g` survives a key another scope takes
- Area: Platform (area report 3b, claim 3b-24)
- Where: `shortcuts.ts`
- Evidence: `pm-web-app/src/lib/components/shortcuts.ts:716-719`, `pm-web-app/src/lib/components/shortcuts.ts:738-744`, `pm-web-app/src/lib/components/shortcuts.ts:614-617`
- What the code does: `g`, then a key a lens-scope binding consumes (it prevents default, so the global listener returns at 717 before clearing), then a digit within 1.5 s still runs the lens jump.
- Expected: any other key ends the sequence.
- Why: `doc/design/web-app/keyboard.adoc:36`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-258 · polish · A shortcut to a natively disabled control cannot move the focus there
- Area: Platform (area report 3b, claim 3b-25)
- Where: `shortcuts.ts` `runEntry`; only user of `element:` is `sheet.save` in `SettingsView`
- Evidence: `pm-web-app/src/lib/components/shortcuts.ts:561-572`, `pm-web-app/src/lib/components/Button.svelte:103`
- What the code does: `control.focus()` on a button with the native `disabled` attribute does nothing; `Button` uses native `disabled` whenever no `disabledReason` is given. Whether the two Save buttons of `SettingsView` carry a reason was not checked.
- Expected: focus lands on the control.
- Why: `doc/design/web-app/keyboard.adoc:37`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-259 · polish · The SSE parser joins `data:` lines without the line feed and trims more than one space
- Area: Platform (area report 6a, claim 6a-15)
- Where: `parseSseChunk`
- Evidence: `pm-web-app/src/lib/api/client.ts:5745-5753`
- What the code does: `eventData += line.slice(5).trim()`; the SSE rule joins several data lines with `\n` and strips one leading space. A field line without a colon is ignored.
- Expected: the event-stream rule, or a note that the runtime sends one `data:` line of JSON.
- Why: WHATWG event stream interpretation; no effect for single-line JSON.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-260 · polish · A listener's exception is swallowed without a trace
- Area: Text sinks and script rules (area report 6a, claim 6a-16)
- Where: stream state listeners and event listeners
- Evidence: `pm-web-app/src/lib/api/client.ts:3484-3486`, `pm-web-app/src/lib/api/client.ts:3526-3528`, `pm-web-app/src/lib/api/client.ts:5426-5428`, `pm-web-app/src/lib/api/client.ts:5775-5777`
- What the code does: four empty `catch {}` keep one broken listener from starving the others, and report nothing.
- Expected: the isolation stays and the failure is still reported somewhere a developer sees it.
- Why: `pm-dev-frontend:javascript`, error handling.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-261 · polish · The settings-tab branch of `applyRoute` can never change anything
- Area: Dead code (area report 6b, claim 6b-10)
- Where: `applyRoute` in `stores/runtime.ts`
- Evidence: `pm-web-app/src/lib/stores/runtime.ts:2053`, `pm-web-app/src/lib/stores/runtime.ts:2099-2101`
- What the code does: `objectTab: null` is set unconditionally at 2053; the later spread sets `objectTab: null` again under a condition. Its comment describes a settings tab being kept, which the code does not do.
- Expected: one statement, and a comment that matches it.
- Why: plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-262 · polish · `ChatFixture` derives its state in an effect
- Area: Svelte (area report 6c8, claim 6c8-7)
- Where: `lib/dev/ChatFixture.svelte`, drawn by the dev page only
- Evidence: `pm-web-app/src/lib/dev/ChatFixture.svelte:149-151`, `pm-web-app/src/lib/dev/ChatFixture.svelte:173-184`
- What the code does: `subject`, `fixtureChat` and `fixtureProposal` are `$state` that an `$effect` reassigns from `buildFixture($t)`.
- Expected: values computed from `$t` are `$derived`; only the store update is an effect.
- Why: svelte-core-bestpractices, `$derived` ("To compute something from state, use `$derived` rather than `$effect`") and `$effect` ("avoid updating state inside effects"). Development only, so polish.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-263 · polish · Small deviations in development and test support
- Area: Svelte (area report 6c8, claim 6c8-8)
- Where: the dev page and fixtures
- Evidence: `pm-web-app/src/routes/dev/components/+page.svelte:969`, `pm-web-app/src/routes/dev/components/+page.svelte:1023-1025`, `pm-web-app/src/routes/dev/components/+page.svelte:1045-1046`, `pm-web-app/src/lib/dev/ColumnEngineFixture.svelte:22-44`, `pm-web-app/src/lib/dev/ChatFixture.svelte:94`
- What the code does: `{#each LAYERS as layer}` has no key; option labels (`'Option 1'`, `'Standard'`, `'Recommended choice'`), the column fixture's states (`'two new'`, `'three left'`) and a hold reason are English literals on a page whose comment says it draws "with the same catalogue copy a view uses" and that `ColumnEngineFixture` says is shown "in both languages".
- Expected: a keyed list, and catalogue copy where the page claims it.
- Why: svelte-core-bestpractices, Each blocks ("Prefer to use keyed each blocks"); the page's own comment (`+page.svelte:89-92`). The page also mixes `$:`/`slot=`/`on:click` with snippets; that is the planned Svelte 5 migration (web-code.md, Settled), not a finding.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-264 · polish · Comments that say something the code does not do
- Area: Text sinks and script rules (area report 6c8, claim 6c8-9)
- Where: `lib/routes.ts`, `lib/utils/lineDiff.ts`, `lib/utils/outputSafety.ts`
- Evidence: `pm-web-app/src/lib/routes.ts:610-613`, `pm-web-app/src/lib/utils/lineDiff.ts:34-43`, `pm-web-app/src/lib/utils/outputSafety.ts:147-148`
- What the code does: `valueOf` is documented to return `undefined` for an empty value but returns `''` (callers test truthiness, so nothing breaks); `operations` is documented with a safety bound that lives in `diffLines` (`:143`); the exported `stripControlSequences` has no JSDoc while every helper has one.
- Expected: the comment matches the function.
- Why: pm-dev-frontend:javascript, JSDoc (exported API documented); plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C1

### WC-265 · polish · An unknown hold act shows its raw id; `show_pr` without a URL reads "#0"
- Area: Text sinks and script rules (area report 2b, claim 2b-22)
- Where: `HoldResolutionModal`
- Evidence: `pm-web-app/src/lib/components/HoldResolutionModal.svelte:47-50`, `pm-web-app/src/lib/components/HoldResolutionModal.svelte:52-61`
- What the code does: `ACT_KEYS[act] ?? act` hands an unknown act to `$t` as a key (`acts` is `string[]`, `client.ts:1133`); `pullRequestNumber()` returns `0` without a match.
- Expected: a fallback label; no number where none is known.
- Why: `doc/design/web-app/components.adoc:373-374`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-266 · polish · Dead and doubled style and markup
- Area: Dead code (area report 4c, claim 4c-18)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:2716`, `pm-web-app/src/lib/views/PlanView.svelte:3463-3465`, `pm-web-app/src/lib/views/PlanView.svelte:3547`, `pm-web-app/src/lib/views/PlanView.svelte:3649-3652` with `pm-web-app/src/lib/views/PlanView.svelte:3669-3671`, `pm-web-app/src/lib/views/PlanView.svelte:2528`, `pm-web-app/src/lib/views/PlanView.svelte:2561`; `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:777` with `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1331-1334`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1492-1493`
- What the code does: `announce={plan !== null}` sits in the branch `!plan` and is always false; `.warning-icon` and `.badge-success` set a `font-size` on a wrapper of an SVG `Icon` with its own size; a comment "Responsive" heads rules that are not; one selector is declared twice; `.detail-loading`, `.activity-empty` and others have no rule; `.step-line__status` is `sr-only` and still styled.
- Expected: none of it.
- Why: `pm-dev-frontend:css` (no duplicate selectors, no unused rules).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-267 · polish · Addresses and small texts written by hand
- Area: Text sinks and script rules (area report 4c, claim 4c-19)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/PlanView.svelte:517-546`, `pm-web-app/src/lib/views/PlanView.svelte:811-813`, `pm-web-app/src/lib/views/PlanView.svelte:2308`, `pm-web-app/src/lib/views/PlanView.svelte:2539-2540`; `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:936`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:966`, `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:1105`
- What the code does: `revisionChatHref` and `designerHref` concatenate paths and queries while the rest of the file uses `formatAddress`; `'—'` and `'?'` stand in for missing figures as literals; the command `pm-operator project add` is a literal twice (the design also names `pm-operator project setup <project_id>`, `project-onboarding.adoc:81`); a chat turn prints the wire `turn.role`.
- Expected: one writer of addresses, texts from the catalogue.
- Why: `doc/design/web-app/navigation.adoc` (addresses), the catalogue rule of `doc/design/shared/texts-and-languages.adoc`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C2

### WC-268 · polish · Physical properties beside logical ones
- Area: Tokens and styles (area report 2b, claim 2b-23)
- Where: several
- Evidence: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte:435`, `pm-web-app/src/lib/components/FindingsReviewModal.svelte:664-665`, `pm-web-app/src/lib/components/FindingsReviewModal.svelte:770`, `pm-web-app/src/lib/components/FindingsReviewModal.svelte:789`, `pm-web-app/src/lib/components/HoldResolutionModal.svelte:216`, `pm-web-app/src/lib/components/FilterInput.svelte:135`
- What the code does: `border-left`, `border-bottom`, `margin-top`, `right` in files that otherwise use `border-block-end`, `inset-inline-start`.
- Expected: one convention per file.
- Why: consistency within the files; no rule of the design names it (taste limit: polish only).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-269 · polish · Unkeyed and index-keyed lists
- Area: Svelte (area report 3b, claim 3b-22)
- Where: `SourceList`, `StepBar`, `Skeleton`, `WorkflowValidationResults`
- Evidence: `pm-web-app/src/lib/components/SourceList.svelte:183`, `pm-web-app/src/lib/components/SourceList.svelte:202`; `pm-web-app/src/lib/components/StepBar.svelte:40`; `pm-web-app/src/lib/components/Skeleton.svelte:59`; `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:137`
- What the code does: two `{#each}` without a key over runtime data (spans, changed files), one over a constant, two keyed by index.
- Expected: a key that names the item.
- Why: svelte-core-bestpractices, Each blocks ("Do not use the index as a key").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-270 · polish · Small markup details
- Area: Accessibility in markup (area report 3b, claim 3b-23)
- Where: several
- Evidence: `pm-web-app/src/lib/components/SourceList.svelte:185-186`; `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:113`, `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:123`; `pm-web-app/src/lib/components/WorkControlPanel.svelte:1262-1273`; `pm-web-app/src/lib/components/Tabs.svelte:192`, `pm-web-app/src/lib/components/Tabs.svelte:240-244`; `pm-web-app/src/lib/components/WorkListColumn.svelte:322`
- What the code does: `<mark title={span.reason}>` repeats the reason printed beside it; `aria-controls="validation-body"` is a fixed id that is absent while closed; a `role="status"` paragraph holds a button; `aria-controls` on tabs and a heavier weight on the selected tab (the guide `tabs` advises against both); the loading skeleton is named with the column's title.
- Expected: each as its rule says.
- Why: `doc/design/web-app/interaction-affordances.adoc:67`; guide `tabs`; `Toast.svelte:12-13` ("the act is a control and a live region is not").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-271 · polish · A button inside `role="status"`, and a status inside a status
- Area: Accessibility in markup (area report 4b, claim 4b-23)
- Where: `EpicView` stale notice, `OverviewView` refresh notice, `PairingView` wait
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1309-1320`, `pm-web-app/src/lib/views/OverviewView.svelte:1289-1304`, `pm-web-app/src/lib/views/PairingView.svelte:118-121`
- What the code does: the two notices are `<p role="status">` that contain their Retry button, so the button's busy change is re-announced with the message; both are inserted together with their text. The pairing wait wraps `Spinner` (itself `role="status"` with the label) and a `<p>` with the same text in another `role="status"`.
- Expected: the live region holds the message only, as `ListenerOffView.svelte:48-52` argues for itself.
- Why: WCAG 4.1.3; `view-density-and-filtering.adoc:67` (a region added together with its text may not be announced).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-272 · polish · Literals on screen that are not catalogue texts
- Area: Text sinks and script rules (area report 4b, claim 4b-24)
- Where: `EpicView`, `OverviewView`, `ListenerOffView`
- Evidence: `pm-web-app/src/lib/views/EpicView.svelte:1068`, `pm-web-app/src/lib/views/EpicView.svelte:1113`, `pm-web-app/src/lib/views/EpicView.svelte:575`, `pm-web-app/src/lib/views/OverviewView.svelte:1316`, `pm-web-app/src/lib/views/OverviewView.svelte:1437`, `pm-web-app/src/lib/views/ListenerOffView.svelte:59`
- What the code does: `'?'` for an unknown running count (the design names `? of N`, so the character is agreed, but it is a literal here), a `:` appended to a label, the raw wire status as the last resort, ` · ` between name and title, a bare `—` for no pull request, and the command `pm-operator web lan` in the view.
- Expected: words and separators come from the pack; an empty cell has a text a reader can hear.
- Why: `README.adoc:46` ("the same texts from the same catalogue"); `OnboardingView.svelte:95-96` states the rule ("no wire token belongs on screen").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C3

### WC-273 · polish · Small things in markup and words
- Area: Accessibility in markup (area report 4a, claim 4a-24)
- Where: `DecisionView`, `EpicAdoptView`, `DecompositionReviewView`
- Evidence: `pm-web-app/src/lib/views/DecisionView.svelte:2035` (role="region" without a name), `pm-web-app/src/lib/views/DecisionView.svelte:2204-2209` (role="alert" on a notice that is no error and holds a button), `pm-web-app/src/lib/views/DecisionView.svelte:2078-2084` (the banner of a failed act offers _Retry_, which reloads the list and does not repeat the act), `pm-web-app/src/lib/views/DecisionView.svelte:1754`, `pm-web-app/src/lib/views/DecisionView.svelte:1812`, `pm-web-app/src/lib/views/DecisionView.svelte:2483` ('reviewer' and 'interpret' shown as a role's name when the wire has none); `pm-web-app/src/lib/views/EpicAdoptView.svelte:28` (a heading that is the button's imperative); `pm-web-app/src/lib/views/DecompositionReviewView.svelte:128` (the old side of the read-back is labelled with the _Edit_ button's text, start.decomposition.edit)
- Expected: a named region or none, `role="status"`, a button that does what it says, catalogue words.
- Why: WCAG 1.3.1 / 4.1.2 for the region; `doc/design/web-app/README.adoc:332`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C4

### WC-274 · polish · A global, unscoped rule for the rename field inside a view
- Area: Tokens and styles (area report 4e, claim 4e-21)
- Where: SettingsView
- Evidence: `pm-web-app/src/lib/views/SettingsView.svelte:2055-2062`
- What the code does: `:global(.rename-input)` has no scoped ancestor, so it styles every element of that class in the app, and it redraws a field's border, radius and ground by hand.
- Expected: a rule bound to the view's own element.
- Why: svelte-core-bestpractices, Styling child components.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-275 · polish · Small leftovers
- Area: Dead code (area report 4e, claim 4e-22)
- Where: RecipeReadyView, ReportsView
- Evidence: `pm-web-app/src/lib/views/RecipeReadyView.svelte:71-73`, `pm-web-app/src/lib/views/RecipeReadyView.svelte:185-199`, `pm-web-app/src/lib/views/ReportsView.svelte:1017`, `pm-web-app/src/lib/views/ReportsView.svelte:258`, `pm-web-app/src/lib/views/ReportsView.svelte:1525`
- What the code does: a `hidden` span that repeats the select's hint only for a test id; `.recipe-ready__source` and `.recipe-ready__sources li` carry the same declarations twice; `split('.')[0] ?? 'plan'` can never reach `'plan'` (an empty kind yields `''`); `viewportWidth` is `$state` that is never written again; `pathForRoute(...) ?? ''` would make a link to the current page.
- Expected: none of these lines.
- Why: pm-dev-frontend:javascript (`??` where an empty string is the case meant); svelte-core-bestpractices (`$state` only for what changes).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-276 · polish · Leftovers in the start and pairing path of `runtime.ts`
- Area: Dead code (area report 6b, claim 6b-11)
- Where: `initRuntime`, `pairBrowser`, `fillableStart`, `openProjectOnboarding`
- Evidence: `pm-web-app/src/lib/stores/runtime.ts:990`, `pm-web-app/src/lib/stores/runtime.ts:1012`, `pm-web-app/src/lib/stores/runtime.ts:676`, `pm-web-app/src/lib/stores/runtime.ts:1917-1922`, `pm-web-app/src/lib/stores/runtime.ts:559-561`, `pm-web-app/src/lib/stores/runtime.ts:2953-2958`
- What the code does:  - `(status as unknown as StateRepresentation) || null` can never yield `null`. - The fallback route for an address without a route is `overview`/`projects` at 1012 but `inbox` at 676; `startAddress` always returns a route (`navigation/rememberedPlace.ts:202-222`), so both are unreachable and disagree. - `pairBrowser` repeats `onboardedOf` and `machineNameOf` (637-652) inline. - `fillableStart` only forwards to `currentAddress`. - `openProjectOnboarding` writes the same address twice (`pushRoute`, then `writeAddress`).
- Expected: one rule in one place.
- Why: plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C5

### WC-277 · polish · Onboarding reaches into the DOM by selector, and takes `100vh` inside the frame
- Area: Svelte (area report 4b, claim 4b-25)
- Where: `OnboardingView`
- Evidence: `pm-web-app/src/lib/views/OnboardingView.svelte:194-199`, `pm-web-app/src/lib/views/OnboardingView.svelte:448`, `pm-web-app/src/lib/views/PairingView.svelte:98`
- What the code does: `readAgain` finds the heading with `document.querySelector('[data-testid="wizard-page-card"] h1, …')` and sets `tabindex` by hand, a production path keyed on a test id. `.onboarding` is `min-height: 100vh` although it sits below the top bar. `handleManualSubmit` calls `submitPairing(codeInput)` without `void` or `await`.
- Expected: the heading is reached through a reference; the height follows the frame's band; a promise is marked as not awaited.
- Why: svelte-core-bestpractices (state over DOM queries); guide `responsive-design` ("Use dynamic viewport units … instead of `vh`"; `dvh` is Baseline 2022, widely available since 2025); pm-dev-frontend:javascript, first review rule.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-278 · polish · The list role is restored in one list of the area only
- Area: Accessibility in markup (area report 5, claim 5-17)
- Where: `AutoResultScreen.svelte` against the other lists with `list-style: none`
- Evidence: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:32-37`, `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:124`; without it: `pm-web-app/src/lib/views/onboarding/CompletedScreen.svelte:23`, `pm-web-app/src/lib/views/onboarding/HarnessNoneScreen.svelte:37`, `pm-web-app/src/lib/views/onboarding/SummaryScreen.svelte:25`, `pm-web-app/src/lib/views/onboarding/TokensScreen.svelte:25`, `pm-web-app/src/lib/views/onboarding/RolesReview.svelte:461`, `pm-web-app/src/lib/views/onboarding/SpeechLine.svelte:74`, `pm-web-app/src/lib/views/onboarding/SpeechLine.svelte:81`
- What the code does: one list gets `role="list"` through a spread "because the compiler rejects a role it reads as redundant"; seven others of the same styling do not.
- Expected: one rule for all of them.
- Why: WCAG 1.3.1; consistency.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-279 · polish · Dead rule, an old property value, a stale comment, an unused id
- Area: Dead code (area report 5, claim 5-18)
- Where: several
- Evidence: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte:181-187`, `pm-web-app/src/lib/views/onboarding/HarnessNoneScreen.svelte:83`, `pm-web-app/src/lib/views/onboarding/ModeScreen.svelte:8`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:31`, `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte:137`
- What the code does: the phone rule for `.result-table__act` styles a table that `screens.css:215-217` hides at the same width; `word-break: break-word` stands where the rest uses `overflow-wrap: anywhere`; the comment names `onboard.summary`, which `screens.ts:300-303` gives to `SummaryScreen`; `legendId` is set on the legend and referenced nowhere.
- Expected: removed or corrected.
- Why: pm-dev-frontend:css (no legacy patterns); plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C6

### WC-280 · polish · Small markup points
- Area: Accessibility in markup (area report 4d, claim 4d-24)
- Where: both views
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:2742-2746`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1118`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1387`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1293-1297`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1170`, `pm-web-app/src/lib/views/ProjectExplorerView.svelte:237`
- What the code does: the flow box is `role="group"` without a name. An open project gives the page two `<h1>`. The reorder hint is inside the Favourites heading and so part of its name. `announce={explorer !== null}` sits in a branch where `explorer` is null, so it is always false. `localeCompare` runs without the interface language.
- Expected: a named group or none, one page heading, the hint beside the heading.
- Why: WCAG 1.3.1 and 2.4.6; plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-281 · polish · The designer's first read has no loading or failure state of its own
- Area: Svelte (area report 4d, claim 4d-25)
- Where: ProcessDesigner, `loadAll` / `fetchAllData`
- Evidence: `pm-web-app/src/lib/views/ProcessDesigner.svelte:869-873`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:982-987`, `pm-web-app/src/lib/views/ProcessDesigner.svelte:2926`
- What the code does: there is no loading flag: until the read returns, the units list shows only the empty recipes group. A failed projects read is swallowed (`.catch(() => null)`), so the scope select then offers "this machine" only, without a word. Every load failure shows the key `designer.draft.restored_loading_failed`.
- Expected: the first read draws the skeleton, and a failed projects read is said.
- Why: components.adoc:531 ("a first read draws them in place of what is missing").
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C7

### WC-282 · polish · Leftovers
- Area: Dead code (area report 2a, claim 2a-19)
- Where: `Compose`, `ChatStatusCard`, `CredentialEntry`, `ActMenu`
- Evidence: `pm-web-app/src/lib/components/Compose.svelte:116`, `pm-web-app/src/lib/components/ChatStatusCard.svelte:33-36`, `pm-web-app/src/lib/components/CredentialEntry.svelte:13`, `pm-web-app/src/lib/components/ActMenu.svelte:260-262`
- What the code does: `IME_KEY_CODE` is declared and unused (the guard lives in `utils/ime.ts`); the `act` and `hold` branches are identical; `createEventDispatcher` is the legacy event form where the rest of the area uses callback props; the destructive confirmation shows an item's `disabledReason` as its consequence.
- Expected: Removed or merged; the consequence from a field of its own.
- Why: svelte-core-bestpractices, Avoid legacy features; plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-283 · polish · Smaller deviations, one line each
- Area: Text sinks and script rules (area report 4f, claim 4f-22)
- Where: several
- Evidence: `pm-web-app/src/lib/chat/messages.ts:68-73`, `pm-web-app/src/lib/chat/store.ts:108`, `pm-web-app/src/lib/chat/store.ts:1265-1266`, `pm-web-app/src/lib/views/SystemView.svelte:555-559`, `pm-web-app/src/lib/views/SystemView.svelte:645`, `pm-web-app/src/lib/views/SystemView.svelte:1077`, `pm-web-app/src/lib/views/SystemView.svelte:1106`, `pm-web-app/src/lib/views/StartView.svelte:1562`, `pm-web-app/src/lib/views/StartView.svelte:1544`, `pm-web-app/src/lib/views/StartView.svelte:1863`, `pm-web-app/src/lib/views/StartView.svelte:1406`
- What the code does:  - `key in REASON_KEYS` matches inherited names such as `constructor` (`store.ts:771` uses `Object.hasOwn`). - A raw-string draft fallback that only fires for JSON that is not a draft object. - `retryStream` relies on `this`. - `unmeasured_calls` is summed with `||` and never rendered. - Worker rows are keyed with the index; the two `Object.entries` each blocks have no key. - `start.decomposition.drafting` is rendered with an empty `workstream` ("drafting "). - The decomposition's `onChat` opens the chat without `startFreshChat`, unlike `openStartChat`. - Continue's `disabledReason` (the waiting sources) is also shown when the button is disabled only by `busy`. - An `aria-label` is built by joining two catalogue texts.
- Expected: each as its neighbour already does.
- Why: pm-dev-frontend:javascript review rules (`||` on a value that can be `0`); svelte-core-bestpractices (keyed each, no index key); `CLAUDE.md` (pre-1.0, no compatibility shims).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-284 · polish · Two generators of the client turn id, one without the fallback the other documents
- Area: Platform (area report 6a, claim 6a-14)
- Where: `ApiClient.sendChatTurn` against `createClientTurnId`
- Evidence: `pm-web-app/src/lib/api/client.ts:5181`, `pm-web-app/src/lib/chat/client.ts:137-154`
- What the code does: the client calls `crypto.randomUUID()` bare; the chat module guards it "over non-HTTPS LAN URLs".
- Expected: one generator.
- Why: `crypto.randomUUID` needs a secure context. The design's LAN listener is HTTPS (`doc/design/web-app/entry.adoc:56`), so there is no effect on the agreed transports.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C8

### WC-285 · polish · Literal font weights and wrong token fallbacks
- Area: Tokens and styles (area report 3a, claim 3a-17)
- Where: seven components
- Evidence: `pm-web-app/src/lib/components/MarkdownPreview.svelte:84`, `pm-web-app/src/lib/components/MarkdownPreview.svelte:97`, `pm-web-app/src/lib/components/ModelsChoice.svelte:472`, `pm-web-app/src/lib/components/NodeNarrative.svelte:278`, `pm-web-app/src/lib/components/NodeNarrative.svelte:337`, `pm-web-app/src/lib/components/NodeNarrative.svelte:354`, `pm-web-app/src/lib/components/NodeNarrative.svelte:398`, `pm-web-app/src/lib/components/NodeNarrative.svelte:448`, `pm-web-app/src/lib/components/OutlinePanel.svelte:192`, `pm-web-app/src/lib/components/OutlinePanel.svelte:203`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:392`, `pm-web-app/src/lib/components/PlanIntentPanel.svelte:457`, `pm-web-app/src/lib/components/PremiseEvidenceView.svelte:92`, `pm-web-app/src/lib/components/ProposalCard.svelte:310`, `pm-web-app/src/lib/components/ProposalCard.svelte:367`
- What the code does: `font-weight: 500/600/700/bold` instead of `--weight-medium`/`--weight-semibold` (700 is no step of the scale). `var(--text-sm, 0.875rem)` where the token is `0.8125rem`; `var(--radius-md, 6px)` where the token is `8px`.
- Expected: the weight tokens, and no fallback that disagrees with the token.
- Why: `doc/design/web-app/README.adoc:328` (the three weights), `doc/design/web-app/README.adoc:166` (a view names a token).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-286 · polish · RadioGroup rebuilds the arrow keys of native radios
- Area: Platform (area report 3a, claim 3a-18)
- Where: `RadioGroup` (ten callers, among them `DecisionView`, `StartView`, `SettingsView`)
- Evidence: `pm-web-app/src/lib/components/RadioGroup.svelte:100-122`
- What the code does: a `keydown` handler prevents the default and moves selection and focus itself. Native radios of one `name` already move, wrap and skip disabled options.
- Expected: the native behaviour, unless it was found wanting.
- Why: modern-web-guidance `forms` (native radio inputs; Baseline widely available).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-287 · polish · Small defects in ModelsChoice, ProposalCard, PairingQr, NavLink, PlanSettingsModal and NumberField
- Area: Text sinks and script rules (area report 3a, claim 3a-19)
- Where: as listed
- Evidence: `pm-web-app/src/lib/components/ModelsChoice.svelte:338`, `pm-web-app/src/lib/components/ModelsChoice.svelte:313`, `pm-web-app/src/lib/components/ProposalCard.svelte:75`, `pm-web-app/src/lib/components/PairingQr.svelte:17-23`, `pm-web-app/src/lib/components/PairingQr.svelte:45-47`, `pm-web-app/src/lib/components/NavLink.svelte:64-71`, `pm-web-app/src/lib/components/PlanSettingsModal.svelte:215-216`, `pm-web-app/src/lib/components/NumberField.svelte:260-268`
- What the code does:  - `ModelsChoice`: the `aria-labelledby` id is built from the raw harness id, so an id with a space breaks the reference. `tokensLabel` takes an unused `_translate` argument. - `ProposalCard`: a refused proposal without a finding gets the reason `not applied: ` with an empty placeholder. - `PairingQr`: draws twice on mount (`onMount` and the `$:` statement) and swallows a failed import with no text in its place. - `NavLink`: an address that is no app path renders an `<a>` without `href` that still acts on click, so it is not reachable by keyboard. - `PlanSettingsModal`: the conflict's Apply again is a second `primary` beside Save (disabled meanwhile). - `NumberField`: the never checkbox is named "Never" alone, without the field it belongs to.
- Expected: each named for what it is; one primary per screen.
- Why: `doc/design/web-app/README.adoc:392` (one primary); WCAG 2.1.1 for the anchor; WCAG 2.4.6 for the checkbox name.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C9

### WC-288 · polish · Dead rules in the global sheets
- Area: Dead code (area report 7, claim 7-17)
- Where: `base.css`, `choice-screen.css`, `lists.css`
- Evidence: `pm-web-app/src/styles/base.css:43-47`, `pm-web-app/src/styles/choice-screen.css:145-149`, `pm-web-app/src/styles/choice-screen.css:35-44`, `pm-web-app/src/styles/lists.css:23-25`
- What the code does: `#app` matches nothing (`app.html:41-42` has no such element; grep `id="app"` gives no hit). `.choice-screen__badge--warn` has no user. `.choice-screen__note` is listed in a shared rule and then overrides both of its properties. `.list-row:last-child` repeats the rule of `.list-row` exactly.
- Expected: A rule has an element it styles.
- Why: plain reading.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-289 · polish · The visually-hidden helper and `.mono` are redefined locally
- Area: Tokens and styles (area report 7, claim 7-18)
- Where: 7 places
- Evidence: `pm-web-app/src/styles/base.css:97-111`, `pm-web-app/src/lib/shell/TopBar.svelte:245-252`, `pm-web-app/src/lib/components/Chip.svelte:146-153`, `pm-web-app/src/lib/shell/CommandPalette.svelte:855-862`, `pm-web-app/src/lib/views/SettingsView.svelte:1862-1869`, `pm-web-app/src/lib/views/DecisionView.svelte:2921-2924`
- What the code does: `.sr-only` is global and is defined again in `TopBar`, `Chip`, `CommandPalette`, `ChatTranscript:431` and `routes/+layout.svelte:518`; `SettingsView` has a `.visually-hidden` twin; `DecisionView` and `EpicDecompositionView:845` redefine `.mono`, the first with a different size.
- Expected: One helper.
- Why: `pm-dev-frontend:css`, css-essentials (utilities defined once).
- Count: grep `\.(sr-only|visually-hidden)[^{]*\{|clip: rect` and `\.mono\s*\{`; `TopBar` and `DecisionView` opened, the rest counted by grep.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-290 · polish · `--view-band-block-size` assumes a 4rem top bar that has no fixed height
- Area: Tokens and styles (area report 7, claim 7-19)
- Where: `tokens.css`; used by `EpicView:1503`, `PlanView:3187`, `OverviewView:1862` and `:1912`, `WorkListColumn:386`
- Evidence: `pm-web-app/src/styles/tokens.css:136-138`, `pm-web-app/src/lib/shell/TopBar.svelte:208-217`
- What the code does: The token is `calc(100vh - 4rem)` and its comment calls the top bar fixed at 4rem. `.app-header` sets only padding and a border; its height follows its content and the notices tier below it is not counted.
- Expected: The band is derived from what stands above it.
- Why: plain reading of the token's own comment against `TopBar`.
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: C10

### WC-291 · polish · Five places copy an array only to sort, reverse or search it from the end
- Area: Platform (legacy scan, guide `copying-array-methods`) (area report scan, claim L-1)
- Where: chat store, `Chat`, `DecisionView`, `PlanView`
- Evidence: `pm-web-app/src/lib/chat/store.ts:1368`, `pm-web-app/src/lib/chat/store.ts:1433`, `pm-web-app/src/lib/components/Chat.svelte:272`, `pm-web-app/src/lib/views/DecisionView.svelte:212`, `pm-web-app/src/lib/views/PlanView.svelte:1765`
- What the code does: Each place writes `[...list].sort(…)`, `[...list].reverse()` or `slice().reverse().find(…)`. `toSorted`, `toReversed` and `findLast` do the same without the copy; they are Baseline widely available and already used in `lib/voice/preferences.ts` and `lib/i18n/index.ts`.
- Expected: One way to sort or reverse without changing the source list.
- Why: plain reading; kept match of the legacy scan (8 matches, 5 kept, 3 dropped).
- Status: new
- Old id: none
- Second look: not required (below major)
- Cluster: none
