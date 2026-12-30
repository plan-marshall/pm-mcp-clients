import { describe, expect, it } from 'vitest';
import { keyedRows } from './keyedRows';

describe('keyedRows', () => {
  it('keys a row by its own id', () => {
    const rows = [{ id: 'claude' }, { id: 'opencode' }];

    expect(keyedRows(rows, (row) => row.id).map((entry) => entry.key)).toEqual([
      'id:claude',
      'id:opencode',
    ]);
  });

  it('keeps the key of a row across two reads of the same list', () => {
    const first = keyedRows([{ id: 'claude' }], (row) => row.id);
    const second = keyedRows([{ id: 'claude' }], (row) => row.id);

    expect(second[0].key).toBe(first[0].key);
    expect(second[0].row).not.toBe(first[0].row);
  });

  it('keys a row without an id, and a row that repeats an id, by its place', () => {
    const rows: { id?: string }[] = [{ id: 'claude' }, {}, { id: 'claude' }, { id: '' }];

    const keys = keyedRows(rows, (row) => row.id).map((entry) => entry.key);

    expect(keys).toEqual(['id:claude', 'place:1', 'place:2', 'place:3']);
    expect(new Set(keys).size).toBe(rows.length);
  });

  it('never gives a row with an id the key of a place', () => {
    const rows = [{ id: 'place:1' }, {}];

    const keys = keyedRows(rows, (row) => row.id).map((entry) => entry.key);

    expect(new Set(keys).size).toBe(2);
  });
});
