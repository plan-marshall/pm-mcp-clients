import { describe, it, expect } from 'vitest';
import { readActivityEntries, readActivityEntry, type ActivityEntry } from '../api/client';
import { ACTIVITY_KINDS, activityKindOf, activityRows } from './activity';

/**
 * @param seq the entry's position in the journal
 * @param attempt the attempt the entry belongs to
 * @param kind the entry's kind
 * @param members the member of its kind
 * @returns the entry as the one reader reads it from the wire
 */
function entry(
  seq: number,
  attempt: number,
  kind: string,
  members: Record<string, unknown> = {},
): ActivityEntry {
  const read = readActivityEntry({
    format_version: 1,
    seq,
    attempt,
    source: 'harness',
    kind,
    at: '2026-10-16T14:02:11Z',
    ...members,
  });
  if (!read) throw new Error('the fixture is no entry');
  return read;
}

/**
 * @param callId the `call_id` of the wire, of any type; left out where the harness reports none
 * @returns the member as the wire carries it
 */
const callIdMember = (callId: unknown): Record<string, unknown> =>
  callId === undefined ? {} : { call_id: callId };

const call = (seq: number, attempt: number, name: string, callId?: unknown): ActivityEntry =>
  entry(seq, attempt, 'tool_call', { tool: { name, target: null }, ...callIdMember(callId) });

const result = (
  seq: number,
  attempt: number,
  bytes: number,
  failed: boolean,
  callId?: unknown,
): ActivityEntry =>
  entry(seq, attempt, 'tool_result', { result: { bytes, failed }, ...callIdMember(callId) });

/**
 * @param entries the entries of the activity, oldest first
 * @returns the name of each drawn call with the size of its result, or `null` without one
 */
const sizesByCall = (entries: ActivityEntry[]): Array<[string | undefined, number | null]> =>
  activityRows(entries).map((row) => [row.entry.tool?.name, row.result?.bytes ?? null]);

describe('readActivityEntry', () => {
  it('reads the head and every member of the journal entry', () => {
    const read = readActivityEntry({
      format_version: 1,
      seq: 4,
      attempt: 2,
      source: 'server',
      kind: 'link',
      at: '2026-10-16T14:03:40Z',
      text: 'a text',
      truncated: true,
      tool: { name: 'bash', target: './mvnw test' },
      result: { bytes: 4096, failed: true },
      call_id: 'call-a',
      path: 'a/b.java',
      stop_reason: 'tool_use',
      link: { rel: 'submit', target: 'TASK-003' },
      question_id: 'Q-014',
      signal: { signal: 'repeating', action: 'nudge' },
      egress: { destination: 'registry.example.org:443' },
      launch_model: 'sonnet',
      served_model: 'sonnet-5.5',
      end: 'closed',
      unmapped_lines: 3,
      usage: { input_tokens: 1200 },
    });

    expect(read).toEqual({
      seq: 4,
      attempt: 2,
      source: 'server',
      kind: 'link',
      at: '2026-10-16T14:03:40Z',
      text: 'a text',
      truncated: true,
      tool: { name: 'bash', target: './mvnw test' },
      result: { bytes: 4096, failed: true },
      call_id: 'call-a',
      path: 'a/b.java',
      stop_reason: 'tool_use',
      link: { rel: 'submit', target: 'TASK-003' },
      question_id: 'Q-014',
      signal: { signal: 'repeating', action: 'nudge' },
      egress: { destination: 'registry.example.org:443' },
      launch_model: 'sonnet',
      served_model: 'sonnet-5.5',
      end: 'closed',
      unmapped_lines: 3,
    });
  });

  it('reads an entry of its head alone with every member absent', () => {
    expect(
      readActivityEntry({ seq: 1, attempt: 1, source: 'harness', kind: 'turn', at: 'x' }),
    ).toEqual({
      seq: 1,
      attempt: 1,
      source: 'harness',
      kind: 'turn',
      at: 'x',
      text: null,
      truncated: false,
      tool: null,
      result: null,
      call_id: null,
      path: null,
      stop_reason: null,
      link: null,
      question_id: null,
      signal: null,
      egress: null,
      launch_model: null,
      served_model: null,
      end: null,
      unmapped_lines: null,
    });
  });

  it.each([
    ['a tool that is a number', { tool: 7 }, 'tool'],
    ['a tool without a name', { tool: { target: 'a' } }, 'tool'],
    ['a tool that is a list', { tool: ['read'] }, 'tool'],
    ['a result without a size', { result: { failed: true } }, 'result'],
    [
      'a result whose size is no finite number',
      { result: { bytes: Infinity, failed: true } },
      'result',
    ],
    ['a result whose failure is no flag', { result: { bytes: 1, failed: 'yes' } }, 'result'],
    ['a link that is null', { link: null }, 'link'],
    ['a link without a relation', { link: { target: 'TASK-1' } }, 'link'],
    ['a signal without an action', { signal: { signal: 'repeating' } }, 'signal'],
    ['a signal that is a string', { signal: 'repeating' }, 'signal'],
    ['an egress without a destination', { egress: {} }, 'egress'],
    ['a call id that is a number', { call_id: 7 }, 'call_id'],
    ['an empty call id', { call_id: '' }, 'call_id'],
    ['a call id of 129 characters', { call_id: 'a'.repeat(129) }, 'call_id'],
    ['a path that is a list', { path: ['a'] }, 'path'],
    ['a text that is an object', { text: { a: 1 } }, 'text'],
    ['a question id that is a number', { question_id: 14 }, 'question_id'],
    ['an end that is a number', { end: 3 }, 'end'],
    ['unmapped lines that are a string', { unmapped_lines: '3' }, 'unmapped_lines'],
  ] as const)('drops %s and keeps the entry', (_case, members, member) => {
    const read = readActivityEntry({
      seq: 1,
      attempt: 1,
      source: 'harness',
      kind: 'text',
      at: '',
      ...members,
    });

    expect(read).not.toBeNull();
    expect(read?.[member]).toBeNull();
    expect(read?.kind).toBe('text');
  });

  it('keeps a tool and a link whose target is no string, without the target', () => {
    const read = readActivityEntry({
      kind: 'tool_call',
      tool: { name: 'read', target: 5 },
      link: { rel: 'yield', target: null },
    });

    expect(read?.tool).toEqual({ name: 'read', target: null });
    expect(read?.link).toEqual({ rel: 'yield', target: null });
  });

  it('reads a head of the wrong types as the empty head', () => {
    const read = readActivityEntry({
      seq: '4',
      attempt: null,
      source: 3,
      kind: 42,
      at: 99,
      truncated: 'yes',
    });

    expect(read).toMatchObject({
      seq: 0,
      attempt: 0,
      source: '',
      kind: '',
      at: '',
      truncated: false,
    });
  });

  it.each([
    ['a string', 'entry'],
    ['a number', 42],
    ['null', null],
    ['nothing', undefined],
    ['a list', [{ kind: 'text' }]],
  ])('reads %s as no entry', (_case, value) => {
    expect(readActivityEntry(value)).toBeNull();
  });
});

describe('readActivityEntries', () => {
  it('keeps the entries in their order and leaves out what is no entry', () => {
    const read = readActivityEntries([
      { kind: 'text', seq: 1 },
      'x',
      null,
      { kind: 'turn', seq: 2 },
    ]);

    expect(read.map((one) => one.seq)).toEqual([1, 2]);
  });

  it.each([
    ['an object', { 0: { kind: 'text' } }],
    ['a string', 'entries'],
    ['nothing', undefined],
    ['null', null],
  ])('reads %s as no entries', (_case, value) => {
    expect(readActivityEntries(value)).toEqual([]);
  });
});

describe('activityKindOf', () => {
  it('knows the twelve kinds of the journal, in the order of its schema', () => {
    expect([...ACTIVITY_KINDS]).toEqual([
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
    ]);
    expect(ACTIVITY_KINDS.map(activityKindOf)).toEqual([...ACTIVITY_KINDS]);
  });

  it.each([
    'assistant_text',
    'tool',
    'changed',
    'reasoning',
    'TEXT',
    '',
    'gap',
    'toString',
    '__proto__',
  ])('reads the kind "%s" as unknown', (kind) => {
    expect(activityKindOf(kind)).toBe('unknown');
  });
});

describe('activityRows', () => {
  it('draws no row for a result and none for a turn, and keeps the position of each entry', () => {
    const rows = activityRows([
      entry(1, 1, 'text', { text: 'a' }),
      call(2, 1, 'read'),
      result(3, 1, 2048, false),
      entry(4, 1, 'turn', { stop_reason: 'tool_use' }),
      entry(5, 1, 'reasoning'),
    ]);

    expect(rows.map((row) => [row.index, row.kind, row.result])).toEqual([
      [0, 'text', null],
      [1, 'tool_call', { bytes: 2048, failed: false }],
      [4, 'unknown', null],
    ]);
  });

  it('gives each result to the earliest call of its attempt that has none', () => {
    const rows = activityRows([
      call(1, 1, 'first'),
      call(2, 1, 'second'),
      call(3, 2, 'of the next attempt'),
      result(4, 2, 30, false),
      result(5, 1, 10, true),
      result(6, 1, 20, false),
      call(7, 1, 'still open'),
    ]);

    expect(rows.map((row) => [row.entry.tool?.name, row.result])).toEqual([
      ['first', { bytes: 10, failed: true }],
      ['second', { bytes: 20, failed: false }],
      ['of the next attempt', { bytes: 30, failed: false }],
      ['still open', null],
    ]);
  });

  it('draws nothing for a result that answers no call, and leaves a later call without it', () => {
    const rows = activityRows([result(1, 1, 10, false), call(2, 1, 'read')]);

    expect(rows.map((row) => [row.kind, row.result])).toEqual([['tool_call', null]]);
  });

  it('does not spend a call on a result that carries no result', () => {
    const rows = activityRows([
      call(1, 1, 'bash'),
      entry(2, 1, 'tool_result', { result: 'large' }),
      result(3, 1, 4096, true),
    ]);

    expect(rows.map((row) => row.result)).toEqual([{ bytes: 4096, failed: true }]);
  });

  it('finds each result at its call when the results of two calls arrive in the other order', () => {
    const sizes = sizesByCall([
      call(1, 1, 'first', 'call-a'),
      call(2, 1, 'second', 'call-b'),
      result(3, 1, 20, false, 'call-b'),
      result(4, 1, 10, false, 'call-a'),
    ]);

    expect(sizes).toEqual([
      ['first', 10],
      ['second', 20],
    ]);
  });

  it('pairs entries without an id by order, also between entries with one', () => {
    const sizes = sizesByCall([
      call(1, 1, 'with an id', 'call-a'),
      call(2, 1, 'first without'),
      call(3, 1, 'another with an id', 'call-b'),
      call(4, 1, 'second without'),
      result(5, 1, 30, false),
      result(6, 1, 20, false, 'call-b'),
      result(7, 1, 40, false),
      result(8, 1, 10, false, 'call-a'),
    ]);

    expect(sizes).toEqual([
      ['with an id', 10],
      ['first without', 30],
      ['another with an id', 20],
      ['second without', 40],
    ]);
  });

  it('draws a result with an unknown id at no call', () => {
    const sizes = sizesByCall([
      call(1, 1, 'with an id', 'call-a'),
      call(2, 1, 'without an id'),
      result(3, 1, 99, false, 'call-unknown'),
    ]);

    expect(sizes).toEqual([
      ['with an id', null],
      ['without an id', null],
    ]);
  });

  it('gives a result without an id to no call that has one', () => {
    const sizes = sizesByCall([call(1, 1, 'with an id', 'call-a'), result(2, 1, 99, false)]);

    expect(sizes).toEqual([['with an id', null]]);
  });

  it('pairs the same id within its attempt only', () => {
    const sizes = sizesByCall([
      call(1, 1, 'of attempt 1', 'call-a'),
      call(2, 1, 'also of attempt 1', 'call-b'),
      call(3, 2, 'of attempt 2', 'call-c'),
      call(4, 2, 'also of attempt 2', 'call-a'),
      result(5, 2, 20, false, 'call-a'),
      result(6, 1, 10, false, 'call-a'),
      result(7, 2, 99, false, 'call-b'),
    ]);

    expect(sizes).toEqual([
      ['of attempt 1', 10],
      ['also of attempt 1', null],
      ['of attempt 2', null],
      ['also of attempt 2', 20],
    ]);
  });

  it.each([
    ['an id of 129 characters', 'a'.repeat(129), 'b'.repeat(129)],
    ['an empty id', '', ''],
    ['an id that is a number', 7, 8],
    ['an id that is null', null, null],
  ])('counts %s as none', (_case, idOfCall, idOfResult) => {
    const sizes = sizesByCall([
      call(1, 1, 'with an id', 'call-a'),
      call(2, 1, 'without a valid id', idOfCall),
      result(3, 1, 20, false, idOfResult),
      result(4, 1, 10, false, 'call-a'),
    ]);

    expect(sizes).toEqual([
      ['with an id', 10],
      ['without a valid id', 20],
    ]);
  });

  it.each([
    ['1 character', 'a', 'b'],
    ['128 characters', `${'x'.repeat(127)}a`, `${'x'.repeat(127)}b`],
    ['128 characters outside the basic plane', `${'𠮷'.repeat(127)}a`, `${'𠮷'.repeat(127)}b`],
  ])('compares an id of %s', (_case, first, second) => {
    const sizes = sizesByCall([
      call(1, 1, 'first', first),
      call(2, 1, 'second', second),
      result(3, 1, 20, false, second),
      result(4, 1, 10, false, first),
    ]);

    expect(sizes).toEqual([
      ['first', 10],
      ['second', 20],
    ]);
  });

  it('draws no rows for no entries', () => {
    expect(activityRows([])).toEqual([]);
  });
});
