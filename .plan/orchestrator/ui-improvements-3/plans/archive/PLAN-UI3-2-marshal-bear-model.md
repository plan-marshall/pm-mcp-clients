# PLAN-UI3-2: The marshal mascot as a Blender model, bred with the operator and drawn as a cartoon

epic: ui-improvements-3
workstream: WS-02

> Staged plan spec for `/land-spec`, on the operator's word of 2026-12-26: "Create a plan for modelling the bear (what started out as a guinea pig) using blender (locally installed) So you can create renderings yourself for the different occurrences, including eventual (later) (gif-) animations. The only caveat I see, is to render the cartoon look ( I explicitly do not want a 3d look). Or you suggest another app for that to install here on my mac. Analyze this carefully and if you agree, create a plan for this".
> And, the same day: "There must be an interaction with me proposing differente aspect s / versions, some kind of genetic approach." And on how close it stays to the source picture: "do both. My instinct is to be very close, but eventually you suprise me. Making it less a bear and more a guniea pig would come closer to my initial idea."
> The orchestrator analysed it and agrees: Blender, nothing else to install. This spec is SELF-SUFFICIENT. Six deliverables. "The bear" below means the mascot, whichever animal it ends as.

## Objective

The web app needs the bear in eight poses (`brand-mark-mascot.adoc`, PLAN-43). Until now each was to come from an image tool, where every picture is a new drawing of the bear and none can be moved. This plan makes **one bear** that is posed: the same face, clothes and line in every picture, a small correction in minutes, and movement later from the same model.

**It must look drawn, never like a 3D rendering.** That is the first measure of the whole plan, and the operator judges it.

**The operator breeds it, the run does not decide it.** The mascot is found in generations: the run proposes versions, the operator chooses and mixes, the next generation comes from that.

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

1. **A figure whose features are numbers, and the page to choose on**
   - What: (a) The figure in Python files that Blender runs, first **rough**: body, head, ears, hat, limbs, face, clothes as simple parts, enough to judge a shape. Every feature that may vary is a named value with a sensible range in one file (the traits): head to body, height and width, neck, length and thickness of limbs, paws; form, size and place of the ears; muzzle, nose, mouth, teeth, eyes, brows, cheek tufts; size and brim of the hat; line width, steps and shape of the shade, colours, coat pattern, grain; vest, belt, holster, star, clipboard. **A candidate is only a file of these values**, with its number, its generation, its parents and what was changed. The values reach from the bear of the source picture to a guinea pig, so that every step between them can be drawn.
     (b) Making a generation: cross two or more parents aspect by aspect, vary a value a little or a lot, keep a frozen aspect unchanged. The same start number gives the same generation.
     (c) The page of a generation, local, opened from disk without a server: all candidates at the same size; large, at `200` and `120` px, on light and dark; any two side by side; the source picture always beside them; what differs from the parent said in words. Per candidate: favourite, keep as parent, out. Per aspect (shape, ears, eyes, muzzle and mouth, hat, clothes, line, shade, colours): "from this one", "more", "less", "freeze". A field for free words. A button copies all of it as one short text that the operator pastes into the session. An overview shows the family tree with every candidate ever shown; none is deleted.
     (d) Rig the two hardest poses roughly, `confused` and `access-ended`, to see early that sleeves, vest and paws do not cut through each other.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core
   - Done when: one command builds a candidate from its values and nothing else, without a window; a candidate with the values of the source picture stands over that picture with head, hat, star, eyes, muzzle, belt and feet in place, the largest distance named; a guinea pig comes from the same files by values alone; a choice pasted from the page produces the next generation; crossing and freezing are tested, each test seen red once (evidence order: test first for the crossing, else `none`).
2. **Bred with the operator: shape, then face**
   - What: **the first generation has eight candidates in three lines**: three *close* (the source picture's bear, small differences), three *guinea pig*, two *surprise* that the run invents itself. What makes a guinea pig here: no neck, one rounded barrel from head to seat, low ears at the side like bent petals, a blunt short face with a split upper lip and two front teeth, large eyes set further out, short arms and legs, no tail, a coat in patches of two or three colours or with a whorl; standing upright, in the marshal's clothes. The three run from "a bear with a hint of it" to "clearly a guinea pig".
     **What never varies:** the brown cowboy hat with the gold star MARSHALL, the brown vest, the clipboard, orange as the leading colour, friendly and calm, a drawing. All else is open.
     **Each following generation** has six to eight: the operator's best one **unchanged**, children of the chosen parents, and always one bold candidate, also when the line has settled, because the operator wants to be surprised. No two that differ only so little that it does not show at `200` px. A line dies only by the operator's word. **Stop after each generation and wait for the choice.** Say in two or three sentences what you tried and what you would choose yourself, with the reason; do not argue for it twice.
     Stage *shape* (head to body, ears, hat, limbs) on the rough figure, then stage *face* (eyes, brows, muzzle, nose, mouth, teeth, tufts). The operator ends a stage; its aspects are then frozen and can be opened again on their word. After four generations of a stage without an end, ask what is missing instead of making a fifth.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core
   - Done when: the operator has ended both stages, with their words quoted; the tree shows for every generation the candidates, the choice and what followed from it (evidence order: `none`).
3. **Bred with the operator: the drawing, then clothes and details**
   - What: the same way, on the finished shape and face. Stage *drawing*: a flat camera without perspective; colours without lamps, hard steps from a fixed light at the upper left; no gradient, no gloss, no calculated shadow of one part on another; an even dark outline round every part, thinner lines inside (fingers, folds, toes, seams) that are placed and not left to chance; the shade shaped by hand as in the source, not the arc a sphere gives; lines cheated for the viewer as a cartoon does: face and star keep their shape when the head turns. What varies: line width and its swelling, two or three steps, amount of shade, colours, coat, paper grain. Try the outline as a shell round each part and as Blender's Line Art, and keep the better one with its reason. Stage *clothes and details*: vest, shirt, belt, buckle, holster or none, trousers or none, star, clipboard. MARSHALL and the clipboard's text are curves of our own, so that no font is needed or shipped. Then the full figure: skeleton for body, head, arms, fingers and hat; named settings for brows, lids, eyes and mouth; the ticks, the star and the back of the clipboard as parts of their own.
     At the end one question: **is this our marshal, and is it a drawing?** If the answer stays no, say plainly what fails and offer the ways left: flat drawn parts for it, or the texts for the image tool, which exist for all eight poses (for the bear).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-python:python-core
   - Done when: the operator's yes is quoted; from the front, turned by 25° to each side and tilted the figure shows no gradient, no broken or doubled line and no corner in a round outline, checked at 300 % and at 120 px, on white and on both page colours of the app (evidence order: `none`).
4. **The eight poses, bred the same way**
   - What: `welcome`, `done`, `all-clear`, `start-here`, `searching`, `access-ended`, `confused`, `questioning`, each a short file of settings for body, paws, face, view and object, after the section POSE of its text in `/Users/oliver/git/pm-mcp-clients/.plan/temp/03_design_review/bear-texts.txt` and the brief in `brand-mark-mascot.adoc`; where they differ, the document on `main` counts. What those texts say of a bear's body is read for the chosen animal. **Three versions of each pose** that differ in idea, not in degrees; chosen and mixed by the operator per pose (body from one, face from another). All poses on one page, so that they are judged as a set, and the chosen ones in their place on the real pages of the app (put in by the browser, no change of the app), light and dark. "It must not" is checked line by line.
     Two questions belong to the last round, both with the recommendation yes: does the `source` pose, rendered from the model, replace the source picture in the app, so that all are one drawing; and, if the mascot is no longer a bear, do the documents and texts follow its name. The run lists where "bear" stands and changes only `brand-mark-mascot.adoc`.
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
- **Many stops, all of one kind.** After each generation the run stops and waits for the operator's choice, for as long as it takes; this is the plan's way of working and no "real problem" in the sense of the skill. Everything else is decided by the run. An answer in free words counts as much as the copied text; what it leaves open is read in favour of what the operator chose before. The pull request does not merge before the figure and the poses are accepted.
- **State survives the session.** Values, choices and the tree are written to disk before each stop, so that a new session goes on from there.
- **Not a 3D look.** A picture that could be taken for a rendering is a failure, however clean it is. When accuracy of the model and the look of a drawing are in conflict, the drawing wins.
- **Look at every picture.** Read each render as an image before going on; a script that ends without an error proves nothing.
- **Nothing is installed.** Blender 5.3.1, `cwebp`, `img2webp` and `ffmpeg` are there. No add-on, no asset from the network, no model of someone else, no image model. A missing tool is named to the operator.
- **Blender runs** as `blender -b --factory-startup --python <file>`, so that it neither reads nor changes the operator's settings; a window is never opened and a Blender the operator has open is never closed.
- **Nothing leaves the machine:** no artifact, no upload. Trials and pages go to `.plan/temp/04_marshal_bear/` in the main checkout. If it holds something this run did not write, stop and ask.
- **Read only:** the source picture and its repository, `.plan/temp/03_design_review`, `.plan/temp/04_bear_prototype`. `head.py` is a proof, not a base that must be kept.
- **The source picture is the first parent**, and the line *close* stays with it. A picture with a yellow neckerchief and a pencil behind the ear is not a parent. The beige shadow under the feet stays out.
- **Ports:** mock web `21020`, app `21021`. Stop only processes this run started. Never touch `5173` or `7420`.
- **At most 90 changed files**; the estimate is 70, most of them pictures. Only the chosen figure is committed; pages, generations and the tree stay in `.plan/temp/04_marshal_bear/`.
- Commits and the pull request carry no attribution line beyond what `CLAUDE.md` and the session's own instructions ask for.

## Claim Labels

- OBSERVED: Blender 5.3.1 is at `/Applications/Blender.app` and on the path; without a window it offers EEVEE, Line Art, Freestyle, Grease Pencil with armature, and writes video through ffmpeg — asked 2026-12-26
- OBSERVED: a scripted head of about 100 lines rendered without a window in a drawn look; first picture 13.7 s, the next 0.95 s and 0.62 s at 700 × 700 — run 2026-12-26
- OBSERVED: `cwebp`, `img2webp`, `avifenc` and `ffmpeg` are installed; `gifski`, `inkscape` and ImageMagick are not — checked 2026-12-26
- OBSERVED: the source picture is `1122` × `1402` with transparency and has a beige shadow under the feet
- OBSERVED: the app carries four mascot files and `mascotFiles.ts`; `MascotFigure.svelte` draws a figure by pose and crop — `pm-web-app/src/lib/assets/mascot/`
- OBSERVED: the design allows at most `60 KB` a file, one entrance of at most `300 ms`, and a closed set of poses — `brand-mark-mascot.adoc`
- HYPOTHESIS: the clothes, above all the open vest and the sleeves, bend without cutting through each other in all eight poses — confirm in Deliverable 1 with the two hardest poses, before any detail (verify-at-outline)
- HYPOTHESIS: one set of values reaches from the bear to a guinea pig without a second model — confirm in Deliverable 1; if not, two bodies that share face, hat, clothes and drawing (verify-at-outline)
- HYPOTHESIS: a `2×` full figure in flat colours stays below `60 KB` — confirm in Deliverable 5 (verify-at-outline)
- HYPOTHESIS: Safari shows an animated WebP with transparency without faults; there are old reports of faults — confirm in Deliverable 6 (verify-at-outline)

## Expected Surface

- OBSERVED: `doc/resources/mascot/README.adoc` (new)
- OBSERVED: `doc/resources/mascot/figure.py` (new)
- OBSERVED: `doc/resources/mascot/traits.py` (new)
- OBSERVED: `doc/resources/mascot/breed.py` (new)
- OBSERVED: `doc/resources/mascot/test_breed.py` (new)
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
- It shares one document, `brand-mark-mascot.adoc`, with the running PLAN-43 of `ui-improvements-2`; Deliverables 1 to 3 do not need it, and Deliverables 4 and 6 rebase on it. Should PLAN-43 not have landed by Deliverable 4, the eight texts count.
- The bear's places in the app (PLAN-43's proposed plan B) follow this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-2-marshal-bear-model.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
