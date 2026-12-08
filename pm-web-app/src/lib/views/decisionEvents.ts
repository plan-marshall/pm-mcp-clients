/**
 * Runtime-wide events that move the decisions view.
 *
 * Every member must exist in `pm-api`'s closed `EventName` catalogue (`viewEvents.test.ts` checks
 * the set against `EventName.java`).
 */
export const DECISION_EVENTS = {
  OPENED: 'decision.opened',
  CHANGED: 'decision.changed',
  ANSWERED: 'decision.answered',
  CLOSED: 'decision.closed',
} as const;

export const DECISION_VIEW_EVENTS: readonly string[] = Object.values(DECISION_EVENTS);

/**
 * @param event the wire event name from the runtime stream
 * @returns `true` when the decisions view acts on this event
 */
export function handlesDecisionViewEvent(event: string): boolean {
  return DECISION_VIEW_EVENTS.includes(event);
}
