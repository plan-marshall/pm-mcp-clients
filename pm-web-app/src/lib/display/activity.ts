import type { ActivityEntry, ActivityResult } from '../api/client';

/**
 * The rows of a worker's activity, as the plan view draws them (`plan-view.adoc#worker`).
 *
 * The journal has twelve kinds. A `tool_result` is no row of its own: its size and its failure
 * stand on the row of the call it answers. A `turn` draws nothing, its tokens are in the head. A
 * kind the client does not know is a row of the kind `unknown`, never one of what the model wrote.
 */

/** The kinds of an entry the journal knows, in the order of its schema. */
export const ACTIVITY_KINDS = [
  'text',
  'tool_call',
  'tool_result',
  'file_changed',
  'turn',
  'link',
  'question',
  'answer_ack',
  'signal',
  'egress',
  'model_differs',
  'attempt_end',
] as const;

/** A kind of an entry the journal knows. */
export type ActivityKind = (typeof ACTIVITY_KINDS)[number];

/** One drawn row of the activity. */
export interface ActivityRow {
  /** The position of the row's entry in the list the rows were built from; it identifies the row. */
  index: number;
  /** The entry the row draws. */
  entry: ActivityEntry;
  /** The entry's kind, or `unknown` for one the journal does not know. */
  kind: ActivityKind | 'unknown';
  /** On a `tool_call` row, the result of the call once it arrived, otherwise `null`. */
  result: ActivityResult | null;
}

/**
 * @param kind the kind an entry carries
 * @returns the kind when the journal knows it, otherwise `unknown`
 */
export function activityKindOf(kind: string): ActivityKind | 'unknown' {
  return (ACTIVITY_KINDS as readonly string[]).includes(kind) ? (kind as ActivityKind) : 'unknown';
}

/**
 * Assigns each result to the call it answers.
 *
 * Within an attempt a result with a `call_id` is given to the call with the same `call_id`, and a
 * result without one to the earliest call without one that has no result yet: a harness that
 * reports no ids leaves only the order of the entries. A result with no such call is assigned to
 * nothing. The id is compared here only; what is returned does not carry it.
 *
 * @param entries the entries of the task's activity, oldest first
 * @returns the result of each call that has one, by the position of the call
 */
function resultsByCall(entries: readonly ActivityEntry[]): Map<number, ActivityResult> {
  // The open calls of each attempt by their id; the calls without an id stand under `null`.
  const openCalls = new Map<number, Map<string | null, number[]>>();
  const results = new Map<number, ActivityResult>();
  entries.forEach((entry, index) => {
    if (entry.kind === 'tool_call') {
      const ofAttempt = openCalls.get(entry.attempt) ?? new Map<string | null, number[]>();
      const open = ofAttempt.get(entry.call_id) ?? [];
      open.push(index);
      ofAttempt.set(entry.call_id, open);
      openCalls.set(entry.attempt, ofAttempt);
    } else if (entry.kind === 'tool_result' && entry.result) {
      const call = openCalls.get(entry.attempt)?.get(entry.call_id)?.shift();
      if (call !== undefined) {
        results.set(call, entry.result);
      }
    }
  });
  return results;
}

/**
 * @param entries the entries of the task's activity, oldest first
 * @returns one row per entry that draws one, in the order of the entries
 */
export function activityRows(entries: readonly ActivityEntry[]): ActivityRow[] {
  const results = resultsByCall(entries);
  const rows: ActivityRow[] = [];
  entries.forEach((entry, index) => {
    const kind = activityKindOf(entry.kind);
    if (kind !== 'tool_result' && kind !== 'turn') {
      rows.push({ index, entry, kind, result: results.get(index) ?? null });
    }
  });
  return rows;
}
