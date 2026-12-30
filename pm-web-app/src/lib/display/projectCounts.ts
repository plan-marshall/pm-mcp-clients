import type { ActiveEpicSummary, ActivePlanSummary, ProjectSummary } from '../api/client';
import type { Translate } from './index';

/**
 * The only plan `phase_state` that counts as running in an epic's head
 * (`doc/design/shared/plan-overview.adoc`, A Plan, an Epic — "An epic's head count"; operator
 * decision 2026-12-14). Every other state, including `pausing`, `waiting_for_you`, `held`, and
 * unknown values, never counts as running.
 */
const RUNNING_PHASE_STATE = 'running';

/**
 * How many plans of an epic count as running work.
 *
 * One rule, three places: the overview's epic head, the project explorer's epic row and the work
 * column's epic row all name this figure, so it is counted here from the rows the client draws and
 * never from a second field.
 *
 * `doc/design/shared/plan-overview.adoc` (A Plan, an Epic — "An epic's head count") states the
 * rule: only plans in state `running` count as running in an epic's head, so the head keeps the
 * form `N running · M staged`, while the breakdown of the other states lives on the epic page
 * only (`EpicView.svelte`, `countsText`, e.g. `1 shipped · 1 running · 1 paused · 1 staged`).
 *
 * @param plans the epic's plans, from the unified row source {@link epicPlans}
 * @returns the number of its plans that count as running
 */
export function runningPlanCount(plans: ReadonlyArray<ActivePlanSummary> | null | undefined): number {
  return (plans ?? []).filter((plan) => plan.phase_state === RUNNING_PHASE_STATE).length;
}

/**
 * Whether a top-level plan row belongs to an epic, either by being listed in `epic.plans`, by
 * naming `epic_id`, or by naming an `epic_title` that uniquely identifies `epic` in `allEpics`.
 *
 * @param plan the plan row
 * @param epic the candidate epic
 * @param allEpics every epic of the project detail, to guard title-only matching against duplicates
 * @returns `true` when `plan` belongs to `epic`
 */
export function planBelongsToEpic(
  plan: ActivePlanSummary,
  epic: ActiveEpicSummary,
  allEpics: ReadonlyArray<ActiveEpicSummary> | null | undefined,
): boolean {
  if ((epic.plans ?? []).some((nested) => nested.plan_id === plan.plan_id)) {
    return true;
  }
  if (plan.epic_id) {
    return plan.epic_id === epic.epic_id;
  }
  if (!epic.title || plan.epic_title !== epic.title) {
    return false;
  }
  // A plan that names only a title belongs to that epic only when the title identifies
  // one epic; two epics of the same title would otherwise both show and count the row.
  return (allEpics ?? []).filter((other) => other.title === epic.title).length === 1;
}

/**
 * The one row source of an epic across the overview, project explorer, and work list column,
 * uniting the nested `epic.plans` and the project's top-level `plans` matched to `epic`.
 *
 * Keyed by `plan_id`, letting the top-level row override a nested entry of the same id so fuller
 * summary fields are kept while rows present on only one side are never dropped.
 *
 * @param epic the epic whose plans are collected
 * @param topLevelPlans the project detail's top-level `plans`
 * @param allEpics every epic of that detail, for unique-title matching
 * @returns the deduplicated plan rows belonging to `epic`
 */
export function epicPlans(
  epic: ActiveEpicSummary,
  topLevelPlans: ReadonlyArray<ActivePlanSummary> | null | undefined,
  allEpics: ReadonlyArray<ActiveEpicSummary> | null | undefined,
): ActivePlanSummary[] {
  const byId = new Map<string, ActivePlanSummary>();
  for (const plan of topLevelPlans ?? []) {
    if (planBelongsToEpic(plan, epic, allEpics)) {
      byId.set(plan.plan_id, plan);
    }
  }
  for (const plan of epic.plans ?? []) {
    if (!byId.has(plan.plan_id)) {
      byId.set(plan.plan_id, plan);
    }
  }
  return [...byId.values()];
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

/**
 * The running work of a project in a row of the project explorer: its active plans and epics,
 * counted apart (`project-explorer.adoc`, A Project — "Work").
 *
 * Only what runs is counted: a kind of which none runs is left out, and a project that runs
 * nothing gets no count at all, never `0 plans · 0 epics`.
 *
 * @param plans the project's active plans
 * @param epics the project's active epics
 * @param translate the catalogue look-up (`$t`) a template passes
 * @returns the count, or an empty string for a project that runs nothing
 */
export function runningWorkText(
  plans: number | null | undefined,
  epics: number | null | undefined,
  translate: Translate,
): string {
  const planCount = Number(plans ?? 0);
  const epicCount = Number(epics ?? 0);
  if (planCount > 0 && epicCount > 0) {
    return translate('project.explorer.counts', { plans: planCount, epics: epicCount });
  }
  if (planCount > 0) {
    return translate('project.explorer.plans_count', { count: planCount });
  }
  if (epicCount > 0) {
    return translate('project.explorer.epics_count', { count: epicCount });
  }
  return '';
}
