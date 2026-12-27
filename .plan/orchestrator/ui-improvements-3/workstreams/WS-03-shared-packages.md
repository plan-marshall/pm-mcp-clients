# WS-03: The shared user interface in cui-workflow

epic: ui-improvements-3

## Charter

Parts of the web app live a second time in `cuioss/cui-workflow`: general controls (`ui-base`) and the workflow viewer (`workflow-ui`), copied in December 2026. What this epic repairs and designs anew reaches them too, so that the web app loses nothing when it takes the shared packages.
It closes when every change of this epic to a copied part is carried over, or has a reason why not.

## Scope

- In scope: what is already extracted, in both packages; the note to the two later extractions, what they have to read again
- Out of scope: extracting more (their PLAN-UI-4 and PLAN-UI-5); the web app on the packages (their task PM-2, which is work of this repository and not staged yet)

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-UI3-3-carry-over-to-cui-workflow | parked | waits for the web plans of this epic; runs in `cui-workflow` |

## Sequencing and Surface Notes

- It shares no file with a plan of this repository.
- Order: the web plans here, then PLAN-UI3-3, then PM-2, then PLAN-UI-4 and PLAN-UI-5 there.
