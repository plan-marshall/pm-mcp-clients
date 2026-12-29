envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T09:46:13Z

# `ui-improvements-2` closes after PLAN-3: what is still open moves here

The operator, 2026-12-29: "create a residual plan for it or add it to the existing plans in the next epic using their inbox: I want to close this orchestrator after last plan". Every open entry of `ui-improvements-2` was gone through at `main` `3e072b759`; what was not read again in the code says so. One point needs a plan of its own, the others fit a staged plan or are watches. **The plan named at each point is a proposal; this epic decides and stages.** The full old texts are in `../ui-improvements-2/epic.md`, _Open Defects_ and _Watches_, and in its `history.md` once that epic is closed.

## The order: PLAN-3 is staged

- PLAN-3 of `ui-improvements-2` was unparked and rewritten. It gives the review, the decomposition and ended work the shared `Chat` and removes `ChatPanel` (WC-220). About 45 files, mock web `20030`.
- It starts when the last part of PLAN-UI3-5 is on `main`, and goes **before PLAN-UI3-9 and PLAN-UI3-11**, which change the same views. It moves the page of _Decompose again_ onto `WizardPage`; PLAN-UI3-11 Deliverable 6 then works on its cards. With PLAN-UI3-4 and -14 it shares only a few files.
- PLAN-UI3-9 gives up WC-220 (message 001). `ChatPanel.svelte` also leaves the surface of PLAN-UI3-23.

## A plan of its own: the designer shows what leads where

Core has answered the first part of REQ-1 (its ADR `workflow-verify/051`, accepted 2026-12-20, PLAN-CL-64); here the entry still stood as "waiting for core". For each state the validate answer carries `line`, `transitions[] {outcome, target}` (a state id, or `{"kind":"exit","name"}`) and, for a call, `call {unit, entry}`; each entry carries `name`, `state` and `line`; `outcomes` stay for display. Core says that the record in `pm-api` and the drawing are owed by this repository. Not built: `WorkflowValidationResult.java` has the display strings only, and the designer prints `designer.flow.first_step` ("The transitions are drawn once the runtime sends them"). A search of your staged specs found nothing about it.

Cut on 2026-12-14 as cluster DR-4 (`../ui-improvements-2/requests/REQ-1-core-flow-fields.md`, _What waits on it_):

1. the record in `pm-api`, the client's reading and the mock's designer scenario;
2. the arcs between the states, and following one with the keys;
3. one scroll for the text and the rail;
4. a call opens one step down, read only;
5. the edges of a plan's process (repeated `×{count}`, a branch not taken dashed). It needs the request `GET /plans/{id}/process/layout`; core's developer guide has a section _Plan Process Layout_ now, but whether the daemon serves the route was not read;
6. the change of the flow in the confirmation of placing.

Parts 1 to 4 and 6 can be built against the mock. It shares the designer with PLAN-UI3-12 (Deliverables 5 and 6), so it comes after that one. Still without an answer that was found: which unit a node of a plan runs and the level it came from, for _Open in the designer_.

## For a staged plan

1. **PLAN-UI3-11, Deliverable 1 (setting up a project): the chat of the setup.** It was PLAN-3's Deliverable 1 and is not built. The design calls it the chat of the question the setup waits on, beside the step (`chat.adoc`, the table and _No other form of a chat_). `ProjectOnboardingView.svelte` still draws its own dialog and sends through `applyStep('chat')`. It waits for one answer: the state of the setup run names no question (`ProjectOnboardingState` in `client.ts`), so the page cannot know whose chat to open. The operator rejected the way through the list of decisions on 2026-12-09. Until the answer is there the dialog stays, and WC-034 and WC-177 are repaired in it.
2. **PLAN-UI3-11, Deliverables 1 and 4, needs no answer:** `SourceList.svelte:294` and `ProjectOnboardingView.svelte:136` hand `chat_disabled_reason` to the catalogue as if it were a message key, so one of the closed reason codes would be shown raw. CHECKED.
3. **PLAN-UI3-4: the branch coverage of `pm-api`.** The old record has 0.72 to 0.73 against the gate of 0.80. No workflow of this repository names the coverage profile, so nothing would show it. Not measured again: measure with `./mvnw verify -Pcoverage -pl pm-api -am` first.
4. **PLAN-UI3-17, Deliverable 6 (or -15): an item line of the cleanup** is printed with fixed columns (`CleanupCommand.java:1105-1113`); only its mark moves to a second line. Whether a long German title still fits 80 columns was not run.
5. **PLAN-UI3-22, Deliverable 5 (sentences that are not true):** `doc/claude_review/cross-cutting/plan.adoc:20,55` names `text-guard-baseline.json`, which does not exist.
6. **PLAN-UI3-13, Deliverable 4 (the last places):**
   - `pm-web-e2e/tests/visual.spec.js` (VD-V-07: one screenshot for each view and theme at 1440 and 390 px, more than 0.5 % of changed pixels fails). The operator decided on 2026-12-15 that it comes after the web plans, so that its first pictures show the final screens. It does not exist.
   - Seen in pictures only, at 390 px in German, never confirmed: the tables By role and By model of the report crushed, `Erneuere` and `Ersetze` about 20 px high, the designer's opener of the units below 44 px, pages wider than the screen.
   - Left of the old PLAN-259, not read again: the gutter line of the designer and the rename of a device without a test; `RadioGroup` and `Button` pass a style on to older callers; `TextArea` `onkeyup` and `ThemeChoice` `legendHidden` are missing in `components.adoc`.
7. **PLAN-UI3-15 or -16, minor, from PLAN-26, not read again:** under `LANG=C` the terminal turned a character it does not know, quotation marks among them, into `?`.

## For the watches

- **Checks only a person can do, at the end of the web and the terminal plans** (the operator, 2026-12-15): VD-V-10 and the tasks T1 to T5 with a person who has not seen the app; CLI-VD-V-07, CLI-UX-V-07, CLI-CC-V-07 and CLI-CC-V-03 in the terminal; UX-V-08 and CC-V-04, never recorded as done; one look at the rail, the palette, the plan tree and the designer at 1440, 1024 and 390 px in both languages and themes, with the speed of the designer's editor in a long text.
- **The count of running plans of an epic:** the terminal counts the plans inside the epic only (`OverviewFormatting.java:212`), the web app also those beside it. They differ if the daemon leaves the inner list short. Trigger: the daemon serves it.
- **`landing_failed`** of a short landing: the clients know the kind, nothing writes it yet. Trigger: the daemon writes it.
- **A chat about ended work against a real runtime:** only the mock was read. Trigger: core's chat engine is served by the daemon.
- **`StartScriptTest`** failed once in CI on 2026-12-24 (run 50788048752) without a cause. Trigger: it fails again; read the log before repeating the run.
- **ADR 003** still lists three questions as open that the documentation has taken over (`doc/discussions/open-questions.adoc#relay-socket-under-sandbox`, `doc/roadmap.adoc`). A pointer in the ADR is the operator's call.

## Question to the contract's owner, not filed

Beside the five of message 002 and the four of PLAN-39: how the state of a project's setup names the question it waits on. It waits for the operator's word like the others.

## Closed there, not handed over

Done or no longer true at `3e072b759`: the sources of ADR 003 (named, with links); `VoiceInput` and `Toast` have users; the sentence of `kit.adoc` on what a project starts with; the second definition of the plan level's footer; the German help (PLAN-UI3-22); the runes syntax (PLAN-UI3-23). Superseded by your two reviews and two code audits: the audit plans N10, N12, N14, native dialogs and dates, and the small residues of plans before December. Not worth a plan: the 36 design files that still hold a table of texts. Decided: the terminal gets no list of an epic's settings (the operator, 2026-12-14).
