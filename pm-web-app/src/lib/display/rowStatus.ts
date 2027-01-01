/**
 * The wire outcomes of `PlanOutcome`, in the order the contract enumerates them. The test beside
 * this module reads `PlanOutcome.java` and fails when either list changes, because the client
 * carries no generated copy of the enum.
 */
export const PLAN_OUTCOME_VALUES: readonly string[] = Object.freeze([
  'merged',
  'no_change',
  'handed_back',
  'returned',
  'cancelled',
  'abandoned',
  'released',
  'aborted',
]);

/** The row aliases of the catalogue and of the queue's wording. */
const ROW_STATUS_ALIASES: readonly string[] = Object.freeze([
  'shipped',
  'completed',
  'done',
  'ended',
]);

/**
 * @param status the wire status of an epic row
 * @returns its key in the closed vocabulary
 */
export function rowStatusKey(status: string): string {
  // The queue writes the two two-word statuses with a space; the vocabulary keys them with `_`.
  if (status === 'waiting for you') return 'waiting';
  if (status === 'handed back') return 'handed_back';
  // A row the queue reports as `merged` or `completed` has shipped (`epic-view.adoc#layout`).
  if (status === 'merged' || status === 'completed') return 'shipped';
  return status;
}

const ENDED_ROW_STATES: ReadonlySet<string> = new Set([
  ...PLAN_OUTCOME_VALUES,
  ...ROW_STATUS_ALIASES,
]);

/**
 * @param status the wire status of an epic row
 * @returns whether the row's plan already ended
 */
export function isEndedRowStatus(status: string): boolean {
  return ENDED_ROW_STATES.has(rowStatusKey(status));
}
