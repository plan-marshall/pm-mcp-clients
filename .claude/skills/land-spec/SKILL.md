---
name: land-spec
description: Implement one staged orchestrator spec in a single session and carry it to a merged pull request, with no merge confirmation and a landing message at the end. A short runbook for a capable model. Started by the user only, with the spec path.
user-invocable: true
disable-model-invocation: true
allowed-tools: Bash, Read, Edit, Write, Agent, Skill, AskUserQuestion
---

# Land Spec

Implement one staged spec until it has landed. For a capable model working in one session. The call names the spec and
the effort: `/land-spec <spec> effort=<level>`. `<spec>` is the path of the spec file. These are outcomes and gates; the
way there is yours. `AGENTS.md` and `CLAUDE.md` apply. Do not load `/plan-marshall` or the runbook lane skill; the
runbook-lane scripts named below are tools, not a workflow to follow.

Started by the user only. The spec is `plans/PLAN-NN-<slug>.md` of an orchestrator epic: objective, numbered
deliverables with `Skills:` and `Persona:` lines, "Done when", claim labels and an expected surface. A work package of
`doc/plans/` is not such a spec.

## Run on your own

Work until the pull request is merged and the landing message is filed. Do not ask for confirmation, not before
merging either: a `/land-spec` run merges its own pull request once its gates hold (`AGENTS.md`, _Git Workflow_). An approval the spec records counts; do not ask for it again. Decide
what you can, and put each such decision in the landing.

Pause and ask the user only for a real problem:

- a "Done when" you cannot meet as written;
- a rule that would have to bend;
- a standing rule that contradicts `AGENTS.md`: stop and report it, do not choose;
- a decision that is the user's: a new dependency or plugin, a version or release setting the spec does not approve,
  dismissing a Sonar finding;
- a required review you cannot obtain;
- a required check that cannot run because a service outside the project is down (_Gates_ 3);
- a failure you cannot fix.

Run the inbox read command before you ask: the answer may be there already.

Ask about a "Done when" as soon as you know that it cannot be met as written, at the latest when the findings of gate 2
are in, and submit a build first, so that it runs while the question waits. One run knew it before its pull request was
open and asked only when every gate was green: five merges landed on `main` before the answer, and every gate was passed
again.

## Tooling

Every script call is `python3 .plan/execute-script.py <notation> …`, from the main checkout. A verb's flags: `--help`.
Start every command with an explicit `cd`: the working directory of the shell moves between the main checkout and the
worktree from one call to the next. Give every path argument of a script call as an absolute path for the same reason: a
relative `--working-dir pm-web-app` of the npm call resolved against the main checkout, and `npm ci` and two test runs
ran there instead of in the worktree. A note of the harness that the working directory is now the worktree changes
nothing of this: `resolve` and the cleanup of _After the merge_ run in the main checkout (`resolve`, run in the
worktree, has answered `spec_outside_orchestrator`). The call that removes the worktree can end with an error about its
directory although every step succeeded, and the command after it is then not run: read the output and issue that
command again.

- CI and pull requests: `plan-marshall:tools-integration-ci:ci`, not raw `gh` commands (same merge queue). Bodies:
  `ci pr prepare-body` (`--for create|edit`) / `prepare-comment` (`--for reply|thread-reply`) with
  `--plan-id NO_PLAN --slot <body_slot>`, write the file it returns, then the consuming verb with the same flags. The
  consuming verb removes the file. An update of the body starts from the body `ci pr view` returns right before you
  prepare it, not from a copy you kept: a reviewer may have appended a section of its own (CodeRabbit's summary), which
  an older copy deletes. `ci pr view` gives the body as a block of indented lines below `body: |`, not on one line. Read
  the answer of the consuming verb before the next step: an update that failed, with the enqueue issued after it
  unchecked, has merged a pull request with a stale body.
- The one read `ci` cannot do is a workflow run that is not a pull-request check (the build and the snapshot deploy on
  `main`): read it with `gh run list` and `gh run view`, read-only. `ci checks rerun --run-id <id>` starts such a run
  again too.
- Builds: only as under _Builds_, never `./mvnw`. Never `install`: a compile check uses `compile`, so `~/.m2` receives
  no SNAPSHOT of this branch.
- Sonar: `plan-marshall:workflow-integration-sonar:sonar read_open_issues` for the open findings and
  `plan-marshall:workflow-integration-sonar:sonar_rest gate-status --project <key> --pr <N>` for the conditions of the
  quality gate. `read_open_issues` leaves out the message of a finding; `sonar_rest search --project <key> --pr <N>`
  gives it.
- Edit, commit and push only in the worktree. Never `git stash`. Never edit the spec or anything under
  `.plan/orchestrator/`. Never read a token or credential file.

## Setup

1. Read `<spec>` fully. When the path of the call does not exist in the main checkout, the spec is in the ledger
   worktree, at `.plan/local/worktrees/_orchestrator/<the same path>`; `resolve` (3.) names where it read the spec
   (`spec_source`), and its answer counts. Ignore its Hand-Off Command; translate "verify-at-outline" to "before you
   build on it". Count the files its surface and citations touch: a reviewer refuses a pull request above 100 files, so
   when the estimate passes it, plan the split now (code, tests and every document with new text first; the files whose
   only change is a version or a citation second). If the first part alone passes the limit, split it further by
   deliverable, each part under the limit and gated on its own. Count again before you add anything to an open pull
   request, and count what it draws in, as an index or the documents that link to a file you delete; when that passes
   the limit, leave it to a follow-up and name it under Residue. Leave the first part room: the fixes of a review add
   files, and a first part at 100 files has reached 108 after one review and needed a second split. Count once more
   whenever work is added after the split is planned: after the findings of gate 2, after every round of review fixes
   and after a message of the inbox that asks for more. A limit the spec names (as 90 files) replaces the 100. One plan
   passed its limit twice that way, by review fixes and by a message, and landed in three pull requests with three
   rounds of all gates. A split runs like this:
   - Do the whole work on the first branch. Then one commit returns the files of the second part to the state of
     `main`; keep their list and their diff in the progress directory.
   - Cut along commits, one per deliverable, and not along files when the parts share classes: parts cut by file did not
     compile on their own. Compile the first part with its tests before the push.
   - Where the deliverables share files, so that no commit holds one of them alone, cut by groups of files, and prove
     the cut before the gate build: on the first part, run the unit tests and the type check of every module it
     touches. A test that stays in the first part can need a file of the second. One cut of 87 files failed there in
     13 tests, and the cut that held was the third.
   - Before the first push, search the first part for what only the second one brings: links to its new files and its
     rows in a register or a traceability table. Two such leftovers have cost a commit of their own.
   - The first pull request passes every gate and merges. Its body lists each "Done when" it does not yet meet as
     `waits for part <n>`, and the review of gate 2 checks the diff against the others.
   - The second part is a new branch from `origin/main` in the same worktree, with the same body slot: apply the kept
     diff, pass every gate, merge.
   - The landing is filed once, after the last part. _After the merge_ prunes every branch of the plan.
2. `plan-marshall:runbook-lane:runbook_lane executor-skew`. `skew` means the executor is behind the lane. When
   `executor_version` and `lane_version` differ in their last number only, by at most 10, continue and name both
   versions in the landing (owner's decision of 2026-12-22). A larger distance, or a difference in another number:
   stop and tell the user.
3. `plan-marshall:runbook-lane:runbook_lane resolve --spec <spec>`. Take every value from it: plan id, worktree, body
   slot, progress file, landing file, reviewers and trigger comments, commit trailer, inbox commands, Sonar project key
   and wait budget. Its build timeout is not passed on (_Builds_). Stop if it does not report `sonar: configured`. Use
   its names unchanged: the inbox commands take the `sender_id` (`rb-<plan>`), not the plan id, and `review-gate` takes
   the `bot` value of `required_bots` (`coderabbit`), not the login of the account (`coderabbitai`). `spec_differ: true`
   says that the copy you were given and the one `spec_source` names differ: compare them, and name in the landing a
   difference that is more than wording. Its commit trailer is used only where the instructions of the session allow
   attribution lines: decide it before the first commit.
4. The main checkout must be clean. `git fetch origin main`, then
   `plan-marshall:workflow-integration-git:git-workflow worktree-create --plan-id <plan> --branch <feature|fix|chore>/<plan> --base origin/main`,
   and push the branch.
5. Run the inbox read command: now, before every question to the user, before you rerun a check that failed for a reason
   outside the change, and before merging. Answer every item. A decision of the user can arrive there while you work.

## Builds

Read `references/builds.md` before the first build and follow it: how a build is submitted, waited for and read, and
which timeouts it gets. _Builds_ below means that file. A build call gets a Bash timeout of 600000, its exit code is no
result, and you never stop a build you did not start.

## Rules

Read `references/evidence.md` before you write the first test or fix, and again before you fix a review or Sonar finding:
when a test counts as evidence, what the pull request body and a reply may claim, and how a defect is searched for in
the other modules. Evidence is something you ran and read.

- Meet every "Done when" as written by the time the plan has landed; a split (Setup 1) defers one to a later part,
  never drops it. Do not merge, narrow or reword one.
- Confirm or refute every HYPOTHESIS by reading code, and record `file:line`. A premise of the spec that is false is
  corrected in your work and named in the landing; it is not a reason to stop.
- A result shape the spec fixes is closed: when a reviewer asks for a member it does not have, do not add it. Answer the
  finding with that reason and name it in the landing's Residue; the shape changes in the specification first.
- Keep the progress file current: decisions, evidence, what is done. After a restart or a compaction, read it.
- Before a deliverable, load the skills and the persona its `Skills:` and `Persona:` lines name
  (`plan-marshall:persona-<name>`). Note in the progress file which are loaded and which are still to load: after a
  compaction the rest is easily forgotten.
- Every concrete implementation follows the project skill `traced-implementation` (`AGENTS.md`, _Specifications and Documentation_): update
  the specification, implementation watch and traceability of `doc/` with the code, and the documents it names
  elsewhere in their own pull request. That pull request is made in its repository's own checkout, passes that
  repository's gates and merges before the landing, which lists it under Deliverables. If that skill's target cannot
  be read, ask the user.

## Gates

1. Build with `"verify -Ppre-commit"` (the canonical `quality-gate` of `resolve` omits the profile). A green run that
   rewrote nothing is the gate: the profile adds the license headers, OpenRewrite and a Javadoc check to `verify` and
   skips no test, so it compiled and tested the head. When it rewrote a file, review it and commit it, then build with
   `"verify"`, the full verify `AGENTS.md`, _Build_ asks for after a resulting diff: OpenRewrite runs after the compiler
   (phase `process-test-classes`), so the rewritten sources were not compiled or tested. Commit your change before each
   run, so that `git status` shows only what the gate rewrote. Whether it rewrote one is read from `git status` in the
   worktree, after every run of this gate and before the push: a green run has reindented a single wrapped line of a
   test, and a head pushed without that rewrite costs one more push and one more run of the checks. When `pm-web-app` or
   `pm-web-e2e` changed, also build `"verify -Pe2e -pl pm-web-e2e -am"`. When the spec names a port block (`AGENTS.md`,
   _Ports_), add `-Dpm.mock.webPort=<mock> -Dpm.web.port=<app>` to the goals: the build server drops environment
   variables. An assigned port already in use is a blocker. Without a block, a mock or app server already answering on
   the default port is reused by the suite. In both cases, if this run did not start the server, pause and ask the user:
   never stop it and never take another port. All green at the head. Before every run of this gate,
   `git fetch origin main` and merge it when it moved as gate 6 says, so that one run of the builds covers your change
   and the merge.
   - `verify` runs no integration test (`*IT`), with or without `pre-commit`; the checks of the pull request do. When
     the change touches what an `*IT` covers (a text, prompt, key or exit code of a packaged client, a scenario or
     route of the mock), run those of the module before the push: `"verify -Pintegration-tests -pl <module> -am
     -Dsurefire.failIfNoSpecifiedTests=false -Dtest=NoSuchTest -Dfailsafe.failIfNoSpecifiedTests=false
     -Dit.test=<pattern>" --timeout 1800`. The `-Dtest` that matches nothing leaves out the unit tests, which this gate
     has run. Read the count at the end of the log. An `*IT` that still typed an old key and expected an old text
     failed only in the checks, which cost another round of them.
   - A rewrite of whitespace alone needs no further build: when `git diff -w` shows nothing and no changed line lies in
     a string literal, a text block or a resource file, commit it and go on, since the compiled code is the same. Most
     rewrites are of that kind, the indentation of a wrapped line.
   - A browser test that fails in a gate run is read before the build runs again: the error, the line and the page in
     its `error-context.md`. A timeout in a step the change cannot reach, as the wait for the pairing in a test's
     setup, on a loaded machine (`uptime`, `build_server queue`) is no finding: run the gate again and name the test,
     its line and the load in the pull request body and under Findings of the landing. The suite has failed in another
     test on each of three runs of one head at a load of 13 to 33, each time with every other test green. The same
     test twice, or a failure in what the change touches, has a cause to find first. Compare with the runs of other
     worktrees before you call a test unstable: a test that fails in your worktree only is yours.
   - Look at rewritten comparisons of floating-point numbers: `!(x > 0.0)` became `x <= 0.0`, which lets NaN through, in
     two classes. Write `Double.isNaN(x) || x <= 0.0`, which keeps the meaning of the original, with a test for NaN.
   - Fetch and read `git log --oneline HEAD..origin/main` in a call of its own, merge it when it moved, and submit the
     build in a later call: a call that fetched, counted and built in one chain started a build of 11 minutes on a head
     already behind. The same holds before every push: a chain of fetch, log and push sent out a head that `main` had
     passed in between, and the merge after it cost one more round of the gates, about 50 minutes.
2. Have one fresh agent, with `plan-marshall:persona-code-reviewer` loaded, check the diff against every "Done when" and
   against the Sonar rules gate 5 lists as shown by no local build. When the change adds state that is kept from one
   call to the next, ask it also for every place that state is dropped or rebuilt, and for what each leaves behind when
   a call ends early. It reports and does not edit. Fix what holds.
   - Run this review before the first full build of gate 1, on a commit whose module tests are green: its findings
     change the head, and a build made before them is spent.
   - When the change adds a rule that refuses something (lint, an architecture test, a validation), ask the agent also
     for inputs that mean the same and pass: another case or unit, an escape, a computed value. Each is planted in a
     test, and seen to pass the rule before the fix.
   - A further review the spec asks for before the merge, as one by a security expert, runs here too, by an agent of its
     own. When its findings change code, the same agent reads the changed lines once more before the pull request opens:
     the fixes are new code that no such review has seen. One run made that second reading at the final head only; its
     three notes on wording cost a commit and a further round of all gates, about 50 minutes.
3. Open the pull request (`ci pr create`). The body lists each "Done when" with its evidence. Wait for the checks (`ci
   checks wait --timeout 540`; an answer of `deadline_exceeded` with `last_status: pending` is no failure, the checks
   take longer than one wait: call it again). A check that failed for a reason outside the change, as a download from
   Maven Central did on an HTTP 429, is run again once (`ci checks rerun --run-id <id>`) and named in the landing; a
   second failure has a cause to find. When that cause is an outside service that is down (the JDK download of
   Adoptium was) and the check is required, do not run it again and do not change the build to get around it: finish
   what does not need the check, then pause and tell the user which check, which service and what the service says
   about it. A required reviewer may start on its own when the pull request opens: post its trigger comment (`ci pr
   reply`) only when neither `ci pr reviews` nor its status comment shows a review by the time the checks are done and
   the fixes of the first Sonar read (below) are pushed. A trigger on top of a review that had already started was
   answered with the rate limit. Make the first Sonar read of gate 5 as soon as the checks are done and fix what it
   lists before you trigger a reviewer: the first analysis has listed findings on a head whose local builds were
   clean, and a review of a head that then changes is spent.
   - No checks at all on a new head mean a conflict with `main`, on which the workflows do not start: read `mergeable`
     of the pull request and merge `main` (6.) instead of waiting.
   - A job that runs far longer than its earlier runs hangs or is slow: cancel its run and, when the cancel has no
     effect, force it (`gh api -X POST repos/plan-marshall/pm-mcp-clients/actions/runs/<id>/force-cancel`), then use the
     one rerun. Before it, read the log of the job, and in it the gaps between the times, before you look for a
     deadlock: `gh api --allow-escape-sequences repos/plan-marshall/pm-mcp-clients/actions/jobs/<job id>/logs`, a 404
     until the job has ended, which took five minutes after a cancel. One job cancelled at 41 minutes, which takes 12 as
     a rule, had lost the time where Maven resolves dependencies; another ignored the cancel and left no log.
   - When the reviewer did start on its own, fix its findings and those of the first Sonar read in one push.
   - The label `skip-bot-review` stops the automatic review of a required reviewer too, and it does not lift the
     required review: a spec that asks for the label still needs it. CodeRabbit then reads as `SKIPPED` in
     `ci checks status` and never starts on its own. Post its trigger comment as soon as the checks are done and the
     findings of gate 2 and of the first Sonar read are fixed and pushed, without waiting for a review to appear, unless
     its status comment shows a review of that head running already; a trigger that met the rate limit has cost 40
     minutes.
   - When a test fails that your change does not touch, look first whether other branches and the merge queue fail in it
     too (`gh run list --limit 25`). If they do, the cause most likely lies outside every one of them, in what they
     share, and a rerun alone rarely helps. Look first for a new build of a `SNAPSHOT` dependency from outside this
     repository, and compare its time with the first failed run. One such build stopped every branch within two minutes
     and held a finished pull request for about an hour. A local gate that was green shortly before proves nothing here,
     because it can have run with the build before: run the tests of the failing module again.
   - A broken `main` stops every session, so several may repair it at once. Before you write a fix, look through the
     open pull requests and ask the running sessions (`ListAgents`, `SendMessage`) whether one of them has it, and say
     that you take it when none does. Look again before each further step: one run made a pull request of its own and
     waited for its review while another session merged the same repair. Where the fix lies outside the surface of the
     spec, ask the user first, and name both choices, the fix and the wait.
4. Reviews: read `ci pr comments` and `ci pr reviews` after every push. Fix or answer, then resolve, every comment
   (`ci pr thread-reply` before `ci pr resolve-thread`). **Read every review body yourself**: `review-gate` counts
   inline threads and some findings, not every kind; it has reported 0 for review bodies that held findings. A body is
   the entry of the kind `review_body` in `ci pr comments`; `ci pr reviews` lists reviewer, state and time only. Answer
   each body finding in a comment on the pull request (`ci pr reply`). Take the landing's `review_body_findings_total`
   from your own count, and say in the landing where the gate's figure differs. A `--disposition` of `review-gate`
   (`"{reviewer} {section} {id} — {sha|reason}"`) attaches to a finding the gate parsed, and only under the section and
   the id the gate gave it (`minor minor-1`): run the gate once without a disposition and take both from its list
   `undisposed`. For a finding it did not parse, the comment is the record. The `unresolved` of `ci pr comments` is no
   count of threads: it counts the review bodies and the comments on the pull request too, and has read 6 with every
   thread resolved. The open threads are `unresolved_review_threads` of `review-gate`.
   - Before you follow a comment that asks for another wording or behaviour, look for the place in the sources the plan
     implements: the spec, the design documents and the finding itself in the assessment or report the spec cites, not
     the spec alone. Where they ask for what the change does, keep it and answer with the place. A comment followed
     without that look undid a finding of the plan, in the design documents too, and cost a pull request of its own.
   - Post the replies one after the other, never in parallel: parallel ones ended in a pending review, which nobody else
     sees. The error names its id; `ci pr submit-review --review-id <id>` publishes it.
   - Resolve a thread only after the reviewer has answered your reply, and read that answer: three fixes in threads
     resolved right after the reply were incomplete, which cost another round of the gates. When no answer has come by
     the end of one `ci pr wait-for-comments`, resolve the thread, and read a later answer all the same.
   - After a push, trigger a required reviewer again if its last review predates the head, unless `resolve` marks it
     `review_complete_after_handling` and its review is on record. When you merge on such a review, name in the landing
     the commits no reviewer saw. A spec that asks for the reviews of the final head is stricter and wins: then, unless
     its review of that head is on record, trigger the review again after the last push and wait for it, whatever
     `resolve` says.
   - `ci pr wait-for-comments` (never `sleep`) returns as soon as a reviewer changes anything, its status comment
     included: whether a review arrived is read from the times of the reviewer's own entries in `ci pr reviews`. Your
     replies in a thread are listed there too, as reviews of the account that posted them.
   - Rate limit: wait as long as the reviewer's message says, or 90 minutes when it names no time. `wait-for-comments`
     lists the reviewer under `rate_limited_bots`: the wait is `eta_seconds` from `written_at`, the last edit of its
     status comment and not its creation, and `stale: true` says that it has passed. Trigger again only once it reports
     `stale: true`: a trigger two minutes before the end of the wait was refused again. Never merge without the required
     review; after three tries, ask the user.
   - A required reviewer that refuses the size: split the pull request (Setup 1). An optional one that refuses it
     (Sourcery, by changed lines) is named in the landing and is no reason to split.
   - A reviewer also answers in a thread you have resolved, often within a minute, and `review-gate` counts that thread
     as handled: it has reported `all_handled` while such a reply said, rightly, that a fix was incomplete. After every
     push and once more right before `ci pr merge-queue`, list `ci pr comments` without `--unresolved-only` and read
     every reply of a reviewer that is newer than your last answer in its thread. A reply that holds is a finding like
     any other.
   - `review-gate` can keep a thread you answered and resolved as `thread_concern_remains`: it reads the last comment of
     the reviewer in the thread, and an edit of its first comment ("Addressed in commit …") does not count. Ask the
     reviewer in the thread (`@coderabbitai`) to verify the commit; its answer clears the gate.
   - CodeRabbit's review body holds findings that `review-gate` has counted as 0 in its sections "Architecture Findings"
     and "Additional comments", the second within "Inline Comments" although no thread exists.
   - A review of CodeRabbit without a finding leaves no entry in `ci pr reviews`. Its status comment shows it: the line
     "Last reviewed commit" names the head, and the check `CodeRabbit` reads as passed and not as skipped. Look there
     before you take the review for missing and trigger it again.
   - A reviewer that reviews every push (CodeRabbit) posts a new review about ten minutes after each one. Its body holds
     findings on the whole change, not only on the push, and findings it was answered on before. Read it before you
     start a long build for that push: a fix it calls for then shares the run with the one you pushed. Answer a repeated
     finding by naming the earlier answer.
   - Collect every fix of a review, wording included, into one push. With a limit of one review per hour (CodeRabbit)
     and a spec that asks for the review of the final head, each further push can cost up to an hour.
   - CodeRabbit's rate limit holds for the whole account, one included review per hour, so a review of another session's
     pull request uses it up too: two refused triggers cost about two hours.
   - A finding that a guide or a recipe leaves out a step is searched for in the whole document, before the fix is
     committed: have a fresh agent compare every step with the code that does the same, and check the corrected text
     once more. Two reviews in a row named one gap each, and each cost a round of all gates; the comparison then found
     24.
   - The fixes of a review are new code that nobody has read as a whole. When they change behaviour, however few the
     lines, have one fresh agent review the commits since the last full review, as in gate 2, once the tests of their
     modules are green and before the build of gate 1 and the push. Eight hundred lines of fixes, reviewed only after
     that build had started, held three major findings: they cost another round of all gates. The fixes of seven minor
     findings, 350 lines read in two minutes before the push, held three more cases of one of them.
5. At the final head, with all checks green:
   - `runbook_lane review-gate --pr-number <N> --required-reviewer <bot>` (once per required bot, one `--disposition`
     per review-body finding) reports `merge_allowed: true`.
   - `plan-marshall:workflow-integration-sonar:sonar read_open_issues --project <key> --pr <N> --ce-wait-timeout
     <seconds>` answers `0` open (issues and hotspots). Fix every finding; you never dismiss one. `undecidable` or a
     failed read is `unknown`, never `0`, and blocks the merge.
   - **A pull request without code has no Sonar result**: CI skips the analysis for a change of documents only, and
     `read_open_issues` then answers `undecidable` for good. Record `n/a`, which blocks no merge, when both hold
     at the final head: `ci checks wait` lists `build / sonar-build` as skipped while `build / check-changes` and
     `build / conclusion` passed, and the pull request changes `.md` and `.adoc` files only
     (`gh pr diff <N> --name-only`). In every other case a missing result stays `unknown`. One run had no such rule and
     had to ask the user: `main` moved during the four hours until the answer, and the build had to run again.
   - **The Sonar quality gate can fail with 0 open findings**: new code must meet its conditions, coverage above all
     (`sonar_rest gate-status`; the check `build / sonar-build` fails with it). The ratings are conditions too: one open
     finding of the type bug fails `new_reliability_rating`, also at a coverage of 100 %. Meet a failing condition with
     tests that assert a result of the branch they cover; list the branches you could not reach with an input in the
     pull request body. Do not dismiss, narrow or lower anything. Duplicated lines are a condition as well
     (`new_duplicated_lines_density`, above 3 % of the new lines): the same opening lines added to several classes fail
     it in a small pull request. Give them one method.
   - Sonar can report a rule on a line the pull request did not change, in any file it touches, and it counts a
     renamed line as new code. So look before you push, not after:
     - An unused `catch` parameter, try-with-resources variable, pattern variable or lambda parameter is `java:S7467`
       or `java:S1481` and is fixed with the unnamed variable `_` (the owner's decision of 2026-12-21; no question
       needed). The fix has follow-on rules: an unnamed resource is declared with `var` (`java:S7466`; a method
       reference then takes its type from a cast), and an unnamed record component names no type (`java:S7475`)
       only where its type is the component's declared type; a type that narrows the match stays
       (`case Wrapper(String _)`, never `case Wrapper(_)`). Fix all of them in the touched files before the first
       push.
     - Each `catch` clause renamed this way is a new line to cover. Predict the condition locally: build with
       `"clean verify -Pcoverage"` (JaCoCo appends to the data of earlier runs; the profile also checks the 80 %
       minimum of each module) and compare the changed lines of the main sources with the report
       `target/site/jacoco/jacoco.xml` of each module.
     - A file you touch later, a test file for the coverage included, brings its own findings into the pull request.
     - So does a fix: hold the lines you write for a review or a Sonar finding against the list below as well. Two new
       findings, one of them of the type bug, came from such fixes and turned the quality gate red. The two that
       return most are `java:S1192`, when a fix repeats a text of a message a further time, and `java:S1845`, when a
       new record component gets a constant of its name in capitals (`UNMEASURED` beside `unmeasured`; write
       `FIELD_UNMEASURED`). Each cost a push and a round of the checks in one plan, the first of them at a head that
       was ready to merge.
     - No local build shows these:
       - `java:S5778`, a lambda of `assertThrows` with more than one call that can throw: build the arguments before
         the lambda, so that it holds the one call.
       - `java:S3776`, cognitive complexity, and `java:S1141`, a `try` within a `try`: give the part a method of its
         own.
       - `java:S107`, more than seven parameters: give those that belong together a record.
       - `java:S1845`, two members whose names differ in case only, such as a constant `ID` beside a component `id`.
       - `java:S2583`, of the type bug, a null check on a value whose type says it is never null: read a value that
         comes from outside the module through a function typed `@Nullable`.
       - `java:S8491`, a Javadoc comment with no declaration below it, which a method or a constant inserted between a
         comment and its declaration leaves.
       - `java:S1192`, a string literal repeated in one file: give it a constant.
       - `java:S4144`, two methods with the same body, also two parameterized tests that differ in their values only:
         make them one test, or give each the shape its case needs.
       - `java:S1117`, a local variable with the name of a field: rename the variable.
       - `java:S4449`, a value that can be null passed to a parameter that is not `@Nullable`, and `java:S2637`, null
         where the type says never null: check the value before, or declare `@Nullable` where null is meant.
       - `java:S127`, a loop counter changed in the body of its `for`: use a `while` loop.
       - `java:S1643`, a string put together with `+=` in a loop: use a `StringBuilder` or a joining collector.
       - `java:S2677`, a `read` whose result is not used: use the result.
       - `java:S2692`, `indexOf(…) > 0`, which leaves out a match at the start: compare with `>= 0` or `== -1`, or say
         with another method that the start is meant to be left out.
       - `java:S9068`, `@Singleton` on a bean or a producer: use `@ApplicationScoped`, or, where the type takes no
         client proxy (a record, a final class) or must exist at start, keep `@Singleton` and give the reason in a `//`
         comment on the line above the annotation.
       - `java:S5738`, a use of an API that is deprecated for removal, as `io.quarkus.arc.DefaultBean` is: move to its
         replacement.
       - `java:S5998`, of the type bug, a regular expression that repeats a group: check the form with a character class
         and plain string tests.
       - `java:S6916`, an `if` inside a `case` of a `switch`: a guard (`case … when`), or the conditions without a
         `switch`.
       - `java:S1130`, a `throws` clause for an exception the method cannot throw, as `throws Exception` on a test:
         remove it.
       - `java:S6213`, a lambda parameter or local variable named `record` or another restricted identifier: rename it.
       - `java:S1871`, two branches of an `if` or a `switch` with the same body: join their conditions.
       - `java:S6126`, a concatenated string of several lines: write a text block.
       - `java:S6885`, `Math.max` around `Math.min`: use `Math.clamp`. Its first parameter is a `long`, so an `int`
         subtraction passed there is `java:S2184`, of the type bug: cast one operand,
         `Math.clamp((long) a - b, low, high)`.
       - `java:S135`, more than one `break` or `continue` in a loop: give the body a method of its own that answers
         whether to go on.
       - `java:S3457`, a `\n` in a format string: where the text needs `\n` on every platform, join the lines
         (`String.join("\n", …)`) instead of formatting them.
       - `java:S8786`, a regular expression that backtracks, such as `\s*(.*)`, where both parts match the same
         characters: drop the first and strip the group in code.
       - `java:S6218`, of the type bug, a record with an array component: give it a list, or `equals`, `hashCode` and
         `toString` of its own.
       - `java:S3077`, of the type bug, a `volatile` field of a type that is no primitive: keep the object in an
         `AtomicReference`, or do without the field.
6. If `origin/main` moved in a path outside `.plan/orchestrator/`, or the pull request reports a conflict, merge it into
   the branch and pass gates 1 and 3 to 5 again, and gate 2 as well when the merge needed a conflict resolved. A move
   confined to the orchestrator ledger needs no merge: it brings no source, and the merge queue builds the merge. Read
   `ci pr comments` and `ci pr reviews` once more and run `review-gate` again right before you enqueue; anything new
   goes back through gate 4. Then `ci pr merge-queue --pr-number <N>` and
   `ci pr wait-for-queue-settle --pr-number <N> --timeout 540`, until it settles `merged`. A `settle: timeout` with the
   pull request still in the queue is no failure, another pull request may be ahead of it: call it again. Confirm with
   `ci pr view` that the state reads `merged` with a merge commit. If the queue drops it, find out why, fix it, pass the
   gates again and enqueue again.
   - After a merge of `main`, read what it changed in the main sources of the modules your change calls, also when it
     merged without a conflict and every test stays green: a default or a contract that changed there can take the
     reason from a decision of the plan.
   - Gate 1 after such a merge is the same as before it, with the builds the rules add: a green quality-gate run that
     rewrote nothing takes no plain `verify` on top.
   - One case needs no new run of gate 1: the pull request holds only files below `.plan/orchestrator/`, as a report
     does, and outside that directory `main` moved by `.md` and `.adoc` files only
     (`git diff --name-only <head of the green run>...origin/main -- . ':!.plan/orchestrator'`). Merge `main`, let the
     green run stand, name its commit in the pull request body, and pass gates 3 to 5 again. When the report cites a
     document that moved, compare the two first. Any other file, a text catalogue or a version included, asks for the
     build. In one run documents on `main` twice asked for another full build, each with its wait for a free machine.
   - `main` can move faster than a full round of local builds: it moved three times in one run, and each time the builds
     started again. So when the head before the merge had passed gate 1, push the merge as soon as the tests of the
     modules it touches are green, and run gate 1 beside the checks and the review. Enqueue only when gate 1, the checks
     and gate 5 are all met at that same head; a file gate 1 rewrites or a failure it finds is a new head.
   - After every merge of `main`, look for an ADR number taken twice: git reports no conflict for two files of different
     names. This lists them:
     `git ls-files | grep -E 'doc/adr/[0-9]{3,4}-[^/]*$' | sed -E 's#^doc/adr/([0-9]{3,4})-.*#\1#' | sort | uniq -d`.
     Give your own ADR the next free number and correct its heading and every citation of it, the text of the links
     included; the citations of the other ADR of that number stay. Look once more after your own merge: two pull
     requests in the queue at the same time can still take one number, and the later one is then renumbered in a pull
     request of its own.
   - When the queue drops it for a reason outside the change, as a run cancelled at the time limit of its job while
     Maven still downloaded, before any test ran, nothing is fixed: enqueue again, and pass the gates first only if
     `main` moved.
   - Before the last run of gate 1, ask the sessions that merge into this repository (`ListAgents`, `SendMessage`) to
     merge nothing outside `.plan/orchestrator/`, nor a change to a file of yours, until your pull request is merged.
     Say how long it takes, let an urgent change of theirs go first, and write to them when yours is merged. Three
     merges in one evening each cost a round of the gates.
   - A message of another session reaches you only when a tool call returns, so during a wait of nine minutes it lies
     unread. Answer it in the same turn, before the next wait. When your time changes, as after a failed gate run,
     write the new one unasked, with the reason, and write when you enqueue, not only when it has merged. A session
     that heard nothing for 20 minutes started a gate of its own, which the merge then made worthless.
   - When two sessions are ready at about the same time, the one whose checks, review and Sonar are done goes first,
     and the other merges `main` once after it. Agree that in one exchange; an order that is open costs both a round.
7. This repository has no release workflow: the merge deploys SNAPSHOT versions to the organisation's registry.
   Never change the `release` block of `.github/project.yml`, a deployment target or the registry (`AGENTS.md`,
   _Publishing Only to the Organisation's Registry_).

## After the merge

1. Do what the spec asks for after a merge. Then, from the main checkout: `git worktree remove <worktree>` (never with
   force), `git-workflow prune-local-and-remote-ref --project-dir . --head <branch>` for every branch of the plan,
   `git-workflow switch-and-pull --project-dir . --base main`. Never `git branch -D`. When a step refuses (for example a
   worktree with ignored content), clear only generated content of this run and retry once; what still remains sets
   `cleanup_owed=true` and is named under Residue. When the main checkout is on a branch that is neither `main` nor one
   of this plan, another session works there: leave the checkout as it is, skip `switch-and-pull` and name that in the
   landing.
2. Read the workflow runs of the merge commit on `main` until they are done (`gh run list --branch main`): the merge
   queue being green does not make them green, and a failed `Maven Build` skips the snapshot deploy. A run that is
   missing right after the merge may not exist yet: list them again after a minute, and once more after five, before you
   take the list as complete. Read the log of a failed run. A failure your change caused is yours to fix, in a pull
   request of its own that passes the gates. One from outside the change (an unstable test, a service that is down) is
   run again once, and once more when the second failure has another cause outside the change; do not wait for a service
   that stays down. An unstable test is named under Residue with its cause as far as you read it. File the landing in
   either case: a build still red and a snapshot not deployed stand first under Residue, and in what you tell the user.
3. Run `resolve` again for the current stamp. Write the landing file and send it with the inbox write command. It
   starts with this block, then short sections: Deliverables (with every pull request of the plan), Hypotheses,
   Findings, Decisions taken without asking (the commits no reviewer saw among them), Questions asked, Residue (what
   this runbook missed or got wrong, and what you left for a follow-up).

```landing-facts
schema=landing-facts/1
plan_id=<sender_id>
epic=<slug>
pr=#<N, the one that completed the plan>
merge_state=merged
cleanup_owed=<false|true, from the cleanup result>
deliverables_total=<n>
deliverables_done=<fully met>
total_tokens=unknown
harness=claude
model=<your exact model id; every model used, comma-separated>
effort=<the effort named in the call; not-named when it names none>
plugin_version=<from resolve>
steps=setup:done,implement:done,build-gate:done,self-review:<clear|budget-exhausted>,pr:done,reviews:done,merge:done
unresolved_review_threads=<from review-gate>
review_body_findings_total=<your own count>
review_body_findings_handled=<your own count>
sonar_open_new_issues=<measured count|n/a without code (gate 5)|unknown>
```

4. Validate it: `plan-marshall:plan-orchestrator:orchestrator inbox landing-check --slug <slug> --message <name>`.
   The check counts `unknown` as missing: only `total_tokens` may be reported (the user reads the usage before and
   after the run). A `surface_delta` of `unmeasured` in its answer is no missing key.
5. Last, tell the user what the run taught that would improve this runbook, `AGENTS.md` or `CLAUDE.md`: each point with
   what it cost. Apply it only when the user asks, on a `chore/` branch.
