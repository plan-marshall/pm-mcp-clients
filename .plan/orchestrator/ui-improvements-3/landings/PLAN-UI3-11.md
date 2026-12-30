# Landing Analysis: PLAN-UI3-11 — Projects, starting work, and the decomposition of an epic

epic: ui-improvements-3
workstream: WS-05
pr: #1055 (merge commit `f89bee04f`, 82 files) and #1057 (`b2952754c`, 43 files), 2026-12-30

> Landing record, analysed 2026-12-30 from the landing message and three read-only leaves (start and guard; decomposition; projects and setup). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `b2952754c`.

## Verdict

All seven deliverables are shipped, three of them with gaps the message does not name. No blocker: no path was found that releases, unenrols or abandons the wrong project, or commits another draft than the one shown (but for the window between check and commit, which the message names). **Seven majors remain** in the files of this plan, three of them new.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — setting up a project | shipped |
| D2 — the projects and leaving one | shipped; the setup tab has no leaving guard |
| D3 — the state of a source | shipped; WR2-162 not met in the running app |
| D4 — adding a source | shipped; a typed description can be left out |
| D5 — what is about to start | shipped; WR2-169 for the empty title only |
| D6 — the decomposition | shipped; WC-020 in part, WR2-311 on the epic's page only |
| D7 — the findings of the code audit | shipped; WC-044 and WC-129 in part, and the 11 rows the message lists |

## State of the pull requests

- Provider, read 2026-12-30: 0 unresolved threads (none on #1055, 7 on #1057); findings in review bodies 24 of 24 handled, by the message.
- All runs on `main` at `b2952754c` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`.
- Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major, new:** _Add a credential_ changes the address, not the view: the settings page does not adopt its address (CHECKED) | `SourceList.svelte:257`, `routes/settings/+page.svelte` | PLAN-UI3-26 |
| **Major, older form, new guard:** a typed description disappears when another source is added, and the work starts without it (CHECKED) | `StartView.svelte:1948`, `:1073` | PLAN-UI3-26 |
| **Major, older id, new hint:** a changed title keeps the old id, and the page says it comes from the title (CHECKED) | `StartView.svelte:1814`, `:1337` | PLAN-UI3-26 |
| **Major, older:** the setup tab of a project loses typed values and an unsaved mark without asking (CHECKED) | `ProjectExplorerView.svelte:383-417` | PLAN-UI3-26 |
| **Major, older:** in the wizard _Accept_ runs no check, so _Agree_ stays off or on wrongly (CHECKED) | `StartView.svelte:1874` | PLAN-UI3-26 |
| **Major, older filter, now in both views:** the line after `committed` names dropped and locked plans as able to start (CHECKED) | `decompositionThen.ts` | PLAN-UI3-26 |
| **Major if the runtime announces a check before its answer, else minor; new:** _Agree_ refuses over the same plans (CHECKED; the runtime was not read) | `EpicDecompositionView.svelte:605` | PLAN-UI3-26 |
| Some 17 minors in the same files | listed in the spec | PLAN-UI3-26 |
| Minor, older: "Only this time" and "For this project" send the same request; whether the contract has a member for the scope was not read | `StartView.svelte:1195` | this record |
| Minor, suspected: two quick saves on the setup tab can show a false conflict | `ProjectExplorerView.svelte:895` | this record |

## What the message leaves to others

- Left for a follow-up: the timer of the cleanup and the mark before the navigation in the reports: PLAN-UI3-12. The terminal's line after `committed`, its "registrier…" words and "+ add": PLAN-UI3-19.
- Its 15 asks to core and the daemon (section c) are not filed. `open_entries`, the count of entries not started behind a line of the release, belongs to them and is not in the message.
- Its 23 questions: `epic.md`, _Decisions_, 2026-12-30.

## Residue

No worktree or branch of the plan is left. `land-spec-lessons-ui3-11` with #1060 is its session's own pull request on the skill.

Not repaired, each with its reason in the message: WR2-336, WR2-152 (height), WC-105, WC-178, WC-198 (two lines), WC-200, WC-202, WC-269 (lists without ids), the chat of the setup beside the step (documentation #311, S-2).

## What later plans must know

- A form with typed text registers with `UnsavedChangesGuard`; navigation a person makes asks, a redirect of the app never does, Back and Forward are not asked.
- Two answers of one revision are ordered by `createCutOrder` (`display/cutFreshness.ts`); `sameCutPlans` compares what a person reads.
- The German words of a project: "eintragen", "austragen", "abgeben".

## Claims of the message

- Too strong: "a missing credential leads to the credentials of the settings"; "says where the id comes from"; "a true list of what ends and what stays" (not against the mock); WC-020 and WC-044 "repaired"; the title of #1055, "a form with typed text asks before the app leaves it".
- Tests that stay green over a defect: `SourceList.test.ts:127` (the address only), `StartView.test.ts:2399` (not the id), `RecipeReadyView.test.ts` (a matching pair is handed in), `decompositionThen.test.ts` (every plan staged).
