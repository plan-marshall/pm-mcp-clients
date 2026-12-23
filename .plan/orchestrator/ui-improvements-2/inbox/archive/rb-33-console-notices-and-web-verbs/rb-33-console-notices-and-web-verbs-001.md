envelope_version=1
sender_type=plan
sender_id=rb-33-console-notices-and-web-verbs
epic=ui-improvements-2
kind=landing
created=2026-12-23T20:47:01Z

```landing-facts
schema=landing-facts/1
plan_id=rb-33-console-notices-and-web-verbs
epic=ui-improvements-2
pr=#940
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=high
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=28
review_body_findings_handled=28
sonar_open_new_issues=0
```

# Landing: PLAN-33, console notices, the overdue hold and the web verbs

Pull request #940 (https://github.com/plan-marshall/pm-mcp-clients/pull/940), merged through the merge queue as
`caf3db48` on 2026-12-23. 100 files. Worktree removed, branch pruned locally and on the remote, main checkout at
`caf3db48`. Executor `0.1.2304`, lane `0.1.2312` (last number only, distance 8).

## Deliverables

All six are met as written; one pull request, #940. No pull request in another repository.

1. The hold `overdue` in the contract, the mock and the needs (TE-131): `HoldKind`, `NeedsOperatorKind`, `EventKind`,
   `HoldRecord.since` and `awaited` (`AwaitedRecord`), catalogue keys in `en` and `de`, the mock states
   `control.overdue` and `control.overdue-clears`, the console notice with `plan <id>` or `epic <id>`.
2. Desktop notifications only where the terminal shows them (TE-129): iTerm2, WezTerm, kitty; `console.notify=false`
   switches them off.
3. No notice inside a dialogue (TE-130): held, released at the dialogue's end, five printed and the rest counted;
   the notice of a decision the dialogue itself answered or withdrew is dropped, matched by scope and id.
4. Leaving the console, one `Ctrl+C` for one reader (TE-124, TE-126).
5. `web copy`, `web qr`, `web pair` (TE-132, TE-137, TE-141).
6. The network listener asks first; "this machine" is the device `web open` paired (TE-143, TE-145).

Final gates at the merged head `11d8fe1f`: checks green; Sonar 0 open findings on new code (issues and hotspots),
quality gate OK (new coverage 92.6 %); review gate `merge_allowed: true`, 0 unresolved threads. Local: quality gate
(`verify -Ppre-commit`) green at `24782d66` with 1749 + 115 + 1223 + 22 + 4065 Java tests and 4836 of 4836 web tests;
Playwright suite on ports 20330/20331 green, 344 passed, 75 skipped, 0 failed; integration tests of `pm-operator` on
the pseudo-terminal 190 run, 10 skipped (at `d25034c2`, before the second review round; CI ran them at the final head).

Captured lines (`ScreenCaptureIT`, set `console-notices.txt`, 65 captures, read):

- Released notice: `! Decide Q-42  The change conflicts with main in RelayServer.java. · blocks the plan · 2) Rebase onto main  →  answer Q-42`, then `pm !6 ›`; de `! Entscheiden Q-42  Die Änderung steht in RelayServer.java gegen main. · blockiert den Plan · 2) Auf main rebasen  →  answer Q-42`.
- More were held: `2 more notices arrived during the dialogue and are not shown here. needs lists what waits for you.`; de `2 weitere Hinweise kamen während des Dialogs und stehen hier nicht. needs listet, was auf dich wartet.`
- Overdue: `! Check  fix-relay · no answer from the model for 42 minutes  →  plan fix-relay`; de `! Nachsehen  fix-relay · seit 42 Minuten keine Antwort des Modells  →  plan fix-relay`.
- `web copy`: `✓ Copied, if your terminal allows it; the text is above.`; on `TERM=dumb` `– Not copied: this terminal takes no clipboard sequence. The text is above; select it there.`
- `web pair`: `✓ New code: KXQB-MRTN, valid until 11:41. The previous code no longer works.`
- LAN question: `Open to the network? y) yes   n) no, keep it on this machine [Enter]   ›`; de `Für das Netzwerk öffnen? j) ja   n) nein, nur diese Maschine [Enter]   ›`; `Nothing was opened.` / `Nichts wurde geöffnet.`
- LAN yes: `✓ Web access on https://mbp-oliver.local:7421 and every interface; http://127.0.0.1:7420 unchanged`, `https://mbp-oliver.local:7421/pair#code=KXQB-MRTN`, `Fingerprint SHA-256`, `4F:1A:9C:6D:2B:88:71:03:C5:9E:44:AF:20:DB:16:E2`, `07`.
- LAN port taken: `✗ The network listener did not open`, `Port 7421 is in use on 192.168.1.20…`, `→ Free the port or choose another: pm-operator config set web.lan_port <port>`.

## Hypotheses

- (a) "One `Ctrl+C` handled by two readers comes from a pending second interrupt": CONFIRMED, with the cause. JLine's
  raw mode clears ISIG; its input stream raises INT for the interrupt byte and hands the byte on, so the reader that
  reads next sees the key again. `pm-operator/src/main/java/de/planmarshall/operator/InterruptKey.java:60` (`take`)
  and `:71` (`takeAfterInterrupt`) consume the stray byte, at the end of every console dialogue
  (`PmConsole.inDialogue`).
- (b) "The runtime can tell a code issued by the entry or `web open` from one issued by `web pair`": REFUTED for the
  client's side. No request names the issuing verb: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:843`
  (`pairingRequest` sends `{}` or a label), contract
  `plan-marshall-documentation/doc/specification/cli-and-security/03-web-server.adoc:108-109`. TE-145 is built as
  specified and no wire field was invented. **Gap filed here**: until the daemon records the verb
  (`paired_by: open`), the desktop entry finds no browser of this machine and issues a code at every start.
- Premise of the spec that is false: "`pm-web-app` and `pm-web-e2e` are not changed here" and "the web app already
  reads `overdue` and stays untouched". Two web tests compare the web lists of kinds with `NeedsOperatorKind.java`
  and failed with deliverable 1. `overdue` was added to `ATTENTION_KINDS` (`pm-web-app/src/lib/stores/attention.ts`)
  and to `ReasonBadge.svelte`, with their tests; the Playwright suite therefore belonged to the gate.

## Findings

| Finding | Severity | Test, or "no longer holds" |
|---|---|---|
| TE-129 | major | `TerminalNotifierTest.allowedTerminalReceivesOneNotification`, `otherTerminalReceivesNothing`, `configuredOffSendsNothing` |
| TE-130 | major | `ConsoleDialogueHoldTest.noNoticeInsideTheDialogue`, `everyLineOfTheEventThreadIsHeld`, `sevenNoticesPrintFiveAndNameTwo`, `ownAnswerDropsItsNoticeOnly`, `aWithdrawnDecisionDropsItsNotice`, `aDirectWithdrawalDropsItsNotice`; `ConsoleNoticeHoldTest` |
| TE-131 | major | `ControlRecordsTest.overdueIsAHoldKind`, `NeedsAndFindContractTest.overdueIsAKind`, `ConsoleNeedsNoticeTest.everyHoldKindHasItsWords`, `overdueHoldRaisesItsNotice`, `overdueHoldOfAnEpicOpensTheEpic`, `ControlScenarioTest.servesTheOverdueHold` |
| TE-132 | major | `ConsoleWebVerbsTest.webCopyPrintsAndCopiesTheOpenUrl`, `webCopySshPrintsAndCopiesTheCommand`, `withoutTheSequenceNothingIsClaimed` |
| TE-124 | minor | `ConsoleLeavingTest.warnsOnceThenLeaves`, `aCommandStartsTheCountAgain`, `leavesAtOnceWithoutAnOpenQuestion` |
| TE-126 | minor | `InterruptOnceIT.chatInterruptStaysAtTheDecision`, `onboardingInterruptReturnsToThePromptOnly`, `consoleDecisionInterruptReturnsToThePromptOnly`; `ConsoleLeavingTest.promptInterruptPrintsTheHintOnce`, `aSecondInterruptReachesThePrompt`; `InterruptKeyTest` |
| TE-137 | minor | `ConsoleWebVerbsTest.webQrShowsTheValidityOfTheIssue`, `anExpiredCodeIsNotShownAsValid`; `PairingValidityTest` |
| TE-141 | minor | `ConsoleWebVerbsTest.webPairSendsTheLabelAndPrintsTheQrCode`, `PairingValidityTest.shellWebQrIssuesNoCode` |
| TE-143 | minor | `WebEnableLanTest.anyAnswerButYesOpensNothing`, `yesOpensAndShowsTheWayIn`, `aListenerThatDoesNotOpenIssuesNoCode`, `anOpenListenerWithoutAFingerprintIssuesNoCode` |
| TE-145 | minor | `WebEnableLanTest.aDevicePairedByAnotherVerbIsNoBrowserOfThisMachine`, `theDeviceWebOpenPairedIsTheBrowserOfThisMachine`, `theBrowserOfThisMachineIsFoundBehindAnotherDevice` |

Reviews: CodeRabbit reviewed twice (2026-12-23 14:14 UTC at `5d532d84`, 18:14 UTC at `8f89b7e6`), ten threads, all
answered and resolved. Review-body findings by my own count: 21 in the first body, 7 in the second, 28 answered in
two comments on the pull request; `review-gate` parsed 0 of them. Sourcery refused the size (5,427 changed lines over
its limit of 2,500). The first Sonar analysis listed eleven findings no local build showed (`java:S1845` six times,
`java:S1192`, `java:S5778`, `java:S3077`, `java:S2677`, `java:S135`); all fixed, none dismissed. A second fresh
reviewer read the review fixes after a merge conflict; its findings are in `24782d66`.

## Decisions taken without asking

- **A network listener whose certificate fingerprint the runtime does not report gets no pairing code.** The design
  tells the operator to check the listener by its fingerprint; the verb says so and ends with exit code 0, because
  the listener is open (`operator.web.enable_lan.not_reported`, also for a missing address).
- **A console never holds the network link.** `web enable --lan` shows the link with its fingerprint; what the
  console holds afterwards is the code just issued with the address of this machine, so `web qr` and `web copy`
  repeat neither link nor fingerprint. Stated in `doc/design/terminal-client/05-transcripts-entry.adoc` and
  `01-commands.adoc`. A further device on the network gets its link from `web enable --lan` again.
- A decision withdrawn with _none fits_ drops its held notice like an answered one (`04-console.adoc`).
- `web enable --lan` sends nothing before the yes: the port the question names is read from the machine
  configuration's file (default 7421). Only `web_listener_conflict` gets the port texts.
- The title "its CI wait is overdue" is the design's own text and was kept.
- The web app was changed although the spec excludes it (see Hypotheses).
- One pull request of 100 files, although the spec says to split near 90; the reviewer's limit is 100, and it
  reviewed the pull request.
- No attribution trailer on the commits and no footer in the pull request body, as this session was told.
- The timeout of 20 s per case in `pm-web-app` (project policy since #432) was not raised when
  `dev/components/+page.test.ts` exceeded it in three local gate runs under a load average of 30 to 132 (other
  sessions' builds). The same sources were green before and after and on CI; the red runs were not passed over
  but diagnosed by durations (the file takes 80 to 150 s on a quiet machine, 465 to 502 s in the red runs).
- A local Playwright failure (`chat.spec.js:83`, the first test to load the app from the cold dev server, 26 to 29 s
  against 20 s) was diagnosed as load; the two later runs passed (343 and 344 of them).
- After `main` moved by one skill document only (#943), it was not merged and the gate not repeated; the later
  source change of `main` (`36b7db59`) was merged with one conflict (a reformatted test table) and all gates ran
  again, a fresh review included.
- At the last head the quality gate ran as `verify -Ppre-commit` only: it rewrote one import order, which was
  committed without a further full `verify`. The web modules' unit tests and the Playwright suite ran in separate
  builds, because `-pl pm-web-e2e -am` does not build `pm-web-app`.
- Mock fixtures changed: `dev-1` is `paired_by: open`, `fully-onboarded.json` lists devices, `lan_port` 7421.
- Mock fixture rows of `MockRuntimeEngineTest` and the table of `ScenarioStateContractTest` stay literal, and the
  web lists of kinds stay hand-written beside their guard tests (answered to the reviewer).
- **Commits no reviewer saw**: `14f59670` (second-round fixes), `b1b09ee0` (merge of `main`), `24782d66` (fixes
  after the fresh review), `0d9758b6`, `11d8fe1f`. CodeRabbit's review was on record and handled; CI, Sonar and the
  merge queue checked them.

## Questions asked

None.

## Residue

For follow-up plans:

- **Daemon**: no request names the verb that issues a pairing code (Hypothesis b); the contract keeps one open code
  and has no event for a code another console replaced, so a console can show a replaced code until its own
  deadline.
- **PLAN-24, Deliverable 3**: the texts and keys of `observe_now` and `cancel_run`; until then the action menu of an
  overdue hold shows the act names as the runtime sends them. The mock has no scenario in which an overdue hold
  clears by itself with no request (`plan-overdue` of `doc/specification/runtime-model/05-mock-runtime.adoc`).
- On `TERM=dumb`, `Ctrl+C` in a decision the console opened ends the console with status 130; not caused by this
  plan's key handling (same with it switched off), not run at the base. The reproduction is kept as
  `.plan/temp/rb-33-console-notices-and-web-verbs/dumb-interrupt-reproduction.diff`.
- Only a verb that answers an interrupt gets the long wait for the interrupt key; the project selector and the find
  field get the short look, and a second `Ctrl+C` typed within that look is taken with the stray one.
- A `device.paired` that arrives late after a reconnect lets go of a still valid code (`web pair` issues one); a
  fresh-code line held during a long dialogue can be printed after its code expired (the line names its end).
- `PairingCode.validMinutes` gives 0 for a remainder below one millisecond; its one caller reads it right after the
  issue.
- PM-WATCH-CLI-3, owed to the milestone exit: `web copy`, `web qr`, `web pair` and `web enable --lan --yes` against
  the staged daemon in `pm-e2e`.
- Not built: a platform clipboard tool; Tab completion of `web copy`; coalescing of lost/back lines of a flapping
  connection during a long view. An epic's stalled, condition or integrity-hold notice names `plan <id>`
  (older than this plan). The mock's fingerprint has 17 bytes; its conflict message is English in German too;
  `web enable` always sends `--port` 7420.
- Tests of other plans: `WorkChatDialogueTest.oWithAWordThatNamesNoTargetIsAMessage` lets its runner thread end with
  an uncaught exception when the thread outlives five seconds; `TuiInputTest` does not fail when its driver thread
  throws. `pm-web-e2e/.audited-views.json`, written by the Playwright suite, is ignored by nothing.
- Branches of the new code no test reaches: `LanListenerOpening` (I/O failure while reading the machine
  configuration; an answer without `web`), `ConsoleWebVerbs` (a QR code that cannot be drawn), `ConsoleNotice` (a
  hold event without a scope).

What the runbook missed or got wrong:

- An Awaitility wait rethrows the uncaught exception of any thread of the JVM, and the test classes run
  concurrently: a test failed with the stack of another class's thread. All six waits of `pm-api` and
  `pm-operator` now call `dontCatchUncaughtExceptions()`.
- A commit made with `git add -A` while the Playwright suite ran took its generated cache file along (`0d9758b6`,
  taken out in `11d8fe1f`).
- With `-Pintegration-tests` the unit tests of `pm-operator` do not run; a targeted test run misses the tests that
  read an enum from another module (the web guard tests, the menu tables).
- `-pl pm-web-e2e -am` builds no `pm-web-app`, so the Playwright build alone does not prove the web app's unit tests.
- A second review arrives by itself after a push, and each round of fixes drew findings on the fixes; a merge of
  `main` during the reviews cost one full gate cycle each time.
