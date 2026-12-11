envelope_version=1
sender_type=plan
sender_id=rb-75-verify-web-final
epic=ui-improvements
kind=finding
created=2026-12-11T12:19:52Z

# Finding: VD-V-08 — the designer page scrolls horizontally at 768 px

- Check: `VD-V-08` of `doc/claude_review/visual-design/verification.adoc` (PLAN-75, deliverable 1)
- Verified at: `d22ce1524e1eb580ba1bcf3d18d473efd265f80e`, 2026-12-11
- Verdict: `fail`

## Evidence

The scroll sweep covered 14 routes at 320, 390, 768, 1280 and 1920 px (70 measurements) in the `running-work` scenario,
`en`, measuring `document.documentElement.scrollWidth - clientWidth` after each routed view was on screen. 69 of the 70
measurements were `0`.

`/designer` at 768 px overflows the page by 16 px: `scrollWidth` 769, `clientWidth` 753. The offender is the designer's
segmented control — `button.segmented-control__option` has its right edge at 769 px, its label `span.segmented-control__label`
at 757 px. Screenshot `.plan/temp/screens/verified/vd-v-08-designer-en-light-768.png`.

The check names `mobile.spec.js` extended; the spec's Standing Constraints forbid a change to tests, so the sweep was
measured in the browser instead of in that spec. Its phone widths (320 and 375) pass; the 768 px case is not in that
spec at all.

The full record is in `doc/claude_review/verification-results/verify-web-final.adoc` § The Checks (`VD-V-08`).

## Plans concerned

PLAN-210 (`web-designer-at-tablet-width`), whose landing measured the 767/768 pane edge and left the units row's
overflow as a residue; the page-level scroll at 768 px is the same surface.

Nothing was fixed here.
