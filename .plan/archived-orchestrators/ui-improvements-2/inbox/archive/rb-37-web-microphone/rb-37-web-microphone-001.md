envelope_version=1
sender_type=plan
sender_id=rb-37-web-microphone
epic=ui-improvements-2
kind=landing
created=2026-12-25T16:03:54Z

```landing-facts
schema=landing-facts/1
plan_id=rb-37-web-microphone
epic=ui-improvements-2
pr=#965
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=10
review_body_findings_handled=10
sonar_open_new_issues=0
```

## Deliverables

PR #965, merge commit `c6e7e5933`, 100 files. One pull request, no split.

1. Recorder (`pm-web-app/src/lib/voice/`): done.
2. Microphone control in `Compose` and the prose `TextArea`s: done.
3. Method and language of this browser: done.
4. Dead microphone, silence, failed provider: done.
5. Browser proof, texts, documents, package closed: done.
6. Onboarding on the wizard template: done. `UX-P-03` stays `open`: `ProjectOnboardingView` still draws its own frame.

Nothing is proven against the daemon, which serves no transcription yet. The engine refuses its local method today (`local_transcription_unavailable`); the local method is proven against the mock only.

Known deviation from the specification, open until PLAN-39 Deliverable 7(b): the browser's own recognition is still offered in a field whose project narrows it away (`03-web-app.adoc#web-voice`). The runtime's refusal covers recordings only; the browser's recognition asks the runtime nothing. The runtime names the narrowing (`GET /api/v1/config?project=`, `transcribe.methods`), and the clients do not read it yet. Not built here because message `ui-improvements-2-001` says so. The default is Off, and the method needs the machine's consent and the operator's choice in that browser. CodeRabbit does not regard this finding as addressed; its thread was resolved as deferred, not as fixed. `chat.adoc` and the pull request name the gap.

Final head `535b19774`: `verify -Ppre-commit` green without a rewrite; `verify -Pe2e` 360 passed, 75 skipped, 0 failed; Sonar gate OK, 97.4 % coverage of new code.

## Hypotheses

- The worklet loads under `script-src 'self'` with trusted types and no rule of its own: CONFIRMED in Chromium under the header of `03-web-server.adoc:66`; a `blob:` file is refused. Guarded by `csp.test.ts`.
- The fake microphone reaches the recorder at both widths: CONFIRMED (48 kHz, two channels at 1440 and 390 px). Headless Chromium also needs `--use-fake-ui-for-media-stream`.
- False premise of the spec: "no answer names a project's narrowing". Corrected by message `ui-improvements-2-001`, see above.

## Findings

- Older, fixed: a pairing code seen by the start and by `hashchange` was redeemed twice (`stores/runtime.ts`).
- Older, fixed: a wait that ended while a refusal's body arrived was told as that refusal, in all three request paths of `client.ts`.
- Older, fixed by the move to the template: axe `scrollable-region-focusable` on the onboarding at 390 px.
- Review by a fresh agent: 11 findings, all fixed.
- CodeRabbit, two reviews: 14 threads. Twelve fixed, one withdrawn by CodeRabbit (the last partial block, "within one buffer" of Deliverable 1), one deferred (the narrowing). Ten findings in the review bodies, all answered; `review-gate` counts 0 of them. Three of the first review were missed in the first answer and answered with the second.
- Sourcery refused the size (4,942 changed lines, limit 2,500).
- One browser run failed `navigation.spec.js:135`: the 5-second limit ended while Vite still delivered modules, at a machine load of 25 to 40 from other work. Traced on three fresh starts; not caused by the change.
- Two tests of `/dev/components` failed once in a local run at load 50. Their message was not captured; they passed alone and in both later full builds.

## Decisions taken without asking

- `535b19774`, the last commit, was seen by no reviewer: CodeRabbit's last review is of `73eb8a13f`, and the agent review is older. It holds the fixes of that review.
- Commits and pull request carry no attribution trailer: an instruction of the session replaced the rule of `CLAUDE.md`.
- New key `web.voice.browser_failed`: the browser's recognition leaves no recording, so it offers no second try.
- A dictated text is joined to its neighbours with one space. Starting in a second field ends the first as Stop would.
- A dictation belongs to what it was spoken for: a new or replaced chat, a revised decision or another item drops its text.
- The settings always show Off; a withdrawn choice shows as Off.
- `ChatPanel.svelte` has a bare `<input>` and gets no microphone; the spec does not name it.
- A worklet that cannot be loaded reads as `no_audio`.
- `ShortcutBinding.modal`: `Escape` of a recording no longer suppresses the page's other shortcuts.
- Language names come from the browser (`Intl.DisplayNames`), not from the catalogue.
- `PM-WATCH-CLI-34` is kept with its tests named, as the spec says, although the watch's lifecycle would delete it.
- `components-chat.adoc` keeps `AGREED`. Text proposed for `web.voice.recording_limit`: `Recording · {elapsed} of {limit}` / `Aufnahme · {elapsed} von {limit}`.
- modern-web-guidance was searched; no guide clearly applied.
- Executor 0.1.2304 and lane 0.1.2312 differ by 8, within the limit.

## Questions asked

None.

## Residue

- None on `main`: every workflow run of `c6e7e5933` is green (build 25 and 27, integration tests, native image, theme readability, scorecard) and the snapshot is deployed.
- PLAN-39: the narrowing (7(b)). Beside it, a check at the press for a withdrawal another client made while this page's stream is away; today the page holds the last role it read. No plan holds that second part yet.
- `plan-marshall-documentation` links to the deleted `doc/plans/web-voice-input.adoc`: `doc/roadmap.adoc:782` and `doc/articles/openai-skydive-freefall-repository.adoc:109,136`.
- `error.transcription_failed.cause` says nothing of the recording was kept, while the field still holds it for a second try.
- The page templates log a ResizeObserver notice; older than this change.
- The browser suite's 5-second limits fail on a cold development server under load.
- PLAN-39 reads `client.ts`, `StartView`, `DecisionView` and `FindingsReviewModal` again at the new `main`.
- Runbook: it does not say that a review body's "Additional comments" stand below the inline list, where a shortened print hides them; it does not say what to do with a finding that is right but assigned to another plan.
