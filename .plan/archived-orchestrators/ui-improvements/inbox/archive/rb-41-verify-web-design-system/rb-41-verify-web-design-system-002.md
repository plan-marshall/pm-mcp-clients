envelope_version=1
sender_type=plan
sender_id=rb-41-verify-web-design-system
epic=ui-improvements
kind=finding
created=2026-12-09T07:33:35Z

# Finding: CC-V-02 — the phase enumeration has six values where the design has seven

- Check: `CC-V-02` of `doc/claude_review/cross-cutting/verification.adoc` (PLAN-41, deliverable 1; from the absorbed PLAN-29)
- Verified at: `b818009e0beb`, 2026-12-09
- Verdict: `fail`

## Evidence

The plain German words of the check hold live. The system view reads "1 wartet auf dich", "läuft 1", "aufgehalten 2",
"3 beschäftigt · 2 frei", "4 laufen · 6 in der Warteschlange" (`.plan/temp/verify-41/system-de.txt`,
`system-de-1440.png`); the cleanup shows plain kind names — Plan, Epic, Protokolle, Gelesene Berichte, Ausgetragenes
Projekt (`system-cleanup-de-1440.png`); the plan defaults read "Pull Request · Test first · key points"
(`settings-de-1440.png`).

The enumeration clause fails. `pm-web-app/src/lib/components/PhaseLabel.svelte:7-14` carries six phase keys (`init`,
`refine`, `outline`, `plan`, `execute`, `finalize`) and `pm-api/src/main/resources/messages/common.{de,en}.properties:427-432`
six words, while the design names seven phases: `init`, `refine`, `outline`, `plan`, `execute`, `sanity-check`, `finalize`
(`doc/design/shared/plan-view.adoc:45`). No `phase.name.sanity-check` key exists in `de` or `en`, so an enum value of
the closed phase list has no key, which is what the clause forbids.

The check's own sample figures ("3 laufen") do not appear in `fully-onboarded` (the live counts are one running plan and
four running tasks); the words are what the clause is about and they are plain. The failing part is the seventh phase.

The full record is in `doc/claude_review/verification-results/verify-web-texts.adoc` § The Checks (`CC-V-02`).

## Plans concerned

The seven-phase package that waits for the design session: `doc/design/shared/plan-view.adoc:45` is the design change,
and the web package that adds the seventh `phase.name` key follows it (the epic names the plan).

Nothing was fixed here.
