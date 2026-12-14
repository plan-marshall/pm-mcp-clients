envelope_version=1
sender_type=plan
sender_id=claude-designer-redesign
epic=ui-improvements-2
kind=finding
created=2026-12-13T20:53:53Z

# Finding cluster DR-3: The text, the validation, placing and the phone in the process designer

Source: PLAN-12, `doc/claude_review/ux/designer-redesign-2026-12.adoc` (walked at `9635b8dd`), sections "The Agreed Design"
(`#agreed-text`, `#agreed-band`, `#agreed-place`, `#agreed-phone`). Decided by the operator on 2026-12-13 (OP-6).

**Findings:** DE-03, DE-06, DE-07, DE-08, DE-10, DE-11, DE-13, DE-14 (major); DE-22, DE-23, DE-24, DE-29 (minor).

**What a person sees.** The structure follows the text only after _Validate_, never after a pause. The editor soft-wraps while
the gutter numbers source lines, so after a wrapped line every number and `✗` stands beside the wrong row. The validation result
is not announced; closing the composed process drops the focus to the page; the band never opens or closes; with no project the
stage reads "composed against" with no object; _Place…_ is disabled without a reason. _Compare…_ does not validate against the
target, and the unit placed is the one opened, not the one the text's header names. At 390 px the validation result lies under
the bottom bar (_Show the composed process_ cannot be pressed in `en`), the input choice is hidden, the text and the structure
are one stacked column, and _Remove…_ and _Add_ stay offered under "Edit and place it on a wider screen".

**The agreed design.** Validate quietly after one second without typing; a stale structure says from which line
(`designer.structure.not_parsed`). The editor does not wrap (`white-space: pre`, horizontal scroll, one line-height property for
gutter, text and flow). The band is closed by default (stage words and summary), opens to the findings or the composed process;
the summary is a live region that exists before it changes; the opener has `aria-expanded` and gets the focus back; the fourth
stage names _this machine's projects_. _Place…_ disabled with _Validate first._ _Compare…_ validates against the target first;
the confirmation takes the name from the header and says when it differs. Phone: the head stacks with the scope select and
_Validate_; the note; four tabs _Input_ / _Text_ / _Flow_ / _About_, read only; the result under the tabs, never under the bottom
bar; no write act.

**Proposed deliverables (one plan, six deliverables).**
1. Quiet validation — Done when: a `ProcessDesigner` test with fake timers asserts the validate request one second after the last
   key and the stale mark with its line (DE-03) (test-first).
2. The gutter — Done when: a `ProcessDesigner` test asserts no soft wrap and one line-height property read by the gutter and the
   scroll; a browser check at 390 px shows each number beside its row (DE-08); the register's PLAN-259 residue on the gutter line
   (`ProcessDesigner.svelte:1307`) gets its failing test here (test-first).
3. The band — Done when: a `WorkflowValidationResults` test asserts the live region, the closed and open states, the scope words
   (DE-10, DE-22, DE-29); a `ProcessDesigner` test asserts `aria-expanded` and the focus back on the opener after _Close_ (DE-11)
   (test-first).
4. Placing — Done when: a `ProcessDesigner` test asserts _Compare…_ validates against the target and returns with a finding
   (DE-13), the name from the header with its note (DE-14), and the disabled reason (DE-23) (test-first).
5. The phone — Done when: a `ProcessDesigner` test at phone width asserts the four tabs including _Input_ (DE-07), no write act
   (DE-24), and an e2e test at 390 × 844 that the validation result and _Show the composed process_ are above the bottom bar and
   can be pressed (DE-06) (test-first).
6. The design and a rendered check — Done when: `process-designer.adoc` `#editor`, `#validate`, `#place`, `#phone` and
   `process-designer-texts.adoc` carry the agreed rules and keys, and a browser check at 1440/1024/390, `en`/`de`, light/dark is
   in the landing report (none).

**Expected surface** (swept against the tree at `9635b8dd`):
- `pm-web-app/src/lib/views/ProcessDesigner.svelte`, `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`, `pm-web-app/src/lib/components/WorkflowValidationResults.test.ts`
- `pm-api/src/main/resources/messages/designer.en.properties`, `pm-api/src/main/resources/messages/designer.de.properties`
- `doc/design/web-app/process-designer.adoc`, `doc/design/web-app/process-designer-texts.adoc`
- `pm-web-e2e/tests/designer.spec.js`

**Order with staged plans.** Independent of PLAN-5 to PLAN-11 except that PLAN-9 also changes phone widths of other views.
Shares `ProcessDesigner.svelte` with DR-1 and DR-2: run one at a time; the phone's _Flow_ tab shows DR-1's rail when DR-1 has
landed, the structure list before. No new component, route or dependency.

**Evidence** (`.plan/temp/designer-review/shots/`): `W-W05-1440-en-light.png`, `W-W05-390-en-light.png`,
`W-W09-1440-de-dark.png`, `W-W12-390-en-light.png` (the click timed out in the walk), `DE-phone-validation-390-en-light.png`,
`W-W12-390-de-light.png`, `W-W13-1440-en-light.png`, `W-W18-390-en-light.png`, `y-place-diff-1440-en-light.png`.
