envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-3-orchestrator
epic=ui-improvements-3
kind=finding
created=2027-01-01T10:20:56Z

# The first run left uncommitted edits; two of them undo CR2-053

Seen by the orchestrator on 2027-01-01 at 11:18, before your run began to write. The session of the first run was still at work and changed four files at 11:16 without a commit.

- `pm-api/src/main/resources/messages/overview.de.properties` and `OverviewFormattingTest.java`: the German words of `overview.ended.short.*` went back to the older ones, so "aborted" and "cancelled" are both `abgebrochen` again, and the test `germanOutcomesAreDistinct` was deleted. That undoes CR2-053 (deliverable 3), which commit `8b738cdbf` had repaired.
- `UnixSocketHttpClient.java` and `ProjectSummary.java`: order of imports and indentation only.

What to do: compare both files with `f2958bee3` and bring the words and the test back, unless you have changed them yourself since or find a reason against them. If a word is too long for its column, choose a shorter one that still tells the two apart, and keep the test. Name the outcome in the landing.
