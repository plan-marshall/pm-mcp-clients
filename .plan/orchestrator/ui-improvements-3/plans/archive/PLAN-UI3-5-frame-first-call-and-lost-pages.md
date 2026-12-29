# PLAN-UI3-5: The frame, the first call, and the pages without a target

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/orchestrator/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

What a person meets before the work: pairing, the first question of a browser, the rail, an address that leads nowhere, a lost connection. It is plan A of the design review without its settings and its links from reports, joined with the findings on the same files.

## Deliverables

1. **The rail and the top bar**
   - What: As decided in `navigation-ways-in.adoc`: the rail is as long as its destinations, stays in view while the page scrolls, folds from its head, and is absent on a page that leads nowhere yet. The remaining places of trail, bottom bar and dialog.
   - Findings:
     - WR2-292 (polish): trail of What waits, Projects, Decisions and Reports: The trail reads "Work / What waits" and "Work / Projects" without a mark, but "Running work" has a mark and no group, and one level d…
     - WR2-038 (minor): trail in the top bar on the phone: The trail is cut hard in the middle of letters with no sign of it: "Laufenc / does-", "Proje / does-not", "Maschin / Einstellunge", "Aufzeichnung / Beri…
     - WR2-053 (minor): phone, More: The sheet "All destinations" / "Alle Ziele" has no visible close.
     - WR2-296 (polish): page of an ended pairing, top bar: The top bar still offers "Search" / "Suche", though the browser may no longer read anything.
     - WR2-287 (polish): collapsed rail, What waits: The mark "!
     - WR2-270 (minor): On the phone the bottom bar covers the control that has the focus: Moving with Tab, the focused row or act stops under the bottom bar and cannot be seen: "Relay metrics" at 775 to 795 px …
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Pairing and an ended pairing**
   - What: The operator's decision: the page of an ended pairing shows the reason, a field for a new code and the command to copy, as on the first visit. `paired-devices.adoc` still draws it without the field and follows. The heading keeps its lines apart; the general repair is a line height for headings in `base.css`.
   - Findings:
     - WR2-039 (minor): page "This screen is not available in the web app"; the ten rows that show the same screen have it too; the page of an ended pairing: The two lines of the heading "Dieser Bildschirm ist i…
     - WR2-041 (minor): pairing page, the two terminal commands: The two commands "pm-operator web open --pair" and the SSH one stand as plain text; no "Copy" is offered.
     - WR2-057 (minor): page of an ended pairing, pairing expired: The runtime ends the pairing with the reason "expired", the page says only "Its pairing is no longer accepted." / "Seine Kopplung wird nicht meh…
     - WR2-058 (minor): /overview opened with a pairing the runtime no longer accepts: The browser lands on the plain page "Pair this browser" with the big waving mascot, as on a first visit.
     - WR2-059 (minor): page of an ended pairing, the way back: The page has no field for a code and no command.
     - WR2-060 (minor): first view after pairing: The app opens What waits.
     - WR2-298 (polish): pairing page after a refused code: Under the red line "A code works once.
     - WR2-284 (polish): pairing page: The card touches the left column and the right edge of the window; at 1024 and 1440 it has a margin.
     - WR2-056 (minor): page of an ended pairing, the reason: The moment stands in the form of the machine: "It was revoked from Safari on iPad 2026-10-16T16:30:00Z.", "Er wurde 2026-10-16T16:30:00Z im Terminal …
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The first call of a browser**
   - What: A browser that was never asked is asked once, right after pairing, for theme and language; both leave the rail. The terminal's first step keeps both languages and says that the web app asks each browser itself. Three sentences of the specification follow, two of them in `plan-marshall-documentation` (a second pull request there).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
4. **An address that leads nowhere, and a runtime that is gone**
   - What: One page for an unknown address (`entry.adoc#unknown-address`), one form for "does not exist" in every view, words in the person's language for a failure of the server, and a stream that goes on trying slowly.
   - Findings:
     - WR2-034 (minor): an address the app does not know: A bare "404" and "Not Found" stand glued to the top-left corner of the content, the top of the digits touching the header line.
     - WR2-037 (minor): address of an object that does not exist: Four pages say the same in four ways.
     - WR2-044 (minor): address of a report that does not exist: "does-not-exist is no report of this machine; reports lists the unread ones." / "reports listet die ungelesenen."
     - WR2-275 (minor): The app opens on an error when the last plan is gone: The app opens the remembered plan and says "This entry does not exist.
     - WR2-278 (minor): A plan that is gone stays on the page below the message: "This entry does not exist" appears at the top with "Try again".
     - WR2-276 (minor): After a break of 18 seconds the app stops trying to reconnect: The app tries for 18 s without a word, then shows "The event stream is offline" and stops.
     - WR2-063 (minor): notice above the view after the live connection is lost: The notice says "The event stream is offline" / "Der Ereignisstrom ist offline".
     - WR2-297 (polish): /pair with a code in the address, while the code is redeemed: An empty page with a ring in the middle.
     - WR2-386 (minor): "Running work" does not answer while the server is slow: After the press the old view stays, the old entry stays marked and nothing says that something is on its way, until the first answ…
     - WR2-302 (polish): notice above the view after the live connection is lost: The notice is a line in the normal text colour on the page's ground, without a sign.
     - WR2-374 (polish): /system, "The request took too long": In dark the red cross above the message is missing; an empty gap stands in its place. **(cause unclear, settle first)**
     - WR2-031 (major): A command to copy holds a placeholder: "Review the change, then accept it: pm-operator accept-edit enrolment {project_id}."
     - WR2-062 (minor): What waits after a failure inside the server (500, `internal_error`): "The runtime refused the request.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

5. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-001 (major): Opening a plan from its epic replaces the history entry, so Back skips the epic
     - WC-002 (major): `[` and `]` cannot fire on keyboards that type them with Option or AltGr
     - WC-003 (major): The second arrival of a decision or a report is not announced in the live region
     - WC-005 (major): Opening a start replaces the history entry of the view it was opened from
     - WC-006 (major): A malformed pairing fragment leaves the app on the spinner for good
     - WC-032 (major): A pairing that fails for any reason but offline or unauthorised says the code is used up, also in a browser without site data, which is refused before the code is sent
     - WC-050 (minor): `/settings/browser` has no route file, so the old address the design promises to replace renders the framework's error page
     - WC-051 (minor): No page of its own for an address that leads nowhere
     - WC-052 (minor): The command palette's Tab trap lives on the panel only, so a click on the backdrop lets Tab walk the page behind it
     - WC-053 (minor): Enter in the find field opens the selected match during an input-method composition
     - WC-054 (minor): "Nothing matches" in the find panel is not a status message
     - WC-056 (minor): A plan's title is marked as an identifier in its own breadcrumb, and a scoped lens shows the project's id
     - WC-057 (minor): Up can name and link the project of the epic left behind
     - WC-058 (minor): State written inside effects, and one `$state` that nothing reads reactively
     - WC-059 (minor): Two lists keyed by their index
     - WC-060 (minor): Production behaviour finds its elements by test ids
     - WC-061 (minor): Literal values beside the tokens that exist for them
     - WC-063 (minor): The drain banner is one `status` region that holds its buttons and an `alert`
     - WC-064 (minor): A cold open of `/entries/{id}` mounts StartView twice and reads the entry twice
     - WC-067 (minor): A successful answer without a body is reported as `network_offline`
     - WC-068 (minor): A failed answer drops its mark also when the outcome is unknown
     - WC-069 (minor): The shared stream's handle stays set after the stream stopped itself
     - WC-070 (minor): A refused stream is retried like a dropped one, without end for an entry
     - WC-071 (minor): The texts for an unreadable answer cannot be reached, and a daemon code is reused for another meaning
     - WC-072 (minor): Wire shapes of fixtures and of the mock are part of the production reader
     - WC-073 (minor): Thirteen public methods and three types have no production caller
     - WC-074 (minor): A test helper with the mock's seven scenarios lives among the production files
     - WC-077 (minor): The settings tab `kit` of the design is unknown to the address model
     - WC-078 (minor): `formatAddress` writes the onboarding step, `parseAddress` never reads it
     - WC-079 (minor): The route `entry` carries the tab title of a start
     - WC-080 (minor): Three address writers that no caller uses stay as a compatibility path
     - WC-081 (minor): The development page's texts ship in the product's catalogue
     - WC-144 (minor): The shell and the entry pages still draw the frame from before the agreed design: theme and language in the rail and on the pairing, revoked, listener-off and onboarding pages
     - WC-154 (minor): Pairing: the focus is lost when a pairing attempt fails
     - WC-155 (minor): Listener-off: the button is labelled with a state and turns busy on every timer retry
     - WC-255 (polish): `epics/[id]/decomposition` parses the path by hand and can throw on a malformed escape
     - WC-256 (polish): Small leftovers
     - WC-257 (polish): A pending `g` survives a key another scope takes
     - WC-258 (polish): A shortcut to a natively disabled control cannot move the focus there
     - WC-259 (polish): The SSE parser joins `data:` lines without the line feed and trims more than one space
     - WC-260 (polish): A listener's exception is swallowed without a trace
     - WC-261 (polish): The settings-tab branch of `applyRoute` can never change anything
     - WC-262 (polish): `ChatFixture` derives its state in an effect
     - WC-264 (polish): Comments that say something the code does not do
   - Left by PLAN-UI3-6, `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-6.md`:
     - `TriagePage` and `AppShell` have no print rule: the shell is `100dvh` with `overflow: hidden`, so printing a long report gives only what is visible (`AppShell.svelte:140-143`).
     - A heading the app focuses itself has no rule for its focus ring, which PLAN-UI3-6 left out; no ring there, a visible ring on controls stays.
     - After _Try again_ in the find panel the button is gone and the focus falls to the page.
     - `README.adoc`, `components.adoc`, `components-identity.adoc` and `needs-and-find.adoc` still say "command palette"; `navigation.adoc:101` says a Mac always has the bracket keys (WC-002).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- WR2-058 speaks of the big waving mascot: since #1011 the page shows the default marshal with his clipboard. The finding, that a pairing that has ended looks like a first visit, is unchanged.
- `helpers/pairing.js` of the browser tests sets neither theme nor language, so every test that pairs would meet the new page: change the helper first.
- A browser that keeps only one of its two values: ask again for the missing one only.
- **The stopped runtime has one page,** owned by the frame, with the retry of `UnreachableView`, in place of the view it covers (`system.adoc:255`); the copy inside `SystemView` goes.
- **A browser that keeps no site data is not paired:** the refusal stays and gets its own true sentence; `entry.adoc:104-105` follows (WC-032).
- Since PLAN-UI3-6 `main#main-content` is the scroller, `--view-band-block-size` is gone and `shortcuts.action.filter` is `find_or_filter`.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 65, and about 105 with deliverable 5: then deliverable 5 is a pull request of its own, **started once PLAN-40 of `ui-improvements-2` is on `main`**, because both change `client.ts`, `runtime.ts`, `shortcuts.ts` and `+layout.svelte`. The parts before it touch a few of these files too: merge `main` before each review. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21050`, app `21051`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 65 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/shell/NavRail.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/NavRail.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/AppShell.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/AppShell.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/TopBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/TopBar.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/BottomBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/BottomBar.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/LocaleSwitch.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/RevokedView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/RevokedView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ListenerOffView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ListenerOffView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/UnreachableView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/UnreachableView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/AppRouter.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/AppRouter.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/BrowserSettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/BrowserSettingsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/CodeField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CodeField.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Breadcrumb.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Breadcrumb.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Dialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Dialog.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ErrorState.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ErrorState.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/theme.ts`
- HYPOTHESIS: `pm-web-app/src/lib/theme.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/rememberedPlace.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/rememberedPlace.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/chain.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/chain.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/errors.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/errors.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/i18n/catalogue.test.ts`
- HYPOTHESIS: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `pm-web-e2e/tests/helpers/pairing.js`
- HYPOTHESIS: `pm-web-e2e/tests/entry.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/pairing.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/mobile.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/pairing.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/pairing.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/entry.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/entry.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/devices.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/devices.de.properties`
- HYPOTHESIS: `doc/design/web-app/entry.adoc`
- HYPOTHESIS: `doc/design/web-app/navigation.adoc`
- HYPOTHESIS: `doc/design/web-app/navigation-ways-in.adoc`
- HYPOTHESIS: `doc/design/shared/paired-devices.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionOpenedEvent.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockConfigRoutes.java`
- HYPOTHESIS: `pm-web-app/src/lib/api/scenarioMockFetch.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Button.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/shortcuts.ts`
- HYPOTHESIS: `pm-web-app/src/lib/dev/ChatFixture.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/stores/start.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/DashboardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/GapStrip.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/TriagePage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/columnWindow.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/ime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/lineDiff.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/outputSafety.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/startFixtures.ts`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/epics/[id]/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/epics/[id]/decomposition/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/settings/machine/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/styles/base.css`
- HYPOTHESIS: `pm-web-app/vite.config.ts`

## Dependencies and Sequencing

- Depends on: none
- Deliverable 5 waits for PLAN-40 of `ui-improvements-2`; deliverables 1 to 4 do not.
- PLAN-UI3-10 follows, because both change the frame of the setup.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-5-frame-first-call-and-lost-pages.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
