envelope_version=1
sender_type=plan
sender_id=claude-designer-redesign
epic=ui-improvements-2
kind=finding
created=2026-12-13T20:53:55Z

# Folds from PLAN-12 into staged plans: PLAN-7, PLAN-8, PLAN-9, PLAN-11

Source: PLAN-12, `doc/claude_review/ux/designer-redesign-2026-12.adoc` (walked at `9635b8dd`), table "Findings". Five minor
findings that belong to the area of a staged plan; each is a fold, not a new plan. Cross-referenced in the document's last
column.

**To PLAN-8 (the places that are missing, empty or stopped).**
- DE-17 (minor, P): an empty building-block catalogue reads `Nothing matches "".` under a search field, as if a search had failed;
  the design has no text for it. Fix: an `EmptyState` saying that no building blocks are installed, the search hidden; a new key
  `designer.blocks.none` (en "No building blocks are installed.", de "Es sind keine Bausteine installiert."). Done when: a
  `BlockPalette` test with an empty catalogue asserts the sentence and no search field (test-first). Surface:
  `pm-web-app/src/lib/components/BlockPalette.svelte`, `pm-web-app/src/lib/components/BlockPalette.test.ts`,
  `pm-api/src/main/resources/messages/designer.en.properties`, `pm-api/src/main/resources/messages/designer.de.properties`,
  `doc/design/web-app/process-designer-texts.adoc`. Evidence: `W-W21-1440-en-light.png`.

**To PLAN-9 (plan columns at every width, and the phone).**
- DE-30 (minor, P): at 390 px the plan view's _Process_ tab starts below the first screen (the head, the tokens, the change line
  and the tabs take about 450 px). Fix: fold the plan head at phone width. Done when: a `PlanView` test at phone width asserts the
  folded head, and the landing report's 390 px pair shows the tab's first node on the first screen (test-first). Surface:
  `pm-web-app/src/lib/views/PlanView.svelte`, `pm-web-app/src/lib/views/PlanView.test.ts`. Evidence: `W-P01-390-en-light.png`.

**To PLAN-11 (colour and face at rest).**
- DE-21 (minor, P): a restored draft, good news, is a full-width band in the danger tone, and the discard question's title is red.
  Fix: the neutral notice for _Your draft from {time} is back._ and a plain title. Done when: a `ProcessDesigner` test asserts the
  notice's tone and the title's (test-first). Surface: `pm-web-app/src/lib/views/ProcessDesigner.svelte`,
  `pm-web-app/src/lib/views/ProcessDesigner.test.ts`. Evidence: `W-W20-1024-de-dark.png`, `W-W19-1024-en-light.png`.
- DE-32 (minor, D): the plan tree paints a running node in the brand colour although `--color-running` exists (`components.adoc`:
  brand only for the primary act, the focus ring and the selected item), and task rows use `badge` classes no stylesheet defines.
  Fix: the state tokens. Done when: a `PlanView` test asserts the running node's token and no undefined class (test-first).
  Surface: `pm-web-app/src/lib/views/PlanView.svelte`, `pm-web-app/src/lib/components/NodeNarrative.svelte`. Evidence: UA-D-14,
  UA-D-15 of the scoped audit (`.plan/temp/designer-review/ui-audit-static.md`). Note: DR-1 redraws this tree as the rail with the
  running bar in `--color-running`; whichever lands first carries the rule.

**To PLAN-7 (the shared leftover plan).**
- DE-33 (minor, P): the mock reads a designer state's facts only when a scenario starts in it, so `designer.empty-catalogue`,
  `designer.unit-invalid` and `designer.no-project` cannot be reached with `POST /mock/goto` on a running mock
  (`DesignerRegistry.java:180-185`). Fix: seed the designer registry again on `goto`. Done when: a mock test reaches each of the
  three states by `goto` and asserts its facts (test-first). Surface:
  `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/DesignerRegistry.java` and its test. Evidence: the walk list rows W13,
  W21 and "No project enrolled".

**Cross-reference only.** PLAN-5 D4 lists the designer's units and palette and the plan tree; DR-1 and DR-2 redraw them, so PLAN-5
runs first or leaves those two views alone. PLAN-9 D4 carries VA-20; DR-2 builds on it.
