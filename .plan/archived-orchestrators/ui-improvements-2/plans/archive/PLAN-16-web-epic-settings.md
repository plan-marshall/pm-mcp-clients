# PLAN-16: An epic gets its settings dialog, _Epic settings…_, beside _Plan settings…_

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-14 on the operator's word in the grilling of the staged specs (Q9, then Q14 to Q17, "do as
> proposed"): "Why not modelling a settings dialog? … can we do this right now, because we already have the styleguide?" The design is decided here
> from the style guide, with no separate design round. This spec is SELF-SUFFICIENT. **It adds no dependency.** The one new component, `EpicSettingsDialog`,
> is approved by the operator (Q15). Four deliverables.
>
> Fifth grill run (2026-12-15): in a state whose act table does not offer `auto` or `common_files` the dialog shows the field read-only with the reason (a held epic has `auto` but no `common_files`, a landing epic neither; `byState.ts:362-387`, `:388-407`); `landing` joins the D3 test list; the dialog sends through callback props into `WorkControlPanel.handleAction`, as `PlanSettingsModal` does; the unused origin prop is dropped until the wire serves one; the German rule set of PLAN-11 is cited for new `de` strings.
> Sixth pass (2026-12-15): the scope wording no longer says "with its origin" (the dialog has no origin).

## Objective

A plan has _Plan settings…_, a dialog that shows each value with where it comes from and changes it (`doc/design/shared/work-actions.adoc` § A Plan's
Settings, built as `PlanSettingsModal.svelte`). An epic has no such place: its values (whether it starts its plans by itself, how many files a plan may
share with a running one, how many plans run at once) stand as one-act controls in its action bar (`work-actions.adoc` § An Epic's Actions,
§ Automatic: On or Off), and PLAN-28 needs a place where an epic's identity mark can be changed after the epic has started. Give the epic
_Epic settings…_: one dialog, shaped like _Plan settings…_, that shows the epic's values, each with its origin where the epic resource serves one (it serves none today), and changes
them with the requests the action bar already sends. The action bar keeps its controls. PLAN-28 adds the mark to this dialog.

## The act is client-only

The epic's _Epic settings…_ act is CLIENT-ONLY (the operator, 2026-12-14, on verified facts): neither the mock (`MockRuntimeEngine.buildEpicActions` offers `next`, `auto`,
`common_files`, `decompose`, `findings`, `watches`, `chat`, `archive`, `cancel`) nor `pm-api`'s `EpicResource` lists an epic `settings` act, and `EPIC_ACTS` of `byState.ts` has no `settings`.
The dialog opens from a client-side _Epic settings…_ overflow entry: `byState` gains `settings` for the epic locally, `actsFor` keeps it for epics in every state except `ended`, and the
automatic and common-files changes send the acts the mock already offers (`auto` with `{enabled}`, `common_files`), with no new request to the runtime. Deliverables 1 and 3 are built on this.

## Decisions (taken by the operator 2026-12-14, "do as proposed")

| Question | Decision |
|---|---|
| What the dialog holds | The epic's existing values, each with its origin (`from the epic`, `from the project`, `from the machine`) **where the epic resource serves one** — as _Plan settings…_ shows them: _Automatic_ (`auto_start`), _Common files allowed_ (`overlap_max_files`), and the scope (`scope`). The identity mark is NOT part of this plan: PLAN-28 adds it to this dialog. **The dialog has NO origin prop until the wire serves one (2026-12-15: an unused prop is dropped, not kept for later).** **Read at `4c126e10` (the orchestrator's check of the grilling): `EpicResource` carries `autoStart`, `overlapMaxFiles`, `scope` and `running` and NO origin member (`EpicResource.java:50-68`, `client.ts:742-743`), so today the dialog shows the value with no origin (Deliverable 3's fallback). Serving an origin is a wire change and a request to core: it is the operator's decision and not part of this plan (a register item).** |
| How a value changes | With the same one-act request the action bar sends today: _Automatic_ through the epic's `auto` act, _Common files allowed_ through its `common_files` act (`byState.ts:270,276`; `overlap` is only the id of the control dialog, `WorkControlPanel.svelte:126`; `handleAction`; `auto` takes `{enabled}`, so the dialog passes the value it sets, `:622`). The scope has no request of its own today (it is raised by one through _Next plan_'s `raise_scope`, or in the project's settings, `work-actions.adoc` § An Epic's Actions): the dialog shows it read-only (the dialog has no origin) and names those two ways; it sends no new request. |
| A value the state does not offer | The dialog shows _Automatic_ and _Common files allowed_ in every state, but a field is editable only when the epic's act table for that state lists its act (`auto`, `common_files`: running `byState.ts:270,276`, waiting for you `:326,332`, held `auto` only `:376`, landing none `:388-407`). Where the act is not in the state's table the field is shown read-only with its value and the reason (in the catalogue, `en` and `de`); the dialog never sends an act the table does not list. |
| The action bar | Keeps _Automatic_, _Common files_ and _Next plan_ as they are; the dialog is a second place, not a move. |
| Which client | The web only. The shared section says the terminal sets the same values through its existing epic commands; a terminal settings listing is a register item of the epic, not this plan's. |
| The requirement | Use case UC-CTL-5 covers a plan's settings only; an epic's settings have no use case. The landing report names it as a lead for `plan-marshall-documentation`; it is never written there from here and does not block this plan. |

## Deliverables

1. **The design: _An Epic's Settings_**
   - What: a section "An Epic's Settings" in `doc/design/shared/work-actions.adoc` after § Automatic: On or Off, with a figure in the shape of the plan's
     (`Settings · relay-hardening`, the values grouped, `[Close]`). The section says plainly that no origin is served for an epic today, so each value shows its
     origin only where the epic resource serves one, and the figure does not show an origin the build cannot produce. It also states that the act is client-only
     (no listed epic `settings` act; the dialog sends the acts the action bar already sends). It carries the open/value/apply steps named as the plan's are
     (`epic-settings.open`, `epic-settings.value`, `epic-settings.apply`), the decisions above as rules, the refusal and "changed meanwhile" taken from
     the acts the values use (§ Changed in Two Clients at Once), and the terminal sentence. The act is named _Epic settings…_ (`Epic-Einstellungen…`),
     a noun with `…` because it opens a dialog (`texts-and-languages.adoc:98`, `components.adoc:344`). The act's place in the epic's action table
     (§ An Epic's Actions: every state except `ended`), the epic view's act row (`epic-view.adoc`), and the texts in `en` and `de` in
     `work-actions-texts.adoc`. Link the section from § An Epic's Actions; restate nothing the plan's section already says, link it. It states the read-only-with-reason rule for a value whose act the state does not offer.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when: `work-actions.adoc` carries the section with the figure, the three steps and every decision of the table above; the action table lists _Epic settings…_; `epic-view.adoc` and `work-actions-texts.adoc` carry the act and its texts in both languages; `asciidoc verify-links` over `doc/design` reports no new finding (evidence order: `none`).
2. **The dialog component**
   - What: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte` on the design `Dialog` (`Dialog.svelte`), modelled on `PlanSettingsModal.svelte`
     (its value-with-origin rows, its `FormStatus` line, its notice and conflict handling), not a copy of it: the values of Deliverable 1, with NO
     origin (the epic resource serves none, so the component has no origin prop until the wire does); _Automatic_ as a switch and _Common files allowed_ as a number field, each applied with its act (the acts the action bar
     already sends) through callback props the host supplies, as `PlanSettingsModal` receives `onApply`: `WorkControlPanel` passes functions that call its `handleAction` (`auto` with `{enabled}`, `common_files` with `{count}`), so the dialog imports no API client and the request path stays one; a field whose act the state's table (`byState`) does not list is read-only with its reason (decision table); the scope read only and
     the sentence naming its two ways. A refusal or a "changed meanwhile" of an act is shown as the act shows it today. All strings in the catalogue
     (`control.epic.settings.*`, `en` and `de`); every new `de` string follows the German rule set of PLAN-11's Standing Constraints (cited by name, not repeated here).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: `EpicSettingsDialog.test.ts` fails first (the file does not exist) and asserts each value and no origin text, that a field whose act the state does not offer is read-only with its reason and calls nothing, that switching _Automatic_ calls the host's callback for the `auto` act with the value it sets (`{enabled}`, never a flip), that a changed _Common files allowed_ calls the callback for the `common_files` act, that the test reaches no API client, that the scope has no field and names its two ways, and that a refusal is shown in the dialog (evidence order: `test-first`).
3. **The act on the epic**
   - What: _Epic settings…_ in the epic's act row, a client-side overflow entry (`WorkControlPanel.svelte`, where the plan's _Plan settings…_ opens `PlanSettingsModal`), offered in every
     state but `ended`, opening the dialog; `EpicView.svelte` passes what the dialog needs (the epic's resource: `auto_start`, `overlap_max_files`,
     `scope`, no origin: the wire serves none).
     The focus returns to the act on close. **How the act reaches the row (read by the orchestrator's check; the fallback is decided):** the row is
     built by `actions/byState.ts` (`EPIC_ACTS`, `actsFor` `:733-751`), not in `WorkControlPanel`, and `actsFor` keeps only the table acts the runtime
     offers (`getEpicActions`), and no epic `settings` act is listed (see _The act is client-only_). So `byState` gains `settings` for the epic locally,
     `actsFor` keeps it for epics in every state except `ended`, whatever the offered list names, and the dialog sends the acts the action bar
     already sends (`auto` with `{enabled}`, `common_files`), with no new request to the runtime. Also: `handleAction` sends any
     `settings` act to `openSettings()`, which reads the plan's settings, so for an epic `chooseEpic` (`WorkControlPanel.svelte:419-454`) must catch it first; and
     `WorkControlPanel` is mounted with `hideBar` as the row-menu act runner in `OverviewView.svelte:1407-1424` with no epic resource: that host does NOT offer
     the entry (it has no epic resource), and `OverviewView.svelte` is on the Expected Surface for it.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `byState` test asserts the epic's table lists `settings` for every state but `ended` and that `actsFor` keeps it client-only, for every state but `ended`, whatever the offered list names; a `WorkControlPanel` test asserts _Epic settings…_ on a running, a waiting, a held and a landing epic and not on an ended one, that the dialog of a held epic offers _Automatic_ editable and _Common files allowed_ read-only with its reason and that of a landing epic both read-only, that a change in the dialog reaches `handleAction` through the callback props, that it opens the epic dialog and makes no plan-settings read, that the `hideBar` host without an epic resource does not offer it, and that the focus returns to the act on close; an `EpicView` test asserts the dialog shows the epic's values (evidence order: `test-first`).
4. **The keyboard path, the e2e step and the browser check**
   - What: one step in `pm-web-e2e/tests/epic-view.spec.js` opens _Epic settings…_ on the mock's running epic, switches _Automatic_ off and sees the
     action bar's toggle read `Automatic: off` (the epic's `auto` act is an overflow act, `byState.ts:273`, so the step reads the toggle inside the overflow menu). A browser check of the dialog at 1440, 1024 and 390 px, `en` and `de`, light and dark, keyboard only
     (open, change, close with one `Escape`).
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the e2e step passes under `-Pe2e` and fails while the dialog does not send the act; the landing report names each view checked and what was seen, and the lead for UC-CTL (an epic's settings) for `plan-marshall-documentation` (evidence order: `test-first`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **German (2026-12-15).** New `de` strings follow the one German rule set written in PLAN-11's Standing Constraints (du-imperative, the glossary, runtime text labelled); this plan cites it by name and does not repeat it.
- **The design is decided** (§ Decisions). A question it leaves open is the operator's: stop and report, never decide it in the code. **No new request to the runtime**: a value the existing acts cannot change is shown, not made editable.
- **New component: `EpicSettingsDialog` only**, approved. A second component or a dependency is the operator's decision: stop and report.
- **Layout evidence.** The component tests run in jsdom with no component CSS and no layout: a width or a wrap is asserted by markup and the `<style>` source read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), or in the browser check; never by a computed style there.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20160 PM_WEB_PORT=20161 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20160`, app `20161` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED (read at `4c126e10`, 2026-12-14): _Plan settings…_ is `PlanSettingsModal.svelte` (on `Dialog`, grouped values with origin, `notice`, `conflict`), opened from `WorkControlPanel.svelte`; its design is `work-actions.adoc:143-172`, its texts `control.settings.*` (`control.en.properties:53-57`)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: PlanSettingsModal.svelte uses Dialog with conflict and notice props, opened from WorkControlPanel.svelte:1212; work-actions.adoc:143; control.en.properties:53-57
- OBSERVED: the epic's values are one-act controls in its action bar (`work-actions.adoc:192-245`); `WorkControlPanel.svelte` derives `automatic` (`:149`) and `commonFiles` from `actions?.overlap_max_files` (`:150`) and has the control dialogs `raise` and `overlap` (`:126`); `EpicView.svelte:983` passes `autoStart={resource?.auto_start ?? null}`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: work-actions.adoc:191-245; WorkControlPanel.svelte:149-150, :126; EpicView.svelte:983
- OBSERVED: no epic settings place exists (`EpicView.svelte` has no settings); the settings of a thing open in a dialog named by its noun and `…` (`texts-and-languages.adoc:98`, `components.adoc:344`)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: EpicView.svelte has no settings text; texts-and-languages.adoc:98 and components.adoc:344 give the rule
- OBSERVED (the orchestrator's check of the grilling, `4c126e10`; this REPLACES the hypothesis that the epic resource serves origins): `EpicResource` has no origin member (`pm-api/.../EpicResource.java:50-68`: `autoStart`, `overlapMaxFiles`, `scope`, `running`; the client type `client.ts:742-743`), so the dialog shows no origin today; the landing report names the gap. (The plan's settings carry an origin per value, `PlanSettingsValue.origin`, `client.ts:852-857`, which is why _Plan settings…_ can show them; `epic_auto_start_origin`, `client.ts:1720-1722`, sits on `StartReadyResource`, not on a settings resource: corrected by the cleanup of 2026-12-15.)
  - verdict: contradicted | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: yes | evidence: re-read: client.ts:1709-1722 puts epic_auto_start_origin on StartReadyResource, not on a settings resource; the per-value origin is PlanSettingsValue.origin (client.ts:852-857). The core of the claim holds. The spec bullet now says so (rescoped)
- OBSERVED: the epic's acts are `auto` and `common_files` (`byState.ts:270,276`, role overflow `:273,279`); `overlap` is a control-dialog id (`WorkControlPanel.svelte:126`); `auto` takes `{enabled}` (`handleAction` `:622`, `payload.enabled ?? !automatic`). `actsFor` (`byState.ts:733-751`) keeps a table act only when the offered list names it. OBSERVED (verified, the operator, 2026-12-14; this REPLACES the hypothesis that the runtime or the mock lists an epic `settings` act): `MockRuntimeEngine.buildEpicActions` offers `next`, `auto`, `common_files`, `decompose`, `findings`, `watches`, `chat`, `archive`, `cancel`, `EpicResource` of `pm-api` lists no epic `settings` act and `EPIC_ACTS` of `byState.ts` has no `settings`: the act is client-only (see _The act is client-only_).
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: byState.ts EPIC_ACTS :249 has auto :270 and common_files :276, no settings; WorkControlPanel.svelte:622, actsFor :733-751; MockRuntimeEngine.java:6108-6130 buildEpicActions; EpicResource has no settings act

## Expected Surface

- OBSERVED: `doc/design/shared/work-actions.adoc`
- OBSERVED: `doc/design/shared/work-actions-texts.adoc`
- OBSERVED: `doc/design/shared/epic-view.adoc`
- OBSERVED: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/EpicSettingsDialog.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-app/src/lib/actions/byState.ts`
- OBSERVED: `pm-web-app/src/lib/actions/byState.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte` (the `hideBar` host near `:1407-1424`, which does not offer the entry)
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties`
- OBSERVED: `pm-web-e2e/tests/epic-view.spec.js`

## Dependencies and Sequencing

- Depends on: none
- Order (the operator, 2026-12-14): first wave, with PLAN-4 and PLAN-5; before PLAN-28, whose Deliverable 3 adds the mark to this dialog (this plan adds nothing about the mark) and which waits for core's answer, PLAN-6, this plan, PLAN-8, PLAN-10 and PLAN-21. It shares `EpicView.svelte` with PLAN-5, PLAN-7, PLAN-9, PLAN-10 and PLAN-28 and `WorkControlPanel.svelte` with the parked PLAN-3 (one or two code files each, under the five-file threshold): it can run beside the view plans, taking the hunks as two.
- Adjacent to: the terminal's epic commands (they keep setting the same values; a terminal settings listing is a register item); the lead for an epic-settings use case in `plan-marshall-documentation`.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-16-web-epic-settings.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
