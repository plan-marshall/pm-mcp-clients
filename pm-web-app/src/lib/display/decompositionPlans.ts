import type { DecompositionCheckFinding, EpicDecomposition, StagedPlanRecord } from '../api/client';

/**
 * Whether a later cut dropped the plan: its card says `dropped`, and it is no plan of the cut any
 * more.
 *
 * @param plan a plan of a cut
 * @returns `true` for a dropped plan
 */
export function isDroppedPlan(plan: StagedPlanRecord): boolean {
  return plan.status === 'dropped';
}

/**
 * Whether the plan is locked: it shipped, runs, pauses or is paused, so a decomposition neither
 * changes nor starts it.
 *
 * @param plan a plan of a cut
 * @returns `true` for a locked plan
 */
export function isLockedPlan(plan: StagedPlanRecord): boolean {
  return plan.status === 'locked';
}

/**
 * The failing checks of a cut: the findings that hold _Agree_ back.
 *
 * @param cut the cut, or `null` where none is shown
 * @returns its findings of severity `error`, in the order the check gave them
 */
export function failingChecks(cut: EpicDecomposition | null): DecompositionCheckFinding[] {
  return (cut?.findings ?? []).filter((finding) => finding.severity === 'error');
}

/**
 * The failing checks no plan of the draft carries. A check says its reason once, on the plans it
 * concerns; one that concerns no plan whose row says a reason has no row to stand on, and the view
 * says it above the workstreams (`starting-work.adoc#decomposition`).
 *
 * @param cut the cut, or `null` where none is shown
 * @param saysReason whether the row of a plan says the reason of a failing check; every row does
 *   unless the view says otherwise (a card that says `dropped` and no reason)
 * @returns the failing checks that concern no such plan
 */
export function unplacedChecks(
  cut: EpicDecomposition | null,
  saysReason: (plan: StagedPlanRecord) => boolean = () => true,
): DecompositionCheckFinding[] {
  const carrying = new Set(
    (cut?.workstreams ?? []).flatMap((workstream) =>
      workstream.staged_plans.filter(saysReason).map((plan) => plan.plan_id),
    ),
  );
  return failingChecks(cut).filter(
    (finding) => !finding.affected_plans.some((planId) => carrying.has(planId)),
  );
}

/**
 * The reason of a check as the row of one plan says it. The runtime writes the sentence of an
 * overlap once, from one plan's side (`surface overlaps relay-auth-v2 (…)`), and it stands on
 * every plan concerned: on the row of the plan the sentence names it would name the row itself, so
 * that row names the other plans instead (`decomposition.overlaps`), as the terminal's listing
 * does. The sentence is never put into another sentence.
 *
 * @param finding the finding of the check
 * @param planId the plan whose row says the reason
 * @param translate the catalogue look-up of the view
 * @returns the reason, in the words of the runtime or naming the other plans of an overlap
 */
export function checkReason(
  finding: DecompositionCheckFinding,
  planId: string,
  translate: (key: string, params?: Record<string, string | number>) => string,
): string {
  const others = finding.affected_plans.filter((candidate) => candidate !== planId);
  const namesTheRow =
    finding.rule === 'surface_overlap' && others.length > 0 && finding.message.includes(planId);
  return namesTheRow
    ? translate('decomposition.overlaps', { plans: others.join(', ') })
    : finding.message;
}
