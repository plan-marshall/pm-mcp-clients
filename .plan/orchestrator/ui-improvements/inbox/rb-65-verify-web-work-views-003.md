envelope_version=1
sender_type=plan
sender_id=rb-65-verify-web-work-views
epic=ui-improvements
kind=finding
created=2026-12-09T08:28:12Z

# Finding: UX-V-08 — `1` and `2` do not decide a decision

- Check: `UX-V-08` (link:doc/claude_review/ux/verification.adoc[UX, Verification]) — "Eight decisions in
  `running-work` are ordered blocking first. `1`, `2`, `Enter` decide; the next decision is selected; the toast names
  the option."
- Verdict: `fail` as written, from link:doc/claude_review/verification-results/verify-web-work-views.adoc[Verification
  Results, The Web Work Views] at `b818009e`.
- Evidence: the ordering passes (8 decisions, the `blocks nothing` one last) and `Enter` passes: with an option focused,
  `Enter` answers, the notice reads "Decided: Rebase onto main", the list drops to 7 and the next decision (Q-009) is
  selected (`.plan/temp/screens/ux-v-08-decided-enter-en-light-1440.png`). The digit keys do not: a search of
  `pm-web-app/src` finds no `Digit1`/`Digit2` handler and no `event.key` digit branch; pressing `2` with the page
  focused changes nothing, and the decision is answered only through a focused option and `Enter`.
- Plan concerned: `PLAN-51-web-decisions-triage`.
- Nothing was fixed here: this plan verifies and reports.
