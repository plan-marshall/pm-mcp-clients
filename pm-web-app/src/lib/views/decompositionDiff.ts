import type { EpicDecomposition, StagedPlanRecord } from '../api/client';

/** The plan an instruction changed, with its old and its new side: a removal has no new side and
 * an addition no old one. */
export interface ChangedPlan {
  planId: string;
  before: StagedPlanRecord | null;
  after: StagedPlanRecord | null;
}

/**
 * @param cut the decomposition to read
 * @returns every staged plan of the cut, in workstream order
 */
function plansOf(cut: EpicDecomposition): StagedPlanRecord[] {
  return cut.workstreams.flatMap((stream) => stream.staged_plans);
}

/**
 * @param cut the decomposition to read
 * @param planId the plan to find
 * @returns the plan, or `null` when the cut does not hold it
 */
export function planOf(cut: EpicDecomposition, planId: string): StagedPlanRecord | null {
  return plansOf(cut).find((plan) => plan.plan_id === planId) ?? null;
}

/**
 * @param old the plan before the instruction
 * @param next the plan after it
 * @returns whether the instruction touched the plan's own words
 */
function planMoved(old: StagedPlanRecord, next: StagedPlanRecord): boolean {
  return (
    old.objective !== next.objective ||
    old.expected_surface.join(',') !== next.expected_surface.join(',') ||
    old.dependencies.join(',') !== next.dependencies.join(',')
  );
}

/**
 * Names the plan an instruction changed, by walking both cuts: a plan of the old cut the new one
 * lacks is a removal, a plan of the new cut the old one lacks is an addition, and otherwise it is
 * the first plan whose objective, surface or dependencies changed.
 *
 * @param before the cut the instruction started from
 * @param after the cut it answered with
 * @returns the changed plan, or `null` when the answer equals the cut
 */
export function changedPlan(
  before: EpicDecomposition,
  after: EpicDecomposition,
): ChangedPlan | null {
  const oldPlans = plansOf(before);
  const nextPlans = plansOf(after);

  const removed = oldPlans.find((plan) => !nextPlans.some((next) => next.plan_id === plan.plan_id));
  if (removed) {
    return { planId: removed.plan_id, before: removed, after: null };
  }

  const added = nextPlans.find((plan) => !oldPlans.some((old) => old.plan_id === plan.plan_id));
  if (added) {
    return { planId: added.plan_id, before: null, after: added };
  }

  for (const plan of nextPlans) {
    const old = oldPlans.find((candidate) => candidate.plan_id === plan.plan_id);
    if (old && planMoved(old, plan)) {
      return { planId: plan.plan_id, before: old, after: plan };
    }
  }

  return null;
}
