import { describe, expect, it } from 'vitest';
import type { EpicDecomposition } from '../api/client';
import { replacesCut } from './cutFreshness';

function cut(revision: number, epicId = 'relay-hardening'): EpicDecomposition {
  return { epic_id: epicId, status: 'review', revision, workstreams: [], findings: [] };
}

describe('which cut replaces the one a page shows', () => {
  it.each([
    { name: 'a newer cut', shown: cut(4), arrived: cut(5), replaces: true },
    { name: 'a cut of the same revision', shown: cut(4), arrived: cut(4), replaces: true },
    { name: 'an older cut', shown: cut(5), arrived: cut(4), replaces: false },
    { name: 'an older cut of another epic', shown: cut(5), arrived: cut(1, 'other'), replaces: true },
  ])('$name: $replaces', ({ shown, arrived, replaces }) => {
    expect(replacesCut(shown, arrived)).toBe(replaces);
  });

  it('lets any cut in where the page shows none', () => {
    expect(replacesCut(null, cut(1))).toBe(true);
  });
});
