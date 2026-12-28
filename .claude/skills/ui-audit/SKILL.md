---
name: ui-audit
description: Read-only audit of one client of this repository, the web app (pm-web-app) or the terminal client (pm-operator), either of what a person sees (visual) or of its code (code), in an own worktree, ending in one report with numbered findings and plan clusters. Use whenever the operator asks to audit, review, assess or check the UI, the web app, the terminal client, the screens, the look, the usability or the UI code, to repeat an earlier UI audit or review, or to see what changed since one, also when they do not say "audit". Not for fixing a finding, for debugging a failing test, for a red theme-readability check or badge (that is the skill theme-readability), or for proposing a new design (ui-design).
---

# UI Audit

One call audits one client in one kind and writes one report. It looks and reports; it changes nothing. A capable
session runs it alone, directly for the operator, and a real run takes an hour or several: the arguments decide how many.

```
/ui-audit <web|cli> <visual|code> [normal|full] [epic=<slug>] [baseline=<report|none>] [scope=<...>]
```

| Argument | Meaning |
|---|---|
| `web` or `cli` | The client: the web app `pm-web-app`, or the terminal client `pm-operator`. Required. |
| `visual` or `code` | The kind: what a person sees and does, or what the source says. Required. |
| `normal` or `full` | The mode. `normal` is the default: the resting state of everything and what changed since the baseline. `full` is every row in every variant. |
| `epic=` | The orchestrator epic whose inbox gets the report. Default: the one active epic. |
| `baseline=` | The earlier report of the same client and kind to compare with. Default: the newest one filed. `none` compares with nothing. |
| `scope=` | A part instead of the whole: views (`/plans/[id]`), verbs (`plan add`), files or directories, or `changed` (what changed since the baseline). |

## Before anything starts

Settle the call first, in this order; none of this costs a worktree. Everything that must be asked goes into one
question dialog, and nothing is prepared before it is answered.

- **Client and kind are both named, each once.** They have no default, because the four audits differ in cost by an
  order of magnitude and in what they may touch. Ask for a missing one with the question dialog, one question, the
  choices spelled out. Never guess it from the conversation.
- **Visual or code, never both.** A call that names both kinds (`web visual code`, "look at the screens and the
  code") starts no audit: answer with the two calls to make and say which to run first if the operator wants a
  recommendation (visual, as its findings tell the code audit where to read). The reason is below under _Visual or
  code_. The answer is plain text and ends the call: no epic is looked up, no reference file is read.
- **The epic.** The active epics are the directories of `.plan/orchestrator/` on `origin/main`
  (`git ls-tree --name-only origin/main .plan/orchestrator/`). A finished epic has moved to `.plan/archived-orchestrators/`, so every directory there counts. One: use it. Several
  and no `epic=`: ask which, with "do not file" as a further choice. None: the report is not filed, and the last line
  says so. The list is as fresh as the last fetch; `prepare.sh` fetches, and a difference seen then is asked again.
- **What it needs is there.** Now read the two files of the call (below). `references/common.md` lists the skills
  of each audit, and the file of the call may name one more: check that each skill of this call is in this session's
  skill list before the run; name a missing one to the operator and ask whether to go on without it. Its
  part is then marked `not judged: <skill> missing` in the report. A missing skill is never replaced from memory:
  what it would have said is not known.

## Which parts to load

Read `references/common.md` and the one file of the call, and no other: the other three describe work this call must
not do, and reading them invites it.

| Call | Read |
|---|---|
| `web visual` | `references/common.md`, `references/web-visual.md` |
| `web code` | `references/common.md`, `references/web-code.md` |
| `cli visual` | `references/common.md`, `references/cli-visual.md` |
| `cli code` | `references/common.md`, `references/cli-code.md` |

## Visual or code

A visual audit judges what a person sees: it opens no source file of the client and names none in a finding. A code
audit judges the source: it starts no app, takes no picture and drives no terminal. They are kept apart because each
spoils the other. Whoever has read the component explains the screen instead of seeing it, and whoever has seen the
screen reads the code looking for the cause of one picture instead of reading it.

What one kind suspects of the other goes into the report's list **For the other kind**: a visual audit writes "the
count in the rail and on the page differ: one of them is computed twice" without looking; a code audit writes "this
branch can show an empty list without its message: look at `/reports` with no reports". The other audit takes the
list as its first rows.

Each of the four audits has its own id series, its own baseline and its own report (`references/common.md`).

## The order of the steps

1. **Prepare.** From the main checkout:

   ```bash
   .claude/skills/ui-audit/scripts/prepare.sh <web|cli> <visual|code> <normal|full>
   source <the session file its last line names>   # a second run of a day has a number in its folder's name
   ```

   It fetches `origin`, makes a detached worktree at `origin/main` (`$WT`), takes a free port block of the audit
   range when the run shows the web app, and writes the session file. `$OUT` is the run's folder: the report, the
   pictures and every note go there and nowhere else. The commit it prints is the pin: the report names it, and
   every quoted line of code or design is the line at the pin.
2. **Check the row lists** (visual only): `node .claude/skills/ui-audit/scripts/check-rows.mjs "$WT"`. It holds
   `rows/web.json` and `rows/cli.json` against the routes, scenarios, verbs and views of the tree. A finding here is
   named at the head of the report's Coverage ("the row list is stale: …") and the run goes on with the rows that fit; a
   stale list is never worked around by editing it in the audit.
3. **Read what wins** and the baseline (`references/common.md`, _What wins_ and _Baseline and old ids_).
4. **Do the audit** of the call, as its reference file says. Note the time at the start and at the end.
5. **Second look**: every blocker and major is checked by a fresh sub-agent that gets the claim and the evidence, not
   the reasoning (`references/common.md`).
6. **Write the report** in the form of `references/common.md`, then check it:
   `node .claude/skills/ui-audit/scripts/check-report.mjs "$OUT/report.md"`. Repair what it names; a report that
   fails the check is not filed. The check knows the form only: have a fresh sub-agent read the report against
   `references/common.md` and the file of the call as well, and repair what it names. A finding that arrives late
   takes the next free id; ids are never renumbered.
7. **File it** when an epic is known:

   ```bash
   cd "$MAIN" && python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator inbox write \
     --slug <epic> --sender-type orchestrator --sender-id ui-audit-<date>-<client>-<kind> --kind finding \
     --payload-file "$OUT/inbox.md"
   ```

   `inbox.md` is short, in this order: a first line `ui-audit <client> <kind> <mode> at <commit>`, the verdict, the
   counts per severity, the blockers and majors with id and title, the clusters each with its findings and its
   estimate of files, one line `Ids: <first>..<last>` and one line per finding outside a cluster and below major
   (id, severity, title), so that the message alone still names every finding, and the path of the report. The report itself and its pictures stay under `$OUT`. Do not land the ledger; the orchestrator drains the
   message.
8. **Finish**, from the main checkout: `.claude/skills/ui-audit/scripts/finish.sh "$OUT/session.env"`. It stops the processes started from
   `$WT`, checks that the ports are free and removes the worktree without forcing. Then say in a few lines: the
   verdict, the counts, the clusters, what was not looked at, the duration, the path of the report and whether it was
   filed.

## Modes

`normal` and `full` write the same report form with the same id series, so that a `normal` run after a `full` one
continues it. What differs is how much is looked at, and the report says how much:

- A **visual** run counts rows and pictures: how many rows the list has, how many were taken, how many pictures were
  opened at full size and how many were seen on a sheet only.
- A **code** run counts files: `full` reads every production file of the client and states the number read against
  the number that exist; `normal` reads the files changed since the last code report of this client and their
  callers. With no earlier report of the same series (`WC-` or `CC-`; an older review in another series does not count) there
  is nothing to be `normal` against: say so and ask whether to run `full`. A folder of an earlier run without a
  `report.md` is an unfinished run, not a report.

`scope=` narrows either mode and is named in the report's head and in the first line of `inbox.md`, so that nobody
reads a part as the whole. It replaces the mode's own choice of rows or files (a named path is read whole, changed
or not, and nothing else belongs to it: what it imports or mounts is read to understand it and is named in the
scope only when the call names it; a scope of a few files needs one reader and only the library pages its files use): `normal scope=changed` is only what changed since the baseline,
without the resting state of everything else, and of the tasks only those that pass through a changed view or verb.
`scope=changed` without a baseline has nothing to compare with: say so and ask for another scope or none.

## What never happens

- **Nothing is changed.** No source, test, design document, configuration or ledger file, no commit, no pull
  request, no dependency. The one write outside `$OUT` is the inbox message. A defect found on the way is a finding.
- **Nothing leaves the machine.** No upload, no hosted page, no artifact, no pasted picture. The viewer opens from
  disk. Pictures are never committed.
- **Nobody else's worktree, port or process.** Only the worktree `prepare.sh` made and the processes started from
  it. Never the default ports `5173` and `7420`, which belong to the operator's own running app. A port that is
  taken blocks the run; it is never freed by stopping a process this run did not start.
- **No `mvnw install` and no `deploy`.** The audit builds what it needs to look, in its own worktree.
- **The operator gate of `pm-operator` stays closed.** The client refuses a coding agent by design. The terminal
  audit drives it only through the project's capture harness (`ScreenCaptureIT`, by
  `scripts/cli/capture.sh`), never by starting the binary itself, by a wrapper, or by an environment that hides who
  is calling.
- **A taste is never a finding.** A finding says what a person cannot do, read or trust, or which agreed rule a line
  breaks, with evidence. "I would have done it differently" is not one.
- **No question is decided for the operator.** Where the design is silent or contradicts itself, the report asks
  (`references/common.md`, _Questions for the operator_).

## The tools

All under `.claude/skills/ui-audit/scripts/`; each says its usage in its first lines. They need the sourced session.

| Tool | For |
|---|---|
| `prepare.sh`, `finish.sh` | The run's worktree, ports and session; stopping and removing them |
| `check-rows.mjs` | The row lists against the tree |
| `web/capture.mjs`, `web/keys.mjs` | Pictures with measurements of web rows; keyboard walks |
| `cli/sets.mjs`, `cli/capture.sh` | Capture sets from terminal rows; running them through the harness |
| `cli/render.mjs`, `cli/compare.mjs` | Pictures of terminal captures; pictures against a replay of the raw output |
| `manifest.mjs`, `sheets.mjs`, `viewer.mjs` | What was written and what is missing; contact sheets; the local viewer |
| `legacy-scan.sh` | The old-pattern scan of `modern-web-guidance` for the web code audit |
| `viewport-frame.js` | A frame of an exact width for the hand walk in Chrome |
| `check-report.mjs` | The report against its form |
