/**
 * Runtime-wide plan and decision events handled directly by `PlanView` in addition to
 * `PLAN_PROCESS_REFRESH_EVENTS`.
 *
 * Every member must exist in `pm-api`'s closed `EventName` catalogue (`viewEvents.test.ts` checks
 * the set against `EventName.java`).
 */
export const PLAN_EVENTS = {
  DECISION_OPENED: 'decision.opened',
  DECISION_CHANGED: 'decision.changed',
  DECISION_ANSWERED: 'decision.answered',
  DECISION_CLOSED: 'decision.closed',
  REVISION_QUEUED: 'plan.revision_queued',
  CHANGE_CAPTURED: 'plan.change_captured',
} as const;

const PLAN_DECISION_EVENTS: readonly string[] = [
  PLAN_EVENTS.DECISION_OPENED,
  PLAN_EVENTS.DECISION_CHANGED,
  PLAN_EVENTS.DECISION_ANSWERED,
  PLAN_EVENTS.DECISION_CLOSED,
];

export const PLAN_VIEW_EVENTS: readonly string[] = Object.values(PLAN_EVENTS);

/**
 * @param event the wire event name from the runtime stream
 * @returns `true` when `PlanView` handles this event
 */
export function handlesPlanViewEvent(event: string): boolean {
  return PLAN_VIEW_EVENTS.includes(event);
}

/**
 * @param event the wire event name from the runtime stream
 * @returns `true` when this event moves a plan's open decision link
 */
export function isPlanDecisionEvent(event: string): boolean {
  return PLAN_DECISION_EVENTS.includes(event);
}
