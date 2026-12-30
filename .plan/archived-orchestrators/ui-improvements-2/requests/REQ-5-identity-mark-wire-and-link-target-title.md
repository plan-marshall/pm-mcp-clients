# REQ-5: Request to the daemon owner (`plan-marshall-mcp`) — the wire form of the identity marks, and the field that carries a link target's title

epic: ui-improvements-2
status: FILED IN PART 2026-12-23 on the operator's word ("merge, file, cleanup"): part A is entry I-1 of `doc/input_from_clients.adoc` in `plan-marshall-documentation` (PR #281, `1af4a56`), which owns the route table; `plan-marshall-mcp` has no inbox. Part B was answered before it was sent.
earlier status: DRAFTED 2026-12-21, NOT FILED. Drafted on the operator's word ("1" at `handle-open` item 5, 2026-12-21). Filing waits for a second word of the operator; nothing has left this machine.
origin: (A) core's answer to `ui-improvements-orchestrator-002`, recorded in PLAN-28 § Core's Answer on 2026-12-21; (B) PLAN-21's landing analysis (`landings/PLAN-21.md`), Open Defects G10 item 2.

## A. The mark of a project and of an epic

Core answered the request for the identity marks (PLAN-CL-97, landed as #1072, commit `795364307`, 2026-12-19; read 2026-12-21 through its ADRs `pm-core/doc/adr/core-config/015-the-identity-mark-proposal-and-its-closed-sets.adoc` and `pm-core/doc/adr/core-store/126-the-identity-mark-lives-on-the-enrolment-and-the-epic-machine-record.adoc`): the act `set_identity_mark`, the refusal `identity_mark_in_use` (the holder, the pair, three free pairs), the events `project.mark_changed` and `epic.mark_changed`, the proposal as a pure read, the project mark on the enrolment record (`letters`, `colour`, optional `glyph`) and the epic mark in `epics/<epic_id>/identity.json` (`letters`, `colour`; a hue name or `tone:1` to `tone:6`).

What core does not state is the WIRE form: no route, no member name on the project and epic records, no event payload. `git grep` of `plan-marshall-mcp` at the read finds neither `set_identity_mark` nor `mark_changed`. PLAN-28 Deliverable 1 builds the clients to a CANDIDATE contract of its own choosing and says so in its landing report.

Request:
1. Name where the mark is served on the project and the epic records (the member names and their types), and in what shape the proposal travels (the read the form calls).
2. Name how the act is called (route and body) and how `identity_mark_in_use` and its three free pairs are answered.
3. Name the payloads of `project.mark_changed` and `epic.mark_changed`. (Added 2026-12-23: core's `IdentityMarkAnnouncer` hands the assembly the subject id with the old and new letters only, while the clients' event catalogue, `06-event-catalogue.adoc:61,99`, names `project_id` or `epic_id` with `project_id`, and the whole `mark`. Either the daemon reads the mark and sends it, or it sends the ids and the clients correct their catalogue. The web reads the record again on either event, so both work for it.)
4. Say when the daemon maps these; until then the real runtime sends no mark and the clients show the kind icon and print no brackets.

## B. The title of a link target

PLAN-21 D7 (the plan view's link rows) reads the target's title from `target_title` or `tool_target_title` (`pm-operator`, `ActivityEntry.java:126,163-164`). No mock scenario, design file or daemon contract names either field (`git grep` at `ae53f502`). Against the real daemon every link event falls back to the raw id.

Request:
5. Name the field that carries the title of a link target in the activity entries (or say that there is none and the client derives the title another way, in which case say how).

## What waits on it

Nothing blocks. PLAN-28 and PLAN-32 build to the candidate contract of A; the clients fall back to the kind icon and to the raw id until the daemon answers. A client change follows only if the answer differs from the candidate.

## Open

- The operator's word to file it.
- The answers to items 1 to 5.

## Outcome 2026-12-23

- Part A: filed with the contract the clients shipped in PLAN-28 written out, so that the answer can be a confirmation.
- Part B: core's closed schema of an activity entry (`activity-entry.schema.json`, `additionalProperties: false`, read at `2ef7b2a7c`) gives a `link` entry `rel` and `target` only. There is no title. The clients read a flat form of the entry that this schema does not have: Open Defects G21 item 2.
