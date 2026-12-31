/**
 * Runtime-wide report events handled directly by `ReportsView`.
 *
 * Every member must exist in `pm-api`'s closed `EventName` catalogue (`viewEvents.test.ts` checks
 * the set against `EventName.java`).
 */
export const REPORTS_EVENTS = {
  SENT: 'report.sent',
  READ: 'report.read',
  UNREAD: 'report.unread',
} as const;

export const REPORTS_VIEW_EVENTS: readonly string[] = Object.values(REPORTS_EVENTS);

/**
 * @param event the wire event name from the runtime stream
 * @returns `true` when `ReportsView` handles this event
 */
export function handlesReportsViewEvent(event: string): boolean {
  return REPORTS_VIEW_EVENTS.includes(event);
}
