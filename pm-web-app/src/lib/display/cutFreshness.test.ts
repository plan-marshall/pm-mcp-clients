import { describe, expect, it } from 'vitest';
import type { EpicDecomposition } from '../api/client';
import { createCutOrder, replacesCut } from './cutFreshness';

function cut(revision: number, epicId = 'relay-hardening'): EpicDecomposition {
  return { epic_id: epicId, status: 'review', revision, workstreams: [], findings: [] };
}

describe('which cut replaces the one a page shows', () => {
  it.each([
    { name: 'a newer cut', shown: cut(4), arrived: cut(5), replaces: true },
    { name: 'a cut of the same revision', shown: cut(4), arrived: cut(4), replaces: true },
    { name: 'an older cut', shown: cut(5), arrived: cut(4), replaces: false },
    {
      name: 'an older cut of another epic',
      shown: cut(5),
      arrived: cut(1, 'other'),
      replaces: true,
    },
  ])('$name: $replaces', ({ shown, arrived, replaces }) => {
    expect(replacesCut(shown, arrived)).toBe(replaces);
  });

  it('lets any cut in where the page shows none', () => {
    expect(replacesCut(null, cut(1))).toBe(true);
  });
});

describe('the order of the answers that bring one revision', () => {
  it('lets in an answer whose request was sent after the shown cut arrived', () => {
    const order = createCutOrder();
    expect(order.judge(null, cut(4), order.sent())).toBe('replace');

    expect(order.judge(cut(4), cut(4), order.sent())).toBe('replace');
  });

  it('does not order a read and an act that were under way together: the page reads again', () => {
    const order = createCutOrder();
    expect(order.judge(null, cut(4), order.sent())).toBe('replace');
    const read = order.sent();
    const act = order.sent();

    // The act answers first and is shown; the read was sent before that answer arrived.
    expect(order.judge(cut(4), cut(4), act)).toBe('replace');
    expect(order.judge(cut(4), cut(4), read)).toBe('read-again');
    // The read that follows was sent after both arrived, so it is the later one.
    expect(order.judge(cut(4), cut(4), order.sent())).toBe('replace');
  });

  it.each([
    { name: 'a newer cut of a request sent earlier', arrived: cut(5), verdict: 'replace' },
    { name: 'an older cut of a request sent later', arrived: cut(3), verdict: 'drop' },
    { name: 'the cut of another epic', arrived: cut(1, 'other'), verdict: 'replace' },
  ])('judges $name by its revision alone: $verdict', ({ arrived, verdict }) => {
    const order = createCutOrder();
    const early = order.sent();
    expect(order.judge(null, cut(4), order.sent())).toBe('replace');

    expect(order.judge(cut(4), arrived, arrived.revision === 3 ? order.sent() : early)).toBe(
      verdict,
    );
  });

  it('keeps the shown cut as the later one after an answer that was dropped', () => {
    const order = createCutOrder();
    expect(order.judge(null, cut(4), order.sent())).toBe('replace');
    const next = order.sent();
    expect(order.judge(cut(4), cut(3), order.sent())).toBe('drop');

    expect(order.judge(cut(4), cut(4), next)).toBe('replace');
  });
});
