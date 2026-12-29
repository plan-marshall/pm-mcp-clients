envelope_version=1
sender_type=orchestrator
sender_id=t3-code-ingestion-2026-12-28
epic=ui-improvements-3
kind=finding
created=2026-12-28T21:01:56Z

# A live view that notices it is dead, blockers announced, reports taken back, changes by commit, voice, usage limit (code follow-ups)

Source: the comparison with T3 Code (https://github.com/plan-marshall/plan-marshall-documentation/blob/main/doc/articles/t3-code-life-t3code-topics.adoc). The operator decided every point. Documents: pm-mcp-core #1328 (2492d59d3), pm-mcp-clients #1028 (90f341fc2), plan-marshall-documentation #301 (d37323572). No code was touched. The linked sections are the only statement of each rule.

Packages: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/plans/live-view-and-changes.adoc (1 to 5) and https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/plans/voice-local-limit.adoc (6). _Built today_ was read at `69befaa40`. All of it is client work against the mock runtime.

1. **A silent event stream is replaced**: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/specification/cli-and-security/03-web-app.adoc (_Live updates_). _Built today_: `client.ts:5675` bounds the connect, `:5707` reads without a bound, and nothing listens to `visibilitychange` or `online`.
2. **Everything that blocks is announced in the web app**: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/decisions.adoc#announce-blocking. _Built today_: `createDecisionAnnouncer` (`runtime.ts:1445`). The text of `decision.notify.allow.title` changes with it.
3. **The need `disk_short`**: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/needs-and-find.adoc, https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/terminal-client/04-console.adoc, https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/system.adoc. _Built today_: `NeedsOperatorKind` has no such kind.
4. **_Mark read_ taken back**: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/reports.adoc#undo-read. _Built today_: only the read routes in `pm-api` and the mock.
5. **A plan's changes by commit**: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/plan-view.adoc#by-commit. _Built today_: `PlanChangesRoutes` answers the whole change only.
6. **A selection made while dictating is kept**: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/specification/cli-and-security/03-web-app.adoc#web-voice-written-meanwhile. _Built today_: `VoiceInput.svelte:73` and `:162` insert over whatever is selected then.
7. **A role at its usage limit** in the plan view and the time words: https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/plan-view.adoc, https://github.com/plan-marshall/pm-mcp-clients/blob/main/doc/design/shared/time-texts.adoc (`common.time.state.usage_limit`). _Built today_: `RoleSummaryResource` carries `startFailureGuardHeld`, nothing for a usage limit.

Recommended actions:

1. Fit them to the staged plans by the files they touch: 2 and 6 beside PLAN-UI3-9, 7 beside PLAN-UI3-4, 5 beside PLAN-UI3-7 or PLAN-UI3-16, 3 and 4 beside PLAN-UI3-12 or PLAN-UI3-17. 1 fits none of them by title and may stand alone.
2. The runtime's share is the package `live-view-routes` of `plan-marshall-mcp`; nothing here waits for it.
