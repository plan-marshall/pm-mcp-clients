# Landing Analysis: PLAN-UI3-26 — Nothing typed is lost, and the start says what it sends

epic: ui-improvements-3
workstream: WS-05
pr: #1066 (merge commit `8ee6abe3c`, 52 files), 2026-12-30

> Landing record, analysed 2026-12-30 from the landing message and three read-only leaves (the start; the draft of an epic; a project's setup with the mock and the words). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `8ee6abe3c`.

## Verdict

All four deliverables are shipped, and the seven majors the plan was cut for are repaired. No blocker: no path was found that commits another draft than the one shown, or releases the wrong project. **Eight majors remain** beside the repaired places. One is new with this plan (a reference under way holds the next entry), one is a gap in its new question (the mark's _Letters_ / _Glyph_), one lies on the path it added (a failed check after _Accept_); the other five are older.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — the start sends what the person typed | shipped; one general question stands in place of _Add_ / _Discard_ |
| D2 — the draft of an epic says what holds | shipped; the wizard's forms still drop words |
| D3 — a project's setup keeps what was typed | shipped; the kind of a mark is not counted as a change |
| D4 — the mock and the words | shipped |

## State of the pull request

- Provider, read 2026-12-30: 6 review threads, 0 unresolved. The commits after CodeRabbit's review (`5ddd0e881` and three merges of `main`) were seen by no bot, one of them by an agent; by the standing rule that is enough.
- All five runs on `main` at `8ee6abe3c` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`.
- Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major, new:** a reference being added on one entry holds _Continue_ and _Start_ of the next, without a reason (CHECKED) | `StartView.svelte:434`, `:1220`, `:1460` | PLAN-UI3-13, 7 |
| **Major, older:** _Back_ at ② drops a typed title, id or mark (CHECKED) | `StartView.svelte:1229`, `:1040-1053` | PLAN-UI3-13, 7 |
| **Major, on the new path:** a check that fails after _Accept_ leaves the old findings and no way to ask again (CHECKED; that the answer of an instruction carries the old findings was seen in the mock only) | `StartView.svelte`, `acceptReadBack` | PLAN-UI3-13, 7 |
| **Major, older:** _Instruct again_ of the wizard sends the plan's objective as an instruction (CHECKED) | `StartView.svelte:2120-2125` | PLAN-UI3-13, 7 |
| **Major, older:** the wizard's forms drop typed words unasked, in four ways, not two as the message says (CHECKED) | `DecompositionReviewView.svelte` | PLAN-UI3-13, 7 |
| **Major, gap in the new question:** _Letters_ / _Glyph_ of a mark counts as no change (CHECKED) | `IdentityMarkField.svelte:203` | PLAN-UI3-13, 7 |
| **Major, older:** _Apply yours again_ sends the older text and drops what was typed meanwhile (CHECKED) | `ProjectExplorerView.svelte:984-1005` | PLAN-UI3-13, 7 |
| **Major, older, terminal:** after a changed title the old id is printed "← from the title" (CHECKED) | `StartRenderer.java:166-175` | PLAN-UI3-19 |
| Some 12 minors in the same files | listed in the spec | PLAN-UI3-13, 7 |
| Minor: the line after `committed` leaves out a plan whose dependency has shipped, because the cut calls shipped, running and paused alike `locked` | `decompositionThen.ts` | ask to core |

The message names two keys without a reader that are none: `project.release.title` is read by both clients (CHECKED), `project.setup.title` does not exist.

## Tests that prove less than they say

- "asks before Continue goes on over a reference typed in the open form" and "keeps the description that documents were picked over": by reading, green before the repair too.
- "closes the read-back and says why where the check could not be run" stays green over the third major.
- "does not post the issue to an entry the view left" accepts the first major in its comment.
- Browser tests exist for the overlap, Escape and _Accept_ of the draft; _Agree_ with a read under way has unit tests only.

## What the message leaves to others

- Asks to core, not filed: what `create` does without an id when the title was changed or an id refused; the state of a dependency in the cut. Both in the watch on asks.
- Left as it is: a row-only epic of the mock answers its resource and process only; the epic "Relay Hardening" takes the id of a fixture row; the pairing helper of the browser tests can time out on a loaded machine (`pairing.js:69`, seen twice in this run with five builds at once).
- Its decisions taken without asking, and the questions of the analysis: `epic.md`, _Decisions_, 2026-12-30.

## Residue

No worktree or branch of the plan is left. Its notes stay in `.plan/temp/`.

## What later plans must know

- `beginAct` in `StartView.svelte` ties `busy` to the entry an act was made on; a flag of one's own does not get that for free.
- `agreedCutStands` (`display/cutFreshness.ts`) decides whether an agreement holds: the same plans, and no later revision on the page.
- `create` sends an id only when it was typed; the mock then takes it from the title.
