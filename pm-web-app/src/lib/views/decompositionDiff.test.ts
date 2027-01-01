import { describe, it, expect } from 'vitest';
import { changedPlan, cutChanged, workstreamOfPlan } from './decompositionDiff';
import type { EpicDecomposition, StagedPlanRecord } from '../api/client';

/**
 * @param overrides the fields the case varies
 * @returns a staged plan of the fixture cut
 */
function plan(overrides: Partial<StagedPlanRecord> = {}): StagedPlanRecord {
  return {
    plan_id: 'relay-cursor-order',
    title: 'relay-cursor-order',
    expected_surface: ['pm-relay/src/cursor'],
    dependencies: [],
    status: 'staged',
    ...overrides,
  };
}

/**
 * @param plans the plans of the one workstream
 * @returns a cut holding them
 */
function cut(plans: StagedPlanRecord[]): EpicDecomposition {
  return {
    epic_id: 'relay-hardening',
    status: 'check',
    revision: 1,
    workstreams: [{ id: 'WS-1', name: 'Reconnect', order: 1, staged_plans: plans }],
    findings: [],
  };
}

describe('the plan an instruction changed', () => {
  it('names a plan of the old cut that the new one lacks as a removal', () => {
    const kept = plan();
    const removed = plan({ plan_id: 'relay-auth-v2', title: 'relay-auth-v2' });

    expect(changedPlan(cut([kept, removed]), cut([kept]))).toEqual({
      planId: 'relay-auth-v2',
      before: removed,
      after: null,
    });
  });

  it('names a plan of the new cut that the old one lacks as an addition', () => {
    const kept = plan();
    const added = plan({ plan_id: 'relay-auth-v2', title: 'relay-auth-v2' });

    expect(changedPlan(cut([kept]), cut([kept, added]))).toEqual({
      planId: 'relay-auth-v2',
      before: null,
      after: added,
    });
  });

  it('names the first plan whose objective changed', () => {
    const first = plan({ plan_id: 'relay-cursor-order' });
    const second = plan({ plan_id: 'relay-auth-v2' });
    const edited = { ...first, objective: 'order the cursor first' };

    expect(changedPlan(cut([first, second]), cut([edited, second]))).toEqual({
      planId: 'relay-cursor-order',
      before: first,
      after: edited,
    });
  });

  it('names the first plan whose surface or dependencies changed', () => {
    const first = plan();
    const newSurface = { ...first, expected_surface: ['pm-relay/src/other'] };
    const newDependency = { ...first, dependencies: ['relay-reconnect-backoff'] };

    expect(changedPlan(cut([first]), cut([newSurface]))?.planId).toBe('relay-cursor-order');
    expect(changedPlan(cut([first]), cut([newDependency]))?.planId).toBe('relay-cursor-order');
  });

  it('compares surface elements one by one, never by a delimiter', () => {
    // A path element may carry a comma; the joined form would hide the change.
    const first = plan({ expected_surface: ['src/a,b', 'src/c'] });
    const second = plan({ expected_surface: ['src/a', 'b,src/c'] });

    expect(changedPlan(cut([first]), cut([second]))?.planId).toBe('relay-cursor-order');
  });

  it('prefers a removal over a changed plan, whatever their order', () => {
    const kept = plan();
    const removed = plan({ plan_id: 'relay-auth-v2' });
    const editedKept = { ...kept, objective: 'order the cursor first' };

    expect(changedPlan(cut([kept, removed]), cut([editedKept]))).toEqual({
      planId: 'relay-auth-v2',
      before: removed,
      after: null,
    });
  });

  it('names the first plan whose title changed', () => {
    const first = plan();
    const edited = { ...first, title: 'Order the cursor first' };

    expect(changedPlan(cut([first]), cut([edited]))).toEqual({
      planId: 'relay-cursor-order',
      before: first,
      after: edited,
    });
  });

  it('names a plan that moved to another workstream, keeping its own fields', () => {
    const first = plan();
    const before: EpicDecomposition = {
      ...cut([]),
      workstreams: [{ id: 'WS-1', name: 'Reconnect', order: 1, staged_plans: [first] }],
    };
    const after: EpicDecomposition = {
      ...cut([]),
      workstreams: [
        { id: 'WS-1', name: 'Reconnect', order: 1, staged_plans: [] },
        { id: 'WS-2', name: 'Auth', order: 2, staged_plans: [first] },
      ],
    };

    expect(changedPlan(before, after)).toEqual({
      planId: 'relay-cursor-order',
      before: first,
      after: first,
    });
    expect(workstreamOfPlan(before, 'relay-cursor-order')).toEqual({
      id: 'WS-1',
      name: 'Reconnect',
    });
    expect(workstreamOfPlan(after, 'relay-cursor-order')).toEqual({ id: 'WS-2', name: 'Auth' });
    expect(workstreamOfPlan(after, 'unknown')).toBeNull();
  });

  it('tells when a cut changed something no plan diff names, such as a workstream description', () => {
    const before = cut([plan()]);
    const after: EpicDecomposition = {
      ...before,
      workstreams: [{ ...before.workstreams[0]!, description: 'reconnect first' }],
    };

    expect(cutChanged(before, before)).toBe(false);
    expect(cutChanged(before, after)).toBe(true);
  });

  it('names no plan when the answer equals the cut', () => {
    const first = plan();
    const second = plan({ plan_id: 'relay-auth-v2' });

    expect(changedPlan(cut([first, second]), cut([{ ...first }, { ...second }]))).toBeNull();
  });
});
