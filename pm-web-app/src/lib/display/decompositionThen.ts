import type { EpicDecomposition, EpicResource } from '../api/client';
import { isDroppedPlan, isLockedPlan } from './decompositionPlans';

/** The parameters of the line after `committed` (`start.decomposition.then`). */
export interface WhatFollows {
  /** `automatic`, `automatic_uncounted` where the epic reported no running count, or `manual`. */
  mode: 'automatic' | 'automatic_uncounted' | 'manual';
  /** The plans a manual epic can start now; empty for an automatic one, which names none. */
  plans: string;
  /** The plans that run, as the epic reports them; 0 where it reported none. */
  running: number;
  /** How many plans of the epic may run at once. */
  scope: number;
}

/**
 * What follows a committed decomposition, as the epic's mode decides it: an automatic epic starts
 * its plans by itself, and since no answer says which plans started the line names none and gives
 * a running count only where the epic reported one; a manual epic starts none, and the line names
 * the plans that can start: those that wait for no other plan and are neither dropped by the cut
 * nor locked (shipped, running, pausing or paused), by the rule the plan's card reads its state
 * with.
 *
 * @param epic the epic as its resource reads after the commit
 * @param cut the committed cut
 * @returns the line's parameters, or `null` for a manual epic of which no plan can start
 */
export function whatFollowsTheCommit(
  epic: EpicResource,
  cut: EpicDecomposition,
): WhatFollows | null {
  const running = epic.running ?? 0;
  if (epic.auto_start) {
    const counted = typeof epic.running === 'number';
    return {
      mode: counted ? 'automatic' : 'automatic_uncounted',
      plans: '',
      running,
      scope: epic.scope,
    };
  }
  const canStart = cut.workstreams.flatMap((workstream) =>
    workstream.staged_plans
      .filter(
        (plan) => plan.dependencies.length === 0 && !isDroppedPlan(plan) && !isLockedPlan(plan),
      )
      .map((plan) => plan.plan_id),
  );
  if (canStart.length === 0) return null;
  return { mode: 'manual', plans: canStart.join(', '), running, scope: epic.scope };
}
