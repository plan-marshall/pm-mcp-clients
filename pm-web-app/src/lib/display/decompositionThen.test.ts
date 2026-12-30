import { describe, expect, it } from 'vitest';
import type { EpicDecomposition, EpicResource } from '../api/client';
import { whatFollowsTheCommit } from './decompositionThen';

function epic(members: Partial<EpicResource>): EpicResource {
  return { epic_id: 'relay-hardening', scope: 2, ...members } as EpicResource;
}

function cut(dependencies: string[][], statuses: string[] = []): EpicDecomposition {
  return {
    epic_id: 'relay-hardening',
    status: 'commit',
    revision: 4,
    findings: [],
    workstreams: [
      {
        id: 'WS-1',
        name: 'Reconnect',
        order: 1,
        staged_plans: dependencies.map((needs, index) => ({
          plan_id: `plan-${index + 1}`,
          title: `plan-${index + 1}`,
          expected_surface: [],
          dependencies: needs,
          status: statuses[index] ?? 'staged',
        })),
      },
    ],
  };
}

describe('the line after a committed decomposition', () => {
  it('gives an automatic epic the count it reports and names no plan', () => {
    expect(whatFollowsTheCommit(epic({ auto_start: true, running: 1 }), cut([[]]))).toEqual({
      mode: 'automatic',
      plans: '',
      running: 1,
      scope: 2,
    });
  });

  it.each([{ running: null }, { running: undefined }])(
    'states no running count the automatic epic did not report ($running)',
    ({ running }) => {
      expect(whatFollowsTheCommit(epic({ auto_start: true, running }), cut([[]]))?.mode).toBe(
        'automatic_uncounted',
      );
    },
  );

  it('names for a manual epic the staged plans that wait for no other plan', () => {
    // A later cut: a dropped plan is no plan of the cut any more, and a locked one (shipped,
    // running, pausing, paused) is not the decomposition's to start; neither waits for a plan.
    const later = cut(
      [[], ['plan-1'], [], [], []],
      ['staged', 'staged', 'dropped', 'locked', 'new'],
    );

    expect(whatFollowsTheCommit(epic({ auto_start: false, running: 0 }), later)).toEqual({
      mode: 'manual',
      plans: 'plan-1, plan-5',
      running: 0,
      scope: 2,
    });
  });

  it.each([
    { name: 'every plan waits for another', plans: cut([['other']]) },
    {
      name: 'the plans without a dependency are dropped or locked',
      plans: cut([[], []], ['dropped', 'locked']),
    },
  ])('has no line for a manual epic of which no plan can start: $name', ({ plans }) => {
    expect(whatFollowsTheCommit(epic({ auto_start: false }), plans)).toBeNull();
  });
});
