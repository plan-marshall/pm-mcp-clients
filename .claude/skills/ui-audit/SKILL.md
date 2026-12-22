---
name: ui-audit
description: Read-only audit of the pm-web-app UI against svelte-core-bestpractices, modern-web-guidance and frontend-design, statically and rendered in the browser, in an own worktree on a free port block; files one report into the orchestrator inbox of the epic ui-improvements-2. Use when the operator asks to audit, review or check the web UI against these skills, or to repeat the UI audit.
---

# UI Audit of `pm-web-app`

A read-only audit of the web app against three lenses, run directly by the operator in Claude Code. It changes no
source, test, design document, configuration or ledger file, opens no pull request and adds no dependency. Its one
ledger write is the inbox message of step 7. Everything else goes under `.plan/temp/ui-audit/<date>/` of the main
checkout.

Arguments (optional, as `key=value`): `scenarios=` (default `running-work,reports-and-system,designer,onboarding`),
`baseline=` (an earlier report; default: the newest archived `ui-audit-*` inbox message, step 6), `browser=off` (static
audit only).

The rules of this repository (`CLAUDE.md` Web Standards, `AGENTS.md`) and the agreed design in `doc/design/` WIN over
every skill. A skill's advice that contradicts them is never a defect: it is a design question (step 5), and only when
it is not settled already (step 0).

## 0. Prepare: an own worktree, a free port block, the settled questions

Run from the main checkout:

```bash
.claude/skills/ui-audit/scripts/prepare.sh            # with browser=off: prepare.sh --no-browser
source .plan/temp/ui-audit/<date>/session.env
```

It fetches `origin`, creates the detached worktree `.plan/local/worktrees/ui-audit-<date>` at `origin/main`, picks the
first port block of the audit range (`29900`, `29910`, … `29990`: mock `+0`, app `+1`) whose two ports are both free,
and writes `.plan/temp/ui-audit/<date>/session.env` (`MAIN`, `WT`, `OUT`, `COMMIT`, `PM_MOCK_WEB_PORT`,
`PM_WEB_PORT`). It stops if the worktree exists, if `lsof` is missing, or if no block is free (`--no-browser` takes no
ports, for a static audit); a failure after the worktree was made removes it again; never reuse a worktree you did not create, never
stop a process you did not start, never take a port it did not hand out. Other projects on this machine use the same
range, so a block that was free in one run can be taken in the next.

`source` the session file in every shell; the later scripts act on the session in `$OUT` (or the file given as their
argument) and never guess another one. Every read, build, start and stop runs from `$WT`; the start/stop scripts keep
their PID and port files under `$WT/*/target/`, so they act on this audit's processes only. Never run `./mvnw install`
or `deploy` (they overwrite the shared `~/.m2` SNAPSHOTs the running plans build against). Never use `7420`/`5173`.

Read first: `CLAUDE.md` (Web Standards), `AGENTS.md` (Ports, Browser checks),
`pm-web-app/doc/developer/modern-web-guidance.adoc`, `doc/design/README.adoc` and the index of `doc/design/web-app/`.

**Settled questions are not raised again.** Before writing a design question, read the decisions of 2026-11-29 in the
archived ledger (`grep -n "DQ-" .plan/archived-orchestrators/ui-improvements/epic.md`), later ones under `## Decisions` of
`.plan/orchestrator/ui-improvements-2/epic.md` (both on `origin/main`), and the design's `#operator-decisions`.
As of 2026-11-29 the operator settled (the ledger is the authority, this list is a reminder):

| Subject | Decision |
|---|---|
| Browser-support target | _Baseline widely available_ (design and `build.target`); a newer feature needs a fallback |
| Dialogs | native `<dialog>.showModal()` behind `Dialog`'s API; menus stay scripted until popover is widely available |
| Light dismiss | non-modal panels close on an outside click or focus leaving; dialogs on Escape and cancel only |
| Focus ring | box-shadow ring plus `outline: 2px solid transparent`; `:focus-visible` on button-like controls |
| Layout | the viewport decides the frame; a part inside a column, side column or workspace uses `@container` |
| Reduced motion | every duration `0ms`; `Spinner` stops and shows its catalogue label |
| State | `svelte/store` stays the app's model; no rune-class migration |
| Svelte 5 | a planned migration: snippets for the templates, `{@attach}` for `use:` |
| Rail tooltips | a hidden label is the control's name tooltip (not an advisory) |
| Theme | the inline script sets `color-scheme`, accepts only light/dark; no `light-dark()` |
| Toast | four seconds, paused while focus or pointer is inside |
| Forms | submit disabled with `disabledReason`; `:user-invalid` for styling only |
| Durations and dates | catalogue unit marks; a moment of an earlier year shows its year |
| stylelint | in place, run by `npm run lint`; no sanitizer, no hover cards (`title` only) |

A finding that a settled decision already calls for is a defect against that decision, not a design question.

## 1. Load the three lenses

- `svelte-core-bestpractices` (Skill tool).
- `modern-web-guidance` (Skill tool). Every call with the telemetry off:
  `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<2-5 words>"`, then `… retrieve "<id>"`. Never
  `set-allow-volatile-features`, `set-allow-origin-trials` or a `.mwgrc`. A guide is a pattern for plain HTML/CSS/JS:
  judge the Svelte code by its intent. Measure a recommended feature against the browser target and name its Baseline
  status; below the target it needs a fallback or stays a design question.
- `frontend-design:frontend-design` (Skill tool), measured against the design system of `doc/design/`. Its push for a
  new aesthetic is never a finding.

## 2. Static audit, in parallel

Split `$WT/pm-web-app/src` into seven areas, one read-only sub-agent each (they load the three skills, read production
files, use tests only to confirm a behaviour, and return findings as text in the schema of step 5; you write the files):

1. `lib/shell`, `lib/navigation`, `routes/**` (without `routes/dev`), `lib/templates`
2. `lib/components` A–L, `lib/icons`
3. `lib/components` M–Z
4. `lib/views` (without `onboarding`), `lib/chat` — every file, including `views/*.ts` and `chat/types.ts`
5. `lib/views/onboarding`, `lib/forms`
6. `lib/stores`, `lib/api`, `lib/utils`, `lib/display`, `lib/actions`, `lib/start`, `lib/i18n`, `lib/*.ts`, `app.html`
7. global CSS and tokens (`src/**/*.css` and the cross-cutting patterns of every `<style>` block)

Each sub-agent checks, per lens:
- **Svelte:** derived state in `$effect`; effects that should be handlers; props read once; `$state` vs `$state.raw`;
  legacy syntax; unkeyed or index-keyed `{#each}` over changing lists; missing cleanup; `bind:` misuse.
- **Modern Web Guidance:** the platform feature a component rebuilds by hand (dialogs, popovers, menus, tabs,
  disclosure, form validation, IME-safe Enter, copy, date/number formatting, storage access, streams), focus
  management and the accessibility patterns; cite the guide id retrieved.
- **Frontend design:** token bypasses, reimplemented design-system components, inconsistent states, uppercase labels,
  emoji, own page widths, more than one primary per screen, brand colour outside its three uses.

And for every candidate MAJOR, before it is written:
- **Reachable?** Find the caller that renders it (a component with no opener is dead
  code, not a user-facing defect).
- **Already acknowledged?** `doc/design/web-app/components.adoc#layers` and the design's other "still drawn by hand" or
  "what goes" lists name known debt; mark such a finding `design-acknowledged` in the Conflicts column.
- **The exact failure.** Name the WCAG criterion that actually fails (an `aria-hidden` icon with no text is 1.1.1, not
  colour alone 1.4.1).

## 3. `legacy-scan` outside every git checkout

```bash
.claude/skills/ui-audit/scripts/legacy-scan.sh "$OUT/session.env"
```

It copies `$WT/pm-web-app/src` to a fresh `mktemp -d` directory, checks that it is not inside a git checkout, runs
`DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest legacy-scan` there and writes `$OUT/legacy-scan.json`, then
removes the copy. It fails when the scanner gives no readable result. Check every match against its `keepWhen`/`dropWhen` rubric; report matches, kept, dropped, and how
many files the scanner read.

## 4. Browser pass

Skip with `browser=off`, or when the Claude in Chrome tools are not available (say so; never invent a rendered finding).

Start, from `$WT` (`source` the env file first):

```bash
./pm-mock-runtime/start.sh --scenario <scenario> --web-port "$PM_MOCK_WEB_PORT"
./pm-web-app/start.sh -p "$PM_WEB_PORT" -m "$PM_MOCK_WEB_PORT"
```

Confirm `$WT/pm-web-app/target/pm-web-app.port` reads `$PM_WEB_PORT`, then pair with the `Paired:` code (or
`POST http://127.0.0.1:$PM_MOCK_WEB_PORT/mock/pairing`) as `http://localhost:$PM_WEB_PORT/pair#code=<CODE>`; never the
`Network:` URL. Switch scenarios by `./pm-mock-runtime/stop.sh` and a new start on the same port.

**Widths through a frame, not the window.** The browser window refuses widths below about 500 px and may stop growing
(at 1000 px, for example). Load every width through the same-origin frame of `scripts/viewport-frame.js` (run it
with the page's JavaScript tool: `uiAuditFrame(390, 844, '/plans/…')`), which also keeps measurements exact. Record in
the report which widths were seen through the frame.

**The coverage matrix is filled, not sampled.** Walk each view in every cell of the matrix and keep the table in the
report; an empty cell is named with its reason.

| | en light | en dark | de light | de dark |
|---|---|---|---|---|
| 1440 | all views | all views | all views | all views |
| 768 (the tablet edge) | shell, plan, designer, system | — | shell, plan, designer, system | — |
| 390 | all views | — | all views | onboarding, plan, chat |

Views: what waits, running work, projects, a plan (process, task level, intent, chat), an epic, decisions, reports
with one report opened, system, the process designer, settings, and the onboarding **through every step** (not the
first only). Also emulate where the tools allow: forced colours, reduced motion, and keyboard-only use (Tab, Escape,
focus after every step and dialog). What could not be emulated is listed; findings that rest only on code for such a
condition say so.

One screenshot per rendered finding under `$OUT/shots/`, named `{UA-id}-{view}-{locale}-{theme}-{width}.png`.

Stop with `.claude/skills/ui-audit/scripts/finish.sh --stop-only "$OUT/session.env"` once the walk is over.

## 5. The report

Write `$OUT/report.md`:

```
# UI audit <date>: pm-web-app against Modern Web Guidance, frontend design and Svelte best practice

Commit: <sha>. Session: direct Claude Code, operator. Baseline: <earlier report or "none">.
Lenses: svelte-core-bestpractices, modern-web-guidance (<guide ids retrieved>), frontend-design:frontend-design.
Coverage: <files per area, and the files not read>; legacy-scan <matches/kept/dropped, files read>;
browser: the coverage matrix (filled), the widths seen through the frame, the conditions emulated or not.

## Summary
| Lens | MAJOR | MINOR | NIT | Design questions |   (and against the baseline: new / still open / fixed)

## Clusters
One subsection per cluster: what it is, how many places, the shape of one fix, the files.

## Findings
| ID | Status vs baseline | Lens | Rule | Sev | File:line | Evidence (verified / reasoned / rendered: shot) | What is wrong, one scenario | Proposed change | Conflicts (CLAUDE.md / doc/design / design-acknowledged / settled DQ / none) | Below target (Baseline status) |

## Fixed since the baseline
The baseline's ids no longer found, one line each with the evidence.

## Design questions
Only questions not settled (step 0). Each one ready for the operator: the question in one line; the skill's position
and the repository's, with `file:line`; numbered proposals (the last is "leave it open"); the recommended one with a
confidence in percent and why; what it depends on.

## Not findings
The patterns checked and found fine, and the guides that did not apply, one line each.
```

Severity: **MAJOR** a user-visible defect or an accessibility failure on a reachable path (keyboard trap, missing focus
return, unlabelled control, contrast, a double action, a broken layout); **MINOR** a wrong pattern with a real but small
effect; **NIT** style. A visual squeeze or a one-off scroll is MINOR, not MAJOR.

## 6. Compare with the baseline

Unless `baseline=none`, take the newest earlier report: the newest file under
`.plan/orchestrator/ui-improvements-2/inbox/archive/ui-audit-*/` on `origin/main`, or, when there is none yet, under
`.plan/archived-orchestrators/ui-improvements/inbox/archive/ui-audit-2026-11-29/`. Keep its `UA-` ids for the same
defect (same rule, same place) and mark each finding `new`, `still open` or `regressed`; list the baseline's findings
that are gone under "Fixed since the baseline", each re-checked at the cited place. New findings take ids after the
baseline's highest.

## 7. File it and clean up

```bash
cd "$MAIN" && python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator inbox write \
  --slug ui-improvements-2 --sender-type orchestrator --sender-id ui-audit-<date> --kind finding \
  --payload-file ".plan/temp/ui-audit/<date>/report.md"
.claude/skills/ui-audit/scripts/finish.sh "$OUT/session.env"
```

`finish.sh` stops the app and the mock started from `$WT` (only a recorded PID whose process runs from `$WT`), checks the block's two ports are free, and removes the
worktree without forcing (a worktree with changes is reported, not removed: the audit wrote into it by mistake). Then
say in one line: the message filed, the counts per severity, the design questions, the coverage cells left empty, and
that nothing else was written. Do not land the ledger; the orchestrator drains the message.
