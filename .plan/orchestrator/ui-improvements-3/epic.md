# Epic: UI improvements, third iteration: build what the second reviews and the design review found

slug: ui-improvements-3

> Hand-written narrative for one epic under `.plan/orchestrator/ui-improvements-3/`. The layout and
> authority contract live in the central standard — see
> `persona-plan-orchestrator/standards/orchestration-model.md`. The ledger JSON files
> (`status.json`, the `queue/{PLAN-ID}.json` rows) and `resume_anchor.md` are the machine
> authority; any statement here that conflicts with them is stale prose.
>
> START HERE and the Ordered Queue are not in this file. They live in the generated,
> git-tracked `queue-view.md` next to it. `queue-view.md` is never hand-edited. A merge conflict
> in it is never merged by hand: merge the source files, run
> `python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator regenerate-view --slug ui-improvements-3`
> on the merged tree, and `git add` the result.

## Vision

This epic follows `ui-improvements-2`. Three plans of that epic look at both clients as they are now and decide what comes next: PLAN-41 (second review of the web
app), PLAN-42 (second review of the terminal client) and PLAN-43 (design review: where the time goes, a large process, one place for each control, the first call,
the marshal bear). Their results are read **together**, once all three have landed, and become at most ten plans for the web app and at most ten for the terminal client.
Beside them the way of working itself becomes two skills, `ui-audit` and `ui-design` (WS-01).

Done means: every finding of the two reviews and every decision of the design review is built, handed to its owner, or listed as not worth a plan with its reason; and both skills are in use.

## How plans are cut in this epic

The operator, 2026-12-26: "For each, web and CLI create a maximum of 5-10 plans: rationale: We currently use large models and they are capable of handling many deliverables in one plan. The only limit is the number of files for CodeRabbit (100) that must always be undercut (max 90?) in order not to split up PRs."

1. At most ten plans for the web app and ten for the terminal client, five to ten each; a plan for both clients counts for each. The plans PLAN-43 proposes are inside these numbers, not beside them.
2. No cap on deliverables. This replaces the cap of six for this epic.
3. At most **90 changed files** in a pull request, tests, documents and catalogues included. A spec is staged with an estimate of at most 75, so that what is found on the way still fits.
4. Findings are joined by the files they change, not by their dimension, so that plans of one client run side by side with little overlap. What touches many files (words, lines and measures) runs alone or last.
5. Findings that need an answer of another owner are not mixed with those that do not.
6. Plans are named `PLAN-UI3-N` and counted from 1 (the operator, 2026-12-26). Ports: `21000 + 10 × N` and the one after it. `PLAN-44` and `PLAN-45`, the first names of `PLAN-UI3-1` and `PLAN-UI3-2`, were never emitted; older decisions and the log may still show them.

## Input, and what each still lacks

| Source | State on 2026-12-26 | Where |
|---|---|---|
| PLAN-41, web review | report written, 389 findings (1 blocker, 34 major), 13 proposed clusters, 7 questions; pull request not yet open | `ui-improvements-2/reviews/02-second-ui-review/` |
| PLAN-42, terminal review | running | `ui-improvements-2/reviews/02-second-cli-review/` |
| PLAN-43, design review | running; the operator agreed to all ten recommendations and to the 7 proposed plans (A to G) on 2026-12-26; the design documents follow | `.plan/temp/03_design_review/`, then `doc/design/` |
| Four defects the operator saw, 2026-12-25 | recorded | `ui-improvements-2/epic.md`, Open Defects |
| Code follow-ups of the document review, 2026-12-25 | in the inbox of `ui-improvements-2` through #984, not yet drained | `ui-improvements-2/inbox/` |

The reviews looked at screens only. The code audit of the old `ui-audit` (three lenses, seven areas, `legacy-scan`) was last run on 2026-11-29 and is in none of the three results; PLAN-UI3-1 brings it back as `/ui-audit web code`, adds `/ui-audit cli code`, and files a full run of each; those two reports arrive after the plans are first cut and are joined to plans not yet emitted.

## Queue annotations

- PLAN-UI3-1 (staged 2026-12-26 on the operator's word) — WS-01, ports 21010/21011, five deliverables, about 40 files: `ui-audit` reworked (web or cli, visual or code, normal or full) and the new `ui-design` (optimize, add, rethink), both made with `skill-creator`. It reads the scripts and boards of PLAN-41, PLAN-42 and PLAN-43 and shares `ScreenCaptureIT.java` and `27-tui-testing.adoc` with the running PLAN-27, so the emit is held until these four have landed, unless the operator says otherwise.
- PLAN-UI3-2 (staged 2026-12-26 on the operator's word) — WS-02, ports 21020/21021, six deliverables, about 70 files, most of them pictures: the mascot as a model built by scripts in Blender and drawn as a cartoon, bred with the operator in generations (shape, face, drawing, clothes, poses), its files, a trial of a movement. It stops after every generation. It shares one document with the running PLAN-43 and no code with any plan, so it may start at once. The proposed plan B of PLAN-43 follows it.

## Decisions

- 2026-12-26 — The operator: the three results are read together and get an epic of their own; five to ten plans for each client; the only limit is 90 files in a pull request.
- 2026-12-26 — The operator: the reviews become one skill, `ui-audit`, with web, cli, normal and full, and an explicit choice between visual and code, never both in one run (code: Svelte for the web, picocli for the terminal); the design work becomes a skill with the ways optimize, add and rethink; installed skills are used and not copied; "yes, use skill-creator". `/skill-doctor` reports use and context cost only (tried on 2026-12-26), so it measures and does not make or check a skill.
- 2026-12-26 — Taken over from `ui-improvements-2`: four plans at a time, profile `default` (`consolidating` would leave every minor finding unplanned), `/land-spec` without an effort argument, zero open Sonar findings at landing.
- 2026-12-26 — The operator agreed to all proposals of PLAN-43: "I like it, agreed to all proposals / teh updated design". Its plans A to G are agreed in content; `decompose` may join them with the findings of PLAN-41 and PLAN-42 by files changed. B waits for PLAN-UI3-2, which makes the pictures, E for the engine, F and G for the form of the time on the wire (T-1).
- 2026-12-26 — The operator asked for the bear as a Blender model that can be posed and later moved, "I explicitly do not want a 3d look", or another app if better. Analysed and agreed: Blender 5.3.1 is installed, and a trial of the head, built by a script, looks drawn from the front, turned and tilted (`.plan/temp/04_bear_prototype/sheet.png`). No other app: puppets of flat parts need a new drawing for every angle. PLAN-UI3-2.
- 2026-12-26 — The operator: "why the numbering?. Use a new prefix and start with one". The two staged plans are renamed; the row PLAN-44, already on `main`, is closed as superseded by `PLAN-UI3-1`.
- 2026-12-26 — The operator on PLAN-UI3-2: "There must be an interaction with me proposing differente aspect s / versions, some kind of genetic approach"; and "do both. My instinct is to be very close, but eventually you suprise me. Making it less a bear and more a guniea pig would come closer to my initial idea." The first generation has three lines: close, guinea pig, surprise.

## Open Defects

## Watches

- PLAN-41, PLAN-42 and PLAN-43 landing in `ui-improvements-2`: when the third is on `main`, run `decompose` here. The questions of the reviews still open then go to the operator in one round, before the plans are written.
