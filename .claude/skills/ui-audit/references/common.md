# What all four audits share

Read with the one file of the call. Contents: what wins, the pin, the skills, the six dimensions, severities and
scores, ids, the finding and report forms, honest coverage, word tables, baseline, second look, questions, clusters,
before filing.

## What wins

Read first, at the pin: `CLAUDE.md`, `AGENTS.md`, the design index `doc/design/README.adoc` and from it the documents
of the client under audit (`doc/design/web-app/`, `doc/design/terminal-client/`, `doc/design/shared/`). `full` reads
them whole. `normal` reads the indexes whole and, for every view it judges, the document of that view and the
shared documents its acts fall under (decisions, time, words): a finding or a question about an act is written
only after the passage on that act was looked for.

The rules of the repository and the agreed design win over every skill and over general advice. Advice that
contradicts them is never a defect of the client. It is a question for the operator, and only when the design has not
settled it already.

### Settled questions

A question the operator has decided is not raised again. Where decisions live: the design documents (each states its
status), the ADRs in `doc/adr/`, and the ledger of the epic (`.plan/orchestrator/<epic>/`, its decision log and the
drained reports). Before a finding argues against the way something is built, look there. A finding that reopens a
decision is dropped, or, when the decision's reason no longer holds, becomes a question that names the decision.

## The pin

The run looks at one commit: the one `prepare.sh` printed (`$COMMIT`). Every quoted line is that commit's. The one
exception is the orchestrator ledger: what is settled or already planned is read on `origin/main`, the newest
(`git show origin/main:.plan/orchestrator/<epic>/…`, not the worktree's copy), and cited as such. Sub-agents are told so. The date in the names of the run (folder, sender id) is the day it started. At the
end, list what reached `main` in the client since the pin (`git log --oneline $COMMIT..origin/main -- <module>`) and
look again at what those commits touched, or say that it was not looked at again.

## The skills

Each is loaded when its part begins, and the report's skills table says per skill what it added and what it did not
cover. Check before the run that each is in the session's list (SKILL.md, _Before anything starts_).

| Audit | Skill | What to take from it |
|---|---|---|
| web visual | `frontend-design:frontend-design` | Its critique of a screen as a whole: hierarchy, rhythm, what is generic. Within the agreed design, never against it. |
| web visual | `a11y-enforcer:contrast`, `a11y-enforcer:a11y-check` | Contrast of what the pictures show in both themes; the checks a picture can carry. |
| web visual | `dataviz` | Before judging any bar, tree, meter or table of figures. |
| web visual | `claude-in-chrome` | The hand walk in the operator's Chrome. |
| web visual | `theme-readability` (project) | What the contrast audit of `pm-web-e2e` already covers, so that it is not done twice. |
| web code | `svelte-core-bestpractices` | The centre of the web code audit. |
| web code | `modern-web-guidance` | Platform features rebuilt by hand; search and retrieve only, with `DISABLE_TELEMETRY=1`. |
| web code | `pm-dev-frontend:javascript`, `pm-dev-frontend:css` | The project's standards for scripts and styles. |
| web code | `a11y-enforcer:a11y-enforcer` | Accessibility that is visible in markup. |
| web code | `frontend-design:frontend-design` | Tokens and components against the design system of `doc/design/`, never for a new look. |
| cli visual | `a11y-enforcer:contrast` | The sixteen colours on both drawing palettes. |
| cli code | `pm-dev-java:java-core`, `pm-dev-java:java-null-safety` | The Java rules. No installed skill covers picocli or JLine: their own documentation is the measure. |

## The six dimensions (visual)

| Dimension | The question |
|---|---|
| Consistency | Does the same thing look, read, sit and behave the same: across views, against the design, in both languages and themes? |
| Completeness | Is everything there that the design and the use cases promise, in every state: loading, empty, partial, error, refused, offline, very long, very many? |
| Correctness | Are numbers, states, times, names and orders right against the served data and against each other, and does an act do what its label says? |
| UX | Does what matters come first, in few steps, with a way back, by keyboard, on a narrow window? |
| Lack of bugs | Layout, overlap, cut text, a dead control, lost focus or input, the wrong page after Back or reload, a console error, a stale view. |
| Ambiguity | Can a word, icon, colour, number or control be read two ways? For each screen: what is this, which state is it in, what can be done, what happens then. |

A code audit uses the areas of its own reference file in place of the dimensions.

## Severities and scores

One scale for all four audits:

| Severity | Means |
|---|---|
| `blocker` | Unusable or unreadable; work is lost; a false statement that leads to a wrong act. In code: wrong behaviour a user reaches with that effect, or a line of `CLAUDE.md` that says never or forbidden broken in production code with an effect a person or the build meets. The same rule broken without such an effect is a major at most. |
| `major` | A person is misled or cannot do the task without a detour. In code: a defect that is reachable, or a pattern that will produce one. |
| `minor` | Rough: it costs a moment or a second look. In code: a deviation without visible effect today. |
| `polish` | A detail. |

Before a blocker or a major stands, three things are checked: it is reachable (a route, a state, a call that gets
there), the design does not acknowledge it as wanted, and the exact criterion it breaks is named.

A visual run also scores each judged row per dimension from 0 to 4 with one line of evidence: 4 nothing to say, 3
polish only, 2 a minor finding, 1 a major one, 0 broken. No score without its line.

Speed is not judged: the machine is loaded by other work, and a duration measured on it says nothing about the
client.

## Ids

Each audit has its own series, never renumbered and never reused: `WV-001` web visual, `WC-001` web code, `CV-001`
cli visual, `CC-001` cli code. A run continues after the highest id of its baseline, in `normal` and `full` alike. Within a run the ids are given
when the report is written and are fixed from the moment it is filed; before that they may still be set anew.
Older series (`UA-`, `VA-`, `WR2-`, `DE-`, `CR2-`) are named in a finding's `Old id` line and reconciled once
(_Baseline_); they are never continued.

## The finding

```markdown
### WV-012 · major · The count in the rail and on the page differ
- Dimension: Correctness
- Where: /reports, scenario reports-and-system, state reports.unread, 1440 en light
- Evidence: `shots/reports-unread__1440-en-light.png`
- What a person sees: the rail says 5, the heading says 4 unread.
- Expected: one number. The design gives the count of unread reports (`doc/design/web-app/…adoc:41`, quoted).
- Why: against the design | plain reading
- Status: new | still open | came back | partly
- Old id: none
- Second look: reproduced | lowered from blocker: <reason>
- Cluster: C3
```

A code finding has `- Area:` in place of `Dimension` and `- What the code does:` in place of `What a person sees`,
and two more lines: `- Rule:` (the quoted line of the specification, the design, `CLAUDE.md` or the library's
documentation with its version) and `- Reach:` (the caller, call or route that reaches the place).

`Evidence` names what proves it, in back-ticks: a picture or a capture below the run's folder for a visual finding,
`path/File.ext:line` at the pin for a code finding. One picture per rendered finding at least. A visual finding names
no source file; a code finding claims nothing about how a screen looks. Only paths stand in back-ticks there, each
whole from the root of the tree, with the line (`pm-web-app/src/lib/stores/runtime.ts:12`); code words and short names go into the other lines. `Expected` says what would be right in one
sentence, not how to build it. `Cluster` is the cluster's id, or `none` for a finding not worth a plan, with the
reason in the clusters section.

## The report

`$OUT/report.md`, in this order. `check-report.mjs` reads the head lines, the findings and the clusters.

```markdown
# UI audit: <client> <kind>, <date>

Audit: web visual normal
Commit: <pin>
Scope: whole client | <scope>
Baseline: <path or none>
Verdict: <three to ten sentences a person can act on>
Counts: 0 blocker, 3 major, 12 minor, 7 polish
Duration: 2 h 40 min (14:05 to 16:45)
Looked at: <rows taken of rows listed, pictures opened at full size and on sheets | files read of files that exist>
Not looked at: <each part with its reason>

## Coverage          the row or file table, per row: pictures, full size or sheet, scores, verdict
## Findings          by severity, blocker first
## For the other kind
## Word tables       visual
## Tasks             visual: each task with its steps, decisions and dead ends
## Baseline          each old id with its verdict; fixed since
## Second look       code and visual: sent, reproduced, lowered, dropped
## Looked at and fine
## Questions for the operator
## Clusters
## Skills            per skill: what it added, what it did not cover
## What moved on main since the pin
## For the operator to look at   cli visual: what only a real terminal shows
```

A `full` run may split the sections into files beside `report.md` (`findings.md`, `coverage.md`, …) when the report
passes about two thousand lines; `report.md` then keeps the head, the findings' headings and the clusters, so that
the check still reads it.

**Looked at and fine** lists what was checked and is right, so that the next run does not check it again and nobody
takes silence for approval.

### Honest coverage

Not seen is written as not seen. No verdict covers a picture that was neither opened nor on a sheet, and no count of
files includes one that was only listed. `seen` (the picture was looked at, the file was read) and `concluded` (held
to follow from another row or file) are kept apart in the coverage table. Three classes of "not looked at" are
expected from the start and named as such: `mock limit` (the mock serves less than the runtime will: a step that ends
early, dictation), `not seen by rule` (a real terminal application, another browser, a phone, a screen reader) and
`out of this mode` (what `full` would have taken).

## Word tables (visual)

Consistency and ambiguity are found across views, not within one. Fill a table per kind of thing, one line per view
it appears in: the objects (plan, epic, project, decision, report, worker), states, numbers and units, times, acts
and their labels, icons, headings, empty texts, error texts. Then list every word used for two things and every thing
with two words, in each language looked at. A `normal` run fills the tables for the rows it took and says so.

Where both clients show the same thing, compare with the newest visual report of the other client and list the
differences as questions or findings; do not open the other client.

## Baseline and old ids

The baseline is the newest earlier report of the same client and kind: `baseline=` when given (`none`: nothing is reconciled, and an old id met on the way is only named under `Old id`),
else the newest
`ui-audit-*-<client>-<kind>` message in the inbox or inbox archive of any epic on `origin/main` (also an archived
one) or, not yet landed, in the ledger worktree (`.plan/local/worktrees/_orchestrator/.plan/orchestrator/*/inbox/`), else the newest folder `.plan/temp/ui-audit/*-<client>-<kind>-*` with a `report.md`. A message leads to its report
by its last line, the report's path; when that folder is gone, the message alone is the baseline. It then gives the ids (its line `Ids:`, after whose last one this run continues) and the findings it names with a title; a finding it names by id only gets the verdict `not reconciled: the baseline's report is gone`, said once for all of them in the head. With none, say so in the
head.

Every finding of the baseline gets one verdict, checked at its place and not assumed: `fixed`, `still open`,
`partly`, `came back`, `overtaken by a decision`; in a visual run each verdict names a picture of this run. `still
open`, `partly` and `came back` are findings of this run that keep their id (a blocker or major among them whose
files did not change is not sent to a second look again; its line says `reproduced in the baseline`):
the heading carries the old id, `Old id` says `none`, and the text is this run's. A run with `scope=` gives a
verdict only to baseline findings whose `Where` line names a file or row of the scope as the place of the defect
(not as its caller), for the part inside it, and says `no verdict` for
the count of the others. One more place of a baseline finding is a note under **Baseline** at that id, not a new
finding. New ids start above the baseline's highest. Cluster ids continue too: a finding that fits a baseline
cluster joins it by its id, and `Files` is this run's estimate. On
the first run of a series the older reports of the same client are its baseline, and each of their ids is reconciled
the same way and named under `Old id`. Such older reports lie in the inbox archives of the epics, in
`doc/claude_review/ux/` and, from before the dated folders, directly in `.plan/temp/ui-audit/`. They serve the
reconciling of ids only: they are not a report `normal` can be measured against.

## Second look

Every blocker and major goes to a fresh sub-agent that gets the claim, the place and the evidence, and not the
reasoning. It answers `reproduced`, `lowered` (with the reason, which stays in the finding) or `dropped`. For a code
finding it gets the title, `Where`, `Evidence`, `Expected` and `Rule`, not `What the code does` and not `Reach`:
it finds both itself. Where it corrects the cause and keeps the severity, the finding is rewritten to the corrected
cause. Two second looks that disagree: the lower stands and both are named. The main run may lower a finding
afterwards with its reason, never raise one. State the numbers in the report, in a section `## Second look`. For a visual run the sub-agent looks at pictures and, where it must look again, runs the
capture tool after the main run has finished with the mock: one mock serves one user.

A still picture of a passing moment proves nothing. A claim such as "nothing happens after the act" is watched over
time (a held scenario, or several pictures some seconds apart) before it stands.

## Questions for the operator

Where the design is silent, contradicts itself or contradicts a skill, write a question, not a finding: what is open,
the numbered proposals, and a recommendation with its reason. At most ten in the report, the ones that change the
most first, equal ones joined; the others go to `questions-all.md` beside it. A rule of a loaded skill that goes
beyond `CLAUDE.md` and that the code does not follow is a question, once, not a finding per place.

## Clusters

A cluster is what one would repair together in one plan. The size rule of the epic: as few plans as possible, at most
ten for a client, each at most 90 changed files in its estimate. When the epic's ledger states another rule, that one
counts.

```markdown
### C3 · Counts that are computed twice
- Findings: WV-012, WV-015, WV-031
- Files: ~14
- Why together: one source for the count repairs all three.
```

Every finding is in exactly one cluster or under **Not worth a plan** with its reason; one that a staged plan of the
epic already covers has `Cluster: none` and names the plan. `Files` is an estimate of the files the repair would
change. A file several clusters change is counted in each and named as shared, with the order to build them in; a
cluster that would pass 90 is cut along its findings.

## Before filing

Run `check-report.mjs`. Then have one fresh sub-agent read the finished report against this file and the call's
reference file and name what breaks them: a verdict over something not seen, a finding of the wrong kind, a taste, a
count that does not add up. Repair what changes a severity, a count, a cluster or a false sentence; list the rest
in the report as not applied. Keep the reader's list and the repairs beside the report. `Duration` ends when the
report is written; the check runs with the session sourced (it reads `$WT`) and before `finish.sh` removes the
worktree.
