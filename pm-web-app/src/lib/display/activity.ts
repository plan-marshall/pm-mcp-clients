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
 * An entry of the journal names no call, so the assignment rests on an assumption the journal
 * does not guarantee: that within an attempt the results arrive in the order of their calls. A
 * result is therefore given to the earliest call of its attempt that has none yet, and a harness
 * that answers calls out of order, or a list that misses an entry, puts a result on another call.
 * A result with no such call is assigned to nothing.
 *
 * @param entries the entries of the task's activity, oldest first
 * @returns the result of each call that has one, by the position of the call
 */
function resultsByCall(entries: readonly ActivityEntry[]): Map<number, ActivityResult> {
  const openCalls = new Map<number, number[]>();
  const results = new Map<number, ActivityResult>();
  entries.forEach((entry, index) => {
    if (entry.kind === 'tool_call') {
      const open = openCalls.get(entry.attempt) ?? [];
      open.push(index);
      openCalls.set(entry.attempt, open);
    } else if (entry.kind === 'tool_result' && entry.result) {
      const call = openCalls.get(entry.attempt)?.shift();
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
