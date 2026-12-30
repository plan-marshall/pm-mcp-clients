import { describe, expect, it } from 'vitest';
import type { EpicDecomposition } from '../api/client';
import { agreedCutStands, createCutOrder, sameCutPlans } from './cutFreshness';

function cut(revision: number, epicId = 'relay-hardening'): EpicDecomposition {
  return { epic_id: epicId, status: 'review', revision, workstreams: [], findings: [] };
}

describe('which cut replaces the one a page shows', () => {
  it.each([
    { name: 'a newer cut', shown: cut(4), arrived: cut(5), verdict: 'replace' },
    { name: 'a cut of the same revision', shown: cut(4), arrived: cut(4), verdict: 'replace' },
    { name: 'an older cut', shown: cut(5), arrived: cut(4), verdict: 'drop' },
    {
      name: 'an older cut of another epic',
      shown: cut(5),
      arrived: cut(1, 'other'),
      verdict: 'replace',
    },
  ])('$name: $verdict', ({ shown, arrived, verdict }) => {
    const order = createCutOrder();
    expect(order.judge(null, shown, order.sent())).toBe('replace');

    expect(order.judge(shown, arrived, order.sent())).toBe(verdict);
  });

  it('lets any cut in where the page shows none', () => {
    const order = createCutOrder();

    expect(order.judge(null, cut(1), order.sent())).toBe('replace');
  });

  it('offers the order and the comparison of the plans, and no rule beside them', async () => {
    expect(Object.keys(await import('./cutFreshness')).sort()).toEqual([
      'agreedCutStands',
      'createCutOrder',
      'sameCutPlans',
    ]);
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

describe('whether two cuts hold the same plans', () => {
  /** A cut of one workstream with one plan, with the members a test changes. */
  function planned(
    plan: Partial<EpicDecomposition['workstreams'][number]['staged_plans'][number]> = {},
    overrides: Partial<EpicDecomposition> = {},
  ): EpicDecomposition {
    return {
      ...cut(3),
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-cursor-order',
              title: 'relay-cursor-order',
              objective: 'one order of the cursors',
              expected_surface: ['pm-relay/src/cursor'],
              dependencies: [],
              status: 'staged',
              ...plan,
            },
          ],
        },
      ],
      ...overrides,
    };
  }

  it('takes a check for the same plans: the cut’s state, the findings and the revision are the check’s, and a change mark is no dropping', () => {
    const checked = planned(
      { status: 'changed' },
      {
        status: 'review',
        revision: 4,
        findings: [
          { severity: 'error', rule: 'surface_overlap', affected_plans: [], message: 'overlap' },
        ],
      },
    );

    expect(sameCutPlans(planned(), checked)).toBe(true);
  });

  it.each([
    { name: 'another objective', other: planned({ objective: 'two orders' }) },
    { name: 'another surface', other: planned({ expected_surface: ['pm-api/src/cursor'] }) },
    { name: 'another dependency', other: planned({ dependencies: ['relay-auth-v2'] }) },
    { name: 'another title', other: planned({ title: 'Cursor order' }) },
    { name: 'another plan', other: planned({ plan_id: 'relay-auth-v2' }) },
    { name: 'no workstream', other: planned({}, { workstreams: [] }) },
    {
      name: 'a renamed workstream',
      other: planned({}, { workstreams: [{ ...planned().workstreams[0], name: 'Cursors' }] }),
    },
    { name: 'another epic', other: planned({}, { epic_id: 'other' }) },
    { name: 'a plan now dropped', other: planned({ status: 'dropped' }) },
    { name: 'a plan now locked', other: planned({ status: 'locked' }) },
  ])('tells $name apart', ({ other }) => {
    expect(sameCutPlans(planned(), other)).toBe(false);
  });

  describe('whether an agreement stands', () => {
    it('stands where the check brought the plans of the click and the page shows them, whichever answer it shows', () => {
      // The page shows a read that answered while the check was under way: the same plans.
      const read = planned({}, { status: 'review' });

      expect(agreedCutStands(planned(), planned({}, { findings: [] }), read)).toBe(true);
    });

    it.each([
      {
        name: 'the check brought other plans than the click',
        checked: planned({ objective: 'two orders' }),
        shown: planned({ objective: 'two orders' }),
      },
      {
        name: 'the page shows other plans than the check brought',
        checked: planned(),
        shown: planned({ objective: 'two orders' }),
      },
      {
        name: 'the page shows a later revision than the checked one',
        checked: planned(),
        shown: planned({}, { revision: 4 }),
      },
      { name: 'the page shows no draft', checked: planned(), shown: null },
    ])('does not stand where $name', ({ checked, shown }) => {
      expect(agreedCutStands(planned(), checked, shown)).toBe(false);
    });
  });
});
