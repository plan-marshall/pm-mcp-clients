envelope_version=1
sender_type=plan
sender_id=rb-75-verify-web-final
epic=ui-improvements
kind=finding
created=2026-12-11T12:19:45Z
revision=1
amended=2026-12-11T13:28:35Z

# Finding: CC-V-01 — the text guard has no rule for CC-F-05

- Check: `CC-V-01` of `doc/claude_review/cross-cutting/verification.adoc` (PLAN-75, deliverable 1)
- Verified at: `d22ce1524e1eb580ba1bcf3d18d473efd265f80e`, 2026-12-11
- Verdict: `fail`

## Evidence

The failing-mode clause is met: `pm-web-e2e` carries no `text-guard-baseline.json` (PLAN-73 deleted it) and
`tests/helpers/textGuard.js` holds no baseline comparison, so the guard fails on any violation; the
`theme-readability` Playwright project then read all 24 declared views in `de` and `en` with `0 - none` each, 197
tests green (`BUILD SUCCESS`, log `.plan/temp/e2e-theme-readability.log`).

The report-mode clause is contradicted. The check asks that report mode list at least `CC-F-01` to `CC-F-05`. The guard's
rule set is `raw-enum`, `state-id`, `placeholder`, `iso-time`, `emoji` and `foreign-word`
(`tests/helpers/textGuard.js:36-43`), and `tests/text-guard.spec.js` proves each of those six fires on a synthetic page.
No rule targets `CC-F-05` ("Broken and repeated strings",
`doc/claude_review/cross-cutting/findings.adoc:53-82` — `r) entfernen`, "This machine is ready" repeated, "30 Tage ·
3 Frage mich nach Tage", "ended ended 12 Sep"), so report mode cannot list it.

The header comment of `textGuard.js:29` records `CC-F-05` as resolved; it points at the theme-glyph part of
`CC-F-01`'s fix, not at the repeated-strings finding.

The full record is in `doc/claude_review/verification-results/verify-web-final.adoc` § The Checks (`CC-V-01`).

## Plans concerned

PLAN-73 (`web-text-guard-failing`), whose D1(b) asked for a rule for `CC-F-05` or the record that the guard cannot see
it, and the open proposal `CC-P-09` (`doc/claude_review/cross-cutting/proposals.adoc`), which carries the same clause.

Nothing was fixed here.
