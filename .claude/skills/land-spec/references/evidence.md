# Tests, evidence and fixes

Part of the `land-spec` runbook (`../SKILL.md`).

- A hypothesis about what the JDK or a library does is confirmed by a run, not by reading, and by a run on every Java
  version the CI builds, not on the local one alone. The same holds for a test that asserts such behaviour. A test of
  the module that runs on each version is such a run. The request timeout of the JDK client bounds a stalled response
  body from Java 26 and not on Java 25: a run found that before the fix was written. A second such difference was found
  only by a later Java version in CI, which cost a push and a round of the gates.
- Evidence is something you ran and read. Where a fix needs a test, see the test fail without it first: write the test
  and run it before the fix. Read why each test fails: only the assertion the fix is to meet counts, not an error of the
  test itself (a wrong cast, a wrong literal), which is corrected and run again before the fix. This holds for the
  browser tests of a "Done when" too. When the fix is there already and you disable it for that run, note in the
  progress file which files you are about to put in that state before you change them, and remove the note when they are
  restored: after a compaction or a restart nothing else says that the sources are not the ones to commit. A restart
  that finds the note restores those files before anything is committed. Restore them only when that build has a
  terminal result: a call that returned `running` has a build behind it that may still wait in the queue, and it then
  tests the restored sources. One such run proved nothing and was made again.
- When a "Done when" compares durations, measure the base and the head one after the other, on the same machine under
  the same load, and not the base at the start of the run and the head at its end: the same build of the same commit
  took 131 s in the afternoon and 91 s in the evening, so the base had to be measured again.
- A test that asserts that something does not happen (no further retry, no second request) waits for a signal that comes
  after the point where it would have happened, tied to the code under test. A log record is no such signal for what the
  code does after it: the record of a retry is written before its pause is scheduled, and a test that took it as the
  proof could pass too early. It cost a commit and another round of builds and checks. To test the signal, put a stall
  between the two steps, remove the guard and see the test fail.
- When a test stays green although you disabled or changed what it guards, check first that the change alters the
  behaviour at all, before you call the test too weak: a first change of the code under test had no effect, which cost a
  run of the tests. A guard whose removal changes nothing a caller can see is named as such in the landing.
- A value a test expects from a library or a tool, such as the class of an exception or the number of calls it makes, is
  read from a run before it is asserted: write the assertion, run the test, and take the value the run shows when it is
  the right behaviour. Two guessed values have cost a run of the tests each.
- Evidence holds for the pull request body and for every reply too: check a commit id against `git log` and a statement
  about behaviour against the code before you post it, one about a tool outside the repository against a run of that
  tool, and bring the body up to date after every push. A count is such a statement: take the number of keys, routes or
  tests from a command that counts them, not from memory.
- A document that must name the pull request before it exists, as a line that names the fix does, takes the next free
  number: the highest number among issues and pull requests plus one
  (`gh api "repos/plan-marshall/pm-mcp-clients/issues?state=all&per_page=1" --jq '.[0].number'`). Compare it with the
  number `ci pr create` returns, and correct it in the next push when another pull request took it.
- A defect you fix, your own find or a reviewer's, is searched for in the rest of the spec's modules. Fix every place
  with the same pattern in the same pull request; leave one as residue only when it would break the file limit.
- A lock order, stated by the spec, an ADR or you, is checked against every place that takes one of the locks, also in
  the classes called while a lock is held. A deadlock fix and its ADR rested on an order another class broke at every
  start: it cost a major review finding, a second design and another round of all gates.
- A fix that adds a path of its own is new code: test it as you test the first version, with a repeated call, a write
  that stopped half way and a neighbour it cannot read. A lookup added for one finding answered a half-written entry as
  complete and failed on an unreadable one: it cost a further review and another round of all gates.
- A fix for a review finding is held against the sentences of the spec and the specification that govern the lines it
  changes, before it is committed, with a test for the case they name. When it changes behaviour, search the Javadoc,
  the ADRs, the developer documentation and the specification for the old rule and correct every place in the same
  commit. One fix broke a rule of the spec, and another left the old order in a Javadoc comment and an ADR: each cost a
  further push with all gates.
