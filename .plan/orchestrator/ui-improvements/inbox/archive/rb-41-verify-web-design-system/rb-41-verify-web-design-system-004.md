envelope_version=1
sender_type=plan
sender_id=rb-41-verify-web-design-system
epic=ui-improvements
kind=finding
created=2026-12-09T07:46:06Z

# Finding: CC-V-01 — the text guard cannot list CC-F-05, so its report-mode clause fails

- Check: `CC-V-01` of `doc/claude_review/cross-cutting/verification.adoc` (PLAN-41, deliverable 1; from the absorbed PLAN-29)
- Verified at: `b818009e0beb`, 2026-12-09
- Verdict: `fail`

## Evidence

Two of the check's three clauses hold. The guard runs in report mode over the 24 declared views in `de` and in `en` —
48 `[text-guard] <View> (<locale>): 0 - none` lines (`.plan/temp/rb-41-verify-web-design-system/theme-run.log`) — and its
failing mode is green with no baseline entries. The six rules are proven on synthetic pages by `text-guard.spec.js`
(green in the `chromium` run).

The report-mode clause fails: it asks that the guard list at least the findings `CC-F-01` to `CC-F-05`, and the rules
cover only four of them. `tests/helpers/textGuard.js:36-43` names `raw-enum`, `state-id`, `placeholder`, `iso-time`,
`emoji`, `foreign-word`; mapped to the findings they are `raw-enum`/`state-id` (CC-F-02), `placeholder` (CC-F-03),
`iso-time` (CC-F-04), `foreign-word` (CC-F-01) and `emoji` (which belongs to `VD-V-04`). There is no rule for CC-F-05,
"Broken and repeated strings" (a terminal key hint in a label, "ended ended", a title repeated as the body).

The full record is in `doc/claude_review/verification-results/verify-web-texts.adoc` § The Checks (`CC-V-01`).

## Plans concerned

The text-guard package (`pm-web-e2e/tests/helpers/textGuard.js`), whose rule set would gain a CC-F-05 rule; or the check's
row in `doc/claude_review/cross-cutting/verification.adoc`, which would drop CC-F-05 from its list and leave that class to
`CC-V-03`'s live read.

Nothing was fixed here.
