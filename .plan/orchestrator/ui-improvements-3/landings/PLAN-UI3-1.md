# Landing Analysis: PLAN-UI3-1 — Two project skills, ui-audit and ui-design

epic: ui-improvements-3
workstream: WS-01
pr: #1015 (merge commit `63564b6e8`, 47 files, 2026-12-28)

> Landing record, analysed 2026-12-28 from the message `rb-ui3-1-ui-audit-and-ui-design-skills-001` and one read-only leaf. Nothing was built; the leaf ran the row check on `09e6b7ab8` (9 of 9). Points marked CHECKED were re-read by the orchestrator.

## Verdict

The skills are in use and both code audits are filed. No blocker; **two majors, both in `visual full` only**, which was tried on ten rows per client.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — table of every aspect | shipped; at least two rows claim more than the tools do (held states, native) |
| D2 — `ui-audit` | shipped-as-specified: 168 lines, each pair loads its own part, both kinds refused, none asked |
| D3 — tools | shipped-modified: the row check works; two groups of rows cannot give their picture (M-1, M-2) |
| D4 — `ui-design` | shipped-as-specified: the stop before `doc/design/` stands for all three ways |
| D5 — trials and references | shipped; `CLAUDE.md` never named the old skill |

## Findings

| Finding | Place | Goes to |
|---|---|---|
| M-1 major: 32 of 104 `wrong` terminal rows with the leave key `\c` wait 40 s and count as failed (the condition CHECKED, the count from the leaf) | `ScreenCaptureIT.java` `settled`, `capture.sh:104` | PLAN-UI3-23 |
| M-2 major: 21 web rows name states that pass by themselves, none is marked `held` (CHECKED: no row sets it) | `rows/web.json`, `capture.mjs:214` | PLAN-UI3-23 |
| Minor: `check-rows` runs in no build; `keys.mjs` sees controls with a test id only; `--native` without a build line; path `/` not checked; ports not reserved; two gaps of the board kit | `.claude/skills/ui-audit/`, `.claude/skills/ui-design/kit/` | PLAN-UI3-23 |

## Claims of the message

- Not true: `prepare.sh` adds a suffix for an earlier branch name (it looks at folders and makes no branch); the unfixed items of the two local reviews are "named in the body" (they are not).
- Not provable from the tree: the 12 test calls, the output of `/skill-doctor`, "seen to fail before the fix".
- Confirmed: 45 review threads, none open; the head and `main` green (Maven Build at the second attempt, as the message says).

## The two code audits

`reviews/2026-12-27-web-code/` (291 findings: 0 blocker, 49 major, 205 minor, 37 polish) and `reviews/2026-12-27-cli-code/` (205: 2, 52, 131, 20). WC-009 and WC-290 were repaired by PLAN-UI3-6; each of the other 494 stands in exactly one spec, checked by script.

## Metrics

Tokens `unknown`, effort not named, Sonar 0 by the message.
