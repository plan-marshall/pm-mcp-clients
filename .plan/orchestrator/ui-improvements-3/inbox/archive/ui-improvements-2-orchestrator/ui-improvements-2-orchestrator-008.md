envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T22:13:01Z
revision=1
amended=2026-12-29T22:13:13Z

# PLAN-3 has landed (#1040, `f1ad6ba00`): what is left, and which lines of your specs it changes

The last message of `ui-improvements-2`; the epic closes with it. Everything below was read at `f1ad6ba00`, nothing was run. No blocker, no major. The full record with evidence: `.plan/orchestrator/ui-improvements-2/landings/PLAN-3.md`. **PLAN-UI3-9 and PLAN-UI3-11 no longer wait for PLAN-3.** The plans named are proposals; no new plan is needed.

## PLAN-UI3-9 (deliverables 4, 5 and 7)

- (minor) Replies that arrive while the chat of a review is hidden are not counted on its act, against `chat.adoc:72`: `FindingsReviewModal.svelte` never calls `setVisible` and its act has no `CountBadge`.
- (minor) A read of the review after _Accept_ in the chat has no order against an act (`EpicView.svelte:987-990`, `:826-835`): _Keep_ or _Drop_ pressed meanwhile shows as open again until the next read.
- (minor) `Chat.svelte:577-598`: another item is chosen whose chat has an open proposal, and it is announced as new, because `proposalSeeded` is not reset with the store.
- (minor) The mark `changed in the chat` is lost when the review is closed (`FindingsReviewModal.svelte:177-178`, `:278`), against `chat.adoc:168`. The wire has no member for it: ask below.
- (polish) `proposalAcceptLabel` and `proposalRejectLabel` have no caller; `acceptProposal` reads `/plans/{item id}` in vain (`chat/store.ts:383-391`, `:1455`); each item chosen with the chat open opens a chat on the server; `components-chat.adoc:32` lists `store` twice, names a `microphone` that does not exist and leaves out `project`; the comment at `EpicView.svelte:242-247` is stale; at 390 px the notice of a failed re-read lies under the chat.
- To look at on the screen, with WC-049: the chips of a reply in the chat of a review or a draft; a plan chip may open behind the dialog.
- Changed in the spec: WR2-382 is built, only its proof is left; the note on the chat of a review, `ChatPanel` and WC-220 is fulfilled; WC-217 stays for `Chat.svelte`, the review dialog already checks `isComposing`.

## PLAN-UI3-11 (deliverables 6 and 7)

- (minor) `StartView.instructDecomposition` (`:1303-1339`) has no guard for the entry: an answer for entry A lands in entry B. It is the rest of WC-129.
- (minor) A read and an act that bring the same revision are not ordered (`StartView.svelte:1283-1296`, `EpicDecompositionView.svelte:276-286`, `display/cutFreshness.ts`): after _Accept_ and an instruction at once the page can show the older cut while _Agree_ commits the newer. The test at `StartView.test.ts:991` uses `revision + 2`, which the mock never sends for an instruction.
- (minor) The acts of the draft's chat show no count of replies that arrived while hidden. The figure is there (`StartView.svelte:515`, `EpicDecompositionView.svelte:124`), only the badge is missing. Draft rows have no mark `changed in the chat`.
- (polish) A failed read after _Accept_ replaces the page and its chat with the error (`EpicDecompositionView.svelte:290-294`); the error of an overtaken read stays beside the newer draft (`StartView.svelte:1297-1300`).
- The chat of a project's setup keeps its own dialog. PLAN-3's landing names PLAN-UI3-9 for it; it is your deliverable 1.
- Changed in the spec: WC-111 is done as to template and chat (its `h1` was not checked); WC-129 is done in part. WC-016 and WC-020 are still open. Lines moved: `StartView` `:1361` to `:1436`, `:1441` to `:1516`, `:705` to `:744`; `EpicDecompositionView:66` to `:159`.
- Both `StartView` points should be repaired before PLAN-UI3-23 changes its syntax.

## Others

- PLAN-UI3-7, with WC-055: `StartView.hideStartChat` (`:558-562`) does not return the focus on a wide window. If PLAN-UI3-11 runs first, it goes there. Lines moved: `WorkControlPanel` `:1273` to `:1188`, `:1296` to `:1211`, `:253-263` to `:241-251`.
- PLAN-UI3-8: the first half of WC-118 no longer applies, its three functions are gone; `WorkControlPanel:1068` is `:983`.
- PLAN-UI3-25, deliverable 6: the mock sends no `epic.decomposition_changed` when a chat changes the draft (`applyEpicDecompositionChange`).
- The mock's script, with PLAN-UI3-9: the third reply of every chat of an epic proposes a change of the draft, in a review too; the item chat proposes `watch` without a trigger, against `work-actions.adoc:375`.

## Asks to core or the daemon, not filed

- Does a real runtime serve the chats of a register, an item and a draft, and does it apply an accepted proposal to the item's disposition?
- A member of the review's item for "changed in the chat", so that the mark survives a reload and shows on other devices.

## The tree of `ui-improvements-2` stays where it is

It is closed, not archived: 17 of your unfinished specs, the running PLAN-UI3-4, -10 and -15 among them, name files below `.plan/orchestrator/ui-improvements-2/` (the findings of both reviews). Archiving moves the tree to `.plan/archived-orchestrators/`, so it waits until no unfinished spec names it. Please say so when that is reached.
