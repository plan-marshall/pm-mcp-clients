import type { ActivePlanSummary, ProjectSummary } from '../api/client';
import type { Translate } from './index';

/**
 * The plan states that are no running work: the operator paused the plan, it is cut and not
 * started, or it has ended. Every other state runs — `pausing` still runs its current task,
 * `waiting_for_you` and `held` are running work that waits.
 */
const NOT_RUNNING_STATES = new Set(['paused', 'staged', 'ended']);

/**
 * How many plans of an epic count as running work.
 *
 * One rule, three places: the overview's epic head, the project explorer's epic row and the work
 * column's epic row all name this figure, so it is counted here from the rows the client draws and
 * never from a second field.
 *
 * The rule is this app's, taken from the design's words rather than from a sentence that states a
 * count: the epic row's figure reads `its plans: 2 running · 3 staged` (`plan-overview.adoc`, A Plan,
 * an Epic), a paused plan is the one plan state the design calls the operator's own pause (`:101`),
 * and `pausing`, `waiting_for_you` and `held` are states of a plan that is still running work
 * (`:77`). `staged` and `ended` are not running work either. The epic view's `countsText` is a
 * per-status breakdown (`1 shipped · 1 running · 1 paused · 1 staged`) and counts each state by its
 * own name, which is a different figure, not this head count.
 *
 * @param plans the epic's plans, as its `plans` member carries them
 * @returns the number of its plans that count as running
 */
export function runningPlanCount(plans: ReadonlyArray<ActivePlanSummary> | null | undefined): number {
  return (plans ?? []).filter((plan) => !NOT_RUNNING_STATES.has(plan.phase_state)).length;
}

/**
 * The one sentence a project's running work is named with (`overview.project.*`).
 *
 * The overview and the start page both name the work of a project, and the design requires them to
 * name it alike (`plan-overview.adoc`, A Project; `needs-and-find.adoc`, The List in the Frame), so
 * the sentence lives here and the two views call it — a fourth case or a renamed key is changed once.
 *
 * @param project the project whose work is named
 * @param translate the catalogue look-up (`$t`) a template passes, so the sentence follows a
 *   locale switch
 * @returns the sentence, or an empty string for a project that runs nothing
 */
export function projectCountsText(project: ProjectSummary, translate: Translate): string {
  const plans = Number(project.active_plans_count ?? 0);
  const epics = Number(project.active_epics_count ?? 0);
  if (project.setup_needs_operator && plans === 0) {
    return translate('overview.project.setup');
  }
  if (plans > 0 && epics > 0) {
    return translate('overview.project.counts', { plans, epics });
  }
  if (plans > 0) {
    return translate('overview.project.plans_only', { plans });
  }
  if (epics > 0) {
    return translate('overview.project.epics_only', { epics });
  }
  return '';
}
