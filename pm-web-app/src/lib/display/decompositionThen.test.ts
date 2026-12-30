import { describe, expect, it } from 'vitest';
import type { EpicDecomposition, EpicResource } from '../api/client';
import { whatFollowsTheCommit } from './decompositionThen';

function epic(members: Partial<EpicResource>): EpicResource {
  return { epic_id: 'relay-hardening', scope: 2, ...members } as EpicResource;
}

function cut(dependencies: string[][]): EpicDecomposition {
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
          status: 'staged',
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

  it('names for a manual epic the plans that wait for no other plan', () => {
    expect(
      whatFollowsTheCommit(epic({ auto_start: false, running: 0 }), cut([[], ['plan-1'], []])),
    ).toEqual({ mode: 'manual', plans: 'plan-1, plan-3', running: 0, scope: 2 });
  });

  it('has no line for a manual epic of which no plan can start', () => {
    expect(whatFollowsTheCommit(epic({ auto_start: false }), cut([['other']]))).toBeNull();
  });
});
