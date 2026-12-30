# UI audit: web code, 2026-12-27

Audit: web code full
Commit: fbf90c2ef (the head of `feature/ui3-1-ui-audit-and-ui-design-skills`, as the trial brief set with `UI_AUDIT_REF`; its client code is `origin/main` at `d0bb044fd`, one web-app commit behind `origin/main`, see the last section)
Scope: pm-web-app/src, production files (not `*.test.*`, not `*.spec.*`, not `src/lib/test/`)
Baseline: none (given in the call; first run of the `WC-` series, older `UA-`/`WR2-` reports not reconciled)
Verdict: The web client's code holds its hard rules: no `innerHTML` sink, no CommonJS, `svelte/store` as the state model, tokens and layers for nearly every colour, shadow, motion and z-index. Its defects are in behaviour around reads and writes, not in structure: 49 reachable defects stand after the second look, and none is a blocker. The largest group is a failed or stale read that the page tells as a fact ("No activity entries yet", "No aspect is recorded yet", "newer version not checked", "closed", a plan's act bar and list column that never follow the stream). The second group is lost or wrong input and state: the adopt panel can send a pull request that was not the one observed, the designer deletes indented frontmatter lines and displaces the caret on the first keystroke, saving one setup value discards the other drafts, own answers can be sent twice. The third is history and focus: opening a plan from its epic (and the reverse) and opening a start replace the history entry, and focus falls to the page when a column or preview leaves. Three designed parts are simply unbuilt (the harness add form and its *Advanced* entry, the Ready state's acts, the cleanup item as a column) and belong in plans; the first is already known as WR2-014 and WR2-016. The 205 minor findings are mostly patterns counted across files (unkeyed lists, state written in effects, results not announced as status messages, raw inputs and hand-made tags beside the components, weights and sizes beside the tokens, viewport queries inside column parts); most cost nothing today and are best taken with the plan that touches the file. Repair order: C5, C7, C2 and C3 carry 35 of the 49 majors; C10 is cross-cutting and runs last.
Counts: 0 blocker, 49 major, 205 minor, 37 polish
Duration: 1 h 02 min (2026-12-27 23:40 to 2026-12-28 00:43)
Looked at: 461 files read in full of 501 production files that exist under `pm-web-app/src` (744 files with the tests): 241 `.svelte`, 99 `.ts`, 113 `.svg` icons, 5 `.css`, 2 `.js`, 1 `.html`; the 461 include the 45 files of `src/test/**` and the 6 of `lib/dev`, which the production rule of the skill counts; the per-file table is `coverage.md`
Not looked at: `not seen by rule`: the running app (a code audit starts none), another browser, a screen reader. Listed, not read: the 40 `pm-web-app/src/lib/assets/mascot/*.webp` (binary: listed, not read); every test file (243, opened only where a reader checked whether a test pins a behaviour); `pm-web-e2e`; the places of the counted patterns that a reader counted by grep and did not open (each such finding says so in its `Count` line: 69 lines with undefined classes, 156 literal weights and the like); the older `UA-`/`WR2-` reports (not reconciled, see Baseline); the `standards/*.md` files of `pm-dev-frontend:css` and `pm-dev-frontend:javascript` in most areas (their `SKILL.md` was loaded); the grammar of workflow units and the daemon (other repositories); the code on `origin/main` after the pin except four files (last section)

The findings' bodies are in `findings.md` beside this file (3,700 lines); this file keeps their headings. Further side files: `coverage.md`, `for-the-other-kind.md`, `looked-at-and-fine.md`, `questions-all.md`, the area readers' reports in `areas/` and the second-look answers in `second-look/`.

## Coverage

Before the areas, the main run read what wins: `CLAUDE.md`, `AGENTS.md`, `doc/design/README.adoc`, the index `doc/design/web-app/README.adoc` in full, `pm-web-app/doc/developer/modern-web-guidance.adoc` and the rules and decisions of `ui-improvements-3/epic.md`; the readers got the same list in their brief.

The 461 text files of the 501 production files were read by 16 fresh sub-agents, one per part of an area of `references/web-code.md` (the seven areas were split because areas 4 and 6 hold 36,800 and 16,600 lines). Each reader got the list of its files, read every text file of it in full and returned findings with file and line. `seen` = read in full by the reader; no file is counted as `concluded`.

| Area report | What | Files in the list | Read in full | Raw findings (major claimed) |
|---|---|---|---|---|
| 1 | routes, shell, templates, navigation | 49 | 49 | 18 (2) |
| 2a | components A to C (and the lower-case modules) | 29 | 29 | 19 (3) |
| 2b | components D to L, icons, identity, assets | 187 | 147 | 23 (5) |
| 3a | components M to P | 23 | 23 | 19 (1) |
| 3b | components R to Z, shortcuts | 23 | 23 | 25 (8) |
| 4a | views: cleanup, completion report, decisions, decomposition | 11 | 11 | 24 (6) |
| 4b | views: overview, epic, pairing, listener-off, onboarding host | 7 | 7 | 25 (5) |
| 4c | views: plan, project onboarding | 3 | 3 | 19 (4) |
| 4d | views: process designer, project explorer | 2 | 2 | 25 (9) |
| 4e | views: settings, reports, revoked, recipe | 7 | 7 | 22 (3) |
| 4f | views: start, system; chat modules | 20 | 20 | 22 (6) |
| 5 | onboarding screens, forms | 33 | 33 | 18 (3) |
| 6a | api client, actions | 5 | 5 | 16 (2) |
| 6b | stores, display, start | 21 | 21 | 11 (4) |
| 6c8 | utils, routes.ts, i18n, voice; lib/dev, routes/dev, src/test (area 8, added by this run) | 75 | 75 | 9 (1) |
| 7 | global CSS, tokens, cross-cutting style patterns | 7 | 7 | 19 (0) |
| sum | `lib/views/onboarding/screens.css` is in the lists of 5 and 7 | 502 (501 distinct) | 462 (461 distinct) | 314 (62) |

A finding against the area list of the skill, not against the client (it goes to the skill's author with the result of this run): several directories are in no area. Placed by this run because no area of `references/web-code.md` names them: `lib/assets/mascot` (41 files, to 2b), `src/styles/layers.ts` and `deprecatedTokenNames.js` (to 7), `lib/dev` (6), `routes/dev/components/+page.svelte`, `src/setupTests.ts`, `src/vite-env.d.ts` and `src/test/**` (45 files; an "area 8" read with 6c). The reader of 6c8 confirmed that `lib/dev`, `routes/dev` and `src/test` do not reach a production build (plugin `devRouteExclusion`, `scripts/check-build-output.mjs`, `import.meta.env.DEV`); 152 `dev.*` catalogue keys do.

From 314 raw findings to 291: 1 dropped by the second look, 1 dropped by the main run (the selected node of the flow rail draws the focus ring: built to the decision OP-7a of the operator of 2026-12-13, the newer design sentence is planned work of plans C/D of ui-improvements-3, so it is no finding against the code), 22 merged into another finding of the same defect (named in its `Merged in` lines), 1 added from the legacy scan. Not merged: the token and key patterns that one reader filed per file group and the reader of area 7 counted across all files (weights, sizes, fallbacks, brand colour, tags, the local visually-hidden helper); the per-area finding names the places for the plan of its cluster, the C10 finding carries the count. A plan that takes one closes the matching part of the other.

Second look: all 62 major claims went to ten fresh sub-agents that got the claim, the place and the evidence, without the reasoning of the reader. 52 reproduced, 9 lowered to minor (the reason is in the finding; two of the nine are merged into another finding, one was then dropped by the main run), 0 raised, 1 dropped (the claim about `ScreenActs` rested on a Svelte behaviour that the installed 5.57.2 does not have). One claimed as a candidate blocker (the designer's caret) was reproduced as major with a corrected mechanism. After the pre-filing read the main run lowered three reproduced majors to minor for one severity per pattern (a filled danger button in a plain dialog, results that are not status messages in three dialogs, the mislabelled button for earlier turns); each says so in its `Second look` line. So 49 majors stand. Two second-look readers read the Svelte library source outside the pinned tree (the same locked version in a sibling worktree and in the `node_modules` of the main checkout, read only).

Legacy scan (`scripts/legacy-scan.sh`): 38 guides, 52 rules, 301 files scanned (of the 348 production files that are not pictures: 501 less 113 `.svg` and 40 `.webp`; the scanner leaves out files by its own rule for documents and tests and does not name the 47), 8 matches, 5 kept (one polish finding, the last id), 3 dropped: `CredentialEntry.svelte:103` autofill (a credential of an external service), `app.html:35` dark-mode toggle (the settled theme decision), `client.ts:5599` abort with a timer (already combined through `AbortSignal.any`).

## Findings

#### blocker: 0

#### major: 49

### WC-001 · major · Opening a plan from its epic replaces the history entry, so Back skips the epic
cluster C1

### WC-002 · major · `[` and `]` cannot fire on keyboards that type them with Option or AltGr
cluster C1

### WC-003 · major · The second arrival of a decision or a report is not announced in the live region
cluster C1

### WC-004 · major · A moment of an earlier year is shown without its year
cluster C1

### WC-005 · major · Opening a start replaces the history entry of the view it was opened from
cluster C1

### WC-006 · major · A malformed pairing fragment leaves the app on the spinner for good
cluster C1

### WC-007 · major · The act bar of a plan or an epic is read once and never again while the page stays open
cluster C2

### WC-008 · major · A failed read of the acts leaves "…" standing, with no way to try again
cluster C2

### WC-009 · major · The work list column draws plan states with other dots than the design and the overview
cluster C2

### WC-010 · major · The work list column never refreshes its rows
cluster C2

### WC-011 · major · The common-files dialog sends an empty or negative number with Save enabled, and the control dialogs draw raw inputs whose hints are not tied to them
cluster C2

### WC-012 · major · A failed read of a task's activity is shown as "No activity entries yet."
cluster C2

### WC-013 · major · Token breakdown: a failed read says "not reported yet", and the answer is not bound to the plan it was asked for
cluster C2

### WC-014 · major · Adopt sends the field's current text, not the pull request that was observed and accepted
cluster C3

### WC-015 · major · The decomposition page listens for two event names the runtime cannot send
cluster C3

### WC-016 · major · The decomposition's read-back changes to another plan when another _Edit_ is pressed
cluster C3

### WC-017 · major · Ended work: the pagination disappears when the filter matches nothing on the page
cluster C3

### WC-018 · major · By epic: the filter's count says "No matches" while plans without an epic are listed
cluster C3

### WC-019 · major · The epic's plan rows never show the staged plan's detail or the files in common, yet the filter matches on them
cluster C3

### WC-020 · major · After the decomposition is agreed the line always says the manual case and names the epic as "the plans"
cluster C3

### WC-021 · major · Confirming own words and "none fits" can be sent twice, and the own answer is then told as answered elsewhere
cluster C4

### WC-022 · major · The network listener modal says "closed" when the state was not read
cluster C5

### WC-023 · major · The cleanup states a next check, a reminder date and a number of days that are literals of the source
cluster C5

### WC-024 · major · Focus falls to the page when the cleanup preview opens or closes and when a decision is left
cluster C5

### WC-025 · major · An item of the cleanup does not open as the design says: no column, no address, three facts
cluster C5

### WC-026 · major · A failed read of the machine settings is shown as "No aspect is recorded yet", with no retry
cluster C5, old id WR2-021

### WC-027 · major · Withdrawing a remembered consent runs on one click, without the agreed "Keep it / Withdraw" step
cluster C5

### WC-028 · major · After "Withdraw the upgrade" the System view offers no runtime act until it is left
cluster C5

### WC-029 · major · The runtime card says "newer version not checked" whenever no newer version is known, also right after a check
cluster C5

### WC-030 · major · A snapshot read that fails while figures are shown is silent, and the old figures stand under the new window or project
cluster C5

### WC-031 · major · Snapshot reads carry no order: an older read can overwrite a newer one
cluster C5

### WC-032 · major · A pairing that fails for any reason but offline or unauthorised says the code is used up, also in a browser without site data, which is refused before the code is sent
cluster C5

### WC-033 · major · A done step's button is named "Show step 2" while it shows "Harnesses"
cluster C6

### WC-034 · major · Onboarding chat: the question is cleared before it is sent, and a failure is only written outside the dialog
cluster C6

### WC-035 · major · The Ready state offers one act where the design gives three
cluster C6

### WC-036 · major · `harness.choose` offers `add` and the screen does not draw it: the design's *Advanced* is missing
cluster C6, old id WR2-014

### WC-037 · major · `harness.add` is drawn read-only: no field of the designed form exists
cluster C6, old id WR2-016

### WC-038 · major · The first keystroke in a unit's text displaces the caret by the length the stamp adds to or takes from the frontmatter
cluster C7

### WC-039 · major · An opened unit shows no structure until the text is edited or Validate is pressed
cluster C7

### WC-040 · major · After a placing conflict the "new difference" and the next digest come from the units the client already holds
cluster C7

### WC-041 · major · The placing confirmation states which projects get the unit and how many keep their own copy without knowing either
cluster C7

### WC-042 · major · One generation counter serves the page's re-read, the ended-work read and the settings write, so a refresh event drops their answers
cluster C7

### WC-043 · major · Every refresh event replaces the project page's work tab with a skeleton
cluster C7

### WC-044 · major · Saving one setup value, or keeping the other client's value, discards what was typed into the other values
cluster C7

### WC-045 · major · The ended work can be paged older but never newer again
cluster C7

### WC-046 · major · A refused unenrolment shows one sentence in the same confirmation instead of the designed dialogue
cluster C7

### WC-047 · major · An edit of the frontmatter deletes indented lines below a scalar field
cluster C7

### WC-048 · major · A streaming reply loses the focus and the selection inside it on every delta, because its lists are keyed by token objects
cluster C8

### WC-049 · major · A task or file chip of a chat that is not a plan's chat links to an address the app does not know
cluster C8

#### minor: 205

### WC-050 · minor · `/settings/browser` has no route file, so the old address the design promises to replace renders the framework's error page
cluster C1

### WC-051 · minor · No page of its own for an address that leads nowhere
cluster C1

### WC-052 · minor · The command palette's Tab trap lives on the panel only, so a click on the backdrop lets Tab walk the page behind it
cluster C1

### WC-053 · minor · Enter in the find field opens the selected match during an input-method composition
cluster C1

### WC-054 · minor · "Nothing matches" in the find panel is not a status message
cluster C1

### WC-055 · minor · `WizardPage` moves the focus where its two sibling templates deliberately do not, and has no fallback when the chat hides
cluster C1

### WC-056 · minor · A plan's title is marked as an identifier in its own breadcrumb, and a scoped lens shows the project's id
cluster C1

### WC-057 · minor · Up can name and link the project of the epic left behind
cluster C1

### WC-058 · minor · State written inside effects, and one `$state` that nothing reads reactively
cluster C1

### WC-059 · minor · Two lists keyed by their index
cluster C1

### WC-060 · minor · Production behaviour finds its elements by test ids
cluster C1

### WC-061 · minor · Literal values beside the tokens that exist for them
cluster C1

### WC-062 · minor · `ObjectPage` draws a pill around the id slot
cluster C1

### WC-063 · minor · The drain banner is one `status` region that holds its buttons and an `alert`
cluster C1

### WC-064 · minor · A cold open of `/entries/{id}` mounts StartView twice and reads the entry twice
cluster C1

### WC-065 · minor · An act id is put into the path unencoded
cluster C1

### WC-066 · minor · Every `409` is handed back as the answer, whatever its body, and other refusals lose their status and body
cluster C1

### WC-067 · minor · A successful answer without a body is reported as `network_offline`
cluster C1

### WC-068 · minor · A failed answer drops its mark also when the outcome is unknown
cluster C1

### WC-069 · minor · The shared stream's handle stays set after the stream stopped itself
cluster C1

### WC-070 · minor · A refused stream is retried like a dropped one, without end for an entry
cluster C1

### WC-071 · minor · The texts for an unreadable answer cannot be reached, and a daemon code is reused for another meaning
cluster C1

### WC-072 · minor · Wire shapes of fixtures and of the mock are part of the production reader
cluster C1

### WC-073 · minor · Thirteen public methods and three types have no production caller
cluster C1

### WC-074 · minor · A test helper with the mock's seven scenarios lives among the production files
cluster C1

### WC-075 · minor · Byte sizes ignore the interface language
cluster C1

### WC-076 · minor · Exports nobody calls
cluster C1

### WC-077 · minor · The settings tab `kit` of the design is unknown to the address model
cluster C1

### WC-078 · minor · `formatAddress` writes the onboarding step, `parseAddress` never reads it
cluster C1

### WC-079 · minor · The route `entry` carries the tab title of a start
cluster C1

### WC-080 · minor · Three address writers that no caller uses stay as a compatibility path
cluster C1

### WC-081 · minor · The development page's texts ship in the product's catalogue
cluster C1

### WC-082 · minor · Empty terms in the hold's list of facts
cluster C2

### WC-083 · minor · OutlineTree's ARIA departs from its specification
cluster C2

### WC-084 · minor · Intent sections draw a heading over an empty list
cluster C2

### WC-085 · minor · The default address of a decided question is the old one
cluster C2

### WC-086 · minor · A criterion link of the outline is a hand-built plan address that drops the lens's keys
cluster C2

### WC-087 · minor · Rows that are controls have no 44 px target on the phone
cluster C2

### WC-088 · minor · State and brand colours used outside their one meaning
cluster C2

### WC-089 · minor · The settings dialogue shows "…" where it has no record
cluster C2

### WC-090 · minor · A failed read hands the exception's message to `ErrorState` as its code
cluster C2

### WC-091 · minor · State reset and state sync done in effects
cluster C2

### WC-092 · minor · Focus return looks up controls by test id across the whole document
cluster C2

### WC-093 · minor · Row links are built by hand
cluster C2

### WC-094 · minor · Untrusted titles and task labels reach text sinks without `stripControlSequences`
cluster C2

### WC-095 · minor · The route pane's widths differ from the design's
cluster C2

### WC-096 · minor · Lists without a key, and the activity feed keyed by position
cluster C2

### WC-097 · minor · Behaviour hangs on `data-testid` and on other components' private class names
cluster C2

### WC-098 · minor · A queued revision "after task" without a task id prints an open sentence
cluster C2

### WC-099 · minor · Tab panels and regions: names not tied to their tab, a name used twice, a control pointing at an absent element
cluster C2

### WC-100 · minor · Font weights and one colour pair bypass the tokens; physical borders beside logical ones
cluster C2

### WC-101 · minor · The label of an act the table does not know fits only plans and epics
cluster C2

### WC-102 · minor · Results and errors that appear after an act are not announced
cluster C3

### WC-103 · minor · Values that bypass the tokens
cluster C3

### WC-104 · minor · Lists keyed by index or not keyed
cluster C3

### WC-105 · minor · State is synchronised inside effects
cluster C3

### WC-106 · minor · A failed preview of the local changes has no way to read again
cluster C3

### WC-107 · minor · A refused epic mark is named "!"
cluster C3

### WC-108 · minor · The pull request panel shows a raw timestamp, sends a fixed bypass reason and names a class with no rule
cluster C3

### WC-109 · minor · The accept form labels its reason field with the flagged warning, also for an unscreened source
cluster C3

### WC-110 · minor · Two instruction panels of the start's decomposition share one text
cluster C3

### WC-111 · minor · The decomposition page sits on no page template
cluster C3

### WC-112 · minor · An epic without workstreams says "Nothing matches the filter." with no filter on screen
cluster C3, old id WR2-095 (VA-11)

### WC-113 · minor · A workstream opened by the filter still says it is folded
cluster C3

### WC-114 · minor · By plan: the epic a plan belongs to is text, not a link
cluster C3

### WC-115 · minor · By plan says "No active work in this project." while epics are active
cluster C3

### WC-116 · minor · A background refresh of Ended work can drop a page click and blanks the rows on failure
cluster C3

### WC-117 · minor · `ended` and `resource.state` decide the same thing differently
cluster C3

### WC-118 · minor · The review chat's answers are not checked against the epic on screen; a failed process re-read is silent
cluster C3

### WC-119 · minor · `<main>` nested inside the shell's `<main>`
cluster C3

### WC-120 · minor · Lists drawn as `div`s, an `aria-label` on a roleless `div`, headings out of order
cluster C3

### WC-121 · minor · Row click is built a second time around `RowLink`, and the row's `href` is not the address the click writes
cluster C3

### WC-122 · minor · The ended-work table has no phone form
cluster C3

### WC-123 · minor · Values that bypass the tokens, and brand colour on a pull request
cluster C3

### WC-124 · minor · A chip built by hand beside `Chip`
cluster C3

### WC-125 · minor · Unkeyed `{#each}` over served lists
cluster C3

### WC-126 · minor · State written inside effects where a derived value or the handler would do
cluster C3

### WC-127 · minor · Every parameter of an unavailable recipe is printed as "cannot run", the available ones too
cluster C3

### WC-128 · minor · Enter in the issue or pull-request field submits while the submit button is disabled
cluster C3

### WC-129 · minor · State of the previous entry survives an entry change in place
cluster C3

### WC-130 · minor · Lessons and local changes are drawn by hand beside `LessonPicker` and `LocalChangesDiffPreview`, and two panels cannot be closed
cluster C3

### WC-131 · minor · Act failures of the start are not announced
cluster C3

### WC-132 · minor · A dependent part shows the wire value of the earlier answer
cluster C4

### WC-133 · minor · Every reload of the decisions replaces the list by the skeleton
cluster C4

### WC-134 · minor · The chat effect subscribes inside tracked reads and writes the state it reads
cluster C4

### WC-135 · minor · The completion report draws a second path in its body
cluster C4

### WC-136 · minor · Values that bypass the tokens
cluster C4

### WC-137 · minor · More than one primary act can stand on the decisions page
cluster C4

### WC-138 · minor · `localStorage` is written without a guard, and the DOM is found by test ids
cluster C4

### WC-139 · minor · The reason a report of the address did not open is never taken away
cluster C4

### WC-140 · minor · A reload of the list drops the older reports that were shown
cluster C4

### WC-141 · minor · "Mark all shown read" stays active when the filter shows nothing
cluster C4

### WC-142 · minor · A failed "mark read" after opening a report's plan, epic or project is never shown
cluster C4

### WC-143 · minor · A departure this client caused is announced as "resolved in another client", and a page-1 re-read after "Show more" names a wrong item
cluster C4

### WC-144 · minor · The shell and the entry pages still draw the frame from before the agreed design: theme and language in the rail and on the pairing, revoked, listener-off and onboarding pages
cluster C5

### WC-145 · minor · `CredentialEntry` removes the focus ring from the field it focuses, announces no success, and colours its notice with the brand
cluster C5

### WC-146 · minor · A filled danger button stands in a plain Dialog
cluster C5

### WC-147 · minor · The error after a failed turn-off is the label of the act
cluster C5

### WC-148 · minor · The cleanup's _Delete_ is a visible primary button, the kept items are a tab, and _Release all_ asks nothing
cluster C5

### WC-149 · minor · The cleanup does not follow the cleanup's own events
cluster C5

### WC-150 · minor · Lists without a key, and one keyed by a text that can repeat
cluster C5

### WC-151 · minor · `||` where zero is a value, and a failed read told as "nothing kept"
cluster C5

### WC-152 · minor · A stale failure stays beside a success, and the acts stay live after the decision
cluster C5

### WC-153 · minor · Hand-made cards, notices, tags and a table beside the components that exist
cluster C5

### WC-154 · minor · Pairing: the focus is lost when a pairing attempt fails
cluster C5

### WC-155 · minor · Listener-off: the button is labelled with a state and turns busy on every timer retry
cluster C5

### WC-156 · minor · Revoking this browser writes its own revocation record, without the moment, so the page can show the unknown-reason line
cluster C5

### WC-157 · minor · Results of acts in the settings are inserted as plain paragraphs, not as status messages
cluster C5

### WC-158 · minor · The page's error and notice line outlives a change of tab
cluster C5

### WC-159 · minor · Renaming a device has no Enter, no Escape, takes no focus and gives none back
cluster C5

### WC-160 · minor · Five lists of the settings are not keyed
cluster C5

### WC-161 · minor · The section act of the devices keeps the language it was first drawn in
cluster C5

### WC-162 · minor · Save, withdraw and "turn the listener off" can be sent twice
cluster C5

### WC-163 · minor · On the phone the devices table hides two columns instead of becoming rows of labelled pairs
cluster C5

### WC-164 · minor · Values that bypass the tokens, and one weight outside the type scale
cluster C5

### WC-165 · minor · The Copy button of the stopped page does nothing over plain HTTP and never reports a failure
cluster C5

### WC-166 · minor · The stopped page promises to connect again by itself, but SystemView has no retry and its button is labelled "Reconnecting …"
cluster C5

### WC-167 · minor · Whole panels with headings and buttons are live regions
cluster C5

### WC-168 · minor · Words and figures of the System view that bypass the catalogue and the locale
cluster C5

### WC-169 · minor · Font weights and sizes that bypass the tokens; physical properties; viewport queries on parts
cluster C5

### WC-170 · minor · SystemView draws cards, notices and a key-value list of its own, and a filled danger button outside ConfirmDialog
cluster C5

### WC-171 · minor · The reload after an upgrade does not release itself when the text is sent or its field goes away
cluster C5

### WC-172 · minor · "Default" on an unticked harness is a button that does nothing, and the line that names the new default is missing
cluster C6

### WC-173 · minor · Add and Record are disabled without their reason
cluster C6

### WC-174 · minor · The step bar has seven steps; the design has eight, with ② Ecosystems
cluster C6

### WC-175 · minor · Touch targets of the step bar below 2.75rem on the phone
cluster C6

### WC-176 · minor · `ProjectOnboardingView` reads its props once: a changed `projectId`/`onboardingId` loads nothing
cluster C6

### WC-177 · minor · Checkout, identity and chat fields stand in no `<form>`: Enter does nothing
cluster C6

### WC-178 · minor · Step links: every link id becomes a button, with the raw id as a fallback label
cluster C6

### WC-179 · minor · Measuring by window `resize` and an observer rebuilt on every plan refresh
cluster C6

### WC-180 · minor · The speech form names an empty required field only after the click, and checks while typing after it
cluster C6

### WC-181 · minor · A primary act falls back to "the last link", whatever that link is
cluster C6

### WC-182 · minor · Focus after *Change* is found through a selector built from the role's id and a test id
cluster C6

### WC-183 · minor · The two disclosures of a role row carry no or the wrong state
cluster C6

### WC-184 · minor · State is reconciled inside an effect that writes what it reads
cluster C6

### WC-185 · minor · Lists without a key, and one keyed by index
cluster C6

### WC-186 · minor · The form module, the guard and one handler have no caller outside the dev fixtures
cluster C6

### WC-187 · minor · `controlForKey` searches the whole document for the first element with the key
cluster C6

### WC-188 · minor · Enter-to-submit is rebuilt beside the form's own implicit submission
cluster C6

### WC-189 · minor · The confirm screen prints the default harness as its wire id
cluster C6

### WC-190 · minor · An English word and a raw catalogue key can reach the screen
cluster C6

### WC-191 · minor · Weights outside the scale and raw values beside the tokens
cluster C6

### WC-192 · minor · The `beforeunload` listener is attached in an effect
cluster C6

### WC-193 · minor · Lists without a key or keyed by index
cluster C7

### WC-194 · minor · A group toggle of the block palette does nothing while a search is active, and ArrowLeft then closes the group for later
cluster C7

### WC-195 · minor · `O` opens nothing in the process designer's rail
cluster C7

### WC-196 · minor · Inserting a block as the first change does not stamp the frontmatter or drop the signature
cluster C7

### WC-197 · minor · The landing lines name the wrong file for a recipe and an empty commit
cluster C7

### WC-198 · minor · The release confirmation leaves out designed lines, its disabled act gives no reason, and the landing wait is not built
cluster C7

### WC-199 · minor · A project being added carries two visible buttons and no row menu
cluster C7

### WC-200 · minor · "most used" changes no order, and the filter and the sort are not remembered
cluster C7

### WC-201 · minor · A released project's disabled "Add a plan" says it is not ready because of its setup
cluster C7

### WC-202 · minor · Reordering favourites says nothing and does not keep the focus
cluster C7

### WC-203 · minor · The project page's tabs have no tab panels, and the tablist is named like its first tab
cluster C7

### WC-204 · minor · Results the operator waits for are not status messages, or their region is created together with its text
cluster C7

### WC-205 · minor · State is mirrored through effects where a derived value or a plain variable is meant
cluster C7

### WC-206 · minor · API payloads that are only reassigned are deeply reactive state
cluster C7

### WC-207 · minor · Lists without a key, window listeners in `onMount`, and two event syntaxes on one component
cluster C7

### WC-208 · minor · Field, empty-state and alert looks are rebuilt beside the components, one through an unscoped global class
cluster C7

### WC-209 · minor · Values that bypass a token, a focus ring of another build, and viewport queries for parts of a column
cluster C7

### WC-210 · minor · The button that loads earlier turns is labelled "Show it"
cluster C8

### WC-211 · minor · The `#` reference list claims `listbox`/`option` but has none of their keys
cluster C8

### WC-212 · minor · `Chat` keeps each store snapshot in deep `$state`
cluster C8

### WC-213 · minor · Effects that only set state
cluster C8

### WC-214 · minor · Values that bypass the tokens
cluster C8

### WC-215 · minor · Words that do not come from the catalogue
cluster C8

### WC-216 · minor · Scroll areas of a reply's code block and table are no keyboard stop
cluster C8

### WC-217 · minor · Escape hides the chat without checking for an open composition
cluster C8

### WC-218 · minor · An applied snapshot drops the older pages of a chat already loaded
cluster C8

### WC-219 · minor · `loadOlder` repeats `fetchOlderPage` with a different end rule
cluster C8

### WC-220 · minor · A second chat pipeline (`ChatPanel`, polling client methods) still serves a second chat on screen
cluster C8

### WC-221 · minor · The Dialog is a hand-built `div role="dialog"`, not the native `<dialog>` the design decides
cluster C9

### WC-222 · minor · Feature composites write raw inputs where the vocabulary has the field
cluster C9

### WC-223 · minor · The file picker can show the listing of the directory left behind
cluster C9

### WC-224 · minor · The file picker draws two brand-filled buttons, and its root choice is two `Button`s
cluster C9

### WC-225 · minor · Two clipboard implementations, and the copy acts confirm differently
cluster C9

### WC-226 · minor · A glyph literal is the label of a control; the filter's clear button has no phone target
cluster C9

### WC-227 · minor · `MASCOT_POSES` is a closed set of six; the design's set is eight
cluster C9

### WC-228 · minor · `ErrorState` has no `whole`
cluster C9

### WC-229 · minor · Six UI icons are delivered and named by no view
cluster C9

### WC-230 · minor · Two radio groups without a programmatic name
cluster C9

### WC-231 · minor · Failed reads of the marks around the fields vanish
cluster C9

### WC-232 · minor · Lists keyed by index, not keyed, or keyed by a value of the record that may repeat
cluster C9

### WC-233 · minor · Two components and one export have no production caller
cluster C9

### WC-234 · minor · Marker puts the option's label into `title`
cluster C9

### WC-235 · minor · NumberField keeps derived state in two effects
cluster C9

### WC-236 · minor · `Toast` has no production caller and lacks the agreed pause
cluster C9

### WC-237 · minor · `Toggle` always shows its label as the tooltip, and an authored advisory can never show
cluster C9

### WC-238 · minor · `SegmentedControl` throws from a reactive statement
cluster C9

### WC-239 · minor · Literal weights and sizes where tokens exist
cluster C10

### WC-240 · minor · Utility classes in markup that no stylesheet defines
cluster C10

### WC-241 · minor · The global onboarding sheet's unprefixed classes leak into other views
cluster C10

### WC-242 · minor · The project onboarding sets its own page width and rebuilds the wizard frame
cluster C10

### WC-243 · minor · Brand colour spent on links, notices, tags and marks
cluster C10

### WC-244 · minor · Layout inside column parts switches on the viewport
cluster C10

### WC-245 · minor · Focusable elements without the design's focus ring
cluster C10

### WC-246 · minor · Disabled is drawn three ways for button-like controls
cluster C10

### WC-247 · minor · Font weights bypass the weight tokens, and 700 is outside the scale
cluster C10

### WC-248 · minor · Literal type sizes and radii, and var() fallbacks that disagree with the token
cluster C10

### WC-249 · minor · Control frames that bypass the control tokens
cluster C10

### WC-250 · minor · Nine time tokens of the design's token contract are not in tokens.css
cluster C10

### WC-251 · minor · Tokens defined and never used
cluster C10

### WC-252 · minor · `scrollbar-width: none` without a fallback, below the browser target
cluster C10

### WC-253 · minor · A spinner rebuilt in the reports view beside `Button` loading
cluster C10

### WC-254 · minor · Tags drawn by classes outside the tag family
cluster C10

#### polish: 37

### WC-255 · polish · `epics/[id]/decomposition` parses the path by hand and can throw on a malformed escape
cluster C1

### WC-256 · polish · Small leftovers
cluster C1

### WC-257 · polish · A pending `g` survives a key another scope takes
cluster C1

### WC-258 · polish · A shortcut to a natively disabled control cannot move the focus there
cluster C1

### WC-259 · polish · The SSE parser joins `data:` lines without the line feed and trims more than one space
cluster C1

### WC-260 · polish · A listener's exception is swallowed without a trace
cluster C1

### WC-261 · polish · The settings-tab branch of `applyRoute` can never change anything
cluster C1

### WC-262 · polish · `ChatFixture` derives its state in an effect
cluster C1

### WC-263 · polish · Small deviations in development and test support
cluster C1

### WC-264 · polish · Comments that say something the code does not do
cluster C1

### WC-265 · polish · An unknown hold act shows its raw id; `show_pr` without a URL reads "#0"
cluster C2

### WC-266 · polish · Dead and doubled style and markup
cluster C2

### WC-267 · polish · Addresses and small texts written by hand
cluster C2

### WC-268 · polish · Physical properties beside logical ones
cluster C3

### WC-269 · polish · Unkeyed and index-keyed lists
cluster C3

### WC-270 · polish · Small markup details
cluster C3

### WC-271 · polish · A button inside `role="status"`, and a status inside a status
cluster C3

### WC-272 · polish · Literals on screen that are not catalogue texts
cluster C3

### WC-273 · polish · Small things in markup and words
cluster C4

### WC-274 · polish · A global, unscoped rule for the rename field inside a view
cluster C5

### WC-275 · polish · Small leftovers
cluster C5

### WC-276 · polish · Leftovers in the start and pairing path of `runtime.ts`
cluster C5

### WC-277 · polish · Onboarding reaches into the DOM by selector, and takes `100vh` inside the frame
cluster C6

### WC-278 · polish · The list role is restored in one list of the area only
cluster C6

### WC-279 · polish · Dead rule, an old property value, a stale comment, an unused id
cluster C6

### WC-280 · polish · Small markup points
cluster C7

### WC-281 · polish · The designer's first read has no loading or failure state of its own
cluster C7

### WC-282 · polish · Leftovers
cluster C8

### WC-283 · polish · Smaller deviations, one line each
cluster C8

### WC-284 · polish · Two generators of the client turn id, one without the fallback the other documents
cluster C8

### WC-285 · polish · Literal font weights and wrong token fallbacks
cluster C9

### WC-286 · polish · RadioGroup rebuilds the arrow keys of native radios
cluster C9

### WC-287 · polish · Small defects in ModelsChoice, ProposalCard, PairingQr, NavLink, PlanSettingsModal and NumberField
cluster C9

### WC-288 · polish · Dead rules in the global sheets
cluster C10

### WC-289 · polish · The visually-hidden helper and `.mono` are redefined locally
cluster C10

### WC-290 · polish · `--view-band-block-size` assumes a 4rem top bar that has no fixed height
cluster C10

### WC-291 · polish · Five places copy an array only to sort, reverse or search it from the end
cluster none

## For the other kind

140 lines of the readers, per area, are in `for-the-other-kind.md`. The ones a visual run should take first:

- `/plans/{id}` and `/epics/{id}` at 1024 px and wider while a plan changes state: the act bar and the list column keep the first answer; the dot of a plan that waits for the operator is neutral and that of a paused one is the attention colour.
- `/plans/{id}/tasks/{task}` with a failing activity read: "No activity entries yet."; `/settings` with a failing first read: "No aspect is recorded yet" on four tabs.
- `/system` after *Withdraw the upgrade*: no runtime act until the view is left; after *Check now* with nothing newer: "Update check completed." above "newer version not checked".
- `/system/cleanup` in German: "Die nächste Prüfung ist tomorrow 03:00."; *Open* on an item: three facts in place of the plan, no address.
- `/designer`: open a unit, type in the middle of the body: the caret jumps by the length of the stamped line; the structure pane shows a dash until the first edit.
- `/projects/{id}?tab=setup`: type into two rows, save one: the other draft is gone. Tab Work while any project event arrives: the list blinks to a skeleton.
- Back after opening a plan from its epic, a start from the overview: the page before the epic or the overview comes, not the page left.
- A German Mac keyboard on Decisions, Reports, Inbox, Projects: `[` and `]` do nothing.
- `/onboarding` from step 2 on with a screen reader or voice control: done steps are named "Show step 2"; state `harness.choose`: no way to add a harness; `harness.add`: no field.
- Texts classed `text-muted`, `text-xs`, `text-sm` on `/system`, `/plans/{id}`, `/projects/{id}`, a report: they render in the inherited colour and size (69 places).
- A report's breakdown table in a narrow object column at a wide window, and `WorkListColumn` with the chat column open: both switch by the viewport, not by their column.
- A moment of an earlier year in a details line or a day header (a consent of last year in Settings): day and month without the year.

## Baseline

None: the call gave `baseline=none`, and this is the first run of the `WC-` series, so the ids run from `WC-001`. The older reports of the web client (the `UA-` report of the old skill directly in `.plan/temp/ui-audit/`, the `WR2-` findings in `.plan/archived-orchestrators/ui-improvements-2/reviews/02-second-ui-review/findings.md`) were **not** reconciled id by id. Where a second-look reader met an old id on its own, it is named in the finding's `Old id` line: WR2-021 (failed settings read told as empty), WR2-014 and WR2-016 (the harness add screens), WR2-095 (the epic's empty workstreams text). They are still open at the pin. The next `WC-` run owes the reconciling of the rest.

## Looked at and fine

225 lines, per area, are in `looked-at-and-fine.md`. The ones that close a whole question:

- No `innerHTML`, `outerHTML`, `insertAdjacentHTML` or `{@html}` in production source; chat markdown is rendered from tokens into text nodes.
- ES modules only; no CommonJS; `svelte/store` is the state model, no rune class holds state.
- No `!important`, no `light-dark()`, no `color-mix()`, no colour function outside `tokens.css`; two hex literals, both in `PairingQr` with a described lint exception.
- Every `z-index` names a layer token; `layers.ts` equals `tokens.css`. Every transition takes the duration and easing tokens; every animation has its reduced-motion handling.
- `tokens.css`: `:root` equals the light block and the system-dark block equals the dark block; no deprecated token name is in use.
- The focus ring token is the settled form and accompanies a transparent outline in 36 rules (the exceptions are findings).
- CSS features against the browser target: `:has()`, `@container`, `image-set()`, `accent-color`, `overflow: clip` are widely available; none of `@property`, `@starting-style`, `@scope`, anchor positioning, `field-sizing`.
- `lib/dev`, `routes/dev` and `src/test` are kept out of the production build by a plugin and a build check.
- The native `<dialog>` question: `Dialog` is a hand-built `role="dialog"` (a minor finding, no visible effect); focus trap, Escape and focus return are implemented and tested.
- `vite.config.ts` sets no `build.target`; Vite 8 defaults to the Baseline widely available level the design names.

## Questions for the operator

The readers raised 79 questions. The form allows ten; these are the ten that change the most. The other 69 are kept in `questions-all.md` for the plans that touch their files and are not put to the operator by this report.

1. Legacy component syntax. About 40 components and 14 views are still `export let` / `$:` / `on:` / `<slot>`, several mixed with runes in one file. The settled table names only "snippets and attachments" as a planned migration. (1) The same decision covers runes mode per component, no finding per file; (2) a finding per file from now on. Recommendation: (1), written into the settled table, with `Button` and `Dialog` first and `StartView` (2,142 lines of `$:` chains, the source of one stale-state finding) as its own work package. Six readers asked this independently.
2. Running work on `TriagePage`. `OverviewView` and `EpicView` draw their own columns, while the design maps a lens to `TriagePage` and no text calls them "still drawn by hand". (1) A finding against the template rule (the largest change in the views); (2) an acknowledged remainder written into the design. Recommendation: decide before plans are cut from C3; (2) unless the pinned-row wording of `navigation.adoc:49` is to change.
3. Who owns the stopped-runtime page? It exists only inside `SystemView`; the layout covers every other route with the offline page. `system.adoc:255` says the web app shows it "in place of the view it showed". (1) One page for both states, owned by the frame, with the retry loop `UnreachableView` has; (2) keep two. Recommendation: (1).
4. A browser without site data. `entry.adoc:104-105` reads as if pairing works there; `client.ts:3560-3565` refuses it on purpose and the page then says the code is used up. (1) Pair for the visit, secret in memory; (2) keep the refusal with its own text; (3) change the design row. Recommendation: (2), the smallest change that ends the false sentence.
5. The cleanup's *Delete* and width. `cleanup.adoc:123` sketches a visible button, `view-layouts.adoc:95` makes it an overflow entry in danger text, and the code has a visible primary button; `view-layouts.adoc:97` says 1000 px, the template rule says 1440. (1) Overflow entry and the template's width; (2) the sketch. Recommendation: (1), `README.adoc:392` states it for every danger act.
6. A table on a phone. `README.adoc:273` says it becomes a list of labelled rows, `components.adoc:489` specifies `DataTable` as a scroll area at every width, and the code follows the latter (the devices table hides two columns). (1) The scroll area is the phone form and the README line goes; (2) `DataTable` gets a list form. Recommendation: (1), the component text is newer and more specific.
7. Double wire spellings in `client.ts` (`state`/`lifecycle_state`, `project`/`project_id`, three shapes of the reports answer, `heap_*`/`memory_*`). Do they fall under "no backward-compatibility shims"? (1) Align the mock and the fixtures with the contract and drop the second spelling; (2) keep them as tolerance until the daemon's contract is confirmed. Recommendation: (1) wherever the comment itself names tests or the mock as the only writer.
8. The one form shape has no production user. `createForm` and `UnsavedChangesGuard` exist with tests and a dev fixture; the real forms hold their own state and none guards leaving. (1) Move the forms that hold typed text onto the module; (2) keep it as the target and list the exempt forms; (3) remove it. Recommendation: (1), `components-fields.adoc:115` asks every form to guard its leaving.
9. Reference chips outside a plan's chat. A task or file has an address only below its plan, and `TurnRef` allows a subject only on `act`. (1) The runtime always sends the subject for task and file references and a chip without one is plain text; (2) the client resolves the plan from the decision's scope. Recommendation: (1), and the `/plans?open=task:` fallback goes with its test.
10. How does "disabled" look? The design gives a disabled control its reason and says nothing about its look; the code has token colours for `Button` and the fields and three opacities elsewhere. (1) Token colours everywhere; (2) one opacity; (3) leave it. Recommendation: (1), opacity also dims the icon and the badge inside and changes the contrast per theme.

## Clusters

The rule of the epic (`ui-improvements-3/epic.md`): at most ten plans a client, at most 90 changed files a pull request, findings joined by the files they change, cross-cutting work alone or last. `Files` counts the production files the evidence of the cluster names plus their test files, estimated.

The clusters follow the views and file groups, and they are not disjoint by file: the large shared files are named by several clusters (`client.ts` by C1, C2, C5, C7 and C8, `runtime.ts` by C1, C4, C5 and C6, `PlanView.svelte` by C2 and C6), because a finding sits with the view whose behaviour it repairs. Two plans that touch the same shared file must not run at the same time; C1 holds most of the changes to the two shared files and is best run first. C10 runs last. If its weight sweep (55 files) does not fit into 90 files with the rest, the sweep is the part to leave out of the plan and take with the next change of each file, not an eleventh plan.

### C1 · Shell, navigation, addresses, page templates, the API client and the stores
- Findings: WC-001, WC-002, WC-003, WC-004, WC-005, WC-006, WC-050, WC-051, WC-052, WC-053, WC-054, WC-055, WC-056, WC-057, WC-058, WC-059, WC-060, WC-061, WC-062, WC-063, WC-064, WC-065, WC-066, WC-067, WC-068, WC-069, WC-070, WC-071, WC-072, WC-073, WC-074, WC-075, WC-076, WC-077, WC-078, WC-079, WC-080, WC-081, WC-255, WC-256, WC-257, WC-258, WC-259, WC-260, WC-261, WC-262, WC-263, WC-264
- Files: ~69
- Severities: 6 major, 32 minor, 10 polish; 43 production files named in the evidence
- Why together: the history intent, the address model (`routes.ts`, `history.ts`), `runtime.ts`, `client.ts`, `display/format.ts`, the shell and the templates are the frame every view stands on; dead exports and the test helpers among the production files go with them.

### C2 · The plan view and the work control
- Findings: WC-007, WC-008, WC-009, WC-010, WC-011, WC-012, WC-013, WC-082, WC-083, WC-084, WC-085, WC-086, WC-087, WC-088, WC-089, WC-090, WC-091, WC-092, WC-093, WC-094, WC-095, WC-096, WC-097, WC-098, WC-099, WC-100, WC-101, WC-265, WC-266, WC-267
- Files: ~32
- Severities: 7 major, 20 minor, 3 polish; 20 production files named in the evidence
- Why together: `PlanView`, `WorkControlPanel`, `WorkListColumn` and the plan's panels are changed together: stale act bar and list column, failed reads told as empty, raw inputs in the control dialogs.

### C3 · Overview, epic, decomposition, starting work and sources
- Findings: WC-014, WC-015, WC-016, WC-017, WC-018, WC-019, WC-020, WC-102, WC-103, WC-104, WC-105, WC-106, WC-107, WC-108, WC-109, WC-110, WC-111, WC-112, WC-113, WC-114, WC-115, WC-116, WC-117, WC-118, WC-119, WC-120, WC-121, WC-122, WC-123, WC-124, WC-125, WC-126, WC-127, WC-128, WC-129, WC-130, WC-131, WC-268, WC-269, WC-270, WC-271, WC-272
- Files: ~61
- Severities: 7 major, 30 minor, 5 polish; 38 production files named in the evidence
- Why together: the lens lists, the epic page, both decomposition pages, `StartView` and the source intake share rows, filters and the adopt/commit calls.

### C4 · Decisions, reports and the completion report
- Findings: WC-021, WC-132, WC-133, WC-134, WC-135, WC-136, WC-137, WC-138, WC-139, WC-140, WC-141, WC-142, WC-143, WC-273
- Files: ~19
- Severities: 1 major, 12 minor, 1 polish; 12 production files named in the evidence
- Why together: `DecisionView`, `ReportsView`, `CompletionReportView` and the arrival notices of `runtime.ts`/`attention.ts` are the triage pair of the attention lens.

### C5 · System, cleanup, machine settings, devices and the entry pages
- Findings: WC-022, WC-023, WC-024, WC-025, WC-026, WC-027, WC-028, WC-029, WC-030, WC-031, WC-032, WC-144, WC-145, WC-146, WC-147, WC-148, WC-149, WC-150, WC-151, WC-152, WC-153, WC-154, WC-155, WC-156, WC-157, WC-158, WC-159, WC-160, WC-161, WC-162, WC-163, WC-164, WC-165, WC-166, WC-167, WC-168, WC-169, WC-170, WC-171, WC-274, WC-275, WC-276
- Files: ~43
- Severities: 11 major, 28 minor, 3 polish; 27 production files named in the evidence
- Why together: `SystemView`, `CleanupView`, `SettingsView` and the pairing, revoked and listener pages with the pairing path of client and store; the theme and language leftover joins plan A of the epic.

### C6 · Onboarding of the machine and of a project
- Findings: WC-033, WC-034, WC-035, WC-036, WC-037, WC-172, WC-173, WC-174, WC-175, WC-176, WC-177, WC-178, WC-179, WC-180, WC-181, WC-182, WC-183, WC-184, WC-185, WC-186, WC-187, WC-188, WC-189, WC-190, WC-191, WC-192, WC-277, WC-278, WC-279
- Files: ~51
- Severities: 5 major, 21 minor, 3 polish; 32 production files named in the evidence
- Why together: the screens, `StepBar`, `HarnessChoice`, `ModelsChoice`, the forms module and `ProjectOnboardingView`; the two harness screens and the Ready state are designed and unbuilt.

### C7 · The process designer and the project explorer
- Findings: WC-038, WC-039, WC-040, WC-041, WC-042, WC-043, WC-044, WC-045, WC-046, WC-047, WC-193, WC-194, WC-195, WC-196, WC-197, WC-198, WC-199, WC-200, WC-201, WC-202, WC-203, WC-204, WC-205, WC-206, WC-207, WC-208, WC-209, WC-280, WC-281
- Files: ~19
- Severities: 10 major, 17 minor, 2 polish; 12 production files named in the evidence
- Why together: `ProcessDesigner`, `frontmatter.ts`, `FlowRail`, `BlockPalette` and `ProjectExplorerView` were read as one area and share the placing and the setup writes.

### C8 · Chat
- Findings: WC-048, WC-049, WC-210, WC-211, WC-212, WC-213, WC-214, WC-215, WC-216, WC-217, WC-218, WC-219, WC-220, WC-282, WC-283, WC-284
- Files: ~38
- Severities: 2 major, 11 minor, 3 polish; 24 production files named in the evidence
- Why together: `Chat`, `ChatMarkdown`, `ChatTranscript`, `Compose`, the chat store and markdown; the end of `ChatPanel` is the parked PLAN-3.

### C9 · The shared components
- Findings: WC-221, WC-222, WC-223, WC-224, WC-225, WC-226, WC-227, WC-228, WC-229, WC-230, WC-231, WC-232, WC-233, WC-234, WC-235, WC-236, WC-237, WC-238, WC-285, WC-286, WC-287
- Files: ~56
- Severities: 0 major, 18 minor, 3 polish; 35 production files named in the evidence
- Why together: defects inside single shared components (`Dialog`, fields, pickers, `Toggle`, `Toast`, the marks, `OutlineTree`): each is repaired in the component and its test, with no view changed.

### C10 · Global sheets, tokens and the patterns that cross all style blocks
- Findings: WC-239, WC-240, WC-241, WC-242, WC-243, WC-244, WC-245, WC-246, WC-247, WC-248, WC-249, WC-250, WC-251, WC-252, WC-253, WC-254, WC-288, WC-289, WC-290
- Files: ~83
- Severities: 0 major, 16 minor, 3 polish; 52 production files named in the evidence
- Why together: cross-cutting, so it runs alone or last (epic rule): undefined utility classes, weights and sizes beside the tokens, viewport queries inside column parts, the focus ring, the disabled look, brand colour on text. The weight sweep alone touches 55 files; the spec may have to split it by pattern to stay under 90.

#### Not worth a plan

- WC-291: a detail of style in four files that the plans of C2, C4 and C8 touch anyway; whoever changes one of those lines takes it along.

Already carried elsewhere, so a cluster's plan need not take them: the event names of the decomposition page (staged PLAN-40), the second chat pipeline (parked PLAN-3 of ui-improvements-2), theme and language on the entry pages and in the rail (plan A of ui-improvements-3), the selected node of the flow rail (plans C/D of ui-improvements-3). Each such finding says so in its `Note` line.

## Skills

| Skill | Loaded by | What it added | What it did not cover |
|---|---|---|---|
| `svelte-core-bestpractices` | all 16 readers | keyed `{#each}`, state written inside effects, deep `$state` for payloads, `:global` against custom properties, legacy syntax | whether legacy component syntax is a finding here (question 1); stores are settled against it |
| `modern-web-guidance` | all 16 readers, search and retrieve only, telemetry off | guides `dialog`, `forms`, `ime-safe-enter-submit`, `copy-button`, `tabs`, `persistent-toast-notifications`, `responsive-table`, `spinner`, `size-aware-styling`, `js`, `dark-mode-toggle`, `viewport-aware-dropdowns`, `customize-scrollbar-color-and-thickness`; the Baseline dates | no guide for single-key shortcuts, SSE reconnect, safe `localStorage` access, focus after a removed element, favicon badges |
| `pm-dev-frontend:css` | 14 readers, not 6a and 6b (no style in the area); `SKILL.md` only, the standards files only in area 7 | logical properties, utilities defined once, BEM block names, tokens | its unitless line-height and rem radius advice loses against the design's tables |
| `pm-dev-frontend:javascript` | 15 readers, not 7 (two constant tables); `SKILL.md` only | the review rules for the client and the stores: encoding of path parts, swallowed exceptions, dead exports | nothing Svelte-specific |
| `frontend-design:frontend-design` | 14 readers, not 6a and 6b (no markup) | used only as a measure against `doc/design/`; it produced no finding of its own | the design of this product wins everywhere |
| `a11y-enforcer:a11y-enforcer` | 14 readers, not 6a and 7 (no markup); its static scan was run by 2 (areas 3a and 5) | WCAG 4.1.3 status messages, 2.5.3 label in name, 2.4.3 focus order, names of groups and tab panels | the skill does not say whether its scan script belongs in a read-only audit, so its use was uneven |
| legacy scan of `modern-web-guidance` | this run, once | 8 matches, one polish finding | it scanned 301 of the 348 text production files by its own skip rule |

No skill the `ui-audit` skill names was missing. Parts of the `ui-audit` skill read: `SKILL.md`, `references/common.md`, `references/web-code.md`, and the scripts `prepare.sh`, `legacy-scan.sh`, `check-report.mjs`, `finish.sh`.

## What moved on main since the pin

The pin is the head of the skill's branch; `origin/main` (`370ef232d`) is four commits past the branch's base `d0bb044fd`. One of them changes the web app: `7d2a597f1` (#1011, the marshal of the model) with 12 files of `pm-web-app/src`, 8 of them production: four `mascot-bust/full-*.webp` removed, `mascotFiles.ts`, `MascotFigure.svelte`, `NavRail.svelte`, `PairingView.svelte`. Looked at again on `origin/main`, by reading four files:

- WC-227 (`MASCOT_POSES` has six poses): still six on `origin/main`; stands.
- WC-144 (theme and language in the rail and on the pairing page): `ThemeChoice` is still in `NavRail.svelte:194` and `PairingView.svelte:182` on `origin/main`; stands.
- The removed pictures: the count of production files on `origin/main` is 497, and a line of the area 2b report about the earlier picture standing beside `mascot-source-*` is overtaken.
- WC-032, WC-154 and the other findings that cite `PairingView.svelte` or `NavRail.svelte`: their line numbers are those of the pin and shift by a few lines on `origin/main`; not looked at again one by one.

`2319826aa` (#1013) changes ten design files (the texts for an image tool are removed; one or two lines each in `README.adoc`, `entry.adoc`, `onboarding.adoc`, `onboarding-steps-4-7.adoc`): the design lines quoted in the findings are those of the pin and were not checked again. The two ledger commits (#1012, #1014) change no client file; whether they staged a plan that carries one of these findings was not looked at.
