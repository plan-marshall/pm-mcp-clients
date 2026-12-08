import { DECISION_VIEW_EVENTS, handlesDecisionViewEvent } from './decisionEvents';

/**
 * Runtime-wide plan events handled directly by `PlanView` in addition to
 * `PLAN_PROCESS_REFRESH_EVENTS`.
 *
 * The four decision events are the decisions view's own (`decisionEvents.ts`): a plan reads its open
 * decision from the same wire names, so they are imported rather than spelt a second time. Every
 * member must exist in `pm-api`'s closed `EventName` catalogue (`viewEvents.test.ts` checks the set
 * against `EventName.java`).
 */
export const PLAN_EVENTS = {
  REVISION_QUEUED: 'plan.revision_queued',
  CHANGE_CAPTURED: 'plan.change_captured',
} as const;

export const PLAN_VIEW_EVENTS: readonly string[] = [
  ...DECISION_VIEW_EVENTS,
  ...Object.values(PLAN_EVENTS),
];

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
  return handlesDecisionViewEvent(event);
}
