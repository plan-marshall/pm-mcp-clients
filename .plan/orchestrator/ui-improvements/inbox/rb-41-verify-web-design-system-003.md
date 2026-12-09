envelope_version=1
sender_type=plan
sender_id=rb-41-verify-web-design-system
epic=ui-improvements
kind=finding
created=2026-12-09T07:33:38Z

# Finding: CC-V-04 — the tab titles carry the plan's and the epic's ids, not their titles

- Check: `CC-V-04` of `doc/claude_review/cross-cutting/verification.adoc` (PLAN-41, deliverable 1; from the absorbed PLAN-29)
- Verified at: `b818009e0beb`, 2026-12-09
- Verdict: `fail`

## Evidence

The check expects the tab titles to read "Fix Relay Transport", "Relay Hardening" and "Einen Plan in pm-mcp-clients
starten".

- The start page's title reads as expected: "Einen Plan in pm-mcp-clients starten" (`.plan/temp/verify-41/start-page-de.txt`,
  `start-page-de.png`).
- `/plans/fix-relay` sets `document.title` to **"fix-relay"**, while the view shows "Fix Relay Transport"
  (`.plan/temp/verify-41/plan-de-1440.png`).
- `/epics/relay-hardening` sets `document.title` to **"relay-hardening"**, while the view shows "Relay Hardening"
  (`.plan/temp/verify-41/epic-de-1440.png`).
- The theme survives a reload and *System* follows the OS; *This browser* is drawn at `/settings?tab=browser`
  (`browser-settings-de.png`). The reload is the same check as `VD-V-03` and is recorded in the design-system document.

Cause: `ROUTE_TITLES` in `pm-web-app/src/lib/routes.ts:280-288` passes `state.selectedPlanId` and
`state.selectedEpicId` as the name argument, and the catalogue renders `plan.view.title={plan}` and
`epic.view.title={epic}` (`pm-api/src/main/resources/messages/plan_view.en.properties:1`,
`epic_view.en.properties:1`) — the id, not the title.

The full record is in `doc/claude_review/verification-results/verify-web-texts.adoc` § The Checks (`CC-V-04`).

## Plans concerned

The shell/title package that owns `ROUTE_TITLES` and the tab-title keys (`pm-web-app/src/lib/routes.ts`).

Nothing was fixed here.
