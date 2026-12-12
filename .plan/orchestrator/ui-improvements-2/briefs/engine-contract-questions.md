# Brief: open contract questions for the engine (pm-mcp-core)

Decided 2026-11-29 (handle-open Q-29, the operator: "1"): every contract question the clients cannot answer themselves is listed here once, for the operator's pm-mcp-core session. Two other briefs cover their own topics: `engine-chat-contract-work-package.md` (the chat addresses and the proposal contract) and `engine-request-id-work-package.md` (`request_id` on the answer). For each question below:

- **Clients today** is what the clients read today, re-read on `pm-mcp-clients` `origin/main` `5b56c508` unless the line says otherwise.
- **Unblocks** names the client work that waits on the answer.

The engine's line numbers come from the landing records; read them against the current files.

## Questions

1. **Is `blocks` ever omitted on a decision or a needs item?** (D-78, PLAN-197)
   - Clients today:
     - the web trims it unguarded (`pm-web-app/src/lib/display/decisionBlocks.ts:31-32`);
     - the terminal defaults to `"plan"` (`DecisionEnvelope.java:180`);
     - the terminal refuses a needs page with one item without it.
   - Unblocks: `blocks-absent-one-rule` builds "absent means unknown" either way. A guarantee from the engine reduces it to a guard.

2. **The aspect vocabulary after `change:` and `reconfigure:`.** (D-73, PLAN-182 L3-10)
   - The catalogue spells the link forms (`14-machine-onboarding.adoc:207`, `:95`), but not the aspect names. The mock mixes `harness` and `harnesses` (`onboarding.json:253-257`).
   - Unblocks: PLAN-206 D0's Change round-trip tests.

3. **`decision.closed`: `outcome` or `closure`?** (D-61, PLAN-144/185)
   - `pm-api` `DecisionClosedEvent.java:25-50` carries `outcome` (answered, waived, declined, withdrawn).
   - pm-mcp-core says "the closure `withdrawn`" (`model-work/06-envelopes-questions-deadlines.adoc:181`).
   - Which name is on the wire?

4. **Does `cleanup.decided` carry who and when (`decided_by`, `decided_at`)?** (D-68, PLAN-185)
   - The catalogue lists `job_id`, `decision`, `remind_at` (`doc/specification/runtime-model/06-event-catalogue.adoc:43`).
   - The mock sends `by`, `channel`, `device` and no time (`MockRuntimeEngine.java:11939-11945`).
   - The web needs `decided_at` (`runtime.ts:1537-1551`).
   - The decision record has who and when.
   - Unblocks: one mock-and-web alignment, and the sentence "deleted by {who}, {time}".

5. **`unmeasured_reason`: a code or prose?** (D-65, PLAN-176 L3-6)
   - It arrives as English prose, so the German report shows English (`CompletionReportView.svelte:239-243`).

6. **The Runtime Model: a code for "a value the runtime refuses", and the `error` key on a settings revision conflict.** (D-76, PLAN-184)
   - A refusal without a code shows the runtime's English reason (`PlanSettingsDialogue.java:248-255`).
   - A conflict sent with an `error` key would bypass the conflict path (`resultOrNull`).

7. **The notice key for a chat proposal that lapses.** (D-77, PLAN-194)
   - The mock sends `activity.changed` `"ended"`, outside the catalogue's three values (`ChatRegistry.java:1436`).

8. **A device per chat turn, and a stream heartbeat or idle watchdog.** (D-82, PLAN-135 L3-2 and its transport gap)
   - No turn carries the device it was typed on.
   - The event stream has no heartbeat, so a silent drop is only noticed at the next event.

9. **`SignalName` and `RoleArtifact` still send `over_size` and `outside_footprint`** after the clients removed them. (D-83, PLAN-199 L3-3)
   - Both clients now render them as raw wire words.

10. **De-duplication of `client_turn_id`: per chat or per subject?** (Q-9, PLAN-200 C7)

11. **The D5 residue N1 and N3** (W-5), the engine's half of the 2026-11-10 contract round.

12. **The sanity check against the revision window**, and the review and decomposition chat addresses. These are the older questions of Q-29; the chat addresses are also in Part A of `engine-chat-contract-work-package.md`.

13. **The fresh-mount case of the onboarding harness.** (D-53, PLAN-169)

14. **`add_documents` takes no `by_others` argument.** (PLAN-219, decided 2026-12-03: the carrier of the by-others mark is the `pick` link of `source-documents.pick`)
   - The engine specification has `pick` take `paths` and `by_others` (`state-catalogue/09-bootstrap-and-lessons.adoc:183`), but `add_documents` has no such argument, so a document added through it cannot be marked. Confirm that the mark rides on `pick` only, and that the runtime echoes it back in the documents the start state lists.

## Related, decided in the clients

- **The list-level `truncated`** (the 1,000-file bound) is specified by the engine. The clients build it in `changes-list-truncated`, whose grounding re-reads that passage first. BUILT 2026-12-04 (PLAN-214, #715 `bbbe0b4f`): the wire names are `truncated` (a boolean, written always, absent reads whole) and `files_omitted` (a non-negative count, written only when cut; a cut without a count, a count without a cut and a negative count are refused on decode). OPEN for the engine: confirm the name `files_omitted` and that `truncated` is a boolean beside the count, not the count itself.
- **Which act Keep is in the decomposition review:** the D0 of `web-decomposition-keep-and-read-back` settles it against the engine's decomposition specification. If there is no act, that plan stops and the question joins this brief.
