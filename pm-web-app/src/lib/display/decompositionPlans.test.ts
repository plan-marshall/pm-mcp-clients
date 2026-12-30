import { describe, expect, it } from 'vitest';
import type { DecompositionCheckFinding, EpicDecomposition } from '../api/client';
import {
  checkReason,
  failingChecks,
  isDroppedPlan,
  isLockedPlan,
  unplacedChecks,
} from './decompositionPlans';

function plan(planId: string, status = 'staged') {
  return { plan_id: planId, title: planId, expected_surface: [], dependencies: [], status };
}

function finding(members: Partial<DecompositionCheckFinding>): DecompositionCheckFinding {
  return {
    severity: 'error',
    rule: 'workstream_integrity',
    affected_plans: [],
    message: '',
    ...members,
  };
}

function cut(findings: DecompositionCheckFinding[]): EpicDecomposition {
  return {
    epic_id: 'relay-hardening',
    status: 'check',
    revision: 3,
    workstreams: [
      {
        id: 'WS-1',
        name: 'Reconnect',
        order: 1,
        staged_plans: [plan('relay-cursor-order'), plan('relay-docs', 'dropped')],
      },
    ],
    findings,
  };
}

/** A look-up that shows the key it was asked for with its parameters. */
const say = (key: string, params?: Record<string, string | number>): string =>
  `${key}:${JSON.stringify(params ?? {})}`;

describe('the state of a plan of a cut', () => {
  it.each(['staged', 'changed', 'new', 'unchanged', 'committed'])(
    'reads a %s plan as neither dropped nor locked',
    (status) => {
      expect(isDroppedPlan(plan('p', status))).toBe(false);
      expect(isLockedPlan(plan('p', status))).toBe(false);
    },
  );

  it('reads a dropped and a locked plan by their status', () => {
    expect(isDroppedPlan(plan('p', 'dropped'))).toBe(true);
    expect(isLockedPlan(plan('p', 'locked'))).toBe(true);
    expect(isLockedPlan(plan('p', 'dropped'))).toBe(false);
  });
});

describe('the failing checks of a cut', () => {
  it('are its findings of severity error, and none where no cut is shown', () => {
    const failing = finding({ message: 'a cycle' });

    expect(failingChecks(cut([failing, finding({ severity: 'warning' })]))).toEqual([failing]);
    expect(failingChecks(null)).toEqual([]);
  });

  it('are unplaced where they concern no plan of the draft', () => {
    const noPlan = finding({ message: 'the workstream has no plan' });
    const gone = finding({ affected_plans: ['relay-gone'], message: 'names no plan of the cut' });
    const placed = finding({ affected_plans: ['relay-cursor-order'], message: 'a cycle' });

    expect(unplacedChecks(cut([noPlan, gone, placed]))).toEqual([noPlan, gone]);
    expect(unplacedChecks(null)).toEqual([]);
  });

  it('are unplaced where the only rows they concern say no reason', () => {
    const onDropped = finding({ affected_plans: ['relay-docs'], message: 'stands twice' });

    expect(unplacedChecks(cut([onDropped]))).toEqual([]);
    expect(unplacedChecks(cut([onDropped]), (row) => !isDroppedPlan(row))).toEqual([onDropped]);
  });
});

describe('the reason of a check on the row of a plan', () => {
  const overlap = finding({
    rule: 'surface_overlap',
    affected_plans: ['relay-cursor-order', 'relay-auth-v2'],
    message: 'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
  });

  it('is the sentence of the runtime on the row the sentence does not name', () => {
    expect(checkReason(overlap, 'relay-cursor-order', say)).toBe(
      'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
    );
  });

  it('names the other plans on the row the sentence names, and never nests the sentence', () => {
    expect(checkReason(overlap, 'relay-auth-v2', say)).toBe(
      'decomposition.overlaps:{"plans":"relay-cursor-order"}',
    );
  });

  it.each([
    {
      name: 'another rule',
      check: finding({
        rule: 'dependency_cycle',
        affected_plans: ['a', 'b'],
        message: 'a waits for b',
      }),
      row: 'a',
    },
    {
      name: 'an overlap that concerns one plan',
      check: finding({
        rule: 'surface_overlap',
        affected_plans: ['a'],
        message: 'a overlaps itself',
      }),
      row: 'a',
    },
  ])('leaves the sentence of $name as the runtime wrote it', ({ check, row }) => {
    expect(checkReason(check, row, say)).toBe(check.message);
  });
});
