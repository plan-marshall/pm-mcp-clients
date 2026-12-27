<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug ui-improvements-3`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug ui-improvements-3`, and `git add` the result. -->

# Queue view: UI improvements, third iteration: build what the second reviews and the design review found

## START HERE

**Resume anchor**: 2026-12-27: the inputs of PLAN-27, 39, 41 and 42 are in epic.md; PLAN-UI3-2 runs; PLAN-UI3-1 is staged, corrected at 1545b9b91 and waits for PLAN-43 (#995) of ui-improvements-2. NEXT, when PLAN-43 is on main: analyze it, put the collected questions to the operator in one round, emit PLAN-UI3-1, then decompose: at most ten plans for the web app and ten for the terminal, at most 90 files per pull request, joined by files. PLAN-UI3-3 (the copied parts in cui-workflow) is parked until the web plans have landed; decompose writes their ids into it. This ledger change is committed and not landed yet.
**Phase**: orchestrating
**Archived**: 1 rows in queue/archive/, 1 files in plans/archive/ and 0 charters in workstreams/archive/
**Running**:
- PLAN-UI3-2 (WS-02)
**Parked**:
- PLAN-UI3-3 (WS-03)
**Queue** (staged, in order):
1. PLAN-UI3-1 (WS-01)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-UI3-1 | WS-01 | staged | .claude/skills/theme-readability/SKILL.md; .claude/skills/ui-audit/SKILL.md; .claude/skills/ui-audit/references/cli-code.md; .claude/skills/ui-audit/references/cli-visual.md; .claude/skills/ui-audit/references/common.md; .claude/skills/ui-audit/references/web-code.md; .claude/skills/ui-audit/references/web-visual.md; .claude/skills/ui-audit/scripts/finish.sh; .claude/skills/ui-audit/scripts/legacy-scan.sh; .claude/skills/ui-audit/scripts/prepare.sh; .claude/skills/ui-audit/scripts/session-file.sh; .claude/skills/ui-audit/scripts/viewport-frame.js; .claude/skills/ui-design/SKILL.md; .claude/skills/ui-design/references/add.md; .claude/skills/ui-design/references/boards.md; .claude/skills/ui-design/references/optimize.md; .claude/skills/ui-design/references/rethink.md; AGENTS.md; CLAUDE.md; doc/design/terminal-client/27-tui-testing.adoc; pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java | runbook |
| 2 | PLAN-UI3-2 | WS-02 | running | doc/design/web-app/brand-mark-mascot.adoc; doc/resources/mascot/README.adoc; doc/resources/mascot/breed.py; doc/resources/mascot/figure.py; doc/resources/mascot/look.py; doc/resources/mascot/masters/*.webp; doc/resources/mascot/poses/*.py; doc/resources/mascot/render.py; doc/resources/mascot/rig.py; doc/resources/mascot/test_breed.py; doc/resources/mascot/traits.py; pm-web-app/src/lib/assets/mascot/*.webp; pm-web-app/src/lib/assets/mascot/mascotFiles.test.ts | runbook |
| 3 | PLAN-UI3-3 | WS-03 | parked | (prose) | plan-marshall |
