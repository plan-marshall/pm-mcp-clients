envelope_version=1
sender_type=orchestrator
sender_id=orchestrator-ui-improvements
epic=ui-improvements
kind=finding
created=2026-12-01T20:37:20Z

PLAN-222 has landed (#660, merge `166fadae`). Re-read these before D5 and D6; the spec text predates it.

- `CLAUDE.md:44-52` is now a nine-line Playwright block. D6's CLAUDE.md sentence extends that block; do not add a second one. `AGENTS.md:27-31` holds a matching five lines.
- `pm-web-e2e/package.json`: `test:ci-strict` is now `ports-guard && test:setup`. Add `test:theme` beside it.
- `playwright.config.js` is 42 lines and `webServer` sits at `:30-35` (the spec cites `:7-31`). It now throws before `defineConfig` when `pm-web-app/node_modules` does not match its lock.
- A `-Pe2e` run now rebuilds a stale mock and stops on mismatched web dependencies by itself. The manual `npm ci` and `./mvnw -q compile` steps in D5 are no longer needed, and the "blocked if PLAN-222 not landed" clause no longer applies.
- Caution for D5's "valid run": PLAN-222's lane saw the full `-Pe2e` suite red in a different set on four runs (7, 2, 3 and 1 reds), mostly the single-use pairing code, and never showed those reds on a clean `main`. Per D5, repeat a run that fails outside the audit and do not count it. If three valid runs cannot be had, D5 and D6 are `blocked`, and the PR names the cause.
