envelope_version=1
sender_type=plan
sender_id=rb-ui3-26-nothing-typed-is-lost-in-start-and-setup
epic=ui-improvements-3
kind=landing
created=2026-12-30T19:03:01Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-26-nothing-typed-is-lost-in-start-and-setup
epic=ui-improvements-3
pr=#1066
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
```

# Landing: PLAN-UI3-26 — Nothing typed is lost, and the start says what it sends

Merged as `8ee6abe3c` (#1066) on 2026-12-30T18:41Z. 52 files. Executor and lane matched at setup (0.1.2351); the lane moved to 0.1.2369 on `main` during the run (#1067).

## Deliverables

- **D1 The start sends what the person typed** — done. The start asks the step question before Continue and before Start while text of ① is pending; the id is sent only when typed; _Add a credential_ leads to the credentials of the settings (the settings page adopts its address); the minors (accept reason after Abandon, error block and _Not now_, busy per entry, `remoteInfo`) have tests. Browser test `start.spec.js` "leads from "Add a credential" …".
- **D2 The draft of an epic says what holds** — done. The wizard's Accept runs the check; the line after `committed` names staged plans only; _Agree_ with a read under way commits the same plans and refuses different ones in both views; the minors and the three items decided on 2026-12-30 are in. Browser tests in `decomposition.spec.js`.
- **D3 A project's setup keeps what was typed** — done. The setup tab asks once, _Stay_ keeps value and mark, _Save_ asks nothing; the minors and decided items are in; five design documents updated. Browser tests in `projects.spec.js`.
- **D4 The mock and the words** — done. The scenarios `projects` and `projects-and-start` serve rows that fit their counts, in the one order, and every row opens its view; `start.chat.disabled.tool_set_advisory` in both packs and read by both clients; German `project.identity.enrol_in_terminal`; seven keys without a reader removed.

Pull requests of the plan: #1066 only.

## Hypotheses

- "The contract lets a start go without an id" — confirmed: `create (title?, plan_slug?|epic_slug?, mark?)`, `pm-mcp-core/doc/specification/state-catalogue/09-bootstrap-and-lessons.adoc:87`, `:443`; the terminal sends the id only when typed (`StartDialogue.java:820-830`).
- "`project.completed.title` has no reader" — refuted: `StateDialogue.java:1665`, `:1694`, `ProjectCommand.java:143`. The key stays; the web reads it now too.
- "The design names the sentence of `tool_set_advisory`" — refuted: `18-starting.adoc:122` names only the key. The words are written from core's definition (`pm-mcp-core/doc/specification/state-catalogue.adoc:93`).
- "`work-actions.adoc` is under `doc/design/web-app/`" — refuted: it is `doc/design/shared/work-actions.adoc`.
- "#1059 changes the leaving guard" — confirmed; this plan built on it (`UnsavedChangesGuard`, `passesLeaveGuards`) and added no second guard.

## Findings

- Gate 2 review of the plan's diff: no major, 9 minor, all fixed. Review of those fixes: 1 major (the instruct dialog used the page's busy flag) and 5 minor, fixed. Two further agent reviews of the fix rounds: 3 minor and 1 minor, fixed. Review of the fixes of CodeRabbit's findings: 1 minor not followed (see Residue).
- CodeRabbit reviewed `1260ba36b`: 6 minor inline findings, no finding in the review body beyond them; all fixed in `5ddd0e881`, answered and resolved. No reply of CodeRabbit to the answers arrived before the merge.
- Sourcery refused the size (4,994 changed lines, limit 2,500); optional.
- Sonar: 0 open at every analysed head; coverage of new code 94.4 %.

## Decisions taken without asking

- The step question of #1059 ("Continue without what you typed?") stands in place of the spec's Add/Discard dialogue.
- The id is sent only when typed; with a changed title and no typed id the field is empty with `← from the title`. After a taken id the free id is shown, not sent, and the web remembers it for that title (no wire change). The mock keeps an id only for `plan_id_taken` and only under the title it was refused with.
- "The release names them" is met by the dialogue's counts line, as the design shows it (`project-explorer.adoc`, _What ends_), with the rows the read brings; the dialogue lists no names.
- Lane decisions written into the design: _Agree_ refuses on a later revision even with the same plans; the overlap names the other plans without paths; a tab change asks with the page wording and _Leave_ discards the typed values; a gone run is named by its checkout, else by the id of the address.
- A refused instruction whose dialog was closed opens it again with its words; with another dialog open the page says the refusal and the words wait for their dialog.
- Continue and Start wait while the reference of an issue or pull request is being submitted.
- Implementation by four parallel sub-agents, one per deliverable, and one for the fixes.
- #1059's branch head was merged into the plan branch before it landed, to build on the real guard; the pull request opened only after #1059 was on `main`.
- Commits no reviewer bot saw: `5ddd0e881` (the fixes of CodeRabbit's six findings, read by an agent) and the merges of `main` (#1058, #1067, #1065).
- No attribution trailer on the commits and no footer in the pull request, as the session's instructions asked.

## Questions asked

None of the operator. Two sessions were asked: the owner of #1059 for its landing time, and the PLAN-UI3-15 session about five parallel builds and to hold merges during the last gate round.

## Residue

- Ask to core: whether `create` without a slug derives the id again from a title sent with it is unspecified (`phase-workflows/01-planning-phases-1-2.adoc:313` says "from the plan's sources"); the mock does.
- Mock: an epic started under the title "Relay Hardening" takes the id of the fixture row `relay-hardening` and then answers with the fixture epic; a browser test relies on that id (`decomposition.spec.js:145`), so it stayed. A row-only epic answers its resource and process only; intent, actions and settings answer not found.
- The mock sends `epic.decomposition_changed` before it answers a check; the daemon was not read for this.
- Terminal client: the ready step shows the stale proposed id after a title edit (`StartRenderer.java:166-175`); outside this plan's surface.
- `routes/settings/machine/+page.svelte` adopts no address (legacy address, nothing links to it).
- Six more keys without a reader, not in the spec's list: `project.act.start_plan[.title]`, `project.act.start_epic[.title]`, `project.setup.title`, `project.release.title` (names as the lane reported them).
- Wizard: inline forms drop words on Close or another plan's Edit; _Instruct again_ sends the objective again; `DecomposeAgainDialog` asks through its own `ConfirmDialog`.
- Continue and Start show no reason while a reference is being submitted; dictation heard during a sent instruction is dropped when the instruction is taken.
- `components-fields.adoc#submit`: the sentence about the description field is inexact since #1059.
- The step line's hidden status word for a skipped step lacks `{reason}`; `whatFollowsTheCommit` leaves out a staged plan whose only dependency is locked.
- Several large view files are not prettier-clean on `main` (`format:check` is not part of `lint`).
- Unstable under load: the pairing helper (`pm-web-e2e/tests/helpers/pairing.js:69`, header not found in 20 s) failed once in `voice.spec.js:188` and once in `chat.spec.js:86`; green in the other runs.
- This runbook: see what the run taught, told to the operator.
