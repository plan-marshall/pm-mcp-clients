# PLAN-UI3-2: The marshal bear as a Blender model that is drawn as a cartoon

epic: ui-improvements-3
workstream: WS-02

> Staged plan spec for `/land-spec`, on the operator's word of 2026-12-26: "Create a plan for modelling the bear (what started out as a guinea pig) using blender (locally installed) So you can create renderings yourself for the different occurrences, including eventual (later) (gif-) animations. The only caveat I see, is to render the cartoon look ( I explicitly do not want a 3d look). Or you suggest another app for that to install here on my mac. Analyze this carefully and if you agree, create a plan for this".
> The orchestrator analysed it and agrees: Blender, nothing else to install. This spec is SELF-SUFFICIENT. Six deliverables.

## Objective

The web app needs the bear in eight poses (`brand-mark-mascot.adoc`, PLAN-43). Until now each was to come from an image tool, where every picture is a new drawing of the bear and none can be moved. This plan makes **one bear** that is posed: the same face, clothes and line in every picture, a small correction in minutes, and movement later from the same model.

**It must look drawn, never like a 3D rendering.** That is the first measure of the whole plan, and the operator judges it.

### What the analysis found

| Way | For | Against |
|---|---|---|
| **Blender, a modelled bear with a drawn look (chosen)** | installed (5.3.1); runs from scripts without a window; arms in front of the body, a tilted head or a turned body come right by themselves; movement comes with it | the drawn look has to be built, and checked in each pose |
| Blender, flat drawn parts (Grease Pencil) | surest 2D look | every new angle of head, paw or clipboard is a new drawing |
| An SVG puppet of flat parts | crisp, small, no tool | the same, and arms that reach toward the viewer look cut out |
| Another app (Moho, Rive, Synfig, OpenToonz) | made for 2D puppets | nothing they add that Blender lacks for a script; the parts must be drawn by hand first |
| An image tool for each pose | the source's own style | no two pictures are the same bear; no movement |

A trial of the head proves the look (`/Users/oliver/git/pm-mcp-clients/.plan/temp/04_bear_prototype/`: `head.py`, `sheet.png`): even dark outline, flat colours in hard steps, front, turned and tilted, about a second a picture after the first. Its known faults: the eyes run to a point, the word is wider than the star, the outline of the crown has corners, the hat hides the brows, the cheek tufts are thorns, the shade of the face is one large arc.

## Deliverables

1. **The figure, built by scripts**
   - What: the whole bear after the source picture `/Users/oliver/git/plan-marshall/doc/resources/planmarshall.png` (read only), in Python files that Blender runs: head with cheek tufts, ears, muzzle, nose, eyes, brows; hat with band and star; shirt with collar and cuffs, open vest, belt with buckle and holster, trousers; paws with fingers, feet with three toes; the clipboard with its clip, paper and lines. Parts that change are parts of their own: the ticks, the star (it leaves the hat in one pose), the back of the clipboard. A skeleton moves body, head, arms, fingers and hat; brows, lids, eyes and mouth have named settings, not one shape per pose. The word MARSHALL and the clipboard's text are drawn as curves of our own, so that no font is needed or shipped.
     The scripts are the source and are what a reviewer reads. The `.blend` file is built from them by one command, for looking at it in Blender, and is not committed. Measures and colours stand in one place, taken from the source picture; the colours are in PLAN-43's texts.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core
   - Done when: one command builds the figure from nothing, without a window; the pose of the source picture is set as `source` and rendered at its size, `1122` × `1402`; laid over the source picture, head, hat, star, eyes, muzzle, belt and feet stand where the source has them, with the largest distance named (evidence order: `none`).
2. **The drawn look**
   - What: the rules that make it a drawing, each as a setting in one file: a flat camera without perspective; colours without lamps, two or three hard steps from a fixed light at the upper left; no gradient, no gloss, no shadow of one part on another by calculation; an even near-black brown outline round every part, thinner lines inside (fingers, folds, toes, seams) that are placed and not left to chance; the shade of the face and the clothes shaped by hand as in the source, not the arc a sphere gives; lines that may be cheated for the viewer, as a cartoon does: the face features and the star keep their shape when the head turns. The line stays the same width in every pose and is judged at the sizes the app uses, down to `120` px, where it may need to be thicker than in the large picture. The paper grain of the source is left out unless the operator wants it.
     Try the outline as a shell round each part (as in the trial) and as Blender's Line Art, on the finished figure, and keep the better one with its reason.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core
   - Done when: the figure from the front, turned by 25° to each side and tilted shows no gradient, no broken or doubled line and no corner in a round outline, checked at 300 % and at 120 px, on white and on both page colours of the app (evidence order: `none`).
3. **First stop: is this our bear?**
   - What: a local page with the source picture and the rendered `source` pose side by side at the same size, laid over each other, at `360`, `200` and `120` px, on light and dark, and the figure turned to both sides. **Stop and ask the operator:** is it the bear, and is it a drawing? Repeat with their corrections until they say yes. No pose is made before that. If three rounds do not reach it, say so plainly, name what is wrong, and offer the two ways left: flat drawn parts for what fails, or the texts for the image tool, which exist for all eight poses.
   - Persona: plan-marshall:persona-documenter
   - Skills: none
   - Done when: the operator's yes is quoted, with every correction they asked for and what became of it (evidence order: `none`).
4. **The eight poses**
   - What: `welcome`, `done`, `all-clear`, `start-here`, `searching`, `access-ended`, `confused`, `questioning`, each as one short file of settings for body, paws, face, view and object, after the section POSE of its text in `/Users/oliver/git/pm-mcp-clients/.plan/temp/03_design_review/bear-texts.txt` and the brief in `brand-mark-mascot.adoc`; where they differ, the document on `main` counts. "It must not" is checked line by line. All eight on one sheet beside the source, and each in its place on the real pages of the app (put into the page by the browser, no change of the app), light and dark.
     **Second stop:** the operator accepts each pose, or says what to change. One more question belongs here, with the recommendation yes: does the rendered `source` pose replace the source picture in the app, so that the bear in the rail and the eight poses are one drawing?
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core
   - Done when: every pose is accepted with the operator's words quoted, or left out by them; no paw, sleeve or clipboard cuts through another part, seen at 300 % (evidence order: `none`).
5. **The files, made by one command and checked**
   - What: one command renders all poses and writes the files the asset rules name (`mascot-<pose>-full` and `-bust`, `1×` and `2×`, WebP, at most `60 KB`), and one lossless master per pose. A check without Blender reads the committed files: every pose complete, sizes right, corners transparent, no half-bright rim round the figure, nothing cut off, size cap kept. The bust is a camera of its own, not a cut from the large picture. The build and the CI never start Blender. The files are not imported by the app here; the plan for the bear's places does that.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core, pm-dev-frontend:javascript
   - Done when: two runs on this machine give the same pictures; the check is part of the module's normal tests and was seen red once for a missing pose, a wrong size, an opaque corner and a file above the cap (evidence order: test first).
6. **Ready to move, and written down**
   - What: (a) A trial, not shipped: the `welcome` wave, one to two seconds, as a loop drawn at twelve pictures a second as cartoons are, and one blink. Written as animated WebP and as GIF, looked at in Chrome, Safari and Firefox on light and dark, with size and faults of each. Expected: WebP for the app, because GIF has no half-transparent edge and shows a rim on one of the two themes; GIF only where a page takes nothing else. (b) What a movement in the app would need, as a proposal and not a decision: the design in force allows one entrance of at most `300 ms` and never a moving bear beside data; reduced motion shows the still picture; what moves longer than five seconds needs a way to stop it. (c) `brand-mark-mascot.adoc`: where the bear comes from now, the asset recipe, the provenance row of each pose, and that a new pose is a file of settings. (d) A short `README.adoc` beside the scripts: build, look at it in Blender, change a colour, add a pose, render, and the Blender version used.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the trial lies in the run's folder with its table; a new pose was made by following the README alone and thrown away again; the design document and the files agree (evidence order: `none`).

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing.
- **Two stops, Deliverables 3 and 4.** Nothing else is asked. The pull request does not merge before both answers.
- **Not a 3D look.** A picture that could be taken for a rendering is a failure, however clean it is. When accuracy of the model and the look of a drawing are in conflict, the drawing wins.
- **Look at every picture.** Read each render as an image before going on; a script that ends without an error proves nothing.
- **Nothing is installed.** Blender 5.3.1, `cwebp`, `img2webp` and `ffmpeg` are there. No add-on, no asset from the network, no model of someone else, no image model. A missing tool is named to the operator.
- **Blender runs** as `blender -b --factory-startup --python <file>`, so that it neither reads nor changes the operator's settings; a window is never opened and a Blender the operator has open is never closed.
- **Nothing leaves the machine:** no artifact, no upload. Trials and pages go to `.plan/temp/04_marshal_bear/` in the main checkout. If it holds something this run did not write, stop and ask.
- **Read only:** the source picture and its repository, `.plan/temp/03_design_review`, `.plan/temp/04_bear_prototype`. `head.py` is a proof, not a base that must be kept.
- **The bear is the one of the source picture.** A picture with a yellow neckerchief and a pencil behind the ear is not this bear. The beige shadow under the feet stays out.
- **Ports:** mock web `21020`, app `21021`. Stop only processes this run started. Never touch `5173` or `7420`.
- **At most 90 changed files**; the estimate is 65, most of them pictures.
- Commits and the pull request carry no attribution line beyond what `CLAUDE.md` and the session's own instructions ask for.

## Claim Labels

- OBSERVED: Blender 5.3.1 is at `/Applications/Blender.app` and on the path; without a window it offers EEVEE, Line Art, Freestyle, Grease Pencil with armature, and writes video through ffmpeg — asked 2026-12-26
- OBSERVED: a scripted head of about 100 lines rendered without a window in a drawn look; first picture 13.7 s, the next 0.95 s and 0.62 s at 700 × 700 — run 2026-12-26
- OBSERVED: `cwebp`, `img2webp`, `avifenc` and `ffmpeg` are installed; `gifski`, `inkscape` and ImageMagick are not — checked 2026-12-26
- OBSERVED: the source picture is `1122` × `1402` with transparency and has a beige shadow under the feet
- OBSERVED: the app carries four mascot files and `mascotFiles.ts`; `MascotFigure.svelte` draws a figure by pose and crop — `pm-web-app/src/lib/assets/mascot/`
- OBSERVED: the design allows at most `60 KB` a file, one entrance of at most `300 ms`, and a closed set of poses — `brand-mark-mascot.adoc`
- HYPOTHESIS: the clothes, above all the open vest and the sleeves, bend without cutting through each other in all eight poses — confirm in Deliverable 1 with the two hardest, `confused` and `access-ended`, as rough poses before any detail (verify-at-outline)
- HYPOTHESIS: a `2×` full figure in flat colours stays below `60 KB` — confirm in Deliverable 5 (verify-at-outline)
- HYPOTHESIS: Safari shows an animated WebP with transparency without faults; there are old reports of faults — confirm in Deliverable 6 (verify-at-outline)

## Expected Surface

- OBSERVED: `doc/resources/mascot/README.adoc` (new)
- OBSERVED: `doc/resources/mascot/figure.py` (new)
- OBSERVED: `doc/resources/mascot/look.py` (new)
- OBSERVED: `doc/resources/mascot/rig.py` (new)
- OBSERVED: `doc/resources/mascot/render.py` (new)
- OBSERVED: `doc/resources/mascot/poses/*.py` (new)
- OBSERVED: `doc/resources/mascot/masters/*.webp` (new)
- OBSERVED: `pm-web-app/src/lib/assets/mascot/*.webp` (new)
- OBSERVED: `pm-web-app/src/lib/assets/mascot/mascotFiles.test.ts` (new)
- OBSERVED: `doc/design/web-app/brand-mark-mascot.adoc`

## Dependencies and Sequencing

- Depends on: none
- It shares one document, `brand-mark-mascot.adoc`, with the running PLAN-43 of `ui-improvements-2`; Deliverables 1 to 3 do not need it, and Deliverable 6 rebases on it. Should PLAN-43 not have landed by Deliverable 4, the eight texts count.
- The bear's places in the app (PLAN-43's proposed plan B) follow this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-2-marshal-bear-model.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
