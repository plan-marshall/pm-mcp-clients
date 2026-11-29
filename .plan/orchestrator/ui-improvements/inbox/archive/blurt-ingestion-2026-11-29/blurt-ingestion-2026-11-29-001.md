envelope_version=1
sender_type=orchestrator
sender_id=blurt-ingestion-2026-11-29
epic=ui-improvements
kind=finding
created=2026-11-29T14:49:59Z

# blurt ingestion: documents written by others, the points of an epic's sources, the local speech model's recording limit (client follow-ups)

This message comes from an ingestion session of `plan-marshall-documentation`: the operator had the dictation tool `AGIHunt/blurt` analysed (analysis `doc/articles/vibe-coding-companion-blurt.adoc`) and decided which of its ideas to adopt. The documents are merged:
- core #667 (`c9a2bdd1`): the engine specifications;
- clients #633 (`85bd8bc2`): the designs, their texts, and three new packages in `doc/plans/`;
- docs #212 (`3cf3252`): requirements, the roadmap, and the use cases UC-STA-3, UC-STA-6 and UC-ONB-6.

The code was not touched. The epic decides whether and when to stage the three packages. Each package states its tasks and proofs; the index `doc/plans/README.adoc` states their dependencies. Line numbers are those of `origin/main` at `85bd8bc2` and may have moved.

## The packages (the target text is in the merged designs)

- **`start-documents-by-others`** (Milestone 10; depends on `start-contract`, `cli-start`, `web-start`). Picking documents offers the mark _Written by others_, off by default: in the web app a check under the picked files, in the terminal `--by-others` and `o) written by others`.
  - A marked source's line ends with `written by others`.
  - The start contract carries the pick's `by_others` and the source's trust `third_party`, and the mock runtime stores marked and unmarked documents.
  - Design: `doc/design/shared/starting-work.adoc#documents`; `terminal-client/18-starting.adoc` (the options and the _Written by others_ bullet); texts `start.documents.by_others`, `start.documents.by_others_hint` and `start.state.by_others` in `starting-work-sources-texts.adoc`.
  - Built today: the documents flow of `StartView.svelte` (`addDocuments`, l. 547) and `StartDialogue.java` without the mark.
- **`decomposition-source-points`** (Milestone 12; depends on `control-contract`, `cli-start`, `web-start`). The decomposition review shows the points of the epic's sources (`start.decomposition.claims`, "From the sources") under the plans, each with the plan, non-goal or drop reason it landed in.
  - A point placed nowhere is a failing check that names it, and removing a plan returns its points to be placed.
  - _Draft again_ keeps a plan the operator edited as edited, and never brings back one the operator removed, unless the instruction names it. The engine refuses such submits with `operator_edited` and `operator_dropped`.
  - The control contract carries the epic intent's `source_claims` and the check, and the mock runtime offers three scenarios: every point placed, one unplaced, and one returned by a dropped plan.
  - Design: `doc/design/shared/starting-work.adoc#decomposition` (bullets _The points of the sources_ and _Draft again_).
  - Built today: `DecompositionReviewView.svelte` with `onDraftAgain` (l. 26), and no points list.
- **`voice-local-limit`** (Milestone 11; depends on `onboarding-contract`, `cli-onboarding`, `web-onboarding`). The check of the local speech model measures its real-time factor.
  - Where the model cannot transcribe two minutes within the timeout, the check line names the longest recording it transcribes in time (`✓ whisper-small found · recordings up to 0:48`, text `onboard.roles.speech.limit`).
  - The web app ends a recording of the local method at that length and shows it while recording (`0:12 of 0:48`, `web.voice.recording_limit`).
  - Design: `doc/design/web-app/onboarding-steps-4-7.adoc#speech`; `doc/design/web-app/chat.adoc#microphone`; `onboarding-texts.adoc`.
  - Built today: `Compose.svelte` and `Chat.svelte` offer a slot for a microphone (`tools`, `microphone`), but no recording exists; the speech phase of `RolesReview.svelte` (l. 101) has no limit. The recording limit belongs with whichever plan builds the app's microphone.

## Recommended actions

1. Stage `start-documents-by-others` and `decomposition-source-points` when their milestones' client work is next; both extend views that exist.
2. Fold `voice-local-limit` into the plan that builds the web app's microphone rather than building it apart, since the limit is one property of the recording.
3. The engine side is in `pm-mcp-core` (packages `start-source-intake`, `epic-decomposition`, `transcribe`), sent to the `pm-mcp-core-m2-m4-v2` epic.
