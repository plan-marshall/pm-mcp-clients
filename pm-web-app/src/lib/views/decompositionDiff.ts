import type { EpicDecomposition, StagedPlanRecord, WorkstreamRecord } from '../api/client';

/** The plan an instruction changed, with its old and its new side: a removal has no new side and
 * an addition no old one. A cut-level read-back carries both cuts instead of one plan. */
export interface ChangedPlan {
  planId: string;
  before: StagedPlanRecord | null;
  after: StagedPlanRecord | null;
  beforeCut?: EpicDecomposition | null;
  afterCut?: EpicDecomposition | null;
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
 * @returns whether the instruction touched the plan's own words or title
 */
function planMoved(old: StagedPlanRecord, next: StagedPlanRecord): boolean {
  return (
    old.title !== next.title ||
    old.objective !== next.objective ||
    !elementsEqual(old.expected_surface, next.expected_surface) ||
    !elementsEqual(old.dependencies, next.dependencies)
  );
}

/**
 * Reads the workstream a plan stands in.
 *
 * @param cut the decomposition to read
 * @param planId the plan to find
 * @returns the plan's workstream, or `null` when the cut does not hold the plan
 */
export function workstreamOfPlan(
  cut: EpicDecomposition,
  planId: string,
): { id: string; name: string } | null {
  for (const stream of cut.workstreams) {
    if (stream.staged_plans.some((plan) => plan.plan_id === planId)) {
      return { id: stream.id, name: stream.name };
    }
  }
  return null;
}

/**
 * @param cut the decomposition to read
 * @returns each staged plan with the id of its workstream
 */
function streamOfPlan(cut: EpicDecomposition): Map<string, string> {
  const place = new Map<string, string>();
  for (const stream of cut.workstreams) {
    for (const plan of stream.staged_plans) {
      place.set(plan.plan_id, stream.id);
    }
  }
  return place;
}

/**
 * Whether an instruction changed anything of the draft's workstreams or plans: a workstream's own
 * words or order, or a plan's place in a workstream.
 *
 * @param before the cut the instruction started from
 * @param after the cut it answered with
 * @returns whether the draft moved
 */
export function cutChanged(before: EpicDecomposition, after: EpicDecomposition): boolean {
  const oldStreams = before.workstreams;
  const nextStreams = after.workstreams;
  if (oldStreams.length !== nextStreams.length) return true;
  for (let index = 0; index < oldStreams.length; index += 1) {
    const old = oldStreams[index]!;
    const next = nextStreams[index]!;
    if (
      old.id !== next.id ||
      old.name !== next.name ||
      (old.description ?? null) !== (next.description ?? null) ||
      old.order !== next.order ||
      old.staged_plans.length !== next.staged_plans.length
    ) {
      return true;
    }
    for (let place = 0; place < old.staged_plans.length; place += 1) {
      const oldPlan = old.staged_plans[place]!;
      const nextPlan = next.staged_plans[place]!;
      if (
        oldPlan.plan_id !== nextPlan.plan_id ||
        oldPlan.title !== nextPlan.title ||
        (oldPlan.objective ?? null) !== (nextPlan.objective ?? null) ||
        oldPlan.status !== nextPlan.status ||
        !elementsEqual(oldPlan.expected_surface, nextPlan.expected_surface) ||
        !elementsEqual(oldPlan.dependencies, nextPlan.dependencies)
      ) {
        return true;
      }
    }
  }
  return false;
}

/**
 * @param stream a workstream of a cut
 * @returns its name, with its description when it carries one, and its plans with their states
 */
function streamLine(stream: WorkstreamRecord): string {
  const description = stream.description?.trim() ?? '';
  const plans = stream.staged_plans
    .map((plan) => `${plan.title || plan.plan_id} (${plan.status})`)
    .join(', ');
  const name = description ? `${stream.name} — ${description}` : stream.name;
  return `${name}: ${plans || '—'}`;
}

/**
 * Writes a whole cut as one side of a read-back, for a change no single plan carries.
 *
 * @param cut the decomposition to write
 * @returns its workstreams in order, each with its plans
 */
export function cutLine(cut: EpicDecomposition): string {
  return cut.workstreams.map(streamLine).join(', ');
}

/**
 * A path element may itself carry the delimiter of a joined form (`src/a,b`), so the arrays compare
 * element by element.
 *
 * @param left the first list
 * @param right the second list
 * @returns whether both lists hold the same elements in the same order
 */
function elementsEqual(left: string[], right: string[]): boolean {
  return left.length === right.length && left.every((value, index) => value === right[index]);
}

/**
 * Names the plan an instruction changed, by walking both cuts: a plan of the old cut the new one
 * lacks is a removal, a plan of the new cut the old one lacks is an addition, and otherwise it is
 * the first plan whose title, objective, surface, dependencies or workstream changed.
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

  // A plan that stays the same but moves to another workstream is a change of that plan.
  const oldStreams = streamOfPlan(before);
  const nextStreams = streamOfPlan(after);
  for (const plan of nextPlans) {
    const old = oldPlans.find((candidate) => candidate.plan_id === plan.plan_id);
    if (old && oldStreams.get(plan.plan_id) !== nextStreams.get(plan.plan_id)) {
      return { planId: plan.plan_id, before: old, after: plan };
    }
  }

  return null;
}
