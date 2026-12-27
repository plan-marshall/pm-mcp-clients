envelope_version=1
sender_type=plan
sender_id=rb-ui3-2-marshal-bear-model
epic=ui-improvements-3
kind=landing
created=2026-12-27T22:54:13Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-2-marshal-bear-model
epic=ui-improvements-3
pr=#1011
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=19
review_body_findings_handled=19
sonar_open_new_issues=0
```

# Landing: the marshal as a Blender model (PLAN-UI3-2)

## Deliverables

Two parts, because one pull request may hold at most 90 changed files.

- Part 1, #1007 (merge commit d0bb044fd): the model, breeding, eight poses, the picture files with their check, the wave trial and the documents.
- Part 2, #1011 (merge commit 7d2a597f1): the app draws the default marshal, the earlier picture is removed, the documents name plan-marshall as the maker.
- Documentation repository, plan-marshall-documentation #298 (merge commit 50fca0eab): `doc/resources/planmarshall.png` is the new marshal. The README of `plan-marshall-mcp` shows that file.
- After the plan, on the operator's word: pm-mcp-clients #1013 (removes the texts for an image tool) and cuioss/plan-marshall #2219 (the picture of its README): merged as 2319826aa and 8618bc1bb.

The operator accepted the figure (number 29), all eight poses, the default marshal `source` and two spare poses (`thumbs-up`, `hat-off`) on 2026-12-27.

The binding of poses to places is not part of this plan: every place shows the default marshal until the later plan decides.

## Hypotheses

- One set of values reaches from the bear to a guinea pig: confirmed, candidates 1 and 6 of the first generation come from the same files. The operator then dropped the guinea pigs.
- The clothes bend without cutting through each other: confirmed for the two hardest poses (`confused`, `access-ended`) in deliverable 1. The final parts lie in layers of a fixed order (`doc/resources/mascot/scripts/model.py`).
- A `2x` full figure stays below 60 KB: confirmed, the largest file has 41 KB (`mascotFiles.test.ts` holds the cap).
- Safari shows an animated WebP with transparency: confirmed in its engine, not in Safari's own window.
- The files lie in `doc/resources/mascot/scripts`, `images`, `blend` and `doc`, by the operator's wish, not flat as the spec's surface lists them. There is no `rig.py` or `render.py`: `limbs.py`, `stage.py` and `files.py` hold that work.

## Findings

- 19 findings stood only in review texts of #1007 (5 + 7 + 5 + 2) and 14 in threads; #1011 had one thread. All are answered. The count of `review-gate` and my own agree.
- Two reviews of the poses by the operator found what no check had: arms without elbows and hands detached from the sleeve. The skeleton of the third round removed the cause.

## Decisions taken without asking

- The check for a bright edge and for gaps in the outline is part of the drawing command, not of the module's tests: it needs the lossless pictures below `doc/`, which ADR 002 lets no test read.
- "No gradient" gave way to the operator's "a little more 3d like the original".
- The marks of `confused` and `questioning` were asked for by the operator and outrank "no spirals".
- Arms and paws are drawn without bones; Blender's Line Art was tried and rejected.
- The bust of `access-ended` shows no clipboard, which lies on the floor.
- The layout `doc/resources/mascot` with a gallery is the operator's wish, as is replacing the picture in the app.
- #1007 was opened before its browser suite was green; it was green before the merge.
- Commits of #1007 after 4932a073e (merges of `main`) were seen by no reviewer. Of #1011 the last commit, one sentence in a document, was read by the reviewer in its thread only.
- All tests of `/dev/components` have a limit of 60 s: they took longer than 20 s while other builds ran.
- Safari was tested through its engine only, for the trial. The browser suite of the app runs in Chromium.

## Questions asked

- ADR 002 forbids tests below `doc/`. The operator allowed the hand-run tests of the marshal's scripts as an exception on 2026-12-27; #1011 adds the sentence.
- After the merge: the README picture of `plan-marshall` is replaced, and the page `brand-mark-mascot-texts.adoc` is deleted (both 2026-12-27).

## Residue

- Two tests of `pm-web-e2e/tests/brand-s12-screenshots.spec.js`, which runs only on request (`-Dpm.e2e.brandShots=1`), fail on `main` without this plan too: *revoked device* in German looks for a tab named "Access", and *rail-foot bear* expects the bear of the rail on `fully-onboarded`, where he does not show (German and English). The other places were looked at in both themes and are fine.
- The rail bear was seen on the short pairing page only.
- `AnswerLosesNothingTest` (`pm-operator`) failed twice on GitHub for #1007 and has been green since #1006.
- The design documents place a figure on onboarding screens that the code does not have yet (older than this plan).
