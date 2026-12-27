# Landing Analysis: PLAN-UI3-2 — The marshal as a Blender model, bred with the operator and drawn as a cartoon

epic: ui-improvements-3
workstream: WS-02
pr: #1007 (merge commit `d0bb044fd`, 89 files) and #1011 (merge commit `7d2a597f1`, 31 files), both 2026-12-27; afterwards #1013 (`2319826aa`, 3 files), `plan-marshall-documentation` #298 (`50fca0eab`) and `cuioss/plan-marshall` #2219 (`8618bc1bb`), all merged (CHECKED)

> Landing record, analysed 2026-12-28 (the operator: "analyze, cleanup, condense, land") from the message `rb-ui3-2-marshal-bear-model-001` and two read-only leaves, one for each part. Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `2319826aa`.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence (leaf) |
|---|---|---|
| D1 — a figure of numbers, breeding, the page | shipped-modified: files below `doc/resources/mascot/scripts/`, no `rig.py` or `render.py` | `breed.py`, `test_breed.py` (freeze, cross, seed) |
| D2 — shape, then face | shipped-modified: one run of 6 generations with 42 candidates, not two stages | figure 29, `marshal.json` |
| D3 — drawing, clothes | shipped-modified: a light edge, soft shade and grain on the operator's word | `limbs.py`, `doc/design.adoc:58,67` |
| D4 — eight poses | shipped, with `source` as the default and two spare poses | `scripts/poses/`; pictures looked at by the leaf |
| D5 — files and check | shipped-modified: the check for a bright rim is part of the drawing command, because ADR 002 lets no test read below `doc/` | `mascotFiles.test.ts`, `stage.py:297` |
| D6 — movement, documents | shipped-as-specified | `doc/design.adoc:78`, the trial's table in the run folder |

## Three-Layer Analysis

- **Dispatch:** two read-only leaves, one for each pull request, because the first is scripts and pictures and the second the app and its effect on later plans.
- **Verdict:** no blocker, no major. Layer 1: one contradiction (the rim check in the normal tests against ADR 002), resolved in the open. Layer 2: clean; `gallery.html`, `marshal.blend` (8.4 MB) and `lessons.adoc` are named by no deliverable and explained in the message. Layer 3: minors only.

## Minors kept here

| Finding | File:line | Goes to |
|---|---|---|
| M-1 The rail's test compares with `welcome`, not with `source`: it fails once `welcome` has its own files, and changing the CSS for it would distort the bear (CHECKED) | `NavRail.test.ts:434-440` | PLAN-UI3-13 |
| M-2 The size test of the figure covers the `source` files only | `MascotFigure.test.ts` | PLAN-UI3-13 |
| M-3 `MASCOT_POSES` has six poses; the documents name eight, a `whole` of `ErrorState` and a bust of the held figure, none of them in the code | `mascotFiles.ts:17`, `components-brand.adoc:45`, `brand-mark-mascot.adoc:95,283` | PLAN-UI3-13 |
| M-4 A comment names the limit of 20 s, the tests below set 60 s | `routes/dev/components/+page.test.ts:12` | PLAN-UI3-13 |
| M-5 `--seed` is 1 by default and the documented command does not name it: each generation can repeat the same steps (default CHECKED, effect inferred) | `breed.py:384`, `how-to.adoc:128` | whoever breeds again |
| M-6 A frozen aspect still offers "from", "more" and "less", which are ignored | `breed.py:233,245` | whoever breeds again |
| M-7 A fully transparent full figure passes the file test; a ninth pose needs a row in `POSES`, which the how-to does not say | `mascotFiles.test.ts:97`, `how-to.adoc:99` | whoever adds a pose |

## Claims of the message

- Confirmed: all merges, no open review thread, the largest file 41 KB, build and CI never start Blender, candidates carry their parents, the 60 s is a limit of the tests and no timer wait, no test weakened, no private data in the pictures or the `.blend`.
- Confirmed as older than this plan: the two failures of `brand-s12-screenshots.spec.js`. *Revoked device* looks for `Access`, the German tab is `Zugang` (CHECKED; since #457). The bear of the rail is hidden on `fully-onboarded`, where What waits draws a figure of its own (since #461, inferred).
- Not borne out: that a choice pasted from the page made the next generation five times (text of #1007). The stored choices are mostly the operator's words from the session; the way through the page exists and is tested.
- Not shown by reading: two runs with the same pictures, the tests seen red, the largest distance of 27.8 px, a pose made from the how-to alone.

## Metrics and Anomalies

- Tokens `unknown`, effort not named. `inbox landing-check`: `complete: false`, `runbook_lane` is missing.

## Routing and Merge Behavior

- Reviews: 0 open threads on #1007, #1011 and #1013 (CHECKED); the 19 handled findings of review texts were not counted again. Commits of #1007 after `4932a073e` are merges of `main`, seen by no reviewer.
- CI: the merge-group runs of `7d2a597f1` are green (CHECKED). On `2319826aa` all but the push run of Native Image had ended green when this was written; its merge-group run is green.
- Sonar: 0 open issues on #1007 and #1011 (CHECKED).

## Reconciliation Actions

- Row shipped and stamped, message archived, pair archived with the charter of WS-02.
- PLAN-UI3-13 corrected: what is settled, the traps M-1 to M-4, the two old failures, the views of the 37 places in its surface, two pull requests.
