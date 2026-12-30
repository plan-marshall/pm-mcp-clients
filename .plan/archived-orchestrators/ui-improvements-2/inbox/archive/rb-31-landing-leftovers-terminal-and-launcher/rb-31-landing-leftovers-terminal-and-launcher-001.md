envelope_version=1
sender_type=plan
sender_id=rb-31-landing-leftovers-terminal-and-launcher
epic=ui-improvements-2
kind=finding
created=2026-12-21T17:40:03Z

# Finding: report detail wire shape — `detail_link` API path or `detail` command text (PLAN-31 D1(b))

The mock runtime's report scenarios carry `detail_link` as an API path
(`/api/v1/plans/fix-relay/completion`, `/api/v1/plans/relay-token-store`,
`/api/v1/epics/relay-hardening`, `/api/v1/projects/pm-mcp-core`), while the older
terminal fixtures carry `detail` as command text (`plan report fix-relay`,
`status`, `reports --project my-project`).

`ReportItem.fromJson` reads `detail_link` first and falls back to `detail`
(`pm-api/src/main/java/de/planmarshall/api/report/ReportItem.java:377-379`), so a
report from the mock scenario reaches `reports open` as an API path.

PLAN-31 D1(b) made `reports open` map the API paths above to the read verb of the
same view (`plan report <id>`, `plan <id>`, `epic <id>`, `projects --filter <id>`)
and recorded the wire shape as a candidate in `doc/design/shared/reports.adoc`
(§ The Wire Shape of a Report's Detail (candidate)). No new wire field was
invented.

Question for the daemon owner: is `detail_link` (an API path of the view) the
canonical wire member of a report's detail, with `detail` kept as the legacy
command-text fallback, or does the daemon emit both with different meanings?
The client accepts both shapes; please confirm and, if the daemon needs to
change, name the field it will send.
